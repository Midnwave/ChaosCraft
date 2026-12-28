package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.daybreak.SunHeat.Shade;
import net.minecraft.core.BlockPos;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Glowing seeds that take root on your roof. Each one grows, eats the block under it and sows the next. Chop them off. */
final class EmberSeeds extends SunAttack {
    private static final int LOOK_EVERY = 5;

    private static final class Seed {
        /** The block it sits on. */
        private int x, y, z;
        private double size = 0.15;
        private final BlockDisplay bulb, bud;
        private final Interaction handle;
        private int hits;

        private Seed(int x, int y, int z, BlockDisplay bulb, BlockDisplay bud, Interaction handle) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.bulb = bulb;
            this.bud = bud;
            this.handle = handle;
        }
    }

    private final List<Seed> seeds = new ArrayList<>();
    private int sown;

    EmberSeeds(DaybreakMode mode) {
        super(mode, "ember_seeds", "They grow on the roof and eat it. Go out and hit each one before it is big.", 45);
        hurts(8, 18);
        config.defineOption("seeds", 5, 1, 30, "How many seeds");
        config.defineOption("most", 12, 1, 60, "At most this many at once, with those they sow");
        config.defineOption("grow-seconds", 11, 1, 120, "Until one has eaten its block (seconds)");
        config.defineOption("hits", 1, 1, 20, "Hits to chop one off");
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
            for (Seed seed : List.copyOf(seeds)) grow(seed);
        }
        if (sown >= whole("seeds") && seeds.isEmpty()) finish();
    }

    private void sow(Location near) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Vector way = way();
        for (int attempt = 0; attempt < 6; attempt++) {
            Shade shade = mode.heat().shade(near.getX() + random.nextDouble(-3.5, 3.5), near.getY(),
                    near.getZ() + random.nextDouble(-3.5, 3.5), way);
            if (shade == null) continue;
            // Up to where there is room on top of it
            int y = shade.y();
            while (y < shade.y() + 6 && mode.land().at(shade.x(), y + 1, shade.z()) != null) y++;
            if (plant(shade.x(), y, shade.z())) {
                Location at = spot(shade.x(), y, shade.z());
                line(at, at.clone().add(way.clone().multiply(8)), FIRE, 1, 0.6);
                return;
            }
        }
    }

    private boolean plant(int x, int y, int z) {
        if (seeds.size() >= whole("most") || seeds.stream().anyMatch(seed -> seed.x == x && seed.y == y && seed.z == z)) return false;
        var under = mode.land().at(x, y, z);
        if (under == null || under.keeps() || under.seconds() == Double.POSITIVE_INFINITY) return false;
        Location at = spot(x, y, z);
        seeds.add(new Seed(x, y, z, show(at, Material.MAGMA_BLOCK, bulb(0.15), 4), show(at, Material.SHROOMLIGHT, bud(0.15), 4),
                handle(at.clone(), 0.9, 1)));
        play(at, Sound.ITEM_FIRECHARGE_USE, 0.8, 1.4);
        return true;
    }

    private Location spot(int x, int y, int z) {
        return new Location(world(), x + 0.5, y + 1, z + 0.5);
    }

    private static org.bukkit.util.Transformation bulb(double size) {
        return rod(new Vector(0, 1, 0), -0.05, 0.75 * size, 0.85 * size);
    }

    private static org.bukkit.util.Transformation bud(double size) {
        return rod(new Vector(0, 1, 0), 0.7 * size, 0.3 * size, 0.4 * size);
    }

    private void grow(Seed seed) {
        Location at = spot(seed.x, seed.y, seed.z);
        if (mode.land().at(seed.x, seed.y, seed.z) == null) {
            sink(seed);
            return;
        }
        seed.size = Math.min(1, seed.size + 0.85 * LOOK_EVERY / Math.max(1, speedTicks()));
        reshape(seed.bulb, bulb(seed.size), LOOK_EVERY + 1);
        reshape(seed.bud, bud(seed.size), LOOK_EVERY + 1);
        if (ThreadLocalRandom.current().nextInt(3) == 0) {
            world().spawnParticle(Particle.FLAME, at.add(0, 0.6 * seed.size, 0), 2, 0.25, 0.15, 0.25, 0.01);
        }
        if (seed.size < 1) return;
        // It has eaten what it stood on, whatever that was made of
        play(at, Sound.ENTITY_STRIDER_EAT, 1.2, 0.6);
        if (!mode.land().burn(new BlockPos(seed.x, seed.y, seed.z))) {
            wither(seed);
            seeds.remove(seed);
            return;
        }
        world().spawnParticle(Particle.WHITE_ASH, at, 20, 0.4, 0.3, 0.4, 0);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int[] side = sides[random.nextInt(4)];
        plant(seed.x + side[0], seed.y, seed.z + side[1]);
        sink(seed);
    }

    private double speedTicks() {
        return get("grow-seconds") * 20 / speed(1);
    }

    /** Down onto what is under it, or into the room. */
    private void sink(Seed seed) {
        int y = seed.y - 1, fell = 0;
        while (fell < 20 && mode.land().at(seed.x, y, seed.z) == null) {
            y--;
            fell++;
        }
        if (fell == 0) {
            seed.y = y;
            seed.size = 0.4;
            Location at = spot(seed.x, y, seed.z);
            seed.bulb.teleport(at);
            seed.bud.teleport(at);
            seed.handle.teleport(at);
            return;
        }
        seeds.remove(seed);
        remove(seed);
        Location at = spot(seed.x, y, seed.z).add(0, 0.4, 0);
        world().spawnParticle(Particle.FLAME, at, 40, 0.8, 0.5, 0.8, 0.04);
        play(at, Sound.ENTITY_GENERIC_EXPLODE, 0.8, 1.5);
        for (Player player : players()) {
            if (middle(player).distance(at) > 2.8) continue;
            hurt(player, "let the embers grow");
            heat(player, 20);
        }
    }

    private void wither(Seed seed) {
        Location at = spot(seed.x, seed.y, seed.z).add(0, 0.4, 0);
        world().spawnParticle(Particle.LARGE_SMOKE, at, 6, 0.2, 0.2, 0.2, 0.01);
        remove(seed);
    }

    private void remove(Seed seed) {
        drop(seed.bulb);
        drop(seed.bud);
        drop(seed.handle);
    }

    @Override
    boolean touched(Player player, Entity entity) {
        for (Iterator<Seed> all = seeds.iterator(); all.hasNext(); ) {
            Seed seed = all.next();
            if (!entity.equals(seed.handle)) continue;
            Location at = spot(seed.x, seed.y, seed.z).add(0, 0.4, 0);
            play(at, Sound.BLOCK_NETHER_WART_BREAK, 1.2, 0.8);
            world().spawnParticle(Particle.BLOCK, at, 18, 0.3, 0.3, 0.3, 0, Material.MAGMA_BLOCK.createBlockData());
            if (++seed.hits >= whole("hits")) {
                all.remove();
                wither(seed);
            }
            return true;
        }
        return false;
    }
}
