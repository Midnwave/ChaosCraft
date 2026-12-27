package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The hypnotist's watch swings round you on its chain. While the face is white, never lose sight of it;
 * when it turns red, look anywhere else. Every so often it drops on your head: step out, still watching.
 */
final class PocketWatch extends ReflexHunt {
    private static final float OFF = 5;
    private static final int GAP = 12, FALL = 18;

    private Bone rim, white, redFace, hour, minute, chain;
    private int[] reds, drops;
    private int gold, red, first, end, period;
    private float arc, base, lockX, lockZ, fromX, fromZ;
    private int locked = -100;

    @Override
    protected void build() {
        int times = count("reds");
        gold = span(56, 40);
        red = span(22, 18);
        period = span(stage.option("period-ticks"), 36);
        arc = (float) Math.toRadians(stage.option("arc-degrees"));
        base = (float) Math.atan2(stage.target.facing.x, stage.target.facing.z);
        first = stage.warn();
        reds = new int[times];
        int at = first;
        for (int i = 0; i < times; i++) {
            reds[i] = at + gold + GAP;
            at = reds[i] + red + GAP;
        }
        end = at + gold;
        drops = new int[count("drops")];
        for (int i = 0; i < drops.length; i++) {
            int round = i % (times + 1);
            int goldFrom = round == 0 ? first : reds[round - 1] + red + GAP;
            drops[i] = goldFrom + 6 + (i / (times + 1)) * (FALL + 6);
            if (drops[i] + FALL + 8 > goldFrom + gold) drops[i] = -1000;
        }

        rim = bone();
        wheel(rim, "gold_block", 0, 0, 0, 1.5f, 0.45f);
        box(rim, "gold_block", 0, 1.6f, 0, 0.35f, 0.4f, 0.35f);
        box(rim, "raw_gold_block", 0, 1.95f, 0, 0.7f, 0.22f, 0.35f);
        white = face("smooth_quartz", "black_concrete");
        redFace = face("redstone_block", "gold_block");
        hour = bone();
        box(hour, "black_concrete", 0, 0.32f, 0, 0.16f, 0.65f, 0.05f);
        minute = bone();
        box(minute, "black_concrete", 0, 0.48f, 0, 0.1f, 0.95f, 0.05f);
        chain = bone();
        box(chain, "iron_chain[axis=z]", 0, 0, 0, 0.45f, 0.45f, 1);
    }

    private Bone face(String dial, String marks) {
        Bone b = bone();
        for (int side = -1; side <= 1; side += 2) {
            wheel(b, dial, 0, 0, side * 0.25f, 1.25f, 0.08f);
            for (int i = 0; i < 12; i++) {
                float a = TAU * i / 12;
                box(b, marks, sin(a) * 0.95f, cos(a) * 0.95f, side * 0.31f, 0.12f, 0.12f, 0.04f);
            }
        }
        return b;
    }

    @Override
    public int duration() {
        return end + 16;
    }

    private boolean redAt(int t) {
        for (int at : reds) if (t >= at && t < at + red) return true;
        return false;
    }

    private boolean goldAt(int t) {
        if (t < first || t >= end) return false;
        for (int at : reds) if (t >= at - GAP && t < at + red + GAP) return false;
        return true;
    }

    private float[] swing(int t) {
        float a = base + arc * sin(TAU * (t - first) / period);
        float[] at = polar(a, OFF);
        return new float[]{stage.target.pos.x + at[0], stage.target.pos.z + at[1]};
    }

    /** Where the watch is: x, height, z. */
    private float[] watch(int t) {
        float[] at = swing(t);
        int since = t - locked;
        if (since >= 0 && since < FALL) {
            float go = smooth(since / (FALL * 0.6f));
            float y = since < FALL - 5 ? 2.8f + 3.5f * go : lerp(6.3f, 0.6f, (since - FALL + 5) / 5f);
            return new float[]{lerp(fromX, lockX, go), y, lerp(fromZ, lockZ, go)};
        }
        if (since >= FALL && since < FALL + 8) {
            float back = smooth((since - FALL) / 8f);
            return new float[]{lerp(lockX, at[0], back), lerp(0.6f, 2.8f, back), lerp(lockZ, at[1], back)};
        }
        return new float[]{at[0], 2.8f, at[1]};
    }

