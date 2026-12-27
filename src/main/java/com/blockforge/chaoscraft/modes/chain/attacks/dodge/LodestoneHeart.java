package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A great lodestone takes hold of your shackles. It drags you toward its spikes, then throws you out at
 * the spikes round the rim. Lean against it, whichever way it goes, and hop the arm that circles it.
 */
public class LodestoneHeart extends DodgeScript {
    private static final int PHASE = 64;
    private static final int TURNING = 14;

    private Bone heart, rim, arm, field;
    private float cx, cz, core, edge, hold;
    private int phases, first, way;
    private double offset;

    @Override
    protected void build() {
        float size = stage.size();
        core = 1.9f * size;
        edge = 7.6f * size;
        hold = 4.6f * size;
        phases = Math.round(stage.option("swaps"));
        first = stage.random.nextBoolean() ? 1 : -1;
        way = stage.random.nextBoolean() ? 1 : -1;
        offset = stage.random.nextDouble() * Math.PI * 2;

        heart = bone();
        IronWorks.box(heart, "netherite_block", 0, 0.3f, 0, core * 1.3f, 0.6f, core * 1.3f);
        IronWorks.box(heart, "lodestone", 0, 1.6f, 0, 1.6f * size, 1.6f * size, 1.6f * size).rotY(Math.PI / 4);
        IronWorks.box(heart, "lodestone", 0, 3.0f, 0, 1.0f * size, 1.0f * size, 1.0f * size).rotZ(Math.PI / 4);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            float y = 0.9f + (i % 4) * 0.55f;
            IronWorks.box(heart, "iron_block", sin(a) * 1.3f * size, y, cos(a) * 1.3f * size, 0.45f, 0.18f, 0.3f)
                    .rotY(a).rotZ(i * 0.7);
            IronWorks.stake(heart, sin(a) * (core - 0.25f), cos(a) * (core - 0.25f), 1.6f);
        }
        rim = bone();
        int spikes = 36;
        for (int i = 0; i < spikes; i++) {
            double a = Math.PI * 2 * i / spikes;
            IronWorks.stake(rim, sin(a) * (edge + 0.35f), cos(a) * (edge + 0.35f), i % 2 == 0 ? 2.2f : 1.5f);
        }
        arm = bone();
        float length = edge - core;
        IronWorks.box(arm, "waxed_copper_block", 0, 0, core + length / 2, 0.3f, 0.45f, length);
        for (float z = core + 0.5f; z < edge; z += 1.2f) {
            IronWorks.box(arm, "waxed_cut_copper", 0, 0, z, 0.5f, 0.55f, 0.4f);
        }
        field = bone();
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            IronWorks.box(field, "blue_stained_glass", sin(a) * hold, 0.05f, cos(a) * hold, 0.25f, 0.07f, 0.9f).rotY(a);
        }
    }

    private int polarity(int phase) {
        return phase % 2 == 0 ? first : -first;
    }

    private int startOf(int phase) {
        return stage.warn() + phase * PHASE;
    }

    private float force() {
        return Math.min(0.16f, stage.option("pull") * (0.5f + 0.5f * stage.speed()));
    }

    private double armAngle(int t) {
        return offset + way * 0.04 * stage.speed() * Math.max(0, t - stage.warn() - 16);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(cx, cz, edge + 0.1f);
    }

    @Override
    public int duration() {
        return startOf(phases) + 14;
    }

    @Override
    protected void frame(int t, Frame f) {
        if (t == 0) {
            cx = stage.target.pos.x;
            cz = stage.target.pos.z + 4.6f * stage.size();
        }
        int warn = stage.warn();
        float rise = smooth(t / (warn * 0.7f));
        boolean live = t >= warn && t < startOf(phases);
        int phase = Math.max(0, Math.min(phases - 1, (t - warn) / PHASE));
        int tick = t - startOf(phase);
        int sign = polarity(phase);
        boolean turning = live && tick < TURNING && phase > 0;

        f.bone(heart).at(cx, -5 * (1 - rise), cz).rotY(live ? sign * tick * 0.02 : 0);
        f.bone(rim).at(cx, -2.6f * (1 - rise), cz);
        f.bone(field).at(cx, 0, cz).rotY(t * 0.02).scale(1 + (live ? sign * 0.04f * sin(t * 0.5) : 0));
        double a = armAngle(t);
        float lower = smooth((t - warn) / 16f);
        f.bone(arm).at(cx, lerp(4, 0.28f, lower), cz).rotY(a);

        if (live) {
            f.hit(new Hit.Circle(cx, cz, core, 0, 3));
            f.hit(Hit.outside(cx, cz, edge, 0, 3));
            if (t >= warn + 16) {
                f.hit(new Hit.Lane(cx + sin(a) * core, cz + cos(a) * core, cx + sin(a) * edge, cz + cos(a) * edge,
                        0.3f, 0, 0.55f));
            }
            if (!turning) {
                for (Actor actor : stage.actors) {
                    float dx = actor.pos.x - cx;
                    float dz = actor.pos.z - cz;
                    float distance = (float) Math.hypot(dx, dz);
                    if (distance < 0.2f || distance > edge + 1) continue;
                    // Positive pulls in, negative throws out
                    float speed = -sign * force() / distance;
                    f.push(actor.pos.x, actor.pos.z, 0.4f, dx * speed, 0, dz * speed);
                }
            }
            if (t % 2 == 0) {
                for (int i = 0; i < 6; i++) {
                    double s = Math.PI * 2 * i / 6 + t * 0.03;
                    float flow = (t % 20) / 20f;
                    float r = sign > 0 ? lerp(edge, core, flow) : lerp(core, edge, flow);
                    f.dust(sign > 0 ? 0xFF3333 : 0x4488FF, cx + sin(s) * r, 0.5f, cz + cos(s) * r, 2, 0.15f, 1.2f);
                }
            }
        }
        if (t == 0) f.sound("block.conduit.activate", cx, 3, cz, 3f, 0.6f);
        if (t == warn - 16) f.notice("Lean against the pull, hop the arm", 0xFFA030);
        if (t < startOf(phases) && t >= warn - 16 && (t - warn + PHASE) % PHASE == 0) {
            int next = polarity(Math.max(0, (t - warn) / PHASE));
            f.sound(next > 0 ? "block.respawn_anchor.charge" : "block.respawn_anchor.deplete", cx, 2, cz, 3f, 0.8f);
        }
        if (live && tick == PHASE - 14 && phase + 1 < phases) {
            f.notice(sign > 0 ? "It is about to THROW you out" : "It is about to DRAG you in", 0x4488FF);
            f.sound("block.bell.resonate", cx, 3, cz, 3f, 1.2f);
        }
        if (live && t % 14 == 0) f.sound("block.lodestone.hit", cx, 2, cz, 3f, sign > 0 ? 0.6f : 1.4f);
        if (t == startOf(phases)) f.sound("block.beacon.deactivate", cx, 2, cz, 3f, 0.7f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    private boolean swept(int t, float x, float z) {
        if (t < stage.warn() + 16 || t >= startOf(phases)) return false;
        double a = armAngle(t);
        return fromLine(x, z, cx + sin(a) * core, cz + cos(a) * core, cx + sin(a) * edge, cz + cos(a) * edge) <= 0.47f;
    }

    @Override
    public Coach coach(int t, Actor me) {
        double mine = Math.atan2(me.pos.x - cx, me.pos.z - cz);
        float x = cx + sin(mine) * hold;
        float z = cz + cos(mine) * hold;
        Coach go = Coach.run(x, z, "Stay on the blue ring, hop the arm");
        if (me.air <= 0.001f && !swept(t, x, z) && (swept(t + 1, x, z) || swept(t + 2, x, z))) return go.andJump();
        return go;
    }
}
