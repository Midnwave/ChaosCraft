package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Walls of ice turn about a post like a great revolving door, too tall to jump. Walk round between them,
 * and when the works groan, be ready to walk back the other way.
 */
final class IceTurnstile extends Reflex {
    /** Ticks the door takes to stop and get going the other way. */
    private static final int TURN = 40;

    private int blades;
    private float[] angle;
    private int[] back;
    private int length;
    private Bone post, arrow;
    private Bone[] walls;

    @Override
    protected float yard() {
        return 7;
    }

    @Override
    protected void make() {
        blades = count("blades");
        int reversals = count("reversals");
        length = stage.warn() + Math.round(stage.option("seconds") * 20);
        float speed = sign() * fast(0.034f, 0.022f, 0.048f);
        back = new int[reversals];
        for (int i = 0; i < reversals; i++) {
            back[i] = stage.warn() + (length - stage.warn()) * (i + 1) / (reversals + 1) - TURN / 2;
        }
        angle = new float[length + 60];
        angle[0] = (float) Math.PI / blades;
        for (int t = 1; t < angle.length; t++) {
            float way = speed;
            for (int at : back) {
                if (t >= at) way *= -clamp01((t - at) / (float) TURN) * 2 + 1;
            }
            angle[t] = angle[t - 1] + (t >= stage.warn() ? way : 0);
        }
        post = bone();
        box(post, "blue_ice", 0, 1.8f, 0, 0.6f, 3.6f, 0.6f);
        box(post, "blue_ice", 0, 1.8f, 0, 0.58f, 3.58f, 0.58f).rotY(Math.PI / 4);
        orb(post, "sea_lantern", 0, 3.9f, 0, 0.35f);
        walls = new Bone[blades];
        for (int i = 0; i < blades; i++) {
            Bone wall = walls[i] = bone();
            for (int k = 0; k < 6; k++) {
                float z = 0.75f + k * 1.13f;
                box(wall, k % 2 == 0 ? "packed_ice" : "ice", 0, 1.3f, z, 0.3f, 2.4f, 1.1f);
                box(wall, "snow_block", 0, 2.6f, z, 0.42f, 0.18f, 1.14f);
                spike(wall, 0, 2.65f, z, 0.6f + (k % 3) * 0.15f, 0.24f);
            }
            box(wall, "iron_block", 0, 0.1f, yard() / 2, 0.4f, 0.14f, yard());
        }
        arrow = bone();
        beam(arrow, "gold_block", -0.9f, 0, 0, 0.6f, 0, 0, 0.2f);
        for (int s = -1; s <= 1; s += 2) beam(arrow, "gold_block", 1.0f, 0, 0, 0.35f, 0, s * 0.55f, 0.2f);
    }

    @Override
    public int duration() {
        return length + 8;
    }

    private float angle(int t) {
        return angle[Math.max(0, Math.min(angle.length - 1, t))];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < blades; i++) {
            double a = angle(t) + Math.PI * 2 * i / blades;
            float x = sin(a) * (yard() + 0.3f), z = cos(a) * (yard() + 0.3f);
            hits.add(new Hit.Lane(0, 0, x, z, 0.4f, 0, 3));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float wedge = (float) (Math.PI * 2) / blades;
        float a = heading(me.pos.x, me.pos.z) - angle(t);
        a = (float) (a - Math.floor(a / (Math.PI * 2)) * Math.PI * 2);
        float middle = angle(t + 4) + ((int) (a / wedge) + 0.5f) * wedge;
        float r = clamp((float) Math.hypot(me.pos.x, me.pos.z), 2.8f, 4.2f);
        return steer(me, sin(middle) * r, cos(middle) * r, "Walk with the door!");
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(post).at(0, -4.6f * (1 - rise), 0);
        for (int i = 0; i < blades; i++) {
            double a = angle(t) + Math.PI * 2 * i / blades;
            f.bone(walls[i]).at(0, -3.4f * (1 - rise), 0).rotY(a);
            if (t % 3 == 0) {
                f.particle("SNOWFLAKE", sin(a) * 3, 0.2f, cos(a) * 3, 3, 0.5f);
                f.particle("SNOWFLAKE", sin(a) * 5.6f, 0.2f, cos(a) * 5.6f, 3, 0.5f);
            }
        }
        // The arrow on the post points the way the door is going, and tips over when it turns back
        float way = angle(t + 14) - angle(t + 13);
        f.bone(arrow).at(0, 4.8f - 5 * (1 - rise), 0).rotY(angle(t) * 0.5f).scale(way >= 0 ? 1 : -1, 1, 1);
        if (t % 9 == 0 && t >= stage.warn()) f.sound("block.grindstone.use", 0, 1, 0, 2f, 0.6f);
        for (int at : back) {
            if (t == at - 6) {
                f.sound("block.bell.resonate", 0, 3, 0, 4f, 0.6f);
                f.sound("block.iron_trapdoor.close", 0, 2, 0, 4f, 0.5f);
                f.notice("It is turning back!", 0xFFCC44);
            }
        }
        if (t == stage.warn() - 20) f.notice("Walk with it!", 0x99DDFF);
    }
}
