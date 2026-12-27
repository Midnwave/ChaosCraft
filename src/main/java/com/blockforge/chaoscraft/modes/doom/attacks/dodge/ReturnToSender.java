package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A siege catapult hurls burning boulders at your head. Punch one as it reaches you and it flies
 * straight back; enough of them and the catapult is smashed. Miss, and it bursts where you stand.
 */
public class ReturnToSender extends DoomZones {
    private static final float YARD = 8.5f;
    private static final float ENGINE = 14;

    private Bone[] rocks;
    private Bone frame, arm, weight;
    private int count;
    private float[][] aims;
    private int[] punched;
    private int returned, destroyed = -1, now;

    @Override
    protected void build() {
        count = Math.round(stage.option("boulders"));
        aims = new float[count][];
        punched = new int[count];
        java.util.Arrays.fill(punched, -1);
        rocks = new Bone[3];
        for (int i = 0; i < rocks.length; i++) {
            rocks[i] = bone();
            Kit.add(rocks[i], Shapes.orb("netherrack", 0.75f));
            for (Part part : Shapes.orb("magma_block", 0.68f)) {
                part.rotY(0.6).rotX(0.5);
                rocks[i].add(part.ghost());
            }
        }
        frame = bone();
        for (float side : new float[]{-1.8f, 1.8f}) {
            frame.add(Kit.block("stripped_crimson_stem[axis=z]", side, 0.8f, 0, 0.5f, 0.5f, 5));
            frame.add(Kit.block("stripped_crimson_stem", side, 2.2f, 0.4f, 0.45f, 3, 0.45f));
            frame.add(Kit.block("stripped_crimson_stem", side, 1.7f, -1, 0.35f, 2.6f, 0.35f).rotX(0.6));
            for (float z : new float[]{-2, 2}) {
                frame.add(Kit.block("polished_blackstone", side * 1.2f, 0.7f, z, 0.35f, 1.4f, 1.4f));
                frame.add(Kit.block("polished_blackstone", side * 1.2f, 0.7f, z, 0.34f, 1.4f, 1.4f).rotX(Math.PI / 4));
                frame.add(Kit.block("iron_block", side * 1.3f, 0.7f, z, 0.3f, 0.35f, 0.35f));
            }
        }
        frame.add(Kit.block("iron_block", 0, 3.6f, 0.4f, 4.2f, 0.3f, 0.3f));
        arm = bone();
        arm.add(Kit.block("stripped_crimson_stem", 0, 2.2f, 0, 0.45f, 5.6f, 0.45f));
        arm.add(Kit.block("iron_block", 0, 4.8f, 0, 1.6f, 0.3f, 1.6f));
        for (float x : new float[]{-0.8f, 0.8f}) arm.add(Kit.block("iron_block", x, 5.1f, 0, 0.15f, 0.6f, 1.6f));
        weight = bone();
        weight.add(Kit.block("netherite_block", 0, -0.8f, 0, 1.5f, 1.3f, 1.5f));
        weight.add(Kit.block("iron_chain[axis=y]", 0, 0, 0, 0.5f, 0.7f, 0.5f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int launch(int i) {
        return Math.max(1, stage.warn() - 12) + i * ticks(34);
    }

    private int land(int i) {
        return launch(i) + ticks(36);
    }

    private float radius() {
        return 2.5f * stage.size();
    }

    private int needed() {
        return Math.round(stage.option("hits-to-break"));
    }

    @Override
    public int duration() {
        return land(count - 1) + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (aims[i] == null || punched[i] >= 0) continue;
            if (t >= land(i) && t < land(i) + 3) hits.add(new Hit.Circle(aims[i][0], aims[i][1], radius(), 0, 2.5f));
        }
        return hits;
    }

    /** Where a thrown boulder is on its way in. */
    private float[] flying(int i, float t) {
        float u = clamp01((t - launch(i)) / (float) (land(i) - launch(i)));
        return new float[]{lerp(0, aims[i][0], u), lerp(4.5f, 1.3f, u) + 8 * u * (1 - u), lerp(ENGINE - 2, aims[i][1], u)};
    }

    private boolean reachable(int i, int t) {
        return aims[i] != null && punched[i] < 0 && t >= land(i) - ticks(12) && t < land(i);
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(4));
        if (punched[i] >= 0) return;
        punched[i] = now;
        returned++;
        if (returned == needed()) destroyed = now + ticks(14);
        replan();
    }

    @Override
    protected void draw(int t, Frame f) {
        now = t + 1;
        float rise = smooth(t / 16f);
        float fallen = destroyed < 0 ? 0 : smooth((t - destroyed) / 10f);
        float swing = 0;
        boolean[] used = new boolean[rocks.length];
        for (int i = 0; i < count; i++) {
            if (t == launch(i) && (destroyed < 0 || t < destroyed)) {
                float x = stage.target.pos.x + stage.target.velocity.x * 3;
                float z = stage.target.pos.z + stage.target.velocity.z * 3;
                aims[i] = Kit.within(x, z, 0, 0, YARD - 0.5f);
                replan();
                sound(f, "item.crossbow.shoot", 0, ENGINE, 3f, 0.5f);
                sound(f, "item.firecharge.use", 0, ENGINE, 3f, 0.6f);
            }
            int since = t - launch(i);
            if (since >= -8 && since < 16 && (destroyed < 0 || t < destroyed)) {
                swing = since < 0 ? -0.2f * (since + 8) / 8f : since < 4 ? since / 4f * 1.5f : 1.5f * (1 - (since - 4) / 12f);
            }
            if (aims[i] == null) continue;
            float[] at = null;
            if (punched[i] >= 0) {
                float u = (t - punched[i]) / (float) ticks(14);
                if (u <= 1) {
                    float[] from = flying(i, punched[i]);
                    at = new float[]{lerp(from[0], 0, u), lerp(from[1], 3, u) + 3 * u * (1 - u), lerp(from[2], ENGINE, u)};
                } else if (t == punched[i] + ticks(14) + 1) {
                    burst(f, "EXPLOSION", 0, 3, ENGINE, 4, 1.2f);
                    sound(f, "entity.generic.explode", 0, ENGINE, 2.5f, 0.9f);
                }
            } else if (t >= launch(i) && t < land(i)) {
                at = flying(i, t);
                if (reachable(i, t)) f.target("rock" + i, at[0], at[1] + ground, at[2], 0.9f);
                if (t == land(i) - ticks(12)) sound(f, "block.note_block.bell", aims[i][0], aims[i][1], 2f, 1.4f);
            } else if (t == land(i)) {
                burst(f, "EXPLOSION", aims[i][0], 0.5f, aims[i][1], 6, 1.2f);
                burst(f, "LAVA", aims[i][0], 0.5f, aims[i][1], 25, 1.4f);
                sound(f, "entity.generic.explode", aims[i][0], aims[i][1], 3f, 0.6f);
            }
            if (at != null) {
                int slot = i % rocks.length;
                used[slot] = true;
                put(f, rocks[slot], at[0], at[1], at[2]).rotX(t * 0.4).rotZ(t * 0.25);
                burst(f, "FLAME", at[0], at[1], at[2], 3, 0.35f);
                if (reachable(i, t)) dust(f, 0x55FFFF, at[0], at[1], at[2], 5, 0.7f, 1.2f);
            }
        }
        for (int i = 0; i < rocks.length; i++) if (!used[i]) f.bone(rocks[i]).hide();

        float y = -5 * (1 - rise);
        put(f, frame, 0, y - fallen * 1.2f, ENGINE).rotZ(fallen * 0.35f);
        put(f, arm, 0, y + 3.2f * (1 - fallen) + 0.4f, ENGINE + 0.4f).rotX(1.0f - swing).rotZ(fallen * 1.4f);
        put(f, weight, 0, y + 3 - fallen * 2.4f, ENGINE + 2);
        if (t == 0) sound(f, "block.chain.place", 0, ENGINE, 3f, 0.5f);
        if (t == destroyed) {
            burst(f, "EXPLOSION_EMITTER", 0, 2, ENGINE, 3, 1.5f);
            sound(f, "block.anvil.destroy", 0, ENGINE, 3f, 0.5f);
            f.notice("The catapult is smashed!", 0x66FF66);
        }
        if (t == launch(0)) f.notice("Punch the boulder back!", 0xFFAA33);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < count; i++) {
            if (!reachable(i, t)) continue;
            float[] at = flying(i, t);
            if (me.distanceXZ(at[0], at[2]) <= 3.6f) {
                return new Coach(null, null, false, false, false, "Punch it back!").striking("rock" + i);
            }
            return Coach.run(aims[i][0], aims[i][1], "Meet the boulder");
        }
        return Coach.NONE;
    }
}
