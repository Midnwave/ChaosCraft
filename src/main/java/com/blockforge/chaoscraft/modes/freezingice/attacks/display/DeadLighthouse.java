package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A drowned lighthouse with no flame. Carry embers from the wreckage to its door while its dead cold
 * beam skims the ice and frozen spray comes over the rocks.
 */
public class DeadLighthouse extends FrostJob {
    private static final float LZ = 7, DOOR = 4.4f;

    private int deliveries, beams, gap;
    private Tasks.Carry[] embers;
    private float start, turn;
    private final List<float[]> sprays = new ArrayList<>();
    private Bone tower, lens, door, wrecks;
    private Bone[] coals, shine, waves;

    @Override
    protected void make() {
        deliveries = Math.round(stage.option("embers"));
        beams = Math.round(stage.option("beams"));
        gap = Math.max(24, Math.round(stage.option("spray-gap") / stage.speed()));
        start = (float) (stage.random.nextDouble() * Math.PI * 2);
        turn = 0.065f * clamp(stage.speed(), 0.8f, 1.25f) * (stage.random.nextBoolean() ? 1 : -1);
        float s = clamp(stage.size(), 0.85f, 1.2f);

        embers = new Tasks.Carry[deliveries];
        float side = stage.random.nextBoolean() ? 1 : -1;
        float[] ways = {(float) Math.PI, (float) Math.PI - side * 1.2f, (float) Math.PI + side * 1.2f};
        for (int i = 0; i < deliveries; i++) {
            embers[i] = new Tasks.Carry(sin(ways[i]) * 6.5f, cos(ways[i]) * 6.5f, 0, DOOR);
        }

        tower = bone();
        for (int i = 0; i < 7; i++) {
            float w = (2.8f - i * 0.2f) * s;
            String block = i % 2 == 0 ? "stone_bricks" : "packed_ice";
            box(tower, block, 0, (0.5f + i) * s, 0, w, s, w);
            box(tower, block, 0, (0.5f + i) * s, 0, w * 0.96f, s, w * 0.96f).rotY(Math.PI / 4);
        }
        ring(tower, "iron_block", 1.3f * s, 16, 0.3f, 0.18f, 7.1f * s);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            box(tower, "iron_block", sin(a) * 0.9f * s, 7.8f * s, cos(a) * 0.9f * s, 0.14f, 1.4f * s, 0.14f);
            icicle(tower, sin(a) * 1.35f * s, 7.0f * s, cos(a) * 1.35f * s, 1.0f, 0.3f);
        }
        box(tower, "dark_prismarine", 0, 8.7f * s, 0, 2.3f * s, 0.35f * s, 2.3f * s);
        box(tower, "dark_prismarine", 0, 9.05f * s, 0, 1.5f * s, 0.35f * s, 1.5f * s).rotY(Math.PI / 4);
        spike(tower, 0, 9.2f * s, 0, 1.0f * s, 0.3f);
        box(tower, "spruce_planks", 0, 0.85f, -1.42f * s, 0.9f, 1.7f, 0.12f);

        lens = bone();
        box(lens, "light_blue_stained_glass", 0, 0, 0, 1.0f, 1.0f, 1.0f).glow(0x99E0FF);
        box(lens, "sea_lantern", 0, 0, 0, 0.55f, 0.55f, 0.55f);
        box(lens, "white_stained_glass", 0, 0, 1.4f, 0.5f, 0.5f, 2.0f);

        door = bone();
        ring(door, "orange_stained_glass", 1.7f, 20, 0.22f, 0.08f, 0.06f);

        wrecks = bone();
        for (int i = 0; i < deliveries; i++) {
            float x = embers[i].x() * 1.16f, z = embers[i].z() * 1.16f;
            beam(wrecks, "spruce_planks", x - 1.1f, 0.15f, z - 0.3f, x + 1.1f, 0.55f, z + 0.3f, 0.5f);
            beam(wrecks, "spruce_log", x, 0, z, x + 0.4f, 2.2f, z - 0.2f, 0.18f);
            box(wrecks, "white_wool", x + 0.55f, 1.5f, z - 0.2f, 0.7f, 0.8f, 0.05f).rotZ(0.3);
        }

        coals = new Bone[deliveries];
        for (int i = 0; i < deliveries; i++) {
            Bone coal = coals[i] = bone();
            box(coal, "magma_block", 0, 0, 0, 0.45f, 0.45f, 0.45f).rotY(0.6).glow(0xFF8800);
            box(coal, "shroomlight", 0, 0.28f, 0, 0.25f, 0.25f, 0.25f).rotY(0.2).glow(0xFFCC44);
        }

        shine = new Bone[beams];
        for (int b = 0; b < beams; b++) {
            shine[b] = bone();
            box(shine[b], "light_blue_stained_glass", 0, 0.32f, 8.5f, 0.3f, 0.22f, 13);
            box(shine[b], "sea_lantern", 0, 0.32f, 8.5f, 0.08f, 0.08f, 13);
        }

