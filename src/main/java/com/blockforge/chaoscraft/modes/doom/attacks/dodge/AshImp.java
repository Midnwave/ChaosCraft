package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A small, quick devil. It blinks behind you and stabs, spins its breath high then low, throws bombs
 * that burst in a cross, so only the corners are safe, and scatters spiralling embers.
 */
public class AshImp extends DoomBoss {
    private static final float ARM = 9.5f;

    private final Bone[] bombs = new Bone[3];
    private final Bone[] crosses = new Bone[3];
    private final Bone[] embers = new Bone[12];
    private Bone high, low;

    @Override
    public String model() {
        return "hp3_imp";
    }

    @Override
    protected float bulk() {
        return 1.1f;
    }

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    protected int[] rings() {
        return new int[]{1, 0};
    }

    @Override
    protected String[] kinds() {
        return new String[]{"stab", "breath", "bombs", "embers"};
    }

    @Override
    protected float[] timing(String kind) {
        return switch (kind) {
            case "stab" -> new float[]{0.6f, 0.85f, 2.2f};
            case "breath" -> new float[]{0.7f, 0.5f, 3.8f};
            case "bombs" -> new float[]{0.7f, 1.55f, 2.8f};
            default -> new float[]{0.7f, 0.6f, 3.0f};
        };
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < bombs.length; i++) {
            Bone bomb = bone();
            Kit.ball(bomb, "carved_pumpkin", 0.6f, 0);
            bomb.add(Kit.block("jack_o_lantern", 0, 0, 0, 0.95f, 0.95f, 0.95f));
            bomb.add(Kit.block("dark_oak_fence", 0, 0.75f, 0, 0.5f, 0.5f, 0.5f));
            bombs[i] = bomb;
            Bone cross = bone();
            for (int k = -4; k <= 4; k++) {
                if (k == 0) continue;
                cross.add(Kit.block("orange_concrete", 0, 0.07f, k * 2.1f, 0.3f, 0.1f, 1.4f));
                cross.add(Kit.block("orange_concrete", k * 2.1f, 0.07f, 0, 1.4f, 0.1f, 0.3f));
            }
            crosses[i] = cross;
        }
        high = arm("purple_stained_glass", "crying_obsidian", 2.05f);
        low = arm("orange_stained_glass", "magma_block", 0.28f);
        for (int i = 0; i < embers.length; i++) {
            embers[i] = bone();
            embers[i].add(Kit.block("shroomlight", 0, 1, 0, 0.7f, 0.7f, 0.7f).rotY(0.78).rotX(0.78));
            embers[i].add(Kit.block("orange_stained_glass", 0, 1, 0, 1.0f, 1.0f, 1.0f).rotY(i));
        }
    }

    private Bone arm(String body, String core, float y) {
        Bone arm = bone();
        for (int i = 0; i < 8; i++) {
            float d = 1.9f + i;
            for (int side = -1; side <= 1; side += 2) {
                arm.add(Kit.block(body, 0, y, side * d, 0.55f, 0.45f, 1.02f));
                if (i % 2 == 0) arm.add(Kit.block(core, 0, y, side * d, 0.3f, 0.3f, 0.3f).rotZ(i).rotY(0.78));
            }
        }
        return arm;
    }

    @Override
    protected void commit(Act act) {
        if (act.kind.equals("stab")) {
            // Four blocks behind where its target is looking
            float fx = stage.target.facing.x, fz = stage.target.facing.z;
            float far = Math.max(0.1f, (float) Math.hypot(fx, fz));
            act.stand = inside(act.aim[0] - fx / far * 4.5f, act.aim[1] - fz / far * 4.5f, 0.5f);
            act.yaw = Kit.angle(act.aim[0] - act.stand[0], act.aim[1] - act.stand[1]);
            x = act.stand[0];
            z = act.stand[1];
        }
        if (act.kind.equals("bombs")) {
            act.spots = new float[3][];
            act.spots[0] = act.aim;
            double a = stage.random.nextDouble() * Kit.TAU;
            for (int i = 1; i < 3; i++) {
                act.spots[i] = inside(act.aim[0] + sin(a + i * 2.4) * 4.5f, act.aim[1] + cos(a + i * 2.4) * 4.5f, 1);
            }
        }
    }

    private int bursts(Act act, int i) {
        return when(act, 1.55f) + i * Math.max(9, seconds(0.55f));
    }

    /** Which way a bomb's cross lies: square on, or cornerwise. */
    private float turn(Act act, int i) {
        return (i + act.variant) % 2 == 0 ? 0 : Kit.PI / 4;
    }

    private float spin(Act act, int t, boolean up) {
        float way = act.variant == 0 ? 1 : -1;
        if (!up) way = -way;
        float rate = Math.min(0.07f, 0.05f * speed);
        return act.yaw - way * 1.5f + way * rate * Math.max(0, t - when(act, up ? 0.5f : 2.3f));
    }

    private float[] ember(Act act, int i, int t) {
        int wave = i / 6;
        int from = when(act, 0.6f) + wave * seconds(1.0f);
        if (t < from) return null;
        float far = 1.5f + (t - from) * 0.24f * speed;
        float way = act.variant == 0 ? 1 : -1;
        double a = act.yaw + wave * Kit.PI / 6 + (i % 6) * Kit.PI / 3 + way * (t - from) * 0.035 * speed;
        return far > 11 ? null : new float[]{act.stand[0] + sin(a) * far, act.stand[1] + cos(a) * far};
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        float[] at = act.stand;
        switch (act.kind) {
            case "stab" -> {
                int thrust = when(act, 0.85f);
                if (t >= thrust && t < thrust + 3) hits.add(Kit.lane(at[0], at[1], act.yaw, 0, 10, 2.0f * size, 0, 3));
                float ring = 1.6f + (t - thrust - 14) * 0.42f;
                if (t >= thrust + 14 && ring <= 9) hits.add(new Hit.Ring(at[0], at[1], ring, 0.6f, 0, 0.55f));
            }
            case "breath" -> {
                for (int i = 0; i < 2; i++) {
                    boolean up = i == 0;
                    if (t < when(act, up ? 0.5f : 2.3f) || t >= when(act, up ? 1.9f : 3.6f)) continue;
                    float a = spin(act, t, up);
                    float bottom = up ? 1.6f : 0, top = up ? 2.5f : 0.55f;
                    hits.add(Kit.lane(at[0], at[1], a, 1.6f, ARM, 0.6f, bottom, top));
                    hits.add(Kit.lane(at[0], at[1], a + Kit.PI, 1.6f, ARM, 0.6f, bottom, top));
                }
            }
            case "bombs" -> {
                for (int i = 0; i < 3; i++) {
                    if (t < bursts(act, i) || t >= bursts(act, i) + 3) continue;
                    float[] p = act.spots[i];
                    for (int arm = 0; arm < 2; arm++) {
                        hits.add(Kit.lane(p[0], p[1], turn(act, i) + arm * Kit.PI / 2, -9, 9, stage.option("cross-width") * size, 0, 3));
                    }
                }
            }
            default -> {
                for (int i = 0; i < embers.length; i++) {
                    float[] p = ember(act, i, t);
                    if (p != null) hits.add(new Hit.Circle(p[0], p[1], 0.6f * size, 0, 3));
                }
            }
        }
    }

    @Override
    protected void perform(Act act, int t, Frame f) {
        props(act, t, f);
        if (!act.set || act.kind.equals("fall")) return;
        float[] at = act.stand;
        if (act.kind.equals("stab") && t == act.commit) {
            // Gone in a puff and back again behind you
            burst(f, "LARGE_SMOKE", act.origin[0], 1.2f, act.origin[1], 30, 0.8f);
            burst(f, "LARGE_SMOKE", at[0], 1.2f, at[1], 30, 0.8f);
            sound(f, "entity.enderman.teleport", at[0], at[1], 3f, 0.6f);
            f.notice("It is behind you!", 0xFF8844);
        }
        if (t < act.go) return;
        if (t == act.go) {
            play(switch (act.kind) {
                case "stab", "bombs" -> "stab";
                default -> "firebreath";
            }, t);
        }
        switch (act.kind) {
            case "stab" -> {
                if (t == when(act, 0.85f)) {
                    sound(f, "item.trident.riptide_1", at[0], at[1], 3f, 0.8f);
                    for (float d = 1; d <= 9; d += 1) burst(f, "CRIT", at[0] + sin(act.yaw) * d, 1, at[1] + cos(act.yaw) * d, 6, 0.4f);
                }
            }
            case "breath" -> {
                if (t == when(act, 0.5f) || t == when(act, 2.3f)) {
                    boolean up = t == when(act, 0.5f);
                    sound(f, "entity.blaze.shoot", at[0], at[1], 3f, up ? 1.3f : 0.6f);
                    f.notice(up ? "Duck!" : "Now hop!", up ? 0xBB55FF : 0xFF8833);
                }
                yaw = spin(act, t, t < when(act, 2.1f));
            }
            case "bombs" -> {
                if (t == when(act, 0.6f)) sound(f, "entity.witch.throw", at[0], at[1], 3f, 0.7f);
            }
            default -> {
                if (t == when(act, 0.6f)) sound(f, "entity.blaze.shoot", at[0], at[1], 3f, 1.6f);
            }
        }
    }

    private void props(Act act, int t, Frame f) {
        for (int i = 0; i < 2; i++) {
            boolean up = i == 0;
            Frame.State arm = put(f, up ? high : low, act.set ? act.stand[0] : 0, 0, act.set ? act.stand[1] : 0);
            arm.hide();
            if (!act.set || !act.kind.equals("breath")) continue;
            int from = when(act, up ? 0.5f : 2.3f), to = when(act, up ? 1.9f : 3.6f);
            if (t < to && t > from - 14) {
                arm.visible = t >= from || t % 4 < 2;
                arm.rotY(spin(act, t, up));
            }
        }
        Act toss = recent("bombs", t, 0);
        for (int i = 0; i < bombs.length; i++) {
            Frame.State bomb = put(f, bombs[i], 0, 0, 0);
            Frame.State cross = put(f, crosses[i], 0, 0, 0);
            if (toss == null || t < when(toss, 0.6f) || t > bursts(toss, i)) {
                bomb.hide();
                cross.hide();
                continue;
            }
            float[] p = toss.spots[i];
            float u = clamp01((t - when(toss, 0.6f)) / (float) Math.max(1, seconds(0.5f)));
            bomb.pos.set(lerp(toss.stand[0], p[0], u), ground + lerp(2.5f, 0.6f, u) + sin(u * Math.PI) * 3,
                    lerp(toss.stand[1], p[1], u));
            bomb.rotY(t * 0.1).scale(t > bursts(toss, i) - 8 && t % 4 < 2 ? 1.35f : 1);
            cross.pos.set(p[0], ground, p[1]);
            cross.rotY(turn(toss, i));
            // Only the next to burst marks the floor
            if (u < 1 || i > 0 && t <= bursts(toss, i - 1)) cross.hide();
            if (t == bursts(toss, i)) {
                sound(f, "entity.generic.explode", p[0], p[1], 3f, 0.9f + i * 0.15f);
                for (int arm = 0; arm < 2; arm++) {
                    float a = turn(toss, i) + arm * Kit.PI / 2;
                    for (float d = -8; d <= 8; d += 2) burst(f, "FLAME", p[0] + sin(a) * d, 0.4f, p[1] + cos(a) * d, 5, 0.3f);
                }
            }
        }
        Act scatter = recent("embers", t, seconds(2));
        for (int i = 0; i < embers.length; i++) {
            Frame.State ember = put(f, embers[i], 0, 0, 0);
            float[] p = scatter == null ? null : ember(scatter, i, t);
            if (p == null) {
                ember.hide();
                continue;
            }
            ember.pos.set(p[0], ground, p[1]);
            ember.scale(size);
            if (t % 3 == 0) burst(f, "SMALL_FLAME", p[0], 1, p[1], 3, 0.2f);
        }
    }
}
