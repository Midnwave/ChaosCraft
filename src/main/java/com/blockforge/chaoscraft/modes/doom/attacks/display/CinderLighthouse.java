package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A searing eye circles a black tower. Keep the tower between you and it, walking round as it goes,
 * hurry round when it blinks and opens elsewhere, and hop the ripples off the tower's foot.
 */
public class CinderLighthouse extends DoomFree {
    private static final float CZ = 4;
    private static final float ORBIT = 12;
    private static final float HIGH = 3.4f;
    private static final int BLINK = 44;

    private Bone tower, eye, arm, shutter;
    private float[] angles;
    private boolean[] shut;
    private float width;

    @Override
    protected void build() {
        width = Math.max(2.2f, stage.option("pillar-width") * stage.size());
        tower = bone();
        for (int k = 0; k < 6; k++) {
            float y = 0.5f + k;
            tower.add(block(k % 2 == 0 ? "polished_blackstone_bricks" : "cracked_polished_blackstone_bricks",
                    0, y, 0, width, 1, width));
        }
        tower.add(block("gilded_blackstone", 0, 6.2f, 0, width + 0.5f, 0.4f, width + 0.5f));
        tower.add(block("soul_lantern", 0, 6.9f, 0, 0.8f, 0.9f, 0.8f));
        eye = ball(bone(), "shroomlight", 0.9f, 0, 0, 0);
        band(eye, "polished_blackstone", 1.4f, 14, 0.35f, 0.5f, 0);
        band(eye, "gold_block", 1.1f, 10, 0.2f, 0.2f, 0.55f);
        eye.add(block("black_concrete", 0, 0, -0.95f, 0.3f, 1, 0.3f));
        shutter = bone();
        shutter.add(block("blackstone", 0, 0, -1.05f, 2.2f, 1.9f, 0.3f));
        arm = bone();
        arm.add(block("polished_basalt[axis=z]", 0, 0, ORBIT / 2 + width / 2, 0.3f, 0.3f, ORBIT - width));
        arm.add(block("iron_chain[axis=y]", 0, -1.8f, ORBIT - 1, 0.4f, 3.4f, 0.4f));

        int length = duration() + BLINK + 2;
        // A short watch has room for fewer blinks
        int blinks = Math.min(Math.round(stage.option("blinks")), Math.max(1, (duration() - open()) / 58 - 1));
        angles = new float[length];
        shut = new boolean[length];
        float a = stage.random.nextFloat() * TAU;
        float way = stage.random.nextBoolean() ? 1 : -1;
        float rate = stage.option("orbit-speed") * stage.speed();
        int slice = (duration() - open()) / (blinks + 1);
        int blink = 0;
        int closed = Math.max(30, Math.min(BLINK, slice - 28));
        for (int t = 0; t < length; t++) {
            int since = t - open() - slice * (blink + 1);
            if (blink < blinks && since >= 0) {
                shut[t] = since < closed;
                if (since == 0) {
                    a += PI * (0.45f + stage.random.nextFloat() * 0.35f) * (stage.random.nextBoolean() ? 1 : -1);
                    way = -way;
                }
                if (since >= closed) blink++;
            }
            if (t >= open() && !shut[t]) a += way * rate;
            angles[t] = a;
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, CZ, 8.5f);
    }

    private int open() {
        return stage.warn() + 34;
    }

    @Override
    public int duration() {
        return open() + Math.round(stage.option("active-ticks")) + 20;
    }

    private boolean lit(int t) {
        return t >= open() && t < duration() - 20 && !shut[t];
    }

    private float angleAt(int t) {
        return angles[Math.max(0, Math.min(angles.length - 1, t))];
    }

    /** Radius of the ripple off the tower's foot on a tick, or -1. */
    private float ripple(int t) {
        if (t < open() + 30 || t >= duration() - 20) return -1;
        float radius = ((t - open() - 30) % ticks(64)) * 0.28f * stage.speed();
        return radius <= 9 ? radius + width / 2 : -1;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 22f);
        float a = angleAt(t);
        float x = sin(a) * ORBIT, z = CZ + cos(a) * ORBIT;
        f.bone(tower).at(0, -7 * (1 - rise), CZ);
        f.bone(eye).at(x, HIGH - 6 * (1 - rise), z).rotY(a);
        Frame.State lid = f.bone(shutter).at(x, HIGH - 6 * (1 - rise), z).rotY(a);
        if (lit(t)) lid.hide();
        f.bone(arm).at(0, HIGH + 1.6f - 6 * (1 - rise), CZ).rotY(a);

        if (lit(t)) {
            f.hit(new Hit.Gaze(new Vector3f(x, HIGH, z), 0, CZ, 9.5f));
            if (t % 3 == 0) {
                for (float d = 1.6f; d < 9; d += 1.4f) {
                    f.particle("END_ROD", x - sin(a) * d, HIGH - d * 0.22f, z - cos(a) * d, 1, 0.1f);
                }
                // Embers light up what it can see; the tower's shadow stays dark
                for (int i = 0; i < 24; i++) {
                    double at = a + TAU * i / 24;
                    if (Math.abs(wrap(at - a - PI)) < 0.5) continue;
                    f.dust(0xFFCC33, sin(at) * 6, 0.15f, CZ + cos(at) * 6, 1, 0.3f, 1.3f);
                }
            }
            if (t % 12 == 0) f.sound("block.beacon.ambient", x, HIGH, z, 3f, 1.8f);
        }
        if (t == 0) f.sound("block.conduit.activate", 0, 2, CZ, 3f, 0.5f);
        if (t == open() - 30) f.notice("Get behind the tower!", 0xFFCC33);
        if (t > 0 && t < shut.length && shut[t] && !shut[t - 1]) {
            f.sound("block.iron_door.close", x, 2, z, 4f, 0.5f);
            f.notice("It blinks...", 0xAAAAAA);
        }
        if (t > 0 && lit(t) && shut[t - 1]) f.sound("entity.warden.sonic_charge", x, 2, z, 2.5f, 1.4f);

        float radius = ripple(t);
        if (radius >= 0) {
            f.hit(ring(radius));
            if (t % 2 == 0) halo(f, 0xFF5511, 0, CZ, radius, 0.3f, Math.max(12, Math.round(radius * 4)));
            if (radius < width / 2 + 0.4f) f.sound("block.lava.pop", 0, 1, CZ, 3f, 0.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Move round once the lid is down, not before: until then it still sees you
        int ahead = Math.min(shut.length - 1, t + 3);
        if (shut[Math.min(shut.length - 1, t)]) {
            while (ahead < shut.length - 1 && shut[ahead]) ahead++;
            ahead = Math.min(shut.length - 1, ahead + 3);
        } else if (shut[ahead]) {
            ahead = t;
        }
        float a = angleAt(ahead);
        float back = width / 2 + 0.9f;
        Coach go = Coach.run(-sin(a) * back, CZ - cos(a) * back, "Stay behind the tower");
        return DoomParts.weave(t, me, go, at -> ripple(at) < 0 ? List.of() : List.of(ring(ripple(at))), fence(t));
    }

    private Hit ring(float radius) {
        return new Hit.Ring(0, CZ, radius, 0.5f, 0, 0.6f);
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == tower;
    }
}
