package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.services.mobspawn.MobStat;
import com.blockforge.chaoscraft.services.mobspawn.custom.CustomMob;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Changes the mob list and spawning limits in a mode's YAML file. Only the fields named here can be
 * written, each within its range.
 */
final class MobFiles {
    private MobFiles() {}

    private static final String ROOT = "mob-spawning";
    private static final String LIST = ROOT + ".mobs";
    private static final int MOST_ENTRIES = 100;

    private record Range(double min, double max, boolean whole) {}

    private static final Map<String, Range> ENTRY = Map.ofEntries(
            Map.entry("weight", new Range(1, 1000, true)),
            Map.entry("min-count", new Range(1, 20, true)),
            Map.entry("max-count", new Range(1, 20, true)),
            Map.entry("max-alive", new Range(0, 200, true)),
            Map.entry("cooldown-seconds", new Range(0, 3600, true)),
            Map.entry("start-after-seconds", new Range(0, 3600, true)));

    private static final Map<String, Range> CHAIN = Map.of(
            "reach-radius", new Range(4, 30, false),
            "damage", new Range(0, 10000, false),
            "damage-percent", new Range(0, 100, false),
            "effect-duration-ticks", new Range(10, 100, true));

    private static final Map<String, Range> SPAWNING = Map.of(
            "spawn-interval-ticks", new Range(20, 72000, true),
            "max-total-mobs", new Range(0, 300, true),
            "max-mobs-per-player", new Range(0, 100, true),
            "spawn-distance", new Range(4, 100, false));

    /** Changes one of the limits above the mob list. */
    static String spawning(File file, String key, Object value) throws IOException {
        YamlConfiguration config = ModeFiles.load(file);
        if (!config.contains(ROOT)) return "This mode has no mob spawning";
        Object wanted;
        if (key.equals("enabled") || key.equals("cleanup-on-end")) {
            if (!(value instanceof Boolean)) return "That needs on or off";
            wanted = value;
        } else if (key.equals("spawn-y-mode")) {
            if (!List.of("surface", "player", "random").contains(String.valueOf(value))) {
                return "Pick surface, player or random";
            }
            wanted = String.valueOf(value);
        } else {
            Range range = SPAWNING.get(key);
            if (range == null) return "There is no setting called " + key;
            String problem = check(value, range);
            if (problem != null) return problem;
            wanted = number(value, range);
        }
        config.set(ROOT + "." + key, wanted);
        config.save(file);
        return null;
    }

    static String add(File file, String id, String type) throws IOException {
        YamlConfiguration config = ModeFiles.load(file);
        if (!config.contains(ROOT)) return "This mode has no mob spawning";
        List<Map<String, Object>> mobs = entries(config);
        if (mobs.size() >= MOST_ENTRIES) return "That is as many mobs as one mode takes";
        for (Map<String, Object> mob : mobs) {
            if (id.equals(String.valueOf(mob.get("id"))) && type.equalsIgnoreCase(String.valueOf(mob.get("type")))) {
                return "That mob is already in this mode";
            }
        }
        Map<String, Object> mob = new LinkedHashMap<>();
        mob.put("id", id);
        mob.put("type", type);
        mob.put("weight", 10);
        mob.put("min-count", 1);
        mob.put("max-count", 1);
        mob.put("health-multiplier", 1.0);
        mob.put("damage-multiplier", 1.0);
        mobs.add(mob);
        return save(config, file, mobs);
    }

    /**
     * @param index where the entry is in the list
     * @param id    what the page thinks is there, so a list changed meanwhile is not edited blindly
     * @param field an entry field, a {@link MobStat}, {@code chain.<name>} for its chain-attack block, or
     *              {@code own} with the stat that goes back to what the mob has by itself
     */
    static String change(File file, int index, String id, String field, Object value) throws IOException {
        YamlConfiguration config = ModeFiles.load(file);
        List<Map<String, Object>> mobs = entries(config);
        Map<String, Object> mob = at(mobs, index, id);
        if (mob == null) return "The list has changed. Reload the page.";
        String problem = change(mob, field, value);
        return problem != null ? problem : save(config, file, mobs);
    }

    /** Changes one number for every mob in the list, or gives them all their own back. */
    static String changeAll(File file, String field, Object value) throws IOException {
        if (!field.equals("own") && MobStat.byId(field) == null) return "There is no setting called " + field;
        YamlConfiguration config = ModeFiles.load(file);
        List<Map<String, Object>> mobs = entries(config);
        for (Map<String, Object> mob : mobs) {
            String problem = change(mob, field, value);
            if (problem != null) return problem;
        }
        return save(config, file, mobs);
    }

