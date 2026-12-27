package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A warlord looting the end of the world. Two-handed slashes, a leaping slam, shockwaves along the
 * floor, a high crescent followed by a low one, and a ring of pillars that closes with one way out.
 */
public class AshMarauder extends DoomBoss {
    private static final float ARC = 8.5f;

    private final Bone[] waves = new Bone[3];
    private final Bone[] pillars = new Bone[14];
    private Bone rightMark, leftMark, highArc, lowArc, landing;

    @Override
    public String model() {
        return "infernal_marauder";
    }

    @Override
    protected float bulk() {
        return 1.15f;
    }

    @Override
    protected float yard() {
        return 11;
    }

    @Override
    protected int[] rings() {
        return new int[]{1, 0};
    }

    @Override
    protected String[] kinds() {
        return new String[]{"slashes", "leap", "overhead", "crescent", "pillars"};
    }

    @Override
    protected float[] timing(String kind) {
        return switch (kind) {
            case "slashes" -> new float[]{1.0f, 0.9f, 3.2f};
            case "leap" -> new float[]{0.8f, 1.4f, 2.4f};
            case "overhead" -> new float[]{0.9f, 1.0f, 2.4f};
            case "crescent" -> new float[]{0.9f, 0.9f, 2.8f};
            default -> new float[]{0.7f, 0.8f, 3.2f};
        };
    }

    @Override
    protected float reach(String kind) {
        return kind.equals("leap") ? 9 : kind.equals("slashes") ? 4.5f : 6.5f;
    }

    @Override
    protected void blocks() {
        rightMark = half(-1);
        leftMark = half(1);
        highArc = arc("red_stained_glass", 2.05f, 0.6f, 1.3f, 20);
        lowArc = arc("redstone_block", 0.3f, 0.45f, 1.3f, 20);
        landing = bone();
        for (int i = 0; i < 14; i++) {
            double a = Kit.TAU * i / 14;
            landing.add(Kit.block("red_concrete", sin(a) * 3.9f * size, 0.07f, cos(a) * 3.9f * size, 1.3f * size, 0.1f, 0.25f).rotY(a));
        }
        for (int i = 0; i < waves.length; i++) {
            Bone wave = bone();
            wave.add(Kit.block("netherrack", 0, 0.28f, 0, 1.5f * size, 0.5f, 0.6f));
            wave.add(Kit.block("magma_block", -0.5f, 0.3f, -0.4f, 0.7f, 0.5f, 0.5f).rotY(0.6));
            wave.add(Kit.block("magma_block", 0.5f, 0.3f, -0.4f, 0.7f, 0.5f, 0.5f).rotY(-0.6));
            wave.add(Kit.block("orange_stained_glass", 0, 0.3f, -0.9f, 0.9f, 0.4f, 0.8f));
            waves[i] = wave;
        }
        for (int i = 0; i < pillars.length; i++) {
            Bone pillar = bone();
            pillar.add(Kit.block("polished_blackstone_bricks", 0, 0.9f, 0, 0.6f, 1.8f, 0.6f));
            pillar.add(Kit.block("orange_stained_glass", 0, 2.3f, 0, 0.45f, 1.0f, 0.45f).rotY(0.78));
            pillar.add(Kit.block("shroomlight", 0, 2.1f, 0, 0.28f, 0.28f, 0.28f).rotY(i));
            pillars[i] = pillar;
        }
    }

    private Bone half(int side) {
        Bone mark = bone();
        for (int i = 0; i < 12; i++) {
            double a = side * Math.PI * (i + 0.5) / 12;
            mark.add(Kit.block("red_concrete", sin(a) * ARC, 0.08f, cos(a) * ARC, 2.1f, 0.14f, 0.3f).rotY(a));
        }
        for (int i = 0; i < 5; i++) mark.add(Kit.block("red_concrete", side * 0.2f, 0.08f, 0.8f + i * 1.7f, 0.25f, 0.14f, 1.3f));
        return mark;
    }

    @Override
    protected void commit(Act act) {
        if (act.kind.equals("slashes")) act.yaw += act.variant == 0 ? 0.7f : -0.7f;
        if (act.kind.equals("pillars")) {
            // The way out is never off the edge of the yard
            double toward = Math.atan2(-act.aim[0], -act.aim[1]);
            act.spots = new float[][]{{(float) toward + stage.random.nextFloat() * 2.4f - 1.2f}};
        }
    }

    /** The side a slash takes: the right one first for one animation, the left for the other. */
    private int side(Act act, int i) {
        return (act.variant == 0) == (i == 0) ? -1 : 1;
    }

