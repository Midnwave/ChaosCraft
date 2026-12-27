package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The northern lights come down to the ground and sweep across it. Each curtain has one door with a
 * small spirit hovering over it, and a low fringe that can be hopped.
 */
public class AuroraCurtains extends ZoneScript {
    private static final float YARD = 9.5f, FROM = -13, TO = 10.5f, SPAN = 10.8f, FRINGE = 3;
    private static final int PANELS = 16;
    private static final float CELL = SPAN * 2 / PANELS;

    private static final class Curtain {
        int show, start, dx, dz;
        float door, fringe;
        boolean chosen;
    }

    private Curtain[] curtains;
    private float width, speed;
    private int wait, period;
    private final Bone[][] tall = new Bone[2][PANELS], low = new Bone[2][PANELS];
    private Bone border;

    @Override
    protected void build() {
        width = stage.option("door-width");
        speed = stage.option("sweep-speed") * clamp(stage.speed(), 0.8f, 1.2f);
        wait = Math.max(30, Math.round(36 / stage.speed()));
        period = wait + (int) Math.ceil((TO - FROM) / speed) + 2;
        curtains = new Curtain[Math.round(stage.option("curtains"))];
        for (int i = 0; i < curtains.length; i++) {
            Curtain curtain = curtains[i] = new Curtain();
            curtain.show = stage.warn() + 4 + i * period;
            curtain.start = curtain.show + wait;
        }
        String[][] colours = {{"lime_stained_glass", "cyan_stained_glass", "light_blue_stained_glass"},
                {"purple_stained_glass", "magenta_stained_glass", "pink_stained_glass"}};
        for (int set = 0; set < 2; set++) {
            for (int i = 0; i < PANELS; i++) {
                Bone panel = tall[set][i] = bone();
                box(panel, colours[set][0], 0, 1.3f, 0, CELL * 0.96f, 2.6f, 0.22f).glow(set == 0 ? 0x66FF99 : 0xBB66FF);
                box(panel, colours[set][1], 0, 3.4f + (i % 3) * 0.3f, 0, CELL * 0.9f, 1.8f, 0.16f);
                box(panel, colours[set][2], 0, 4.8f + (i % 4) * 0.35f, 0, CELL * 0.6f, 1.0f, 0.1f);
                Bone fringe = low[set][i] = bone();
                box(fringe, colours[set][0], 0, 0.4f, 0, CELL * 0.96f, 0.75f, 0.22f).glow(set == 0 ? 0x66FF99 : 0xBB66FF);
                box(fringe, "sea_lantern", 0, 0.82f, 0, CELL * 0.96f, 0.08f, 0.1f);
            }
        }
        border = bone();
        rimBox(border, 10, 10);
    }

