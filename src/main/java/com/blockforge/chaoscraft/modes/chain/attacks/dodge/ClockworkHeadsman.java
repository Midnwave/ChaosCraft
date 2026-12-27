package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A wound-up executioner. His chop splits the floor and then splits it again to either side, he reaps low
 * (jump) then high (sneak), and throws his axe so that it comes back another way. When he stops to wind
 * himself, punch the four gears in the order they light while his great minute hand goes round. Times match
 * the cc_clockwork_headsman model's animations.
 */
public class ClockworkHeadsman extends JailBoss {
    private static final int GEARS = 4, SHOW = 16;
    private static final float EDGE = 10.3f, REAP = 5.5f, HAND_IN = 3.2f, HAND_OUT = 10.5f, GEAR_AT = 7.2f;
    private static final float[] PITCH = {0.6f, 0.8f, 1.0f, 1.3f};

    private final Bone[] posts = new Bone[GEARS], cogs = new Bone[GEARS], lamps = new Bone[GEARS];
    private final Bone[] cracks = new Bone[3];
    private Bone axe, hand;

    private Tasks.WeakPoints weak;
    private final float[][] gears = new float[GEARS][2];
    /** order[k] is the gear to be punched k-th. */
    private final int[] order = new int[GEARS];
    private final List<Hit.Circle> blades = new ArrayList<>();
    private final List<Integer> bladeAt = new ArrayList<>();
    private int nextBlade, shown;
    private float turn;

