package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Three rings of light overlap on the floor and a sign above states the rule: 1 (stand in exactly one
 * ring), 2 (stand where two overlap) or 0 (stand in none). Everyone who breaks the rule is deleted.
 */
public class LogicGate extends DodgeScript {
    private static final float YARD = 9;

    private final Bone[] rings = new Bone[3];
    private final Bone[] signs = new Bone[3];
    private Bone border;
    private final float[][] centre = new float[3][2];
    private int rounds, think, need;
    private float radius;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        think = Math.max(stage.warn() + 10, Math.round(stage.option("think-ticks") / stage.speed()));
        radius = 3.3f * Math.max(0.85f, Math.min(1.2f, stage.size()));
        String[] blocks = {"magenta_concrete", "cyan_concrete", "white_concrete"};
        for (int i = 0; i < 3; i++) {
            rings[i] = bone();
            Glitch.hoop(rings[i], blocks[i], radius, 28, 0.2f, 0.07f);
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + i * 0.5;
                rings[i].add(Glitch.box(blocks[i], sin(a) * radius, 0.6f, cos(a) * radius, 0.16f, 1.2f, 0.16f));
            }
        }
        // The rule, written in blocks: two bars, one bar or a nought
        for (int n = 0; n < 3; n++) {
            signs[n] = bone();
            signs[n].add(Glitch.box("black_concrete", 0, 0, 0, 3.2f, 3.2f, 0.2f));
            Glitch.wire(signs[n], "purpur_block", 0, 0, 0, 3.2f, 3.2f, 0.25f, 0.18f);
            for (int side = -1; side <= 1; side += 2) {
                float z = side * 0.18f;
                if (n == 0) {
                    for (int e = -1; e <= 1; e += 2) {
                        signs[n].add(Glitch.box("sea_lantern", e * 0.7f, 0, z, 0.35f, 2.2f, 0.15f));
                        signs[n].add(Glitch.box("sea_lantern", 0, e * 1.0f, z, 1.4f, 0.35f, 0.15f));
                    }
                } else if (n == 1) {
                    signs[n].add(Glitch.box("sea_lantern", 0, 0, z, 0.45f, 2.3f, 0.15f));
                } else {
                    signs[n].add(Glitch.box("sea_lantern", -0.55f, 0, z, 0.45f, 2.3f, 0.15f));
                    signs[n].add(Glitch.box("sea_lantern", 0.55f, 0, z, 0.45f, 2.3f, 0.15f));
                }
            }
        }
        border = bone();
        Glitch.border(border, fence(0));
        boundary(border);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int period() {
        return think + 14;
    }

    @Override
    public int duration() {
        return 6 + rounds * period() + 6;
    }

    private int inside(float x, float z) {
        int n = 0;
        for (float[] c : centre) {
            if (Math.hypot(x - c[0], z - c[1]) <= radius) n++;
        }
        return n;
    }

    private boolean safe(float x, float z, int rule, float margin) {
        if (Math.hypot(x, z) > YARD - 0.3f) return false;
        if (inside(x, z) != rule) return false;
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * 2 * k / 8;
            if (inside(x + sin(a) * margin, z + cos(a) * margin) != rule) return false;
        }
        return true;
    }

    /** New circles, and a rule that the spot you are on breaks but a near one keeps. */
    private void deal() {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        for (int attempt = 0; attempt < 60; attempt++) {
            float mx = Math.max(-2, Math.min(2, px)) + (stage.random.nextFloat() - 0.5f) * 2;
            float mz = Math.max(-2, Math.min(2, pz)) + (stage.random.nextFloat() - 0.5f) * 2;
            double turn = stage.random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < 3; i++) {
                float away = 2.0f + stage.random.nextFloat() * 0.8f;
                centre[i][0] = mx + sin(turn + i * 2.094) * away;
                centre[i][1] = mz + cos(turn + i * 2.094) * away;
            }
            need = stage.random.nextInt(3);
            if (inside(px, pz) == need) continue;
            for (float r = 0.6f; r <= 4.8f; r += 0.4f) {
                for (int k = 0; k < 24; k++) {
                    double a = Math.PI * 2 * k / 24;
                    if (safe(px + sin(a) * r, pz + cos(a) * r, need, 0.45f)) return;
                }
            }
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        Glitch.pose(f, border).at(0, -1.6f * (1 - smooth(t / 10f)), 0);
        for (Bone s : signs) f.bone(s).hide();
        int since = t - 6;
        boolean on = since >= 0 && since / period() < rounds;
        if (!on) {
            for (Bone r : rings) f.bone(r).hide();
            return;
        }
        int into = since % period();
        if (into == 0) {
            deal();
            f.sound("block.note_block.bit", 0, 3, 0, 3f, need == 0 ? 0.5f : need == 1 ? 1f : 1.6f);
            f.sound("block.conduit.activate", 0, 3, 0, 1.5f, 1.4f);
            f.notice(need == 0 ? "RULE 0: IN NO RING" : need == 1 ? "RULE 1: IN ONE RING" : "RULE 2: IN TWO RINGS",
                    Glitch.CYAN);
        }
        for (int i = 0; i < 3; i++) {
            float grow = smooth(into / 8f) * (into > think + 5 ? 1 - smooth((into - think - 5) / 8f) : 1);
            Glitch.pose(f, rings[i]).at(centre[i][0], into >= think && into < think + 3 ? 0.4f : 0, centre[i][1])
                    .scale(grow, 1, grow);
            if (into % 4 == 0 && into < think) {
                f.warn(new Hit.Circle(centre[i][0], centre[i][1], radius, 0, 1), Glitch.PURPLE);
            }
        }
        Glitch.pose(f, signs[need]).at(0, 6 + 0.2f * sin(t * 0.1), 0).rotY(t * 0.06);
        if (into == think) {
            for (Actor actor : stage.actors) {
                if (inside(actor.pos.x, actor.pos.z) != need) {
                    f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.01f, 0, 3));
                }
            }
            f.sound("entity.warden.sonic_boom", 0, 1, 0, 2f, 1.5f);
        }
        if (into >= think && into < think + 4) {
            for (int i = 0; i < 60; i++) {
                float x = (stage.random.nextFloat() - 0.5f) * 16, z = (stage.random.nextFloat() - 0.5f) * 16;
                if (Math.hypot(x, z) < YARD && inside(x, z) != need) f.particle("WITCH", x, 0.5f, z, 3, 0.3f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - 6;
        if (since < 0 || since / period() >= rounds || since % period() > think) return Coach.NONE;
        float[] to = nearest(me, (x, z) -> safe(x, z, need, 0.42f), 12);
        return to == null ? Coach.NONE : Coach.run(to[0], to[1], "Read the sign: how many rings?");
    }
}
