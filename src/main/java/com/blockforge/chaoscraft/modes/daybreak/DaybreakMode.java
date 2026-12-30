package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.mode.ModeTint;
import com.blockforge.chaoscraft.api.sky.SkyClock;
import com.blockforge.chaoscraft.api.terrain.Healing;
import com.blockforge.chaoscraft.api.terrain.WorldRecord;
import com.blockforge.chaoscraft.modes.daybreak.DaybreakConfig.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.world.level.block.Block;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;

/**
 * Daybreak, a special mode: there is no boss, the sun is the enemy. Players get some time to build a
 * shelter in the dark. Then the sun crosses the sky once, and whatever it can see burns.
 *
 * <p>It begins with its on-start-commands: they wait until the time to prepare is over, and "done" is
 * the moment the sun comes up. From then on the mode timer says how late it is, so pausing it or
 * adding time moves the sun too.
 */
public final class DaybreakMode extends AbstractMode {
    public static final String NAME = "daybreak";
    /** What the difficulty can change here, next to what counts for every mode. */
    public static final Set<Knob> KNOBS = Set.of(Knob.WARNING, Knob.SPEED, Knob.COACHING);
    private static final int WELCOME_TICKS = 40;
    /** If the start commands have not started the timer by now, they are not going to. */
    private static final int TIMER_BY = 60;
    /** The game lets clouds go away over this many ticks. */
    private static final int CLEARS = 100;
    /** Ticks the sun takes to go down in a false sunset. */
    static final int FALLS = 60;
    /** Points of heat that something to drink takes away. */
    private static final double COOLED = 40;

    /** The timer HUD has this many places for its little sun. */
    static final int STEPS = 24;

    /** The parts of a round that can be skipped to. */
    public enum Part { PREPARE, NOON, LAST_MINUTE }

    private final DaybreakConfig config;
    private final SkyClock sky;
    private final DaybreakListener listener = new DaybreakListener(this);
    private final SunFace face;

    private World world;
    private Land land;
    private Rooms rooms;
    private SunHeat heat;
    private HeatMeter meter;
    private Scorch scorch;
    private UnderLava lava;
    private LandGuard guard;
    private Healing healing;
    /** The land of the last round, until all of it is put back. */
    private Land leaving;
    private final Supplies supplies;
    private final Houses houses = new Houses(this);
    private ShadeClouds clouds;
    private Crates crates;
    private Company company;
    private Grudge grudge;
    private Siege siege;
    private AshStatues statues;
    private ShadeBreaks breaks;
    private final AttackRegistry attacks;
    private SunDirector director;
    private LastMinute last;
    /** How long the false night has been going on, or -1. */
    private int nightFor = -1;
    /** The world's time when it began. */
    private double nightFrom;
    /** The way to the sun, or to where it was when the false night began. */
    private Vector way = SunLine.toSun(-90);
    /** Which shade break it is now, or -1. */
    private int breakNow;
    /** How much of the drawn sun is behind clouds, 0 to 1. */
    private double veil;
    private SunTimes times;
    /** What is left of the music's intro, before preparing begins. */
    private int openingLeft;
    private int prepareLeft;
    private boolean sunUp;
    private int sinceSunrise;
    private boolean timed;
    private boolean songPlayed;
    /** What should be left on the timer as soon as it runs, or -1. */
    private long jumpTo = -1;
    /** The self-test, while it runs, and who it puts in the place of a player. */
    private Rehearsal rehearsal;
    private Player standIn;
    /** What makes films of the attacks for the panel, while it runs. */
    private Filming filming;
    private final SunFilms films;

