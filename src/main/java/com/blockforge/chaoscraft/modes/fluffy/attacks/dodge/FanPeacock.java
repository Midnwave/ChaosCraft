package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Lord Fancyfeathers. Quills fly out in a fan with gaps to stand in, the tail flashes a hundred eyes you
 * must not look at, and the folded tail sweeps the floor all the way round. His grand display is stopped
 * by plucking the three golden eye feathers he plants round the yard.
 */
public class FanPeacock extends PetBoss {
    private static final float[] FIRST = {-PI / 4, 0, PI / 4}, SECOND = {-PI / 8, PI / 8};
    private static final float SWEEP_HALF = 0.42f;

    private Bone[] marks, quills, plumes;
    private Bone reach, blade, glare;

    private Tasks.WeakPoints feathers;
    private Vector3f[] planted;
    private int plucked;
    private float nextQuill;
    /** Single quills during the job: the tick they fly and the way they go. */
    private final List<float[]> loose = new ArrayList<>();

    @Override
    public String model() {
        return "cc_fl_peacock";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("darts", 1.2f, 3.0f), new Move("flash", 1.4f, 3.8f), new Move("sweep", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 15;
    }

    @Override
    protected String task() {
        return "Grand display! Pluck his three golden feathers";
    }

    @Override
    protected String stepSound() {
        return "entity.chicken.step";
    }

    @Override
    protected void blocks() {
        marks = new Bone[3];
        quills = new Bone[3];
        for (int i = 0; i < marks.length; i++) {
            marks[i] = stripBone("light_blue_stained_glass");
            quills[i] = prop();
            for (int k = 0; k < 4; k++) {
                float z = -k * 3.6f;
                FluffyShapes.add(quills[i], "cyan_concrete", 0, 1.1f, z, 0.18f, 0.18f, 1.4f);
                FluffyShapes.add(quills[i], "lime_concrete", 0, 1.1f, z - 0.75f, 0.5f, 0.12f, 0.5f);
                FluffyShapes.add(quills[i], "sea_lantern", 0, 1.1f, z + 0.8f, 0.26f, 0.26f, 0.3f);
            }
        }
        reach = ringBone("light_blue_concrete");
        blade = wedgeBone("cyan_stained_glass", SWEEP_HALF, 1, 8);
        glare = discBone("yellow_stained_glass");
        plumes = new Bone[3];
        for (int i = 0; i < plumes.length; i++) {
            plumes[i] = prop();
            FluffyShapes.add(plumes[i], "gold_block", 0, 0.6f, 0, 0.14f, 1.2f, 0.14f);
            FluffyShapes.disc(plumes[i], "green_wool", 0, 0.03f, 0, 0.7f, 0.06f);
            for (Part part : FluffyShapes.turnX(Shapes.disc("lime_concrete", 0.55f, 0.12f, 0, 4), Math.PI / 2)) {
                part.center.add(0, 1.6f, 0);
                plumes[i].add(part.ghost());
            }
            FluffyShapes.add(plumes[i], "gold_block", 0, 1.6f, 0, 0.62f, 0.62f, 0.2f);
            FluffyShapes.add(plumes[i], "sea_lantern", 0, 1.6f, 0, 0.42f, 0.42f, 0.26f);
            FluffyShapes.add(plumes[i], "blue_concrete", 0, 1.6f, 0, 0.22f, 0.22f, 0.3f);
        }
    }

    @Override
    protected void aim(Act act) {
        if (act.kind.equals("job")) return;
        // His pettiness goes to whoever is hiccuping the most
        Actor worst = stage.target;
        for (Actor actor : stage.actors) if (stage.stacks(actor) > stage.stacks(worst)) worst = actor;
        act.yaw = heading(act.origin, worst.pos);
        act.aim.set(worst.pos.x, 0, worst.pos.z);
        act.v[0] = Math.max(6, Math.min(9, flat(act.origin, act.aim) + 1.5f));
    }

    private float sweeping(Act act, float u) {
        return act.yaw + PI - 2 * PI * clamp01((u - 1.2f) / 1.4f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "darts" -> {
                float[] fan = during(act, t, 1.2f, 1.45f) ? FIRST : during(act, t, 2.2f, 2.45f) ? SECOND : null;
                if (fan == null) return;
                for (float turn : fan) hits.add(lane(act.origin, act.yaw + turn, 1, 17, 0.9f, 2.4f));
            }
            case "flash" -> {
                boolean first = during(act, t, 1.4f, 1.75f);
                if (first || during(act, t, 2.6f, 2.95f)) {
                    hits.add(new Hit.Stare(act.origin.x, act.origin.z, act.origin.x, act.origin.z, 30));
                }
                if (first) hits.add(circle(act.aim, 1.8f));
            }
            case "sweep" -> {
                if (during(act, t, 1.2f, 2.6f)) {
                    hits.add(wedge(act.origin, sweeping(act, u), SWEEP_HALF, 1, act.v[0], 0, 0.55f));
                }
            }
            case "job" -> {
                for (float[] quill : loose) {
                    if (t >= quill[0] && t < quill[0] + 4) hits.add(lane(new Vector3f(), quill[1], 1, 13, 0.9f, 2.4f));
                }
            }
            default -> {}
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "darts" -> {
                if (moment(act, t, 0.45f)) f.sound("item.elytra.flying", pos.x, 2, pos.z, 0.6f, 2f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.2f)) {
                    f.sound("item.trident.throw", pos.x, 2, pos.z, 4f, 1.3f);
                    f.particle("POOF", pos.x, 2, pos.z, 12, 1);
                }
            }
            case "flash" -> {
                if (moment(act, t, 0.3f)) {
                    f.sound("block.amethyst_block.chime", pos.x, 3, pos.z, 4f, 0.6f);
                    f.notice("Don't look at his tail!", 0x40E0D0);
                }
                if (u > 0.4f && u < 1.4f && t % 3 == 0) f.particle("END_ROD", pos.x, 2.5f, pos.z, 4, 1.4f);
                if (moment(act, t, 1.4f) || moment(act, t, 2.6f)) {
                    f.sound("block.beacon.activate", pos.x, 3, pos.z, 4f, 2f);
                    f.particle("FLASH", pos.x, 3.5f, pos.z, 1, 0);
                }
            }
            case "sweep" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.parrot.fly", pos.x, 2, pos.z, 4f, 0.7f);
                if (moment(act, t, 1.2f)) f.sound("entity.phantom.swoop", pos.x, 1, pos.z, 3f, 1.4f);
                if (during(act, t, 1.2f, 2.6f)) {
                    Vector3f tip = ahead(act.origin, sweeping(act, u), act.v[0] - 0.5f);
                    f.particle("CLOUD", tip.x, 0.3f, tip.z, 4, 0.4f);
                }
            }
            default -> {}
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        planted = around(3, 7);
        feathers = new Tasks.WeakPoints();
        for (int i = 0; i < 3; i++) feathers.add("feather" + i, planted[i].x, 1.5f, planted[i].z, 0.8f, 2);
        plucked = 0;
        nextQuill = 2.0f;
        loose.clear();
        for (Vector3f at : planted) f.particle("END_ROD", at.x, 1.5f, at.z, 12, 0.5f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        float u = seconds(act, t);
        feathers.declare(f);
        if (u >= nextQuill && t >= act.go) {
            Vector3f target = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
            loose.add(new float[]{t + ticks(1.3f), heading(new Vector3f(), target)});
            nextQuill += 1.9f;
            replan();
        }
        for (float[] quill : loose) {
            if (t == (int) quill[0]) f.sound("item.trident.throw", 0, 2, 0, 3f, 1.6f);
        }
        if (t % 10 == 0) {
            for (int i = 0; i < 3; i++) {
                if (!feathers.broken("feather" + i)) {
                    f.particle("END_ROD", planted[i].x, 2.3f, planted[i].z, 2, 0.3f);
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return plucked >= 3;
    }

    @Override
    protected void struck(String id, Actor by) {
        if (feathers.strike(id, now) && feathers.broken(id)) {
            plucked++;
            stage.release(by);
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return feathers.coach(me, "Pluck the golden feathers!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (!act.set || t < act.commit) return;
        switch (act.kind) {
            case "darts" -> {
                float[] fan = u < 1.45f ? FIRST : u < 2.45f ? SECOND : null;
                if (fan == null) return;
                float fired = u < 1.45f ? u - 1.2f : u - 2.2f;
                for (int i = 0; i < fan.length; i++) {
                    float way = act.yaw + fan[i];
                    strip(f, marks[i], act.origin, way, 1, 17, fired >= 0 ? 0.9f : 0.3f);
                    if (fired >= 0) {
                        Vector3f head = ahead(act.origin, way, 8 + fired * 36);
                        put(f, quills[i]).at(head.x, 0, head.z).rotY(way);
                    }
                }
            }
            case "flash" -> {
                if (u < 1.75f) disc(f, glare, act.aim.x, act.aim.z, 1.8f);
            }
            case "sweep" -> {
                if (u < 2.6f) ring(f, reach, act.origin.x, act.origin.z, act.v[0]);
                if (u >= 0.8f && u < 2.6f) {
                    float k = act.v[0] / 8;
                    put(f, blade).at(act.origin.x, 0, act.origin.z).rotY(sweeping(act, u)).scale(k, 1, k);
                }
            }
            case "job" -> {
                if (t < act.go || finished(act) || t >= failAt(act) || planted == null) return;
                for (int i = 0; i < 3; i++) {
                    if (feathers.broken("feather" + i)) continue;
                    float tip = feathers.health("feather" + i) == 1 ? 0.35f : sin(t * 0.1f + i) * 0.06f;
                    put(f, plumes[i]).at(planted[i].x, 0, planted[i].z)
                            .rotY(Math.atan2(-planted[i].x, -planted[i].z)).rotZ(tip);
                }
                for (int i = loose.size() - 1, n = 0; i >= 0 && n < marks.length; i--) {
                    float[] quill = loose.get(i);
                    if (t >= quill[0] + 4) continue;
                    strip(f, marks[n], new Vector3f(), quill[1], 1, 13, t >= quill[0] ? 0.9f : 0.3f);
                    if (t >= quill[0]) {
                        Vector3f head = ahead(new Vector3f(), quill[1], 6 + (t - quill[0]) * 2);
                        put(f, quills[n]).at(head.x, 0, head.z).rotY(quill[1]);
                    }
                    n++;
                }
            }
            default -> {}
        }
    }
}
