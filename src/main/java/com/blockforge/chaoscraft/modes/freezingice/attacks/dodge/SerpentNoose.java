package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A serpent of ice draws a loop around you. Get out before the loop closes and crushes, hop its tail as
 * it lashes round, then get clear of where the head strikes.
 */
public class SerpentNoose extends ZoneScript {
    private static final int SEGMENTS = 14, SQUEEZE = 24;
    private static final float YARD = 10;

    private float radius, spin;
    private int draw, lash;
    private Vector3f[] centres, aims;
    private float[] from;
    private final Bone[] body = new Bone[SEGMENTS];
    private Bone head, jaw, tail, rim;

    @Override
    protected void build() {
        radius = 4.6f * clamp(stage.size(), 0.85f, 1.2f);
        draw = Math.max(30, Math.round(42 / stage.speed()));
        lash = Math.max(22, Math.round(30 / stage.speed()));
        spin = stage.random.nextBoolean() ? 1 : -1;
        int coils = Math.round(stage.option("coils"));
        centres = new Vector3f[coils];
        aims = new Vector3f[coils];
        from = new float[coils];
        for (int i = 0; i < coils; i++) from[i] = (float) (stage.random.nextDouble() * Math.PI * 2);

        for (int i = 0; i < SEGMENTS; i++) {
            Bone segment = body[i] = bone();
            float w = 1.15f - 0.3f * i / SEGMENTS;
            box(segment, i % 2 == 0 ? "packed_ice" : "blue_ice", 0, w * 0.55f, 0, w, w, 1.9f);
            box(segment, "snow_block", 0, w * 1.05f, 0, w * 0.6f, 0.16f, 1.7f);
            spike(segment, 0, w * 1.1f, 0, 0.8f, 0.3f);
            box(segment, "light_blue_concrete", 0, 0.12f, 0, w * 0.8f, 0.24f, 1.8f);
        }
        head = bone();
        box(head, "blue_ice", 0, 1.3f, 0.2f, 1.7f, 1.0f, 2.0f);
        box(head, "packed_ice", 0, 1.6f, 1.3f, 1.2f, 0.55f, 0.9f);
        for (int side = -1; side <= 1; side += 2) {
            box(head, "sea_lantern", side * 0.62f, 1.75f, 0.85f, 0.45f, 0.35f, 0.35f).glow(0x44FFFF);
            beam(head, "ice", side * 0.6f, 1.8f, -0.3f, side * 1.2f, 2.9f, -1.3f, 0.3f);
            icicle(head, side * 0.45f, 1.35f, 1.65f, 0.8f, 0.24f);
        }
        jaw = bone();
        box(jaw, "packed_ice", 0, 0.35f, 0.9f, 1.3f, 0.35f, 1.8f);
        for (int side = -1; side <= 1; side += 2) spike(jaw, side * 0.45f, 0.5f, 1.55f, 0.55f, 0.2f);
        tail = bone();
        for (int i = 0; i < 9; i++) {
            float w = 0.6f - i * 0.04f;
            box(tail, i % 2 == 0 ? "packed_ice" : "blue_ice", 0, 0.3f, 1 + i * 1.05f, w, 0.55f, 1.15f);
        }
        spike(tail, 0, 0.35f, 10.3f, 0.6f, 0.4f);
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    private int cycle() {
        return draw + SQUEEZE + lash + 34;
    }

    private int startOf(int i) {
        return stage.warn() + i * cycle();
    }

    @Override
    public int duration() {
        return startOf(centres.length) + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float exit(int coil, float toward) {
        return wrap(toward - spin * (float) (Math.PI * 2) * 11.5f / SEGMENTS);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int c = 0; c < centres.length; c++) {
            int into = t - startOf(c);
            if (centres[c] == null || into < 0 || into >= draw) continue;
            if (me.distanceXZ(centres[c].x, centres[c].z) > radius + 1.3f) continue;
            double a = from[c] + spin * Math.PI * 2 * 11.5 / SEGMENTS;
            return Coach.run(centres[c].x + sin(a) * (radius + 2.2f), centres[c].z + cos(a) * (radius + 2.2f),
                    "Out through the gap!");
        }
        return super.coach(t, me);
    }

    private float loop(int into) {
        return into < draw ? radius : lerp(radius, 0.6f, smooth((into - draw) / (float) SQUEEZE));
    }

    private float[] segment(int coil, int i, int into) {
        double a = from[coil] + spin * Math.PI * 2 * i / SEGMENTS;
        float r = loop(into);
        return new float[]{centres[coil].x + sin(a) * r, centres[coil].z + cos(a) * r};
    }

    private int bite(int coil) {
        return draw + SQUEEZE + lash + 10;
    }

    private Hit strike(int coil) {
        Vector3f c = centres[coil], aim = aims[coil];
        float dx = aim.x - c.x, dz = aim.z - c.z;
        float d = length(dx, dz);
        if (d < 0.5f) {
            dx = 0;
            dz = 1;
            d = 1;
        }
        return new Hit.Lane(c.x, c.z, c.x + dx / d * (d + 2.5f), c.z + dz / d * (d + 2.5f), 1.8f, 0, 3);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int c = 0; c < centres.length; c++) {
            int into = t - startOf(c);
            if (centres[c] == null || into < 0 || into >= cycle()) continue;
            if (into < draw + SQUEEZE) {
                int out = into >= draw ? SEGMENTS : 1 + into * SEGMENTS / draw;
                for (int i = 0; i < Math.min(out, SEGMENTS); i++) {
                    float[] at = segment(c, i, into);
                    hits.add(new Hit.Circle(at[0], at[1], 0.7f, 0, 2.2f));
                }
            }
            int whip = into - draw - SQUEEZE;
            if (whip >= 0 && whip < lash) {
                float a = from[c] + spin * (float) (Math.PI * 2) * whip / lash;
                float b = from[c] + spin * (float) (Math.PI * 2) * Math.max(0, whip - 1) / lash;
                hits.add(new Hit.Sector(centres[c].x, centres[c].z, 0.8f, 10.5f, Math.min(a, b) - 0.02f,
                        Math.max(a, b) + 0.02f, 0, 0.65f));
            }
            if (aims[c] != null && into >= bite(c) + lead() / 2 && into < bite(c) + lead() / 2 + 4) hits.add(strike(c));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 14f)), 0);
        int c = -1;
        for (int i = 0; i < centres.length; i++) {
            if (t == startOf(i)) {
                centres[i] = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
                // The loop always closes last on the side facing the middle of the yard
                if (length(centres[i].x, centres[i].z) > 1) from[i] = exit(i, heading(-centres[i].x, -centres[i].z));
                replan();
                f.sound("entity.ender_dragon.growl", centres[i].x, 2, centres[i].z, 1.5f, 1.8f);
            }
            if (t == startOf(i) + bite(i) - 4) {
                aims[i] = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
                replan();
                f.sound("entity.ravager.roar", aims[i].x, 2, aims[i].z, 2f, 1.4f);
            }
            if (t >= startOf(i) && t < startOf(i) + cycle()) c = i;
        }
        if (c < 0) {
            for (Bone b : body) f.bone(b).hide();
            f.bone(head).hide();
            f.bone(jaw).hide();
            f.bone(tail).hide();
            return;
        }
        int into = t - startOf(c);
        int whip = into - draw - SQUEEZE;
        boolean coiled = whip < 0;
        float hx, hz, yaw;
        int out = into >= draw ? SEGMENTS : 1 + into * SEGMENTS / draw;
        for (int i = 0; i < SEGMENTS; i++) {
            Frame.State state = f.bone(body[i]);
            if (!coiled || i >= out) {
                state.hide();
                continue;
            }
            float[] at = segment(c, i, into);
            double a = from[c] + spin * Math.PI * 2 * i / SEGMENTS;
            state.at(at[0], 0, at[1]).rotY(a + Math.PI / 2).scale(1, 1, loop(into) / radius);
        }
        if (coiled) {
            double a = from[c] + spin * Math.PI * 2 * Math.min(into / (float) draw, 1);
            float r = loop(into);
            hx = centres[c].x + sin(a) * r;
            hz = centres[c].z + cos(a) * r;
            yaw = (float) (a + spin * Math.PI / 2);
        } else {
            hx = centres[c].x;
            hz = centres[c].z;
            yaw = aims[c] != null ? heading(aims[c].x - hx, aims[c].z - hz) : from[c] + spin * t * 0.1f;
            if (aims[c] != null && whip >= lash + 10 + lead() / 2 - 4) {
                float go = smooth((whip - (lash + 10 + lead() / 2 - 4)) / 6f);
                float reach = length(aims[c].x - hx, aims[c].z - hz) + 1;
                hx += sin(yaw) * reach * go;
                hz += cos(yaw) * reach * go;
            }
        }
        f.bone(head).at(hx, 0, hz).rotY(yaw);
        boolean biting = aims[c] != null && whip >= lash + 10 + lead() / 2;
        f.bone(jaw).at(hx, 0, hz).rotY(yaw).rotX(biting ? 0 : 0.28 + 0.12 * sin(t * 0.4));
        Frame.State lashing = f.bone(tail);
        if (whip >= 0 && whip < lash) {
            lashing.at(centres[c].x, 0, centres[c].z).rotY(from[c] + spin * Math.PI * 2 * whip / lash);
            if (whip % 5 == 0) f.sound("entity.player.attack.sweep", centres[c].x, 0.5f, centres[c].z, 3f, 0.5f);
        } else {
            lashing.hide();
        }
        if (into == draw) f.sound("block.chain.place", centres[c].x, 1, centres[c].z, 3f, 0.5f);
        if (into == draw + SQUEEZE - 6) {
            thud(f, centres[c].x, centres[c].z);
            chill(f, 3, centres[c].x, centres[c].z, 4);
        }
        if (biting && whip == lash + 10 + lead() / 2) {
            f.sound("entity.evoker_fangs.attack", hx, 1, hz, 3f, 0.6f);
            shatter(f, aims[c].x, 0.8f, aims[c].z);
        }
        if (t % 3 == 0) frost(f, hx, 1.4f, hz, 5, 0.5f);
    }
}
