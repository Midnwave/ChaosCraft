package com.blockforge.chaoscraft.api.rig;

import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.difficulty.Preset;
import com.blockforge.chaoscraft.api.difficulty.Profile;

import org.joml.Vector3f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * The promises every dodge attack makes, checked with stand-in players: stand still and it gets you,
 * do the right thing after a moment to notice and it does not, neither running off nor hiding at the
 * edge is a way out of the ones that keep up with players, those that aim ahead catch runners, and it
 * only uses blocks, sounds, particles and model animations that exist. Used by the tests, and on its
 * own from the command line:
 *
 * <pre>java -cp ... com.blockforge.chaoscraft.api.rig.Checks fully.qualified.Catalog [id ...]</pre>
 */
public final class Checks {
    private Checks() {}

    /** Ticks before a stand-in player reacts (0.4 seconds). */
    static final int REACTION = 8;
    /** No attack may hurt before this many ticks. */
    private static final int EARLIEST = 10;
    /** Radius of the circles runners make, blocks. */
    private static final float[] LAPS = {5, 8};

    /** How many random layouts each promise is tried with. */
    public record Depth(int still, int dodge, int spots, int presets, int runs) {}

    public static final Depth FULL = new Depth(12, 20, 4, 4, 8);
    public static final Depth QUICK = new Depth(6, 8, 2, 2, 4);

