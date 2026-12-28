package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.SupplyTable.Of;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The tables in daybreak.yml, for the panel to show and change: how long each block lasts, what is in a
 * crate and what is in the kit. Whatever changes something returns null when it worked, or why not.
 */
public final class SunTables {
    public static final String BLOCKS = "blocks";
    private static final int MOST_ROWS = 300;

    /** @param blocks how many blocks of the game this row counts for */
    public record BlockRow(String name, double seconds, int blocks) {}

    /** @param known does the game have such an item */
    public record SupplyRow(String item, int least, int most, double chance, boolean known) {}

    private final List<String> blocks;
    private final List<String> items;

    SunTables(List<String> blocks, List<String> items) {
        this.blocks = blocks;
        this.items = items;
    }

    /** With every block and item there is in the game. */
    public static SunTables ofGame() {
        List<Material> all = Arrays.stream(Material.values()).filter(m -> !m.isLegacy() && !m.isAir()).toList();
        List<String> items = new ArrayList<>(all.stream().filter(Material::isItem).map(Material::name).toList());
        items.add(SupplyTable.WATER);
        return new SunTables(all.stream().filter(m -> m.isBlock() && m.isSolid()).map(Material::name).sorted().toList(),
                items.stream().sorted().toList());
    }

    public List<String> blockNames() {
        return blocks;
    }

    public List<String> itemNames() {
        return items;
    }

    /** Is this value of the file a part of one of the tables? */
    public static boolean has(String path) {
        return path.startsWith(SunBlocks.SECTION + ".")
                || Arrays.stream(Of.values()).anyMatch(of -> path.startsWith(of.section + "."));
    }

    public List<BlockRow> blocks(ConfigurationSection file) {
        Map<String, Double> table = SunBlocks.read(file);
        SunBlocks rows = new SunBlocks(table, 1);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String block : blocks) counts.merge(rows.of(block).name(), 1, Integer::sum);
        return table.entrySet().stream().map(row -> new BlockRow(row.getKey(), row.getValue(),
                counts.getOrDefault(row.getKey().toUpperCase(Locale.ROOT), 0))).toList();
    }

    /** @return null when there is no such table */
    public List<SupplyRow> supplies(ConfigurationSection file, String table) {
        Of of = table(table);
        return of == null ? null : SupplyTable.read(file, of).stream()
                .map(row -> new SupplyRow(row.item(), row.least(), row.most(), row.chance(), items.contains(row.item()))).toList();
    }

    /** Adds a row to the block table or changes it. */
    public String block(ConfigurationSection file, String name, double seconds) {
        String block = plain(name);
        String problem = SunBlocks.problem(block, seconds);
        if (problem != null) return problem;
        if (blocks.stream().noneMatch(one -> SunBlocks.fits(block, one))) {
            return block.contains("*") ? "No solid block has a name like " + block : "There is no solid block called " + block;
        }
        Map<String, Double> table = new LinkedHashMap<>(SunBlocks.read(file));
        // What somebody wrote in small letters is the same row
        String known = table.keySet().stream().filter(block::equalsIgnoreCase).findFirst().orElse(block);
        if (!table.containsKey(known) && table.size() >= MOST_ROWS) return "That is as many rows as the table takes";
        table.put(known, seconds);
        SunBlocks.write(file, table);
        return null;
    }

    /** Adds an item to the crates or the kit, or changes it. */
    public String supply(ConfigurationSection file, String table, String item, int least, int most, double chance) {
        Of of = table(table);
        if (of == null) return "There is no table called " + table;
        SupplyTable.Row row = new SupplyTable.Row(plain(item), least, most, chance);
        String problem = SupplyTable.problem(row);
        if (problem != null) return problem;
        if (!items.contains(row.item())) return "There is no item called " + row.item();
        List<SupplyTable.Row> rows = new ArrayList<>(SupplyTable.read(file, of));
        int at = 0;
        while (at < rows.size() && !rows.get(at).item().equals(row.item())) at++;
        if (at < rows.size()) rows.set(at, row);
        else if (at >= MOST_ROWS) return "That is as many rows as the table takes";
        else rows.add(row);
        SupplyTable.write(file, of, rows);
        return null;
    }

    public String remove(ConfigurationSection file, String table, String name) {
        boolean gone;
        if (table.equals(BLOCKS)) {
            Map<String, Double> rows = new LinkedHashMap<>(SunBlocks.read(file));
            gone = rows.keySet().removeIf(name::equalsIgnoreCase);
            if (gone) SunBlocks.write(file, rows);
        } else {
            Of of = table(table);
            if (of == null) return "There is no table called " + table;
            List<SupplyTable.Row> rows = new ArrayList<>(SupplyTable.read(file, of));
            gone = rows.removeIf(row -> row.item().equalsIgnoreCase(name));
            if (gone) SupplyTable.write(file, of, rows);
        }
        return gone ? null : "The table has changed. Reload the page.";
    }

    /** Puts a table back to the rows it came with. */
    public String reset(ConfigurationSection file, String table) {
        Of of = table(table);
        if (table.equals(BLOCKS)) SunBlocks.write(file, SunBlocks.USUAL);
        else if (of != null) SupplyTable.write(file, of, of.usual);
        else return "There is no table called " + table;
        return null;
    }

    private static Of table(String name) {
        return Arrays.stream(Of.values()).filter(of -> of.name().toLowerCase(Locale.ROOT).equals(name)).findFirst().orElse(null);
    }

    /** "minecraft:oak_planks" and "oak planks" are OAK_PLANKS as well. */
    private static String plain(String name) {
        String plain = name.strip().toUpperCase(Locale.ROOT).replace(' ', '_');
        return plain.startsWith("MINECRAFT:") ? plain.substring("MINECRAFT:".length()) : plain;
    }
}