    public DaybreakMode(ChaosCraftPlugin plugin) {
        boolean fresh = !new File(plugin.getDataFolder(), "modes/" + NAME + "/" + NAME + ".yml").exists();
        super(plugin, NAME);
        this.config = new DaybreakConfig(modeConfig, fresh);
        this.sky = new SkyClock("Daybreak", modeConfig.getModeFolder(), plugin.getLogger());
        this.face = new SunFace(plugin);
        this.supplies = new Supplies(plugin, this);
        this.films = new SunFilms(modeConfig.getModeFolder().toPath());
        this.attacks = new AttackRegistry(plugin);
        SunDirector.all(this).forEach(attacks::register);
        attacks.reloadConfigs();
        // Once the worlds are there: what a crash in the middle of a round left behind
        Bukkit.getScheduler().runTask(plugin, sky::recover);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (land == null && healing == null) healing = Healing.recover(plugin, "Daybreak", recordFile(), config.whole(SunSetting.HEAL_TIME));
        }, 100L);
    }

    // ---- The round ----

    @Override
    public void onStarting() {
        if (rehearsal != null) rehearsal.stop("a round has started");
        if (filming != null) filming.stop("a round has started");
        times = SunTimes.of(config);
        openingLeft = config.ticks(SunSetting.OPENING);
        prepareLeft = times.prepare();
        sunUp = false;
        sinceSunrise = 0;
        timed = false;
        songPlayed = false;
        jumpTo = -1;
        breaks = ShadeBreaks.of(config, times);
        breakNow = -1;
        veil = 0;
        world = findWorld();
        if (world == null) {
            plugin.getLogger().severe("[Daybreak] Cannot start: there is no world called " + config.text(Text.WORLD));
            return;
        }
        if (!takeLand()) {
            world = null;
            return;
        }
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        sky.begin(world);
        supplies.begin();
        // The song takes over from it
        plugin.getMusicManager().playNow(config.text(Text.PREPARE_SONG));
        if (openingLeft == 0) beginPreparing();
    }

    /** The intro of the music is over: from now on the time to prepare counts. */
    private void beginPreparing() {
        for (Player player : players()) {
            if (player == standIn) continue;
            warn(player);
            supplies.kit(player);
        }
    }

    private Path recordFile() {
        return modeConfig.getModeFolder().toPath().resolve(Healing.FILE);
    }

    /** Begins to write down what happens to the land. Without that nothing may burn, as it could not be put back. */
    private boolean takeLand() {
        // The last round has to be put right before the land burns again
        healNow();
        healing = null;
        // Only there when that did not work
        Healing.putAside(plugin, "Daybreak", recordFile());
        try {
            WorldRecord record = new WorldRecord(recordFile(), world.getName(),
                    id -> BlockStateParser.serialize(Block.stateById(id)));
            land = new Land(world, record, config::blocks, plugin.getLogger());
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "[Daybreak] Cannot start: what the sun burns could not be put back", e);
            return false;
        }
        rooms = new Rooms(land);
        heat = new SunHeat(land);
        meter = new HeatMeter(plugin, config, heat);
        scorch = new Scorch(land);
        lava = new UnderLava(this, land);
        guard = new LandGuard(plugin, config, land);
        clouds = new ShadeClouds(plugin, land);
        land.shade(clouds::over);
        crates = new Crates(this, land);
        company = new Company(this);
        grudge = new Grudge(this);
        siege = new Siege(this);
        statues = new AshStatues(plugin);
        director = new SunDirector(this, attacks);
        director.rest(config.ticks(SunSetting.ATTACK_FIRST));
        last = new LastMinute(this);
        nightFor = -1;
        return true;
    }

    /** The start commands are at "done": the sun is up. */
    @Override
    public void onStart() {
        if (world == null) return;
        prepareLeft = 0;
        if (openingLeft > 0) {
            // The start commands did not wait that long
            openingLeft = 0;
            beginPreparing();
        }
        sunUp = true;
        if (!songPlayed) playSong();
        for (Player player : players()) {
            player.sendActionBar(Component.empty());
            player.playSound(player, Sound.ENTITY_BLAZE_SHOOT, SoundCategory.AMBIENT, 0.8f, 0.5f);
            player.playSound(player, Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.AMBIENT, 1f, 0.6f);
            player.spawnParticle(Particle.FLASH, player.getEyeLocation().add(SunLine.toSun(sky.angle()).multiply(12)),
                    3, 0, 1, 2, 0, Color.fromRGB(0xFFD9A0));
        }
        plugin.getModeManager().refreshLook(this);
    }

    @Override
    public void onTick() {
        if (world == null) return;
        land.tick(config.number(SunSetting.DOOMED));
        if (sunUp) day();
        else prepare();
        crates.tick(way, strength() > 0);
        statues.tick(players());
        showSun();
        land.flush();
    }

    /** The drawn sun: small when it comes up, biggest at noon, and with a burst as it breaks through. */
    private void showSun() {
        if (!config.on(SunSetting.DRAWN_SUN)) {
            face.end();
            return;
        }
        // Until the song begins it is still far under the ground
        if (!sunUp && !songPlayed) return;
        double size = (40 + 35 * Math.sin(Math.PI * elapsed() / times.length())) * last.size();
        if (sunUp) size *= 1 + 1.6 * Math.exp(-sinceSunrise / 14.0);
        veil = Math.clamp(veil + (sky.isCloudy() ? 0.025 : -0.025), 0, 1);
        if (veil == 1) {
            face.end();
            return;
        }
        double wide = size * (1 - veil) * config.number(SunSetting.SUN_SIZE);
        var packs = plugin.getPackService();
        face.follow(players().stream().filter(player -> player == standIn || packs.loaded(player, SunPack.NAME)).toList(),
                sky.angle(), player -> wide * grudge.size(player), last.look());
    }

    private void prepare() {
        boolean opening = openingLeft > 0;
        if (opening) openingLeft--;
        else if (prepareLeft > 0) prepareLeft--;
        sky.follow(config.on(SunSetting.MOVE_SUN) ? times.nightTime(prepareLeft + openingLeft) : times.nightTime(times.prepare()),
                config.on(SunSetting.MOVE_SUN) && prepareLeft > 0 ? times.nightSpeed() : 0);
        if (opening) {
            if (openingLeft == 0) beginPreparing();
            return;
        }
        if (!songPlayed && times.songBy(prepareLeft)) {
            playSong();
        }
        if (config.on(SunSetting.COUNTDOWN) && prepareLeft % 10 == 0) {
            Component text = MiniMessage.miniMessage().deserialize(config.text(Text.COUNTDOWN),
                    Placeholder.unparsed("time", SunTimes.clock(prepareLeft)));
            for (Player player : players()) player.sendActionBar(text);
        }
        crates.prepare(targets(), 1 - (double) prepareLeft / times.prepare());
        if (config.on(SunSetting.BELL) && prepareLeft > 0
                && (prepareLeft % 1200 == 0 && prepareLeft < times.prepare() || prepareLeft == 600)) {
            for (Player player : players()) {
                player.playSound(player, Sound.BLOCK_BELL_USE, SoundCategory.AMBIENT, 1f, 0.5f);
            }
        }
    }

    private void day() {
        sinceSunrise++;
        var timer = plugin.getModeTimer();
        if (standIn == null) watchTimer();
        boolean moves = config.on(SunSetting.MOVE_SUN) && !timer.isPaused() && elapsed() < times.length();
        double time = config.on(SunSetting.MOVE_SUN) ? times.dayTime(elapsed()) : times.dayTime(times.length() / 2.0);
        if (nightFor < 0) {
            sky.follow(time, moves ? times.daySpeed() : 0);
            way = SunLine.toSun(sky.angle());
        } else {
            // It falls out of the sky, and stays down
            if (nightFor == 0) nightFrom = time;
            double fall = times.falseNight() - nightFrom, fallen = Math.min(1, (double) nightFor++ / FALLS);
            sky.follow(nightFrom + fall * fallen, fallen < 1 ? fall / FALLS : 0);
        }
        if (timer.isPaused()) return;
        shade();
        last.tick(times.lastShare(elapsed()), targets(), times.last());
        shine();
    }

    /** Notices that the timer runs, and makes the jump that was asked for. */
    private void watchTimer() {
        var timer = plugin.getModeTimer();
        if (timer.isRunning()) {
            if (!timed && Math.abs(timer.getTotalTicks() - times.length()) > 20) {
                // The start commands have a time of their own in them, so the day is as long as that
                times = times.lasting((int) Math.max(200, timer.getTotalTicks()));
                breaks = ShadeBreaks.of(config, times);
            }
            timed = true;
            if (jumpTo >= 0) {
                long seconds = (timer.getRemainingTicks() - jumpTo) / 20;
                if (seconds > 0) timer.removeTime(seconds);
                else timer.addTime(-seconds);
                jumpTo = -1;
            }
        } else if (!timed && sinceSunrise == TIMER_BY && !plugin.getModeTimerHud().isActive()) {
            // The start commands no longer do it, and without a timer the round would never end
            plugin.getModeTimerHud().startHud(times.length() / 20, config.whole(SunSetting.FLASH), 0);
        }
    }

    /** Lets the clouds close and open again. */
    private void shade() {
        int now = breaks.at(elapsed());
        double left = breaks.left(elapsed());
        if (now != breakNow) {
            breakNow = now;
            if (now >= 0) {
                for (Player player : players()) {
                    player.playSound(player, Sound.ITEM_TRIDENT_THUNDER, SoundCategory.AMBIENT, 0.8f, 0.5f);
                    player.playSound(player, Sound.ENTITY_BREEZE_IDLE_AIR, SoundCategory.AMBIENT, 1f, 0.5f);
                }
                crates.shade(targets());
            }
        }
        // The sky takes 5 seconds to clear, so everyone sees the sun come back before it burns
        boolean cloudy = now >= 0 && left > CLEARS;
        if (cloudy != sky.isCloudy()) sky.cloudy(cloudy);
        if (now >= 0 && left <= 60 && Math.round(left) % 20 == 0) {
            for (Player player : players()) {
                player.playSound(player, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.AMBIENT, 0.7f, (float) (2 - left / 60));
            }
        }
    }

    /** What the sun does to blocks and players. */
    private void shine() {
        double strength = strength();
        List<Player> targets = targets();
        if (config.on(SunSetting.BURN_BLOCKS)) {
            if (strength > 0 && config.on(SunSetting.BURN_GROUND) && config.on(SunSetting.CAVE_BLOCKS) && sinceSunrise % 50 == 0) {
                targets.forEach(player -> heat.rumble(player, way));
            }
            heat.tick(way, strength * config.number(SunSetting.BURN_SPEED) * Difficulty.of(NAME).get(Knob.PACE),
                    () -> watchers(targets), rules());
        }
        clouds.tick(targets, way, config.whole(SunSetting.CLOUDS), config.number(SunSetting.CLOUD_SIZE),
                config.number(SunSetting.CLOUD_SPEED));
        meter.tick(targets, way, strength, player -> company.warmth(player) + lavaHeat(player.getLocation()), grudge::hits);
        grudge.tick(targets, way);
        siege.tick(targets, strength > 0);
        company.tick(targets);
        boolean late = last.part() != LastMinute.Part.BEFORE;
        director.tick(targets, strength > 0 && config.on(SunSetting.ATTACKS) && last.part() != LastMinute.Part.FLASH,
                config.ticks(SunSetting.ATTACK_PAUSE) / (late ? 2 : 1), config.whole(SunSetting.ATTACKS_MOST) + (late ? 1 : 0));
        scorch.tick(players(), config.on(SunSetting.SCORCH), config.whole(SunSetting.SCORCH_CHUNKS),
                config.number(SunSetting.SCORCH_SECONDS), config.on(SunSetting.DRY) ? config.number(SunSetting.DRY_SPEED) : 0);
        if (config.on(SunSetting.LAVA)) {
            lava.tick(targets, new UnderLava.Rules(config.whole(SunSetting.LAVA_CHUNKS), last.lavaBelow(times.lastShare(elapsed())),
                    elapsed() / config.ticks(SunSetting.LAVA_RISE), config.number(SunSetting.LAVA_SPEED), config.on(SunSetting.WALLS),
                    config.on(SunSetting.LAVA_HUNTS), config.whole(SunSetting.LAVA_TOO_DEEP), config.number(SunSetting.LAVA_HUNT_SPEED)));
            if (sinceSunrise % 70 == 0) targets.forEach(lava::rumble);
        }
    }

    /** How blocks take the heat. */
    private HeatMap.Rules rules() {
        return new HeatMap.Rules(config.number(SunSetting.SAME_BLOCK), config.number(SunSetting.FASTEST),
                config.number(SunSetting.HEAL), config.whole(SunSetting.AROUND), config.on(SunSetting.BURN_GROUND),
                config.number(SunSetting.CAVE_BLOCKS), config.number(SunSetting.CAVE_SECONDS));
    }

    /** One tick of a film: the attack goes on with what it has dropped, and nothing else of the day does. */
    void filmTick(Vector sun) {
        land.tick(0);
        // Right after a shade break, so that every attack has the time it needs
        sinceSunrise = breaks.count() > 0 ? (int) breaks.start(0) + 1 : times.length() / 4;
        way = sun;
        heat.tick(way, 0, List::of, rules());
        director.tick(targets(), false, 0, 0);
        crates.tick(way, false);
        land.flush();
    }

    /** What the lava does to the heat of someone who is there, in points a second. */
    private double lavaHeat(Location feet) {
        return lava.holds(feet) ? config.number(SunSetting.LAVA_HEAT) : config.number(SunSetting.LAVA_WARMTH) * lava.warmth(feet);
    }

    /** How strong the sun is: 1 at sunrise and sunset and the most at noon. 0 when it cannot be seen. */
    double strength() {
        if (!sunUp || breakNow >= 0 || nightFor >= 0 || sky.isCloudy() || elapsed() >= times.length()) return 0;
        double high = Math.sin(Math.PI * elapsed() / times.length());
        return last.strength(1 + (config.number(SunSetting.NOON) - 1) * high * high);
    }

    private List<HeatMap.Watcher> watchers(List<Player> targets) {
        return targets.stream().map(player -> {
            Location feet = player.getLocation();
            return new HeatMap.Watcher(feet.getX(), feet.getY() + player.getHeight() / 2, feet.getZ(),
                    grudge.burns(player));
        }).toList();
    }

    private void playSong() {
        songPlayed = true;
        plugin.getMusicManager().playNow(config.text(Text.SONG));
    }

    @Override
    public void onEnd() {
        cleanupStep("listener", () -> HandlerList.unregisterAll(listener));
        cleanupStep("music", () -> plugin.getMusicManager().stopAll());
        cleanupStep("sky", sky::end);
        cleanupStep("drawn sun", face::end);
        if (land != null) {
            if (elapsed() >= times.length() - 20) cleanupStep("sunset", this::sunset);
            cleanupStep("attacks", director::end);
            cleanupStep("cracks", heat::end);
            cleanupStep("player heat", meter::end);
            cleanupStep("sun sickness", company::end);
            cleanupStep("statues", statues::end);
            cleanupStep("ash clouds", clouds::end);
            cleanupStep("crates", crates::end);
            cleanupStep("supplies", () -> supplies.end(world));
            cleanupStep("land", () -> {
                land.record().close();
                // Nothing may flow or fall until all of it is back
                leaving = land;
                healing = new Healing(plugin, "Daybreak", land.world, land.record().changes(), land.built(),
                        config.whole(SunSetting.HEAL_TIME), () -> {
                            guard.stop();
                            leaving = null;
                        });
                guard.healing(healing);
                healing.start();
            });
        }
        land = null;
        cleanupStep("action bar", () -> players().forEach(p -> p.sendActionBar(Component.empty())));
        world = null;
        sunUp = false;
        last = null;
        standIn = null;
    }

    /** Is all that the last round did to the land put back? */
    boolean isHealed() {
        return healing == null || healing.isDone();
    }

    /** Puts back at once what is left to do, also of a round that a crash has ended. */
    void healNow() {
        if (land != null) return;
        if (isHealed()) healing = Healing.recover(plugin, "Daybreak", recordFile(), config.whole(SunSetting.HEAL_TIME));
        if (healing != null) healing.finish();
    }

    /** It is over: what was on fire goes out with a hiss. */
    private void sunset() {
        for (Player player : targets()) {
            player.playSound(player, Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.AMBIENT, 1f, 0.5f);
            player.playSound(player, Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.AMBIENT, 1f, 0.6f);
            player.spawnParticle(Particle.CLOUD, player.getLocation().add(0, 0.3, 0), 60, 4, 0.4, 4, 0.02);
        }
    }

    // ---- Players ----

    @Override
    public void onPlayerJoin(Player player) {
        // Behind the title screen they come in when they press Play
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (isActive() && player.isOnline() && !onTitleScreen(player)) {
                plugin.getModeManager().runPlayerReadyCommands(player);
            }
        }, WELCOME_TICKS);
    }

    @Override
    public void onPlayerReady(Player player) {
        if (world == null || !player.getWorld().equals(world)) return;
        // During the intro there is nothing to tell yet; they get it with everyone else
        if (isPreparing() && openingLeft > 0) return;
        if (isPreparing()) warn(player);
        else meter.spare(player, config.ticks(SunSetting.LATE_GRACE));
        supplies.kit(player);
    }

    @Override
    public void onPlayerDeath(Player player) {
        if (land == null) return;
        if (sunUp && player.getWorld().equals(world) && config.on(SunSetting.STATUES)) statues.leave(player);
        left(player);
    }

    /** They died or went away: nothing of the sun stays on them. */
    void left(Player player) {
        if (land == null) return;
        meter.reset(player);
        company.leave(player);
    }

    /** They drank something. */
    void drank(Player player) {
        if (land == null || !player.getWorld().equals(world)) return;
        meter.add(player, -COOLED);
        company.cure(player);
    }

    /** Somebody clicked or hit something. @return whether it was one of ours */
    boolean touched(Player player, Entity entity) {
        return land != null && (crates.touched(player, entity) || director.touched(player, entity) || statues.hit(entity));
    }

    /** Somebody hit a block, which they may still break as always. */
    void struck(Player player, int x, int y, int z) {
        if (land != null) director.struck(player, x, y, z);
    }

    /** Tells a player what to do, above the hotbar and only when the difficulty has tips on. */
    void tip(Player player, String text) {
        if (Difficulty.of(NAME).on(Knob.COACHING)) player.sendActionBar(Component.text(text, NamedTextColor.GOLD));
    }

    @Override
    public void onPlayerChangeDimension(Player player) {
        if (!player.getWorld().equals(world)) left(player);
    }

    /** The title when there is still time to prepare. */
    private void warn(Player player) {
        double seconds = Math.min(config.number(SunSetting.TITLE_TIME), prepareLeft / 20.0);
        if (seconds <= 0) return;
        player.showTitle(Title.title(MiniMessage.miniMessage().deserialize(config.text(Text.TITLE)), Component.empty(),
                Title.Times.times(Duration.ofMillis(500), Duration.ofMillis((long) (seconds * 1000)), Duration.ofSeconds(1))));
        player.playSound(player, Sound.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.AMBIENT, 0.6f, 0.5f);
    }

    /** Everyone in the mode's world who is not looking at the title screen. */
    List<Player> players() {
        if (world == null) return List.of();
        List<Player> here = new ArrayList<>(world.getPlayers());
        here.removeIf(this::onTitleScreen);
        if (standIn != null) here.add(standIn);
        return here;
    }

    /** Everyone the sun is after. */
    List<Player> targets() {
        return players().stream().filter(player -> !player.isDead() && !isExempt(player)
                && (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE)).toList();
    }

    private boolean onTitleScreen(Player player) {
        var screen = plugin.getTitleScreenService();
        return screen != null && screen.isInTitleScreen(player.getUniqueId());
    }

    // ---- How late it is ----

    @Override
    public boolean isPreparing() {
        return (isActive() || standIn != null) && !sunUp;
    }

    /** Is what players put down now there to stay? */
    boolean buildsForGood() {
        return isPreparing() && config.on(SunSetting.BUILT_STAYS);
    }

    /** Ticks until the sun comes up; 0 once it has. */
    public int prepareLeft() {
        return isPreparing() ? openingLeft + prepareLeft : 0;
    }

    /** Ticks since the sun came up, by the mode timer. */
    double elapsed() {
        if (!sunUp) return 0;
        // The self-test is faster than any timer
        if (standIn != null) return sinceSunrise;
        var timer = plugin.getModeTimer();
        if (!timed) return Math.min(sinceSunrise, TIMER_BY);
        // By what is left and not by what is over, as time can be added and taken away
        return timer.isRunning() ? Math.max(0, times.length() - timer.getRemainingTicks()) : times.length();
    }

    /** Ticks until the sun is hidden or the last minute begins. */
    double sunLeft() {
        double now = elapsed();
        for (int i = 0; i < breaks.count(); i++) {
            if (breaks.start(i) > now) return breaks.start(i) - now;
        }
        return Math.max(0, times.lastMinute() - now);
    }

    /** The way to the sun. */
    Vector way() {
        return way.clone();
    }

    /** Lets the sun fall out of the sky, or puts it back at once. The timer goes on as if nothing happened. */
    void night(boolean on) {
        if (on == nightFor >= 0) return;
        nightFor = on ? 0 : -1;
        plugin.getModeManager().refreshLook(this);
    }

    /** Is it dark because the sun has fallen out of the sky? */
    boolean isNight() {
        return nightFor >= 0;
    }

    /**
     * Makes an attack on a player now, for trying it out.
     *
     * @return null when it comes, or why not
     */
    public String throwAt(Player target, String attack) {
        if (!isActive() || world == null || isPreparing()) return "The sun is not up. Start Daybreak and skip the time to prepare first";
        if (!target.getWorld().equals(world)) return target.getName() + " is not in the world of Daybreak";
        return director.start(attack, target);
    }

    /** Jumps to a part of the round, for trying it out. */
    void skipTo(Part part) {
        if (isPreparing()) {
            prepareLeft = Math.min(prepareLeft, part == Part.PREPARE ? times.intro() : 1);
            if (openingLeft > 0) {
                openingLeft = 0;
                beginPreparing();
            }
            plugin.getModeManager().hurryStart(prepareLeft);
        }
        if (part == Part.NOON) jumpTo = times.length() / 2;
        if (part == Part.LAST_MINUTE) jumpTo = Math.min(times.length(), times.last() + 60);
    }

    // ---- How it looks ----

    @Override
    public String color(ModeTint tint) {
        // Until the sun is up the world looks as it always does, and a false night is as dark as any
        if (isPreparing() || nightFor >= 0 && tint == ModeTint.WORLD) return null;
        if (last != null && last.part() != LastMinute.Part.BEFORE && super.color(tint) != null) {
            String red = config.text(switch (tint) {
                case LIGHT -> Text.LAST_LIGHT;
                case WORLD -> Text.LAST_TINT;
                case FOG -> Text.LAST_FOG;
                case SUNSET -> Text.LAST_GLOW;
            });
            if (ModeTint.isColor(red)) return red;
        }
        return super.color(tint);
    }

    /** The fog comes up with the sun as well. */
    @Override
    public boolean hasFog() {
        return !isPreparing();
    }

    /** %chaoscraft_daybreak_...%, for the start commands and the timer. */
    public String placeholder(Player player, String what) {
        return switch (what) {
            case "step" -> String.valueOf(step());
            case "heat" -> String.valueOf(meter == null ? 0 : Math.round(meter.of(player)));
            case "anger" -> String.valueOf(land == null ? 0 : Math.round(grudge.share(player) * Grudge.FULL));
            case "prepare_ticks" -> String.valueOf(prepareLeft());
            // The round that runs goes on with the length it began with
            case "length" -> SunTimes.clock(isActive() && times != null ? times.length() : config.ticks(SunSetting.LENGTH));
            case "flash" -> SunTimes.clock(config.ticks(SunSetting.FLASH));
            default -> "";
        };
    }

    /** How far along the timer's little sun is. */
    private int step() {
        return times == null ? 0 : Math.clamp((int) (elapsed() / times.length() * STEPS), 0, STEPS - 1);
    }

    // ---- Accessors ----

    public DaybreakConfig getSunConfig() {
        return config;
    }

    public World getSunWorld() {
        return world;
    }

    SkyClock sky() {
        return sky;
    }

    /** The land it runs on, or null when it does not. */
    Land land() {
        return land;
    }

    /** The land with blocks on it that are only lent, also while it is still being put back; null when there is none. */
    Land lentLand() {
        return land != null ? land : leaving;
    }

    SunHeat heat() {
        return heat;
    }

    /** What kind of room a player is in. */
    Room room(Player player) {
        return rooms.of(player);
    }

    UnderLava lava() {
        return lava;
    }

    HeatMeter meter() {
        return meter;
    }

    Supplies supplies() {
        return supplies;
    }

    Houses houses() {
        return houses;
    }

    /** The crates of this round, or null when none runs. */
    Crates crates() {
        return land == null ? null : crates;
    }

    ShadeClouds clouds() {
        return clouds;
    }

    SunDirector director() {
        return director;
    }

    LastMinute last() {
        return last;
    }

    ChaosCraftPlugin plugin() {
        return plugin;
    }

    @Override
    public AttackRegistry getAttackRegistry() {
        return attacks;
    }

    Company company() {
        return company;
    }

    /** What the sun has against each player. */
    Grudge grudge() {
        return grudge;
    }

    /** Who has stayed in one place for too long. */
    Siege siege() {
        return siege;
    }

    AshStatues statues() {
        return statues;
    }

    SunTimes times() {
        return times;
    }

    /** The self-test that runs, or null. */
    Rehearsal rehearsal() {
        return rehearsal;
    }

    void rehearsal(Rehearsal rehearsal) {
        this.rehearsal = rehearsal;
    }

    /** What makes films of the attacks, or null. */
    Filming filming() {
        return filming;
    }

    void filming(Filming filming) {
        this.filming = filming;
    }

    /** The film that is being made right now, or null. */
    SunFilm film() {
        return filming == null ? null : filming.now();
    }

    /** What each attack looks like, for the panel. */
    public SunFilms films() {
        return films;
    }

    /** Somebody who counts as a player but is not one, for the self-test; null for nobody. */
    void standIn(Player standIn) {
        this.standIn = standIn;
    }

    World findWorld() {
        String name = config.text(Text.WORLD);
        return name.isBlank() ? Bukkit.getWorlds().getFirst() : Bukkit.getWorld(name);
    }
}
