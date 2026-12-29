package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * How many seconds each block lasts in full sun: the rows of sun-blocks in daybreak.yml. A row is a
 * block, like BRICKS, or a name with stars that stand for anything, like *_PLANKS. The row that says
 * the most about a block counts for it. All blocks of one row are the same kind to the sun, so oak and
 * birch planks behind each other do not help more than oak alone.
 */
final class SunBlocks {
    static final String SECTION = "sun-blocks";
    static final double LONGEST = 3600;
    static final String TINTED = "TINTED_GLASS";
    /** The core of the strongest house. Whoever breaks it gets nothing, so nobody else can build with it. */
    static final String REINFORCED = "REINFORCED_DEEPSLATE";

    record Row(String name, double seconds) {
        /** How much it says about a block: the letters it names, and a full name above everything. */
        private int weight() {
            int letters = name.length() - (int) name.chars().filter(c -> c == '*').count();
            return name.indexOf('*') < 0 ? letters + 1000 : letters;
        }

        private boolean fits(String block) {
            return SunBlocks.fits(name, block);
        }
    }

    /** The rows a new file starts with. */
    static final Map<String, Double> USUAL = new LinkedHashMap<>();

    static {
        USUAL.put("*GLASS*", 2.0);
        USUAL.put("*ICE", 2.0);
        USUAL.put("SNOW_BLOCK", 2.0);
        USUAL.put("HAY_BLOCK", 2.0);
        USUAL.put("*CARPET", 2.0);
        USUAL.put("*_BED", 3.0);
        USUAL.put("*LEAVES", 3.0);
        USUAL.put("*WOOL", 3.0);
        USUAL.put("*DIRT", 5.0);
        USUAL.put("GRASS_BLOCK", 5.0);
        USUAL.put("*SAND", 5.0);
        USUAL.put("GRAVEL", 5.0);
        USUAL.put("*CONCRETE_POWDER", 5.0);
        USUAL.put("*_PLANKS", 6.0);
        USUAL.put("*_LOG", 6.0);
        USUAL.put("*_WOOD", 6.0);
        USUAL.put("*DOOR", 6.0);
        USUAL.put("*_SHELF", 6.0);
        USUAL.put("*_STEM", 8.0);
        USUAL.put("*_HYPHAE", 8.0);
        USUAL.put("*_SLAB", 8.0);
        USUAL.put("*CORAL_BLOCK", 8.0);
        USUAL.put("*_STAIRS", 10.0);
        USUAL.put("*_WALL", 10.0);
        USUAL.put("*SHULKER_BOX", 10.0);
        USUAL.put("*TUFF*", 15.0);
        USUAL.put("NETHERRACK", 10.0);
        USUAL.put("*SANDSTONE*", 12.0);
        USUAL.put("STONE", 15.0);
        USUAL.put("*GRANITE", 15.0);
        USUAL.put("*DIORITE", 15.0);
        USUAL.put("*ANDESITE", 15.0);
        USUAL.put("*COBBLESTONE*", 15.0);
        USUAL.put("*TERRACOTTA", 15.0);
        USUAL.put("*CONCRETE", 18.0);
        USUAL.put("*COPPER*", 18.0);
        USUAL.put("SMOOTH_STONE*", 20.0);
        USUAL.put("*STONE_BRICK*", 22.0);
        USUAL.put("GOLD_BLOCK", 22.0);
        USUAL.put("*DEEPSLATE*", 25.0);
        USUAL.put("*BLACKSTONE*", 25.0);
        USUAL.put("END_STONE", 28.0);
        USUAL.put("BRICKS", 35.0);
        USUAL.put("*NETHER_BRICKS", 35.0);
        USUAL.put("IRON_DOOR", 20.0);
        USUAL.put("IRON_TRAPDOOR", 20.0);
        USUAL.put("IRON_BLOCK", 40.0);
        USUAL.put("EMERALD_BLOCK", 45.0);
        // No light gets through it, so it is a window that keeps the sun out
        USUAL.put(TINTED, 50.0);
        USUAL.put("DIAMOND_BLOCK", 60.0);
        USUAL.put("*OBSIDIAN", 75.0);
        USUAL.put("NETHERITE_BLOCK", 100.0);
        USUAL.put(REINFORCED, 200.0);
    }

    private final List<Row> rows;
    private final double others;

    /** @param others seconds for a block that is in no row */
    SunBlocks(Map<String, Double> table, double others) {
        List<Row> rows = new ArrayList<>();
        table.forEach((name, seconds) -> {
            if (problem(name, seconds) == null) rows.add(new Row(name.toUpperCase(Locale.ROOT), seconds));
        });
        rows.sort(Comparator.comparingInt(Row::weight).reversed().thenComparing(Row::name));
        this.rows = List.copyOf(rows);
        this.others = others;
    }

    /** The table in the file. When there is no table at all it is made, with the usual rows. */
    static Map<String, Double> read(ConfigurationSection file) {
        ConfigurationSection section = file.getConfigurationSection(SECTION);
        if (section == null) {
            write(file, USUAL);
            return USUAL;
        }
        Map<String, Double> table = new LinkedHashMap<>();
        for (String name : section.getKeys(false)) table.put(name, section.getDouble(name, Double.NaN));
        return table;
    }

    static void write(ConfigurationSection file, Map<String, Double> table) {
        file.set(SECTION, null);
        ConfigurationSection section = file.createSection(SECTION);
        table.forEach(section::set);
        file.setComments(SECTION, List.of(
                "How many seconds a block lasts in full sun, before it is ash. Noon and the last minute are faster.",
                "A name can have * for anything: *_PLANKS is every kind of planks. A full name counts before one with *.",
                "More blocks of the same row behind each other help less and less (sun.same-block-share).",
                "What is in no row lasts sun.other-blocks-seconds."));
    }

    /** Does this name, which can have stars in it, stand for the block? */
    static boolean fits(String name, String block) {
        // Only the last star is ever tried again, so a name full of stars takes no longer than any other
        int n = 0, b = 0, star = -1, from = 0;
        while (b < block.length()) {
            if (n < name.length() && name.charAt(n) == '*') {
                star = n++;
                from = b;
            } else if (n < name.length() && name.charAt(n) == block.charAt(b)) {
                n++;
                b++;
            } else if (star >= 0) {
                n = star + 1;
                b = ++from;
            } else {
                return false;
            }
        }
        while (n < name.length() && name.charAt(n) == '*') n++;
        return n == name.length();
    }

    /** Why a row cannot be used, or null. */
    static String problem(String name, double seconds) {
        if (name == null || !name.toUpperCase(Locale.ROOT).matches("[A-Z0-9_*]{1,60}") || name.matches("\\*+")) {
            return "That is not the name of a block";
        }
        if (!(seconds >= 0.5 && seconds <= LONGEST)) return "The seconds have to be 0.5 to " + (int) LONGEST;
        return null;
    }

    /** The row for a block, like OAK_PLANKS. One that is in no row is a kind of its own. */
    Row of(String block) {
        for (Row row : rows) {
            if (row.fits(block)) return row;
        }
        return new Row(block, others);
    }
}
