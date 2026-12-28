package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** What is in a crate or in the kit: rows of an item, how many of it, and how often it is in there. */
final class SupplyTable {
    /** The game has no item of this name: it is a potion without anything in it. */
    static final String WATER = "WATER_BOTTLE";
    static final int MOST = 640;

    /** The two tables in daybreak.yml. */
    enum Of {
        CRATE("crate-items", "What a supply crate can have in it.", List.of(
                new Row("BRICKS", 8, 16, 0.6), new Row("SMOOTH_STONE", 16, 32, 0.6), new Row("STONE_BRICKS", 12, 24, 0.5),
                new Row("DEEPSLATE_BRICKS", 12, 24, 0.5), new Row("NETHER_BRICKS", 8, 16, 0.4),
                new Row("END_STONE", 8, 16, 0.35), new Row("BLACKSTONE", 12, 24, 0.35), new Row("OBSIDIAN", 3, 6, 0.3),
                new Row(SunBlocks.TINTED, 4, 10, 0.4),
                new Row("OAK_DOOR", 1, 1, 0.35), new Row("TORCH", 8, 16, 0.4), new Row("IRON_PICKAXE", 1, 1, 0.25),
                new Row(WATER, 1, 1, 0.6), new Row("MILK_BUCKET", 1, 1, 0.2), new Row("GOLDEN_CARROT", 4, 8, 0.5),
                new Row("GOLDEN_APPLE", 1, 2, 0.15))),
        KIT("kit-items", "What everybody gets when preparing begins, with kit.enabled.", List.of(
                new Row("IRON_PICKAXE", 1, 1, 1), new Row("STONE_BRICKS", 48, 48, 1), new Row("SMOOTH_STONE", 48, 48, 1),
                new Row("DEEPSLATE_BRICKS", 32, 32, 1), new Row("BRICKS", 32, 32, 1), new Row("OBSIDIAN", 8, 8, 1),
                new Row(SunBlocks.TINTED, 16, 16, 1),
                new Row("OAK_DOOR", 1, 1, 1), new Row("TORCH", 16, 16, 1), new Row(WATER, 1, 1, 1),
                new Row("COOKED_BEEF", 16, 16, 1)));

        final String section;
        private final String about;
        final List<Row> usual;

        Of(String section, String about, List<Row> usual) {
            this.section = section;
            this.about = about;
            this.usual = usual;
        }
    }

    /**
     * @param item   a name like BRICKS, or {@link #WATER}
     * @param chance how often it is in there, 0 to 1
     */
    record Row(String item, int least, int most, double chance) {}

    private final List<Row> rows;

    SupplyTable(List<Row> rows) {
        this.rows = rows.stream().filter(row -> problem(row) == null).toList();
    }

    List<Row> rows() {
        return rows;
    }

    /** Why a row cannot be used, or null. */
    static String problem(Row row) {
        if (row.item == null || !row.item.toUpperCase(Locale.ROOT).matches("[A-Z0-9_]{1,60}")) {
            return "That is not the name of an item";
        }
        if (row.least < 1 || row.most > MOST) return "The amount has to be 1 to " + MOST;
        if (row.most < row.least) return "The most cannot be less than the least";
        if (!(row.chance > 0 && row.chance <= 1)) return "The chance has to be more than 0% and at most 100%";
        return null;
    }

    /** Is there an item of this name in the game? */
    static boolean exists(String item) {
        if (item.equalsIgnoreCase(WATER)) return true;
        Material material = Material.getMaterial(item.toUpperCase(Locale.ROOT));
        return material != null && !material.isAir() && material.isItem();
    }

    /** The table in the file. When there is none it is made, with the usual rows. */
    static List<Row> read(ConfigurationSection file, Of of) {
        ConfigurationSection section = file.getConfigurationSection(of.section);
        if (section == null) {
            write(file, of, of.usual);
            return of.usual;
        }
        List<Row> rows = new ArrayList<>();
        for (String item : section.getKeys(false)) {
            int least = section.getInt(item + ".least", 1);
            rows.add(new Row(item.toUpperCase(Locale.ROOT), least, section.getInt(item + ".most", least),
                    section.getDouble(item + ".chance", 1)));
        }
        return rows;
    }

    static void write(ConfigurationSection file, Of of, List<Row> rows) {
        file.set(of.section, null);
        ConfigurationSection section = file.createSection(of.section);
        for (Row row : rows) {
            section.set(row.item + ".least", row.least);
            section.set(row.item + ".most", row.most);
            section.set(row.item + ".chance", row.chance);
        }
        file.setComments(of.section, List.of(of.about,
                "An item's name, the least and the most of it, and how often it is in there: 0.25 = one time in four.",
                WATER + " is a bottle of water. Water and milk cure sun sickness."));
    }

    /** What is in it this time. */
    List<ItemStack> roll(Random random) {
        List<ItemStack> items = new ArrayList<>();
        for (Row row : rows) {
            if (random.nextDouble() >= row.chance || !exists(row.item)) continue;
            int left = row.least + random.nextInt(row.most - row.least + 1);
            while (left > 0) {
                ItemStack item = make(row.item, left);
                left -= item.getAmount();
                items.add(item);
            }
        }
        // Never an empty crate, unless the table is
        if (items.isEmpty() && !rows.isEmpty()) {
            Row row = rows.get(random.nextInt(rows.size()));
            if (exists(row.item)) items.add(make(row.item, row.least));
        }
        return items;
    }

    /** One stack of an item, no bigger than the game allows. */
    private static ItemStack make(String name, int amount) {
        if (name.equals(WATER)) {
            ItemStack bottle = new ItemStack(Material.POTION);
            bottle.editMeta(PotionMeta.class, meta -> meta.setBasePotionType(PotionType.WATER));
            return bottle;
        }
        Material material = Material.valueOf(name);
        return new ItemStack(material, Math.min(amount, Math.max(1, material.getMaxStackSize())));
    }
}
