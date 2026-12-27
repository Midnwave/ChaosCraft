package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A judge with nothing inside. His gavel rings the floor (jump), his verdict runs out in three lines and
 * then between them, and his scales burn whichever half of the court the sinking pan is on. When court
 * sits, five witnesses nod together and one of them nods late: punch the liar.
 * Times match the cc_hollow_magistrate model's animations.
 */
public class HollowMagistrate extends JailBoss {
    private static final int WITNESSES = 5, LIARS = 2;
    private static final float DOCK = 7;

    private final Bone[] witnesses = new Bone[WITNESSES], heads = new Bone[WITNESSES];
    private Bone waveA, waveB, halfMark;

    private int liar, found, swirlFrom;
    private float turn;
    private final List<Hit> gavels = new ArrayList<>();
    private final List<Integer> gavelAt = new ArrayList<>();
    private int nextGavel;

    @Override
    public String model() {
        return "cc_hollow_magistrate";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("gavel", 1.3f, 3.2f), new Move("verdict", 1.3f, 2.4f),
                new Move("weigh_r", 1.5f, 2.8f), new Move("weigh_l", 1.5f, 2.8f));
    }

    @Override
    protected float jobSeconds() {
        return 24;
    }

    @Override
    protected String task() {
        return "One witness nods late. Punch the liar, twice!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < WITNESSES; i++) {
            Bone body = witnesses[i] = bone();
            body.add(Part.box("polished_blackstone", 0, 0.15f, 0, 1.3f, 0.3f, 1.3f).ghost());
            body.add(Part.box("gray_wool", 0, 0.85f, 0, 0.7f, 1.1f, 0.45f).ghost());
            body.add(Part.box("black_wool", 0, 1.3f, 0, 0.8f, 0.3f, 0.55f).ghost());
            for (int side = -1; side <= 1; side += 2) {
                body.add(Part.box("iron_chain[axis=y]", side * 0.45f, 0.85f, 0, 0.35f, 1.0f, 0.35f).ghost());
            }
            Bone head = heads[i] = bone();
            head.add(Part.box("skeleton_skull", 0, 0, 0, 1.3f, 1.3f, 1.3f).ghost());
        }
        waveA = bone();
        waveB = bone();
        for (Bone wave : new Bone[]{waveA, waveB}) {
            wave.addAll(Shapes.ring("gold_block", 1, 36, 0.05f, 0.24f, 0.14f));
            wave.parts.forEach(Part::ghost);
        }
        // The line down the middle of the court during a weighing
        halfMark = bone();
        for (float d = -11; d <= 11; d += 1.6f) {
            halfMark.add(Part.box("white_concrete", 0, 0.05f, d, 0.18f, 0.05f, 0.9f).ghost());
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "gavel" -> beside(5);
            case "verdict" -> beside(7);
            default -> new Vector3f(0, 0, 0);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        act.origin.set(pos);
    }

    private Vector3f witness(int i) {
        double a = turn + Math.PI * 2 * i / WITNESSES;
        return new Vector3f(sin(a) * DOCK, 0, cos(a) * DOCK);
    }

    /** +1 for the half on his right, -1 for his left. */
    private static int side(Act act) {
        return act.kind.equals("weigh_r") ? 1 : -1;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) {
            for (int i = 0; i < gavels.size(); i++) {
                if (t >= gavelAt.get(i) && t < gavelAt.get(i) + 5) hits.add(gavels.get(i));
            }
            return;
        }
        Vector3f start = act.origin;
        switch (act.kind) {
            case "gavel" -> {
                Vector3f at = act.aim;
                if (during(act, t, 1.3f, 1.45f)) hits.add(new Hit.Circle(at.x, at.z, 2.4f * size, 0, 2.6f));
                if (u >= 1.45f && u <= 2.4f) {
                    hits.add(new Hit.Ring(at.x, at.z, (2.3f + (u - 1.45f) * 8) * size, 0.4f, 0, 0.6f));
                }
                if (u >= 2.35f && u <= 3.2f) {
                    hits.add(new Hit.Ring(at.x, at.z, (1.5f + (u - 2.35f) * 8) * size, 0.4f, 0, 0.6f));
                }
            }
            case "verdict" -> {
                if (during(act, t, 1.3f, 1.5f)) {
                    for (int i = -1; i <= 1; i++) {
                        hits.add(wedge(start, act.yaw + i * 0.8f, 0.2f * size, 0, 15, 0, 2.4f));
                    }
                }
                if (during(act, t, 1.9f, 2.1f)) {
                    for (int i = -3; i <= 3; i += 2) {
                        hits.add(wedge(start, act.yaw + i * 0.4f, 0.18f * size, 0, 15, 0, 2.4f));
                    }
                }
            }
            case "weigh_r", "weigh_l" -> {
                if (during(act, t, 1.5f, 1.75f)) {
                    float way = act.yaw - side(act) * (float) Math.PI / 2;
                    hits.add(wedge(start, way, (float) Math.PI / 2 - 0.08f, 0, 24, 0, 2.6f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "gavel" -> {
                if (moment(act, t, 0.5f)) f.sound("block.note_block.basedrum", pos.x, 4, pos.z, 3f, 0.5f);
                if (moment(act, t, 2.25f)) f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 2f, 0.9f);
                if (moment(act, t, 1.3f)) {
                    f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 3f, 0.7f);
                    f.sound("block.wood.break", act.aim.x, 0, act.aim.z, 3f, 0.5f);
                    f.particle("EXPLOSION", act.aim.x, 0.4f, act.aim.z, 5, 1);
                }
            }
            case "verdict" -> {
                if (moment(act, t, 0.6f)) f.sound("block.bell.resonate", pos.x, 4, pos.z, 3f, 0.7f);
                for (float at : new float[]{1.3f, 1.9f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("entity.evoker.cast_spell", pos.x, 3, pos.z, 3f, 0.7f);
                    for (int i = -3; i <= 3; i++) {
                        if (at < 1.5f ? i % 2 != 0 : i % 2 == 0) continue;
                        for (float d = 1; d < 12; d += 1.2f) {
                            Vector3f mark = ahead(act.origin, act.yaw + i * 0.4f, d);
                            f.particle("SOUL_FIRE_FLAME", mark.x, 0.3f, mark.z, 4, 0.2f);
                        }
                    }
                }
            }
            case "weigh_r", "weigh_l" -> {
                if (moment(act, t, 0.75f)) f.sound("block.chain.place", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.5f)) {
                    f.sound("block.bell.use", pos.x, 3, pos.z, 3f, 0.5f);
                    float way = act.yaw - side(act) * (float) Math.PI / 2;
                    for (int i = 0; i < 40; i++) {
                        double a = way + (stage.random.nextDouble() - 0.5) * 2.8;
                        float r = 1 + stage.random.nextFloat() * 10;
                        f.particle("FLAME", act.origin.x + sin(a) * r, 0.4f, act.origin.z + cos(a) * r, 6, 0.4f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the court ----

    @Override
    protected void begin(Act act, Frame f) {
        found = 0;
        gavels.clear();
        gavelAt.clear();
        nextGavel = now + 50;
        seat(f);
    }

    /** Moves the witnesses about and picks the next liar. */
    private void seat(Frame f) {
        turn = stage.random.nextFloat() * 6.283f;
        liar = stage.random.nextInt(WITNESSES);
        swirlFrom = now;
        f.sound("entity.evoker.prepare_summon", 0, 2, 0, 3f, 1.2f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t >= nextGavel && t + lead() < failAt(act)) {
            Vector3f at = stage.target.pos;
            gavels.add(new Hit.Circle(at.x, at.z, 1.8f * size, 0, 2.6f));
            gavelAt.add(t + Math.max(24, lead()));
            nextGavel = t + Math.round(80 / speed);
            replan();
        }
        for (int i = 0; i < gavels.size(); i++) {
            Hit.Circle c = (Hit.Circle) gavels.get(i);
            int left = gavelAt.get(i) - t;
            if (left > 0 && left <= 10) {
                f.prop("gavel" + gavelAt.get(i), "item:mace", c.x(), left * 0.8f, c.z(), 0, 3);
            }
            if (left == 0) {
                f.sound("block.anvil.land", c.x(), 0, c.z(), 2f, 0.7f);
                f.particle("EXPLOSION", c.x(), 0.4f, c.z(), 4, 0.8f);
            }
        }
        if (t - swirlFrom < 24) return;
        for (int i = 0; i < WITNESSES; i++) {
            Vector3f at = witness(i);
            f.target("witness" + i, at.x, 1.4f, at.z, 0.8f);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!id.startsWith("witness") || now - swirlFrom < 24) return;
        int which = id.charAt(7) - '0';
        if (which == liar) {
            found++;
        } else {
            // A wrong accusation is answered where you stand
            gavels.add(new Hit.Circle(by.pos.x, by.pos.z, 2.6f * size, 0, 2.6f));
            gavelAt.add(now + Math.max(24, lead()));
            replan();
        }
        swirlFrom = now;
        turn += 1.3f;
        liar = stage.random.nextInt(WITNESSES);
    }

    @Override
    protected boolean done() {
        return found >= LIARS;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        Vector3f at = witness(liar);
        float back = 1 - 2.2f / DOCK;
        Coach go = Coach.run(at.x * back, at.z * back, "Punch the one that nods late").lookingAt(at.x, at.z);
        return t - swirlFrom >= 24 && me.distanceXZ(at.x, at.z) <= 3.4f ? go.striking("witness" + liar) : go;
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean court = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        float settle = court ? smooth((t - swirlFrom) / 24f) : 0;
        for (int i = 0; i < WITNESSES; i++) {
            if (!court) {
                f.bone(witnesses[i]).hide();
                f.bone(heads[i]).hide();
                continue;
            }
            Vector3f at = witness(i);
            double a = turn + Math.PI * 2 * i / WITNESSES + (1 - settle) * 2.2;
            float x = sin(a) * DOCK, z = cos(a) * DOCK;
            // They nod as one; the liar is half a beat behind
            float beat = (float) Math.sin(t * 0.32 + (i == liar ? Math.PI : 0));
            float nod = settle >= 1 ? 0.32f * Math.max(0, beat) : 0;
            f.bone(witnesses[i]).at(x, 0, z).rotY(Math.atan2(-x, -z));
            f.bone(heads[i]).at(x, 2.1f - nod, z).rotY(Math.atan2(-x, -z)).rotX(nod * 1.6);
            if (settle >= 1 && beat > 0.99f) f.particle("NOTE", at.x, 3, at.z, 1, 0.1f);
        }
        float u = act.set ? seconds(act, t) : -99;
        boolean gavel = act.kind.equals("gavel");
        ringAt(f, waveA, act, gavel && u >= 1.45f && u <= 2.4f, (2.3f + (u - 1.45f) * 8) * size);
        ringAt(f, waveB, act, gavel && u >= 2.35f && u <= 3.2f, (1.5f + (u - 2.35f) * 8) * size);
        if (act.kind.startsWith("weigh") && u > 0 && u < 1.8f) f.bone(halfMark).at(act.origin.x, 0, act.origin.z).rotY(act.yaw);
        else f.bone(halfMark).hide();
    }

    private void ringAt(Frame f, Bone bone, Act act, boolean shown, float radius) {
        if (shown) f.bone(bone).at(act.aim.x, 0, act.aim.z).scale(radius, 1, radius);
        else f.bone(bone).hide();
    }
}
