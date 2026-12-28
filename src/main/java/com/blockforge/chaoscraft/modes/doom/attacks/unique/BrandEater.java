package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.*;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The Soul Glutton eats brands. Stand in its open jaws long enough and it sucks one off you, but be
 * out before they snap shut, while its tongue lashes and its belly throws rings of heat.
 */
class BrandEater extends DoomFree {
    private static final float BEAST = 6;
    private static final float MOUTH = 3.2f;
    private static final int LOCK = 28;
    private static final int MEAL = 20;

    private Bone belly, lower, upper, tongue, lip;
    private int meals;
    private float[][] lick;
    private final Map<UUID, Integer> sat = new HashMap<>();
    private final Set<UUID> eaten = new HashSet<>();

    @Override
    protected void build() {
        meals = Math.round(stage.option("lashes"));
        lick = new float[meals][];
        belly = bone();
        belly.add(block("blackstone", 0, 2.2f, 1.0f, 4.4f, 4.0f, 2.6f));
        belly.add(block("polished_blackstone", -2.6f, 1.4f, 0.6f, 1.2f, 2.8f, 2.2f).rotZ(0.25));
        belly.add(block("polished_blackstone", 2.6f, 1.4f, 0.6f, 1.2f, 2.8f, 2.2f).rotZ(-0.25));
        belly.add(block("orange_stained_glass", 0, 1.4f, -0.35f, 2.4f, 1.6f, 0.3f));
        belly.add(block("shroomlight", 0, 1.4f, 0.0f, 1.6f, 1.0f, 0.3f));
        for (float x : new float[]{-1.6f, 1.6f}) {
            belly.add(block("blackstone", x * 1.3f, 5.3f, 1.0f, 0.7f, 2.0f, 0.7f).rotZ(-x * 0.25));
        }
        upper = bone();
        upper.add(block("blackstone", 0, 0.4f, 0, 3.8f, 1.1f, 2.4f));
        for (int i = -3; i <= 3; i++) upper.add(block("bone_block", i * 0.55f, -0.4f, -1.0f, 0.3f, 0.6f, 0.3f));
        for (float x : new float[]{-1.0f, 1.0f}) {
            upper.add(block("shroomlight", x, 0.8f, -1.15f, 0.55f, 0.45f, 0.2f).glow(0xFF5500));
        }
        lower = bone();
        lower.add(block("polished_blackstone", 0, 0, 0, 3.8f, 0.35f, 2.4f));
        for (int i = -3; i <= 3; i++) lower.add(block("bone_block", i * 0.55f, 0.4f, -1.0f, 0.3f, 0.5f, 0.3f));
        tongue = bone();
        tongue.add(block("red_concrete", 0, 0, 0.5f, 1, 0.3f, 1));
        tongue.add(block("red_nether_bricks", 0, 0.05f, 1.02f, 1.3f, 0.45f, 0.08f));
        lip = bone();
        band(lip, "red_nether_bricks", 1.5f, 14, 0.3f, 0.16f, 0.1f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private int every() {
        return Math.max(60, ticks(stage.option("lash-every")));
    }

    private int lash(int k) {
        return stage.warn() + LOCK + k * every();
    }

    private float ringSpeed() {
        return Brands.limit(0.45f * stage.speed(), 0.4f, 0.6f);
    }

    private float bite() {
        return Brands.limit(1.8f * stage.size(), 1.6f, 2.2f);
    }

    @Override
    public int duration() {
        return lash(meals - 1) + 75;
    }

    private Hit.Lane lane(int k) {
        float[] l = lick[k];
        return new Hit.Lane(0, MOUTH + 1, l[0], l[1], Brands.limit(1.6f * stage.size(), 1.3f, 2.4f), 0, 3);
    }

    private List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < meals; k++) {
            int since = t - lash(k);
            if (since < 0) continue;
            if (since < 3 && lick[k] != null) hits.add(lane(k));
            if (since >= 24) {
                float radius = 2 + (since - 24) * ringSpeed();
                if (radius < 17) hits.add(new Hit.Ring(0, BEAST, radius, 0.6f, 0, 0.6f));
            }
            if (since >= 45 && since < 48) hits.add(new Hit.Circle(0, MOUTH, bite(), 0, 3));
        }
        return hits;
    }

    /** Whether the jaws are gaping, this long after a lash. */
    private static boolean gaping(int since) {
        return since >= 10 && since < 45;
    }

    private int phase(int t) {
        int k = 0;
        while (k < meals - 1 && t >= lash(k) + 52) k++;
        return k;
    }

