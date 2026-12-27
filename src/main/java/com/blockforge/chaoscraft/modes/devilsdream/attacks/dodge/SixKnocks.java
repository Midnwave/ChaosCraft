package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Doors stand round you and knock one after another. Then they open in the same order, each licking a
 * tongue of hellfire straight across: where it knocked (low, high or the whole door) is where it burns.
 */
final class SixKnocks extends DreamScript {
    private static final int DOORS = 6;
    private static final float RADIUS = 8.5f;
    private static final int LOW = 0, HIGH = 1, FULL = 2;
    private static final int ROUNDS = 2;

    private record Knock(int door, int kind, int knockAt, int burstAt) {}

    private final Bone[] frames = new Bone[DOORS];
    private final Bone[] leaves = new Bone[DOORS];
    private final Bone[] tongues = new Bone[DOORS];
    private final Bone[] cores = new Bone[DOORS];
    private final Bone[] fists = new Bone[DOORS];
    private final List<Knock> knocks = new ArrayList<>();
    private float turned, width;
    private float[][] aims;
    private int end;

    @Override
    protected void build() {
        width = 2.3f * stage.size();
        turned = roll(0, TAU);
        for (int i = 0; i < DOORS; i++) {
            frames[i] = bone();
            Dream.doorFrame(frames[i], 2, 3.2f);
            leaves[i] = bone();
            Dream.doorLeaf(leaves[i], 2, 3.2f);
            tongues[i] = bar("magma_block", width * 0.8f, 1);
            cores[i] = bar("orange_stained_glass", width, 1.2f);
            fists[i] = bone();
            Dream.box(fists[i], "bone_block", 0, 0, 0, 0.55f, 0.45f, 0.3f);
            Dream.box(fists[i], "bone_block", 0, -0.35f, 0.1f, 0.22f, 0.45f, 0.18f);
        }
        int count = Math.round(stage.option("knocks"));
        int at = stage.warn();
        for (int round = 0; round < ROUNDS; round++) {
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < DOORS; i++) order.add(i);
            Collections.shuffle(order, stage.random);
            int knockStart = at - (round == 0 ? stage.warn() - 8 : 0);
            int knockStep = round == 0 ? Math.max(4, (stage.warn() - 8) / count) : ticks(9);
            int burst = knockStart + knockStep * count + ticks(12);
            burst = Math.max(burst, stage.warn() + 6);
            // Never so close together that a jump or a duck eats the time needed for the next step
            int gap = Math.max(19, ticks(19));
            for (int i = 0; i < count; i++) {
                int kind = stage.random.nextInt(3);
                knocks.add(new Knock(order.get(i), kind, knockStart + knockStep * i, burst + gap * i));
            }
            at = burst + gap * count + ticks(8) + rest();
        }
        end = at + 8;
        aims = new float[knocks.size()][];
        hold(Fence.circle(0, 0, 7));
    }

    private float angle(int door) {
        return turned + TAU * door / DOORS;
    }

    private int burnTicks(int kind) {
        return kind == HIGH ? 6 : 4;
    }

    @Override
    public int duration() {
        return end;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(2);
        for (int i = 0; i < knocks.size(); i++) {
            Knock knock = knocks.get(i);
            int into = t - knock.burstAt();
            if (aims[i] == null || into < 0 || into >= burnTicks(knock.kind())) continue;
            float[] from = polar(angle(knock.door()), RADIUS);
            float[] to = aims[i];
            float low = knock.kind() == HIGH ? 1.65f : 0;
            float high = knock.kind() == LOW ? 0.6f : 2.7f;
            hits.add(new Hit.Lane(from[0], from[1], to[0], to[1], width, low, high));
        }
        return hits;
    }

    /** Where a tongue from a door through the player would end, across the yard. */
    private float[] aim(int door) {
        float[] from = polar(angle(door), RADIUS);
        float dx = stage.target.pos.x - from[0];
        float dz = stage.target.pos.z - from[1];
        float length = (float) Math.max(0.001, Math.hypot(dx, dz));
        return new float[]{from[0] + dx / length * 2 * RADIUS, from[1] + dz / length * 2 * RADIUS};
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 10f);
        // Each door takes its aim a moment before it opens
        for (int i = 0; i < knocks.size(); i++) {
            if (aims[i] == null && t >= knocks.get(i).burstAt() - lead()) {
                aims[i] = aim(knocks.get(i).door());
                replan();
            }
        }
        for (int door = 0; door < DOORS; door++) {
            float a = angle(door);
            float[] at = polar(a, RADIUS);
            float open = 0;
            float[] to = null;
            Knock live = null;
            Knock knocking = null;
            for (int i = 0; i < knocks.size(); i++) {
                Knock knock = knocks.get(i);
                if (knock.door() != door) continue;
                int burst = t - knock.burstAt();
                if (burst >= -3 && burst < 20) {
                    open = Math.max(open, burst < 12 ? smooth((burst + 3) / 4f) : 1 - smooth((burst - 12) / 8f));
                }
                if (burst >= 0 && burst < burnTicks(knock.kind())) {
                    live = knock;
                    to = aims[i];
                }
                int rap = t - knock.knockAt();
                if (rap >= 0 && rap < 8) knocking = knock;
            }
            float shake = knocking != null && (t - knocking.knockAt()) % 4 < 2 ? 0.14f : 0;
            float sink = -4 * (1 - rise);
            // The door faces the middle of the yard
            float yaw = a;
            put(f, frames[door], at[0], sink, at[1]).rotY(yaw);
            float hx = at[0] - cos(yaw), hz = at[1] + sin(yaw);
            put(f, leaves[door], hx - sin(yaw) * shake, sink, hz - cos(yaw) * shake).rotY(yaw).rotY(open * 1.9);

            if (knocking == null) {
                hide(f, fists[door]);
            } else {
                float y = knocking.kind() == LOW ? 0.55f : knocking.kind() == HIGH ? 2.7f : 1.6f;
                float tap = (t - knocking.knockAt()) % 4 < 2 ? 0.75f : 0.4f;
                put(f, fists[door], at[0] - sin(a) * tap, y, at[1] - cos(a) * tap).rotY(yaw);
                if (t == knocking.knockAt()) {
                    float pitch = knocking.kind() == LOW ? 0.5f : knocking.kind() == HIGH ? 1.6f : 1f;
                    f.sound("block.note_block.basedrum", at[0], y, at[1], 3, pitch);
                    f.sound("block.wooden_door.close", at[0], y, at[1], 2, pitch);
                    f.particle("LARGE_SMOKE", at[0] - sin(a) * 0.5f, y, at[1] - cos(a) * 0.5f, 6, 0.2f);
                    if (knocking.kind() == FULL) f.particle("LARGE_SMOKE", at[0], 0.4f, at[1], 8, 0.5f);
                }
            }

            if (live == null || to == null) {
                hide(f, tongues[door], cores[door]);
                continue;
            }
            float y = live.kind() == LOW ? 0.3f : live.kind() == HIGH ? 2.15f : 1.3f;
            float tall = live.kind() == FULL ? 2.4f : 0.5f;
            span(f, tongues[door], at[0], at[1], to[0], to[1], y).scale(0.8f, tall * 0.7f, 2 * RADIUS);
            span(f, cores[door], at[0], at[1], to[0], to[1], y).scale(1, tall / 1.2f, 2 * RADIUS);
            if (t == live.burstAt()) {
                f.sound("block.wooden_door.open", at[0], 1, at[1], 3, 0.5f);
                f.sound("entity.ghast.shoot", at[0], 1, at[1], 2, 0.6f);
                for (int i = 0; i < 12; i++) {
                    float s = i / 11f;
                    f.particle("FLAME", lerp(at[0], to[0], s), y, lerp(at[1], to[1], s), 6, 0.45f);
                }
            }
        }
        if (t == 0) {
            f.sound("ambient.crimson_forest.mood", 0, 2, 0, 2, 0.6f);
            f.notice("Listen to the knocking...", 0xC0392B);
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
