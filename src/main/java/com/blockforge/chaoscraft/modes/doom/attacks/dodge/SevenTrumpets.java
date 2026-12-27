package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Seven trumpets hang around the sky. When one sounds you must be looking at it as the blast
 * lands, and they like to sound behind your back. Between them burning hail comes down.
 */
public class SevenTrumpets extends DoomZones {
    private static final float OUT = 12.5f;

    private final Bone[] trumpets = new Bone[7];
    private final Bone[] halos = new Bone[7];
    private Bone[] hail, marks;
    private int[] calls;
    private float[][][] spots;

    @Override
    protected void build() {
        int blows = Math.round(stage.option("blows"));
        calls = new int[blows];
        java.util.Arrays.fill(calls, -1);
        spots = new float[blows][][];
        for (int k = 0; k < 7; k++) {
            Bone trumpet = bone();
            trumpet.add(Kit.block("gold_block", 0, 0, -0.6f, 0.3f, 0.3f, 2.4f));
            trumpet.add(Kit.block("gold_block", 0, 0, 0.9f, 0.6f, 0.6f, 0.7f));
            trumpet.add(Kit.block("raw_gold_block", 0, 0, 1.5f, 1.2f, 1.2f, 0.55f));
            trumpet.add(Kit.block("gold_block", 0, 0, 1.95f, 2.0f, 0.3f, 0.4f));
            trumpet.add(Kit.block("gold_block", 0, 0, 1.95f, 0.3f, 2.0f, 0.4f));
            trumpet.add(Kit.block("gold_block", 0, 0, 1.95f, 1.6f, 1.6f, 0.3f).rotZ(Math.PI / 4));
            trumpet.add(Kit.block("black_concrete", 0, 0, 2.16f, 0.9f, 0.9f, 0.1f).rotZ(Math.PI / 4));
            trumpet.add(Kit.block("polished_blackstone", 0, 0, -1.9f, 0.5f, 0.5f, 0.25f));
            trumpet.add(Kit.block("red_wool", 0, -0.65f, -0.2f, 0.1f, 1.0f, 1.2f));
            trumpets[k] = trumpet;
            Bone halo = bone();
            for (int i = 0; i < 8; i++) {
                double a = Kit.TAU * i / 8;
                halo.add(Kit.block("yellow_stained_glass", sin(a) * 2, cos(a) * 2, 0, 0.25f, 1.1f, 0.15f).rotZ(-a));
            }
            halos[k] = halo;
        }
        hail = new Bone[3];
        marks = new Bone[3];
        for (int i = 0; i < 3; i++) {
            hail[i] = bone();
            Kit.ball(hail[i], "packed_ice", 0.7f, 0);
            hail[i].add(Kit.block("magma_block", 0, 0, 0, 1.0f, 1.0f, 1.0f).rotX(0.78).rotZ(0.78));
            hail[i].add(Kit.block("orange_stained_glass", 0, 1.1f, 0, 0.4f, 1.6f, 0.4f));
            marks[i] = bone();
            for (int k = 0; k < 6; k++) {
                double a = Kit.TAU * k / 6;
                marks[i].add(Kit.block("orange_concrete", sin(a) * 1.6f, 0.06f, cos(a) * 1.6f, 1.5f, 0.1f, 0.18f).rotY(a));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private float stone() {
        return stage.option("hail-size") * stage.size();
    }

    private int calls(int i) {
        return Math.max(1, stage.warn() - ticks(16)) + i * ticks(36);
    }

    private int blast(int i) {
        return calls(i) + ticks(24);
    }

    @Override
    public int duration() {
        return blast(calls.length - 1) + 30;
    }

    private float[] place(int k) {
        float a = Kit.TAU * k / 7;
        return new float[]{sin(a) * OUT, cos(a) * OUT};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < calls.length; i++) {
            if (calls[i] >= 0 && t >= blast(i) && t < blast(i) + 4) {
                float[] at = place(calls[i]);
                hits.add(new Hit.Unseen(at[0], at[1], 0, 0, 40));
            }
            if (spots[i] != null && t >= blast(i) + ticks(12) && t < blast(i) + ticks(12) + 2) {
                for (float[] spot : spots[i]) hits.add(new Hit.Circle(spot[0], spot[1], stone(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFFD040;
    }

    @Override
    protected void draw(int t, Frame f) {
        Actor who = stage.target;
        for (int i = 0; i < calls.length; i++) {
            if (t != calls(i)) continue;
            double looking = Math.atan2(who.facing.x, who.facing.z);
            List<Integer> behind = new ArrayList<>();
            for (int k = 0; k < 7; k++) {
                float[] at = place(k);
                double a = Math.atan2(at[0] - who.pos.x, at[1] - who.pos.z);
                if (Math.abs(wrap(a - looking)) > 1.75 && (i == 0 || calls[i - 1] != k)) behind.add(k);
            }
            calls[i] = behind.isEmpty() ? stage.random.nextInt(7) : behind.get(stage.random.nextInt(behind.size()));
            if (i % 2 == 1) {
                spots[i] = new float[3][];
                spots[i][0] = Kit.within(who.pos.x + who.velocity.x * 8, who.pos.z + who.velocity.z * 8, 0, 0, 8.5f);
                for (int h = 1; h < 3; h++) {
                    double a = stage.random.nextDouble() * Kit.TAU;
                    spots[i][h] = Kit.within(spots[i][0][0] + sin(a) * 4.5f, spots[i][0][1] + cos(a) * 4.5f, 0, 0, 8.5f);
                }
            }
            replan();
            float[] at = place(calls[i]);
            sound(f, "item.goat_horn.sound_" + calls[i], at[0], at[1], 4f, 0.9f);
            sound(f, "block.bell.use", at[0], at[1], 4f, 0.5f);
            f.notice("Face the trumpet!", 0xFFD040);
        }

        float rise = smooth(t / 16f);
        for (int k = 0; k < 7; k++) {
            float[] at = place(k);
            float y = 5 + sin(t * 0.06 + k) * 0.3f + (1 - rise) * 9;
            float inward = Kit.angle(-at[0], -at[1]);
            boolean sounding = false;
            float build = 0;
            for (int i = 0; i < calls.length; i++) {
                if (calls[i] != k || t < calls(i) || t > blast(i) + 6) continue;
                sounding = true;
                build = clamp01((t - calls(i)) / (float) (blast(i) - calls(i)));
            }
            float grow = 1 + (sounding ? 0.35f + build * 0.35f : 0);
            put(f, trumpets[k], at[0], y, at[1]).rotY(inward).rotX(sounding ? 0.3f : -0.1f).scale(grow);
            Frame.State halo = put(f, halos[k], at[0] + sin(inward) * 1.6f * grow, y - (sounding ? 0.6f : 0),
                    at[1] + cos(inward) * 1.6f * grow).rotY(inward).rotZ(t * 0.2).scale(0.4f + build);
            if (!sounding) halo.hide();
            if (sounding && t % 3 == 0) {
                float d = 1 - build;
                burst(f, "END_ROD", at[0] + sin(inward) * (2 + d * 2), y - 0.4f, at[1] + cos(inward) * (2 + d * 2), 5, d + 0.3f);
                dust(f, 0xFFE060, at[0], y + 2.2f, at[1], 8, 0.5f, 2.5f);
            }
        }
        for (int i = 0; i < calls.length; i++) {
            if (calls[i] < 0 || t != blast(i)) continue;
            float[] at = place(calls[i]);
            sound(f, "entity.warden.sonic_boom", at[0], at[1], 3f, 0.8f);
            for (float u = 0.15f; u < 1; u += 0.14f) {
                burst(f, "SONIC_BOOM", at[0] * (1 - u), 5 - 3.5f * u, at[1] * (1 - u), 1, 0);
            }
        }

        int hailing = -1;
        for (int i = 0; i < calls.length; i++) {
            if (spots[i] != null && t < blast(i) + ticks(12) + 2) {
                hailing = i;
                break;
            }
        }
        for (int h = 0; h < 3; h++) {
            Frame.State rock = put(f, hail[h], 0, 0, 0);
            Frame.State mark = put(f, marks[h], 0, 0, 0);
            if (hailing < 0) {
                rock.hide();
                mark.hide();
                continue;
            }
            float[] spot = spots[hailing][h];
            int land = blast(hailing) + ticks(12);
            float u = clamp01((t - calls(hailing)) / (float) (land - calls(hailing)));
            rock.pos.set(spot[0], ground + 0.8f + 18 * (1 - u * u), spot[1]);
            rock.rotY(t * 0.3).rotX(t * 0.2);
            mark.pos.set(spot[0], ground, spot[1]);
            mark.rotY(t * 0.06).scale(stone() / 1.8f);
            if (t == land) {
                sound(f, "block.glass.break", spot[0], spot[1], 3f, 0.5f);
                sound(f, "entity.generic.explode", spot[0], spot[1], 2f, 1.3f);
                burst(f, "SNOWFLAKE", spot[0], 0.5f, spot[1], 20, 1f);
                burst(f, "LAVA", spot[0], 0.3f, spot[1], 10, 1f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