    private static final float[][] SPOTS = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 3}, {-3, -3}, {4, -1}, {-4, 1}};

    /** Names that exist in the game, or empty sets to skip that check. */
    public record Lists(Set<String> blocks, Set<String> particles, Set<String> sounds,
                        Map<String, Set<String>> models) {

        public static Lists none() {
            return new Lists(Set.of(), Set.of(), Set.of(), Map.of());
        }

        /** Reads materials.txt, particles.txt, sounds.txt and models.txt from a folder, where present. */
        public static Lists from(Path folder) throws IOException {
            Map<String, Set<String>> models = new HashMap<>();
            for (String line : read(folder.resolve("models.txt"))) {
                String[] parts = line.split(":", 2);
                Set<String> animations = new HashSet<>();
                if (parts.length > 1) animations.addAll(List.of(parts[1].trim().split("\\s+")));
                models.put(parts[0].trim(), animations);
            }
            return new Lists(new HashSet<>(read(folder.resolve("materials.txt"))),
                    new HashSet<>(read(folder.resolve("particles.txt"))),
                    new HashSet<>(read(folder.resolve("sounds.txt"))), models);
        }

        private static List<String> read(Path file) throws IOException {
            if (!Files.exists(file)) return List.of();
            return Files.readAllLines(file).stream().map(String::trim).filter(l -> !l.isEmpty()).toList();
        }
    }

    /** EDGE runs to the edge of the room there is and stays there. The circles are sprinted, on and on. */
    private enum Move { STILL, DODGE, WANDER, RUN, EDGE, SMALL_CIRCLE, BIG_CIRCLE }

    /** What one run did, and anything odd it showed on the way. */
    private record Run(int hits, int firstHit, boolean early) {}

    private interface Watcher {
        void see(DodgeScript script, Frame frame, int tick);
    }

    private static Run play(DodgeSpec spec, Map<String, Double> options, long seed, float[] spot, Move move,
                            double angle, Watcher watcher) {
        List<Sim> players = new ArrayList<>();
        players.add(new Sim(1));
        if (spec.moves().contains(DodgeSpec.Move.TEAM)) {
            Sim partner = new Sim(2);
            partner.actor.pos.set(6, 0, 0);
            players.add(partner);
            players.forEach(player -> player.alone = false);
        }
        DodgeScript script = spec.script().get();
        Stage stage = new Stage(new Random(seed), players.get(0).actor, options);
        for (int i = 1; i < players.size(); i++) stage.actors.add(players.get(i).actor);
        script.init(stage);
        // Step away after the attack has picked its layout
        if (spot != null) players.get(0).actor.pos.set(spot[0], 0, spot[1]);

        Play play = new Play(script, script.immunityTicks());
        List<Actor> actors = players.stream().map(s -> s.actor).toList();
        int hits = 0;
        int first = -1;
        boolean early = false;
        Coach[] coaches = new Coach[players.size()];
        int length = Math.min(3000, script.duration());
        for (int t = 0; t < length; t++) {
            for (int i = 0; i < players.size(); i++) {
                Sim sim = players.get(i);
                Coach coach = Coach.NONE;
                if (t >= REACTION) {
                    coach = switch (move) {
                        case STILL -> Coach.NONE;
                        case DODGE -> script.coach(t, sim.actor);
                        case WANDER -> Coach.go((float) (Math.cos(t * 0.15) * 1.5), (float) (Math.sin(t * 0.15) * 1.5), "");
                        case RUN -> Coach.run((float) (Math.sin(angle) * 80), (float) (Math.cos(angle) * 80), "");
                        case EDGE -> toTheEdge(script.leash(t), sim.actor, angle);
                        case SMALL_CIRCLE, BIG_CIRCLE -> {
                            float lap = LAPS[move == Move.SMALL_CIRCLE ? 0 : 1];
                            double a = angle + t * Sim.SPRINT / lap;
                            yield Coach.run((float) (Math.sin(a) * lap), (float) (Math.cos(a) * lap), "");
                        }
                    };
                }
                coaches[i] = coach;
                sim.apply(coach);
            }
            Play.Step step = play.step(t, actors);
            if (watcher != null) watcher.see(script, step.frame(), t);
            if (!step.touched().isEmpty()) {
                hits++;
                if (first < 0) first = t;
                early |= t < EARLIEST;
            }
            for (int i = 0; i < players.size(); i++) {
                if (players.get(i).after(step, coaches[i], script, t)) play.spare(t + 1 + CutOff.GRACE);
            }
        }
        return new Run(hits, first, early);
    }

    private static Coach toTheEdge(Fence room, Actor me, double angle) {
        Vector3f spot = new Vector3f((float) Math.sin(angle) * 80, 0, (float) Math.cos(angle) * 80);
        if (room != null) {
            spot.add(room.x(), 0, room.z());
            room.hold(spot);
        }
        return me.distanceXZ(spot.x, spot.z) < 0.2f ? Coach.NONE : Coach.run(spot.x, spot.z, "");
    }

    /** Problems with one attack; empty when it keeps every promise. */
    public static List<String> check(DodgeSpec spec, Depth depth, Lists lists) {
        List<String> problems = new ArrayList<>();
        try {
            clean(spec, lists, problems);
            if (!spec.harmless()) {
                standingStill(spec, depth, problems);
                dodging(spec, depth, problems);
                presets(spec, depth, problems);
                // Attacks that follow or wall players in promise that running off is no way out
                boolean noWayOut = spec.defaults().getOrDefault("chain-edge", 0.0) >= 0.5
                        || spec.defaults().getOrDefault("keep-up", 0.0) >= 0.5;
                if (noWayOut && !spec.moves().contains(DodgeSpec.Move.AREA)
                        && !spec.moves().contains(DodgeSpec.Move.STAND_STILL)) {
                    runningAway(spec, depth, problems);
                    hidingAtTheEdge(spec, problems);
                }
                if (spec.defaults().getOrDefault("aim-ahead", 0.0) > 0) runningInCircles(spec, depth, problems);
            }
        } catch (RuntimeException e) {
            StackTraceElement at = e.getStackTrace().length > 0 ? e.getStackTrace()[0] : null;
            problems.add("crashed: " + e + (at == null ? "" : " at " + at));
        }
        return problems;
    }

    private static void standingStill(DodgeSpec spec, Depth depth, List<String> problems) {
        boolean freeze = spec.moves().contains(DodgeSpec.Move.STAND_STILL);
        List<Long> missed = new ArrayList<>();
        for (long seed = 0; seed < depth.still(); seed++) {
            Run run = play(spec, spec.defaults(), seed, null, freeze ? Move.WANDER : Move.STILL, 0, null);
            if (run.hits() == 0) missed.add(seed);
        }
        if (!missed.isEmpty()) {
            problems.add((freeze ? "never touched a player who kept walking" : "never touched a player standing still")
                    + ", seeds " + missed);
        }
    }

    private static void dodging(DodgeSpec spec, Depth depth, List<String> problems) {
        List<String> caught = new ArrayList<>();
        boolean early = false;
        for (long seed = 0; seed < depth.dodge(); seed++) {
            Run run = play(spec, spec.defaults(), seed, null, Move.DODGE, 0, null);
            if (run.hits() > 0) caught.add("seed " + seed + " tick " + run.firstHit());
            early |= run.early();
        }
        for (float[] spot : SPOTS) {
            for (long seed = 0; seed < depth.spots(); seed++) {
                Run run = play(spec, spec.defaults(), seed, spot, Move.DODGE, 0, null);
                if (run.hits() > 0) {
                    caught.add("from " + spot[0] + "," + spot[1] + " seed " + seed + " tick " + run.firstHit());
                }
                early |= run.early();
            }
        }
        if (!caught.isEmpty()) {
            problems.add("the dodge failed " + caught.size() + " times: " + caught.subList(0, Math.min(6, caught.size())));
        }
        if (early) problems.add("hurts in the first " + EARLIEST + " ticks, before anyone can react");
    }

    /** Presets change warning, speed and size. Each attack must stay beatable under all but the last. */
    private static void presets(DodgeSpec spec, Depth depth, List<String> problems) {
        Set<String> done = new HashSet<>();
        List<String> caught = new ArrayList<>();
        for (Preset preset : Preset.builtIns()) {
            Profile knobs = preset.profile();
            double warning = knobs.get(Knob.WARNING);
            double speed = knobs.get(Knob.SPEED);
            double size = knobs.get(Knob.SIZE);
            boolean sameShape = warning == 1 && speed == 1 && size == 1;
            if (sameShape || knobs.on(Knob.HARMLESS) || preset.id().equals("impossible")) continue;
            if (!done.add(warning + "/" + speed + "/" + size)) continue;
            Map<String, Double> options = new HashMap<>(spec.defaults());
            for (DodgeSpec.Option option : spec.options()) {
                double factor = switch (option.name()) {
                    case "warning-ticks" -> warning;
                    case "speed" -> speed;
                    case "size" -> size;
                    default -> 1;
                };
                options.put(option.name(), Math.max(option.min(), Math.min(option.max(), option.value() * factor)));
            }
            int failed = 0;
            for (long seed = 0; seed < depth.presets(); seed++) {
                if (play(spec, options, seed, null, Move.DODGE, 0, null).hits() > 0) failed++;
            }
            if (failed > 0) caught.add(preset.id() + " " + failed + "/" + depth.presets());
        }
        if (!caught.isEmpty()) problems.add("the dodge fails under presets: " + caught);
    }

    /** Sprinting off in one direction, without reading anything, must not be a way out. */
    private static void runningAway(DodgeSpec spec, Depth depth, List<String> problems) {
        List<String> escapes = new ArrayList<>();
        for (int direction = 0; direction < 8; direction++) {
            double angle = Math.PI * 2 * direction / 8;
            int caught = 0;
            for (long seed = 0; seed < depth.runs(); seed++) {
                if (play(spec, spec.defaults(), seed, null, Move.RUN, angle, null).hits() > 0) caught++;
            }
            if (caught * 4 < depth.runs() * 3) escapes.add("direction " + direction + " caught " + caught);
        }
        if (!escapes.isEmpty()) {
            problems.add("can be beaten by just running (aim it at where they are, or fence them in, or mark it AREA): "
                    + escapes);
        }
    }

    /** Nor is getting as far from the middle as it lets you, and staying there. */
    private static void hidingAtTheEdge(DodgeSpec spec, List<String> problems) {
        List<Integer> safe = new ArrayList<>();
        for (int direction = 0; direction < 8; direction++) {
            boolean hit = false;
            // Some leave a gap somewhere, but never in the same place every time
            for (long seed = 0; seed < 3 && !hit; seed++) {
                hit = play(spec, spec.defaults(), seed, null, Move.EDGE, Math.PI * 2 * direction / 8, null).hits() > 0;
            }
            if (!hit) safe.add(direction);
        }
        if (!safe.isEmpty()) {
            problems.add("never touches a player who hides at the edge (give it a smaller keep-up-room), directions " + safe);
        }
    }

    /** What aims ahead has to catch someone who just sprints round in circles, more often than not. */
    private static void runningInCircles(DodgeSpec spec, Depth depth, List<String> problems) {
        int caught = 0;
        int tries = depth.runs() * 2;
        for (long seed = 0; seed < tries; seed++) {
            Move move = seed % 2 == 0 ? Move.SMALL_CIRCLE : Move.BIG_CIRCLE;
            if (play(spec, spec.defaults(), seed, null, move, seed, null).hits() > 0) caught++;
        }
        if (caught * 2 < tries) problems.add("aims ahead, but caught a runner only " + caught + " times in " + tries);
    }

    private static void clean(DodgeSpec spec, Lists lists, List<String> problems) {
        Set<String> bad = new LinkedHashSet<>();
        DodgeScript[] seen = new DodgeScript[1];
        play(spec, spec.defaults(), 1, null, spec.harmless() ? Move.STILL : Move.DODGE, 0, (script, frame, t) -> {
            seen[0] = script;
            int particles = 0;
            for (Frame.Cue cue : frame.cues) {
                if (cue.kind() == Frame.Cue.Kind.SOUND) {
                    String key = cue.key();
                    if (!key.contains(".") || !key.equals(key.toLowerCase(Locale.ROOT))
                            || !lists.sounds().isEmpty()
                            && !lists.sounds().contains(key.replace('.', '_').toUpperCase(Locale.ROOT))) {
                        bad.add("unknown sound " + key);
                    }
                } else if (cue.kind() == Frame.Cue.Kind.PARTICLE) {
                    if (!lists.particles().isEmpty() && !lists.particles().contains(cue.key())) {
                        bad.add("unknown particle " + cue.key());
                    }
                    particles += cue.count();
                } else if (cue.kind() == Frame.Cue.Kind.DUST) {
                    particles += cue.count();
                }
            }
            if (particles > 800) bad.add("over 800 particles in one tick");
            if (frame.warnings.size() > 40) bad.add("over 40 warning outlines in one tick");
            if (frame.hits.size() > 200) bad.add("over 200 hit zones in one tick");
            if (frame.targets.size() > 6) bad.add("over 6 targets at once");
            if (frame.props.size() > Frame.MOST_PROPS) bad.add("over " + Frame.MOST_PROPS + " props at once");
            for (Frame.Prop prop : frame.props) checkProp(prop.what(), lists, bad);
            for (Frame.Ground ground : frame.grounds) checkBlock(ground.block(), lists, bad);
            for (Frame.Summon summon : frame.summons) {
                if (!summon.mob().matches("(mythicmobs|vanilla|custom):[A-Za-z0-9_\\-]+")) {
                    bad.add("summon must look like mythicmobs:Id, vanilla:ZOMBIE or custom:id, not " + summon.mob());
                }
            }
            if (frame.figure != null) {
                String model = script.model();
                if (model == null) bad.add("shows a figure but model() is null");
                else if (!lists.models().isEmpty() && lists.models().containsKey(model)
                        && !lists.models().get(model).contains(frame.figure.animation())) {
                    bad.add("model " + model + " has no animation called " + frame.figure.animation()
                            + " (it has " + lists.models().get(model) + ")");
                }
            }
        });
        DodgeScript script = seen[0];
        if (script == null) {
            problems.add("never ran");
            return;
        }
        int parts = 0;
        for (Bone bone : script.bones()) {
            parts += bone.parts.size();
            for (Part part : bone.parts) checkBlock(part.block, lists, bad);
        }
        if (parts > 700) problems.add("too many blocks: " + parts);
        if (spec.kind() == DodgeSpec.Kind.BLOCK && parts == 0) problems.add("a block attack with no blocks");
        if (script.duration() <= 40 || script.duration() >= 2500) problems.add("duration " + script.duration());
        if (spec.kind() == DodgeSpec.Kind.MODEL) {
            if (script.model() == null) problems.add("a boss with no model");
            else if (!lists.models().isEmpty() && !lists.models().containsKey(script.model())) {
                problems.add("no blueprint called " + script.model());
            } else if (!lists.models().isEmpty()) {
                var animations = lists.models().get(script.model());
                // Some blueprints have nothing to die with; the rest must be asked for theirs by name
                boolean canDie = animations.contains("death") || animations.contains("die")
                        || animations.contains("dying");
                if (canDie && !animations.contains(script.deathAnimation())) {
                    problems.add("model " + script.model() + " has no animation called " + script.deathAnimation()
                            + " to die with");
                }
            }
        }
        problems.addAll(bad);
    }

    private static void checkProp(String what, Lists lists, Set<String> bad) {
        boolean ok = what.equals("end_crystal")
                || what.startsWith("mob:") && Frame.PROP_MOBS.contains(what.substring(4))
                || what.matches("item:[a-z0-9_]+") && (lists.blocks().isEmpty()
                || lists.blocks().contains(what.substring(5).toUpperCase(Locale.ROOT)));
        if (!ok) bad.add("unknown prop " + what);
    }

    private static void checkBlock(String block, Lists lists, Set<String> bad) {
        String name = block.contains("[") ? block.substring(0, block.indexOf('[')) : block;
        if (!name.matches("[a-z0-9_]+")) bad.add("bad block name " + block);
        else if (!lists.blocks().isEmpty() && !lists.blocks().contains(name.toUpperCase(Locale.ROOT))) {
            bad.add("unknown block " + block);
        }
    }

    /** Problems by attack id, checked side by side; only attacks with problems are listed. */
    public static Map<String, List<String>> checkAll(List<DodgeSpec> specs, Depth depth, Lists lists) {
        Map<String, List<String>> problems = new TreeMap<>();
        specs.parallelStream().forEach(spec -> {
            List<String> found = check(spec, depth, lists);
            if (!found.isEmpty()) {
                synchronized (problems) {
                    problems.put(spec.id(), found);
                }
            }
        });
        together(specs).forEach((id, found) -> problems.computeIfAbsent(id, k -> new ArrayList<>()).addAll(found));
        return problems;
    }

    /** What is wrong with a mode's attacks as a whole, by attack id. */
    public static Map<String, List<String>> together(List<DodgeSpec> specs) {
        Map<String, List<String>> problems = new TreeMap<>();
        Set<String> ids = new HashSet<>();
        for (DodgeSpec spec : specs) {
            if (!ids.add(spec.id())) {
                problems.computeIfAbsent(spec.id(), k -> new ArrayList<>()).add("two attacks share this id");
            }
        }
        // Classic attacks are the simple kind on purpose; the cap is for the rest
        long plain = specs.stream().filter(s -> s.category() != DodgeSpec.Category.CLASSIC
                && s.moves().contains(DodgeSpec.Move.AREA)).count();
        if (plain > Math.max(3, specs.size() / 8)) {
            problems.put("(all)", List.of("too many simple AREA attacks: " + plain + " of " + specs.size()));
        }
        return problems;
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        List<DodgeSpec> all = (List<DodgeSpec>) Class.forName(args[0]).getField("ALL").get(null);
        Set<String> only = new HashSet<>(Arrays.asList(args).subList(1, args.length));
        List<DodgeSpec> specs = only.isEmpty() ? all : all.stream().filter(s -> only.contains(s.id())).toList();
        String folder = System.getProperty("cc.lists");
        Lists lists = folder == null ? Lists.none() : Lists.from(Path.of(folder));
        Depth depth = Boolean.getBoolean("cc.quick") ? QUICK : FULL;

        long started = System.currentTimeMillis();
        Map<String, List<String>> problems = checkAll(specs, depth, lists);
        problems.forEach((id, found) -> {
            System.out.println("FAIL " + id);
            found.forEach(line -> System.out.println("     " + line));
        });
        long byKind = specs.stream().filter(s -> s.kind() == DodgeSpec.Kind.BLOCK).count();
        long arena = specs.stream().filter(s -> s.kind() == DodgeSpec.Kind.ARENA).count();
        System.out.println(specs.size() + " attacks checked (" + byKind + " block, " + arena + " environmental, "
                + (specs.size() - byKind - arena) + " boss), " + problems.size() + " with problems, "
                + (System.currentTimeMillis() - started) / 1000 + "s");
        System.exit(problems.isEmpty() ? 0 : 1);
    }
}
