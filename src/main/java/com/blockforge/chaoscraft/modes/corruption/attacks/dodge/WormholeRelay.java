package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A core in the middle fires into coloured wormholes. What goes into one colour comes out of its twin,
 * along the arrow that twin is showing. Follow the colours and stand off every path.
 */
public class WormholeRelay extends DodgeScript {
    private static final float RING = 10;
    private static final float YARD = 8;
    private static final float LONG = 22;
    private static final String[] COLOURS = {"magenta", "cyan", "lime", "orange"};
    private static final int[] DUST = {0xFF20D0, 0x20E0FF, 0x80FF20, 0xFF9020};

    private final Bone[] portals = new Bone[8];
    private final Bone[] arrows = new Bone[2];
    private final Bone[] barrels = new Bone[2];
    private final Bone[] beams = new Bone[4];
    private Bone core, border;
    private int rounds, count, think;
    private final int[] in = new int[2];
    private final int[] out = new int[2];
    private final float[] heading = new float[2];
    private final Map<UUID, float[]> chosen = new HashMap<>();

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        count = Math.round(stage.option("beams"));
        think = Math.max(stage.warn() + 12, Math.round(46 / stage.speed()));
        for (int i = 0; i < 8; i++) {
            String colour = COLOURS[i % 4];
            Bone b = bone();
            for (int k = 0; k < 12; k++) {
                double a = Math.PI * 2 * k / 12;
                b.add(Glitch.box(colour + "_concrete", sin(a) * 1.4f, 1.8f + cos(a) * 1.4f, 0, 0.75f, 0.3f, 0.4f).rotZ(-a));
            }
            b.add(Glitch.box(colour + "_stained_glass", 0, 1.8f, 0, 2.1f, 2.1f, 0.08f));
            b.add(Glitch.box("obsidian", 0, 0.2f, 0, 2, 0.4f, 0.8f));
            portals[i] = b;
        }
        for (int i = 0; i < 2; i++) {
            arrows[i] = bone();
            arrows[i].add(Glitch.box("white_concrete", 0, 0.3f, 2.2f, 0.3f, 0.2f, 3));
            arrows[i].add(Glitch.box("white_concrete", 0.45f, 0.3f, 3.5f, 0.3f, 0.2f, 1.3f).rotY(-0.7));
            arrows[i].add(Glitch.box("white_concrete", -0.45f, 0.3f, 3.5f, 0.3f, 0.2f, 1.3f).rotY(0.7));
            barrels[i] = bone();
            barrels[i].add(Glitch.box("end_rod", 0, 1.6f, 1.7f, 2.4f, 2.4f, 2.4f).rotX(Math.PI / 2));
            barrels[i].add(Glitch.box("purpur_block", 0, 1.6f, 1.2f, 0.5f, 0.5f, 0.6f));
        }
        for (int i = 0; i < 4; i++) {
            beams[i] = bone();
            beams[i].add(Glitch.box(i % 2 == 0 ? "purple_stained_glass" : "magenta_stained_glass", 0, 1.1f, 0.5f, 1.3f, 1.3f, 1));
            beams[i].add(Glitch.box("sea_lantern", 0, 1.1f, 0.5f, 0.4f, 0.4f, 1));
        }
        core = bone();
        for (Part part : Shapes.orb("crying_obsidian", 0.8f)) {
            part.center.set(0, 1.6f, 0);
            core.add(part.ghost());
        }
        core.add(Glitch.box("obsidian", 0, 0.4f, 0, 0.6f, 0.8f, 0.6f));
        border = bone();
        Glitch.border(border, fence(0));
        boundary(border);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int period() {
        return think + 16;
    }

    @Override
    public int duration() {
        return 8 + rounds * period() + 6;
    }

    private static float[] portal(int i) {
        double a = Math.PI * 2 * i / 8;
        return new float[]{sin(a) * RING, cos(a) * RING};
    }

    private void aim() {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        int first = stage.random.nextInt(4);
        for (int b = 0; b < 2; b++) {
            int pair = (first + b * (1 + stage.random.nextInt(3))) % 4;
            boolean flip = stage.random.nextBoolean();
            in[b] = pair + (flip ? 4 : 0);
            out[b] = pair + (flip ? 0 : 4);
            float[] from = portal(out[b]);
            float aim = (float) Math.atan2(px - from[0], pz - from[1]);
            // The second one passes beside, closing the obvious step
            if (b == 1) aim += (stage.random.nextBoolean() ? 1 : -1) * (0.22f + stage.random.nextFloat() * 0.12f);
            heading[b] = aim;
        }
    }

