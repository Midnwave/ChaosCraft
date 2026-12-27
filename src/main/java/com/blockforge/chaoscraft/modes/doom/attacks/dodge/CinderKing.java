package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The last king of the burning world. He charges down the yard and is left reeling, throws three quick
 * punches to three places, pounds three rings out of the floor and whirls his crown of stones.
 */
public class CinderKing extends DoomBoss {
    private static final float ARC = 8;

    private final Bone[] cubes = new Bone[7];
    private Bone rightMark, leftMark, lane, shock;

    @Override
    public String model() {
        return "golem_king";
    }

    @Override
    protected float bulk() {
        return 1.15f;
    }

    @Override
    protected float yard() {
        return 12;
    }

    @Override
    protected String walking() {
        return "walk";
    }

    @Override
    protected int[] rings() {
        return new int[]{3, 0};
    }

    @Override
    protected String[] kinds() {
        return new String[]{"charge", "punches", "pound", "cubes"};
    }

    @Override
    protected float[] timing(String kind) {
        return switch (kind) {
            case "charge" -> new float[]{0.9f, 0.4f, 3.4f};
            case "punches" -> new float[]{0.9f, 0.25f, 3.0f};
            case "pound" -> new float[]{1.0f, 1.75f, 3.6f};
            default -> new float[]{0.8f, 0.6f, 3.6f};
        };
    }

    @Override
    protected float reach(String kind) {
        return kind.equals("charge") ? 8 : kind.equals("cubes") ? 6 : 4;
    }

    @Override
    protected void blocks() {
        rightMark = half(-1);
        leftMark = half(1);
        lane = bone();
        for (int i = 0; i < 9; i++) {
            float d = 1.5f + i * 1.7f;
            lane.add(Kit.block("yellow_concrete", -1.2f, 0.07f, d, 0.2f, 0.1f, 1.1f));
            lane.add(Kit.block("yellow_concrete", 1.2f, 0.07f, d, 0.2f, 0.1f, 1.1f));
            lane.add(Kit.block("red_concrete", 0, 0.06f, d + 0.4f, 0.8f, 0.08f, 0.2f));
        }
        shock = bone();
        for (int i = 0; i < 16; i++) {
            double a = Kit.TAU * i / 16;
            shock.add(Kit.block(i % 2 == 0 ? "gilded_blackstone" : "gold_block", sin(a) * 5.6f * size, 0.08f, cos(a) * 5.6f * size,
                    2.0f * size, 0.14f, 0.35f).rotY(a));
        }
        for (int i = 0; i < cubes.length; i++) {
            Bone cube = bone();
            cube.add(Kit.block("gilded_blackstone", 0, 1.1f, 0, 1.3f * size, 1.3f * size, 1.3f * size));
            cube.add(Kit.block("magma_block", 0, 1.1f, 0, 1.0f * size, 1.6f * size, 1.0f * size).rotY(0.78));
            cube.add(Kit.block("gold_block", 0, 2.0f, 0, 0.4f, 0.4f, 0.4f).rotY(i).rotX(0.78));
            cubes[i] = cube;
        }
    }

    private Bone half(int side) {
        Bone mark = bone();
        for (int i = 0; i < 12; i++) {
            double a = side * Math.PI * (i + 0.5) / 12;
            mark.add(Kit.block("orange_concrete", sin(a) * ARC, 0.08f, cos(a) * ARC, 2.0f, 0.14f, 0.3f).rotY(a));
        }
        for (int i = 0; i < 5; i++) mark.add(Kit.block("orange_concrete", side * 0.2f, 0.08f, 0.8f + i * 1.6f, 0.25f, 0.14f, 1.2f));
        return mark;
    }

