package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Two serpents of iron links slither past, one on each side of you, and the lane between them bends as they
 * go. Weave with it. Then they turn and come back.
 */
public class IronSerpents extends Reflex {
    private static final float APART = 1.6f, WAVE = 11, LONG = 16, ENTER = 11;
    private static final int LINKS = 18;

    private float pace, swing;
    private int passes, pass;
    private float[] offset;
    private final Bone[][] links = new Bone[2][LINKS];
    private final Bone[] heads = new Bone[2];

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        pace = Math.min(0.3f, stage.option("slither") * stage.speed());
        swing = 1.2f * clampSize(0.85f, 1.0f);
        pass = (int) Math.ceil((LONG + ENTER * 2) / pace) + 10;
        offset = new float[passes];
        for (int i = 0; i < passes; i++) offset[i] = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < LINKS; i++) {
                links[s][i] = bone();
                // Every other link stands on its edge, as a real chain lies
                if (i % 2 == 0) Gear.link(links[s][i], "iron_block", 0.42f, 0.66f, 0.75f, 0.26f);
                else {
                    for (float y : new float[]{0.35f, 1.15f}) {
                        Gear.box(links[s][i], "polished_blackstone", 0, y, 0, 0.3f, 0.26f, 1.2f);
                    }
                    for (int e = -1; e <= 1; e += 2) {
                        Gear.box(links[s][i], "polished_blackstone", 0, 0.75f, e * 0.55f, 0.3f, 0.9f, 0.26f);
                    }
                }
            }
            heads[s] = bone();
            Gear.box(heads[s], "netherite_block", 0, 0.85f, 0, 1.0f, 0.9f, 1.1f);
            Gear.box(heads[s], "polished_blackstone", 0, 0.5f, 0.55f, 0.8f, 0.3f, 0.7f);
            for (int e = -1; e <= 1; e += 2) {
                Gear.box(heads[s], "redstone_block", e * 0.36f, 1.05f, 0.5f, 0.22f, 0.22f, 0.14f).glow(0xFF2020);
                Gear.box(heads[s], "iron_block", e * 0.32f, 1.4f, -0.2f, 0.16f, 0.55f, 0.16f).rotZ(-e * 0.4f);
                Gear.box(heads[s], "bone_block", e * 0.25f, 0.65f, 0.85f, 0.1f, 0.3f, 0.1f);
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 2.3f, 2.4f);
    }

    @Override
    public int duration() {
        return stage.warn() + passes * pass + 6;
    }

    private int passAt(int t) {
        return Math.max(0, Math.min(passes - 1, (t - stage.warn()) / pass));
    }

    /** Which way this pass travels: +1 toward -z. */
    private static int way(int p) {
        return p % 2 == 0 ? 1 : -1;
    }

    /** How far the head has travelled from where the pass began, measured along its own way. */
    private float head(int t, int p) {
        return ENTER - (t - stage.warn() - p * pass) * pace;
    }

    /** The middle of the lane at a place on the floor. */
    private float lane(int t, int p, float z) {
        float s = z * way(p) - head(t, p);
        return swing * sin(Math.PI * 2 * s / WAVE + offset[p]);
    }

    private boolean reaches(int t, int p, float z) {
        float s = z * way(p) - head(t, p);
        return s >= 0 && s <= LONG;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        int p = passAt(t);
        for (float z = -2.8f; z < 2.8f; z += 0.8f) {
            if (!reaches(t, p, z) || !reaches(t, p, z + 0.8f)) continue;
            float a = lane(t, p, z), b = lane(t, p, z + 0.8f);
            for (int side = -1; side <= 1; side += 2) {
                hits.add(new Hit.Lane(a + side * APART, z, b + side * APART, z + 0.8f, 1.1f, 0, 1.8f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int p = passAt(t);
        float front = head(t, p);
        int way = way(p);
        float rise = smooth(t / 14f);
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? -1 : 1;
            for (int i = 0; i < LINKS; i++) {
                float along = i * LONG / LINKS + 0.6f;
                float z = (front + along) * way;
                if (Math.abs(z) > 10) continue;
                float x = lane(t, p, z) + side * APART;
                float next = lane(t, p, z + 0.4f) + side * APART;
                put(f, links[s][i], x, -2 * (1 - rise), z).rotY(Math.atan2(next - x, 0.4));
            }
            float z = front * way;
            if (Math.abs(z) <= 10.5f) {
                float x = lane(t, p, z) + side * APART;
                float ahead = lane(t, p, z - way * 0.4f) + side * APART;
                put(f, heads[s], x, -2 * (1 - rise), z).rotY(Math.atan2(ahead - x, -way * 0.4));
                if (t % 4 == 0) f.particle("SMOKE", x, 0.6f, z, 6, 0.3f);
            }
        }
        if (t % 4 == 0 && t >= stage.warn()) {
            f.sound("block.chain.step", lane(t, p, 0), 0.5f, 0, 1.8f, 0.6f);
            for (float z = -2; z <= 6; z += 2) f.dust(0x40FF60, lane(t, p, z * way), 0.15f, z * way, 1, 0.05f, 1.2f);
        }
        for (int i = 0; i < passes; i++) {
            if (t == stage.warn() + i * pass - (i == 0 ? 20 : 4)) {
                f.sound("entity.wither.ambient", 0, 1, way(i) * 9, 2f, 1.5f);
                f.notice(i == 0 ? "Walk the lane between the serpents" : "They are coming back!", 0xFFB030);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int p = passAt(t + 2);
        float x = lane(t + 2, p, me.pos.z);
        float z = Math.max(-1.5f, Math.min(1.5f, me.pos.z));
        return Coach.run(x, z, "Weave with the lane");
    }
}
