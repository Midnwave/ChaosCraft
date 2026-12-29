package com.blockforge.chaoscraft.api.difficulty;

/**
 * One thing a difficulty preset can turn up or down. Knobs sit on top of each mode's own
 * settings, so 1 (or the default) always means "exactly what the mode's files say".
 */
public enum Knob {
    DAMAGE("damage", "Damage", "How hard attacks, mobs and hazards hit.", 0, 5, 1, Scope.ALL, Kind.MULTIPLIER),
    FLAT_DAMAGE("flat-damage", "Flat damage",
            "Scales every attack that deals a set amount. Raise it when players have lots of health.",
            0.1, 10, 1, Scope.ALL, Kind.MULTIPLIER),
    RADIUS("radius", "Hit radius", "How wide the older attacks' damage circles are.",
            0.5, 2, 1, Scope.ALL, Kind.MULTIPLIER),
    PACE("pace", "How often", "How often new attacks arrive.", 0.25, 4, 1, Scope.ALL, Kind.MULTIPLIER),
    AT_ONCE("at-once", "How many at once", "How many attacks can be on a player together.",
            0.25, 4, 1, Scope.ALL, Kind.MULTIPLIER),
    MIX_DISPLAY("mix-block-displays", "Block display share", "How often block display attacks are picked.",
            0, 3, 1, Scope.ALL, Kind.MULTIPLIER),
    MIX_ENVIRONMENT("mix-environmental", "Environmental share",
            "How often environmental attacks and arena events are picked.", 0, 3, 1, Scope.ALL, Kind.MULTIPLIER),
    MIX_MODELS("mix-models", "Model share", "How often ModelEngine attacks are picked.",
            0, 3, 1, Scope.ALL, Kind.MULTIPLIER),
    MIX_CLASSIC("mix-classic", "Classic share",
            "How often the simple attacks, that hurt within a radius, are picked.", 0, 3, 1, Scope.DODGE, Kind.MULTIPLIER),
    HARMLESS("harmless", "No damage", "Attacks, mobs and hazards never hurt.", 0, 1, 0, Scope.ALL, Kind.SWITCH),

    WARNING("warning", "Warning time", "How long you see an attack coming.",
            0.5, 3, 1, Scope.DODGE, Kind.MULTIPLIER),
    SPEED("speed", "Attack speed", "How fast attacks move.", 0.5, 2, 1, Scope.DODGE, Kind.MULTIPLIER),
    SIZE("size", "Attack size", "How big attacks are.", 0.6, 1.6, 1, Scope.DODGE, Kind.MULTIPLIER),
    ARMOR("armor", "Armour strength", "How much armour and protection soften hits.",
            0, 2, 1, Scope.DODGE, Kind.MULTIPLIER),
    SHACKLES("shackles", "Status per hit", "Shackles in Chain, the mode's own status elsewhere: 0 turns it off.",
            0, 3, 1, Scope.DODGE, Kind.MULTIPLIER),
    FOLLOW("follow", "Attacks come after you",
            "Walk out of an attack's area and it slides after you or cuts you off. Off: walking away works.",
            0, 1, 1, Scope.DODGE, Kind.SWITCH),
    MAX_TIER("max-tier", "Hardest attacks", "1 easy only, 2 up to medium, 3 everything.",
            1, 3, 3, Scope.DODGE, Kind.WHOLE),
    RAMP("ramp", "Build up over the round", "Start gently and get harder.", 0, 1, 1, Scope.DODGE, Kind.SWITCH),
    COACHING("coaching", "Coaching", "Tell players how to dodge while it happens.",
            0, 1, 0, Scope.DODGE, Kind.SWITCH),
    PARTICLES("particles", "Particles", "How many attack particles are shown.",
            0, 2, 1, Scope.DODGE, Kind.MULTIPLIER),
    BLOCK_LIMIT("block-limit", "Block limit", "How many attack blocks may show at once.",
            0.25, 2, 1, Scope.DODGE, Kind.MULTIPLIER),
    UPDATE_TICKS("update-ticks", "Ticks between updates", "1 is smoothest, higher is lighter on lag.",
            1, 4, 1, Scope.DODGE, Kind.WHOLE);

    /** Where a knob does something: in every mode, or only with the new dodge attacks. */
    public enum Scope { ALL, DODGE }

    public enum Kind { MULTIPLIER, WHOLE, SWITCH }

    private final String key;
    private final String label;
    private final String help;
    private final double min;
    private final double max;
    private final double neutral;
    private final Scope scope;
    private final Kind kind;

    Knob(String key, String label, String help, double min, double max, double neutral, Scope scope, Kind kind) {
        this.key = key;
        this.label = label;
        this.help = help;
        this.min = min;
        this.max = max;
        this.neutral = neutral;
        this.scope = scope;
        this.kind = kind;
    }

    public String key() { return key; }
    public String label() { return label; }
    public String help() { return help; }
    public double min() { return min; }
    public double max() { return max; }
    public double neutral() { return neutral; }
    public Scope scope() { return scope; }
    public Kind kind() { return kind; }

    /** Damage has no upper limit: the highest is only where its slider ends, and more can be typed. */
    public boolean open() {
        return this == DAMAGE || this == FLAT_DAMAGE;
    }

    /** The value held inside this knob's limits. */
    public double clamp(double value) {
        if (Double.isNaN(value)) return neutral;
        double held = Math.max(min, open() ? value : Math.min(max, value));
        return kind == Kind.MULTIPLIER ? held : Math.rint(held);
    }

    /** The knob with this file name, or null. */
    public static Knob byKey(String key) {
        for (Knob knob : values()) {
            if (knob.key.equalsIgnoreCase(key)) return knob;
        }
        return null;
    }
}
