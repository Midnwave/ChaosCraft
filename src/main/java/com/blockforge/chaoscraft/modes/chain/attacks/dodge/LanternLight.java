package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Four great lanterns hang around the yard. One throws its shutters open: turn your back as it flares,
 * then hop the low wall of light that rolls out of it.
 */
public class LanternLight extends ZoneScript {
    private static final float FAR = 11, EDGE = 8.5f, YARD = 7.5f, HANG = 6;
    private static final int CHARGE = 26, FLARE = 4;

    private int[] side, flash;
    private final List<int[]> waves = new ArrayList<>(); // {side, tick it starts rolling}
    private final List<Bone> walls = new ArrayList<>();
    private final Bone[] lamps = new Bone[4];
    private final Bone[][] shutters = new Bone[4][2];
    private final Bone[] gibbets = new Bone[4];
    private float pace;

    @Override
    protected void build() {
        int count = Math.round(stage.option("flares"));
        pace = stage.option("wave-speed") * stage.speed();
        int period = Math.max(30, Math.round(38 / stage.speed()));
        side = new int[count];
        flash = new int[count];
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            side[i] = i == 0 ? 0 : (side[i - 1] + 1 + stage.random.nextInt(3)) % 4;
            flash[i] = at;
            waves.add(new int[]{side[i], at + 6});
            // Half way through, one lantern sends a double wave
            boolean twin = i == count / 2;
            if (twin) waves.add(new int[]{side[i], at + 22});
            at += period + (twin ? 16 : 0);
        }

