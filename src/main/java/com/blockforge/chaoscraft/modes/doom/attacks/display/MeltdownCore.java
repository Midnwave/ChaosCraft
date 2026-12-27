package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A runaway reactor. Carry coolant rods from their racks into the feed port while its beams wheel
 * across the floor; hop each beam as it comes round.
 */
public class MeltdownCore extends DoomJob {
    private static final float Z = 13;
    private static final float PORT = 6;

    private Bone base, core, ringA, ringB, pipe;
    private Bone[] beams, racks;
    private float[][] from;
    private Tasks.Carry carry;
    private int rods, loaded;
    private float spin;

    @Override
    protected void make() {
        rods = Math.round(stage.option("rods"));
        base = bone();
        add(base, Shapes.disc("polished_deepslate", 2.8f, 0.6f, 0.3f, 4));
        add(base, Shapes.disc("iron_block", 1.8f, 0.5f, 0.85f, 3));
        for (int i = 0; i < 4; i++) {
            double a = TAU * i / 4 + PI / 4;
            base.add(block("polished_deepslate", sin(a) * 2.4f, 2.4f, cos(a) * 2.4f, 0.5f, 4, 0.5f));
            base.add(block("redstone_lamp[lit=true]", sin(a) * 2.4f, 4.6f, cos(a) * 2.4f, 0.6f, 0.4f, 0.6f));
        }
        core = ball(bone(), "shroomlight", 1.2f, 0, 0, 0);
        ringA = band(bone(), "waxed_copper_block", 2.0f, 16, 0.3f, 0.3f, 0);
        ringB = band(bone(), "iron_block", 1.6f, 14, 0.25f, 0.25f, 0);
        pipe = bone();
        pipe.add(block("waxed_exposed_copper", 0, 0.9f, (PORT + 1 + Z - 2) / 2, 0.6f, 0.6f, Z - PORT - 3));
        pipe.add(block("iron_block", 0, 0.7f, PORT + 1.1f, 1.2f, 1.4f, 0.5f));
        pipe.add(block("sea_lantern", 0, 1.55f, PORT + 1.1f, 0.6f, 0.3f, 0.3f).glow(0x66CCFF));

        float[] angles = {PI, PI - 1.35f, PI + 1.35f};
        from = new float[rods][];
        racks = new Bone[rods];
        for (int i = 0; i < rods; i++) {
            from[i] = new float[]{sin(angles[i]) * 6.5f, cos(angles[i]) * 6.5f};
            racks[i] = bone();
            racks[i].add(block("polished_blackstone", from[i][0], 0.15f, from[i][1], 1.3f, 0.3f, 1.3f));
            for (int c = 0; c < 4; c++) {
                racks[i].add(block("iron_bars", from[i][0] + (c % 2 == 0 ? -0.55f : 0.55f), 0.7f,
                        from[i][1] + (c < 2 ? -0.55f : 0.55f), 0.2f, 1.1f, 0.2f));
            }
        }
        carry = new Tasks.Carry(from[0][0], from[0][1], 0, PORT);
        beams = new Bone[Math.round(stage.option("beams"))];
        for (int k = 0; k < beams.length; k++) {
            beams[k] = bone();
            beams[k].add(block("orange_stained_glass", 0, 0, 13.5f, 0.35f * stage.size(), 0.35f, 21));
            beams[k].add(block("yellow_stained_glass", 0, 0, 13.5f, 0.15f, 0.15f, 21));
        }
        spin = stage.random.nextFloat() * TAU;
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return 150 + rods * 110;
    }

    @Override
    protected String task() {
        return "Carry the coolant rods to the port!";
    }

    private float turn(int t) {
        return spin + Math.max(0, t - stage.warn()) * stage.option("beam-speed") * stage.speed();
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t < stage.warn() + 20) return hits;
        for (int k = 0; k < beams.length; k++) {
            float a = turn(t) + TAU * k / beams.length;
            hits.add(new Hit.Lane(sin(a) * 3, Z + cos(a) * 3, sin(a) * 24, Z + cos(a) * 24,
                    0.4f * stage.size(), 0, 0.6f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (loaded >= rods) return;
        boolean had = carry.held();
        carry.update(stage.actors);
        if (!had && carry.held()) f.sound("item.armor.equip_iron", carry.x(), 1, carry.z(), 2f, 1.2f);
        if (carry.delivered()) {
            loaded++;
            f.sound("block.fire.extinguish", 0, 1, PORT, 3f, 0.8f);
            f.particle("CLOUD", 0, 1.6f, PORT + 1, 30, 0.7f);
            if (loaded < rods) carry = new Tasks.Carry(from[loaded][0], from[loaded][1], 0, PORT);
        }
    }

    @Override
    protected boolean done() {
        return loaded >= rods;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 18f);
        float heat = succeeded() ? 0 : urgency();
        float cool = succeeded() ? smooth((t - succeededAt()) / 14f) : 0;
        float sunk = -7 * (1 - rise);
        f.bone(base).at(0, sunk, Z);
        f.bone(core).at(0, 3.2f + sunk - cool * 1.8f, Z).rotY(t * 0.1).rotX(t * 0.07)
                .scale(1 + 0.25f * heat * (1 + sin(t * 0.5f)) - cool * 0.4f);
        f.bone(ringA).at(0, 3.2f + sunk - cool * 1.8f, Z).rotX(1.1f * (1 - cool)).rotY(t * 0.09 * (1 - cool));
        f.bone(ringB).at(0, 3.2f + sunk - cool * 1.8f, Z).rotZ(1.3f * (1 - cool)).rotY(-t * 0.13 * (1 - cool));
        f.bone(pipe).at(0, sunk, 0);
        for (int i = 0; i < rods; i++) f.bone(racks[i]).at(0, -1.4f * (1 - rise), 0);
        for (int k = 0; k < beams.length; k++) {
            Frame.State beam = f.bone(beams[k]).at(0, 0.3f, Z).rotY(turn(t) + TAU * k / beams.length);
            if (t < stage.warn() || succeeded() || t >= deadline()) beam.hide();
        }
        if (!succeeded() && t < deadline()) {
            halo(f, 0x66CCFF, 0, PORT, 1.6f, 0.15f, t % 4 == 0 ? 12 : 0);
            for (int i = loaded; i < rods; i++) {
                boolean current = i == loaded;
                float x = current ? carry.x() : from[i][0];
                float z = current ? carry.z() : from[i][1];
                float y = current && carry.held() ? 2.4f : 1.1f + sin(t * 0.15f) * 0.15f;
                f.prop("rod" + i, "item:breeze_rod", x, y, z, t * 0.1f, 1.7f);
                if (t % 5 == 0) f.particle("SNOWFLAKE", x, y, z, 3, 0.25f);
            }
        }
        if (t % 3 == 0 && !succeeded()) f.particle("LAVA", 0, 3.2f, Z, 2 + Math.round(heat * 6), 1f);
        if (t % 24 == 0 && !succeeded()) f.sound("block.beacon.ambient", 0, 3, 8, 3f, 0.6f + heat);
        if (t % 40 == 20 && !succeeded()) f.sound("block.note_block.didgeridoo", 0, 3, 8, 3f, 0.5f);
        if (succeeded() && t % 4 == 0) f.particle("CLOUD", 0, 2, Z, 10, 1.2f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        return carry.coach(me, "Grab a rod", "Take it to the port");
    }
}
