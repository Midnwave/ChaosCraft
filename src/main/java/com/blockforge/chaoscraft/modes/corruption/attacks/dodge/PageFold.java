package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Reality folds like a page. Half the floor peels up and hangs upright, then falls, usually right over
 * onto the other half, sometimes back where it came from. Wait by the crease, then commit.
 */
public class PageFold extends DodgeScript {
    private static final float HALF = 6;

    private final Bone[] leaf = new Bone[4];
    private Bone border, crease;
    private int folds, lift, hang, fall;
    /** Which half peels: 0 front, 1 right, 2 back, 3 left. */
    private int[] side;
    private boolean[] back;

    @Override
    protected void build() {
        folds = Math.round(stage.option("folds"));
        lift = Math.max(20, ticks(28));
        hang = Math.max(8, ticks(Math.round(stage.option("hang-ticks"))));
        fall = Math.max(stage.warn(), 30);
        side = new int[folds];
        back = new boolean[folds];
        int last = -1;
        for (int i = 0; i < folds; i++) {
            do side[i] = stage.random.nextInt(4);
            while (side[i] == last);
            last = side[i];
            back[i] = i > 0 && stage.random.nextFloat() < 0.35f;
        }
        String[] looks = {"end_stone_bricks", "purpur_block", "end_stone", "purpur_pillar"};
        for (int s = 0; s < 4; s++) {
            Bone b = bone();
            for (int i = 0; i < 6; i++) {
                for (int k = 0; k < 3; k++) {
                    float x = -HALF + 1 + i * 2, z = 1 + k * 2;
                    b.add(Glitch.box((i + k) % 2 == 0 ? looks[s] : "crying_obsidian", x, 0, z, 1.96f, 0.24f, 1.96f));
                }
            }
            for (int i = 0; i < 6; i++) {
                b.add(Glitch.box("magenta_concrete", -HALF + 1 + i * 2, 0, HALF + 0.08f, 1.96f, 0.4f, 0.16f));
            }
            leaf[s] = b;
        }
        crease = bone();
        for (int i = 0; i < 12; i++) {
            crease.add(Glitch.box("sea_lantern", -HALF + 0.5f + i, 0.06f, 0, 0.55f, 0.08f, 0.14f));
        }
        border = bone();
        Glitch.border(border, fence(0));
        boundary(border);
    }

    private int ticks(float n) {
        return Math.max(1, Math.round(n / stage.speed()));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private int period() {
        return lift + hang + fall + 16;
    }

    @Override
    public int duration() {
        return 6 + folds * period() + 6;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 10f);
        Glitch.pose(f, border).at(0, -1.6f * (1 - rise), 0);
        for (Bone b : leaf) f.bone(b).hide();
        f.bone(crease).hide();
        int since = t - 6;
        if (since < 0 || since / period() >= folds) return;
        int i = since / period(), into = since % period();
        int s = side[i];
        double yaw = s * Math.PI / 2;
        double open;
        if (into < lift) {
            open = Math.PI / 2 * smooth(into / (float) lift);
        } else if (into < lift + hang) {
            open = Math.PI / 2 + 0.05 * sin(t * 1.4);
        } else {
            float p = clamp01((into - lift - hang) / (float) fall);
            open = back[i] ? Math.PI / 2 * (1 - p * p) : Math.PI / 2 * (1 + p * p);
        }
        float lay = into > lift + hang + fall + 4 ? (into - lift - hang - fall - 4) * 0.08f : 0;
        Glitch.pose(f, leaf[s]).at(0, 0.14f - lay, 0).rotY(yaw).rotX(-open);
        Glitch.pose(f, crease).at(0, 0, 0).rotY(yaw);
        float dx = sin(yaw), dz = cos(yaw);
        if (into == 0) {
            f.sound("item.chorus_fruit.teleport", dx * 4, 1, dz * 4, 3f, 0.5f);
            f.sound("block.deepslate_tiles.break", dx * 4, 1, dz * 4, 3f, 0.5f);
        }
        if (into == lift + hang) {
            f.sound(back[i] ? "block.respawn_anchor.deplete" : "entity.ender_dragon.flap", 0, 5, 0, 3f, back[i] ? 1.6f : 0.5f);
            if (back[i]) f.notice("IT FALLS BACK", Glitch.RED);
        }
        // The half it comes down on
        float on = back[i] ? 1 : -1;
        if (into >= lift + hang && into < lift + hang + fall && into % 4 == 0) {
            f.warn(new Hit.Rect(dx * on * HALF / 2, dz * on * HALF / 2, HALF, HALF / 2, (float) yaw, 0, 1), Glitch.RED);
        }
        if (into >= lift + hang + fall - 1 && into < lift + hang + fall + 2) {
            f.hit(new Hit.Rect(dx * on * HALF / 2, dz * on * HALF / 2, HALF, HALF / 2, (float) yaw, 0, 3));
        }
        if (into == lift + hang + fall) {
            Glitch.boom(f, dx * on * 3, 0.4f, dz * on * 3);
            f.particle("LARGE_SMOKE", dx * on * 3, 0.4f, dz * on * 3, 60, 3f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - 6;
        if (since < 0 || since / period() >= folds) return Coach.NONE;
        int i = since / period(), into = since % period();
        double yaw = side[i] * Math.PI / 2;
        float dx = sin(yaw), dz = cos(yaw);
        // Across the fold: keep your own place along the crease
        float along = Math.max(-4, Math.min(4, me.pos.x * dz - me.pos.z * dx));
        float out = 0;
        if (into >= lift + hang && into < lift + hang + fall + 2) out = back[i] ? -2 : 2;
        float x = along * dz + out * dx, z = -along * dx + out * dz;
        return Coach.run(x, z, out == 0 ? "Wait by the crease" : "Get out from under it!");
    }
}