    private int slash(Act act, int i) {
        return when(act, 0.9f + i * 1.2f);
    }

    private float crescent(Act act, int i, int t) {
        int from = when(act, 0.9f) + i * 16;
        float out = 2 + (t - from) * 0.45f;
        return t >= from && out <= 11 ? out : -1;
    }

    /** Half the width of the way out of the pillars, in radians. */
    private float way() {
        return stage.option("pillar-gap") / 2;
    }

    private float[] wave(Act act, int i, int t) {
        int from = when(act, 1.0f);
        if (t < from) return null;
        float far = 2 + (t - from) * 0.55f * Math.min(1.2f, speed);
        return far > 12 ? null : local(act.stand[0], act.stand[1], act.yaw + (i - 1) * 0.6f, 0, far);
    }

    private float closing(Act act, int t) {
        int from = when(act, 0.8f);
        float out = 8 - (t - from) * 0.16f * speed;
        return t >= from && out >= 1.8f ? out : -1;
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        float[] at = act.stand;
        switch (act.kind) {
            case "slashes" -> {
                for (int i = 0; i < 2; i++) {
                    if (t < slash(act, i) || t >= slash(act, i) + 3) continue;
                    float from = side(act, i) < 0 ? act.yaw - Kit.PI : act.yaw;
                    hits.add(new Hit.Sector(at[0], at[1], 0, ARC * size, from, from + Kit.PI, 0, 3));
                }
            }
            case "leap" -> {
                int land = when(act, 1.4f);
                if (t >= land && t < land + 3) hits.add(new Hit.Circle(act.aim[0], act.aim[1], 3.9f * size, 0, 3));
                float ring = 4.1f * size + (t - land - 6) * 0.42f;
                if (t >= land + 6 && ring <= 11) hits.add(new Hit.Ring(act.aim[0], act.aim[1], ring, 0.6f, 0, 0.55f));
            }
            case "overhead" -> {
                for (int i = 0; i < 3; i++) {
                    float[] p = wave(act, i, t);
                    if (p != null) hits.add(new Hit.Circle(p[0], p[1], 1.0f * size, 0, 0.55f));
                }
            }
            case "crescent" -> {
                for (int i = 0; i < 2; i++) {
                    float out = crescent(act, i, t);
                    if (out < 0) continue;
                    hits.add(new Hit.Sector(at[0], at[1], out - 0.35f, out + 0.35f, act.yaw - 1.3f, act.yaw + 1.3f,
                            i == 0 ? 1.6f : 0, i == 0 ? 2.5f : 0.55f));
                }
            }
            default -> {
                float out = closing(act, t);
                if (out < 0) return;
                float gap = act.spots[0][0];
                hits.add(new Hit.Sector(act.aim[0], act.aim[1], out - 0.4f, out + 0.4f, gap + way(), gap + Kit.TAU - way(), 0, 3));
            }
        }
    }

    @Override
    protected void perform(Act act, int t, Frame f) {
        props(act, t, f);
        if (!act.set || act.kind.equals("fall")) return;
        if (t == act.commit && act.kind.equals("pillars")) f.notice("Find the way out!", 0xFF8833);
        if (t < act.go) return;
        float[] at = act.stand;
        if (t == act.go) {
            play(switch (act.kind) {
                case "slashes" -> act.variant == 0 ? "right_slash" : "left_slash";
                case "leap" -> "leap";
                case "overhead" -> "overhead";
                case "crescent" -> "double_slash";
                default -> "command";
            }, t);
        }
        switch (act.kind) {
            case "slashes" -> {
                // The second blow is the one that follows on from the first
                if (t == act.go + seconds(1.2f)) {
                    play(act.variant == 0 ? "right_slash_into_left_slash" : "left_slash_into_right_slash", t);
                }
                for (int i = 0; i < 2; i++) {
                    if (t != slash(act, i)) continue;
                    float a = act.yaw + side(act, i) * 1.57f;
                    sound(f, "entity.player.attack.sweep", at[0], at[1], 3f, 0.5f + i * 0.2f);
                    for (float d = 2; d <= 7; d += 1.6f) burst(f, "SWEEP_ATTACK", at[0] + sin(a) * d, 1, at[1] + cos(a) * d, 3, 1.2f);
                }
            }
            case "leap" -> {
                int land = when(act, 1.4f), lift = when(act, 0.6f);
                float u = clamp01((t - lift) / (float) Math.max(1, land - lift));
                x = lerp(at[0], act.aim[0], u);
                z = lerp(at[1], act.aim[1], u);
                height = sin(u * Math.PI) * 5;
                if (t == lift) sound(f, "entity.breeze.jump", at[0], at[1], 4f, 0.5f);
                if (t == land) {
                    sound(f, "item.mace.smash_ground_heavy", x, z, 4f, 0.6f);
                    burst(f, "EXPLOSION", x, 0.4f, z, 12, 2.2f);
                }
                if (t >= act.end - 1) {
                    act.stand[0] = act.aim[0];
                    act.stand[1] = act.aim[1];
                }
            }
            case "overhead" -> {
                if (t == when(act, 1.0f)) {
                    sound(f, "entity.generic.explode", at[0], at[1], 3f, 0.7f);
                    burst(f, "LAVA", at[0] + sin(act.yaw) * 2, 0.4f, at[1] + cos(act.yaw) * 2, 20, 1f);
                }
            }
            case "crescent" -> {
                for (int i = 0; i < 2; i++) {
                    if (t == when(act, 0.9f) + i * 16) sound(f, "item.trident.throw", at[0], at[1], 4f, i == 0 ? 0.5f : 1f);
                }
                if (t == when(act, 0.9f) + 8) play("double_slash", t - seconds(0.9f) + 8);
            }
            default -> {
                if (t == when(act, 0.8f)) sound(f, "item.goat_horn.sound_2", at[0], at[1], 3f, 0.6f);
                if (closing(act, t) > 0 && t % 8 == 0) sound(f, "block.fire.ambient", act.aim[0], act.aim[1], 3f, 0.8f);
            }
        }
    }

