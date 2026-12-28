package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.services.mobspawn.MobStat;
import com.blockforge.chaoscraft.services.mobspawn.custom.CustomMob;
import com.blockforge.chaoscraft.services.mobspawn.custom.MobAbility;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.lang.reflect.Method;
import java.util.*;

/** What the server has to make mobs from: MythicMobs, vanilla creatures, models and items. */
final class MobCatalog {

    private static final Map<String, String[]> ITEMS = new LinkedHashMap<>();
    static {
        ITEMS.put("hand", new String[] {"WOODEN_SWORD", "STONE_SWORD", "COPPER_SWORD", "IRON_SWORD", "GOLDEN_SWORD",
                "DIAMOND_SWORD", "NETHERITE_SWORD", "IRON_AXE", "DIAMOND_AXE", "NETHERITE_AXE", "MACE", "TRIDENT",
                "IRON_SPEAR", "NETHERITE_SPEAR", "BOW", "CROSSBOW", "IRON_PICKAXE", "NETHERITE_HOE", "IRON_CHAIN",
                "LANTERN", "BLAZE_ROD"});
        ITEMS.put("off-hand", new String[] {"SHIELD", "LANTERN", "SOUL_LANTERN", "TORCH", "IRON_CHAIN", "BONE"});
        ITEMS.put("head", armour("HELMET", "TURTLE_HELMET", "CARVED_PUMPKIN", "SKELETON_SKULL",
                "WITHER_SKELETON_SKULL", "ZOMBIE_HEAD", "PIGLIN_HEAD"));
        ITEMS.put("chest", armour("CHESTPLATE"));
        ITEMS.put("legs", armour("LEGGINGS"));
        ITEMS.put("feet", armour("BOOTS"));
    }

    private static String[] armour(String piece, String... extra) {
        List<String> list = new ArrayList<>();
        for (String material : new String[] {"LEATHER", "CHAINMAIL", "COPPER", "IRON", "GOLDEN", "DIAMOND", "NETHERITE"}) {
            list.add(material + "_" + piece);
        }
        list.addAll(List.of(extra));
        return list.toArray(String[]::new);
    }

    private final ChaosCraftPlugin plugin;