        for (int s = 0; s < 4; s++) {
            double a = Math.PI / 2 * s;
            gibbets[s] = bone();
            for (int e = -1; e <= 1; e += 2) {
                float x = sin(a) * FAR + cos(a) * e * 2.4f;
                float z = cos(a) * FAR - sin(a) * e * 2.4f;
                IronWorks.box(gibbets[s], "dark_oak_log", x, 5, z, 0.7f, 10, 0.7f);
                IronWorks.box(gibbets[s], "polished_blackstone", x, 0.3f, z, 1.3f, 0.6f, 1.3f);
                IronWorks.beam(gibbets[s], "dark_oak_log", x, 8, z, x - cos(a) * e * 1.4f, 9.9f,
                        z + sin(a) * e * 1.4f, 0.4f);
            }
            IronWorks.box(gibbets[s], "dark_oak_log[axis=x]", sin(a) * FAR, 10.2f, cos(a) * FAR, 6, 0.6f, 0.6f).rotY(a);
            IronWorks.box(gibbets[s], "iron_chain", sin(a) * FAR, 9.4f, cos(a) * FAR, 0.6f, 1.2f, 0.6f);
            lamps[s] = bone();
            IronWorks.lantern(lamps[s], "ochre_froglight", 0xFFD36B, 0, 2.1f);
            for (int k = 0; k < 2; k++) {
                shutters[s][k] = bone();
                IronWorks.box(shutters[s][k], "iron_block", 0, 0, 0, 1.2f, 2.8f, 0.14f);
                IronWorks.box(shutters[s][k], "netherite_block", 0, 0.8f, -0.1f, 1.2f, 0.18f, 0.08f);
                IronWorks.box(shutters[s][k], "netherite_block", 0, -0.8f, -0.1f, 1.2f, 0.18f, 0.08f);
            }
        }
        for (int i = 0; i < waves.size(); i++) {
            Bone wall = bone();
            for (int k = 0; k < 9; k++) {
                float x = -8 + k * 2;
                IronWorks.box(wall, "ochre_froglight", x, 0.14f, 0, 1.9f, 0.24f, 0.34f).glow(0xFFD36B);
                IronWorks.box(wall, "yellow_stained_glass", x, 0.4f, 0, 1.9f, 0.3f, 0.22f);
                IronWorks.box(wall, "gold_block", x + 1, 0.3f, 0, 0.14f, 0.55f, 0.4f);
            }
            walls.add(wall);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, YARD, YARD);
    }

    @Override
    public int duration() {
        return waves.get(waves.size() - 1)[1] + (int) Math.ceil(EDGE * 2 / pace) + 14;
    }

    /** How far wave w is from the middle, toward its lantern; NaN when it is not rolling. */
    private float reach(int w, int t) {
        float d = EDGE - pace * (t - waves.get(w)[1]);
        return t < waves.get(w)[1] || d < -EDGE ? Float.NaN : d;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < flash.length; i++) {
            if (t >= flash[i] && t < flash[i] + FLARE) {
                double a = Math.PI / 2 * side[i];
                hits.add(new Hit.Stare(sin(a) * FAR, cos(a) * FAR, 0, 0, 14));
            }
        }
        for (int w = 0; w < waves.size(); w++) {
            float d = reach(w, t);
            if (Float.isNaN(d)) continue;
            double a = Math.PI / 2 * waves.get(w)[0];
            float x = sin(a) * d;
            float z = cos(a) * d;
            hits.add(new Hit.Lane(x + cos(a) * 9, z - sin(a) * 9, x - cos(a) * 9, z + sin(a) * 9, 0.5f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.7f));
        for (int s = 0; s < 4; s++) {
            double a = Math.PI / 2 * s;
            float open = 0;
            for (int i = 0; i < flash.length; i++) {
                if (side[i] == s && t >= flash[i] - CHARGE && t < flash[i] + 24) {
                    open = smooth((t - flash[i] + CHARGE) / (float) CHARGE) * (1 - smooth((t - flash[i] - 14) / 10f));
                }
            }
            f.bone(gibbets[s]).at(0, -11 * (1 - rise), 0);
            float y = HANG - 11 * (1 - rise);
            f.bone(lamps[s]).at(sin(a) * FAR, y, cos(a) * FAR).rotY(a).rotZ(0.05 * sin(t * 0.09 + s));
            for (int k = 0; k < 2; k++) {
                float across = (k == 0 ? -1 : 1) * (0.6f + 1.3f * open);
                float in = FAR - 1.45f;
                f.bone(shutters[s][k]).at(sin(a) * in + cos(a) * across, y, cos(a) * in - sin(a) * across).rotY(a);
            }
            if (open > 0.1f && t % 4 == 0) {
                f.dust(0xFFE9A0, sin(a) * (FAR - 2), y, cos(a) * (FAR - 2), (int) (6 + 20 * open), 0.3f + open, 2);
            }
        }
        for (int i = 0; i < flash.length; i++) {
            double a = Math.PI / 2 * side[i];
            float x = sin(a) * (FAR - 2);
            float z = cos(a) * (FAR - 2);
            if (t == flash[i] - CHARGE) {
                f.sound("block.iron_trapdoor.open", x, HANG, z, 3f, 0.6f);
                f.sound("block.beacon.activate", x, HANG, z, 3f, 1.3f);
            }
            if (t == flash[i] - 10) f.sound("block.note_block.bell", x, HANG, z, 3f, 1.6f);
            if (t == flash[i]) {
                f.sound("item.firecharge.use", x, HANG, z, 3f, 1.4f);
                f.sound("block.amethyst_block.resonate", x, HANG, z, 3f, 1.6f);
                f.particle("END_ROD", x, HANG, z, 120, 2.5f);
                f.particle("FIREWORK", x, HANG, z, 80, 1.5f);
            }
        }
        for (int w = 0; w < waves.size(); w++) {
            float d = reach(w, t);
            Frame.State wall = f.bone(walls.get(w));
            if (Float.isNaN(d)) {
                wall.hide();
                continue;
            }
            double a = Math.PI / 2 * waves.get(w)[0];
            wall.at(sin(a) * d, 0, cos(a) * d).rotY(a);
            if (t % 3 == 0) {
                for (int k = -2; k <= 2; k++) {
                    f.particle("END_ROD", sin(a) * d + cos(a) * k * 3, 0.5f, cos(a) * d - sin(a) * k * 3, 3, 0.8f);
                }
            }
            if (t == waves.get(w)[1]) f.sound("block.amethyst_block.chime", sin(a) * d, 1, cos(a) * d, 3f, 0.6f);
        }
        if (t == 0) f.sound("block.chain.place", 0, 4, 0, 3f, 0.5f);
        if (t == flash[0] - 22) f.notice("Look away from the flare, then hop the light", 0xFFD36B);
    }

    @Override
    protected int warningColour() {
        return 0xFFD36B;
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
