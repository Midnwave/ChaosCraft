package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The dragon of the last day. It rakes the ground with fire you hop, lunges then lashes its tail, calls
 * down meteors, curses whoever meets its eye and dives across the yard.
 */
public class CursedWyrm extends DoomBoss {
    private static final float WAVE = 0.42f;

    private final Bone[] stones = new Bone[4];
    private Bone breath, trail, eye;

    @Override
    public String model() {
        return "cursed_dragon";
    }

    @Override
    protected float bulk() {
        return 0.8f;
    }

    @Override
    protected float yard() {
        return 13;
    }

    @Override
    protected String standing() {
        return "waiting";
    }

    @Override
    protected String walking() {
        return "walkingmove";
    }

    @Override
    public String deathAnimation() {
        return "dying";
    }

    @Override
    protected int[] rings() {
        return new int[]{1, 0};
    }

    @Override
    protected String[] kinds() {
        return new String[]{"breath", "melee", "meteor", "curse", "dive"};
    }

    @Override
    protected float[] timing(String kind) {
        return switch (kind) {
            case "breath" -> new float[]{1.0f, 0.7f, 2.5f};
            case "melee" -> new float[]{1.0f, 0.65f, 2.5f};
            case "meteor" -> new float[]{0.8f, 1.0f, 3.5f};
            case "curse" -> new float[]{0.8f, 1.5f, 2.5f};
            default -> new float[]{0.8f, 0.8f, 2.8f};
        };
    }

    @Override
    protected float reach(String kind) {
        return switch (kind) {
            case "melee" -> 4;
            case "breath" -> 6;
            default -> 9;
        };
    }

    @Override
    protected void blocks() {
        breath = bone();
        for (int i = 0; i < 10; i++) {
            float d = 2.8f + i;
            float wide = 0.6f + i * 0.34f;
            breath.add(Kit.block(i % 2 == 0 ? "purple_stained_glass" : "magenta_stained_glass", 0, 0.28f, d, wide, 0.45f, 1.02f));
            breath.add(Kit.block("crying_obsidian", (i % 3 - 1) * wide * 0.3f, 0.3f, d, 0.3f, 0.4f, 0.4f).rotY(i).rotZ(0.6));
        }
        trail = bone();
        for (int i = 0; i < 20; i++) {
            float d = i + 0.5f;
            trail.add(Kit.block("magma_block", 0, 0.1f, d, 1.4f, 0.16f, 1.02f));
            trail.add(Kit.block(i % 2 == 0 ? "purple_stained_glass" : "soul_soil", (i % 3 - 1) * 0.4f, 0.3f, d, 0.35f, 0.3f, 0.35f).rotY(i));
        }
        eye = bone();
        eye.add(Kit.block("sea_lantern", 0, 0, 0, 2.2f, 1.1f, 0.2f).glow(0xAA22FF));
        eye.add(Kit.block("black_concrete", 0, 0, 0.14f, 0.35f, 1.0f, 0.1f));
        eye.add(Kit.block("purpur_block", 0, 0.75f, 0, 2.6f, 0.3f, 0.3f).rotZ(0.12));
        eye.add(Kit.block("purpur_block", 0, -0.75f, 0, 2.6f, 0.3f, 0.3f).rotZ(-0.12));
        for (int i = 0; i < stones.length; i++) {
            stones[i] = bone();
            Kit.ball(stones[i], "obsidian", 0.9f * size, 0);
            stones[i].add(Kit.block("crying_obsidian", 0, 0, 0, 1.4f, 1.4f, 1.4f).rotY(0.78).rotX(0.78));
            stones[i].add(Kit.block("purple_stained_glass", 0, 1.6f, 0, 0.5f, 1.8f, 0.5f));
        }
    }