    @Override
    public int duration() {
        return curtains[curtains.length - 1].start + (int) Math.ceil((TO - FROM) / speed) + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, YARD, YARD);
    }

    @Override
    protected int lead() {
        return 32;
    }

    @Override
    protected int warningColour() {
        return 0x66FFCC;
    }

    private float front(Curtain curtain, int t) {
        return FROM + speed * Math.max(0, t - curtain.start);
    }

    private static float[] point(Curtain c, float along, float across) {
        return new float[]{c.dx * along + c.dz * across, c.dz * along - c.dx * across};
    }

    private static float along(Curtain c, float x, float z) {
        return c.dx * x + c.dz * z;
    }

    private static float across(Curtain c, float x, float z) {
        return c.dz * x - c.dx * z;
    }

    private void choose(int i) {
        Curtain curtain = curtains[i];
        int side = stage.random.nextInt(4);
        curtain.dx = side == 0 ? 1 : side == 1 ? -1 : 0;
        curtain.dz = side == 2 ? 1 : side == 3 ? -1 : 0;
        Actor prey = stage.actors.get(i % stage.actors.size());
        float here = clamp(across(curtain, prey.pos.x, prey.pos.z), -YARD, YARD);
        float way = here > 2 ? -1 : here < -2 ? 1 : stage.random.nextBoolean() ? 1 : -1;
        curtain.door = clamp(here + way * (3.2f + stage.random.nextFloat() * 2.6f), -7.4f, 7.4f);
        // The fringe sits well clear of the door, on whichever side has more room
        float room = curtain.door > 0 ? -1 : 1;
        curtain.fringe = clamp(curtain.door + room * (width / 2 + FRINGE / 2 + 1 + stage.random.nextFloat() * 3), -8, 8);
        curtain.chosen = true;
        replan();
    }

    /** The stretches of a curtain between two offsets that are not the door. */
    private void add(List<Hit> hits, Curtain c, float along, float from, float to, float top) {
        float left = c.door - width / 2, right = c.door + width / 2;
        if (to > left && from < right) {
            if (from < left) add(hits, c, along, from, left, top);
            if (to > right) add(hits, c, along, right, to, top);
            return;
        }
        float[] a = point(c, along, from), b = point(c, along, to);
        hits.add(new Hit.Lane(a[0], a[1], b[0], b[1], 0.5f, 0, top));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Curtain curtain : curtains) {
            if (!curtain.chosen || t < curtain.start) continue;
            float p = front(curtain, t);
            if (p > TO) continue;
            add(hits, curtain, p, -SPAN, curtain.fringe - FRINGE / 2, 3);
            add(hits, curtain, p, curtain.fringe - FRINGE / 2, curtain.fringe + FRINGE / 2, 0.8f);
            add(hits, curtain, p, curtain.fringe + FRINGE / 2, SPAN, 3);
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(border).at(0, -1.2f * (1 - rise), 0);
        for (int set = 0; set < 2; set++) {
            for (int i = 0; i < PANELS; i++) {
                f.bone(tall[set][i]).hide();
                f.bone(low[set][i]).hide();
            }
        }
        for (int i = 0; i < curtains.length; i++) {
            Curtain c = curtains[i];
            if (t == c.show) {
                choose(i);
                f.sound("block.amethyst_block.resonate", 0, 4, 0, 4f, 0.6f);
                f.sound("block.beacon.ambient", 0, 4, 0, 4f, 1.6f);
            }
            float p = front(c, t);
            if (!c.chosen || t < c.show || p > TO + 1) continue;
            int set = i % 2;
            float yaw = heading(c.dx, c.dz);
            float up = smooth((t - c.show) / 18f) * (p > TO - 1 ? clamp01((TO + 1 - p) / 2) : 1);
            for (int k = 0; k < PANELS; k++) {
                float across = -SPAN + (k + 0.5f) * CELL;
                if (Math.abs(across - c.door) < width / 2 + CELL * 0.3f) continue;
                boolean fringe = Math.abs(across - c.fringe) <= FRINGE / 2;
                float sway = sin(t * 0.14 + k * 0.7) * 0.18f;
                float[] at = point(c, p + (fringe ? 0 : sway), across);
                Frame.State panel = f.bone((fringe ? low : tall)[set][k]).at(at[0], -4 * (1 - up), at[1]).rotY(yaw);
                panel.visible = true;
                if ((t + k * 3) % 12 == 0) {
                    f.particle("END_ROD", at[0], fringe ? 0.9f : 4.6f + sway, at[1], 2, 0.3f);
                    f.dust(set == 0 ? 0x66FF99 : 0xCC77FF, at[0], fringe ? 0.3f : 2.2f, at[1], 4, 0.5f, 1.6f);
                }
            }
            float[] door = point(c, p, c.door);
            f.prop("spirit", "mob:allay", door[0], 3.2f + sin(t * 0.2) * 0.25f, door[1], yaw + (float) Math.PI, 1.6f);
            if (t % 3 == 0) f.particle("END_ROD", door[0], 2.4f, door[1], 2, 0.25f);
            if (t % 8 == 0) f.particle("GLOW", door[0], 0.4f, door[1], 6, 0.9f);
            if (t == c.start) {
                f.sound("entity.breeze.wind_burst", door[0], 2, door[1], 5f, 0.4f);
                f.sound("entity.allay.ambient_with_item", door[0], 3, door[1], 4f, 1.2f);
            }
            if (t > c.start && t % 16 == 0) {
                f.sound("block.amethyst_block.chime", door[0], 2, door[1], 4f, 0.6f);
                chill(f, 1, 0, 0, 14);
            }
        }
        if (t % 4 == 0) {
            frost(f, sin(t * 0.05) * 7, 6, cos(t * 0.07) * 7, 10, 3);
            f.particle("WHITE_ASH", cos(t * 0.03) * 6, 3, sin(t * 0.04) * 6, 20, 4);
        }
        if (t == 4) f.notice("The lights sweep the ground. Find the door, or hop the low fringe", 0x88FFCC);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (Curtain c : curtains) {
            if (!c.chosen || t < c.show) continue;
            float p = front(c, t);
            float a = along(c, me.pos.x, me.pos.z), o = across(c, me.pos.x, me.pos.z);
            if (p > TO || p > a + 0.9f) continue;
            float[] go;
            if (Math.abs(o - c.door) < 0.4f) {
                if (a - p > 2.5f) return Coach.NONE;
                go = point(c, p - 2.5f, c.door);
                return Coach.run(go[0], go[1], "Through the door");
            }
            go = point(c, clamp(Math.max(a, p + 2.5f), -YARD + 0.2f, YARD - 0.2f), c.door);
            return Coach.run(go[0], go[1], "Line up with the spirit");
        }
        return Coach.NONE;
    }
}
