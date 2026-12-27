package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The frozen king plays on a board you are standing on. He raises a white orb or a dark one, and every
 * square of that colour bursts into thorns. Step across, or hold your square if he repeats himself.
 */
final class WinterChess extends Reflex {
    private static final int SIDE = 5, BLOW = 3;

    private int[] colour, hit;
    private float tile;
    private Bone king, board;
    private final Bone[] thorns = new Bone[2], orbs = new Bone[2];

    @Override
    public Fence fence(int t) {
        float half = tile * SIDE / 2;
        return Fence.box(0, 0, half, half);
    }

    @Override
    protected void edge(Bone bone) {
        rimBox(bone, tile * SIDE / 2 + 0.4f, tile * SIDE / 2 + 0.4f);
    }

    private float mid(int i) {
        return (i - SIDE / 2) * tile;
    }

    @Override
    protected void make() {
        int n = count("calls"), holds = Math.min(count("holds"), n - 2);
        tile = 2.6f * clamp(stage.size(), 0.9f, 1.25f);
        colour = new int[n];
        hit = new int[n];
        List<Integer> places = new ArrayList<>();
        for (int i = 2; i < n; i++) places.add(i);
        Collections.shuffle(places, stage.random);
        boolean[] same = new boolean[n];
        for (int i = 0; i < holds; i++) same[places.get(i)] = true;
        for (int i = 1; i < n; i++) colour[i] = same[i] ? colour[i - 1] : 1 - colour[i - 1];
        float quickest = stage.option("quickest");
        int at = stage.warn() + 20;
        for (int i = 0; i < n; i++) {
            hit[i] = at;
            at += paced(lerp(46, quickest, i / (float) (n - 1)), 22);
        }

        board = bone();
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                box(board, (i + j) % 2 == 0 ? "snow_block" : "blue_ice", mid(i), 0.01f, mid(j),
                        tile - 0.06f, 0.05f, tile - 0.06f);
            }
        }
        for (int c = 0; c < 2; c++) {
            Bone thorn = thorns[c] = bone();
            for (int i = 0; i < SIDE; i++) {
                for (int j = 0; j < SIDE; j++) {
                    if ((i + j) % 2 != c) continue;
                    String block = c == 0 ? "packed_ice" : "blue_ice";
                    spike(thorn, mid(i), 0, mid(j), 1.9f, 0.5f);
                    for (int s = -1; s <= 1; s += 2) {
                        beam(thorn, block, mid(i) + s * 0.55f, 0, mid(j) + s * 0.4f, mid(i) + s * 0.95f, 1.1f,
                                mid(j) + s * 0.75f, 0.2f);
                    }
                }
            }
            orbs[c] = bone();
            orb(orbs[c], c == 0 ? "sea_lantern" : "black_concrete", 0, 0, 0, 0.75f);
        }
        king = bone();
        box(king, "packed_ice", 0, 1.3f, 0, 2.4f, 2.6f, 1.8f);
        box(king, "blue_ice", 0, 3.3f, 0, 1.6f, 1.6f, 1.2f);
        orb(king, "snow_block", 0, 4.6f, 0, 0.6f);
        ring(king, "gold_block", 0.6f, 8, 0.16f, 0.3f, 5.25f);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            spike(king, sin(a) * 0.55f, 5.3f, cos(a) * 0.55f, 0.7f, 0.2f);
        }
        for (int s = -1; s <= 1; s += 2) box(king, "black_concrete", s * 0.22f, 4.7f, -0.6f, 0.16f, 0.16f, 0.06f);
        beam(king, "iron_block", 1.6f, 0.2f, -0.6f, 1.6f, 6.0f, -0.6f, 0.24f);
    }

    @Override
    public int duration() {
        return hit[hit.length - 1] + 22;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < hit.length; k++) {
            if (t < hit[k] || t >= hit[k] + BLOW) continue;
            for (int i = 0; i < SIDE; i++) {
                for (int j = 0; j < SIDE; j++) {
                    if ((i + j) % 2 == colour[k]) {
                        // Edge squares reach out past the rim, so hugging it is no shelter
                        float outX = i == 0 ? -0.3f : i == SIDE - 1 ? 0.3f : 0;
                        float outZ = j == 0 ? -0.3f : j == SIDE - 1 ? 0.3f : 0;
                        hits.add(new Hit.Rect(mid(i) + outX, mid(j) + outZ, tile / 2 - 0.05f + Math.abs(outX),
                                tile / 2 - 0.05f + Math.abs(outZ), 0, 0, 2.5f));
                    }
                }
            }
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int k = 0; k < hit.length; k++) {
            if (t >= hit[k] + BLOW) continue;
            float best = 99, x = 0, z = 0;
            for (int i = 0; i < SIDE; i++) {
                for (int j = 0; j < SIDE; j++) {
                    if ((i + j) % 2 == colour[k]) continue;
                    float d = me.distanceXZ(mid(i), mid(j));
                    if (d < best) {
                        best = d;
                        x = mid(i);
                        z = mid(j);
                    }
                }
            }
            if (Math.abs(me.pos.x - x) < 0.6f && Math.abs(me.pos.z - z) < 0.6f) return Coach.NONE;
            return Coach.run(x, z, "Step to the other colour!");
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f), half = tile * SIDE / 2;
        f.bone(board).at(0, -0.3f * (1 - rise), 0);
        f.bone(king).at(0, -7.5f * (1 - rise), half + 2.4f);
        int next = -1;
        for (int k = hit.length - 1; k >= 0; k--) {
            if (t < hit[k] + BLOW + 2) next = k;
        }
        for (int c = 0; c < 2; c++) {
            Frame.State orb = f.bone(orbs[c]);
            if (next >= 0 && colour[next] == c && rise >= 1) orb.at(1.6f, 6.6f, half + 1.8f).rotY(t * 0.1f);
            else orb.hide();
            Frame.State thorn = f.bone(thorns[c]);
            thorn.hide();
            for (int k = 0; k < hit.length; k++) {
                int u = t - hit[k];
                if (colour[k] != c || u < 0 || u > 9) continue;
                float up = u < 4 ? 1 : 1 - (u - 4) / 6f;
                thorn.at(0, -2 * (1 - up), 0);
            }
        }
        for (int k = 0; k < hit.length; k++) {
            int from = k == 0 ? stage.warn() : hit[k - 1] + BLOW + 2;
            if (t == from) {
                f.sound("block.bell.use", 0, 5, half, 4f, colour[k] == 0 ? 1.6f : 0.6f);
                f.notice(colour[k] == 0 ? "White!" : "Dark!", colour[k] == 0 ? 0xFFFFFF : 0x4466FF);
            }
            if (t >= from && t < hit[k] && t % 6 == 0) {
                for (int i = 0; i < SIDE; i++) {
                    for (int j = 0; j < SIDE; j++) {
                        if ((i + j) % 2 != colour[k]) continue;
                        f.dust(colour[k] == 0 ? 0xFFFFFF : 0x2244CC, mid(i), 0.3f, mid(j), 4, 0.9f, 1.5f);
                    }
                }
            }
            if (t == hit[k]) {
                f.sound("block.glass.break", 0, 1, 0, 4f, 0.7f);
                f.sound("block.deepslate.break", 0, 1, 0, 3f, 0.6f);
                for (int i = 0; i < SIDE; i++) {
                    for (int j = 0; j < SIDE; j++) {
                        if ((i + j) % 2 == colour[k]) f.particle("ITEM_SNOWBALL", mid(i), 0.8f, mid(j), 8, 0.7f);
                    }
                }
            }
        }
    }
}
