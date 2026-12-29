package com.blockforge.chaoscraft.modes.daybreak;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;

/**
 * An attack that throws pieces of the sun: magma, fire charges and sparks. What they hit goes off, hurts
 * whoever is near and tears the land open: soft blocks break at once, hard ones crack.
 */
abstract class FireAttack extends SunAttack {
    /** Ticks after the end in which smoke and crumbs still come down. */
    private static final int LINGER = 22;
    private static final int GIVE_UP = 200;
    private static final int MOST_CRUMBS = 24;
    private static final double CRUMB_FALLS = 0.055;

    /** What something that flies is made of. */
    protected enum Kind {
        /** A glowing lump of rock with a bright heart. */
        MAGMA,
        /** A ball of fire that always faces whoever looks. */
        CHARGE,
        /** Only fire in the air, for those that come in great numbers. */
        SPARK
    }

    /** Something that flies. Its picture only follows: where it is and what it hits is worked out here. */
    protected final class Shot {
        final Kind kind;
        double size;
        Location at;
        /** How far it goes each tick. */
        Vector way = new Vector();
        /** How much faster it falls each tick. */
        double falls;
        int age;
        /** It flies through blocks, until it has got to a player. */
        boolean ghost;
        /** Where it will come down, shown on the ground until then; or null. */
        Location mark;
        private final List<Display> looks = new ArrayList<>(2);

        private Shot(Kind kind, double size, Location at) {
            this.kind = kind;
            this.size = size;
            this.at = at.clone();
            switch (kind) {
                case MAGMA -> {
                    looks.add(show(at, Material.MAGMA_BLOCK, cube(size, new Quaternionf()), 2));
                    looks.add(show(at, Material.SHROOMLIGHT, cube(size * 0.82, new Quaternionf().rotateXYZ(0.8f, 0.6f, 0)), 2));
                }
                case CHARGE -> looks.add(charge(at, size));
                case SPARK -> {
                    // Nothing but particles
                }
            }
        }

        void aim(Location to, double ticks) {
            way = to.toVector().subtract(at.toVector()).multiply(1 / Math.max(1, ticks));
        }

        /** Throws it in a bow so that it is there after so many ticks. */
        void lob(Location to, double ticks, double falls) {
            this.falls = falls;
            aim(to, ticks);
            way.setY(way.getY() + falls * (ticks - 1) / 2);
        }

        void remove() {
            looks.forEach(FireAttack.this::drop);
            looks.clear();
        }
    }

    /** What something ran into. Without a block and a player it has only burned out. */
    protected record Hit(Location at, Block block, BlockFace face, Player player) {}

    private static final class Crumb {
        private final BlockDisplay display;
        private final Location at;
        private final Vector way;
        private final Location to;
        private int left;

        private Crumb(BlockDisplay display, Location at, Vector way, Location to, int left) {
            this.display = display;
            this.at = at;
            this.way = way;
            this.to = to;
            this.left = left;
        }
    }

    protected final List<Shot> shots = new ArrayList<>();
    private final List<Crumb> crumbs = new ArrayList<>();
    private int closing = -1;

    protected FireAttack(DaybreakMode mode, String id, String howTo, int cooldownSeconds) {
        super(mode, id, howTo, cooldownSeconds);
    }

    /**
     * It goes off, and staff can say how badly.
     *
     * @param amount half hearts, or {@code percent} of health when staff pick that
     * @param reach  blocks from its middle
     * @param power  what it does to blocks in its middle, in seconds of full sun
     */
    protected final void blasts(double amount, double percent, double reach, double power) {
        hurts(amount, percent);
        config.defineOption("blast", reach, 0.5, 24, "How far a blast reaches (blocks from its middle)");
        config.defineOption("power", power, 0, 2000, "What a blast does to blocks, in seconds of full sun at once (the block table says how many each lasts)");
        config.defineOption("heat", 15, 0, 100, "Heat for who is hit (full at 100)");
    }

    // ---- Its course ----

    @Override
    protected final void onTick(int ticks) {
        moveCrumbs();
        if (closing > 0) {
            closing--;
        } else if (closing == 0) {
            finish();
        } else {
            run(ticks);
        }
    }

    /** One tick, until it is {@link #over}. */
    protected abstract void run(int ticks);

    /** Nothing more comes, and it ends when the dust has settled. */
    protected final void over() {
        closing = LINGER;
        shots.forEach(Shot::remove);
        shots.clear();
    }

    protected static double random(double from, double to) {
        return ThreadLocalRandom.current().nextDouble(from, to);
    }

