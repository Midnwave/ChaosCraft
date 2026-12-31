package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.terrain.LandCopy.Difference;
import com.blockforge.chaoscraft.api.terrain.LandCopy;
import com.blockforge.chaoscraft.api.terrain.Place;
import com.blockforge.chaoscraft.api.terrain.WorldRecord;
import com.blockforge.chaoscraft.api.test.StandIn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

/**
 * Plays a whole round with nobody there, as fast as the server can. A {@link StandIn} sits in a small
 * house, goes for a walk and deep under the ground, and every attack comes at it. Then all of them come again while it
 * is in a vault that nothing can break, where none may get to it. When the land has been
 * put back, each block is compared with what was there before, and nothing may be left lying around. It
 * also says how much of the server's time a tick of the mode takes.
 *
 * <p>It can also sit in one of the {@link Houses} from sunrise to sunset, with nothing coming at it but what comes at any
 * player, and say how long that has held.
 */
final class Rehearsal extends BukkitRunnable implements Listener {
    /** Time it may take of one server tick, and how many ticks of the mode go into one at most. */
    private static final long PLAY_NANOS = 35_000_000, LOOK_NANOS = 25_000_000;
    private static final int MOST_AT_ONCE = 20;
    /** Server ticks to wait for the land: to be loaded at all, and then for what is around it. */
    private static final int LOAD_BY = 1200, SETTLE = 60;
    /** The land is loaded this many chunks further than the mode reaches, so there is room for a walk. */
    private static final int ROOM = 2;
    private static final int ATTACK_EVERY = 90, TRIES = 12;
    private static final int MEND_EVERY = 1200, MENDS = 12, ANSWER_EVERY = 15;
    static final int HALF = 3, ROOF = 5;
    /** The part of the day it spends in the vault. */
    private static final double VAULT_FROM = 0.5, VAULT_UNTIL = 0.88;
    /** So far under the house are the two rooms where the lava is tried out. */
    private static final int DEEP = 28;
    /** No animal or villager is this near to the house, if there is such a place. */
    private static final double APART = 9;
    private static final int LISTED = 12;

    private enum Stage { LOAD, PLAY, HEAL, LOOK }

    private final ChaosCraftPlugin plugin;
    private final DaybreakMode mode;
    private final Consumer<String> report;
    private final World world;
    private final int chunkX, chunkZ, reach;
    private final Runnable stopNow = () -> stop("the server is stopping");
    private final List<int[]> tickets = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();

    private Stage stage = Stage.LOAD;
    private boolean over;
    private int waiting;
    private int waited, settled;

    private LandCopy before;
    private Set<UUID> known;
    private StandIn nobody;
    /** Where the stand-in is at home: the middle of the floor of its house. */
    private BlockPos home;
    private final List<BlockPos> pond = new ArrayList<>(), leaves = new ArrayList<>(), post = new ArrayList<>();

    private final Deque<String> attacks = new ArrayDeque<>();
    private final Map<String, Integer> tries = new HashMap<>();
    private final Set<String> came = new HashSet<>();
    private int nextAttack = 300;
    private boolean secondRound, openedCrate, firstStatue, secondStatue;
    /** The middle of the floor of the vault, or null while it is not there. */
    private BlockPos vault;
    /** Two rooms deep under the ground: one in the rock, where the lava has to come, and one lined with obsidian. */
    private BlockPos cave, cellar;
    private boolean caught, gnawed;
    /** What has got into it already, so that each is only told once. */
    private final Set<String> intruders = new HashSet<>();

    /** The house it never leaves, or null for the usual round. */
    private final HousePlan shelter;
    /** Ticks after sunrise when the house had a hole and when the sun shone in, or -1; and how long it was in the sun and on fire. */
    private int holeAt = -1, litAt = -1, lit, burning;
    private int hits;
    /** The fewest blocks that were between them and the sun. */
    private int thinnest = Integer.MAX_VALUE;

    private final Set<LastMinute.Part> parts = EnumSet.noneOf(LastMinute.Part.class);
    private int mostLava, mostClouds, mostCrates;
    private double mostAnger, mostSiege, mostHeat;
    /** The daylight where the stand-in walks outside, and where it is deep under the ground. */
    private double dayOutside, dayBelow;
    /** Where that came in. */
    private String gap = "";
    private boolean cloudy;
    private long[] took = new long[16_384];
    private int ticks;
    private int slowest;

    /** What the round has written down, looked at again when the land is back. */
    private WorldRecord written;
    private final List<Difference> differences = new ArrayList<>();

