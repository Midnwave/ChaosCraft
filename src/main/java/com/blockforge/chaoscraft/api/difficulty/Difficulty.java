package com.blockforge.chaoscraft.api.difficulty;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import static com.blockforge.chaoscraft.api.difficulty.Knob.*;

/**
 * What each mode is set to right now, and how a mode's own numbers are adjusted by it.
 * A mode with nothing set behaves exactly as its files say.
 */
public final class Difficulty {
    private static final Profile NEUTRAL = new Profile();
    private static final Map<String, Profile> ACTIVE = new ConcurrentHashMap<>();

    private Difficulty() {}

    /** The mode's knobs. Read only: change them through {@link #put}. */
    public static Profile of(String mode) {
        return ACTIVE.getOrDefault(mode, NEUTRAL);
    }

    public static void put(String mode, Profile profile) {
        ACTIVE.put(mode, new Profile(profile));
    }

    public static void clear() {
        ACTIVE.clear();
    }

    /** Multiplier for damage written as a share of max health. */
    public static double damage(String mode) {
        Profile profile = of(mode);
        return profile.on(HARMLESS) ? 0 : profile.get(DAMAGE);
    }

    /** Multiplier for attacks with fixed damage numbers. */
    public static double flatDamage(String mode) {
        return damage(mode) * of(mode).get(FLAT_DAMAGE);
    }

    public static double radius(String mode) {
        return of(mode).get(RADIUS);
    }

    /** Ticks between attacks, from the mode's own number. */
    public static int interval(String mode, int ticks) {
        return Math.max(1, (int) Math.round(ticks / of(mode).get(PACE)));
    }

    /** How many attacks at once, from the mode's own number. */
    public static int atOnce(String mode, int count) {
        return Math.max(1, (int) Math.round(count * of(mode).get(AT_ONCE)));
    }

    /**
     * Picks block display (0), environmental (1) or ModelEngine (2) from the mode's own weights
     * and the preset's mix. Returns -1 if nothing has any weight.
     */
    public static int pickType(String mode, double displays, double environmental, double models, Random random) {
        Profile profile = of(mode);
        double a = Math.max(0, displays * profile.get(MIX_DISPLAY));
        double b = Math.max(0, environmental * profile.get(MIX_ENVIRONMENT));
        double c = Math.max(0, models * profile.get(MIX_MODELS));
        double total = a + b + c;
        if (total <= 0) return -1;
        double roll = random.nextDouble() * total;
        if (roll < a) return 0;
        if (roll < a + b) return 1;
        return c > 0 ? 2 : b > 0 ? 1 : 0;
    }
}
