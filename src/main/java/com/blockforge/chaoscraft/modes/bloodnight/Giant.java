package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.dodge.HitBody;
import com.blockforge.chaoscraft.api.dodge.ModelHost;
import com.blockforge.chaoscraft.api.path.Ground;
import com.blockforge.chaoscraft.api.path.Physique;
import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Route;
import com.blockforge.chaoscraft.api.path.RouteFinder.Trip;
import com.blockforge.chaoscraft.api.path.Scout;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.path.Walker;
import com.blockforge.chaoscraft.api.terrain.HeldChunks;
import com.blockforge.chaoscraft.api.terrain.Terrain;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Cue;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Move;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;

/**
 * The giant itself: where it is, how it gets about, what it looks like and what can be heard of it. Where it wants
 * to be and why is up to its {@link GiantMind}.
 *
 * <p>It works out by itself where it is. Its model and the unseen mob that takes its hits only follow that, so a
 * night goes on just the same when nobody sees it, and can be played faster than usual.
 */
final class Giant implements Ground {
    /** What can be heard in its animations, by the names they have there. Its screams depend on what it screams for. */
    static final Map<String, Text> SOUNDS = Map.ofEntries(Map.entry("step", Text.STEP), Map.entry("thud", Text.STEP), Map.entry("kneel", Text.STEP),
            Map.entry("scrape", Text.CLAWS), Map.entry("crack", Text.BONES), Map.entry("click", Text.JAWS), Map.entry("tap", Text.TAP),
            Map.entry("swipe", Text.SWIPE), Map.entry("lunge", Text.SWIPE), Map.entry("slam", Text.SLAM), Map.entry("fall", Text.SLAM), Map.entry("bite", Text.BITE), Map.entry("rip", Text.RIPS));
    /** These are its voice. */
    static final List<String> SCREAMS = List.of("scream", "shriek");

    private static final String TAG = "chaoscraft_giant";
    /** Chunks to each side of it that are kept loaded. */
    private static final int HELD = 2;
    /** With so many blocks between them and nothing else it is close enough to somebody, at its usual size. */
    static final int NEAR = 3;
    /** It digs down so far from somebody, in blocks. */
    private static final int SHAFT_FROM = 6, SHAFT_TO = 14;
    /** Ticks until it looks for a way again when it has none, and when it is so close on the heels of somebody, in blocks. */
    private static final int SOON = 5, HEELS = 12;
    /** For so many ticks nothing is too hard for it when it breaks out of something, unless it is this close to where it wants to be: walls are worth something. */
    private static final int BREAKS_OUT = 30, CLOSE = 14;
    /** Faster than this it runs, and slower than this it stands, in blocks a second. */
    private static final double RUNS = 5, STANDS = 0.4;
    /** How much slower or faster than it was made an animation can be. */
    private static final double SLOWEST = 0.25, FASTEST = 2.7, TEARS = 0.6;
    /** However fast it is, a step takes at least so long, in seconds. Anything shorter would only be a blur. */
    private static final double STEP = 0.2;
    /** Ticks it looks the same at least. */
    private static final int SAME = 4;
    /** It does not get on when it has been in the same place for so many ticks, give or take so many blocks. */
    private static final int STAYS = 15;
    private static final double PLACE = 2;
    /** It turns all of itself to look at something that is further to its side than this, in degrees. */
    private static final float ASIDE = Neck.SIDE / 3;
    /** How high its eyes are when it stands, and how far ahead of it its mouth is, in blocks. */
    static final double EYES = 9.6;
    private static final double MOUTH = 2;
    /** Blocks that fly apart, and that can be heard to break, in one tick. */
    private static final int DUST = 8, CRACKS = 2;
    /** When it goes right through so many firm blocks at once that is a crash, and there is no other one for so many ticks. */
    private static final int CRASH = 3, CRASHES = 10;
    /** When everybody has to hear it, a scream sounds as if it were no further away than this share of how far it can be heard. */
    private static final double EVERYWHERE = 0.2;
    /** What is left of it for a moment when it is gone all at once, and what glows in that for so many ticks. */
    private static final Particle.DustOptions SMOKE = new Particle.DustOptions(Color.fromRGB(0x5A0004), 4);
    private static final Color SPARKS = Color.fromRGB(0xB00808);
    private static final int PUFFS = 160, GLOWS = 14;
    /** How far it sinks into the ground, in blocks, and how many ticks that takes when it is in a hurry and when the night is over. */
    private static final double DEEP = 14;
    static final int DIVING = 16;
    private static final int SINKING = 50;

    private final BloodNightMode mode;
    private final ChaosCraftPlugin plugin;
    private final Terrain land;
    private final HeldChunks chunks;
    private final Random random = new Random();
    private final Map<Pose, Move> moves = GiantMoves.read();
    private final Walker walker;

    // What the settings say
    private final Map<Gait, Physique> bodies = new EnumMap<>(Gait.class);
    private Toughness toughness;
    private Scout scout;
    private double size;
    private int again, againBelow, free;

