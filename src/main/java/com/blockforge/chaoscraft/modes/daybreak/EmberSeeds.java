package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.daybreak.SunHeat.Shade;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Sparks that settle in the roof. The block one sits in cracks more and more until it breaks; then the
 * spark goes on into the next one and leaves another beside it. Hit the block to knock it out.
 */
final class EmberSeeds extends SunAttack {
    private static final int LOOK_EVERY = 5;

    private static final class Seed {
        /** The block it sits in. */
        private int x, y, z;
        /** How far that block was cracked when it was last looked at, 0 to 9, or -1. */
        private int stage = -1;
        private int hits;

        private Seed(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private boolean in(int x, int y, int z) {
            return this.x == x && this.y == y && this.z == z;
        }
    }

    private final List<Seed> seeds = new ArrayList<>();
    private int sown;

    EmberSeeds(DaybreakMode mode) {
        super(mode, "ember_seeds", "Sparks sit in the roof and crack it. Go out and hit those blocks, or repair them from inside.", 45);
        hurts(8, 18);
        config.defineOption("seeds", 5, 1, 30, "How many sparks");
        config.defineOption("most", 12, 1, 60, "At most this many at once, with those they leave behind");
        config.defineOption("grow-seconds", 11, 1, 120, "Until the block one sits in has cracked and breaks (seconds)");
        config.defineOption("hits", 1, 1, 20, "Hits on the block to knock one out");
        config.defineOption("seconds", 45, 5, 110, "They die by themselves after (seconds)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new EmberSeeds(mode);
    }

    @Override
    boolean possible(Player target) {
        Location at = middle(target);
        return mode.heat().shade(at.getX(), at.getY(), at.getZ(), way()) != null;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target != null) play(target.getLocation(), Sound.BLOCK_FIRE_AMBIENT, 2, 0.6);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        // They come down one after another
        if (sown < whole("seeds") && ticks % 6 == 0) {
            sown++;
            sow(middle(target));
        }
        if (ticks > get("seconds") * 20) {
            for (Seed seed : seeds) wither(seed);
            finish();
            return;
        }
        if (ticks % LOOK_EVERY == 0) {
            for (Seed seed : List.copyOf(seeds)) crack(seed);
        }
        if (sown >= whole("seeds") && seeds.isEmpty()) finish();
    }

    private void sow(Location near) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Vector way = way();
        for (int attempt = 0; attempt < 6; attempt++) {
            Shade shade = mode.heat().shade(near.getX() + random.nextDouble(-3.5, 3.5), near.getY(),
                    near.getZ() + random.nextDouble(-3.5, 3.5), way);
            if (shade == null || !settle(shade.x(), shade.y(), shade.z())) continue;
            Location at = spot(shade.x(), shade.y(), shade.z());
            line(at, at.clone().add(way.clone().multiply(8)), FIRE, 1, 0.6);
            return;
        }
    }

    private boolean settle(int x, int y, int z) {
        if (seeds.size() >= whole("most") || seeds.stream().anyMatch(seed -> seed.in(x, y, z))) return false;
        if (!canCrack(x, y, z)) return false;
        seeds.add(new Seed(x, y, z));
        play(spot(x, y, z), Sound.ITEM_FIRECHARGE_USE, 0.8, 1.4);
        return true;
    }

    /** The middle of the top of a block. */
    private Location spot(int x, int y, int z) {
        return new Location(world(), x + 0.5, y + 1, z + 0.5);
    }

    private void crack(Seed seed) {
        var map = mode.heat().map();
        if (mode.land().at(seed.x, seed.y, seed.z) != null) {
            int stage = map.stage(seed.x, seed.y, seed.z);
            // As good as new: somebody has repaired it or put another one there
            if (stage < 0 && seed.stage > 0) {
                seeds.remove(seed);
                wither(seed);
                return;
            }
            seed.stage = stage;
            map.heat(seed.x, seed.y, seed.z, LOOK_EVERY / Math.max(1, get("grow-seconds") * 20 / speed(1)));
            Location at = spot(seed.x, seed.y, seed.z);
            if (ThreadLocalRandom.current().nextInt(2) == 0) world().spawnParticle(Particle.SMALL_FLAME, at, 2, 0.25, 0.05, 0.25, 0.005);
            if (ThreadLocalRandom.current().nextInt(8) == 0) {
                play(at, world().getBlockData(seed.x, seed.y, seed.z).getSoundGroup().getHitSound(), 0.7, 0.6);
            }
            if (mode.land().at(seed.x, seed.y, seed.z) != null) return;
        }
        // Broken. One more beside it, and this one goes on downwards
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int[] side = sides[ThreadLocalRandom.current().nextInt(4)];
        settle(seed.x + side[0], seed.y, seed.z + side[1]);
        sink(seed);
    }

    /** Into the block under it, or down into the room. */
    private void sink(Seed seed) {
        int y = seed.y - 1, fell = 0;
        while (fell < 20 && mode.land().at(seed.x, y, seed.z) == null) {
            y--;
            fell++;
        }
        if (fell == 0 && canCrack(seed.x, y, seed.z)) {
            seed.y = y;
            seed.stage = -1;
            return;
        }
        seeds.remove(seed);
        Location at = spot(seed.x, y, seed.z).add(0, 0.4, 0);
        world().spawnParticle(Particle.FLAME, at, 40, 0.8, 0.5, 0.8, 0.04);
        play(at, Sound.ENTITY_GENERIC_EXPLODE, 0.8, 1.5);
        for (Player player : players()) {
            if (middle(player).distance(at) > 2.8 || !reaches(at, middle(player))) continue;
            hurt(player, "let the sparks in");
            heat(player, 20);
        }
    }

    private void wither(Seed seed) {
        world().spawnParticle(Particle.LARGE_SMOKE, spot(seed.x, seed.y, seed.z).add(0, 0.2, 0), 6, 0.2, 0.2, 0.2, 0.01);
    }

    @Override
    boolean struck(Player player, int x, int y, int z) {
        for (Iterator<Seed> all = seeds.iterator(); all.hasNext(); ) {
            Seed seed = all.next();
            if (!seed.in(x, y, z)) continue;
            Location at = spot(x, y, z);
            play(at, Sound.BLOCK_FIRE_EXTINGUISH, 0.9, 1.4);
            world().spawnParticle(Particle.LAVA, at, 5, 0.3, 0.1, 0.3, 0);
            if (++seed.hits >= whole("hits")) {
                all.remove();
                wither(seed);
            }
            return true;
        }
        return false;
    }
}