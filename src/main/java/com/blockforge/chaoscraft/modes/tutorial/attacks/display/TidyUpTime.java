package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Tidy-up time: a giant vacuum cleaner sucks everything in, so run against the pull, then sneezes
 * the dust back out in a wide cone you must step out of.
 */
class TidyUpTime extends ToyZone {
    private static final float PEN = 9f;
    private static final float BODY_Z = 11.5f;
    private static final float MOUTH_Z = 8.4f;

    private Bone body, nozzle, floor;
    private Bone[] hose;
    private int cycles, suck, blowWarn, first;
    private float pull, half;
    private float[] aimed;
    private float nozzleYaw = (float) Math.PI;

    @Override
    protected void build() {
        cycles = Math.round(stage.option("cycles"));
        suck = beat(stage.option("suck-ticks"), 40);
        blowWarn = beat(36, 28);
        pull = Math.min(0.15f, stage.option("pull") * stage.speed());
        half = (float) Math.toRadians(stage.option("blow-angle")) / 2;
        first = Math.max(8, stage.warn() - 10);
        aimed = new float[cycles];
        java.util.Arrays.fill(aimed, Float.NaN);

        body = bone();
        body.add(Toy.box("red_concrete", 0, 1.5f, BODY_Z, 2.6f, 2.0f, 2.4f));
        body.add(Toy.box("red_concrete", 0, 2.65f, BODY_Z, 2.0f, 0.5f, 1.8f));
        body.add(Toy.box("light_gray_concrete", 0, 3.0f, BODY_Z, 1.2f, 0.25f, 0.4f));
        for (int k = -1; k <= 1; k += 2) {
            body.add(Toy.box("light_gray_concrete", k * 0.55f, 3.0f, BODY_Z, 0.15f, 0.4f, 0.4f));
            Toy.wheel(body, "black_concrete", k * 1.4f, 0.65f, BODY_Z + 0.4f, 0.65f, 0.3f);
            Toy.wheel(body, "light_gray_concrete", k * 1.57f, 0.65f, BODY_Z + 0.4f, 0.28f, 0.2f);
            // A face, because it is a friendly sort of vacuum
            body.add(Toy.box("white_concrete", k * 0.55f, 2.0f, BODY_Z - 1.22f, 0.55f, 0.6f, 0.06f));
            body.add(Toy.box("black_concrete", k * 0.5f, 1.95f, BODY_Z - 1.26f, 0.25f, 0.3f, 0.05f));
        }
        hose = new Bone[8];
        for (int i = 0; i < hose.length; i++) {
            hose[i] = bone();
            Toy.wheel(hose[i], i % 2 == 0 ? "gray_concrete" : "light_gray_concrete", 0, 0, 0, 0.45f, 0.45f);
        }
        nozzle = bone();
        nozzle.add(Toy.box("black_concrete", 0, 0, 0, 2.6f, 0.9f, 0.8f));
        nozzle.add(Toy.box("iron_block", 0, -0.35f, 0.45f, 2.8f, 0.2f, 0.2f));
        nozzle.add(Toy.box("gray_concrete", 0, 0.1f, -0.55f, 1.0f, 0.8f, 0.5f));
        floor = bone();
        for (int i = 0; i < 18; i++) {
            double a = i * 2.4;
            float r = 1.5f + (i % 6) * 1.25f;
            floor.add(Toy.box(Toy.BRIGHT[i % 8], sin(a) * r, 0.04f, cos(a) * r, 0.5f, 0.06f, 0.5f).rotY(a));
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, PEN);
    }

    private int cycle() {
        return suck + blowWarn + beat(22, 18);
    }

    @Override
    public int duration() {
        return first + cycles * cycle() + 24;
    }

    private int current(int t) {
        return Math.max(0, Math.min(cycles - 1, (t - first) / cycle()));
    }

