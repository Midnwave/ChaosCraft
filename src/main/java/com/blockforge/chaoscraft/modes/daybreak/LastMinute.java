package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Stuff;
import com.blockforge.chaoscraft.modes.daybreak.SunFace.Look;
import net.minecraft.core.BlockPos;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The end of a round. The sky turns red and the sun opens into an eye; then it burns through the weakest
 * wall of every shelter, the lava climbs, rockets rain without a break, everything goes silent, and one
 * last flash burns whoever it can see.
 */
final class LastMinute {

    /** What happens, and how far into it that begins. */
    enum Part {
        BEFORE(-1), EYE(0), WALLS(10 / 60.0), LAVA(20 / 60.0), ROCKETS(30 / 60.0), SILENCE(50 / 60.0), FLASH(55 / 60.0);

        final double from;

        Part(double from) {
            this.from = from;
        }

        /** @param share how much of the last minute is over; less than 0 before it begins */
        static Part at(double share) {
            Part now = BEFORE;
            for (Part part : values()) {
                if (part != BEFORE && share >= part.from) now = part;
            }
            return now;
        }
    }

    /** Ticks the eye takes to open. */
    private static final int OPENS = 50;
    private static final int BURN_EVERY = 10;
    /** How far a wall is looked for, and how thick it may be. */
    private static final int WALL_REACH = 9;
    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}};

    /** A wall that is burning: the middle of someone inside, and the way out through it. */
    private record Wall(int x, int y, int z, int[] side, int layers) {}

    private final DaybreakMode mode;
    private final DaybreakConfig config;
    private final List<Wall> walls = new ArrayList<>();
    private Part part = Part.BEFORE;
    private int age;
    private int blinkAt = 120;

    LastMinute(DaybreakMode mode) {
        this.mode = mode;
        this.config = mode.getSunConfig();
    }

    Part part() {
        return part;
    }

    /** What the sun looks like now. */
    Look look() {
        if (part == Part.BEFORE) return Look.SUN;
        if (part == Part.SILENCE) return Look.EYE_SHUT;
        if (part == Part.FLASH) return Look.EYE_OPEN;
        if (age < OPENS) return age < 15 ? Look.EYE_SHUT : age < 30 ? Look.EYE_NARROW : Look.EYE_HALF;
        int into = age - blinkAt;
        return into < 0 || into >= 9 ? Look.EYE_OPEN : into < 3 || into >= 6 ? Look.EYE_HALF : Look.EYE_SHUT;
    }

    /** How much bigger the sun is than it would be. */
    double size() {
        return switch (part) {
            case BEFORE -> 1;
            case FLASH -> 2.6;
            case SILENCE -> 1.1;
            default -> 1.25 + 0.35 * Math.min(1, age / 600.0) + 0.04 * Math.sin(age * 0.35);
        };
    }

    /** How strong the sun is, from what it would be at this time of day. */
    double strength(double usual) {
        return switch (part) {
            case BEFORE -> usual;
            case SILENCE -> 0;
            default -> Math.max(usual, config.number(SunSetting.LAST_STRENGTH));
        };
    }

    /** How many blocks under the ground the lava is. */
    int lavaBelow(double share) {
        int usual = config.whole(SunSetting.LAVA_BELOW), last = Math.min(usual, config.whole(SunSetting.LAST_LAVA));
        if (part.ordinal() < Part.LAVA.ordinal()) return usual;
        double risen = Math.min(1, (share - Part.LAVA.from) / (Part.ROCKETS.from - Part.LAVA.from));
        return (int) Math.round(usual + (last - usual) * risen);
    }

    /**
     * One tick.
     *
     * @param share how much of the last minute is over, less than 0 before it
     */
    void tick(double share, List<Player> targets, int length) {
        Part now = Part.at(share);
        if (now != part) {
            // Its colors, also when the timer was cut so short that the first part never came
            boolean red = (part == Part.BEFORE) != (now == Part.BEFORE);
            part = now;
            if (red) mode.plugin().getModeManager().refreshLook(mode);
            begin(targets);
        }
        if (part == Part.BEFORE) return;
        age++;
        if (age > blinkAt + 9) blinkAt = age + 70 + (int) (Math.random() * 90);
        if (part != Part.SILENCE) {
            // A heart that beats faster and faster
            int beat = Math.max(8, 26 - (int) (18 * share));
            if (age % beat == 0) all(player -> sound(player, Sound.ENTITY_WARDEN_HEARTBEAT, 1.2f, (float) (0.7 + 0.5 * share)));
            if (age % 4 == 0) {
                all(player -> player.spawnParticle(Particle.ASH, player.getEyeLocation(), 25, 10, 5, 10, 0));
            }
        }
        if (!walls.isEmpty() && age % BURN_EVERY == 0) burnWalls();
        if (part == Part.ROCKETS && age % 20 == 0 && config.on(SunSetting.ATTACKS)) {
            int left = (int) ((Part.SILENCE.from - share) * length);
            mode.director().rain(targets, config.whole(SunSetting.LAST_ROCKETS), left);
        }
    }

    private void begin(List<Player> targets) {
        switch (part) {
            case BEFORE -> {
                // Somebody gave the round more time
                age = 0;
                blinkAt = 120;
                walls.clear();
                mode.clouds().flee(1);
            }
            case EYE -> all(player -> {
                sound(player, Sound.ENTITY_WITHER_SPAWN, 0.7f, 0.5f);
                sound(player, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1f, 0.5f);
            });
            case WALLS -> {
                if (!config.on(SunSetting.LAST_WALLS)) return;
                for (Player player : targets) {
                    Wall wall = weakest(player.getLocation());
                    // People in one room share a wall
                    if (wall != null && walls.stream().noneMatch(other -> other.side == wall.side
                            && Math.abs(other.x - wall.x) + Math.abs(other.y - wall.y) + Math.abs(other.z - wall.z) < 4)) walls.add(wall);
                }
                all(player -> sound(player, Sound.ENTITY_BLAZE_SHOOT, 1.2f, 0.5f));
            }
            case LAVA -> all(player -> sound(player, Sound.BLOCK_LAVA_POP, 2f, 0.5f));
            case ROCKETS -> {
                mode.clouds().flee(config.number(SunSetting.LAST_CLOUDS));
                all(player -> sound(player, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST_FAR, 2f, 0.6f));
            }
            case SILENCE -> {
                walls.clear();
                mode.director().end();
                all(player -> sound(player, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 0.5f));
            }
            case FLASH -> flash(targets);
        }
    }

    private void flash(List<Player> targets) {
        Vector way = mode.way();
        all(player -> {
            player.spawnParticle(Particle.FLASH, player.getEyeLocation().add(way.clone().multiply(9)), 6, 0, 2, 3, 0,
                    Color.fromRGB(0xFFE2C0));
            sound(player, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.4f, 0.5f);
            sound(player, Sound.ENTITY_BLAZE_SHOOT, 1.4f, 0.5f);
        });
        double damage = config.number(SunSetting.LAST_FLASH) * Difficulty.flatDamage(DaybreakMode.NAME);
        for (Player player : targets) {
            Location at = player.getLocation().add(0, 1, 0);
            double light = mode.heat().light(at.getX(), at.getY(), at.getZ(), way, config.number(SunSetting.GLASS_SHARE));
            if (light <= 0 || damage <= 0) continue;
            mode.meter().add(player, 100);
            player.getWorld().spawnParticle(Particle.FLAME, at, 60, 0.4, 0.8, 0.4, 0.08);
            mode.plugin().getChaosDamage().hurtFlat(player, damage * light, config.number(SunSetting.BURN_ARMOR),
                    "looked into the eye of the sun");
        }
    }

    private void all(java.util.function.Consumer<Player> what) {
        mode.players().forEach(what);
    }

    private static void sound(Player player, Sound sound, float volume, float pitch) {
        player.playSound(player, sound, SoundCategory.HOSTILE, volume, pitch);
    }

    // ---- The weakest wall ----

    /**
     * How long a wall lasts, from the inside to where there is nothing more behind it.
     *
     * @param blocks what is at each step away from the inside, null for air
     * @param layers gets the number of blocks in it
     * @return its seconds, or -1 when it cannot be burned through or there is none
     */
    static double lasts(IntFunction<Stuff> blocks, int[] layers) {
        double seconds = 0;
        int count = 0, open = 0;
        for (int i = 1; i <= WALL_REACH; i++) {
            Stuff stuff = blocks.apply(i);
            if (stuff == null) {
                // Two blocks of air behind it are the outside, or the next room
                if (count > 0 && ++open == 2) break;
                continue;
            }
            if (stuff.keeps() || stuff.seconds() == Double.POSITIVE_INFINITY) return -1;
            open = 0;
            count++;
            seconds += stuff.seconds();
        }
        layers[0] = count;
        return count == 0 || open < 2 ? -1 : seconds;
    }

    private Wall weakest(Location feet) {
        int x = feet.getBlockX(), y = feet.getBlockY() + 1, z = feet.getBlockZ();
        Wall weakest = null;
        double least = Double.MAX_VALUE;
        for (int[] side : SIDES) {
            int[] layers = new int[1];
            double lasts = lasts(i -> mode.land().at(x + side[0] * i, y + side[1] * i, z + side[2] * i), layers);
            if (lasts < 0 || lasts >= least) continue;
            least = lasts;
            weakest = new Wall(x, y, z, side, layers[0]);
        }
        return weakest;
    }

    /** Burns a piece of 3 by 3 out of each of them, from the outside in. It can be repaired like anything else. */
    private void burnWalls() {
        double seconds = Math.max(1, config.number(SunSetting.LAST_WALL_SECONDS));
        for (Wall wall : walls) {
            double share = BURN_EVERY / 20.0 * wall.layers / seconds;
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    int x = wall.x + (wall.side[0] == 0 ? a : 0), z = wall.z + (wall.side[0] == 0 ? wall.side[2] == 0 ? b : 0 : a);
                    int y = wall.y + (wall.side[1] == 0 ? b : 0);
                    burnOutermost(wall, x, y, z, share);
                }
            }
        }
    }

    private void burnOutermost(Wall wall, int x, int y, int z, double share) {
        BlockPos hit = null;
        boolean before = false;
        for (int i = 1, open = 0; i <= WALL_REACH && open < 2; i++) {
            BlockPos at = new BlockPos(x + wall.side[0] * i, y + wall.side[1] * i, z + wall.side[2] * i);
            if (mode.land().at(at.getX(), at.getY(), at.getZ()) == null) {
                if (before) open++;
                continue;
            }
            before = true;
            open = 0;
            hit = at;
        }
        if (hit == null) return;
        mode.heat().map().heat(hit.getX(), hit.getY(), hit.getZ(), share);
        mode.land().world.spawnParticle(Particle.FLAME, hit.getX() + 0.5, hit.getY() + 0.5, hit.getZ() + 0.5, 3, 0.4, 0.4, 0.4, 0.01);
        if (Math.random() < 0.05) {
            mode.land().world.playSound(new Location(mode.land().world, hit.getX(), hit.getY(), hit.getZ()),
                    Sound.BLOCK_FURNACE_FIRE_CRACKLE, SoundCategory.BLOCKS, 1.5f, 0.7f);
        }
    }
}
