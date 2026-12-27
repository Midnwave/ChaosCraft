package com.blockforge.chaoscraft.api.rig;

/**
 * The right way to dodge at one moment. Used by the tests (to prove every attack can be beaten),
 * by the browser preview (the little figure follows it) and by coaching presets (shown as tips).
 */
public record Coach(Float x, Float z, boolean jump, boolean sneak, boolean sprint, String tip, float[] look) {
    public static final Coach NONE = new Coach(null, null, false, false, false, "");

    public Coach(Float x, Float z, boolean jump, boolean sneak, boolean sprint, String tip) {
        this(x, z, jump, sneak, sprint, tip, null);
    }

    /** The same advice, while keeping your eyes on a spot. */
    public Coach lookingAt(float atX, float atZ) {
        return new Coach(x, z, jump, sneak, sprint, tip, new float[]{atX, atZ});
    }

    public static Coach go(float x, float z, String tip) {
        return new Coach(x, z, false, false, false, tip);
    }

    public static Coach run(float x, float z, String tip) {
        return new Coach(x, z, false, false, true, tip);
    }

    public static Coach jumpNow() {
        return new Coach(null, null, true, false, false, "Jump!");
    }

    public static Coach duck() {
        return new Coach(null, null, false, true, false, "Sneak!");
    }

    public Coach andJump() {
        return new Coach(x, z, true, sneak, sprint, "Jump!", look);
    }

    public Coach andSneak() {
        return new Coach(x, z, jump, true, sprint, "Sneak!", look);
    }
}
