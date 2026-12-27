package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A fungal peacock. It hops three pecks along a line and shakes a ripple off, beats one wing across at head
 * height and the other back along the floor, and fans its spore eyes to shut a ring round you that bursts.
 * Its job: it drops seeds. Stand under each one to catch it; one that reaches the floor roots into a patch.
 * Times match the cc_co_blight_peacock model's animations.
 */
public class BlightPeacock extends Strain {
    private static final float CATCH = 1.4f, PATCH = 1.2f, FAN = 1.3f;
    private static final int MARKS = 3, PATCHES = 6;

    private static final class Seed {
        private final String id;
        private final Vector3f from, to;
        private final int start, land;
        private boolean gone;

        private Seed(String id, Vector3f from, Vector3f to, int start, int land) {
            this.id = id;
            this.from = from;
            this.to = to;
            this.start = start;
            this.land = land;
        }
    }

    private final Bone[] marks = new Bone[MARKS], patches = new Bone[PATCHES];
    private final List<Seed> seeds = new ArrayList<>();
    private final List<Vector3f> rooted = new ArrayList<>();
    private final Vector3f[] pecks = new Vector3f[3];
    private int caught, dropped, nextSeed, nextPulse;

    @Override
    public String model() {
        return "cc_co_blight_peacock";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("peck", 1.2f, 2.8f), new Move("wings", 1.15f, 3.2f), new Move("bloom", 1.4f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Catch its seeds before they take root!";
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "peck", "bloom" -> beside(6);
            case "wings" -> beside(4);
            default -> super.spot(act);
        };
    }

    @Override
    protected void dress() {
        for (int i = 0; i < MARKS; i++) {
            marks[i] = bone();
            Glitch.hoop(marks[i], "white_concrete", CATCH, 12, 0.12f, 0.12f);
            marks[i].add(Glitch.box("sea_lantern", 0, 0.06f, 0, 0.3f, 0.08f, 0.3f).glow(0xE0FFB0));
        }
        for (int i = 0; i < PATCHES; i++) {
            patches[i] = bone();
            for (int k = 0; k < 3; k++) {
                float x = sin(k * 2.1f + i) * 0.55f, z = cos(k * 2.1f + i) * 0.55f, high = 0.5f + k * 0.2f;
                patches[i].add(Glitch.box("mushroom_stem", x, high / 2, z, 0.18f, high, 0.18f));
                patches[i].add(Glitch.box(k == 1 ? "crimson_hyphae" : "purple_concrete", x, high + 0.1f, z, 0.6f,
                        0.24f, 0.6f).rotY(k));
            }
            patches[i].add(Glitch.box("shroomlight", 0, 0.12f, 0, 0.5f, 0.2f, 0.5f).glow(0xFF60E0));
        }
    }

    // ---- moves ----

    @Override
    protected void plot(Act act) {
        Vector3f here = act.origin;
        switch (act.kind) {
            case "peck" -> {
                float far = (float) Math.hypot(act.aim.x - here.x, act.aim.z - here.z);
                for (int i = 0; i < 3; i++) {
                    pecks[i] = inside(ahead(here, act.yaw, Math.max(2 + i * 0.5f, far + (i - 1) * 2.6f)), 11);
                }
                strike(act, 1.2f, 1.35f, circle(pecks[0], 1.9f * size));
                later(act, 1.5f, 1.65f, 1.0f, circle(pecks[1], 1.9f * size));
                later(act, 1.8f, 1.95f, 1.3f, circle(pecks[2], 1.9f * size));
                roll(act, 2.35f, pecks[2].x, pecks[2].z, 1.5f, 9, 9);
            }
            case "wings" -> {
                float yaw = act.yaw, reach = 8 * size;
                // One wing passes left to right at head height, the other comes back along the floor
                sweep(act, 1.15f, 1.65f, k -> wedge(here, yaw + FAN - 2 * FAN * k, 0.22f, 0, reach, HEAD, TOP));
                mark(act.commit, when(act, 1.15f), wedge(here, yaw, FAN + 0.1f, 0, reach, HEAD, TOP));
                int first = when(act, 2.15f), length = Math.max(3, when(act, 2.7f) - first);
                for (int i = 0; i < length; i++) {
                    float k = (i + 0.5f) / length;
                    plan(first + i, 1, wedge(here, yaw - FAN + 2 * FAN * k, 0.22f, 0, reach, 0, LOW));
                }
                mark(when(act, 1.65f), first, wedge(here, yaw, FAN + 0.1f, 0, reach, 0, LOW));
            }
            case "bloom" -> {
                roll(act, 1.4f, act.aim.x, act.aim.z, 6, 0.6f, 5.4f);
                later(act, 2.9f, 3.05f, 1.9f, circle(act.aim, 2.4f * size));
            }
            default -> {
            }
        }
    }

