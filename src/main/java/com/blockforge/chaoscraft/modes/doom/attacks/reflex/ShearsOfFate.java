package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A pair of shears longer than a house opens round you and snips shut. A red rivet means the blades
 * run at your shins (jump as they close), a blue one at your neck (duck). Each snip is quicker.
 */
class ShearsOfFate extends Dart {
    private static final float BACK = 5.5f, LONG = 11;

    private Bone left, right, red, blue;
    private int[] begin, close;
    private boolean[] high, known;
    private float[][] pivot;
    private float[] way;

    @Override
    protected void build() {
        int n = count("snips");
        begin = new int[n];
        close = new int[n];
        high = new boolean[n];
        known = new boolean[n];
        pivot = new float[n][];
        way = new float[n];
        int t = stage.warn();
        for (int i = 0; i < n; i++) {
            begin[i] = t;
            float quicken = 1.2f - 0.4f * i / Math.max(1, n - 1);
            close[i] = ticks(stage.option("close-ticks") * quicken, 12);
            high[i] = stage.random.nextBoolean();
            way[i] = stage.random.nextFloat() * TAU;
            t = shut(i) + 2 + ticks(14, 8);
        }
        // Never all one height
        if (n > 1) high[1] = !high[0];
        left = blade(1);
        right = blade(-1);
        red = bone().add(block("redstone_block", 0, 0, 0, 0.9f, 0.9f, 0.9f).glow(0xFF2222));
        blue = bone().add(block("diamond_block", 0, 0, 0, 0.9f, 0.9f, 0.9f).glow(0x33BBFF));
        rail(fence(0));
    }

    private Bone blade(int side) {
        Bone b = bone();
        b.add(block("iron_block", 0, 0, 0.8f + LONG / 2 - 0.4f, 0.24f, 0.42f, LONG - 0.8f));
        b.add(block("light_gray_concrete", -side * 0.14f, 0, 0.8f + LONG / 2 - 0.4f, 0.1f, 0.2f, LONG - 1));
        b.add(block("iron_block", 0, 0, LONG + 0.2f, 0.16f, 0.24f, 0.8f));
        // The finger loop behind the pivot
        b.add(block("polished_blackstone", side * 0.4f, 0, -1.2f, 0.35f, 0.35f, 2.2f).rotY(side * 0.3));
        b.add(block("polished_blackstone", side * 0.9f, 0, -3.1f, 1.6f, 0.35f, 0.35f));
        b.add(block("polished_blackstone", side * 1.6f, 0, -2.5f, 0.35f, 0.35f, 1.4f));
        b.add(block("polished_blackstone", side * 0.3f, 0, -2.6f, 0.35f, 0.35f, 1.2f));
        return b;
    }

    private int closing(int i) {
        return begin[i] + ticks(12, 9);
    }

    private int shut(int i) {
        return closing(i) + close[i];
    }

    @Override
    public int duration() {
        return shut(begin.length - 1) + 26;
    }

    private double spread(int i, int t) {
        float k = clamp01((t - closing(i)) / (float) close[i]);
        return Math.toRadians(stage.option("spread")) * (1 - k);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < begin.length; i++) {
            if (!known[i] || t < closing(i) || t > shut(i) + 2) continue;
            double a = spread(i, t);
            for (int side = -1; side <= 1; side += 2) {
                hits.add(along(pivot[i][0], pivot[i][1], way[i] + side * a, 0.8f, LONG + 0.4f,
                        0.45f * stage.size(), high[i] ? HIGH : 0, high[i] ? 2.2f : LOW));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State a = f.bone(left).hide(), b = f.bone(right).hide();
        Frame.State low = f.bone(red).hide(), up = f.bone(blue).hide();
        for (int i = 0; i < begin.length; i++) {
            if (t == begin[i]) {
                float[] aim = headed(7, closing(i) - begin[i] + close[i] * 0.6f);
                pivot[i] = new float[]{aim[0] - sin(way[i]) * BACK, aim[1] - cos(way[i]) * BACK};
                known[i] = true;
                replan();
                f.sound("block.grindstone.use", aim[0], 2, aim[1], 2.5f, high[i] ? 1.8f : 0.7f);
                f.notice(high[i] ? "High blades - duck!" : "Low blades - jump!", high[i] ? 0x55CCFF : 0xFF5544);
            }
            if (!known[i] || t < begin[i] || t > shut(i) + 8) continue;
            float px = pivot[i][0], pz = pivot[i][1];
            // They hang open above the floor, then drop to the height they will cut at
            float lifted = 1.4f * (1 - smooth((t - begin[i]) / (float) (closing(i) - begin[i])));
            float away = 1.4f * smooth((t - shut(i) - 3) / 5f);
            float y = (high[i] ? 1.85f : 0.3f) + lifted + away;
            double spread = spread(i, t);
            a.visible = true;
            a.at(px, y, pz).rotY(way[i] + spread);
            b.visible = true;
            b.at(px, y + 0.03f, pz).rotY(way[i] - spread);
            Frame.State rivet = high[i] ? up : low;
            rivet.visible = true;
            rivet.at(px, y + 0.35f, pz).rotY(t * 0.1);
            if (t % 3 == 0) f.dust(high[i] ? 0x44BBFF : 0xFF3322, px, y + 1, pz, 3, 0.3f, 1.5f);
            if (t == closing(i)) f.sound("item.armor.equip_netherite", px, 1, pz, 3f, 0.5f);
            if (t == shut(i)) {
                f.sound("entity.sheep.shear", px, 1, pz, 3f, 0.5f);
                f.sound("block.anvil.land", px, 1, pz, 1.5f, 1.7f);
                for (float d = 2; d < 10; d += 1.5f) f.particle("CRIT", px + sin(way[i]) * d, y, pz + cos(way[i]) * d, 4, 0.2f);
            }
        }
    }
}
