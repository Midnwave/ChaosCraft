package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * You are standing in the mouth of the glacier. Its teeth snap shut from both sides, and only where one
 * is broken off is there room for you. The broken places change between bites.
 */
final class GlacierJaws extends Reflex {
    private static final int COLUMNS = 5, SHUT = 4;
    private static final float WIDE = 2.8f, DEEP = 4.5f, OPEN = 5;

    private boolean[][] broken;
    private int cycle;
    private final Bone[][] teeth = new Bone[COLUMNS][2];
    private final Bone[] stumps = new Bone[COLUMNS];
    private final Bone[] gums = new Bone[2];

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDE * COLUMNS / 2, DEEP);
    }

    @Override
    protected void edge(Bone bone) {
        rimBox(bone, WIDE * COLUMNS / 2 + 0.5f, DEEP + 0.4f);
    }

    @Override
    protected void make() {
        int n = count("chomps"), gaps = count("gaps");
        broken = new boolean[n][COLUMNS];
        int last = 2;
        for (int k = 0; k < n; k++) {
            List<Integer> near = new ArrayList<>();
            for (int c = 0; c < COLUMNS; c++) {
                int far = Math.abs(c - last);
                if (far >= 1 && far <= 2) near.add(c);
            }
            last = near.get(stage.random.nextInt(near.size()));
            broken[k][last] = true;
            if (gaps > 1) {
                int other = (last + 2 + stage.random.nextInt(2)) % COLUMNS;
                if (k > 0 || other != 2) broken[k][other] = true;
            }
        }
        cycle = paced(stage.option("cycle"), 40);
        for (int c = 0; c < COLUMNS; c++) {
            for (int side = 0; side < 2; side++) {
                Bone tooth = teeth[c][side] = bone();
                float dir = side == 0 ? 1 : -1;
                box(tooth, "packed_ice", 0, 1.4f, dir * 3.9f, 2.4f, 2.8f, 1.5f);
                box(tooth, "ice", 0, 1.4f, dir * 2.4f, 1.8f, 2.1f, 1.6f);
                box(tooth, "light_blue_stained_glass", 0, 1.4f, dir * 0.9f, 1.0f, 1.2f, 1.6f);
                box(tooth, "snow_block", 0, 2.85f, dir * 3.9f, 2.3f, 0.18f, 1.4f);
            }
            stumps[c] = bone();
            for (int side = -1; side <= 1; side += 2) {
                spike(stumps[c], -0.6f, 0, side * (DEEP + 0.4f), 0.9f, 0.5f);
                spike(stumps[c], 0.5f, 0, side * (DEEP + 0.55f), 0.55f, 0.4f);
            }
            box(stumps[c], "sea_lantern", 0, 0.04f, 0, 1.6f, 0.05f, 1.6f).rotY(Math.PI / 4).glow(0x66FFAA);
        }
        for (int side = 0; side < 2; side++) {
            Bone gum = gums[side] = bone();
            float dir = side == 0 ? 1 : -1;
            box(gum, "blue_ice", 0, 1.7f, dir * 5.4f, WIDE * COLUMNS + 0.6f, 3.4f, 1.4f);
            box(gum, "snow_block", 0, 3.6f, dir * 5.6f, WIDE * COLUMNS + 1.2f, 0.6f, 1.9f);
            for (int i = 0; i < 6; i++) icicle(gum, -6 + i * 2.4f, 3.4f, dir * 4.6f, 0.9f, 0.3f);
        }
    }

    private static float column(int c) {
        return (c - 2) * WIDE;
    }

    private int bite(int k) {
        return stage.warn() + Math.max(24, cycle - 16) + k * cycle;
    }

    @Override
    public int duration() {
        return bite(broken.length - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < broken.length; k++) {
            if (t < bite(k) || t >= bite(k) + SHUT) continue;
            for (int c = 0; c < COLUMNS; c++) {
                if (broken[k][c]) continue;
                // The end teeth reach out past the rim, so hugging it is no shelter
                float out = c == 0 ? -0.4f : c == COLUMNS - 1 ? 0.4f : 0;
                hits.add(new Hit.Rect(column(c) + out, 0, 1.2f + Math.abs(out), DEEP + 0.5f, 0, 0, 3));
            }
        }
        return hits;
    }

    private int chompAt(int t) {
        int k = 0;
        while (k + 1 < broken.length && t >= bite(k) + 14) k++;
        return k;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = 0;
        while (k + 1 < broken.length && t >= bite(k) + SHUT) k++;
        float best = 0, least = 99;
        for (int c = 0; c < COLUMNS; c++) {
            if (broken[k][c] && Math.abs(column(c) - me.pos.x) < least) {
                least = Math.abs(column(c) - me.pos.x);
                best = column(c);
            }
        }
        if (least < 0.5f) return Coach.NONE;
        return Coach.run(best, clamp(me.pos.z, -DEEP + 0.5f, DEEP - 0.5f), "Get where the tooth is broken!");
    }

    @Override
    protected void pose(int t, Frame f) {
        int k = chompAt(t);
        int u = t - bite(k);
        // 1 fully open, 0 shut
        float open = 1;
        if (u >= -10 && u < 0) open = 1 - (u + 10) / 10f * (u + 10) / 10f;
        else if (u >= 0 && u < SHUT + 1) open = 0;
        else if (u >= SHUT + 1 && u < 14) open = smooth((u - SHUT - 1) / 9f);
        float rise = smooth(t / 20f);
        for (int side = 0; side < 2; side++) {
            float dir = side == 0 ? 1 : -1;
            f.bone(gums[side]).at(0, -5 * (1 - rise), dir * open * OPEN);
            for (int c = 0; c < COLUMNS; c++) {
                Frame.State tooth = f.bone(teeth[c][side]);
                if (broken[k][c]) tooth.hide();
                else tooth.at(column(c), -5 * (1 - rise), dir * open * OPEN);
            }
        }
        for (int c = 0; c < COLUMNS; c++) {
            Frame.State stump = f.bone(stumps[c]);
            if (broken[k][c]) stump.at(column(c), -1.2f * (1 - rise), 0);
            else stump.hide();
            if (broken[k][c] && t % 6 == 0) f.particle("END_ROD", column(c), 0.6f, 0, 2, 0.5f);
        }
        if (u == -20) f.sound("entity.warden.heartbeat", 0, 2, 0, 4f, 0.6f);
        if (u == -10) f.sound("block.deepslate.break", 0, 2, 0, 4f, 0.5f);
        if (u == 0) {
            f.sound("block.anvil.land", 0, 2, 0, 3f, 0.6f);
            f.sound("block.glass.break", 0, 2, 0, 4f, 0.5f);
            for (int c = 0; c < COLUMNS; c++) {
                if (broken[k][c]) continue;
                f.particle("ITEM_SNOWBALL", column(c), 1.5f, 0, 20, 0.7f);
                f.particle("SNOWFLAKE", column(c), 1.5f, 0, 14, 1f);
                chill(f, 2, column(c), 0, 1.2f);
            }
        }
        if (u == 12) f.sound("block.powder_snow.break", 0, 1, 0, 3f, 0.6f);
    }
}