        waves = new Bone[4];
        for (int i = 0; i < waves.length; i++) {
            waves[i] = bone();
            orb(waves[i], "light_blue_stained_glass", 0, 0, 0, 0.6f);
            box(waves[i], "white_stained_glass", 0, 0.5f, 0, 0.5f, 0.7f, 0.5f).rotY(0.7);
        }
    }

    @Override
    protected int window() {
        return deliveries * 150 + 90;
    }

    @Override
    protected String task() {
        return "Carry the embers to the lighthouse door. Hop the cold beam";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float angle(int b, int t) {
        return start + turn * (t - stage.warn()) + (float) Math.PI * 2 * b / beams;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int b = 0; b < beams; b++) {
            float a = angle(b, t);
            zones.add(new Hit.Sector(0, LZ, 2.2f, 18, a - 0.035f, a + 0.035f, 0, 0.65f));
        }
        for (float[] spray : sprays) {
            if (t >= spray[2] && t < spray[2] + 3) zones.add(new Hit.Circle(spray[0], spray[1], 1.4f, 0, 3));
        }
        return zones;
    }

    private Tasks.Carry current() {
        for (Tasks.Carry ember : embers) if (!ember.delivered()) return ember;
        return null;
    }

    @Override
    protected void work(int t, Frame f) {
        Tasks.Carry ember = current();
        if (ember != null) {
            ember.update(stage.actors);
            if (ember.delivered()) {
                f.sound("item.firecharge.use", 0, 2, DOOR, 3f, 0.9f);
                f.particle("FLAME", 0, 1.5f, DOOR, 40, 0.6f);
            }
        }
        if (t >= stage.warn() && (t - stage.warn()) % gap == gap / 2) {
            Actor prey = stage.actors.get((sprays.size()) % stage.actors.size());
            sprays.add(new float[]{prey.pos.x, prey.pos.z, t + 30});
            replan();
        }
    }

    @Override
    protected boolean done() {
        return current() == null;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float s = clamp(stage.size(), 0.85f, 1.2f);
        f.bone(tower).at(0, -10 * (1 - rise), LZ);
        float lamp = angle(0, Math.max(t, stage.warn()));
        Frame.State glass = f.bone(lens).at(0, -10 * (1 - rise) + 7.8f * s, LZ).rotY(lamp);
        if (succeeded()) {
            glass.rotY(t * 0.2).scale(1.6f);
            if (t % 3 == 0) f.particle("FLAME", 0, 7.8f * s, LZ, 20, 1.2f);
        }
        f.bone(door).at(0, 0, DOOR).scale(rise * (1 + 0.08f * sin(t * 0.3)));
        f.bone(wrecks).at(0, -2 * (1 - rise), 0);

        Tasks.Carry ember = current();
        for (int i = 0; i < deliveries; i++) {
            Frame.State coal = f.bone(coals[i]);
            Tasks.Carry each = embers[i];
            if (each.delivered()) coal.at(-0.6f + i * 0.6f, 0.4f, LZ - 1.7f);
            else if (each != ember) coal.at(each.x(), 0.35f, each.z()).scale(0.7f);
            else {
                float y = each.held() ? 2.35f : 0.5f + 0.15f * sin(t * 0.3);
                coal.at(each.x(), y, each.z()).rotY(t * 0.15);
                if (t % 3 == 0) f.particle("FLAME", each.x(), y + 0.2f, each.z(), 3, 0.12f);
                if (!each.held() && t % 8 == 0) f.particle("CAMPFIRE_COSY_SMOKE", each.x(), 0.8f, each.z(), 1, 0.05f);
            }
        }

        for (int b = 0; b < beams; b++) {
            float a = angle(b, Math.max(t, stage.warn()));
            Frame.State ray = f.bone(shine[b]).at(0, -1.5f * (1 - smooth((t - stage.warn() + 16) / 16f)), LZ).rotY(a);
            if (succeeded()) ray.hide();
            else if (t >= stage.warn() && t % 2 == 0) {
                for (float r = 3; r < 14; r += 2.2f) f.dust(0x9FE8FF, sin(a) * r, 0.4f, LZ + cos(a) * r, 1, 0.1f, 1.5f);
            }
        }

        for (int i = 0; i < waves.length; i++) {
            Frame.State wave = f.bone(waves[i]);
            wave.hide();
        }
        int shown = 0;
        for (float[] spray : sprays) {
            int left = (int) spray[2] - t;
            if (left < -5 || left > 24 || succeeded() || shown >= waves.length) continue;
            Frame.State wave = f.bone(waves[shown++]);
            wave.visible = true;
            float u = 1 - clamp01(left / 24f);
            wave.at(spray[0] * u, 7 * (1 - u * u) + 0.4f, spray[1] * u + LZ * (1 - u)).rotY(t * 0.3);
            if (left == 0) {
                shatter(f, spray[0], 0.4f, spray[1]);
                f.particle("SPLASH", spray[0], 0.4f, spray[1], 40, 0.9f);
                f.sound("entity.generic.splash", spray[0], 1, spray[1], 2f, 0.7f);
                chill(f, 2, spray[0], spray[1], 2);
            }
        }
        if (t == 2) f.sound("block.conduit.ambient", 0, 6, LZ, 4f, 0.5f);
        if (t % 40 == 10 && !succeeded()) f.sound("block.bell.resonate", 0, 7, LZ, 3f, 0.5f);
        if (t % 8 == 0) frost(f, 0, 6, LZ, 8, 2.5f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        Tasks.Carry ember = current();
        return ember == null ? Coach.NONE : ember.coach(me, "Take the ember", "Bring it to the door");
    }
}
