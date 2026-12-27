package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Censer Penitent. It floats. It throws its censer out on the long chain, low one way and high the
 * other, fills the yard with a smoke that takes anyone who stands about in it, and brings the censer down
 * so the floor cracks in a cross and then in a saltire. Its trick: it lights three braziers. Stand over each
 * one until it is snuffed, and it has nothing left to breathe. Times match the cc_censer_penitent model.
 */
public class CenserPenitent extends Fiend {
    private static final float SWEPT = 1.8f, EIGHTH = 0.7854f, AT = 5.8f;

    private final Bone[] braziers = new Bone[3], flames = new Bone[3], puffs = new Bone[8];
    private Bone chain, censer;
    private final Tasks.Charge[] charges = new Tasks.Charge[3];
    private final List<float[]> drops = new ArrayList<>();

    @Override
    public String model() {
        return "cc_censer_penitent";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("swing", 1.2f, 3.4f), new Move("smoke", 1.4f, 3.6f), new Move("toll", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 18;
    }

    @Override
    protected String task() {
        return "Stand over each brazier until it goes out!";
    }

    @Override
    protected float hover(int t) {
        return 0.45f + 0.15f * sin(t * 0.09f);
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < 3; i++) {
            braziers[i] = bone();
            braziers[i].add(Part.box("polished_blackstone", 0, 0.14f, 0, 0.3f, 0.28f, 0.3f).ghost());
            braziers[i].add(Part.box("cauldron", 0, 0.55f, 0, 0.8f, 0.6f, 0.8f).ghost());
            braziers[i].add(Part.box("magma_block", 0, 0.86f, 0, 0.56f, 0.1f, 0.56f).ghost());
            flames[i] = bone();
            flames[i].add(Part.box("shroomlight", 0, 0.34f, 0, 0.34f, 0.66f, 0.34f).ghost());
            flames[i].add(Part.box("orange_stained_glass", 0, 0.4f, 0, 0.56f, 0.84f, 0.56f).ghost());
        }
        for (int i = 0; i < puffs.length; i++) {
            puffs[i] = bone();
            for (Part part : Shapes.orb("light_gray_stained_glass", 0.7f)) puffs[i].add(part.ghost());
        }
        chain = bone();
        for (int k = 0; k < 8; k++) {
            float at = 0.9f + k * 0.6f;
            chain.add(Part.box(k % 2 == 0 ? "gold_block" : "polished_blackstone", 0, 0, at,
                    k % 2 == 0 ? 0.26f : 0.1f, k % 2 == 0 ? 0.1f : 0.26f, 0.66f).ghost());
        }
        censer = bone();
        for (Part part : Shapes.orb("waxed_copper_block", 0.75f)) censer.add(part.ghost());
        censer.add(Part.box("polished_blackstone", 0, 0, 0, 1.66f, 0.18f, 1.66f).ghost());
        censer.add(Part.box("shroomlight", 0, 0, 0, 1.56f, 0.5f, 0.7f).ghost());
        censer.add(Part.box("shroomlight", 0, 0, 0, 0.7f, 0.5f, 1.56f).ghost());
        censer.add(Part.box("gold_block", 0, 0.82f, 0, 0.3f, 0.34f, 0.3f).ghost());
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "swing" -> beside(4.5f);
            case "job" -> beside(7);
            default -> beside(5);
        };
    }

    // ---- the moves ----

    /** Which way the censer is out: low from one side to the other, then high back again. */
    private float out(Act act, float u) {
        if (u < 2.15f) return act.yaw - SWEPT + 2 * SWEPT * clamp01((u - 1.2f) / 0.8f);
        return act.yaw + SWEPT - 2 * SWEPT * clamp01((u - 2.3f) / 0.7f);
    }

    private static Hit.Lane crack(Act act, int i, boolean second) {
        float a = act.yaw + (second ? 0 : EIGHTH) + i * 2 * EIGHTH;
        return new Hit.Lane(act.aim.x - sin(a) * 7, act.aim.z - cos(a) * 7, act.aim.x + sin(a) * 7,
                act.aim.z + cos(a) * 7, 1.4f, 0, 2.4f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "swing" -> {
                if (moment(act, t, 0.5f)) f.sound("block.chain.place", pos.x, 2, pos.z, 4f, 0.5f);
                if (moment(act, t, 0.5f)) f.notice("Low one way, high back: jump, then duck!", 0xFFA030);
                for (float at : new float[]{1.2f, 2.3f}) {
                    if (moment(act, t, at)) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 4f, 0.5f);
                }
                if ((u >= 1.2f && u < 2.0f) || (u >= 2.3f && u < 3.0f)) {
                    Vector3f tip = ahead(act.origin, out(act, u), AT);
                    f.particle("FLAME", tip.x, u < 2.15f ? 0.6f : 2.1f, tip.z, 8, 0.4f);
                    f.particle("LARGE_SMOKE", tip.x, u < 2.15f ? 0.6f : 2.1f, tip.z, 5, 0.5f);
                }
            }
            case "smoke" -> {
                if (moment(act, t, 0.5f)) f.notice("The smoke takes whoever stands still: keep moving!", 0xC0C0C0);
                if (moment(act, t, 1.4f)) f.sound("block.fire.extinguish", pos.x, 2, pos.z, 4f, 0.5f);
                if (u >= 1.0f && u < 3.0f && t % 2 == 0) {
                    for (int i = 0; i < 5; i++) {
                        float a = stage.random.nextFloat() * 6.283f, r = stage.random.nextFloat() * 9;
                        f.particle("LARGE_SMOKE", sin(a) * r, 0.5f + stage.random.nextFloat(), cos(a) * r, 4, 0.7f);
                    }
                }
            }
            case "toll" -> {
                for (float at : new float[]{1.2f, 2.2f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.bell.use", act.aim.x, 1, act.aim.z, 4f, 0.5f);
                    f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 3f, 0.6f);
                    for (int i = 0; i < 2; i++) {
                        Hit.Lane line = crack(act, i, at > 2);
                        for (float s = 0; s <= 1; s += 0.08f) {
                            f.particle("LARGE_SMOKE", line.x1() + (line.x2() - line.x1()) * s, 0.3f,
                                    line.z1() + (line.z2() - line.z1()) * s, 2, 0.2f);
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "swing" -> {
                boolean low = u >= 1.2f && u < 2.0f, high = u >= 2.3f && u < 3.0f;
                if (!low && !high) return;
                float a = wrap(out(act, u));
                hits.add(new Hit.Sector(act.origin.x, act.origin.z, 2, 7, a - 0.16f, a + 0.16f,
                        low ? 0 : 1.55f, low ? 0.55f : 3));
            }
            case "smoke" -> {
                if (u >= 1.4f && u < 2.6f) hits.add(new Hit.Idle(act.origin.x, act.origin.z, 14));
            }
            case "toll" -> {
                boolean first = u >= 1.2f && u < 1.4f, second = u >= 2.2f && u < 2.4f;
                if (!first && !second) return;
                for (int i = 0; i < 2; i++) hits.add(crack(act, i, second));
            }
            case "job" -> {
                for (float[] drop : drops) {
                    if (t >= drop[0] && t < drop[0] + 4) hits.add(spotHit(drop[1], drop[2], 1.7f));
                }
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
        if (act.kind.equals("toll") && act.set) {
            float u = seconds(act, t);
            if (u >= 0 && u < 2.4f && me.distanceXZ(act.aim.x, act.aim.z) < 5) {
                // Between the arms of the first crack, then between the arms of the second
                float a = act.yaw + (u < 1.4f ? 0 : EIGHTH);
                float mine = (float) Math.atan2(me.pos.x - act.aim.x, me.pos.z - act.aim.z);
                if (me.distanceXZ(act.aim.x, act.aim.z) > 0.5f) a += Math.round((mine - a) / (2 * EIGHTH)) * 2 * EIGHTH;
                return Coach.run(act.aim.x + sin(a) * 2.5f, act.aim.z + cos(a) * 2.5f, "Stand between the cracks");
            }
        }
        return super.dodge(act, t, me);
    }

    // ---- the job: three braziers ----

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f target = stage.target.pos;
        float base = (float) Math.atan2(target.x, target.z) + 1.05f;
        for (int i = 0; i < 3; i++) {
            float a = base + i * 2.0944f, x = 0, z = 0;
            for (int tries = 0; tries < 20; tries++) {
                x = sin(a) * 6.5f;
                z = cos(a) * 6.5f;
                if (Math.hypot(x - target.x, z - target.z) >= 4.5) break;
                a += 0.3f;
            }
            charges[i] = new Tasks.Charge(x, z, 1.4f, Math.round(34 / speed));
        }
        drops.clear();
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        for (Tasks.Charge charge : charges) {
            if (charge.full() || t < act.go) continue;
            if (charge.update(stage.actors) && t % 5 == 0) {
                f.sound("block.fire.extinguish", charge.x, 1, charge.z, 2f, 0.6f + charge.fraction());
                f.particle("LARGE_SMOKE", charge.x, 1.2f, charge.z, 6, 0.3f);
            }
            if (charge.full()) {
                f.sound("block.lava.extinguish", charge.x, 1, charge.z, 4f, 0.7f);
                f.particle("CLOUD", charge.x, 1.2f, charge.z, 30, 0.6f);
            }
        }
        // Gouts of burning incense, dropped where you stand
        if (t >= act.go + stage.warn() - ticks(1.4f)
                && (drops.isEmpty() || t >= drops.getLast()[0] + ticks(1.6f))) {
            Vector3f on = stage.target.pos;
            drops.add(new float[]{t + ticks(1.5f), on.x, on.z});
            replan();
        }
        for (float[] drop : drops) {
            if (t != (int) drop[0]) continue;
            f.sound("item.firecharge.use", drop[1], 1, drop[2], 3f, 0.6f);
            f.particle("FLAME", drop[1], 0.4f, drop[2], 30, 1.2f);
            f.particle("LARGE_SMOKE", drop[1], 0.8f, drop[2], 20, 1.2f);
        }
    }

    @Override
    protected boolean done() {
        for (Tasks.Charge charge : charges) if (!charge.full()) return false;
        return true;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        Tasks.Charge best = null;
        for (Tasks.Charge charge : charges) {
            if (!charge.full() && (best == null
                    || me.distanceXZ(charge.x, charge.z) < me.distanceXZ(best.x, best.z))) best = charge;
        }
        return best == null ? Coach.NONE : best.coach("Stand over the brazier till it dies");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 12 == 0) f.sound("block.chain.step", pos.x, 1, pos.z, 4f, 0.4f);
        if (t % 3 == 0) f.particle("LARGE_SMOKE", pos.x, 0.4f, pos.z, 2, 0.4f);
    }

    @Override
    protected int[] stripCount() {
        return new int[]{8, 2, 0, 0};
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        if (!act.kind.equals("death") && t % 6 == 0) f.particle("CAMPFIRE_COSY_SMOKE", pos.x, 0.9f, pos.z, 1, 0.3f);
        boolean thrown = act.kind.equals("swing") && act.set && u >= 1.2f && u < 3.05f;
        Frame.State line = f.bone(chain), pot = f.bone(censer);
        if (!thrown) {
            line.hide();
            pot.hide();
        } else {
            float a = out(act, u);
            // Down for the first pass, up between, high for the way back
            float y = u < 2.0f ? 0.75f : 0.75f + 1.45f * clamp01((u - 2.0f) / 0.3f);
            line.at(act.origin.x, y, act.origin.z).rotY(a);
            pot.at(act.origin.x + sin(a) * AT, y, act.origin.z + cos(a) * AT).rotY(a);
        }
        if (act.kind.equals("swing") && act.set && u >= 0 && u < 1.2f) {
            float a = out(act, 1.2f);
            strip(f, HOP, act.origin.x + sin(a) * 2, act.origin.z + cos(a) * 2, act.origin.x + sin(a) * 7,
                    act.origin.z + cos(a) * 7, 1);
        }
        if (act.kind.equals("toll") && act.set && u >= 0 && u < 2.2f) {
            for (int i = 0; i < 2; i++) {
                Hit.Lane at = crack(act, i, u >= 1.4f);
                strip(f, RED, at.x1(), at.z1(), at.x2(), at.z2(), at.width());
            }
        }
        boolean fog = act.kind.equals("smoke") && act.set && u >= 0.8f && u < 2.9f;
        for (int i = 0; i < puffs.length; i++) {
            Frame.State puff = f.bone(puffs[i]);
            if (!fog) {
                puff.hide();
                continue;
            }
            float a = i * EIGHTH + u * (i % 2 == 0 ? 1.4f : -1.1f), r = 3 + (i % 3) * 2.2f;
            puff.at(sin(a) * r, 0.7f + 0.4f * sin(u * 3 + i), cos(a) * r).rotY(a)
                    .scale(clamp01((u - 0.8f) / 0.6f) * (1 + 0.2f * (i % 2)));
        }
        boolean asking = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act);
        for (int i = 0; i < 3; i++) {
            Frame.State bowl = f.bone(braziers[i]), fire = f.bone(flames[i]);
            Tasks.Charge charge = charges[i];
            if (!asking || charge == null) {
                bowl.hide();
                fire.hide();
                continue;
            }
            bowl.at(charge.x, 0, charge.z);
            if (charge.full()) {
                fire.hide();
                continue;
            }
            float left = 1 - 0.75f * charge.fraction();
            fire.at(charge.x, 0.86f, charge.z).rotY(t * 0.2f).scale(left, left * (1 + 0.15f * sin(t * 0.7f + i)), left);
            loop(f, SAFE, charge.x, charge.z, charge.radius);
        }
    }

    @Override
    protected int[] loopCount() {
        return new int[]{7, 0, 0, 3};
    }
}