    private ModelHost model;
    private Glow glow;
    private HitBody body;
    private double health;
    private boolean dead;
    private int age;
    /** How far it is in the ground, for how many ticks it still goes down, and whether it is all the way in, so that it is nowhere. */
    private double sunk;
    private int diving;
    private boolean gone;
    /** How much faster than usual it runs, and how much stronger it is. */
    private double faster = 1, stronger = 1;
    /** It cannot be shown, and that has been said. */
    private boolean unseen;

    /** Where it wants to be, if anywhere, and how it goes there. */
    private boolean wants;
    private int toX, toY, toZ, near;
    private Gait gait = Gait.WANDER;
    /** It may go under the ground for that. */
    private boolean burrows = true;
    /** It runs straight on and does not look for another way. */
    private boolean straight;
    /** The way it goes and where that leads, and when it last looked for one and to where. */
    private Route way = Route.NONE;
    private long wayTo = Long.MIN_VALUE, askedFor;
    private int askedAt = -1000;

    /** What it does, how many seconds it has been doing that, how fast, and how often it has begun something. */
    private Pose pose = Pose.IDLE, rests = Pose.IDLE;
    private double at, tempo = 1;
    private int begun, same;
    /** It does something once. It stays where it is for that, unless it does it while it runs on. */
    private boolean acts, strides;
    /** What it screams while it does. */
    private Text voice;
    /** How fast it has been lately, in blocks a second. */
    private double pace;
    /** Where it has been for a while, and for how many ticks. */
    private Location place;
    private int stays;
    private Neck neck;
    private Location watches;
    private int screamsIn;
    /** When its big scream could last be heard. */
    private int screamed = -1000;
    /** For so many ticks somebody still hears it laugh. Nobody would if it screamed over that. */
    private int laughs;

    /** How often it has come out somewhere else. */
    private int turnedUp;
    /** What the model was told last. */
    private int shownAt = -1, shown = -1;
    private double shownTempo = 1;
    private int dust, cracks, crashed = -CRASHES;

    Giant(BloodNightMode mode, Toughness toughness, Location from) {
        this.mode = mode;
        this.plugin = mode.plugin();
        this.land = mode.land();
        this.chunks = new HeldChunks(plugin);
        this.walker = new Walker(this, Gait.WANDER.physique(mode.config()::number), 1);
        load(toughness);
        health = mode.config().number(BloodSetting.GIANT_HEALTH);
        screamsIn = pause();
        put(from, Stance.UPRIGHT);
    }

    /** Is there from now on, wherever it was before. */
    private void put(Location at, Stance stance) {
        walker.place(at.getX(), at.getY(), at.getZ(), at.getYaw(), stance);
        neck = new Neck(at.getYaw());
        watches = null;
        pace = 0;
        chunks.follow(at, HELD);
        body = new HitBody(at, height(), List.of(TAG), this::hit);
        model = figure(at);
        shown = -1;
    }

