package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.terrain.Place;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Films the attacks of the sun for the web panel, on a server with nobody on it. High over the land it lays out a stage
 * of grass with a small house on it. Each attack comes at a stand-in there, one after the other, and a {@link SunFilm}
 * writes down what it looks like. The stage is taken away again like anything else the mode does to the land.
 */
final class Filming extends BukkitRunnable {
    private static final int HALF = 38, HEIGHT = 210, REACH = 6;
    private static final int LOAD_BY = 1200, SETTLE = 40;
    /** No film is longer than this. */
    private static final int LONGEST = 520, AFTER = 12;
    /** Those that need a roof, a wall or a door. */
    private static final Set<String> INSIDE = Set.of("drill_volley", "ember_seeds", "sun_spear", "solar_wind", "bouncing_light", "living_bomb");
    /** The middle of the house. */
    private static final int HOUSE_X = -7, HOUSE_Z = -3;
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState(), DIRT = Blocks.DIRT.defaultBlockState(),
            STONE = Blocks.STONE.defaultBlockState();
    private static final List<BlockState> LAYERS = List.of(GRASS, DIRT, DIRT, STONE, STONE, STONE, STONE);
    /** The morning sun, half up in the east. */
    private static final double SUN = -42;

    private enum Stage { LOAD, FILM, HEAL }

    private final ChaosCraftPlugin plugin;
    private final DaybreakMode mode;
    private final Consumer<String> report;
    private final World world;
    private final Deque<String> left = new ArrayDeque<>();
    private final Runnable stopNow = () -> stop("the server is stopping");
    private final List<int[]> tickets = new ArrayList<>();

    private Stage stage = Stage.LOAD;
    private boolean over;
    private int waiting, waited, settled;
    private Location origin;
    private StandIn nobody;
    private final Map<BlockPos, BlockState> base = new HashMap<>();
    private final Set<BlockPos> touched = new java.util.HashSet<>();

    private String id;
    private SunFilm film;
    private boolean inside;
    private int ended;
    private int made;
    private long bytes;

    private Filming(ChaosCraftPlugin plugin, DaybreakMode mode, World world, Consumer<String> report) {
        this.plugin = plugin;
        this.mode = mode;
        this.world = world;
        this.report = report;
    }

    /**
     * Begins to film.
     *
     * @param only one attack, or null for all of them
     * @return null when it has begun, or why it cannot
     */
    static String begin(ChaosCraftPlugin plugin, DaybreakMode mode, String only, Consumer<String> report) {
        if (mode.rehearsal() != null || mode.filming() != null) return "A self-test or a film is already running.";
        if (plugin.getModeManager().isAnyModeActive()) return "A mode is running. Try again when it is over.";
        if (!Bukkit.getOnlinePlayers().isEmpty()) return "Somebody is online. Filming needs an empty server and is started from the console.";
        World world = mode.findWorld();
        if (world == null) return "The daybreak world is not loaded.";
        List<String> all = mode.getAttackRegistry().getIds(1, AttackType.ENVIRONMENTAL);
        if (only != null && !all.contains(only)) return "There is no attack called " + only;
        Filming filming = new Filming(plugin, mode, world, report);
        filming.left.addAll(only == null ? all : List.of(only));
        mode.filming(filming);
        plugin.getModeManager().getPendingCleanups().add(filming.stopNow);
        filming.load();
        filming.runTaskTimer(plugin, 1L, 1L);
        return null;
    }

