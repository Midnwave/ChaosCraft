package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Lockjaw, a strongbox that walks. It snaps at what stands before it, comes on in three bounds, spits the
 * gaol's money round you and lashes a tongue of chain out and along the floor. Its trick: it has spat its
 * five keys out and they skitter round the yard. Run them all down while it pounces after you, and it
 * is locked shut and helpless. Times match the cc_lockjaw model.
 */
public class Lockjaw extends Fiend {
    private static final float STRIDE = 3.2f, AIR = 0.4f, SIXTH = 1.0472f;

    private final Bone[] keys = new Bone[5], coins = new Bone[7];
    private final float[] angle = new float[5], far = new float[5];
    private final boolean[] taken = new boolean[5];
    private final List<float[]> pounces = new ArrayList<>();
    private int count, chasing = -1;

    @Override
    public String model() {
        return "cc_lockjaw";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("chomp", 1.2f, 2.6f), new Move("hop", 1.3f, 3.6f), new Move("coins", 1.4f, 3.4f),
                new Move("tongue", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 17;
    }

    @Override
    protected String task() {
        return "It spat its keys out. Run down all five!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < keys.length; i++) {
            Bone key = keys[i] = bone();
            key.add(Part.box("gold_block", 0, 0, -0.1f, 0.14f, 0.14f, 0.8f).ghost());
            key.add(Part.box("gold_block", 0, 0, 0.55f, 0.6f, 0.14f, 0.14f).ghost());
            key.add(Part.box("gold_block", 0, 0, 0.25f, 0.6f, 0.14f, 0.14f).ghost());
            key.add(Part.box("gold_block", -0.23f, 0, 0.4f, 0.14f, 0.14f, 0.3f).ghost());
            key.add(Part.box("gold_block", 0.23f, 0, 0.4f, 0.14f, 0.14f, 0.3f).ghost());
            key.add(Part.box("gold_block", 0.18f, 0, -0.4f, 0.26f, 0.14f, 0.12f).ghost());
            key.add(Part.box("gold_block", 0.18f, 0, -0.18f, 0.26f, 0.14f, 0.12f).ghost());
        }
        for (int i = 0; i < coins.length; i++) {
            coins[i] = bone();
            coins[i].add(Part.box("gold_block", 0, 0, 0, 0.9f, 0.18f, 0.9f).ghost());
            coins[i].add(Part.box("raw_gold_block", 0, 0, 0, 0.6f, 0.26f, 0.6f).ghost());
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "chomp" -> beside(3.5f);
            case "tongue" -> beside(5);
            case "job" -> beside(7);
            default -> beside(6);
        };
    }

    // ---- the moves ----

    private static Vector3f bound(Act act, int k) {
        return ahead(act.origin, act.yaw, Math.min(STRIDE * k, reach(act.origin, act.yaw, YARD - 1.5f)));
    }

    /** Where the seven sacks of coin come down; the last one is the middle. */
    private static Vector3f drop(Act act, int i) {
        return i == 6 ? new Vector3f(act.aim) : ahead(act.aim, act.yaw + i * SIXTH, 2.4f);
    }

