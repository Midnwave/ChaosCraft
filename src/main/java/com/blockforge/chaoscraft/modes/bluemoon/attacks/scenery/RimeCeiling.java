package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A roof of ice hangs over you. Between its drops it sheds icicles, and then the whole of it comes
 * down to head height: get low and stay low until it lifts.
 */
final class RimeCeiling extends ZoneScript {
    private static final float HALF = 6f, REST = 7.5f, PRESSED = 1.86f;
    private static final int DOWN = 30;

    private final List<float[]> icicles = new ArrayList<>();
    private final Bone[] points = new Bone[5];
    private Bone roof, frame;
    private int[] drops, presses;
    private int count, made;

    @Override
    protected void build() {
        count = Math.round(stage.option("presses"));
        int total = Math.round(stage.option("icicles"));
        int spacing = Math.max(12, Math.round(17 / stage.speed()));
        drops = new int[total];
        presses = new int[count];
        int t = stage.warn() + 30, dropped = 0;
        for (int i = 0; i < count; i++) {
            int here = (total - dropped) / (count - i);
            for (int k = 0; k < here; k++, t += spacing) drops[dropped++] = t;
            t += Math.max(34, Math.round(40 / stage.speed()));
            presses[i] = t;
            t += DOWN + Math.max(30, Math.round(36 / stage.speed()));
        }
        roof = bone();
        for (int ix = 0; ix < 6; ix++) {
            for (int iz = 0; iz < 6; iz++) {
                String block = (ix + iz) % 3 == 0 ? "blue_ice" : "packed_ice";
                float thick = 0.55f + ((ix * 7 + iz * 3) % 3) * 0.2f;
                roof.add(box(block, -5.5f + ix * 2.2f, -0.3f + thick / 2, -5.5f + iz * 2.2f, 2.18f, thick, 2.18f));
            }
        }
        for (int k = 0; k < 10; k++) {
            float x = -4.5f + stage.random.nextFloat() * 9, z = -4.5f + stage.random.nextFloat() * 9;
            roof.add(box("light_blue_stained_glass", x, 0.8f, z, 0.45f, 0.9f, 0.45f).rotY(k));
        }
        frame = bone();
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                frame.add(box("calcite", sx * 7f, 0.4f, sz * 7f, 1.2f, 0.8f, 1.2f));
                frame.add(box("iron_chain", sx * 7f, 4.8f, sz * 7f, 0.9f, 8f, 0.9f));
                frame.add(box("calcite", sx * 7f, 9.2f, sz * 7f, 1f, 0.8f, 1f));
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            frame.add(box("calcite", 0, 9.2f, side * 7f, 13f, 0.5f, 0.5f));
            frame.add(box("calcite", side * 7f, 9.2f, 0, 0.5f, 0.5f, 13f));
        }
        for (int i = 0; i < points.length; i++) {
            points[i] = bone();
            points[i].add(box("packed_ice", 0, 1.3f, 0, 0.7f, 0.8f, 0.7f));
            points[i].add(box("blue_ice", 0, 0.65f, 0, 0.42f, 0.65f, 0.42f).rotY(0.6));
            points[i].add(box("light_blue_stained_glass", 0, 0.2f, 0, 0.18f, 0.45f, 0.18f).rotY(1.1));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    @Override
    public int duration() {
        return presses[count - 1] + DOWN + 40;
    }

    private boolean pressing(int t) {
        for (int press : presses) {
            if (t >= press && t < press + DOWN) return true;
        }
        return false;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (pressing(t)) hits.add(new Hit.Rect(0, 0, HALF + 1, HALF + 1, 0, 1.55f, 3.2f));
        for (float[] icicle : icicles) {
            if (t >= icicle[0] && t < icicle[0] + 3) hits.add(new Hit.Circle(icicle[1], icicle[2], 1.2f, 0, 3));
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return FROST;
    }

    /** How high the roof is: up, dropping in the last moments, down, and lifting again. */
    private float height(int t) {
        for (int press : presses) {
            if (t >= press - 7 && t < press) return lerp(REST, PRESSED, smooth((t - press + 7) / 7f));
            if (t >= press && t < press + DOWN) return PRESSED;
            if (t >= press + DOWN && t < press + DOWN + 16) return lerp(PRESSED, REST, smooth((t - press - DOWN) / 16f));
        }
        return REST;
    }

    @Override
    protected void show(int t, Frame f) {
        if (made < drops.length && t == drops[made] - 30) {
            float[] aim = {stage.target.pos.x, stage.target.pos.z};
            if (made % 2 == 1) {
                aim[0] += (stage.random.nextFloat() - 0.5f) * 4;
                aim[1] += (stage.random.nextFloat() - 0.5f) * 4;
            }
            icicles.add(new float[]{drops[made], clamp(aim[0], -HALF, HALF), clamp(aim[1], -HALF, HALF)});
            made++;
            replan();
            f.sound("block.pointed_dripstone.drip_water", aim[0], 6, aim[1], 4f, 0.6f);
        }
        float rise = smooth(t / 24f);
        float y = height(t) + 8 * (1 - rise);
        f.bone(frame).at(0, -9 * (1 - rise), 0);
        f.bone(roof).at(0, y, 0);
        int slot = 0;
        for (float[] icicle : icicles) {
            float left = icicle[0] - t;
            if (left < -5 || slot >= points.length) continue;
            float high = Math.max(0, left * 0.2f);
            f.bone(points[slot++]).at(icicle[1], high, icicle[2]);
            if (left > 0 && t % 5 == 0) dustRing(f, SILVER, icicle[1], 0.15f, icicle[2], 1.2f, 12);
            if (left == 0) burst(f, icicle[1], 0.3f, icicle[2], 1.5f);
        }
        for (int i = slot; i < points.length; i++) f.bone(points[i]).hide();
        for (int press : presses) {
            if (t == press - 30) {
                f.notice("The roof is coming. GET LOW", GOLD);
                f.sound("block.anvil.place", 0, 5, 0, 6f, 0.5f);
            }
            if (t >= press - 30 && t < press && t % 4 == 0) {
                dustRing(f, GOLD, 0, 1.55f, 0, 5, 30);
                Frostland.flurry(f, stage.random, 6, 20);
            }
            if (t == press) {
                f.sound("entity.generic.explode", 0, 2, 0, 5f, 0.5f);
                f.sound("block.glass.break", 0, 2, 0, 6f, 0.4f);
                for (int k = -5; k <= 5; k++) {
                    f.particle("SNOWFLAKE", k, 1.6f, -6, 6, 0.3f);
                    f.particle("SNOWFLAKE", k, 1.6f, 6, 6, 0.3f);
                    f.particle("SNOWFLAKE", -6, 1.6f, k, 6, 0.3f);
                    f.particle("SNOWFLAKE", 6, 1.6f, k, 6, 0.3f);
                }
            }
        }
        // Bats hang from the corners and ride it down
        for (int i = 0; i < 4; i++) {
            float x = i < 2 ? -6.6f : 6.6f, z = i % 2 == 0 ? -6.6f : 6.6f;
            f.prop("bat" + i, "mob:bat", x, y - 0.6f, z, heading(-x, -z), 1.6f);
        }
        if (t % 4 == 0) Frostland.flurry(f, stage.random, 7, 5);
        if (t == 2) f.sound("block.glass.place", 0, 8, 0, 8f, 0.5f);
    }
}