    private void load() {
        Location spawn = world.getSpawnLocation();
        int x = spawn.getBlockX() >> 4, z = spawn.getBlockZ() >> 4;
        origin = new Location(world, (x << 4) + 8, HEIGHT, (z << 4) + 8);
        for (int cx = x - REACH; cx <= x + REACH; cx++) {
            for (int cz = z - REACH; cz <= z + REACH; cz++) {
                int atX = cx, atZ = cz;
                waiting++;
                world.getChunkAtAsync(atX, atZ).thenAccept(chunk -> {
                    waiting--;
                    if (!over && world.addPluginChunkTicket(atX, atZ, plugin)) tickets.add(new int[]{atX, atZ});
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
        try {
            switch (stage) {
                case LOAD -> {
                    if (waiting > 0) {
                        if (++waited > LOAD_BY) stop("the land takes too long to load");
                    } else if (++settled > SETTLE) {
                        open();
                    }
                }
                case FILM -> film();
                case HEAL -> {
                    if (mode.isHealed()) end(null);
                }
            }
        } catch (RuntimeException | IOException e) {
            plugin.getLogger().log(Level.SEVERE, "[Daybreak] filming went wrong", e);
            stop("it went wrong itself");
        }
    }

    // ---- The stage ----

    private void open() {
        mode.healNow();
        mode.filming(null);
        mode.onStarting();
        mode.filming(this);
        if (mode.land() == null) {
            stop("the mode could not begin");
            return;
        }
        stage = Stage.FILM;
        nobody = new StandIn(feet(0));
        nobody.watch = args -> {
            if (film != null) film.particle(args);
        };
        mode.standIn(nobody.player);
        mode.onStart();
        lay();
        // The sun has to be up before anything can come from it
        mode.filmTick(SunLine.toSun(SUN));
        report.accept("Filming " + left.size() + " attacks at " + origin.getBlockX() + " " + HEIGHT + " " + origin.getBlockZ());
    }

    private void lay() {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                for (int down = 0; down < LAYERS.size(); down++) base.put(at(x, -1 - down, z), LAYERS.get(down));
            }
        }
        Map<BlockPos, BlockState> house = house();
        base.putAll(house);
        base.forEach((pos, state) -> put(pos, state, house.containsKey(pos)));
        mode.land().witness((pos, now) -> {
            touched.add(pos);
            if (film != null) film.block(pos, now);
        });
    }

    private BlockPos at(int x, int y, int z) {
        return new BlockPos(origin.getBlockX() + x, HEIGHT + y, origin.getBlockZ() + z);
    }

    private Map<BlockPos, BlockState> house() {
        Map<BlockPos, BlockState> house = new LinkedHashMap<>();
        for (int dy = 0; dy <= Rehearsal.ROOF; dy++) {
            for (int dx = -Rehearsal.HALF; dx <= Rehearsal.HALF; dx++) {
                for (int dz = -Rehearsal.HALF; dz <= Rehearsal.HALF; dz++) {
                    BlockState part = Rehearsal.part(dx, dy, dz);
                    if (!part.isAir()) house.put(at(HOUSE_X + dx, dy - 1, HOUSE_Z + dz), part);
                }
            }
        }
        return house;
    }

    private void put(BlockPos pos, BlockState state, boolean built) {
        if (built) mode.land().build(pos, state, false);
        else mode.land().set(pos, state, Land.Tell.CHUNK);
    }

    /** Makes the stage what it was before the last attack. */
    private void tidy() {
        Map<BlockPos, BlockState> house = house();
        mode.heat().map().clear();
        for (BlockPos pos : Set.copyOf(touched)) put(pos, base.getOrDefault(pos, Land.AIR), house.containsKey(pos));
        touched.clear();
    }

    /** In the house, or on a walk in front of it, on whatever is left of the ground. */
    private Location feet(int tick) {
        if (inside) return origin.clone().add(HOUSE_X + 0.5, 0, HOUSE_Z + 0.5);
        Location at = origin.clone().add(4.5 + 3 * Math.cos(tick * 0.03), 0, 1.5 + 3 * Math.sin(tick * 0.03));
        if (mode.land() == null) return at;
        int ground = mode.land().ground(at.getBlockX(), at.getBlockZ());
        if (ground > HEIGHT - LAYERS.size() - 1 && ground < HEIGHT + 3) at.setY(ground + 1);
        return at;
    }

    // ---- The films ----

    private void film() throws IOException {
        if (id == null && !next()) {
            mode.land().witness(null);
            mode.onEnd();
            stage = Stage.HEAL;
            return;
        }
        int tick = film.ticks();
        Location was = nobody.at(), feet = feet(tick);
        nobody.at(feet);
        mode.filmTick(SunLine.toSun(SUN));
        Vector went = feet.toVector().subtract(was.toVector());
        film.tick(feet, inside ? Math.PI / 2 : Math.atan2(went.getX(), went.getZ()), mode.isNight());
        if (mode.director().running() > 0 && film.ticks() < LONGEST) return;
        if (mode.director().running() > 0) mode.director().end();
        if (ended++ < AFTER) return;
        save();
        id = null;
    }

    private boolean next() {
        while (!left.isEmpty()) {
            String wanted = left.poll(), problem = null;
            for (boolean in : INSIDE.contains(wanted) ? new boolean[]{true, false} : new boolean[]{false, true}) {
                tidy();
                inside = in;
                nobody.at(feet(0));
                film = new SunFilm(origin, mode.land());
                film.heat(mode.heat().map());
                // The first numbers belong to the stage
                LAYERS.forEach(film::look);
                problem = mode.director().start(wanted, nobody.player);
                if (problem == null) break;
            }
            if (problem == null) {
                id = wanted;
                ended = 0;
                return true;
            }
            report.accept("  not filmed: " + problem);
        }
        film = null;
        return false;
    }

    private void save() throws IOException {
        Map<Long, Integer> house = new LinkedHashMap<>();
        house().forEach((pos, state) -> house.put(Place.pack(pos.getX() - origin.getBlockX(), pos.getY() - HEIGHT, pos.getZ() - origin.getBlockZ()), film.look(state)));
        JsonObject whole = film.cut(HALF, LAYERS.stream().map(film::look).toList(), house, inside, SunLine.toSun(SUN));
        if (SunFilm.isEmpty(whole)) {
            report.accept("  " + id + " has nothing to look at");
            return;
        }
        long size = mode.films().write(id, whole);
        made++;
        bytes += size;
        report.accept("  " + id + ": " + String.format(java.util.Locale.ROOT, "%.1f", film.ticks() / 20.0) + " seconds, " + size / 1024 + " KB");
    }

    /** The film that is being made, or null. */
    SunFilm now() {
        return film;
    }

    // ---- The end ----

    void stop(String why) {
        if (over) return;
        if (stage == Stage.FILM) mode.onEnd();
        if (stage != Stage.LOAD) mode.healNow();
        end(why);
    }

    private void end(String why) {
        over = true;
        cancel();
        film = null;
        mode.standIn(null);
        mode.filming(null);
        plugin.getModeManager().getPendingCleanups().remove(stopNow);
        for (int[] ticket : tickets) world.removePluginChunkTicket(ticket[0], ticket[1], plugin);
        report.accept(why == null ? "Filming done: " + made + " films, " + bytes / 1024 + " KB." : "Filming stopped, " + why + ".");
    }
}
