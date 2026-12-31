package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * How used up places are. Whoever stays in one wears it out: first red veins grow around their feet, and then it comes. From
 * then on so much around that place is used up for everyone. Walking back and forth does not help, as half of that is still
 * the same place, and long under a roof every place wears out faster.
 */
final class Spots {
    /**
     * What the settings say, with times in ticks. A time of 0 means never.
     *
     * @param veins   after so long in a place there are veins
     * @param comes   and after so long it comes
     * @param around  so many blocks around it are used up then
     * @param roofed  under a roof for so long, places wear out faster
     * @param faster  by this much
     * @param outside until they have been outside for so long
     * @param late    in a place that was used up before there are veins after so long
     * @param better  while they are somewhere else, a place needs so many times as long to get better again
     */
    record Rules(int veins, int comes, double around, int roofed, double faster, int outside, int late, double better) {
        private static final double BETTER = BloodSetting.SPOT_RECOVERS.field().fallback();

        Rules(int veins, int comes, double around, int roofed, double faster, int outside) {
            this(veins, comes, around, roofed, faster, outside, 0);
        }

        Rules(int veins, int comes, double around, int roofed, double faster, int outside, int late) {
            this(veins, comes, around, roofed, faster, outside, late, BETTER);
        }

        static Rules of(BloodConfig config) {
            return new Rules(config.ticks(BloodSetting.SPOT_VEINS), config.ticks(BloodSetting.SPOT_COMES), config.number(BloodSetting.SPOT_AROUND),
                    config.ticks(BloodSetting.ROOF_SECONDS), config.number(BloodSetting.ROOF_FASTER), config.ticks(BloodSetting.ROOF_OUTSIDE), 0, config.number(BloodSetting.SPOT_RECOVERS));
        }

        /** How worn a place is from the start when it was used up before. */
        double again() {
            return Math.max(0, (veins > 0 ? Math.min(veins, comes) : comes / 2.0) - late);
        }
    }

    private static final class Place {
        final double x, y, z;
        /** In ticks. */
        double worn;

        Place(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        double off(double toX, double toY, double toZ) {
            return Math.sqrt((x - toX) * (x - toX) + (y - toY) * (y - toY) + (z - toZ) * (z - toZ));
        }
    }

    /** Where somebody has been lately, and how long they have been under a roof and outside. */
    private static final class Stay {
        final List<Place> places = new ArrayList<>();
        Place here;
        int roofed, outside;
    }

    private final Map<UUID, Stay> stays = new HashMap<>();
    private final List<Place> used = new ArrayList<>();

    /**
     * Somebody is somewhere for some time.
     *
     * @param roof is there something over their head
     * @return whether that was too long, so that it comes now
     */
    boolean stay(Rules rules, UUID who, double x, double y, double z, boolean roof, int ticks) {
        return stay(rules, who, x, y, z, roof, ticks, 1);
    }

    /** @param times it goes so many times as fast for them there */
    boolean stay(Rules rules, UUID who, double x, double y, double z, boolean roof, int ticks, double times) {
        Stay stay = stays.computeIfAbsent(who, id -> new Stay());
        if (roof) {
            stay.roofed += ticks;
            stay.outside = 0;
        } else if ((stay.outside += ticks) >= rules.outside) {
            stay.roofed = 0;
        }
        stay.here = place(rules, stay, x, y, z);
        for (Place place : stay.places) if (place != stay.here) place.worn -= ticks / rules.better;
        stay.places.removeIf(place -> place != stay.here && place.worn <= 0);
        stay.here.worn += ticks * times * (isStuffy(rules, stay) ? rules.faster : 1);
        if (rules.comes <= 0 || stay.here.worn < rules.comes) return false;
        if (!isUsed(rules, x, y, z)) used.add(new Place(x, y, z));
        // It is over with this place, so the next time is not as far away
        stay.here.worn = rules.again();
        return true;
    }

    private static boolean isStuffy(Rules rules, Stay stay) {
        return rules.roofed > 0 && stay.roofed >= rules.roofed;
    }

    private Place place(Rules rules, Stay stay, double x, double y, double z) {
        Place closest = null;
        for (Place place : stay.places) {
            double off = place.off(x, y, z);
            if (off <= rules.around / 2 && (closest == null || off < closest.off(x, y, z))) closest = place;
        }
        if (closest != null) return closest;
        Place fresh = new Place(x, y, z);
        if (isUsed(rules, x, y, z)) fresh.worn = rules.again();
        stay.places.add(fresh);
        return fresh;
    }

    /** Has somebody already been there for too long? */
    boolean isUsed(Rules rules, double x, double y, double z) {
        return used.stream().anyMatch(place -> place.off(x, y, z) <= rules.around);
    }

    /** How far the veins have grown around somebody, from 0 for none to 1 when it is about to come. */
    double veins(Rules rules, UUID who) {
        Stay stay = stays.get(who);
        if (stay == null || rules.veins <= 0 || stay.here.worn < rules.veins) return 0;
        // The first ones are there at once
        return Math.clamp((stay.here.worn - rules.veins) / Math.max(1, rules.comes - rules.veins), 0.01, 1);
    }

    /** For how long somebody has been where they are, in ticks. That goes faster when they have been under a roof for long. */
    double worn(UUID who) {
        Stay stay = stays.get(who);
        return stay == null ? 0 : stay.here.worn;
    }

    /** Whoever has been in one place for longer than all the others, or null when nobody has been anywhere for long. @param least in ticks */
    UUID longest(Collection<UUID> of, int least) {
        UUID longest = null;
        double most = least;
        for (UUID who : of) {
            Stay stay = stays.get(who);
            if (stay == null || stay.here.worn < most) continue;
            most = stay.here.worn;
            longest = who;
        }
        return longest;
    }
}
