package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A huge dead screen floats over you showing a picture, then slams flat. Only the dark pixels are
 * holes: read the picture and stand in an eye socket.
 */
public class ScreenBurn extends Planned {
    private static final String[][] PICTURES = {
            {".#####.", "#######", "#..#..#", "#..#..#", "###.###", ".#####.", ".#.#.#."},
            {"...#...", "..###..", ".#####.", "##.#.##", "..###..", "..###..", "..#.#.."},
            {"##...##", "###.###", ".#####.", "..###..", ".#####.", "###.###", "##...##"},
            {".#####.", "##...##", "....###", "..####.", "..###..", ".......", "..###.."},
            {".##.##.", "#######", "#######", "##.#.##", ".##.##.", "..###..", "...#..."},
            {"#######", "#..#..#", "#..#..#", "#######", "##...##", "#.....#", "#######"}};

    private final Bone[] pixels = new Bone[49];
    private Bone rim;
    private final List<Integer> order = new ArrayList<>();
    private float pixel;
    private int screens, hover;
    private float cx, cz;

    @Override
    protected void build() {
        screens = Math.round(stage.option("screens"));
        hover = Math.max(stage.warn() + 6, ticks(Math.round(stage.option("hover-ticks"))));
        pixel = 1.5f * Math.max(0.8f, Math.min(1.2f, stage.size()));
        for (int i = 0; i < PICTURES.length; i++) order.add(i);
        Collections.shuffle(order, stage.random);
        for (int i = 0; i < 49; i++) {
            pixels[i] = bone().add(Glitch.box((i / 7 + i % 7) % 2 == 0 ? "magenta_concrete" : "purple_concrete",
                    0, 0, 0, pixel - 0.12f, 0.35f, pixel - 0.12f));
        }
        rim = bone();
        float half = pixel * 3.5f + 0.25f;
        for (int side = -1; side <= 1; side += 2) {
            rim.add(Glitch.box("black_concrete", side * half, 0, 0, 0.45f, 0.6f, half * 2 + 0.45f));
            rim.add(Glitch.box("black_concrete", 0, 0, side * half, half * 2 + 0.45f, 0.6f, 0.45f));
            rim.add(Glitch.box("sea_lantern", side * half, 0.35f, side * half, 0.6f, 0.2f, 0.6f));
        }
        yard(Fence.circle(0, 0, 6.5f));
    }

    private int period() {
        return hover + 18;
    }

    @Override
    public int duration() {
        return 4 + screens * period() + 6;
    }

    private boolean lit(int picture, int col, int row) {
        return PICTURES[picture][row].charAt(col) == '#';
    }

    private void show(int t, int n, Frame f) {
        cx = clampTo(stage.target.pos.x, 2.8f) + (stage.random.nextFloat() - 0.5f) * 0.6f;
        cz = clampTo(stage.target.pos.z, 2.8f) + (stage.random.nextFloat() - 0.5f) * 0.6f;
        int picture = order.get(n % order.size());
        List<Hit> hits = new ArrayList<>();
        // Lit pixels side by side are one long zone
        for (int row = 0; row < 7; row++) {
            int from = -1;
            for (int col = 0; col <= 7; col++) {
                boolean on = col < 7 && lit(picture, col, row);
                if (on && from < 0) from = col;
                if (!on && from >= 0) {
                    float mid = (from + col - 1) / 2f;
                    hits.add(new Hit.Rect(cx + (mid - 3) * pixel, cz + (3 - row) * pixel,
                            (col - from) * pixel / 2, pixel / 2, 0, 0, 3));
                    from = -1;
                }
            }
        }
        plan(t + hover, 3, hits.toArray(Hit[]::new));
        f.sound("block.beacon.activate", cx, 4, cz, 2f, 1.7f);
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - 4;
        for (Bone b : pixels) f.bone(b).hide();
        f.bone(rim).hide();
        if (since < 0 || since / period() >= screens) return;
        int n = since / period(), into = since % period();
        if (into == 0) show(t, n, f);
        int picture = order.get(n % order.size());
        float fall = smooth((into - (hover - 6f)) / 6f);
        float y = into < hover + 8 ? lerp(5.4f, 0.2f, fall * fall) : 0.2f - (into - hover - 8) * 0.15f;
        float appear = smooth(into / 8f);
        Glitch.pose(f, rim).at(cx, y, cz).scale(appear, 1, appear);
        for (int i = 0; i < 49; i++) {
            int col = i % 7, row = i / 7;
            if (!lit(picture, col, row) || into < 2 + row) continue;
            float flicker = into > hover - 14 && into < hover - 6 && into % 3 == 0 ? 0.25f : 0;
            Glitch.pose(f, pixels[i]).at(cx + (col - 3) * pixel, y + flicker, cz + (3 - row) * pixel);
        }
        if (into == hover - 6) f.sound("block.conduit.attack.target", cx, 3, cz, 2f, 0.6f);
        if (into == hover) {
            f.sound("block.glass.break", cx, 0.5f, cz, 2f, 0.5f);
            Glitch.boom(f, cx, 0.4f, cz);
            f.particle("ELECTRIC_SPARK", cx, 0.4f, cz, 80, pixel * 2.5f);
        }
    }
}
