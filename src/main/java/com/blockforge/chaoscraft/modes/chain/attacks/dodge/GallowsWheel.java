package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * Giant spiked wheels, one after another, down a chained-off lane. A wheel only touches the floor with
 * the part directly under it, so each one's missing piece gives a single safe stretch. The next stretch
 * is only marked once the wheel before it has gone past, so you have to run for it.
 */
public class GallowsWheel extends DodgeScript {
    private static final float START = -24;
    private static final float END = 24;
    private static final float LANE_LENGTH = 12;

    private Bone[] wheels, marks;
    private float[] safe;
    private float radius, width, speed, under;
    private int apart;

    @Override
    protected void build() {
        radius = 4.5f * stage.size();
        width = stage.option("wheel-width");
        speed = 0.42f * stage.speed();
        // How far either side of its axle the rim is low enough to catch a standing player
        under = (float) Math.sqrt(radius * radius - (radius - 1.8f) * (radius - 1.8f));
        apart = Math.round((2 * under + 8.5f) / speed + 40);

        int count = Math.round(stage.option("wheels"));
        wheels = new Bone[count];
        marks = new Bone[count];
        safe = new float[count];
        for (int w = 0; w < count; w++) {
            safe[w] = w == 0 ? (stage.random.nextBoolean() ? 1 : -1) * (4.5f + stage.random.nextFloat() * 2)
                    : next(safe[w - 1]);
            wheels[w] = wheel((safe[w] - START) / radius);
            marks[w] = bone();
            marks[w].add(Part.box("lime_stained_glass", 0, 0.05f, safe[w], width, 0.08f, 2.2f).glow(0x55FF55).ghost());
            marks[w].add(Part.box("lime_concrete", 0, 0.08f, safe[w], width + 0.2f, 0.04f, 0.25f).ghost());
        }
        rail(fence(0));
    }

    /** A few blocks on from the last safe stretch, staying inside the lane. */
    private float next(float last) {
        float step = 4 + stage.random.nextFloat() * 4;
        float to = stage.random.nextBoolean() ? last + step : last - step;
        if (Math.abs(to) > 8.5f) to = last - Math.signum(to - last) * step;
        return to;
    }

    private Bone wheel(double gapAt) {
        double gapHalf = Math.toRadians(stage.option("gap-degrees")) / 2;
        Bone wheel = bone();
        int bars = (int) Math.round(2 * Math.PI * radius / 0.95);
        float barLength = (float) (2 * Math.PI * radius / bars) * 1.06f;
        for (int i = 0; i < bars; i++) {
            double beta = 2 * Math.PI * i / bars;
            if (Math.abs(wrap(beta - gapAt)) < gapHalf) continue;
            float y = -radius * cos(beta);
            float z = radius * sin(beta);
            wheel.add(Part.box(i % 2 == 0 ? "iron_block" : "polished_deepslate", 0, y, z, width, 0.34f, barLength)
                    .rotX(-beta));
            // Rim bands on both sides, and a spike on every third bar
            for (float side : new float[]{-width / 2, width / 2}) {
                wheel.add(Part.box("netherite_block", side, y, z, 0.28f, 0.6f, barLength).rotX(-beta).ghost());
            }
            if (i % 3 == 0) {
                wheel.add(Part.box("pointed_dripstone[vertical_direction=down,thickness=tip]",
                        0, -(radius + 0.4f) * cos(beta), (radius + 0.4f) * sin(beta), 0.8f, 0.8f, 0.8f)
                        .rotX(-beta).ghost());
            }
        }
        for (float side : new float[]{-width / 2, width / 2}) {
            for (int i = 0; i < 4; i++) {
                double a = Math.PI * i / 4;
                wheel.add(Shapes.beam("polished_blackstone",
                        new Vector3f(side, -radius * cos(a), radius * sin(a)),
                        new Vector3f(side, radius * cos(a), -radius * sin(a)), 0.22f).ghost());
            }
        }
        for (Part part : Shapes.orb("netherite_block", 0.7f)) wheel.add(part.ghost());
        return wheel;
    }

    @Override
    public float entry() {
        return (float) Math.PI;
    }

    @Override
    public Fence fence(int t) {
        // Just inside the rim, so that even straining at the chain there is no standing beside the wheel
        return Fence.box(0, 0, width / 2 - 0.2f, LANE_LENGTH);
    }

    @Override
    public int duration() {
        return stage.warn() + (wheels.length - 1) * apart + Math.round((END - START) / speed) + 6;
    }

    private float zOf(int wheel, int t) {
        return Math.min(END, START + speed * Math.max(0, t - stage.warn() - wheel * apart));
    }

    private boolean past(int wheel, int t) {
        return zOf(wheel, t) > safe[wheel] + under + 0.3f;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        for (int w = 0; w < wheels.length; w++) {
            float z = zOf(w, t);
            int starts = warn + w * apart;
            Frame.State state = f.bone(wheels[w]).at(0, radius, z).rotX((z - START) / radius);
            boolean shown = t >= (w == 0 ? 0 : starts - 20) && z < END;
            if (!shown) state.hide();
            else if (t >= starts) state.danger();
            boolean marked = (w == 0 || past(w - 1, t)) && !past(w, t);
            f.bone(marks[w]).scale(marked ? 1 : 0);
            if (marked && t % 8 == 0) f.dust(0x55FF55, 0, 0.4f, safe[w], 8, 0.8f, 1.4f);
            if (t == starts - 20 || w == 0 && t == 0) f.sound("block.chain.place", 0, 1, START, 3f, 0.5f);
            if (t == starts) f.sound("entity.iron_golem.damage", 0, 1, START, 3f, 0.5f);
            if (t >= starts && z < END && t % 6 == 0) {
                f.sound("block.anvil.land", 0, 0, z, 0.7f, 0.5f);
                f.particle("CAMPFIRE_COSY_SMOKE", 0, 0.3f, z, 6, width / 3);
                f.particle("CRIT", 0, 0.2f, z, 14, width / 3);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int current = 0;
        while (current < wheels.length - 1 && past(current, t)) current++;
        return Coach.run(0, safe[current], "Run to the green mark before the wheel gets there");
    }
}