    // ---- Places ----

    /** Somewhere towards the sun where things can come from, but never too low, so they come down on the land. */
    protected final Location sky(Location at, double far) {
        Vector way = way();
        way.setY(Math.max(0.75, way.getY())).normalize();
        for (double d = far; d > 14; d -= 6) {
            Location from = at.clone().add(way.clone().multiply(d));
            if (from.isChunkLoaded() && from.getBlock().isPassable()) return from;
        }
        return at.clone().add(way.multiply(14));
    }

    /** Free ground around someone, not much higher or lower than they are, or null. */
    protected final Location around(Player player, double least, double most) {
        Location near = player.getLocation();
        for (int i = 0; i < 12; i++) {
            double angle = random(0, 2 * Math.PI), far = random(least, most + 0.01);
            Location spot = ground(near.getX() + Math.cos(angle) * far, near.getZ() + Math.sin(angle) * far);
            if (spot != null && Math.abs(spot.getY() - near.getY()) < 14) return spot;
        }
        return null;
    }

    /** Like {@link #around}, but only where there is land and not something that was built. */
    protected final Location outside(Player player, double least, double most) {
        if (!wallsHold()) return around(player, least, most);
        for (int i = 0; i < 4; i++) {
            Location spot = around(player, least, most);
            if (spot != null && mode.land().natural(spot.getBlockX(), spot.getBlockY() - 1, spot.getBlockZ())) return spot;
        }
        return null;
    }

    /** The same place, or as far under it as it takes to be inside the land and not in a room or a wall; null where there is none. */
    protected final Location sunk(Location at) {
        if (!wallsHold()) return at;
        int x = at.getBlockX(), z = at.getBlockZ();
        for (int down = 0; down < 28; down++) {
            if (mode.land().natural(x, at.getBlockY() - down, z)) return down == 0 ? at : new Location(world(), at.getX(), at.getBlockY() - down + 0.5, at.getZ());
        }
        return null;
    }

    /** Where something that is after a player comes from: over the hole through which it can get in, or else out of the sun. */
    protected final Location entrance(Player player, double far) {
        List<Room.Cell> way = mode.room(player).way();
        if (way.size() < 2) return sky(middle(player), far);
        return middle(way.getFirst()).add(0, 14, 0);
    }

    private Location middle(Room.Cell cell) {
        return new Location(world(), cell.x() + 0.5, cell.y() + 0.5, cell.z() + 0.5);
    }

    /**
     * Where something that is after a player has to fly next: straight at them when nothing is in between, else to the
     * hole through which it can get in. When there is none it flies at what they hide behind.
     */
    protected final Vector towards(Location at, Player player) {
        Location goal = middle(player);
        if (!reaches(at, goal)) {
            List<Room.Cell> way = mode.room(player).way();
            for (int i = way.size() - 1; i >= Math.max(0, way.size() - 80); i--) {
                Location next = middle(way.get(i));
                if (!clear(at, next)) continue;
                goal = next;
                break;
            }
        }
        return goal.toVector().subtract(at.toVector());
    }

    protected static double flat(Location one, Location other) {
        return Math.hypot(one.getX() - other.getX(), one.getZ() - other.getZ());
    }

    // ---- Things that fly ----

    protected final Shot shot(Kind kind, double size, Location at) {
        Shot shot = new Shot(kind, size, at);
        shots.add(shot);
        return shot;
    }

    /** One from the sky that is there after so many ticks, with its place marked on the ground. */
    protected final Shot falling(Kind kind, double size, Location to, double ticks) {
        Shot shot = shot(kind, size, sky(to, 46));
        // A little too far, so it is sure to run into the ground
        shot.aim(to.clone().subtract(0, 0.6, 0), ticks);
        shot.mark = to;
        return shot;
    }

    /** Moves all of them. Those that ran into something are gone and handed over. */
    protected final void fly(BiConsumer<Shot, Hit> landed) {
        for (Shot shot : List.copyOf(shots)) {
            Hit hit = shots.contains(shot) ? step(shot) : null;
            if (hit == null) continue;
            shot.remove();
            shots.remove(shot);
            landed.accept(shot, hit);
        }
    }