    @Override
    protected void commit(Act act) {
        float way = Kit.angle(act.aim[0] - act.stand[0], act.aim[1] - act.stand[1]);
        // The first punch takes the half you stand well inside of
        if (act.kind.equals("punches")) act.yaw = way + 0.7f;
        if (act.kind.equals("charge")) {
            float far = 4;
            while (far < 22) {
                float[] p = local(act.stand[0], act.stand[1], way, 0, far + 1);
                if (Math.hypot(p[0], p[1]) > yard() - 2) break;
                far++;
            }
            act.spots = new float[][]{local(act.stand[0], act.stand[1], way, 0, far)};
        }
    }

    private int punch(Act act, int i) {
        return when(act, 0.25f + i);
    }

    private Hit halfDisc(Act act, int side) {
        float from = side < 0 ? act.yaw - Kit.PI : act.yaw;
        return new Hit.Sector(act.stand[0], act.stand[1], 0, ARC * size, from, from + Kit.PI, 0, 3);
    }

    private float[] dashed(Act act, int t) {
        float u = clamp01((t - when(act, 0.4f)) / (float) Math.max(1, seconds(0.7f)));
        return new float[]{lerp(act.stand[0], act.spots[0][0], u), lerp(act.stand[1], act.spots[0][1], u)};
    }

    private float[] stone(Act act, int i, int t) {
        int from = when(act, 0.6f);
        if (t < from || t >= from + seconds(2.6f)) return null;
        float way = act.variant == 0 ? 1 : -1;
        float u = (t - from) / (float) seconds(2.6f);
        // Out to the edge and back again, turning all the while
        float far = 2.4f + sin(u * Math.PI) * (stage.option("whirl-reach") - 2.4f);
        double a = act.yaw + i * Kit.TAU / cubes.length + way * (t - from) * 0.045 * speed;
        return new float[]{act.stand[0] + sin(a) * far, act.stand[1] + cos(a) * far};
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        float[] at = act.stand;
        switch (act.kind) {
            case "charge" -> {
                int from = when(act, 0.4f);
                if (t >= from && t < from + seconds(0.7f)) {
                    hits.add(new Hit.Lane(at[0], at[1], act.spots[0][0], act.spots[0][1], 3.8f * size, 0, 4));
                }
            }
            case "punches" -> {
                if (t >= punch(act, 0) && t < punch(act, 0) + 3) hits.add(halfDisc(act, -1));
                if (t >= punch(act, 1) && t < punch(act, 1) + 3) hits.add(halfDisc(act, 1));
                if (t >= punch(act, 2) && t < punch(act, 2) + 3) {
                    hits.add(Kit.lane(at[0], at[1], act.yaw - 0.7f, 0, 13, 2.8f * size, 0, 3));
                }
            }
            case "pound" -> {
                int slam = when(act, 1.75f);
                if (t >= slam && t < slam + 4) hits.add(new Hit.Circle(at[0], at[1], 5.6f * size, 0, 4));
                for (int i = 0; i < 3; i++) {
                    int from = slam + 8 + i * 17;
                    float ring = 5.8f * size + (t - from) * 0.4f;
                    if (t >= from && ring <= 13) hits.add(new Hit.Ring(at[0] + i * 0.001f, at[1], ring, 0.6f, 0, 0.55f));
                }
            }
            default -> {
                for (int i = 0; i < cubes.length; i++) {
                    float[] p = stone(act, i, t);
                    if (p != null) hits.add(new Hit.Circle(p[0], p[1], 0.85f * size, 0, 3));
                }
            }
        }
    }

