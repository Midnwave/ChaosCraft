package com.blockforge.chaoscraft.api.rig;

/**
 * The right way to dodge at one moment. Used by the tests (to prove every attack can be beaten),
 * by the browser preview (the little figure follows it) and by coaching presets (shown as tips).
 *
 * @param look   where to keep the eyes, {x, z}; null means the way they walk
 * @param strike the id of a target to punch, or null
 */
public record Coach(Float x, Float z, boolean jump, boolean sneak, boolean sprint, String tip, float[] look,
                    String strike) {
    public static final Coach NONE = new Coach(null, null, false, false, false, "");

    public Coach(Float x, Float z, boolean jump, boolean sneak, boolean sprint, String tip) {
        this(x, z, jump, sneak, sprint, tip, null, null);
    }

    /** The same advice, while keeping your eyes on a spot. */
    public Coach lookingAt(float atX, float atZ) {
        return new Coach(x, z, jump, sneak, sprint, tip, new float[]{atX, atZ}, strike);
    }

    /** The same advice, punching a target on the way. */
    public Coach striking(String target) {
        return new Coach(x, z, jump, sneak, sprint, tip, look, target);
    }

    public Coach saying(String text) {
        return new Coach(x, z, jump, sneak, sprint, text, look, strike);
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
        return new Coach(x, z, true, sneak, sprint, "Jump!", look, strike);
    }

    public Coach andSneak() {
        return new Coach(x, z, jump, true, sprint, "Sneak!", look, strike);
    }
}
