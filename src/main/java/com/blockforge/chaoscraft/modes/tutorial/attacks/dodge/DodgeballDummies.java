package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Three practice dummies take turns bowling rubber balls straight at you: step aside. The last throw
 * comes from two of them at once.
 */
class DodgeballDummies extends Lesson {
    private static final float RANGE = 9.5f;
    private static final float FLIGHT = 17f;

    private record Throw(int dummy, int release) {}

    private final Bone[] dummies = new Bone[3];
    private final float[][] stands = new float[3][];
    private final List<Throw> plan = new ArrayList<>();
    private Bone[] balls;
    private float[][] ways;
    private float speed, radius;
    private int windup;

    @Override
    protected void build() {
        float s = stage.size();
        speed = stage.option("ball-speed") * stage.speed();
        radius = 0.6f * s;
        windup = beat(18, 12);
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(-40 + 40 * i);
            stands[i] = new float[]{sin(a) * RANGE, cos(a) * RANGE};
            dummies[i] = bone();
            Props.dummy(dummies[i], 0.95f, i == 0 ? "red_wool" : i == 1 ? "blue_wool" : "lime_wool");
        }
        int throwsWanted = Math.round(stage.option("throws"));
        int gap = beat(stage.option("gap-ticks"), 22);
        int at = stage.warn();
        int last = -1;
        for (int i = 0; i < throwsWanted; i++) {
            int dummy = stage.random.nextInt(3);
            if (dummy == last) dummy = (dummy + 1) % 3;
            plan.add(new Throw(dummy, at));
            if (i == throwsWanted - 1) plan.add(new Throw((dummy + 1) % 3, at));
            last = dummy;
            at += gap;
        }
        balls = new Bone[plan.size()];
        ways = new float[plan.size()][];
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone().addAll(Shapes.orb("red_concrete", radius * 0.95f));
            balls[i].addAll(Shapes.ring("white_concrete", radius * 0.98f, 12, 0.1f, 0.12f, 0));
            Props.ghost(balls[i]);
        }
        rail(fence(0));
    }

    /** The court the players are held on. */
    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 6.5f);
    }

    @Override
    public int duration() {
        return plan.getLast().release() + (int) Math.ceil(FLIGHT / speed) + 14;
    }

    /** Where ball i is at tick t, or null when it is not in the air. */
    private float[] at(int i, int t) {
        if (ways[i] == null) return null;
        float gone = (t - plan.get(i).release()) * speed;
        if (gone < 0 || gone > FLIGHT) return null;
        float[] stand = stands[plan.get(i).dummy()];
        return new float[]{stand[0] + ways[i][0] * gone, stand[1] + ways[i][1] * gone};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < plan.size(); i++) {
            float[] ball = at(i, t);
            if (ball != null) hits.add(new Hit.Circle(ball[0], ball[1], radius, 0.3f, 2.0f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        float[] lean = new float[3];
        boolean[] aiming = new boolean[3];
        for (int i = 0; i < plan.size(); i++) {
            Throw shot = plan.get(i);
            int into = t - shot.release();
            float[] stand = stands[shot.dummy()];
            if (into == 0) {
                // Where the player will be by the time the ball gets there
                Vector3f aim = new Vector3f(stage.target.pos);
                for (int pass = 0; pass < 3; pass++) {
                    float distance = (float) Math.hypot(aim.x - stand[0], aim.z - stand[1]);
                    aim = ahead(stage.target, Math.round(distance / speed), fence(t));
                }
                float dx = aim.x - stand[0];
                float dz = aim.z - stand[1];
                float length = Math.max(0.01f, (float) Math.hypot(dx, dz));
                ways[i] = new float[]{dx / length, dz / length};
                replan();
                f.sound("entity.wind_charge.throw", stand[0], 1.5f, stand[1], 2f, 0.7f);
            }
            if (into >= -windup && into < 0) {
                lean[shot.dummy()] = -0.45f * smooth((into + windup) / (float) windup);
                aiming[shot.dummy()] = true;
                if (into == -windup) f.sound("block.note_block.cow_bell", stand[0], 2, stand[1], 2f, 0.8f + shot.dummy() * 0.3f);
            } else if (into >= 0 && into < 12) {
                lean[shot.dummy()] = 0.5f * (1 - into / 12f);
            }
            float[] ball = at(i, t);
            Frame.State state = f.bone(balls[i]);
            if (ball != null) {
                state.at(ball[0], 1.15f, ball[1]).rotY(Math.atan2(ways[i][0], ways[i][1])).rotX(into * speed / radius);
                if (t % 2 == 0) f.particle("CRIT", ball[0], 1.1f, ball[1], 3, 0.2f);
                mark(f, t, new Hit.Lane(ball[0], ball[1], ball[0] + ways[i][0] * 5, ball[1] + ways[i][1] * 5,
                        radius * 2, 0, 2));
            } else if (into >= -windup && into < 0) {
                // In the dummy's hands, about to go
                state.at(stand[0], 2.6f, stand[1]).scale(smooth((into + windup) / 6f));
            } else {
                state.hide();
            }
        }
        for (int i = 0; i < 3; i++) {
            float yaw = (float) Math.atan2(stage.target.pos.x - stands[i][0], stage.target.pos.z - stands[i][1]);
            f.bone(dummies[i]).at(stands[i][0], -3.2f * (1 - rise), stands[i][1]).rotY(yaw).rotX(lean[i]);
            if (aiming[i] && t % 3 == 0) {
                for (int k = 1; k < 8; k++) {
                    f.dust(0xFF5050, lerp(stands[i][0], stage.target.pos.x, k / 8f), 0.2f,
                            lerp(stands[i][1], stage.target.pos.z, k / 8f), 1, 0.05f, 1f);
                }
            }
        }
        if (t == 1) f.sound("entity.armor_stand.place", 0, 1, RANGE, 3f, 0.8f);
    }

    @Override
    public int immunityTicks() {
        return 15;
    }
}
