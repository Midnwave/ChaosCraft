package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A lighthouse of prisms turns four beams across a chained-off ring. Purple marks show where the next
 * beams will light; once lit they sweep round, and you stay alive by walking in the dark between them.
 * Each time it relights, the dark you were standing in is where a beam comes up.
 */
public class PrismLighthouse extends DodgeScript {
    private static final int BEAMS = 4;
    private static final double WIDTH = Math.toRadians(36);
    private static final double TURN = 0.014;
    private static final int BURN = 70;
    private static final float INNER = 2.5f;

    private final Bone[] beams = new Bone[BEAMS];
    private final Bone[] marks = new Bone[BEAMS];
    private Bone tower, lamp;
    private float towerZ, reach;
    /** Heading of the first beam when each cycle lights, and which way it turns. */
    private double[] starts;
    private int[] turns;
    private int cycles;

    @Override
    protected void build() {
        float size = stage.size();
        towerZ = 8 * size;
        reach = 13 * size;
        cycles = Math.max(1, Math.round(stage.option("cycles")));
        starts = new double[cycles];
        turns = new int[cycles];
        for (int i = 0; i < cycles; i++) {
            turns[i] = stage.random.nextBoolean() ? 1 : -1;
            starts[i] = Double.NaN;
        }

        tower = bone();
        tower.add(Part.box("polished_blackstone_bricks", 0, 0.5f, 0, 2.6f, 1.0f, 2.6f).ghost());
        for (int i = 0; i < 5; i++) {
            float wide = 1.9f - 0.18f * i;
            tower.add(Part.box(i % 2 == 0 ? "smooth_stone" : "iron_block", 0, 1.5f + i, 0, wide, 1.0f, wide)
                    .rotY(i * Math.PI / 10).ghost());
        }
        tower.add(Part.box("chiseled_polished_blackstone", 0, 6.2f, 0, 2.0f, 0.4f, 2.0f).ghost());
        lamp = bone();
        lamp.add(Part.box("sea_lantern", 0, 0, 0, 0.9f, 0.9f, 0.9f).glow(0xE8D8FF).ghost());
        lamp.add(Part.box("purple_stained_glass", 0, 0, 0, 1.3f, 1.3f, 1.3f).rotY(Math.PI / 4).ghost());
        for (int i = 0; i < BEAMS; i++) {
            beams[i] = bone();
            fan(beams[i], "white_stained_glass", 0.16f);
            beams[i].add(Part.box("sea_lantern", 0, 1.4f, reach / 2, 0.12f, 0.12f, reach - 1.4f).ghost());
            marks[i] = bone();
            fan(marks[i], "purple_stained_glass", 0.1f);
        }
        rail(fence(0));
    }

    /** A wedge of floor slabs running out from the tower along +z, widening as it goes. */
    private void fan(Bone bone, String block, float y) {
        int slabs = 7;
        float length = (reach - 1.2f) / slabs;
        for (int i = 0; i < slabs; i++) {
            float middle = 1.2f + (i + 0.5f) * length;
            float wide = (float) (2 * Math.tan(WIDTH / 2) * middle);
            bone.add(Part.box(block, 0, y + i * 0.002f, middle, wide, 0.08f, length).ghost());
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, towerZ, INNER, 11.5f * stage.size());
    }

    private int charge(int cycle) {
        int base = cycle == 0 ? stage.warn() : Math.round(stage.warn() * 0.8f);
        return Math.max(26, Math.round(base * 1.3f));
    }

    private int startOf(int cycle) {
        int at = 0;
        for (int i = 0; i < cycle; i++) at += charge(i) + BURN;
        return at;
    }

    private int cycleAt(int t) {
        int cycle = 0;
        while (cycle + 1 < cycles && t >= startOf(cycle + 1)) cycle++;
        return cycle;
    }

    @Override
    public int duration() {
        return startOf(cycles) + 10;
    }

    /** Heading of the first beam at a tick, turning from where its cycle lit. */
    private double angle(int cycle, int t) {
        int lit = startOf(cycle) + charge(cycle);
        return starts[cycle] + turns[cycle] * TURN * stage.speed() * Math.max(0, Math.min(BURN, t - lit));
    }

    private void layOut(int cycle) {
        if (!Double.isNaN(starts[cycle])) return;
        if (cycle == 0) {
            // The first beam comes up right where the target is standing
            starts[0] = Math.atan2(stage.target.pos.x, stage.target.pos.z - towerZ);
        } else {
            starts[cycle] = angle(cycle - 1, startOf(cycle)) + Math.PI / 4;
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        int cycle = cycleAt(t);
        layOut(cycle);
        boolean done = t >= startOf(cycles);
        int tick = t - startOf(cycle);
        int charge = charge(cycle);
        boolean burning = !done && tick >= charge;
        float rise = smooth(t / (stage.warn() * 0.7f));

        f.bone(tower).at(0, -7 * (1 - rise), towerZ);
        float pulse = burning ? 1 : 0.6f + 0.4f * smooth(tick / (float) charge);
        f.bone(lamp).at(0, 7 - 7 * (1 - rise), towerZ).rotY(t * 0.12).scale(pulse);

        double first = angle(cycle, t);
        for (int i = 0; i < BEAMS; i++) {
            double a = first + Math.PI * 2 * i / BEAMS;
            Frame.State mark = f.bone(marks[i]).at(0, 0, towerZ).rotY(a);
            if (done || burning || tick > charge - 8 && tick % 4 < 2) mark.hide();
            Frame.State beam = f.bone(beams[i]).at(0, 0, towerZ).rotY(a);
            if (!burning) {
                beam.hide();
                continue;
            }
            f.hit(new Hit.Sector(0, towerZ, 1, reach, (float) (a - WIDTH / 2), (float) (a + WIDTH / 2), 0, 3));
            if (t % 3 == 0) {
                for (int k = 1; k <= 3; k++) {
                    float r = reach * (k / 3.5f) + (t % 9) * 0.2f;
                    f.particle("END_ROD", sin(a) * r, 0.6f, towerZ + cos(a) * r, 2, 0.4f);
                }
            }
        }
        if (done) return;
        if (tick == 0) f.sound("block.beacon.ambient", 0, 4, towerZ, 3f, 1.4f);
        if (tick == charge - 8) f.sound("block.amethyst_block.chime", 0, 5, towerZ, 3f, 0.8f);
        if (tick == charge) f.sound("block.beacon.activate", 0, 5, towerZ, 3f, 1.3f);
        if (burning && t % 14 == 0) f.sound("block.note_block.bass", 0, 3, towerZ, 2f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int cycle = cycleAt(t);
        if (Double.isNaN(starts[cycle]) || t >= startOf(cycles)) return Coach.NONE;
        // Aim at the middle of the nearest dark wedge, a little ahead of where it is now
        double dark = angle(cycle, t + 6) + Math.PI / 4;
        double mine = Math.atan2(me.pos.x, me.pos.z - towerZ);
        double best = dark;
        for (int i = 1; i < BEAMS; i++) {
            double a = dark + Math.PI * 2 * i / BEAMS;
            if (Math.abs(wrap(a - mine)) < Math.abs(wrap(best - mine))) best = a;
        }
        float radius = Math.max(4, Math.min(9, me.distanceXZ(0, towerZ)));
        return Coach.run(sin(best) * radius, towerZ + cos(best) * radius,
                t - startOf(cycle) < charge(cycle) ? "Get between the purple marks" : "Walk with the dark");
    }
}
