package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Comets too big for one. A ward opens somewhere and drifts; every player must be inside it when the
 * comet lands, or it breaks and the blast takes the whole arena. Fissures race across on the way.
 */
public class CometWard extends DoomFree {
    private static final float YARD = 14;
    private static final int GAP = 34;

    private Bone rock, tail, ward;
    private float[][] wards;
    private int rounds;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        wards = new float[rounds][];
        rock = ball(bone(), "magma_block", 2.3f, 0, 0, 0);
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4, b = -1 + 2 * (i + 0.5) / 14;
            double r = Math.sqrt(1 - b * b);
            rock.add(block(i % 3 == 0 ? "shroomlight" : "blackstone", (float) (Math.cos(a) * r * 2.4), (float) b * 2.4f,
                    (float) (Math.sin(a) * r * 2.4), 1.3f, 1.3f, 1.3f).rotY(a).rotX(b));
        }
        tail = bone();
        for (int i = 0; i < 6; i++) {
            float size = 2.6f - i * 0.38f;
            tail.add(block(i < 3 ? "orange_stained_glass" : "red_stained_glass", 0, 3 + i * 1.7f, 0, size, 1.9f, size)
                    .rotY(i * 0.7));
        }
        ward = bone();
        for (int i = 0; i < 8; i++) {
            double a = TAU * i / 8;
            ward.add(block("white_stained_glass", sin(a), 0.9f, cos(a), 0.18f, 1.8f, 0.18f));
            ward.add(block("sea_lantern", sin(a), 1.9f, cos(a), 0.28f, 0.2f, 0.28f).glow(0x66FFCC));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int fall() {
        return Math.max(52, ticks(stage.option("fall-ticks")));
    }

    private int start(int k) {
        return stage.warn() + k * (fall() + ticks(GAP));
    }

    private int impact(int k) {
        return start(k) + fall();
    }

    @Override
    public int duration() {
        return impact(rounds - 1) + 30;
    }

    private float radius() {
        return stage.option("ward-radius") * stage.size();
    }

    /** Where ward k stands on a tick: {x, z}. */
    private float[] spot(int k, int t) {
        float[] w = wards[k];
        float gone = Math.max(0, Math.min(fall(), t - start(k))) * stage.option("drift") * stage.speed();
        return new float[]{w[0] + w[2] * gone, w[1] + w[3] * gone};
    }

    /** A new ward, a fair run from the players but not too far for any of them. */
    private void open(int k) {
        float cx = 0, cz = 0;
        int n = 0;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(0, 0) > 20) continue;
            cx += actor.pos.x;
            cz += actor.pos.z;
            n++;
        }
        cx /= Math.max(1, n);
        cz /= Math.max(1, n);
        float x = 0, z = 0;
        for (int tries = 0; tries < 80; tries++) {
            double a = stage.random.nextDouble() * TAU;
            float r = 5 + stage.random.nextFloat() * 3.5f;
            x = cx + sin(a) * r;
            z = cz + cos(a) * r;
            if (Math.hypot(x, z) <= 9 && stage.target.distanceXZ(x, z) >= radius() + 2) break;
        }
        // It drifts back toward the middle
        float length = (float) Math.hypot(x, z);
        wards[k] = new float[]{x, z, length < 0.5f ? 0 : -x / length, length < 0.5f ? 1 : -z / length};
    }

    /** The fissure that tears across during round k, or null. */
    private Hit fissure(int k, int t) {
        int since = t - start(k) - 14;
        float along = -15 + since * 0.45f * stage.speed();
        if (since < 0 || along > 15) return null;
        double a = k * 2.2;
        float s = sin(a), c = cos(a);
        return new Hit.Lane(s * along + c * 16, c * along - s * 16, s * along - c * 16, c * along + s * 16, 0.5f, 0, 0.7f);
    }

    private List<Hit> fissures(int t) {
        for (int k = 0; k < rounds; k++) {
            if (wards[k] == null || t < start(k) || t >= impact(k)) continue;
            Hit hit = fissure(k, t);
            return hit == null ? List.of() : List.of(hit);
        }
        return List.of();
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State comet = f.bone(rock).hide();
        Frame.State trail = f.bone(tail).hide();
        Frame.State shield = f.bone(ward).hide();
        for (int k = 0; k < rounds; k++) {
            if (t == start(k)) {
                open(k);
                f.sound("block.beacon.activate", wards[k][0], 1, wards[k][1], 3f, 1.5f);
                f.sound("entity.wither.spawn", 0, 8, 0, 1f, 1.6f);
                f.notice("Everyone into the ward!", 0x66FFCC);
            }
            int since = t - start(k);
            if (wards[k] == null || since < 0 || since >= fall() + 14) continue;
            float[] at = spot(k, t);
            float u = clamp01(since / (float) fall());
            if (since < fall()) {
                shield.visible = true;
                shield.at(at[0], 0, at[1]).scale(radius(), 1, radius()).rotY(t * 0.02);
                comet.visible = true;
                float y = 30 * (1 - u * u) + 2;
                comet.at((1 - u) * 6, y, (1 - u) * 9).rotX(t * 0.11).rotY(t * 0.07);
                trail.visible = true;
                trail.at((1 - u) * 6, y, (1 - u) * 9).rotY(t * 0.2);
                f.prop("core", "end_crystal", at[0], 0.4f, at[1], 0, 1);
                if (t % 3 == 0) {
                    halo(f, 0x66FFCC, at[0], at[1], radius(), 0.2f, Math.round(radius() * 12));
                    f.particle("FLAME", (1 - u) * 6, y + 2, (1 - u) * 9, 14, 1.4f);
                    f.particle("CAMPFIRE_COSY_SMOKE", (1 - u) * 6, y + 5, (1 - u) * 9, 3, 1f);
                }
                if (since % Math.max(4, (int) (14 * (1 - u))) == 0) {
                    f.sound("block.note_block.bell", at[0], 1, at[1], 2f, 0.7f + u);
                }
                Hit crack = fissure(k, t);
                if (crack instanceof Hit.Lane lane) {
                    f.hit(crack);
                    if (t % 2 == 0) {
                        for (float v = 0; v <= 1; v += 0.04f) {
                            float x = lane.x1() + (lane.x2() - lane.x1()) * v, z = lane.z1() + (lane.z2() - lane.z1()) * v;
                            if (Math.hypot(x, z) < YARD) f.particle("LAVA", x, 0.2f, z, 1, 0.2f);
                        }
                    }
                }
                Hit ahead = fissure(k, t + 16);
                if (ahead != null && t % 4 == 0) f.warn(ahead, 0xFF5522);
            }
            if (since == fall()) {
                boolean together = stage.actors.stream()
                        .allMatch(a -> a.distanceXZ(0, 0) > 20 || a.distanceXZ(at[0], at[1]) <= radius());
                if (!together) f.hit(new Hit.Circle(0, 0, YARD + 1, -1, 30));
                f.sound("entity.generic.explode", at[0], 3, at[1], 4f, 0.5f);
                f.sound(together ? "item.totem.use" : "entity.warden.sonic_boom", at[0], 1, at[1], 2f, 1f);
                f.particle("EXPLOSION_EMITTER", at[0], 3, at[1], 3, 1.5f);
                for (int i = 0; i < 16; i++) {
                    double a = TAU * i / 16;
                    f.particle(together ? "END_ROD" : "EXPLOSION", sin(a) * (together ? radius() : 9) + (together ? at[0] : 0),
                            1, cos(a) * (together ? radius() : 9) + (together ? at[1] : 0), 2, 0.3f);
                }
            }
        }
        if (t % 4 == 0) f.particle("ASH", 0, 5, 0, 40, 9);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int k = 0; k < rounds; k++) {
            if (wards[k] == null || t < start(k) || t >= impact(k)) continue;
            float[] at = spot(k, Math.min(impact(k), t + 6));
            Coach go = Coach.run(at[0], at[1], "Into the ward");
            return DoomParts.weave(t, me, go, this::fissures, leash(t));
        }
        return Coach.NONE;
    }
}
