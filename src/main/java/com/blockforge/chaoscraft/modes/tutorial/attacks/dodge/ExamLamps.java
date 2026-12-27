package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Eight giant desk lamps ring the yard. Some of them buzz and then flash together: face a lamp that
 * stayed dark. Early on it is only the one you are looking at, later there are more.
 */
class ExamLamps extends Lesson {
    private static final int LAMPS = 8;
    private static final float RING = 14f;
    private static final float YARD = 5f;

    private final Bone[] posts = new Bone[LAMPS];
    private final Bone[] bulbs = new Bone[LAMPS];
    private int count, buzz, rest;
    private final List<List<Integer>> sets = new ArrayList<>();

    @Override
    protected void build() {
        count = Math.round(stage.option("flashes"));
        buzz = beat(stage.option("buzz-ticks"), 22);
        rest = beat(24, 18);
        for (int i = 0; i < count; i++) sets.add(null);
        String[] shades = {"red_concrete", "blue_concrete", "lime_concrete", "yellow_concrete",
                "purple_concrete", "orange_concrete", "cyan_concrete", "pink_concrete"};
        for (int i = 0; i < LAMPS; i++) {
            double a = Math.PI * 2 * i / LAMPS;
            float x = sin(a) * RING;
            float z = cos(a) * RING;
            // Bent neck leaning in toward the yard
            float nx = -sin(a);
            float nz = -cos(a);
            Bone post = bone();
            post.add(Props.box(shades[i], x, 0.25f, z, 2f, 0.5f, 2f).rotY(0));
            post.add(Props.beam("iron_block", x, 0.4f, z, x - nx * 0.9f, 3.2f, z - nz * 0.9f, 0.36f));
            post.add(Props.beam("iron_block", x - nx * 0.9f, 3.2f, z - nz * 0.9f, x + nx * 1.0f, 5.2f, z + nz * 1.0f, 0.36f));
            for (int k = 0; k < 3; k++) {
                float s = 0.9f + k * 0.5f;
                float out = 1.1f + k * 0.42f;
                post.add(Props.box(shades[i], x + nx * out, 5.2f - k * 0.36f, z + nz * out, s, 0.45f, s).rotY(a));
            }
            posts[i] = post;
            bulbs[i] = bone();
            for (Part part : Shapes.orb("glowstone", 0.75f)) {
                part.center.set(x + nx * 2.3f, 3.9f, z + nz * 2.3f);
                bulbs[i].add(part.ghost());
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int lock(int i) {
        return Math.max(4, stage.warn() + 2 - buzz) + i * (buzz + rest);
    }

    private int flash(int i) {
        return lock(i) + buzz;
    }

    @Override
    public int duration() {
        return flash(count - 1) + rest + 16;
    }

    private static float x(int lamp) {
        return (float) Math.sin(Math.PI * 2 * lamp / LAMPS) * RING;
    }

    private static float z(int lamp) {
        return (float) Math.cos(Math.PI * 2 * lamp / LAMPS) * RING;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < count; i++) {
            if (sets.get(i) == null || t < flash(i) || t >= flash(i) + 3) continue;
            List<Hit> hits = new ArrayList<>();
            for (int lamp : sets.get(i)) hits.add(new Hit.Stare(x(lamp), z(lamp), 0, 0, RING));
            return hits;
        }
        return List.of();
    }

    /** The lamp most in front of where the player is looking, then others for the harder rounds. */
    private List<Integer> choose(int round) {
        Actor p = stage.target;
        Vector3f at = ahead(p, buzz, fence(0));
        double facing = Math.atan2(p.facing.x, p.facing.z);
        int front = 0;
        double best = Double.MAX_VALUE;
        for (int lamp = 0; lamp < LAMPS; lamp++) {
            double off = Math.abs(wrap(Math.atan2(x(lamp) - at.x, z(lamp) - at.z) - facing));
            if (off < best) {
                best = off;
                front = lamp;
            }
        }
        List<Integer> set = new ArrayList<>(List.of(front));
        if (round >= 2) set.add((front + (stage.random.nextBoolean() ? 2 : 6)) % LAMPS);
        if (round >= 4) set.add((front + 4) % LAMPS);
        return set;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        int i = 0;
        while (i < count - 1 && t >= lock(i + 1)) i++;
        if (t == lock(i)) {
            sets.set(i, choose(i));
            replan();
            f.notice("Don't look at a lit lamp!", 0xFFD040);
        }
        List<Integer> set = sets.get(i);
        int into = t - lock(i);
        for (int lamp = 0; lamp < LAMPS; lamp++) {
            f.bone(posts[lamp]).at(0, -7 * (1 - rise), 0);
            boolean chosen = set != null && set.contains(lamp) && t < flash(i) + 8;
            // Flickers, then holds steady just before it flashes
            boolean on = chosen && (into > buzz - 12 || into / 3 % 2 == 0);
            if (on) f.bone(bulbs[lamp]).at(0, 0, 0);
            else hide(f, bulbs[lamp]);
            if (!chosen) continue;
            if (into % 6 == 0 && t < flash(i)) {
                f.sound("block.note_block.didgeridoo", x(lamp) * 0.5f, 3, z(lamp) * 0.5f, 2f, 1f + into / (float) buzz);
            }
            if (t < flash(i) && t % 4 == 0) f.dust(0xFFF080, x(lamp) * 0.86f, 3.8f, z(lamp) * 0.86f, 6, 0.6f, 2f);
            if (t == flash(i)) {
                f.sound("block.respawn_anchor.set_spawn", x(lamp) * 0.4f, 3, z(lamp) * 0.4f, 3f, 1.6f);
                for (int k = 1; k < 9; k++) {
                    f.particle("END_ROD", x(lamp) * (1 - k / 14f), 3.9f - k * 0.25f, z(lamp) * (1 - k / 14f), 5, 0.3f);
                }
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = 0;
        while (i < count - 1 && t >= flash(i) + 3) i++;
        if (sets.get(i) == null || t < flash(i) - 12 || t >= flash(i) + 3) {
            return new Coach(null, null, false, false, false, "Watch which lamps light up");
        }
        // The way of looking, nearest to the one already faced, that no lit lamp is anywhere near
        double facing = Math.atan2(me.facing.x, me.facing.z);
        double pick = facing;
        double best = Double.MAX_VALUE;
        for (int k = 0; k < 32; k++) {
            double a = Math.PI * 2 * k / 32;
            boolean dark = true;
            for (int lamp : sets.get(i)) {
                double off = Math.abs(wrap(Math.atan2(x(lamp) - me.pos.x, z(lamp) - me.pos.z) - a));
                if (off < Math.toRadians(48)) dark = false;
            }
            double turn = Math.abs(wrap(a - facing));
            if (dark && turn < best) {
                best = turn;
                pick = a;
            }
        }
        return new Coach(null, null, false, false, false, "Face a dark lamp")
                .lookingAt(me.pos.x + sin(pick) * 5, me.pos.z + cos(pick) * 5);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
