package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Four giant masks sit in judgement. Whichever one is accusing you, you must hold its gaze, even while
 * another slams its gavel (jump the shock) and verdicts are stamped down where you stand.
 */
final class JuryOfMasks extends DreamScript {
    private static final float BENCH = 12.5f;
    private static final float YARD = 8.5f;

    private final Bone[] masks = new Bone[4];
    private final Bone[] pillars = new Bone[4];
    private final Bone[] gavels = new Bone[4];
    private final Bone[] halos = new Bone[4];
    private Bone stamp, mark;
    private Bone[] ripple;
    private int charges, first, period;
    private int[] accuser, judge;
    private float[][] verdict;
    private float turned;

    @Override
    protected void build() {
        charges = Math.round(stage.option("charges"));
        first = stage.warn();
        period = holdTicks() + 12 + rest();
        turned = roll(0, TAU);
        accuser = new int[charges];
        judge = new int[charges];
        verdict = new float[charges][];
        for (int i = 0; i < charges; i++) {
            int pick = stage.random.nextInt(4);
            if (i > 0 && pick == accuser[i - 1]) pick = (pick + 1 + stage.random.nextInt(3)) % 4;
            accuser[i] = pick;
            judge[i] = (pick + 1 + stage.random.nextInt(3)) % 4;
        }
        float s = 1.9f * stage.size();
        for (int i = 0; i < 4; i++) {
            pillars[i] = bone();
            Dream.box(pillars[i], "polished_blackstone_bricks", 0, 2.0f, 0.6f, 2.4f, 4.0f, 1.8f);
            Dream.box(pillars[i], "crimson_planks", 0, 4.15f, 0.2f, 3.6f, 0.35f, 2.6f);
            Dream.box(pillars[i], "red_wool", 0, 2.6f, -0.34f, 1.6f, 2.4f, 0.1f);
            Dream.box(pillars[i], "black_concrete", 0, 8.6f, 0.9f, 3.6f, 3.4f, 0.5f);
            masks[i] = bone();
            Dream.mask(masks[i], i % 2 == 0 ? "smooth_quartz" : "bone_block", "black_concrete", s);
            for (int curl = -1; curl <= 1; curl += 2) {
                for (int k = 0; k < 3; k++) {
                    Dream.orb(masks[i], "white_wool", curl * (1.0f * s), 0.7f * s - k * 0.62f * s, 0.1f, 0.3f * s);
                }
            }
            halos[i] = bone();
            Dream.ring(halos[i], "glowstone", 1.5f * s, 20, 0.2f, 0.2f, 0);
            halos[i].parts.forEach(p -> {
                p.center.set(p.center.x, p.center.z, 0.4f);
                p.rot.premul(new org.joml.Quaternionf().rotateX(PI / 2));
            });
            gavels[i] = bone();
            Dream.box(gavels[i], "dark_oak_planks", 0, 0, -1.6f, 0.4f, 0.4f, 3.2f);
            Dream.box(gavels[i], "dark_oak_log", 0, 0, -3.3f, 1.9f, 1.1f, 1.1f);
            Dream.box(gavels[i], "gold_block", 0, 0, -3.3f, 0.3f, 1.2f, 1.2f);
        }
        stamp = bone();
        Dream.box(stamp, "polished_blackstone", 0, 0.3f, 0, 3.0f, 0.6f, 3.0f);
        Dream.box(stamp, "red_concrete", 0, 0.02f, 0, 2.6f, 0.06f, 2.6f);
        Dream.box(stamp, "crimson_stem", 0, 1.6f, 0, 0.9f, 2.0f, 0.9f);
        Dream.orb(stamp, "gold_block", 0, 3.0f, 0, 0.6f);
        mark = bone();
        Dream.ring(mark, "red_stained_glass", 1.8f, 20, 0.18f, 0.08f, 0.1f);
        ripple = wave(30, "dark_oak_planks", "gold_block", 0.5f, 0.5f);
        hold(Fence.circle(0, 0, YARD));
    }

    private int holdTicks() {
        return Math.max(32, ticks(42));
    }

    private int startOf(int i) {
        return first + i * period;
    }

    private float[] bench(int i, float radius) {
        return polar(turned + TAU * i / 4, radius);
    }

    private float waveSpeed() {
        return 0.45f * stage.speed();
    }

    private int gavelAt(int i) {
        return startOf(i) + ticks(8);
    }

    private int verdictAt(int i) {
        return startOf(i) + lead() + 4;
    }

