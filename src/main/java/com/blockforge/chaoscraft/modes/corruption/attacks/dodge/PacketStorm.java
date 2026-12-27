package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Corrupted data streams across the floor in five lanes. Fat packets cannot be crossed, thin fast bits
 * can be jumped. Weave between lanes to stay in the gaps.
 */
public class PacketStorm extends Planned {
    private static final float HALF = 7;
    private static final float FROM = 11;
    private static final float LANE = 2.4f;

    private record Packet(int lane, int enters, float speed, int way, boolean bit, Bone bone) {
        float x(int t) {
            return way * (-FROM + (t - enters) * speed);
        }
    }

    private final List<Packet> packets = new ArrayList<>();
    private Bone[] strips;
    private int active;
    private float length;

    @Override
    protected void build() {
        active = Math.round(stage.option("active-ticks"));
        float gap = stage.option("gap-blocks");
        length = 2.4f * stage.size();
        int end = stage.warn() + active;
        int first = stage.random.nextBoolean() ? 1 : -1;
        Bone[][] pool = new Bone[5][3];
        for (int lane = 0; lane < 5; lane++) {
            boolean bit = lane % 2 == 1;
            float speed = (bit ? 0.2f : 0.13f + stage.random.nextFloat() * 0.03f) * stage.speed();
            int way = lane % 2 == 0 ? first * (lane == 2 ? -1 : 1) : -first;
            for (int k = 0; k < 3; k++) pool[lane][k] = bit ? bitBone() : packetBone(lane + k);
            int n = 0;
            // The middle lane is timed to reach whoever it was thrown at soon after the warning
            float lead = lane == 2 ? FROM + way * stage.target.pos.x - speed * (stage.warn() + 8)
                    : -stage.random.nextFloat() * 6;
            int enters = Math.round(lane == 2 ? -lead / speed : lead / speed);
            while (enters < end) {
                Packet p = new Packet(lane, enters, speed, way, bit, pool[lane][n % 3]);
                packets.add(p);
                int stop = Math.min(end, enters + Math.round(2 * FROM / speed));
                for (int t = Math.max(stage.warn(), enters); t < stop; t++) plan(t, 1, zone(p, t));
                float room = gap + stage.random.nextFloat() * 4 + (bit ? -2 : length);
                enters += Math.max(Math.round(2 * FROM / speed / 3) + 1, Math.round(room / speed));
                n++;
            }
        }
        strips = new Bone[5];
        for (int lane = 0; lane < 5; lane++) {
            strips[lane] = bone();
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 9; i++) {
                    strips[lane].add(Glitch.box(lane % 2 == 0 ? "purple_concrete" : "cyan_concrete", (i - 4) * 1.7f, 0.04f,
                            side * (LANE / 2 - 0.08f), 0.9f, 0.06f, 0.12f));
                }
                strips[lane].add(Glitch.box("purpur_pillar", side * (HALF + 0.9f), 0.7f, 0, 0.5f, 1.4f, 1.4f));
            }
        }
        yard(Fence.box(0, 0, HALF, 5.6f));
    }

    private Bone packetBone(int look) {
        Bone b = bone();
        String shell = look % 3 == 0 ? "command_block" : look % 3 == 1 ? "repeating_command_block" : "chain_command_block";
        for (int i = -1; i <= 1; i++) {
            b.add(Glitch.box(shell, i * length / 3, 0.85f, 0, length / 3 - 0.08f, 1.5f, 1.7f));
            b.add(Glitch.box("crying_obsidian", i * length / 3, 1.75f, 0, length / 4, 0.35f, 1.4f));
        }
        Glitch.wire(b, "black_concrete", 0, 0.85f, 0, length, 1.6f, 1.8f, 0.12f);
        return b;
    }

    private Bone bitBone() {
        Bone b = bone();
        for (int i = -2; i <= 2; i++) {
            b.add(Glitch.box(i % 2 == 0 ? "sea_lantern" : "cyan_concrete", 0, 0.3f, i * 0.4f, 0.4f, 0.45f, 0.36f));
        }
        return b;
    }

    private static float laneZ(int lane) {
        return (lane - 2) * LANE;
    }

    private Hit zone(Packet p, int t) {
        return p.bit ? new Hit.Rect(p.x(t), laneZ(p.lane), 0.22f, 0.9f, 0, 0, 0.6f)
                : new Hit.Rect(p.x(t), laneZ(p.lane), length / 2, 0.9f, 0, 0, 2.2f);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 8;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int lane = 0; lane < 5; lane++) Glitch.pose(f, strips[lane]).at(0, -0.5f * (1 - smooth(t / 14f)), laneZ(lane));
        for (Packet p : packets) f.bone(p.bone).hide();
        if (t >= stage.warn() + active) return;
        for (Packet p : packets) {
            float x = p.x(t);
            if (t < p.enters || Math.abs(x) > FROM) continue;
            // It pops into being at the ends of the lane
            float size = smooth((FROM - Math.abs(x)) / 2.5f);
            Glitch.pose(f, p.bone).at(x, t < stage.warn() && !p.bit ? 1.8f : 0, laneZ(p.lane)).scale(size);
            if (t % 6 == 0 && Math.abs(x) < HALF) {
                f.particle("ELECTRIC_SPARK", x - p.way * (p.bit ? 0.5f : length / 2 + 0.3f), 0.3f, laneZ(p.lane), 2, 0.2f);
            }
            if (t == p.enters) f.sound("block.note_block.bit", p.way * -HALF, 1, laneZ(p.lane), 1f, p.bit ? 1.8f : 0.6f);
        }
        if (t == 2) f.sound("block.beacon.activate", 0, 2, 0, 2f, 1.9f);
        if (t == stage.warn() - 10) f.sound("block.respawn_anchor.charge", 0, 1, 0, 3f, 1.5f);
    }

    @Override
    protected int warningColour() {
        return Glitch.CYAN;
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
