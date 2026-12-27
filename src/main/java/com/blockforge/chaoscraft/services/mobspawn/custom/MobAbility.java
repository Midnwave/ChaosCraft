package com.blockforge.chaoscraft.services.mobspawn.custom;

/**
 * The ready-made things your own mobs can do. Every attack among them is shown before it lands, so it
 * can be dodged.
 */
public enum MobAbility {
    POUNCE("pounce", "Pounce", "Crouches, marks a circle under you, then leaps into it. Step out of the circle.", 140),
    SLAM("ground_slam", "Ground slam", "Winds up, then sends a ring along the ground. Jump over it.", 160),
    CHARGE("bull_rush", "Bull rush", "Draws a line, then runs straight down it. Step sideways.", 180),
    VOLLEY("bolt_volley", "Bolt volley", "Throws five bolts in a fan. Stand between them or behind cover.", 140),
    HOOK("chain_hook", "Chain hook", "Aims a chain, then throws it and drags you in. Get off the line.", 160),
    TRAIL("burning_trail", "Burning trail", "Leaves burning patches where it walks. Do not stand in them.", 0),
    SUMMON("call_help", "Call for help", "Calls two weaker copies of itself, four at most.", 400),
    MEND("mend", "Mend", "Stops to heal. Hit it hard while it does and the healing breaks.", 500),
    SHIELD("iron_shell", "Iron shell", "Glows and takes much less damage for a few seconds. Wait it out.", 440),
    BLINK("blink_strike", "Blink strike", "Marks the ground behind you, then appears there and swings.", 180),
    ENRAGE("enrage", "Enrage", "When nearly dead it gets faster and hits half again as hard.", 0);

    private final String id;
    private final String label;
    private final String help;
    private final int cooldownTicks;

    MobAbility(String id, String label, String help, int cooldownTicks) {
        this.id = id;
        this.label = label;
        this.help = help;
        this.cooldownTicks = cooldownTicks;
    }

    public String id() { return id; }

    public String label() { return label; }

    public String help() { return help; }

    /** Ticks before it can be used again. 0 for the ones that are always on. */
    public int cooldownTicks() { return cooldownTicks; }

    public static MobAbility byId(String id) {
        for (MobAbility ability : values()) {
            if (ability.id.equalsIgnoreCase(id)) return ability;
        }
        return null;
    }
}
