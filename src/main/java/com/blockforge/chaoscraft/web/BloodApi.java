package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.modes.bloodnight.BloodLists;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;

/** The lists on the Blood Night tab: the words on the screen, the commands that still work, and how hard blocks are for the giant. */
final class BloodApi {

    JsonObject show(AbstractMode mode) throws IOException {
        JsonObject result = lists(ModeFiles.load(PanelApi.settingsFile(mode)));
        JsonArray worlds = new JsonArray();
        Bukkit.getWorlds().forEach(world -> worlds.add(world.getName()));
        result.add("worlds", worlds);
        return result;
    }

    static JsonObject lists(YamlConfiguration file) {
        JsonObject result = new JsonObject();
        BloodLists.texts(file).forEach((name, texts) -> {
            JsonArray list = new JsonArray();
            texts.forEach(list::add);
            result.add(name, list);
        });
        JsonArray blocks = new JsonArray();
        for (BloodLists.Row row : BloodLists.blocks(file)) {
            JsonObject r = new JsonObject();
            r.addProperty("name", row.name());
            r.addProperty("hardness", row.hardness());
            r.addProperty("usual", row.usual());
            r.addProperty("known", row.known());
            blocks.add(r);
        }
        result.add(BloodLists.HARDNESS, blocks);
        return result;
    }

    /** @return null when it is saved, otherwise why not */
    String change(AbstractMode mode, JsonObject body) throws IOException {
        YamlConfiguration file = ModeFiles.load(PanelApi.settingsFile(mode));
        String problem = change(file, body);
        if (problem == null) file.save(PanelApi.settingsFile(mode));
        return problem;
    }

    static String change(YamlConfiguration file, JsonObject body) {
        String list = PanelApi.string(body, "table"), action = PanelApi.string(body, "action");
        if (action.equals("reset")) return BloodLists.reset(file, list);
        String name = PanelApi.string(body, "name");
        return switch (action) {
            case "add" -> BloodLists.add(file, list, name);
            case "change" -> BloodLists.change(file, list, name, PanelApi.string(body, "to"));
            case "remove" -> BloodLists.remove(file, list, name);
            case "set" -> list.equals(BloodLists.HARDNESS) ? BloodLists.block(file, name, PanelApi.number(body, "hardness")) : "That list has no numbers";
            default -> "There is nothing called " + action;
        };
    }
}
