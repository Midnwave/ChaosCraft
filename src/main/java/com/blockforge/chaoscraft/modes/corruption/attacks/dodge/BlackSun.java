package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A black sun rises and moves about the sky. Purple corona: do not look at it. White corona: do not
 * look away. All the while the floor rots under your feet, so walk backwards and sideways.
 */
public class BlackSun extends Planned {
    private static final float AWAY = 13;

    private Bone orb, dark, light, mark;
    private boolean[] eclipse;
    private float[] azimuth;
    private int phases, stare;
    private final float[] rot = new float[2];

    @Override
    protected void build() {
        phases = Math.round(stage.option("phases"));
        stare = Math.round(stage.option("stare-ticks"));
        eclipse = new boolean[phases];
        azimuth = new float[phases];
        float a = 0;
        for (int i = 0; i < phases; i++) {
            eclipse[i] = i == 0 || (i == 1 ? false : stage.random.nextBoolean());
            if (i > 0) a += (stage.random.nextBoolean() ? 1 : -1) * (1.2f + stage.random.nextFloat() * 1.4f);
            azimuth[i] = a;
            float[] at = place(i);
            plan(glare(i), stare, eclipse[i] ? new Hit.Stare(at[0], at[1], 0, 0, 12)
                    : new Hit.Unseen(at[0], at[1], 0, 0, 12));
        }
        float r = 2 * stage.size();
        orb = bone();
        for (Part part : Shapes.sphere("black_concrete", r, 60)) orb.add(part.ghost());
        dark = bone();
        light = bone();
        for (int i = 0; i < 16; i++) {
            double b = Math.PI * 2 * i / 16;
            float out = r + (i % 2 == 0 ? 1.1f : 0.7f);
            dark.add(Glitch.box(i % 2 == 0 ? "crying_obsidian" : "purple_concrete", sin(b) * out, cos(b) * out, 0,
                    0.45f, i % 2 == 0 ? 1.6f : 0.9f, 0.3f).rotZ(-b));
            light.add(Glitch.box(i % 2 == 0 ? "sea_lantern" : "white_concrete", sin(b) * out, cos(b) * out, 0,
                    0.45f, i % 2 == 0 ? 1.6f : 0.9f, 0.3f).rotZ(-b));
        }
        mark = bone();
        Glitch.hoop(mark, "sculk", 1.9f * stage.size(), 16, 0.4f, 0.07f);
        for (int i = 0; i < 8; i++) {
            double b = Math.PI / 4 * i;
            mark.add(Glitch.box("sculk_vein[down=true]", sin(b) * 0.9f, 0.08f, cos(b) * 0.9f, 0.9f, 0.04f, 0.9f).rotY(b));
        }
        yard(Fence.circle(0, 0, 8));
    }

    private float[] place(int phase) {
        return new float[]{sin(azimuth[phase]) * AWAY, cos(azimuth[phase]) * AWAY};
    }

    private int period() {
        return stage.warn() + stare + 4;
    }

    private int glare(int phase) {
        return 4 + stage.warn() + phase * period();
    }

    @Override
    public int duration() {
        return glare(phases - 1) + stare + 14;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - 4;
        boolean on = since >= 0 && since / period() < phases;
        int i = since < 0 ? 0 : Math.min(phases - 1, since / period());
        int into = on ? since % period() : 0;
        if (on && into == 8) {
            rot[0] = stage.target.pos.x;
            rot[1] = stage.target.pos.z;
            plan(t + stage.warn() - 2, 3, new Hit.Circle(rot[0], rot[1], 1.9f * stage.size(), 0, 2.4f));
        }
        float rise = smooth(t / 24f);
        float a = i == 0 ? azimuth[0] : lerp(azimuth[i - 1], azimuth[i], smooth(into / 14f));
        float x = sin(a) * AWAY, z = cos(a) * AWAY, y = 6.5f * rise - 3 * (1 - rise);
        float yaw = (float) Math.atan2(-x, -z);
        boolean looking = on && into >= stage.warn();
        Glitch.pose(f, orb).at(x, y, z).rotY(t * 0.02).scale(looking ? 1.1f : 1);
        boolean purple = eclipse[i];
        Frame.State corona = Glitch.pose(f, purple ? dark : light).at(x, y, z).rotY(yaw).rotZ(t * (purple ? 0.03 : -0.03));
        f.bone(purple ? light : dark).hide();
        corona.scale(!on ? 0.6f : looking ? 1.25f + 0.08f * sin(t * 0.9) : 0.75f + 0.3f * smooth(into / (float) stage.warn()));
        if (on && into == 4) {
            f.notice(purple ? "PURPLE: LOOK AWAY" : "WHITE: KEEP YOUR EYES ON IT", purple ? Glitch.PURPLE : Glitch.WHITE);
            f.sound(purple ? "entity.enderman.stare" : "block.beacon.power_select", x * 0.6f, 4, z * 0.6f, 3f,
                    purple ? 0.5f : 1.5f);
        }
        if (looking && into == stage.warn()) f.sound("entity.warden.sonic_boom", x * 0.6f, 4, z * 0.6f, 2f, purple ? 0.6f : 1.4f);
        if (looking && t % 3 == 0) {
            for (int k = 2; k < 9; k++) {
                f.dust(purple ? Glitch.PURPLE : Glitch.WHITE, x * k / 10f, y * k / 10f + 0.5f, z * k / 10f, 1, 0.6f, 1.6f);
            }
        }
        boolean rotting = on && into >= 8 && into < 8 + stage.warn() + 4;
        if (rotting) Glitch.pose(f, mark).at(rot[0], into >= 6 + stage.warn() ? 0.4f : 0, rot[1]).rotY(t * 0.05);
        else f.bone(mark).hide();
        if (on && into == 6 + stage.warn()) {
            f.particle("SCULK_SOUL", rot[0], 0.6f, rot[1], 14, 0.9f);
            f.sound("block.sculk_catalyst.bloom", rot[0], 0.5f, rot[1], 2f, 0.6f);
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
