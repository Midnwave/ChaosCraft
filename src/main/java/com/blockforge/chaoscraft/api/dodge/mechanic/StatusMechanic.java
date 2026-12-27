package com.blockforge.chaoscraft.api.dodge.mechanic;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.dodge.DirectorSettings;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import com.blockforge.chaoscraft.api.dodge.ModeDamage;
import com.blockforge.chaoscraft.api.dodge.RigAttack;
import com.blockforge.chaoscraft.api.rig.CleanseShrine;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.*;

/**
 * A mode's own version of Chain's shackles: hits leave stacks of something on a player, each stack does
 * something to them, too many pay out all at once, and they wear off with time or at a shrine.
 */
public abstract class StatusMechanic {
    private static final int STEP = 5;

    /** What a mode starts with, before its settings file says otherwise. */
    public record Tuning(int max, int decaySeconds, double strength, double burstPercent) {}

    protected final ChaosCraftPlugin plugin;
    protected final DodgeDirector director;
    private final String id;
    private final String name;
    protected final TextColor colour;
    private final Tuning tuning;
    private final CleanseShrine.Look shrineLook;
    private final Map<UUID, Held> held = new HashMap<>();
    private final Random random = new Random();
    private BukkitTask task;
    private int tick;
    private int nextShrine;
    private RigAttack shrine;

    private static final class Held {
        int stacks;
        int changedAt;
        World world;
    }

    /**
     * @param about      one line for the settings file and the panel
     * @param shrineLook what takes stacks off again, or null when nothing does
     */
    protected StatusMechanic(ChaosCraftPlugin plugin, DodgeDirector director, String id, String name,
                             TextColor colour, String about, Tuning tuning, CleanseShrine.Look shrineLook) {
        this.plugin = plugin;
        this.director = director;
        this.id = id;
        this.name = name;
        this.colour = colour;
        this.tuning = tuning;
        this.shrineLook = shrineLook;

        DirectorSettings s = director.settings();
        s.declare("mechanic.enabled", true, name + ": " + about);
        s.declare("mechanic.max", tuning.max(), "Stacks it takes to set it off.");
        s.declare("mechanic.decay-seconds", tuning.decaySeconds(),
                "One wears off after this long without another. 0 = never.");
        s.declare("mechanic.strength", tuning.strength(), "How much each stack does.");
        s.declare("mechanic.burst-damage-percent", tuning.burstPercent(),
                "Damage when it goes off, % of max health. 0 = none.");
        if (shrineLook != null) {
            s.declare("mechanic.shrines", true, "Shrines that take a stack off.");
            s.declare("mechanic.shrine-seconds", 20, "Quiet time between one shrine and the next.");
        }
        s.reload();
    }

    public final String id() {
        return id;
    }

    public final String name() {
        return name;
    }

    /** What takes stacks off again, or null. */
    public final CleanseShrine.Look shrineLook() {
        return shrineLook;
    }

    public final int stacks(Player player) {
        Held state = held.get(player.getUniqueId());
        return state == null ? 0 : state.stacks;
    }

    private boolean enabled() {
        return director.settings().flag("mechanic.enabled", true);
    }

    protected final int max() {
        return Math.max(1, (int) director.settings().number("mechanic.max", tuning.max()));
    }

    protected final double strength() {
        return Math.max(0, director.settings().number("mechanic.strength", tuning.strength()));
    }

    // ---- What happens to a player ----

    /** A hit landed that is worth this many stacks. */
    public void onHit(Player player, int amount) {
        add(player, amount);
    }

    /** An attack ended without ever touching this player. */
    public void survived(Player player) {
    }

    /** Multiplies the damage of the next hit. */
    public double damageTaken(Player player) {
        return 1;
    }

