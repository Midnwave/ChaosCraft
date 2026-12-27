package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A candyfloss cloud rains rock-hard sprinkles on the whole yard. Only one of the four giant
 * umbrellas opens before each shower, and later on the wind carries it off.
 */
public class BrollyShower extends DodgeScript {
    private static final float YARD = 8;
    private static final float RING = 4.5f;
    private static final float CANOPY = 2.2f;

    private Bone cloud, storm, rain, fence;
    private Bone[] poles, open, shut;
    private final Vector3f eye = new Vector3f(0, 40, 0);
    private final List<Integer> picks = new ArrayList<>();
    private float size, offset;
    private int showers, every, first, drift;

    @Override
    protected void build() {
        size = stage.size();
        showers = Math.round(stage.option("showers"));
        every = Math.max(40, Math.round(stage.option("shower-every") / stage.speed()));
        first = stage.warn() + 40;
        offset = (float) (stage.random.nextDouble() * Math.PI * 2);
        drift = stage.random.nextBoolean() ? 1 : -1;
        int at = stage.random.nextInt(4);
        for (int i = 0; i < showers; i++) {
            picks.add(at);
            int hop = every >= 50 ? 1 + stage.random.nextInt(3) : (stage.random.nextBoolean() ? 1 : 3);
            at = (at + hop) % 4;
        }
        poles = new Bone[4];
        open = new Bone[4];
        shut = new Bone[4];
        String[] colours = {"red_wool", "yellow_wool", "lime_wool", "purple_wool"};
        for (int i = 0; i < 4; i++) {
            poles[i] = bone();
            FluffyShapes.add(poles[i], "iron_block", 0, 1.75f, 0, 0.18f, 3.3f, 0.18f);
            FluffyShapes.add(poles[i], "brown_concrete", 0.22f, 0.15f, 0, 0.6f, 0.2f, 0.2f);
            FluffyShapes.add(poles[i], "brown_concrete", 0.45f, 0.35f, 0, 0.2f, 0.35f, 0.2f);
            float r = CANOPY * size;
            open[i] = bone();
            FluffyShapes.disc(open[i], colours[i], 0, 3.2f, 0, r, 0.22f);
            FluffyShapes.disc(open[i], "white_wool", 0, 3.45f, 0, r * 0.72f, 0.3f);
            FluffyShapes.disc(open[i], colours[i], 0, 3.72f, 0, r * 0.4f, 0.3f);
            FluffyShapes.add(open[i], "gold_block", 0, 4.0f, 0, 0.2f, 0.35f, 0.2f);
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4;
                FluffyShapes.add(open[i], "white_wool", sin(a) * r * 0.95f, 3.0f, cos(a) * r * 0.95f, 0.35f, 0.3f, 0.35f);
            }
            shut[i] = bone();
            for (int k = 0; k < 5; k++) {
                float w = 0.75f - k * 0.13f;
                FluffyShapes.add(shut[i], k % 2 == 0 ? colours[i] : "white_wool", 0, 2.1f + k * 0.42f, 0, w, 0.44f, w);
            }
        }
        cloud = bone();
        storm = bone();
        for (int k = 0; k < 7; k++) {
            float a = k * 0.9f, r = k == 0 ? 0 : 3.2f;
            FluffyShapes.ball(cloud, k % 2 == 0 ? "pink_wool" : "white_wool", sin(a) * r, k % 3 * 0.3f, cos(a) * r,
                    k == 0 ? 2.2f : 1.5f);
        }
        for (int side = -1; side <= 1; side += 2) {
            storm.add(FluffyShapes.box("black_concrete", side * 0.9f, 0.3f, 2.25f, 0.45f, 0.6f, 0.3f));
            storm.add(FluffyShapes.box("black_concrete", side * 0.9f, 1.0f, 2.25f, 1.0f, 0.22f, 0.3f).rotZ(side * 0.45));
        }
        storm.add(FluffyShapes.box("black_concrete", 0, -0.55f, 2.25f, 1.2f, 0.35f, 0.3f));
        rain = bone();
        String[] sprinkle = {"red_concrete", "yellow_concrete", "lime_concrete", "cyan_concrete", "magenta_concrete"};
        for (int k = 0; k < 70; k++) {
            double a = k * 2.39996, r = Math.sqrt(k / 70.0) * YARD;
            rain.add(FluffyShapes.box(sprinkle[k % 5], (float) (Math.sin(a) * r), (k * 7 % 11) * 0.22f,
                    (float) (Math.cos(a) * r), 0.14f, 0.55f, 0.14f).rotZ(k * 0.7));
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return first + (showers - 1) * every + 30;
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone canopy : open) if (canopy == bone) return true;
        return false;
    }

    private int lands(int shower) {
        return first + shower * every;
    }

    /** The shower being waited for at a tick (or the one falling). */
    private int current(int t) {
        for (int i = 0; i < showers; i++) if (t <= lands(i) + 5) return i;
        return showers;
    }

    /** Where umbrella i stands; the open one drifts on the wind in the later showers. */
    private float[] spot(int i, int t) {
        float a = offset + i * (float) Math.PI / 2;
        for (int shower = Math.min(showers, 3); shower < showers; shower++) {
            // Every umbrella drifts together so they never cross
            float from = lands(shower - 1) + 10;
            float run = Math.max(0, Math.min(t - from, every - 16));
            a += drift * run * 0.022f;
        }
        return new float[]{sin(a) * RING, cos(a) * RING};
    }

    @Override
    protected void frame(int t, Frame f) {
        int shower = current(t);
        int left = shower < showers ? lands(shower) - t : 100;
        boolean falling = shower < showers && left <= 0;
        float rise = smooth(t / 14f);
        for (int i = 0; i < 4; i++) {
            float[] at = spot(i, t);
            boolean isOpen = shower < showers && picks.get(shower) == i && t >= stage.warn() - 24;
            float y = -4.5f * (1 - rise);
            f.bone(poles[i]).at(at[0], y, at[1]);
            Frame.State canopy = f.bone(open[i]).at(at[0], y, at[1]).rotY(t * 0.03);
            Frame.State closed = f.bone(shut[i]).at(at[0], y, at[1]);
            if (isOpen) closed.hide();
            else canopy.hide();
            boolean opened = isOpen && (shower == 0 ? t == stage.warn() - 24
                    : t == lands(shower - 1) + 6);
            if (opened) {
                f.sound("item.armor.equip_elytra", at[0], 3, at[1], 3f, 1.4f);
                f.particle("HAPPY_VILLAGER", at[0], 3.4f, at[1], 20, 1.4f);
            }
        }
        float x = sin(t * 0.04) * 0.6f;
        f.bone(cloud).at(x, 10 + sin(t * 0.09) * 0.3f, 0).scale(left < 14 && left > -5 ? 1.25f : 1);
        Frame.State face = f.bone(storm).at(x, 10 + sin(t * 0.09) * 0.3f, 0);
        face.rotY((float) Math.atan2(stage.target.pos.x, stage.target.pos.z));
        if (left >= 14) face.scale(0.8f);
        else face.scale(1.3f);

        if (falling) {
            float k = -left / 5f;
            f.bone(rain).at(0, 6 * (1 - k), 0).rotY(shower * 1.3);
            f.hit(new Hit.Gaze(eye, 0, 0, 14));
        } else if (left <= 5) {
            f.bone(rain).at(0, 6 + left * 0.7f, 0).rotY(shower * 1.3);
        } else {
            f.bone(rain).hide();
        }

        if (shower < showers) {
            if (left == 30 || left == 20 || left == 10) {
                f.sound("block.note_block.chime", 0, 4, 0, 3f, 2f - left / 30f);
            }
            if (left == 16) f.sound("entity.breeze.inhale", 0, 8, 0, 3f, 0.8f);
            if (left == 0) {
                f.sound("block.amethyst_cluster.break", 0, 1, 0, 3f, 0.7f);
                f.sound("weather.rain.above", 0, 3, 0, 3f, 1.4f);
                for (int k = 0; k < 10; k++) {
                    double a = k * 0.63;
                    FluffyShapes.confetti(f, sin(a) * 5.5f, 0.3f, cos(a) * 5.5f, 0.8f, 2);
                }
            }
            if (shower == 3 && left == every - 12) f.notice("The wind is taking them!", 0x99DDFF);
        }
        if (t == stage.warn() - 20) f.notice("Get under the open brolly!", 0xFF88CC);
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int shower = current(t);
        if (shower >= showers) return Coach.NONE;
        float[] at = spot(picks.get(shower), t);
        return Coach.go(at[0], at[1], "Under the open brolly!");
    }
}
