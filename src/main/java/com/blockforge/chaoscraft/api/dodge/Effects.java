package com.blockforge.chaoscraft.api.dodge;

import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;

import java.util.HashMap;
import java.util.Map;

/** Turns the sounds and particles attacks ask for into ones this server accepts. */
final class Effects {
    private Effects() {}

    private static Map<String, String> sounds;

    /**
     * The real key for a sound, forgiving a dot written for an underscore or the other way round
     * (scripts are checked against names that do not tell them apart). Null when there is none.
     */
    static String sound(String key) {
        NamespacedKey exact = NamespacedKey.fromString(key);
        if (exact != null && Registry.SOUNDS.get(exact) != null) return key;
        if (sounds == null) {
            sounds = new HashMap<>();
            for (Sound sound : Registry.SOUNDS) {
                NamespacedKey real = Registry.SOUNDS.getKey(sound);
                if (real != null) sounds.put(real.getKey().replace('.', '_'), real.getKey());
            }
        }
        return sounds.get(key.replace('.', '_'));
    }

    /** Whether a particle can be shown: it needs nothing extra, or something we can give it. */
    static boolean showable(Particle particle) {
        return particle.getDataType() == Void.class || data(particle) != null;
    }

    /** The extra information some particles refuse to appear without; null for the rest. */
    static Object data(Particle particle) {
        Class<?> type = particle.getDataType();
        if (type == Color.class) return Color.WHITE;
        if (type == Float.class) return 1f;
        return null;
    }
}