    private static String change(Map<String, Object> mob, String field, Object value) {
        if (field.equals("enabled")) {
            if (!(value instanceof Boolean)) return "That needs on or off";
            mob.put("enabled", value);
        } else if (field.equals("own")) {
            MobStat stat = MobStat.byId(String.valueOf(value));
            if (stat == null) return "There is no setting called " + value;
            mob.remove(stat.id());
            // These two can also be changed by a multiplier, and its own means its own
            if (stat == MobStat.HEALTH || stat == MobStat.DAMAGE) mob.put(stat.id() + "-multiplier", 1.0);
        } else if (field.startsWith("chain.")) {
            String key = field.substring("chain.".length());
            Map<String, Object> chain = new LinkedHashMap<>();
            if (mob.get("chain-attack") instanceof Map<?, ?> old) {
                old.forEach((k, v) -> chain.put(String.valueOf(k), v));
            }
            switch (key) {
                case "enabled" -> {
                    if (!(value instanceof Boolean)) return "That needs on or off";
                    chain.put(key, value);
                }
                case "effect" -> {
                    if (!CustomMob.CHAIN_EFFECTS.contains(String.valueOf(value))) return "There is no such effect";
                    chain.put(key, String.valueOf(value));
                }
                case "damage-mode" -> {
                    if (!"amount".equals(value) && !"percent".equals(value)) {
                        return "Damage is either an amount or a percent";
                    }
                    chain.put(key, value);
                }
                default -> {
                    Range range = CHAIN.get(key);
                    if (range == null) return "There is no setting called " + field;
                    String problem = check(value, range);
                    if (problem != null) return problem;
                    chain.put(key, number(value, range));
                }
            }
            mob.put("chain-attack", chain);
        } else {
            MobStat stat = MobStat.byId(field);
            Range range = stat != null ? new Range(stat.min(), stat.max(), false) : ENTRY.get(field);
            if (range == null) return "There is no setting called " + field;
            String problem = check(value, range);
            if (problem != null) return problem;
            Number wanted = number(value, range);
            mob.put(field, wanted);
            // Keep the two counts the right way round
            if (field.equals("min-count") && intOf(mob.get("max-count")) < wanted.intValue()) {
                mob.put("max-count", wanted);
            }
            if (field.equals("max-count") && intOf(mob.get("min-count")) > wanted.intValue()) {
                mob.put("min-count", wanted);
            }
        }
        return null;
    }

    static String remove(File file, int index, String id) throws IOException {
        YamlConfiguration config = ModeFiles.load(file);
        List<Map<String, Object>> mobs = entries(config);
        if (at(mobs, index, id) == null) return "The list has changed. Reload the page.";
        mobs.remove(index);
        return save(config, file, mobs);
    }

    /** Takes a deleted mob of your own out of a mode's list. Returns whether it was in it. */
    static boolean removeCustom(File file, String id) throws IOException {
        if (!file.exists()) return false;
        YamlConfiguration config = ModeFiles.load(file);
        List<Map<String, Object>> mobs = entries(config);
        if (!mobs.removeIf(m -> id.equals(String.valueOf(m.get("id")))
                && "custom".equalsIgnoreCase(String.valueOf(m.get("type"))))) {
            return false;
        }
        save(config, file, mobs);
        return true;
    }

    /** The mob list as maps that can be changed, in file order. */
    static List<Map<String, Object>> entries(YamlConfiguration config) {
        List<Map<String, Object>> mobs = new ArrayList<>();
        for (Map<?, ?> raw : config.getMapList(LIST)) {
            Map<String, Object> mob = new LinkedHashMap<>();
            raw.forEach((key, value) -> mob.put(String.valueOf(key), value));
            mobs.add(mob);
        }
        return mobs;
    }

    private static Map<String, Object> at(List<Map<String, Object>> mobs, int index, String id) {
        if (index < 0 || index >= mobs.size()) return null;
        Map<String, Object> mob = mobs.get(index);
        return id.equals(String.valueOf(mob.get("id"))) ? mob : null;
    }

    private static String save(YamlConfiguration config, File file, List<Map<String, Object>> mobs) throws IOException {
        config.set(LIST, mobs);
        config.save(file);
        return null;
    }

    private static String check(Object value, Range range) {
        if (!(value instanceof Number n) || !Double.isFinite(n.doubleValue())) return "That needs a number";
        double d = n.doubleValue();
        if (d < range.min || d > range.max) return "Keep it between " + plain(range.min) + " and " + plain(range.max);
        if (range.whole && d != Math.rint(d)) return "That needs a whole number";
        return null;
    }

    private static Number number(Object value, Range range) {
        double d = ((Number) value).doubleValue();
        return range.whole || d == Math.rint(d) ? (Number) (int) d : (Number) d;
    }

    private static int intOf(Object value) {
        return value instanceof Number n ? n.intValue() : 1;
    }

    private static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
