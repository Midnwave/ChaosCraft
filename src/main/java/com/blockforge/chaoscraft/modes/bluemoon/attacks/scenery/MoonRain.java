package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon weeps. Each great drop smashes down where you are and sends a ring of water racing out from
 * it: step out from under, then hop the ripple.
 */
final class MoonRain extends ZoneScript {
    private static final float YARD = 10f, DROP = 1.4f;

    private final List<float[]> drops = new ArrayList<>();
    private final Bone[] globes = new Bone[4];
    private final Bone[] puddles = new Bone[10];
    private Bone moon, woods;
    private int total, gap, made;
    private float speed, reach;

    @Override
    protected void build() {
        total = Math.round(stage.option("drops"));
        gap = Math.max(16, Math.round(stage.option("drop-ticks") / stage.speed()));
        speed = 0.34f * clamp(stage.speed(), 0.9f, 1.25f);
        reach = 8f * clamp(stage.size(), 0.8f, 1.25f);
        for (int i = 0; i < globes.length; i++) {
            globes[i] = bone();
            orb(globes[i], "light_blue_stained_glass", 0.9f, 0, 0, 0);
            globes[i].add(box("sea_lantern", 0, 0, 0, 0.45f, 0.45f, 0.45f).rotY(PI / 4).rotX(PI / 4));
            globes[i].add(box("light_blue_stained_glass", 0, 1.1f, 0, 0.5f, 0.6f, 0.5f).rotY(PI / 4));
            globes[i].add(box("light_blue_stained_glass", 0, 1.65f, 0, 0.25f, 0.55f, 0.25f));
        }
        for (int i = 0; i < puddles.length; i++) {
            puddles[i] = bone();
            puddles[i].add(box("blue_stained_glass", 0, 0.03f, 0, 1.9f, 0.05f, 1.9f));
            puddles[i].add(box("light_blue_stained_glass", 0, 0.04f, 0, 1.6f, 0.05f, 1.6f).rotY(PI / 4));
        }
        moon = bone();
        moon(moon, "calcite", "light_gray_concrete", 3f, 0, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            moon.add(box("black_concrete", side * 1.1f, 0.5f, -2.95f, 0.8f, 0.25f, 0.2f).rotZ(side * -0.3));
            moon.add(box("light_blue_concrete", side * 1.1f, -0.4f, -2.95f, 0.3f, 1.4f, 0.15f));
        }
        moon.add(box("black_concrete", 0, -1.3f, -2.75f, 1.2f, 0.25f, 0.2f));
        woods = bone();
        Frostland.trees(woods, stage.random, 12.5f, 15);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int hitAt(int i) {
        return stage.warn() + 36 + i * gap;
    }

    @Override
    public int duration() {
        return hitAt(total) + 40;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] drop : drops) {
            int since = t - (int) drop[0];
            if (since < 0) continue;
            if (since < 3) hits.add(new Hit.Circle(drop[1], drop[2], DROP, 0, 3));
            float r = DROP + (since - 2) * speed;
            if (since >= 2 && r <= reach) hits.add(new Hit.Ring(drop[1], drop[2], r, 0.35f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return TIDE;
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Drift back toward the middle between drops, so there is always somewhere to step
        return MoonKit.plan(this::at, t, me, fence(t), me.pos.x * 0.5f, me.pos.z * 0.5f, "");
    }

    @Override
    protected void show(int t, Frame f) {
        if (made < total && t == hitAt(made) - lead() - 2) {
            float[] aim = Frostland.ahead(stage.target, made % 2 == 0 ? 0 : lead() * 0.6f, YARD - 0.5f);
            drops.add(new float[]{hitAt(made), aim[0], aim[1]});
            made++;
            replan();
        }
        float rise = smooth(t / 24f);
        f.bone(woods).at(0, -5 * (1 - rise), 0);
        f.bone(moon).at(0, 17 + 6 * (1 - rise), 5).rotZ(0.06 * sin(t * 0.05));
        int slot = 0;
        for (float[] drop : drops) {
            float left = drop[0] - t;
            if (left > 0) {
                float high = 0.9f + 15 * left / (lead() + 2);
                if (slot < globes.length) {
                    f.bone(globes[slot]).at(drop[1], high, drop[2]).rotY(t * 0.1);
                    f.prop("tear" + slot, "item:heart_of_the_sea", drop[1], high - 1.1f, drop[2], t * 0.2f, 1.5f);
                    slot++;
                }
                if (t % 3 == 0) f.particle("FALLING_WATER", drop[1], high - 0.8f, drop[2], 6, 0.4f);
                if (t % 5 == 0) dustRing(f, TIDE, drop[1], 0.15f, drop[2], DROP, 14);
            }
            if (left == 0) {
                f.particle("SPLASH", drop[1], 0.5f, drop[2], 80, 1.3f);
                f.particle("EXPLOSION", drop[1], 0.4f, drop[2], 2, 0.4f);
                f.sound("entity.player.splash.high_speed", drop[1], 0.5f, drop[2], 6f, 0.6f);
            }
            float r = DROP - left * speed;
            if (left < 0 && r <= reach && t % 2 == 0) {
                int dots = Math.min(36, Math.round(r * 6) + 8);
                dustRing(f, FROST, drop[1], 0.25f, drop[2], r, dots);
                for (int k = 0; k < 8; k++) {
                    float a = TAU * k / 8;
                    f.particle("SPLASH", drop[1] + sin(a) * r, 0.2f, drop[2] + cos(a) * r, 3, 0.2f);
                }
            }
        }
        for (int i = slot; i < globes.length; i++) f.bone(globes[i]).hide();
        int wet = 0;
        for (int i = drops.size() - 1; i >= 0 && wet < puddles.length; i--) {
            float[] drop = drops.get(i);
            if (t >= drop[0]) f.bone(puddles[wet++]).at(drop[1], wet * 0.004f, drop[2]);
        }
        for (int i = wet; i < puddles.length; i++) f.bone(puddles[i]).hide();
        if (t % 2 == 0) {
            for (int i = 0; i < 8; i++) {
                float a = stage.random.nextFloat() * TAU, r = stage.random.nextFloat() * 11;
                f.particle("DRIPPING_WATER", sin(a) * r, 4 + stage.random.nextFloat() * 3, cos(a) * r, 1, 0);
            }
        }
        if (t == 2) f.sound("entity.ghast.ambient", 0, 12, 5, 4f, 0.6f);
    }
}