    /** Hears what goes wrong and is only written to the log. */
    private final Handler ears = new Handler() {
        @Override
        public void publish(LogRecord line) {
            if (line.getLevel().intValue() < Level.WARNING.intValue() || !Bukkit.isPrimaryThread()) return;
            problem(line.getMessage() + (line.getThrown() == null ? "" : ": " + line.getThrown()));
        }

        @Override
        public void flush() {}

        @Override
        public void close() {}
    };

    private Rehearsal(ChaosCraftPlugin plugin, DaybreakMode mode, World world, int x, int z, HousePlan shelter, Consumer<String> report) {
        this.shelter = shelter;
        this.plugin = plugin;
        this.mode = mode;
        this.world = world;
        this.report = report;
        this.chunkX = x >> 4;
        this.chunkZ = z >> 4;
        this.reach = Math.max(4, mode.getSunConfig().whole(SunSetting.SCORCH_CHUNKS)) + ROOM;
    }

    /**
     * Begins one.
     *
     * @param at      a block x and z, or null for the spawn of the world
     * @param shelter a house to stay in all day, or null for the usual round
     * @return null when it has begun, or why it cannot
     */
    static String begin(ChaosCraftPlugin plugin, DaybreakMode mode, int[] at, HousePlan shelter, Consumer<String> report) {
        if (mode.rehearsal() != null) return "The self-test is already running.";
        if (mode.filming() != null) return "The attacks are being filmed. Try again when that is over.";
        if (plugin.getModeManager().isAnyModeActive()) return "A mode is running. Try again when it is over.";
        if (!Bukkit.getOnlinePlayers().isEmpty()) {
            return "Somebody is online. The self-test burns the land for a minute, so it needs an empty server and is run from the console.";
        }
        World world = mode.findWorld();
        if (world == null) return "The daybreak world is not loaded.";
        Location spawn = world.getSpawnLocation();
        Rehearsal rehearsal = new Rehearsal(plugin, mode, world, at == null ? spawn.getBlockX() : at[0],
                at == null ? spawn.getBlockZ() : at[1], shelter, report);
        mode.rehearsal(rehearsal);
        plugin.getModeManager().getPendingCleanups().add(rehearsal.stopNow);
        rehearsal.load();
        rehearsal.runTaskTimer(plugin, 1L, 1L);
        return null;
    }

    private void load() {
        for (int x = chunkX - reach; x <= chunkX + reach; x++) {
            for (int z = chunkZ - reach; z <= chunkZ + reach; z++) {
                int cx = x, cz = z;
                waiting++;
                world.getChunkAtAsync(cx, cz).thenAccept(chunk -> {
                    waiting--;
                    if (!over && world.addPluginChunkTicket(cx, cz, plugin)) tickets.add(new int[]{cx, cz});
                });
            }
        }
    }

