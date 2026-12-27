package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A tortoise with the village stove on its back. It snaps its neck out, stamps a ring across the snow and
 * draws into its shell to spin, flinging frost at head height (sneak). Its stove goes out: carry live coals
 * from the braziers to the door on its back before the whole yard freezes. Carrying a coal thaws you.
 * Times match the cc_fi_hearthback model's animations.
 */
public class Hearthback extends FiBoss {
    private static final float ARM_IN = 2.2f, ARM_OUT = 9.5f, SPIN_FROM = 1.1f, SPIN_TO = 2.4f;

    private Bone[] braziers, arms;
    private Bone wave, door;

    private Tasks.Carry[] carries;
    private int carried, nextDrop, nextPulse;

    @Override
    public String model() {
        return "cc_fi_hearthback";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("snap", 1.1f, 2.2f), new Move("stomp", 1.2f, 2.4f), new Move("spin", SPIN_FROM, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 20;
    }

    @Override
    protected int jobFloor() {
        return 120 + 90 * coals();
    }

    private int coals() {
        return Math.round(stage.option("coals"));
    }

    @Override
    protected String task() {
        return "Its stove is out: carry the coals to it!";
    }

    @Override
    protected void blocks() {
        braziers = new Bone[coals()];
        for (int i = 0; i < braziers.length; i++) {
            Bone bone = braziers[i] = bone();
            FrostKit.box(bone, "cauldron", 0, 0.45f, 0, 1.1f, 0.9f, 1.1f);
            FrostKit.box(bone, "polished_blackstone", 0, 0.05f, 0, 1.4f, 0.1f, 1.4f);
            FrostKit.box(bone, "coal_block", 0, 0.86f, 0, 0.8f, 0.14f, 0.8f).rotY(0.6);
        }
        arms = new Bone[2];
        for (int i = 0; i < 2; i++) {
            Bone arm = arms[i] = bone();
            for (float d = ARM_IN + 0.4f; d < ARM_OUT; d += 0.75f) {
                FrostKit.box(arm, "light_blue_stained_glass", 0, 2.0f, d, 0.3f, 0.3f, 0.6f).rotZ(d);
            }
            FrostKit.box(arm, "packed_ice", 0, 2.0f, ARM_OUT, 0.55f, 0.55f, 0.55f).rotY(0.7);
        }
        wave = ringBone("blue_ice");
        door = ringBone("shroomlight");
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "snap" -> beside(5.2f);
            case "stomp" -> beside(3.0f);
            case "spin" -> beside(5.0f);
            default -> super.spot(act);
        };
    }

