package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackConfig;
import com.blockforge.chaoscraft.api.attack.AttackNotes;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.combat.DamageForAll;
import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.api.difficulty.*;
import com.blockforge.chaoscraft.api.dodge.DirectorSettings;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import com.blockforge.chaoscraft.api.dodge.DodgeMode;
import com.blockforge.chaoscraft.api.dodge.RigAttack;
import com.blockforge.chaoscraft.api.dodge.SimpleAttacks;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import com.blockforge.chaoscraft.modes.bloodnight.BloodLists;
import com.blockforge.chaoscraft.modes.bloodnight.BloodNightMode;
import com.blockforge.chaoscraft.modes.daybreak.DaybreakMode;
import com.blockforge.chaoscraft.modes.daybreak.SunTables;
import com.google.gson.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiFunction;

/** Everything the panel's pages can ask for or change. */
final class PanelApi {
    static final String COOKIE = "cc_panel";

    private final ChaosCraftPlugin plugin;
    private final PanelAuth auth;
    private final int sessionSeconds;
    private final JsonObject modeInfo;
    private final MobsApi mobs;
    private final BadgesApi badges;
    private final SunApi sun = new SunApi();
    private final BloodApi blood = new BloodApi();

    PanelApi(ChaosCraftPlugin plugin, PanelAuth auth, int sessionSeconds) {
        this.plugin = plugin;
        this.auth = auth;
        this.sessionSeconds = sessionSeconds;
        this.modeInfo = readModeInfo();
        this.mobs = new MobsApi(plugin);
        this.badges = new BadgesApi(plugin);
    }

