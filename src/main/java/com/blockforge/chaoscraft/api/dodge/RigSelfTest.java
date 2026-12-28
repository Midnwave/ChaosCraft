package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.rig.*;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.scheduler.BukkitRunnable;
import org.joml.Vector3f;

import java.util.*;
import java.util.function.Consumer;

/**
 * Plays every dodge attack from start to finish with nobody around, one per server tick, and reports
 * errors, unknown blocks, sounds or particles, and anything left behind. Run from the console.
 */
public final class RigSelfTest {
    /** Leaves out the fake players, which take minutes: {@code /cc modes <mode> selftest --quick}. */
    public static final String QUICK = "--quick";

    public static boolean isQuick(String[] args) {
        return Arrays.stream(args).anyMatch(QUICK::equalsIgnoreCase);
    }

    private RigSelfTest() {}

    /**
     * @param quick only this. Otherwise {@link FairPlay} comes after it, with fake players who try every attack
     */
    public static void run(ChaosCraftPlugin plugin, String mode, List<RigAttack> templates, World world, boolean quick,
                           Consumer<String> report) {
        // High above spawn, so nobody standing below is close enough to be part of it
        Location at = world.getSpawnLocation().clone();
        at.setY(world.getMaxHeight() - 30);
        int chunkX = at.getBlockX() >> 4;
        int chunkZ = at.getBlockZ() >> 4;
        world.getChunkAt(chunkX, chunkZ);
        world.addPluginChunkTicket(chunkX, chunkZ, plugin);
        report.accept("Self-test: " + templates.size() + " dodge attacks at " + at.getBlockX() + " "
                + at.getBlockY() + " " + at.getBlockZ() + " in " + world.getName());

        Iterator<RigAttack> remaining = templates.iterator();
        int[] failed = {0};
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!remaining.hasNext()) {
                    cancel();
                    world.removePluginChunkTicket(chunkX, chunkZ, plugin);
                    report.accept(failed[0] == 0 ? "Self-test passed: every attack ran cleanly."
                            : "Self-test FAILED for " + failed[0] + " attack(s).");
                    if (!quick) FairPlay.run(plugin, mode, templates, report);
                    return;
                }
                if (!test(remaining.next(), at, report)) failed[0]++;
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private static boolean test(RigAttack template, Location at, Consumer<String> report) {
        String id = template.getId();
        long started = System.nanoTime();
        int before = leftovers(at.getWorld());
        List<String> problems = new ArrayList<>();
        RigAttack attack = (RigAttack) template.newInstance();
        attack.getConfig().copyFrom(template.getConfig());
        int blocks = 0;
        int ticks = 0;
        try {
            checkAssets(template.spec(), problems);
            if (!attack.ready()) problems.add("its ModelEngine model is not loaded");
            attack.spawn(at, null);
            blocks = attack.blockCount();
            while (attack.isActive() && ticks < 5000) {
                attack.tick();
                ticks++;
            }
            if (attack.isActive()) problems.add("never ended");
        } catch (Throwable t) {
            problems.add(t.toString());
            Bukkit.getLogger().log(java.util.logging.Level.SEVERE, "Self-test failure in " + id, t);
        } finally {
            attack.cleanup();
        }
        int left = leftovers(at.getWorld()) - before;
        if (left > 0) problems.add(left + " displays left behind");

        long millis = (System.nanoTime() - started) / 1_000_000;
        report.accept("  " + id + ": " + blocks + " blocks, " + ticks + " ticks, " + millis + "ms"
                + (problems.isEmpty() ? " OK" : " PROBLEM: " + String.join("; ", problems)));
        return problems.isEmpty();
    }

    /** Runs the choreography on its own and checks everything it names really exists. */
    private static void checkAssets(DodgeSpec spec, List<String> problems) {
        Actor dummy = new Actor(new UUID(0, 0));
        Stage stage = new Stage(new Random(1), dummy, spec.defaults());
        DodgeScript script = spec.script().get();
        script.init(stage);

        Set<String> bad = new LinkedHashSet<>();
        for (Bone bone : script.bones()) {
            for (Part part : bone.parts) {
                try {
                    Bukkit.createBlockData("minecraft:" + part.block);
                } catch (IllegalArgumentException e) {
                    bad.add("block " + part.block);
                }
            }
        }
        for (int tick = 0; tick < script.duration(); tick++) {
            Frame frame = script.frame(tick);
            for (Frame.Prop prop : frame.props) {
                String what = prop.what();
                if (what.startsWith("item:")) {
                    Material material = Material.matchMaterial(what.substring(5));
                    if (material == null || !material.isItem()) bad.add("prop " + what);
                } else if (what.startsWith("mob:") ? !Frame.PROP_MOBS.contains(what.substring(4))
                        : !what.equals("end_crystal")) {
                    bad.add("prop " + what);
                }
            }
            for (Frame.Cue cue : frame.cues) {
                if (cue.kind() == Frame.Cue.Kind.SOUND) {
                    if (Effects.sound(cue.key()) == null) bad.add("sound " + cue.key());
                } else if (cue.kind() == Frame.Cue.Kind.PARTICLE) {
                    try {
                        if (!Effects.showable(Particle.valueOf(cue.key()))) {
                            bad.add("particle that needs data " + cue.key());
                        }
                    } catch (IllegalArgumentException e) {
                        bad.add("particle " + cue.key());
                    }
                }
            }
        }
        problems.addAll(bad);
    }

    private static int leftovers(World world) {
        int count = 0;
        for (Entity entity : world.getEntities()) {
            if (!entity.isValid()) continue;
            var tags = entity.getScoreboardTags();
            if (tags.contains(RigAttack.TAG) || tags.contains(RigAttack.MOB_TAG) || tags.contains(BossFight.TAG)) count++;
        }
        return count;
    }
}
