package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A snow owl as big as a shed wheels overhead. It folds its wings and drops on you, too fast to turn:
 * step to the side at the last moment. Sometimes it only feints, pulls up and comes straight back.
 */
final class SnowOwl extends Snap {
    private static final float ROUND = 6, HIGH = 5.5f;
    private static final int SOAR = 20, FEINT = 18, RECOVER = 14;

    private static final class Dive {
        int at, commits, hits;
        boolean feints, locked;
        float fromX, fromZ, x, z, dx, dz;
    }

    private Dive[] dives;
    private int drop;
    private float way;
    private Bone body, head, eyes, leftWing, rightWing, talons, shadow;

    @Override
    protected void build() {
        drop = beat(stage.option("commit-ticks"), 11);
        way = stage.random.nextBoolean() ? 1 : -1;
        float chance = stage.option("feint-chance");
        dives = new Dive[Math.round(stage.option("dives"))];
        int t = stage.warn();
        for (int i = 0; i < dives.length; i++) {
            Dive dive = new Dive();
            dive.feints = i > 0 && stage.random.nextFloat() < chance;
            dive.at = t;
            dive.commits = t + Math.max(8, Math.round(SOAR / stage.speed()) - i) + (dive.feints ? FEINT : 0);
            dive.hits = dive.commits + drop;
            t = dive.hits + RECOVER;
            dives[i] = dive;
        }
        float s = stage.size();
        body = bone();
        body.add(box("snow_block", 0, 0, 0, 1.3f * s, 1.1f * s, 1.7f * s));
        body.add(box("white_wool", 0, -0.2f * s, 0.55f * s, 1.05f * s, 0.8f * s, 0.8f * s));
        body.add(box("light_gray_concrete", 0, 0.45f * s, -0.4f * s, 0.9f * s, 0.3f * s, 0.9f * s));
        for (int k = -1; k <= 1; k++) body.add(box("white_wool", k * 0.3f * s, 0, -1.25f * s, 0.34f * s, 0.14f, 0.9f * s).rotY(-k * 0.3));
        head = bone();
        head.add(box("snow_block", 0, 0, 0, 1.0f * s, 0.9f * s, 0.8f * s));
        head.add(box("calcite", 0, -0.05f * s, 0.38f * s, 0.86f * s, 0.7f * s, 0.12f));
        head.add(box("gray_stained_glass", 0, -0.2f * s, 0.5f * s, 0.16f * s, 0.3f * s, 0.24f * s).rotX(0.4));
        for (int side = -1; side <= 1; side += 2) head.add(box("snow_block", side * 0.36f * s, 0.55f * s, 0, 0.2f * s, 0.34f * s, 0.2f * s).rotZ(-side * 0.3));
        eyes = bone();
        for (int side = -1; side <= 1; side += 2) {
            eyes.add(box("ochre_froglight", side * 0.24f * s, 0.05f * s, 0.46f * s, 0.26f * s, 0.26f * s, 0.06f));
            eyes.add(box("black_concrete", side * 0.24f * s, 0.05f * s, 0.5f * s, 0.1f * s, 0.14f * s, 0.04f));
        }
        leftWing = wing(bone(), -1, s);
        rightWing = wing(bone(), 1, s);
        talons = bone();
        for (int side = -1; side <= 1; side += 2) {
            talons.add(box("white_wool", side * 0.4f * s, -0.7f * s, 0.2f, 0.3f * s, 0.5f * s, 0.3f * s));
            for (int k = -1; k <= 1; k++) talons.add(box("polished_blackstone", side * 0.4f * s + k * 0.14f, -0.98f * s, 0.45f, 0.07f, 0.12f, 0.4f).rotY(k * 0.3));
        }
        shadow = bone();
        for (int k = 0; k < 4; k++) shadow.add(box("black_stained_glass", 0, 0.03f + k * 0.002f, 0, 1.5f * s, 0.02f, 1.5f * s).rotY(PI * k / 8));
        rail(fence(0));
    }