    /** Moves one of them by a tick. @return what it ran into, or null */
    protected final Hit step(Shot shot) {
        double speed = shot.way.length();
        if (++shot.age > GIVE_UP || !shot.at.clone().add(shot.way).isChunkLoaded()) return new Hit(shot.at, null, null, null);
        if (speed > 1e-4) {
            RayTraceResult hit = shot.ghost ? null : block(shot.at, shot.way, speed);
            double until = hit == null ? speed : hit.getHitPosition().distance(shot.at.toVector());
            Player met = null;
            for (Player player : players()) {
                double along = meets(shot, player, speed);
                if (along < 0 || along > until) continue;
                met = player;
                until = along;
            }
            if (met != null || hit != null) {
                // A little before it, so the blast is on this side of the wall
                Location there = shot.at.clone().add(shot.way.clone().multiply(Math.max(0, until - 0.25) / speed));
                return met != null ? new Hit(there, null, null, met) : new Hit(there, hit.getHitBlock(), hit.getHitBlockFace(), null);
            }
        }
        shot.way.setY(shot.way.getY() - shot.falls);
        move(shot, shot.at.clone().add(shot.way));
        return null;
    }

    private double meets(Shot shot, Player player, double speed) {
        Vector to = middle(player).toVector().subtract(shot.at.toVector());
        double along = to.dot(shot.way) / speed;
        if (along < 0 || along > speed) return -1;
        return to.subtract(shot.way.clone().multiply(along / speed)).length() <= 0.65 + shot.size / 2 ? along : -1;
    }

    /** Puts one somewhere, with its trail behind it. */
    protected final void move(Shot shot, Location to) {
        Location was = shot.at;
        shot.at = to;
        for (Display look : shot.looks) look.teleport(to);
        double wide = shot.size * 0.3;
        switch (shot.kind) {
            case MAGMA -> {
                if (shot.age % 4 == 0) {
                    float turned = shot.age * 0.16f;
                    reshape((BlockDisplay) shot.looks.get(0), cube(shot.size, new Quaternionf().rotateXYZ(turned, turned * 0.6f, turned * 0.3f)), 4);
                    reshape((BlockDisplay) shot.looks.get(1), cube(shot.size * 0.82, new Quaternionf().rotateXYZ(0.8f - turned * 0.5f, 0.6f + turned, 0)), 4);
                }
                world().spawnParticle(Particle.FLAME, was, 2 + (int) shot.size, wide, wide, wide, 0.02);
                if (shot.age % 2 == 0) world().spawnParticle(Particle.LARGE_SMOKE, was, 1 + (int) (shot.size / 2), wide, wide, wide, 0.01);
                if (shot.age % 3 == 0) world().spawnParticle(Particle.LAVA, was, 1, wide, wide, wide, 0);
            }
            case CHARGE -> {
                world().spawnParticle(Particle.FLAME, was, 2, wide, wide, wide, 0.01);
                if (shot.age % 2 == 0) world().spawnParticle(Particle.SMOKE, was, 2, wide, wide, wide, 0.01);
            }
            case SPARK -> {
                world().spawnParticle(Particle.FLAME, to, 2, 0.05, 0.05, 0.05, 0.005);
                world().spawnParticle(Particle.DUST, to, 1, 0, 0, 0, 0, new Particle.DustOptions(GOLD, 1.6f), true);
            }
        }
        if (shot.mark != null && shot.age % 4 == 0) ring(shot.mark, get("blast"), shot.age % 8 == 0 ? FIRE : GOLD, 1.3f);
    }

    private ItemDisplay charge(Location at, double size) {
        ItemDisplay display = at.getWorld().spawn(at, ItemDisplay.class, shown -> {
            shown.setItemStack(new ItemStack(Material.FIRE_CHARGE));
            shown.setBillboard(Display.Billboard.CENTER);
            shown.setBrightness(new Display.Brightness(15, 15));
            shown.setTransformation(wide(size));
            shown.setTeleportDuration(2);
            shown.setViewRange(3);
            shown.setPersistent(false);
            shown.addScoreboardTag("chaoscraft_display");
            shown.addScoreboardTag("cc:" + DaybreakMode.NAME);
        });
        spawnedEntities.add(display);
        return display;
    }

