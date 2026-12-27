package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Munch, a school satchel that eats more than homework. It dives and snaps its flap (back off), whips
 * both straps down in a V (stand between them or outside) and bounces at you in two big hops (get out
 * from under, jump the splash). Its lesson: it has spilled its buckles; gather them all before it gobbles
 * them back. Times match the cc_tu_hungry_satchel model's animations.
 */
public class MunchSatchel extends ClassBoss {
    private Bone[] splash;
    private final Bone[] buckles = new Bone[6];
    private final Vector3f mid = new Vector3f();

    private final Vector3f[] lying = new Vector3f[6];
    private final boolean[] taken = new boolean[6];
    private final Vector3f hopFrom = new Vector3f(), hopTo = new Vector3f();
    private int count, landAt, nextHop;

    @Override
    public String model() {
        return "cc_tu_hungry_satchel";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("chomp", 1.2f, 2.4f), new Move("lash", 1.3f, 2.4f), new Move("pounce", 1.1f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Gather its buckles before it gobbles them up again!";
    }

    @Override
    protected void blocks() {
        splash = waveBones("brown_concrete");
        for (int i = 0; i < buckles.length; i++) {
            lying[i] = new Vector3f();
            Bone buckle = buckles[i] = bone();
            buckle.add(Props.box("gold_block", 0, 0.3f, 0, 0.8f, 0.18f, 0.18f));
            buckle.add(Props.box("gold_block", 0, -0.3f, 0, 0.8f, 0.18f, 0.18f));
            buckle.add(Props.box("gold_block", -0.32f, 0, 0, 0.18f, 0.5f, 0.18f));
            buckle.add(Props.box("gold_block", 0.32f, 0, 0, 0.18f, 0.5f, 0.18f));
            buckle.add(Props.box("gold_block", 0, 0, 0.04f, 0.14f, 0.5f, 0.14f).glow(0xFFD040));
        }
        count = Math.round(stage.option("buckles"));
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "chomp" -> beside(3.5f);
            case "lash" -> beside(4.5f);
            case "job" -> super.spot(act);
            default -> beside(6);
        };
    }

