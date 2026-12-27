package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * An idol with a face on each side spins and stops. The blue face must be watched and the red face
 * must never be seen, and some of its stops send a ripple along the floor to be jumped.
 */
class TwoFacedIdol extends Dart {
    private static final float RING = 7;
    private static final float[] PLINTHS = {0, 1.75f, PI, -1.75f};

    private Bone idol, plinths;
    private int[] perch;
    private boolean[] blue, ripple;

    @Override
    protected void build() {
        int n = count("turns");
        perch = new int[n + 1];
        blue = new boolean[n];
        ripple = new boolean[n];
        perch[1] = 0;
        for (int i = 0; i < n; i++) {
            if (i > 0) perch[i + 1] = (perch[i] + 1 + stage.random.nextInt(3)) % 4;
            blue[i] = stage.random.nextBoolean();
            ripple[i] = i == 2 || i > 2 && stage.random.nextFloat() < 0.45f;
        }
        blue[0] = false;
        if (n > 1) blue[1] = true;
        idol = bone();
        idol.add(block("polished_blackstone_bricks", 0, 0.6f, 0, 1.6f, 1.2f, 1.4f));
        idol.add(block("chiseled_polished_blackstone", 0, 2.4f, 0, 2.4f, 2.4f, 1.6f));
        idol.add(block("gold_block", 0, 3.8f, 0, 2.7f, 0.35f, 1.9f));
        for (float side : new float[]{-1, 1}) {
            idol.add(block("gilded_blackstone", side * 1.4f, 2.4f, 0, 0.45f, 1.6f, 0.9f));
            idol.add(block("bone_block", side * 0.95f, 4.5f, 0, 0.35f, 1.1f, 0.35f).rotZ(-side * 0.4));
        }
        // Blue on the face at +z, red on the face at -z
        face(1, "lapis_block", "sea_lantern", 0x33CCFF);
        face(-1, "red_nether_bricks", "redstone_block", 0xFF1111);
        plinths = bone();
        for (float a : PLINTHS) {
            plinths.add(block("deepslate_tiles", sin(a) * RING, 0.3f, cos(a) * RING, 2.4f, 0.6f, 2.4f));
        }
        rail(fence(0));
    }

    private void face(int side, String skin, String eye, int glow) {
        float z = side * 0.86f;
        idol.add(block(skin, 0, 2.4f, side * 0.82f, 2.1f, 2.1f, 0.14f));
        idol.add(block(eye, -0.5f, 2.85f, z + side * 0.07f, 0.55f, 0.4f, 0.08f).glow(glow));
        idol.add(block(eye, 0.5f, 2.85f, z + side * 0.07f, 0.55f, 0.4f, 0.08f).glow(glow));
        idol.add(block("black_concrete", 0, 1.8f, z + side * 0.06f, 1.2f, side > 0 ? 0.25f : 0.6f, 0.06f));
    }

    private int spin() {
        return ticks(24, 19);
    }

    private int gaze() {
        return ticks(stage.option("face-ticks"), 16);
    }

    private int holds(int i) {
        return stage.warn() + spin() + i * (spin() + gaze());
    }

    @Override
    public int duration() {
        return holds(count("turns") - 1) + gaze() + 44;
    }

    private float[] stand(int i) {
        return new float[]{sin(PLINTHS[perch[i + 1]]) * RING, cos(PLINTHS[perch[i + 1]]) * RING};
    }

    private float radius(int i, int t) {
        float r = 1 + (t - holds(i) - 8) * 0.4f * stage.speed();
        return t < holds(i) + 8 || r > 17 ? -1 : r;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < blue.length; i++) {
            float[] p = stand(i);
            if (t >= holds(i) && t < holds(i) + gaze()) {
                hits.add(blue[i] ? new Hit.Unseen(p[0], p[1], 0, 0, 20) : new Hit.Stare(p[0], p[1], 0, 0, 20));
            }
            float r = ripple[i] ? radius(i, t) : -1;
            if (r >= 0) hits.add(new Hit.Ring(p[0], p[1], r, 0.5f, 0, LOW));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(plinths).at(0, -1.5f * (1 - rise), 0);
        int i = 0;
        while (i < blue.length - 1 && t >= holds(i) + gaze()) i++;
        float[] to = stand(i);
        float[] from = i == 0 ? to : stand(i - 1);
        int in = t - (holds(i) - spin());
        // It stops spinning a moment before the face takes hold, so it can be read
        int settle = spin() - 12;
        float k = smooth(in / (float) settle);
        float x = lerp(from[0], to[0], k), z = lerp(from[1], to[1], k);
        double toward = angle(stage.target.pos.x - x, stage.target.pos.z - z);
        double yaw = toward + (blue[i] ? 0 : PI);
        if (in < settle) yaw += (settle - Math.max(0, in)) * 0.55;
        f.bone(idol).at(x, 0.6f + 2.5f * sin(PI * k) - 6 * (1 - rise), z).rotY(yaw);
        boolean shown = in >= settle && t < holds(i) + gaze();
        if (in == 0) f.sound("block.grindstone.use", x, 2, z, 4f, 0.5f);
        if (in == settle) {
            f.sound(blue[i] ? "block.note_block.chime" : "block.note_block.bass", x, 3, z, 4f, blue[i] ? 1.6f : 0.6f);
            f.notice(blue[i] ? "Blue - watch it!" : "Red - look away!", blue[i] ? 0x44CCFF : 0xFF3333);
        }
        if (shown && t % 3 == 0) f.dust(blue[i] ? 0x33CCFF : 0xFF1111, x, 6, z, 8, 0.6f, 2);
        for (int n = 0; n < blue.length; n++) {
            float r = ripple[n] ? radius(n, t) : -1;
            if (r < 0) continue;
            float[] p = stand(n);
            if (t % 2 == 0) halo(f, 0xFFAA22, p[0], p[1], r, 0.25f, Math.min(48, Math.max(10, Math.round(r * 4))));
            if (t == holds(n) + 8) f.sound("entity.warden.sonic_boom", p[0], 1, p[1], 2f, 1.4f);
        }
    }
}
