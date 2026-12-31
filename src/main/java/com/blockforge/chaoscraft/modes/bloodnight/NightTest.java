package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.dodge.HitBody;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.terrain.LandCopy;
import com.blockforge.chaoscraft.api.terrain.LandCopy.Difference;
import com.blockforge.chaoscraft.api.terrain.Place;
import com.blockforge.chaoscraft.api.terrain.WorldRecord;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import net.kyori.adventure.text.Component;
import net.minecraft.core.BlockPos;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Plays nights with nobody there. Each {@link Scene} gets a real one, begun and ended like any other, with
 * {@link StandIn stand-ins} who hide, run, build and do what they should not. In the end every block has to be
 * what it was and nothing may be left behind.
 */
final class NightTest extends BukkitRunnable implements Listener {
    /** The parts that can be run alone. */
    static final List<String> PARTS = List.of("night", "senses", "attacks", "chase", "whole", FullNights.ODDS);
    static final String QUICK = "--quick";
    /** Whose listeners hear about what the stand-ins do. */
    private static final Set<String> HEAR = Set.of(NightTest.class.getPackageName(), AbstractMode.class.getPackageName(), HitBody.class.getPackageName());
    /** Time it may take of one server tick. */
    private static final long PLAY_NANOS = 35_000_000, LOOK_NANOS = 25_000_000;
    /** Server ticks to wait for the land: to be loaded at all, and then for what is around it. */
    private static final int LOAD_BY = 1200, SETTLE = 60;
    /** This many chunks to each side of the middle are kept loaded. */
    private static final int REACH = 10;
    private static final double APART = 9;
    private static final int LISTED = 12, MOST_PROBLEMS = 60;
    /** Staff ask how the night is going every this many ticks, and what must never be in the answer. */
    private static final int ASKS = 100;
    private static final Pattern NOTHING = Pattern.compile("\\bnull\\b|NaN|Infinity|%[.,\\d]*[dfs]\\b");

    private enum Stage { LOAD, NEXT, PLAY, HEAL, LOOK }

    /** Somebody was hit. @param size half hearts, before armor @param at ticks since the first song began */
    record Hit(UUID who, String attack, double size, double at) {}

    /** It has begun to teleport to somebody. @param why null when it comes through the ceiling, which counts as well */
    record Teleport(UUID who, Teleports.Why why, double at) {}

    /** How long it has to wait until it can teleport to somebody again, by how often they got away from it. */
    private static final List<BloodSetting> PAUSES = List.of(BloodSetting.TELEPORT_SAME, BloodSetting.TELEPORT_GRIP_1, BloodSetting.TELEPORT_GRIP_2, BloodSetting.TELEPORT_GRIP_3);

    private final ChaosCraftPlugin plugin;
    private final BloodNightMode mode;
    private final World world;
    private final int chunkX, chunkZ;
    private final Deque<Scene> scenes;
    private final Consumer<String> report;
    private final Runnable stopNow = () -> stop("the server is stopping");
    private final List<int[]> tickets = new ArrayList<>();
    /** What went wrong, in each scene. */
    private final Map<String, List<String>> problems = new LinkedHashMap<>();
    /** What else there is to say about the scene that is played. */
    private final List<String> notes = new ArrayList<>();

    private Stage stage = Stage.LOAD;
    private boolean over, starting;
    private int waiting, waited, settled, asked;
    private LandCopy before;
    private Set<UUID> known;
    private Location home;
    private Scene scene;
    private Script script;
    private final List<Player> cast = new ArrayList<>();
    /** What the stand-ins have put down, and what was there before. It stays after a night, so it is taken away here. */
    private final Map<Long, BlockState> built = new LinkedHashMap<>();
    /** What of it should still be there after the night, also when it was torn down. */
    private final Map<Long, Material> standing = new LinkedHashMap<>();
    /** What the giant has done to them in the scene that is played. */
    private final List<Hit> hits = new ArrayList<>();
    private final List<Teleport> teleports = new ArrayList<>();
    /** To whom it is on its way, or null, and how often it could not turn up close to somebody. */
    private Player awaited;
    private int strays;
    /** Boats and the like that a scene has brought along. */
    private final List<Entity> guests = new ArrayList<>();
    /** What the nights have written down. */
    private final List<WorldRecord> records = new ArrayList<>();
    private final List<Difference> differences = new ArrayList<>();
    /** The rules of the world and its time before all this. */
    private Map<String, String> rules;
    private long time;
    private int began;

