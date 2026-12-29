package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.services.mobspawn.MobSpawnConfig;
import com.blockforge.chaoscraft.services.mobspawn.MobSpawnEntry;
import com.blockforge.chaoscraft.services.mobspawn.MobSpawnService;
import com.blockforge.chaoscraft.services.mobspawn.MobStat;
import com.blockforge.chaoscraft.services.mobspawn.custom.CustomMob;
import com.google.gson.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** The panel's Mobs tab. Every method runs on the server's main thread. */
final class MobsApi {

    private static final Gson GSON = new Gson();

    private final ChaosCraftPlugin plugin;
    private final MobCatalog catalog;

    MobsApi(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        this.catalog = new MobCatalog(plugin);
    }

    JsonObject catalog() {
        JsonObject result = catalog.json();
        result.add("custom", ownMobs());
        return result;
    }

    // ---- One mode ----

    JsonObject mobs(AbstractMode mode) throws IOException {
        JsonObject result = new JsonObject();
        File file = file(mode);
        YamlConfiguration yaml = file.exists() ? ModeFiles.load(file) : new YamlConfiguration();
        boolean supported = yaml.contains("mob-spawning");
        result.addProperty("supported", supported);
        result.addProperty("damageScale",
                com.blockforge.chaoscraft.api.difficulty.Difficulty.damage(mode.getName()));
        if (!supported) return result;

        boolean chainMode = mode.getName().equals("chain");
        result.addProperty("chain", chainMode);
        result.addProperty("active", mode.isActive());
        result.addProperty("alive", service().getActiveMobCount(mode.getName()));

        if (yaml.getBoolean("rain-from-sky.enabled")) {
            result.addProperty("note", "The mobs that rain from the sky use these numbers too. Where one is not set "
                    + "here, they have " + plain(yaml.getDouble("difficulty-multiplier", 15)) + " times the health shown, bite for at least "
                    + plain(yaml.getDouble("mob-ai.bite-damage-floor", 100)) + " and notice players from "
                    + plain(yaml.getDouble("mob-ai.detection-range", 14)) + " blocks away.");
        }
        MobSpawnConfig config = new MobSpawnConfig(yaml);
        JsonObject spawning = new JsonObject();
        spawning.addProperty("enabled", config.isEnabled());
        spawning.addProperty("spawn-interval-ticks", config.getSpawnIntervalTicks());
        spawning.addProperty("max-total-mobs", config.getMaxTotalMobs());
        spawning.addProperty("max-mobs-per-player", config.getMaxMobsPerPlayer());
        spawning.addProperty("spawn-distance", config.getSpawnDistance());
        spawning.addProperty("spawn-y-mode", config.getSpawnYMode());
        spawning.addProperty("cleanup-on-end", config.isCleanupOnEnd());
        result.add("spawning", spawning);

        Set<String> mythic = new HashSet<>();
        Map<String, String> mythicNames = new HashMap<>();
        for (MobCatalog.Mythic mob : catalog.mythic()) {
            mythic.add(mob.id());
            mythicNames.put(mob.id(), mob.name());
        }

        List<Map<String, Object>> maps = MobFiles.entries(yaml);
        List<MobSpawnEntry> entries = config.getMobs();
        JsonArray list = new JsonArray();
        for (int i = 0; i < entries.size(); i++) {
            MobSpawnEntry entry = entries.get(i);
            MobSpawnEntry.Rules rules = entry.rules();
            CustomMob own = entry.getType() == MobSpawnEntry.MobType.CUSTOM ? service().mobs().get(entry.getId()) : null;

            JsonObject o = new JsonObject();
            o.addProperty("index", i);
            o.addProperty("id", entry.getId());
            o.addProperty("type", entry.getType().name().toLowerCase(Locale.ROOT));
            String name = entry.getId();
            boolean found = true;
            switch (entry.getType()) {
                case CUSTOM -> {
                    found = own != null;
                    if (own != null) name = own.name().replaceAll("&[0-9a-fk-orA-FK-OR]", "");
                }
                case MYTHICMOBS -> {
                    found = mythic.contains(entry.getId());
                    String shown = mythicNames.get(entry.getId());
                    if (shown != null && !shown.isEmpty()) name = shown;
                }
                case VANILLA -> {
                    found = entry.resolveEntityType() != null;
                    name = PanelApi.pretty(entry.getId().toLowerCase(Locale.ROOT));
                }
            }
            o.addProperty("name", name);
            o.addProperty("found", found);

            JsonObject values = new JsonObject();
            values.addProperty("enabled", rules.enabled());
            values.addProperty("weight", entry.getWeight());
            values.addProperty("min-count", entry.getMinCount());
            values.addProperty("max-count", entry.getMaxCount());
            values.addProperty("max-alive", rules.maxAlive());
            values.addProperty("cooldown-seconds", rules.cooldownSeconds());
            values.addProperty("start-after-seconds", rules.startAfterSeconds());
            o.add("values", values);

            o.add("numbers", numbers(entry, own));
            if (chainMode) {
                o.add("chain", chainValues(yaml, own, maps.get(i)));
            }
            list.add(o);
        }
        result.add("entries", list);

        JsonArray players = new JsonArray();
        Bukkit.getOnlinePlayers().forEach(p -> players.add(p.getName()));
        result.add("players", players);
        result.add("custom", ownMobs());
        return result;
    }