    MobCatalog(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    /** A MythicMobs mob on the server. */
    record Mythic(String id, String name, String creature, double health) {}

    List<Mythic> mythic() {
        List<Mythic> found = new ArrayList<>();
        if (!Bukkit.getPluginManager().isPluginEnabled("MythicMobs")) return found;
        try {
            Class<?> bukkit = Class.forName("io.lumine.mythic.bukkit.MythicBukkit");
            Class<?> mob = Class.forName("io.lumine.mythic.api.mobs.MythicMob");
            Object instance = bukkit.getMethod("inst").invoke(null);
            Object manager = instance.getClass().getMethod("getMobManager").invoke(instance);
            Collection<?> types = (Collection<?>) manager.getClass().getMethod("getMobTypes").invoke(manager);
            Method internalName = mob.getMethod("getInternalName");
            Method displayName = mob.getMethod("getDisplayName");
            Method entityType = mob.getMethod("getEntityTypeString");
            Method maxHealth = mob.getMethod("getHealth");
            for (Object type : types) {
                Object id = detail(internalName, type);
                if (id == null) continue;
                Object name = value(detail(displayName, type));
                Object creature = detail(entityType, type);
                Object health = value(detail(maxHealth, type));
                found.add(new Mythic(String.valueOf(id), name == null ? "" : clean(String.valueOf(name)),
                        creature == null ? "" : String.valueOf(creature),
                        health instanceof Number n ? n.doubleValue() : 0));
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            plugin.getLogger().warning("[Panel] Could not list the MythicMobs mobs: " + e);
        }
        found.sort(Comparator.comparing(Mythic::id, String.CASE_INSENSITIVE_ORDER));
        return found;
    }

    /**
     * What the file of a MythicMobs mob says about it.
     *
     * @param creature the kind of creature it is, or an empty name
     */
    record Written(String creature, Map<MobStat, Double> numbers) {
        private static final Written NOTHING = new Written("", Map.of());
    }

    Written written(String mythicId) {
        if (!Bukkit.getPluginManager().isPluginEnabled("MythicMobs")) return Written.NOTHING;
        try {
            Class<?> mob = Class.forName("io.lumine.mythic.api.mobs.MythicMob");
            Class<?> config = Class.forName("io.lumine.mythic.api.config.MythicConfig");
            Object instance = Class.forName("io.lumine.mythic.bukkit.MythicBukkit").getMethod("inst").invoke(null);
            Object manager = instance.getClass().getMethod("getMobManager").invoke(instance);
            Object found = manager.getClass().getMethod("getMythicMob", String.class).invoke(manager, mythicId);
            Object type = found instanceof Optional<?> maybe ? maybe.orElse(null) : found;
            if (type == null) return Written.NOTHING;

            Map<MobStat, Double> numbers = new EnumMap<>(MobStat.class);
            for (Map.Entry<MobStat, String> getter : Map.of(MobStat.HEALTH, "getHealth", MobStat.DAMAGE, "getDamage",
                    MobStat.ARMOR, "getArmor").entrySet()) {
                if (value(detail(mob.getMethod(getter.getValue()), type)) instanceof Number n && n.doubleValue() > 0) {
                    numbers.put(getter.getKey(), n.doubleValue());
                }
            }
            Object file = detail(mob.getMethod("getConfig"), type);
            Method isSet = config.getMethod("isSet", String.class);
            Method getString = config.getMethod("getString", String.class);
            for (MobStat stat : MobStat.values()) {
                for (String key : file == null || numbers.containsKey(stat) ? List.<String>of() : stat.mythicKeys()) {
                    if (!Boolean.TRUE.equals(isSet.invoke(file, key))) continue;
                    Double number = number(getString.invoke(file, key));
                    if (number != null) numbers.putIfAbsent(stat, number);
                }
            }
            Object creature = detail(mob.getMethod("getEntityTypeString"), type);
            return new Written(creature == null ? "" : String.valueOf(creature), numbers);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            plugin.getLogger().warning("[Panel] Could not read the MythicMobs mob " + mythicId + ": " + e);
            return Written.NOTHING;
        }
    }

    /** A plain number; MythicMobs also takes ranges and placeholders there, which have no one value. */
    private static Double number(Object written) {
        try {
            double number = Double.parseDouble(String.valueOf(written).strip());
            return Double.isFinite(number) ? number : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    List<String> vanilla() {
        List<String> found = new ArrayList<>();
        for (EntityType type : EntityType.values()) {
            if (type.isAlive() && type.isSpawnable() && type != EntityType.PLAYER && type != EntityType.ARMOR_STAND) {
                found.add(type.name());
            }
        }
        Collections.sort(found);
        return found;
    }

    /** ModelEngine's loaded blueprints. */
    List<String> models() {
        List<String> found = new ArrayList<>();
        if (!Bukkit.getPluginManager().isPluginEnabled("ModelEngine")) return found;
        try {
            Class<?> api = Class.forName("com.ticxo.modelengine.api.ModelEngineAPI");
            Object instance = api.getMethod("getAPI").invoke(null);
            Object registry = api.getMethod("getModelRegistry").invoke(instance);
            Object ids;
            try {
                ids = registry.getClass().getMethod("getOrderedId").invoke(registry);
            } catch (NoSuchMethodException e) {
                ids = registry.getClass().getMethod("getKeys").invoke(registry);
            }
            for (Object id : (Iterable<?>) ids) found.add(String.valueOf(id));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            plugin.getLogger().warning("[Panel] Could not list the ModelEngine models: " + e);
        }
        Collections.sort(found);
        return found;
    }

    JsonObject json() {
        JsonObject result = new JsonObject();

        JsonArray mythic = new JsonArray();
        for (Mythic mob : mythic()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", mob.id());
            o.addProperty("name", mob.name());
            o.addProperty("creature", mob.creature());
            o.addProperty("health", mob.health());
            mythic.add(o);
        }
        result.add("mythic", mythic);
        result.add("vanilla", strings(vanilla()));
        result.add("creatures", strings(CustomMob.creatures().stream().map(Enum::name).toList()));
        result.add("models", strings(models()));
        result.add("effects", strings(CustomMob.CHAIN_EFFECTS));

        JsonArray abilities = new JsonArray();
        for (MobAbility ability : MobAbility.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", ability.id());
            o.addProperty("label", ability.label());
            o.addProperty("help", ability.help());
            abilities.add(o);
        }
        result.add("abilities", abilities);

        JsonObject items = new JsonObject();
        ITEMS.forEach((slot, names) -> items.add(slot, strings(Arrays.stream(names)
                .filter(n -> Material.matchMaterial(n) != null).toList())));
        result.add("items", items);
        return result;
    }

    private static JsonArray strings(List<String> list) {
        JsonArray array = new JsonArray();
        list.forEach(array::add);
        return array;
    }

    /** One thing about one mob. Some mobs in a big library throw here; that must not lose the rest. */
    private static Object detail(Method getter, Object mob) {
        try {
            return getter.invoke(mob);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** MythicMobs wraps numbers and names in placeholder objects. */
    private static Object value(Object holder) {
        if (holder == null || holder instanceof Number || holder instanceof String) return holder;
        try {
            return holder.getClass().getMethod("get").invoke(holder);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Drops colour codes, which the panel cannot draw. */
    private static String clean(String name) {
        return name.replaceAll("<[^<>]{1,40}>", "").replaceAll("[&§]#?[0-9a-fA-Fk-oK-OrR]", "").strip();
    }
}
