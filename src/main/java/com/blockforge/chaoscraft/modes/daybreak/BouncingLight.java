package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Light that goes round corners. Every shiny block the sun is on throws it further, to people and to other
 * shiny blocks, and shards of mirror float around the shelter and look for a way in. Take the shiny block
 * away or cover it, close the gap, or go out and smash the shards.
 */
final class BouncingLight extends SunAttack {
    private static final int SCAN = 8, MOST_BLOCKS = 6;
    private static final int LOOK_EVERY = 5, SCAN_EVERY = 40;
    /** This long in the light before it burns. */
    private static final int CHARGE = 20;

    /** Something that throws the light on. */
    private static final class Mirror {
        private Location at;
        private boolean lit;
        /** Where the light comes from when it is not the sun. */
        private Mirror from;

        // Only for a shard
        private BlockDisplay plate;
        private Interaction handle;
        private Location goal;
        private int hits;
    }

    private final Map<BlockState, Boolean> shiny = new IdentityHashMap<>();
    private final List<Mirror> blocks = new ArrayList<>(), shards = new ArrayList<>();
    private final Map<UUID, Integer> charge = new HashMap<>();

    BouncingLight(DaybreakMode mode) {
        super(mode, "bouncing_light", "Light bounces off iron, gold, copper and glass. Cover the shiny block, close the gap, or smash the shards.", 45);
        hurts(5, 11);
        config.defineOption("seconds", 16, 3, 120, "How long it lasts (seconds)");
        config.defineOption("shards", 2, 0, 8, "Shards of mirror that look for a way in");
        config.defineOption("shard-hits", 3, 1, 50, "Hits to smash a shard");
        config.defineOption("reach", 16, 4, 40, "How far the light goes from one shiny thing (blocks)");
        config.defineOption("heat", 14, 0, 100, "Heat for who it is on, once a second (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new BouncingLight(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        play(target.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.6, 0.8);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < whole("shards"); i++) {
            Mirror shard = new Mirror();
            Vector out = way().multiply(14).add(new Vector(0, 3, random.nextDouble(-6, 6)));
            shard.at = middle(target).add(out);
            shard.goal = shard.at.clone();
            shard.plate = show(shard.at, Material.IRON_BLOCK, plate(new Vector(0, 1, 0), 0.01), 3);
            shard.handle = handle(shard.at.clone().subtract(0, 0.8, 0), 1.7, 1.7);
            shards.add(shard);
        }
    }