    /** Its model, or null when it cannot be shown. */
    private ModelHost figure(Location from) {
        if (!ModelHost.canShow(GiantMoves.MODEL)) {
            if (!unseen) plugin.getLogger().warning("[Blood Night] ModelEngine does not have the model " + GiantMoves.MODEL + ", so nobody can see the giant.");
            unseen = true;
            return null;
        }
        try {
            ModelHost figure = ModelHost.spawn(from, GiantMoves.MODEL, (float) size, mode.config().whole(BloodSetting.SEEN_FROM));
            glow = new Glow(figure, mode.config());
            return figure;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "[Blood Night] The giant cannot be shown", e);
            return null;
        }
    }

    /** Picks up what the settings say now. How big it is only counts for the next one. */
    void load(Toughness toughness) {
        BloodConfig config = mode.config();
        this.toughness = toughness;
        if (size == 0) size = config.number(BloodSetting.GIANT_SIZE);
        again = config.ticks(BloodSetting.LOOKS_AGAIN);
        againBelow = config.ticks(BloodSetting.LOOKS_BELOW);
        free = config.ticks(BloodSetting.FREE_AFTER);
        scout = new Scout(plugin, land, toughness);
        grow();
    }

    /** Is so big from now on. That can be seen when it comes out somewhere the next time. */
    void size(double size) {
        this.size = size;
        grow();
    }

    /** How fast and how strong it is from now on. */
    private void grow() {
        BloodConfig config = mode.config();
        for (Gait each : Gait.values()) {
            bodies.put(each, each.physique(setting -> switch (setting) {
                case GIANT_SIZE -> size;
                case RUNS -> config.number(setting) * faster;
                case STRENGTH -> config.number(setting) * stronger;
                default -> config.number(setting);
            }));
        }
        walker.body(bodies.get(gait), config.whole(BloodSetting.MOST_BLOCKS));
    }

    // ---- What it is told ----

    /** Goes to somebody or something, and keeps going there until it is told something else. */
    void go(Gait gait, int x, int y, int z) {
        go(gait, x, y, z, near());
    }

    /** @param near it is there with so many blocks between them */
    void go(Gait gait, int x, int y, int z, int near) {
        wants = true;
        straight = false;
        walker.pace(Double.MAX_VALUE);
        toX = x;
        toY = y;
        toZ = z;
        if (near != this.near) wayTo = Long.MIN_VALUE;
        this.near = near;
        if (gait == this.gait) return;
        this.gait = gait;
        walker.body(bodies.get(gait), mode.config().whole(BloodSetting.MOST_BLOCKS));
        askedAt = -1000;
    }

    /** Whether it may dig itself a tunnel to get somewhere from now on. When it is in one already it still gets out of it. */
    void burrows(boolean may) {
        if (may == burrows) return;
        burrows = may;
        wayTo = Long.MIN_VALUE;
        askedAt = -1000;
    }

    /** Runs somewhere right now. It does not wait until it is time to look for a way again. */
    void run(Location to) {
        go(Gait.HUNT, to.getBlockX(), to.getBlockY(), to.getBlockZ(), 1);
        askedAt = -1000;
    }

    /** On the way it goes right now it is no faster than that. @param most blocks a second */
    void pace(double most) {
        walker.pace(most);
    }

    /** Where it ends up when it runs towards a place in a straight line: there, or in front of something it would have to go around or tear down. */
    Location straight(Location to) {
        return end(walker.straight(to.getX(), to.getY(), to.getZ()));
    }

    /**
     * Runs right at somebody when there is a straight way to them, whatever it did before.
     *
     * @param gait in what way it runs. On its feet or on all fours it has to be already
     * @param off  it has to get so close to the place, in blocks
     * @param pace no faster than this, in blocks a second
     * @return false when there is none. Then it goes on as before
     */
    boolean steers(Gait gait, Location to, double off, double pace) {
        if (gait != this.gait) go(gait, to.getBlockX(), to.getBlockY(), to.getBlockZ());
        Route on = walker.straight(to.getX(), to.getY(), to.getZ());
        if (!Charge.gets(seen(end(on), size, to), size, off, Aim.TALL)) return false;
        runs(gait, on);
        walker.pace(pace);
        return true;
    }

    /** Runs somewhere in a straight line right now, over every step in the ground. @return see {@link #straight(Location)} */
    Location runStraight(Location to) {
        return runs(Gait.HUNT, walker.straight(to.getX(), to.getY(), to.getZ()));
    }

    private Location runs(Gait gait, Route on) {
        Location end = end(on);
        go(gait, end.getBlockX(), end.getBlockY(), end.getBlockZ(), 1);
        // Whatever it was looking for does not count any more
        scout.forget();
        straight = true;
        way = on;
        wayTo = goal();
        askedAt = age;
        walker.follow(on);
        return end;
    }

    private Location end(Route way) {
        return new Location(land.world, way.last().x() + 0.5, way.last().y(), way.last().z() + 0.5);
    }

    /** Leaps at a place through whatever is in between, and is there after so many ticks. It can do something else while it is in the air. */
    void leap(Location to, int ticks) {
        leaveWay();
        walker.leapTo(to.getX(), to.getY(), to.getZ(), ticks);
    }

    /** Stays where it is. @param rests what it looks like then */
    void stand(Pose rests) {
        this.rests = rests;
        if (wants) leaveWay();
    }

    /** Looks at something, as far as its neck lets it. Null for straight ahead. */
    void watch(Location what) {
        watches = what;
    }

    /** Looks at something and turns all of itself to it, a little more with each tick. */
    void face(Location what) {
        watches = what;
        walker.turnTo(what.getX(), what.getZ());
    }

    /** Stands still all at once, goes down on its hands and turns to something. */
    void drawUp(Location what) {
        stand(Pose.CROUCH);
        pace = 0;
        face(what);
    }

    /**
     * Does something once, and stays where it is until that is over.
     *
     * @param voice what it screams while it does, or null for nothing
     * @return a number to ask with how far it is, see {@link #moment}
     */
    int act(Pose pose, Text voice) {
        acts = true;
        strides = false;
        this.voice = voice;
        begin(pose);
        return begun;
    }

    /**
     * Does something once while it runs on.
     *
     * @param tempo how fast it does that next to how it was made
     * @return see {@link #act}
     */
    int stride(Pose pose, double tempo) {
        int act = act(pose, null);
        strides = true;
        tempo(tempo);
        return act;
    }

    /** From now on what it does goes that fast, next to how it was made. */
    void tempo(double tempo) {
        this.tempo = tempo;
    }

    /** For how many seconds it has been doing what it began under that number, or -1 when that is over or it was broken off. */
    double moment(int act) {
        return acts && begun == act ? at : -1;
    }

    /** For how many seconds it has been doing whatever it does only once, or -1 when it does nothing like that. */
    double moment() {
        return acts ? at : -1;
    }

    /** Whatever it is in the middle of, it leaves that. */
    void breakOff() {
        if (diving == 0) acts = false;
    }

    /** From now on it runs this much faster than the settings say. */
    void faster(double times) {
        faster = times;
        grow();
    }

    /** From now on it is this much stronger than the settings say. */
    void stronger(double times) {
        stronger = times;
        grow();
    }

    /** Goes into the ground where it is. After {@link #DIVING} ticks it is nowhere, until it {@link #rise comes out} somewhere else. */
    void dive() {
        if (dead || gone || diving > 0) return;
        leaveWay();
        act(Pose.BURROW, null);
        diving = DIVING;
    }

    /** Comes out of the ground somewhere. @param voice what it screams then, or null for nothing */
    void rise(Location at, Text voice) {
        if (!dead) come(at, Stance.UPRIGHT, Pose.EMERGE, voice);
    }

    /** Is gone all at once, until it {@link #turnUp turns up} somewhere else. */
    void vanishAtOnce() {
        if (dead || gone) return;
        laughs = 0;
        leaveWay();
        puff();
        acts = false;
        diving = 0;
        sunk = 0;
        gone = true;
        vanish();
    }

    /** Is somewhere all at once, and screams there. @return see {@link #act} */
    int turnUp(Location at, Text voice) {
        int act = come(at, Stance.UPRIGHT, Pose.ROAR, voice);
        puff();
        return act;
    }

    /** Everybody who is close sees that. */
    private void puff() {
        if (mode.isFast()) return;
        Location middle = place(0, EYES / 2, 0);
        land.world.spawnParticle(Particle.DUST, middle, PUFFS, 1.4 * size, 2.6 * size, 1.4 * size, 0, SMOKE);
        land.world.spawnParticle(Particle.LARGE_SMOKE, middle, PUFFS / 2, 1.2 * size, 2.4 * size, 1.2 * size, 0.02);
        land.world.spawnParticle(Particle.TRAIL, middle, PUFFS / 2, 1.6 * size, 2.8 * size, 1.6 * size, 0, new Particle.Trail(middle, SPARKS, GLOWS));
    }

    /** Falls down to a place from the hole it has dug above it. @return see {@link #act} */
    int drop(Location at, Text voice) {
        return come(at, Stance.UPRIGHT, Pose.DROP, voice);
    }

    /** Is somewhere in the middle of the rock, and breaks out of it as soon as it goes on. */
    void breakOut(Location at, Stance stance, Text voice) {
        if (dead) return;
        come(at, stance, null, null);
        walker.burst(BREAKS_OUT);
        if (voice != null) scream(voice, false);
    }

    /** @param pose what it does when it is there, or null for nothing */
    private int come(Location at, Stance stance, Pose pose, Text voice) {
        leaveWay();
        vanish();
        gone = false;
        diving = 0;
        sunk = 0;
        turnedUp++;
        put(at, stance);
        if (pose != null) return act(pose, voice);
        acts = false;
        begin(pose());
        return begun;
    }

    /** Where it went into the ground, or right above the place where it is. */
    Location out() {
        Location at = at();
        at.setY(Math.max(land.level.getMinY(), land.ground(at.getBlockX(), at.getBlockZ())) + 1);
        return at;
    }

    private void leaveWay() {
        wants = false;
        way = Route.NONE;
        wayTo = Long.MIN_VALUE;
        scout.forget();
        walker.stop();
    }

    // ---- One tick ----

    void tick() {
        age++;
        dust = cracks = 0;
        if (gone) return;
        if (laughs > 0 && --laughs == 0) scream(Text.BIG_SCREAM, false);
        if (diving > 0) {
            sunk += DEEP * size / DIVING;
            if (--diving == 0) {
                acts = false;
                gone = true;
                vanish();
                return;
            }
        } else if (acts && !strides) {
            walker.stay();
        } else {
            findWay();
            walker.tick();
        }
        if (walker.broke() >= CRASH) crashes();
        pace += (walker.strode() * 20 - pace) * 0.35;
        if (place == null || distance(place) > PLACE) {
            place = at();
            stays = 0;
        } else {
            stays++;
        }
        if (!acts && !dead) look();
        moveOn();
        turnHead();
        if (!acts && !dead && laughs == 0 && mode.phase() != Phase.SILENCE && --screamsIn <= 0) {
            screamsIn = pause();
            scream(Text.NATURAL_SCREAM, false);
            mode.screamed();
        }
        chunks.follow(at(), HELD);
        show();
    }

    /** It has gone right through something. */
    private void crashes() {
        if (age - crashed < CRASHES || walker.stance().isUnderground()) return;
        crashed = age;
        mode.noise(Text.RIPS, place(0, EYES / 2, 1), random.nextDouble() * 0.2 - 0.1);
    }

    /** One tick in which the night stands still. */
    void hold() {
        if (gone) return;
        pace = 0;
        if (!acts && !dead) look();
        show();
    }

    /** Follows the way that was found, and looks for a new one every now and then. */
    private void findWay() {
        Route found = scout.take();
        if (found != null) {
            way = found;
            wayTo = askedFor;
            walker.follow(found);
        }
        if (!wants || walker.isLeaping() || scout.isBusy() || straight && !walker.isLost()) return;
        long to = goal();
        boolean moved = to != wayTo;
        if (!moved && walker.isThere() && way.arrives()) return;
        boolean lost = walker.isLost() || walker.isThere() && moved;
        double left = distance(toX + 0.5, toY, toZ + 0.5);
        if (age - askedAt < (lost ? SOON : moved && left <= HEELS ? Math.min(SOON, again) : walker.stance().isUnderground() ? againBelow : again)) return;
        askedAt = age;
        askedFor = to;
        scout.look(bodies.get(gait), new Trip(walker.blockX(), walker.blockY(), walker.blockZ(), walker.stance(), walker.isTearing(), toX, toY, toZ, near,
                mode.config().on(BloodSetting.BREAKS), burrows, Gait.scaled(SHAFT_FROM, size), Gait.scaled(SHAFT_TO, size)), mode.isFast());
        // What holds it does not get any time for that
        if (walker.held() >= free && left > CLOSE * size) walker.burst(BREAKS_OUT);
    }

    private long goal() {
        return BlockPos.asLong(toX, toY, toZ);
    }

    // ---- What it does to the land ----

    @Override
    public long cell(int x, int y, int z) {
        return toughness.of(land.state(x, y, z));
    }

    @Override
    public boolean tear(int x, int y, int z) {
        BlockState was = land.state(x, y, z);
        if (was == null || Toughness.blocked(toughness.of(was))) return false;
        if (was.isAir()) return true;
        if (!land.burn(new BlockPos(x, y, z))) return false;
        if (mode.isFast()) return true;
        BlockData data = was.asBlockData();
        if (dust++ < DUST) land.world.spawnParticle(Particle.BLOCK, x + 0.5, y + 0.5, z + 0.5, 10, 0.4, 0.4, 0.4, 0.1, data);
        if (cracks++ < CRACKS) land.world.playSound(new Location(land.world, x + 0.5, y + 0.5, z + 0.5), data.getSoundGroup().getBreakSound(), SoundCategory.BLOCKS, 2.5f, 0.6f);
        return true;
    }

    /**
     * Tears out what is around a place, the closest first.
     *
     * @param work when that was so much work it is enough, see {@link Toughness}
     * @return what it has torn out
     */
    List<Torn> rip(double x, double y, double z, double radius, int work) {
        List<Torn> all = new ArrayList<>();
        if (!mode.config().on(BloodSetting.BREAKS)) return all;
        for (int cx = floor(x - radius); cx <= floor(x + radius); cx++) {
            for (int cy = floor(y - radius); cy <= floor(y + radius); cy++) {
                for (int cz = floor(z - radius); cz <= floor(z + radius); cz++) {
                    double off = Math.sqrt((cx + 0.5 - x) * (cx + 0.5 - x) + (cy + 0.5 - y) * (cy + 0.5 - y) + (cz + 0.5 - z) * (cz + 0.5 - z));
                    BlockState was = off > radius + 0.5 ? null : land.state(cx, cy, cz);
                    if (was != null && isThere(toughness.of(was))) all.add(new Torn(cx, cy, cz, was, off));
                }
            }
        }
        all.sort(Comparator.comparingDouble(Torn::off));
        List<Torn> torn = new ArrayList<>();
        for (Torn one : all) {
            work -= Toughness.work(toughness.of(one.was));
            if (work < 0) break;
            if (tear(one.x, one.y, one.z)) torn.add(one);
        }
        return torn;
    }

    /** Is a block something it can tear out, however soft that is? */
    static boolean isThere(long cell) {
        return Toughness.work(cell) > 0 || Toughness.soft(cell);
    }

    /** A block it has torn out, and how far that was from the middle of it all. */
    record Torn(int x, int y, int z, BlockState was, double off) {}

    private static int floor(double at) {
        return (int) Math.floor(at);
    }

    /** Does it go through walls as if they were not there? */
    boolean rips() {
        return mode.config().on(BloodSetting.BREAKS) && mode.config().on(BloodSetting.RIPS);
    }

    /** And through that block as well? */
    boolean rips(Location block) {
        return rips() && !Toughness.blocked(cell(block.getBlockX(), block.getBlockY(), block.getBlockZ()));
    }

    /** Does a block stop its claws? What has contents never breaks and it squeezes past that, so nobody can be safe behind it. */
    static boolean stops(BlockState state, Toughness toughness) {
        return state != null && !state.hasBlockEntity() && Toughness.firm(toughness.of(state)) > 0;
    }

    boolean isWall(int x, int y, int z) {
        return stops(land.state(x, y, z), toughness);
    }

    /** The middle of the first block between two places that {@link #stops stops} it, or null when nothing is in the way. Those that the places are in do not count. */
    Location wall(Location from, Location to) {
        Location[] wall = new Location[1];
        Sight.through((x, y, z) -> {
            if (!isWall(x, y, z)) return 0;
            wall[0] = new Location(land.world, x + 0.5, y + 0.5, z + 0.5);
            return 1;
        }, from.getX(), from.getY(), from.getZ(), to.getX(), to.getY(), to.getZ());
        return wall[0];
    }

    /** Is there enough room above it to get up? */
    boolean hasHeadroom() {
        if (walker.stance() == Stance.UPRIGHT) return true;
        Room up = room();
        int x = walker.blockX(), y = walker.blockY(), z = walker.blockZ(), side = up.width() / 2;
        for (int cx = x - side; cx <= x + side; cx++) {
            for (int cz = z - side; cz <= z + side; cz++) {
                for (int cy = y + up.clear(); cy < y + up.height(); cy++) if (Toughness.firm(cell(cx, cy, cz)) > 0) return false;
            }
        }
        return true;
    }

    // ---- What it looks like ----

    /** Looks like what it is doing. */
    private void look() {
        same--;
        Pose now = pose();
        if (now != pose && (same <= 0 || now == Pose.LEAP)) begin(now);
        Move move = moves.get(pose);
        tempo = move.speed() == 0 ? 1 : Math.clamp(pace / size / move.speed(), walker.isTearing() ? TEARS : SLOWEST, fastest(move));
    }

    /** So many times as fast as it was made one of its moves can be. If it goes any faster than that its feet slide. */
    static double fastest(Move move) {
        return Math.min(FASTEST, move.length() / STEP);
    }

    private Pose pose() {
        double pace = this.pace / size;
        return switch (walker.stance()) {
            case FLAT -> Pose.FLAT;
            case SHAFT -> Pose.BURROW;
            case FOURS, TUNNEL -> pace > STANDS || walker.isTearing() ? Pose.HUNT : Pose.CROUCH;
            case UPRIGHT -> {
                if (walker.isLeaping() || walker.isFalling()) yield Pose.LEAP;
                if (walker.isSwimming()) yield Pose.HUNT;
                if (walker.isClimbing()) yield Pose.CLIMB;
                if (pace > RUNS) yield Pose.RUN;
                yield walker.isTearing() ? Pose.TEAR : pace > STANDS ? Pose.WALK : rests;
            }
        };
    }

    private void begin(Pose pose) {
        this.pose = pose;
        at = 0;
        tempo = 1;
        same = SAME;
        begun++;
    }

    /** Goes on with what it does, and lets players hear it. */
    private void moveOn() {
        Move move = moves.get(pose);
        double before = at;
        at += tempo / 20;
        for (Cue cue : move.between(before, at)) heard(cue);
        if (at < move.length()) return;
        if (move.loops()) {
            at -= move.length();
        } else if (!dead) {
            acts = false;
            same = 0;
            look();
        }
    }

    private void heard(Cue cue) {
        if (SCREAMS.contains(cue.name())) {
            if (voice != null) scream(voice, false);
        } else if (SOUNDS.containsKey(cue.name())) {
            mode.noise(SOUNDS.get(cue.name()), place(cue.right(), cue.up(), cue.ahead()), random.nextDouble() * 0.16 - 0.08);
        }
    }

    private void turnHead() {
        float side = neck.turn(walker.yaw(), head(0), dead ? null : watches, pose.looks);
        // It turns all of itself when it has nothing better to do
        if (!acts && !dead && walker.isThere() && !walker.isClimbing() && Math.abs(side) > ASIDE) walker.turnTo(walker.yaw() + side);
    }

    /** Puts the model and the mob where it is, once in each tick of the server. */
    private void show() {
        int now = Bukkit.getCurrentTick();
        if (now == shownAt) return;
        shownAt = now;
        Location at = at();
        if (body != null && body.isThere()) {
            body.height(height());
            body.to(at);
        }
        if (model == null) return;
        try {
            model.to(at, neck.yaw(), neck.pitch());
            glow.tick(at);
            if (shown != begun) {
                model.play(pose.id(), pose.fade(), tempo);
                shown = begun;
                shownTempo = tempo;
            } else if (Math.abs(tempo - shownTempo) > 0.1 * shownTempo) {
                model.speed(tempo);
                shownTempo = tempo;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "[Blood Night] The giant can no longer be shown", e);
            ModelHost broken = model;
            model = null;
            broken.remove();
        }
    }

    // ---- What can be heard ----

    private int pause() {
        double least = mode.config().number(BloodSetting.SCREAM_LEAST), most = Math.max(least, mode.config().number(BloodSetting.SCREAM_MOST));
        return (int) Math.round((least + random.nextDouble() * (most - least)) * 20);
    }

    /** It has half seen somebody, and clicks with its jaws while it looks at them. */
    void clicks(Location who) {
        if (acts || dead) return;
        watches = who;
        mode.noise(Text.JAWS, head(MOUTH), 0);
    }

    /**
     * It screams. Whoever it is after hears the big scream as if it was right there, however far away it still is.
     *
     * @param everywhere so does everybody else
     */
    void scream(Text text, boolean everywhere) {
        scream(text, everywhere, mode.prey());
    }

    private void scream(Text text, boolean everywhere, Player after) {
        if (laughs > 0) return;
        boolean big = text == Text.BIG_SCREAM;
        if (big) screamed = age;
        String sound = mode.config().text(text);
        if (sound.isBlank()) return;
        double far = mode.config().number(big ? BloodSetting.BIG_SCREAM_RANGE : BloodSetting.SCREAM_RANGE);
        // The game makes no sound louder than its file, only several of them together are
        int loud = mode.config().whole(big ? BloodSetting.BIG_LOUD : BloodSetting.SCREAM_LOUD);
        Location mouth = head(MOUTH);
        for (Player player : mode.players()) {
            Location ears = player.getEyeLocation(), from = mouth;
            double off = ears.distance(mouth);
            if ((everywhere || big && player.equals(after)) && off > far * EVERYWHERE) from = ears.clone().add(mouth.toVector().subtract(ears.toVector()).multiply(far * EVERYWHERE / off));
            else if (off > far) continue;
            for (int i = 0; i < loud; i++) player.playSound(from, sound, SoundCategory.MASTER, (float) far / Noise.REACH, 1);
        }
    }

    /** It has found somebody, and its big scream is for them. It does not stand still for that, and does not do it again right away. */
    void screamAt(Player who) {
        if (dead || gone || !mode.config().on(BloodSetting.SCREAM_NEW) || age - screamed < mode.config().ticks(BloodSetting.SCREAM_NEW_AGAIN)) return;
        scream(Text.BIG_SCREAM, false, who);
    }

    /** Somebody hears it laugh for so many ticks. Until then it does not scream, and then comes its big scream, wherever it is. */
    void laughs(int ticks) {
        laughs = ticks;
    }

    // ---- Its health ----

    private void hit(Player by, double amount) {
        if (dead) return;
        health -= amount;
        mode.hurt(by);
        if (health > 0) return;
        dead = true;
        wants = false;
        laughs = 0;
        walker.stop();
        act(Pose.DEATH, Text.BIG_SCREAM);
        mode.killed((int) Math.ceil(moves.get(Pose.DEATH).length() * 20));
    }

    /** Can its eyes be seen in the dark? */
    boolean glows() {
        return model != null && glow.glows();
    }

    /** The mob that takes its hits, or null. */
    LivingEntity mob() {
        return body == null || !body.isThere() ? null : body.mob();
    }

    double health() {
        return Math.max(0, health);
    }

    // ---- The end ----

    /** The night is over: it goes into the ground, and then it is gone. What it does to the land must be over before this. */
    void sink() {
        scout.forget();
        if (body != null) body.remove();
        body = null;
        diving = 0;
        if (model == null || !plugin.isEnabled()) {
            vanish();
            return;
        }
        Runnable now = this::vanish;
        plugin.getModeManager().getPendingCleanups().add(now);
        if (!dead) begin(Pose.BURROW);
        new BukkitRunnable() {
            private int left = SINKING;

            @Override
            public void run() {
                shownAt = -1;
                if (left-- > 0 && model != null) {
                    sunk += DEEP * size / SINKING;
                    show();
                    return;
                }
                cancel();
                plugin.getModeManager().getPendingCleanups().remove(now);
                vanish();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void vanish() {
        if (body != null) body.remove();
        if (model != null) model.remove();
        body = null;
        model = null;
        chunks.release();
    }

    // ---- Where it is ----

    Location at() {
        return new Location(land.world, walker.x(), walker.y() - sunk, walker.z(), walker.yaw(), 0);
    }

    /** A place on it, in blocks from the middle between its feet, at its usual size. */
    Location place(double right, double up, double ahead) {
        return on(at(), size, right, up, ahead);
    }

    /** The same for a giant that stands somewhere else. */
    static Location on(Location at, double size, double right, double up, double ahead) {
        double yaw = Math.toRadians(at.getYaw()), sin = Math.sin(yaw), cos = Math.cos(yaw);
        return new Location(at.getWorld(), at.getX() + (-cos * right - sin * ahead) * size, at.getY() + up * size, at.getZ() + (-sin * right + cos * ahead) * size);
    }

    /** Where something is as it sees that itself: in blocks to its right, above its feet and ahead of it, at its usual size. */
    record Spot(double right, double up, double ahead) {
        double far() {
            return Math.hypot(right, ahead);
        }

        /** How far it is to its side, in degrees: less than 0 to its left, more than 0 to its right. */
        double aside() {
            return Math.toDegrees(Math.atan2(right, ahead));
        }
    }

    Spot spot(Location of) {
        return seen(at(), size, of);
    }

    /** The other way round than {@link #on}. */
    static Spot seen(Location at, double size, Location of) {
        double yaw = Math.toRadians(at.getYaw()), sin = Math.sin(yaw), cos = Math.cos(yaw);
        double dx = of.getX() - at.getX(), dz = of.getZ() - at.getZ();
        return new Spot((-cos * dx - sin * dz) / size, (of.getY() - at.getY()) / size, (-sin * dx + cos * dz) / size);
    }

    /** Its head, so many blocks further ahead. */
    private Location head(double ahead) {
        return place(0, EYES * height() / height(Stance.UPRIGHT), ahead);
    }

    /** Where it looks from, and which way. */
    Location eyes() {
        Location eyes = head(0);
        eyes.setYaw(neck.yaw());
        eyes.setPitch(neck.pitch());
        return eyes;
    }

    /** How high it is right now, in blocks. */
    private double height() {
        // Only its head and its back are out of the water
        return height(walker.stance() == Stance.UPRIGHT && walker.isSwimming() && !acts ? Stance.FOURS : walker.stance());
    }

    private double height(Stance stance) {
        return bodies.get(gait).room(stance).height();
    }

    /** The room it needs to stand somewhere. */
    Room room() {
        return room(Stance.UPRIGHT);
    }

    /** The room it needs like that. */
    Room room(Stance stance) {
        return bodies.get(Gait.HUNT).room(stance);
    }

    /** Is it allowed to carry itself like that at all? */
    boolean can(Stance stance) {
        return bodies.get(Gait.HUNT).can(stance);
    }

    private double distance(double x, double y, double z) {
        return Math.sqrt((x - walker.x()) * (x - walker.x()) + (y - walker.y()) * (y - walker.y()) + (z - walker.z()) * (z - walker.z()));
    }

    double distance(Location to) {
        return distance(to.getX(), to.getY(), to.getZ());
    }

    Stance stance() {
        return walker.stance();
    }

    Pose doing() {
        return pose;
    }

    /** How fast it runs right now, in blocks a second. */
    double speed() {
        return bodies.get(Gait.HUNT).speed(Stance.UPRIGHT);
    }

    /** In a few words. */
    String says() {
        String says = switch (pose) {
            case IDLE, WATCH -> "stands";
            case WALK -> "walks";
            case RUN -> "runs";
            case HUNT, CROUCH -> stance().isUnderground() ? "is in its tunnel" : "is on all fours";
            case FLAT -> "crawls through a hole";
            case BURROW -> "digs itself down";
            case CLIMB -> "climbs";
            case TEAR -> "tears something down";
            case LEAP -> "is in the air";
            case SPAWN, EMERGE -> "comes out of the ground";
            case ROAR -> "screams";
            case TAP -> "knocks on the ground";
            case REACH -> "reaches into a hole";
            case DEATH -> "dies";
            case SWIPE -> "strikes with its claws";
            case STOMP -> "stamps its foot";
            case SWAT -> "strikes at somebody above it";
            case SNATCH -> "reaches along its tunnel";
            case SNAP -> "snaps at somebody in front of it";
            case SLAM -> "hits the ground with both hands";
            case LUNGE -> "bites";
            case THROW -> "throws a piece of the ground";
            case DROP -> "drops in through the ceiling";
            case RAKE -> "strikes while it runs";
        };
        return (gone ? "is nowhere right now, it was last" : says) + " at " + walker.blockX() + " " + walker.blockY() + " " + walker.blockZ();
    }

    /** Is it in the middle of something it does only once? */
    boolean isActing() {
        return acts;
    }

    boolean isDead() {
        return dead;
    }

    /** Is it all the way in the ground, so that nobody can see, hear or hit it? */
    boolean isGone() {
        return gone;
    }

    /** Is it on its feet, on all fours or in its tunnel, and not on its way into the ground? */
    boolean isUp() {
        return !gone && diving == 0;
    }

    /** Does it stand on something, and not hang on a wall or fly through the air? */
    boolean isGrounded() {
        return !walker.isClimbing() && !walker.isLeaping() && !walker.isFalling();
    }

    /** Is it in the middle of tearing something down? */
    boolean isTearing() {
        return walker.isTearing() || walker.broke() > 0;
    }

    /** Is the water it is in too deep for it to stand? */
    boolean isSwimming() {
        return walker.isSwimming();
    }

    /** How far its body is turned away from where it goes for whoever sees it, in degrees, or 0 when nobody can. */
    double twist() {
        try {
            return model == null ? 0 : Math.abs((model.bodyYaw() - walker.yaw() + 540) % 360 - 180);
        } catch (ReflectiveOperationException | LinkageError e) {
            return 0;
        }
    }

    /** How often it has turned up somewhere without going there. */
    int turnedUp() {
        return turnedUp;
    }

    /** Is it as close as it gets to where it wants to be? */
    boolean isThere() {
        return wants && walker.isThere() && wayTo == goal();
    }

    /** Has it been as close as it gets for a while, and not only until it has found its way to where somebody is by now? */
    boolean isStuck() {
        return isThere() && stays >= STAYS;
    }

    /** Is it close enough to strike somebody there right now, with nothing in between? */
    boolean reaches(Location who) {
        return walker.gets(who.getBlockX(), who.getBlockY(), who.getBlockZ(), near());
    }

    /** With so many blocks between them and nothing else it is close enough to somebody. */
    int near() {
        return Math.max(1, Gait.scaled(NEAR, size));
    }

    /** How long something it does once is, in seconds, until something in it can be heard. */
    double when(Pose pose, String cue) {
        return moves.get(pose).when(cue);
    }

    /** Everything there is to know about something it does. */
    Move move(Pose pose) {
        return moves.get(pose);
    }

    /** How big it is next to its usual size. */
    double size() {
        return size;
    }
}
