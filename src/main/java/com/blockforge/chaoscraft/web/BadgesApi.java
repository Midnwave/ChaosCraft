package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.services.badges.*;
import com.google.gson.*;
import org.bukkit.Bukkit;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

/** The panel's Badges page. Every method runs on the server's main thread. */
final class BadgesApi {

    private static final Gson GSON = new Gson();

    private final ChaosCraftPlugin plugin;

    BadgesApi(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    /** Every badge, and everything the page needs to make another. */
    JsonObject all() {
        BadgeService service = service();
        Instant now = Instant.now();
        JsonObject result = new JsonObject();
        JsonArray list = new JsonArray();
        for (Badge badge : service.store().all()) {
            JsonObject o = GSON.toJsonTree(badge.toMap()).getAsJsonObject();
            o.addProperty("id", badge.id());
            o.addProperty("group", badge.group().label());
            o.addProperty("task", service.task(badge));
            o.addProperty("timing", badge.timing(now));
            o.addProperty("over", badge.over(now));
            o.addProperty("open", badge.open(now));
            o.addProperty("count", service.count(badge));
            o.addProperty("share", service.share(badge));
            list.add(o);
        }
        result.add("badges", list);

        JsonArray ways = new JsonArray();
        for (How how : How.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", how.id());
            o.addProperty("label", how.label());
            o.addProperty("mode", how.perMode());
            o.addProperty("amount", how.amountLabel());
            o.addProperty("usual", how.usual());
            o.addProperty("most", how.most());
            ways.add(o);
        }
        result.add("ways", ways);

        JsonArray rarities = new JsonArray();
        for (Rarity rarity : Rarity.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", rarity.id());
            o.addProperty("label", rarity.label());
            o.addProperty("color", rarity.color().asHexString());
            rarities.add(o);
        }
        result.add("rarities", rarities);

        JsonArray icons = new JsonArray();
        for (BadgeIcons.Icon icon : service.icons().all()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", icon.id());
            o.addProperty("name", icon.name());
            icons.add(o);
        }
        result.add("icons", icons);

        BadgeStore.Options options = service.store().options();
        JsonObject o = new JsonObject();
        o.addProperty("sound", options.sound());
        o.addProperty("announce-from", options.announceFrom() == null ? "never" : options.announceFrom().id());
        o.addProperty("show-by-name", options.showByName());
        o.addProperty("count-stopped-rounds", options.countStopped());
        result.add("options", o);

        JsonArray players = new JsonArray();
        Bukkit.getOnlinePlayers().forEach(p -> players.add(p.getName()));
        result.add("players", players);
        result.addProperty("pictures", plugin.getPackService().sends("badges"));
        return result;
    }

    JsonObject holders(String id) {
        Badge badge = badge(id);
        JsonArray list = new JsonArray();
        service().holders(badge).forEach(holder -> {
            JsonObject o = new JsonObject();
            o.addProperty("id", holder.id().toString());
            String name = holder.name() != null ? holder.name() : Bukkit.getOfflinePlayer(holder.id()).getName();
            o.addProperty("name", name == null ? holder.id().toString() : name);
            o.addProperty("since", holder.since());
            o.addProperty("by", holder.by() == null ? "" : holder.by());
            list.add(o);
        });
        JsonObject result = new JsonObject();
        result.add("holders", list);
        return result;
    }

    /** Makes a badge, or changes one. */
    JsonObject save(String who, JsonObject body) {
        if (!body.has("badge") || !body.get("badge").isJsonObject()) throw new WebServer.Refused(400, "No badge");
        Map<?, ?> values = GSON.fromJson(body.get("badge"), Map.class);
        BadgeStore store = service().store();
        String id = body.has("id") ? PanelApi.string(body, "id") : "";
        boolean made = store.get(id) == null;
        if (made) {
            // A new one: take an id from the name that nothing else uses
            String base = Badge.idFor(String.valueOf(values.get("name")));
            if (base.isEmpty()) throw new WebServer.Refused(400, "Give it a name with letters in it");
            id = base;
            for (int n = 2; store.get(id) != null; n++) id = base + "_" + n;
        }
        Badge badge;
        try {
            badge = Badge.parse(id, values, ZoneId.systemDefault(), service().icons().ids());
        } catch (IllegalArgumentException e) {
            throw new WebServer.Refused(400, e.getMessage());
        }
        if (!badge.mode().isEmpty() && plugin.getModeManager().getMode(badge.mode()) == null) {
            throw new WebServer.Refused(400, "There is no mode called " + badge.mode());
        }
        refuse(store.save(badge));
        log(who, (made ? "made" : "changed") + " the badge " + id);
        JsonObject result = all();
        result.addProperty("saved", id);
        return result;
    }

    JsonObject delete(String who, JsonObject body) {
        String id = PanelApi.string(body, "id");
        refuse(service().delete(id));
        log(who, "deleted the badge " + id);
        return all();
    }

    JsonObject give(String who, JsonObject body) {
        Badge badge = badge(PanelApi.string(body, "id"));
        String name = PanelApi.string(body, "player").strip();
        if (!service().give(player(name), badge, who)) {
            throw new WebServer.Refused(400, name + " already has it");
        }
        log(who, "gave " + name + " the badge " + badge.id());
        return holders(badge.id());
    }

    /** By id, because a name may have changed hands since. */
    JsonObject take(String who, JsonObject body) {
        Badge badge = badge(PanelApi.string(body, "id"));
        UUID player;
        try {
            player = UUID.fromString(PanelApi.string(body, "player"));
        } catch (IllegalArgumentException e) {
            throw new WebServer.Refused(400, "No player");
        }
        if (!service().take(player, badge)) throw new WebServer.Refused(400, "They do not have it");
        log(who, "took the badge " + badge.id() + " from " + player);
        return holders(badge.id());
    }

    JsonObject options(String who, JsonObject body) {
        BadgeStore.Options options;
        try {
            options = BadgeStore.Options.parse(GSON.fromJson(body.get("options"), Map.class));
        } catch (IllegalArgumentException | JsonSyntaxException | NullPointerException e) {
            throw new WebServer.Refused(400, e instanceof IllegalArgumentException ? e.getMessage() : "No options");
        }
        refuse(service().store().options(options));
        log(who, "changed the badge options");
        return all();
    }

    // ---- Helpers ----

    private BadgeService service() {
        BadgeService service = plugin.getBadgeService();
        if (service == null) throw new WebServer.Refused(503, "Badges are off; the server log says why");
        return service;
    }

    private Badge badge(String id) {
        Badge badge = service().store().get(id);
        if (badge == null) throw new WebServer.Refused(404, "There is no badge called that");
        return badge;
    }

    private UUID player(String name) {
        UUID player = service().find(name);
        if (player == null) throw new WebServer.Refused(404, "Nobody called " + name + " has been on the server");
        return player;
    }

    private static void refuse(String problem) {
        if (problem != null) throw new WebServer.Refused(400, problem);
    }

    private void log(String who, String what) {
        plugin.getLogger().info("[Panel] " + who + " " + what);
    }
}