    @Override
    protected void commit(Act act) {
        if (act.kind.equals("meteor")) {
            act.spots = new float[12][];
            double turn = stage.random.nextDouble() * Kit.TAU;
            for (int v = 0; v < 3; v++) {
                // One on the mark and three around it, turned a new way each volley
                for (int i = 0; i < 4; i++) {
                    double a = turn + v * 1.05 + i * Kit.TAU / 3;
                    float far = i == 0 ? 0 : 4.4f;
                    float cx = act.aim[0] + (v == 0 ? 0 : sin(turn + v * 2.4) * 2.5f);
                    float cz = act.aim[1] + (v == 0 ? 0 : cos(turn + v * 2.4) * 2.5f);
                    act.spots[v * 4 + i] = new float[]{cx + sin(a) * far, cz + cos(a) * far};
                }
            }
        }
        if (act.kind.equals("dive")) {
            float dx = act.aim[0] - act.stand[0], dz = act.aim[1] - act.stand[1];
            float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
            act.spots = new float[][]{inside(act.aim[0] + dx / far * 6, act.aim[1] + dz / far * 6, 1.5f)};
        }
    }

    private float rake(Act act, int t) {
        float way = act.variant * 2 - 1;
        float u = clamp01((t - when(act, 0.7f)) / (float) Math.max(1, seconds(1.3f)));
        return act.yaw - way * 1.1f + way * 2.2f * u;
    }

    private float[] soaring(Act act, int t) {
        float u = clamp01((t - when(act, 0.8f)) / (float) Math.max(1, seconds(1.2f)));
        return new float[]{lerp(act.stand[0], act.spots[0][0], u), lerp(act.stand[1], act.spots[0][1], u), u};
    }

    private int volley(Act act, int v) {
        return when(act, 1.0f + v * 0.75f);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        float[] at = act.stand;
        switch (act.kind) {
            case "breath" -> {
                if (t < when(act, 0.7f) || t >= when(act, 0.7f) + seconds(1.3f)) return;
                float a = rake(act, t);
                hits.add(new Hit.Sector(at[0], at[1], 2.5f, 12.5f, a - 0.18f, a + 0.18f, 0, 0.5f));
            }
            case "melee" -> {
                int lunge = when(act, 0.65f), tail = when(act, 1.3f);
                if (t >= lunge && t < lunge + 3) {
                    hits.add(new Hit.Sector(at[0], at[1], 0, 6.8f * size, act.yaw - 1.57f, act.yaw + 1.57f, 0, 3));
                }
                float ring = 2 + (t - tail) * WAVE;
                if (t >= tail && ring <= 11) hits.add(new Hit.Ring(at[0], at[1], ring, 0.6f, 0, 0.55f));
            }
            case "meteor" -> {
                for (int v = 0; v < 3; v++) {
                    if (t < volley(act, v) || t >= volley(act, v) + 2) continue;
                    for (int i = 0; i < 4; i++) {
                        float[] p = act.spots[v * 4 + i];
                        hits.add(new Hit.Circle(p[0], p[1], stage.option("meteor-size") * size, 0, 3));
                    }
                }
            }
            case "curse" -> {
                int roar = when(act, 1.5f);
                if (t >= roar && t < roar + 8) hits.add(new Hit.Stare(at[0], at[1], 0, 0, 40));
            }
            default -> {
                int from = when(act, 0.8f), land = from + seconds(1.2f);
                if (t >= from && t < land) {
                    float[] p = soaring(act, t);
                    hits.add(new Hit.Circle(p[0], p[1], 2.3f * size, 0, 3));
                }
                if (t >= land + 6 && t < land + seconds(1.6f)) {
                    hits.add(new Hit.Lane(at[0], at[1], act.spots[0][0], act.spots[0][1], 1.2f, 0, 0.5f));
                }
            }
        }
    }

