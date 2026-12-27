package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The wind has your coat, and it goes skating. Only whoever is wearing one lives through the killing gale,
 * and every gale tears them off again and flings them across the ice: chase it down before the next.
 */
public class RunawayCoat extends FrostJob {
    private static final int MOST = 4;
    private static final float EDGE = 11;

    private static final class Coat {
        float x, z, vx, vz;
        UUID worn;
        Bone body, tails;
    }

    private int gales, gap, lived;
    private final List<Coat> coats = new ArrayList<>();
    private final List<float[]> drops = new ArrayList<>();
    private Bone shard;

    @Override
    protected void make() {
        gales = Math.round(stage.option("gales"));
        gap = Math.max(90, Math.round(stage.option("gale-gap") / stage.speed()));
        int many = Math.max(1, Math.min(MOST, stage.actors.size()));
        String[] wool = {"brown_wool", "red_wool", "green_wool", "purple_wool"};
        for (int i = 0; i < many; i++) {
            Coat coat = new Coat();
            coat.body = bone();
            box(coat.body, wool[i], 0, 0, 0, 0.85f, 1.0f, 0.4f);
            box(coat.body, wool[i], -0.6f, 0.15f, 0, 0.3f, 0.95f, 0.28f).rotZ(-0.6);
            box(coat.body, wool[i], 0.6f, 0.15f, 0, 0.3f, 0.95f, 0.28f).rotZ(0.6);
            box(coat.body, "white_wool", 0, 0.55f, 0, 0.7f, 0.22f, 0.55f);
            box(coat.body, "white_wool", -0.98f, -0.14f, 0, 0.3f, 0.2f, 0.34f).rotZ(-0.6);
            box(coat.body, "white_wool", 0.98f, -0.14f, 0, 0.3f, 0.2f, 0.34f).rotZ(0.6);
            for (int k = 0; k < 3; k++) box(coat.body, "gold_block", 0, 0.25f - k * 0.3f, 0.22f, 0.11f, 0.11f, 0.06f);
            coat.tails = bone();
            box(coat.tails, wool[i], -0.24f, -0.3f, 0, 0.42f, 0.6f, 0.28f);
            box(coat.tails, wool[i], 0.24f, -0.3f, 0, 0.42f, 0.6f, 0.28f);
            box(coat.tails, "white_wool", 0, -0.63f, 0, 0.98f, 0.14f, 0.34f);
            float a = (float) (stage.random.nextDouble() * Math.PI * 2);
            fling(coat, sin(a) * 6.5f, cos(a) * 6.5f);
            coats.add(coat);
        }
        shard = bone();
        icicle(shard, 0, 2.6f, 0, 2.6f, 0.9f);
    }

    /** Sends a coat off sideways from the middle, so it never skates over whoever stayed put. */
    private void fling(Coat coat, float x, float z) {
        float out = Math.max(0.1f, length(x, z));
        float far = clamp(out, 6, 9);
        coat.x = x / out * far;
        coat.z = z / out * far;
        float side = stage.random.nextBoolean() ? 1 : -1;
        float pace = stage.option("skate");
        coat.vx = -z / out * side * pace;
        coat.vz = x / out * side * pace;
        coat.worn = null;
    }

    @Override
    protected int window() {
        return Math.round(((gales + 1) * gap + 20) * stage.speed());
    }

    @Override
    protected String task() {
        return "Catch your coat before each killing gale";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private int galeAt(int i) {
        return stage.warn() + (i + 1) * gap;
    }

    private int next(int t) {
        for (int i = 0; i < gales + 2; i++) if (t <= galeAt(i)) return i;
        return gales + 1;
    }

    private Coat worn(Actor actor) {
        for (Coat coat : coats) if (actor.id.equals(coat.worn)) return coat;
        return null;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] drop : drops) {
            if (t >= drop[2] && t < drop[2] + 3) zones.add(new Hit.Circle(drop[0], drop[1], 1.3f, 0, 3));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int i = next(t);
        int left = galeAt(i) - t;
        if (t >= stage.warn() && (t - stage.warn()) % 30 == 14 && left > 44) {
            Actor prey = ColdKit.coldest(stage);
            drops.add(new float[]{prey.pos.x, prey.pos.z, t + 32});
            replan();
        }
        for (Coat coat : coats) {
            Actor wearer = null;
            for (Actor actor : stage.actors) if (actor.id.equals(coat.worn)) wearer = actor;
            if (wearer != null) {
                coat.x = wearer.pos.x;
                coat.z = wearer.pos.z;
                continue;
            }
            coat.worn = null;
            coat.x += coat.vx;
            coat.z += coat.vz;
            coat.vx *= 0.975f;
            coat.vz *= 0.975f;
            float out = length(coat.x, coat.z);
            if (out > EDGE) {
                // Off the snow bank and back
                float nx = coat.x / out, nz = coat.z / out;
                float into = coat.vx * nx + coat.vz * nz;
                if (into > 0) {
                    coat.vx -= 2 * into * nx;
                    coat.vz -= 2 * into * nz;
                }
                coat.x = nx * EDGE;
                coat.z = nz * EDGE;
            }
            if (t < stage.warn()) continue;
            for (Actor actor : stage.actors) {
                if (worn(actor) == null && actor.distanceXZ(coat.x, coat.z) <= 1.3f && actor.air < 1.3f) {
                    coat.worn = actor.id;
                    f.sound("item.armor.equip_leather", coat.x, 1, coat.z, 4f, 0.9f);
                    ColdKit.warm(f, actor, 4);
                    break;
                }
            }
        }
        if (t != galeAt(i)) return;
        boolean all = true;
        for (Actor actor : stage.actors) {
            if (worn(actor) != null) continue;
            // With more players than coats, shoulder to shoulder with a wearer counts
            boolean shared = false;
            if (stage.actors.size() > coats.size()) {
                for (Coat coat : coats) shared |= coat.worn != null && actor.distanceXZ(coat.x, coat.z) <= 1.6f;
            }
            if (shared) continue;
            all = false;
            ColdKit.bite(f, actor);
            ColdKit.freeze(f, actor, 10);
        }
        if (all) lived++;
        if (lived < gales) {
            for (Coat coat : coats) fling(coat, coat.x + stage.random.nextFloat() - 0.5f, coat.z + stage.random.nextFloat() - 0.5f);
        }
    }

