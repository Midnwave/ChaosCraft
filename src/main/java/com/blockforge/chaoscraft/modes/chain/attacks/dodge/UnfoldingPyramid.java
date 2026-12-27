package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A closed pyramid stands in a chained-off yard, then its four faces slam down flat and its core blows
 * out. Red outlines show where they will land; the corners between them are safe. It turns an eighth
 * of the way round each time, so last time's safe corner is this time's face.
 */
public class UnfoldingPyramid extends DodgeScript {
    private static final int FACES = 4;
    private static final int STRIPS = 7;
    private static final int CYCLES = 4;
    private static final int FALL = 7;
    private static final int FLAT = 10;
    private static final int CLOSE = 14;

    private final Bone[] faces = new Bone[FACES];
    private final Bone[] outlines = new Bone[FACES];
    private Bone core;
    private float cx, cz, hinge, length, wide, narrow;
    private double first = Double.NaN;

    @Override
    protected void build() {
        float size = stage.size();
        hinge = 3 * size;
        length = 7 * size;
        wide = 3.6f * size;
        narrow = 0.6f * size;
        double a = stage.random.nextDouble() * Math.PI * 2;
        cx = sin(a) * 6 * size;
        cz = cos(a) * 6 * size;

        for (int i = 0; i < FACES; i++) {
            faces[i] = bone();
            float piece = length / STRIPS;
            for (int s = 0; s < STRIPS; s++) {
                float w = 2 * lerp(wide, narrow, (s + 0.5f) / STRIPS);
                String block = s % 3 == 2 ? "chiseled_polished_blackstone" : "polished_blackstone_bricks";
                faces[i].add(Part.box(block, 0, (s + 0.5f) * piece, 0, w, piece * 1.02f, 0.25f));
            }
            faces[i].add(Part.box("iron_block", 0, length + 0.1f, 0, narrow * 2, 0.3f, 0.35f));
            faces[i].add(Part.box("gold_block", 0, length * 0.45f, 0.16f, 0.7f, 0.7f, 0.1f).rotZ(Math.PI / 4));

            outlines[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                outlines[i].add(Part.box("red_concrete", side * (wide + narrow) / 2, 0.08f, length / 2,
                                0.16f, 0.08f, (float) Math.hypot(length, wide - narrow))
                        .rotY(Math.atan2(side * (narrow - wide), length)).ghost());
            }
            outlines[i].add(Part.box("red_concrete", 0, 0.08f, length, narrow * 2, 0.08f, 0.16f).ghost());
        }
        core = bone();
        for (Part part : Shapes.orb("magma_block", 1.1f * size)) core.add(part.ghost());
        core.add(Part.box("shroomlight", 0, 0, 0, size, size, size).glow(0xFF7A20).ghost());
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(cx, cz, 6.8f * stage.size());
    }

    private int warning(int cycle) {
        return cycle == 0 ? stage.warn() + 12 : Math.max(24, Math.round(stage.warn() * 0.8f));
    }

    private int startOf(int cycle) {
        int at = 0;
        for (int i = 0; i < cycle; i++) at += warning(i) + FALL + FLAT + CLOSE;
        return at;
    }

    private int cycleAt(int t) {
        int cycle = 0;
        while (cycle + 1 < CYCLES && t >= startOf(cycle + 1)) cycle++;
        return cycle;
    }

    @Override
    public int duration() {
        return startOf(CYCLES) + 6;
    }

    private double heading(int cycle) {
        return first + cycle * Math.PI / 4;
    }

    @Override
    protected void frame(int t, Frame f) {
        // The first face is pointed at the target
        if (Double.isNaN(first)) first = Math.atan2(stage.target.pos.x - cx, stage.target.pos.z - cz);
        int cycle = cycleAt(t);
        boolean done = t >= startOf(CYCLES);
        int tick = t - startOf(cycle);
        int warn = warning(cycle);
        int since = tick - warn;
        float closed = (float) -Math.asin(Math.min(1, hinge / length));
        float flat = (float) (Math.PI / 2);
        float rise = smooth(t / (stage.warn() * 0.7f));

        float tilt;
        if (since < 0) tilt = closed;
        else if (since < FALL) tilt = lerp(closed, flat, (since + 1f) / FALL * ((since + 1f) / FALL));
        else if (since < FALL + FLAT) tilt = flat;
        else tilt = lerp(flat, closed, smooth((since - FALL - FLAT) / (float) CLOSE));

        // While closing up it also turns to where it will fall next
        double heading = heading(cycle);
        if (since >= FALL + FLAT && cycle + 1 < CYCLES) heading += Math.PI / 4 * smooth((since - FALL - FLAT) / (float) CLOSE);
        boolean falling = !done && since >= 0 && since < FALL + 3 && tilt > 0.2f;

        for (int i = 0; i < FACES; i++) {
            double a = heading + Math.PI / 2 * i;
            Frame.State face = f.bone(faces[i])
                    .at(cx + sin(a) * hinge, -length * (1 - rise), cz + cos(a) * hinge)
                    .rotY(a).rotX(tilt);
            if (done) face.hide();
            if (falling) face.danger();

            double next = heading(cycle) + Math.PI / 2 * i;
            Frame.State outline = f.bone(outlines[i]).at(cx + sin(next) * hinge, 0, cz + cos(next) * hinge).rotY(next);
            if (done || since >= 0 || tick > warn - 8 && tick % 4 < 2) outline.hide();
        }

        boolean blast = !done && since >= FALL - 1 && since < FALL + 2;
        float swell = since < 0 ? 0.7f + 0.3f * smooth(tick / (float) warn) : since < FALL ? 1.2f : 0.7f;
        f.bone(core).at(cx, 1.4f * rise - 1.5f * (1 - rise), cz).rotY(t * 0.1).scale(done ? 0 : swell);
        if (blast) f.hit(new Hit.Circle(cx, cz, hinge, 0, 2.5f));

        if (done) return;
        if (tick == 0) f.sound("block.grindstone.use", cx, 3, cz, 3f, 0.5f);
        if (since == -10) f.sound("block.respawn_anchor.charge", cx, 2, cz, 3f, 0.7f);
        if (since == 0) f.sound("block.chain.break", cx, 6, cz, 3f, 0.5f);
        if (since == FALL - 1) {
            f.sound("entity.generic.explode", cx, 1, cz, 3f, 0.6f);
            f.particle("EXPLOSION", cx, 1, cz, 6, hinge * 0.6f);
            for (int i = 0; i < FACES; i++) {
                double a = heading + Math.PI / 2 * i;
                f.particle("CLOUD", cx + sin(a) * (hinge + length / 2), 0.2f, cz + cos(a) * (hinge + length / 2), 14, 1.6f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (Double.isNaN(first) || t >= startOf(CYCLES)) return Coach.NONE;
        int cycle = cycleAt(t);
        // Once these faces are down, think about the next ones
        if (t - startOf(cycle) >= warning(cycle) + FALL + 3 && cycle + 1 < CYCLES) cycle++;
        double mine = Math.atan2(me.pos.x - cx, me.pos.z - cz);
        double best = heading(cycle) + Math.PI / 4;
        for (int i = 1; i < FACES; i++) {
            double a = heading(cycle) + Math.PI / 4 + Math.PI / 2 * i;
            if (Math.abs(wrap(a - mine)) < Math.abs(wrap(best - mine))) best = a;
        }
        float r = 5.8f * stage.size();
        return Coach.run(cx + sin(best) * r, cz + cos(best) * r, "Get into a corner between the outlines");
    }
}
