package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Two iron faces hang about the yard. When the red-eyed gaoler glares, turn your back on it; when the gold
 * judge calls, face it. Sometimes both at once, and coals drop on you between calls.
 */
public class IronMasks extends Reflex {
    private static final float ORBIT = 8.5f;
    private static final int RED = 0, GOLD = 1, BOTH = 2, TELL = 16;

    private int open, coalFall, gap;
    private int[] call, kind;
    private float[] red, gold;
    private float[][] coals;
    private Bone redFace, goldFace, redEyes, goldEyes, redDim, goldDim, coal;

    @Override
    protected void build() {
        int calls = Math.round(stage.option("calls"));
        open = beat(stage.option("open-ticks"), 16);
        coalFall = beat(18, 16);
        gap = open + beat(30, coalFall + 10);
        call = new int[calls];
        kind = new int[calls];
        red = new float[calls];
        gold = new float[calls];
        coals = new float[calls][];
        double turn = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < calls; i++) {
            call[i] = stage.warn() + TELL + i * gap;
            kind[i] = i == 0 ? stage.random.nextInt(2) : i == 1 ? 1 - Math.min(1, kind[0]) : stage.random.nextInt(3);
            turn += 1.5 + stage.random.nextDouble() * 3.2;
            red[i] = (float) turn;
            gold[i] = (float) (turn + Math.PI + (stage.random.nextDouble() - 0.5) * 1.2);
        }
        redFace = face("polished_blackstone", "netherite_block", true);
        goldFace = face("cut_copper", "gold_block", false);
        redEyes = eyes("redstone_block", 0xFF2020);
        goldEyes = eyes("gold_block", 0xFFD030);
        redDim = eyes("black_concrete", -1);
        goldDim = eyes("black_concrete", -1);
        coal = bone();
        Gear.orb(coal, "magma_block", 0, 0, 0, 0.55f);
        Gear.orb(coal, "blackstone", 0.2f, 0.25f, 0.1f, 0.35f);
        rail(fence(0));
    }

    /** A great iron face looking along +z: the gaoler wears spikes, the judge a wig. */
    private Bone face(String skin, String trim, boolean gaoler) {
        Bone face = bone();
        float s = clampSize(0.8f, 1.3f);
        Gear.box(face, skin, 0, 0, 0, 2.2f * s, 2.8f * s, 0.4f);
        Gear.box(face, skin, 0, -1.55f * s, 0, 1.4f * s, 0.5f * s, 0.4f);
        Gear.box(face, trim, 0, 0.82f * s, 0.25f, 2.3f * s, 0.3f * s, 0.2f);
        Gear.box(face, trim, 0, 0.0f, 0.3f, 0.35f * s, 0.9f * s, 0.3f);
        for (int i = -2; i <= 2; i++) {
            Gear.box(face, trim, i * 0.3f * s, -0.9f * s, 0.24f, 0.12f * s, 0.6f * s, 0.12f);
        }
        Gear.box(face, trim, 0, -0.65f * s, 0.24f, 1.6f * s, 0.12f * s, 0.14f);
        if (gaoler) {
            for (int i = -2; i <= 2; i++) {
                Gear.box(face, "iron_block", i * 0.48f * s, 1.65f * s, 0, 0.26f * s, 0.7f * s, 0.26f).rotZ(-i * 0.2f);
            }
        } else {
            for (int x = -1; x <= 1; x += 2) {
                for (int k = 0; k < 4; k++) {
                    Gear.box(face, "white_wool", x * 1.3f * s, (1.0f - k * 0.62f) * s, 0, 0.6f * s, 0.55f * s, 0.55f);
                }
            }
            Gear.box(face, "white_wool", 0, 1.6f * s, 0, 2.6f * s, 0.5f * s, 0.55f);
        }
        Gear.chain(face, 0, 1.5f * s, -0.1f, 0, 6, -0.1f, 0.24f);
        return face;
    }

    private Bone eyes(String block, int glow) {
        Bone eyes = bone();
        float s = clampSize(0.8f, 1.3f);
        for (int x = -1; x <= 1; x += 2) {
            Gear.box(eyes, block, x * 0.55f * s, 0.38f * s, 0.24f, 0.55f * s, 0.36f * s, 0.12f).glow(glow);
        }
        return eyes;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 6);
    }

    @Override
    public int duration() {
        return call[call.length - 1] + open + 14;
    }

    private boolean redLit(int i) {
        return kind[i] != GOLD;
    }

    private boolean goldLit(int i) {
        return kind[i] != RED;
    }

    private float[] place(float angle) {
        return new float[]{sin(angle) * ORBIT, cos(angle) * ORBIT};
    }

    private int drop(int i) {
        return call[i] + open + 2;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < call.length; i++) {
            if (t >= call[i] && t < call[i] + open) {
                if (redLit(i)) {
                    float[] p = place(red[i]);
                    hits.add(new Hit.Stare(p[0], p[1], 0, 0, 14));
                }
                if (goldLit(i)) {
                    float[] p = place(gold[i]);
                    hits.add(new Hit.Unseen(p[0], p[1], 0, 0, 14));
                }
            }
            int land = drop(i) + coalFall;
            if (coals[i] != null && t >= land && t < land + 2) {
                hits.add(new Hit.Circle(coals[i][0], coals[i][1], 1.1f, 0, 2.5f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 20f);
        int i = 0;
        while (i < call.length - 1 && t >= call[i] + open + 6) i++;
        // Each face swings round to its next place before it lights
        float u = smooth((t - (call[i] - TELL - 8)) / 10f);
        float fromRed = i == 0 ? red[0] + 0.6f : red[i - 1];
        float fromGold = i == 0 ? gold[0] + 0.6f : gold[i - 1];
        hang(t, f, redFace, redEyes, redDim, fromRed + wrap(red[i] - fromRed) * u,
                redLit(i) ? call[i] : -1000, rise, 0xFF2020);
        hang(t, f, goldFace, goldEyes, goldDim, fromGold + wrap(gold[i] - fromGold) * u,
                goldLit(i) ? call[i] : -1000, rise, 0xFFD030);
        for (int k = 0; k < call.length; k++) {
            if (t == call[k] - TELL) {
                String text = kind[k] == RED ? "Red eyes: LOOK AWAY" : kind[k] == GOLD ? "Gold eyes: FACE IT"
                        : "Face the gold, back to the red";
                f.notice(text, kind[k] == RED ? 0xFF3030 : 0xFFD030);
                f.sound("block.iron_trapdoor.open", 0, 2, 0, 2.5f, 0.6f);
            }
            if (t == call[k]) {
                if (redLit(k)) f.sound("entity.enderman.stare", place(red[k])[0], 3, place(red[k])[1], 3f, 1.3f);
                if (goldLit(k)) f.sound("block.bell.use", place(gold[k])[0], 3, place(gold[k])[1], 3f, 1.0f);
            }
            if (t == drop(k)) {
                coals[k] = ahead(coalFall);
                replan();
            }
            if (coals[k] == null) continue;
            int land = drop(k) + coalFall;
            if (t >= drop(k) && t < land + 2) {
                float v = clamp01((t - drop(k)) / (float) coalFall);
                put(f, coal, coals[k][0], 0.3f + 9 * (1 - v * v), coals[k][1]).rotY(t * 0.2).rotX(t * 0.13);
                f.particle("FLAME", coals[k][0], 0.6f + 9 * (1 - v * v), coals[k][1], 3, 0.2f);
                if (t < land) mark(f, t, new Hit.Circle(coals[k][0], coals[k][1], 1.1f, 0, 2.5f), 0xFF8800);
            }
            if (t == land) {
                f.sound("entity.generic.extinguish_fire", coals[k][0], 0.3f, coals[k][1], 2f, 0.8f);
                f.particle("LAVA", coals[k][0], 0.3f, coals[k][1], 12, 0.5f);
            }
        }
    }

    private void hang(int t, Frame f, Bone face, Bone lit, Bone dim, float angle, int at, float rise, int colour) {
        float[] p = place(angle);
        float y = 3.0f + 0.2f * sin(t * 0.09 + angle) + 9 * (1 - rise);
        double yaw = angle + Math.PI;
        put(f, face, p[0], y, p[1]).rotY(yaw);
        boolean tell = t >= at - TELL && t < at;
        boolean on = t >= at && t < at + open;
        if (on || tell && t % 6 < 3) {
            put(f, lit, p[0], y, p[1]).rotY(yaw);
            if (t % 4 == 0) f.dust(colour, p[0] * 0.9f, y + 0.4f, p[1] * 0.9f, 10, 0.8f, 1.4f);
        } else {
            put(f, dim, p[0], y, p[1]).rotY(yaw);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = Coach.NONE;
        for (int i = 0; i < coals.length; i++) {
            if (coals[i] == null || t >= drop(i) + coalFall + 2) continue;
            float cx = coals[i][0], cz = coals[i][1];
            if (me.distanceXZ(cx, cz) >= 1.55f) continue;
            float[] spot = nearest(me, (x, z) -> Math.hypot(x - cx, z - cz) >= 1.6f && Math.hypot(x, z) < 5.8f, 5);
            if (spot != null) coach = Coach.run(spot[0], spot[1], "Out from under the coal");
        }
        for (int i = 0; i < call.length; i++) {
            if (t + 8 < call[i] || t >= call[i] + open) continue;
            if (goldLit(i)) {
                float[] p = place(gold[i]);
                return coach.lookingAt(p[0], p[1]).saying("Face the gold mask");
            }
            float[] p = place(red[i]);
            return coach.lookingAt(me.pos.x * 2 - p[0], me.pos.z * 2 - p[1]).saying("Turn your back on the red one");
        }
        return coach;
    }
}
