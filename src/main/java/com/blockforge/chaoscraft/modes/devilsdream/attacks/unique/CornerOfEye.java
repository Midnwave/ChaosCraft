package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Little lost lights that only exist at the edge of your sight. Look at one and it is gone; turn your
 * back and walk into it and it is yours. Hands come up through the floor the whole while.
 */
final class CornerOfEye extends Vigil {
    private static final int HANDS = 8;
    private static final double AVERTED = Math.toRadians(70);

    private float[][] homes;
    private boolean[] caught;
    private int[] fled;
    private Bone[] rings, hands;
    private Bone eye;
    private int wisps, every, grabs;
    private float drift;
    private final float[][] handAt = new float[HANDS][];
    private final int[] handTick = new int[HANDS];

    @Override
    protected void make() {
        wisps = count("wisps");
        every = timed(stage.option("claw-ticks"), 30);
        drift = stage.option("drift");
        homes = new float[wisps][];
        caught = new boolean[wisps];
        fled = new int[wisps];
        float turn = roll(0, TAU);
        for (int i = 0; i < wisps; i++) homes[i] = polar(turn + TAU * i / wisps, roll(6, 8.5f));
        rings = bones(wisps);
        for (Bone ring : rings) ring(ring, "purple_stained_glass", 0.9f, 12, 0.14f, 0.05f, 0);
        hands = bones(HANDS);
        for (Bone hand : hands) {
            box(hand, "black_wool", 0, 0.5f, 0, 0.9f, 1.0f, 0.5f);
            for (int i = -2; i <= 1; i++) {
                beam(hand, "black_wool", i * 0.26f + 0.13f, 0.9f, 0, i * 0.42f + 0.2f, 2.0f, -0.25f, 0.2f);
                beam(hand, "bone_block", i * 0.42f + 0.2f, 2.0f, -0.25f, i * 0.45f + 0.2f, 2.35f, -0.55f, 0.12f);
            }
        }
        eye = bone();
        Decor.eyeball(eye, 1.3f, "red_concrete");
    }

    @Override
    protected int window() {
        return wisps * 60 + 190;
    }

    @Override
    protected String task() {
        return "Catch the lights without looking at them";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private float[] wisp(int i, int t) {
        return new float[]{homes[i][0] + sin(t * 0.03f * drift + i * 1.7f) * Math.min(1, drift),
                homes[i][1] + cos(t * 0.024f * drift + i) * Math.min(1, drift)};
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < wisps; i++) {
            if (caught[i] || t < stage.warn()) continue;
            float[] at = wisp(i, t);
            for (Actor actor : stage.actors) {
                float far = actor.distanceXZ(at[0], at[1]);
                if (far <= 1.3f && actor.air < 1.3f && !actor.looksAt(at[0], at[1], AVERTED)) {
                    caught[i] = true;
                    f.sound("entity.experience_orb.pickup", at[0], 1, at[1], 2f, 0.6f + 0.1f * i);
                    f.particle("END_ROD", at[0], 1.2f, at[1], 14, 0.4f);
                    break;
                }
                if (far <= 3f && t > fled[i] && actor.looksAt(at[0], at[1], Math.toRadians(30))) {
                    fled[i] = t + 60;
                    f.particle("SMOKE", at[0], 1.2f, at[1], 16, 0.3f);
                    f.sound("entity.allay.hurt", at[0], 1, at[1], 1.5f, 0.6f);
                    homes[i] = polar(Math.atan2(at[0], at[1]) + roll(1.2f, 2.4f), roll(6, 8.5f));
                    break;
                }
            }
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % every == 0) {
            for (Actor actor : stage.actors) book(t, actor.pos.x, actor.pos.z);
            float[] stray = polar(roll(0, TAU), roll(3, 8));
            book(t, stray[0], stray[1]);
            if (fear().worst() >= 3) {
                Actor prey = fear().prey();
                float[] ahead = within(prey.pos.x + prey.velocity.x * 20, prey.pos.z + prey.velocity.z * 20, 11);
                book(t, ahead[0], ahead[1]);
            }
        }
    }

    private void book(int t, float x, float z) {
        threats.add(new Hit.Circle(x, z, 1.4f * big(), 0, 2.4f), t + lead(), 6);
        int slot = grabs++ % HANDS;
        handAt[slot] = new float[]{x, z};
        handTick[slot] = t + lead();
    }

    @Override
    protected boolean done() {
        for (boolean one : caught) if (!one) return false;
        return true;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        put(f, eye, 0, 6.5f + sin(t * 0.04f) * 0.4f - 8 * (1 - rise), 9)
                .rotY((float) Math.atan2(stage.target.pos.x, stage.target.pos.z - 9) + PI);
        if (succeeded()) f.bone(eye).scale(1, 0.1f, 1);
        for (int i = 0; i < wisps; i++) {
            float[] at = wisp(i, t);
            if (caught[i] || t >= deadline()) {
                hide(f, rings[i]);
                continue;
            }
            put(f, rings[i], at[0], 0.08f, at[1]).rotY(t * 0.05);
            f.prop("wisp" + i, "mob:allay", at[0], 1.0f + sin(t * 0.1f + i) * 0.25f, at[1], t * 0.1f, 1.1f);
            if (t % 5 == 0) f.particle("SOUL_FIRE_FLAME", at[0], 1.2f, at[1], 2, 0.2f);
        }
        for (int i = 0; i < HANDS; i++) {
            float[] at = handAt[i];
            int when = handTick[i];
            if (at == null || succeeded() || t < when - 6 || t > when + 16) {
                hide(f, hands[i]);
                continue;
            }
            float up = smooth((t - when + 4) / 5f) * (1 - smooth((t - when - 8) / 7f));
            put(f, hands[i], at[0], -2.6f * (1 - up), at[1]).rotY(i * 2.1f);
            if (t == when) {
                f.sound("entity.evoker_fangs.attack", at[0], 0, at[1], 2f, 0.6f);
                f.particle("LARGE_SMOKE", at[0], 0.4f, at[1], 12, 0.8f);
            }
        }
        if (t % 50 == 10 && !succeeded()) f.sound("ambient.cave", 0, 3, 0, 2f, 1.4f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int best = -1;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < wisps; i++) {
            if (caught[i]) continue;
            float[] at = wisp(i, t);
            float far = me.distanceXZ(at[0], at[1]);
            if (far < nearest) {
                nearest = far;
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float[] at = wisp(best, t + 2);
        float backX = me.pos.x - at[0];
        float backZ = me.pos.z - at[1];
        if (backX * backX + backZ * backZ < 0.04f) {
            backX = me.facing.x;
            backZ = me.facing.z;
        }
        return Coach.run(at[0], at[1], "Back into it, eyes away")
                .lookingAt(me.pos.x + backX * 8, me.pos.z + backZ * 8);
    }
}
