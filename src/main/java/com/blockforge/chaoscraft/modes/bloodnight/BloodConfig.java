package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.combat.DamageForAll;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Profile;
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
                "Heard during the warning, before anything happens." + file(BloodPack.WARNING)),
        FAR_SCREAM("sounds.far-scream", BloodPack.SOUND + BloodPack.BIG_SCREAM,
                "Heard once during the warning, from far away." + file(BloodPack.BIG_SCREAM)),
        BIG_SCREAM("sounds.big-scream", BloodPack.SOUND + BloodPack.BIG_SCREAM,
                "Its big scream: when the chase begins, when it has found somebody new, when it breaks in somewhere and after a teleport." + file(BloodPack.BIG_SCREAM)),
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
        BITE("sounds.giant.bite", "minecraft:entity.evoker_fangs.attack 32 0.6", noise("Its jaws snap shut.")),
        RIPS("sounds.giant.rips", "minecraft:block.gravel.break 48 0.5, minecraft:block.stone.break 48 0.5", noise("It rips a piece out of the ground.")),
        SCRATCHES("sounds.giant.scratches", "minecraft:block.stone.hit 32 0.5, minecraft:block.gravel.hit 32 0.5", noise("It digs its way down to somebody's ceiling.")),
        HEART_BEATS("sounds.heart.beats", BloodPack.SOUND + BloodPack.HEART + " 56 1", noise("A blood heart beats.")),
        HEART_SQUEEZED("sounds.heart.squeezed", "minecraft:entity.slime.squish 20 0.6, minecraft:block.honey_block.break 20 0.7", noise("Somebody squeezes it at the right moment.")),
        HEART_HURT("sounds.heart.hurt", BloodPack.SOUND + BloodPack.SHRIEK + " 96 0.6, minecraft:block.honey_block.break 24 0.5", noise("Somebody squeezes it at the wrong moment.")),
        HEART_STOPS("sounds.heart.stops", BloodPack.SOUND + BloodPack.HEART_STOPS + " 64 1", noise("It stops.")),
        HEART_BURSTS("sounds.heart.bursts", "minecraft:entity.slime.death 64 0.5, minecraft:entity.generic.explode 48 0.6", noise("The chase begins and it is still there.")),
        EYE_OPENS("sounds.eye.opens", "minecraft:entity.slime.squish_small 12 0.5", noise("A red eye grows somewhere.")),
        EYE_STARES("sounds.eye.stares", "minecraft:block.sculk_sensor.clicking 14 0.6", noise("It has noticed somebody.")),
        EYE_SHRIEKS("sounds.eye.shrieks", BloodPack.SOUND + BloodPack.SHRIEK + " 96 1", noise("It has seen somebody for long enough.")),
        EYE_BURSTS("sounds.eye.bursts", "minecraft:entity.slime.death_small 16 0.7, minecraft:block.honey_block.break 16 0.9", noise("Somebody has hit it.")),
        VEINS("sounds.veins", "minecraft:block.sculk_vein.place 12 0.5, minecraft:block.nether_wart.break 12 0.5", noise("Red veins grow around somebody.")),
        THREAD("sounds.thread", BloodPack.SOUND + BloodPack.THREAD + " 48 1", noise("Somebody has walked into a red thread.")),
        ARMOR("sounds.body.armor", "minecraft:item.armor.equip_chain 8 1.3", noise("Metal armor clinks while somebody moves.")),
        KNEES_SOON("sounds.body.knees-soon", "minecraft:entity.turtle.egg_crack 6 1.4", noise("Somebody has been sneaking around for a while, and their knees are about to crack.")),
        KNEES("sounds.body.knees", "minecraft:entity.turtle.egg_crack 24 0.7, minecraft:block.bone_block.hit 16 1.5", noise("Their knees crack, and it can hear that.")),
        STOMACH("sounds.body.stomach", "minecraft:entity.player.burp 16 0.5", noise("An empty stomach growls.")),
        DRIPS("sounds.body.drips", "minecraft:block.pointed_dripstone.drip_water 16 1", noise("Somebody who has just come out of water drips.")),
        WIND("sounds.wind", "minecraft:entity.breeze.idle_ground 16 0.6", noise("The wind turns.")),
        MOONBEAM("sounds.moonbeam.comes", "minecraft:block.beacon.activate 48 0.5", noise("A moonbeam comes down.")),
        MOONBEAM_SHOWS("sounds.moonbeam.shows", "minecraft:block.bell.resonate 64 0.5", noise("It shows somebody to the giant.")),
        SPOTTED("sounds.spotted", BloodPack.SOUND + BloodPack.STATIC, "Heard by whoever it has just seen." + ours(BloodPack.STATIC)),
        NOISE("sounds.static.when-it-is-close", BloodPack.SOUND + BloodPack.NOISE,
                "White noise like from a screen without a picture, for when the giant is close. That is off unless screen.noise.when-it-is-close is on." + ours(BloodPack.NOISE)),
        NOISE_FLASH("sounds.static.when-it-flashes", BloodPack.SOUND + BloodPack.NOISE_FLASH,
                "The same whenever the static flashes before the night begins. It stops together with the static." + ours(BloodPack.NOISE_FLASH)),
        HEARTBEAT("sounds.scares.heartbeat", "minecraft:entity.warden.heartbeat", "Their own heart, when it is close or they have been running. Empty = none."),
        BREATH("sounds.scares.breath", BloodPack.SOUND + BloodPack.BREATH, "One slow breath right behind somebody. It stays behind them when they turn." + ours(BloodPack.BREATH)),
        STEP_BEHIND("sounds.scares.one-step-too-many", "", "The step behind whoever stops. Empty = it sounds like the ground they are on."),
        LAUGH_BACKWARDS("sounds.scares.laugh-in-the-dark", BloodPack.SOUND + BloodPack.LAUGH_BACKWARDS + " 40 1", noise("Heard in the dark before it searches near somebody."));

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

        /** One that comes with the plugin. */
        private static String ours(String name) {
            return " Empty = none. For another one, put it into plugins/ChaosCraft/sounds as " + name + ".ogg.";
        }
    }

    /** What stands on the screen in very big letters for a moment. %player% is their name. */
    enum Shout {
        FOUND("words.found", "FOUND YOU", "What the screen says when it comes out of the ground behind somebody. %player% is their name."),
        GRIP("words.grip", "I KNOW YOU", "What it says to whoever has got away from it during the chase. It remembers them from then on. %player% is their name.");

        final String path;
        private final String usual;
        private final String comment;

        Shout(String path, String usual, String comment) {
            this.path = path;
            this.usual = usual;
            this.comment = comment;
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
    static final String HARDNESS = "giant.hardness";
    static final List<String> HARD = List.of("obsidian 50", "crying_obsidian 50", "netherite_block 50", "ancient_debris 30", "reinforced_deepslate 55");
    private static final String WORDS = "/bloodnight/words.yml";

    /** The air turns red when it is time for the colors, and the first song begins when the rest of the warning is over. */
    private static final String COLORS = "wait %chaoscraft_blood_colors_ticks%", WARNED = "wait %chaoscraft_blood_warning_ticks%",
            TIMER = "cc function startmodetimer %chaoscraft_blood_length% %chaoscraft_blood_flash%";
    /** What the server does when it starts, for whoever comes in late, and when it is over. */
    static final String STARTS = "on-start-commands", WELCOMES = "on-player-ready-commands", ENDS = "on-end-commands";
    private static final List<String> START = List.of(COLORS, "biome spoof all bloodnight", WARNED, "done", TIMER);
    private static final List<String> READY = List.of(COLORS, "biome spoof %player% bloodnight");
    private static final List<String> END = List.of("biome stop");
    /** The same as it was when everything turned red with the warning. Where nobody has changed that it is replaced. */
    static final List<String> OLD_START = List.of("biome spoof all bloodnight", WARNED, "done", TIMER), OLD_READY = List.of("biome spoof %player% bloodnight");
    private static final List<String> ABOUT_START = List.of(
            "Console commands run when Blood Night is started, which is when the warning begins.",
            "\"wait <ticks>\" waits, \"done\" is the moment the first song begins.",
            "%chaoscraft_blood_colors_ticks% = until everything turns red, %chaoscraft_blood_warning_ticks% = what is left",
            "of the warning, %chaoscraft_blood_length% and %chaoscraft_blood_flash% = the timer. They follow the settings",
            "and the songs, so there is no need to change the times here.");
    private static final List<String> ABOUT_READY = List.of("Commands for a player who comes in late, after they press Play on the title screen.");
    /** What players may still do, next to turning the flashing off for themselves. */
    static final List<String> COMMANDS = List.of("msg", "tell", "r", "help", "cc flashing");
    /** How long the two parts are when their songs are not there, in seconds. */
    private static final Map<Text, Integer> WITHOUT_SONG = Map.of(Text.STEALTH_SONG, 300, Text.CHASE_SONG, 240);

    private final ChaosCraftPlugin plugin;
    private final ModeConfig file;
    private final double[] values = new double[BloodSetting.values().length];
    /** What staff have picked does not count right now. */
    private boolean usual;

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
        usual = false;
        for (BloodSetting setting : BloodSetting.values()) values[setting.ordinal()] = setting.read(yaml);
        if (added) file.save();
    }

    /** Adds what is not there yet, and says about everything else what it is by now. What somebody has picked stays as it is. @return whether the file is any different */
    static boolean complete(FileConfiguration yaml) {
        boolean changed = false;
        for (BloodSetting setting : BloodSetting.values()) {
            if (yaml.contains(setting.path())) {
                changed |= setting.describe(yaml);
            } else {
                setting.write(yaml);
                changed = true;
            }
        }
        for (Text text : Text.values()) changed |= add(yaml, text.path, text.usual, List.of(text.comment));
        changed |= add(yaml, HARDNESS, HARD, List.of("How hard blocks are for the giant. Those that are not in this list are as hard as in the game:",
                "dirt 0.5, stone 1.5, planks and bricks 2, iron 5. At 0 it rips right through like through a tree, below 0 it never gets through."));
        for (Shout shout : Shout.values()) changed |= add(yaml, shout.path, shout.usual, List.of(shout.comment));
        YamlConfiguration usual = usualWords();
        for (Words words : Words.values()) changed |= add(yaml, words.path(), usual.getStringList(words.path()), usual.getComments(words.path()));
        changed |= replace(yaml, STARTS, OLD_START, START, ABOUT_START);
        changed |= replace(yaml, WELCOMES, OLD_READY, READY, ABOUT_READY);
        return changed;
    }

    /** Puts something in the file when it is not there yet, and says what it is. @return whether the file is any different */
    private static boolean add(FileConfiguration yaml, String path, Object usual, List<String> about) {
        boolean isNew = !yaml.contains(path);
        if (isNew) yaml.set(path, usual);
        else if (about.equals(yaml.getComments(path))) return false;
        yaml.setComments(path, about);
        return true;
    }

    /** Where the file still has the commands of an older version, it gets the new ones. @return whether it had */
    private static boolean replace(FileConfiguration yaml, String path, List<String> old, List<String> now, List<String> about) {
        if (!old.equals(yaml.getStringList(path))) return false;
        yaml.set(path, now);
        yaml.setComments(path, about);
        return true;
    }

    /** The words a new file gets, in lists that are where they are in the file. */
    static YamlConfiguration usualWords() {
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
        own.put(STARTS, START);
        own.put(WELCOMES, READY);
        own.put(ENDS, END);
        own.forEach(yaml::set);
        yaml.setComments(STARTS, ABOUT_START);
        yaml.setComments(WELCOMES, ABOUT_READY);
        // The timer is as long as the two songs
        yaml.set("timer.default-seconds", null);
    }

    /** Something else than the file says, until that is read again. For the self-test. */
    void pretend(BloodSetting setting, double value) {
        values[setting.ordinal()] = value;
    }

    /** Until the file is read again every setting is as it is at first, and so is what the giant can do. Nothing makes that any harder or easier. For the self-test, which has to be the same everywhere. */
    void pretendUsual() {
        usual = true;
        for (BloodSetting setting : BloodSetting.values()) pretend(setting, setting.field().fallback());
    }

    /** Is everything as it is at first, whatever staff have picked? */
    boolean isUsual() {
        return usual;
    }

    /** What the difficulty adds to all of that. */
    Profile difficulty() {
        return usual ? new Profile() : Difficulty.of(BloodNightMode.NAME);
    }

    /**
     * What a hit does, with one damage for every attack when staff have picked that, and with the difficulty.
     *
     * @param percent is that a share of health?
     * @param own     what the attack itself is set to
     */
    double damage(boolean percent, double own) {
        if (usual) return own;
        return DamageForAll.of(BloodNightMode.NAME, percent, own).pick() * (percent ? Difficulty.damage(BloodNightMode.NAME) : Difficulty.flatDamage(BloodNightMode.NAME));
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

    /** What the screen says to somebody at such a moment. */
    String shout(Shout what, String player) {
        return file.get().getString(what.path, what.usual).replace("%player%", player);
    }

    /** How hard each block is for the giant. */
    Toughness toughness() {
        Map<Block, Double> own = hardness(file.get().getStringList(HARDNESS), line -> plugin.getLogger().warning("[Blood Night] There is no such block in " + HARDNESS + ": " + line));
        // When it may not break anything a tree is in its way like everything else
        return new Toughness(own, on(BloodSetting.TREES) && on(BloodSetting.BREAKS));
    }

    /**
     * A line about how hard a block is, like "obsidian 50".
     *
     * @param name     the block, or all of the line when it does not end with a number
     * @param hardness NaN when it does not
     */
    record Hard(String name, double hardness) {
        static Hard of(String line) {
            String[] words = line.trim().split("[\\s:=]+(?=[^\\s:=]+$)");
            try {
                if (words.length == 2) return new Hard(words[0], Double.parseDouble(words[1]));
            } catch (NumberFormatException e) {
                // It ends with something else
            }
            return new Hard(line.trim(), Double.NaN);
        }

        /** The block it is about, or null when the line makes no sense. */
        Block block() {
            Identifier id = Double.isFinite(hardness) ? Identifier.tryParse(name.toLowerCase(Locale.ROOT)) : null;
            return id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        }
    }

    /** @param lines each a block and how hard it is @param unknown hears about those that make no sense */
    static Map<Block, Double> hardness(List<String> lines, Consumer<String> unknown) {
        Map<Block, Double> hardness = new HashMap<>();
        for (String line : lines) {
            Hard hard = Hard.of(line);
            Block block = hard.block();
            if (block == null) unknown.accept(line);
            else hardness.put(block, hard.hardness());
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