    /** The heading of the first frost arm part way through the spin; the second is opposite. */
    private float armAt(Act act, float u) {
        float k = clamp01((u - SPIN_FROM) / (SPIN_TO - SPIN_FROM));
        return act.yaw + (float) (Math.PI / 2) - (float) (Math.PI * 2) * k;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) return;
        Vector3f o = act.origin;
        switch (act.kind) {
            case "snap" -> {
                if (during(act, t, 1.1f, 1.35f)) hits.add(strip(o, act.yaw, 1.0f, 5.2f * size, 2.0f * size));
            }
            case "stomp" -> {
                if (during(act, t, 1.2f, 1.35f)) hits.add(new Hit.Circle(o.x, o.z, 3.2f * size, 0, 2.2f));
                if (u >= 1.3f && u <= 2.2f) {
                    hits.add(new Hit.Ring(o.x, o.z, (3 + (u - 1.3f) * 9) * size, 0.45f, 0, 0.6f));
                }
            }
            case "spin" -> {
                if (u < SPIN_FROM || u > SPIN_TO) return;
                hits.add(new Hit.Circle(o.x, o.z, 2.3f * size, 0, 2.4f));
                float before = armAt(act, u - speed / 20), after = armAt(act, u);
                for (int i = 0; i < 2; i++) {
                    float turn = (float) Math.PI * i;
                    hits.add(new Hit.Sector(o.x, o.z, ARM_IN, ARM_OUT * size, after + turn - 0.04f,
                            before + turn + 0.04f, 1.5f, 2.6f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "snap" -> {
                if (moment(act, t, 0.45f)) f.sound("entity.turtle.hurt", pos.x, 2, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.1f)) {
                    f.sound("entity.ravager.attack", pos.x, 1.5f, pos.z, 3f, 0.6f);
                    for (float d = 2.5f; d < 5.5f; d += 0.8f) {
                        Vector3f at = ahead(o, act.yaw, d);
                        f.particle("SNOWFLAKE", at.x, 1.2f, at.z, 12, 0.4f);
                    }
                    Vector3f jaws = ahead(o, act.yaw, 4.6f);
                    f.particle("CRIT", jaws.x, 1.2f, jaws.z, 20, 0.6f);
                    chill(f, 6, jaws.x, jaws.z, 1.4f);
                }
            }
            case "stomp" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.turtle.hurt", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.2f)) {
                    f.sound("item.mace.smash_ground_heavy", o.x, 0, o.z, 3f, 0.6f);
                    FrostKit.thud(f, o.x, o.z);
                    burst(f, "SNOWFLAKE", o.x, o.z, 3.0f, 18);
                    chill(f, 5, o.x, o.z, 3.2f * size);
                }
            }
            case "spin" -> {
                if (moment(act, t, 0.7f)) f.sound("block.glass.place", pos.x, 2, pos.z, 3f, 0.5f);
                if (u >= SPIN_FROM && u <= SPIN_TO) {
                    if (t % 6 == 0) f.sound("entity.breeze.wind_burst", pos.x, 2, pos.z, 2f, 0.7f);
                    float way = armAt(act, u);
                    for (int i = 0; i < 2; i++) {
                        for (float d = 3; d < ARM_OUT; d += 2) {
                            Vector3f at = ahead(o, way + (float) Math.PI * i, d);
                            f.particle("SNOWFLAKE", at.x, 2.0f, at.z, 3, 0.2f);
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the stove ----

    @Override
    protected void begin(Act act, Frame f) {
        carries = new Tasks.Carry[coals()];
        carried = 0;
        nextDrop = now + 30;
        nextPulse = now + 70;
        Vector3f middle = new Vector3f();
        Vector3f door = ahead(middle, act.yaw + (float) Math.PI, 3.0f);
        // The braziers stand where the one it is after is not
        float best = 0, clear = -1;
        for (int i = 0; i < 12; i++) {
            float turn = (float) (Math.PI * 2 * i / 12);
            float nearest = 99;
            for (int k = 0; k < carries.length; k++) {
                Vector3f at = ahead(middle, turn + (float) (Math.PI * 2 * k / carries.length), 8.4f);
                nearest = Math.min(nearest, stage.target.distanceXZ(at.x, at.z));
            }
            if (nearest > clear) {
                clear = nearest;
                best = turn;
            }
        }
        for (int k = 0; k < carries.length; k++) {
            Vector3f at = ahead(middle, best + (float) (Math.PI * 2 * k / carries.length), 8.4f);
            carries[k] = new Tasks.Carry(at.x, at.z, door.x, door.z);
            f.particle("FLAME", at.x, 1, at.z, 20, 0.3f);
        }
        f.sound("block.fire.extinguish", 0, 2, 0, 3f, 0.6f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        yaw = act.yaw;
        Tasks.Carry carry = carries[carried];
        boolean had = carry.held();
        carry.update(stage.actors);
        if (!had && carry.held()) f.sound("item.firecharge.use", carry.x(), 1, carry.z(), 2f, 1.3f);
        if (carry.held() && !carry.delivered()) {
            f.particle("FLAME", carry.x(), 2.5f, carry.z(), 3, 0.2f);
            if (t % 20 == 0) {
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(carry.x(), carry.z()) < 0.1f) thaw(f, actor, 3);
                }
            }
        }
        if (carry.delivered()) {
            f.sound("block.blastfurnace.fire_crackle", carry.goalX(), 1.5f, carry.goalZ(), 4f, 0.8f);
            f.sound("block.respawn_anchor.charge", carry.goalX(), 1.5f, carry.goalZ(), 3f, 0.9f);
            f.particle("FLAME", carry.goalX(), 1.5f, carry.goalZ(), 60, 1);
            thawAll(f, 5);
            carried++;
            if (!done()) f.notice("More coals: " + (carries.length - carried) + " to go", 0xFFB040);
        }
        if (t >= nextDrop) {
            Actor who = stage.actors.get((t / 60) % stage.actors.size());
            drop(act, t, who.pos.x, who.pos.z, 1.5f);
            nextDrop = t + Math.round(64 / speed);
        }
        if (t >= nextPulse) {
            pulse(act, t, pos.x, pos.z);
            nextPulse = t + Math.round(110 / speed);
        }
    }

    @Override
    protected void jobStance(Act act, int t, Frame f) {
        super.jobStance(act, t, f);
        if (t % 7 == 0) f.particle("SMOKE", pos.x, 3.8f, pos.z, 4, 0.2f);
    }

    @Override
    protected boolean done() {
        return carries != null && carried >= carries.length;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (carries == null || done()) return Coach.NONE;
        return carries[carried].coach(me, "Grab the coal", "Feed the stove on its back");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean spinning = act.kind.equals("spin") && u >= SPIN_FROM && u <= SPIN_TO;
        for (int i = 0; i < 2; i++) {
            if (spinning) f.bone(arms[i]).at(act.origin.x, 0, act.origin.z).rotY(armAt(act, u) + Math.PI * i);
            else f.bone(arms[i]).hide();
        }
        ringAt(f, wave, act.origin, act.kind.equals("stomp") && u >= 1.3f && u <= 2.2f ? (3 + (u - 1.3f) * 9) * size : 0);

        boolean job = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && carries != null;
        boolean open = job && !finished(act);
        for (int i = 0; i < braziers.length; i++) {
            if (!job) {
                f.bone(braziers[i]).hide();
                continue;
            }
            // A brazier stays where it was set, whatever has become of its coal
            Vector3f at = brazier(i);
            f.bone(braziers[i]).at(at.x, -1.2f * (1 - smooth((t - act.go) / 12f)), at.z);
            Tasks.Carry carry = carries[i];
            if (i == carried && open) {
                float y = carry.held() ? 2.5f : 1.3f + 0.12f * sin(t * 0.25);
                f.prop("coal" + i, "item:magma_block", carry.x(), y, carry.z(), t * 0.12f, 1.8f);
                if (!carry.held() && t % 3 == 0) f.particle("FLAME", carry.x(), 1.4f, carry.z(), 2, 0.25f);
            } else if (i > carried) {
                f.prop("coal" + i, "item:magma_block", carry.x(), 1.1f, carry.z(), 0, 1.2f);
            }
        }
        if (open) {
            Tasks.Carry carry = carries[carried];
            f.bone(door).at(carry.goalX(), 0, carry.goalZ()).rotY(t * 0.08).scale(1.5f, 1, 1.5f);
        } else {
            f.bone(door).hide();
        }
    }

    private final Vector3f[] stands = new Vector3f[5];

    /** Where a brazier was set down: its coal's place before anyone picked it up. */
    private Vector3f brazier(int i) {
        if (stands[i] == null || (!carries[i].held() && i >= carried)) {
            stands[i] = new Vector3f(carries[i].x(), 0, carries[i].z());
        }
        return stands[i];
    }
}
