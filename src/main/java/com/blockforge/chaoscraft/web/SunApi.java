package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.modes.daybreak.SunTables;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** The tables on Daybreak's Sun tab: how long blocks last, and what is in crates and the kit. */
final class SunApi {
    private static final List<String> SUPPLIES = List.of("crate", "kit");

    private SunTables tables;

    /** Made when it is first needed, as it goes through every block of the game. */
    private SunTables tables() {
        if (tables == null) tables = SunTables.ofGame();
        return tables;
    }

    JsonObject show(AbstractMode mode) throws IOException {
        YamlConfiguration file = ModeFiles.load(file(mode));
        JsonObject result = new JsonObject();
        JsonArray blocks = new JsonArray();
        for (SunTables.BlockRow row : tables().blocks(file)) {
            JsonObject r = new JsonObject();
            r.addProperty("name", row.name());
            r.addProperty("seconds", Double.isFinite(row.seconds()) ? row.seconds() : 0);
            r.addProperty("blocks", row.blocks());
            blocks.add(r);
        }
        result.add(SunTables.BLOCKS, blocks);
        for (String table : SUPPLIES) {
            JsonArray rows = new JsonArray();
            for (SunTables.SupplyRow row : tables().supplies(file, table)) {
                JsonObject r = new JsonObject();
                r.addProperty("name", row.item());
                r.addProperty("least", row.least());
                r.addProperty("most", row.most());
                r.addProperty("chance", row.chance());
                r.addProperty("known", row.known());
                rows.add(r);
            }
            result.add(table, rows);
        }
        return result;
    }

    /** Every name that can go in a table, for the page to suggest. */
    JsonObject names() {
        JsonObject result = new JsonObject();
        JsonArray blocks = new JsonArray(), items = new JsonArray();
        tables().blockNames().forEach(blocks::add);
        tables().itemNames().forEach(items::add);
        result.add("blocks", blocks);
        result.add("items", items);
        return result;
    }

    /** @return null when it is saved, otherwise why not */
    String change(AbstractMode mode, JsonObject body) throws IOException {
        String table = PanelApi.string(body, "table"), action = PanelApi.string(body, "action");
        YamlConfiguration file = ModeFiles.load(file(mode));
        String problem = switch (action) {
            case "reset" -> tables().reset(file, table);
            case "remove" -> tables().remove(file, table, PanelApi.string(body, "name"));
            case "set" -> {
                String name = PanelApi.string(body, "name");
                if (table.equals(SunTables.BLOCKS)) yield tables().block(file, name, PanelApi.number(body, "seconds"));
                double least = PanelApi.number(body, "least"), most = PanelApi.number(body, "most");
                if (least != Math.rint(least) || most != Math.rint(most)) yield "The amount has to be a whole number";
                yield tables().supply(file, table, name, (int) least, (int) most, PanelApi.number(body, "chance"));
            }
            default -> "There is nothing called " + action;
        };
        if (problem == null) file.save(file(mode));
        return problem;
    }

    private static File file(AbstractMode mode) {
        return new File(mode.getModeConfig().getModeFolder(), mode.getName() + ".yml");
    }
}
