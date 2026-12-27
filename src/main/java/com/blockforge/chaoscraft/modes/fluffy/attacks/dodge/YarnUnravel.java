package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant yarn ball bowls across the yard and leaves its thread behind. When it has made its passes, a paw
 * takes each thread in turn and drags it across the whole yard at ankle height.
 */
public class YarnUnravel extends ZoneScript {
    private static final float YARD = 9;
    private static final float LINE = 10.5f;
    private static final int WIND = 22;

    private Bone ball, fence;
    private Bone[] threads, paws;
    private float[][] from, dir;
    private float[] length, side;
    private int[] rollAt, dragAt;
    private boolean[] aimed, pulled;
    private int rolls, travel;

    @Override
    protected void build() {
        rolls = Math.round(stage.option("rolls"));
        from = new float[rolls][2];
        dir = new float[rolls][2];
        length = new float[rolls];
        side = new float[rolls];
        rollAt = new int[rolls];
        dragAt = new int[rolls];
        aimed = new boolean[rolls];
        pulled = new boolean[rolls];
        travel = (int) Math.ceil(2 * LINE / pace());
        int at = stage.warn();
        for (int i = 0; i < rolls; i++) {
            rollAt[i] = at;
            at += WIND + travel + 4;
        }
        for (int i = 0; i < rolls; i++) dragAt[i] = at + 30 + i * gap();
        float r = 1.3f * stage.size();
        ball = bone();
        FluffyShapes.yarnBall(ball, 0, r, "magenta_wool", "pink_wool");
        threads = new Bone[rolls];
        paws = new Bone[rolls];
        for (int i = 0; i < rolls; i++) {
            threads[i] = bone().add(FluffyShapes.box("pink_wool", 0, 0, 0.5f, 0.22f, 0.16f, 1));
            paws[i] = bone();
            FluffyShapes.paw(paws[i], 0.7f * stage.size(), "orange_wool", "pink_concrete");
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    private float pace() {
        return 0.45f * stage.speed();
    }

    private float dragSpeed() {
        return 0.34f * Math.max(0.85f, stage.speed());
    }

    private int gap() {
        return Math.max(24, Math.round(34 / stage.speed()));
    }

    private int dragTicks() {
        return (int) Math.ceil(12 / dragSpeed());
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return dragAt[rolls - 1] + dragTicks() + 10;
    }

    /** Where the ball is on pass i, or null when it is not rolling. */
    private float[] rolled(int i, int t) {
        int into = t - rollAt[i] - WIND;
        if (!aimed[i] || into < 0 || into > travel) return null;
        float gone = Math.min(length[i], into * pace());
        return new float[]{from[i][0] + dir[i][0] * gone, from[i][1] + dir[i][1] * gone, gone};
    }

    private Hit.Lane drag(int i, int t) {
        int into = t - dragAt[i];
        if (!pulled[i] || into < 0 || into >= dragTicks()) return null;
        float s = into * dragSpeed() * side[i];
        float nx = -dir[i][1], nz = dir[i][0];
        float x = from[i][0] + nx * s, z = from[i][1] + nz * s;
        return new Hit.Lane(x, z, x + dir[i][0] * length[i], z + dir[i][1] * length[i], 0.35f, 0, 0.45f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < rolls; i++) {
            float[] at = rolled(i, t);
            if (at != null && at[2] < length[i]) {
                hits.add(new Hit.Circle(at[0], at[1], 1.05f * stage.size(), 0, 2.6f * stage.size()));
            }
            Hit.Lane lane = drag(i, t);
            if (lane != null) hits.add(lane);
        }
        return hits;
    }

    /** A pass runs straight through where the target stands, edge to edge. */
    private void aim(int i) {
        double a = stage.random.nextDouble() * Math.PI * 2;
        float dx = sin(a), dz = cos(a);
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float out = (float) Math.hypot(px, pz);
        if (out > YARD) {
            px *= YARD / out;
            pz *= YARD / out;
        }
        float along = px * dx + pz * dz;
        float half = (float) Math.sqrt(Math.max(1, along * along - (px * px + pz * pz - LINE * LINE)));
        dir[i][0] = dx;
        dir[i][1] = dz;
        from[i][0] = px - dx * (along + half);
        from[i][1] = pz - dz * (along + half);
        length[i] = 2 * half;
        aimed[i] = true;
    }

    @Override
    protected void show(int t, Frame f) {
        int current = 0;
        for (int i = 0; i < rolls; i++) {
            if (t >= rollAt[i]) current = i;
            if (t == rollAt[i]) {
                aim(i);
                replan();
                f.sound("entity.cat.purreow", from[i][0], 1, from[i][1], 2f, 1.3f);
                f.sound("block.wool.place", from[i][0], 1, from[i][1], 2f, 0.6f);
            }
            if (t == dragAt[i] - 28) {
                float nx = -dir[i][1], nz = dir[i][0];
                float off = (stage.target.pos.x - from[i][0]) * nx + (stage.target.pos.z - from[i][1]) * nz;
                side[i] = off >= 0 ? 1 : -1;
                pulled[i] = true;
                replan();
                f.sound("block.note_block.banjo", from[i][0], 1, from[i][1], 3f, 0.6f);
            }
        }

        Frame.State b = f.bone(ball);
        if (!aimed[current] || t >= rollAt[current] + WIND + travel) {
            b.hide();
        } else {
            float[] at = rolled(current, t);
            float heading = (float) Math.atan2(dir[current][0], dir[current][1]);
            float r = 1.3f * stage.size();
            if (at == null) {
                float wind = (t - rollAt[current]) / (float) WIND;
                b.at(from[current][0], r, from[current][1]).rotY(heading).rotX(wind * wind * 7)
                        .scale(smooth((t - rollAt[current]) / 8f));
                for (int i = 1; i <= 8; i++) {
                    f.dust(0xFF4FA0, from[current][0] + dir[current][0] * i * 2, 0.2f,
                            from[current][1] + dir[current][1] * i * 2, 1, 0.1f, 1.2f);
                }
            } else {
                b.at(at[0], r, at[1]).rotY(heading).rotX(at[2] / r);
                if (t % 5 == 0) f.sound("block.wool.step", at[0], 0.5f, at[1], 2f, 0.6f);
                if (t % 2 == 0) f.particle("CHERRY_LEAVES", at[0], 0.4f, at[1], 6, 0.8f);
                if (at[2] >= length[current]) b.hide();
            }
        }

        for (int i = 0; i < rolls; i++) {
            Frame.State thread = f.bone(threads[i]);
            Frame.State paw = f.bone(paws[i]);
            int into = t - dragAt[i];
            if (!aimed[i] || t < rollAt[i] + WIND || into >= dragTicks()) {
                thread.hide();
                paw.hide();
                continue;
            }
            float heading = (float) Math.atan2(dir[i][0], dir[i][1]);
            float[] at = rolled(i, t);
            float laid = at == null ? length[i] : at[2];
            Hit.Lane lane = drag(i, t);
            float x = lane == null ? from[i][0] : lane.x1(), z = lane == null ? from[i][1] : lane.z1();
            float shake = pulled[i] && into < 0 ? 0.06f * sin(t * 2.4) : 0;
            thread.at(x + shake, lane == null ? 0.08f : 0.24f, z).rotY(heading).scale(1, 1, Math.max(0.05f, laid));
            if (!pulled[i] || into < -28) paw.hide();
            else paw.at(x, 0.05f, z).rotY(heading).scale(smooth((into + 28) / 10f));
            if (into < 0 && pulled[i] && t % 3 == 0) {
                for (int k = 0; k <= 10; k++) {
                    float s = length[i] * k / 10f;
                    f.dust(0xFF2222, x + dir[i][0] * s, 0.35f, z + dir[i][1] * s, 1, 0.05f, 1.3f);
                }
            }
            if (into == 0) f.sound("entity.fishing_bobber.retrieve", x, 1, z, 3f, 0.6f);
        }
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
        if (t == stage.warn()) f.notice("Dodge the ball, then jump the threads", 0xFF77CC);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
