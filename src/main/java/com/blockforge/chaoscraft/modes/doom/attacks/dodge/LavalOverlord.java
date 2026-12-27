package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The lord of the rising lava. It slams and jumps the floor, lobs magma that stays burning, bowls a
 * boulder at you, spins two arms of fire, dives on you and pounds out a low ring and a high one.
 */
public class LavalOverlord extends DoomBoss {
    private static final float WAVE = 0.42f;
    private static final float ARM = 11;

    private final Bone[] globs = new Bone[3];
    private final Bone[] pools = new Bone[3];
    private Bone boulder, lowArm, highArm, mark;

    @Override
    public String model() {
        return "mso_laval_lord";
    }

    @Override
    protected float bulk() {
        return 0.42f;
    }

    @Override
    protected int[] rings() {
        return new int[]{3, 2};
    }

    @Override
    protected float yard() {
        return 13;
    }

    @Override
    protected String[] kinds() {
        return new String[]{"slam", "yeet", "boulder", "tornado", "dive", "rampage"};
    }

    @Override
    protected float[] timing(String kind) {
        return switch (kind) {
            case "slam" -> new float[]{1.4f, 0.4f, 1.8f};
            case "yeet" -> new float[]{1.1f, 1.35f, 2.0f};
            case "boulder" -> new float[]{1.1f, 0.4f, 1.8f};
            case "tornado" -> new float[]{1.0f, 0.4f, 2.4f};
            case "dive" -> new float[]{0.8f, 1.0f, 1.9f};
            default -> new float[]{1.0f, 0.55f, 2.7f};
        };
    }

