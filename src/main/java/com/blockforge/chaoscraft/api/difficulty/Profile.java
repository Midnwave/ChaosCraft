package com.blockforge.chaoscraft.api.difficulty;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** A set of knob positions. Knobs that are not set sit at their neutral value. */
public final class Profile {
    private final Map<Knob, Double> values = new EnumMap<>(Knob.class);

    public Profile() {}

    public Profile(Profile other) {
        values.putAll(other.values);
    }

    public double get(Knob knob) {
        return values.getOrDefault(knob, knob.neutral());
    }

    public boolean on(Knob knob) {
        return get(knob) >= 0.5;
    }

    /** Sets a knob, held inside its limits. Returns this profile. */
    public Profile set(Knob knob, double value) {
        double held = knob.clamp(value);
        if (held == knob.neutral()) {
            values.remove(knob);
        } else {
            values.put(knob, held);
        }
        return this;
    }

    public boolean isNeutral() {
        return values.isEmpty();
    }

    /** Only the knobs that are away from neutral, by file name. */
    public Map<String, Double> changes() {
        Map<String, Double> result = new LinkedHashMap<>();
        values.forEach((knob, value) -> result.put(knob.key(), value));
        return result;
    }

    /** Reads knob names and values. Unknown names and non-numbers are ignored. */
    public static Profile of(Map<?, ?> stored) {
        Profile profile = new Profile();
        if (stored == null) return profile;
        stored.forEach((name, value) -> {
            Knob knob = Knob.byKey(String.valueOf(name));
            if (knob == null) return;
            if (value instanceof Number number) {
                profile.set(knob, number.doubleValue());
            } else if (value instanceof Boolean flag) {
                profile.set(knob, flag ? 1 : 0);
            }
        });
        return profile;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Profile profile && values.equals(profile.values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }
}