    void handle(WebServer.Request request) throws Exception {
        String path = request.path().substring("/api/".length());
        boolean post = request.method().equals("POST");
        if (!post && !request.method().equals("GET")) throw new WebServer.Refused(405, "Not allowed");

        // Only the panel's own pages may change anything: other sites cannot set this header
        if (post && (!"1".equals(request.header("X-CC-Panel")) || !sameOrigin(request))) {
            throw new WebServer.Refused(403, "Refused");
        }

        if (path.equals("login") && post) {
            login(request);
            return;
        }
        PanelAuth.Session session = auth.session(request.cookie(COOKIE));
        if (session == null) throw new WebServer.Refused(401, "Sign in with /cc panel in game");

        if (!post) {
            switch (path) {
                case "state" -> request.json(onMain(() -> state(session)));
                case "mode" -> {
                    String mode = request.query("id");
                    request.json(onMain(() -> difficulty(mode(mode))));
                }
                case "attacks" -> {
                    String mode = request.query("mode");
                    request.json(onMain(() -> attacks(mode(mode))));
                }
                case "settings" -> {
                    String mode = request.query("mode");
                    request.json(onMain(() -> settings(mode(mode))));
                }
                case "preview" -> preview(request);
                case "boss" -> {
                    String mode = request.query("mode");
                    request.json(onMain(() -> boss(mode(mode))));
                }
                case "mobs" -> {
                    String mode = request.query("mode");
                    request.json(onMain(() -> mobs.mobs(mode(mode))));
                }
                case "sun-tables" -> {
                    String mode = request.query("mode");
                    request.json(onMain(() -> sun.show(sunMode(mode))));
                }
                case "blood-tables" -> {
                    String mode = request.query("mode");
                    request.json(onMain(() -> blood.show(bloodMode(mode))));
                }
                case "sun-names" -> request.json(onMain(sun::names));
                case "mob-catalog" -> request.json(onMain(mobs::catalog));
                case "packs" -> request.json(onMain(() -> plugin.getPackService().describe()));
                case "badges" -> request.json(onMain(badges::all));
                case "badge-holders" -> {
                    String badge = request.query("id");
                    request.json(onMain(() -> badges.holders(badge)));
                }
                case "updates" -> request.json(updates());
                default -> throw new WebServer.Refused(404, "Not found");
            }
            return;
        }

        if (path.equals("logout")) {
            auth.end(session.id());
            request.header("Set-Cookie", COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
            request.json(new JsonObject());
            return;
        }

        JsonObject body = request.body();
        switch (path) {
            case "preset" -> request.json(onMain(() -> applyPreset(session, body)));
            case "knob" -> request.json(onMain(() -> setKnob(session, body)));
            case "preset-save" -> request.json(onMain(() -> savePreset(session, body)));
            case "preset-delete" -> request.json(onMain(() -> deletePreset(session, body)));
            case "setting" -> request.json(onMain(() -> setSetting(session, body)));
            case "boss-setting" -> request.json(onMain(() -> setBoss(session, body)));
            case "sun-table" -> request.json(onMain(() -> changeSun(session, body)));
            case "blood-table" -> request.json(onMain(() -> changeBlood(session, body)));
            case "attack" -> request.json(onMain(() -> setAttack(session, body)));
            case "simple-attacks" -> request.json(onMain(() -> setSimpleAttacks(session, body)));
            case "simple-attacks-reset" -> request.json(onMain(() -> resetSimpleAttacks(session, body)));
            case "try" -> request.json(onMain(() -> tryAttack(session, body)));
            case "debug" -> request.json(onMain(() -> setDebug(session, body)));
            case "mob-spawning" -> request.json(onMain(() -> changeMobs(session, body, mobs::spawning, "changed the mob limits")));
            case "mob-add" -> request.json(onMain(() -> changeMobs(session, body, mobs::add, "added a mob")));
            case "mob-change" -> request.json(onMain(() -> changeMobs(session, body, mobs::change, "changed a mob")));
            case "mob-change-all" -> request.json(onMain(() -> changeMobs(session, body, mobs::changeAll, "changed every mob")));
            case "mob-remove" -> request.json(onMain(() -> changeMobs(session, body, mobs::remove, "removed a mob")));
            case "mob-save" -> request.json(onMain(() -> saveMob(session, body)));
            case "mob-delete" -> request.json(onMain(() -> deleteMob(session, body)));
            case "mob-try" -> request.json(onMain(() -> tryMob(session, body)));
            case "pack-add" -> request.json(onMain(() -> addPack(session, body)));
            case "pack-change" -> request.json(onMain(() -> changePack(session, body)));
            case "pack-options" -> request.json(onMain(() -> packOptions(session, body)));
            case "pack-send" -> request.json(onMain(() -> sendPacks(session)));
            case "badge-save" -> request.json(onMain(() -> badges.save(session.who(), body)));
            case "badge-delete" -> request.json(onMain(() -> badges.delete(session.who(), body)));
            case "badge-give" -> request.json(onMain(() -> badges.give(session.who(), body)));
            case "badge-take" -> request.json(onMain(() -> badges.take(session.who(), body)));
            case "badge-options" -> request.json(onMain(() -> badges.options(session.who(), body)));
            default -> throw new WebServer.Refused(404, "Not found");
        }
    }

    // ---- Signing in ----

    private void login(WebServer.Request request) throws IOException {
        PanelAuth.Session session = auth.redeem(string(request.body(), "token"));
        if (session == null) {
            throw new WebServer.Refused(401, "That link has been used or has expired. Run /cc panel again.");
        }
        request.header("Set-Cookie", COOKIE + "=" + session.id() + "; Path=/; Max-Age=" + sessionSeconds
                + "; HttpOnly; SameSite=Strict");
        JsonObject result = new JsonObject();
        result.addProperty("who", session.who());
        plugin.getLogger().info("[Panel] " + session.who() + " signed in");
        request.json(result);
    }

    private static boolean sameOrigin(WebServer.Request request) {
        String origin = request.header("Origin");
        if (origin == null) return true;
        try {
            String authority = URI.create(origin).getRawAuthority();
            return authority != null && authority.equalsIgnoreCase(request.header("Host"));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // ---- Reading ----

    private JsonObject state(PanelAuth.Session session) {
        JsonObject result = new JsonObject();
        result.addProperty("who", session.who());
        result.addProperty("version", plugin.getDescription().getVersion());
        result.addProperty("debug", plugin.isDebug());
        JsonArray players = new JsonArray();
        Bukkit.getOnlinePlayers().forEach(p -> players.add(p.getName()));
        result.add("players", players);

        DifficultyService service = plugin.getDifficultyService();
        JsonArray modes = new JsonArray();
        for (AbstractMode mode : plugin.getModeManager().getAllModes()) {
            JsonObject m = new JsonObject();
            String id = mode.getName();
            m.addProperty("id", id);
            JsonObject info = modeInfo.has(id) ? modeInfo.getAsJsonObject(id) : new JsonObject();
            m.addProperty("title", info.has("title") ? info.get("title").getAsString() : pretty(id));
            m.addProperty("summary", info.has("summary") ? info.get("summary").getAsString() : "");
            m.add("survive", info.has("survive") ? info.get("survive") : new JsonArray());
            m.addProperty("color", info.has("color") ? info.get("color").getAsString() : "#e8873a");
            m.addProperty("icon", info.has("icon") ? info.get("icon").getAsString() : "");
            m.addProperty("active", mode.isActive());
            m.addProperty("own", BossFields.tab(id));
            m.addProperty("show", mode.isShow());
            m.addProperty("preset", service.active(id));
            Preset preset = service.preset(service.active(id));
            m.addProperty("presetName", preset == null ? "Custom" : preset.name());
            AttackRegistry registry = mode.getAttackRegistry();
            m.addProperty("attacks", registry == null ? 0 : registry.size());
            m.addProperty("newAttacks", registry == null ? 0
                    : registry.getAll().stream().filter(a -> a instanceof RigAttack).count());
            if (mode instanceof DaybreakMode daybreak) {
                m.addProperty("films", daybreak.getAttackRegistry().getAll().stream().filter(a -> daybreak.films().has(a.getId())).count());
            }
            modes.add(m);
        }
        result.add("modes", modes);
        return result;
    }

    private JsonObject difficulty(AbstractMode mode) {
        String id = mode.getName();
        DifficultyService service = plugin.getDifficultyService();
        Set<AttackType> types = EnumSet.noneOf(AttackType.class);
        AttackRegistry registry = mode.getAttackRegistry();
        if (registry != null) registry.getAll().forEach(a -> types.add(a.getType()));
        // Only older attacks have a damage circle to widen; a mode without any has no use for it
        boolean circles = registry != null && registry.getAll().stream()
                .anyMatch(a -> !(a instanceof RigAttack) && !a.getConfig().isOptionsOnly());

        JsonObject result = new JsonObject();
        result.addProperty("id", id);
        result.addProperty("preset", service.active(id));

        Profile now = Difficulty.of(id);
        JsonArray knobs = new JsonArray();
        for (Knob knob : Knob.values()) {
            if (knob == Knob.RADIUS && !circles) continue;
            JsonObject k = new JsonObject();
            k.addProperty("key", knob.key());
            k.addProperty("label", knob.label());
            k.addProperty("help", knob.help());
            k.addProperty("min", knob.min());
            k.addProperty("max", knob.max());
            if (knob.open()) k.addProperty("open", true);
            k.addProperty("neutral", knob.neutral());
            k.addProperty("kind", knob.kind().name().toLowerCase(Locale.ROOT));
            k.addProperty("group", knob.scope() == Knob.Scope.ALL ? "all" : "dodge");
            boolean day = mode instanceof DaybreakMode, night = mode instanceof BloodNightMode;
            boolean applies = knob.scope() == Knob.Scope.ALL || mode instanceof DodgeMode
                    || day && DaybreakMode.KNOBS.contains(knob) || night && BloodNightMode.KNOBS.contains(knob);
            applies &= switch (knob) {
                // There is one giant, and it does one thing after the other
                case AT_ONCE -> !night;
                case MIX_DISPLAY -> types.contains(AttackType.BLOCK_DISPLAY);
                // Every attack of the sun is of this kind, so there is nothing to mix
                case MIX_ENVIRONMENT -> types.contains(AttackType.ENVIRONMENTAL) && !day;
                case MIX_MODELS -> types.contains(AttackType.MODEL_ENGINE);
                default -> true;
            };
            k.addProperty("applies", applies);
            k.addProperty("value", now.get(knob));
            knobs.add(k);
        }
        result.add("knobs", knobs);

        JsonArray presets = new JsonArray();
        for (Preset preset : service.presets()) {
            JsonObject p = new JsonObject();
            p.addProperty("id", preset.id());
            p.addProperty("name", preset.name());
            p.addProperty("description", preset.description());
            p.addProperty("builtIn", preset.builtIn());
            JsonObject values = new JsonObject();
            for (Knob knob : Knob.values()) values.addProperty(knob.key(), preset.profile().get(knob));
            p.add("values", values);
            presets.add(p);
        }
        result.add("presets", presets);
        return result;
    }

    private JsonObject attacks(AbstractMode mode) {
        JsonArray list = new JsonArray();
        AttackRegistry registry = mode.getAttackRegistry();
        if (registry != null) {
            for (AbstractAttack attack : registry.getAll()) {
                AttackConfig config = attack.getConfig();
                JsonObject a = new JsonObject();
                a.addProperty("id", attack.getId());
                a.addProperty("type", config.getType().name());
                a.addProperty("enabled", config.isEnabled());
                if (attack instanceof RigAttack rig) {
                    DodgeSpec spec = rig.spec();
                    a.addProperty("name", spec.name());
                    a.addProperty("dodge", true);
                    a.addProperty("category", spec.category().name());
                    a.addProperty("howTo", spec.howTo());
                    a.addProperty("tier", spec.tier());
                    a.addProperty("harmless", spec.harmless());
                    if (rig.simple()) a.add("facts", facts(rig));
                    JsonArray moves = new JsonArray();
                    spec.moves().stream().sorted().forEach(m -> moves.add(m.name()));
                    a.add("moves", moves);
                } else {
                    a.addProperty("name", pretty(attack.getId()));
                    a.addProperty("howTo", config.getDesignType());
                    if (mode instanceof DaybreakMode daybreak && daybreak.films().has(attack.getId())) a.addProperty("film", true);
                    if (mode instanceof BloodNightMode) {
                        // What it does depends on where it is and what stands around, so it can only be looked at in the game
                        a.addProperty("live", true);
                        a.addProperty("tag", BloodNightMode.isOnlyForTheChase(attack) ? "Only in the chase" : "From the first song on");
                    }
                }
                JsonArray fields = new JsonArray();
                boolean hurts = false;
                for (Field field : fields(config)) {
                    fields.add(field.json());
                    hurts |= field.only() != null || field.percentLabel() != null;
                }
                a.add("fields", fields);
                if (hurts) a.addProperty("damageMode", config.isPercentDamage() ? "percent" : "amount");
                list.add(a);
            }
        }
        JsonObject result = new JsonObject();
        result.add("attacks", list);
        result.add("inGame", inGame(mode));
        return result;
    }

    /**
     * What an attack's damage numbers turn into in the game right now: the mode's own
     * multiplier and the chosen difficulty on top. The files keep the plain numbers.
     */
    private JsonObject inGame(AbstractMode mode) {
        String id = mode.getName();
        DirectorSettings own = mode instanceof DodgeMode dodge ? dodge.getDirector().settings() : null;
        double multiplier = own == null ? 1 : own.damageMultiplier();
        if (own != null && own.harmless()) multiplier = 0;
        JsonObject result = new JsonObject();
        result.addProperty("amount", multiplier * Difficulty.flatDamage(id));
        result.addProperty("percent", multiplier * Difficulty.damage(id));
        DamageForAll.Range amount = DamageForAll.of(id, false), percent = DamageForAll.of(id, true);
        if (amount != null) result.add("all", ranges(amount, percent));
        return result;
    }

    /** The two ranges that count instead of every attack's own damage. */
    private static JsonObject ranges(DamageForAll.Range amount, DamageForAll.Range percent) {
        JsonObject both = new JsonObject();
        for (var range : Map.of("amount", amount, "percent", percent).entrySet()) {
            JsonArray numbers = new JsonArray();
            numbers.add(range.getValue().least());
            numbers.add(range.getValue().most());
            both.add(range.getKey(), numbers);
        }
        return both;
    }

    private JsonObject settings(AbstractMode mode) throws IOException {
        JsonArray list = new JsonArray();
        boolean day = BossFields.sun(mode.getName()), night = BossFields.blood(mode.getName());
        for (ModeFiles.Setting setting : ModeFiles.settings(settingsFile(mode))) {
            // These are on the tab of that mode, where each has its range
            if (BossFields.ownTab(mode.getName()) && BossFields.find(mode.getName(), setting.path()) != null) continue;
            if (day && SunTables.has(setting.path()) || night && BloodLists.has(setting.path())) continue;
            JsonObject s = new JsonObject();
            s.addProperty("path", setting.path());
            s.addProperty("type", setting.type());
            s.addProperty("editable", setting.editable());
            s.addProperty("help", setting.help());
            ModeFiles.Limits limits = ModeFiles.limits(setting.path());
            if (limits != null) {
                s.addProperty("min", limits.least());
                s.addProperty("max", limits.most());
            }
            List<String> choices = ModeFiles.choices(setting.path());
            if (choices != null) {
                JsonArray options = new JsonArray();
                choices.forEach(options::add);
                s.add("options", options);
            }
            switch (setting.value()) {
                case Boolean b -> s.addProperty("value", b);
                case Number n -> s.addProperty("value", n);
                default -> s.addProperty("value", String.valueOf(setting.value()));
            }
            list.add(s);
        }
        JsonObject result = new JsonObject();
        result.add("settings", list);
        return result;
    }

    /** The boss tab: each number about the boss, and how the boss that is up is doing. */
    private JsonObject boss(AbstractMode mode) throws IOException {
        String id = mode.getName();
        if (!BossFields.has(id)) throw new WebServer.Refused(404, "That mode has no boss");
        YamlConfiguration file = ModeFiles.load(settingsFile(mode));

        JsonArray fields = new JsonArray();
        for (BossFields.Field field : BossFields.of(id)) {
            JsonObject f = new JsonObject();
            f.addProperty("group", field.group());
            f.addProperty("path", field.path());
            f.addProperty("label", field.label());
            f.addProperty("help", field.help());
            f.addProperty("kind", field.kind().name().toLowerCase(Locale.ROOT));
            f.addProperty("min", field.min());
            if (field.max() < Limit.NONE) f.addProperty("max", field.max());
            if (field.times() == null) f.addProperty("usual", field.fallback());
            Object value = BossFields.value(file, field);
            if (value instanceof Boolean b) f.addProperty("value", b);
            else f.addProperty("value", (Number) value);
            fields.add(f);
        }

        JsonObject result = new JsonObject();
        result.add("fields", fields);
        result.addProperty("note", BossFields.note(id));
        result.addProperty("damageScale", BossFields.sun(id) ? Difficulty.flatDamage(id) : Difficulty.damage(id));
        AbstractMode.Health health = mode.getBossHealth();
        if (health != null) {
            JsonObject now = new JsonObject();
            now.addProperty("health", health.left());
            now.addProperty("max", health.most());
            result.add("now", now);
        }
        return result;
    }

    // ---- Changing ----

    private JsonObject setBoss(PanelAuth.Session session, JsonObject body) throws IOException {
        AbstractMode mode = mode(string(body, "mode"));
        BossFields.Field field = BossFields.find(mode.getName(), string(body, "path"));
        if (field == null) throw new WebServer.Refused(404, "There is no setting called that");
        Object value = field.kind() == BossFields.Kind.SWITCH
                ? (Object) flag(body, "value") : (Object) number(body, "value");
        refuse(BossFields.check(field, value));

        ModeFiles.put(settingsFile(mode), BossFields.changes(field, value));
        plugin.reloadModeSettings(mode);
        log(session, "set " + mode.getName() + " " + field.path() + " to " + value);
        return boss(mode);
    }

    private AbstractMode sunMode(String id) {
        AbstractMode mode = mode(id);
        if (!BossFields.sun(mode.getName())) throw new WebServer.Refused(404, "That mode has no sun to change");
        return mode;
    }

    private JsonObject changeSun(PanelAuth.Session session, JsonObject body) throws IOException {
        AbstractMode mode = sunMode(string(body, "mode"));
        refuse(sun.change(mode, body));
        plugin.reloadModeSettings(mode);
        log(session, "changed a table of " + mode.getName() + ": " + body);
        return sun.show(mode);
    }

    private AbstractMode bloodMode(String id) {
        AbstractMode mode = mode(id);
        if (!BossFields.blood(mode.getName())) throw new WebServer.Refused(404, "That mode has no lists like that");
        return mode;
    }

    private JsonObject changeBlood(PanelAuth.Session session, JsonObject body) throws IOException {
        AbstractMode mode = bloodMode(string(body, "mode"));
        refuse(blood.change(mode, body));
        plugin.reloadModeSettings(mode);
        log(session, "changed a list of " + mode.getName() + ": " + body);
        return blood.show(mode);
    }

    private JsonObject applyPreset(PanelAuth.Session session, JsonObject body) {
        AbstractMode mode = mode(string(body, "mode"));
        if (!plugin.getDifficultyService().apply(mode.getName(), string(body, "id"))) {
            throw new WebServer.Refused(404, "There is no preset called that");
        }
        log(session, "put " + mode.getName() + " on " + string(body, "id"));
        return difficulty(mode);
    }

    private JsonObject setKnob(PanelAuth.Session session, JsonObject body) {
        AbstractMode mode = mode(string(body, "mode"));
        Knob knob = Knob.byKey(string(body, "key"));
        if (knob == null) throw new WebServer.Refused(404, "There is no setting called that");
        double value = number(body, "value");
        plugin.getDifficultyService().set(mode.getName(), knob, value);
        log(session, "set " + mode.getName() + " " + knob.key() + " to " + knob.clamp(value));
        return difficulty(mode);
    }

    private JsonObject savePreset(PanelAuth.Session session, JsonObject body) {
        AbstractMode mode = mode(string(body, "mode"));
        String name = string(body, "name");
        String description = body.has("description") ? string(body, "description") : "";
        if (description.length() > 200) throw new WebServer.Refused(400, "That description is too long");
        String id = plugin.getDifficultyService().saveAs(mode.getName(), name, description);
        if (id == null) {
            throw new WebServer.Refused(400, "Pick a name with letters that is not a ready-made preset");
        }
        log(session, "saved the preset " + id);
        return difficulty(mode);
    }

    private JsonObject deletePreset(PanelAuth.Session session, JsonObject body) {
        AbstractMode mode = mode(string(body, "mode"));
        if (!plugin.getDifficultyService().delete(string(body, "id"))) {
            throw new WebServer.Refused(400, "Only your own presets can be deleted");
        }
        log(session, "deleted the preset " + string(body, "id"));
        return difficulty(mode);
    }

    private JsonObject setSetting(PanelAuth.Session session, JsonObject body) throws IOException {
        AbstractMode mode = mode(string(body, "mode"));
        String path = string(body, "path");
        JsonElement raw = body.get("value");
        if (raw == null || !raw.isJsonPrimitive()) throw new WebServer.Refused(400, "No value");
        JsonPrimitive primitive = raw.getAsJsonPrimitive();
        Object value = primitive.isBoolean() ? (Object) primitive.getAsBoolean()
                : primitive.isNumber() ? (Object) primitive.getAsDouble() : primitive.getAsString();

        String problem = ModeFiles.set(settingsFile(mode), path, value);
        if (problem != null) throw new WebServer.Refused(400, problem);
        // Both owners of the file, so neither later writes back what it read before
        plugin.reloadModeSettings(mode);
        log(session, "set " + mode.getName() + " " + path + " to " + value);
        return settings(mode);
    }

    private JsonObject setAttack(PanelAuth.Session session, JsonObject body) throws IOException {
        AbstractMode mode = mode(string(body, "mode"));
        String id = string(body, "id");
        String type = string(body, "type");
        String name = string(body, "field");
        AttackRegistry registry = mode.getAttackRegistry();
        AbstractAttack attack = registry == null ? null : registry.getAll().stream()
                .filter(a -> a.getId().equals(id) && a.getType().name().equals(type))
                .findFirst().orElse(null);
        if (attack == null) throw new WebServer.Refused(404, "There is no attack called that");
        Object value = attackValue(attack.getConfig(), name, body);

        ModeFiles.setAttack(attack.getConfig().getConfigFile(plugin), id, name, value);
        registry.reloadConfigs();
        log(session, "set " + mode.getName() + " attack " + id + " " + name + " to " + value);
        JsonObject result = new JsonObject();
        if (attack instanceof RigAttack rig && rig.simple()) result.add("facts", facts(rig));
        return result;
    }

    /** The value sent for one setting of an attack, refused when the attack cannot have it. */
    private static Object attackValue(AttackConfig config, String name, JsonObject body) {
        if (name.equals("damage-mode")) {
            String mode = string(body, "value");
            if (!mode.equals("amount") && !mode.equals("percent")) {
                throw new WebServer.Refused(400, "Damage is either an amount or a percent");
            }
            return mode;
        }
        if (name.equals("enabled")) return flag(body, "value");
        Field field = fields(config).stream().filter(f -> f.name().equals(name)).findFirst()
                .orElseThrow(() -> new WebServer.Refused(404, "This attack has no setting called that"));
        double wanted = number(body, "value");
        if (wanted < field.min() || wanted > field.max()) {
            throw new WebServer.Refused(400, "That needs to be " + Limit.range(field.min(), field.max()));
        }
        if (field.whole() && wanted != Math.rint(wanted)) {
            throw new WebServer.Refused(400, "That needs a whole number");
        }
        return tidy(wanted);
    }

    /** Whole numbers are written without a trailing ".0". */
    private static Object tidy(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1e9 ? (Object) (int) value : (Object) value;
    }

    /** Gives every simple attack of a mode the same value for one setting. */
    private JsonObject setSimpleAttacks(PanelAuth.Session session, JsonObject body) throws IOException {
        AbstractMode mode = mode(string(body, "mode"));
        String name = string(body, "field");
        Map<RigAttack, Map<String, Object>> changes = new LinkedHashMap<>();
        for (RigAttack attack : simpleAttacks(mode)) {
            changes.put(attack, Map.of(name, attackValue(attack.getConfig(), name, body)));
        }
        saveSimple(mode, changes);
        log(session, "set " + name + " of all simple attacks in " + mode.getName() + " to " + body.get("value"));
        return attacks(mode);
    }

    /** Puts every simple attack of a mode back to the numbers it came with. */
    private JsonObject resetSimpleAttacks(PanelAuth.Session session, JsonObject body) throws IOException {
        AbstractMode mode = mode(string(body, "mode"));
        Map<RigAttack, Map<String, Object>> changes = new LinkedHashMap<>();
        for (RigAttack attack : simpleAttacks(mode)) {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("damage-mode", "amount");
            attack.spec().options().forEach(option -> values.put("options." + option.name(), tidy(option.value())));
            changes.put(attack, values);
        }
        saveSimple(mode, changes);
        log(session, "put the simple attacks in " + mode.getName() + " back to how they came");
        return attacks(mode);
    }

    private static List<RigAttack> simpleAttacks(AbstractMode mode) {
        List<RigAttack> simple = SimpleAttacks.of(mode.getAttackRegistry());
        if (simple.isEmpty()) throw new WebServer.Refused(404, "This mode has no simple attacks");
        return simple;
    }

    private void saveSimple(AbstractMode mode, Map<RigAttack, Map<String, Object>> changes) throws IOException {
        Map<File, Map<String, Map<String, Object>>> files = new LinkedHashMap<>();
        changes.forEach((attack, values) -> files
                .computeIfAbsent(attack.getConfig().getConfigFile(plugin), file -> new LinkedHashMap<>())
                .put(attack.getId(), values));
        for (var file : files.entrySet()) ModeFiles.setAttacks(file.getKey(), file.getValue());
        mode.getAttackRegistry().reloadConfigs();
    }

    /** What a simple attack does in the game right now, the same lines debug mode shows after its kind. */
    private static JsonArray facts(RigAttack attack) {
        JsonArray lines = new JsonArray();
        attack.facts().stream().skip(1).forEach(lines::add);
        return lines;
    }

    private JsonObject setDebug(PanelAuth.Session session, JsonObject body) {
        plugin.setDebug(flag(body, "on"));
        log(session, "turned debug mode " + (plugin.isDebug() ? "on" : "off"));
        return state(session);
    }

    private JsonObject tryAttack(PanelAuth.Session session, JsonObject body) {
        AbstractMode mode = mode(string(body, "mode"));
        if (mode instanceof DaybreakMode daybreak) return tryOut(session, body, daybreak::throwAt);
        if (mode instanceof BloodNightMode night) return tryOut(session, body, night::throwAt);
        DodgeDirector director = director(mode.getName());
        RigAttack attack = rig(director, string(body, "id"));
        Player player = Bukkit.getPlayerExact(string(body, "player"));
        if (player == null) throw new WebServer.Refused(404, "That player is not online");
        if (!attack.ready()) {
            throw new WebServer.Refused(409, "This boss needs ModelEngine with its model loaded on the server");
        }
        director.force(attack, player);
        player.sendMessage(Component.text(attack.spec().name() + ": " + attack.spec().howTo(), NamedTextColor.GREEN));
        log(session, "threw " + attack.getId() + " at " + player.getName());
        return new JsonObject();
    }

    /** Makes the sun or the giant do something to a player. @param by does it, and says why not if it cannot */
    private JsonObject tryOut(PanelAuth.Session session, JsonObject body, BiFunction<Player, String, String> by) {
        Player player = Bukkit.getPlayerExact(string(body, "player"));
        if (player == null) throw new WebServer.Refused(404, "That player is not online");
        String id = string(body, "id"), problem = by.apply(player, id);
        if (problem != null) throw new WebServer.Refused(409, problem);
        log(session, "threw " + id + " at " + player.getName());
        return new JsonObject();
    }

    // ---- Mobs ----

    /** A change to one mode's mob list; the answer is the list as it now is. */
    private interface MobChange {
        String apply(AbstractMode mode, JsonObject body) throws IOException;
    }

    private JsonObject changeMobs(PanelAuth.Session session, JsonObject body, MobChange change, String what)
            throws IOException {
        AbstractMode mode = mode(string(body, "mode"));
        refuse(change.apply(mode, body));
        log(session, what + " in " + mode.getName() + ": " + body);
        return mobs.mobs(mode);
    }

    private JsonObject saveMob(PanelAuth.Session session, JsonObject body) {
        String id = mobs.save(body);
        log(session, "saved the mob " + id);
        JsonObject result = new JsonObject();
        result.addProperty("id", id);
        return result;
    }

    private JsonObject deleteMob(PanelAuth.Session session, JsonObject body) throws IOException {
        int modes = mobs.delete(body);
        log(session, "deleted the mob " + string(body, "id"));
        JsonObject result = new JsonObject();
        result.addProperty("modes", modes);
        return result;
    }

    private JsonObject tryMob(PanelAuth.Session session, JsonObject body) throws IOException {
        AbstractMode mode = mode(string(body, "mode"));
        mobs.tryOut(mode, body);
        log(session, "spawned " + string(body, "id") + " at " + string(body, "player"));
        return new JsonObject();
    }

    // ---- Resource packs ----

    private JsonObject addPack(PanelAuth.Session session, JsonObject body) throws IOException {
        String name = string(body, "name");
        String file = body.has("file") ? string(body, "file") : "";
        String url = body.has("url") ? string(body, "url") : "";
        String sha1 = body.has("sha1") ? string(body, "sha1") : "";
        refuse(plugin.getPackService().add(name, url, sha1, file));
        log(session, "added the resource pack " + name);
        return plugin.getPackService().describe();
    }

    private JsonObject changePack(PanelAuth.Session session, JsonObject body) throws IOException {
        String name = string(body, "name");
        String action = string(body, "action");
        refuse(plugin.getPackService().change(name, action));
        log(session, "changed the resource pack " + name + " (" + action + ")");
        return plugin.getPackService().describe();
    }

    private JsonObject packOptions(PanelAuth.Session session, JsonObject body) throws IOException {
        refuse(plugin.getPackService().options(flag(body, "enabled"), flag(body, "required"),
                flag(body, "resendOnChange"), string(body, "prompt")));
        log(session, "changed how resource packs are sent");
        return plugin.getPackService().describe();
    }

    private JsonObject sendPacks(PanelAuth.Session session) {
        JsonObject result = new JsonObject();
        result.addProperty("players", plugin.getPackService().sendToAll());
        log(session, "sent the resource packs again");
        return result;
    }

    // ---- Preview ----

    private void preview(WebServer.Request request) throws Exception {
        String id = request.query("id");
        boolean dodge = !"0".equals(request.query("dodge"));
        long seed;
        try {
            seed = Long.parseLong(Objects.requireNonNullElse(request.query("seed"), "1"));
        } catch (NumberFormatException e) {
            throw new WebServer.Refused(400, "The seed is a number");
        }

        // The knobs as the game would use them, read on the main thread; the playing is done off it
        record Setup(DodgeSpec spec, Map<String, Double> options) {}
        String mode = request.query("mode");
        if (mode != null && plugin.getModeManager().getMode(mode) instanceof DaybreakMode daybreak) {
            // What the sun does cannot be worked out here, so there are films of it
            byte[] film = daybreak.films().read(id);
            if (film == null) throw new WebServer.Refused(404, "There is no film of that attack");
            request.packed("application/json; charset=utf-8", film);
            return;
        }
        Setup setup = onMain(() -> {
            DodgeDirector director = director(mode);
            RigAttack attack = rig(director, id);
            Map<String, Double> options = new LinkedHashMap<>();
            attack.getConfig().getOptions().forEach((name, option) -> options.put(name,
                    Math.max(option.min(), Math.min(option.max(), director.tune(name, option.value())))));
            return new Setup(attack.spec(), options);
        });
        request.json(PreviewBuilder.build(setup.spec(), setup.options(), seed, dodge));
    }

    // ---- Helpers ----

    /**
     * A number of one attack that may be changed. {@code only} hides it unless the attack is in that
     * damage mode; {@code percentLabel} renames it when the attack is in percent mode. {@code words}
     * are what 0, 1, 2... stand for when it is a choice. {@code first} puts it above the others.
     * {@code help} says what changing it does, and is empty where the label says it all.
     */
    private record Field(String name, String label, double value, double min, double max, boolean whole,
                         String only, String percentLabel, List<String> words, boolean first, String help) {
        /** One of the settings any attack can have. */
        Field(String name, String label, double value, double min, double max, boolean whole) {
            this(name, label, value, min, max, whole, null, null, List.of(), false, AttackNotes.of(name));
        }

        static Field damage(String name, String label, double value, String percentLabel, String help) {
            return new Field(name, label, value, 0, Limit.NONE, false, null, percentLabel, List.of(), false, help);
        }

        JsonObject json() {
            JsonObject o = new JsonObject();
            o.addProperty("name", name);
            o.addProperty("label", label);
            o.addProperty("value", value);
            o.addProperty("min", min);
            if (max < Limit.NONE) o.addProperty("max", max);
            o.addProperty("whole", whole);
            if (only != null) o.addProperty("only", only);
            if (percentLabel != null) o.addProperty("percentLabel", percentLabel);
            if (!words.isEmpty()) {
                JsonArray list = new JsonArray();
                words.forEach(list::add);
                o.add("words", list);
            }
            if (first) o.addProperty("first", true);
            if (!help.isEmpty()) o.addProperty("help", help);
            return o;
        }
    }

    private static List<Field> fields(AttackConfig c) {
        List<Field> fields = new ArrayList<>();
        fields.add(new Field("chance", "How often it is picked", c.getChance(), 0, 100, false));
        fields.add(new Field("cooldown-ticks", "Cooldown (ticks)", c.getCooldownTicks(), 0, 72000, true));
        if (!c.isOptionsOnly()) {
            fields.add(new Field("duration-ticks", "How long it lasts (ticks)", c.getDurationTicks(), 1, 72000, true));
            fields.add(Field.damage("damage", "Damage (half hearts)", c.getDamage(), "Damage (% of health)",
                    AttackNotes.of("damage")));
            fields.add(new Field("damage-radius", "Damage radius (blocks)", c.getDamageRadius(), 0, 200, false));
            fields.add(new Field("ticks-between-damage", "Ticks between damage",
                    c.getTicksBetweenDamage(), 1, 1200, true));
            fields.add(Field.damage("impact-damage", "Impact damage", c.getImpactDamage(), "Impact damage (% of health)",
                    AttackNotes.of("impact-damage")));
            fields.add(new Field("impact-radius", "Impact radius", c.getImpactRadius(), 0, 200, false));
            c.getHitDamageValues().forEach((name, value) -> fields.add(Field.damage("hit-damage." + name,
                    pretty(name) + " damage", value, pretty(name) + " damage (% of health)", AttackNotes.HIT)));
        }
        c.getOptions().forEach((name, option) -> fields.add(new Field("options." + name, option.label(),
                option.value(), option.min(), option.max(), !option.words().isEmpty(),
                name.equals("damage") ? "amount" : name.equals("damage-percent") ? "percent" : null, null,
                option.words(), c.getOptions().containsKey(Aura.RADIUS) && Aura.MAIN.contains(name), option.help())));
        return fields;
    }

    static File settingsFile(AbstractMode mode) {
        return new File(mode.getModeConfig().getModeFolder(), mode.getName() + ".yml");
    }

    private AbstractMode mode(String id) {
        AbstractMode mode = id == null ? null : plugin.getModeManager().getMode(id);
        if (mode == null) throw new WebServer.Refused(404, "There is no mode called that");
        return mode;
    }

    /** A mode's director; chain's when the page does not say which mode. */
    private DodgeDirector director(String id) {
        if (mode(id == null ? "chain" : id) instanceof DodgeMode dodge) return dodge.getDirector();
        throw new WebServer.Refused(404, "That mode has no new attacks");
    }

    private static RigAttack rig(DodgeDirector director, String id) {
        RigAttack attack = id == null ? null : director.rig(id);
        if (attack == null) throw new WebServer.Refused(404, "There is no new attack called that");
        return attack;
    }
    private void log(PanelAuth.Session session, String what) {
        plugin.getLogger().info("[Panel] " + session.who() + " " + what);
    }

    /** Runs something on the server's main thread and waits for it. */
    private <T> T onMain(Callable<T> task) throws Exception {
        if (!plugin.isEnabled()) throw new WebServer.Refused(503, "The plugin is stopping");
        var future = Bukkit.getScheduler().callSyncMethod(plugin, task);
        try {
            return future.get(20, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            future.cancel(false);
            throw new WebServer.Refused(503, "The server is too busy to answer. Try again.");
        } catch (ExecutionException e) {
            if (e.getCause() instanceof Exception cause) throw cause;
            throw e;
        }
    }

    static String string(JsonObject body, String key) {
        JsonElement value = body.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || value.getAsString().length() > 400) {
            throw new WebServer.Refused(400, "Missing " + key);
        }
        return value.getAsString();
    }

    private static boolean flag(JsonObject body, String key) {
        JsonElement value = body.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw new WebServer.Refused(400, "Missing " + key);
        }
        return value.getAsBoolean();
    }

    private static void refuse(String problem) {
        if (problem != null) throw new WebServer.Refused(400, problem);
    }

    static double number(JsonObject body, String key) {
        JsonElement value = body.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()
                || !Double.isFinite(value.getAsDouble())) {
            throw new WebServer.Refused(400, "That needs a number");
        }
        return value.getAsDouble();
    }

    static String pretty(String id) {
        StringBuilder out = new StringBuilder();
        for (String word : id.split("[_\\-]")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    /** The update log ships inside the jar, so it always matches the build that is running. */
    private JsonObject updates() {
        try (InputStream in = getClass().getResourceAsStream("/web/updates.json")) {
            if (in != null) {
                return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("[Panel] Could not read the update log: " + e.getMessage());
        }
        JsonObject empty = new JsonObject();
        empty.add("updates", new JsonArray());
        return empty;
    }

    private JsonObject readModeInfo() {
        try (InputStream in = getClass().getResourceAsStream("/web/modes.json")) {
            if (in != null) {
                return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("[Panel] Could not read the mode descriptions: " + e.getMessage());
        }
        return new JsonObject();
    }
}