    private boolean sucking(int t) {
        int u = t - first - current(t) * cycle();
        return t >= first && t < first + cycles * cycle() && u < suck && t >= stage.warn();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        int i = current(t);
        int u = t - first - i * cycle();
        if (sucking(t)) hits.add(new Hit.Circle(0, MOUTH_Z, 1.9f, 0, 2));
        if (!Float.isNaN(aimed[i]) && u >= suck + blowWarn && u < suck + blowWarn + 5) {
            hits.add(new Hit.Sector(0, MOUTH_Z, 0, 20, aimed[i] - half, aimed[i] + half, 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int i = current(t);
        int u = t - first - i * cycle();
        Actor p = stage.target;
        float toward = (float) Math.atan2(p.pos.x, p.pos.z - MOUTH_Z);
        if (t >= first && u == suck) {
            aimed[i] = toward;
            replan();
        }
        float down = sunk(t);
        boolean live = t >= first && t < first + cycles * cycle();
        boolean sucking = sucking(t);
        float aim = !Float.isNaN(aimed[i]) && u >= suck && u < suck + blowWarn + 12 && live ? aimed[i] : toward;
        nozzleYaw += wrap(aim - nozzleYaw) * 0.3f;
        float shake = sucking ? sin(t * 2.7) * 0.06f : live && u >= suck && u < suck + blowWarn ? sin(t * 2) * 0.14f : 0;
        float swell = live && u >= suck && u < suck + blowWarn ? 1 + 0.18f * smooth((u - suck) / (float) blowWarn) : 1;
        f.bone(body).at(shake, -down, 0).scale(swell, 1, 1);
        f.bone(floor).at(0, -down * 0.1f, 0);
        float mx = sin(nozzleYaw) * 0.4f;
        float mz = MOUTH_Z + cos(nozzleYaw) * 0.4f;
        Vector3f end = new Vector3f(mx - sin(nozzleYaw) * 0.8f, 0.6f, mz - cos(nozzleYaw) * 0.8f);
        for (int k = 0; k < hose.length; k++) {
            float v = (k + 0.5f) / hose.length;
            float x = lerp(0, end.x, v);
            float z = lerp(BODY_Z - 1.3f, end.z, v);
            float y = lerp(1.6f, 0.6f, v) + sin(Math.PI * v) * 1.4f;
            f.bone(hose[k]).at(x, y - down, z).rotY(Math.atan2(end.x, end.z - BODY_Z) * v);
        }
        f.bone(nozzle).at(mx, 0.55f - down, mz).rotY(nozzleYaw);

        if (sucking) {
            for (Actor actor : stage.actors) {
                float dx = -actor.pos.x;
                float dz = MOUTH_Z - actor.pos.z;
                float away = Math.max(0.5f, (float) Math.hypot(dx, dz));
                f.push(actor.pos.x, actor.pos.z, 0.4f, dx / away * pull, 0, dz / away * pull);
            }
            for (int k = 0; k < 6; k++) {
                double a = nozzleYaw + (k - 2.5) * 0.3;
                float d = 9 - ((t * 0.35f + k * 1.7f) % 8);
                f.particle("CLOUD", sin(a) * d, 0.5f, MOUTH_Z + cos(a) * d, 1, 0.1f);
            }
            f.prop("toy1", "item:cookie", sin(nozzleYaw + 0.4) * (8 - (u * 0.2f) % 7), 0.6f,
                    MOUTH_Z + cos(nozzleYaw + 0.4) * (8 - (u * 0.2f) % 7), u * 25, 1f);
            f.prop("toy2", "item:slime_ball", sin(nozzleYaw - 0.35) * (8 - (u * 0.17f + 3) % 7), 0.7f,
                    MOUTH_Z + cos(nozzleYaw - 0.35) * (8 - (u * 0.17f + 3) % 7), u * 20, 1f);
            if (t % 6 == 0) f.sound("item.elytra.flying", 0, 1, MOUTH_Z, 0.6f, 1.8f);
            if (t % 4 == 0) f.warn(new Hit.Circle(0, MOUTH_Z, 1.9f, 0, 2), MARK);
        }
        if (live && u == 0) f.notice("Run against the pull!", 0xFFD040);
        if (live && u >= suck && u < suck + blowWarn) {
            if (u == suck) {
                f.notice("Ah... ah...", 0xFF9060);
                f.sound("block.note_block.didgeridoo", 0, 2, BODY_Z, 3f, 1.4f);
            }
            if (t % 4 == 0) f.warn(new Hit.Sector(0, MOUTH_Z, 0.5f, 17, aimed[i] - half, aimed[i] + half, 0, 3), 0xFF4030);
        }
        if (live && u == suck + blowWarn) {
            f.sound("entity.generic.explode", 0, 1, MOUTH_Z, 2f, 1.5f);
            f.sound("entity.player.burp", 0, 1, MOUTH_Z, 3f, 0.7f);
            f.notice("CHOO!", 0x80C0FF);
            for (int k = 0; k < 9; k++) {
                double a = aimed[i] - half + half * 2 * k / 8;
                for (int d = 2; d <= 14; d += 3) {
                    f.particle("POOF", sin(a) * d, 0.8f, MOUTH_Z + cos(a) * d, 4, 0.5f);
                    f.dust(0x909090, sin(a) * d, 1.2f, MOUTH_Z + cos(a) * d, 2, 0.5f, 2f);
                }
            }
        }
        cheer(t, f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = current(t);
        int u = t - first - i * cycle();
        if (!Float.isNaN(aimed[i]) && u >= suck && u < suck + blowWarn + 5) {
            float from = aimed[i];
            float[] out = nearest(me, (x, z) -> Math.hypot(x, z) <= PEN - 0.3f
                    && Math.abs(wrap(Math.atan2(x, z - MOUTH_Z) - from)) > half + 0.15f
                    && Math.hypot(x, z - MOUTH_Z) > 2.8f, 18);
            if (out != null) return Coach.run(out[0], out[1], "Get out of the sneeze");
        }
        // Not too far off: the closer to the mouth, the narrower the sneeze to get out of
        return Coach.run(me.pos.x < 0 ? -1.5f : 1.5f, 2f, sucking(t) ? "Run against the pull" : "Be ready to step aside");
    }
}