    @Override
    protected void perform(Act act, int t, Frame f) {
        props(act, t, f);
        if (!act.set || t < act.go || act.kind.equals("fall")) return;
        float[] at = act.stand;
        switch (act.kind) {
            case "charge" -> {
                int from = when(act, 0.4f), stop = from + seconds(0.7f);
                if (t == act.go) play("punch_dash", t);
                if (t == from) sound(f, "entity.ravager.roar", at[0], at[1], 4f, 0.5f);
                float[] p = dashed(act, t);
                x = p[0];
                z = p[1];
                if (t >= from && t < stop) burst(f, "EXPLOSION", x, 0.4f, z, 4, 1.2f);
                if (t == stop) {
                    sound(f, "entity.generic.explode", x, z, 3f, 0.5f);
                    sound(f, "block.anvil.land", x, z, 2f, 0.5f);
                }
                if (t == act.go + seconds(1.5f)) {
                    play("stun", t);
                    f.notice("He is reeling: hit him!", 0x66FF66);
                }
                if (t >= act.go + seconds(1.5f) && t % 5 == 0) burst(f, "CRIT", x, 4.5f, z, 6, 0.6f);
                if (t >= act.end - 1) {
                    act.stand[0] = act.spots[0][0];
                    act.stand[1] = act.spots[0][1];
                }
            }
            case "punches" -> {
                for (int i = 0; i < 3; i++) {
                    if (t == act.go + seconds(i)) play(i == 0 ? "punch_1" : i == 1 ? "punch_2" : "punch_4", t);
                    if (t != punch(act, i)) continue;
                    float a = act.yaw + (i == 0 ? -1.57f : i == 1 ? 1.57f : -0.7f);
                    sound(f, "item.mace.smash_ground", at[0], at[1], 3f, 0.6f + i * 0.2f);
                    for (float d = 2; d <= 8; d += 1.5f) burst(f, "EXPLOSION", at[0] + sin(a) * d, 0.4f, at[1] + cos(a) * d, 2, 1f);
                }
            }
            case "pound" -> {
                if (t == act.go) play("punch_3", t);
                if (t == when(act, 1.75f)) {
                    sound(f, "item.mace.smash_ground_heavy", at[0], at[1], 4f, 0.4f);
                    sound(f, "entity.generic.explode", at[0], at[1], 4f, 0.4f);
                    burst(f, "EXPLOSION_EMITTER", at[0], 0.5f, at[1], 3, 2.5f);
                    burst(f, "LAVA", at[0], 0.4f, at[1], 40, 4f);
                }
            }
            default -> {
                if (t == act.go) play("cubes", t);
                if (t % 9 == 0 && t < when(act, 3.2f)) sound(f, "block.gilded_blackstone.break", at[0], at[1], 3f, 0.5f);
            }
        }
    }

    private void props(Act act, int t, Frame f) {
        float ax = act.set ? act.stand[0] : 0, az = act.set ? act.stand[1] : 0;
        Frame.State right = put(f, rightMark, ax, 0, az).rotY(act.yaw);
        Frame.State left = put(f, leftMark, ax, 0, az).rotY(act.yaw);
        Frame.State path = put(f, lane, ax, 0, az);
        Frame.State ring = put(f, shock, ax, 0, az);
        right.hide();
        left.hide();
        path.hide();
        ring.hide();
        if (act.set && act.kind.equals("punches")) {
            if (t < punch(act, 0)) right.visible = true;
            else if (t < punch(act, 1)) left.visible = true;
            else if (t < punch(act, 2)) {
                path.visible = true;
                path.rotY(act.yaw - 0.7f);
            }
        }
        if (act.set && act.kind.equals("charge") && t < when(act, 0.4f)) {
            path.visible = true;
            path.rotY(Kit.angle(act.spots[0][0] - ax, act.spots[0][1] - az)).scale(1.5f * size, 1, 1);
        }
        if (act.set && act.kind.equals("pound") && t < when(act, 1.75f)) {
            ring.visible = true;
            ring.rotY(t * 0.05);
        }
        Act whirl = recent("cubes", t, 0);
        for (int i = 0; i < cubes.length; i++) {
            Frame.State cube = put(f, cubes[i], 0, 0, 0);
            float[] p = whirl == null ? null : stone(whirl, i, t);
            if (p == null) {
                cube.hide();
                continue;
            }
            cube.pos.set(p[0], ground, p[1]);
            cube.rotY(t * 0.2 + i);
            if (t % 3 == 0) burst(f, "SMOKE", p[0], 0.5f, p[1], 3, 0.3f);
        }
    }
}
