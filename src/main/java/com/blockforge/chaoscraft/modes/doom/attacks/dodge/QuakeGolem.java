package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A golem of cooled lava. It smashes one half of the ground in front of it at a time, breathes a torrent
 * you have to duck or hop, splits the floor in three lines and stamps out quake rings.
 */
public class QuakeGolem extends DoomBoss {
    private static final float WAVE = 0.42f;
    private static final float HALF = 8.5f;

    private final Bone[] rocks = new Bone[15];
    private Bone rightMark, leftMark, highFlame, lowFlame;

    @Override
    public String model() {
        return "mso_lavastone_golem";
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
        return new int[]{2, 0};
    }

    @Override
    protected String[] kinds() {
        return new String[]{"right", "left", "combo", "torrent", "fissure", "quake"};
    }

    @Override
    protected float[] timing(String kind) {
        return switch (kind) {
            case "right", "left" -> new float[]{1.0f, 0.4f, 1.2f};
            case "combo" -> new float[]{1.0f, 0.4f, 2.2f};
            case "torrent" -> new float[]{0.9f, 0.4f, 2.0f};
            case "fissure" -> new float[]{0.9f, 0.4f, 1.6f};
            default -> new float[]{0.9f, 0.4f, 2.2f};
        };
    }

    @Override
    protected float reach(String kind) {
        return kind.equals("torrent") ? 7 : 4.5f;
    }

    @Override
    protected void blocks() {
        rightMark = half(-1);
        leftMark = half(1);
        highFlame = torrent(2.0f);
        lowFlame = torrent(0.3f);
        for (int i = 0; i < rocks.length; i++) {
            Bone rock = bone();
            rock.add(Kit.block("basalt", 0, 0.7f, 0, 0.8f * size, 1.6f, 0.8f * size).rotY(i).rotZ(0.25));
            rock.add(Kit.block("magma_block", 0.3f, 0.35f, 0.2f, 0.8f * size, 0.8f, 0.8f * size).rotY(i * 0.7).rotX(0.4));
            rock.add(Kit.block("blackstone", -0.4f, 0.25f, -0.3f, 0.7f, 0.6f, 0.7f).rotY(i * 1.3));
            rocks[i] = rock;
        }
    }

    /** The edge of half a disc, on the side of the golem's forward given by the sign. */
    private Bone half(int side) {
        Bone mark = bone();
        for (int i = 0; i < 12; i++) {
            double a = side * Math.PI * (i + 0.5) / 12;
            mark.add(Kit.block("red_concrete", sin(a) * HALF, 0.08f, cos(a) * HALF, 2.1f, 0.14f, 0.3f).rotY(a));
        }
        for (int i = 0; i < 6; i++) {
            float d = 0.7f + i * 1.4f;
            mark.add(Kit.block("red_concrete", side * 0.2f, 0.08f, d, 0.25f, 0.14f, 1.1f));
            mark.add(Kit.block("red_concrete", side * 0.2f, 0.08f, -d, 0.25f, 0.14f, 1.1f));
        }
        return mark;
    }

    private Bone torrent(float y) {
        Bone flame = bone();
        for (int i = 0; i < 9; i++) {
            float d = 2.3f + i * 0.95f;
            float wide = 0.5f + i * 0.28f;
            flame.add(Kit.block("orange_stained_glass", 0, y, d, wide, 0.5f, 0.96f));
            flame.add(Kit.block(i % 2 == 0 ? "shroomlight" : "magma_block", (i % 3 - 1) * wide * 0.25f, y, d, 0.3f, 0.3f, 0.5f).rotZ(i));
        }
        return flame;
    }

    @Override
    protected void commit(Act act) {
        // Put the player well inside the half that is coming, not on its seam
        if (act.kind.equals("right") || act.kind.equals("combo")) act.yaw += 0.7f;
        if (act.kind.equals("left")) act.yaw -= 0.7f;
        act.spots = new float[][]{{stage.random.nextBoolean() ? 1 : -1}};
    }

    private Hit halfDisc(Act act, int side) {
        float from = side < 0 ? act.yaw - Kit.PI : act.yaw;
        return new Hit.Sector(act.stand[0], act.stand[1], 0, stage.option("fist-reach") * size, from, from + Kit.PI, 0, 3);
    }

    private float sweepAngle(Act act, int t) {
        float way = act.spots[0][0];
        float u = clamp01((t - when(act, 0.4f)) / (float) Math.max(1, when(act, 1.6f) - when(act, 0.4f)));
        return act.yaw - way * 1.1f + way * 2.2f * u;
    }

    private float[] rock(Act act, int line, int step) {
        return local(act.stand[0], act.stand[1], act.yaw + (line - 1) * 0.85f, 0, 2.8f + step * 2.0f);
    }

    private int erupts(Act act, int step) {
        return when(act, 0.4f) + step * 3;
    }

