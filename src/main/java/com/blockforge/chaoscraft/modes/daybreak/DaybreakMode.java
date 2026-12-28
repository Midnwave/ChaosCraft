package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.mode.ModeTint;
import com.blockforge.chaoscraft.modes.daybreak.DaybreakConfig.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

import java.io.File;
import java.time.Duration;
import java.util.List;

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
    private static final int WELCOME_TICKS = 40;
    /** If the start commands have not started the timer by now, they are not going to. */
    private static final int TIMER_BY = 60;

    /** The timer HUD has this many places for its little sun. */
    static final int STEPS = 24;

    /** The parts of a round that can be skipped to. */
    public enum Part { PREPARE, NOON, LAST_MINUTE }

    private final DaybreakConfig config;
    private final SkyClock sky;
    private final DaybreakListener listener = new DaybreakListener(this);
    private final SunFace face;

    private World world;
    private SunTimes times;
    private int prepareLeft;
    private boolean sunUp;
    private int sinceSunrise;
    private boolean timed;
    private boolean songPlayed;
    /** What should be left on the timer as soon as it runs, or -1. */
    private long jumpTo = -1;

    public DaybreakMode(ChaosCraftPlugin plugin) {
        boolean fresh = !new File(plugin.getDataFolder(), "modes/" + NAME + "/" + NAME + ".yml").exists();
        super(plugin, NAME);
        this.config = new DaybreakConfig(modeConfig, fresh);
        this.sky = new SkyClock(modeConfig.getModeFolder(), plugin.getLogger());
        this.face = new SunFace(plugin);
        // Once the worlds are there: what a crash in the middle of a round left behind
        Bukkit.getScheduler().runTask(plugin, sky::recover);
    }

    // ---- The round ----

    @Override
    public void onStarting() {
        times = SunTimes.of(config);
        prepareLeft = times.prepare();
        sunUp = false;
        sinceSunrise = 0;
        timed = false;
        songPlayed = false;
        jumpTo = -1;
        world = findWorld();
        if (world == null) {
            plugin.getLogger().severe("[Daybreak] Cannot start: there is no world called " + config.text(Text.WORLD));
            return;
        }
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        sky.begin(world);
        for (Player player : players()) warn(player);
    }

    /** The start commands are at "done": the sun is up. */
    @Override
    public void onStart() {
        if (world == null) return;
        prepareLeft = 0;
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
        if (sunUp) day();
        else prepare();
        showSun();
    }

    /** The drawn sun: small when it comes up, biggest at noon, and with a burst as it breaks through. */
    private void showSun() {
        if (!config.on(SunSetting.DRAWN_SUN)) {
            face.end();
            return;
        }
        // Until the song begins it is still far under the ground
        if (!sunUp && !songPlayed) return;
        double size = 40 + 35 * Math.sin(Math.PI * elapsed() / times.length());
        if (sunUp) size *= 1 + 1.6 * Math.exp(-sinceSunrise / 14.0);
        var packs = plugin.getPackService();
        face.follow(players().stream().filter(player -> packs.loaded(player, SunPack.NAME)).toList(),
                sky.angle(), size * config.number(SunSetting.SUN_SIZE), SunFace.Look.SUN);
    }

    private void prepare() {
        if (prepareLeft > 0) prepareLeft--;
        sky.follow(config.on(SunSetting.MOVE_SUN) ? times.nightTime(prepareLeft) : times.nightTime(times.prepare()),
                config.on(SunSetting.MOVE_SUN) && prepareLeft > 0 ? times.nightSpeed() : 0);
        if (!songPlayed && times.songBy(prepareLeft)) {
            playSong();
            // The horizon begins to glow
            plugin.getModeManager().refreshLook(this);
        }
        if (config.on(SunSetting.COUNTDOWN) && prepareLeft % 10 == 0) {
            Component text = MiniMessage.miniMessage().deserialize(config.text(Text.COUNTDOWN),
                    Placeholder.unparsed("time", SunTimes.clock(prepareLeft)));
            for (Player player : players()) player.sendActionBar(text);
        }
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
        if (timer.isRunning()) {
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
        boolean moves = config.on(SunSetting.MOVE_SUN) && !timer.isPaused() && elapsed() < times.length();
        sky.follow(config.on(SunSetting.MOVE_SUN) ? times.dayTime(elapsed()) : times.dayTime(times.length() / 2.0),
                moves ? times.daySpeed() : 0);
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
        cleanupStep("action bar", () -> players().forEach(p -> p.sendActionBar(Component.empty())));
        world = null;
        sunUp = false;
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
        if (isPreparing()) warn(player);
    }

    @Override
    public void onPlayerDeath(Player player) {}

    @Override
    public void onPlayerChangeDimension(Player player) {}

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
        return world == null ? List.of()
                : world.getPlayers().stream().filter(player -> !onTitleScreen(player)).toList();
    }

    private boolean onTitleScreen(Player player) {
        var screen = plugin.getTitleScreenService();
        return screen != null && screen.isInTitleScreen(player.getUniqueId());
    }

    // ---- How late it is ----

    @Override
    public boolean isPreparing() {
        return isActive() && !sunUp;
    }

    /** Ticks until the sun comes up; 0 once it has. */
    public int prepareLeft() {
        return isPreparing() ? prepareLeft : 0;
    }

    /** Ticks since the sun came up, by the mode timer. */
    double elapsed() {
        if (!sunUp) return 0;
        var timer = plugin.getModeTimer();
        if (!timed) return Math.min(sinceSunrise, TIMER_BY);
        return timer.isRunning() ? timer.getTotalTicks() - timer.getRemainingTicks() : times.length();
    }

    /** Jumps to a part of the round, for trying it out. */
    void skipTo(Part part) {
        if (isPreparing()) {
            prepareLeft = Math.min(prepareLeft, part == Part.PREPARE ? times.intro() : 1);
            plugin.getModeManager().hurryStart(prepareLeft);
        }
        if (part == Part.NOON) jumpTo = times.length() / 2;
        if (part == Part.LAST_MINUTE) jumpTo = Math.min(times.length(), 1260);
    }

    // ---- How it looks ----

    @Override
    public String color(ModeTint tint) {
        if (isPreparing()) {
            // The night is as dark as any, until the song says the sun is near
            if (tint == ModeTint.WORLD) return null;
            if (tint == ModeTint.SUNSET && !songPlayed) return null;
        }
        return super.color(tint);
    }

    /** %chaoscraft_daybreak_...%, for the start commands and the timer. */
    public String placeholder(Player player, String what) {
        return switch (what) {
            case "step" -> String.valueOf(step());
            case "heat" -> "0";
            case "prepare_ticks" -> String.valueOf(prepareLeft());
            case "length" -> SunTimes.clock(config.ticks(SunSetting.LENGTH));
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

    SunTimes times() {
        return times;
    }

    private World findWorld() {
        String name = config.text(Text.WORLD);
        return name.isBlank() ? Bukkit.getWorlds().getFirst() : Bukkit.getWorld(name);
    }
}
