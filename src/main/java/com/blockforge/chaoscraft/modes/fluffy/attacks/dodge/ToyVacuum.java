package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Rehearsal;

import java.util.ArrayList;
import java.util.List;

/**
 * A toy vacuum with googly eyes is coming for you. It sucks you toward its nozzle while dust bunnies are
 * dragged past from behind, and now and then the nozzle lunges. Walk against it, hop the bunnies.
 */
public class ToyVacuum extends DodgeScript {
    private static final float BODY_Z = 8;
    private static final float YARD = 9;
    private static final int READY = 26;

    private record Path(int start, float fromX, float fromZ, float toX, float toZ) {
        float length() {
            return (float) Math.hypot(toX - fromX, toZ - fromZ);
        }
    }

    private Bone body, head, hose, fence;
    private Bone[] bunnies, lunges;
    private final List<Path> rolls = new ArrayList<>();
    private final List<Path> snaps = new ArrayList<>();
    private Rehearsal rehearsal;
    private int every, end;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        every = Math.max(16, Math.round(stage.option("bunny-every") / stage.speed()));
        end = stage.warn() + Math.round(stage.option("active-ticks"));
        float s = size;
        body = bone();
        body.add(FluffyShapes.box("red_concrete", 0, 1.7f * s, 0, 3f * s, 2.4f * s, 2.6f * s));
        body.add(FluffyShapes.box("red_wool", 0, 3.05f * s, 0, 2.3f * s, 0.5f * s, 2f * s));
        body.add(FluffyShapes.box("gray_concrete", 0, 3.6f * s, 0.2f * s, 0.4f * s, 0.8f * s, 1.6f * s));
        for (int side = -1; side <= 1; side += 2) {
            body.add(FluffyShapes.box("black_concrete", side * 1.65f * s, 0.7f * s, 0.6f * s, 0.4f * s, 1.3f * s,
                    1.3f * s).rotX(Math.PI / 4));
            body.add(FluffyShapes.box("white_concrete", side * 0.65f * s, 2.35f * s, -1.36f * s, 0.85f * s,
                    0.85f * s, 0.2f * s));
            body.add(FluffyShapes.box("black_concrete", side * 0.55f * s, 2.25f * s, -1.5f * s, 0.38f * s,
                    0.38f * s, 0.1f * s));
        }
        body.add(FluffyShapes.box("black_concrete", 0, 1.3f * s, -1.34f * s, 1.3f * s, 0.25f * s, 0.1f * s));
        head = bone();
        head.add(FluffyShapes.box("light_blue_concrete", 0, 0.45f, 0, 2.7f, 0.5f, 1.3f));
        head.add(FluffyShapes.box("black_concrete", 0, 0.12f, 0, 2.9f, 0.2f, 1.5f));
        head.add(FluffyShapes.box("gray_concrete", 0, 0.9f, 0.35f, 0.8f, 0.6f, 0.6f));
        hose = bone().add(FluffyShapes.box("light_gray_concrete", 0, 0, 0.5f, 0.55f, 0.55f, 1));
        bunnies = new Bone[8];
        for (int i = 0; i < bunnies.length; i++) {
            bunnies[i] = bone();
            FluffyShapes.ball(bunnies[i], "light_gray_wool", 0, 0, 0, 0.36f);
            for (int side = -1; side <= 1; side += 2) {
                bunnies[i].add(FluffyShapes.box("gray_wool", side * 0.14f, 0.42f, 0, 0.12f, 0.36f, 0.08f)
                        .rotZ(-side * 0.25));
                bunnies[i].add(FluffyShapes.box("black_concrete", side * 0.13f, 0.07f, 0.38f, 0.09f, 0.11f, 0.05f));
            }
        }
        lunges = new Bone[1];
        lunges[0] = bone();
        for (int k = 0; k < 10; k++) {
            double a = Math.PI * 2 * k / 10;
            lunges[0].add(FluffyShapes.box("black_concrete", sin(a) * 1.0f, 0.12f, cos(a) * 1.0f, 0.55f, 0.18f, 0.25f)
                    .rotY(a));
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return end + 14;
    }

    private float pace() {
        return 0.3f * stage.speed();
    }

