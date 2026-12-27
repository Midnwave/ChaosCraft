package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The Breaking Wheel, loose in the yard. It rolls at you and back, falls flat and bounces, drives spikes
 * up in spokes and spins with its hooked chains flung out. Its trick: it gives chase. Put one of the two
 * iron posts between you and it, twice, and it jams itself fast. Times match the cc_breaking_wheel model.
 */
public class BreakingWheel extends Fiend {
    private static final float WHEEL = 1.6f, REACH = 8.5f, EIGHTH = 0.7854f;

    private final Bone[] posts = new Bone[2], spikes = new Bone[8], chains = new Bone[4];
    private final float[][] post = new float[2][2];
    private final boolean[] stood = new boolean[2];
    private int jams, stuck;

    @Override
    public String model() {
        return "cc_breaking_wheel";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("roll", 1.2f, 3.4f), new Move("topple", 1.4f, 4.4f), new Move("spokes", 1.2f, 3.2f),
                new Move("flail", 1.3f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "It's after you! Lead it into both posts.";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < posts.length; i++) {
            posts[i] = bone();
            posts[i].add(Part.box("iron_block", 0, 1.3f, 0, 0.62f, 2.6f, 0.62f).ghost());
            posts[i].add(Part.box("polished_blackstone", 0, 0.2f, 0, 1.0f, 0.4f, 1.0f).ghost());
            posts[i].add(Part.box("polished_blackstone", 0, 1.8f, 0, 0.82f, 0.22f, 0.82f).ghost());
            posts[i].add(Part.box("shroomlight", 0, 2.75f, 0, 0.4f, 0.34f, 0.4f).ghost());
        }
        for (int i = 0; i < spikes.length; i++) {
            spikes[i] = bone();
            for (int k = 0; k < 6; k++) {
                float at = 1.9f + k * 1.2f;
                spikes[i].add(Part.box("iron_block", 0, 0.35f, at, 0.3f, 0.7f, 0.3f).ghost());
                spikes[i].add(Part.box("polished_blackstone", 0, 0.9f, at, 0.14f, 0.5f, 0.14f).ghost());
            }
        }
        for (int i = 0; i < chains.length; i++) {
            chains[i] = bone();
            for (int k = 0; k < 9; k++) {
                float at = 1.8f + k * 0.58f;
                chains[i].add(Part.box(k % 2 == 0 ? "iron_block" : "polished_blackstone", 0, 0, at,
                        k % 2 == 0 ? 0.3f : 0.12f, k % 2 == 0 ? 0.12f : 0.3f, 0.62f).ghost());
            }
            chains[i].add(Part.box("netherite_block", 0, -0.1f, 7, 0.5f, 0.5f, 0.3f).ghost());
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "roll", "job" -> beside(7);
            case "flail" -> beside(5);
            default -> beside(4.5f);
        };
    }

    // ---- the moves ----

    private float run(Act act) {
        return Math.min(reach(act.origin, act.yaw, YARD - 2), away(act.origin, act.aim) + 3);
    }

    private float rolled(float u) {
        if (u < 2.15f) return clamp01((u - 1.2f) / 0.8f);
        return 1 - clamp01((u - 2.3f) / 0.8f);
    }

    private static Vector3f fallen(Act act) {
        return ahead(act.origin, act.yaw, 2.4f);
    }

