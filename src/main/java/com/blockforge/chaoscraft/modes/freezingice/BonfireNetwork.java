package com.blockforge.chaoscraft.modes.freezingice;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.display.DisplayBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * FreezingIce Bonfire Network: the campfires that keep frostbite off.
 *
 * <p>There are always a few alight. They are lit on open ground close to players, and anyone who is
 * too far from every fire gets one lit nearby. Each is a block display campfire: a ring of stones,
 * leaning logs, a lit campfire and flickering flames, with tall smoke and a light beam so it can be
 * found from far off and an orange ring showing how far the warmth reaches.
 *
 * <p>A fire burns for a set time and shrinks before it goes out, so players have to move on. It only
 * protects against frostbite, not against attacks.
 */
public class BonfireNetwork {

    /** Ticks between updates. */
    private static final int STEP = 4;
    /** How long before going out a fire starts to shrink. */
    private static final int DYING = 100;
    /** Fires are not lit closer together than this. */
    private static final double APART = 7;
    /** Blocks outside the warmth where the fog is still thinner. */
    private static final double GLOW = 8;

    private final ChaosCraftPlugin plugin;
    private final FreezingIceMode mode;
    private final FreezingIceConfig config;
    private final DisplayBuilder displayBuilder;
    private final Random random = new Random();

    private final List<Bonfire> active = new ArrayList<>();
    private long tickCounter = 0L;
    private long nextSpawnTick = 0L;
    /** True until the first fires are all alight: those are not spread out over time. */
    private boolean lighting = true;
    private BukkitTask task;

    public BonfireNetwork(ChaosCraftPlugin plugin, FreezingIceMode mode, FreezingIceConfig config) {
        this.plugin = plugin;
        this.mode = mode;
        this.config = config;
        this.displayBuilder = new DisplayBuilder(plugin, "freezingice");
    }

    // ========================
    // Lifecycle
    // ========================

