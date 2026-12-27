package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The head of an ice wyrm coils up beside you and breathes, sweeping round. Run ahead of the breath and
 * stay close in, where the circle is short. When it draws breath, watch which side it turns to.
 */
final class WyrmBreath extends Snap {
    private static final float HX = 0, HZ = 2.8f, REACH = 7, INNER = 1.4f, OUTER = 5.5f, BEHIND = 1.5f;
    private static final int INHALE = 16, TURN = 3, SHARDS = 6;

    private static final class Breath {
        int at, starts, ends, way;
        float from;
        boolean aimed;
    }

    private Breath[] breaths;
    private float rate, cone;
    private Bone coil, head, jaw;
    private final Bone[] edges = new Bone[SHARDS * 2];

    @Override
    protected void build() {
        rate = clamp(stage.option("sweep-speed") * (float) Math.sqrt(stage.speed()), 0.04f, 0.085f);
        cone = stage.option("cone") * clamp(stage.size(), 0.8f, 1.2f);
        breaths = new Breath[Math.round(stage.option("breaths"))];
        int sweepTicks = Math.round(3.6f / rate);
        int t = stage.warn() - INHALE;
        for (int i = 0; i < breaths.length; i++) {
            Breath breath = new Breath();
            breath.at = t;
            breath.starts = t + INHALE;
            breath.ends = breath.starts + sweepTicks;
            breath.way = stage.random.nextBoolean() ? 1 : -1;
            t = breath.ends + TURN;
            breaths[i] = breath;
        }
        coil = bone();
        for (int k = 0; k < 9; k++) {
            float a = k * 0.9f;
            float r = 0.75f - k * 0.04f;
            coil.add(box(k % 2 == 0 ? "packed_ice" : "blue_ice", sin(a) * r * 0.5f, 0.18f + k * 0.2f, cos(a) * r * 0.5f,
                    1.5f - k * 0.1f, 0.34f, 0.8f).rotY(a));
        }
        float s = stage.size();
        head = bone();
        head.add(box("blue_ice", 0, 0, 0.05f, 0.95f * s, 0.6f * s, 0.95f * s));
        head.add(box("packed_ice", 0, 0.1f * s, 0.8f * s, 0.62f * s, 0.34f * s, 0.75f * s));
        for (int side = -1; side <= 1; side += 2) {
            head.add(box("sea_lantern", side * 0.4f * s, 0.2f * s, 0.45f * s, 0.18f * s, 0.14f * s, 0.14f * s));
            head.add(box("quartz_block", side * 0.34f * s, 0.55f * s, -0.4f * s, 0.16f, 0.16f, 0.9f * s).rotX(0.55).rotY(side * 0.3));
            head.add(box("light_blue_stained_glass", side * 0.68f * s, 0.05f, -0.2f * s, 0.55f * s, 0.55f * s, 0.08f).rotY(side * 0.7));
            for (int k = 0; k < 3; k++) {
                head.add(box("quartz_block", side * 0.26f * s, -0.12f * s, (0.55f + k * 0.24f) * s, 0.08f, 0.18f, 0.08f));
            }
        }
        jaw = bone();
        jaw.add(box("packed_ice", 0, 0, 0.55f * s, 0.6f * s, 0.16f * s, 1.1f * s));
        for (int i = 0; i < edges.length; i++) {
            edges[i] = bone();
            spike(edges[i], "light_blue_stained_glass", "packed_ice", 0, 0, 0, 1.0f, 0.36f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(HX, HZ, INNER, OUTER);
    }

    @Override
    public int duration() {
        return breaths[breaths.length - 1].ends + 14;
    }

    private Breath current(int t) {
        Breath found = null;
        for (Breath breath : breaths) {
            if (t >= breath.at) found = breath;
        }
        return found;
    }

    private float angle(Breath breath, int t) {
        return breath.from + breath.way * rate * Math.max(0, t - breath.starts);
    }

    private Hit breathing(Breath breath, int t) {
        float a = angle(breath, t);
        return new Hit.Sector(HX, HZ, 0, REACH, a - cone / 2, a + cone / 2, 0, 2.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Breath breath = current(t);
        if (breath == null || !breath.aimed) return Coach.NONE;
        float mine = heading(me.pos.x - HX, me.pos.z - HZ);
        float ahead = wrap((mine - angle(breath, t)) * breath.way);
        float to = mine;
        if (t < breath.ends && ahead < BEHIND + 0.1f && ahead > -cone / 2 - 0.4f) to = mine + breath.way * 0.45f;
        return Coach.run(HX + sin(to) * 2.4f, HZ + cos(to) * 2.4f, "Run ahead of it!");
    }

    @Override
    protected void play(int t, Frame f) {
        Breath breath = current(t);
        if (breath != null && !breath.aimed) {
            breath.aimed = true;
            float mine = heading(tx() - HX, tz() - HZ);
            breath.from = mine - breath.way * BEHIND;
            Breath self = breath;
            sweep(breath.at, breath.starts, breath.ends - breath.starts, breathing(breath, breath.starts), at -> breathing(self, at));
            f.sound("entity.ender_dragon.growl", HX, 2, HZ, 1.6f, 1.6f);
        }
        float up = smooth(t / 18f);
        float a = 0, open = 0.15f, rear = 0;
        boolean blowing = false;
        if (breath != null) {
            float previous = a;
            int n = 0;
            while (breaths[n] != breath) n++;
            if (n > 0) previous = angle(breaths[n - 1], breaths[n - 1].ends);
            else previous = breath.from - 1;
            if (t < breath.starts) {
                float u = smooth((t - breath.at) / (float) (INHALE - 4));
                a = previous + wrap(breath.from - previous) * u;
                rear = 0.45f * u;
                open = 0.15f + 0.25f * u;
                if (t % 3 == 0) f.particle("SNOWFLAKE", HX + sin(a) * 2, 2.2f, HZ + cos(a) * 2, 6, 0.6f);
            } else {
                a = angle(breath, t);
                blowing = t < breath.ends;
                open = blowing ? 0.65f : 0.15f;
            }
            if (t == breath.starts) f.sound("entity.ender_dragon.flap", HX, 2, HZ, 3, 0.7f);
        }
        float y = 2.15f - 4 * (1 - up);
        float nx = HX + sin(a) * 0.5f, nz = HZ + cos(a) * 0.5f;
        on(f, coil).at(HX, -4 * (1 - up), HZ).rotY(a * 0.3);
        on(f, head).at(nx, y + rear, nz).rotY(a).rotX(-rear + (blowing ? 0.18f : 0));
        on(f, jaw).at(nx, y + rear - 0.36f * stage.size(), nz).rotY(a).rotX(-rear + open);
        if (breath == null) return;
        boolean showing = blowing || t < breath.starts && t > breath.at + 4;
        if (showing) {
            float grow = blowing ? 1 : 0.35f;
            float mid = blowing ? a : breath.from;
            for (int i = 0; i < SHARDS; i++) {
                float r = 1.6f + i * 1.05f;
                for (int side = 0; side < 2; side++) {
                    float b = mid + (side == 0 ? -cone / 2 : cone / 2);
                    on(f, edges[i * 2 + side]).at(HX + sin(b) * r, 0, HZ + cos(b) * r).rotY(b).scale(1, grow, 1);
                }
            }
        }
        if (blowing) {
            for (int k = 1; k <= 7; k++) {
                float r = k * 0.95f;
                float wobble = sin(t * 1.3 + k * 2) * cone * 0.3f;
                f.particle("SNOWFLAKE", HX + sin(a + wobble) * r, 1.0f, HZ + cos(a + wobble) * r, 6, 0.25f);
                if (t % 3 == 0) f.dust(FROST, HX + sin(a - wobble) * r, 0.4f, HZ + cos(a - wobble) * r, 2, 0.3f, 1.8f);
            }
            if (t % 7 == 0) f.sound("block.powder_snow.step", HX + sin(a) * 2, 1, HZ + cos(a) * 2, 3, 0.6f);
        }
    }
}