    /** How long each tick has taken, in nanoseconds, how many that are, and how many there were before the scene that is played. */
    private long[] took = new long[16_384];
    private int ticks, ticksBefore;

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

    private NightTest(ChaosCraftPlugin plugin, BloodNightMode mode, World world, List<Scene> scenes, Consumer<String> report) {
        this.plugin = plugin;
        this.mode = mode;
        this.world = world;
        this.scenes = new ArrayDeque<>(scenes);
        this.report = report;
        this.chunkX = world.getSpawnLocation().getBlockX() >> 4;
        this.chunkZ = world.getSpawnLocation().getBlockZ() >> 4;
    }

    /**
     * What is played for that.
     *
     * @param part  the only part to play, or null for all of them. The odds are not among those, as they only say how hard a night is
     * @param quick leaves out what takes long
     */
    static List<Scene> scenes(String part, boolean quick) {
        List<Scene> all = FullNights.ODDS.equals(part) ? FullNights.odds() : all();
        return all.stream().filter(scene -> (part == null || scene.part.equals(part)) && !(quick && scene.isLong())).toList();
    }

    /** In the order they are played. */
    private static List<Scene> all() {
        List<Scene> all = new ArrayList<>(NightScenes.all());
        all.addAll(SenseScenes.all());
        all.addAll(NoiseScenes.all());
        all.addAll(AttackScenes.all());
        all.addAll(ChaseScenes.all());
        all.addAll(FullNights.all());
        return all;
    }

    /**
     * Begins one.
     *
     * @param part  the only part to play, or null for all of them
     * @param quick leaves out what takes long
     * @return null when it has begun, or why it cannot
     */
    static String begin(ChaosCraftPlugin plugin, BloodNightMode mode, String part, boolean quick, Consumer<String> report) {
        if (mode.test() != null) return "The self-test is already running.";
        if (plugin.getModeManager().isAnyModeActive()) return "A mode is running. Try again when it is over.";
        if (!Bukkit.getOnlinePlayers().isEmpty()) {
            return "Somebody is online. The self-test plays whole nights, so it needs an empty server and is run from the console.";
        }
        World world = mode.findWorld();
        if (world == null) return "The world of Blood Night is not loaded.";
        List<Scene> scenes = scenes(part, quick);
        if (scenes.isEmpty()) return "There is nothing to test in that part.";
        NightTest test = new NightTest(plugin, mode, world, scenes, report);
        mode.test(test);
        plugin.getModeManager().getPendingCleanups().add(test.stopNow);
        report.accept("Self-test: " + scenes.size() + " nights with fake players around the spawn of " + world.getName());
        test.load();
        test.runTaskTimer(plugin, 1L, 1L);
        return null;
    }

    private void load() {
        for (int x = chunkX - REACH; x <= chunkX + REACH; x++) {
            for (int z = chunkZ - REACH; z <= chunkZ + REACH; z++) {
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
        AbstractMode running = plugin.getModeManager().getActiveMode();
        if (!Bukkit.getOnlinePlayers().isEmpty()) {
            stop("somebody has come online");
            return;
        }
        if (running != null && running != mode) {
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
                case NEXT -> next();
                case PLAY -> play();
                case HEAL -> {
                    if (!mode.isHealed()) return;
                    lookAtBuildings();
                    takeAway();
                    stage = Stage.NEXT;
                }
                case LOOK -> look();
            }
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.SEVERE, "[Blood Night] the self-test itself went wrong", e);
            stop("it went wrong itself");
        }
    }

    private void open() {
        known = new HashSet<>();
        for (Entity entity : world.getEntities()) known.add(entity.getUniqueId());
        plugin.getLogger().addHandler(ears);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        // What the last night changed may still be on its way back
        mode.healNow();
        before = new LandCopy(((CraftWorld) world).getHandle(), chunkX, chunkZ, REACH + 2);
        home = findPlace();
        rules = rules();
        time = world.getFullTime();
        began = Bukkit.getCurrentTick();
        stage = Stage.NEXT;
    }

