package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The old ice cutters are still at work. Their great saw spins up at the edge of the lake and runs straight
 * through where you stand, leaving a slot of black water that takes a while to skin over.
 */
public class IceHarvest extends ZoneScript {
    private static final float YARD = 11;
    private static final int WIND = 24, SLOTS = 4;

    private int cuts, every, open;
    private float pace;
    /** from x, z, to x, z */
    private float[][] lines;
    private final Bone[] water = new Bone[SLOTS], edges = new Bone[SLOTS], blocks = new Bone[SLOTS];
    private Bone blade, carriage;
    private final Map<UUID, Integer> soaked = new HashMap<>();

    @Override
    protected void build() {
        cuts = Math.round(stage.option("cuts"));
        every = Math.max(36, Math.round(stage.option("cut-gap") / stage.speed()));
        open = Math.round(stage.option("open-ticks") / stage.speed());
        pace = 0.55f * stage.speed();
        lines = new float[cuts][];
        rail(Fence.circle(0, 0, YARD));
        blade = bone();
        ring(blade, "iron_block", 1.05f, 18, 0.45f, 0.14f, 0);
        disc(blade, "light_gray_concrete", 0.85f, 0.1f, 0, 4);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            box(blade, "netherite_block", sin(a) * 1.4f, 0, cos(a) * 1.4f, 0.22f, 0.12f, 0.45f).rotY(a + 0.5);
        }
        box(blade, "copper_block", 0, 0, 0, 0.4f, 0.3f, 0.4f);
        carriage = bone();
        beam(carriage, "spruce_log", -0.55f, 2.4f, -0.4f, -0.3f, 1.2f, 0, 0.2f);
        beam(carriage, "spruce_log", 0.55f, 2.4f, -0.4f, 0.3f, 1.2f, 0, 0.2f);
        box(carriage, "spruce_planks", 0, 2.5f, -0.4f, 1.5f, 0.25f, 0.8f);
        box(carriage, "iron_block", 0, 2.85f, -0.4f, 0.7f, 0.5f, 0.6f);
        for (int i = 0; i < SLOTS; i++) {
            water[i] = bone();
            bar(water[i], "blue_concrete", 1);
            edges[i] = bone();
            for (int side = -1; side <= 1; side += 2) box(edges[i], "snow_block", side * 0.72f, 0.06f, 0.5f, 0.16f, 0.12f, 1);
            blocks[i] = bone();
            box(blocks[i], "blue_ice", 0, 0, 0, 1.2f, 0.7f, 1.2f);
            box(blocks[i], "packed_ice", 0, 0.45f, 0, 1.0f, 0.2f, 1.0f);
        }
    }

    private int cutAt(int i) {
        return stage.warn() + i * every;
    }

    private int travel(int i) {
        float[] line = lines[i];
        return Math.max(1, (int) Math.ceil(length(line[2] - line[0], line[3] - line[1]) / pace));
    }

    /** A straight cut from rim to rim through the spot the coldest is heading for, starting at the far side. */
    private void aim(int i) {
        Actor prey = ColdKit.coldest(stage);
        float x = prey.pos.x + prey.velocity.x * 30, z = prey.pos.z + prey.velocity.z * 30;
        float out = length(x, z);
        if (out > YARD - 0.2f) {
            x *= (YARD - 0.2f) / out;
            z *= (YARD - 0.2f) / out;
        }
        // A cut that leaves them a way off it: never pen them in against water still open
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int tries = 0; tries < 16 && !wayOff(i, x, z, a); tries++) {
            a = (float) (stage.random.nextDouble() * Math.PI * 2);
        }
        float dx = sin(a), dz = cos(a);
        float mid = x * dx + z * dz;
        float half = (float) Math.sqrt(Math.max(0, mid * mid - (x * x + z * z) + YARD * YARD));
        float back = -mid - half, forth = -mid + half;
        // Start from whichever end is further away, so there is time to see it come
        float start = -back > forth ? back : forth, end = -back > forth ? forth : back;
        lines[i] = new float[]{x + dx * start, z + dz * start, x + dx * end, z + dz * end};
        replan();
    }

    /** Whether a step to one side or the other of a cut through (x, z) stays on the ice and out of the water. */
    private boolean wayOff(int i, float x, float z, float a) {
        for (int side = -1; side <= 1; side += 2) {
            float px = cos(a) * side, pz = -sin(a) * side;
            if (length(x + px * 2.4f, z + pz * 2.4f) > YARD - 0.4f) continue;
            boolean dry = true;
            for (int k = 0; k < i && dry; k++) {
                if (lines[k] == null || cutAt(i) >= cutAt(k) + WIND + travel(k) + open) continue;
                for (float step = 0.4f; step <= 2.4f && dry; step += 0.4f) {
                    float sx = x + px * step, sz = z + pz * step;
                    // Water only matters where the step would take them further into it
                    float there = fromLine(sx, sz, lines[k][0], lines[k][1], lines[k][2], lines[k][3]);
                    dry = there >= 1.0f || there >= fromLine(x, z, lines[k][0], lines[k][1], lines[k][2], lines[k][3]);
                }
            }
            if (dry) return true;
        }
        return false;
    }

    /** Where the blade of cut i is, t ticks after it was aimed. */
    private float[] blade(int i, int age) {
        float[] line = lines[i];
        float u = clamp01((age - WIND) / (float) travel(i));
        return new float[]{lerp(line[0], line[2], u), lerp(line[1], line[3], u)};
    }

    @Override
    public int duration() {
        return cutAt(cuts - 1) + WIND + (int) Math.ceil(2 * YARD / pace) + open + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < cuts; i++) {
            if (lines[i] == null) continue;
            int age = t - cutAt(i);
            if (age <= WIND) continue;
            int run = travel(i);
            float[] at = blade(i, age);
            if (age <= WIND + run) zones.add(new Hit.Circle(at[0], at[1], 1.2f, 0, 2.5f));
            if (age <= WIND + run + open) zones.add(new Hit.Lane(lines[i][0], lines[i][1], at[0], at[1], 1.1f, 0, 0.5f));
        }
        return zones;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < cuts; i++) if (t == cutAt(i)) aim(i);
        int saw = -1;
        for (int i = 0; i < cuts; i++) if (lines[i] != null && t - cutAt(i) <= WIND + travel(i)) saw = i;
        if (saw < 0) {
            f.bone(blade).hide();
            f.bone(carriage).hide();
        } else {
            int age = t - cutAt(saw);
            float[] line = lines[saw], at = blade(saw, age);
            float face = heading(line[2] - line[0], line[3] - line[1]);
            float drop = 1 - smooth(age / (float) WIND);
            f.bone(blade).at(at[0], 0.5f + drop * 2.5f, at[1]).rotY(t * 0.9);
            f.bone(carriage).at(at[0], drop * 2.5f, at[1]).rotY(face);
            if (age < WIND) {
                if (age % 4 == 0) {
                    f.warn(new Hit.Lane(line[0], line[1], line[2], line[3], 1.1f, 0, 0.5f), 0xFF4030);
                    f.sound("block.grindstone.use", at[0], 1, at[1], 3f, 0.6f + age / 30f);
                }
            } else if (t % 2 == 0) {
                f.particle("SPLASH", at[0], 0.4f, at[1], 20, 0.6f);
                f.particle("ITEM_SNOWBALL", at[0], 0.6f, at[1], 8, 0.5f);
                f.sound("block.grindstone.use", at[0], 1, at[1], 2.5f, 1.8f);
            }
        }
        for (int s = 0; s < SLOTS; s++) {
            f.bone(water[s]).hide();
            f.bone(edges[s]).hide();
            f.bone(blocks[s]).hide();
        }
        for (int i = 0; i < cuts; i++) {
            if (lines[i] == null) continue;
            int age = t - cutAt(i);
            int run = travel(i);
            if (age <= WIND || age > WIND + run + open) continue;
            int s = i % SLOTS;
            float[] line = lines[i], at = blade(i, age);
            // Skinning over in its last moments
            float thin = 1.1f * (1 - 0.5f * smooth((age - WIND - run - open + 12) / 12f));
            Frame.State slot = stretch(f, water[s], line[0], 0.05f, line[1], at[0], 0.05f, at[1]);
            slot.visible = true;
            slot.scale.x = thin;
            slot.scale.y = 0.08f;
            Frame.State edge = stretch(f, edges[s], line[0], 0, line[1], at[0], 0, at[1]);
            edge.visible = true;
            // The cut block bobs up behind the saw
            float mx = (line[0] + line[2]) / 2, mz = (line[1] + line[3]) / 2;
            if (length(at[0] - line[0], at[1] - line[1]) > length(mx - line[0], mz - line[1])) {
                Frame.State block = f.bone(blocks[s]);
                block.visible = true;
                block.at(mx, 0.1f + 0.15f * sin(t * 0.2 + i), mz).rotY(heading(line[2] - line[0], line[3] - line[1]))
                        .rotZ(sin(t * 0.13 + i) * 0.15f);
            }
            for (Actor actor : stage.actors) {
                // Wet once for each cut fallen into
                if (actor.air < 0.4f && fromLine(actor.pos.x, actor.pos.z, line[0], line[1], at[0], at[1]) < 0.8f
                        && !Integer.valueOf(i).equals(soaked.put(actor.id, i))) {
                    ColdKit.freeze(f, actor, 6);
                }
            }
        }
        if (t == 2) f.notice("The saw cuts through where you stand", 0x9FE8FF);
    }
}
