package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A windmill of black ice stalks you, scything with its sails. Each sail comes down on the line in
 * front of it; every other stroke throws a ring of frost as well. Step off the line and hop the ring.
 */
final class FrostMill extends ZoneScript {
    private static final float HUB = 4.4f, NEAR = 1.4f, REACH = 5.6f;
    private static final int LOCK = 22;

    private static final class Stroke {
        int at;
        float x, z, yaw;
        boolean set;
    }

    private final List<Stroke> strokes = new ArrayList<>();
    private Bone tower, sails;
    private int every;
    private float ringPace;

    @Override
    protected void build() {
        int count = Math.round(stage.option("strokes"));
        every = Math.max(24, Math.round(stage.option("stroke-ticks") / stage.speed()));
        // Faster than anyone can run, so it cannot be ridden along with
        ringPace = 0.45f * clamp(stage.speed(), 0.9f, 1.3f);
        for (int i = 0; i < count; i++) {
            Stroke stroke = new Stroke();
            stroke.at = stage.warn() + 8 + i * every;
            strokes.add(stroke);
        }
        float s = stage.size();
        tower = bone();
        for (int i = 0; i < 6; i++) {
            float wide = (3f - i * 0.3f) * s;
            tower.add(box(i % 2 == 0 ? "packed_ice" : "blue_ice", 0, 0.4f + i * 0.8f, -0.6f, wide, 0.8f, wide)
                    .rotY(i * 0.25));
        }
        tower.add(box("dark_prismarine", 0, 5.2f, -0.6f, 1.9f * s, 0.7f, 1.9f * s).rotY(PI / 4));
        spike(tower, "blue_ice", "sea_lantern", 0, 5.4f, -0.6f, 1.6f, 0.8f);
        tower.add(box("crying_obsidian", 0, HUB, 0.45f, 0.8f, 0.8f, 1.2f));
        tower.add(box("ochre_froglight", -0.5f, 3f, 0.72f * s, 0.3f, 0.45f, 0.1f));
        tower.add(box("ochre_froglight", 0.5f, 3f, 0.72f * s, 0.3f, 0.45f, 0.1f));
        // Four sails about a hub, turning in the plane that runs out in front
        sails = bone();
        for (int k = 0; k < 4; k++) {
            double turn = PI / 2 * k;
            sails.add(sail("stripped_dark_oak_log", 0, 0, 2.8f, 0.3f, 0.3f, 5.6f, turn));
            sails.add(sail("white_stained_glass", 0, 0.55f, 3.6f, 0.12f, 0.9f, 3.4f, turn));
            sails.add(sail("packed_ice", 0, 0.45f, 2f, 0.16f, 0.6f, 1f, turn));
            sails.add(sail("sea_lantern", 0, 0, 5.6f, 0.4f, 0.4f, 0.5f, turn));
        }
        orb(sails, "iron_block", 0.45f, 0, 0, 0);
        rail(fence(0));
    }

    private static Part sail(String block, float x, float y, float z, float sx, float sy, float sz, double turn) {
        Part part = box(block, x, y, z, sx, sy, sz);
        part.center.rotateX((float) turn);
        return part.rotX(turn);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    @Override
    public int duration() {
        return strokes.getLast().at + 34;
    }

    /** Where the mill stands for a stroke: a little way off the target, facing them. */
    private void lock(Stroke stroke, int index) {
        Stroke last = null;
        for (int i = 0; i < index; i++) {
            if (strokes.get(i).set) last = strokes.get(i);
        }
        float fromX = last == null ? 0 : last.x, fromZ = last == null ? 9 : last.z;
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float yaw = heading(px - fromX, pz - fromZ) + (stage.random.nextFloat() - 0.5f) * 0.5f;
        stroke.yaw = yaw;
        stroke.x = px - sin(yaw) * 3.6f;
        stroke.z = pz - cos(yaw) * 3.6f;
        stroke.set = true;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < strokes.size(); i++) {
            Stroke stroke = strokes.get(i);
            if (!stroke.set) continue;
            float dx = sin(stroke.yaw), dz = cos(stroke.yaw);
            if (t >= stroke.at && t < stroke.at + 4) {
                hits.add(new Hit.Lane(stroke.x + dx * NEAR, stroke.z + dz * NEAR, stroke.x + dx * REACH,
                        stroke.z + dz * REACH, 1.7f * stage.size(), 0, 3));
            }
            if (i % 2 == 1) {
                float r = (t - stroke.at - 6) * ringPace;
                if (r >= 0 && r < 7) hits.add(new Hit.Ring(stroke.x + dx * 3.8f, stroke.z + dz * 3.8f, 1 + r, 0.4f, 0, 0.55f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < strokes.size(); i++) {
            if (t == strokes.get(i).at - LOCK) {
                lock(strokes.get(i), i);
                replan();
                f.sound("block.snow.break", strokes.get(i).x, 2, strokes.get(i).z, 5f, 0.5f);
            }
        }
        Stroke now = null, before = null;
        int index = 0;
        for (int i = 0; i < strokes.size(); i++) {
            Stroke stroke = strokes.get(i);
            if (!stroke.set) continue;
            before = now;
            now = stroke;
            index = i;
        }
        float x = 0, z = 9, yaw = PI;
        if (now != null) {
            float fromX = before == null ? 0 : before.x, fromZ = before == null ? 9 : before.z;
            float fromYaw = before == null ? PI : before.yaw;
            float k = smooth((t - (now.at - LOCK)) / (LOCK - 6f));
            x = lerp(fromX, now.x, k);
            z = lerp(fromZ, now.z, k);
            yaw = fromYaw + wrap(now.yaw - fromYaw) * k;
            if (k < 1 && t % 3 == 0) f.particle("SNOWFLAKE", x, 0.3f, z, 12, 1.4f);
        }
        float rise = smooth(t / 24f);
        f.bone(tower).at(x, -7 * (1 - rise), z).rotY(yaw);
        // A sail points down and forward exactly as each stroke lands, a quarter turn apart
        float turn = 0.78f;
        if (now != null) turn = 0.78f + (t - now.at) * PI / 2 / every;
        f.bone(sails).at(x + sin(yaw) * 0.9f, HUB - 7 * (1 - rise), z + cos(yaw) * 0.9f).rotY(yaw).rotX(turn);
        if (now != null) {
            float dx = sin(now.yaw), dz = cos(now.yaw);
            if (t >= now.at - 14 && t < now.at && t % 3 == 0) {
                dustLine(f, BLOOD, now.x + dx * NEAR, 0.2f, now.z + dz * NEAR, now.x + dx * REACH, 0.2f, now.z + dz * REACH, 10);
            }
            if (t == now.at) {
                burst(f, now.x + dx * 3.8f, 0.4f, now.z + dz * 3.8f, 3f);
                f.sound("entity.breeze.whirl", now.x, 2, now.z, 4f, 0.6f);
                if (index % 2 == 1) f.sound("entity.warden.attack_impact", now.x + dx * 3.8f, 0.5f, now.z + dz * 3.8f, 4f, 0.7f);
            }
            float r = (t - now.at - 6) * ringPace;
            if (index % 2 == 1 && r >= 0 && r < 7 && t % 2 == 0) dustRing(f, FROST, now.x + dx * 3.8f, 0.2f, now.z + dz * 3.8f, 1 + r, 24);
        }
        if (t == 2) f.sound("entity.ender_dragon.flap", 0, 5, 9, 4f, 0.5f);
    }
}