    @Override
    protected boolean done() {
        return lived >= gales;
    }

    @Override
    protected void pose(int t, Frame f) {
        int i = next(t);
        int left = galeAt(i) - t;
        for (int k = 0; k < coats.size(); k++) {
            Coat coat = coats.get(k);
            boolean worn = coat.worn != null;
            float speed = length(coat.vx, coat.vz);
            if (worn) {
                // On their back, clear of their eyes
                Actor wearer = null;
                for (Actor actor : stage.actors) if (actor.id.equals(coat.worn)) wearer = actor;
                float fx = wearer == null ? 0 : wearer.facing.x, fz = wearer == null ? 1 : wearer.facing.z;
                float face = heading(fx, fz);
                f.bone(coat.body).at(coat.x - fx * 0.55f, 1.0f, coat.z - fz * 0.55f).rotY(face).scale(0.8f);
                f.bone(coat.tails).at(coat.x - fx * 0.55f, 0.65f, coat.z - fz * 0.55f).rotY(face).scale(0.8f);
            } else {
                float spin = heading(coat.vx, coat.vz) + sin(t * 0.4 + k) * 0.6f * Math.min(1, speed * 4);
                float lift = 0.9f + Math.abs(sin(t * 0.3 + k)) * Math.min(1, speed * 4);
                f.bone(coat.body).at(coat.x, lift, coat.z).rotY(spin).rotZ(sin(t * 0.5 + k) * speed * 2);
                f.bone(coat.tails).at(coat.x, lift - 0.45f, coat.z).rotY(spin).rotX(0.3 + sin(t * 0.8 + k) * 0.5);
                if (t % 4 == 0 && !succeeded()) f.particle("END_ROD", coat.x, lift + 0.9f, coat.z, 2, 0.2f);
                if (speed > 0.1f && t % 3 == 0) frost(f, coat.x, 0.2f, coat.z, 4, 0.3f);
            }
        }
        if (!succeeded()) {
            if (left >= 0 && left < 40) {
                if (left % 10 == 0) f.sound("block.note_block.bass", 0, 2, 0, 4f, 0.6f + (40 - left) / 60f);
                float d = 14 * left / 40f - 2;
                for (int k = -5; k <= 5; k++) {
                    f.particle("CLOUD", d, 1, k * 2.3f, 3, 0.6f);
                    frost(f, d, 2, k * 2.3f, 4, 0.8f);
                }
            }
            if (left == 40) f.notice("Gale coming!", 0x9FE8FF);
            if (left == 0) {
                f.sound("entity.breeze.wind_burst", 0, 2, 0, 5f, 0.4f);
                for (int k = 0; k < 20; k++) {
                    float[] at = around(k, 20, 4 + (k % 3) * 3, k);
                    frost(f, at[0], 1, at[1], 16, 1.6f);
                }
            }
        }
        float[] drop = drops.isEmpty() ? null : drops.getLast();
        int fall = drop == null ? 99 : (int) drop[2] - t;
        if (drop == null || fall < -5 || succeeded()) f.bone(shard).hide();
        else {
            float u = clamp01(fall / 32f);
            f.bone(shard).at(drop[0], 9 * u * u, drop[1]);
            if (fall == 0) shatter(f, drop[0], 0.4f, drop[1]);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        if (worn(me) != null) return Coach.NONE;
        Coat best = null;
        int mine = ColdKit.index(stage, me);
        if (mine < coats.size() && coats.get(mine).worn == null) best = coats.get(mine);
        for (Coat coat : coats) {
            if (best != null) break;
            if (coat.worn == null) best = coat;
        }
        if (best == null) best = coats.get(mine % coats.size());
        return Coach.run(best.x + best.vx * 6, best.z + best.vz * 6, "Catch your coat");
    }
}
