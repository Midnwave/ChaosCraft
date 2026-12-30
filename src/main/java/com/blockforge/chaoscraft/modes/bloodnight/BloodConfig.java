package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.mode.ModeConfig;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.packs.OggSound;
import com.blockforge.chaoscraft.packs.SoundPack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What bloodnight.yml says. It shares the file with {@link ModeConfig}, which holds what every mode has, and
 * adds whatever the file does not have yet with a comment about what it does.
 */
public final class BloodConfig {

    /** The settings that are words instead of numbers. */
    enum Text {
        WORLD("world", "", "The world of the night. Empty = the server's main world."),
        STEALTH_SONG("sounds.stealth-song", BloodPack.SOUND + BloodPack.STEALTH_SONG,
                "The song while it looks for the players." + file(BloodPack.STEALTH_SONG)),
        CHASE_SONG("sounds.chase-song", BloodPack.SOUND + BloodPack.CHASE_SONG,
                "The song of the chase." + file(BloodPack.CHASE_SONG)),
        WARNING("sounds.warning", BloodPack.SOUND + BloodPack.WARNING,
                "Heard while the sky turns red, before anything happens." + file(BloodPack.WARNING)),
        FAR_SCREAM("sounds.far-scream", BloodPack.SOUND + BloodPack.BIG_SCREAM,
                "Heard once during the warning, from far away." + file(BloodPack.BIG_SCREAM)),
        BIG_SCREAM("sounds.big-scream", BloodPack.SOUND + BloodPack.BIG_SCREAM,
                "The scream when the chase begins." + file(BloodPack.BIG_SCREAM)),
        TELEPORT("sounds.teleport", BloodPack.SOUND + BloodPack.TELEPORT,
                "Heard by whoever it teleports to, while the pictures are up." + file(BloodPack.TELEPORT)),
        LAUGH("sounds.laugh", BloodPack.SOUND + BloodPack.LAUGH,
                "Heard by them when it is there." + file(BloodPack.LAUGH)),
        NATURAL_SCREAM("sounds.natural-scream", BloodPack.SOUND + BloodPack.NATURAL_SCREAM,
                "Its scream every few seconds. It comes from where it is." + file(BloodPack.NATURAL_SCREAM)),
        STEP("sounds.giant.step", "minecraft:entity.warden.step 64 0.5, minecraft:entity.ravager.step 48 0.5", noise("Each step on its feet.")),
        CLAWS("sounds.giant.claws", "minecraft:entity.ravager.step 40 0.6, minecraft:block.gravel.hit 32 0.5", noise("Its hands when it is on all fours.")),
        BONES("sounds.giant.bones", "minecraft:block.bone_block.break 24 0.5", noise("Its joints crack.")),
        JAWS("sounds.giant.jaws", "minecraft:entity.warden.tendril_clicks 24 0.6", noise("It clicks with its jaws.")),
        TAP("sounds.giant.tap", "minecraft:block.bone_block.hit 24 0.7", noise("It taps with one claw.")),
        SWIPE("sounds.giant.swipe", "minecraft:entity.player.attack.sweep 32 0.5, minecraft:entity.ravager.attack 32 0.6", noise("It strikes with its claws.")),
        SLAM("sounds.giant.slam", "minecraft:item.mace.smash_ground_heavy 96 0.5, minecraft:entity.generic.explode 64 0.5", noise("Something of it hits the ground hard.")),
        BITE("sounds.giant.bite", "minecraft:entity.evoker_fangs.attack 32 0.6", noise("Its jaws snap shut."));

        final String path;
        final String usual;
        private final String comment;

        Text(String path, String usual, String comment) {
            this.path = path;
            this.usual = usual;
            this.comment = comment;
        }

        /** Sounds of its body are written down like a {@link Noise}. */
        private static String noise(String what) {
            return what + " \"name blocks pitch\": from how many blocks away it is heard, and how high it is"
                    + " (0.5 to 2, 1 = as it was made). Several of them with commas in between. Empty = none.";
        }