    @Override
    protected void aimed(Act act) {
        if (!act.kind.equals("pounce")) return;
        if (act.aim.length() > 8.5f) act.aim.normalize().mul(8.5f);
        mid.set(act.origin).lerp(act.aim, 0.55f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "chomp" -> {
                if (during(act, t, 1.2f, 1.45f)) hits.add(wedge(o, act.yaw, 0.85f, 0, 4.4f * size, 0, 2.4f));
            }
            case "lash" -> {
                if (!during(act, t, 1.3f, 1.55f)) return;
                for (int side = -1; side <= 1; side += 2) {
                    hits.add(strip(o, act.yaw + side * 0.45f, 0.8f, 6.5f * size, 1.1f, 2.4f));
                }
            }
            case "pounce" -> {
                // Only the second, bigger landing splashes: two splashes would be too close to jump both
                if (during(act, t, 1.1f, 1.25f)) hits.add(new Hit.Circle(mid.x, mid.z, 2.2f * size, 0, 2.4f));
                if (during(act, t, 1.9f, 2.05f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 2.2f * size, 0, 2.4f));
                wave(hits, act.aim.x, act.aim.z, u, 2.05f, 2.85f, 2.4f);
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "chomp" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.fox.screech", pos.x, 2, pos.z, 1f, 0.5f);
                if (moment(act, t, 1.2f)) {
                    Vector3f jaws = ahead(act.origin, act.yaw, 2.6f);
                    f.sound("entity.generic.eat", jaws.x, 1, jaws.z, 4f, 0.5f);
                    f.sound("block.wooden_trapdoor.close", jaws.x, 1, jaws.z, 3f, 0.6f);
                    f.particle("CRIT", jaws.x, 1f, jaws.z, 24, 1.4f);
                }
            }
            case "lash" -> {
                if (moment(act, t, 0.6f)) f.sound("item.armor.equip_leather", pos.x, 2, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.3f)) f.sound("entity.player.attack.strong", pos.x, 1, pos.z, 4f, 0.6f);
            }
            case "pounce" -> {
                if (u < 1.35f) pos.set(act.origin).lerp(mid, smooth((u - 0.6f) / 0.5f));
                else pos.set(mid).lerp(act.aim, smooth((u - 1.4f) / 0.5f));
                if (moment(act, t, 0.6f) || moment(act, t, 1.4f)) {
                    f.sound("entity.slime.jump", pos.x, 1, pos.z, 3f, 0.6f);
                }
                if (moment(act, t, 1.1f) || moment(act, t, 1.9f)) {
                    f.sound("item.armor.equip_leather", pos.x, 0, pos.z, 3f, 0.5f);
                    f.sound("block.wool.fall", pos.x, 0, pos.z, 3f, 0.5f);
                    f.particle("CLOUD", pos.x, 0.3f, pos.z, 24, 1.6f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the lesson: gather the buckles ----

    private boolean far(Vector3f spot, int but) {
        for (int i = 0; i < count; i++) {
            if (i != but && !taken[i] && lying[i].distance(spot) < 2.5f) return false;
        }
        return true;
    }

    /** Puts a buckle down somewhere new, away from everyone and from the others. */
    private void scatter(int i, Frame f) {
        Vector3f spot = somewhere(3f, 8.5f, 4f);
        for (int tries = 0; tries < 12 && !far(spot, i); tries++) spot = somewhere(3f, 8.5f, 4f);
        lying[i].set(spot);
        f.particle("END_ROD", spot.x, 0.8f, spot.z, 8, 0.4f);
    }

    @Override
    protected void begin(Act act, Frame f) {
        for (int i = 0; i < count; i++) taken[i] = true;
        for (int i = 0; i < count; i++) {
            scatter(i, f);
            taken[i] = false;
        }
        landAt = -1000;
        nextHop = now + Math.round(24 / speed);
        f.sound("block.chain.break", pos.x, 2, pos.z, 3f, 1.4f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        for (int i = 0; i < count; i++) {
            if (taken[i]) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(lying[i].x, lying[i].z) > 1.3f || actor.air >= 1.3f) continue;
                taken[i] = true;
                f.sound("entity.item.pickup", lying[i].x, 1, lying[i].z, 2f, 1.3f);
                f.particle("WAX_ON", lying[i].x, 1, lying[i].z, 10, 0.5f);
                break;
            }
        }
        int warning = Math.max(34, lead());
        if (t >= nextHop && t + warning + 4 < failAt(act)) hop(t, warning);
        int leap = ticks(0.5f);
        if (t == landAt - ticks(1.1f)) animate("pounce", t);
        if (t > landAt - leap && t <= landAt) {
            pos.set(hopFrom).lerp(hopTo, clamp01((t - (landAt - leap)) / (float) leap));
            yaw = heading(hopFrom, hopTo);
        }
        if (t == landAt) {
            f.sound("item.armor.equip_leather", pos.x, 0, pos.z, 3f, 0.5f);
            f.particle("CLOUD", pos.x, 0.3f, pos.z, 24, 1.6f);
            for (int i = 0; i < count; i++) {
                if (taken[i] || lying[i].distance(hopTo) > 2.2f) continue;
                f.sound("entity.generic.eat", pos.x, 1, pos.z, 3f, 0.8f);
                scatter(i, f);
            }
        }
        if (t == landAt + ticks(0.2f)) animate(null, 0);
    }

    /** How far the nearest player is from a buckle. */
    private float gap(int i) {
        float near = 99;
        for (Actor actor : stage.actors) near = Math.min(near, actor.distanceXZ(lying[i].x, lying[i].z));
        return near;
    }

    /** Crouches, then hops on to the buckle you are furthest from. With one left, it is too puffed to. */
    private void hop(int t, int warning) {
        int best = -1, left = 0;
        for (int i = 0; i < count; i++) {
            if (taken[i]) continue;
            left++;
            if (best < 0 || gap(i) > gap(best)) best = i;
        }
        if (left < 2) return;
        hopFrom.set(pos);
        hopTo.set(lying[best]);
        landAt = t + Math.max(warning, ticks(1.1f));
        nextHop = landAt + 44;
        replan();
    }

    @Override
    protected boolean done() {
        for (int i = 0; i < count; i++) {
            if (!taken[i]) return false;
        }
        return true;
    }

    @Override
    protected void jobHazards(Act act, int t, List<Hit> hits) {
        if (landAt < 0) return;
        if (t >= landAt && t < landAt + 3) hits.add(new Hit.Circle(hopTo.x, hopTo.z, 2.2f, 0, 2.4f));
        wave(hits, hopTo.x, hopTo.z, (t - landAt - 3) * speed / 20f, 0, 0.6f, 2.4f);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (taken[i]) continue;
            float away = me.distanceXZ(lying[i].x, lying[i].z);
            // One it is about to land on is only worth it if you can be there and gone first
            if (t < landAt + 3 && lying[i].distance(hopTo) <= 2.2f && away > (landAt - t - 12) * Sim.WALK) continue;
            if (best < 0 || away < me.distanceXZ(lying[best].x, lying[best].z)) best = i;
        }
        return best < 0 ? Coach.NONE : Coach.run(lying[best].x, lying[best].z, "Grab the buckle!");
    }

    // ---- what is shown ----

    @Override
    protected void footprint(Act act, int t, List<Hit> out) {
        float u = seconds(act, t);
        Vector3f o = act.origin;
        switch (act.kind) {
            case "chomp" -> {
                if (u < 1.45f) out.add(wedge(o, act.yaw, 0.85f, 1.0f, 4.4f * size, 0, 2.4f));
            }
            case "lash" -> {
                if (u >= 1.55f) return;
                for (int side = -1; side <= 1; side += 2) {
                    out.add(strip(o, act.yaw + side * 0.45f, 1.2f, 6.5f * size, 1.1f, 2.4f));
                }
            }
            case "pounce" -> {
                if (u < 1.25f) out.add(new Hit.Circle(mid.x, mid.z, 2.2f * size, 0, 2.4f));
                if (u < 2.05f) out.add(new Hit.Circle(act.aim.x, act.aim.z, 2.2f * size, 0, 2.4f));
            }
            case "job" -> {
                if (landAt > 0 && t < landAt + 3) out.add(new Hit.Circle(hopTo.x, hopTo.z, 2.2f, 0, 2.4f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean lesson = act.kind.equals("job") && t >= act.go && t < failAt(act) && !finished(act);
        if (act.kind.equals("pounce") && act.set) {
            waveBlocks(f, splash, act.aim.x, act.aim.z, u, 2.05f, 2.85f, 2.4f);
        } else {
            float v = lesson && landAt > 0 ? (t - landAt - 3) * speed / 20f : -99;
            waveBlocks(f, splash, hopTo.x, hopTo.z, v, 0, 0.6f, 2.4f);
        }
        for (int i = 0; i < buckles.length; i++) {
            if (!lesson || i >= count || taken[i]) f.bone(buckles[i]).hide();
            else f.bone(buckles[i]).at(lying[i].x, 0.7f + 0.18f * sin(t * 0.15 + i), lying[i].z).rotY(t * 0.08 + i);
        }
    }
}
