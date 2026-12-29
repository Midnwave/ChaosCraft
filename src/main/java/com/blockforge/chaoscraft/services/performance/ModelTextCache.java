package com.blockforge.chaoscraft.services.performance;

import com.ticxo.modelengine.api.ModelEngineAPI;
import com.ticxo.modelengine.api.events.ModelRegistrationEvent;
import com.ticxo.modelengine.api.generator.ModelGenerator;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

/**
 * ModelEngine keeps the whole text of every model file in memory after it has loaded them, hundreds of
 * megabytes with this many models. It only looks at that text again at its own reload, to skip reading a
 * file that has not changed, so once all models are loaded it can go: the next reload reads the files again.
 *
 * Only load this class when ModelEngine is there. The text has no public way in, so a ModelEngine version
 * that keeps it elsewhere is left alone.
 */
public final class ModelTextCache implements Listener {

    /** The switch in config.yml. */
    public static final String SETTING = "memory.drop-model-texts";

    private final Plugin plugin;

    public ModelTextCache(Plugin plugin) {
        this.plugin = plugin;
    }

    // Comes from ModelEngine's own thread; the texts are in a map made for that
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoaded(ModelRegistrationEvent event) {
        if (event.getPhase() != ModelGenerator.Phase.FINISHED || !plugin.getConfig().getBoolean(SETTING, true)) return;
        try {
            int dropped = drop(ModelEngineAPI.getAPI().getModelGenerator());
            if (dropped > 0) plugin.getLogger().info("[Memory] Let go of the text of " + dropped + " loaded models.");
        } catch (ReflectiveOperationException | RuntimeException e) {
            plugin.getLogger().info("[Memory] This ModelEngine keeps its model texts elsewhere, left alone: " + e);
        }
    }

    /** Empties the text cache of each of the generator's file readers; returns how many texts went. */
    static int drop(Object generator) throws ReflectiveOperationException {
        int dropped = 0;
        for (Object reader : (List<?>) generator.getClass().getMethod("getParsers").invoke(generator)) {
            for (Field field : reader.getClass().getDeclaredFields()) {
                if (!field.getName().equals("bbmodelCache") || !Map.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                Map<?, ?> texts = (Map<?, ?>) field.get(reader);
                dropped += texts.size();
                texts.clear();
            }
        }
        return dropped;
    }
}