        private static String file(String name) {
            return " Empty = none. This one is the file plugins/ChaosCraft/sounds/" + name + ".ogg.";
        }
    }

    /** The lists of words. What is in them at first, and what they are for, is in {@link #WORDS}. */
    enum Words {
        SCREEN, BAR, TELEPORT;

        String path() {
            return "words." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** Blocks that are to be harder or softer for it than they are in the game. */
    private static final String HARDNESS = "giant.hardness";
    private static final List<String> HARD = List.of("obsidian 50", "crying_obsidian 50", "netherite_block 50", "ancient_debris 30", "reinforced_deepslate 55");
    private static final String WORDS = "/bloodnight/words.yml";
    private static final String WARNED = "wait %chaoscraft_blood_warning_ticks%";
    private static final List<String> START = List.of(
            "biome spoof all bloodnight",
            WARNED,
            "done",
            "cc function startmodetimer %chaoscraft_blood_length% %chaoscraft_blood_flash%");
    private static final List<String> READY = List.of("biome spoof %player% bloodnight");
    private static final List<String> END = List.of("biome stop");
    /** What players may still do, next to turning the flashing off for themselves. */
    private static final List<String> COMMANDS = List.of("msg", "tell", "r", "help", "cc flashing");
    /** How long the two parts are when their songs are not there, in seconds. */
    private static final Map<Text, Integer> WITHOUT_SONG = Map.of(Text.STEALTH_SONG, 300, Text.CHASE_SONG, 240);

    private final ChaosCraftPlugin plugin;
    private final ModeConfig file;
    private final double[] values = new double[BloodSetting.values().length];

    /** @param fresh the file was only just made, so nobody has picked anything in it yet */
    BloodConfig(ChaosCraftPlugin plugin, ModeConfig file, boolean fresh) {
        this.plugin = plugin;
        this.file = file;
        if (fresh) fill(file.get());
        load();
    }

    /** Picks up what the file says now, after {@link ModeConfig} has read it. */
    public void load() {
        FileConfiguration yaml = file.get();
        boolean added = complete(yaml);
        for (BloodSetting setting : BloodSetting.values()) values[setting.ordinal()] = setting.read(yaml);
        if (added) file.save();
    }

    /** Adds what is not there yet. @return whether there was anything */
    static boolean complete(FileConfiguration yaml) {
        boolean added = false;
        for (BloodSetting setting : BloodSetting.values()) {
            if (yaml.contains(setting.path())) continue;
            setting.write(yaml);
            added = true;
        }
        for (Text text : Text.values()) {
            if (yaml.contains(text.path)) continue;
            yaml.set(text.path, text.usual);
            yaml.setComments(text.path, List.of(text.comment));
            added = true;
        }
        if (!yaml.contains(HARDNESS)) {
            yaml.set(HARDNESS, HARD);
            yaml.setComments(HARDNESS, List.of("How hard blocks are for the giant. Those that are not in this list are as hard as in the game:",
                    "dirt 0.5, stone 1.5, planks and bricks 2, iron 5. At 0 it walks right through, below 0 it never gets through."));
            added = true;
        }
        YamlConfiguration usual = null;
        for (Words words : Words.values()) {
            if (yaml.contains(words.path())) continue;
            if (usual == null) usual = usualWords();
            yaml.set(words.path(), usual.getStringList(words.path()));
            yaml.setComments(words.path(), usual.getComments(words.path()));
            added = true;
        }
        return added;
    }

    private static YamlConfiguration usualWords() {
        try (Reader in = new InputStreamReader(BloodConfig.class.getResourceAsStream(WORDS), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** What a new file has that differs from the other modes. */
    static void fill(FileConfiguration yaml) {
        Map<String, Object> own = new LinkedHashMap<>();
        own.put("timer.max-seconds", 3600);
        own.put("timer-hud.display-name", "BLOOD NIGHT");
        own.put("timer-hud.color", "dark_red");
        own.put("restrictions.allow-respawn", false);
        own.put("restrictions.allow-travel", false);
        own.put("restrictions.watch-players-only", true);
        own.put("restrictions.allowed-commands", COMMANDS);
        own.put("rewards.survived.money", 50_000_000);
        own.put("rewards.survived.kills", 50_000);
        own.put("rewards.survived.s-kills", 50);
        own.put("on-start-commands", START);
        own.put("on-player-ready-commands", READY);
        own.put("on-end-commands", END);
        own.forEach(yaml::set);
        yaml.setComments("on-start-commands", List.of(
                "Console commands run when Blood Night is started, which is when the warning begins.",
                "\"wait <ticks>\" waits, \"done\" is the moment the first song begins.",
                "%chaoscraft_blood_warning_ticks% = what is left of the warning, %chaoscraft_blood_length% and",
                "%chaoscraft_blood_flash% = the timer. They follow the settings and the songs, so there is no need",
                "to change the times here."));
        yaml.setComments("on-player-ready-commands", List.of(
                "Commands for a player who comes in late, after they press Play on the title screen."));
        // The timer is as long as the two songs
        yaml.set("timer.default-seconds", null);
    }

    /** Something else than the file says, until that is read again. For the self-test. */
    void pretend(BloodSetting setting, double value) {
        values[setting.ordinal()] = value;
    }

    public double number(BloodSetting setting) {
        return values[setting.ordinal()];
    }

    public int whole(BloodSetting setting) {
        return (int) Math.round(number(setting));
    }

    public boolean on(BloodSetting setting) {
        return number(setting) != 0;
    }

    /** A setting in seconds, as ticks. */
    public int ticks(BloodSetting setting) {
        return (int) Math.round(number(setting) * 20);
    }

    String text(Text text) {
        return file.get().getString(text.path, text.usual);
    }

    List<HudWord> words(Words words) {
        return HudWord.of(file.get().getStringList(words.path()));
    }

    /** How hard each block is for the giant. */
    Toughness toughness() {
        return new Toughness(hardness(file.get().getStringList(HARDNESS), line -> plugin.getLogger().warning("[Blood Night] There is no such block in " + HARDNESS + ": " + line)));
    }

    /** @param lines each a block and how hard it is @param unknown hears about those that make no sense */
    static Map<Block, Double> hardness(List<String> lines, Consumer<String> unknown) {
        Map<Block, Double> hardness = new HashMap<>();
        for (String line : lines) {
            String[] words = line.trim().split("[\\s:=]+(?=[^\\s:=]+$)");
            Identifier name = Identifier.tryParse(words[0].toLowerCase(Locale.ROOT));
            Block block = name == null ? null : BuiltInRegistries.BLOCK.getOptional(name).orElse(null);
            try {
                if (block != null && words.length == 2) hardness.put(block, Double.valueOf(words[1]));
                else unknown.accept(line);
            } catch (NumberFormatException e) {
                unknown.accept(line);
            }
        }
        return hardness;
    }

    /** How long a part of the night is, in ticks: as long as it is set to, or else as long as its song. */
    int length(BloodSetting setting, Text song) {
        if (number(setting) > 0) return ticks(setting);
        double seconds = seconds(song);
        return (int) Math.ceil((seconds > 0 ? seconds : WITHOUT_SONG.get(song)) * 20);
    }

    /** How long a sound plays, in seconds, or 0 when its file is not on the server. */
    double seconds(Text sound) {
        String name = BloodPack.file(text(sound));
        Path from = name == null ? null : SoundPack.file(plugin, name);
        if (from == null || !Files.isRegularFile(from)) return 0;
        try {
            return OggSound.read(from).seconds();
        } catch (IOException e) {
            plugin.getLogger().warning("[Blood Night] How long " + from.getFileName() + " is cannot be read: " + e.getMessage());
            return 0;
        }
    }
}