    public final void add(Player player, int amount) {
        if (!enabled() || amount <= 0 || player.isDead() || !director.targetable(player)) return;
        if (ModeDamage.harmless(director.modeName(), director.settings())) return;
        Held state = held.computeIfAbsent(player.getUniqueId(), key -> new Held());
        state.stacks = Math.min(max(), state.stacks + amount);
        state.changedAt = tick;
        state.world = player.getWorld();
        if (state.stacks >= max()) {
            forget(player.getUniqueId());
            burst(player);
            return;
        }
        apply(player, state.stacks);
        say(player, Component.text(name + " " + state.stacks + "/" + max(), colour));
        gained(player, state.stacks);
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, this::run, STEP, STEP);
    }

    /** Takes one stack off. */
    public final void cleanse(Player player) {
        Held state = held.get(player.getUniqueId());
        if (state == null) return;
        state.stacks--;
        state.changedAt = tick;
        if (state.stacks <= 0) {
            forget(player.getUniqueId());
            say(player, Component.text(name + " cleared", NamedTextColor.GREEN));
        } else {
            apply(player, state.stacks);
            say(player, Component.text(name + " " + state.stacks + "/" + max(), NamedTextColor.GREEN));
        }
    }

    public final void forget(UUID uuid) {
        if (held.remove(uuid) == null) return;
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) lift(player);
        forgotten(uuid);
    }

    public final void clear() {
        for (UUID uuid : new ArrayList<>(held.keySet())) forget(uuid);
        if (task != null) task.cancel();
        task = null;
        shrine = null;
        nextShrine = 0;
    }

    // ---- What a mode's own version does ----

    /** Puts the effect of this many stacks on a player, replacing whatever a different number did. */
    protected abstract void apply(Player player, int stacks);

    /** Takes the effect off again. */
    protected abstract void lift(Player player);

    /** The stacks filled up. */
    protected abstract void burst(Player player);

    /** A new stack landed. */
    protected void gained(Player player, int stacks) {
    }

    /** Every quarter second while a player carries any. */
    protected void pulse(Player player, int stacks, int now) {
    }

    /** A player no longer carries any, for whatever a version keeps about them. */
    protected void forgotten(UUID uuid) {
    }

    /** The damage for filling up, by the mode's damage rules. */
    protected final void hurt(Player player, String death) {
        double share = director.settings().number("mechanic.burst-damage-percent", tuning.burstPercent());
        if (share <= 0 || ModeDamage.harmless(director.modeName(), director.settings())) return;
        ModeDamage.hurt(plugin, director.modeName(), director.settings(), player, true,
                share * director.settings().damageMultiplier(), death);
    }

    /** The action bar, which stays empty unless the mode is coaching. */
    private void say(Player player, Component words) {
        if (director.coaching()) player.sendActionBar(words);
    }

    protected final void announce(Player player, String words) {
        if (!director.coaching()) return;
        player.showTitle(Title.title(Component.empty(), Component.text(words, colour),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(300))));
    }

    /** Stacks per hit, scaled by the difficulty's knob. A half share means half the hits add one. */
    public final int perHit(int base) {
        double wanted = base * Difficulty.of(director.modeName()).get(Knob.SHACKLES);
        int whole = (int) wanted;
        return random.nextDouble() < wanted - whole ? whole + 1 : whole;
    }

    // ---- Shrines ----

    /** Sends a shrine for someone who is carrying stacks. */
    public final void seek(List<Player> players) {
        if (shrineLook == null || !enabled() || !director.settings().flag("mechanic.shrines", true)) return;
        if (director.now() < nextShrine || shrine != null && shrine.isActive()) return;
        List<Player> carrying = players.stream().filter(p -> stacks(p) > 0).toList();
        if (carrying.isEmpty()) return;
        Player who = carrying.get(random.nextInt(carrying.size()));
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = 8 + random.nextDouble() * 4;
        Location spot = who.getLocation().add(Math.sin(angle) * distance, 0, Math.cos(angle) * distance);
        shrine = director.special(CleanseShrine.ID, null, spot);
        if (shrine != null) {
            say(who, Component.text(shrineLook.name() + " appeared nearby", colour));
        }
    }

    public final void ended(RigAttack attack) {
        if (attack != shrine) return;
        shrine = null;
        nextShrine = director.now() + (int) (director.settings().number("mechanic.shrine-seconds", 20) * 20);
    }

    private void run() {
        tick += STEP;
        int decay = (int) (director.settings().number("mechanic.decay-seconds", tuning.decaySeconds()) * 20);
        for (UUID uuid : new ArrayList<>(held.keySet())) {
            Held state = held.get(uuid);
            if (state == null) continue;
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || player.isDead() || player.getWorld() != state.world) {
                forget(uuid);
                continue;
            }
            if (decay > 0 && tick - state.changedAt >= decay) {
                cleanse(player);
                continue;
            }
            pulse(player, state.stacks, tick);
        }
        if (held.isEmpty() && task != null) {
            task.cancel();
            task = null;
        }
    }
}
