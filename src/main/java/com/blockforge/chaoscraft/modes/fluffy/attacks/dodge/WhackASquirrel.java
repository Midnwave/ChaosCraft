package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Nine tree stumps and some very rude squirrels. Each one pops up and winds up an acorn the size of
 * a boulder: punch it before it throws, or be somewhere else when the acorn lands.
 */
public class WhackASquirrel extends ZoneScript {
    private static final float YARD = 8;
    private static final float SPACING = 3.5f;
    private static final int WIND = 26;
    private static final int FLIGHT = 18;

    private static final class Squirrel {
        int stump, from, whacked = -1;
        boolean golden, thrown;
    }

    private record Nut(int lands, float sx, float sz, float x, float z) {}

    private final List<Squirrel> squirrels = new ArrayList<>();
    private final List<Nut> nuts = new ArrayList<>();
    private Bone stumps, fence;
    private Bone[] bodies, held, flying;
    private int active, every, next;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        active = Math.round(stage.option("active-ticks"));
        every = Math.max(18, Math.round(stage.option("pop-every") / stage.speed()));
        next = stage.warn() - 14;
        stumps = bone();
        for (int i = 0; i < 9; i++) {
            float x = stumpX(i), z = stumpZ(i);
            FluffyShapes.disc(stumps, "stripped_oak_log", x, 0.35f, z, 0.95f, 0.7f);
            FluffyShapes.ring(stumps, "spruce_log", x, 0.3f, z, 0.95f, 12, 0.22f, 0.6f);
            FluffyShapes.add(stumps, "black_concrete", x, 0.72f, z, 0.9f, 0.03f, 0.9f);
        }
        bodies = new Bone[3];
        held = new Bone[3];
        for (int i = 0; i < 3; i++) {
            bodies[i] = bone();
            squirrel(bodies[i], i == 2 ? "brown_wool" : "orange_terracotta", i == 2 ? "brown_terracotta" : "orange_wool");
            held[i] = bone();
            acorn(held[i], 0.45f);
        }
        flying = new Bone[6];
        for (int i = 0; i < flying.length; i++) {
            flying[i] = bone();
            acorn(flying[i], 0.85f * size);
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    private static void squirrel(Bone b, String fur, String tail) {
        FluffyShapes.add(b, fur, 0, 0.7f, 0, 0.9f, 1.2f, 0.8f);
        FluffyShapes.add(b, "white_wool", 0, 0.65f, 0.4f, 0.55f, 0.85f, 0.08f);
        FluffyShapes.ball(b, fur, 0, 1.65f, 0.15f, 0.55f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(b, fur, side * 0.3f, 2.25f, 0.1f, 0.24f, 0.45f, 0.16f);
            FluffyShapes.add(b, "black_concrete", side * 0.23f, 1.78f, 0.66f, 0.15f, 0.19f, 0.08f);
            FluffyShapes.add(b, "white_concrete", side * 0.1f, 1.33f, 0.68f, 0.13f, 0.2f, 0.06f);
            FluffyShapes.add(b, fur, side * 0.45f, 1.0f, 0.45f, 0.22f, 0.22f, 0.55f);
        }
        FluffyShapes.add(b, "pink_concrete", 0, 1.57f, 0.72f, 0.16f, 0.12f, 0.08f);
        float[][] curl = {{0.4f, -0.65f, 0.34f}, {0.95f, -0.95f, 0.46f}, {1.7f, -1.0f, 0.55f}, {2.35f, -0.7f, 0.45f},
                {2.5f, -0.15f, 0.3f}};
        for (float[] puff : curl) FluffyShapes.ball(b, tail, 0, puff[0], puff[1], puff[2]);
    }

    private static void acorn(Bone b, float r) {
        FluffyShapes.ball(b, "stripped_jungle_log", 0, 0, 0, r);
        FluffyShapes.disc(b, "brown_concrete", 0, r * 0.7f, 0, r * 1.05f, r * 0.5f);
        FluffyShapes.add(b, "brown_terracotta", 0, r * 1.15f, 0, r * 0.25f, r * 0.55f, r * 0.25f);
    }

    private static float stumpX(int i) {
        return (i % 3 - 1) * SPACING;
    }

    private static float stumpZ(int i) {
        return (i / 3 - 1) * SPACING;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 60;
    }

    private Squirrel on(int stump, int t) {
        for (Squirrel s : squirrels) if (s.stump == stump && t < end(s)) return s;
        return null;
    }

    private static int end(Squirrel s) {
        return s.whacked >= 0 ? s.whacked + 10 : s.from + WIND + 10;
    }

    private void pop(int t) {
        int alive = 0;
        for (Squirrel s : squirrels) if (t < end(s)) alive++;
        if (alive >= 3) return;
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (on(i, t) == null && stage.target.distanceXZ(stumpX(i), stumpZ(i)) > 1.6f) free.add(i);
        }
        Squirrel squirrel = new Squirrel();
        squirrel.stump = free.get(stage.random.nextInt(free.size()));
        squirrel.from = t;
        squirrel.golden = squirrels.size() % 4 == 3;
        squirrels.add(squirrel);
    }

