package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.mode.ModeConfig;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Hard;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Words;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The lists in bloodnight.yml, for the panel to show and change: the words on the screen, the commands players may still
 * use, and how hard blocks are for the giant. Whatever changes something returns null when it worked, or why not.
 */
public final class BloodLists {
    public static final String HARDNESS = "hardness";
    private static final String CHANGED = "The list has changed. Reload the page", NO_LIST = "There is no list called ";
    private static final int MOST_ROWS = 200, MOST_LETTERS = 80;
    /** Below 0 it never gets through. */
    private static final int NEVER = -1, HARDEST = 100_000;
    /** The name of a command, or the first words of one. Whatever this lets through is only ever compared with what players type. */
    private static final Pattern COMMAND = Pattern.compile("[a-z0-9_-]+( [a-z0-9_-]+){0,3}");

    private BloodLists() {}

    /**
     * @param usual how hard it is in the game
     * @param known does the game have such a block, and does the line say how hard it is
     */
    public record Row(String name, double hardness, double usual, boolean known) {}

    /** The lists that hold texts. On the panel they have these names in small letters. */
    private enum Of {
        SCREEN(Words.SCREEN.path()), BAR(Words.BAR.path()), TELEPORT(Words.TELEPORT.path()), COMMANDS(ModeConfig.ALLOWED_COMMANDS);

        private final String path;

        Of(String path) {
            this.path = path;
        }

        private static Of called(String name) {
            return Arrays.stream(values()).filter(of -> of.name().toLowerCase(Locale.ROOT).equals(name)).findFirst().orElse(null);
        }

        private List<String> usual() {
            return this == COMMANDS ? BloodConfig.COMMANDS : BloodConfig.usualWords().getStringList(path);
        }

        /** As it goes into the file. */
        private String plain(String text) {
            if (this != COMMANDS) return text.strip();
            String command = text.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            return command.startsWith("/") ? command.substring(1).strip() : command;
        }

        /** Why this cannot be in the list, or null. */
        private String problem(String plain) {
            if (this == COMMANDS) return COMMAND.matcher(plain).matches() ? null : "Write it like msg, or like cc flashing for one part of a command";
            if (plain.length() > MOST_LETTERS) return "It can have " + MOST_LETTERS + " letters at most";
            return HudWord.of(plain).text().equals(plain) ? null : "The screen cannot show < > [ ] \\ or &";
        }
    }

    /** Is this value of the file one of the lists? */
    public static boolean has(String path) {
        return path.equals(BloodConfig.HARDNESS) || Arrays.stream(Of.values()).anyMatch(of -> of.path.equals(path));
    }

    // ---- Texts ----

    /** What is in the lists of texts, by their names on the panel. */
    public static Map<String, List<String>> texts(ConfigurationSection file) {
        Map<String, List<String>> texts = new LinkedHashMap<>();
        for (Of of : Of.values()) texts.put(of.name().toLowerCase(Locale.ROOT), file.getStringList(of.path));
        return texts;
    }

    public static String add(ConfigurationSection file, String list, String text) {
        return put(file, list, null, text);
    }

    /** Puts another text in the place of one. */
    public static String change(ConfigurationSection file, String list, String was, String text) {
        return put(file, list, was, text);
    }

    private static String put(ConfigurationSection file, String list, String was, String text) {
        Of of = Of.called(list);
        if (of == null) return NO_LIST + list;
        String plain = of.plain(text), problem = of.problem(plain);
        if (problem != null) return problem;
        List<String> texts = new ArrayList<>(file.getStringList(of.path));
        // A word can be there twice, so that it comes up more often. For a command that means nothing
        if (of == Of.COMMANDS && !plain.equals(was) && texts.contains(plain)) return "That is in the list already";
        int at = was == null ? texts.size() : texts.indexOf(was);
        if (at < 0) return CHANGED;
        if (at < texts.size()) texts.set(at, plain);
        else if (at >= MOST_ROWS) return "That is as much as the list takes";
        else texts.add(plain);
        file.set(of.path, texts);
        return null;
    }

    // ---- How hard blocks are ----

    public static List<Row> blocks(ConfigurationSection file) {
        return file.getStringList(BloodConfig.HARDNESS).stream().map(Hard::of).map(hard -> {
            Block block = hard.block();
            return new Row(block == null ? hard.name() : name(block), Double.isFinite(hard.hardness()) ? hard.hardness() : 0, block == null ? 0 : block.defaultDestroyTime(), block != null);
        }).toList();
    }

    /** Says how hard a block is, whether it is in the list or not. */
    public static String block(ConfigurationSection file, String name, double hardness) {
        if (!(hardness >= NEVER && hardness <= HARDEST)) return "How hard it is has to be " + NEVER + " to " + HARDEST;
        Block block = new Hard(name.strip().replace(' ', '_'), hardness).block();
        if (block == null) return "There is no block called " + name;
        List<String> lines = new ArrayList<>(file.getStringList(BloodConfig.HARDNESS));
        String line = name(block) + " " + (hardness == Math.rint(hardness) ? String.valueOf((int) hardness) : String.valueOf(hardness));
        int at = 0;
        while (at < lines.size() && Hard.of(lines.get(at)).block() != block) at++;
        if (at < lines.size()) lines.set(at, line);
        else if (at >= MOST_ROWS) return "That is as many rows as the table takes";
        else lines.add(line);
        file.set(BloodConfig.HARDNESS, lines);
        return null;
    }

    private static String name(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }

    // ---- All of them ----

    /** @param name the text, or the block as {@link #blocks} calls it */
    public static String remove(ConfigurationSection file, String list, String name) {
        Of of = Of.called(list);
        if (of == null && !list.equals(HARDNESS)) return NO_LIST + list;
        String path = of == null ? BloodConfig.HARDNESS : of.path;
        List<String> lines = new ArrayList<>(file.getStringList(path));
        boolean gone = of != null ? lines.remove(name) : lines.removeIf(line -> {
            Hard hard = Hard.of(line);
            return (hard.block() == null ? hard.name() : name(hard.block())).equals(name);
        });
        if (!gone) return CHANGED;
        file.set(path, lines);
        return null;
    }

    /** Puts a list back to what it came with. */
    public static String reset(ConfigurationSection file, String list) {
        Of of = Of.called(list);
        if (of == null && !list.equals(HARDNESS)) return NO_LIST + list;
        file.set(of == null ? BloodConfig.HARDNESS : of.path, of == null ? BloodConfig.HARD : of.usual());
        return null;
    }
}