    private Hit.Lane leg(int b, int part) {
        float width = 1.5f * stage.size();
        if (part == 0) {
            float[] to = portal(in[b]);
            return new Hit.Lane(0, 0, to[0], to[1], width, 0, 2.4f);
        }
        float[] from = portal(out[b]);
        return new Hit.Lane(from[0], from[1], from[0] + sin(heading[b]) * LONG, from[1] + cos(heading[b]) * LONG,
                width, 0, 2.4f);
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 18f);
        Glitch.pose(f, border).at(0, -1.6f * (1 - rise), 0);
        Glitch.pose(f, core).at(0, 0, 0).rotY(t * 0.07).scale(1 + 0.08f * sin(t * 0.5));
        for (int i = 0; i < 8; i++) {
            float[] p = portal(i);
            Glitch.pose(f, portals[i]).at(p[0], -4 * (1 - rise), p[1]).rotY(Math.atan2(-p[0], -p[1]));
        }
        for (Bone b : arrows) f.bone(b).hide();
        for (Bone b : barrels) f.bone(b).hide();
        for (Bone b : beams) f.bone(b).hide();
        int since = t - 8;
        if (since < 0 || since / period() >= rounds) return;
        int into = since % period();
        if (into == 0) {
            aim();
            f.sound("block.portal.trigger", 0, 2, 0, 1.5f, 1.8f);
        }
        for (int b = 0; b < count; b++) {
            float[] to = portal(in[b]);
            float[] from = portal(out[b]);
            int colour = in[b] % 4;
            Glitch.pose(f, barrels[b]).at(0, 0, 0).rotY(Math.atan2(to[0], to[1]));
            if (into > 6) Glitch.pose(f, arrows[b]).at(from[0], 0, from[1]).rotY(heading[b])
                    .scale(smooth((into - 6) / 6f));
            if (into % 4 == 0 && into < think) {
                for (int k = 2; k <= 8; k++) {
                    f.dust(DUST[colour], to[0] * k / 9, 1.6f, to[1] * k / 9, 1, 0.05f, 1.4f);
                }
                f.dust(DUST[colour], from[0] + sin(heading[b]) * 2.5f, 0.8f, from[1] + cos(heading[b]) * 2.5f, 6, 0.3f, 1.5f);
            }
            if (into >= think && into < think + 4) {
                for (int part = 0; part < 2; part++) {
                    Hit.Lane lane = leg(b, part);
                    float length = (float) Math.hypot(lane.x2() - lane.x1(), lane.z2() - lane.z1());
                    Glitch.pose(f, beams[b * 2 + part]).at(lane.x1(), 0, lane.z1())
                            .rotY(Math.atan2(lane.x2() - lane.x1(), lane.z2() - lane.z1())).scale(1, 1, length);
                    if (into < think + 3) f.hit(lane);
                }
            }
        }
        if (into == think) {
            f.sound("entity.warden.sonic_boom", 0, 2, 0, 3f, 1.2f);
            f.sound("block.portal.travel", 0, 2, 0, 0.4f, 2f);
        }
        if (into > think - 14 && into < think && into % 4 == 0) f.sound("block.note_block.bit", 0, 2, 0, 2f, 1.6f);
    }

    private boolean clear(float x, float z) {
        if (Math.hypot(x, z) > YARD - 0.3f) return false;
        for (int b = 0; b < count; b++) {
            for (int part = 0; part < 2; part++) {
                Hit.Lane l = leg(b, part);
                if (fromLine(x, z, l.x1(), l.z1(), l.x2(), l.z2()) < l.width() / 2 + 0.6f) return false;
            }
        }
        return true;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - 8;
        if (since < 0 || since / period() >= rounds) return Coach.NONE;
        int into = since % period();
        // Nothing to read until the exits have turned
        if (into == 0 || into > think + 2) return Coach.NONE;
        // Pick a spot once and go there
        float[] to = chosen.get(me.id);
        if (to == null || !clear(to[0], to[1])) {
            to = nearest(me, this::clear, 10);
            if (to != null) chosen.put(me.id, to);
        }
        return to == null ? Coach.NONE : Coach.run(to[0], to[1], "Follow each colour out of its twin and stand clear");
    }
}