    /** Every number of the mob: what counts in this mode, and what the mob has by itself. */
    private JsonArray numbers(MobSpawnEntry entry, CustomMob mine) {
        MobCatalog.Written written = entry.getType() == MobSpawnEntry.MobType.MYTHICMOBS
                ? catalog.written(entry.getId()) : null;
        Map<MobStat, Double> own = new EnumMap<>(MobStat.class);
        EntityType creature = switch (entry.getType()) {
            case VANILLA -> entry.resolveEntityType();
            case CUSTOM -> mine == null ? null : mine.creature();
            case MYTHICMOBS -> creature(written.creature());
        };
        if (creature != null && creature.hasDefaultAttributes()) {
            for (MobStat stat : MobStat.values()) {
                AttributeInstance attribute = creature.getDefaultAttributes().getAttribute(stat.attribute());
                if (attribute != null) own.put(stat, attribute.getBaseValue());
            }
        }
        if (mine != null) {
            own.computeIfPresent(MobStat.SPEED, (stat, usual) -> usual * mine.speed());
            own.computeIfPresent(MobStat.TRACKING, (stat, usual) -> Math.max(32, usual));
            own.put(MobStat.HEALTH, mine.health());
            own.put(MobStat.DAMAGE, mine.damage());
            own.put(MobStat.KNOCKBACK_RESISTANCE, mine.knockbackResistance());
        } else {
            own.putAll(service().seen(entry));
        }
        if (written != null) own.putAll(written.numbers());

        Map<MobStat, Double> changed = entry.numbers(own);
        JsonArray list = new JsonArray();
        for (MobStat stat : MobStat.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("key", stat.id());
            o.addProperty("label", stat.label());
            o.addProperty("help", stat.help());
            o.addProperty("min", stat.min());
            if (stat.max() < Limit.NONE) o.addProperty("max", stat.max());
            o.addProperty("value", changed.getOrDefault(stat, own.get(stat)));
            o.addProperty("own", own.get(stat));
            o.addProperty("set", changed.containsKey(stat));
            o.addProperty("mythic", written != null && written.numbers().containsKey(stat));
            list.add(o);
        }
        return list;
    }