    private static Bone wing(Bone bone, int side, float s) {
        bone.add(box("snow_block", side * 0.9f * s, 0, 0, 1.3f * s, 0.18f * s, 1.1f * s));
        bone.add(box("white_wool", side * 2.0f * s, 0, -0.2f * s, 1.1f * s, 0.14f * s, 0.85f * s));
        for (int k = 0; k < 4; k++) {
            bone.add(box("light_gray_concrete", side * (2.6f + k * 0.12f) * s, 0, (0.2f - k * 0.3f) * s, 0.8f * s, 0.08f, 0.2f * s).rotY(side * k * 0.2));
        }
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5);
    }

    @Override
    public int duration() {
        return dives[dives.length - 1].hits + RECOVER + 10;
    }

    private float[] wheel(int t) {
        float a = way * t * 0.07f;
        return new float[]{tx() + sin(a) * ROUND, tz() + cos(a) * ROUND, a + way * PI / 2};
    }

    @Override
    protected void play(int t, Frame f) {
        int i = 0;
        while (i + 1 < dives.length && t >= dives[i + 1].at) i++;
        Dive dive = dives[i];
        if (t >= dive.commits && !dive.locked) {
            dive.locked = true;
            float[] p = wheel(dive.commits);
            dive.fromX = p[0];
            dive.fromZ = p[1];
            dive.x = tx();
            dive.z = tz();
            float gap = Math.max(0.1f, far(dive.fromX, dive.fromZ, dive.x, dive.z));
            dive.dx = (dive.x - dive.fromX) / gap;
            dive.dz = (dive.z - dive.fromZ) / gap;
            float r = 1.15f * stage.size();
            blow(t, dive.hits, 3, new Hit.Circle(dive.x, dive.z, r, 0, 3));
            // It skims on along the floor, so straight ahead is no way out
            blow(t, dive.hits + 2, 3, new Hit.Lane(dive.x, dive.z, dive.x + dive.dx * 3.2f, dive.z + dive.dz * 3.2f, r * 1.3f, 0, 2));
            f.sound("entity.phantom.swoop", dive.x, 4, dive.z, 3, 0.8f);
        }
        float[] p = wheel(t);
        float x = p[0], z = p[1], y = HIGH + sin(t * 0.11) * 0.3f, yaw = p[2], pitch = 0;
        float flap = sin(t * 0.45) * 0.55f, fold = 0;
        boolean glare = false;
        int feintFrom = dive.commits - FEINT;
        if (dive.feints && t >= feintFrom && t < dive.commits) {
            // Drops half way, then thinks again
            float u = (t - feintFrom) / (float) FEINT;
            float down = sin(PI * u);
            x = lerp(p[0], tx(), down * 0.55f);
            z = lerp(p[1], tz(), down * 0.55f);
            y -= down * 2.6f;
            yaw = heading(tx() - p[0], tz() - p[1]);
            pitch = u < 0.5f ? 0.5f : -0.5f;
            fold = down * 0.7f;
            if (t == feintFrom) f.sound("entity.phantom.flap", x, y, z, 3, 0.6f);
        } else if (dive.locked) {
            glare = t < dive.hits + 3;
            yaw = heading(dive.dx, dive.dz);
            if (t <= dive.hits) {
                float u = (t - dive.commits) / (float) drop;
                x = lerp(dive.fromX, dive.x, u);
                z = lerp(dive.fromZ, dive.z, u);
                y = lerp(HIGH, 1.1f, u * u);
                pitch = 0.75f * sin(PI * 0.5f * u);
                fold = smooth(u * 2);
            } else if (t <= dive.hits + 5) {
                float u = (t - dive.hits) / 5f;
                x = dive.x + dive.dx * 3.2f * u;
                z = dive.z + dive.dz * 3.2f * u;
                y = 1.1f;
                fold = 0.3f;
                if (t == dive.hits + 1) burst(f, dive.x, 0.3f, dive.z, 1.5f);
            } else {
                float u = smooth((t - dive.hits - 5) / (float) (RECOVER - 5));
                x = lerp(dive.x + dive.dx * 3.2f, p[0], u);
                z = lerp(dive.z + dive.dz * 3.2f, p[1], u);
                y = lerp(1.1f, HIGH, u);
                pitch = -0.4f * (1 - u);
            }
        }
        y += 6 * (1 - smooth(t / 18f));
        float wingAngle = lerp(flap, 0, fold);
        float swept = fold * 1.0f;
        on(f, body).at(x, y, z).rotY(yaw).rotX(pitch);
        float hx = x + sin(yaw) * 0.95f * stage.size(), hz = z + cos(yaw) * 0.95f * stage.size();
        float hy = y + 0.45f * stage.size() - sin(pitch) * 0.9f;
        on(f, head).at(hx, hy, hz).rotY(yaw).rotX(pitch * 0.4f);
        on(f, eyes).at(hx, hy, hz).rotY(yaw).rotX(pitch * 0.4f).scale(glare ? 1.25f : 1);
        on(f, leftWing).at(x, y + 0.2f, z).rotY(yaw).rotY(-swept).rotZ(-wingAngle);
        on(f, rightWing).at(x, y + 0.2f, z).rotY(yaw).rotY(swept).rotZ(wingAngle);
        on(f, talons).at(x, y, z).rotY(yaw).rotX(dive.locked && t <= dive.hits && t > dive.commits ? -0.6f : 0);
        on(f, shadow).at(x, 0, z).scale(clamp(1.3f - y * 0.1f, 0.5f, 1.2f));
        if (t % 8 == 0 && !dive.locked) f.sound("entity.phantom.flap", x, y, z, 1.6f, 0.7f);
        if (dive.locked && t <= dive.hits && t % 2 == 0) {
            dustRing(f, FROST, dive.x, 0.15f, dive.z, 1.1f * stage.size(), 14);
            f.particle("SNOWFLAKE", x, y, z, 4, 0.6f);
        }
    }
}
