package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A butcher's cleaver chops the ground through you: step off the line. It sticks there, then spikes
 * burst up all over the side you chose, and the only way out is to hop back over the blade.
 */
class ButchersCleaver extends Dart {
    private static final float HALF = 7;

    private Bone blade;
    private Bone[] spikes;
    private float[] way;
    private float[][] at;
    private int[] side;
    private boolean[] known;

    @Override
    protected void build() {
        int n = count("chops");
        way = new float[n];
        at = new float[n][];
        side = new int[n];
        known = new boolean[n];
        for (int i = 0; i < n; i++) way[i] = stage.random.nextFloat() * TAU;
        blade = bone();
        blade.add(block("iron_block", 0, 1.25f, 0, 0.3f, 2.1f, HALF * 2 - 0.4f));
        blade.add(block("light_gray_concrete", 0, 0.15f, 0, 0.16f, 0.3f, HALF * 2));
        blade.add(block("netherite_block", 0, 2.4f, 0, 0.42f, 0.3f, HALF * 2 - 0.4f));
        blade.add(block("black_concrete", 0, 1.7f, HALF - 1.6f, 0.34f, 0.6f, 0.6f));
        blade.add(block("stripped_spruce_log[axis=z]", 0, 2.1f, -HALF - 1.6f, 0.7f, 0.7f, 3.2f));
        for (float z : new float[]{-HALF - 0.8f, -HALF - 2.4f}) {
            blade.add(block("gold_block", 0, 2.1f, z, 0.8f, 0.8f, 0.2f));
        }
        spikes = new Bone[5];
        for (int row = 0; row < spikes.length; row++) {
            spikes[row] = bone();
            for (float z = -HALF + 0.7f; z < HALF; z += 1.4f) {
                spikes[row].add(block("pointed_dripstone", 0, 0.55f, z, 0.6f, 1.1f, 0.6f));
                spikes[row].add(block("red_nether_bricks", 0, 0.06f, z, 0.8f, 0.12f, 0.8f));
            }
        }
        rail(fence(0));
    }

    private int aim() {
        return ticks(stage.option("lock-ticks"), 12);
    }

    private int spill() {
        return ticks(stage.option("spill-ticks"), 20);
    }

    private int begin(int i) {
        return stage.warn() + 8 + i * (aim() + stuck() + spill() + 8 + ticks(16, 14));
    }

    private int stuck() {
        return ticks(10, 8);
    }

    private int chop(int i) {
        return begin(i) + aim();
    }

    private int chosen(int i) {
        return chop(i) + stuck();
    }

    private int floods(int i) {
        return chosen(i) + spill();
    }

    @Override
    public int duration() {
        return floods(way.length - 1) + 26;
    }

    /** Which side of the blade a spot is on, as a signed distance from it. */
    private float off(int i, float x, float z) {
        return (x - at[i][0]) * cos(way[i]) - (z - at[i][1]) * sin(way[i]);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < way.length; i++) {
            if (!known[i]) continue;
            float x = at[i][0], z = at[i][1];
            if (t >= chop(i) && t < chop(i) + BITE) {
                hits.add(along(x, z, way[i], -HALF, HALF, 0.7f * stage.size(), 0, 3));
            } else if (t >= chop(i) + BITE && t < floods(i) + 6) {
                hits.add(along(x, z, way[i], -HALF, HALF, 0.4f, 0, LOW));
            }
            if (side[i] != 0 && t >= floods(i) && t < floods(i) + 6) {
                float across = side[i] * 6.2f;
                hits.add(new Hit.Rect(x + cos(way[i]) * across, z - sin(way[i]) * across, 6, HALF + 0.5f, way[i],
                        0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State cleaver = f.bone(blade).hide();
        for (Bone row : spikes) f.bone(row).hide();
        for (int i = 0; i < way.length; i++) {
            if (t == begin(i)) {
                at[i] = spot(6);
                known[i] = true;
                replan();
                f.sound("item.trident.riptide_1", at[i][0], 3, at[i][1], 2f, 0.5f);
            }
            if (!known[i] || t < begin(i) || t > floods(i) + 12) continue;
            float x = at[i][0], z = at[i][1];
            if (t == chosen(i)) {
                side[i] = off(i, stage.target.pos.x, stage.target.pos.z) >= 0 ? 1 : -1;
                replan();
                f.sound("block.lava.extinguish", x, 1, z, 3f, 0.6f);
                f.notice("Hop back over the blade!", 0xFF4433);
            }
            float high = t < chop(i) - 4 ? 3.4f : t < chop(i) ? 3.4f * (chop(i) - t) / 4f : 0;
            // Once stuck it sinks until only its edge stands proud, low enough to hop
            if (t >= chop(i) + BITE) high = -1.95f * smooth((t - chop(i) - BITE) / 4f);
            if (t > floods(i) + 6) high = -1.95f - (t - floods(i) - 6) * 0.2f;
            cleaver.visible = true;
            cleaver.at(x, high, z).rotY(way[i]);
            if (t == chop(i)) {
                boom(f, "item.mace.smash_ground_heavy", x, z, 1);
                for (float d = -HALF; d <= HALF; d += 1.4f) {
                    f.particle("CRIT", x + sin(way[i]) * d, 0.4f, z + cos(way[i]) * d, 6, 0.3f);
                }
            }
            if (t > chop(i) + BITE && t < floods(i) && t % 4 == 0) {
                for (float d = -HALF; d <= HALF; d += 1) {
                    f.dust(0xFFFFFF, x + sin(way[i]) * d, 0.65f, z + cos(way[i]) * d, 1, 0, 0.8f);
                }
            }
            if (side[i] == 0 || t < chosen(i)) continue;
            int since = t - floods(i);
            for (int row = 0; row < spikes.length; row++) {
                float across = side[i] * (0.9f + row * 1.5f);
                float sx = x + cos(way[i]) * across, sz = z - sin(way[i]) * across;
                if (since >= 0 && since < 10) {
                    Frame.State s = f.bone(spikes[row]);
                    s.visible = true;
                    s.at(sx, since < 6 ? 0 : -(since - 5) * 0.3f, sz).rotY(way[i]);
                } else if (since < 0 && t % 4 == 0) {
                    for (float d = -5; d <= 5; d += 2) {
                        f.dust(0xFF3311, sx + sin(way[i]) * d, 0.15f, sz + cos(way[i]) * d, 1, 0.2f, 1.3f);
                    }
                }
            }
            if (since == 0) {
                f.sound("block.pointed_dripstone.land", x, 0, z, 4f, 0.5f);
                f.sound("entity.generic.explode", x, 0, z, 2f, 1.4f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = way.length - 1;
        while (i > 0 && !known[i]) i--;
        if (!known[i] || t > floods(i) + 6) return Coach.NONE;
        float off = off(i, me.pos.x, me.pos.z);
        float s = sin(way[i]), c = cos(way[i]);
        float to = side[i] == 0 ? (off >= 0 ? 1.5f : -1.5f) : -side[i] * 1.8f;
        float move = to - off;
        Coach go = Coach.run(me.pos.x + c * move, me.pos.z - s * move,
                side[i] == 0 ? "Off the line" : "Over the blade");
        return DoomParts.weave(t, me, go, this::at, leash(t));
    }
}
