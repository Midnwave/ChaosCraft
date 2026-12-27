package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A raptor hatched in the vents. It pounces, pecks three ways in turn, kicks rings along the floor,
 * breathes a fan of fire and screeches up geysers in a checkerboard.
 */
public class MagmaRaptor extends DoomBoss {
    private static final float CELL = 3.6f;

    private final Bone[] geysers = new Bone[25];
    private final Bone[] pecks = new Bone[3];
    private Bone fan;

    @Override
    public String model() {
        return "volcanic_raptor_adult";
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
    protected int[] rings() {
        return new int[]{2, 0};
    }

    @Override
    protected String[] kinds() {
        return new String[]{"pounce", "peck", "kick", "fire", "call"};
    }

    @Override
    protected float[] timing(String kind) {
        return switch (kind) {
            case "pounce" -> new float[]{0.9f, 0.55f, 1.6f};
            case "peck" -> new float[]{0.9f, 0.55f, 3.1f};
            case "kick" -> new float[]{0.9f, 0.5f, 1.8f};
            case "fire" -> new float[]{1.0f, 0.65f, 2.6f};
            default -> new float[]{0.8f, 1.2f, 3.0f};
        };
    }

    @Override
    protected float reach(String kind) {
        return kind.equals("pounce") ? 8 : kind.equals("kick") ? 4 : 6;
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < pecks.length; i++) {
            Bone line = bone();
            for (int k = 0; k < 5; k++) {
                line.add(Kit.block("orange_concrete", 0, 0.07f, 1.8f + k * 1.9f, 0.25f, 0.1f, 1.2f));
                line.add(Kit.block("magma_block", -0.6f, 0.07f, 2.4f + k * 1.9f, 0.14f, 0.1f, 0.5f));
                line.add(Kit.block("magma_block", 0.6f, 0.07f, 2.4f + k * 1.9f, 0.14f, 0.1f, 0.5f));
            }
            pecks[i] = line;
        }
        fan = bone();
        for (int ray = -2; ray <= 2; ray++) {
            double a = ray * 0.22;
            for (int k = 0; k < 6; k++) {
                float d = 2 + k * 1.5f;
                fan.add(Kit.block((ray + k) % 2 == 0 ? "orange_stained_glass" : "red_stained_glass", sin(a) * d,
                        0.7f + (k % 3) * 0.25f, cos(a) * d, 0.3f + k * 0.08f, 0.4f + k * 0.1f, 1.1f).rotY(a));
            }
        }
        for (int i = 0; i < geysers.length; i++) {
            Bone jet = bone();
            jet.add(Kit.block("orange_stained_glass", 0, 1.4f, 0, 1.3f * size, 2.8f, 1.3f * size));
            jet.add(Kit.block("magma_block", 0, 0.3f, 0, 2.0f * size, 0.6f, 2.0f * size).rotY(0.78));
            jet.add(Kit.block("shroomlight", 0, 3.0f, 0, 0.8f, 0.5f, 0.8f).rotY(i));
            geysers[i] = jet;
        }
    }

    private float[] cell(Act act, int i) {
        return new float[]{act.aim[0] + (i % 5 - 2) * CELL, act.aim[1] + (i / 5 - 2) * CELL};
    }

    private boolean inYard(float[] p) {
        return Math.hypot(p[0], p[1]) <= yard() + 0.5;
    }

    /** When the cells of a colour erupt: the even ones first, the odd ones second. */
    private int erupts(Act act, int i) {
        return when(act, (i % 5 + i / 5) % 2 == 0 ? 1.2f : 2.2f);
    }

    private int stab(Act act, int i) {
        return when(act, 0.55f + i * 1.0f);
    }

    /** The two kicks, never so close that one cannot be landed before the next. */
    private int kicked(Act act, int i) {
        return when(act, 0.5f) + i * Math.max(16, seconds(0.7f));
    }

    private float aimed(Act act, int i) {
        // Where you are first, then either side of it
        float way = act.variant == 0 ? 1 : -1;
        return act.yaw + (i == 0 ? 0 : i == 1 ? 0.42f * way : -0.42f * way);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        float[] at = act.stand;
        switch (act.kind) {
            case "pounce" -> {
                int land = when(act, 0.55f);
                if (t >= land && t < land + 3) hits.add(new Hit.Circle(act.aim[0], act.aim[1], 3.4f * size, 0, 3));
                float ring = 3.6f * size + (t - land - 8) * 0.42f;
                if (t >= land + 8 && ring <= 10) hits.add(new Hit.Ring(act.aim[0], act.aim[1], ring, 0.6f, 0, 0.55f));
            }
            case "peck" -> {
                for (int i = 0; i < 3; i++) {
                    if (t >= stab(act, i) && t < stab(act, i) + 3) {
                        hits.add(Kit.lane(at[0], at[1], aimed(act, i), 0, 12, 1.5f * size, 0, 3));
                    }
                }
            }
            case "kick" -> {
                for (int i = 0; i < 2; i++) {
                    int kick = kicked(act, i);
                    float ring = 1.8f + (t - kick) * 0.45f;
                    if (t >= kick && ring <= 11) hits.add(new Hit.Ring(at[0] + i * 0.001f, at[1], ring, 0.6f, 0, 0.55f));
                }
            }
            case "fire" -> {
                if (t >= when(act, 0.65f) && t < when(act, 1.8f)) {
                    hits.add(new Hit.Sector(at[0], at[1], 1.5f, 11, act.yaw - 0.55f, act.yaw + 0.55f, 0, 3));
                }
            }
            default -> {
                for (int i = 0; i < 25; i++) {
                    float[] p = cell(act, i);
                    if (inYard(p) && t >= erupts(act, i) && t < erupts(act, i) + 3) {
                        hits.add(new Hit.Circle(p[0], p[1], stage.option("geyser-size"), 0, 3));
                    }
                }
            }
        }
    }

