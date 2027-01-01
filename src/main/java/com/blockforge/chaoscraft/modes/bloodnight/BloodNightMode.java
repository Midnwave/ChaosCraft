package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.sky.SkyClock;
import com.blockforge.chaoscraft.api.terrain.Healing;
import com.blockforge.chaoscraft.api.terrain.StillLand;
import com.blockforge.chaoscraft.api.terrain.Terrain;
import com.blockforge.chaoscraft.api.terrain.WorldRecord;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import com.blockforge.chaoscraft.modes.bloodnight.NightScreen.Moment;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.world.level.block.Block;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * Blood Night, the first godly mode: one giant is after everyone. At first it does not know where they are and
 * has to find them. When the first song is over it does, and hunts them until the second one ends.
 *
 * <p>It begins with its on-start-commands: they wait until the warning is over, and "done" is the moment the
 * first song begins. From then on the mode timer says how late it is, so pausing it holds everything up.
 */
public final class BloodNightMode extends AbstractMode {
    public static final String NAME = "bloodnight";
    /** What the difficulty can change here, next to what counts for every mode. */
    public static final Set<Knob> KNOBS = Set.of(Knob.SPEED, Knob.COACHING);
    /** What it is called in the log and in chat. */
    static final String TITLE = "Blood Night";
    private static final int WELCOME_TICKS = 40;
    /** If the start commands have not started the timer by now, they are not going to. */
    private static final int TIMER_BY = 60;
    private static final int MIDNIGHT = 18_000;
    /** With less than this left of a part of the night its song does not begin again, in ticks: it would be cut off right away. */
    private static final int ENCORE = 100;

    /** Where the plugin that had a hunter before has kept who killed it. */
    private static final String SPECIAL_MODES = "ChaosCraftSpecialModes/data.yml";

    private final BloodConfig config;
    /** What the giant can do to players. */
    private final AttackRegistry attacks;
    private final Slayers slayers;
    private final SkyClock sky;
    private final List<Listener> listeners = List.of(new NightListener(this), new NightEars(this));
    private final BloodHud hud;
    private final WhiteNoise whiteNoise;
    private final Omens omens = new Omens(this);
    private final Lights lights = new Lights(() -> config().whole(BloodSetting.LIGHTS_BLOCKS));
    private final Darkness darkness = new Darkness(this);
    private final Random random = new Random();

    private World world;
    private Terrain land;
    private StillLand still;
    private Healing healing;
    private NightTimes times;
    private Phase phase = Phase.OVER;
    private int warningLeft;
    /** Ticks since the first song began. */
    private int age;
    private boolean timed;
    /** What should be left on the timer as soon as it runs, or -1. */
    private long jumpTo = -1;
    /** The song that plays, or null, how long it is and how much of it is left, in ticks. */
    private Text song;
    private int songLength, songLeft;
    /** For how long nobody has been left. */
    private int alone;
    /** It is the middle of the night. Until the first song begins the sky can stay as it is. */
    private boolean dark;

    /** How hard blocks are for the giant, itself from the first song on, what goes on in its head, and what it is doing to players. */
    private Toughness toughness;
    private Giant giant;
    private GiantMind mind;
    private Strikes strikes;
    /** What the first song is about. It is kept until the end, as it knows who has helped. */
    private Stealth stealth;
    /** Somebody has killed it: ticks until the night is over because of that, or -1. */
    private int dying = -1;

    /** Who takes part, and those of them who are out, because they died or went away. Both are kept until the results are told. */
    private final Set<UUID> in = new HashSet<>(), out = new HashSet<>();
    /** Until when somebody who came in late is safe. */
    private final Map<UUID, Integer> safe = new HashMap<>();
    /** Where those were who had to be brought in from another world. */
    private final Map<UUID, Location> cameFrom = new HashMap<>();
    /** The self-test while it runs, and those it puts in the place of players. */
    private NightTest test;
    private List<Player> standIns = List.of();