    private static float ray(Act act, int i, boolean second) {
        return act.yaw + i * EIGHTH + (second ? EIGHTH / 2 : 0);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "roll" -> {
                pos.set(ahead(act.origin, act.yaw, run(act) * rolled(u)));
                if (moment(act, t, 0.6f)) f.sound("block.grindstone.use", pos.x, 1, pos.z, 4f, 0.5f);
                for (float at : new float[]{1.2f, 2.3f}) {
                    if (moment(act, t, at)) f.sound("entity.ravager.roar", pos.x, 2, pos.z, 2f, 1.3f);
                }
                if (u >= 1.2f && u < 3.1f) {
                    if (t % 3 == 0) f.sound("block.grindstone.use", pos.x, 0, pos.z, 4f, 0.7f);
                    f.particle("LAVA", pos.x, 0.2f, pos.z, 2, 0.6f);
                    f.particle("LARGE_SMOKE", pos.x, 0.2f, pos.z, 3, 0.8f);
                }
            }
            case "topple" -> {
                Vector3f at = fallen(act);
                if (moment(act, t, 0.6f)) f.sound("block.wooden_door.open", pos.x, 3, pos.z, 4f, 0.5f);
                for (float hit : new float[]{1.4f, 1.6f, 2.6f, 3.6f}) {
                    if (!moment(act, t, hit)) continue;
                    f.sound("block.anvil.land", at.x, 0, at.z, 4f, hit == 1.4f ? 0.5f : 0.8f);
                    burst(f, "LARGE_SMOKE", at.x, at.z, 2.6f, 20);
                }
                if (moment(act, t, 1.45f)) f.notice("It's bouncing: jump the rings!", 0xFFA030);
            }
            case "spokes" -> {
                if (moment(act, t, 0.5f)) f.sound("block.anvil.place", pos.x, 2, pos.z, 4f, 0.5f);
                for (float at : new float[]{1.2f, 2.2f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.6f);
                    f.sound("block.pointed_dripstone.land", pos.x, 0, pos.z, 4f, 0.5f);
                }
            }
            case "flail" -> {
                if (moment(act, t, 0.4f)) f.notice("The chains are coming round: duck!", 0xC080FF);
                if (moment(act, t, 0.7f)) f.sound("block.chain.place", pos.x, 2, pos.z, 4f, 0.5f);
                if (u >= 1.3f && u < 2.5f && t % 4 == 0) f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 4f, 0.6f);
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "roll" -> {
                if (u < 1.2f || u >= 3.1f) return;
                Vector3f at = ahead(act.origin, act.yaw, run(act) * rolled(u));
                hits.add(spotHit(at.x, at.z, WHEEL));
            }
            case "topple" -> {
                Vector3f at = fallen(act);
                if (u >= 1.4f && u < 1.6f) hits.add(spotHit(at.x, at.z, 3));
                for (float from : new float[]{1.6f, 2.6f, 3.6f}) {
                    float r = 3 + (u - from) * 9;
                    if (u >= from && r <= 11.5f) hits.add(ripple(at.x, at.z, r));
                }
            }
            case "spokes" -> {
                boolean first = u >= 1.2f && u < 1.4f, second = u >= 2.2f && u < 2.4f;
                if (!first && !second) return;
                for (int i = 0; i < 8; i++) hits.add(lane(act.origin, ray(act, i, second), 1.5f, REACH, 0.8f));
            }
            case "flail" -> {
                if (u >= 1.3f && u < 2.5f) hits.add(new Hit.Circle(act.origin.x, act.origin.z, 7, 1.55f, 3));
            }
            case "job" -> {
                if (t >= stuck && !finished(act)) hits.add(spotHit(pos.x, pos.z, WHEEL));
            }
            default -> {
            }
        }
    }

    @Override
    protected boolean unmarked(Hit hit) {
        return hit instanceof Hit.Lane;
    }

    @Override
    protected Coach dodge(Act act, int t, Actor me) {
        if (act.kind.equals("spokes") && act.set) {
            float u = seconds(act, t);
            if (u >= 0 && u < 2.4f && me.distanceXZ(act.origin.x, act.origin.z) < REACH + 1.5f) {
                // Stand between two spokes; then between the two of the next lot
                float turn = u < 1.4f ? EIGHTH / 2 : 0;
                float mine = (float) Math.atan2(me.pos.x - act.origin.x, me.pos.z - act.origin.z);
                float gap = act.yaw + turn + Math.round((mine - act.yaw - turn) / EIGHTH) * EIGHTH;
                float range = Math.max(3.5f, Math.min(6, me.distanceXZ(act.origin.x, act.origin.z)));
                return Coach.run(act.origin.x + sin(gap) * range, act.origin.z + cos(gap) * range,
                        "Stand between the spokes");
            }
        }
        return super.dodge(act, t, me);
    }

    // ---- the job: the two posts ----

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f target = stage.target.pos;
        float base = (float) Math.atan2(target.x, target.z) + 1.5708f;
        for (int i = 0; i < 2; i++) {
            float a = base + i * 3.14159f;
            for (int tries = 0; tries < 20; tries++) {
                post[i][0] = sin(a) * 5.5f;
                post[i][1] = cos(a) * 5.5f;
                if (Math.hypot(post[i][0] - target.x, post[i][1] - target.z) >= 4
                        && Math.hypot(post[i][0] - pos.x, post[i][1] - pos.z) >= 3.5) break;
                a += 0.35f;
            }
            stood[i] = true;
        }
        jams = 0;
        stuck = act.go + stage.warn();
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        // Where it is changes what is dangerous, every tick
        replan();
        if (t < stuck) return;
        if (t == stuck) animate("walk", t);
        Vector3f on = stage.target.pos;
        float dx = on.x - pos.x, dz = on.z - pos.z, gap = (float) Math.hypot(dx, dz);
        // It takes a moment to get going again, so nobody walking past it is run over
        float step = Math.min(gap, Math.min(0.17f, 0.12f * speed) * clamp01((t - stuck) / (float) ticks(1.0f)));
        if (gap > 0.05f) {
            pos.x += dx / gap * step;
            pos.z += dz / gap * step;
        }
        float out = (float) Math.hypot(pos.x, pos.z);
        if (out > YARD - 1.7f) pos.mul((YARD - 1.7f) / out);
        for (int i = 0; i < 2; i++) {
            if (!stood[i] || Math.hypot(pos.x - post[i][0], pos.z - post[i][1]) > 1.6) continue;
            stood[i] = false;
            jams++;
            stuck = t + ticks(2.0f);
            animate("jam", t);
            f.sound("block.anvil.land", pos.x, 1, pos.z, 4f, 0.5f);
            f.sound("block.anvil.destroy", pos.x, 1, pos.z, 4f, 0.7f);
            f.particle("EXPLOSION", post[i][0], 1.4f, post[i][1], 6, 0.8f);
            if (jams < 2) f.notice("One more post!", 0xFFB030);
            break;
        }
    }

    @Override
    protected void jobFacing(Act act, int t) {
        if (t >= stuck) face(stage.target.pos, 14);
    }

    @Override
    protected boolean done() {
        return jams >= 2;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        for (int i = 0; i < 2; i++) {
            if (stood[i] && (best < 0 || Math.hypot(pos.x - post[i][0], pos.z - post[i][1])
                    < Math.hypot(pos.x - post[best][0], pos.z - post[best][1]))) best = i;
        }
        if (best < 0) return Coach.NONE;
        float dx = post[best][0] - pos.x, dz = post[best][1] - pos.z, gap = Math.max(0.1f, (float) Math.hypot(dx, dz));
        return Coach.run(post[best][0] + dx / gap * 2.8f, post[best][1] + dz / gap * 2.8f,
                "Get the post between you and it");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 6 == 0) f.sound("block.grindstone.use", pos.x, 0, pos.z, 2f, 0.6f);
    }

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (moment(act, t, 0.5f)) f.sound("block.wooden_door.open", pos.x, 1, pos.z, 4f, 0.5f);
        if (moment(act, t, 1.6f)) {
            f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.5f);
            f.sound("entity.ravager.roar", pos.x, 3, pos.z, 2f, 0.8f);
            burst(f, "LARGE_SMOKE", pos.x, pos.z, 2, 22);
        }
    }

    @Override
    protected int[] stripCount() {
        return new int[]{16, 0, 0, 0};
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        if (act.kind.equals("roll") && act.set && u < 1.2f) {
            Vector3f end = ahead(act.origin, act.yaw, run(act) + 1);
            strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, WHEEL * 2);
        }
        boolean driving = act.kind.equals("spokes") && act.set && u >= 0 && u < 2.45f;
        boolean second = u >= 1.45f;
        for (int i = 0; i < spikes.length; i++) {
            Frame.State row = f.bone(spikes[i]);
            boolean up = driving && (u >= 1.2f && u < 1.45f || u >= 2.2f);
            if (!up) row.hide();
            else row.at(act.origin.x, 0, act.origin.z).rotY(ray(act, i, second));
            if (driving && !up) {
                Vector3f a = ahead(act.origin, ray(act, i, second), 1.5f), b = ahead(act.origin, ray(act, i, second), REACH);
                strip(f, RED, a.x, a.z, b.x, b.z, 0.8f);
            }
        }
        boolean whirling = act.kind.equals("flail") && act.set && u >= 0.8f && u < 2.7f;
        for (int i = 0; i < chains.length; i++) {
            Frame.State chain = f.bone(chains[i]);
            if (!whirling) {
                chain.hide();
                continue;
            }
            float out = u < 1.3f ? 0.3f + 0.7f * clamp01((u - 0.8f) / 0.5f) : 1;
            chain.at(act.origin.x, 2.0f, act.origin.z).rotY(act.yaw + i * 1.5708f + u * 7).scale(1, 1, out);
        }
        if (act.kind.equals("flail") && act.set && u >= 0 && u < 1.3f) loop(f, DUCK, act.origin.x, act.origin.z, 7);
        boolean asking = act.kind.equals("job") && working(act, t);
        for (int i = 0; i < posts.length; i++) {
            Frame.State state = f.bone(posts[i]);
            if (!act.kind.equals("job") || !act.set || t < act.go || t >= failAt(act) + 10) {
                state.hide();
                continue;
            }
            state.at(post[i][0], 0, post[i][1]);
            if (!stood[i]) state.rotX(1.45f);
            else if (asking) loop(f, SAFE, post[i][0], post[i][1], 1);
        }
    }

    @Override
    protected int[] loopCount() {
        return new int[]{7, 2, 1, 2};
    }
}
