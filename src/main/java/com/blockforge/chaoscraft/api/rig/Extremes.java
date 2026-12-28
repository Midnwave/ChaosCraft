package com.blockforge.chaoscraft.api.rig;

import java.nio.file.Path;
import java.util.*;

/**
 * The same promises as {@link Checks}, with each attack's own settings pushed to their lowest and
 * highest, one at a time and all together: anything the panel allows must still work.
 *
 * <pre>java -cp ... com.blockforge.chaoscraft.api.rig.Extremes fully.qualified.Catalog [id ...]</pre>
 */
public final class Extremes {
    private Extremes() {}

    /** Knobs every attack has; the presets already scale these and are checked on their own. */
    private static final Set<String> COMMON = Set.of("warning-ticks", "speed", "size", "damage", "damage-percent",
            "shackles", "health", "hitbox", "keep-up", "keep-up-speed", "chain-edge");

    /** Problems by "id [setting]". Empty when every allowed setting works. */
    public static List<String> check(DodgeSpec spec, Checks.Lists lists) {
        List<DodgeSpec.Option> own = spec.options().stream().filter(o -> !COMMON.contains(o.name())).toList();
        Map<String, Map<String, Double>> cases = new LinkedHashMap<>();
        for (DodgeSpec.Option option : own) {
            if (option.min() != option.value()) {
                cases.put(option.name() + "=min " + option.min(), Map.of(option.name(), option.min()));
            }
            if (option.max() != option.value()) {
                cases.put(option.name() + "=max " + option.max(), Map.of(option.name(), option.max()));
            }
        }
        if (own.size() > 1) {
            Map<String, Double> low = new HashMap<>();
            Map<String, Double> high = new HashMap<>();
            for (DodgeSpec.Option option : own) {
                low.put(option.name(), option.min());
                high.put(option.name(), option.max());
            }
            cases.put("all=min", low);
            cases.put("all=max", high);
        }

        List<String> found = new ArrayList<>();
        cases.forEach((label, changes) -> {
            List<String> problems = Checks.check(with(spec, changes), Checks.QUICK, lists);
            if (!problems.isEmpty()) found.add(spec.id() + " [" + label + "] " + problems);
        });
        return found;
    }

    /** The same attack with other starting values. */
    private static DodgeSpec with(DodgeSpec spec, Map<String, Double> changes) {
        List<DodgeSpec.Option> options = spec.options().stream()
                .map(o -> changes.containsKey(o.name())
                        ? new DodgeSpec.Option(o.name(), changes.get(o.name()), o.min(), o.max(), o.label())
                        : o)
                .toList();
        return new DodgeSpec(spec.id(), spec.name(), spec.kind(), spec.tier(), spec.moves(), spec.harmless(),
                spec.howTo(), options, spec.script(), spec.category());
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        List<DodgeSpec> all = (List<DodgeSpec>) Class.forName(args[0]).getField("ALL").get(null);
        Set<String> only = new HashSet<>(Arrays.asList(args).subList(1, args.length));
        String folder = System.getProperty("cc.lists");
        Checks.Lists lists = folder == null ? Checks.Lists.none() : Checks.Lists.from(Path.of(folder));

        List<String> found = new ArrayList<>();
        all.parallelStream().filter(s -> !s.harmless() && (only.isEmpty() || only.contains(s.id())))
                .flatMap(s -> check(s, lists).stream()).sorted().forEachOrdered(found::add);
        found.forEach(line -> System.out.println("FAIL " + line));
        System.out.println(found.size() + " problems at extreme settings");
        System.exit(found.isEmpty() ? 0 : 1);
    }
}