    @Override
    public int duration() {
        return startOf(charges) + lead() + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(4);
        for (int i = 0; i < charges; i++) {
            int into = t - startOf(i);
            if (into >= 0 && into < holdTicks()) {
                float[] at = bench(accuser[i], BENCH);
                hits.add(new Hit.Unseen(at[0], at[1], 0, 0, YARD + 2));
            }
            float radius = 3.5f + (t - gavelAt(i)) * waveSpeed();
            if (t >= gavelAt(i) && radius < BENCH + YARD + 1) {
                float[] from = bench(judge[i], BENCH);
                hits.add(new Hit.Ring(from[0], from[1], radius, 0.45f, 0, 0.55f));
            }
            int since = t - verdictAt(i);
            if (verdict[i] != null && since >= 0 && since < 4) {
                hits.add(new Hit.Circle(verdict[i][0], verdict[i][1], 1.8f, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        int now = 0;
        while (now + 1 < charges && t >= startOf(now + 1)) now++;
        for (int i = 0; i < charges; i++) {
            if (verdict[i] == null && t == verdictAt(i) - lead()) {
                verdict[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
            }
        }
        boolean accusing = t >= startOf(now) && t < startOf(now) + holdTicks();
        int next = now + 1 < charges ? accuser[now + 1] : -1;
        hide(f, ripple);
        for (int i = 0; i < 4; i++) {
            float[] at = bench(i, BENCH);
            float yaw = (float) Math.atan2(at[0], at[1]);
            float sink = -10 * (1 - rise);
            boolean me = accusing && accuser[now] == i || t < startOf(0) && accuser[0] == i && t > 8;
            boolean soon = i == next && t > startOf(now + 1) - 18;
            put(f, pillars[i], at[0], sink, at[1]).rotY(yaw);
            float lean = me ? 0.8f : 0;
            float[] face = bench(i, BENCH - lean);
            put(f, masks[i], face[0], sink + 7.6f, face[1]).rotY(yaw).rotZ(me ? sin(t * 0.3) * 0.05f : 0)
                    .scale(me ? 1.15f : 1);
            Frame.State halo = put(f, halos[i], at[0], sink + 7.6f, at[1]).rotY(yaw);
            if (!me && !(soon && t % 4 < 2)) halo.hide();
            if (me && t % 3 == 0) {
                for (int k = 2; k < 7; k++) {
                    float u = k / 9f;
                    f.dust(0xFFD24A, lerp(face[0], stage.target.pos.x, u), lerp(8.2f, 1.6f, u),
                            lerp(face[1], stage.target.pos.z, u), 1, 0.05f, 1.3f);
                }
            }
            // The gavel rises, hangs and falls
            float swing = 1.1f;
            for (int g = 0; g < charges; g++) {
                int to = gavelAt(g) - t;
                if (judge[g] == i && to > -12 && to < 22) swing = to > 4 ? 1.1f + 0.5f * smooth((22 - to) / 12f)
                        : to > 0 ? 1.6f * to / 4f - 0.3f : -0.3f + 1.4f * smooth(-to / 12f);
            }
            float[] hand = bench(i, BENCH - 0.8f);
            put(f, gavels[i], hand[0], sink + 4.6f, hand[1]).rotY(yaw).rotX(swing);
        }
        int drawn = -1;
        for (int i = 0; i < charges; i++) {
            float radius = 3.5f + (t - gavelAt(i)) * waveSpeed();
            if (t >= gavelAt(i) && radius < BENCH + YARD + 1) {
                drawn = i;
                break;
            }
        }
        if (drawn >= 0) {
            float[] from = bench(judge[drawn], BENCH);
            float back = turned + TAU * judge[drawn] / 4 + PI;
            float radius = 3.5f + (t - gavelAt(drawn)) * waveSpeed();
            arc(f, ripple, from[0], from[1], radius, back - 1.0f, back + 1.0f, 0.28f);
        }
        for (int i = 0; i < charges; i++) {
            float[] from = bench(judge[i], BENCH - 3);
            if (t == gavelAt(i)) {
                f.sound("block.anvil.land", from[0], 3, from[1], 3, 0.8f);
                f.sound("block.wood.break", from[0], 3, from[1], 4, 0.5f);
                f.particle("CLOUD", from[0], 0.4f, from[1], 20, 1);
            }
            if (t == startOf(i)) {
                float[] at = bench(accuser[i], BENCH);
                f.sound("entity.elder_guardian.curse", at[0], 6, at[1], 1.2f, 1.2f);
                f.notice("You stand accused: hold its gaze", 0xFFD24A);
            }
        }
        Frame.State block = f.bone(stamp);
        Frame.State ring = f.bone(mark);
        block.hide();
        ring.hide();
        for (int i = 0; i < charges; i++) {
            if (verdict[i] == null) continue;
            int into = t - verdictAt(i);
            if (into < -lead() || into > 10) continue;
            float x = verdict[i][0], z = verdict[i][1];
            float height = into < -6 ? 8 : into < 0 ? 8 * (-into / 6f) : 0;
            put(f, stamp, x, height, z).visible = true;
            if (into < 0) put(f, mark, x, 0, z).visible = true;
            if (into == 0) {
                f.sound("item.mace.smash_ground", x, 0.5f, z, 3, 0.6f);
                f.particle("CRIT", x, 0.3f, z, 30, 1.6f);
            }
        }
        if (t == 0) f.sound("block.bell.resonate", 0, 5, 0, 3, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