    /** The flattest dry place near the middle. */
    private Location findPlace() {
        int middleX = (chunkX << 4) + 8, middleZ = (chunkZ << 4) + 8, least = Integer.MAX_VALUE;
        Location best = null;
        boolean floats = false;
        for (int x = middleX - 32; x <= middleX + 32; x += 4) {
            for (int z = middleZ - 32; z <= middleZ + 32; z += 4) {
                int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, bad = 0;
                for (int dx = -4; dx <= 4; dx += 2) {
                    for (int dz = -4; dz <= 4; dz += 2) {
                        Block ground = world.getHighestBlockAt(x + dx, z + dz, org.bukkit.HeightMap.MOTION_BLOCKING_NO_LEAVES);
                        low = Math.min(low, ground.getY());
                        high = Math.max(high, ground.getY());
                        floats |= ground.isEmpty();
                        if (ground.isLiquid() || isKept(ground)) bad++;
                    }
                }
                Location at = new Location(world, x + 0.5, high + 1, z + 0.5);
                boolean taken = !world.getNearbyEntities(at, APART, 30, APART, creature -> creature instanceof LivingEntity).isEmpty();
                int worth = high - low + bad * 3 + (taken ? 40 : 0);
                if (worth >= least) continue;
                least = worth;
                best = at;
            }
        }
        if (floats) problem("the world says that the ground is where there is only air");
        return best;
    }

    /** Animals and villagers come through it unharmed: they cannot be put back like a block. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onHarm(EntityDamageEvent event) {
        Entity hurt = event.getEntity();
        if (!(hurt instanceof Player) && !hurt.getScoreboardTags().contains(HitBody.TAG) && hurt.getWorld().equals(world)) event.setCancelled(true);
    }

    // ---- The scenes ----

    private void next() {
        scene = scenes.poll();
        if (scene == null) {
            lookAtWorld();
            lookForLeftovers();
            stage = Stage.LOOK;
            return;
        }
        problems.put(scene.title, new ArrayList<>());
        notes.clear();
        hits.clear();
        teleports.clear();
        awaited = null;
        strays = 0;
        ticksBefore = ticks;
        cast.clear();
        scene.takes(this, mode, home.clone()).forEach(actor -> cast.add(actor.player));
        mode.standIns(cast);
        script = new Script(this::problem);
        scene.write(script);
        starting = true;
        try {
            if (!plugin.getModeManager().startMode(BloodNightMode.NAME) || mode.land() == null) {
                stage = Stage.PLAY;
                stop("the night could not begin");
                return;
            }
        } finally {
            starting = false;
        }
        cast.forEach(mode::trackPlayer);
        records.add(mode.land().record());
        stage = Stage.PLAY;
    }

    // ---- Coming, going and dying ----

    /** Somebody comes onto the server in the middle of a night. */
    void enter(StandIn actor) {
        if (!cast.contains(actor.player)) cast.add(actor.player);
        mode.standIns(cast);
        show(new PlayerJoinEvent(actor.player, Component.empty()));
    }