    private void fling(Squirrel s, int t) {
        s.thrown = true;
        Actor prey = stage.actors.get(squirrels.indexOf(s) % stage.actors.size());
        float sx = stumpX(s.stump), sz = stumpZ(s.stump), x = prey.pos.x, z = prey.pos.z;
        nuts.add(new Nut(t + FLIGHT, sx, sz, x, z));
        if (s.golden) {
            float dx = x - sx, dz = z - sz, length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            for (int side = -1; side <= 1; side += 2) {
                nuts.add(new Nut(t + FLIGHT + 6, sx, sz, x - dz / length * 3.2f * side, z + dx / length * 3.2f * side));
            }
        }
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Nut nut : nuts) {
            if (t >= nut.lands() && t <= nut.lands() + 2) hits.add(new Hit.Circle(nut.x(), nut.z(), 1.6f * size, 0, 3));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (Squirrel s : squirrels) {
            if (id.equals("sq" + s.stump) && !s.thrown && s.whacked < 0) s.whacked = -2;
        }
    }

    @Override
    protected void show(int t, Frame f) {
        if (t >= next && t < stage.warn() + active) {
            pop(t);
            next = t + every;
        }
        for (Squirrel s : squirrels) {
            if (s.whacked == -2) {
                s.whacked = t;
                float x = stumpX(s.stump), z = stumpZ(s.stump);
                f.sound("entity.fox.hurt", x, 2, z, 3f, 1.5f);
                f.sound("block.wood.hit", x, 1, z, 3f, 0.6f);
                f.particle("CRIT", x, 2.2f, z, 20, 0.6f);
                FluffyShapes.confetti(f, x, 2f, z, 0.7f, 6);
            }
            if (!s.thrown && s.whacked < 0 && t >= s.from + WIND) fling(s, t);
        }

        float rise = smooth(t / 14f);
        f.bone(stumps).at(0, -1.2f * (1 - rise), 0);
        boolean[] used = new boolean[3];
        for (int i = 0; i < squirrels.size(); i++) {
            Squirrel s = squirrels.get(i);
            if (t >= end(s)) continue;
            int slot = 0;
            while (slot < 2 && used[slot]) slot++;
            used[slot] = true;
            float x = stumpX(s.stump), z = stumpZ(s.stump);
            float up = smooth((t - s.from) / 8f) * (1 - smooth((t - end(s) + 8) / 8f));
            float facing = (float) Math.atan2(stage.target.pos.x - x, stage.target.pos.z - z);
            float wind = s.whacked < 0 && !s.thrown ? smooth((t - s.from - 8) / (float) (WIND - 8)) : 0;
            Frame.State body = f.bone(bodies[slot]).at(x, 0.7f - 1.9f * (1 - up), z).rotY(facing).rotX(-0.35f * wind);
            if (s.whacked >= 0) body.scale(1.3f, 0.35f, 1.3f).rotY((t - s.whacked) * 0.8);
            Frame.State nut = f.bone(held[slot]).at(x + sin(facing) * (0.9f - 1.3f * wind), 2.0f + 0.9f * wind - 1.9f * (1 - up),
                    z + cos(facing) * (0.9f - 1.3f * wind));
            if (s.golden) nut.scale(1.6f);
            if (s.thrown || s.whacked >= 0) nut.hide();
            if (!s.thrown && s.whacked < 0 && t > s.from + 4) {
                f.target("sq" + s.stump, x, 2.0f, z, 0.9f);
                if (wind > 0.55f) body.danger();
                if (s.golden && t % 3 == 0) f.dust(0xFFD700, x, 2.6f, z, 3, 0.5f, 1.3f);
            }
            if (t == s.from) {
                f.sound("entity.fox.screech", x, 1, z, 1f, 1.9f);
                f.sound("block.wood.break", x, 1, z, 2f, 1.2f);
                if (s.golden) f.notice("A golden squirrel: three acorns!", 0xFFD700);
            }
            if (s.whacked < 0 && t == s.from + WIND - 8) f.sound("block.note_block.pling", x, 2, z, 3f, 1.8f);
            if (s.thrown && t == s.from + WIND) f.sound("entity.snowball.throw", x, 2, z, 3f, 0.5f);
        }
        for (int i = 0; i < 3; i++) {
            if (used[i]) continue;
            f.bone(bodies[i]).hide();
            f.bone(held[i]).hide();
        }

        int air = 0;
        for (Nut nut : nuts) {
            int left = nut.lands() - t;
            if (left < -6 || left > FLIGHT) continue;
            if (left == 0) {
                f.sound("block.wood.break", nut.x(), 0, nut.z(), 3f, 0.6f);
                f.sound("entity.generic.explode", nut.x(), 0, nut.z(), 0.8f, 1.6f);
                f.particle("CRIT", nut.x(), 0.4f, nut.z(), 26, 1.3f);
            }
            if (air >= flying.length) continue;
            float k = clamp01(1 - left / (float) FLIGHT);
            f.bone(flying[air++]).at(lerp(nut.sx(), nut.x(), k), 2.5f * (1 - k) + 0.7f + sin(Math.PI * k) * 4,
                    lerp(nut.sz(), nut.z(), k)).rotY(t * 0.3).rotX(k * 7).danger();
            if (left > 0 && left % 3 == 0) f.warn(new Hit.Circle(nut.x(), nut.z(), 1.6f * size, 0, 3), 0xFF5522);
        }
        for (int i = air; i < flying.length; i++) f.bone(flying[i]).hide();
        if (t == stage.warn()) f.notice("Punch the squirrels before they throw!", 0xFFAA33);
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        if (coach.x() != null) return coach;
        Squirrel nearest = null;
        for (Squirrel s : squirrels) {
            if (s.thrown || s.whacked >= 0 || t <= s.from + 5) continue;
            if (nearest == null || me.distanceXZ(stumpX(s.stump), stumpZ(s.stump))
                    < me.distanceXZ(stumpX(nearest.stump), stumpZ(nearest.stump))) {
                nearest = s;
            }
        }
        if (nearest == null) return coach;
        float x = stumpX(nearest.stump), z = stumpZ(nearest.stump);
        if (me.distanceXZ(x, z) < 3) return coach.striking("sq" + nearest.stump);
        float dx = me.pos.x - x, dz = me.pos.z - z, length = (float) Math.hypot(dx, dz);
        float toX = x + dx / length * 2.4f, toZ = z + dz / length * 2.4f;
        if (!clear(t, me.pos.x, me.pos.z, toX, toZ)) return coach.striking("sq" + nearest.stump);
        return Coach.go(toX, toZ, "Whack it!").striking("sq" + nearest.stump);
    }

    /** Whether the walk from one spot to another stays out from under every acorn still to land. */
    private boolean clear(int t, float fromX, float fromZ, float toX, float toZ) {
        for (Nut nut : nuts) {
            if (nut.lands() + 2 < t) continue;
            float dx = toX - fromX, dz = toZ - fromZ, length = dx * dx + dz * dz;
            float along = length == 0 ? 0 : clamp01(((nut.x() - fromX) * dx + (nut.z() - fromZ) * dz) / length);
            if (Math.hypot(fromX + dx * along - nut.x(), fromZ + dz * along - nut.z()) < 1.6f * size + 0.6f) return false;
        }
        return true;
    }
}
