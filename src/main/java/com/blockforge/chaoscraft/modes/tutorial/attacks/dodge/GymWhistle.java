package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Gym class. While the whistle blows you must keep jogging, and tyres are rolled across the hall at
 * you. Keep your feet moving and step round the tyres.
 */
class GymWhistle extends Lesson {
    private static final float HALL = 7.5f;
    private static final float START = 9f;

    private Bone whistle, floor;
    private Bone[] tyres;
    private int[] rolls;
    private float[][] ways;
    private int sets, jog, rest, each;
    private float speed;

    @Override
    protected void build() {
        sets = Math.round(stage.option("sets"));
        jog = beat(stage.option("jog-ticks"), 50);
        rest = beat(34, 26);
        each = Math.round(stage.option("tyres"));
        speed = Math.max(0.22f, 0.26f * stage.speed());
        float s = stage.size();
        tyres = new Bone[sets * each];
        rolls = new int[tyres.length];
        ways = new float[tyres.length][];
        for (int set = 0; set < sets; set++) {
            for (int i = 0; i < each; i++) {
                int n = set * each + i;
                rolls[n] = start(set) + 6 + i * (jog / (each + 1));
                Bone tyre = bone();
                // Rolls along +z of its bone, axle along x
                for (int k = 0; k < 16; k++) {
                    double a = Math.PI * 2 * k / 16;
                    tyre.add(Props.box("black_concrete", 0, cos(a) * 0.9f * s, sin(a) * 0.9f * s, 0.55f * s, 0.34f * s,
                            0.42f * s).rotX(a));
                }
                for (int k = 0; k < 3; k++) {
                    tyre.add(Props.box("light_gray_concrete", 0, 0, 0, 0.2f * s, 1.5f * s, 0.18f * s).rotX(Math.PI / 3 * k));
                }
                tyre.add(Props.box("yellow_concrete", 0, 0, 0, 0.62f * s, 0.4f * s, 0.4f * s));
                tyres[n] = tyre;
            }
        }
        whistle = bone();
        float z = HALL + 2f;
        whistle.add(Props.box("stripped_oak_log", 0, 1.6f, z, 0.4f, 3.2f, 0.4f));
        for (Part part : Shapes.orb("iron_block", 1.1f)) {
            part.center.set(0, 4.3f, z);
            whistle.add(part.ghost());
        }
        whistle.add(Props.box("iron_block", -1.6f, 4.8f, z, 2.2f, 0.75f, 0.9f));
        whistle.add(Props.box("black_concrete", 0, 5.45f, z, 0.6f, 0.2f, 0.6f));
        whistle.add(Props.box("red_wool", 0.9f, 4.9f, z, 0.6f, 0.16f, 0.16f).rotZ(0.5));
        whistle.add(Props.beam("red_wool", 1.1f, 5.0f, z, 1.8f, 0.2f, z, 0.14f));
        floor = bone();
        for (Part part : Shapes.ring("white_concrete", 4.5f, 30, 0.18f, 0.04f, 0.03f)) floor.add(part.ghost());
        for (Part part : Shapes.ring("red_concrete", HALL - 0.3f, 40, 0.18f, 0.04f, 0.03f)) floor.add(part.ghost());
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, HALL);
    }

    private int start(int set) {
        return stage.warn() + set * (jog + rest);
    }

    @Override
    public int duration() {
        return start(sets - 1) + jog + rest + (int) (START / speed);
    }

    private float[] tyreAt(int n, int t) {
        if (ways[n] == null) return null;
        float gone = (t - rolls[n]) * speed;
        if (gone < 0 || gone > START * 2) return null;
        return new float[]{ways[n][0] + ways[n][2] * gone, ways[n][1] + ways[n][3] * gone};
    }

    private boolean blowing(int t) {
        for (int set = 0; set < sets; set++) {
            if (t >= start(set) && t < start(set) + jog) return true;
        }
        return false;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (blowing(t)) hits.add(new Hit.Idle(0, 0, HALL + 1));
        for (int n = 0; n < tyres.length; n++) {
            float[] at = tyreAt(n, t);
            if (at == null) continue;
            float half = 0.6f * stage.size();
            hits.add(new Hit.Lane(at[0] - ways[n][2] * half, at[1] - ways[n][3] * half, at[0] + ways[n][2] * half,
                    at[1] + ways[n][3] * half, 0.6f * stage.size(), 0, 2f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        boolean blowing = blowing(t);
        float shake = blowing ? sin(t * 2.2) * 0.05f : 0;
        f.bone(whistle).at(shake, -7 * (1 - rise), 0);
        f.bone(floor).at(0, -0.1f * (1 - rise), 0);
        for (int n = 0; n < tyres.length; n++) {
            if (t == rolls[n]) {
                // From the rim of the hall, through where the jogger is heading
                double a = stage.random.nextDouble() * Math.PI * 2;
                float x = sin(a) * START;
                float z = cos(a) * START;
                Vector3f aim = ahead(stage.target, Math.round(START / speed), fence(t));
                float far = Math.max(0.1f, (float) Math.hypot(aim.x - x, aim.z - z));
                ways[n] = new float[]{x, z, (aim.x - x) / far, (aim.z - z) / far};
                replan();
                f.sound("block.wool.fall", x, 1, z, 3f, 0.5f);
                f.sound("block.note_block.basedrum", x, 1, z, 3f, 0.7f);
            }
            float[] at = tyreAt(n, t);
            Frame.State state = f.bone(tyres[n]);
            if (at == null) {
                state.hide();
                continue;
            }
            float s = stage.size();
            float yaw = (float) Math.atan2(ways[n][2], ways[n][3]);
            state.at(at[0], 1.05f * s, at[1]).rotY(yaw).rotX((t - rolls[n]) * speed / (1.05f * s));
            if ((t - rolls[n]) % 6 == 0) f.particle("CLOUD", at[0], 0.1f, at[1], 3, 0.3f);
            if (t % 4 == 0) {
                f.warn(new Hit.Lane(at[0], at[1], at[0] + ways[n][2] * 5, at[1] + ways[n][3] * 5, 1.1f, 0, 2), MARK);
            }
        }
        for (int set = 0; set < sets; set++) {
            if (t == start(set) - 24) f.notice("Get ready to jog!", 0xFFD040);
            if (t == start(set)) f.notice("JOG! Don't stop!", 0x60FF60);
            if (t == start(set) + jog) f.notice("And rest.", 0x80C0FF);
            if (t >= start(set) && t < start(set) + jog && (t - start(set)) % 10 == 0) {
                f.sound("block.note_block.flute", 0, 4, HALL + 2, 3f, t % 20 == 0 ? 2f : 1.8f);
                f.particle("NOTE", -2.7f, 4.8f, HALL + 2, 2, 0.3f);
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        boolean soon = blowing(t) || blowing(t + 6);
        // Jog a few steps ahead to the first spot that no tyre will cross for a while
        float[] pick = null;
        float[] still = clear(t, me, me.pos.x, me.pos.z) ? new float[]{me.pos.x, me.pos.z} : null;
        double around = Math.atan2(me.pos.x, me.pos.z);
        float spin = soon ? 1 : 0;
        if (soon) {
            for (int k = 0; k < 24 && pick == null; k++) {
                double a = around + 0.45 + (k % 2 == 0 ? 1 : -1) * (k / 2) * 0.26;
                float r = 4.5f - (k / 8) * spin;
                if (clear(t, me, sin(a) * r, cos(a) * r)) pick = new float[]{sin(a) * r, cos(a) * r};
            }
        } else {
            pick = still;
        }
        for (float r = 1; pick == null && r <= 7; r += 0.75f) {
            for (int k = 0; k < 16 && pick == null; k++) {
                double a = Math.PI * 2 * k / 16;
                float x = me.pos.x + sin(a) * r;
                float z = me.pos.z + cos(a) * r;
                if (Math.hypot(x, z) < HALL - 0.3f && clear(t, me, x, z)) pick = new float[]{x, z};
            }
        }
        if (pick == null) return new Coach(null, null, false, false, false, "Keep moving!");
        return Coach.run(pick[0], pick[1], soon ? "Keep jogging, round the tyres" : "Step clear of the tyres");
    }

    /** Whether heading for a spot stays clear of every tyre for the next second or so. */
    private boolean clear(int t, Actor me, float tx, float tz) {
        float x = me.pos.x;
        float z = me.pos.z;
        Actor probe = new Actor(me.id);
        for (int k = 0; k < 24; k++) {
            float dx = tx - x;
            float dz = tz - z;
            float far = (float) Math.hypot(dx, dz);
            if (far > 0.001f) {
                float step = Math.min(Sim.SPRINT, far) / far;
                x += dx * step;
                z += dz * step;
            }
            probe.pos.set(x, 0, z);
            for (Hit hit : at(t + k)) {
                if (hit instanceof Hit.Lane && HitMath.touches(hit, null, probe, List.of())) return false;
            }
        }
        return true;
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