    /** Somebody logs out. */
    void leave(StandIn actor) {
        show(new PlayerQuitEvent(actor.player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        cast.remove(actor.player);
        mode.standIns(cast);
    }

    /** Somebody dies, and sees the screen that says so until the mode takes them out of it. */
    void kill(StandIn actor) {
        actor.dead = true;
        actor.respawn = () -> {
            actor.dead = false;
            actor.at(world.getSpawnLocation());
            show(new PlayerRespawnEvent(actor.player, world.getSpawnLocation(), false, false, false, PlayerRespawnEvent.RespawnReason.DEATH));
        };
        show(new PlayerDeathEvent(actor.player, DamageSource.builder(DamageType.GENERIC).build(), new ArrayList<>(), 0, Component.empty(), true));
    }

    /** Somebody has gone into another world, as with a portal. */
    void cross(StandIn actor, Location to) {
        World from = actor.at().getWorld();
        actor.at(to);
        show(new PlayerChangedWorldEvent(actor.player, from));
    }

    /** Is it the test itself that starts a night right now? */
    boolean isAboutToPlay() {
        return starting;
    }

    boolean isFast() {
        return scene != null && scene.fast;
    }

    // ---- What the giant does to them ----

    /** Does the scene tell it what to do? */
    boolean leads() {
        return scene != null && scene.leads();
    }

    boolean allows(String attack) {
        return scene == null || scene.allows(attack);
    }

    /** Somebody was hit. */
    void reached(Player who, String attack, double size) {
        hits.add(new Hit(who.getUniqueId(), attack, size, mode.elapsed()));
    }

    /** It goes to somebody where nobody sees it. That may not happen all the time. */
    void went(Player who, Teleports.Why why) {
        UUID id = who.getUniqueId();
        double now = mode.elapsed();
        // The timer of a night that is played as slowly as usual is not that exact, and a scene may tell it to
        if (isFast() && !leads()) {
            int grip = mode.mind().grip().level(id);
            double same = pause(PAUSES.get(grip)), any = grip > 0 ? Math.min(same, pause(BloodSetting.TELEPORT_PAUSE)) : pause(BloodSetting.TELEPORT_PAUSE);
            for (Teleport before : teleports) {
                double least = before.who.equals(id) ? Math.max(same, any) : any;
                if (now - before.at < least) problem(String.format(Locale.ROOT, "it teleports to %s %.1f seconds after the last time, and it has to wait for %.1f", who.getName(), (now - before.at) / 20, least / 20));
            }
        }
        teleports.add(new Teleport(id, why, now));
        if (why != null) awaited = who;
    }

    /** Ticks. Each heart that was left makes them shorter, but never by more than half. */
    private double pause(BloodSetting setting) {
        return mode.config().ticks(setting) * Math.max(0.5, 1 - mode.config().number(BloodSetting.HEART_TELEPORTS) * mode.mind().teleports().hearts()) - 1;
    }

    /** Where it turns up has to be close to them, and nothing they could have seen. */
    private void lookAtTeleport() {
        if (awaited == null || mode.mind() == null || mode.mind().teleports().isOnItsWay()) return;
        Player to = awaited;
        awaited = null;
        if (!mode.isPlaying(to)) return;
        double far = mode.giant().distance(to.getLocation());
        if (far > mode.config().number(BloodSetting.TELEPORT_MOST) + 0.5) {
            strays++;
            note(String.format(Locale.ROOT, "there was no place for it close to %s, so it turned up %.0f blocks away", to.getName(), far));
        } else if (Sight.sees(mode.land(), to.getEyeLocation(), mode.giant().at())) {
            problem("it turned up where " + to.getName() + " could see it");
        }
    }

    /** Whoever was hit so far, one after the other. */
    List<Hit> hits() {
        return hits;
    }

    List<Teleport> teleports() {
        return teleports;
    }

    /** How often it had to turn up further away from somebody than it should. */
    int strays() {
        return strays;
    }

    private void play() {
        long until = System.nanoTime() + PLAY_NANOS;
        for (int i = 1; ; i++) {
            lookAtTeleport();
            scene.watch();
            if (!script.tick()) {
                close();
                return;
            }
            lookAtScreens();
            lookAtReport();
            // The mode manager plays the next tick by itself, so that the stand-ins are never a step behind
            if (!scene.fast || !mode.isActive() || mode.isPreparing() || i >= scene.atOnce() || System.nanoTime() > until) return;
            long from = System.nanoTime();
            mode.onTick();
            time(System.nanoTime() - from);
        }
    }

    /** Whatever happens, what they have on their screens has to make sense. */
    private void lookAtScreens() {
        for (Player player : cast) {
            String wrong = ScreenCheck.wrong(what -> mode.hud().value(player.getUniqueId(), what));
            if (wrong != null) problem("on the screen of " + player.getName() + ", " + wrong);
        }
    }

    /** Staff can ask at any time how the night is going. */
    private void lookAtReport() {
        if (++asked % ASKS != 0 || !mode.isActive()) return;
        String report = BloodReport.of(mode).stream().map(BloodReport.Line::text).collect(Collectors.joining("\n"));
        if (NOTHING.matcher(report).find()) problem("the report about the night has a hole in it: " + report);
        for (Player player : mode.playing()) if (!report.contains(player.getName())) problem("the report about the night says nothing about " + player.getName());
    }

    private void time(long nanos) {
        if (ticks == took.length) took = Arrays.copyOf(took, ticks * 2);
        took[ticks++] = nanos;
    }

    /** How much of the server's time the night has taken so far, in milliseconds a tick. */
    double cost() {
        return Arrays.stream(took, ticksBefore, ticks).average().orElse(0) / 1e6;
    }

    /** The same in words. */
    String times() {
        return times(ticksBefore);
    }

    private String times(int from) {
        long[] sorted = Arrays.copyOfRange(took, from, ticks);
        if (sorted.length == 0) return "server time: not a single tick";
        Arrays.sort(sorted);
        return String.format(Locale.ROOT, "server time: %.2f ms a tick, 99 of 100 ticks under %.1f ms, the slowest %.1f ms",
                Arrays.stream(sorted).average().orElse(0) / 1e6, sorted[(int) (sorted.length * 0.99)] / 1e6, sorted[sorted.length - 1] / 1e6);
    }

    private void close() {
        sendAway();
        if (mode.isActive()) plugin.getModeManager().stopActiveMode();
        mode.standIns(List.of());
        // Without what the scene has pretended
        mode.config().load();
        List<String> wrong = problems.get(scene.title);
        report.accept((wrong.isEmpty() ? "  passed: " : "  FAILED: ") + scene.title);
        notes.forEach(note -> report.accept("    " + note));
        wrong.forEach(problem -> report.accept("    " + problem));
        stage = Stage.HEAL;
    }

    /** Something that is only there for the scene, like a boat. */
    void brings(Entity guest) {
        guest.setPersistent(false);
        guests.add(guest);
    }

    private void sendAway() {
        guests.forEach(Entity::remove);
        guests.clear();
    }

    void problem(String what) {
        List<String> here = problems.computeIfAbsent(scene == null ? "The world afterwards" : scene.title, title -> new ArrayList<>());
        if (here.size() < MOST_PROBLEMS && !here.contains(what)) here.add(what);
    }

    /** Something worth knowing that is not a problem. */
    void note(String what) {
        notes.add(what);
    }

    // ---- What the stand-ins do ----

    /**
     * Shows an event to the listeners of the modes only: nobody else can do anything with a player who is not there.
     *
     * @return the event
     */
    <E extends Event> E show(E event) {
        for (RegisteredListener listener : event.getHandlers().getRegisteredListeners()) {
            if (listener.getPlugin() != plugin || !HEAR.contains(listener.getListener().getClass().getPackageName())) continue;
            try {
                listener.callEvent(event);
            } catch (org.bukkit.event.EventException e) {
                plugin.getLogger().log(Level.SEVERE, "[Blood Night] a fake player's " + event.getEventName() + " went wrong", e.getCause());
            }
        }
        return event;
    }

    /** A stand-in puts a block down, as a player would. */
    void build(StandIn actor, int x, int y, int z, Material what) {
        build(actor, x, y, z, what.createBlockData());
    }

    void build(StandIn actor, int x, int y, int z, BlockData what) {
        Block block = world.getBlockAt(x, y, z);
        if (isKept(block)) return;
        BlockState was = block.getState();
        remember(block);
        standing.put(Place.pack(x, y, z), what.getMaterial());
        block.setBlockData(what, false);
        show(new BlockPlaceEvent(block, was, block.getRelative(BlockFace.DOWN), new ItemStack(what.getMaterial()), actor.player, true, EquipmentSlot.HAND));
    }

    /**
     * Makes something of a place for as long as the night lasts, without anybody doing it. The night puts the land back by itself
     * after that, also when the server crashes, so this is for whatever is big.
     */
    void lay(int x, int y, int z, net.minecraft.world.level.block.state.BlockState what) {
        mode.land().build(new BlockPos(x, y, z), what, false);
    }

    /** A stand-in is about to change something. When the giant was there before them, what counts is what that was at first. */
    private void remember(Block block) {
        int x = block.getX(), y = block.getY(), z = block.getZ();
        long place = Place.pack(x, y, z);
        if (built.containsKey(place)) return;
        BlockState was = block.getState();
        var atFirst = mode.land() != null && mode.land().record().has(place) ? before.was(x, y, z) : null;
        if (atFirst != null) was.setBlockData(atFirst.asBlockData());
        built.put(place, was);
    }

    /** Whatever has something in it stays where it is: this is a real world, and it may belong to somebody. */
    private static boolean isKept(Block block) {
        return block.getState() instanceof TileState;
    }

    /** A stand-in breaks a block, its own or one of the land. The land is put right by the test, as players may break what they like. */
    void dig(StandIn actor, int x, int y, int z) {
        Block block = world.getBlockAt(x, y, z);
        if (block.isEmpty() || isKept(block)) return;
        remember(block);
        standing.remove(Place.pack(x, y, z));
        show(new BlockBreakEvent(block, actor.player));
        block.setType(Material.AIR, false);
    }

    /** A stand-in empties a bucket of water somewhere. What is there has to go first. */
    void pour(StandIn actor, int x, int y, int z) {
        Block block = world.getBlockAt(x, y, z);
        if (isKept(block)) return;
        remember(block);
        standing.put(Place.pack(x, y, z), Material.WATER);
        show(new PlayerBucketEmptyEvent(actor.player, block, block.getRelative(BlockFace.DOWN), BlockFace.UP, Material.WATER_BUCKET, new ItemStack(Material.BUCKET), EquipmentSlot.HAND));
        block.setType(Material.WATER, false);
    }

    /** What players have built has to be there when the land is back. */
    private void lookAtBuildings() {
        List<String> wrong = problems.get(scene.title);
        int before = wrong.size();
        standing.forEach((place, what) -> {
            Material now = world.getType(Place.x(place), Place.y(place), Place.z(place));
            if (now != what) problem(what.getKey().getKey() + " that was built at " + Place.x(place) + " " + Place.y(place) + " " + Place.z(place)
                    + " did not come back, there is " + now.getKey().getKey());
        });
        if (wrong.size() > before) report.accept("  FAILED: " + scene.title + ", afterwards");
        for (String problem : wrong.subList(before, wrong.size())) report.accept("    " + problem);
    }

    private void takeAway() {
        List<BlockState> all = new ArrayList<>(built.values());
        for (BlockState was : all.reversed()) was.update(true, false);
        built.clear();
        standing.clear();
    }

    // ---- What is left of it ----

    @SuppressWarnings({"deprecation", "removal"}) // only to compare them, by their names
    private Map<String, String> rules() {
        Map<String, String> rules = new LinkedHashMap<>();
        for (String rule : world.getGameRules()) rules.put(rule, String.valueOf(world.getGameRuleValue(rule)));
        return rules;
    }

    /** The rules of the world and its clock have to be as they were. */
    private void lookAtWorld() {
        scene = null;
        Map<String, String> now = rules();
        rules.forEach((rule, was) -> {
            if (!was.equals(now.get(rule))) problem("the rule " + rule + " was " + was + " and is now " + now.get(rule));
        });
        long passed = world.getFullTime() - time, most = Bukkit.getCurrentTick() - began + 40;
        if (passed < 0 || passed > most) problem("the clock of the world was moved by " + passed + " ticks");
    }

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
        int small = 0, wrong = 0;
        for (Difference difference : differences) {
            BlockPos at = difference.pos();
            boolean ours = records.stream().anyMatch(record -> record.has(Place.pack(at.getX(), at.getY(), at.getZ())));
            if (difference.overgrown() || !ours && (difference.small() || difference.covered() && before.putBack(difference))) {
                small++;
                continue;
            }
            if (wrong++ >= LISTED) continue;
            // What was never written down may be the work of something else, like a piston, so it is left alone
            boolean back = ours && before.putBack(difference);
            problem(difference + (ours ? ", which was not put back right" : ", which was never written down")
                    + (back ? " (put right now)" : " (left as it is)"));
        }
        if (wrong > LISTED) problem(wrong + " blocks in all are not what they were");
        if (small > 0) report.accept("  " + small + " blocks were changed a little by the game itself, like plants that grow");
        end(null);
    }

    /** Breaks off and puts everything back at once. */
    void stop(String why) {
        if (over) return;
        sendAway();
        // Between two nights a mode that runs is not ours
        if (stage == Stage.PLAY && plugin.getModeManager().getActiveMode() == mode) plugin.getModeManager().stopActiveMode();
        if (stage != Stage.LOAD) {
            mode.healNow();
            takeAway();
        }
        end(why);
    }

    private void end(String why) {
        over = true;
        cancel();
        mode.config().load();
        mode.standIns(List.of());
        mode.test(null);
        plugin.getLogger().removeHandler(ears);
        HandlerList.unregisterAll(this);
        plugin.getModeManager().getPendingCleanups().remove(stopNow);
        for (int[] ticket : tickets) world.removePluginChunkTicket(ticket[0], ticket[1], plugin);
        if (why != null) {
            report.accept("Self-test stopped, " + why + ". What it did to the land has been put back.");
            return;
        }
        if (ticks > 0) report.accept("  " + times(0));
        List<String> after = problems.getOrDefault("The world afterwards", List.of());
        after.forEach(problem -> report.accept("  PROBLEM: " + problem));
        int wrong = problems.values().stream().mapToInt(List::size).sum();
        report.accept(wrong == 0 ? "Self-test passed: every block is what it was and nothing is left behind."
                : "Self-test FAILED: " + wrong + " problem(s).");
    }
}