    @Override
    public void run() {
        if (!Bukkit.getOnlinePlayers().isEmpty()) {
            stop("somebody has come online");
            return;
        }
        if (plugin.getModeManager().isAnyModeActive()) {
            stop("a mode has started");
            return;
        }
        try {
            switch (stage) {
                case LOAD -> {
                    if (waiting > 0) {
                        if (++waited > LOAD_BY) stop("the land takes too long to load");
                    } else if (++settled > SETTLE) {
                        open();
                    }
                }
                case PLAY -> play();
                case HEAL -> {
                    if (mode.isHealed()) {
                        takePostAway();
                        lookForLeftovers();
                        stage = Stage.LOOK;
                    }
                }
                case LOOK -> look();
            }
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "[Daybreak] the self-test itself went wrong", e);
            stop("it went wrong itself");
        }
    }

    // ---- The stage ----

    private void open() {
        known = new HashSet<>();
        for (Entity entity : world.getEntities()) known.add(entity.getUniqueId());
        plugin.getLogger().addHandler(ears);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        // What the last round changed may still be on its way back
        mode.healNow();
        mode.rehearsal(null);
        // Two chunks further than those it keeps loaded are there as well
        before = new LandCopy(((org.bukkit.craftbukkit.CraftWorld) world).getHandle(), chunkX, chunkZ, reach + 2);
        if (shelter == null) tryHouses();
        mode.onStarting();
        mode.rehearsal(this);
        if (mode.land() == null) {
            stop("the mode could not begin");
            return;
        }
        stage = Stage.PLAY;
        home = findSite();
        if (shelter != null) {
            moveIn();
            return;
        }
        build();
        dig();
        lendHouse();
        buildPost();
        nobody = new StandIn(feet());
        mode.standIn(nobody.player);
        refill();
        report.accept("Self-test: a whole day of Daybreak at " + home.getX() + " " + home.getY() + " " + home.getZ() + " in "
                + world.getName() + ", watching " + before.chunks() + " chunks");
    }

    private void moveIn() {
        BlockPos corner = home.offset(-shelter.startX(), -shelter.ground(), -shelter.startZ());
        String wrong = mode.houses().build(world, corner, shelter, true);
        Location inside = new Location(world, corner.getX() + shelter.startX() + 0.5, corner.getY() + shelter.startY(), corner.getZ() + shelter.startZ() + 0.5);
        nobody = new StandIn(inside);
        mode.standIn(nobody.player);
        report.accept("Self-test: a whole day of Daybreak in " + shelter.title() + " at " + inside.getBlockX() + " " + inside.getBlockY() + " "
                + inside.getBlockZ() + " without leaving it, watching " + before.chunks() + " chunks");
        if (wrong != null) problem("the " + shelter.name() + " could not be built: " + wrong);
    }

    /** Animals and villagers come through it unharmed: they cannot be put back like a block. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onHarm(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player) && event.getEntity().getWorld().equals(world)) event.setCancelled(true);
    }

    private void refill() {
        attacks.clear();
        // Those that need a roof come first, while there is one
        attacks.addAll(List.of("drill_volley", "ember_seeds", "sun_spear", "solar_wind", "bouncing_light"));
        for (String id : mode.getAttackRegistry().getIds(1, AttackType.ENVIRONMENTAL)) if (!attacks.contains(id)) attacks.add(id);
    }

    /** The flattest dry place near the middle. */
    private BlockPos findSite() {
        Land land = mode.land();
        int middleX = (chunkX << 4) + 8, middleZ = (chunkZ << 4) + 8;
        BlockPos best = null;
        int least = Integer.MAX_VALUE;
        for (int x = middleX - 20; x <= middleX + 20; x += 4) {
            for (int z = middleZ - 20; z <= middleZ + 20; z += 4) {
                int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, bad = 0;
                for (int dx = -HALF; dx <= HALF; dx++) {
                    for (int dz = -HALF; dz <= HALF; dz++) {
                        int y = land.ground(x + dx, z + dz);
                        low = Math.min(low, y);
                        high = Math.max(high, y);
                        BlockState state = land.state(x + dx, y, z + dz);
                        if (state == null || state.liquid() || state.hasBlockEntity()) bad++;
                    }
                }
                boolean taken = !world.getNearbyEntities(new Location(world, x + 0.5, high, z + 0.5), APART, 30, APART,
                        creature -> creature instanceof LivingEntity).isEmpty();
                int worth = high - low + bad * 3 + (taken ? 40 : 0);
                if (worth >= least) continue;
                least = worth;
                best = new BlockPos(x, high, z);
            }
        }
        return best;
    }

    private Location feet() {
        return new Location(world, home.getX() + 0.5, home.getY() + 1, home.getZ() + 0.5);
    }

    /** What belongs at a place in the house, or null for whatever is there. */
    static BlockState part(int dx, int dy, int dz) {
        if (dy == 0) return Blocks.SMOOTH_STONE.defaultBlockState();
        if (dy >= ROOF - 1) return (dx == 1 && dz == 1 ? Blocks.GLASS : Blocks.OBSIDIAN).defaultBlockState();
        if (Math.abs(dx) < HALF && Math.abs(dz) < HALF) return Land.AIR;
        // The door is on the side where the sun comes up
        if (dx == HALF && dz == 0 && dy < 3) {
            return Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                    .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, dy == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
        }
        if (dx == HALF && dz == 2 && dy == 2) return Blocks.IRON_BLOCK.defaultBlockState();
        return switch (Math.floorMod(dx + dy + dz, 3)) {
            case 0 -> Blocks.OBSIDIAN.defaultBlockState();
            case 1 -> Blocks.BRICKS.defaultBlockState();
            default -> Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        };
    }

    /** Builds the house, or repairs what has burned of it, as a player would with blocks from a crate. */
    private void build() {
        for (int dy = 0; dy <= ROOF; dy++) {
            for (int dx = -HALF; dx <= HALF; dx++) {
                for (int dz = -HALF; dz <= HALF; dz++) {
                    BlockPos at = home.offset(dx, dy, dz);
                    BlockState want = part(dx, dy, dz), there = mode.land().state(at.getX(), at.getY(), at.getZ());
                    // A door that was blown open is shut again
                    boolean same = there != null && (there == want || there.getBlock() == want.getBlock() && !want.hasProperty(BlockStateProperties.OPEN));
                    if (there == null || there.hasBlockEntity() || same) continue;
                    if (want.isAir()) {
                        mode.land().set(at, Land.AIR, Land.Tell.CHUNK);
                        continue;
                    }
                    // The floor is only there to fill holes in the ground
                    if (dy == 0 && !there.isAir() && !there.liquid()) continue;
                    mode.land().chunk(at.getX() >> 4, at.getZ() >> 4).setBlockState(at, want, Land.FLAGS);
                    mode.heat().map().forget(at.getX(), at.getY(), at.getZ());
                    mode.land().lent(at, there, want);
                }
            }
        }
    }

    /** A shaft for the lava, a pond for the sun to dry up and a tree for it to burn, wherever this is. */
    private void dig() {
        Land land = mode.land();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int down = 4; down <= 22; down++) land.set(home.offset(dx, -down, dz), Land.AIR, Land.Tell.CHUNK);
            }
        }
        for (int dx = -9; dx <= -6; dx++) {
            for (int dz = -2; dz <= 1; dz++) {
                int x = home.getX() + dx, z = home.getZ() + dz, y = land.ground(x, z);
                for (int down = 0; down < 2; down++) {
                    BlockPos at = new BlockPos(x, y - down, z);
                    if (land.set(at, Blocks.WATER.defaultBlockState(), Land.Tell.CHUNK)) pond.add(at);
                }
            }
        }
        int x = home.getX(), z = home.getZ() - 9, y = land.ground(x, z);
        for (int up = 1; up <= 4; up++) land.set(new BlockPos(x, y + up, z), Blocks.OAK_LOG.defaultBlockState(), Land.Tell.CHUNK);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos at = new BlockPos(x + dx, y + 5, z + dz);
                if (land.set(at, Blocks.OAK_LEAVES.defaultBlockState(), Land.Tell.CHUNK)) leaves.add(at);
            }
        }
    }

    /** A post in the open, as somebody would build it before sunrise. It has to be there again when all is over. */
    private void buildPost() {
        Land land = mode.land();
        int x = home.getX() + 8, z = home.getZ() + 7, y = land.ground(x, z);
        for (int up = 1; up <= 3; up++) {
            BlockPos at = new BlockPos(x, y + up, z);
            BlockState there = land.state(x, y + up, z);
            if (there == null || !there.isAir()) return;
            land.build(at, POST, true);
            post.add(at);
        }
    }

    private static final BlockState POST = Blocks.OAK_PLANKS.defaultBlockState();

    /** Looks whether the post is as it was built, and takes it away before the land is compared. */
    private void takePostAway() {
        var level = ((org.bukkit.craftbukkit.CraftWorld) world).getHandle();
        long gone = post.stream().filter(at -> level.getBlockState(at) != POST).count();
        if (gone > 0) problem(gone + " of the " + post.size() + " blocks built before sunrise did not come back");
        for (BlockPos at : post) level.getChunk(at.getX() >> 4, at.getZ() >> 4).setBlockState(at, Land.AIR, Land.FLAGS);
        post.clear();
    }

    /** Every house of the house command is built and taken away again. When something of it stays, that is seen at the end. */
    private void tryHouses() {
        mode.houses().check().forEach(this::problem);
        for (String name : HousePlan.NAMES) {
            try {
                HousePlan plan = mode.houses().plan(name);
                String wrong = mode.houses().build(world, houseCorner(plan), plan, false);
                if (wrong == null) wrong = mode.houses().undo();
                if (wrong != null) report.accept("  the " + name + " was not tried: " + wrong);
            } catch (java.io.IOException | RuntimeException e) {
                problem("the " + name + " could not be built: " + e);
            }
        }
    }

    /** A small closed room of bedrock, to the east of the house. */
    private void buildVault() {
        Land land = mode.land();
        // Walls do not help against what is at this place already
        mode.director().end();
        int x = home.getX() + 16, z = home.getZ() - 3;
        BlockPos middle = new BlockPos(x, land.ground(x, z), z);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockState want = isShell(dx, dy, dz) ? Blocks.BEDROCK.defaultBlockState() : Land.AIR;
                    BlockPos at = middle.offset(dx, dy, dz);
                    land.build(at, want, false);
                    mode.heat().map().forget(at.getX(), at.getY(), at.getZ());
                    if (land.state(at.getX(), at.getY(), at.getZ()) == want) continue;
                    report.accept("  the vault could not be built, there is something with contents at " + at.getX() + " " + at.getY() + " " + at.getZ());
                    return;
                }
            }
        }
        vault = middle;
    }

    private static boolean isShell(int dx, int dy, int dz) {
        return Math.abs(dx) == 2 || Math.abs(dz) == 2 || dy == 0 || dy == 4;
    }

    private boolean isInVault() {
        return vault != null && nobody != null && nobody.at().distanceSquared(new Location(world, vault.getX() + 0.5, vault.getY() + 1, vault.getZ() + 0.5)) < 1;
    }

    /** An attack has hurt somebody. In the vault it must not, unless staff let attacks go through walls. */
    void reached(Player player, String attack) {
        hits++;
        if (nobody == null || player != nobody.player || !isInVault() || !mode.getSunConfig().on(SunSetting.WALLS)) return;
        if (intruders.add(attack)) problem(attack + " got at the stand-in through walls that nothing can break");
    }

    /** Is there still nothing but air in the vault? */
    private void searchVault() {
        if (!isInVault() || !mode.getSunConfig().on(SunSetting.WALLS)) return;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 1; dy <= 3; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockState there = mode.land().state(vault.getX() + dx, vault.getY() + dy, vault.getZ() + dz);
                    if (there == null || there.isAir() || !intruders.add(there.toString())) continue;
                    problem(there + " turned up in the closed vault during " + mode.director().names());
                }
            }
        }
    }

    /** Digs the two rooms, too deep for the lava to leave anyone alone there. */
    private void digBelow() {
        cave = home.offset(9, -DEEP, -7);
        cellar = home.offset(9, -DEEP, 6);
        Land land = mode.land();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean shell = isShell(dx, dy, dz);
                    land.set(cave.offset(dx, dy, dz), shell ? Blocks.STONE.defaultBlockState() : Land.AIR, Land.Tell.CHUNK);
                    land.build(cellar.offset(dx, dy, dz), shell ? Blocks.OBSIDIAN.defaultBlockState() : Land.AIR, false);
                }
            }
        }
    }

    private boolean isIn(BlockPos room) {
        return room != null && nobody.at().distanceSquared(new Location(world, room.getX() + 0.5, room.getY() + 1, room.getZ() + 0.5)) < 1;
    }

    /** Is every block of the walls, the floor and the roof of one of the rooms still there? @param orLava it can also have turned into lava, which keeps the light out as well */
    private boolean isWhole(BlockPos room, boolean orLava) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int x = room.getX() + dx, y = room.getY() + dy, z = room.getZ() + dz;
                    if (isShell(dx, dy, dz) && mode.land().at(x, y, z) == null && !(orLava && mode.land().lava(x, y, z))) return false;
                }
            }
        }
        return true;
    }

    /** Lava has to come through rock, but into the cellar only by a hole that something has broken into it. */
    private void searchBelow() {
        boolean wet = mode.lava().holds(nobody.at());
        if (isIn(cave)) caught |= wet;
        if (!isIn(cellar)) return;
        gnawed |= mode.heat().map().stage(cellar.getX(), cellar.getY(), cellar.getZ()) >= 0;
        if (wet && mode.getSunConfig().on(SunSetting.WALLS) && isWhole(cellar, false) && intruders.add("lava")) problem("lava got into a cellar of obsidian without a hole in it");
    }

    /** One more house stands in the sun all day, as if somebody had used the command during the round. */
    private void lendHouse() {
        String name = HousePlan.NAMES.get((int) (Math.random() * HousePlan.NAMES.size()));
        try {
            HousePlan plan = mode.houses().plan(name);
            String wrong = mode.houses().build(world, houseCorner(plan), plan, true);
            report.accept(wrong == null ? "  with " + plan.title() + " next door" : "  no house next door: " + wrong);
        } catch (java.io.IOException e) {
            problem("the " + name + " could not be read: " + e.getMessage());
        }
    }

    /** To the west of the middle, out of the way of everything else. */
    private BlockPos houseCorner(HousePlan plan) {
        int x = (chunkX << 4) - 48, z = (chunkZ << 4) + 8;
        return Houses.corner(new Location(world, x, world.getHighestBlockYAt(x, z) + 1, z), plan);
    }

    // ---- The round ----

    private void play() {
        long until = System.nanoTime() + PLAY_NANOS;
        for (int i = 0; i < MOST_AT_ONCE && System.nanoTime() < until; i++) {
            if (mode.isPreparing() && mode.prepareLeft() == 0) mode.onStart();
            if (!mode.isPreparing() && mode.elapsed() >= mode.times().length()) {
                close();
                return;
            }
            try {
                if (!mode.isPreparing()) act((int) mode.elapsed(), mode.elapsed() / mode.times().length());
                long from = System.nanoTime();
                mode.onTick();
                time(System.nanoTime() - from);
            } catch (RuntimeException | LinkageError e) {
                plugin.getLogger().log(Level.SEVERE, "[Daybreak] the round broke off " + (mode.isPreparing() ? "while preparing"
                        : (int) mode.elapsed() + " ticks after sunrise"), e);
                close();
                return;
            }
            if (ticks % 10 == 0) watch();
        }
    }

    private void time(long nanos) {
        if (ticks == took.length) took = Arrays.copyOf(took, ticks * 2);
        if (nanos > took[slowest]) slowest = ticks;
        took[ticks++] = nanos;
    }

    /** How the house does. Called every tenth tick. */
    private void watchShelter() {
        mostSiege = Math.max(mostSiege, mode.siege().share(nobody.player));
        if (mode.isPreparing()) return;
        int now = (int) mode.elapsed();
        if (holeAt < 0 && !mode.room(nobody.player).closed()) holeAt = now;
        if (mode.meter().burning(nobody.player)) burning += 10;
        // While the sun is low there are always hills in front of it
        if (mode.strength() > 0 && mode.way().getY() > 0.3) {
            Location at = nobody.at();
            thinnest = Math.min(thinnest, mode.heat().wall(at.getX(), at.getY() + 0.9, at.getZ(), mode.way()));
        }
        if (!mode.meter().inSun(nobody.player)) return;
        if (litAt < 0) litAt = now;
        lit += 10;
    }

    private void watch() {
        mostLava = Math.max(mostLava, mode.lava().blocks());
        mostClouds = Math.max(mostClouds, mode.clouds().count());
        mostCrates = Math.max(mostCrates, mode.crates().count());
        parts.add(mode.last().part());
        cloudy |= mode.sky().isCloudy();
        searchVault();
        if (nobody == null) return;
        if (shelter != null) {
            watchShelter();
            return;
        }
        searchBelow();
        mostSiege = Math.max(mostSiege, mode.siege().share(nobody.player));
        mostAnger = Math.max(mostAnger, mode.grudge().share(nobody.player));
        mostHeat = Math.max(mostHeat, mode.meter().of(nobody.player));
        if (mode.isPreparing() || mode.strength() <= 0) return;
        double share = mode.elapsed() / mode.times().length();
        boolean outside = share > 0.32 && share < 0.38, below = share > 0.455 && share < 0.485;
        if (!outside && !below) return;
        Location eye = nobody.player.getEyeLocation();
        double glass = mode.getSunConfig().number(SunSetting.GLASS_SHARE);
        double day = mode.heat().daylight(eye.getX(), eye.getY(), eye.getZ(), mode.way(), glass);
        if (outside) {
            dayOutside = Math.max(dayOutside, day);
        } else if (day > dayBelow && isWhole(cave, true)) {
            // Through a hole that an attack has bored down to them it may get in
            dayBelow = day;
            int[] at = Daylight.gap(mode.land(), mode.heat().map(), eye.getX(), eye.getY(), eye.getZ(), glass);
            gap = " at " + eye.getBlockX() + " " + eye.getBlockY() + " " + eye.getBlockZ() + ", in by " + Arrays.toString(at) + " during " + mode.director().names();
        }
    }

    /** What the stand-in does, and what is done to it. @param share how much of the day is over */
    private void act(int tick, double share) {
        if (shelter != null) return;
        nobody.at(where(share));
        if (tick % MEND_EVERY == 0) {
            build();
            // It does not go unseen
            for (int i = 0; i < MENDS; i++) mode.grudge().mended(nobody.player, feet());
        }
        if (cave == null && share > 0.41) digBelow();
        if (!secondRound && share > VAULT_FROM) {
            secondRound = true;
            buildVault();
            refill();
        }
        if (tick >= nextAttack && !attacks.isEmpty() && mode.strength() > 0) attack(tick);
        // In the second half of the day it defends itself
        if (secondRound && tick % ANSWER_EVERY == 0) {
            touch(Interaction.class, "cc:" + DaybreakMode.NAME, 40);
            List<HeatMap.Hot> cracked = new ArrayList<>();
            mode.heat().map().hot().forEach(block -> {
                if (block.stage() >= 0) cracked.add(block);
            });
            for (HeatMap.Hot block : cracked) mode.struck(nobody.player, block.x, block.y, block.z);
        }
        if (!openedCrate && tick % ANSWER_EVERY == 0) openedCrate = touch(Interaction.class, "chaoscraft_crate", 1) > 0;
        if (!firstStatue && share > 0.1) {
            firstStatue = true;
            mode.onPlayerDeath(nobody.player);
            if (touch(Mannequin.class, "chaoscraft_ash", 1) == 0 && mode.getSunConfig().on(SunSetting.STATUES)) {
                problem("no ash statue stayed behind, or it could not be touched");
            }
        }
        if (!secondStatue && share > 0.7) {
            secondStatue = true;
            mode.onPlayerDeath(nobody.player);
        }
    }

    /** At home until noon, with a walk in the morning and a while deep under the ground. Then in the vault, and home again. */
    private Location where(double share) {
        if (vault != null && share < VAULT_UNTIL) return new Location(world, vault.getX() + 0.5, vault.getY() + 1, vault.getZ() + 0.5);
        double out = share < 0.30 || share > 0.40 ? 0 : Math.clamp(Math.min(share - 0.30, 0.40 - share) / 0.02, 0, 1);
        Location at = feet();
        if (out > 0) {
            at.add(0, 0, out * 36);
            at.setY(mode.land().ground(at.getBlockX(), at.getBlockZ()) + 1);
        } else if (cave != null && share > 0.42 && share < 0.49) {
            BlockPos room = share < 0.45 ? cellar : cave;
            return new Location(world, room.getX() + 0.5, room.getY() + 1, room.getZ() + 0.5);
        }
        return at;
    }

    private void attack(int tick) {
        nextAttack = tick + ATTACK_EVERY;
        String id = attacks.poll(), problem = mode.director().start(id, nobody.player);
        if (problem == null) {
            came.add(id);
        } else if (!came.contains(id) && tries.merge(id, 1, Integer::sum) < TRIES) {
            attacks.add(id);
            nextAttack = tick + 60;
            // Some need a house that is whole
            build();
        }
    }

    /** Hits things of a kind near the stand-in, as a player would. @return how many answered */
    private int touch(Class<? extends Entity> kind, String tag, int most) {
        int touched = 0;
        for (Entity entity : world.getEntitiesByClass(kind)) {
            if (touched >= most) break;
            if (entity.isValid() && entity.getScoreboardTags().contains(tag) && mode.touched(nobody.player, entity)) touched++;
        }
        return touched;
    }

    /** The sun has set. */
    private void close() {
        watch();
        DaybreakConfig config = mode.getSunConfig();
        int changed = mode.land().record().size();
        boolean lateInDay = mode.elapsed() >= mode.times().length();
        report.accept("  the sun burned " + mode.heat().burned() + " blocks, " + changed + " changed in all, " + mostLava
                + " were lava at once, and it made " + mode.director().made() + " attacks" + (came.isEmpty() ? "" : ": " + String.join(", ", came.stream().sorted().toList())));
        if (shelter != null) {
            report.accept("  " + shelter.title() + (holeAt < 0 ? " never had a hole" : " had a hole after " + SunTimes.clock(holeAt)) + (litAt < 0 ? " and the sun never got in, with " + thinnest + " blocks left in its way at the least"
                    : " and the sun got in after " + SunTimes.clock(litAt)) + ". Whoever stays in there is in the sun for " + lit / 20 + " s, on fire for " + burning / 20
                    + " s and hit " + hits + " times. The sun was " + Math.round(mostSiege * 100) + "% against them for staying");
        } else if (lateInDay) {
            expect(config.on(SunSetting.BURN_BLOCKS), mode.heat().burned() > 0, "the sun burned no blocks");
            expect(config.on(SunSetting.LAVA), mostLava > 0, "no lava came up in the shaft");
            boolean hunts = config.on(SunSetting.LAVA) && config.on(SunSetting.LAVA_HUNTS) && config.whole(SunSetting.LAVA_TOO_DEEP) < DEEP - 6;
            expect(hunts, caught, "the lava did not come for the stand-in deep in the rock");
            expect(hunts && config.on(SunSetting.WALLS), gnawed, "the lava did not gnaw at the floor of the cellar");
            expect(config.whole(SunSetting.CLOUDS) > 0, mostClouds > 0, "there was no ash cloud");
            expect(config.on(SunSetting.CRATES) && config.whole(SunSetting.CRATES_PREPARE) > 0, mostCrates > 0 && openedCrate,
                    "no crate came down, or it could not be opened");
            expect(config.on(SunSetting.ANGER) && config.number(SunSetting.ANGER_REPAIR) > 0, mostAnger > 0, "the sun did not mind the repairs");
            expect(config.on(SunSetting.CAMPERS) && config.number(SunSetting.CAMP_SECONDS) < 90, mostSiege > 0, "the sun did not mind that the stand-in stayed at home");
            expect(true, dayOutside > 0.9, "there was too little daylight outside: " + dayOutside);
            expect(config.on(SunSetting.PLAYERS_HEAT), mostHeat > 0, "the stand-in never got warm, not even outside");
            expect(true, dayBelow == 0, "daylight got to the stand-in deep under the ground: " + dayBelow + gap);
            expect(config.whole(SunSetting.BREAKS) > 0, cloudy, "the clouds never hid the sun");
            expect(config.on(SunSetting.DRY), count(pond, Blocks.WATER) == 0, "the pond did not dry up");
            expect(config.on(SunSetting.SCORCH), count(leaves, Blocks.OAK_LEAVES) == 0, "the tree kept its leaves");
            expect(config.on(SunSetting.LAST), parts.containsAll(EnumSet.allOf(LastMinute.Part.class)),
                    "the last minute was not complete, only " + parts);
            for (String id : mode.getAttackRegistry().getIds(1, AttackType.ENVIRONMENTAL)) {
                expect(true, came.contains(id), id + " never found anything to do");
            }
        }
        written = mode.land().record();
        mode.onEnd();
        stage = Stage.HEAL;
    }

    private void expect(boolean when, boolean so, String otherwise) {
        if (when && !so) problem(otherwise);
    }

    private int count(List<BlockPos> places, Block block) {
        return (int) places.stream().filter(at -> {
            BlockState state = mode.land().state(at.getX(), at.getY(), at.getZ());
            return state != null && state.is(block);
        }).count();
    }

    // ---- What is left of it ----

    private void lookForLeftovers() {
        Map<String, Integer> left = new HashMap<>();
        for (Entity entity : world.getEntities()) {
            if (!entity.isValid() || known.contains(entity.getUniqueId())) continue;
            boolean ours = entity.getScoreboardTags().stream().anyMatch(tag -> tag.startsWith("chaoscraft") || tag.startsWith("cc:"));
            boolean dropped = entity instanceof Item item && item.getItemStack().getType().isBlock();
            if (ours) left.merge(entity.getType().getKey().getKey() + " " + entity.getScoreboardTags(), 1, Integer::sum);
            else if (dropped) left.merge("dropped " + ((Item) entity).getItemStack().getType().getKey().getKey(), 1, Integer::sum);
        }
        left.forEach((what, many) -> problem(many + " left behind: " + what));
    }

    private void look() {
        long until = System.nanoTime() + LOOK_NANOS;
        while (!before.isDone() && System.nanoTime() < until) before.compareNext(differences);
        if (!before.isDone()) return;
        int small = 0, listed = 0, wrong = 0;
        for (Difference difference : differences) {
            boolean ours = written.has(Place.pack(difference.pos().getX(), difference.pos().getY(), difference.pos().getZ()));
            if (difference.overgrown() || !ours && (difference.small() || difference.covered() && before.putBack(difference))) {
                small++;
                continue;
            }
            wrong++;
            // What was never written down may be the work of something else, like a piston, so only what cannot be is touched
            boolean back = (ours || difference.now().is(Blocks.LAVA) || difference.now().is(Blocks.FIRE)) && before.putBack(difference);
            if (listed++ < LISTED) {
                problem(difference + (ours ? ", which was not put back right" : ", which was never written down")
                        + (back ? " (put right now)" : " (left as it is)"));
            }
        }
        if (wrong > LISTED) problem(wrong + " blocks in all are not what they were");
        if (small > 0) report.accept("  " + small + " blocks were changed a little by the game itself, like plants that grow");
        end(null);
    }

    private void problem(String what) {
        if (problems.size() < 60) problems.add(what);
    }

    private void reportTimes() {
        if (ticks == 0) return;
        long[] sorted = Arrays.copyOf(took, ticks);
        Arrays.sort(sorted);
        double all = Arrays.stream(sorted).sum() / 1e6;
        report.accept(String.format(java.util.Locale.ROOT,
                "  server time for one player: %.2f ms a tick, 99 of 100 ticks under %.1f ms, the slowest %.1f ms (tick %d of %d)",
                all / ticks, sorted[(int) (ticks * 0.99)] / 1e6, sorted[ticks - 1] / 1e6, slowest, ticks));
    }

    /** Breaks off and puts everything back at once. */
    void stop(String why) {
        if (over) return;
        if (stage == Stage.PLAY) mode.onEnd();
        if (stage != Stage.LOAD) mode.healNow();
        takePostAway();
        end(why);
    }

    private void end(String why) {
        over = true;
        cancel();
        mode.standIn(null);
        mode.rehearsal(null);
        plugin.getLogger().removeHandler(ears);
        HandlerList.unregisterAll(this);
        plugin.getModeManager().getPendingCleanups().remove(stopNow);
        for (int[] ticket : tickets) world.removePluginChunkTicket(ticket[0], ticket[1], plugin);
        if (why == null) reportTimes();
        for (String problem : problems) report.accept("  PROBLEM: " + problem);
        if (why != null) {
            report.accept("Self-test stopped, " + why + ". What it did to the land has been put back.");
        } else if (problems.isEmpty()) {
            report.accept("Self-test passed: every block is what it was and nothing is left behind.");
        } else {
            report.accept("Self-test FAILED: " + problems.size() + " problem(s).");
        }
    }
}
