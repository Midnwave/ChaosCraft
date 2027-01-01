package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.sky.SkyClock;
import com.blockforge.chaoscraft.modes.oblivion.OblivionConfig.Text;
import com.blockforge.chaoscraft.modes.oblivion.OblivionScreen.Moment;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Oblivion. So far there is only how it begins: a bell and a sound that goes with it, while dark purple creeps in from
 * everywhere. Right before that is over its song begins and the whole world turns purple. Somebody is obliterated, and it
 * laughs. There are no attacks, and nobody gets anything for it.
 *
 * <p>Its on-start-commands wait until the song begins, which is at "done". From then on the mode timer says how late it is, so
 * pausing it holds everything up.
 */
public final class OblivionMode extends AbstractMode {
    public static final String NAME = "oblivion";
    /** What it is called in the log and in chat. */
    static final String TITLE = "Oblivion";
    private static final int WELCOME_TICKS = 40;
    /** If the start commands have not started the timer by now, they are not going to. */
    private static final int TIMER_BY = 60;
    private static final int MIDNIGHT = 18_000;
    /** How long it laughs when nobody knows how long the sound is. */
    private static final int WITHOUT_SOUND = 200;

    private final OblivionConfig config;
    private final OblivionHud hud;
    private final Creep creep;
    private final SkyClock sky;

    private World world;
    private OblivionTimes times;
    /** Ticks until the song begins, and since it has, or -1. */
    private int triggerLeft, age = -1;
    private boolean timed;
    /** What should be left on the timer as soon as it runs, or -1. */
    private long jumpTo = -1;
    /** The line in chat has been there, it has laughed, and whoever it happened to has answered. */
    private boolean told, laughed, answered;

    public OblivionMode(ChaosCraftPlugin plugin) {
        boolean fresh = !new File(plugin.getDataFolder(), "modes/" + NAME + "/" + NAME + ".yml").exists();
        super(plugin, NAME);
        this.config = new OblivionConfig(plugin, modeConfig, fresh);
        this.hud = new OblivionHud(plugin, config);
        this.creep = new Creep(config);
        this.sky = new SkyClock(TITLE, modeConfig.getModeFolder(), plugin.getLogger());
        // Once the worlds are there: what a crash in the middle of it left behind
        Bukkit.getScheduler().runTask(plugin, sky::recover);
    }

    // ---- How it goes ----

    @Override
    public void onStarting() {
        times = OblivionTimes.of(config);
        triggerLeft = times.trigger();
        age = -1;
        timed = false;
        jumpTo = -1;
        told = false;
        laughed = false;
        answered = false;
        String name = config.text(Text.WORLD);
        world = name.isBlank() ? Bukkit.getWorlds().getFirst() : Bukkit.getWorld(name);
        if (world == null) plugin.getLogger().warning("[Oblivion] There is no world called " + name + ", so it does not get dark anywhere");
        Bukkit.getPluginManager().registerEvents(creep, plugin);
        plugin.getMusicManager().stopAll();
        hud.load();
        for (Player player : players()) {
            hud.play(player, Text.BELL, 1);
            hud.play(player, Text.TRIGGER, 1);
            player.sendMessage(plugin.getFlashing().warning(player));
        }
    }

    /** The start commands are at "done": the song begins. */
    @Override
    public void onStart() {
        triggerLeft = 0;
        age = 0;
        if (world != null && config.on(OblivionSetting.MIDNIGHT)) sky.begin(world);
        plugin.getMusicManager().playNow(config.text(Text.SONG));
        hud.begin();
        creep.surge();
        plugin.getModeManager().refreshLook(this);
    }

    @Override
    public void onTick() {
        if (age < 0) {
            if (triggerLeft > 0) triggerLeft--;
        } else {
            song();
        }
        List<Player> here = players();
        creep.tick(here, share(), age >= 0);
        hud.tick(here, now());
    }

    private void song() {
        age++;
        if (config.on(OblivionSetting.MIDNIGHT)) sky.follow(MIDNIGHT, 0);
        watchTimer();
        long elapsed = elapsed();
        if (!told && elapsed >= times.line()) {
            told = true;
            say(Text.LINE);
        }
        if (told && !laughed && elapsed >= times.line() + times.laugh()) {
            laughed = true;
            double seconds = config.seconds(Text.LAUGH);
            hud.laugh(seconds > 0 ? (int) Math.ceil(seconds * 20) : WITHOUT_SOUND);
            creep.surge();
            // The game makes no sound louder than its file, only several of them together are
            int loud = config.whole(OblivionSetting.LAUGH_LOUD);
            for (Player player : players()) for (int i = 0; i < loud; i++) hud.play(player, Text.LAUGH, 1);
        }
        if (told && !answered && elapsed >= times.line() + times.answer()) {
            answered = true;
            say(Text.ANSWER);
        }
    }

    private void say(Text text) {
        String line = config.text(text);
        if (!line.isBlank()) Bukkit.broadcast(MiniMessage.miniMessage().deserialize(line));
    }

