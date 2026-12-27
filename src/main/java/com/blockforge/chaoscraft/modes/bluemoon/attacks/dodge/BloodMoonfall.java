package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Boss move. The moon turns to blood, hunts you from above, stops, and comes down. Run out from under
 * it, jump the three shockwaves, and do not be on the ring where the splinters erupt.
 */
final class BloodMoonfall extends ZoneScript {
    private static final float CRATER = 4.2f, RIM = 7.4f, YARD = 11, HIGH = 15, WAVE = 0.5f;
    private static final int SPLINTERS = 16;

    private Bone moon, corona, shadow, rim, broken;
    private Bone[][] waves;
    private final Bone[] splinters = new Bone[SPLINTERS];
    private int falls, cycle, rings;
    private float[] x, z;
    private boolean[] aimed;
    private float huntX, huntZ;

    @Override
    protected void build() {
        falls = Math.round(stage.option("falls"));
        rings = Math.round(stage.option("waves"));
        waves = new Bone[rings][26];
        cycle = stage.warn() + 92 + Math.max(0, rings - 3) * 16;
        x = new float[falls];
        z = new float[falls];
        aimed = new boolean[falls];
        float s = stage.size();
        moon = bone();
        Lunar.moon(moon, "redstone_block", "nether_wart_block", 3.4f * s, 60);
        corona = bone();
        for (int i = 0; i < 16; i++) {
            float a = Lunar.TAU * i / 16;
            corona.add(Lunar.box(i % 2 == 0 ? "red_stained_glass" : "orange_stained_glass",
                    sin(a) * 4.6f * s, 0, cos(a) * 4.6f * s, 0.35f, 0.35f, i % 2 == 0 ? 2f : 1.2f).rotY(a));
        }
        shadow = bone();
        Lunar.ghosts(shadow, Shapes.disc("black_stained_glass", CRATER * s - 0.3f, 0.05f, 0.05f, 7));
        Lunar.floorRing(shadow, "red_concrete", CRATER * s, 30);
        rim = bone();
        Lunar.floorRing(rim, "red_nether_bricks", RIM, 40);
        broken = bone();
        Lunar.ghosts(broken, Shapes.ring("netherrack", 3.4f * s, 22, 1f, 1f, 0.5f));
        Lunar.ghosts(broken, Shapes.disc("magma_block", 2.6f * s, 0.14f, 0.06f, 5));
        for (int w = 0; w < rings; w++) {
            for (int i = 0; i < 26; i++) waves[w][i] = Lunar.link(bone(), "red_stained_glass", 0.42f);
        }
        for (int i = 0; i < SPLINTERS; i++) {
            splinters[i] = bone();
            Lunar.spike(splinters[i], "red_nether_bricks", "shroomlight", 0, 0, 3.4f, 0.9f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int locks(int i) {
        return i * cycle + stage.warn();
    }

    private int lands(int i) {
        return locks(i) + 26;
    }

    @Override
    public int duration() {
        return lands(falls - 1) + Math.max(56, 8 + (rings - 1) * 16 + 30);
    }

    private Hit.Ring wave(int fall, int w, int t) {
        float r = CRATER * stage.size() + (t - lands(fall) - 8 - w * 16) * WAVE;
        if (!aimed[fall] || t < lands(fall) + 8 + w * 16 || r > 16) return new Hit.Ring(0, -1000, 0, 0, 0, 0);
        return new Hit.Ring(x[fall], z[fall], r, 0.45f, 0, 0.6f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < falls; i++) {
            for (int w = 0; w < rings; w++) hits.add(wave(i, w, t));
            if (!aimed[i]) continue;
            if (t >= lands(i) && t <= lands(i) + 3) hits.add(new Hit.Circle(x[i], z[i], CRATER * stage.size(), 0, 5));
            // The splinters erupt round the rim once the waves have gone by
            if (t >= lands(i) + 34 && t <= lands(i) + 37) {
                hits.add(new Hit.Sector(x[i], z[i], RIM - 0.9f, RIM + 0.9f, -Lunar.PI, Lunar.PI, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected int lead() {
        return 26;
    }

    @Override
    protected void show(int t, Frame f) {
        int now = Math.min(falls - 1, t / cycle);
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        if (t < locks(now)) {
            float dx = px - huntX, dz = pz - huntZ;
            float far = (float) Math.hypot(dx, dz);
            float step = Math.min(far, 0.22f);
            if (far > 0.01f) {
                huntX += dx / far * step;
                huntZ += dz / far * step;
            }
        }
        if (t == locks(now) && !aimed[now]) {
            x[now] = px;
            z[now] = pz;
            huntX = px;
            huntZ = pz;
            aimed[now] = true;
            replan();
            f.notice("THE MOON FALLS", Lunar.BLOOD);
            f.sound("entity.wither.spawn", px, 8, pz, 1.4f, 0.6f);
        }
        boolean falling = t >= locks(now) && t <= lands(now);
        float drop = clamp01((t - locks(now) - 6) / (float) (lands(now) - locks(now) - 6));
        float grow = smooth((t - now * cycle) / (float) Math.max(10, stage.warn() - 6));
        Frame.State body = f.bone(moon), crown = f.bone(corona), mark = f.bone(shadow);
        float mx = aimed[now] && t >= locks(now) ? x[now] : huntX, mz = aimed[now] && t >= locks(now) ? z[now] : huntZ;
        float y = lerp(HIGH, 1.6f, drop * drop * drop);
        if (t > lands(now)) {
            body.hide();
            crown.hide();
            mark.hide();
        } else {
            float shake = falling && drop == 0 ? 0.25f * sin(t * 2.7f) : 0;
            body.at(mx + shake, y, mz).rotY(t * 0.04).scale(Math.max(0.05f, grow));
            crown.at(mx, y, mz).rotY(-t * 0.09).scale(Math.max(0.05f, grow * (1 + 0.1f * sin(t * 0.6f))));
            mark.at(mx, 0, mz).rotY(t * 0.03);
            if (t % 2 == 0) f.dust(Lunar.BLOOD, mx, y - 3, mz, 8, 1.6f, 2f);
            if (t < locks(now) && (t - now * cycle) % 20 == 0) f.sound("entity.warden.heartbeat", mx, 4, mz, 4f, 0.6f);
        }
        Frame.State crater = f.bone(broken), edge = f.bone(rim);
        if (aimed[now] && t > lands(now) && t < lands(now) + 50) {
            float cool = 1 - smooth((t - lands(now) - 38) / 12f);
            crater.at(x[now], 0, z[now]).scale(1, Math.max(0.05f, cool), 1);
        } else {
            crater.hide();
        }
        if (aimed[now] && t >= locks(now) && t <= lands(now) + 37) edge.at(x[now], 0, z[now]);
        else edge.hide();
        for (int i = 0; i < SPLINTERS; i++) {
            Frame.State spike = f.bone(splinters[i]);
            int since = t - lands(now) - 34;
            if (!aimed[now] || since < 0 || since > 14) {
                spike.hide();
                continue;
            }
            float a = Lunar.TAU * i / SPLINTERS;
            float up = smooth(since / 3f) * (1 - smooth((since - 8) / 6f));
            spike.at(x[now] + sin(a) * RIM, 0, z[now] + cos(a) * RIM).scale(1.2f, Math.max(0.05f, up), 1.2f);
            if (since == 0 && i % 2 == 0) f.particle("FLAME", x[now] + sin(a) * RIM, 1, z[now] + cos(a) * RIM, 8, 0.5f);
        }
        for (int w = 0; w < rings; w++) {
            Hit.Ring ring = wave(now, w, t);
            for (int i = 0; i < 26; i++) {
                Frame.State piece = f.bone(waves[w][i]);
                if (ring.width() == 0) {
                    piece.hide();
                    continue;
                }
                float a = Lunar.TAU * i / 26, b = Lunar.TAU * (i + 1) / 26;
                Lunar.stretch(piece, ring.x() + sin(a) * ring.radius(), 0.28f, ring.z() + cos(a) * ring.radius(),
                        ring.x() + sin(b) * ring.radius(), 0.28f, ring.z() + cos(b) * ring.radius());
            }
            if (t == lands(now) + 8 + w * 16) f.sound("entity.warden.sonic_boom", x[now], 1, z[now], 3f, 0.6f + w * 0.2f);
        }
        if (t == lands(now)) {
            f.sound("entity.generic.explode", x[now], 1, z[now], 6f, 0.5f);
            f.sound("item.mace.smash_ground_heavy", x[now], 1, z[now], 6f, 0.5f);
            f.particle("EXPLOSION_EMITTER", x[now], 1, z[now], 3, 1.5f);
            f.particle("LARGE_SMOKE", x[now], 1, z[now], 60, 2.5f);
        }
        if (t == lands(now) + 34) f.sound("entity.evoker_fangs.attack", x[now], 1, z[now], 5f, 0.5f);
    }

    @Override
    protected int warningColour() {
        return Lunar.BLOOD;
    }
}
