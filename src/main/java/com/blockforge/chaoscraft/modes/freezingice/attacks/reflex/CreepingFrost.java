package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Under a dead winter tree the frost takes anything that rests. You may not stop, and when the whole
 * crown of branches bends down you have to keep walking bent double.
 */
final class CreepingFrost extends Reflex {
    private static final float UP = 4.6f, DOWN = 1.95f;

    private int down, up, dips;
    private Bone tree, crown, floor;

    @Override
    protected float yard() {
        return 7;
    }

    @Override
    protected void make() {
        dips = count("dips");
        down = paced(stage.option("down-ticks"), 14);
        up = paced(stage.option("up-ticks"), 22);
        tree = bone();
        box(tree, "dark_oak_log", 0, 3.2f, 0, 1.6f, 6.4f, 1.6f);
        box(tree, "dark_oak_log", 0, 3.0f, 0, 1.5f, 6.0f, 1.5f).rotY(Math.PI / 4);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3;
            beam(tree, "dark_oak_log", 0, 0.8f, 0, sin(a) * 2.2f, 0, cos(a) * 2.2f, 0.5f);
            beam(tree, "dark_oak_log", 0, 5.2f, 0, sin(a) * 3.2f, 7.4f - (i % 2), cos(a) * 3.2f, 0.36f);
            icicle(tree, sin(a) * 2, 6.0f, cos(a) * 2, 1.2f, 0.3f);
        }
        orb(tree, "snow_block", 0, 6.5f, 0, 0.8f);
        crown = bone();
        for (int i = 0; i < 26; i++) {
            // Branches reach across the whole floor from the trunk's side
            float z = -7 + i * 0.56f;
            float lift = 0.12f * sin(i * 2.1);
            float bend = random(-1.6f, 1.6f);
            beam(crown, "dark_oak_log", -7.2f, lift + 0.1f, z, 0, lift, z + bend, 0.2f);
            beam(crown, "spruce_log", 0, lift, z + bend, 7.2f, lift + 0.05f, z - bend * 0.5f, 0.14f);
            icicle(crown, random(-6, 6), lift - 0.05f, z + bend * 0.5f, 0.3f, 0.16f);
        }
        floor = bone();
        disc(floor, "snow_block", yard(), 0.04f, 0.02f, 4);
    }

    private int dip(int i) {
        return stage.warn() + up + i * (down + up);
    }

    private boolean low(int t) {
        for (int i = 0; i < dips; i++) {
            if (t >= dip(i) && t < dip(i) + down) return true;
        }
        return false;
    }

    @Override
    public int duration() {
        return dip(dips) - up + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Idle(0, 0, yard() + 1));
        if (low(t)) hits.add(new Hit.Circle(0, 0, yard() + 1, 1.55f, 2.8f));
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        double a = Math.atan2(me.pos.x, me.pos.z) + 0.45;
        boolean duck = false;
        for (int k = 0; k <= 6; k++) duck |= low(t + k);
        return new Coach(sin(a) * 3.2f, cos(a) * 3.2f, false, duck, false,
                duck ? "Sneak, and keep creeping!" : "Keep moving!");
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(tree).at(-9, -7.5f * (1 - rise), 2);
        f.bone(floor).at(0, 0, 0);
        float y = UP;
        for (int i = 0; i < dips; i++) {
            int u = t - dip(i);
            if (u < -14 || u > down + 8) continue;
            if (u < 0) y = lerp(UP, DOWN, smooth((u + 14) / 14f));
            else if (u < down) y = DOWN;
            else y = lerp(DOWN, UP, smooth((u - down) / 8f));
            if (u == -14) {
                f.sound("block.wood.break", 0, 4, 0, 4f, 0.5f);
                f.notice("The boughs are coming down!", 0xAADDFF);
            }
            if (u == 0) {
                f.sound("entity.player.attack.sweep", 0, 2, 0, 3f, 0.5f);
                f.sound("block.powder_snow.fall", 0, 2, 0, 3f, 0.8f);
            }
        }
        f.bone(crown).at(0.12f * sin(t * 0.21), y + 12 * (1 - rise), 0);
        for (int k = 0; k < 10; k++) {
            double a = k * 0.63 + t * 0.05;
            float r = 1 + (k % 5) * 1.3f;
            f.particle("SNOWFLAKE", sin(a) * r, y > 3 ? 3.5f : 1.9f, cos(a) * r, 2, 0.4f);
            if (t >= stage.warn() && t % 4 == 0) f.dust(0x99DDFF, sin(-a) * r, 0.1f, cos(-a) * r, 2, 0.4f, 1.3f);
        }
        if (t == stage.warn() - 14) f.notice("Do not stop moving!", 0x66CCFF);
        if (t % 18 == 0 && t >= stage.warn()) f.sound("block.powder_snow.step", 0, 0, 0, 2f, 0.7f);
    }
}