    private static Transformation wide(double size) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f((float) size), new Quaternionf());
    }

    /** Makes a ball of fire bigger or smaller. A lump of magma follows its size by itself. */
    protected static void grow(FireAttack.Shot shot, double size) {
        shot.size = size;
        if (shot.kind != Kind.CHARGE) return;
        Display look = shot.looks.getFirst();
        look.setInterpolationDelay(0);
        look.setInterpolationDuration(4);
        look.setTransformation(wide(size));
    }

    /** Arrows, snowballs and the like that players shot at something. They are used up. @return how many */
    protected final int arrows(Location at, double reach) {
        int count = 0;
        for (Projectile thrown : world().getNearbyEntitiesByType(Projectile.class, at, reach)) {
            if (!(thrown.getShooter() instanceof Player)) continue;
            thrown.remove();
            count++;
        }
        return count;
    }

    /** Words that float in the air. */
    protected final TextDisplay sign(Location at, String words) {
        TextDisplay sign = at.getWorld().spawn(at, TextDisplay.class, shown -> {
            shown.text(words(words));
            shown.setBillboard(Display.Billboard.CENTER);
            shown.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            shown.setShadowed(true);
            shown.setBrightness(new Display.Brightness(15, 15));
            shown.setTransformation(wide(2.4));
            shown.setPersistent(false);
            shown.addScoreboardTag("chaoscraft_display");
            shown.addScoreboardTag("cc:" + DaybreakMode.NAME);
        });
        spawnedEntities.add(sign);
        return sign;
    }

    protected static Component words(String words) {
        return Component.text(words, TextColor.color(0xFFC94A));
    }

    // ---- Going off ----

    protected final void blast(Location at, String death) {
        blast(at, 1, death);
    }

    /** It goes off: hurts whoever is near and not behind something, and breaks the land. @param size against the settings */
    protected final void blast(Location at, double size, String death) {
        double reach = get("blast") * size;
        for (Player player : players()) {
            double far = middle(player).distance(at);
            if (far > reach || !clear(at, middle(player))) continue;
            hurt(player, 1 - 0.5 * far / reach, death);
            heat(player, get("heat"));
        }
        burst(at, reach);
        crumbs(at, (int) Math.clamp(reach * 1.4, 1, 9), 0.2 + reach * 0.035);
        dig(at, reach, get("power") * size);
    }

    /** What a blast looks and sounds like. */
    protected final void burst(Location at, double reach) {
        double size = Math.min(reach, 9), wide = size * 0.35;
        world().spawnParticle(reach > 3.4 ? Particle.EXPLOSION_EMITTER : Particle.EXPLOSION, at, reach > 3.4 ? 1 : 2, 0.3, 0.3, 0.3, 0, null, true);
        world().spawnParticle(Particle.FLAME, at, (int) (size * 9), wide, wide, wide, 0.09);
        world().spawnParticle(Particle.LAVA, at, (int) (size * 3), wide, wide / 2, wide, 0);
        world().spawnParticle(Particle.LARGE_SMOKE, at, (int) (size * 5), wide, wide, wide, 0.05);
        play(at, Sound.ENTITY_GENERIC_EXPLODE, Math.min(4, 0.7 + reach * 0.4), Math.max(0.5, 1.25 - reach * 0.09));
        if (reach > 3.4) play(at, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 2, 0.6);
    }

    /**
     * Breaks what is around a place, most of all in the middle. Hard blocks only crack, and give way the next time. What
     * is behind a block that still stands is not touched.
     */
    protected final void dig(Location at, double reach, double power) {
        if (power <= 0) return;
        Land land = mode.land();
        if (!wallsHold()) {
            digAll(at, reach, power);
            return;
        }
        int x0 = at.getBlockX(), y0 = at.getBlockY(), z0 = at.getBlockZ();
        if (land.at(x0, y0, z0) != null && !isInside(at)) {
            // It is in the free part of half a block, so it goes on from the side it is nearest to
            double dx = at.getX() - x0 - 0.5, dy = at.getY() - y0 - 0.5, dz = at.getZ() - z0 - 0.5;
            if (Math.abs(dy) >= Math.max(Math.abs(dx), Math.abs(dz))) y0 += dy > 0 ? 1 : -1;
            else if (Math.abs(dx) >= Math.abs(dz)) x0 += dx > 0 ? 1 : -1;
            else z0 += dz > 0 ? 1 : -1;
        }
        BlastWave.spread(x0, y0, z0, at.getX(), at.getY(), at.getZ(), reach, new BlastWave.Target() {
            @Override
            public boolean free(int x, int y, int z) {
                return land.at(x, y, z) == null;
            }

            @Override
            public boolean hit(int x, int y, int z, double far) {
                // A ragged edge looks torn and not cut
                if (far < random(0.8, 1.02)) melt(x, y, z, power * (1 - 0.7 * far));
                return land.at(x, y, z) == null;
            }
        });
    }

    /** The same without a look at what is in between. */
    private void digAll(Location at, double reach, double power) {
        int wide = (int) Math.ceil(reach), mx = at.getBlockX(), my = at.getBlockY(), mz = at.getBlockZ();
        for (int x = mx - wide; x <= mx + wide; x++) {
            for (int y = my - wide; y <= my + wide; y++) {
                for (int z = mz - wide; z <= mz + wide; z++) {
                    double dx = x + 0.5 - at.getX(), dy = y + 0.5 - at.getY(), dz = z + 0.5 - at.getZ();
                    double far = Math.sqrt(dx * dx + dy * dy + dz * dz) / reach;
                    if (far < random(0.8, 1.02)) melt(x, y, z, power * (1 - 0.7 * far));
                }
            }
        }
    }

    /** Is this place in the solid part of the block that is there? */
    private static boolean isInside(Location at) {
        double x = at.getX() - at.getBlockX(), y = at.getY() - at.getBlockY(), z = at.getZ() - at.getBlockZ();
        return at.getBlock().getCollisionShape().getBoundingBoxes().stream().anyMatch(box -> box.contains(x, y, z));
    }

    /** Burns one block for so many seconds of full sun at once. @return whether there was one */
    protected final boolean melt(int x, int y, int z, double seconds) {
        var stuff = mode.land().at(x, y, z);
        if (stuff == null || stuff.seconds() == Double.POSITIVE_INFINITY) return false;
        mode.heat().map().heat(x, y, z, seconds / Math.max(0.1, stuff.seconds()));
        return true;
    }

    /** Leaves some of the land around a place glowing, where it can be seen from there. What players built is not turned to magma. */
    protected final void glow(Location at, double reach, double share) {
        Land land = mode.land();
        BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
        Location eye = at.clone().add(0, 0.4, 0);
        int wide = (int) Math.ceil(reach), mx = at.getBlockX(), my = at.getBlockY(), mz = at.getBlockZ();
        for (int x = mx - wide; x <= mx + wide; x++) {
            for (int z = mz - wide; z <= mz + wide; z++) {
                if (Math.hypot(x - mx, z - mz) > reach || Math.random() > share) continue;
                for (int y = my + 2; y > my - wide - 3; y--) {
                    if (land.at(x, y, z) == null) continue;
                    if (canCrack(x, y, z) && !land.built(x, y, z) && reaches(eye, new Location(world(), x + 0.5, y + 1.05, z + 0.5))) {
                        land.set(new BlockPos(x, y, z), magma, Land.Tell.BLOCK);
                    }
                    break;
                }
            }
        }
    }

    // ---- Pieces of the land ----

    /** Throws up pieces of what is on the ground here. */
    protected final void crumbs(Location at, int many, double force) {
        for (int i = 0; i < many && crumbs.size() < MOST_CRUMBS; i++) {
            Vector way = new Vector(random(-1, 1), random(0.9, 1.8), random(-1, 1)).multiply(force);
            crumb(at.clone().add(way.getX(), 0.3, way.getZ()), stuffAt(at), way, null, 16 + (int) random(0, 12));
        }
    }

    /** Lets a piece of a block fly somewhere. */
    protected final void pulled(Block from, Location to, int ticks) {
        if (crumbs.size() >= MOST_CRUMBS) return;
        Location at = from.getLocation().add(0.5, 0.5, 0.5);
        crumb(at, from.getBlockData(), to.toVector().subtract(at.toVector()).multiply(1.0 / ticks), to, ticks);
    }

    private void crumb(Location at, BlockData of, Vector way, Location to, int ticks) {
        BlockDisplay display = show(at, Material.MAGMA_BLOCK, cube(random(0.3, 0.7), new Quaternionf().rotateXYZ((float) random(0, 3), (float) random(0, 3), 0)), 2);
        display.setBlock(of);
        display.setBrightness(null);
        crumbs.add(new Crumb(display, at.clone(), way, to, ticks));
    }

    /** What the ground is made of here, or magma where there is none. */
    private BlockData stuffAt(Location at) {
        for (int down = 0; down < 4; down++) {
            BlockData there = world().getBlockData(at.getBlockX(), at.getBlockY() - down, at.getBlockZ());
            if (there.getMaterial().isOccluding()) return there;
        }
        return Material.MAGMA_BLOCK.createBlockData();
    }

    private void moveCrumbs() {
        for (Iterator<Crumb> all = crumbs.iterator(); all.hasNext(); ) {
            Crumb crumb = all.next();
            if (crumb.left-- <= 0) {
                drop(crumb.display);
                all.remove();
                continue;
            }
            crumb.at.add(crumb.way);
            if (crumb.to == null) crumb.way.setY(crumb.way.getY() - CRUMB_FALLS);
            crumb.display.teleport(crumb.at);
        }
    }
}