    @Override
    protected void perform(Act act, int t, Frame f) {
        props(act, t, f);
        if (!act.set || act.kind.equals("fall")) return;
        // Its waiting pose plays once, so it is started again as it ends
        if (t < act.go) {
            if (t > act.commit && (t - act.commit) % Math.max(1, seconds(1.5f)) == 0) play("waiting", t);
            if (t == act.commit && act.kind.equals("curse")) f.notice("Look away from the dragon!", 0xBB55FF);
            return;
        }
        float[] at = act.stand;
        if (t == act.go) {
            play(switch (act.kind) {
                case "breath" -> "firebreath";
                case "melee" -> "meleehit";
                case "meteor" -> "meteorshower";
                case "curse" -> "curse";
                default -> "flyfire";
            }, t);
        }
        switch (act.kind) {
            case "breath" -> {
                if (t == when(act, 0.7f)) sound(f, "entity.ender_dragon.shoot", at[0], at[1], 4f, 0.6f);
                if (t > when(act, 0.7f) && t < when(act, 2.0f) && t % 2 == 0) {
                    float a = rake(act, t);
                    burst(f, "DRAGON_BREATH", at[0] + sin(a) * 7, 0.4f, at[1] + cos(a) * 7, 10, 1.2f);
                }
            }
            case "melee" -> {
                if (t == when(act, 0.65f)) {
                    sound(f, "entity.ender_dragon.growl", at[0], at[1], 3f, 0.8f);
                    burst(f, "SWEEP_ATTACK", at[0] + sin(act.yaw) * 3.5f, 0.8f, at[1] + cos(act.yaw) * 3.5f, 14, 2.5f);
                }
                if (t == when(act, 1.3f)) sound(f, "entity.ender_dragon.flap", at[0], at[1], 3f, 0.6f);
            }
            case "curse" -> {
                if (t == when(act, 1.5f)) {
                    sound(f, "entity.ender_dragon.growl", at[0], at[1], 4f, 0.5f);
                    sound(f, "entity.elder_guardian.curse", at[0], at[1], 2f, 0.7f);
                }
            }
            case "dive" -> {
                int from = when(act, 0.8f), land = from + seconds(1.2f);
                if (t == from) sound(f, "entity.ender_dragon.flap", at[0], at[1], 4f, 0.5f);
                float[] p = soaring(act, t);
                x = p[0];
                z = p[1];
                height = sin(p[2] * Math.PI) * 2.5f;
                if (t > from && t < land) {
                    burst(f, "DRAGON_BREATH", x, 0.5f, z, 12, 1.2f);
                    if (t % 3 == 0) sound(f, "entity.blaze.shoot", x, z, 3f, 0.5f);
                }
            }
            default -> {
            }
        }
    }

    private void props(Act act, int t, Frame f) {
        float[] at = act.set ? act.stand : new float[]{x, z};
        Frame.State fire = put(f, breath, at[0], 0, at[1]);
        fire.hide();
        if (act.set && act.kind.equals("breath") && t < when(act, 2.0f)) {
            fire.visible = t >= when(act, 0.7f) || t % 4 < 2;
            fire.rotY(rake(act, t));
        }
        Frame.State gaze = put(f, eye, at[0], 6.5f, at[1]).rotY(act.yaw);
        if (!act.set || !act.kind.equals("curse") || t >= when(act, 1.5f) + 10) gaze.hide();
        else gaze.scale(0.4f + clamp01((t - act.commit) / (float) Math.max(1, when(act, 1.5f) - act.commit)), 1, 1);

        Act dive = recent("dive", t, 20);
        Frame.State burnt = put(f, trail, 0, 0, 0);
        burnt.hide();
        if (dive != null && t >= when(dive, 0.8f) && t < when(dive, 0.8f) + seconds(2.8f)) {
            float dx = dive.spots[0][0] - dive.stand[0], dz = dive.spots[0][1] - dive.stand[1];
            float far = (float) Math.hypot(dx, dz);
            float[] p = soaring(dive, t);
            burnt.visible = true;
            burnt.pos.set(dive.stand[0], ground, dive.stand[1]);
            burnt.rotY(Kit.angle(dx, dz)).scale(1, 1, Math.max(0.05f, far * p[2] / 20f));
        }

        Act rain = recent("meteor", t, 0);
        int next = 0;
        while (rain != null && next < 2 && t >= volley(rain, next) + 2) next++;
        for (int i = 0; i < stones.length; i++) {
            Frame.State stone = put(f, stones[i], 0, 0, 0);
            if (rain == null || t >= volley(rain, next) + 2 || t < volley(rain, next) - 18) {
                stone.hide();
                continue;
            }
            float[] p = rain.spots[next * 4 + i];
            float u = clamp01((t - volley(rain, next) + 18) / 18f);
            stone.pos.set(p[0], ground + 0.8f + 16 * (1 - u * u), p[1]);
            stone.rotY(t * 0.3 + i).rotX(t * 0.2);
            if (t == volley(rain, next)) {
                sound(f, "entity.generic.explode", p[0], p[1], 2f, 0.8f);
                burst(f, "EXPLOSION", p[0], 0.5f, p[1], 6, 1f);
                burst(f, "REVERSE_PORTAL", p[0], 0.5f, p[1], 20, 1f);
            }
        }
    }
}
