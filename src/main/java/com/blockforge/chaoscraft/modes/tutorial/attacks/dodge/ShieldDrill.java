package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A confetti cannon keeps firing while a padded shield wheels slowly from side to side. Keep the shield
 * between you and the cannon.
 */
class ShieldDrill extends Lesson {
    private static final float CANNON = 11f;
    private static final float LINE = 2.2f;
    private static final float SWAY = 3.4f;

    private Bone cannon, barrel, shield, safe, charge;
    private int shots, every;
    private float width;
    private final Vector3f eye = new Vector3f(0, 2.1f, CANNON);
    private float side;

    @Override
    protected void build() {
        shots = Math.round(stage.option("shots"));
        every = beat(stage.option("shot-ticks"), 30);
        width = stage.option("shield-width") * stage.size();
        side = stage.random.nextBoolean() ? 1 : -1;

        shield = bone();
        shield.add(Part.box("white_wool", 0, 1.35f, 0, width, 2.5f, 0.35f).ghost());
        for (int i = 0; i < 3; i++) {
            float s = 1.5f - i * 0.5f;
            shield.add(Props.box(i % 2 == 0 ? "red_wool" : "white_wool", 0, 1.35f, 0.2f + i * 0.02f, s, s, 0.04f));
        }
        shield.add(Props.box("oak_planks", 0, 2.7f, 0, width + 0.2f, 0.22f, 0.5f));
        for (int k = -1; k <= 1; k += 2) {
            shield.add(Props.box("stripped_oak_log", k * width / 2, 1.35f, 0, 0.24f, 2.7f, 0.5f));
            shield.add(Props.box("black_concrete", k * width / 3, 0.22f, 0, 0.24f, 0.44f, 0.75f));
            shield.add(Props.box("black_concrete", k * width / 3, 0.22f, 0, 0.25f, 0.44f, 0.75f).rotX(Math.PI / 4));
        }
        cannon = bone();
        for (int k = -1; k <= 1; k += 2) {
            for (int i = 0; i < 4; i++) {
                cannon.add(Props.box("dark_oak_planks", k * 1.0f, 0.8f, 0, 0.3f + i * 0.002f, 1.45f, 0.4f)
                        .rotX(Math.PI / 4 * i));
            }
            cannon.add(Props.box("gold_block", k * 1.05f, 0.8f, 0, 0.4f, 0.4f, 0.4f));
        }
        cannon.add(Props.box("spruce_planks", 0, 0.85f, 0, 1.7f, 0.35f, 1.1f));
        // The mouth looks along +z of the barrel
        barrel = bone();
        for (int i = 0; i < 6; i++) {
            float s = 0.95f + i * 0.05f;
            barrel.add(Props.box(i % 2 == 0 ? "purple_concrete" : "magenta_concrete", 0, 0, -0.8f + i * 0.45f,
                    s, s, 0.45f));
        }
        barrel.add(Props.box("gold_block", 0, 0, 1.75f, 1.45f, 1.45f, 0.22f));
        barrel.add(Props.box("black_concrete", 0, 0, 1.85f, 0.9f, 0.9f, 0.06f));
        charge = bone();
        for (Part part : Shapes.orb("shroomlight", 0.42f)) charge.add(part.ghost());
        safe = bone().add(Props.box("lime_stained_glass", 0, 0.04f, 0, width * 0.8f, 0.05f, 1.2f));
        rail(fence(0));
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == shield;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 7);
    }

    private int shot(int i) {
        return stage.warn() + 10 + i * every;
    }

    @Override
    public int duration() {
        return shot(shots - 1) + 30;
    }

    /** Where the shield stands: it starts off to one side and rolls across and back. */
    private float shieldX(int t) {
        return side * SWAY * cos(Math.PI * 2 * Math.max(0, t - stage.warn()) / (every * 5.0));
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < shots; i++) {
            if (t == shot(i) || t == shot(i) + 1) return List.of(new Hit.Gaze(new Vector3f(eye), 0, 0, 14));
        }
        return List.of();
    }

    /** The spot right behind the shield, as the cannon sees it. */
    private float[] shadow(float x) {
        float dx = x;
        float dz = LINE - CANNON;
        float length = (float) Math.hypot(dx, dz);
        return new float[]{x + dx / length * 1.2f, LINE + dz / length * 1.2f};
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        float x = shieldX(t);
        f.bone(shield).at(x, -3 * (1 - rise), LINE);
        float[] spot = shadow(x);
        f.bone(safe).at(spot[0], 0, spot[1]).scale(rise);

        int next = 0;
        while (next < shots - 1 && t > shot(next) + 3) next++;
        int until = shot(next) - t;
        float yaw = (float) Math.atan2(stage.target.pos.x, stage.target.pos.z - CANNON);
        float recoil = until <= 0 && until > -8 ? (8 + until) / 8f * 0.55f : 0;
        f.bone(cannon).at(0, -4 * (1 - rise), CANNON);
        f.bone(barrel).at(-sin(yaw) * recoil, 1.9f - 4 * (1 - rise), CANNON - cos(yaw) * recoil).rotY(yaw);
        Frame.State glow = f.bone(charge);
        if (until > 0 && until <= 16) {
            glow.at(sin(yaw) * 2.1f, 1.9f, CANNON + cos(yaw) * 2.1f).scale(1 - until / 18f).rotY(t * 0.3);
            if (t % 3 == 0) {
                for (int k = 1; k < 10; k++) {
                    f.dust(0xFF60D0, lerp(0, stage.target.pos.x, k / 10f), 1.6f, lerp(CANNON, stage.target.pos.z, k / 10f),
                            1, 0.05f, 1f);
                }
            }
        } else {
            glow.hide();
        }
        if (until == 16) f.sound("block.note_block.bit", 0, 2, CANNON, 3f, 0.6f);
        if (until == 8) f.sound("block.note_block.bit", 0, 2, CANNON, 3f, 1.2f);
        if (until == 0) {
            f.sound("entity.firework_rocket.large_blast", 0, 2, CANNON, 3f, 0.9f);
            f.sound("entity.generic.explode", 0, 2, CANNON, 1f, 1.6f);
            int[] colours = {0xFF4060, 0x40C0FF, 0xFFE040, 0x60FF80};
            for (int k = 0; k < 24; k++) {
                float s = k / 24f;
                for (int c = 0; c < 4; c++) {
                    float spread = (c - 1.5f) * s * 4;
                    f.dust(colours[c], lerp(0, stage.target.pos.x, s * 1.4f) + spread, 1.6f - s * 0.6f,
                            lerp(CANNON, stage.target.pos.z, s * 1.4f), 2, 0.3f, 1.5f);
                }
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int next = 0;
        while (next < shots - 1 && t > shot(next) + 1) next++;
        float[] spot = shadow(shieldX(Math.min(shot(next), t + 6)));
        return Coach.run(spot[0], spot[1], "Get behind the shield");
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
