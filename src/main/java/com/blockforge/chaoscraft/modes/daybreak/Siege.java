package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Makes sure that nobody sits out the day in one shelter, however strong it is. The longer someone stays in one
 * place the more of the sun they get there: it burns their walls faster, hits harder and sends more, most of all
 * what breaks walls. Going somewhere else helps, as it slowly forgets where they have been.
 */
final class Siege {
    /**
     * @param after   seconds in one place until it begins
     * @param grows   seconds from then on until it is at its worst
     * @param reach   what is this near counts as the same place, in blocks to the side
     * @param forgets seconds until it has forgotten a place where it was at its worst
     */
    record Rules(double after, double grows, double reach, double forgets) {
        static Rules of(DaybreakConfig config) {
            return new Rules(config.number(SunSetting.CAMP_SECONDS), config.number(SunSetting.CAMP_GROWS),
                    config.number(SunSetting.CAMP_REACH), config.number(SunSetting.CAMP_FORGETS));
        }

        double most() {
            return after + grows;
        }
    }

    /** Where one player has been, and for how long. */
    static final class Stay {
        private static final class Place {
            private double x, z;
            private double seconds;

            private boolean near(double x, double z, double reach) {
                return (x - this.x) * (x - this.x) + (z - this.z) * (z - this.z) <= reach * reach;
            }
        }

        private final List<Place> places = new ArrayList<>();
        private Place here;
        private boolean shut;
        private double share;

        /**
         * Some time has gone by.
         *
         * @param seen   does the sun see anything now? Behind clouds it learns nothing, but goes on forgetting
         * @param closed are they in a room that is shut? As long as it stays so they have not left it, however big it is
         */
        void pass(double seconds, double x, double z, boolean seen, boolean closed, Rules rules) {
            if (here != null && shut && closed) {
                here.x = x;
                here.z = z;
            } else {
                here = null;
                // A step out of the door and back is no new place, so the one where they have been the longest counts
                for (Place place : places) {
                    if (place.near(x, z, rules.reach) && (here == null || place.seconds > here.seconds)) here = place;
                }
                if (here == null) {
                    here = new Place();
                    here.x = x;
                    here.z = z;
                    places.add(here);
                }
            }
            shut = closed;
            double forgotten = seconds * rules.most() / rules.forgets;
            places.removeIf(place -> place != here && (place.seconds -= forgotten) <= 0);
            if (seen) here.seconds = Math.min(rules.most(), here.seconds + seconds);
            share = Math.clamp((here.seconds - rules.after) / rules.grows, 0, 1);
        }

        /** How bad it is where they are now, 0 to 1. */
        double share() {
            return share;
        }

        /** 0 while nothing is wrong, 1 when it has begun, 2 from the middle on and 3 at its worst. */
        int step() {
            return share <= 0 ? 0 : share < 0.5 ? 1 : share < 1 ? 2 : 3;
        }
    }

    private static final int EVERY = 10;

    private final DaybreakMode mode;
    private final DaybreakConfig config;
    /** Also of those who are away for a moment: coming back does not help. */
    private final Map<UUID, Stay> all = new HashMap<>();
    private int age;

    Siege(DaybreakMode mode) {
        this.mode = mode;
        this.config = mode.getSunConfig();
    }

    /** One tick. */
    void tick(List<Player> targets, boolean sunny) {
        if (age++ % EVERY != 0 || !config.on(SunSetting.CAMPERS)) return;
        Rules rules = Rules.of(config);
        for (Player player : targets) {
            Stay stay = all.computeIfAbsent(player.getUniqueId(), id -> new Stay());
            int before = stay.step();
            Location at = player.getLocation();
            stay.pass(EVERY / 20.0, at.getX(), at.getZ(), sunny, mode.room(player).sealed(), rules);
            if (stay.step() > before) worse(player, stay);
        }
    }

    /** They hear that it gets worse, and something comes at once. */
    private void worse(Player player, Stay stay) {
        // First, so that its tip does not take the place of the one from here
        mode.director().strike(player, config.on(SunSetting.CAMP_BREAKERS));
        switch (stay.step()) {
            case 1 -> {
                player.playSound(player, Sound.BLOCK_BEACON_POWER_SELECT, SoundCategory.HOSTILE, 1f, 0.5f);
                player.playSound(player, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, SoundCategory.HOSTILE, 0.7f, 0.6f);
                mode.tip(player, "The sun has found this place and gets stronger the longer you stay. Move somewhere else.");
            }
            case 2 -> {
                player.playSound(player, Sound.ENTITY_WARDEN_ANGRY, SoundCategory.HOSTILE, 1.2f, 0.5f);
                mode.tip(player, "It gets worse and worse here. The sun forgets this place once you are away from it.");
            }
            default -> {
                player.playSound(player, Sound.ENTITY_WARDEN_ROAR, SoundCategory.HOSTILE, 1.4f, 0.5f);
                mode.tip(player, "All of the sun is on this place. Get out of here.");
            }
        }
    }

    /** How bad it is for someone where they are now, 0 to 1. */
    double share(Player player) {
        Stay stay = config.on(SunSetting.CAMPERS) ? all.get(player.getUniqueId()) : null;
        return stay == null ? 0 : stay.share();
    }
}
