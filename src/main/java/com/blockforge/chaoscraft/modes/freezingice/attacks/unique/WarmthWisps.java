package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.Route;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Stolen warmth drifts loose over the ice, and the cold comes to take it back: a ring of frost closes on
 * each wisp and the spot bursts. Nobody has to touch one. Grab it before the ring arrives and it thaws you,
 * if you can still hop the ring and get clear.
 */
public class WarmthWisps extends ZoneScript {
    private static final float YARD = 11, OUT = 7;
    private static final int SHOW = 12, SHARDS = 3, RING_PARTS = 18;

    private int wisps, gap, close;
    private float[][] spots;
    private boolean[] taken;
    private final Bone[] orbs = new Bone[SHARDS], rings = new Bone[SHARDS], bursts = new Bone[SHARDS];
    private Route route;
    private final Map<UUID, float[]> picked = new HashMap<>();

    @Override
    protected void build() {
        wisps = Math.round(stage.option("wisps"));
        gap = Math.max(28, Math.round(stage.option("wisp-gap") / stage.speed()));
        // Never so slow that one hop cannot clear it
        close = Math.max(32, Math.round(OUT * stage.size() / Math.max(0.15f, 0.16f * stage.speed())));
        spots = new float[wisps][];
        taken = new boolean[wisps];
        rail(Fence.circle(0, 0, YARD));
        for (int i = 0; i < SHARDS; i++) {
            orbs[i] = bone();
            orb(orbs[i], "orange_stained_glass", 0, 0, 0, 0.42f);
            box(orbs[i], "shroomlight", 0, 0, 0, 0.3f, 0.3f, 0.3f).glow(0xFFAA33);
            rings[i] = bone();
            for (int k = 0; k < RING_PARTS; k++) {
                double a = k * Math.PI * 2 / RING_PARTS;
                beam(rings[i], k % 2 == 0 ? "packed_ice" : "blue_ice", sin(a), 0, cos(a), sin(a) * 0.93f, 0.45f,
                        cos(a) * 0.93f, 0.07f);
            }
            bursts[i] = bone();
            spike(bursts[i], 0, 0, 0, 2.6f, 0.8f);
            for (int k = 0; k < 5; k++) {
                double a = k * Math.PI * 2 / 5;
                beam(bursts[i], "ice", 0, 0, 0, sin(a) * 1.9f, 1.0f, cos(a) * 1.9f, 0.3f);
            }
        }
    }

    private int born(int i) {
        return stage.warn() + i * gap;
    }

    private int burstAt(int i) {
        return born(i) + SHOW + close;
    }

    @Override
    public int duration() {
        return burstAt(wisps - 1) + 26;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private void drift(int i) {
        Actor prey = ColdKit.coldest(stage);
        float x = prey.pos.x + prey.velocity.x * close, z = prey.pos.z + prey.velocity.z * close;
        double a = stage.random.nextDouble() * Math.PI * 2;
        // Every other one comes right to you; the rest are a temptation
        float far = i % 2 == 0 ? stage.random.nextFloat() : 3.5f + stage.random.nextFloat() * 2.5f;
        x += sin(a) * far;
        z += cos(a) * far;
        float out = length(x, z);
        if (out > YARD - 1.5f) {
            x *= (YARD - 1.5f) / out;
            z *= (YARD - 1.5f) / out;
        }
        spots[i] = new float[]{x, z};
        replan();
    }

    /** How far out the ring round wisp i is on tick t, or -1. */
    private float ring(int i, int t) {
        int age = t - born(i) - SHOW;
        if (age < 0 || age > close) return -1;
        return OUT * stage.size() * (1 - age / (float) close);
    }

    /** Gets clear of every spot that is going to burst, hopping whatever rings are in the way. */
    @Override
    public Coach coach(int t, Actor me) {
        if (route == null) route = new Route(this::at);
        float clear = 2.0f * stage.size() + 0.7f;
        Spot free = (x, z) -> {
            if (Math.hypot(x, z) > YARD - 0.5f) return false;
            for (int i = 0; i < wisps; i++) {
                if (spots[i] != null && t < burstAt(i) + 4 && Math.hypot(x - spots[i][0], z - spots[i][1]) < clear) {
                    return false;
                }
            }
            return true;
        };
        float[] to = picked.get(me.id);
        if (to == null || !free.is(to[0], to[1])) {
            to = nearest(me, free, 14);
            if (to != null) picked.put(me.id, to);
        }
        return route.steer(t, me, leash(t), to == null ? Coach.NONE : Coach.run(to[0], to[1], "Get clear of it"));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < wisps; i++) {
            if (spots[i] == null) continue;
            float r = ring(i, t);
            if (r >= 0) zones.add(new Hit.Ring(spots[i][0], spots[i][1], r, 0.3f, 0, 0.55f));
            int age = t - burstAt(i);
            if (age >= 0 && age < 4) zones.add(new Hit.Circle(spots[i][0], spots[i][1], 2.0f * stage.size(), 0, 3));
        }
        return zones;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < wisps; i++) if (t == born(i)) drift(i);
        for (int k = 0; k < SHARDS; k++) {
            f.bone(orbs[k]).hide();
            f.bone(rings[k]).hide();
            f.bone(bursts[k]).hide();
        }
        for (int i = 0; i < wisps; i++) {
            if (spots[i] == null) continue;
            int age = t - born(i);
            if (age > SHOW + close + 12) continue;
            int k = i % SHARDS;
            float x = spots[i][0], z = spots[i][1];
            if (!taken[i] && t < burstAt(i)) {
                float bob = 1.0f + 0.25f * sin(t * 0.3 + i);
                Frame.State orb = f.bone(orbs[k]);
                orb.visible = true;
                orb.at(x, bob, z).rotY(t * 0.2).scale(smooth(age / 8f));
                f.prop("wisp" + i, "mob:allay", x, bob + 0.5f, z, t * 0.15f, 0.9f);
                if (t % 3 == 0) f.particle("SMALL_FLAME", x, bob, z, 3, 0.25f);
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(x, z) <= 1.2f && actor.air < 1.3f && age > 2) {
                        taken[i] = true;
                        ColdKit.warm(f, actor, 8);
                        f.sound("entity.allay.ambient_with_item", x, 1, z, 4f, 1.4f);
                        f.particle("HEART", actor.pos.x, 2.3f, actor.pos.z, 8, 0.4f);
                        break;
                    }
                }
            }
            float r = ring(i, t);
            if (r >= 0) {
                Frame.State circle = f.bone(rings[k]);
                circle.visible = true;
                circle.at(x, 0, z).rotY(t * 0.08).scale(Math.max(0.05f, r), 1, Math.max(0.05f, r));
                if (t % 5 == 0) f.sound("block.powder_snow.step", x, 0.5f, z, 2f, 1.6f - r / 10);
            }
            if (age == 0) f.sound("entity.allay.ambient_without_item", x, 1, z, 4f, 1.2f);
            int past = t - burstAt(i);
            if (past >= 0 && past < 10) {
                Frame.State burst = f.bone(bursts[k]);
                burst.visible = true;
                burst.at(x, 0, z).rotY(i).scale(1, past < 5 ? 1 : 1 - smooth((past - 5) / 5f), 1);
                if (past == 0) {
                    shatter(f, x, 1, z);
                    thud(f, x, z);
                    chill(f, 4, x, z, 2.0f * stage.size());
                }
            }
        }
        if (t == 2) f.notice("Grab the wisps if you dare", 0xFFD84A);
        if (t % 6 == 0) frost(f, sin(t * 0.05) * 7, 3.5f, cos(t * 0.05) * 7, 10, 3);
    }
}