    @Override
    protected void perform(Act act, int t, Frame f) {
        props(act, t, f);
        if (!act.set || t < act.go || act.kind.equals("fall")) return;
        float[] at = act.stand;
        if (t == act.go) {
            play(switch (act.kind) {
                case "pounce" -> "claws";
                case "peck" -> "peck";
                case "kick" -> "kick";
                case "fire" -> "fire";
                default -> "call";
            }, t);
        }
        switch (act.kind) {
            case "pounce" -> {
                int land = when(act, 0.55f), lift = when(act, 0.15f);
                float u = clamp01((t - lift) / (float) Math.max(1, land - lift));
                x = lerp(at[0], act.aim[0], u);
                z = lerp(at[1], act.aim[1], u);
                height = sin(u * Math.PI) * 3.5f;
                if (t == lift) sound(f, "entity.phantom.swoop", at[0], at[1], 3f, 0.6f);
                if (t == land) {
                    sound(f, "entity.ravager.attack", x, z, 3f, 0.7f);
                    burst(f, "EXPLOSION", x, 0.4f, z, 8, 1.8f);
                    burst(f, "LAVA", x, 0.3f, z, 20, 2f);
                }
                if (t >= act.end - 1) {
                    act.stand[0] = act.aim[0];
                    act.stand[1] = act.aim[1];
                }
            }
            case "peck" -> {
                for (int i = 0; i < 3; i++) {
                    if (t == act.go + seconds(i)) play("peck", t);
                    if (t >= act.go + seconds(i) && t <= stab(act, i)) yaw = aimed(act, i);
                    if (t == stab(act, i)) {
                        float a = aimed(act, i);
                        sound(f, "entity.parrot.imitate.ravager", at[0], at[1], 3f, 0.7f + i * 0.15f);
                        for (float d = 2; d <= 11; d += 1.5f) burst(f, "CRIT", at[0] + sin(a) * d, 0.5f, at[1] + cos(a) * d, 6, 0.3f);
                    }
                }
            }
            case "kick" -> {
                if (t == kicked(act, 1) - seconds(0.5f)) play("kick", t);
                for (int i = 0; i < 2; i++) {
                    if (t == kicked(act, i)) sound(f, "entity.iron_golem.attack", at[0], at[1], 3f, 0.7f);
                }
            }
            case "fire" -> {
                if (t == when(act, 0.65f)) sound(f, "entity.blaze.shoot", at[0], at[1], 4f, 0.5f);
                if (t >= when(act, 0.65f) && t < when(act, 1.8f) && t % 2 == 0) {
                    double a = act.yaw + (stage.random.nextDouble() - 0.5);
                    burst(f, "FLAME", at[0] + sin(a) * 6, 1, at[1] + cos(a) * 6, 20, 1.6f);
                }
            }
            default -> {
                if (t == when(act, 0.3f)) sound(f, "entity.ghast.scream", at[0], at[1], 3f, 0.7f);
                if (t == when(act, 1.0f)) {
                    for (int i = -1; i <= 1; i += 2) {
                        float[] p = local(at[0], at[1], act.yaw, i * 2.5f, 1);
                        f.summon("vanilla:MAGMA_CUBE", p[0], ground + 1, p[1], 160);
                    }
                }
            }
        }
    }

    private void props(Act act, int t, Frame f) {
        for (int i = 0; i < pecks.length; i++) {
            Frame.State line = put(f, pecks[i], act.set ? act.stand[0] : 0, 0, act.set ? act.stand[1] : 0);
            // Each line shows from the moment the one before it has struck
            boolean shows = act.set && act.kind.equals("peck") && t < stab(act, i) && (i == 0 || t > stab(act, i - 1));
            if (shows) line.rotY(aimed(act, i));
            else line.hide();
        }
        Frame.State flames = put(f, fan, act.set ? act.stand[0] : 0, 0, act.set ? act.stand[1] : 0).rotY(act.yaw);
        if (!act.set || !act.kind.equals("fire") || t < when(act, 0.65f) || t >= when(act, 1.8f)) flames.hide();
        else flames.scale(1, 1 + sin(t * 1.3) * 0.2f, 1);

        Act call = recent("call", t, 10);
        for (int i = 0; i < geysers.length; i++) {
            Frame.State jet = put(f, geysers[i], 0, 0, 0);
            if (call == null) {
                jet.hide();
                continue;
            }
            float[] p = cell(call, i);
            int up = erupts(call, i);
            if (!inYard(p) || t < up || t >= up + 9) {
                jet.hide();
                if (inYard(p) && t > up - 14 && t < up && t % 4 == 0) burst(f, "SMOKE", p[0], 0.3f, p[1], 4, 0.7f);
                continue;
            }
            jet.pos.set(p[0], ground, p[1]);
            float wide = stage.option("geyser-size") / 1.7f;
            jet.scale(wide, Math.min(1, (t - up + 1) / 3f) * (1 - (t - up) / 12f), wide);
            if (t == up && i % 3 == 0) {
                sound(f, "block.lava.extinguish", p[0], p[1], 2f, 0.6f);
                burst(f, "LAVA", p[0], 1, p[1], 8, 0.6f);
            }
        }
    }
}