    private boolean window(int t, int from) {
        return t >= from && t < from + 3;
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        switch (act.kind) {
            case "right" -> {
                if (window(t, when(act, 0.4f))) hits.add(halfDisc(act, -1));
            }
            case "left" -> {
                if (window(t, when(act, 0.4f))) hits.add(halfDisc(act, 1));
            }
            case "combo" -> {
                if (window(t, when(act, 0.4f))) hits.add(halfDisc(act, -1));
                if (window(t, when(act, 1.45f))) hits.add(halfDisc(act, 1));
            }
            case "torrent" -> {
                if (t < when(act, 0.4f) || t >= when(act, 1.6f)) return;
                float a = sweepAngle(act, t);
                boolean up = act.variant == 0;
                hits.add(new Hit.Sector(act.stand[0], act.stand[1], 2, 11, a - 0.2f, a + 0.2f, up ? 1.6f : 0, up ? 2.5f : 0.55f));
            }
            case "fissure" -> {
                for (int line = 0; line < 3; line++) {
                    for (int step = 0; step < 5; step++) {
                        if (!window(t, erupts(act, step))) continue;
                        float[] p = rock(act, line, step);
                        hits.add(new Hit.Circle(p[0], p[1], 1.2f * size, 0, 3));
                    }
                }
            }
            default -> {
                for (int i = 0; i < 2; i++) {
                    int hit = when(act, 0.4f + i * 1.0f);
                    float ring = 2 + (t - hit) * WAVE;
                    if (t >= hit && ring <= 11) {
                        hits.add(new Hit.Ring(act.stand[0] + i * 0.001f, act.stand[1], ring, 0.6f, 0, 0.55f));
                    }
                }
            }
        }
    }

    @Override
    protected void perform(Act act, int t, Frame f) {
        float[] at = act.set ? act.stand : new float[]{x, z};
        float wide = stage.option("fist-reach") * size / HALF;
        Frame.State right = put(f, rightMark, at[0], 0, at[1]).rotY(act.yaw).scale(wide, 1, wide);
        Frame.State left = put(f, leftMark, at[0], 0, at[1]).rotY(act.yaw).scale(wide, 1, wide);
        Frame.State up = put(f, highFlame, at[0], 0, at[1]);
        Frame.State down = put(f, lowFlame, at[0], 0, at[1]);
        boolean first = act.set && t < when(act, 0.4f);
        boolean second = act.set && act.kind.equals("combo") && t >= when(act, 0.55f) && t < when(act, 1.45f);
        if (!(first && (act.kind.equals("right") || act.kind.equals("combo")))) right.hide();
        if (!(first && act.kind.equals("left") || second)) left.hide();
        up.hide();
        down.hide();
        if (act.set && act.kind.equals("torrent") && t < when(act, 1.6f)) {
            Frame.State flame = act.variant == 0 ? up : down;
            // It flickers where it will begin while the arms come forward
            flame.visible = t >= when(act, 0.4f) || t % 4 < 2;
            flame.rotY(sweepAngle(act, t));
            float a = sweepAngle(act, t);
            if (t >= when(act, 0.4f) && t % 2 == 0) {
                burst(f, "FLAME", at[0] + sin(a) * 6, act.variant == 0 ? 2.0f : 0.4f, at[1] + cos(a) * 6, 8, 0.6f);
            }
            if (t == act.commit) f.notice(act.variant == 0 ? "Duck the torrent!" : "Hop the torrent!", 0xFF8833);
        }
        rocks(t, f);
        if (!act.set || t < act.go || act.kind.equals("fall")) return;
        if (t == act.go) {
            play(switch (act.kind) {
                case "right", "combo", "quake" -> "smash_right";
                case "left", "fissure" -> "smash_left";
                default -> "fire_torrent";
            }, t);
        }
        if (t == act.go + seconds(1.0f) && (act.kind.equals("combo") || act.kind.equals("quake"))) play("smash_left", t);
        if (act.kind.equals("torrent")) {
            if (t == when(act, 0.4f)) sound(f, "entity.blaze.shoot", at[0], at[1], 4f, 0.5f);
            if (t % 6 == 0 && t < when(act, 1.6f)) sound(f, "block.fire.ambient", at[0], at[1], 4f, 0.7f);
            return;
        }
        boolean again = act.kind.equals("combo") && t == when(act, 1.45f) || act.kind.equals("quake") && t == when(act, 1.4f);
        if (t == when(act, 0.4f) || again) {
            float facing = act.yaw + (act.kind.equals("left") || again && act.kind.equals("combo") ? 1.57f
                    : act.kind.equals("right") || act.kind.equals("combo") ? -1.57f : 0);
            sound(f, "item.mace.smash_ground_heavy", at[0], at[1], 3f, 0.6f);
            sound(f, "entity.generic.explode", at[0], at[1], 2f, 0.7f);
            for (float d = 2; d <= 7; d += 1.7f) {
                burst(f, "EXPLOSION", at[0] + sin(facing) * d, 0.4f, at[1] + cos(facing) * d, 2, 1.2f);
                burst(f, "LAVA", at[0] + sin(facing) * d, 0.3f, at[1] + cos(facing) * d, 6, 1.4f);
            }
        }
    }

    private void rocks(int t, Frame f) {
        Act act = recent("fissure", t, 20);
        for (int i = 0; i < rocks.length; i++) {
            int line = i / 5, step = i % 5;
            Frame.State rock = put(f, rocks[i], 0, 0, 0);
            if (act == null || t < erupts(act, step) || t > erupts(act, step) + 24) {
                rock.hide();
                continue;
            }
            float[] p = rock(act, line, step);
            float up = clamp01((t - erupts(act, step) + 1) / 3f) * (1 - smooth((t - erupts(act, step) - 16) / 8f));
            rock.pos.set(p[0], ground - (1 - up) * 1.4f, p[1]);
            if (t == erupts(act, step)) {
                burst(f, "LAVA", p[0], 0.4f, p[1], 8, 0.5f);
                sound(f, "block.deepslate.break", p[0], p[1], 2f, 0.6f);
            }
        }
    }
}
