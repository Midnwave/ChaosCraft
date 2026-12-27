package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A house-sized double key stabbed into the floor turns, a set of teeth at both ends, inside a chained
 * ring. It speeds up as it goes. Jump it; a click means it is about to turn back.
 */
public class GiantKey extends DodgeScript {
    private static final float HUB_Z = 6;
    private static final float LENGTH = 11;
    private static final int REST = 14;
    private static final float NEAR = 3;

    private Bone key, bow, warning;
    private float[] angle;
    private boolean[] live;
    private final java.util.Set<Integer> flips = new java.util.TreeSet<>();

    @Override
    protected void build() {
        float length = length();
        key = bone();
        // Low and narrow enough that one jump clears it, wherever along it you stand
        key.add(Part.box("gold_block", 0, 0.22f, 0, 0.6f, 0.4f, length * 2));
        key.add(Part.box("waxed_cut_copper", 0, 0.45f, 0, 0.3f, 0.06f, length * 2).ghost());
        for (int end = -1; end <= 1; end += 2) {
            for (int i = 0; i < 3; i++) {
                float z = end * (length - 0.6f - i * 1.3f);
                key.add(Part.box("gold_block", end * (0.75f - i * 0.12f), 0.22f, z, 1.0f, 0.4f, 0.7f));
                key.add(Part.box("raw_gold_block", end * (1.35f - i * 0.24f), 0.22f, z, 0.3f, 0.3f, 0.3f)
                        .rotY(Math.PI / 4).ghost());
            }
        }
        bow = bone();
        for (int i = 0; i < 20; i++) {
            double a = 2 * Math.PI * i / 20;
            bow.add(Part.box("gold_block", cos(a) * 1.8f, 2.2f + sin(a) * 1.8f, 0, 0.45f, 0.62f, 0.55f).rotZ(a).ghost());
        }
        bow.add(Part.box("gold_block", 0, 0.5f, 0, 0.8f, 1.6f, 0.8f).ghost());
        for (Part part : Shapes.orb("redstone_block", 0.55f)) {
            part.center.set(0, 2.2f, 0);
            bow.add(part.ghost());
        }
        warning = bone().addAll(Shapes.ring("red_concrete", 2.4f, 24, 0.3f, 0.12f, 0.08f));
        warning.parts.forEach(Part::ghost);
        rail(fence(0));

        // Work out the whole turn up front, so the coach can see a reversal coming
        // A slow key would sit on you longer than a jump lasts, so it never turns much slower than this
        float step = 0.055f * Math.max(1, stage.speed());
        int warn = stage.warn();
        angle = new float[duration() + 8];
        live = new boolean[angle.length];
        float direction = stage.random.nextBoolean() ? 1 : -1;
        float current = (float) Math.PI - direction * 2.0f;
        int flip = warn + 40 + stage.random.nextInt(16);
        int resting = 0;
        for (int t = 0; t < angle.length; t++) {
            if (t == flip && flips.size() < Math.round(stage.option("reversals"))) {
                direction = -direction;
                flips.add(t);
                // It stops for a moment before coming back, so a reversal never catches a jump
                resting = REST;
                flip = t + 36 + stage.random.nextInt(22);
            }
            angle[t] = current;
            live[t] = t >= warn && resting == 0;
            if (resting > 0) resting--;
            else if (t >= warn) current += direction * step * (1 + 0.45f * clamp01((t - warn) / (float) active()));
        }
    }

    private float length() {
        return LENGTH * stage.size();
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, HUB_Z, NEAR, length() - 0.4f);
    }

    private int active() {
        return Math.round(stage.option("active-ticks"));
    }

    @Override
    public int duration() {
        return stage.warn() + active() + 8;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float drop = clamp01(t / (warn * 0.5f));
        float y = 12 * (1 - drop * drop);
        Frame.State shaft = f.bone(key).at(0, y, HUB_Z).rotY(angle[t]);
        if (live[t] && t < warn + active()) shaft.danger();
        f.bone(bow).at(0, y, HUB_Z).rotY(angle[t]);

        boolean clicking = false;
        for (int flip : flips) if (t >= flip - 14 && t < flip + REST) clicking = true;
        f.bone(warning).at(0, 0, HUB_Z).scale(clicking && t % 6 < 3 ? 1f : 0);
        for (int flip : flips) {
            if (t == flip - 14 || t == flip - 7) f.sound("block.lever.click", 0, 1, HUB_Z, 3f, 0.6f);
            if (t == flip) f.sound("block.iron_door.close", 0, 1, HUB_Z, 3f, 0.6f);
        }
        if (t == (int) (warn * 0.5f)) {
            f.sound("item.mace.smash_ground", 0, 0, HUB_Z, 3f, 0.7f);
            f.particle("EXPLOSION", 0, 0.5f, HUB_Z, 2, 1f);
        }
        if (t >= warn && t % 2 == 0) {
            float reach = length() - 1;
            f.particle("CRIT", sin(angle[t]) * reach, 0.2f, HUB_Z + cos(angle[t]) * reach, 5, 0.5f);
            f.particle("CRIT", -sin(angle[t]) * reach, 0.2f, HUB_Z - cos(angle[t]) * reach, 5, 0.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int ahead = 1; ahead <= 3; ahead++) {
            int at = Math.min(angle.length - 1, t + ahead);
            if (live[at] && underKey(me, angle[at])) return Coach.jumpNow();
        }
        return new Coach(null, null, false, false, false, "Jump the key");
    }

    /** Whether the shaft or a tooth would be where this player stands. The two ends mirror each other. */
    private boolean underKey(Actor me, float turned) {
        float dx = me.pos.x;
        float dz = me.pos.z - HUB_Z;
        float along = dx * sin(turned) + dz * cos(turned);
        float aside = dx * cos(turned) - dz * sin(turned);
        if (along < 0) {
            along = -along;
            aside = -aside;
        }
        float length = length();
        float body = 0.35f;
        if (Math.abs(aside) <= 0.3f + body && along <= length + body) return true;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(aside - (0.75f - i * 0.12f)) <= 0.5f + body
                    && Math.abs(along - (length - 0.6f - i * 1.3f)) <= 0.35f + body) return true;
        }
        return false;
    }
}
