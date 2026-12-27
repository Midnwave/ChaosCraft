package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A giant spiked drum-wheel with a piece of its rim missing rolls down a lane. A wheel only touches
 * the floor with the part directly under it, so the gap gives one safe stretch: its green mark.
 */
public class GallowsWheel extends DodgeScript {
    private static final float START = -24;
    private static final float END = 24;

    private Bone wheel, lane, mark;
    private float radius, width, speed, safeZ;

    @Override
    protected void build() {
        radius = 4.5f * stage.size();
        width = stage.option("wheel-width");
        speed = 0.42f * stage.speed();
        safeZ = (stage.random.nextBoolean() ? 1 : -1) * (4.5f + stage.random.nextFloat() * 2);

        double gapAt = (safeZ - START) / radius;
        double gapHalf = Math.toRadians(stage.option("gap-degrees")) / 2;

        wheel = bone();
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

        lane = bone();
        float half = width / 2 + 0.2f;
        for (float side : new float[]{-half, half}) {
            lane.add(Part.box("orange_stained_glass", side, 0.04f, 0, 0.25f, 0.06f, END - START).ghost());
        }
        mark = bone();
        mark.add(Part.box("lime_stained_glass", 0, 0.05f, safeZ, width, 0.08f, 2.2f).glow(0x55FF55).ghost());
        mark.add(Part.box("lime_concrete", 0, 0.08f, safeZ, width + 0.2f, 0.04f, 0.25f).ghost());
    }

    @Override
    public float entry() {
        return (float) Math.PI;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round((END - START) / speed) + 6;
    }

    @Override
    protected void frame(int t, Frame f) {
        float z = Math.min(END, START + speed * Math.max(0, t - stage.warn()));
        double spin = (z - START) / radius;
        Frame.State state = f.bone(wheel).at(0, radius, z).rotX(spin);
        if (t >= stage.warn()) state.danger();

        if (t == 0) f.sound("block.chain.place", 0, 1, START, 3f, 0.5f);
        if (t == stage.warn()) f.sound("entity.iron_golem.damage", 0, 1, START, 3f, 0.5f);
        if (t >= stage.warn() && t % 6 == 0) {
            f.sound("block.anvil.land", 0, 0, z, 0.7f, 0.5f);
            f.particle("CAMPFIRE_COSY_SMOKE", 0, 0.3f, z, 6, width / 3);
            f.particle("CRIT", 0, 0.2f, z, 14, width / 3);
        }
        if (t % 8 == 0) f.dust(0x55FF55, 0, 0.4f, safeZ, 8, 0.8f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return Coach.go(0, safeZ, "Stand on the green mark, or get out of the lane");
    }
}