    public BloodNightMode(ChaosCraftPlugin plugin) {
        boolean fresh = !new File(plugin.getDataFolder(), "modes/" + NAME + "/" + NAME + ".yml").exists();
        super(plugin, NAME);
        this.config = new BloodConfig(plugin, modeConfig, fresh);
        this.attacks = new AttackRegistry(plugin);
        Strikes.all(this).forEach(attacks::register);
        attacks.reloadConfigs();
        this.slayers = new Slayers(new File(modeConfig.getModeFolder(), Slayers.FILE), new File(plugin.getDataFolder().getParentFile(), SPECIAL_MODES), plugin.getLogger());
        this.sky = new SkyClock(TITLE, modeConfig.getModeFolder(), plugin.getLogger());
        this.hud = new BloodHud(plugin, config);
        this.whiteNoise = new WhiteNoise(config);
        // Once the worlds are there: what a crash in the middle of a night left behind
        Bukkit.getScheduler().runTask(plugin, sky::recover);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (land == null && healing == null) healing = recover();
        }, 100L);
    }

    // ---- The night ----

    @Override
    public void onStarting() {
        if (test != null && !test.isAboutToPlay()) test.stop("a round has started");
        times = NightTimes.of(config);
        warningLeft = times.warning();
        age = 0;
        timed = false;
        jumpTo = -1;
        song = null;
        alone = 0;
        dark = false;
        dying = -1;
        in.clear();
        out.clear();
        safe.clear();
        cameFrom.clear();
        slayers.begin();
        phase = Phase.WARNING;
        world = findWorld();
        if (world == null) {
            plugin.getLogger().severe("[Blood Night] Cannot start: there is no world called " + config.text(Text.WORLD));
            return;
        }
        if (!takeLand()) {
            world = null;
            return;
        }
        for (Listener listener : listeners) Bukkit.getPluginManager().registerEvents(listener, plugin);
        if (config.on(BloodSetting.COLORS_EARLY)) nightFalls();
        plugin.getMusicManager().stopAll();
        hud.load();
        omens.begin();
        toughness = config.toughness();
        if (config.on(BloodSetting.BRING)) List.copyOf(Bukkit.getOnlinePlayers()).forEach(this::bring);
        for (Player player : players()) {
            if (!isExempt(player)) in.add(player.getUniqueId());
            player.sendMessage(plugin.getFlashing().warning(player));
        }
    }

    /** From now on it is the middle of the night. */
    private void nightFalls() {
        if (dark) return;
        dark = true;
        sky.begin(world);
        if (config.on(BloodSetting.FULL_MOON)) sky.fullMoon();
    }

    /** Is it the middle of the night by now? */
    boolean isDark() {
        return dark;
    }

    /** Begins to write down what happens to the land. Without that nothing may break, as it could not be put back. */
    private boolean takeLand() {
        healNow();
        healing = null;
        // Only there when that did not work
        Healing.putAside(plugin, TITLE, recordFile());
        try {
            WorldRecord record = new WorldRecord(recordFile(), world.getName(), id -> BlockStateParser.serialize(Block.stateById(id)));
            land = new Terrain(TITLE, world, record, plugin.getLogger());
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "[Blood Night] Cannot start: what it breaks could not be put back", e);
            return false;
        }
        still = new StillLand(plugin, land);
        return true;
    }

    private Path recordFile() {
        return modeConfig.getModeFolder().toPath().resolve(Healing.FILE);
    }

    /** The start commands are at "done": the first song begins. */
    @Override
    public void onStart() {
        if (world == null) return;
        warningLeft = 0;
        reach(Phase.STEALTH);
    }

    @Override
    public void onTick() {
        if (world == null) return;
        land.tick();
        if (dark) sky.follow(MIDNIGHT, 0);
        lights.tick();
        darkness.tick();
        if (phase == Phase.WARNING) {
            warn();
            omens.tick(1 - (double) warningLeft / times.warning());
        } else {
            night();
        }
        // It may have ended itself
        if (land == null) return;
        land.flush();
        screens();
    }

    /** One tick less until the first song. The sound of the warning waits a little. */
    private void warn() {
        if (warningLeft <= 0) return;
        warningLeft--;
        if (times.warning() - warningLeft != Math.max(1, config.ticks(BloodSetting.WARNING_SOUND))) return;
        for (Player player : players()) hud.play(player, Text.WARNING);
    }

    private void night() {
        age++;
        if (!isFast()) watchTimer();
        if (!isFast() && plugin.getModeTimer().isPaused()) {
            if (giant != null) giant.hold();
            return;
        }
        reach(times.at(elapsed()));
        playOn();
        if (dying < 0) {
            strikes.tick();
            if (phase != Phase.CHASE) stealth.tick();
            if (phase != Phase.STEALTH) mind.tick();
        }
        giant.tick();
        if (dying > 0 && --dying == 0) plugin.getModeManager().endActiveMode();
        else endWithoutPlayers();
    }

    /** Goes on to a part of the night, through all that come before it. It never goes back, also when time is added. */
    private void reach(Phase wanted) {
        while (phase.compareTo(wanted) < 0) {
            phase = Phase.values()[phase.ordinal() + 1];
            begin(phase);
        }
    }

    private void begin(Phase phase) {
        switch (phase) {
            case WARNING -> {
                // It is there from the start
            }
            case STEALTH -> {
                nightFalls();
                sing(Text.STEALTH_SONG);
                arrive();
            }
            case SILENCE -> {
                sing(null);
                whiteNoise.hush(players());
                stealth.hush();
            }
            case CHASE -> {
                sing(Text.CHASE_SONG);
                mind.begin(stealth.burst());
                giant.scream(Text.BIG_SCREAM, true);
                for (Player player : players()) hud.burst(player, NightScreen.STRENGTHS, config.whole(BloodSetting.OUTBREAK));
            }
            case OVER -> song = null;
        }
        safe.keySet().removeIf(id -> phase != Phase.STEALTH);
        plugin.getModeManager().refreshLook(this);
    }

    // ---- The giant ----

    /** It comes out into the open, as far away from everybody as it should be. */
    private void arrive() {
        List<Location> here = playing().stream().map(Player::getLocation).toList();
        Location middle = here.isEmpty() ? world.getSpawnLocation() : here.get(random.nextInt(here.size()));
        Footholds footholds = new Footholds(land, toughness, random);
        double from = config.number(BloodSetting.ARRIVES_FROM), to = Math.max(from, config.number(BloodSetting.ARRIVES_TO));
        Location at = footholds.find(Gait.HUNT.physique(config::number).room(Stance.UPRIGHT), middle, from, to, here);
        if (at == null) {
            // None of the land there is loaded yet
            at = middle.clone().add(from, 0, 0);
            at.setY(world.getHighestBlockYAt(at) + 1);
        }
        at.setDirection(middle.toVector().subtract(at.toVector()));
        giant = new Giant(this, toughness, at);
        giant.act(Pose.SPAWN, Text.NATURAL_SCREAM);
        strikes = new Strikes(this, giant, random);
        mind = new GiantMind(this, giant, strikes, footholds, random);
        stealth = new Stealth(this, giant, footholds);
    }

    /** It has screamed by itself, and nothing else can be heard for a moment. */
    void screamed() {
        if (phase == Phase.STEALTH) stealth.screamed();
    }

    /** Somebody has hit it. */
    void hurt(Player by) {
        slayers.hit(by.getUniqueId(), by.getName(), age);
        if (phase == Phase.STEALTH) stealth.pain(by);
    }

    /** Somebody has really done it. @param ticks how long it takes to die */
    void killed(int ticks) {
        dying = ticks;
        strikes.clear();
        setBossKilled(true);
        if (test == null) slayers.killed(age, config.ticks(BloodSetting.HELPED), System.currentTimeMillis(), LocalDate.now().toString());
        if (giant.mob() != null) plugin.getBadgeService().bossBeaten(giant.mob().getUniqueId());
    }

    /** Whom the giant is after right now, or null. */
    Player prey() {
        Hider comesFor = phase != Phase.STEALTH || stealth == null ? null : stealth.stalker().prey();
        return comesFor != null ? comesFor.player : mind == null ? null : mind.prey();
    }

    /** The mob that takes the hits for it. */
    @Override
    public LivingEntity getBoss() {
        return giant == null ? null : giant.mob();
    }

    /** Its own, as that mob has as good as none. */
    @Override
    public Health getBossHealth() {
        return giant == null ? null : new Health(giant.health(), config.number(BloodSetting.GIANT_HEALTH));
    }

    /** Can it only do that when the chase has begun? */
    public static boolean isOnlyForTheChase(AbstractAttack attack) {
        return attack instanceof GiantAttack one && one.isOnlyForTheChase();
    }

    /**
     * Makes it do something to somebody right now, from where it is.
     *
     * @return null when it does, otherwise why not
     */
    public String throwAt(Player player, String id) {
        if (!(attacks.get(1, AttackType.BOSS, id) instanceof GiantAttack attack)) return "There is no attack called " + id;
        if (giant == null) return "The giant is not there. It comes with the first song of a night";
        if (!isPlaying(player)) return player.getName() + " does not take part in this night";
        if (!giant.isUp() || giant.isDead()) return "The giant is under the ground right now. Try again in a moment";
        strikes.clear();
        giant.breakOff();
        strikes.begin(attack, player);
        return null;
    }

    /** Notices that the timer runs, and makes the jump that was asked for. */
    private void watchTimer() {
        var timer = plugin.getModeTimer();
        if (timer.isRunning()) {
            // The start commands may have a time of their own in them, so the night is as long as that
            if (!timed && Math.abs(timer.getTotalTicks() - times.length()) > 20) times = times.lasting((int) Math.max(200, timer.getTotalTicks()), config.number(BloodSetting.CHASE_LEAST));
            timed = true;
            if (jumpTo >= 0) {
                long seconds = (timer.getRemainingTicks() - jumpTo) / 20;
                if (seconds > 0) timer.removeTime(seconds);
                else timer.addTime(-seconds);
                jumpTo = -1;
            }
        } else if (!timed && age == TIMER_BY && !plugin.getModeTimerHud().isActive()) {
            // The start commands no longer do it, and without a timer the night would never end
            plugin.getModeTimerHud().startHud(times.length() / 20, config.whole(BloodSetting.FLASH), 0);
        }
    }

    /** With everyone dead or gone there is no reason to go on. Staff who only look on, also in creative, can watch it for as long as they like. */
    private void endWithoutPlayers() {
        if (in.isEmpty() || phase == Phase.OVER || players().stream().map(Player::getUniqueId).anyMatch(id -> in.contains(id) && !out.contains(id))) {
            alone = 0;
        } else if (++alone >= config.ticks(BloodSetting.ALONE)) {
            plugin.getModeManager().endActiveMode();
        }
    }

    // ---- Sound ----

    /** @param song what to play from now on, or null for nothing */
    private void sing(Text song) {
        this.song = song;
        if (song == null) {
            plugin.getMusicManager().stopAll();
            return;
        }
        songLength = songLeft = (int) (config.seconds(song) * 20);
        plugin.getMusicManager().playNow(config.text(song));
    }

    /** How long the song is that plays, in ticks, or 0 when nobody knows that. */
    int songLength() {
        return song == null ? 0 : songLength;
    }

    /** How much of it is over, in ticks, or -1 when nobody knows that. */
    int sung() {
        return songLength() == 0 ? -1 : songLength - songLeft;
    }

    /** Everyone who is close enough hears it. @param off how much higher than usual, as a share of it, or lower when it is less than 0 */
    void noise(Text sound, Location from, double off) {
        for (Noise noise : Noise.of(config.text(sound))) noise.play(players(), from, off);
    }

    /** A song that is over long before its part of the night begins again. */
    private void playOn() {
        if (songLength() == 0) return;
        if (songLeft > 0) songLeft--;
        if (songLeft == 0 && times.start(Phase.values()[phase.ordinal() + 1]) - elapsed() > ENCORE) sing(song);
    }

    // ---- The screen ----

    private void screens() {
        List<Player> here = players();
        Moment now = now();
        for (Player player : here) hud.tick(player, now, strength(player), 1 + (int) Math.round((NightScreen.STRENGTHS - 1) * near(player)));
        for (Player player : here) if (watched(player) != player) hud.share(player, watched(player));
        whiteNoise.tick(here, BloodNightMode::watched, this::noise);
        hud.keep(here.stream().map(Player::getUniqueId).collect(Collectors.toSet())::contains);
    }

    /** Whose screen they see: that of whoever they watch, or else their own. */
    private static Player watched(Player player) {
        return player.getGameMode() == GameMode.SPECTATOR && player.getSpectatorTarget() instanceof Player other ? other : player;
    }

    /** The other one would show the right time right over it. */
    @Override
    public boolean hasOwnTimer() {
        return true;
    }

    /** What the clock on the screen goes by. */
    private Moment now() {
        if (isFast() && phase != Phase.WARNING) return new Moment(phase, Math.max(0, times.length() - age), false);
        if (!timed) return new Moment(phase, -1, true);
        var timer = plugin.getModeTimer();
        return new Moment(phase, timer.isRunning() ? timer.getRemainingTicks() : 0, timer.isPaused());
    }

    /** How close the giant is to somebody, from 0 when it is far away to 1. */
    private double near(Player player) {
        if (phase != Phase.STEALTH && phase != Phase.CHASE || giant.isGone()) return 0;
        return WhiteNoise.near(giant.distance(player.getLocation()), config.number(BloodSetting.STATIC_FROM), config.number(BloodSetting.STATIC_NEAR));
    }

    /** How strong the static is for somebody, 0 to 3. It can be stronger when the giant is close, and for whoever has got away from it. */
    int strength(Player player) {
        int usual = strength(phase);
        if (phase == Phase.CHASE) usual = Math.min(NightScreen.STRENGTHS, usual + config.whole(BloodSetting.STATIC_GRIP) * mind.grip().level(player.getUniqueId()));
        if (phase != Phase.STEALTH && phase != Phase.CHASE) return usual;
        int far = config.whole(BloodSetting.STATIC_FAR), close = config.whole(BloodSetting.STATIC_CLOSE);
        return Math.max(usual, (int) Math.round(far + (close - far) * near(player)));
    }

    /** How loud the white noise is for somebody because of where the giant is, 0 to 1. */
    private double noise(Player player) {
        if (!config.on(BloodSetting.NOISE_NEAR) || phase != Phase.STEALTH && phase != Phase.CHASE || giant.isGone()) return 0;
        return WhiteNoise.loud(giant.distance(player.getLocation()), config.number(BloodSetting.NOISE_FROM), config.number(BloodSetting.NOISE_CLOSE));
    }

    /** A line above the hotbar about what to do, for those who want to be told. */
    void tip(Player player, String text) {
        if (config.on(BloodSetting.COACHING) || config.difficulty().on(Knob.COACHING)) player.sendActionBar(Component.text(text, NamedTextColor.RED));
    }

    /** How strong the static is at least in a part of the night, 0 to 3. */
    int strength(Phase phase) {
        return switch (phase) {
            case WARNING, SILENCE, OVER -> 0;
            case STEALTH, CHASE -> config.whole(BloodSetting.STATIC_FAR);
        };
    }

    // ---- The end ----

    @Override
    public void onEnd() {
        cleanupStep("listeners", () -> listeners.forEach(HandlerList::unregisterAll));
        cleanupStep("music", () -> plugin.getMusicManager().stopAll());
        cleanupStep("sky", sky::end);
        cleanupStep("screens", hud::clear);
        cleanupStep("noise", () -> whiteNoise.hush(players()));
        cleanupStep("lights", lights::goOn);
        cleanupStep("night vision", darkness::clear);
        if (strikes != null) cleanupStep("attacks", strikes::clear);
        if (mind != null) cleanupStep("hands", mind::clear);
        if (stealth != null) cleanupStep("hearts and eyes", stealth::clear);
        if (giant != null) cleanupStep("giant", giant::sink);
        stealth = null;
        giant = null;
        mind = null;
        strikes = null;
        if (land != null) {
            cleanupStep("land", () -> {
                land.record().close();
                // Nothing may flow or fall until all of it is back
                healing = new Healing(plugin, TITLE, land.world, land.record().changes(), land.built(), config.whole(BloodSetting.HEAL_TIME), still::stop);
                still.healing(healing);
                healing.start();
            });
        }
        cleanupStep("players from other worlds", this::sendBack);
        land = null;
        world = null;
        phase = Phase.OVER;
        song = null;
    }

    private Healing recover() {
        return Healing.recover(plugin, TITLE, recordFile(), config.whole(BloodSetting.HEAL_TIME));
    }

    /** Is all that the last night did to the land put back? */
    boolean isHealed() {
        return healing == null || healing.isDone();
    }

    /** Puts back at once what is left to do, also of a night that a crash has ended. */
    void healNow() {
        if (land != null) return;
        if (isHealed()) healing = recover();
        if (healing != null) healing.finish();
    }

    // ---- Players ----

    /** Brings somebody into the world of the night. */
    private void bring(Player player) {
        if (player.getWorld().equals(world) || isExempt(player) || onTitleScreen(player)) return;
        cameFrom.put(player.getUniqueId(), player.getLocation());
        player.teleport(world.getSpawnLocation());
    }

    private void sendBack() {
        cameFrom.forEach((id, from) -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null && !player.isDead() && from.isWorldLoaded()) player.teleport(from);
        });
        cameFrom.clear();
    }

    @Override
    public void onPlayerJoin(Player player) {
        // Behind the title screen they come in when they press Play
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (isActive() && player.isOnline() && !onTitleScreen(player)) plugin.getModeManager().runPlayerReadyCommands(player);
        }, WELCOME_TICKS);
    }

    /** Whoever comes in during the warning is like everyone else, and during the first song a little late. Later they can only watch. */
    @Override
    public void onPlayerReady(Player player) {
        if (world == null || isExempt(player)) return;
        if (!player.getWorld().equals(world)) {
            if (config.on(BloodSetting.BRING)) bring(player);
            return;
        }
        UUID id = player.getUniqueId();
        if (in.contains(id) && !out.contains(id)) return;
        player.sendMessage(plugin.getFlashing().warning(player));
        if (phase == Phase.WARNING) {
            in.add(id);
        } else if (phase == Phase.STEALTH && !out.contains(id)) {
            in.add(id);
            safe.put(id, age + config.ticks(BloodSetting.GRACE));
            plugin.getModeResultsService().trackPlayer(id);
        } else {
            markDeath(player);
            plugin.getModeRestrictionListener().sitOut(player);
            player.sendMessage(Component.text(out.add(id) ? "You are too late for this night. You can watch it. Sneak to look at the next player."
                    : "You are out. You can watch the rest of the night. Sneak to look at the next player.", NamedTextColor.GRAY));
        }
    }

    @Override
    public void onPlayerDeath(Player player) {
        darkness.forget(player);
        if (world == null || isPreparing() || !in.contains(player.getUniqueId()) || !out.add(player.getUniqueId())) return;
        if (phase == Phase.STEALTH) stealth.died(player);
        if (mind != null) mind.died();
    }

    /** They logged out. That is no way to get through the night. */
    void left(Player player) {
        darkness.giveBack(player);
        UUID id = player.getUniqueId();
        if (phase == Phase.WARNING) {
            in.remove(id);
        } else if (phase != Phase.OVER && in.contains(id)) {
            markDeath(player);
            out.add(id);
        }
    }

    @Override
    public void onPlayerChangeDimension(Player player) {
        // Who should be here is brought back when they are ready to play
    }

    /** Whoever never came out from behind the title screen, or came too late, has not survived anything. */
    @Override
    public boolean hasSurvived(Player player) {
        return super.hasSurvived(player) && in.contains(player.getUniqueId()) && !out.contains(player.getUniqueId());
    }

    /** Everyone in the world of the night who is not looking at the title screen, also those who only watch. */
    List<Player> players() {
        if (world == null) return List.of();
        List<Player> here = new ArrayList<>(world.getPlayers());
        here.addAll(standIns);
        // Somebody the self-test has put into another world is not in this one either
        here.removeIf(player -> !player.getWorld().equals(world) || onTitleScreen(player));
        return here;
    }

    /** Everyone who takes part and is not out. */
    @Override
    public List<Player> playing() {
        List<Player> playing = players();
        playing.removeIf(player -> !isPlaying(player));
        return playing;
    }

    /** How many have taken part so far, also those who are out. */
    int company() {
        return in.size();
    }

    @Override
    public boolean isPlaying(Player player) {
        return in.contains(player.getUniqueId()) && !out.contains(player.getUniqueId()) && player.getWorld().equals(world) && super.isPlaying(player);
    }

    /** Did they only just come in? Then nothing may happen to them yet. */
    boolean isSafe(Player player) {
        return phase == Phase.WARNING || safe.getOrDefault(player.getUniqueId(), 0) > age;
    }

    private boolean onTitleScreen(Player player) {
        var screen = plugin.getTitleScreenService();
        return screen != null && screen.isInTitleScreen(player.getUniqueId());
    }

    @Override
    public boolean isHome(World world) {
        return world.equals(this.world);
    }

    // ---- How late it is ----

    /** Everything looks as it usually does until the first song begins, unless staff want it otherwise. */
    @Override
    public boolean hasColors() {
        return phase != Phase.WARNING || config.on(BloodSetting.COLORS_EARLY);
    }

    @Override
    public boolean hasFog() {
        return hasColors();
    }

    @Override
    public boolean isPreparing() {
        return isActive() && phase == Phase.WARNING;
    }

    /** Ticks since the first song began, by the mode timer. */
    double elapsed() {
        if (phase == Phase.WARNING) return 0;
        // The self-test is faster than any timer
        if (isFast()) return age;
        var timer = plugin.getModeTimer();
        if (!timed) return Math.min(age, TIMER_BY);
        // By what is left and not by what is over, as time can be added and taken away
        return timer.isRunning() ? Math.max(0, times.length() - timer.getRemainingTicks()) : times.length();
    }

    boolean isFast() {
        return test != null && test.isFast();
    }

    /** Jumps to a part of the night, for trying it out. */
    void skipTo(Phase wanted) {
        if (phase == Phase.WARNING) {
            warningLeft = Math.min(warningLeft, 1);
            plugin.getModeManager().hurryStart(warningLeft);
        }
        if (wanted == Phase.STEALTH) return;
        if (isFast()) age = times.start(wanted);
        else jumpTo = times.length() - times.start(wanted);
    }

    /** %chaoscraft_blood_...%, for the start commands and for the screen, which asks from threads of its own. */
    public String placeholder(Player player, String what) {
        return switch (what) {
            case "warning_ticks" -> String.valueOf(isPreparing() ? warningLeft : 0);
            case "colors_ticks" -> String.valueOf(isPreparing() && !hasColors() ? warningLeft : 0);
            // The night that runs goes on with the length it began with
            case "length" -> NightTimes.clock((isActive() && times != null ? times : NightTimes.of(config)).length());
            case "flash" -> NightTimes.clock(config.ticks(BloodSetting.FLASH));
            case "phase" -> isActive() ? phase.name().toLowerCase(Locale.ROOT) : "";
            default -> {
                String says = hud.value(player == null ? null : player.getUniqueId(), what);
                yield says == null ? "" : says;
            }
        };
    }

    /** %chaoscraft_hunter_...%, as far as it is about the giant, or null when it is about something else. */
    public String hunter(Player player, String what) {
        return what.equals("active") ? String.valueOf(isActive() && giant != null) : slayers.placeholder(player == null ? null : player.getUniqueId(), what);
    }

    // ---- Accessors ----

    @Override
    public AttackRegistry getAttackRegistry() {
        return attacks;
    }

    public BloodConfig config() {
        return config;
    }

    /** Picks up what bloodnight.yml says now. */
    public void reload() {
        config.load();
        hud.load();
        if (giant == null) return;
        toughness = config.toughness();
        giant.load(toughness);
    }

    BloodHud hud() {
        return hud;
    }

    WhiteNoise whiteNoise() {
        return whiteNoise;
    }

    Lights lights() {
        return lights;
    }

    Darkness darkness() {
        return darkness;
    }

    ChaosCraftPlugin plugin() {
        return plugin;
    }

    /** The world of the night, or null when there is none. */
    World world() {
        return world;
    }

    /** The land it is in, or null when there is no night. */
    Terrain land() {
        return land;
    }

    NightTimes times() {
        return times;
    }

    /** The giant, or null while it is not there. */
    Giant giant() {
        return giant;
    }

    /** What goes on in its head, or null while it is not there. */
    GiantMind mind() {
        return mind;
    }

    /** What it is doing to players, or null while it is not there. */
    Strikes strikes() {
        return strikes;
    }

    /** What the first song is about, or null before it has begun. */
    Stealth stealth() {
        return stealth;
    }

    /** Ticks until the first song begins. */
    int warningLeft() {
        return warningLeft;
    }

    Phase phase() {
        return phase;
    }

    /** The self-test that runs, or null. */
    NightTest test() {
        return test;
    }

    void test(NightTest test) {
        this.test = test;
    }

    /** Those who count as players but are none, for the self-test. */
    void standIns(List<Player> standIns) {
        this.standIns = List.copyOf(standIns);
    }

    World findWorld() {
        String name = config.text(Text.WORLD);
        return name.isBlank() ? Bukkit.getWorlds().getFirst() : Bukkit.getWorld(name);
    }
}
