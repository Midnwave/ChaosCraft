package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.SunFace.Look;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the sun has against each player. It sees when somebody mends what it has burned or puts something new
 * in its way, and the more they do that the angrier it gets: it burns their blocks faster, hits harder and
 * comes more often. Its eye opens and looks at them, and it strikes back at once now and then. It calms down
 * again, but never forgets all of it. What is done while clouds hide it, it does not see.
 *
 * <p>What it does about it also counts what it has against who stays in one place for too long, see {@link Siege}.
 */
final class Grudge {
    static final double FULL = 100;
    /** What it never forgets is no more than this. */
    private static final double MOST_KEPT = 70;
    /** So many ticks its eye stays on someone who has mended something. */
    private static final int GLANCE = 34;
    /** At least so many ticks between two times it strikes back at the same player. */
    private static final int STRIKES_AGAIN = 160;
    private static final int LOOK_EVERY = 10, BLINK_EVERY = 110, BLINK = 6;
    /** At full anger the time between two attacks is this much shorter. */
    private static final double HURRY = 0.6;

    /** How it feels about one player. */
    static final class Anger {
        private double points;
        private double kept;
        private int glance;
        private boolean told, strikes;
        private int struck = -STRIKES_AGAIN;

        /**
         * They did it again.
         *
         * @param keeps this share of it is never forgotten
         * @return whether it has had enough for now: at every quarter, and each time once it is full
         */
        boolean add(double more, double keeps) {
            int before = quarter();
            points = Math.min(FULL, points + more);
            kept = Math.min(MOST_KEPT, kept + more * keeps);
            return more > 0 && (quarter() > before || points >= FULL);
        }

        void calm(double less) {
            points = Math.max(Math.min(points, kept), points - less);
        }

        double points() {
            return points;
        }

        /** 0 to 1. */
        double share() {
            return points / FULL;
        }

        /** 0 to 4. */
        int quarter() {
            return (int) (points / (FULL / 4));
        }
    }

    /** What its face shows to someone it feels this way about. */
    static Look look(double share, int glance, int age) {
        if (glance > 0) return glance > GLANCE - 4 || glance < 5 ? Look.EYE_NARROW : Look.EYE_OPEN;
        if (share < 0.5) return Look.SUN;
        if (age % BLINK_EVERY < BLINK) return Look.EYE_SHUT;
        return share < 0.75 ? Look.EYE_NARROW : share < 1 ? Look.EYE_HALF : Look.EYE_OPEN;
    }

    private final DaybreakMode mode;
    private final DaybreakConfig config;
    /** Also of those who are away for a moment: coming back does not help. */
    private final Map<UUID, Anger> all = new HashMap<>();
    private int age;

    Grudge(DaybreakMode mode) {
        this.mode = mode;
        this.config = mode.getSunConfig();
    }

    /** Somebody has repaired a block. */
    void mended(Player player, Location block) {
        if (!sees()) return;
        blame(player, config.number(SunSetting.ANGER_REPAIR));
        Anger anger = of(player);
        if (anger == null) return;
        if (anger.glance == 0) player.playSound(player, Sound.ENTITY_WARDEN_TENDRIL_CLICKS, SoundCategory.HOSTILE, 1f, 0.5f);
        anger.glance = GLANCE;
        gaze(block, anger.share());
        if (anger.told) return;
        anger.told = true;
        mode.tip(player, "The sun saw that. Each repair makes it angrier with you. Behind clouds it sees nothing.");
    }

    /** Somebody has put a new block in its way. */
    void built(Player player) {
        if (sees()) blame(player, config.number(SunSetting.ANGER_BLOCK));
    }

    private boolean sees() {
        return config.on(SunSetting.ANGER) && mode.strength() > 0;
    }

    /** Whoever is with them is to blame as well, but only half as much. */
    private void blame(Player player, double points) {
        double reach = config.number(SunSetting.ANGER_NEAR);
        for (Player one : mode.targets()) {
            boolean self = one.getUniqueId().equals(player.getUniqueId());
            if (!self && one.getLocation().distanceSquared(player.getLocation()) > reach * reach) continue;
            Anger anger = all.computeIfAbsent(one.getUniqueId(), id -> new Anger());
            if (anger.add(self ? points : points / 2, config.number(SunSetting.ANGER_KEEPS))) anger.strikes = true;
        }
    }

