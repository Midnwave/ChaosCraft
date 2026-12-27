package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The only shelter from this bomb is the bomb itself: sprint in and hug its casing while the blast
 * goes over you, then get out again before the casing splits and vents.
 */
class EyeOfTheBlast extends Dart {
    private Bone core, ring;
    private Bone[] shells;
    private float[] way;
    private float[][] at;
    private boolean[] known;

    @Override
    protected void build() {
        int n = count("bombs");
        way = new float[n];
        at = new float[n][];
        known = new boolean[n];
        for (int i = 0; i < n; i++) way[i] = stage.random.nextFloat() * TAU;
        core = bone();
        core.add(block("netherite_block", 0, 0.9f, 0, 0.7f, 1.8f, 0.7f));
        core.add(block("redstone_block", 0, 1.9f, 0, 0.5f, 0.3f, 0.5f));
        core.add(block("black_concrete", 0, 2.3f, 0, 0.3f, 0.55f, 0.3f));
        ball(core, "shroomlight", 0.3f, 0, 1.1f, 0);
        shells = new Bone[4];
        for (int k = 0; k < 4; k++) {
            shells[k] = bone();
            shells[k].add(block("iron_block", 0, 1.1f, 0.55f, 0.95f, 1.8f, 0.2f));
            shells[k].add(block("yellow_concrete", 0, 1.6f, 0.57f, 0.97f, 0.22f, 0.22f));
            shells[k].add(block("iron_block", 0, 2.15f, 0.4f, 0.7f, 0.5f, 0.18f).rotX(-0.6));
            shells[k].add(block("black_concrete", 0, 0.35f, 0.85f, 0.14f, 0.8f, 0.6f).rotX(0.5));
        }
        ring = bone();
        band(ring, "white_concrete", 1, 24, 0.06f, 0.1f, 0.06f);
        rail(fence(0));
    }

    private int fuse() {
        return ticks(stage.option("fuse-ticks"), 24);
    }

    private int vent() {
        return ticks(24, 16);
    }

    private int cycle() {
        return fuse() + vent() + ticks(14, 12);
    }

    private int drop(int i) {
        return stage.warn() + i * cycle();
    }

    private int blast(int i) {
        return drop(i) + fuse();
    }

    private int vents(int i) {
        return blast(i) + vent();
    }

    private float eye() {
        return stage.option("eye") * Math.max(0.8f, stage.size());
    }

    @Override
    public int duration() {
        return vents(way.length - 1) + 22;
    }

    @Override
    protected int warningColour() {
        return 0xFFDD33;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < way.length; i++) {
            if (!known[i]) continue;
            float x = at[i][0], z = at[i][1];
            if (t >= blast(i) && t < blast(i) + BITE) hits.add(Hit.outside(x, z, eye(), 0, 3));
            if (t >= vents(i) && t < vents(i) + BITE) hits.add(new Hit.Circle(x, z, eye() + 1.4f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State bomb = f.bone(core).hide();
        Frame.State safe = f.bone(ring).hide();
        for (Bone shell : shells) f.bone(shell).hide();
        for (int i = 0; i < way.length; i++) {
            if (t == drop(i)) {
                float[] aim = spot(7);
                float[] to = within(aim[0] + sin(way[i]) * 4.5f, aim[1] + cos(way[i]) * 4.5f, 0, 0, 7.5f);
                // Never pulled in so close that there is nowhere to run from
                if (Math.hypot(to[0] - aim[0], to[1] - aim[1]) < 3.5f) {
                    to = new float[]{aim[0] - sin(way[i]) * 4.5f, aim[1] - cos(way[i]) * 4.5f};
                }
                at[i] = to;
                known[i] = true;
                replan();
                f.sound("item.elytra.flying", to[0], 4, to[1], 1f, 1.6f);
                f.notice("Get right up to the bomb!", 0xFFDD33);
            }
            if (!known[i] || t < drop(i) || t >= vents(i) + 10) continue;
            float x = at[i][0], z = at[i][1];
            float fall = 13 * (1 - clamp01((t - drop(i)) / 12f));
            float sink = -3.2f * smooth((t - vents(i) - 3) / 7f);
            bomb.visible = true;
            bomb.at(x, fall + sink, z);
            float split = smooth((t - blast(i) - 6) / (float) Math.max(1, vents(i) - blast(i) - 8));
            for (int k = 0; k < 4; k++) {
                Frame.State s = f.bone(shells[k]);
                s.visible = true;
                s.at(x, fall + sink, z).rotY(k * PI / 2).rotX(split * 0.55);
            }
            if (t < blast(i)) {
                safe.visible = true;
                safe.at(x, 0, z).scale(eye() - 0.3f, 1, eye() - 0.3f);
                if (t % 3 == 0) halo(f, 0xFFFFFF, x, z, eye() - 0.3f, 0.2f, 16);
                int beat = Math.max(2, (blast(i) - t) / 4);
                if ((blast(i) - t) % beat == 0) f.sound("block.note_block.hat", x, 1, z, 3f, 1.8f);
            }
            if (t == drop(i) + 12) boom(f, "block.anvil.land", x, z, 0.5f);
            if (t == blast(i)) {
                f.sound("entity.generic.explode", x, 1, z, 4f, 0.5f);
                f.sound("entity.lightning_bolt.thunder", x, 1, z, 2f, 1.2f);
                for (float r = eye() + 0.8f; r <= 11; r += 2.2f) {
                    for (int k = 0; k < Math.round(r * 2); k++) {
                        double a = TAU * k / Math.round(r * 2);
                        f.particle("EXPLOSION", x + sin(a) * r, 0.8f, z + cos(a) * r, 1, 0.3f);
                    }
                }
                f.notice("Now get out!", 0xFF4422);
            }
            if (t > blast(i) && t < vents(i) && t % 3 == 0) {
                halo(f, 0xFF4422, x, z, eye() + 1.4f, 0.2f, 24);
                f.particle("LAVA", x, 1.2f, z, 3, 0.4f);
                if (t % 6 == 0) f.sound("block.lava.pop", x, 1, z, 3f, 0.8f);
            }
            if (t == vents(i)) {
                f.sound("item.firecharge.use", x, 1, z, 3f, 0.5f);
                f.particle("FLAME", x, 0.9f, z, 120, (eye() + 1.4f) * 0.45f);
                f.particle("EXPLOSION", x, 0.9f, z, 6, 1.4f);
            }
        }
    }
}
