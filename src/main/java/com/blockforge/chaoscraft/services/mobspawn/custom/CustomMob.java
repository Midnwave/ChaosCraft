package com.blockforge.chaoscraft.services.mobspawn.custom;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;

import java.util.*;

/**
 * One of the plugin's own mobs: a vanilla creature with its own numbers, gear, look and abilities.
 * Saved in {@code mobs.yml} and made or changed on the web panel.
 */
public record CustomMob(String id, String name, EntityType creature, double health, double damage, double speed,
                        double size, double knockbackResistance, boolean glowing,
                        Map<EquipmentSlot, Material> equipment, String model, Set<MobAbility> abilities,
                        double abilityDamage, ChainGrab chain) {

    /** What the mob's chain does in Chain mode. */
    public record ChainGrab(boolean enabled, String effect, double reach, double damage, int durationTicks) {
        public static final ChainGrab DEFAULT = new ChainGrab(true, "PULL", 12, 15, 30);

        Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("enabled", enabled);
            map.put("effect", effect);
            map.put("reach-radius", reach);
            map.put("damage", damage);
            map.put("effect-duration-ticks", durationTicks);
            return map;
        }
    }

    public static final List<String> CHAIN_EFFECTS =
            List.of("PULL", "SWING", "SLAM", "LAUNCH", "ANCHOR", "DAMAGE_ONLY");

    /** Creatures that fight on their own. Ones this server version does not have are left out. */
    private static final String[] CREATURES = {
            "ZOMBIE", "HUSK", "DROWNED", "ZOMBIE_VILLAGER", "SKELETON", "STRAY", "BOGGED", "PARCHED",
            "WITHER_SKELETON", "SPIDER", "CAVE_SPIDER", "ENDERMAN", "BLAZE", "WITCH", "VINDICATOR", "PILLAGER",
            "EVOKER", "RAVAGER", "PIGLIN_BRUTE", "PIGLIN", "HOGLIN", "ZOGLIN", "IRON_GOLEM", "BREEZE",
            "PHANTOM", "VEX", "SLIME", "MAGMA_CUBE", "SILVERFISH", "ENDERMITE", "WOLF", "POLAR_BEAR"
    };

    public static final Map<String, EquipmentSlot> SLOTS = new LinkedHashMap<>();
    static {
        SLOTS.put("hand", EquipmentSlot.HAND);
        SLOTS.put("off-hand", EquipmentSlot.OFF_HAND);
        SLOTS.put("head", EquipmentSlot.HEAD);
        SLOTS.put("chest", EquipmentSlot.CHEST);
        SLOTS.put("legs", EquipmentSlot.LEGS);
        SLOTS.put("feet", EquipmentSlot.FEET);
    }

    public static List<EntityType> creatures() {
        List<EntityType> found = new ArrayList<>();
        for (String name : CREATURES) {
            try {
                found.add(EntityType.valueOf(name));
            } catch (IllegalArgumentException ignored) {
                // not on this version
            }
        }
        return found;
    }

    /** The settings Chain mode reads for this mob's chain. */
    public Map<String, Object> chainAttack() {
        return chain.toMap();
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("creature", creature.name());
        map.put("health", health);
        map.put("damage", damage);
        map.put("speed", speed);
        map.put("size", size);
        map.put("knockback-resistance", knockbackResistance);
        map.put("glowing", glowing);
        Map<String, Object> gear = new LinkedHashMap<>();
        SLOTS.forEach((key, slot) -> {
            Material material = equipment.get(slot);
            if (material != null) gear.put(key, material.name());
        });
        map.put("equipment", gear);
        map.put("model", model);
        map.put("abilities", abilities.stream().map(MobAbility::id).toList());
        map.put("ability-damage", abilityDamage);
        map.put("chain-attack", chain.toMap());
        return map;
    }

    /**
     * Reads a mob from plain values, as in {@code mobs.yml} or sent by the panel.
     *
     * @throws IllegalArgumentException with a message a person can act on
     */
    public static CustomMob parse(String id, Map<?, ?> map) {
        if (!id.matches("[a-z0-9_]{1,40}")) {
            throw new IllegalArgumentException("A mob id is small letters, numbers and underscores");
        }
        String name = text(map, "name", id).strip();
        if (name.isEmpty() || name.length() > 48 || name.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Give it a name of up to 48 letters");
        }

        EntityType creature = creatures().stream()
                .filter(t -> t.name().equalsIgnoreCase(text(map, "creature", "ZOMBIE")))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "That creature cannot be used: " + text(map, "creature", "")));

        Map<EquipmentSlot, Material> equipment = new EnumMap<>(EquipmentSlot.class);
        if (map.get("equipment") instanceof Map<?, ?> gear) {
            for (Map.Entry<?, ?> e : gear.entrySet()) {
                EquipmentSlot slot = SLOTS.get(String.valueOf(e.getKey()));
                String wanted = String.valueOf(e.getValue()).strip();
                if (slot == null || wanted.isEmpty() || wanted.equalsIgnoreCase("none")) continue;
                Material material = Material.matchMaterial(wanted);
                if (material == null || material.isLegacy() || material.isAir() || !material.isItem()) {
                    throw new IllegalArgumentException("There is no item called " + wanted);
                }
                equipment.put(slot, material);
            }
        }

        Set<MobAbility> abilities = EnumSet.noneOf(MobAbility.class);
        if (map.get("abilities") instanceof Collection<?> list) {
            for (Object entry : list) {
                MobAbility ability = MobAbility.byId(String.valueOf(entry));
                if (ability == null) throw new IllegalArgumentException("There is no ability called " + entry);
                abilities.add(ability);
            }
        }

        String model = text(map, "model", "").strip();
        if (!model.matches("[A-Za-z0-9_.\\- ]{0,64}")) {
            throw new IllegalArgumentException("That model name has characters it cannot have");
        }

        double damage = number(map, "damage", 6, 0, 10000, "Melee damage");
        ChainGrab chain = ChainGrab.DEFAULT;
        if (map.get("chain-attack") instanceof Map<?, ?> grab) {
            String effect = text(grab, "effect", "PULL").toUpperCase(Locale.ROOT);
            if (!CHAIN_EFFECTS.contains(effect)) {
                throw new IllegalArgumentException("There is no chain effect called " + effect);
            }
            chain = new ChainGrab(flag(grab, "enabled", true), effect,
                    number(grab, "reach-radius", 12, 4, 30, "Chain reach"),
                    number(grab, "damage", 15, 0, 10000, "Chain damage"),
                    (int) number(grab, "effect-duration-ticks", 30, 10, 100, "Chain time"));
        }

        return new CustomMob(id, name, creature,
                number(map, "health", 100, 1, 100000, "Health"),
                damage,
                number(map, "speed", 1, 0.2, 3, "Speed"),
                number(map, "size", 1, 0.3, 4, "Size"),
                number(map, "knockback-resistance", 0, 0, 1, "Knockback resistance"),
                flag(map, "glowing", false),
                Collections.unmodifiableMap(equipment),
                model,
                Collections.unmodifiableSet(abilities),
                number(map, "ability-damage", damage * 2, 0, 10000, "Ability damage"),
                chain);
    }

    /** An id for a new mob, made from its name. */
    public static String idFor(String name) {
        String id = name.replaceAll("[&§][0-9a-fk-orA-FK-OR]", "").toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return id.length() > 40 ? id.substring(0, 40) : id;
    }

    private static String text(Map<?, ?> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null ? fallback : String.valueOf(value);
    }

    private static boolean flag(Map<?, ?> map, String key, boolean fallback) {
        return map.get(key) instanceof Boolean b ? b : fallback;
    }

    private static double number(Map<?, ?> map, String key, double fallback, double min, double max, String label) {
        Object value = map.get(key);
        if (value == null) return Math.max(min, Math.min(max, fallback));
        if (!(value instanceof Number n) || !Double.isFinite(n.doubleValue())) {
            throw new IllegalArgumentException(label + " needs a number");
        }
        double number = n.doubleValue();
        if (number < min || number > max) {
            throw new IllegalArgumentException(label + " goes from " + plain(min) + " to " + plain(max));
        }
        return number;
    }

    private static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
