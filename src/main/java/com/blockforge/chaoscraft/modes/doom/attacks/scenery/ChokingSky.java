package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Banks of burning cloud roll across the arena at head height: stay ducked until each has passed.
 * Between them the floor opens in a cluster around you.
 */
public class ChokingSky extends DoomShow {
    private static final float REACH = 13;
    private static final int MARK = 30;

    private Bone cloud;
    private float[] winds;
    private float[][][] vents;
    private int count;

    @Override
    protected void build() {
        winds = new float[Math.round(stage.option("fronts"))];
        for (int i = 0; i < winds.length; i++) winds[i] = stage.random.nextFloat() * TAU;
        count = Math.round(stage.option("eruptions"));
        vents = new float[winds.length][][];
        cloud = bone();
        float wide = stage.option("front-width");
        for (int i = -5; i <= 5; i++) {
            float size = 1.6f + (float) Math.abs(Math.sin(i * 2.1)) * 0.7f;
            cloud.add(block(i % 2 == 0 ? "gray_stained_glass" : "black_stained_glass", i * 2.1f, 2.6f,
                    (float) Math.sin(i * 1.3) * 0.4f, size + 0.5f, size * 0.6f, wide * 0.8f).rotY(Math.sin(i) * 0.25));
            cloud.add(block("orange_stained_glass", i * 2.1f, 2.05f, 0, 1.5f, 0.2f, wide * 0.5f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 11);
    }

    private float speed() {
        return stage.option("front-speed") * stage.speed();
    }

    private float wide() {
        return stage.option("front-width") * Math.min(1.4f, stage.size());
    }

    private int crossing() {
        return (int) Math.ceil(REACH * 2 / speed());
    }

    private int start(int k) {
        return stage.warn() + k * (crossing() + MARK + 22);
    }

    private int burst(int k) {
        return start(k) + crossing() + MARK + 6;
    }

    @Override
    public int duration() {
        return burst(winds.length - 1) + 24;
    }

    @Override
    protected int lead() {
        return 36;
    }

    @Override
    protected int warningColour() {
        return 0xAA66FF;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < winds.length; k++) {
            int since = t - start(k);
            if (since >= 0 && since <= crossing()) {
                float along = -REACH + since * speed();
                hits.add(new Hit.Rect(sin(winds[k]) * along, cos(winds[k]) * along, 14, wide() / 2, winds[k], 1.55f, 3.4f));
            }
            if (vents[k] != null && t >= burst(k) && t < burst(k) + 4) {
                for (float[] vent : vents[k]) hits.add(new Hit.Circle(vent[0], vent[1], 1.5f * stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State bank = f.bone(cloud).hide();
        for (int k = 0; k < winds.length; k++) {
            if (t == start(k)) {
                f.notice("Duck under the cloud!", 0xCC99FF);
                f.sound("entity.wither.ambient", -sin(winds[k]) * 10, 4, -cos(winds[k]) * 10, 4f, 0.5f);
            }
            if (t == burst(k) - MARK) {
                vents[k] = new float[count][];
                float x = stage.target.pos.x, z = stage.target.pos.z;
                for (int i = 0; i < count; i++) {
                    double a = stage.random.nextDouble() * TAU;
                    float r = i == 0 ? 0 : 3.2f;
                    vents[k][i] = within(x + sin(a) * r, z + cos(a) * r, 0, 0, 10.5f);
                }
                replan();
                f.sound("block.lava.extinguish", x, 1, z, 3f, 0.5f);
            }
            int since = t - start(k);
            if (since >= 0 && since <= crossing()) {
                float along = -REACH + since * speed();
                float s = sin(winds[k]), c = cos(winds[k]);
                bank.visible = true;
                bank.at(s * along, sin(t * 0.2) * 0.08f, c * along).rotY(winds[k]).scale(1, 1, Math.min(1.4f, stage.size()));
                if (t % 2 == 0) {
                    for (float d = -11; d <= 11; d += 1.6f) {
                        float depth = (stage.random.nextFloat() - 0.5f) * wide();
                        float x = s * (along + depth) + c * d, z = c * (along + depth) - s * d;
                        f.particle("LARGE_SMOKE", x, 2.1f + stage.random.nextFloat() * 0.6f, z, 2, 0.25f);
                        if (((int) (d + 11)) % 3 == 0) f.particle("SMALL_FLAME", x, 1.8f, z, 1, 0.3f);
                    }
                }
                // Bats flee ahead of it
                for (int i = 0; i < 7; i++) {
                    float d = -7.5f + i * 2.5f + sin(t * 0.2 + i) * 0.7f;
                    float ahead = along + wide() / 2 + 1.5f + sin(t * 0.3 + i * 2) * 0.6f;
                    f.prop("bat" + i, "mob:bat", s * ahead + c * d, 2.6f + sin(t * 0.4 + i) * 0.4f, c * ahead - s * d,
                            winds[k], 1.3f);
                }
                if (t % 10 == 0) f.sound("block.fire.ambient", s * along, 2, c * along, 4f, 0.5f);
            }
            if (vents[k] == null) continue;
            for (int i = 0; i < count; i++) {
                float x = vents[k][i][0], z = vents[k][i][1];
                int left = burst(k) - t;
                if (left > 0 && left <= MARK && t % 4 == 0) {
                    halo(f, 0xFF4411, x, z, 1.5f * stage.size(), 0.15f, 14);
                    f.particle("LAVA", x, 0.2f, z, 2, 0.6f);
                }
                if (left <= 0 && left > -8) {
                    f.particle("FLAME", x, -left * 0.6f, z, 8, 0.6f);
                    if (left == 0) {
                        f.particle("EXPLOSION", x, 0.8f, z, 3, 0.6f);
                        f.sound("entity.generic.explode", x, 1, z, 2f, 1f);
                    }
                }
            }
        }
        if (t % 4 == 0) f.particle("CAMPFIRE_COSY_SMOKE", 0, 6, 0, 4, 8);
        if (t % 3 == 0) f.particle("WHITE_ASH", 0, 4, 0, 30, 8);
    }
}
