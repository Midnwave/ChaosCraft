package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.world.clock.ClockNetworkState;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gives every player their own fog while a mode runs. The biome datapack has a clock for it that says
 * how far away the fog is. The server's copy stands still at no fog; each player is told their own
 * time, and a speed that takes it to where the fog should be by the next time we tell them.
 */
final class ModeFog {
    static final String CLOCK = "fog";
    /** The clock for fog at no distance at all: every block further is {@link #TICKS_PER_BLOCK} more. */
    static final int ZERO = 1000;
    static final int TICKS_PER_BLOCK = 4;

    private static final int STEP_TICKS = 10;
    /** The game forgets our time when a player respawns, so it is told again this often. */
    private static final int REPEAT_TICKS = 40;
    /** How much of the way to the share of the fog a player should get is made up in one step. */
    private static final double CATCH_UP = 0.28;
    private static final int BREATH_TICKS = 320;
    /** How much of the fog is gone right beside a fire. */
    private static final double CLEARED = 0.75;
    /** Fog this thin counts as none: thickness is 1 / how many blocks away it is. */
    private static final double NONE = 1.0 / ModeConfig.FURTHEST_FOG;

    private final ChaosCraftPlugin plugin;
    private final Map<UUID, Seen> seen = new HashMap<>();
    private AbstractMode mode;
    private BukkitTask task;
    private int age;
    /** How thick the mode's fog is now, or was last. */
    private double thickness;

    ModeFog(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts, or picks up changed settings. */
    void show(AbstractMode mode) {
        if (this.mode != mode) age = 0;
        this.mode = mode;
        if (task == null && mode.getModeConfig().getFog() != null) {
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::step, 1, STEP_TICKS);
        }
    }

    /** Lets the fog lift. */
    void reset() {
        mode = null;
        if (plugin.isEnabled() || task == null) return;
        // The server is stopping: nothing can be scheduled any more
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (seen.containsKey(player.getUniqueId())) send(player, 0, 0);
        }
        seen.clear();
        task = null;
    }

    private void step() {
        age += STEP_TICKS;
        seen.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        Fog fog = mode == null || !mode.hasFog() ? null : mode.getModeConfig().getFog();
        if (fog != null) thickness = 1 / fog.distance(mode.roundProgress(), age);
        for (Player player : Bukkit.getOnlinePlayers()) {
            double share = fog == null ? 0 : 1;
            if (fog != null && fog.clearNearFires()) share -= CLEARED * mode.warmth(player.getLocation());
            follow(player, share);
        }
        if (fog == null && seen.isEmpty()) {
            task.cancel();
            task = null;
        }
    }

    /** Moves a player towards having this much of the mode's fog, 0 to 1. */
    private void follow(Player player, double wanted) {
        Seen was = seen.get(player.getUniqueId());
        if (was == null && wanted == 0) return;
        if (was == null || was.player != player) was = new Seen(player, null, 0, clock(NONE), 0, age);

        double share = was.share + (wanted - was.share) * CATCH_UP;
        if (wanted == 0 && thickness * share <= NONE) {
            send(player, 0, 0);
            seen.remove(player.getUniqueId());
            return;
        }
        double to = clock(thickness * share);
        double speed = (to - was.clock) / STEP_TICKS;
        // Someone who just joined, or came from another world, was sent the server's own time
        boolean tell = Math.abs(speed) > 0.01 || was.speed != 0
                || was.world != player.getWorld() || age - was.told >= REPEAT_TICKS;
        if (!tell) {
            seen.put(player.getUniqueId(), new Seen(player, was.world, share, was.clock, 0, was.told));
            return;
        }
        send(player, was.clock, speed);
        seen.put(player.getUniqueId(), new Seen(player, player.getWorld(), share, to, speed, age));
    }

    /** Where the clock stands for fog this thick. */
    static double clock(double thickness) {
        double blocks = Math.max(ModeConfig.NEAREST_FOG, Math.min(ModeConfig.FURTHEST_FOG, 1 / thickness));
        return ZERO + TICKS_PER_BLOCK * blocks;
    }

    private void send(Player player, double at, double speed) {
        var level = WorldClocks.level(player.getWorld());
        var clock = WorldClocks.find(level, CLOCK);
        if (clock == null) return;
        long whole = (long) Math.floor(at);
        ((CraftPlayer) player).getHandle().connection.send(new ClientboundSetTimePacket(level.getGameTime(),
                Map.of(clock, new ClockNetworkState(whole, (float) (at - whole), (float) speed))));
    }

    /**
     * What a player's own game now shows.
     *
     * @param world the world they were in when they were last sent it
     * @param share how much of the mode's fog they have, 0 to 1
     * @param clock where their clock stands once this step is over
     * @param speed how fast it moves there, ticks per tick
     * @param told  when they were last sent it
     */
    private record Seen(Player player, World world, double share, double clock, double speed, int told) {}

    /** How a mode's fog behaves. */
    record Fog(Movement movement, double furthest, double closest, boolean clearNearFires) {
        /**
         * @param round how far the round is, 0 to 1
         * @param age   ticks since it started
         * @return how many blocks away the fog is now
         */
        double distance(double round, int age) {
            double way = switch (movement) {
                case STEADY -> 0;
                case CLOSING -> Math.max(0, Math.min(1, round));
                case BREATHING -> 0.5 - 0.5 * Math.cos(2 * Math.PI * age / BREATH_TICKS);
            };
            return furthest + (closest - furthest) * way;
        }
    }

    enum Movement {
        /** Stays where it is. */
        STEADY,
        /** Comes closer all through the round. */
        CLOSING,
        /** Rolls in and out. */
        BREATHING;

        static Movement of(String text) {
            for (Movement movement : values()) {
                if (movement.name().equalsIgnoreCase(text)) return movement;
            }
            return STEADY;
        }
    }
}