    private static Transformation plate(Vector facing, double size) {
        Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), facing.toVector3f().normalize());
        Vector3f scale = new Vector3f((float) size, (float) size, (float) (size * 0.08));
        return new Transformation(turn.transform(new Vector3f(scale).mul(-0.5f)), turn, scale, new Quaternionf());
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        if (ticks >= get("seconds") * 20) {
            for (Mirror shard : shards) sparkle(shard.at);
            finish();
            return;
        }
        if (ticks % SCAN_EVERY == 1) scan(target);
        for (Mirror shard : shards) hover(shard, target, ticks);
        if (ticks % LOOK_EVERY == 0) shine(ticks);
    }

    // ---- What is shiny ----

    private boolean isShiny(BlockState state) {
        return shiny.computeIfAbsent(state, s -> {
            String name = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
            if (name.contains("ore") || name.contains("raw") || name.contains("tinted") || name.contains("oxidized")) return false;
            return name.contains("glass") || name.startsWith("iron_block") || name.startsWith("iron_door")
                    || name.startsWith("iron_trapdoor") || name.startsWith("gold_block") || name.contains("copper")
                    || name.equals("diamond_block") || name.equals("emerald_block") || name.equals("netherite_block");
        });
    }

    /** Finds the shiny blocks around, the nearest first. */
    private void scan(Player target) {
        blocks.clear();
        Location at = target.getLocation();
        int bx = at.getBlockX(), by = at.getBlockY(), bz = at.getBlockZ();
        List<int[]> found = new ArrayList<>();
        for (int x = -SCAN; x <= SCAN; x++) {
            for (int z = -SCAN; z <= SCAN; z++) {
                for (int y = -4; y <= 6; y++) {
                    BlockState state = mode.land().state(bx + x, by + y, bz + z);
                    if (state != null && !state.isAir() && isShiny(state)) found.add(new int[]{bx + x, by + y, bz + z, x * x + y * y + z * z});
                }
            }
        }
        found.sort(Comparator.comparingInt(spot -> spot[3]));
        for (int[] spot : found.subList(0, Math.min(MOST_BLOCKS, found.size()))) {
            Mirror mirror = new Mirror();
            mirror.at = new Location(world(), spot[0] + 0.5, spot[1] + 0.5, spot[2] + 0.5);
            blocks.add(mirror);
        }
    }

    // ---- The shards ----

    private void hover(Mirror shard, Player target, int ticks) {
        // Every now and then it goes where it can see someone, if there is such a place
        if (ticks % 40 == 1 || shard.at.distanceSquared(shard.goal) < 0.3) seek(shard, target);
        Vector step = shard.goal.toVector().subtract(shard.at.toVector());
        double most = speed(0.32);
        if (step.length() > most) step.normalize().multiply(most);
        shard.at.add(step);
        if (ticks % 2 == 0) {
            shard.plate.teleport(shard.at);
            shard.handle.teleport(shard.at.clone().subtract(0, 0.8, 0));
        }
        if (ticks % 10 == 0) {
            Vector facing = middle(target).toVector().subtract(shard.at.toVector());
            reshape(shard.plate, plate(facing, 1.5 - 0.3 * shard.hits / Math.max(1, whole("shard-hits"))), 10);
        }
        if (ticks % 6 == 0) world().spawnParticle(Particle.END_ROD, shard.at, 1, 0.4, 0.4, 0.4, 0.01);
    }

    private void seek(Mirror shard, Player target) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location middle = middle(target), fallback = null;
        double first = random.nextDouble(2 * Math.PI);
        for (int i = 0; i < 24; i++) {
            double angle = first + i * Math.PI / 6 + (i >= 12 ? 0.26 : 0), away = i % 2 == 0 ? 6 : 10;
            Location spot = middle.clone().add(Math.cos(angle) * away, i % 3 * 1.8, Math.sin(angle) * away);
            if (!spot.isChunkLoaded() || !spot.getBlock().isPassable()) continue;
            Vector way = way();
            if (mode.heat().light(spot.getX(), spot.getY(), spot.getZ(), way, 1) <= 0) continue;
            fallback = spot;
            if (clear(spot, middle)) {
                shard.goal = spot;
                return;
            }
        }
        if (fallback != null) shard.goal = fallback;
    }

    @Override
    boolean touched(Player player, Entity entity) {
        for (Iterator<Mirror> all = shards.iterator(); all.hasNext(); ) {
            Mirror shard = all.next();
            if (!entity.equals(shard.handle)) continue;
            shard.hits++;
            play(shard.at, Sound.BLOCK_GLASS_HIT, 1.2, 1.2);
            if (shard.hits >= whole("shard-hits")) {
                all.remove();
                sparkle(shard.at);
                drop(shard.plate);
                drop(shard.handle);
            }
            return true;
        }
        return false;
    }

    private void sparkle(Location at) {
        play(at, Sound.BLOCK_GLASS_BREAK, 1.4, 1.1);
        world().spawnParticle(Particle.BLOCK, at, 40, 0.4, 0.4, 0.4, 0, Material.GLASS.createBlockData());
        world().spawnParticle(Particle.END_ROD, at, 12, 0.3, 0.3, 0.3, 0.08);
    }

    // ---- The light ----

    private void shine(int ticks) {
        List<Mirror> mirrors = new ArrayList<>(shards);
        mirrors.addAll(blocks);
        Vector way = way();
        for (Mirror mirror : mirrors) {
            // Its sunny side; a shard is lit when nothing is in front of it
            Location side = mirror.at.clone().add(way.clone().multiply(mirror.plate == null ? 0.9 : 0.2));
            mirror.from = null;
            mirror.lit = mode.heat().light(side.getX(), side.getY(), side.getZ(), way, 1) > 0;
        }
        double reach = get("reach");
        for (Mirror mirror : blocks) {
            if (mirror.lit) continue;
            for (Mirror other : mirrors) {
                if (other == mirror || !other.lit || other.from != null || other.at.distance(mirror.at) > reach
                        || !sees(other, mirror.at, true)) continue;
                mirror.from = other;
                mirror.lit = true;
                break;
            }
        }
        for (Player player : players()) {
            Location middle = middle(player);
            Mirror on = null;
            for (Mirror mirror : mirrors) {
                if (!mirror.lit || mirror.at.distance(middle) > reach || !sees(mirror, middle, false)) continue;
                on = mirror;
                break;
            }
            if (on == null) {
                charge.remove(player.getUniqueId());
                continue;
            }
            int before = charge.merge(player.getUniqueId(), LOOK_EVERY, Integer::sum);
            boolean burns = before > CHARGE;
            // Thin and white at first, then it burns
            float thick = burns ? 1.1f : 0.6f;
            var color = burns ? GOLD : WHITE;
            line(on.at, middle, color, thick, 0.45);
            if (on.from != null) line(on.from.at, on.at, color, thick, 0.45);
            else if (on.plate == null) line(on.at.clone().add(way.clone().multiply(6)), on.at, color, thick, 0.45);
            if (before == LOOK_EVERY) play(middle, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.2, 1.7);
            if (!burns || before % 20 != 0) continue;
            hurt(player, "forgot that light goes round corners");
            heat(player, get("heat"));
            play(middle, Sound.ENTITY_PLAYER_HURT_ON_FIRE, 0.7, 1.4);
        }
    }

    /** Does the light of a mirror get there? The mirror itself is not in the way, nor is the block it goes to. */
    private boolean sees(Mirror mirror, Location to, boolean block) {
        Vector line = to.toVector().subtract(mirror.at.toVector());
        double far = line.length() - (block ? 0.9 : 0);
        double near = mirror.plate == null ? 0.9 : 0.1;
        if (far <= near) return true;
        line.normalize();
        RayTraceResult hit = block(mirror.at.clone().add(line.clone().multiply(near)), line, far - near);
        return hit == null;
    }
}
