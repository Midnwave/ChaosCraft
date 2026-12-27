package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A great snow owl hunts anyone who takes their eyes off it. It glides from perch to perch, and while
 * you watch it you must sidestep the fans of frozen feathers it throws.
 */
public class SnowOwl extends ZoneScript {
    private static final float PERCH = 9, YARD = 8;
    private static final int FLY = 24, BLINK = 10;

    private float[] perches;
    private float[][] aims;
    private int hunt;
    private Bone owl, leftWing, rightWing, lids, rim, posts;
    private final Bone[] feathers = new Bone[5];

    @Override
    protected void build() {
        perches = new float[Math.round(stage.option("perches"))];
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < perches.length; i++) {
            perches[i] = a;
            a = wrap(a + (stage.random.nextBoolean() ? 1 : -1) * (1.7f + stage.random.nextFloat()));
        }
        aims = new float[perches.length][];
        hunt = Math.max(46, Math.round(60 / stage.speed()));

        owl = bone();
        orb(owl, "white_wool", 0, 0, 0, 1.0f);
        orb(owl, "snow_block", 0, 1.15f, 0.15f, 0.75f);
        for (int side = -1; side <= 1; side += 2) {
            box(owl, "yellow_concrete", side * 0.34f, 1.3f, 0.92f, 0.42f, 0.42f, 0.1f).glow(0xFFEE00);
            box(owl, "black_concrete", side * 0.34f, 1.3f, 0.98f, 0.18f, 0.18f, 0.08f);
            spike(owl, side * 0.5f, 1.7f, 0.3f, 0.6f, 0.3f);
            box(owl, "orange_terracotta", side * 0.35f, -0.95f, 0.25f, 0.2f, 0.3f, 0.6f);
        }
        box(owl, "orange_concrete", 0, 1.0f, 0.95f, 0.2f, 0.34f, 0.25f).rotX(0.5);
        for (int i = -2; i <= 2; i++) box(owl, "light_gray_wool", i * 0.3f, -0.55f, -1.0f, 0.3f, 0.12f, 1.0f).rotX(-0.4).rotY(i * 0.2);
        for (int i = 0; i < 9; i++) box(owl, "light_gray_wool", (i % 3 - 1) * 0.45f, 0.35f - (i / 3) * 0.4f, 0.97f, 0.14f, 0.1f, 0.06f);
        lids = bone();
        for (int side = -1; side <= 1; side += 2) box(lids, "white_wool", side * 0.34f, 1.3f, 1.03f, 0.46f, 0.46f, 0.06f);
        leftWing = wing(1);
        rightWing = wing(-1);
        posts = bone();
        for (int i = 0; i < perches.length; i++) {
            float x = sin(perches[i]) * PERCH, z = cos(perches[i]) * PERCH;
            box(posts, "spruce_log", x, 1.4f, z, 0.5f, 2.8f, 0.5f);
            box(posts, "spruce_log", x, 2.85f, z, 1.8f, 0.3f, 0.3f).rotY(perches[i]);
            box(posts, "snow_block", x, 3.05f, z, 1.6f, 0.12f, 0.36f).rotY(perches[i]);
        }
        for (int i = 0; i < feathers.length; i++) {
            feathers[i] = bone();
            box(feathers[i], "white_concrete", 0, 0.9f, 0, 0.1f, 0.1f, 1.5f);
            box(feathers[i], "light_gray_wool", 0, 0.9f, -0.2f, 0.45f, 0.06f, 0.9f);
            box(feathers[i], "packed_ice", 0, 0.9f, 0.85f, 0.2f, 0.2f, 0.35f).rotY(Math.PI / 4);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    private Bone wing(int side) {
        Bone wing = bone();
        for (int i = 0; i < 6; i++) {
            box(wing, i % 2 == 0 ? "white_wool" : "snow_block", side * (0.4f + i * 0.42f), -0.05f * i, -0.1f * i,
                    0.46f, 0.18f, 1.5f - i * 0.14f);
            box(wing, "light_gray_wool", side * (0.4f + i * 0.42f), -0.05f * i, -0.9f - 0.04f * i, 0.3f, 0.1f, 0.5f);
        }
        return wing;
    }

    private int startOf(int i) {
        return stage.warn() + i * (hunt + FLY);
    }

    @Override
    public int duration() {
        return startOf(perches.length) + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int perchAt(int t) {
        int i = 0;
        while (i + 1 < perches.length && t >= startOf(i + 1) - FLY) i++;
        return i;
    }

    /** The owl's two volleys at each perch, as ticks into the hunt. */
    private int volley(int v) {
        return v == 0 ? 30 : hunt - 6;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < perches.length; i++) {
            int into = t - startOf(i);
            if (into < 0 || into >= hunt) continue;
            float ox = sin(perches[i]) * PERCH, oz = cos(perches[i]) * PERCH;
            if (into >= BLINK) hits.add(new Hit.Unseen(ox, oz, 0, 0, 24));
            for (int v = 0; v < 2; v++) {
                float[] aim = aims[i] == null || v > 0 && aims[i].length < 2 ? null : aims[i];
                if (aim == null || into < volley(v) || into >= volley(v) + 4 || aim[v] > 7) continue;
                for (int k = -2; k <= 2; k++) {
                    float a = aim[v] + k * 0.3f;
                    hits.add(new Hit.Lane(ox, oz, ox + sin(a) * 19, oz + cos(a) * 19, 0.7f, 0, 2));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        f.bone(posts).at(0, -4 * (1 - rise), 0);
        int i = perchAt(t);
        int into = t - startOf(i);
        float x = sin(perches[i]) * PERCH, z = cos(perches[i]) * PERCH, y = 4.3f, flap = 0.1f * sin(t * 0.2);
        boolean flying = into < 0;
        if (flying) {
            float u = smooth((into + FLY) / (float) FLY);
            float px = i == 0 ? x : sin(perches[i - 1]) * PERCH, pz = i == 0 ? z : cos(perches[i - 1]) * PERCH;
            x = lerp(px, x, u);
            z = lerp(pz, z, u);
            y = 4.3f + 3 * u * (1 - u) * 4 + (i == 0 ? 8 * (1 - u) : 0);
            flap = sin(t * 0.8) * 0.7f;
        }
        float yaw = heading(-x, -z);
        for (int v = 0; v < 2; v++) {
            // It picks its line a moment before each volley, then the feathers fly along it
            if (into == volley(v) - 20) {
                Actor prey = stage.actors.get((i + v) % stage.actors.size());
                if (aims[i] == null) aims[i] = new float[]{99, 99};
                aims[i][v] = heading(prey.pos.x - x, prey.pos.z - z) + (stage.random.nextBoolean() ? 0 : 0.03f);
                replan();
                f.sound("entity.phantom.swoop", x, y, z, 3f, 1.4f);
            }
            if (into == volley(v)) {
                f.sound("entity.arrow.shoot", x, y, z, 4f, 0.6f);
                chill(f, 1, 0, 0, YARD);
            }
        }
        float shootYaw = yaw;
        float glide = -1;
        for (int v = 0; v < 2; v++) {
            if (aims[i] != null && aims[i][v] < 7 && into >= volley(v) - 20 && into < volley(v) + 10) {
                shootYaw = aims[i][v];
                if (into >= volley(v)) glide = (into - volley(v)) * 2.4f + 2;
            }
        }
        float beat = flap;
        f.bone(owl).at(x, y, z).rotY(yaw);
        f.bone(leftWing).at(x, y + 0.2f, z).rotZ(beat).rotY(yaw);
        f.bone(rightWing).at(x, y + 0.2f, z).rotZ(-beat).rotY(yaw);
        Frame.State shut = f.bone(lids).at(x, y, z).rotY(yaw);
        if (!(flying || into >= 0 && into < BLINK)) shut.hide();
        for (int k = 0; k < feathers.length; k++) {
            Frame.State feather = f.bone(feathers[k]);
            if (glide < 0 || glide > 19) {
                feather.hide();
                continue;
            }
            float a = shootYaw + (k - 2) * 0.3f;
            feather.at(x + sin(a) * glide, 0, z + cos(a) * glide).rotY(a);
            frost(f, x + sin(a) * glide, 0.9f, z + cos(a) * glide, 2, 0.2f);
        }
        if (into == 0) f.sound("entity.parrot.imitate.phantom", x, y, z, 3f, 0.5f);
        if (into == BLINK - 6) {
            f.sound("entity.wolf.growl", x, y, z, 3f, 1.8f);
            f.notice("Eyes on the owl!", 0xFFEE66);
        }
        if (into >= BLINK && into < hunt && t % 10 == 0) f.dust(0xFFEE00, x * 0.92f, y + 1.3f, z * 0.92f, 4, 0.4f, 1.2f);
    }
}
