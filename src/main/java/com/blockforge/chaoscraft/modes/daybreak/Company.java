package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What people do to each other. Too many of them close together heat each other up. And who has been on fire
 * for too long is sick with the sun: they glow and heat everyone near them until they are cured, by a while
 * alone in the shade or by something to drink.
 */
final class Company {
    /** What a player does and how that is going, at every look. */
    static final class Member {
        private double x, y, z;
        private double burned;
        private double alone;
        private boolean sick;

        boolean sick() {
            return sick;
        }

        void at(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private double far(Member other) {
            double dx = x - other.x, dy = y - other.y, dz = z - other.z;
            return dx * dx + dy * dy + dz * dz;
        }

        /**
         * @param burning are they on fire
         * @param shade   are they alone and in the shade
         * @param enough  this many seconds on fire make them sick
         * @param rest    this many seconds alone in the shade cure them
         */
        void health(double seconds, boolean burning, boolean shade, double enough, double rest) {
            if (burning) {
                burned += seconds;
                alone = 0;
                if (burned >= enough) sick = true;
            } else if (sick) {
                alone = shade ? alone + seconds : 0;
                if (alone >= rest) cure();
            } else if (shade) {
                // A short burn is forgotten after a while
                burned = Math.max(0, burned - seconds / 4);
            }
        }

        void cure() {
            sick = false;
            burned = 0;
            alone = 0;
        }
    }

    /** What warms someone from the people around them, in points of heat a second. */
    static double warmth(Member me, Collection<Member> all, Rules rules) {
        double heat = 0;
        int close = 0;
        for (Member other : all) {
            double far = me.far(other);
            if (far <= rules.crowdReach * rules.crowdReach) close++;
            if (other != me && other.sick && far <= rules.sickReach * rules.sickReach) heat += rules.sickWarmth;
        }
        return heat + Math.max(0, close - rules.crowd) * rules.crowdWarmth;
    }

    /** Nobody within reach that a sick person would have to stay away from. */
    static boolean alone(Member me, Collection<Member> all, double reach) {
        return all.stream().noneMatch(other -> other != me && me.far(other) <= reach * reach);
    }

    /** @param crowd so many people together are fine */
    record Rules(int crowd, double crowdReach, double crowdWarmth, double sickReach, double sickWarmth) {
        static Rules of(DaybreakConfig config) {
            return new Rules(config.whole(SunSetting.CROWD_SIZE), config.number(SunSetting.CROWD_REACH),
                    config.on(SunSetting.CROWDS) ? config.number(SunSetting.CROWD_WARMTH) : 0,
                    config.number(SunSetting.SICK_REACH),
                    config.on(SunSetting.SICKNESS) ? config.number(SunSetting.SICK_WARMTH) : 0);
        }
    }

    private static final int EVERY = 10;

    private final DaybreakMode mode;
    private final DaybreakConfig config;
    private final Map<UUID, Member> members = new HashMap<>();
    private Rules rules;
    private int age;

    Company(DaybreakMode mode) {
        this.mode = mode;
        this.config = mode.getSunConfig();
        this.rules = Rules.of(config);
    }

    /** One tick. */
    void tick(List<Player> targets) {
        if (age++ % EVERY != 0) return;
        rules = Rules.of(config);
        for (UUID id : List.copyOf(members.keySet())) {
            if (targets.stream().anyMatch(player -> player.getUniqueId().equals(id))) continue;
            Player gone = org.bukkit.Bukkit.getPlayer(id);
            if (gone != null) leave(gone);
            else members.remove(id);
        }
        for (Player player : targets) {
            Location at = player.getLocation();
            members.computeIfAbsent(player.getUniqueId(), id -> new Member()).at(at.getX(), at.getY(), at.getZ());
        }
        double seconds = EVERY / 20.0;
        for (Player player : targets) {
            Member me = members.get(player.getUniqueId());
            health(player, me, seconds);
        }
    }

    private void health(Player player, Member me, double seconds) {
        boolean before = me.sick;
        if (config.on(SunSetting.SICKNESS)) {
            boolean shade = !mode.meter().inSun(player) && alone(me, members.values(), rules.sickReach);
            me.health(seconds, mode.meter().burning(player), shade, config.number(SunSetting.SICK_AFTER),
                    config.number(SunSetting.SICK_CURE));
        } else {
            me.cure();
        }
        if (me.sick != before) {
            player.setGlowing(me.sick);
            if (me.sick) {
                player.getWorld().playSound(player, Sound.ENTITY_BLAZE_AMBIENT, SoundCategory.PLAYERS, 1f, 0.6f);
                mode.tip(player, "Sun sickness: you heat everyone near you. Rest alone in the shade, or drink water or milk.");
            } else {
                healthy(player);
            }
        }
        if (me.sick) {
            player.getWorld().spawnParticle(Particle.SMALL_FLAME, player.getLocation().add(0, 1, 0), 4, 0.35, 0.6, 0.35, 0.01);
        }
    }

    private static void healthy(Player player) {
        player.getWorld().playSound(player, Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.6f, 1.2f);
        player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0.02);
    }

    double warmth(Player player) {
        Member me = members.get(player.getUniqueId());
        return me == null ? 0 : warmth(me, members.values(), rules);
    }

    boolean isSick(Player player) {
        Member me = members.get(player.getUniqueId());
        return me != null && me.sick;
    }

    /** They drank something. */
    void cure(Player player) {
        Member me = members.get(player.getUniqueId());
        if (me == null || !me.sick) return;
        me.cure();
        player.setGlowing(false);
        healthy(player);
    }

    /** They died or went away. */
    void leave(Player player) {
        Member me = members.remove(player.getUniqueId());
        if (me != null && me.sick) player.setGlowing(false);
    }

    void end() {
        for (UUID id : List.copyOf(members.keySet())) {
            Player player = org.bukkit.Bukkit.getPlayer(id);
            if (player != null) leave(player);
        }
        members.clear();
    }
}