    public void start() {
        if (task != null) return;
        tickCounter = 0L;
        nextSpawnTick = 0L;
        lighting = true;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, STEP, STEP);
        plugin.getLogger().info("[FreezingIce] BonfireNetwork started.");
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        active.forEach(this::cleanupBonfire);
        active.clear();
        plugin.getLogger().info("[FreezingIce] BonfireNetwork stopped.");
    }

    // ========================
    // Tick driver
    // ========================

    private void tick() {
        tickCounter += STEP;

        Iterator<Bonfire> it = active.iterator();
        while (it.hasNext()) {
            Bonfire b = it.next();
            if (tickCounter >= b.expireAtTick) {
                cleanupBonfire(b);
                it.remove();
            }
        }

        int min = Math.max(0, config.getBonfireMinCount());
        int max = Math.max(min, config.getBonfireMaxCount());
        List<Player> players = players();

        if (tickCounter >= nextSpawnTick) {
            Player stranded = furthestFromFire(players);
            boolean tooFar = stranded != null && distanceToFire(stranded.getLocation()) > config.getBonfireMaxWalk();
            if (tooFar && active.size() >= max) {
                retireUnused(players);
            }
            if (active.size() < min || tooFar && active.size() < max) {
                Bonfire lit = stranded != null ? spawnNear(stranded) : spawnBonfireRandom();
                if (lit != null && !lighting) {
                    nextSpawnTick = tickCounter + Math.max(0, config.getBonfireRespawnMinDelayTicks());
                }
            }
            if (active.size() >= min) lighting = false;
        }

        while (active.size() > max) cleanupBonfire(active.removeFirst());

        for (Bonfire b : active) {
            flicker(b);
            renderBonfireFx(b);
        }
    }

    private List<Player> players() {
        World world = mode.getIceWorld();
        if (world == null) return List.of();
        return world.getPlayers().stream()
                .filter(p -> !p.isDead() && p.getGameMode() != GameMode.SPECTATOR && !mode.isExempt(p))
                .toList();
    }

    /** Blocks along the ground to the nearest fire that is not about to go out. */
    private double distanceToFire(Location from) {
        double best = Double.MAX_VALUE;
        for (Bonfire b : active) {
            if (b.center.getWorld() != from.getWorld() || b.expireAtTick - tickCounter < DYING) continue;
            double dx = b.center.getX() - from.getX();
            double dz = b.center.getZ() - from.getZ();
            best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
        }
        return best;
    }

    private Player furthestFromFire(List<Player> players) {
        Player furthest = null;
        double far = -1;
        for (Player player : players) {
            double distance = distanceToFire(player.getLocation());
            if (distance > far) {
                far = distance;
                furthest = player;
            }
        }
        return furthest;
    }

    /** Puts out the fire that is furthest from everyone, if nobody is using it. */
    private void retireUnused(List<Player> players) {
        Bonfire unused = null;
        double far = config.getBonfireHeatRadius();
        for (Bonfire b : active) {
            double nearest = Double.MAX_VALUE;
            for (Player player : players) {
                if (player.getWorld() != b.center.getWorld()) continue;
                nearest = Math.min(nearest, player.getLocation().distance(b.center));
            }
            if (nearest > far) {
                far = nearest;
                unused = b;
            }
        }
        if (unused != null) {
            cleanupBonfire(unused);
            active.remove(unused);
        }
    }

    // ========================
    // Where a fire goes
    // ========================

    /** Lights one on open ground a short walk from this player. */
    private Bonfire spawnNear(Player player) {
        Location at = player.getLocation();
        double reach = Math.max(3, config.getBonfireNearDistance());
        for (int tries = 0; tries < 24; tries++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = reach * (0.6 + random.nextDouble() * 0.8);
            Location spot = openGround(at.getWorld(), at.getX() + Math.cos(angle) * distance,
                    at.getZ() + Math.sin(angle) * distance, at.getBlockY());
            if (spot != null && inArena(spot) && clearOfFires(spot)) return light(spot);
        }
        return spawnBonfireRandom();
    }

    /**
     * Lights one somewhere in the arena.
     *
     * @return null when there is no world or no open ground
     */
    public Bonfire spawnBonfireRandom() {
        Location middle = mode.getArenaCenter();
        if (middle == null || middle.getWorld() == null) {
            World world = mode.getIceWorld();
            if (world == null) return null;
            middle = world.getSpawnLocation();
        }
        double radius = Math.max(1.0, config.getArenaRadius());
        for (int tries = 0; tries < 30; tries++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = Math.sqrt(random.nextDouble()) * radius;
            Location spot = openGround(middle.getWorld(), middle.getX() + Math.cos(angle) * distance,
                    middle.getZ() + Math.sin(angle) * distance, middle.getBlockY());
            if (spot != null && clearOfFires(spot)) return light(spot);
        }
        return null;
    }

    /** Lights one at this spot, on the nearest open ground under or over it. */
    public Bonfire spawnBonfire(Location at) {
        if (at == null || at.getWorld() == null) return null;
        Location spot = openGround(at.getWorld(), at.getX(), at.getZ(), at.getBlockY());
        return spot == null ? null : light(spot);
    }

    /** The top of a floor with room to stand, close to the given height; null if there is none. */
    private static Location openGround(World world, double x, double z, int near) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        for (int y = near + 5; y >= near - 10; y--) {
            Block floor = world.getBlockAt(bx, y, bz);
            if (!floor.getType().isSolid() || floor.getType().name().endsWith("_LEAVES")) continue;
            Block feet = floor.getRelative(0, 1, 0);
            Block head = floor.getRelative(0, 2, 0);
            if (feet.isPassable() && !feet.isLiquid() && head.isPassable() && !head.isLiquid()) {
                return new Location(world, bx + 0.5, y + 1, bz + 0.5);
            }
        }
        return null;
    }

    private boolean inArena(Location spot) {
        Location middle = mode.getArenaCenter();
        if (middle == null || middle.getWorld() != spot.getWorld()) return true;
        double dx = spot.getX() - middle.getX();
        double dz = spot.getZ() - middle.getZ();
        double radius = Math.max(1, config.getArenaRadius());
        return dx * dx + dz * dz <= radius * radius;
    }

    private boolean clearOfFires(Location spot) {
        for (Bonfire b : active) {
            if (b.center.getWorld() == spot.getWorld() && b.center.distanceSquared(spot) < APART * APART) return false;
        }
        return true;
    }

    // ========================
    // Heat radius check
    // ========================

    /** Whether this player is inside the warmth of any fire. */
    public boolean isPlayerNearBonfire(Player p) {
        if (p == null) return false;
        Location at = p.getLocation();
        double heat = Math.max(0.1, config.getBonfireHeatRadius());
        for (Bonfire b : active) {
            if (b.center.getWorld() != at.getWorld()) continue;
            double dx = b.center.getX() - at.getX();
            double dz = b.center.getZ() - at.getZ();
            if (dx * dx + dz * dz <= heat * heat && Math.abs(at.getY() - b.center.getY()) <= 4) return true;
        }
        return false;
    }

    /** How close this is to a fire: 1 inside its warmth, fading to 0 a few steps outside of it. */
    public double warmth(Location at) {
        double heat = Math.max(0.1, config.getBonfireHeatRadius());
        return Math.max(0, Math.min(1, 1 - (distanceToFire(at) - heat) / GLOW));
    }

    /** Read-only snapshot of active bonfires. */
    public List<Bonfire> getActive() {
        return Collections.unmodifiableList(new ArrayList<>(active));
    }

    // ========================
    // The campfire itself
    // ========================

    private Bonfire light(Location floor) {
        Bonfire b = new Bonfire();
        b.center = floor;
        b.expireAtTick = tickCounter + Math.max(20L, config.getBonfireLifetimeTicks());

        // Scorched ground
        for (int i = 0; i < 2; i++) {
            part(b, Material.BLACKSTONE, 0, 0.03f + i * 0.004f, 0, 2.7f, 0.06f, 2.7f,
                    new Quaternionf().rotateY((float) (i * Math.PI / 4)));
        }
        // Ring of stones
        Material[] stones = {Material.COBBLESTONE, Material.STONE, Material.ANDESITE};
        for (int i = 0; i < 11; i++) {
            float a = (float) (Math.PI * 2 * i / 11);
            float size = 0.42f + random.nextFloat() * 0.18f;
            part(b, stones[random.nextInt(stones.length)], (float) Math.cos(a) * 1.5f, size * 0.35f,
                    (float) Math.sin(a) * 1.5f, size, size * 0.75f, size + 0.08f,
                    new Quaternionf().rotateY(-a + random.nextFloat() * 0.5f));
        }
        part(b, Material.MAGMA_BLOCK, 0, 0.12f, 0, 1.1f, 0.14f, 1.1f, new Quaternionf());
        // The fire itself
        BlockData burning = Bukkit.createBlockData("minecraft:campfire[lit=true]");
        part(b, burning, 0, 0.85f, 0, 1.7f, 1.7f, 1.7f, new Quaternionf());
        // Logs leaning in over it
        for (int i = 0; i < 4; i++) {
            float a = (float) (Math.PI / 4 + Math.PI / 2 * i);
            float lean = 0.6f;
            Vector3f up = new Vector3f((float) (-Math.cos(a) * Math.sin(lean)), (float) Math.cos(lean),
                    (float) (-Math.sin(a) * Math.sin(lean)));
            part(b, Material.SPRUCE_LOG, (float) Math.cos(a) * 0.68f, 0.8f, (float) Math.sin(a) * 0.68f,
                    0.24f, 1.9f, 0.24f, new Quaternionf().rotationTo(new Vector3f(0, 1, 0), up));
        }
        // Flames: these move
        flame(b, Material.SHROOMLIGHT, 1.05f, 0.55f);
        flame(b, Material.ORANGE_STAINED_GLASS, 1.25f, 0.85f);
        flame(b, Material.YELLOW_STAINED_GLASS, 1.85f, 0.48f);
        flame(b, Material.ORANGE_STAINED_GLASS, 2.35f, 0.26f);

        // An outline on the glowing heart, so a fire behind a wall can still be found
        BlockDisplay heart = b.flames.getFirst().display;
        heart.setGlowing(true);
        heart.setGlowColorOverride(Color.fromRGB(0xFF, 0x9A, 0x20));

        floor.getWorld().playSound(floor, Sound.ITEM_FIRECHARGE_USE, 0.9f, 0.8f);
        active.add(b);
        return b;
    }

    private BlockDisplay part(Bonfire b, Material material, float x, float y, float z, float sx, float sy,
                              float sz, Quaternionf turn) {
        return part(b, material.createBlockData(), x, y, z, sx, sy, sz, turn);
    }

    private BlockDisplay part(Bonfire b, BlockData data, float x, float y, float z, float sx, float sy, float sz,
                              Quaternionf turn) {
        BlockDisplay display = displayBuilder.spawnBlock(b.center, data).entity();
        display.setViewRange(2f);
        display.setTransformation(boxed(x, y, z, sx, sy, sz, turn));
        b.displays.add(display);
        return display;
    }

    private void flame(Bonfire b, Material material, float height, float size) {
        BlockDisplay display = part(b, material, 0, height, 0, size, size, size,
                new Quaternionf().rotateY((float) (Math.PI / 4)));
        b.flames.add(new Flame(display, height, size));
    }

    /** A box of this size with its middle at (x, y, z) from the fire. */
    private static Transformation boxed(float x, float y, float z, float sx, float sy, float sz, Quaternionf turn) {
        Vector3f corner = turn.transform(new Vector3f(sx / 2, sy / 2, sz / 2));
        return new Transformation(new Vector3f(x - corner.x, y - corner.y, z - corner.z),
                new Quaternionf(turn), new Vector3f(sx, sy, sz), new Quaternionf());
    }

    private void flicker(Bonfire b) {
        float left = Math.min(1f, (b.expireAtTick - tickCounter) / (float) DYING);
        float strength = 0.35f + 0.65f * Math.max(0, left);
        for (int i = 0; i < b.flames.size(); i++) {
            Flame flame = b.flames.get(i);
            if (!flame.display.isValid()) continue;
            float size = flame.size * strength * (0.8f + random.nextFloat() * 0.4f);
            float sway = 0.06f * i;
            Quaternionf turn = new Quaternionf()
                    .rotateY((float) (tickCounter * 0.07 * (i % 2 == 0 ? 1 : -1) + i))
                    .rotateX(0.5f).rotateZ(0.5f);
            flame.display.setInterpolationDelay(0);
            flame.display.setInterpolationDuration(STEP);
            flame.display.setTransformation(boxed((random.nextFloat() - 0.5f) * sway * 2,
                    flame.height * (0.6f + 0.4f * strength), (random.nextFloat() - 0.5f) * sway * 2,
                    size, size * 1.25f, size, turn));
        }
    }

    private void renderBonfireFx(Bonfire b) {
        World w = b.center.getWorld();
        double density = Math.max(0.1, config.getBonfireParticleDensity());
        Location core = b.center.clone().add(0, 1.2, 0);

        w.spawnParticle(Particle.FLAME, core, (int) Math.round(5 * density), 0.35, 0.3, 0.35, 0.02);
        if (random.nextInt(3) == 0) w.spawnParticle(Particle.LAVA, core, 1, 0.2, 0.1, 0.2, 0);
        // Count 0 makes the offsets a direction: a tall column of smoke to walk toward
        if (tickCounter % 8 == 0) {
            w.spawnParticle(Particle.CAMPFIRE_SIGNAL_SMOKE, b.center.clone().add(0, 2.4, 0), 0,
                    0, 1, 0, 0.09, null, true);
        }

        int beam = Math.max(0, config.getBonfireBeamHeight());
        if (beam > 0 && tickCounter % 8 == 0) {
            for (int i = 0; i < 14; i++) {
                w.spawnParticle(Particle.END_ROD, b.center.clone().add(0, 3 + i * (beam / 14.0), 0),
                        1, 0.03, 0.2, 0.03, 0.0, null, true);
            }
        }

        // The ring the warmth reaches to
        if (tickCounter % 8 == 0) {
            double heat = Math.max(0.1, config.getBonfireHeatRadius());
            Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0xFF, 0xA0, 0x30), 1.5f);
            int points = (int) Math.max(24, heat * 8);
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2.0 * i / points + tickCounter * 0.004;
                w.spawnParticle(Particle.DUST, b.center.clone().add(Math.cos(a) * heat, 0.25, Math.sin(a) * heat),
                        1, 0, 0, 0, 0, dust);
            }
        }

        if (tickCounter % 16 == 0) {
            w.playSound(b.center, Sound.BLOCK_CAMPFIRE_CRACKLE, 1.2f, 0.8f + random.nextFloat() * 0.4f);
        }
    }

    // ========================
    // Cleanup
    // ========================

    private void cleanupBonfire(Bonfire b) {
        b.center.getWorld().playSound(b.center, Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 0.9f);
        b.displays.forEach(display -> {
            if (display.isValid()) display.remove();
        });
        b.displays.clear();
        b.flames.clear();
    }

    // ========================
    // Bonfire holder
    // ========================

    private record Flame(BlockDisplay display, float height, float size) {}

    /** One fire that is alight. */
    public static class Bonfire {
        /** The top of the floor it stands on. */
        public Location center;
        public long expireAtTick;
        public final List<BlockDisplay> displays = new ArrayList<>();
        private final List<Flame> flames = new ArrayList<>();
    }
}