    @Override
    protected void perform(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "peck" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.parrot.imitate.phantom", pos.x, 3, pos.z, 3f, 0.6f);
                // Each hop carries it on to where the next peck lands
                if (u >= 0.7f && u <= 1.95f) {
                    int i = u < 1.36f ? 0 : u < 1.66f ? 1 : 2;
                    Vector3f to = ahead(pecks[i], act.yaw + (float) Math.PI, 1.8f);
                    float k = i == 0 ? clamp01((u - 0.9f) / 0.3f) : clamp01((u - (i == 1 ? 1.36f : 1.66f)) / 0.14f);
                    Vector3f start = i == 0 ? act.origin : ahead(pecks[i - 1], act.yaw + (float) Math.PI, 1.8f);
                    pos.set(start).lerp(inside(to, 10.5f), k);
                }
                for (int i = 0; i < 3; i++) {
                    if (!moment(act, t, 1.2f + 0.3f * i)) continue;
                    f.sound("block.wood.break", pecks[i].x, 0, pecks[i].z, 3f, 0.6f);
                    f.sound("entity.player.attack.crit", pecks[i].x, 0, pecks[i].z, 3f, 0.6f);
                    Glitch.burst(f, pecks[i].x, 0.4f, pecks[i].z, 1.2f);
                }
                if (moment(act, t, 2.35f)) f.sound("entity.breeze.wind_burst", pos.x, 1, pos.z, 2f, 1.2f);
            }
            case "wings" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.phantom.flap", pos.x, 3, pos.z, 3f, 0.5f);
                gust(act, f, u, 1.15f, 1.65f, FAN, -FAN, 2.0f);
                gust(act, f, u, 2.15f, 2.7f, -FAN, FAN, 0.4f);
                if (moment(act, t, 1.15f) || moment(act, t, 2.15f)) {
                    f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 3f, 0.5f);
                }
            }
            case "bloom" -> {
                if (moment(act, t, 0.5f)) f.notice("It fans its tail: hop the ring, then leave the middle!", 0xC0FF60);
                if (moment(act, t, 1.4f)) {
                    f.sound("block.amethyst_block.resonate", pos.x, 3, pos.z, 3f, 0.6f);
                    f.sound("entity.illusioner.cast_spell", pos.x, 3, pos.z, 3f, 0.8f);
                }
                if (u >= 1.4f && u < 2.9f && t % 3 == 0) {
                    f.particle("SPORE_BLOSSOM_AIR", act.aim.x, 1.5f, act.aim.z, 30, 3);
                    f.particle("HAPPY_VILLAGER", pos.x, 3.4f, pos.z, 8, 1.6f);
                }
                if (moment(act, t, 2.9f)) {
                    f.sound("block.mud.break", act.aim.x, 0, act.aim.z, 3f, 0.5f);
                    f.particle("DRAGON_BREATH", act.aim.x, 0.4f, act.aim.z, 60, 1.6f);
                    puff(f, "SNEEZE", act.aim.x, act.aim.z, 2.2f * size, 14);
                }
            }
            default -> {
            }
        }
    }

    private void gust(Act act, Frame f, float u, float from, float to, float start, float end, float height) {
        if (u < from || u > to) return;
        float a = act.yaw + lerp(start, end, (u - from) / (to - from));
        for (float d = 2; d <= 7.5f; d += 1.1f) {
            Vector3f p = ahead(act.origin, a, d);
            f.particle("GUST", p.x, height, p.z, 1, 0.1f);
            f.particle("SPORE_BLOSSOM_AIR", p.x, height, p.z, 3, 0.3f);
        }
    }

    // ---- the seeds ----

    @Override
    protected void begin(Act act, Frame f) {
        seeds.clear();
        rooted.clear();
        caught = 0;
        nextSeed = now + ticks(1.0f);
        nextPulse = now + ticks(4.0f);
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int flight = Math.max(lead() + 4, ticks(2.2f));
        int falling = 0;
        for (Seed seed : seeds) {
            if (!seed.gone) falling++;
        }
        if (t >= nextSeed && falling < 2 && t + flight + 5 < failAt(act)) {
            drop(t, flight, f);
            nextSeed = t + ticks(1.4f);
        }
        for (Seed seed : seeds) {
            if (seed.gone || t < seed.land) continue;
            seed.gone = true;
            Actor under = null;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(seed.to.x, seed.to.z) <= CATCH) under = actor;
            }
            if (under != null) {
                caught++;
                stage.release(under);
                f.notice("Caught! " + caught + " / " + wanted(), 0x60FF80);
                f.sound("entity.item.pickup", seed.to.x, 1, seed.to.z, 3f, 0.7f);
                f.particle("HAPPY_VILLAGER", seed.to.x, 1.2f, seed.to.z, 20, 0.8f);
            } else if (rooted.size() < PATCHES) {
                rooted.add(seed.to);
                int from = t + lead();
                if (from < failAt(act)) {
                    Hit.Circle patch = circle(seed.to, PATCH);
                    plan(from, failAt(act) - from, patch);
                    mark(t, from, patch);
                }
                f.sound("block.roots.place", seed.to.x, 0, seed.to.z, 3f, 0.6f);
                f.particle("DRAGON_BREATH", seed.to.x, 0.3f, seed.to.z, 14, 0.5f);
            }
        }
        if (t >= nextPulse && t + lead() + 24 < failAt(act)) {
            roll(t + lead(), 0, 0, 1.5f, 11, 7);
            nextPulse = t + ticks(5.0f);
        }
    }

    private void drop(int t, int flight, Frame f) {
        Actor who = stage.actors.get(dropped % stage.actors.size());
        Vector3f spot = null;
        for (int tries = 0; tries < 30; tries++) {
            float way = stage.random.nextFloat() * 6.283f, far = 3 + stage.random.nextFloat() * 2.5f;
            Vector3f at = new Vector3f(who.pos.x + sin(way) * far, 0, who.pos.z + cos(way) * far);
            if (at.length() > 9 || at.distance(pos.x, 0, pos.z) < 2.5f) continue;
            boolean clear = true;
            for (Vector3f root : rooted) clear &= root.distance(at) > PATCH + 1.6f;
            spot = at;
            if (clear) break;
        }
        if (spot == null) spot = inside(new Vector3f(who.pos.x, 0, who.pos.z).mul(0.4f), 8);
        Vector3f tail = ahead(pos, yaw + (float) Math.PI, 0.8f);
        tail.y = 3.4f * size;
        seeds.add(new Seed("seed" + dropped++, tail, spot, t, t + flight));
        f.sound("entity.chicken.egg", tail.x, tail.y, tail.z, 3f, 0.6f);
        f.particle("SPORE_BLOSSOM_AIR", tail.x, tail.y, tail.z, 12, 0.6f);
    }

    private int wanted() {
        return Math.round(stage.option("seeds"));
    }

    @Override
    protected boolean done() {
        return caught >= wanted();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        Seed next = null;
        for (Seed seed : seeds) {
            if (!seed.gone && (next == null || seed.land < next.land)) next = seed;
        }
        return next == null ? Coach.NONE : Coach.run(next.to.x, next.to.z, "Get under the seed");
    }

    @Override
    protected void pose(Act act, int t, boolean job, Frame f) {
        int used = 0;
        if (job) {
            for (Seed seed : seeds) {
                if (seed.gone || used >= MARKS) continue;
                float k = clamp01((t - seed.start) / (float) (seed.land - seed.start));
                Vector3f at = new Vector3f(seed.from).lerp(seed.to, Math.min(1, k * 1.6f));
                at.y = lerp(seed.from.y, 0.6f, k) + sin(k * Math.PI) * 3;
                f.prop(seed.id, "item:pitcher_pod", at.x, at.y, at.z, t * 0.3f, 1.8f);
                f.particle("HAPPY_VILLAGER", at.x, at.y, at.z, 2, 0.1f);
                Glitch.pose(f, marks[used++]).at(seed.to.x, 0, seed.to.z).rotY(t * 0.08);
            }
        }
        for (int i = used; i < MARKS; i++) f.bone(marks[i]).hide();
        for (int i = 0; i < PATCHES; i++) {
            if (job && i < rooted.size()) {
                Vector3f root = rooted.get(i);
                Glitch.pose(f, patches[i]).at(root.x, 0, root.z).rotY(i);
            } else {
                f.bone(patches[i]).hide();
            }
        }
    }
}