    private void props(Act act, int t, Frame f) {
        float ax = act.set ? act.stand[0] : 0, az = act.set ? act.stand[1] : 0;
        Frame.State right = put(f, rightMark, ax, 0, az).rotY(act.yaw);
        Frame.State left = put(f, leftMark, ax, 0, az).rotY(act.yaw);
        Frame.State up = put(f, highArc, ax, 0, az).rotY(act.yaw);
        Frame.State down = put(f, lowArc, ax, 0, az).rotY(act.yaw);
        Frame.State spot = put(f, landing, 0, 0, 0);
        right.hide();
        left.hide();
        up.hide();
        down.hide();
        spot.hide();
        if (act.set && act.kind.equals("slashes")) {
            int i = t < slash(act, 0) ? 0 : 1;
            if (t < slash(act, i)) (side(act, i) < 0 ? right : left).visible = true;
        }
        if (act.set && act.kind.equals("leap") && t < when(act, 1.4f)) {
            spot.visible = true;
            spot.pos.set(act.aim[0], ground, act.aim[1]);
            spot.rotY(t * 0.08);
        }
        Act arcs = recent("crescent", t, 20);
        for (int i = 0; arcs != null && i < 2; i++) {
            float out = crescent(arcs, i, t);
            if (out < 0) continue;
            Frame.State shown = i == 0 ? up : down;
            shown.visible = true;
            shown.pos.set(arcs.stand[0], ground, arcs.stand[1]);
            shown.rotY(arcs.yaw).scale(out, 1, out);
        }
        Act shocks = recent("overhead", t, 20);
        for (int i = 0; i < waves.length; i++) {
            Frame.State rock = put(f, waves[i], 0, 0, 0);
            float[] p = shocks == null ? null : wave(shocks, i, t);
            if (p == null) {
                rock.hide();
                continue;
            }
            rock.pos.set(p[0], ground, p[1]);
            rock.rotY(shocks.yaw + (i - 1) * 0.6f);
            if (t % 2 == 0) burst(f, "FLAME", p[0], 0.3f, p[1], 4, 0.4f);
        }
        float out = act.set && act.kind.equals("pillars") ? closing(act, t) : -1;
        boolean rising = act.set && act.kind.equals("pillars") && t < when(act, 0.8f);
        for (int i = 0; i < pillars.length; i++) {
            Frame.State pillar = put(f, pillars[i], 0, 0, 0);
            if (out < 0 && !rising) {
                pillar.hide();
                continue;
            }
            float a = act.spots[0][0] + way() + 0.05f + i * (Kit.TAU - 2 * way() - 0.1f) / (pillars.length - 1);
            float far = rising ? 8 : out;
            float grown = rising ? clamp01((t - act.commit) / 10f) : 1;
            pillar.pos.set(act.aim[0] + sin(a) * far, ground - (1 - grown) * 2.6f, act.aim[1] + cos(a) * far);
            pillar.rotY(a);
            if (!rising && t % 4 == i % 4) burst(f, "SMALL_FLAME", pillar.pos.x, 2.6f, pillar.pos.z, 3, 0.2f);
        }
    }
}