    /** Notices that the timer runs, and makes the jump that was asked for. */
    private void watchTimer() {
        var timer = plugin.getModeTimer();
        if (timer.isRunning()) {
            // The start commands may have a time of their own in them, so it is as long as that
            if (!timed && Math.abs(timer.getTotalTicks() - times.length()) > 20) times = times.lasting((int) timer.getTotalTicks());
            timed = true;
            if (jumpTo >= 0) {
                long seconds = (timer.getRemainingTicks() - jumpTo) / 20;
                if (seconds > 0) timer.removeTime(seconds);
                jumpTo = -1;
            }
        } else if (!timed && age == TIMER_BY && !plugin.getModeTimerHud().isActive()) {
            // The start commands no longer do it, and without a timer it would never end
            plugin.getModeTimerHud().startHud(times.length() / 20, config.whole(OblivionSetting.FLASH), 0);
        }
    }

    /** Ticks since the song began, by the mode timer. */
    long elapsed() {
        if (age < 0) return 0;
        if (!timed) return Math.min(age, TIMER_BY);
        // By what is left and not by what is over, as time can be added and taken away
        var timer = plugin.getModeTimer();
        return timer.isRunning() ? Math.max(0, times.length() - timer.getRemainingTicks()) : times.length();
    }

    /** How much of the trigger is over, from 0 to 1. */
    private double share() {
        return age >= 0 || times.trigger() <= 0 ? 1 : 1 - (double) triggerLeft / times.trigger();
    }

    /** What the screens go by: first the time until the song, then what is left of it. */
    private Moment now() {
        if (age < 0) return new Moment(share(), -1, triggerLeft, false);
        if (!timed) return new Moment(1, elapsed(), -1, true);
        var timer = plugin.getModeTimer();
        return new Moment(1, elapsed(), timer.isRunning() ? timer.getRemainingTicks() : 0, timer.isPaused());
    }

    @Override
    public void onEnd() {
        cleanupStep("listeners", () -> HandlerList.unregisterAll(creep));
        cleanupStep("purple ground", creep::end);
        cleanupStep("music", () -> plugin.getMusicManager().stopAll());
        cleanupStep("sounds", () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                for (Text sound : List.of(Text.BELL, Text.TRIGGER, Text.LAUGH, Text.STATIC)) hud.stop(player, sound);
            }
        });
        cleanupStep("sky", sky::end);
        cleanupStep("screens", hud::clear);
        world = null;
        age = -1;
    }

    /** Jumps to the song, for trying it out. */
    void skipToSong() {
        if (age >= 0) return;
        triggerLeft = Math.min(triggerLeft, 1);
        plugin.getModeManager().hurryStart(triggerLeft);
        for (Player player : players()) {
            hud.stop(player, Text.BELL);
            hud.stop(player, Text.TRIGGER);
        }
    }

    /** Jumps to right before the line in chat and the laugh. */
    void skipToLaugh() {
        skipToSong();
        jumpTo = times.length() - Math.max(0, times.line() - 20);
    }

    // ---- Players ----

    /** Everyone who is not looking at the title screen. */
    private List<Player> players() {
        List<Player> here = new ArrayList<>(Bukkit.getOnlinePlayers());
        here.removeIf(this::onTitleScreen);
        return here;
    }

    private boolean onTitleScreen(Player player) {
        var screen = plugin.getTitleScreenService();
        return screen != null && screen.isInTitleScreen(player.getUniqueId());
    }

    @Override
    public void onPlayerJoin(Player player) {
        // Behind the title screen they come in when they press Play
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (isActive() && player.isOnline() && !onTitleScreen(player)) plugin.getModeManager().runPlayerReadyCommands(player);
        }, WELCOME_TICKS);
    }

    @Override
    public void onPlayerReady(Player player) {
        player.sendMessage(plugin.getFlashing().warning(player));
    }

    @Override
    public void onPlayerDeath(Player player) {
        // Nothing of it can hurt anybody yet
    }

    @Override
    public void onPlayerChangeDimension(Player player) {
        // It is everywhere
    }

    // ---- What it is ----

    @Override
    public boolean isShow() {
        return true;
    }

    @Override
    public boolean hasOwnTimer() {
        return true;
    }

    /** Everything looks as it usually does until the song begins. */
    @Override
    public boolean hasColors() {
        return age >= 0;
    }

    @Override
    public boolean hasFog() {
        return hasColors();
    }

    @Override
    public boolean isPreparing() {
        return isActive() && age < 0;
    }

    /** %chaoscraft_oblivion_...%, for the start commands and for the screen, which asks from threads of its own. */
    public String placeholder(Player player, String what) {
        return switch (what) {
            case "trigger_ticks" -> String.valueOf(isPreparing() ? triggerLeft : 0);
            // What runs goes on with the length it began with
            case "length" -> OblivionTimes.clock((isActive() && times != null ? times : OblivionTimes.of(config)).length());
            case "flash" -> OblivionTimes.clock(config.ticks(OblivionSetting.FLASH));
            default -> {
                String says = hud.value(player == null ? null : player.getUniqueId(), what);
                yield says == null ? "" : says;
            }
        };
    }

    /** Picks up what oblivion.yml says now. */
    public void reload() {
        config.load();
        hud.load();
    }

    OblivionTimes times() {
        return times;
    }

    /** Ticks until the song begins. */
    int triggerLeft() {
        return triggerLeft;
    }

    /** Has the song begun? */
    boolean sings() {
        return age >= 0;
    }

    boolean hasLaughed() {
        return laughed;
    }
}