    private static float sweep(Act act, float u) {
        return act.yaw - 1.2f + 4 * (u - 2.0f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "chomp" -> {
                if (moment(act, t, 0.5f)) f.sound("block.chest.open", pos.x, 1, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.2f)) {
                    f.sound("block.chest.close", pos.x, 1, pos.z, 4f, 0.5f);
                    f.sound("entity.evoker_fangs.attack", pos.x, 1, pos.z, 4f, 0.7f);
                    for (float a = -0.8f; a <= 0.81f; a += 0.4f) {
                        Vector3f at = ahead(act.origin, act.yaw + a, 3.4f);
                        f.particle("CRIT", at.x, 0.9f, at.z, 8, 0.4f);
                    }
                }
            }
            case "hop" -> {
                int k = Math.max(1, Math.min(3, (int) Math.floor((u - (1.3f - AIR)) / 0.6f) + 1));
                float land = 1.3f + 0.6f * (k - 1);
                float s = clamp01((u - (land - AIR)) / AIR);
                Vector3f from = bound(act, k - 1), to = bound(act, k);
                pos.set(from).lerp(to, s);
                height = 2.2f * sin(3.14159f * s);
                for (float at : new float[]{1.3f, 1.9f, 2.5f}) {
                    if (moment(act, t, at - AIR)) f.sound("block.wooden_door.open", pos.x, 1, pos.z, 4f, 0.5f);
                    if (!moment(act, t, at)) continue;
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 3f, 0.7f);
                    f.sound("block.chest.close", pos.x, 0, pos.z, 4f, 0.6f);
                    burst(f, "LARGE_SMOKE", pos.x, pos.z, 1.8f, 18);
                }
            }
            case "coins" -> {
                if (moment(act, t, 0.3f)) f.sound("block.chain.place", pos.x, 1, pos.z, 4f, 0.7f);
                for (float at : new float[]{0.75f, 1.95f}) {
                    if (moment(act, t, at)) f.sound("entity.llama.spit", pos.x, 2, pos.z, 4f, 0.5f);
                }
                for (float at : new float[]{1.4f, 2.6f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.amethyst_block.break", act.aim.x, 0, act.aim.z, 4f, 0.6f);
                    f.sound("entity.experience_orb.pickup", act.aim.x, 0, act.aim.z, 3f, 0.5f);
                    for (int i = at < 2 ? 0 : 6; i < (at < 2 ? 6 : 7); i++) {
                        Vector3f v = drop(act, i);
                        f.particle("WAX_ON", v.x, 0.5f, v.z, 14, 0.8f);
                    }
                }
            }
            case "tongue" -> {
                if (moment(act, t, 0.5f)) f.sound("block.chain.step", pos.x, 1, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.2f)) f.sound("entity.frog.tongue", pos.x, 1, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.45f)) f.notice("The tongue drags the floor next: jump it!", 0xFFA030);
                if (u >= 2.0f && u < 2.6f && t % 2 == 0) {
                    Vector3f tip = ahead(act.origin, sweep(act, u), 6);
                    f.particle("CRIT", tip.x, 0.3f, tip.z, 6, 0.3f);
                    f.sound("block.chain.hit", tip.x, 0.3f, tip.z, 2f, 1.3f);
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "chomp" -> {
                if (u >= 1.2f && u < 1.4f) hits.add(wedge(act.origin, act.yaw, 0.9f, 0, 5, 0, 2.4f));
            }
            case "hop" -> {
                for (int k = 1; k <= 3; k++) {
                    float land = 1.3f + 0.6f * (k - 1);
                    Vector3f at = bound(act, k);
                    if (u >= land && u < land + 0.2f) hits.add(spotHit(at.x, at.z, 2.2f));
                }
                float r = 2.2f + (u - 2.5f) * 8;
                Vector3f last = bound(act, 3);
                if (u >= 2.5f && r <= 11) hits.add(ripple(last.x, last.z, r));
            }
            case "coins" -> {
                for (int i = 0; i < 7; i++) {
                    float land = i == 6 ? 2.6f : 1.4f;
                    Vector3f at = drop(act, i);
                    if (u >= land && u < land + 0.2f) hits.add(spotHit(at.x, at.z, i == 6 ? 2 : 1.3f));
                }
            }
            case "tongue" -> {
                if (u >= 1.2f && u < 1.4f) hits.add(lane(act.origin, act.yaw, 0.8f, 6.6f, 1.3f));
                if (u >= 2.0f && u < 2.6f) {
                    float a = wrap(sweep(act, u));
                    hits.add(new Hit.Sector(act.origin.x, act.origin.z, 1.5f, 6.5f, a - 0.12f, a + 0.12f, 0, 0.55f));
                }
            }
            case "job" -> {
                for (float[] p : pounces) {
                    if (t >= p[0] && t < p[0] + 4) hits.add(spotHit(p[3], p[4], 1.9f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected Coach dodge(Act act, int t, Actor me) {
        if (act.kind.equals("coins") && act.set) {
            float u = seconds(act, t);
            // Sit tight in the middle of the first fall, then walk out before the middle one
            if (u >= 0 && u < 1.6f && me.distanceXZ(act.aim.x, act.aim.z) < 1.6f) {
                return Coach.run(act.aim.x, act.aim.z, "Stay in the middle, then get out");
            }
        }
        return super.dodge(act, t, me);
    }

    // ---- the job: the five keys ----

    private Vector3f key(Act act, int i, int t) {
        float a = angle[i] + (i % 2 == 0 ? 1 : -1) * 0.014f * speed * Math.max(0, t - act.go);
        return new Vector3f(sin(a) * far[i], 0, cos(a) * far[i]);
    }

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f target = stage.target.pos;
        float base = (float) Math.atan2(target.x, target.z) + 0.63f;
        for (int i = 0; i < keys.length; i++) {
            taken[i] = false;
            far[i] = i % 2 == 0 ? 5.5f : 7.8f;
            angle[i] = base + i * 1.2566f;
            for (int tries = 0; tries < 20 && away(key(act, i, act.go), target) < 4.5f; tries++) angle[i] += 0.3f;
        }
        pounces.clear();
        count = 0;
        chasing = -1;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        for (int i = 0; i < keys.length; i++) {
            if (taken[i] || t < act.go) continue;
            Vector3f at = key(act, i, t);
            for (Actor actor : stage.actors) {
                if (actor.air >= 1.3f || actor.distanceXZ(at.x, at.z) > 1.3f) continue;
                taken[i] = true;
                count++;
                f.sound("entity.experience_orb.pickup", at.x, 1, at.z, 3f, 0.6f + count * 0.2f);
                f.particle("WAX_ON", at.x, 1, at.z, 20, 0.6f);
                if (count < keys.length) f.notice((keys.length - count) + " keys left", 0xFFD040);
                break;
            }
        }
        // It comes pouncing after whoever has the keys, marking where it will land
        float[] last = pounces.isEmpty() ? null : pounces.getLast();
        if (t >= act.go + stage.warn() - ticks(1.4f) && (last == null || t >= last[0] + ticks(0.8f))) {
            Vector3f to = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
            if (to.length() > ROAM) to.normalize().mul(ROAM);
            last = new float[]{t + ticks(1.7f), pos.x, pos.z, to.x, to.z, t + ticks(1.0f)};
            pounces.add(last);
            replan();
        }
        if (last == null) return;
        if (t == (int) last[5]) f.sound("block.wooden_door.open", pos.x, 1, pos.z, 4f, 0.5f);
        if (t >= last[5] && t <= last[0]) {
            float s = clamp01((t - last[5]) / Math.max(1, last[0] - last[5]));
            pos.set(last[1] + (last[3] - last[1]) * s, 0, last[2] + (last[4] - last[2]) * s);
            height = 3 * sin(3.14159f * s);
        }
        if (t == (int) last[0]) {
            f.sound("block.anvil.land", pos.x, 0, pos.z, 3f, 0.7f);
            burst(f, "LARGE_SMOKE", pos.x, pos.z, 1.6f, 16);
        }
    }

    @Override
    protected boolean done() {
        return count >= keys.length;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        int[] when = new int[keys.length];
        for (int i = 0; i < keys.length; i++) {
            when[i] = 1000;
            if (taken[i]) continue;
            for (int k = 0; k <= 100 && when[i] == 1000; k += 2) {
                Vector3f at = key(act, i, t + k);
                if (me.distanceXZ(at.x, at.z) <= 0.19f * k + 0.9f) when[i] = k;
            }
            if (best < 0 || when[i] < when[best]) best = i;
        }
        if (best < 0) return Coach.NONE;
        // Stay after one key until it is caught, unless another has become much quicker
        if (chasing < 0 || taken[chasing] || when[chasing] > when[best] + 24) chasing = best;
        Vector3f go = key(act, chasing, t + Math.min(100, when[chasing]));
        return Coach.run(go.x, go.z, "Run down the keys");
    }
    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 6 == 0) f.sound("block.wood.step", pos.x, 0, pos.z, 4f, 0.5f);
    }

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (moment(act, t, 0.7f)) f.sound("block.chest.open", pos.x, 1, pos.z, 3f, 0.5f);
        if (moment(act, t, 1.5f)) {
            f.sound("entity.ravager.roar", pos.x, 1, pos.z, 2f, 1.4f);
            f.particle("WAX_ON", pos.x, 2, pos.z, 40, 1.4f);
        }
    }

    @Override
    protected int[] stripCount() {
        return new int[]{8, 2, 0, 0};
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        boolean asking = act.kind.equals("job") && working(act, t);
        for (int i = 0; i < keys.length; i++) {
            Frame.State key = f.bone(keys[i]);
            if (!asking || taken[i]) {
                key.hide();
                continue;
            }
            Vector3f at = key(act, i, t);
            key.at(at.x, 0.9f + 0.2f * sin(t * 0.3f + i), at.z).rotY(t * 0.15f + i);
        }
        boolean spitting = act.kind.equals("coins") && act.set;
        for (int i = 0; i < coins.length; i++) {
            Frame.State coin = f.bone(coins[i]);
            float land = i == 6 ? 2.6f : 1.4f, from = i == 6 ? 1.95f : 0.75f;
            if (!spitting || u < from || u >= land + 0.3f) {
                coin.hide();
                continue;
            }
            Vector3f to = drop(act, i);
            float s = clamp01((u - from) / (land - from));
            coin.at(pos.x + (to.x - pos.x) * s, 1.8f * (1 - s) + 0.2f + 3.4f * s * (1 - s), pos.z + (to.z - pos.z) * s)
                    .rotY(i).rotX(s < 1 ? t * 0.5f : 0);
        }
        if (act.kind.equals("tongue") && act.set && u >= 1.4f && u < 2.0f) {
            float a = sweep(act, 2.0f);
            strip(f, HOP, act.origin.x + sin(a) * 1.5f, act.origin.z + cos(a) * 1.5f, act.origin.x + sin(a) * 6.5f,
                    act.origin.z + cos(a) * 6.5f, 0.8f);
        }
        if (asking && !pounces.isEmpty()) {
            float[] p = pounces.getLast();
            if (t <= p[0]) loop(f, RED, p[3], p[4], 1.9f);
        }
    }
}
