package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.api.hud.HudText;
import com.blockforge.chaoscraft.web.ModeFiles;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What a new oblivion.yml has in it, and that everything in it says what it is. */
class OblivionConfigTest {

    private static YamlConfiguration fresh() {
        YamlConfiguration file = new YamlConfiguration();
        OblivionConfig.fill(file);
        OblivionConfig.complete(file);
        return file;
    }

    @Test
    void everySettingIsThereAndDescribed() {
        YamlConfiguration file = fresh();
        for (OblivionSetting setting : OblivionSetting.values()) {
            assertEquals(setting.field().fallback(), setting.read(file), setting.path());
            assertFalse(setting.field().help().isBlank(), setting.path());
            assertFalse(file.getComments(setting.path()).isEmpty(), setting.path());
        }
        for (OblivionConfig.Text text : OblivionConfig.Text.values()) {
            assertTrue(file.isString(text.path), text.path);
            assertFalse(file.getComments(text.path).isEmpty(), text.path);
        }
        for (OblivionConfig.Words words : OblivionConfig.Words.values()) {
            assertFalse(file.getStringList(words.path()).isEmpty(), words.path());
            assertFalse(file.getComments(words.path()).isEmpty(), words.path());
        }
        assertFalse(OblivionConfig.complete(file), "nothing is left to add");
    }

    @Test
    void whatSomebodyHasPickedStays() {
        YamlConfiguration file = new YamlConfiguration();
        file.set(OblivionSetting.LINE.path(), 12.5);
        file.set(OblivionConfig.Text.LINE.path, "somebody is gone.");
        assertTrue(OblivionConfig.complete(file));
        assertEquals(12.5, OblivionSetting.LINE.read(file));
        assertEquals("somebody is gone.", file.getString("chat.line"));
    }

    /** As if a player had written it: with their name in brackets, which is no color. */
    @Test
    void theAnswerLooksLikeAMessage() {
        String answer = fresh().getString("chat.answer", "");
        assertEquals("<cookiesdev> bro", PlainTextComponentSerializer.plainText().serialize(MiniMessage.miniMessage().deserialize(answer)));
    }

    /** They hold the song back until it is its turn, and wait for nothing else. */
    @Test
    void theCommandsGoByTheSounds() {
        List<String> start = fresh().getStringList("on-start-commands");
        assertEquals("wait %chaoscraft_oblivion_trigger_ticks%", start.getFirst());
        assertTrue(start.indexOf("biome spoof all oblivion") < start.indexOf("done"), "the colors are there with the song");
        assertTrue(start.getLast().contains("startmodetimer"));
        assertEquals(List.of("biome stop"), fresh().getStringList("on-end-commands"));
    }

    @Test
    void theWordsCanBeShownAndFit() {
        YamlConfiguration usual = OblivionConfig.usualWords();
        for (String word : usual.getStringList("words.bar")) assertTrue(word.length() <= 16, word);
        for (String list : List.of("words.screen", "words.bar")) {
            for (String word : usual.getStringList(list)) {
                assertEquals(word, HudText.clean(word), "all of it can be shown");
                assertTrue(word.length() <= 50, word);
            }
        }
        assertTrue(usual.getStringList("words.screen").containsAll(List.of("OBLIVION", "RUN IF YOU CAN")));
    }

    /** The panel must not get hold of anything that runs commands. */
    @Test
    void thePanelCanChangeTheTextsButNoCommands(@TempDir Path folder) throws IOException {
        File file = folder.resolve("oblivion.yml").toFile();
        fresh().save(file);
        List<ModeFiles.Setting> settings = ModeFiles.settings(file);
        assertTrue(settings.stream().anyMatch(s -> s.path().equals("chat.line") && s.editable()));
        assertTrue(settings.stream().noneMatch(s -> s.path().contains("command") && s.editable()));
    }
}