    @Override
    public String model() {
        return "cc_clockwork_headsman";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("chop", 1.35f, 2.6f), new Move("reap", 1.2f, 3.0f), new Move("throw", 1.25f, 3.4f));
    }

    @Override
    protected float jobSeconds() {
        return 26;
    }

    @Override
    protected String task() {
        return "Watch the gears, then punch them in the same order!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < GEARS; i++) {
            Bone post = posts[i] = bone();
            post.add(Part.box("polished_blackstone", 0, 0.2f, 0, 1.0f, 0.4f, 1.0f).ghost());
            post.add(Part.box("iron_bars", 0, 0.8f, 0, 0.3f, 0.9f, 0.3f).ghost());
            Bone cog = cogs[i] = bone();
            cog.add(Part.box("copper_block", 0, 0, 0, 0.9f, 0.9f, 0.3f).ghost());
            cog.add(Part.box("exposed_copper", 0, 0, 0, 0.9f, 0.9f, 0.26f).rotZ(Math.PI / 4).ghost());
            for (int k = 0; k < 8; k++) {
                double a = Math.PI / 4 * k;
                cog.add(Part.box("copper_block", sin(a) * 0.66f, cos(a) * 0.66f, 0, 0.24f, 0.24f, 0.24f).rotZ(-a).ghost());
            }
            cog.add(Part.box("iron_block", 0, 0, 0, 0.26f, 0.26f, 0.44f).ghost());
            lamps[i] = bone();
            lamps[i].add(Part.box("shroomlight", 0, 0, 0, 0.45f, 0.45f, 0.45f).glow(0xFFD24A).ghost());
        }
        for (int i = 0; i < cracks.length; i++) {
            Bone crack = cracks[i] = bone();
            for (float d = 1.5f; d <= 9.5f; d += 0.8f) {
                crack.add(Part.box("cracked_deepslate_tiles", (d % 1.6f < 0.8f ? 0.18f : -0.18f), 0.05f, d,
                        0.55f, 0.1f, 0.85f).ghost());
                crack.add(Part.box("orange_concrete", 0, 0.09f, d, 0.14f, 0.06f, 0.6f).glow(0xFF7010).ghost());
            }
        }
        axe = bone();
        axe.add(Part.box("stripped_dark_oak_log", 0, 0, 0, 0.18f, 0.18f, 2.6f).ghost());
        axe.add(Part.box("iron_block", 0.45f, 0, 1.0f, 0.9f, 0.14f, 0.7f).ghost());
        axe.add(Part.box("iron_block", 0.95f, 0, 1.0f, 0.3f, 0.1f, 1.2f).ghost());
        axe.add(Part.box("netherite_block", -0.3f, 0, 1.0f, 0.4f, 0.2f, 0.3f).ghost());
        hand = bone();
        for (float d = HAND_IN + 0.4f; d < HAND_OUT - 1; d += 0.9f) {
            hand.add(Part.box("blackstone", 0, 0.16f, d, 0.3f, 0.3f, 0.9f).ghost());
        }
        hand.add(Part.box("gold_block", 0, 0.16f, HAND_OUT - 0.7f, 0.4f, 0.3f, 0.4f).rotY(Math.PI / 4).ghost());
        hand.add(Part.box("gold_block", 0, 0.16f, HAND_OUT - 0.25f, 0.2f, 0.28f, 0.5f).ghost());
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "chop" -> beside(5);
            case "reap" -> beside(4);
            case "throw" -> beside(8);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        act.origin.set(pos);
        float away = (float) Math.hypot(act.aim.x - pos.x, act.aim.z - pos.z);
        if (act.kind.equals("throw")) act.at.set(ahead(pos, act.yaw, Math.min(away + 3, reach(pos, act.yaw))));
    }

    private static float reach(Vector3f start, float heading) {
        float dx = sin(heading), dz = cos(heading);
        float along = start.x * dx + start.z * dz;
        float inside = EDGE * EDGE - (start.x * start.x + start.z * start.z);
        return Math.max(0, -along + (float) Math.sqrt(Math.max(0, along * along + inside)));
    }

    /** Where the thrown axe is: straight out, then home round one side. */
    private static Vector3f flung(Act act, float u) {
        Vector3f from = act.origin, far = act.at;
        if (u <= 1.95f) return new Vector3f(from).lerp(far, sin(Math.PI / 2 * clamp01((u - 1.25f) / 0.7f)));
        float k = smooth((u - 1.95f) / 0.75f);
        Vector3f bend = new Vector3f(from).lerp(far, 0.5f);
        bend.x -= cos(act.yaw) * 6;
        bend.z += sin(act.yaw) * 6;
        float a = (1 - k) * (1 - k), b = 2 * k * (1 - k), c = k * k;
        return new Vector3f(far.x * a + bend.x * b + from.x * c, 0, far.z * a + bend.z * b + from.z * c);
    }

    private float handAt(Act act, int t) {
        return turn + (t - act.go) * 0.08f * Math.max(0.9f, speed);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) {
            Vector3f middle = new Vector3f();
            float way = handAt(act, t);
            Vector3f a = ahead(middle, way, HAND_IN), b = ahead(middle, way, HAND_OUT);
            hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.3f, 0, 0.35f));
            for (int i = 0; i < blades.size(); i++) {
                if (t >= bladeAt.get(i) && t < bladeAt.get(i) + 5) hits.add(blades.get(i));
            }
            return;
        }
        Vector3f start = act.origin;
        switch (act.kind) {
            case "chop" -> {
                if (during(act, t, 1.35f, 1.5f)) hits.add(strip(start, act.yaw, 1, 9.5f * size, 1.7f * size));
                if (during(act, t, 1.95f, 2.1f)) {
                    for (int side = -1; side <= 1; side += 2) {
                        hits.add(strip(start, act.yaw + side * 0.45f, 1.5f, 9.5f * size, 1.6f * size));
                    }
                }
            }
            case "reap" -> {
                if (during(act, t, 1.2f, 1.35f)) hits.add(wedge(start, act.yaw, 2.0f, 0, REAP * size, 0, 0.55f));
                if (during(act, t, 2.1f, 2.25f)) hits.add(wedge(start, act.yaw, 2.0f, 0, REAP * size, 1.55f, 3));
            }
            case "throw" -> {
                if (u < 1.25f || u > 2.7f) return;
                Vector3f a = flung(act, u - speed / 20), b = flung(act, u);
                hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 2.2f * size, 0, 2.4f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "chop" -> {
                if (moment(act, t, 0.5f)) f.sound("block.anvil.use", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.35f)) {
                    Vector3f at = ahead(act.origin, act.yaw, 3);
                    f.sound("item.mace.smash_ground_heavy", at.x, 0, at.z, 3f, 0.8f);
                    for (float d = 2; d < 10; d += 1.5f) {
                        Vector3f p = ahead(act.origin, act.yaw, d);
                        f.particle("CRIT", p.x, 0.3f, p.z, 10, 0.5f);
                    }
                }
                if (moment(act, t, 1.95f)) f.sound("block.deepslate_tiles.break", pos.x, 0, pos.z, 3f, 0.5f);
            }
            case "reap" -> {
                if (moment(act, t, 0.6f)) f.sound("block.chain.place", pos.x, 2, pos.z, 3f, 0.6f);
                for (int i = 0; i < 2; i++) {
                    if (!moment(act, t, i == 0 ? 1.2f : 2.1f)) continue;
                    f.sound("entity.player.attack.sweep", pos.x, 1 + i, pos.z, 3f, 0.4f + 0.3f * i);
                    for (float a = -1.8f; a <= 1.8f; a += 0.45f) {
                        Vector3f p = ahead(act.origin, act.yaw + a, 3.6f);
                        f.particle("SWEEP_ATTACK", p.x, i == 0 ? 0.3f : 2.2f, p.z, 1, 0.1f);
                    }
                }
            }
            case "throw" -> {
                if (moment(act, t, 0.5f)) f.sound("block.anvil.use", pos.x, 3, pos.z, 3f, 1.0f);
                if (moment(act, t, 1.25f)) f.sound("item.trident.throw", pos.x, 3, pos.z, 3f, 0.5f);
                if (u >= 1.25f && u <= 2.7f) {
                    Vector3f at = flung(act, u);
                    f.particle("SWEEP_ATTACK", at.x, 1.2f, at.z, 1, 0.3f);
                    if (t % 4 == 0) f.sound("entity.player.attack.sweep", at.x, 1, at.z, 2f, 0.7f);
                }
                if (moment(act, t, 2.75f)) f.sound("item.trident.return", pos.x, 3, pos.z, 3f, 0.5f);
            }
            default -> {
            }
        }
    }

    // ---- the gears ----

    @Override
    protected void begin(Act act, Frame f) {
        weak = new Tasks.WeakPoints();
        Vector3f target = stage.target.pos;
        float first = (float) Math.atan2(target.x, target.z) + (float) Math.PI / GEARS;
        for (int i = 0; i < GEARS; i++) {
            float a = first + (float) Math.PI * 2 * i / GEARS;
            gears[i][0] = sin(a) * GEAR_AT;
            gears[i][1] = cos(a) * GEAR_AT;
            order[i] = i;
            f.particle("WAX_OFF", gears[i][0], 1.6f, gears[i][1], 12, 0.6f);
        }
        for (int i = GEARS - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        // They are struck in the order they are put in
        for (int k : order) weak.add("gear" + k, gears[k][0], 1.6f, gears[k][1], 0.9f, 1);
        shown = now + 10 + SHOW * GEARS + 4;
        turn = first;
        blades.clear();
        bladeAt.clear();
        nextBlade = shown + 10;
        f.sound("block.respawn_anchor.charge", 0, 3, 0, 3f, 1.4f);
    }

    /** Which gear is showing itself at this moment, or -1. */
    private int showing(int t) {
        int since = t - (shown - SHOW * GEARS - 4);
        int k = since / SHOW;
        return since >= 0 && k < GEARS && since % SHOW < SHOW - 3 ? order[k] : -1;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t >= shown) weak.declare(f);
        int lit = showing(t);
        if (lit >= 0 && lit != showing(t - 1)) {
            f.sound("block.note_block.bell", gears[lit][0], 2, gears[lit][1], 3f, PITCH[lit]);
            f.particle("NOTE", gears[lit][0], 2.8f, gears[lit][1], 6, 0.4f);
        }
        if (t >= nextBlade && t + lead() < failAt(act)) {
            Vector3f at = stage.target.pos;
            blades.add(new Hit.Circle(at.x, at.z, 1.5f * size, 0, 2.4f));
            bladeAt.add(t + Math.max(24, lead()));
            nextBlade = t + Math.round(64 / speed);
            replan();
        }
        for (int i = 0; i < blades.size(); i++) {
            Hit.Circle c = blades.get(i);
            int left = bladeAt.get(i) - t;
            if (left > 0 && left <= 10) f.prop("blade" + bladeAt.get(i), "item:iron_axe", c.x(), left * 0.7f, c.z(),
                    t * 0.6f, 3);
            if (left == 0) {
                f.sound("item.trident.hit_ground", c.x(), 0, c.z(), 3f, 0.6f);
                f.particle("CRIT", c.x(), 0.4f, c.z(), 20, 0.6f);
            }
        }
        if (t % 10 == 0) f.sound("block.note_block.hat", 0, 3, 0, 3f, 0.6f + urgency(act, t));
    }

    @Override
    protected void struck(String id, Actor by) {
        if (now < shown) return;
        if (weak.broken(id)) return;
        if (weak.strikeInOrder(id, now)) replan();
    }

    @Override
    protected boolean done() {
        return weak != null && weak.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (weak == null) return Coach.NONE;
        if (t < shown + 2) return new Coach(null, null, false, false, false, "Watch the order");
        return weak.coach(me, "Punch the next gear");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean chop = act.kind.equals("chop") && u >= 1.35f && u <= 2.6f;
        for (int i = 0; i < cracks.length; i++) {
            float way = i == 0 ? act.yaw : act.yaw + (i == 1 ? -0.45f : 0.45f);
            if (!chop || i > 0 && u < 1.95f || i == 0 && u > 1.8f) f.bone(cracks[i]).hide();
            else f.bone(cracks[i]).at(act.origin.x, 0, act.origin.z).rotY(way);
        }
        if (act.kind.equals("throw") && u >= 1.25f && u <= 2.7f) {
            Vector3f at = flung(act, u);
            f.bone(axe).at(at.x, 1.3f, at.z).rotY(t * 0.9);
        } else {
            f.bone(axe).hide();
        }
        boolean job = act.kind.equals("job") && act.set && t >= act.go && weak != null && t < failAt(act);
        boolean working = job && !finished(act);
        if (working && t >= act.go + Math.max(0, stage.warn() - lead())) f.bone(hand).at(0, 0, 0).rotY(handAt(act, t));
        else f.bone(hand).hide();
        for (int i = 0; i < GEARS; i++) {
            if (!job) {
                f.bone(posts[i]).hide();
                f.bone(cogs[i]).hide();
                f.bone(lamps[i]).hide();
                continue;
            }
            float x = gears[i][0], z = gears[i][1];
            boolean struck = weak.broken("gear" + i);
            f.bone(posts[i]).at(x, 0, z);
            f.bone(cogs[i]).at(x, 1.6f, z).rotY(Math.atan2(-x, -z)).rotZ(struck || showing(t) == i ? t * 0.3 : 0);
            if (struck || showing(t) == i) f.bone(lamps[i]).at(x, 2.75f, z).rotY(t * 0.2);
            else f.bone(lamps[i]).hide();
        }
    }
}
