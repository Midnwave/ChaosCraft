package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.rig.Checks;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Fake players try every dodge attack of a mode, with the same {@link Checks} as the tests on a developer's
 * computer: standing still gets you hit, the right move does not, and running off is no way out. It is only
 * arithmetic and never touches the world, so it runs beside the server, on a few threads that hold back
 * whenever the server is busy.
 */
public final class FairPlay {
    /** Milliseconds a tick takes when the server has no time to spare; it has 50. */
    private static final double BUSY = 35;
    /** Half seconds an attack waits for a busy server before it is tried anyway. */
    private static final int PATIENCE = 60;
    private static final int MOST_THREADS = 4;

    private static final Set<String> RUNNING = ConcurrentHashMap.newKeySet();
    private static ExecutorService workers;

    private FairPlay() {}

    /** Has them try all of a mode's attacks. Call it on the main thread, which is also where the report comes. */
    public static void run(ChaosCraftPlugin plugin, String mode, List<RigAttack> attacks, Consumer<String> report) {
        List<DodgeSpec> specs = attacks.stream().map(RigAttack::spec).toList();
        play(mode, specs, Checks.FULL, names(specs), () -> Bukkit.getAverageTickTime() > BUSY, line -> {
            if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, () -> report.accept(line));
        });
    }

    /** The plugin goes away: whatever is left to try is forgotten. */
    public static synchronized void stop() {
        if (workers != null) workers.shutdownNow();
        workers = null;
        RUNNING.clear();
    }

    /** @param busy whether the server needs its time for itself right now */
    static void play(String mode, List<DodgeSpec> specs, Checks.Depth depth, Checks.Lists lists, BooleanSupplier busy,
                     Consumer<String> report) {
        if (specs.isEmpty()) {
            report.accept("Fair-play test: there are no dodge attacks in " + mode + ".");
            return;
        }
        if (!RUNNING.add(mode)) {
            report.accept("Fair-play test: fake players are already trying the attacks of " + mode + ".");
            return;
        }
        report.accept("Fair-play test: fake players now try all " + specs.size() + " attacks of " + mode
                + " in the background. This takes a few minutes.");
        Map<String, List<String>> together = Checks.together(specs);
        together.forEach((id, found) -> report.accept(problem(id, found)));
        Set<String> failed = ConcurrentHashMap.newKeySet();
        failed.addAll(together.keySet());
        AtomicInteger tried = new AtomicInteger();
        ExecutorService pool = pool();
        for (DodgeSpec spec : specs) {
            pool.execute(() -> {
                try {
                    for (int i = 0; i < PATIENCE && busy.getAsBoolean(); i++) Thread.sleep(500);
                } catch (InterruptedException e) {
                    return;
                }
                List<String> found;
                try {
                    found = Checks.check(spec, depth, lists);
                } catch (LinkageError | StackOverflowError e) {
                    found = List.of("crashed: " + e);
                }
                if (pool.isShutdown()) return;
                if (!found.isEmpty()) {
                    failed.add(spec.id());
                    report.accept(problem(spec.id(), found));
                }
                int now = tried.incrementAndGet();
                if (now < specs.size()) {
                    if (now * 4 / specs.size() > (now - 1) * 4 / specs.size()) {
                        report.accept("  " + mode + ": " + now + " of " + specs.size() + " tried");
                    }
                    return;
                }
                RUNNING.remove(mode);
                report.accept(failed.isEmpty() ? "Fair-play test passed: all " + specs.size() + " attacks of " + mode
                        + " hit who stands still and can be dodged."
                        : "Fair-play test FAILED for " + failed.size() + " attack(s) of " + mode + ".");
            });
        }
    }

    private static String problem(String id, List<String> found) {
        return "  " + id + ": PROBLEM: " + String.join("; ", found);
    }

    private static synchronized ExecutorService pool() {
        if (workers == null) {
            int threads = Math.clamp(Runtime.getRuntime().availableProcessors() / 2, 1, MOST_THREADS);
            ThreadPoolExecutor pool = new ThreadPoolExecutor(threads, threads, 30, TimeUnit.SECONDS,
                    new LinkedBlockingQueue<>(), work -> {
                Thread thread = new Thread(work, "ChaosCraft fair play");
                thread.setDaemon(true);
                thread.setPriority(Thread.MIN_PRIORITY);
                return thread;
            });
            pool.allowCoreThreadTimeOut(true);
            workers = pool;
        }
        return workers;
    }

    /** Every name an attack may use, from this server itself. */
    private static Checks.Lists names(List<DodgeSpec> specs) {
        Set<String> blocks = new HashSet<>();
        for (Material material : Material.values()) blocks.add(material.name());
        Set<String> particles = new HashSet<>();
        for (Particle particle : Particle.values()) particles.add(particle.name());
        Set<String> sounds = new HashSet<>();
        for (Sound sound : Registry.SOUNDS) {
            NamespacedKey key = Registry.SOUNDS.getKey(sound);
            if (key != null) sounds.add(key.getKey().replace('.', '_').toUpperCase(Locale.ROOT));
        }
        Map<String, Set<String>> models = new HashMap<>();
        for (DodgeSpec spec : specs) {
            String model = spec.kind() == DodgeSpec.Kind.MODEL ? spec.script().get().model() : null;
            if (model == null || models.containsKey(model)) continue;
            Set<String> animations = ModelHost.animations(model);
            // A model that is not there is already found by the attack's own test
            if (animations != null) models.put(model, animations);
        }
        return new Checks.Lists(blocks, particles, sounds, models);
    }
}