    @Override
    protected void draw(int t, Frame f) {
        int k = phase(t);
        if (t == lash(k) - LOCK) {
            Actor who = Brands.hottest(stage);
            float dx = who.pos.x, dz = who.pos.z - (MOUTH + 1);
            float far = (float) Math.max(0.5, Math.hypot(dx, dz));
            float reach = Math.min(18, far + 7);
            lick[k] = new float[]{dx / far * reach, MOUTH + 1 + dz / far * reach};
            f.sound("entity.ravager.roar", 0, 3, BEAST, 3f, 0.5f);
            if (k == 0) f.notice("Its open jaws suck a brand off you - be out before they shut!", 0xFFAA33);
        }
        int since = t - lash(k);
        float rise = smooth(t / 20f);
        float sunk = -7 * (1 - rise);
        float gape = gaping(since) ? smooth((since - 10) / 6f) : since >= 45 ? 0 : 0.25f + sin(t * 0.1) * 0.08f;
        if (since >= 0 && since < 10) gape = 0.6f;
        f.bone(belly).at(since >= 18 && since < 24 ? sin(t * 3) * 0.12f : 0, sunk, BEAST);
        f.bone(upper).at(0, 2.3f + gape * 1.6f + sunk, MOUTH + 1.1f).rotX(-gape * 0.25);
        // The bottom jaw drops flat to the floor to take you in
        f.bone(lower).at(0, lerp(1.6f, 0.02f, clamp01(gape)) + sunk, lerp(MOUTH + 1.1f, MOUTH, clamp01(gape)));
        Frame.State ring = f.bone(lip).at(0, sunk, MOUTH);
        if (!gaping(since)) ring.hide();

        Frame.State red = f.bone(tongue);
        if (lick[k] == null || since < -4 || since > 9) red.hide();
        else {
            float dx = lick[k][0], dz = lick[k][1] - (MOUTH + 1);
            float length = (float) Math.hypot(dx, dz);
            float out = since < 0 ? (since + 4) / 16f : since < 3 ? 1 : 1 - (since - 3) / 7f;
            red.at(0, 0.6f, MOUTH + 1).rotY(angle(dx, dz)).scale(1.2f, 1, Math.max(0.1f, length * out));
        }

        List<Hit> now = zones(t);
        now.forEach(f::hit);
        if (t % 3 == 0) {
            if (lick[k] != null && since < 0) f.warn(lane(k), 0xFF3355);
            if (since >= 4 && since < 24) f.warn(new Hit.Ring(0, BEAST, 2, 0.6f, 0, 0.6f), 0xFFAA22);
            if (since >= 20 && since < 45) f.warn(new Hit.Circle(0, MOUTH, bite(), 0, 3), since < 32 ? 0x55FF66 : 0xFF2222);
        }
        for (Hit hit : now) {
            if (hit instanceof Hit.Ring r && t % 2 == 0) {
                halo(f, 0xFF8822, 0, BEAST, r.radius(), 0.25f, Math.min(48, Math.round(r.radius() * 4)));
            }
        }
        if (since == 0) f.sound("entity.hoglin.attack", 0, 2, MOUTH, 4f, 0.5f);
        if (since == 24) f.sound("entity.blaze.shoot", 0, 1, BEAST, 4f, 0.5f);
        if (since == 45) {
            f.sound("entity.evoker_fangs.attack", 0, 1, MOUTH, 4f, 0.6f);
            f.particle("LARGE_SMOKE", 0, 1, MOUTH, 30, 0.9f);
        }
        if (gaping(since)) {
            if (t % 3 == 0) {
                for (int i = 0; i < 5; i++) {
                    float a = TAU * i / 5 + t * 0.2f;
                    f.particle("SOUL", sin(a) * 1.1f, 0.5f + (t % 9) * 0.1f, MOUTH + cos(a) * 1.1f, 1, 0);
                }
            }
            for (Actor actor : stage.actors) {
                if (!Brands.on(actor, 0, MOUTH, 1.6f) || eaten.contains(actor.id)) continue;
                int time = sat.merge(actor.id, 1, Integer::sum);
                Brands.mark(f, Brands.COOL, actor);
                if (time >= MEAL) {
                    eaten.add(actor.id);
                    stage.release(actor);
                    Brands.hiss(f, actor.pos.x, 1.5f, actor.pos.z);
                    f.sound("entity.generic.eat", 0, 2, MOUTH, 4f, 0.5f);
                }
            }
        }
        if (t % 5 == 0) f.particle("CAMPFIRE_COSY_SMOKE", 0, 6.2f, BEAST + 1, 3, 1.6f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = phase(t);
        int since = t - lash(k);
        Coach job = Coach.NONE;
        if (stage.stacks(me) > 0 && !eaten.contains(me.id) && since >= 6 && since < 45 - 16) {
            job = Coach.run(0, MOUTH, "Feed it a brand");
        } else if (me.distanceXZ(0, MOUTH) < bite() + 0.9f) {
            float[] off = Brands.away(me, 0, MOUTH, bite() + 1.6f, 9);
            job = Coach.run(off[0], off[1], "Out of its jaws");
        }
        return DoomParts.weave(t, me, job, this::zones, leash(t));
    }
}
