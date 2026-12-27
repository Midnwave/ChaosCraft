package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Boiler Stoker, the gaol furnace on two legs. Its pistons punch two lanes and then the one between,
 * it shovels arcs of burning coal, blows rings of steam at head height, and throws its firebox open with a
 * flash that only a heap of coal will shade you from. Its trick: four valves stand round the yard. Open
 * them one pip, two, three, four and it boils itself dry. Times match the cc_boiler_stoker model.
 */
public class BoilerStoker extends Fiend {
    private final Bone[] heaps = new Bone[2], coals = new Bone[10], posts = new Bone[4], pips = new Bone[4],
            turned = new Bone[4];
    private final float[][] valve = new float[4][2];
    private final List<float[]> bombs = new ArrayList<>();
    private Tasks.WeakPoints valves;
    private int chime;

    @Override
    public String model() {
        return "cc_boiler_stoker";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("pistons", 1.2f, 3.0f), new Move("shovel", 1.3f, 3.0f), new Move("flare", 1.6f, 3.2f),
                new Move("vent", 1.4f, 3.4f));
    }

    @Override
    protected float jobSeconds() {
        return 18;
    }

    @Override
    protected String task() {
        return "Open the valves in order: one pip first, four last!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < heaps.length; i++) {
            heaps[i] = bone();
            heaps[i].add(Part.box("coal_block", 0, 0.6f, 0, 1.9f, 1.2f, 1.7f));
            heaps[i].add(Part.box("coal_block", 0.1f, 1.7f, 0, 1.6f, 1.1f, 1.5f));
            heaps[i].add(Part.box("coal_block", -0.1f, 2.65f, 0.05f, 1.3f, 0.9f, 1.2f));
            heaps[i].add(Part.box("magma_block", 0.55f, 0.3f, -0.8f, 0.4f, 0.4f, 0.2f).ghost());
        }
        for (int i = 0; i < coals.length; i++) {
            coals[i] = bone();
            coals[i].add(Part.box("coal_block", 0, 0, 0, 0.62f, 0.62f, 0.62f).ghost());
            coals[i].add(Part.box("magma_block", 0, 0, 0, 0.72f, 0.3f, 0.3f).ghost());
        }
        for (int i = 0; i < 4; i++) {
            posts[i] = bone();
            posts[i].add(Part.box("waxed_copper_block", 0, 0.6f, 0, 0.3f, 1.2f, 0.3f).ghost());
            posts[i].add(Part.box("polished_blackstone", 0, 0.08f, 0, 0.7f, 0.16f, 0.7f).ghost());
            posts[i].add(Part.box("red_concrete", 0, 1.26f, 0, 0.8f, 0.12f, 0.14f).ghost());
            posts[i].add(Part.box("red_concrete", 0, 1.26f, 0, 0.14f, 0.12f, 0.8f).ghost());
            pips[i] = bone();
            for (int k = 0; k <= i; k++) {
                pips[i].add(Part.box("shroomlight", (k - i / 2f) * 0.34f, 0, 0, 0.24f, 0.24f, 0.24f).ghost());
            }
            turned[i] = bone();
            turned[i].add(Part.box("lime_concrete", 0, 0, 0, 0.36f, 0.36f, 0.36f).ghost());
        }
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone heap : heaps) if (heap == bone) return true;
        return false;
    }

    @Override
    protected Vector3f spot(Act act) {
        if (act.kind.equals("job")) return new Vector3f();
        return act.kind.equals("flare") || act.kind.equals("shovel") ? beside(6) : beside(4.5f);
    }

    // ---- the moves ----

    /** Where a heap of coal stands during the flash: off to each side, never already in the way. */
    private static Vector3f heap(Act act, int i) {
        float d = Math.max(3, Math.min(6, away(act.origin, act.aim) - 0.8f));
        Vector3f at = ahead(act.origin, act.yaw + (i == 0 ? -0.7f : 0.7f), d);
        if (at.length() > YARD - 2) at.normalize().mul(YARD - 2);
        return at;
    }

    /** The k-th coal of the first or second arc. */
    private static Vector3f arc(Act act, int k, boolean second) {
        float d = Math.max(3.5f, Math.min(7, away(act.origin, act.aim))) + (second ? 2.4f : 0);
        return ahead(act.origin, act.yaw + (k - 2) * (second ? 0.3f : 0.4f), d);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "pistons" -> {
                if (moment(act, t, 0.6f)) f.sound("block.piston.contract", pos.x, 2, pos.z, 4f, 0.5f);
                for (float at : new float[]{1.2f, 2.0f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.piston.extend", pos.x, 1, pos.z, 4f, 0.5f);
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 3f, 0.8f);
                    for (float side : at < 1.5f ? new float[]{-1.3f, 1.3f} : new float[]{0}) {
                        for (float d = 2; d <= 8; d += 1.2f) {
                            Vector3f v = local(act.origin, act.yaw, side, d);
                            f.particle("CLOUD", v.x, 0.8f, v.z, 3, 0.2f);
                        }
                    }
                }
            }
            case "shovel" -> {
                if (moment(act, t, 0.7f)) f.sound("block.sand.break", pos.x, 1, pos.z, 4f, 0.5f);
                for (float at : new float[]{1.3f, 2.2f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("entity.blaze.shoot", pos.x, 2, pos.z, 4f, 0.6f);
                    for (int k = 0; k < 5; k++) {
                        Vector3f v = arc(act, k, at > 2);
                        f.particle("FLAME", v.x, 0.4f, v.z, 12, 0.6f);
                        f.particle("LARGE_SMOKE", v.x, 0.5f, v.z, 6, 0.6f);
                    }
                }
            }
            case "flare" -> {
                if (moment(act, t, 0.3f)) f.notice("The firebox is opening: get behind the coal!", 0xFF9030);
                if (moment(act, t, 0.3f)) f.sound("block.gravel.break", pos.x, 0, pos.z, 4f, 0.5f);
                if (moment(act, t, 0.9f)) f.sound("block.furnace.fire_crackle", pos.x, 2, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.6f)) {
                    f.sound("entity.blaze.shoot", pos.x, 2, pos.z, 4f, 0.5f);
                    f.sound("entity.generic.explode", pos.x, 2, pos.z, 3f, 1.4f);
                    f.particle("FLASH", pos.x, 2.2f, pos.z, 1, 0);
                    for (float a = -1.2f; a <= 1.21f; a += 0.3f) {
                        for (float d = 2; d <= 9; d += 1.8f) {
                            Vector3f v = ahead(act.origin, act.yaw + a, d);
                            f.particle("FLAME", v.x, 1.4f, v.z, 2, 0.3f);
                        }
                    }
                }
            }
            case "vent" -> {
                if (moment(act, t, 0.4f)) f.notice("Steam at head height: stay down!", 0xC080FF);
                for (float at : new float[]{1.4f, 2.0f, 2.6f}) {
                    if (moment(act, t, at)) f.sound("block.lava.extinguish", pos.x, 2, pos.z, 4f, 0.6f);
                    float r = 2 + (u - at) * 8;
                    if (u < at || r > 11 || t % 2 != 0) continue;
                    for (int i = 0; i < 20; i++) {
                        float a = i * 0.314f;
                        f.particle("CLOUD", act.origin.x + sin(a) * r, 1.9f, act.origin.z + cos(a) * r, 1, 0.1f);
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
            case "pistons" -> {
                if (u >= 1.2f && u < 1.4f) {
                    for (float side : new float[]{-1.3f, 1.3f}) {
                        Vector3f a = local(act.origin, act.yaw, side, 1), b = local(act.origin, act.yaw, side, 9);
                        hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 1.0f, 0, 2.4f));
                    }
                }
                if (u >= 2.0f && u < 2.2f) hits.add(lane(act.origin, act.yaw, 1, 9, 1.3f));
            }
            case "shovel" -> {
                boolean first = u >= 1.3f && u < 1.5f, second = u >= 2.2f && u < 2.4f;
                if (!first && !second) return;
                for (int k = 0; k < 5; k++) {
                    Vector3f v = arc(act, k, second);
                    if (v.length() < YARD) hits.add(spotHit(v.x, v.z, 1.35f));
                }
            }
            case "flare" -> {
                if (u >= 1.6f && u < 1.9f) {
                    hits.add(new Hit.Gaze(new Vector3f(act.origin.x, 2.1f, act.origin.z), 0, 0, YARD + 2));
                }
            }
            case "vent" -> {
                for (float from : new float[]{1.4f, 2.0f, 2.6f}) {
                    float r = 2 + (u - from) * 8;
                    if (u >= from && r <= 11) hits.add(new Hit.Ring(act.origin.x, act.origin.z, r, 0.5f, 1.55f, 2.6f));
                }
            }
            case "job" -> {
                for (float[] bomb : bombs) {
                    if (t >= bomb[0] && t < bomb[0] + 4) hits.add(spotHit(bomb[1], bomb[2], 1.5f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected Coach dodge(Act act, int t, Actor me) {
        if (act.kind.equals("flare") && act.set) {
            float u = seconds(act, t);
            if (u >= 0 && u < 1.9f) {
                Vector3f a = heap(act, 0), b = heap(act, 1);
                Vector3f near = me.distanceXZ(a.x, a.z) <= me.distanceXZ(b.x, b.z) ? a : b;
                float dx = near.x - act.origin.x, dz = near.z - act.origin.z, gap = (float) Math.hypot(dx, dz);
                return Coach.run(near.x + dx / gap * 1.6f, near.z + dz / gap * 1.6f, "Get behind the coal");
            }
        }
        return super.dodge(act, t, me);
    }

    // ---- the job: four valves ----

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f target = stage.target.pos;
        float base = (float) Math.atan2(target.x, target.z) + 0.785f;
        List<float[]> spots = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            float a = base + i * 1.5708f, x = 0, z = 0;
            for (int tries = 0; tries < 20; tries++) {
                x = sin(a) * 6.5f;
                z = cos(a) * 6.5f;
                if (Math.hypot(x - target.x, z - target.z) >= 4.5) break;
                a += 0.2f;
            }
            spots.add(new float[]{x, z});
        }
        java.util.Collections.shuffle(spots, stage.random);
        valves = new Tasks.WeakPoints();
        for (int i = 0; i < 4; i++) {
            valve[i] = spots.get(i);
            valves.add("valve" + i, valve[i][0], 1.2f, valve[i][1], 0.65f, 1);
        }
        bombs.clear();
    }

    @Override
    protected void jobFacing(Act act, int t) {
        face(stage.target.pos, 3);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        valves.declare(f);
        if (t >= act.go + stage.warn() - ticks(1.4f)
                && (bombs.isEmpty() || t >= bombs.getLast()[0] + ticks(1.1f))) {
            Vector3f on = stage.target.pos;
            bombs.add(new float[]{t + ticks(1.5f), on.x, on.z});
            replan();
        }
        for (float[] bomb : bombs) {
            if (t != (int) bomb[0]) continue;
            f.sound("entity.generic.explode", bomb[1], 0, bomb[2], 3f, 1.3f);
            f.particle("FLAME", bomb[1], 0.4f, bomb[2], 24, 1);
            f.particle("LARGE_SMOKE", bomb[1], 0.8f, bomb[2], 16, 1);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        int open = opened();
        if (valves.strikeInOrder(id, now)) chime = 1;
        else if (opened() < open) chime = -1;
    }

    private int opened() {
        int n = 0;
        for (int i = 0; i < 4; i++) if (valves.broken("valve" + i)) n++;
        return n;
    }

    @Override
    protected boolean done() {
        return valves.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return valves.coach(me, "Open the valves, fewest pips first");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 9 == 0) f.sound("block.anvil.land", pos.x, 0, pos.z, 1.4f, 0.5f);
        if (t % 5 == 0) f.particle("CAMPFIRE_COSY_SMOKE", pos.x, 4.4f, pos.z, 1, 0.3f);
    }

    @Override
    protected boolean unmarked(Hit hit) {
        return hit instanceof Hit.Lane;
    }

    @Override
    protected int[] loopCount() {
        return new int[]{11, 0, 0, 1};
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        if (!act.kind.equals("death") && !finished(act) && t % 8 == 0) {
            f.particle("CAMPFIRE_COSY_SMOKE", pos.x - sin(yaw) * 0.3f, 4.6f, pos.z - cos(yaw) * 0.3f, 1, 0.4f);
        }
        if (act.kind.equals("pistons") && act.set && u >= 0 && u < 2.0f) {
            for (float side : u < 1.4f ? new float[]{-1.3f, 1.3f} : new float[]{0}) {
                Vector3f a = local(act.origin, act.yaw, side, 1), b = local(act.origin, act.yaw, side, 9);
                strip(f, RED, a.x, a.z, b.x, b.z, side == 0 ? 1.3f : 1.0f);
            }
        }
        boolean shading = act.kind.equals("flare") && act.set && u >= 0.2f && u < 2.6f;
        for (int i = 0; i < heaps.length; i++) {
            Frame.State heap = f.bone(heaps[i]);
            if (!shading) {
                heap.hide();
                continue;
            }
            Vector3f at = heap(act, i);
            float up = u < 2.2f ? clamp01((u - 0.2f) / 0.5f) : 1 - clamp01((u - 2.2f) / 0.4f);
            heap.at(at.x, -3.1f * (1 - up), at.z).rotY(Math.atan2(at.x - act.origin.x, at.z - act.origin.z));
        }
        boolean shovelling = act.kind.equals("shovel") && act.set;
        for (int i = 0; i < coals.length; i++) {
            Frame.State coal = f.bone(coals[i]);
            boolean second = i >= 5;
            float from = second ? 1.8f : 0.9f, land = second ? 2.2f : 1.3f;
            if (!shovelling || u < from || u >= land) {
                coal.hide();
                continue;
            }
            Vector3f to = arc(act, i % 5, second);
            float s = clamp01((u - from) / (land - from));
            coal.at(pos.x + (to.x - pos.x) * s, 2 * (1 - s) + 0.3f + 4 * s * (1 - s), pos.z + (to.z - pos.z) * s)
                    .rotX(t * 0.5f + i).rotY(i);
        }
        boolean asking = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act);
        for (int i = 0; i < 4; i++) {
            Frame.State post = f.bone(posts[i]), dots = f.bone(pips[i]), open = f.bone(turned[i]);
            if (!asking || valves == null) {
                post.hide();
                dots.hide();
                open.hide();
                continue;
            }
            boolean done = valves.broken("valve" + i);
            post.at(valve[i][0], 0, valve[i][1]).rotY(done ? t * 0.3f : 0);
            if (done) {
                dots.hide();
                open.at(valve[i][0], 2.1f, valve[i][1]).rotY(t * 0.15f);
            } else {
                open.hide();
                // Turned to face you, so the pips can always be counted
                Vector3f eye = stage.target.pos;
                dots.at(valve[i][0], 2.1f, valve[i][1]).rotY(Math.atan2(eye.x - valve[i][0], eye.z - valve[i][1]));
            }
        }
        if (asking) {
            for (float[] bomb : bombs) if (t < bomb[0]) loop(f, RED, bomb[1], bomb[2], 1.5f);
        }
        if (chime != 0) {
            f.sound(chime > 0 ? "block.note_block.chime" : "block.note_block.bass", pos.x, 2, pos.z, 4f,
                    chime > 0 ? 0.6f + opened() * 0.25f : 0.5f);
            if (chime > 0) f.sound("block.lava.extinguish", pos.x, 2, pos.z, 3f, 1.2f);
            else f.notice("Wrong valve! They all slam shut.", 0xFF4040);
            chime = 0;
        }
    }
}