    private Anger of(Player player) {
        return config.on(SunSetting.ANGER) ? all.get(player.getUniqueId()) : null;
    }

    /** One tick. */
    void tick(List<Player> targets, Vector way) {
        age++;
        double calmer = FULL / Math.max(1, config.ticks(SunSetting.ANGER_FADES));
        for (Anger anger : all.values()) {
            anger.calm(calmer);
            if (anger.glance > 0) anger.glance--;
        }
        for (Player player : targets) {
            Anger anger = of(player);
            if (anger != null && anger.strikes) strike(player, anger);
            double mood = mood(player);
            // It points at who stays in one place from the beginning, so that everybody can see where it aims
            if ((mood >= 0.5 || mode.siege().share(player) > 0) && age % LOOK_EVERY == 0 && mode.strength() > 0) {
                gaze(player.getLocation().add(0, 1, 0), way, mood);
            }
            // Its heart beats faster the angrier it is
            if (mood >= 0.25 && age % (int) (54 - 36 * mood) == 0) {
                player.playSound(player, Sound.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, (float) (0.4 + mood), 0.6f);
            }
        }
    }

    private void strike(Player player, Anger anger) {
        anger.strikes = false;
        if (!config.on(SunSetting.ANGER_STRIKES) || age - anger.struck < STRIKES_AGAIN || !mode.director().strike(player, false)) return;
        anger.struck = age;
        anger.glance = GLANCE;
        player.playSound(player, anger.share() >= 1 ? Sound.ENTITY_WARDEN_ROAR : Sound.ENTITY_WARDEN_ANGRY, SoundCategory.HOSTILE, 1.4f, 0.5f);
    }

    private void gaze(Location at, double share) {
        gaze(at, mode.way(), share);
    }

    /** A thin line of light to what it looks at, from gold to a deep red. */
    private static void gaze(Location at, Vector way, double share) {
        var dust = new Particle.DustOptions(Color.fromRGB(255, (int) (190 - 165 * share), (int) (60 - 50 * share)), (float) (1.3 + share));
        for (int i = 1; i < 30; i += 2) {
            at.getWorld().spawnParticle(Particle.DUST, at.getX() + way.getX() * i, at.getY() + way.getY() * i, at.getZ() + way.getZ() * i,
                    1, 0.04, 0.04, 0.04, 0, dust, true);
        }
    }

    // ---- What it does about it ----

    /** How angry it is with someone for what they mend and build, 0 to 1. */
    double share(Player player) {
        Anger anger = of(player);
        return anger == null ? 0 : anger.share();
    }

    /** The worse of what it has against someone, 0 to 1. */
    double mood(Player player) {
        return Math.max(share(player), mode.siege().share(player));
    }

    /** How much faster blocks near someone burn. */
    double burns(Player player) {
        return both(player, SunSetting.ANGER_SPEED, SunSetting.CAMP_SPEED);
    }

    /** What both come to together, each {@code n} times as much at its worst. */
    private double both(Player player, SunSetting anger, SunSetting stay) {
        return 1 + share(player) * (config.number(anger) - 1) + mode.siege().share(player) * (config.number(stay) - 1);
    }

    /** How much harder its heat and its attacks hit someone. */
    double hits(Player player) {
        return both(player, SunSetting.ANGER_DAMAGE, SunSetting.CAMP_DAMAGE);
    }

    /** So many more attacks go on at once around someone. */
    int more(Player player) {
        return (int) (share(player) * config.whole(SunSetting.ANGER_ATTACKS) + 1e-9)
                + (int) (mode.siege().share(player) * config.whole(SunSetting.CAMP_ATTACKS) + 1e-9);
    }

    /** What is left of the time between two attacks. */
    double pause(Player player) {
        return 1 - HURRY * mood(player);
    }

    // ---- What it looks like ----

    Look look(Player player) {
        Anger anger = of(player);
        return look(mood(player), anger == null ? 0 : anger.glance, age);
    }

    /** It swells, and throbs with its heart. */
    double size(Player player) {
        double share = mood(player);
        return share == 0 ? 1 : 1 + 0.35 * share + 0.08 * share * Math.sin(age * (0.12 + 0.22 * share));
    }
}