    /** MythicMobs has some kinds of its own, like BABY_ZOMBIE. */
    private static EntityType creature(String name) {
        try {
            return EntityType.valueOf(name.toUpperCase(Locale.ROOT).replaceFirst("^BABY_", ""));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** What the mob's chain really does: its own settings over its mob's over the mode's. */
    private JsonObject chainValues(YamlConfiguration yaml, CustomMob own, Map<String, Object> entry) {
        String base = "gimmick.chain-attack.";
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("enabled", true);
        values.put("effect", yaml.getString(base + "default-effect", "PULL"));
        values.put("reach-radius", yaml.getDouble(base + "default-reach-radius", 12));
        values.put("damage-mode", yaml.getString(base + "damage-mode", "amount"));
        values.put("damage", yaml.getDouble(base + "damage", 15));
        values.put("damage-percent", yaml.getDouble(base + "damage-percent", 15));
        values.put("effect-duration-ticks", yaml.getInt(base + "default-effect-duration-ticks", 30));
        if (own != null) values.putAll(own.chainAttack());
        if (entry.get("chain-attack") instanceof Map<?, ?> mine) {
            mine.forEach((k, v) -> values.put(String.valueOf(k), v));
        }
        return GSON.toJsonTree(values).getAsJsonObject();
    }

    private JsonArray ownMobs() {
        JsonArray list = new JsonArray();
        for (CustomMob mob : service().mobs().all()) {
            JsonObject o = GSON.toJsonTree(mob.toMap()).getAsJsonObject();
            o.addProperty("id", mob.id());
            list.add(o);
        }
        return list;
    }

    // ---- Changing ----

    String spawning(AbstractMode mode, JsonObject body) throws IOException {
        String key = PanelApi.string(body, "key");
        String problem = MobFiles.spawning(file(mode), key, plain(body.get("value")));
        if (problem == null) plugin.reloadModeSettings(mode);
        return problem;
    }

    String add(AbstractMode mode, JsonObject body) throws IOException {
        String id = PanelApi.string(body, "id");
        String type = PanelApi.string(body, "type");
        boolean real = switch (type) {
            case "mythicmobs" -> catalog.mythic().stream().anyMatch(m -> m.id().equals(id));
            case "vanilla" -> catalog.vanilla().contains(id);
            case "custom" -> service().mobs().get(id) != null;
            default -> false;
        };
        if (!real) return "The server has no mob like that";
        String problem = MobFiles.add(file(mode), id, type);
        if (problem == null) plugin.reloadModeSettings(mode);
        return problem;
    }

    String change(AbstractMode mode, JsonObject body) throws IOException {
        String problem = MobFiles.change(file(mode), index(body), PanelApi.string(body, "id"),
                PanelApi.string(body, "field"), plain(body.get("value")));
        if (problem == null) plugin.reloadModeSettings(mode);
        return problem;
    }

    String changeAll(AbstractMode mode, JsonObject body) throws IOException {
        String problem = MobFiles.changeAll(file(mode), PanelApi.string(body, "field"), plain(body.get("value")));
        if (problem == null) plugin.reloadModeSettings(mode);
        return problem;
    }

    String remove(AbstractMode mode, JsonObject body) throws IOException {
        String problem = MobFiles.remove(file(mode), index(body), PanelApi.string(body, "id"));
        if (problem == null) plugin.reloadModeSettings(mode);
        return problem;
    }

    /** Makes a new mob of your own, or changes one. Returns its id. */
    String save(JsonObject body) {
        if (!body.has("mob") || !body.get("mob").isJsonObject()) throw new WebServer.Refused(400, "No mob");
        Map<?, ?> values = GSON.fromJson(body.get("mob"), Map.class);
        String id = body.has("id") ? PanelApi.string(body, "id") : "";
        if (service().mobs().get(id) == null) {
            // A new one: take an id from the name that nothing else uses
            String base = CustomMob.idFor(String.valueOf(values.get("name")));
            if (base.isEmpty()) throw new WebServer.Refused(400, "Give it a name with letters in it");
            id = base;
            for (int n = 2; service().mobs().get(id) != null; n++) {
                id = base.substring(0, Math.min(base.length(), 36)) + "_" + n;
            }
        }
        CustomMob mob;
        try {
            mob = CustomMob.parse(id, values);
        } catch (IllegalArgumentException e) {
            throw new WebServer.Refused(400, e.getMessage());
        }
        if (!mob.model().isEmpty() && !catalog.models().contains(mob.model())) {
            throw new WebServer.Refused(400, "ModelEngine has no model called " + mob.model());
        }
        String problem = service().mobs().save(mob);
        if (problem != null) throw new WebServer.Refused(400, problem);
        return id;
    }

    /** Deletes a mob of your own and takes it out of the modes that used it. */
    int delete(JsonObject body) throws IOException {
        String id = PanelApi.string(body, "id");
        String problem = service().mobs().delete(id);
        if (problem != null) throw new WebServer.Refused(400, problem);
        int modes = 0;
        for (AbstractMode mode : plugin.getModeManager().getAllModes()) {
            if (MobFiles.removeCustom(file(mode), id)) {
                plugin.reloadModeSettings(mode);
                modes++;
            }
        }
        return modes;
    }

    /** Spawns one next to a player, to see it. */
    void tryOut(AbstractMode mode, JsonObject body) throws IOException {
        Player player = Bukkit.getPlayerExact(PanelApi.string(body, "player"));
        if (player == null) throw new WebServer.Refused(404, "That player is not online");
        String id = PanelApi.string(body, "id");
        String type = PanelApi.string(body, "type");

        MobSpawnEntry entry = new MobSpawnConfig(ModeFiles.load(file(mode))).getMobs().stream()
                .filter(m -> m.getId().equals(id) && m.getType().name().equalsIgnoreCase(type))
                .findFirst().orElse(null);
        if (entry == null) {
            if (!type.equals("custom") || service().mobs().get(id) == null) {
                throw new WebServer.Refused(404, "This mode does not have that mob");
            }
            entry = new MobSpawnEntry(id, MobSpawnEntry.MobType.CUSTOM, 1, 1, 1, 1, 1);
        }

        Vector ahead = player.getLocation().getDirection().setY(0);
        if (ahead.lengthSquared() < 0.01) ahead = new Vector(1, 0, 0);
        Location at = player.getLocation().add(ahead.normalize().multiply(7));
        for (int up = 0; up < 6 && !at.getBlock().isPassable(); up++) at.add(0, 1, 0);

        if (service().spawnAndRegister(mode.getName(), entry, at) == null) {
            throw new WebServer.Refused(500, "It did not spawn. The server log says why.");
        }
        player.sendMessage(Component.text("A test mob has arrived."
                + (mode.isActive() ? "" : " It goes away after two minutes."), NamedTextColor.GREEN));
    }

    // ---- Helpers ----

    private MobSpawnService service() {
        return plugin.getMobSpawnService();
    }

    private static File file(AbstractMode mode) {
        return new File(mode.getModeConfig().getModeFolder(), mode.getName() + ".yml");
    }

    private static int index(JsonObject body) {
        return (int) PanelApi.number(body, "index");
    }

    private static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static Object plain(JsonElement raw) {
        if (raw == null || !raw.isJsonPrimitive()) throw new WebServer.Refused(400, "No value");
        JsonPrimitive primitive = raw.getAsJsonPrimitive();
        if (primitive.isBoolean()) return primitive.getAsBoolean();
        if (primitive.isNumber()) return primitive.getAsDouble();
        if (primitive.getAsString().length() > 100) throw new WebServer.Refused(400, "That is too long");
        return primitive.getAsString();
    }
}
