package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Two of the jailer's shadows stalk a chained-off yard. They cannot move while you are looking at them,
 * except when the lights gutter. Watch one, keep walking away from the other.
 */
public class WalkingShadow extends DodgeScript {
    private static final int SHADOWS = 2;
    private static final int ACTIVE = 240;
    private static final int FLICKER = 70;
    private static final int WIND = 12;
    private static final double SEEN = Math.toRadians(55);

    private final Bone[] bodies = new Bone[SHADOWS];
    private final Bone[] arms = new Bone[SHADOWS];
    private final Bone[] marks = new Bone[SHADOWS];
    private final float[][] at = new float[SHADOWS][2];
    private final int[] wind = new int[SHADOWS];
    private final int[] born = new int[SHADOWS];
    private boolean spawned;

    @Override
    protected void build() {
        float size = stage.size();
        for (int i = 0; i < SHADOWS; i++) {
            Bone body = bone();
            body.add(Part.box("black_concrete", -0.22f, 0.55f, 0, 0.3f, 1.1f, 0.3f).ghost());
            body.add(Part.box("black_concrete", 0.22f, 0.55f, 0, 0.3f, 1.1f, 0.3f).ghost());
            body.add(Part.box("black_concrete", 0, 1.65f, 0, 0.85f, 1.15f, 0.5f).ghost());
            body.add(Part.box("black_stained_glass", 0, 1.3f, -0.1f, 1.2f, 1.9f, 0.7f).ghost());
            body.add(Part.box("black_concrete", 0, 2.55f, 0, 0.6f, 0.6f, 0.6f).glow(0x6622AA).ghost());
            body.add(Part.box("redstone_block", -0.14f, 2.6f, 0.31f, 0.12f, 0.08f, 0.04f).ghost());
            body.add(Part.box("redstone_block", 0.14f, 2.6f, 0.31f, 0.12f, 0.08f, 0.04f).ghost());
            bodies[i] = body;
            arms[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                arms[i].add(Part.box("black_concrete", side * 0.58f, -0.55f, 0, 0.22f, 1.25f, 0.22f).ghost());
                arms[i].add(Part.box("iron_chain[axis=y]", side * 0.58f, -1.35f, 0, 0.4f, 0.5f, 0.4f).ghost());
            }
            marks[i] = bone();
            for (Part part : Shapes.ring("red_concrete", 2.2f * size, 20, 0.16f, 0.08f, 0.1f)) marks[i].add(part.ghost());
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8.5f);
    }

    @Override
    public int duration() {
        return stage.warn() + ACTIVE + 10;
    }

    /** Puts a shadow behind the target's back, a good way off. */
    private void place(int i, int t) {
        Actor prey = stage.target;
        double back = Math.atan2(prey.facing.x, prey.facing.z) + Math.PI;
        double swing = (i == 0 ? 1 : -1) * Math.toRadians(20 + stage.random.nextFloat() * 40);
        at[i][0] = prey.pos.x + sin(back + swing) * 8;
        at[i][1] = prey.pos.z + cos(back + swing) * 8;
        wind[i] = 0;
        born[i] = t;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        Actor prey = stage.target;
        if (!spawned) {
            for (int i = 0; i < SHADOWS; i++) place(i, t);
            spawned = true;
        }
        boolean live = t >= warn && t < warn + ACTIVE;
        int beat = live ? (t - warn) % FLICKER : -1;
        float step = 0.12f * Math.min(1.45f, stage.speed());

        for (int i = 0; i < SHADOWS; i++) {
            float dx = prey.pos.x - at[i][0];
            float dz = prey.pos.z - at[i][1];
            float distance = Math.max(0.001f, (float) Math.hypot(dx, dz));
            boolean seen = prey.looksAt(at[i][0], at[i][1], SEEN);
            boolean formed = t - born[i] >= 10;

            if (live && formed && beat == FLICKER - 12 && distance > 3.2f) {
                // The light is gone: they cover ground whether watched or not
                float lunge = Math.min(2.5f, distance - 2.8f);
                at[i][0] += dx / distance * lunge;
                at[i][1] += dz / distance * lunge;
                f.particle("SQUID_INK", at[i][0], 1.2f, at[i][1], 30, 0.6f);
                f.sound("entity.vex.charge", at[i][0], 1.5f, at[i][1], 3f, 0.5f);
            } else if (live && formed && !seen) {
                if (distance > 1.4f) {
                    at[i][0] += dx / distance * Math.min(step, distance - 1.3f);
                    at[i][1] += dz / distance * Math.min(step, distance - 1.3f);
                    wind[i] = 0;
                } else {
                    if (wind[i] == 0) f.sound("entity.warden.heartbeat", at[i][0], 1.5f, at[i][1], 3f, 1.2f);
                    wind[i]++;
                }
            } else {
                wind[i] = 0;
            }

            boolean struck = wind[i] >= WIND;
            float appear = smooth((t - born[i]) / 10f) * (t >= warn + ACTIVE ? 0 : 1);
            double face = Math.atan2(prey.pos.x - at[i][0], prey.pos.z - at[i][1]);
            float size = stage.size() * appear;
            f.bone(bodies[i]).at(at[i][0], 0, at[i][1]).rotY(face).scale(size);
            float raise = wind[i] > 0 ? smooth(wind[i] / (float) WIND) * 2.6f : (!seen && live ? 0.5f : 0.1f);
            f.bone(arms[i]).at(at[i][0], 2.15f * size, at[i][1]).rotY(face).rotX(-raise).scale(size);
            Frame.State mark = f.bone(marks[i]).at(at[i][0], 0, at[i][1]);
            if (wind[i] == 0) mark.hide();
            if (live && t % 6 == 0) f.particle("SMOKE", at[i][0], 0.3f, at[i][1], 6, 0.4f);

            if (struck) {
                f.hit(new Hit.Circle(at[i][0], at[i][1], 2.2f * stage.size(), 0, 3));
                f.particle("SWEEP_ATTACK", at[i][0], 1.2f, at[i][1], 6, 1.4f);
                f.sound("entity.player.attack.sweep", at[i][0], 1, at[i][1], 3f, 0.5f);
                place(i, t);
            }
        }

        if (t == 0) f.sound("entity.enderman.stare", 0, 2, 0, 2f, 0.5f);
        if (t == warn) f.notice("They move when you look away", 0xB15CFF);
        if (beat == FLICKER - 24) {
            f.notice("The lights gutter...", 0xB15CFF);
            f.sound("block.lantern.hit", 0, 3, 0, 3f, 0.5f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (!spawned) return Coach.NONE;
        int watch = me.distanceXZ(at[0][0], at[0][1]) <= me.distanceXZ(at[1][0], at[1][1]) ? 0 : 1;
        int other = 1 - watch;
        if (t < stage.warn()) return Coach.NONE.lookingAt(at[watch][0], at[watch][1]);
        // Circle the yard, away from the one nobody is watching
        double mine = Math.atan2(me.pos.x, me.pos.z);
        double theirs = Math.atan2(at[other][0], at[other][1]);
        double way = wrap(mine - theirs) >= 0 ? 1 : -1;
        double next = mine + way * 0.3;
        return Coach.go(sin(next) * 6, cos(next) * 6, "Watch one shadow, walk away from the other")
                .lookingAt(at[watch][0], at[watch][1]);
    }
}