    @Override
    protected List<Hit> live(int t) {
        boolean stare = redAt(t), see = goldAt(t);
        if (!stare && !see) return List.of();
        float[] w = watch(t);
        float x = stage.target.pos.x, z = stage.target.pos.z;
        return List.of(stare ? new Hit.Stare(w[0], w[2], x, z, 2) : new Hit.Unseen(w[0], w[2], x, z, 2));
    }

    @Override
    protected void step(int t, Frame f) {
        for (int at : drops) {
            if (t != at) continue;
            float[] w = swing(t);
            fromX = w[0];
            fromZ = w[1];
            lockX = stage.target.pos.x;
            lockZ = stage.target.pos.z;
            locked = t;
            threats.add(new Hit.Circle(lockX, lockZ, 1.6f * big(), -1, 3), t + FALL, 3);
            f.sound("block.chain.break", lockX, 5, lockZ, 4, 0.5f);
        }
        float[] w = watch(t);
        float rise = 8 * (1 - smooth(t / 20f)) + 8 * smooth((t - end) / 14f);
        float facing = bearing(w[0], w[2], stage.target.pos.x, stage.target.pos.z);
        boolean hot = redAt(t);
        put(f, rim, w[0], w[1] + rise, w[2]).rotY(facing);
        Frame.State one = put(f, white, w[0], w[1] + rise, w[2]).rotY(facing);
        Frame.State two = put(f, redFace, w[0], w[1] + rise, w[2]).rotY(facing);
        if (hot) one.hide();
        else two.hide();
        float nx = sin(facing) * 0.36f, nz = cos(facing) * 0.36f;
        put(f, hour, w[0] + nx, w[1] + rise, w[2] + nz).rotY(facing).rotZ(t * 0.04);
        put(f, minute, w[0] + nx * 1.1f, w[1] + rise, w[2] + nz * 1.1f).rotY(facing).rotZ(t * 0.25);
        stretch(f, chain, stage.target.pos.x, 11 + rise, stage.target.pos.z, w[0], w[1] + 2 + rise, w[2]);

        if (t % 10 == 0 && t < end) {
            f.sound("block.note_block.chime", w[0], w[1], w[2], 2, t % 20 == 0 ? 1.0f : 0.75f);
        }
        for (int at : reds) {
            if (t == at - GAP) {
                f.sound("block.lever.click", w[0], w[1], w[2], 5, 0.5f);
                f.sound("block.bell.use", w[0], w[1], w[2], 4, 0.6f);
                f.notice("Look away", 0xFF3030);
            }
            if (t == at + red) f.notice("Eyes on the watch", 0xFFF0C0);
        }
        if (hot && t % 3 == 0) f.dust(0xFF1010, w[0], w[1], w[2], 10, 1.0f, 1.5f);
        if (!hot && t % 6 == 0 && t < end) f.particle("END_ROD", w[0], w[1], w[2], 3, 0.9f);
        if (t == locked + FALL) {
            f.sound("block.anvil.land", lockX, 0.5f, lockZ, 5, 1.2f);
            f.particle("CRIT", lockX, 0.4f, lockZ, 40, 1.0f);
        }
        if (t == 4) f.notice("White face: watch it. Red face: look away", 0xFFF0C0);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < first - 14 || t >= end) return Coach.NONE;
        float[] w = watch(t);
        boolean shun = redAt(t) || redAt(t + 8);
        Coach coach = new Coach(null, null, false, false, false, shun ? "Look away!" : "Keep your eyes on it");
        return shun ? coach.lookingAt(me.pos.x * 2 - w[0], me.pos.z * 2 - w[2]) : coach.lookingAt(w[0], w[2]);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
