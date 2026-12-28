package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.Route;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Those who went through the ice are still skating on it. They carve their figures of eight round the
 * coldest of you, and every line a blade has cut splits a moment behind them: hop it.
 */
public class GhostSkaters extends ZoneScript {
    private static final float YARD = 11, RIM = 10.9f;
    private static final int STEP = 4, SPLIT = 2, MOST = 4;

    private int skaters, delay, length;
    /** centre x, centre z, turn, start */
    private float[][] figures;
    private final Bone[] bodies = new Bone[MOST + 1], legs = new Bone[MOST + 1];
    private final Bone[][] cuts = new Bone[MOST + 1][];
    private Route route;

    @Override
    protected void build() {
        skaters = Math.round(stage.option("skaters"));
        delay = Math.max(14, Math.round(stage.option("delay-ticks") / stage.speed()));
        length = Math.round(stage.option("seconds") * 20 / stage.speed());
        length = Math.max(220, length);
        figures = new float[skaters][];
        Actor coldest = ColdKit.coldest(stage);
        for (int i = 0; i < skaters; i++) {
            float a = (float) (stage.random.nextDouble() * Math.PI * 2);
            float far = i == 0 ? 0 : 3.5f;
            figures[i] = new float[]{coldest.pos.x + sin(a) * far, coldest.pos.z + cos(a) * far,
                    (float) (stage.random.nextDouble() * Math.PI * 2), i == 0 ? -0.5f : i * 1.7f};
        }
        rail(Fence.circle(0, 0, YARD));
        String[] scarves = {"red_wool", "green_wool", "yellow_wool", "purple_wool", "orange_wool"};
        // One more than asked: the last one goes round the edge
        for (int i = 0; i <= skaters; i++) {
            Bone body = bodies[i] = bone();
            box(body, "light_blue_stained_glass", 0, 1.2f, 0, 0.6f, 0.85f, 0.36f);
            box(body, "white_stained_glass", 0, 1.9f, 0, 0.44f, 0.44f, 0.44f);
            box(body, scarves[i], 0, 1.62f, 0, 0.66f, 0.16f, 0.44f);
            box(body, scarves[i], 0.1f, 1.5f, -0.45f, 0.16f, 0.12f, 0.6f);
            box(body, "light_blue_stained_glass", -0.55f, 1.35f, 0, 0.55f, 0.14f, 0.14f).rotZ(0.4);
            box(body, "light_blue_stained_glass", 0.55f, 1.35f, 0, 0.55f, 0.14f, 0.14f).rotZ(-0.4);
            Bone pair = legs[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                beam(pair, "light_blue_stained_glass", side * 0.18f, 0.8f, 0, side * 0.24f, 0.14f, side * 0.25f, 0.2f);
                box(pair, "iron_block", side * 0.24f, 0.07f, side * 0.25f, 0.06f, 0.1f, 0.6f);
            }
            int bars = delay / STEP + 2;
            cuts[i] = new Bone[bars];
            for (int k = 0; k < bars; k++) {
                cuts[i][k] = bone();
                bar(cuts[i][k], "packed_ice", 0.2f);
            }
        }
    }

    /** Where skater i is on tick t. */
    private float[] path(int i, int t) {
        float age = Math.max(0, t - stage.warn()) * stage.speed();
        if (i == skaters) {
            double a = age * Math.PI * 2 / 130 + figures[0][2];
            return new float[]{sin(a) * RIM, cos(a) * RIM};
        }
        float[] figure = figures[i];
        double u = age * Math.PI * 2 / (150 + i * 24) + figure[3];
        float along = sin(u) * 6.5f * stage.size(), across = sin(u * 2) * 3.2f * stage.size();
        float c = cos(figure[2]), s = sin(figure[2]);
        float x = figure[0] + along * c + across * s, z = figure[1] - along * s + across * c;
        float out = length(x, z);
        if (out > YARD - 0.5f) {
            x *= (YARD - 0.5f) / out;
            z *= (YARD - 0.5f) / out;
        }
        return new float[]{x, z};
    }

    @Override
    public int duration() {
        return stage.warn() + length + delay + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        int cut = t - delay;
        if (cut - SPLIT < stage.warn() || cut > stage.warn() + length) return zones;
        for (int i = 0; i <= skaters; i++) {
            // A short, narrow piece, so that one hop clears it
            float[] from = path(i, cut - SPLIT), to = path(i, cut);
            zones.add(new Hit.Lane(from[0], from[1], to[0], to[1], 0.5f, 0, 0.55f));
        }
        return zones;
    }

    @Override
    protected int lead() {
        return Math.max(12, Math.min(20, delay));
    }

    /** Hop a line in place where one hop will do, and step out from where they cross. */
    @Override
    public Coach coach(int t, Actor me) {
        if (route == null) route = new Route(this::at);
        return route.steer(t, me, leash(t), Coach.NONE);
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        boolean over = t > stage.warn() + length;
        for (int i = 0; i <= skaters; i++) {
            float[] at = path(i, t), ahead = path(i, t + 2);
            float face = heading(ahead[0] - at[0], ahead[1] - at[1]);
            float fade = over ? 1 - smooth((t - stage.warn() - length) / 20f) : rise;
            float lean = t < stage.warn() ? 0 : 0.18f * sin(t * 0.14 + i * 2);
            f.bone(bodies[i]).at(at[0], 0, at[1]).rotY(face).rotZ(lean).rotX(0.2).scale(fade);
            f.bone(legs[i]).at(at[0], 0, at[1]).rotY(face).rotZ(lean * 0.6f).scale(fade);
            int bars = cuts[i].length;
            // Pieces of the line cut and not yet split, newest first
            int newest = Math.floorDiv(t - stage.warn(), STEP) * STEP + stage.warn();
            for (int k = 0; k < bars; k++) {
                int end = newest - k * STEP;
                if (end - STEP < stage.warn() || t - end > delay || end > stage.warn() + length) {
                    f.bone(cuts[i][k]).hide();
                    continue;
                }
                float[] from = path(i, end - STEP), to = path(i, end);
                stretch(f, cuts[i][k], from[0], 0.06f, from[1], to[0], 0.06f, to[1]);
            }
            int due = t - delay;
            if (due - STEP >= stage.warn() && due <= stage.warn() + length && t % 3 == 0) {
                float[] crack = path(i, due);
                f.particle("ITEM_SNOWBALL", crack[0], 0.3f, crack[1], 7, 0.3f);
                f.particle("SNOWFLAKE", crack[0], 0.4f, crack[1], 4, 0.3f);
                if (t % 9 == 0) f.sound("block.glass.break", crack[0], 0.3f, crack[1], 1.2f, 1.5f);
            }
            if (t % 12 == i * 2 && t > stage.warn() && !over) f.sound("block.grindstone.use", at[0], 0.3f, at[1], 0.7f, 1.9f);
        }
        if (t >= stage.warn() && t % 30 == 0) {
            for (Actor actor : stage.actors) {
                for (Hit hit : at(t)) {
                    if (HitMath.touches(hit, null, actor, List.of())) {
                        ColdKit.freeze(f, actor, 5);
                        break;
                    }
                }
            }
        }
        if (t % 4 == 0) frost(f, sin(t * 0.06) * 7, 3.5f, cos(t * 0.06) * 7, 8, 2.5f);
        if (t == 2) f.notice("Hop the lines their blades leave", 0x9FE8FF);
    }
}
