package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A spinning pit of cold drags everyone inward while slabs of ice orbit it: the low ones are for
 * jumping, the high ones for ducking. Fight the pull, and mind which is coming.
 */
public class PolarVortex extends ZoneScript {
    private static final float CZ = 6, YARD = 9.2f;

    private record Floe(float radius, float angle, float speed, boolean high) {}

    private Floe[] floes;
    private Bone[] bones;
    /** Half the length of a slab, shorter when the rings crowd each other so two never cover one spot. */
    private float half;
    private Bone eye, funnel, rim;

    @Override
    protected void build() {
        int orbits = Math.round(stage.option("orbits"));
        half = Math.min(0.75f, 5.3f / Math.max(1, orbits - 1) / 2 - 0.55f);
        floes = new Floe[orbits * 3];
        bones = new Bone[floes.length];
        for (int o = 0; o < orbits; o++) {
            float radius = 3.6f + o * (5.3f / Math.max(1, orbits - 1));
            float speed = (o % 2 == 0 ? 1 : -1) * 0.17f / radius * clamp(stage.speed(), 0.85f, 1.3f);
            float start = (float) (stage.random.nextDouble() * Math.PI * 2);
            int high = stage.random.nextInt(2);
            for (int k = 0; k < 3; k++) {
                int i = o * 3 + k;
                floes[i] = new Floe(radius, start + k * (float) (Math.PI * 2 / 3), speed, (k + high) % 2 == 0);
                // Each slab lies across its path, so it can be hopped or ducked as it arrives
                Bone bone = bones[i] = bone();
                if (floes[i].high) {
                    box(bone, "blue_ice", 0, 1.95f, 0, 2.0f, 0.45f, 0.5f);
                    box(bone, "snow_block", 0, 2.24f, 0, 1.8f, 0.18f, 0.46f);
                    for (int c = -2; c <= 2; c++) icicle(bone, c * 0.42f, 1.75f, 0, 0.2f, 0.14f);
                } else {
                    box(bone, "packed_ice", 0, 0.25f, 0, 2.0f, 0.5f, 0.45f);
                    for (int c = -2; c <= 2; c++) spike(bone, c * 0.42f, 0.35f, 0, 0.3f, 0.14f);
                    box(bone, "redstone_block", 0, 0.25f, 0, 2.04f, 0.08f, 0.5f);
                }
            }
        }
        eye = bone();
        disc(eye, "black_concrete", 1.9f, 0.05f, 0.04f, 4);
        ring(eye, "blue_stained_glass", 2.0f, 18, 0.3f, 0.3f, 0.2f);
        funnel = bone();
        for (int i = 0; i < 24; i++) {
            float y = i * 0.28f;
            float r = 0.6f + i * 0.1f;
            double a = i * 0.9;
            box(funnel, i % 3 == 0 ? "white_stained_glass" : "light_blue_stained_glass", sin(a) * r, y + 0.3f, cos(a) * r,
                    1.1f, 0.18f, 0.28f).rotY(a + Math.PI / 2);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
        for (var part : rim.parts) part.center.z += CZ;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 12;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, CZ, YARD);
    }

    private float[] at(Floe floe, int t) {
        float a = floe.angle + (t - stage.warn()) * floe.speed;
        return new float[]{sin(a) * floe.radius, CZ + cos(a) * floe.radius, a};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= duration() - 12) return hits;
        for (Floe floe : floes) {
            float[] p = at(floe, t);
            float ox = sin(p[2]), oz = cos(p[2]);
            float low = floe.high ? 1.55f : 0, top = floe.high ? 2.4f : 0.55f;
            hits.add(new Hit.Lane(p[0] - ox * half, p[1] - oz * half, p[0] + ox * half, p[1] + oz * half, 0.5f, low, top));
        }
        hits.add(new Hit.Circle(0, CZ, 1.9f, 0, 4));
        return hits;
    }

    /** Also ducks a little early for high ice, since the drag keeps shifting where you stand. */
    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        float dx = me.pos.x, dz = me.pos.z - CZ;
        float d = Math.max(0.1f, length(dx, dz));
        // Standing still means leaning against the pull
        if (coach.x() == null && d > 1.5f) {
            Coach lean = Coach.go(me.pos.x + dx / d * 0.05f, me.pos.z + dz / d * 0.05f, coach.tip());
            if (coach.jump()) lean = lean.andJump();
            if (coach.sneak()) lean = lean.andSneak();
            coach = lean;
        }
        for (int ahead = 0; ahead <= 3; ahead++) {
            for (Hit hit : at(t + ahead)) {
                if (!(hit instanceof Hit.Lane lane)) continue;
                float gap = fromLine(me.pos.x, me.pos.z, lane.x1(), lane.z1(), lane.x2(), lane.z2());
                if (lane.yMin() > 1 && gap < 0.95f) return coach.andSneak();
                if (lane.yMin() < 1 && ahead <= 2 && gap < 0.56f && me.air <= 0.001f) coach = coach.andJump();
            }
        }
        return coach;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        f.bone(eye).at(0, 0, CZ).rotY(t * 0.14).scale(rise, 1, rise);
        f.bone(funnel).at(0, -7 * (1 - rise), CZ).rotY(t * 0.25);
        boolean live = t >= stage.warn() && t < duration() - 12;
        for (int i = 0; i < floes.length; i++) {
            float[] p = at(floes[i], Math.max(t, stage.warn()));
            Frame.State state = f.bone(bones[i]).at(p[0], 0, p[1]).rotY(p[2] + Math.PI / 2);
            float grow = Math.max(0.05f, rise);
            state.scale(grow * (half + 0.25f), grow, grow);
            if (t >= duration() - 12) state.hide();
            if (live && (t + i * 3) % 8 == 0) frost(f, p[0], floes[i].high ? 2 : 0.4f, p[1], 3, 0.5f);
        }
        if (t == 4) f.notice("The cold drags you in: jump the low ice, duck the high", 0x9FE8FF);
        if (t % 40 == 0) f.sound("block.conduit.ambient", 0, 1, CZ, 4f, 0.6f);
        if (t % 9 == 0) f.sound("entity.breeze.idle_air", 0, 2, CZ, 2.5f, 0.6f);
        if (t % 2 == 0) {
            double a = t * 0.33;
            for (int i = 0; i < 4; i++) {
                float r = 9 - (t * 0.3f + i * 2.2f) % 7.5f;
                f.particle("SNOWFLAKE", sin(a + i * 1.57 + r * 0.4) * r, 0.3f, CZ + cos(a + i * 1.57 + r * 0.4) * r, 4, 0.2f);
            }
        }
        if (live && t % 3 == 0) {
            // A steady drag toward the middle, felt by everyone in the yard
            for (Actor actor : stage.actors) {
                float dx = -actor.pos.x, dz = CZ - actor.pos.z;
                float d = length(dx, dz);
                if (d > 1.5f && d < YARD + 1) f.push(actor.pos.x, actor.pos.z, 0.3f, dx / d * 0.07f, 0, dz / d * 0.07f);
            }
        }
        if (live && t % 20 == 0) chill(f, 2, 0, CZ, 4);
    }
}