    /** Where the nozzle is: it noses from side to side in front of the vacuum. */
    private float[] nozzle(int t) {
        double a = Math.PI + 0.75 * Math.sin((t - stage.warn()) * 0.035);
        return new float[]{sin(a) * 3f, BODY_Z + cos(a) * 3f};
    }

    private float[] rolled(Path path, int t) {
        float gone = (t - path.start() - READY) * pace();
        if (gone < 0 || gone > path.length()) return null;
        float p = gone / path.length();
        return new float[]{lerp(path.fromX(), path.toX(), p), lerp(path.fromZ(), path.toZ(), p), gone};
    }

    private List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t < stage.warn() || t >= end) return hits;
        float[] n = nozzle(t);
        hits.add(new Hit.Circle(n[0], n[1], 1.5f, 0, 2.4f));
        for (Path path : rolls) {
            float[] at = rolled(path, t);
            if (at != null) hits.add(new Hit.Circle(at[0], at[1], 0.45f, 0, 0.7f));
        }
        for (Path path : snaps) {
            int into = t - path.start() - READY;
            if (into >= 0 && into < 8) {
                hits.add(new Hit.Lane(path.fromX(), path.fromZ(), path.toX(), path.toZ(), 1.5f * size, 0, 3));
            }
        }
        return hits;
    }

    /** The dangers with room to spare, for the tug of the suction. */
    private List<Hit> wary(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Hit hit : zones(t)) {
            if (hit instanceof Hit.Circle c) {
                float room = c.radius() > 1 ? 0.8f : 0.2f;
                hits.add(new Hit.Circle(c.x(), c.z(), c.radius() + room, c.yMin(), c.yMax()));
            } else if (hit instanceof Hit.Lane l) {
                hits.add(new Hit.Lane(l.x1(), l.z1(), l.x2(), l.z2(), l.width() + 0.7f, l.yMin(), l.yMax()));
            } else {
                hits.add(hit);
            }
        }
        return hits;
    }

    private float[] aim() {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float out = (float) Math.hypot(x, z);
        if (out > YARD - 0.4f) {
            x *= (YARD - 0.4f) / out;
            z *= (YARD - 0.4f) / out;
        }
        return new float[]{x, z};
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float rise = smooth(t / 16f);
        float[] n = nozzle(t);
        boolean on = t >= warn && t < end;

        if (t >= warn - 6 && t < end - 40 && (t - warn + 6) % every == 0) {
            float[] aim = aim();
            float[] from = nozzle(t + READY + 24);
            float dx = aim[0] - from[0], dz = aim[1] - from[1];
            float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            rolls.add(new Path(t, aim[0] + dx / length * 6, aim[1] + dz / length * 6, from[0], from[1]));
        }
        if (on && (t - warn) % 66 == 40 && t < end - 40) {
            float[] aim = aim();
            float dx = aim[0] - n[0], dz = aim[1] - n[1];
            float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            snaps.add(new Path(t, n[0], n[1], aim[0] + dx / length * 1.5f, aim[1] + dz / length * 1.5f));
            f.sound("entity.breeze.inhale", n[0], 1, n[1], 3f, 0.6f);
        }

        float shudder = on ? 0.04f * sin(t * 2.1) : 0;
        f.bone(body).at(shudder, -5 * (1 - rise), BODY_Z);
        Path snap = null;
        for (Path path : snaps) {
            int into = t - path.start();
            if (into >= 0 && into < READY + 16) snap = path;
        }
        float hx = n[0], hz = n[1];
        Frame.State ring = f.bone(lunges[0]);
        if (snap != null && t >= snap.start() + READY) {
            int into = t - snap.start() - READY;
            float out = into < 4 ? into / 4f : into < 9 ? 1 : 1 - (into - 8) / 8f;
            hx = lerp(n[0], snap.toX(), clamp01(out));
            hz = lerp(n[1], snap.toZ(), clamp01(out));
            if (into == 0) {
                f.sound("block.piston.extend", hx, 1, hz, 3f, 0.6f);
                f.particle("CLOUD", snap.toX(), 0.4f, snap.toZ(), 20, 0.8f);
            }
        }
        if (snap != null && t < snap.start() + READY) {
            f.warn(new Hit.Lane(snap.fromX(), snap.fromZ(), snap.toX(), snap.toZ(), 1.5f * size, 0, 3), 0xFF3355);
            ring.at(snap.toX(), 0, snap.toZ()).rotY(t * 0.2);
        } else {
            ring.hide();
        }
        float face = (float) Math.atan2(hx, hz - BODY_Z);
        f.bone(head).at(hx, 0, hz).rotY(face);
        float dx = hx, dz = hz - BODY_Z, dy = 0.9f - 1.6f * size;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        Frame.State tube = f.bone(hose).at(0, 1.6f * size - 5 * (1 - rise), BODY_Z);
        tube.rot.rotationTo(new org.joml.Vector3f(0, 0, 1),
                new org.joml.Vector3f(dx, dy, dz).div(Math.max(0.1f, length)));
        tube.scale(1, 1, length);

        for (int i = 0; i < bunnies.length; i++) {
            Frame.State state = f.bone(bunnies[i]);
            int index = rolls.size() - 1 - i;
            if (index < 0) {
                state.hide();
                continue;
            }
            Path path = rolls.get(index);
            int into = t - path.start();
            float[] at = rolled(path, t);
            float heading = (float) Math.atan2(path.toX() - path.fromX(), path.toZ() - path.fromZ());
            if (into < READY) {
                state.at(path.fromX(), 0.36f, path.fromZ()).rotY(heading).rotZ(0.3 * sin(t * 1.3))
                        .scale(smooth(into / 8f));
                if (t % 4 == 0) f.warn(new Hit.Lane(path.fromX(), path.fromZ(), path.toX(), path.toZ(), 0.9f, 0, 0.7f),
                        0xAAAAAA);
            } else if (at != null) {
                state.at(at[0], 0.36f, at[1]).rotY(heading).rotX(at[2] / 0.36f);
            } else {
                state.hide();
            }
        }

        if (on) {
            for (Actor actor : stage.actors) {
                float ax = n[0] - actor.pos.x, az = n[1] - actor.pos.z;
                float far = (float) Math.hypot(ax, az);
                if ((t - warn) % 7 == 0 && far > 0.6f && far < 13) {
                    float pull = stage.option("suction") * stage.speed();
                    f.push(actor.pos.x, actor.pos.z, 0.4f, ax / far * pull, 0, az / far * pull);
                }
            }
            for (int k = 0; k < 6; k++) {
                float away = 1.5f + ((k * 1.3f) + (1 - (t % 8) / 8f) * 1.3f) % 7;
                float spread = (k % 3 - 1) * 0.4f;
                f.particle("WHITE_SMOKE", n[0] + sin(Math.PI + spread) * away, 0.5f,
                        n[1] + cos(Math.PI + spread) * away, 1, 0.1f);
            }
            if (t % 10 == 0) f.sound("entity.breeze.idle_air", n[0], 1, n[1], 2f, 0.5f);
        }
        for (Hit hit : zones(t)) f.hit(hit);
        if (t == 4) f.sound("block.note_block.bit", 0, 3, BODY_Z, 3f, 0.5f);
        if (t == warn) f.notice("Walk against the suction!", 0x66DDFF);
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (rehearsal == null) rehearsal = new Rehearsal(this::wary);
        Coach coach = rehearsal.coach(t, me, leash(t));
        if (coach.x() != null) return coach;
        float[] n = nozzle(t);
        float dx = me.pos.x - n[0], dz = me.pos.z - n[1];
        float far = (float) Math.hypot(dx, dz);
        if (far > 5.5f) return coach;
        // Back out to a comfortable distance, staying inside the yard
        float x = me.pos.x + (far < 0.1f ? 0 : dx / far), z = me.pos.z + (far < 0.1f ? -1 : dz / far);
        if (Math.hypot(x, z) > YARD - 0.6f) x = me.pos.x + (me.pos.x > 0 ? -1 : 1);
        return new Coach(x, z, coach.jump(), coach.sneak(), false, coach.jump() ? "Jump!" : "Walk against the suction");
    }
}
