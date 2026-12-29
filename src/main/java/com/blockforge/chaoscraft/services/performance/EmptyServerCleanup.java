package com.blockforge.chaoscraft.services.performance;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import javax.management.JMException;
import javax.management.ObjectName;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;

/**
 * Once the server has been empty for a while, has Java clean up everything that is no longer used and hand
 * the room back to the host. Java does that by itself only bit by bit, and what starting up or a round left
 * behind keeps it large for a long time. A full cleanup holds the whole server for a moment, so it never
 * happens while anyone is on or a mode is running.
 */
public final class EmptyServerCleanup implements Listener {

    /** The switch and the wait in config.yml. */
    public static final String SETTING = "memory.clean-when-empty";
    public static final String AFTER = "memory.clean-after-seconds";

    private final ChaosCraftPlugin plugin;
    private BukkitTask waiting;

    public EmptyServerCleanup(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        await();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        stopWaiting();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Whoever is leaving still counts as online here
        if (Bukkit.getOnlinePlayers().size() <= 1) await();
    }

    private void await() {
        stopWaiting();
        long seconds = Math.max(10, plugin.getConfig().getLong(AFTER, 120));
        waiting = Bukkit.getScheduler().runTaskLater(plugin, this::cleanIfEmpty, seconds * 20);
    }

    private void stopWaiting() {
        if (waiting != null) waiting.cancel();
        waiting = null;
    }

    private void cleanIfEmpty() {
        waiting = null;
        if (!Bukkit.getOnlinePlayers().isEmpty() || !plugin.getConfig().getBoolean(SETTING, true)) return;
        if (plugin.getModeManager().isAnyModeActive()) {
            await();
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                long start = System.nanoTime();
                long before = taken();
                clean();
                plugin.getLogger().info(String.format("[Memory] Nobody is on, so Java cleaned up: it holds %.1f GB instead of %.1f GB (took %.1f s).",
                        taken() / 1e9, before / 1e9, (System.nanoTime() - start) / 1e9));
            } catch (JMException | RuntimeException e) {
                plugin.getLogger().info("[Memory] This Java cannot be asked to clean up: " + e);
            }
        });
    }

    /** What Java has taken from the host for its objects, used or not. */
    private static long taken() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        return heap.getCommitted();
    }

    /**
     * A full cleanup. System.gc() does nothing here, as servers run with explicit cleanups switched off to
     * keep plugins from freezing them; counting the objects in use has Java clean up fully first.
     */
    static void clean() throws JMException {
        ManagementFactory.getPlatformMBeanServer().invoke(new ObjectName("com.sun.management:type=DiagnosticCommand"),
                "gcClassHistogram", new Object[]{new String[0]}, new String[]{String[].class.getName()});
    }
}