    @Override
    protected float reach(String kind) {
        return switch (kind) {
            case "slam" -> 4.5f;
            case "yeet", "boulder" -> 8;
            default -> 6;
        };
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < 3; i++) {
            globs[i] = bone();
            Kit.ball(globs[i], "magma_block", 0.8f, 0);
            globs[i].add(Kit.block("shroomlight", 0, 0, 0, 0.9f, 0.9f, 0.9f).rotY(0.78).rotX(0.78));
            Bone pool = bone();
            float s = size;
            pool.add(Kit.block("magma_block", 0, 0.08f, 0, 2.6f * s, 0.14f, 2.6f * s));
            pool.add(Kit.block("orange_stained_glass", 0, 0.14f, 0, 2.5f * s, 0.14f, 2.5f * s).rotY(Math.PI / 4));
            pool.add(Kit.block("shroomlight", 0.4f, 0.2f, -0.3f, 0.45f, 0.12f, 0.45f).rotY(i));
            pools[i] = pool;
        }
        boulder = bone();
        Kit.ball(boulder, "blackstone", 1.4f * size, 0);
        boulder.add(Kit.block("magma_block", 0, 0, 0, 2.2f * size, 2.2f * size, 2.2f * size).rotY(0.78).rotZ(0.78));
        boulder.add(Kit.block("basalt", 0, 0, 0, 0.8f, 3.1f * size, 0.8f).rotX(0.9));
        lowArm = arm("magma_block", "orange_stained_glass", 0.3f);
        highArm = arm("purple_stained_glass", "crying_obsidian", 2.05f);
        mark = bone();
        for (int k = 0; k < 14; k++) {
            double a = Kit.TAU * k / 14;
            mark.add(Kit.block("red_concrete", sin(a) * 4.3f * size, 0.06f, cos(a) * 4.3f * size, 1.5f * size, 0.1f, 0.24f).rotY(a));
        }
    }

    private Bone arm(String body, String glow, float y) {
        Bone arm = bone();
        for (int i = 0; i < 9; i++) {
            float d = 2.4f + i;
            arm.add(Kit.block(body, 0, y, d, 0.6f, 0.45f, 1.02f));
            if (i % 2 == 0) arm.add(Kit.block(glow, 0, y + 0.3f, d, 0.35f, 0.7f, 0.35f).rotY(i).rotZ(0.3));
        }
        return arm;
    }

    @Override
    protected void commit(Act act) {
        if (!act.kind.equals("yeet")) return;
        act.spots = new float[3][];
        act.spots[0] = act.aim;
        double a = stage.random.nextDouble() * Kit.TAU;
        for (int i = 1; i < 3; i++) {
            float far = 4 + stage.random.nextFloat() * 1.5f;
            act.spots[i] = inside(act.aim[0] + sin(a + i * 2.3) * far, act.aim[1] + cos(a + i * 2.3) * far, 1);
        }
    }

    /** How long a magma pool stays alight. */
    private int burning() {
        return seconds(stage.option("pool-seconds"));
    }

    private float[] slamAt(Act act) {
        float far = (float) Math.hypot(act.aim[0] - act.stand[0], act.aim[1] - act.stand[1]);
        float out = Math.max(3, Math.min(6, far));
        return local(act.stand[0], act.stand[1], act.yaw, 0, out);
    }

    private int lands(Act act, int i) {
        return when(act, 1.35f) + i * 5;
    }

    private float spin(Act act, int t) {
        float way = act.variant == 0 ? 1 : -1;
        float rate = Math.min(0.075f, 0.058f * speed);
        return act.yaw - way * 1.7f + way * rate * Math.max(0, Math.min(t, when(act, 2.0f)) - when(act, 0.4f));
    }

    private float[] rolled(Act act, int t) {
        float far = 2.5f + (t - when(act, 0.4f)) * Math.min(0.6f, 0.45f * speed);
        return local(act.stand[0], act.stand[1], act.yaw, 0, far);
    }

    /** How far out a pound's ring is, or a negative number before it. */
    private float pound(Act act, int i, int t) {
        int hit = when(act, 0.55f + i * 0.5f);
        return t < hit ? -1 : 2.4f + (t - hit) * WAVE;
    }

    private boolean high(Act act, int i) {
        return (i / 2 + act.variant) % 2 == 1;
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        float[] at = act.stand;
        switch (act.kind) {
            case "slam" -> {
                float[] c = slamAt(act);
                int hit = when(act, 0.4f);
                if (t >= hit && t < hit + 3) hits.add(new Hit.Circle(c[0], c[1], 4.2f * size, 0, 3));
                float ring = 4.2f * size + (t - hit - 6) * WAVE;
                if (t >= hit + 6 && ring <= 12) hits.add(new Hit.Ring(c[0], c[1], ring, 0.6f, 0, 0.55f));
            }
            case "yeet" -> {
                for (int i = 0; i < 3; i++) {
                    float[] spot = act.spots[i];
                    int land = lands(act, i);
                    if (t >= land && t < land + 3) hits.add(new Hit.Circle(spot[0], spot[1], 2.3f * size, 0, 3));
                    if (t >= land + 3 && t < land + burning()) {
                        hits.add(new Hit.Circle(spot[0], spot[1], 1.4f * size, 0, 0.5f));
                    }
                }
            }
            case "boulder" -> {
                if (t < when(act, 0.4f)) return;
                float[] p = rolled(act, t);
                if (Math.hypot(p[0], p[1]) <= yard() + 2) hits.add(new Hit.Circle(p[0], p[1], 1.55f * size, 0, 3));
            }
            case "tornado" -> {
                if (t < when(act, 0.4f) || t >= when(act, 2.0f)) return;
                hits.add(new Hit.Circle(at[0], at[1], 2.5f * size, 0, 4));
                float a = spin(act, t);
                hits.add(Kit.lane(at[0], at[1], a, 2.2f, ARM, 0.6f, 0, 0.55f));
                hits.add(Kit.lane(at[0], at[1], a + Kit.PI, 2.2f, ARM, 0.6f, 1.6f, 2.5f));
            }
            case "dive" -> {
                int hit = when(act, 1.0f);
                float[] c = act.aim;
                if (t >= hit && t < hit + 3) hits.add(new Hit.Circle(c[0], c[1], 4.3f * size, 0, 3));
                float ring = 4.3f * size + (t - hit - 6) * WAVE;
                if (t >= hit + 6 && ring <= 12) hits.add(new Hit.Ring(c[0], c[1], ring, 0.6f, 0, 0.55f));
            }
            default -> {
                if (t >= when(act, 0.55f) && t < when(act, 2.05f) + 4) hits.add(new Hit.Circle(at[0], at[1], 2.2f * size, 0, 3));
                // The second and fourth fists only crack the ground beside it
                for (int i = 1; i < 4; i += 2) {
                    int hit = when(act, 0.55f + i * 0.5f);
                    if (t >= hit && t < hit + 3) hits.add(new Hit.Circle(at[0], at[1], 4.6f * size, 0, 3));
                }
                for (int i = 0; i < 4; i += 2) {
                    float ring = pound(act, i, t);
                    if (ring < 0 || ring > 12) continue;
                    boolean up = high(act, i);
                    hits.add(new Hit.Ring(at[0] + i * 0.001f, at[1], ring, 0.6f, up ? 1.6f : 0, up ? 2.5f : 0.55f));
                }
            }
        }
    }

    @Override
    protected void perform(Act act, int t, Frame f) {
        if (act.set && t >= act.go) acting(act, t, f);
        Act yeet = recent("yeet", t, burning() + seconds(1));
        for (int i = 0; i < 3; i++) {
            Frame.State glob = put(f, globs[i], 0, 0, 0);
            Frame.State pool = put(f, pools[i], 0, 0, 0);
            if (yeet == null) {
                glob.hide();
                pool.hide();
                continue;
            }
            float[] spot = yeet.spots[i];
            int thrown = when(yeet, 0.45f), land = lands(yeet, i);
            float u = clamp01((t - thrown) / (float) Math.max(1, land - thrown));
            if (t < thrown || t >= land) {
                glob.hide();
            } else {
                glob.pos.set(lerp(yeet.stand[0], spot[0], u), ground + lerp(5, 0.5f, u) + sin(u * Math.PI) * 5,
                        lerp(yeet.stand[1], spot[1], u));
                glob.rotY(t * 0.3).rotX(t * 0.2);
                if (t % 3 == 0) burst(f, "FLAME", glob.pos.x, glob.pos.y - ground, glob.pos.z, 4, 0.3f);
            }
            pool.pos.set(spot[0], ground, spot[1]);
            if (t < land || t >= land + burning()) pool.hide();
            else if (t % 6 == 0) burst(f, "LAVA", spot[0], 0.3f, spot[1], 3, 0.8f);
            if (t == land) {
                sound(f, "entity.generic.explode", spot[0], spot[1], 2f, 1.1f);
                sound(f, "block.lava.pop", spot[0], spot[1], 3f, 0.6f);
                burst(f, "LAVA", spot[0], 0.5f, spot[1], 25, 1.4f);
            }
        }
        Act roll = recent("boulder", t, seconds(2));
        Frame.State rock = put(f, boulder, 0, 0, 0);
        rock.hide();
        if (roll != null && t >= when(roll, 0.4f)) {
            float[] p = rolled(roll, t);
            if (Math.hypot(p[0], p[1]) <= yard() + 2) {
                rock.visible = true;
                rock.pos.set(p[0], ground + 1.4f, p[1]);
                rock.rotY(roll.yaw).rotX(t * 0.45);
                if (t % 2 == 0) burst(f, "LARGE_SMOKE", p[0], 0.3f, p[1], 3, 0.6f);
                if (t % 6 == 0) sound(f, "block.basalt.break", p[0], p[1], 3f, 0.5f);
            }
        }
        boolean spinning = act.set && act.kind.equals("tornado") && t < when(act, 2.0f);
        Frame.State low = put(f, lowArm, act.set ? act.stand[0] : 0, 0, act.set ? act.stand[1] : 0);
        Frame.State up = put(f, highArm, act.set ? act.stand[0] : 0, 0, act.set ? act.stand[1] : 0);
        if (!spinning) {
            low.hide();
            up.hide();
        } else {
            float a = spin(act, t);
            low.rotY(a);
            up.rotY(a + Kit.PI);
            // They flicker while the boss is still winding up
            if (t < when(act, 0.4f) && t % 4 < 2) {
                low.hide();
                up.hide();
            }
            if (t % 2 == 0) {
                burst(f, "FLAME", act.stand[0] + sin(a) * 7, 0.5f, act.stand[1] + cos(a) * 7, 4, 0.8f);
                burst(f, "SOUL_FIRE_FLAME", act.stand[0] - sin(a) * 7, 2.2f, act.stand[1] - cos(a) * 7, 4, 0.8f);
            }
        }
        Frame.State circle = put(f, mark, 0, 0, 0);
        circle.hide();
        if (act.set && (act.kind.equals("slam") && t < when(act, 0.4f) || act.kind.equals("dive") && t < when(act, 1.0f))) {
            float[] c = act.kind.equals("slam") ? slamAt(act) : act.aim;
            circle.visible = true;
            circle.pos.set(c[0], ground, c[1]);
            circle.rotY(t * 0.08);
        }
    }

    private void acting(Act act, int t, Frame f) {
        float[] at = act.stand;
        String anim = switch (act.kind) {
            case "slam" -> "slam";
            case "yeet" -> "yeet_magma";
            case "boulder" -> "toss_boulder";
            case "tornado" -> "fire_tornado";
            case "dive" -> "swandive";
            default -> "rampage";
        };
        if (act.kind.equals("fall")) return;
        if (t == act.go) play(anim, t);
        switch (act.kind) {
            case "slam" -> {
                if (t == when(act, 0.4f)) {
                    float[] c = slamAt(act);
                    crash(f, c[0], c[1]);
                }
            }
            case "boulder" -> {
                if (t == when(act, 0.4f)) sound(f, "entity.iron_golem.attack", at[0], at[1], 3f, 0.5f);
            }
            case "tornado" -> {
                if (t == when(act, 0.4f)) sound(f, "item.firecharge.use", at[0], at[1], 4f, 0.5f);
                if (t % 7 == 0 && t < when(act, 2.0f)) sound(f, "entity.blaze.shoot", at[0], at[1], 2f, 0.6f);
            }
            case "dive" -> {
                int hit = when(act, 1.0f);
                float u = clamp01((t - when(act, 0.2f)) / (float) Math.max(1, hit - when(act, 0.2f)));
                x = lerp(at[0], act.aim[0], u);
                z = lerp(at[1], act.aim[1], u);
                height = sin(u * Math.PI) * 7;
                if (t == hit) crash(f, act.aim[0], act.aim[1]);
                // It stays where it landed
                if (t >= act.end - 1) {
                    act.stand[0] = act.aim[0];
                    act.stand[1] = act.aim[1];
                }
            }
            case "rampage" -> {
                for (int i = 0; i < 4; i++) {
                    if (t != when(act, 0.55f + i * 0.5f)) continue;
                    boolean up = high(act, i);
                    sound(f, "item.mace.smash_ground_heavy", at[0], at[1], 3f, up ? 1.3f : 0.6f);
                    burst(f, "EXPLOSION", at[0], 0.5f, at[1], 5, 1.5f);
                }
            }
            default -> {
            }
        }
    }

    private void crash(Frame f, float cx, float cz) {
        sound(f, "entity.generic.explode", cx, cz, 3f, 0.5f);
        sound(f, "item.mace.smash_ground_heavy", cx, cz, 3f, 0.7f);
        burst(f, "EXPLOSION_EMITTER", cx, 0.5f, cz, 1, 0);
        burst(f, "LAVA", cx, 0.5f, cz, 30, 3f);
    }
}
