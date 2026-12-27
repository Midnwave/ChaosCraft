package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Boss move. A mouth as wide as a house opens under you and drags you to its throat. Sprint out past
 * the teeth before it shuts, then thread between the splinters it spits.
 */
final class MawOfNight extends ZoneScript {
    private static final float BITE = 4.6f, YARD = 10;
    private static final int TEETH = 14, PULL = 26;

    private Bone throat, tongue;
    private final Bone[] jaws = new Bone[2];
    private final Bone[] eyes = new Bone[2];
    private Bone[] shards;
    private int bites, cycle, splinters;
    private float[] x, z, turn;
    private boolean[] aimed;

    @Override
    protected void build() {
        bites = Math.round(stage.option("bites"));
        splinters = Math.round(stage.option("splinters"));
        shards = new Bone[splinters];
        cycle = stage.warn() + PULL + 40;
        x = new float[bites];
        z = new float[bites];
        turn = new float[bites];
        aimed = new boolean[bites];
        for (int i = 0; i < bites; i++) turn[i] = stage.random.nextFloat() * Lunar.TAU;
        float s = stage.size();
        float r = BITE * s;
        throat = bone();
        Lunar.ghosts(throat, Shapes.disc("black_concrete", r - 0.2f, 0.06f, 0.05f, 7));
        Lunar.ghosts(throat, Shapes.disc("crimson_hyphae", r * 0.45f, 0.08f, 0.09f, 4));
        tongue = bone();
        for (int i = 0; i < 7; i++) {
            float w = 1.5f - i * 0.16f;
            tongue.add(Lunar.box("nether_wart_block", sin(i * 0.8f) * 0.35f, 0.2f + i * 0.05f, -1.8f + i * 0.6f, w, 0.25f, 0.65f));
        }
        for (int half = 0; half < 2; half++) {
            jaws[half] = bone();
            for (int i = 0; i < TEETH; i++) {
                // Half of a ring, hinged along the x axis
                float a = -Lunar.PI / 2 + Lunar.PI * (i + 0.5f) / TEETH;
                float px = sin(a) * r, pz = cos(a) * r * (half == 0 ? 1 : -1);
                jaws[half].add(Lunar.box("sculk", px, 0.2f, pz, r * 0.26f, 0.55f, r * 0.26f).rotY(a));
                jaws[half].add(Lunar.box("crimson_hyphae", px * 0.9f, 0.3f, pz * 0.9f, r * 0.2f, 0.3f, r * 0.2f).rotY(a));
                float tall = i % 2 == 0 ? 2f : 1.2f;
                jaws[half].add(Lunar.box("bone_block", px * 0.94f, 0.45f + tall * 0.3f, pz * 0.94f, 0.55f, tall * 0.6f, 0.55f).rotY(i));
                jaws[half].add(Lunar.box("quartz_block", px * 0.92f, 0.45f + tall * 0.75f, pz * 0.92f, 0.3f, tall * 0.35f, 0.3f).rotY(i));
                jaws[half].add(Lunar.box("end_rod", px * 0.9f, 0.45f + tall, pz * 0.9f, 0.6f, 0.7f, 0.6f));
            }
        }
        for (int k = 0; k < 2; k++) {
            eyes[k] = bone();
            Lunar.orb(eyes[k], "shroomlight", 0.55f, 0, 0, 0);
            eyes[k].add(Lunar.box("black_concrete", 0, 0, -0.55f, 0.16f, 0.7f, 0.12f));
        }
        for (int i = 0; i < splinters; i++) {
            shards[i] = bone();
            for (int k = 0; k < 6; k++) {
                float h = 1.4f - k * 0.14f;
                shards[i].add(Lunar.box(k % 2 == 0 ? "bone_block" : "sculk", 0, h / 2, k * 1.4f - 3.5f, 0.55f, h, 0.55f).rotY(k).rotX(0.3));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int opens(int i) {
        return i * cycle;
    }

    private int snaps(int i) {
        return opens(i) + stage.warn() + PULL;
    }

    @Override
    public int duration() {
        return snaps(bites - 1) + 44;
    }

    private Hit.Lane spit(int bite, int i) {
        float a = turn[bite] + Lunar.TAU * i / splinters;
        return new Hit.Lane(x[bite] + sin(a) * 2, z[bite] + cos(a) * 2, x[bite] + sin(a) * 13, z[bite] + cos(a) * 13,
                1.1f * stage.size(), 0, 2.4f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < bites; i++) {
            if (!aimed[i]) continue;
            if (t >= snaps(i) && t <= snaps(i) + 4) hits.add(new Hit.Circle(x[i], z[i], BITE * stage.size(), 0, 4));
            if (t >= snaps(i) + 24 && t <= snaps(i) + 28) {
                for (int k = 0; k < splinters; k++) hits.add(spit(i, k));
            }
        }
        return hits;
    }

    @Override
    protected int lead() {
        return 30;
    }

    @Override
    protected void show(int t, Frame f) {
        int now = Math.min(bites - 1, t / cycle);
        if (t == opens(now) && !aimed[now]) {
            x[now] = stage.target.pos.x;
            z[now] = stage.target.pos.z;
            aimed[now] = true;
            replan();
            f.notice("Something opens beneath you", Lunar.BLOOD);
            f.sound("entity.warden.emerge", x[now], 0, z[now], 3f, 0.6f);
        }
        float cx = x[now], cz = z[now];
        float open = smooth((t - opens(now)) / (float) Math.max(10, stage.warn() - 4));
        float snap = smooth((t - snaps(now) + 4) / 4f);
        float gone = smooth((t - snaps(now) - 30) / 10f);
        float scale = Math.max(0.01f, open * (1 - gone));
        f.bone(throat).at(cx, 0, cz).scale(scale, 1, scale).rotY(t * 0.01);
        f.bone(tongue).at(cx, -0.2f + 0.1f * sin(t * 0.3f), cz).rotY(sin(t * 0.12f) * 0.6f).scale(Math.max(0.01f, scale * (1 - snap)));
        float quiver = t > snaps(now) - 16 && snap == 0 ? 0.05f * sin(t * 2.4f) : 0;
        for (int half = 0; half < 2; half++) {
            float side = half == 0 ? 1 : -1;
            float lift = lerp(0.12f, 1.42f, snap) + quiver;
            f.bone(jaws[half]).at(cx, -1.8f * (1 - open) - 2f * gone, cz).rotX(-side * lift);
        }
        for (int k = 0; k < 2; k++) {
            float side = k * 2 - 1;
            Frame.State eye = f.bone(eyes[k]);
            if (snap > 0.5f) eye.hide();
            else eye.at(cx + side * 2.6f, 3.2f + 0.3f * sin(t * 0.15f + k), cz + BITE + 1).scale(scale);
        }
        for (int i = 0; i < splinters; i++) {
            Frame.State shard = f.bone(shards[i]);
            int since = t - snaps(now) - 24;
            if (since < 0 || since > 14) {
                shard.hide();
                continue;
            }
            float a = turn[now] + Lunar.TAU * i / splinters;
            float up = smooth(since / 3f) * (1 - smooth((since - 8) / 6f));
            shard.at(cx + sin(a) * 7.5f, 0, cz + cos(a) * 7.5f).rotY(a).scale(1.2f, Math.max(0.05f, up * 1.6f), 1.6f);
        }
        if (t >= stage.warn() / 2 + opens(now) && t < snaps(now) && t % 5 == 0) {
            for (Actor actor : stage.actors) {
                float dx = cx - actor.pos.x, dz = cz - actor.pos.z;
                float far = (float) Math.hypot(dx, dz);
                if (far < 0.6f || far > 8) continue;
                f.push(actor.pos.x, actor.pos.z, 0.2f, dx / far * 0.11f, 0, dz / far * 0.11f);
            }
            f.particle("REVERSE_PORTAL", cx, 0.6f, cz, 24, 1.8f);
        }
        if (t == snaps(now) - 16) f.sound("entity.warden.sonic_charge", cx, 1, cz, 4f, 0.5f);
        if (t == snaps(now)) {
            f.sound("entity.evoker_fangs.attack", cx, 1, cz, 6f, 0.4f);
            f.sound("item.mace.smash_ground_heavy", cx, 1, cz, 5f, 0.6f);
            f.particle("SCULK_SOUL", cx, 2, cz, 30, 1.6f);
        }
        if (t == snaps(now) + 24) {
            f.sound("entity.wither.break_block", cx, 1, cz, 3f, 0.7f);
            for (int i = 0; i < splinters; i++) {
                float a = turn[now] + Lunar.TAU * i / splinters;
                for (int k = 3; k <= 11; k += 4) f.particle("SMOKE", cx + sin(a) * k, 0.6f, cz + cos(a) * k, 8, 0.4f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        int now = Math.min(bites - 1, t / cycle);
        if (aimed[now] && t < snaps(now) + 4) {
            float dx = me.pos.x - x[now], dz = me.pos.z - z[now];
            float far = (float) Math.hypot(dx, dz);
            float out = BITE * stage.size() + 1.4f;
            if (far < out) {
                // Away from the middle, or toward the middle of the yard from dead centre
                float a = far > 0.3f && Math.hypot(x[now] + dx / far * out, z[now] + dz / far * out) < YARD - 0.5f
                        ? Lunar.heading(dx, dz) : Lunar.heading(-x[now] + 0.01f, -z[now]);
                return Coach.run(x[now] + sin(a) * out, z[now] + cos(a) * out, "Sprint out of the jaws!");
            }
        }
        return super.coach(t, me);
    }

    @Override
    protected int warningColour() {
        return Lunar.BLOOD;
    }
}
