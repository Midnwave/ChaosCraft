package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A bunny pinata swings at head height on a candy pole, its swing turning round and round, and drips
 * sweets as heavy as bricks. Sneak under it and thump it: enough thumps and it bursts for good.
 */
public class BunnyPinata extends ZoneScript {
    private static final float YARD = 8;
    private static final float ARM = 4;
    private static final float LOW = 2.3f;
    private static final float WIDE = 0.95f;
    private static final int FUSE = 26;

    private record Sweet(int lands, float x, float z, float r) {}

    private Bone bunny, cord, beam, fence;
    private Bone[] sweets, rings;
    private final List<Sweet> drops = new ArrayList<>();
    private float size, pivot, start, turn;
    private int need, thumps, last = -100, now, broke = -1, active;

    @Override
    protected void build() {
        size = stage.size();
        need = Math.round(stage.option("thumps"));
        active = Math.round(stage.option("active-ticks"));
        pivot = LOW + ARM;
        start = (float) (stage.random.nextDouble() * Math.PI * 2);
        turn = stage.random.nextBoolean() ? 0.012f : -0.012f;
        bunny = bone();
        String[] stripes = {"pink_wool", "white_wool", "light_blue_wool", "yellow_wool"};
        for (int i = 0; i < 4; i++) {
            bunny.add(FluffyShapes.box(stripes[i], 0, -0.58f + i * 0.34f, 0, 1.3f * size, 0.34f, 1.5f * size));
        }
        bunny.add(FluffyShapes.box("white_wool", 0, 0.82f, 0.45f, 0.95f, 0.8f, 0.85f));
        for (int side = -1; side <= 1; side += 2) {
            bunny.add(FluffyShapes.box("pink_wool", side * 0.3f, 1.55f, 0.35f, 0.24f, 0.9f, 0.14f).rotZ(-side * 0.25));
            bunny.add(FluffyShapes.box("magenta_concrete", side * 0.28f, 0.95f, 0.9f, 0.17f, 0.2f, 0.06f));
        }
        FluffyShapes.ball(bunny, "white_wool", 0, -0.1f, -0.9f * size, 0.35f);
        cord = bone().add(FluffyShapes.box("white_wool", 0, -0.5f, 0, 0.1f, 1, 0.1f));
        beam = bone();
        FluffyShapes.candyCane(beam, -4.6f, 0, pivot, 0.5f);
        beam.add(FluffyShapes.box("red_concrete", -2.3f, pivot + 0.15f, 0, 4.8f, 0.3f, 0.3f));
        sweets = new Bone[10];
        rings = new Bone[10];
        String[] colours = {"red_concrete", "lime_concrete", "orange_concrete", "magenta_concrete", "cyan_concrete"};
        for (int i = 0; i < sweets.length; i++) {
            sweets[i] = bone();
            FluffyShapes.ball(sweets[i], colours[i % 5], 0, 0, 0, 0.6f);
            sweets[i].add(FluffyShapes.box(colours[(i + 2) % 5], -0.75f, 0, 0, 0.5f, 0.5f, 0.2f).rotZ(0.78));
            sweets[i].add(FluffyShapes.box(colours[(i + 2) % 5], 0.75f, 0, 0, 0.5f, 0.5f, 0.2f).rotZ(0.78));
            rings[i] = bone();
            FluffyShapes.ring(rings[i], "red_stained_glass", 0, 0.06f, 0, 1.25f, 14, 0.16f, 0.06f);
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
        return stage.warn() + active + 40;
    }

    private float period() {
        return 56 / stage.speed();
    }

    private float swing(int t) {
        return 0.95f * sin(Math.PI * 2 * (t - stage.warn()) / period());
    }

    /** The bunny's middle: {x, y, z}. */
    private float[] bob(int t) {
        float a = swing(t), plane = start + turn * (t - stage.warn());
        float out = ARM * sin(a);
        return new float[]{sin(plane) * out, pivot - ARM * cos(a), cos(plane) * out};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (broke < 0 && t < stage.warn() + active) {
            float[] at = bob(t);
            hits.add(new Hit.Circle(at[0], at[2], WIDE * size, at[1] - 0.72f, at[1] + 0.75f));
        }
        for (Sweet sweet : drops) {
            if (t >= sweet.lands() && t <= sweet.lands() + 2) {
                hits.add(new Hit.Circle(sweet.x(), sweet.z(), sweet.r(), 0, 3));
            }
        }
        return hits;
    }

    /** One sweet on the target and some around them. */
    private void shower(int t, int around) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float out = (float) Math.hypot(x, z);
        if (out > YARD) {
            x *= YARD / out;
            z *= YARD / out;
        }
        drops.add(new Sweet(t + FUSE, x, z, 1.3f));
        for (int i = 0; i < around; i++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 2.6f + stage.random.nextFloat() * 4;
            drops.add(new Sweet(t + FUSE + 2 + i, sin(a) * r, cos(a) * r, 1.3f));
        }
        replan();
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (broke >= 0 || now - last < 30 || now < stage.warn()) return;
        last = now;
        thumps++;
        shower(now, 2 + thumps);
        if (thumps >= need) broke = now;
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        now = t;
        int warn = stage.warn();
        boolean swinging = broke < 0 && t < warn + active;
        if (swinging && t >= warn + 10 && (t - warn - 10) % Math.max(34, Math.round(44 / stage.speed())) == 0
                && t < warn + active - 40) {
            shower(t, 1);
        }
        if (broke < 0 && t == warn + active - 20) {
            shower(t, 6);
            f.notice("It's going to burst!", 0xFF66CC);
        }

        float rise = smooth(t / 16f);
        float[] at = bob(Math.min(t, warn + active));
        float plane = start + turn * (Math.min(t, warn + active) - warn);
        Frame.State body = f.bone(bunny), rope = f.bone(cord);
        float drop = 7 * (1 - rise);
        if (broke >= 0 || t >= warn + active + 8) {
            body.hide();
            rope.hide();
        } else {
            float kick = t - last < 10 ? sin((t - last) * 1.9) * 0.3f : 0;
            body.at(at[0], at[1] + drop, at[2]).rotY(plane).rotX(-swing(t) + kick);
            Vector3f line = new Vector3f(at[0], at[1] + 0.6f - pivot, at[2]);
            float length = line.length();
            rope.at(0, pivot + drop, 0);
            rope.rot.rotationTo(new Vector3f(0, -1, 0), line.div(length));
            rope.scale(1, length, 1);
            if (t >= warn - 10 && t - last >= 30) f.target("bunny", at[0], at[1], at[2], 1.0f);
        }
        f.bone(beam).at(0, -(pivot + 1) * (1 - rise), 0);

        int used = 0;
        for (int i = drops.size() - 1; i >= 0 && used < sweets.length; i--) {
            Sweet sweet = drops.get(i);
            int left = sweet.lands() - t;
            if (left < -6) continue;
            float y = left > 0 ? 0.6f + left * left * 0.012f : 0.6f;
            f.bone(sweets[used]).at(sweet.x(), y, sweet.z()).rotY(t * 0.2).rotX(left > 0 ? t * 0.3 : 0);
            f.bone(rings[used]).at(sweet.x(), 0, sweet.z());
            if (left == 0) {
                f.sound("block.honey_block.fall", sweet.x(), 0, sweet.z(), 2f, 0.8f);
                f.particle("POOF", sweet.x(), 0.4f, sweet.z(), 14, 0.8f);
            }
            used++;
        }
        for (int i = used; i < sweets.length; i++) {
            f.bone(sweets[i]).hide();
            f.bone(rings[i]).hide();
        }

        if (t == last) {
            f.sound("block.wool.break", at[0], at[1], at[2], 3f, 0.8f);
            f.sound("entity.rabbit.hurt", at[0], at[1], at[2], 3f, 1.3f);
            FluffyShapes.confetti(f, at[0], at[1], at[2], 0.8f, 12);
        }
        if (t == broke) {
            f.sound("entity.firework_rocket.large_blast", at[0], at[1], at[2], 3f, 1f);
            f.sound("ui.toast.challenge_complete", 0, 2, 0, 1.5f, 1.4f);
            f.particle("TOTEM_OF_UNDYING", at[0], at[1], at[2], 80, 1.5f);
            FluffyShapes.confetti(f, at[0], at[1], at[2], 3f, 30);
        }
        if (swinging && t % 14 == 0) f.sound("entity.breeze.slide", at[0], at[1], at[2], 1.5f, 1.6f);
        if (t == warn) f.notice("Sneak under it and thump it!", 0xFF66CC);
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        if (broke >= 0) return coach;
        Coach go = coach;
        if (coach.x() == null) {
            float plane = start + turn * (t - stage.warn());
            float x = cos(plane) * 1.6f, z = -sin(plane) * 1.6f;
            if (x * me.pos.x + z * me.pos.z < 0) {
                x = -x;
                z = -z;
            }
            if (clear(t, me.pos.x, me.pos.z, x, z)) {
                go = new Coach(x, z, coach.jump(), coach.sneak(), false,
                        coach.sneak() ? "Sneak!" : "Thump the bunny");
            }
        }
        return go.striking("bunny");
    }

    /** Whether the walk from one spot to another stays out from under every sweet still to land. */
    private boolean clear(int t, float fromX, float fromZ, float toX, float toZ) {
        for (Sweet sweet : drops) {
            if (sweet.lands() + 2 < t) continue;
            float dx = toX - fromX, dz = toZ - fromZ, length = dx * dx + dz * dz;
            float along = length == 0 ? 0 : clamp01(((sweet.x() - fromX) * dx + (sweet.z() - fromZ) * dz) / length);
            if (Math.hypot(fromX + dx * along - sweet.x(), fromZ + dz * along - sweet.z()) < sweet.r() + 0.6f) {
                return false;
            }
        }
        return true;
    }
}
