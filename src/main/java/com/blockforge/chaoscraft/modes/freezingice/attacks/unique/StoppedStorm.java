package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * So cold that the storm itself freezes. Ice spears fly in at head height and at your ankles, stop dead in
 * mid-air, then carry on: duck the high ones, hop the low ones, and keep out of the way of where they hang.
 */
public class StoppedStorm extends ZoneScript {
    private static final float YARD = 11, FROM = 11, HALT_AT = 7, END = 22;
    private static final int POOL = 16;
    private static final float[][] HEIGHTS = {{0.1f, 0.55f}, {1.55f, 2.3f}, {0.2f, 1.7f}};

    /** Start x, z, direction x, z, kind, volley. */
    private final List<float[]> spears = new ArrayList<>();
    private int volleys, gap, halt;
    private float pace;
    private int[][] kinds;
    private final Bone[][] looks = new Bone[3][POOL];

    @Override
    protected void build() {
        volleys = Math.round(stage.option("volleys"));
        halt = Math.round(stage.option("freeze-ticks") / stage.speed());
        pace = 0.42f * stage.speed();
        gap = Math.max(34, Math.round(stage.option("volley-gap") / stage.speed()));
        kinds = new int[volleys][3];
        for (int i = 0; i < volleys; i++) {
            // One of each height, shuffled
            int first = stage.random.nextInt(3);
            int step = stage.random.nextBoolean() ? 1 : 2;
            for (int k = 0; k < 3; k++) kinds[i][k] = (first + step * k) % 3;
        }
        rail(Fence.circle(0, 0, YARD));
        for (int kind = 0; kind < 3; kind++) {
            for (int i = 0; i < POOL; i++) {
                Bone spear = looks[kind][i] = bone();
                String tip = kind == 0 ? "blue_ice" : kind == 1 ? "light_blue_stained_glass" : "packed_ice";
                box(spear, "packed_ice", 0, 0, -0.5f, 0.3f, 0.3f, 1.1f);
                box(spear, tip, 0, 0, 0.35f, 0.2f, 0.2f, 0.75f).rotZ(0.78);
                box(spear, "light_blue_stained_glass", 0, 0, 0.8f, 0.09f, 0.09f, 0.4f);
                if (kind == 2) box(spear, "packed_ice", 0, 0.55f, -0.3f, 0.22f, 1.3f, 0.22f);
            }
        }
    }

    private int launch(int i) {
        return stage.warn() + i * gap;
    }

    private int flight() {
        return (int) Math.ceil(HALT_AT / pace) + halt + (int) Math.ceil((END - HALT_AT) / pace);
    }

    /** How far a spear has gone, age ticks after it left. */
    private float gone(int age) {
        float first = HALT_AT / pace;
        if (age <= first) return age * pace;
        if (age <= first + halt) return HALT_AT;
        return HALT_AT + (age - first - halt) * pace;
    }

    @Override
    public int duration() {
        return launch(volleys - 1) + flight() + 12;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** Three abreast from one side, through where the coldest will be when they get there. */
    private void loose(int volley) {
        Actor prey = ColdKit.coldest(stage);
        int ahead = (int) (FROM / pace) + halt;
        float lead = Math.min(ahead, 40);
        float x = prey.pos.x + prey.velocity.x * lead, z = prey.pos.z + prey.velocity.z * lead;
        float out = length(x, z);
        if (out > YARD - 1) {
            x *= (YARD - 1) / out;
            z *= (YARD - 1) / out;
        }
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        float dx = sin(a), dz = cos(a);
        for (int k = 0; k < 3; k++) {
            float side = (k - 1) * 2.6f;
            spears.add(new float[]{x - dx * FROM + dz * side, z - dz * FROM - dx * side, dx, dz, kinds[volley][k], volley});
        }
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] spear : spears) {
            int age = t - launch((int) spear[5]);
            if (age < 0 || age > flight()) continue;
            float d = gone(age);
            float[] height = HEIGHTS[(int) spear[4]];
            zones.add(new Hit.Circle(spear[0] + spear[2] * d, spear[1] + spear[3] * d, 0.55f, height[0], height[1]));
        }
        return zones;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < volleys; i++) if (t == launch(i)) loose(i);
        int[] used = new int[3];
        for (float[] spear : spears) {
            int age = t - launch((int) spear[5]);
            if (age < 0 || age > flight()) continue;
            int kind = (int) spear[4];
            if (used[kind] >= POOL) continue;
            float d = gone(age);
            float x = spear[0] + spear[2] * d, z = spear[1] + spear[3] * d;
            float y = kind == 0 ? 0.32f : kind == 1 ? 1.85f : 0.45f;
            boolean hanging = d == HALT_AT;
            f.bone(looks[kind][used[kind]++]).at(x, y, z).rotY(heading(spear[2], spear[3]));
            if (hanging) {
                if (t % 5 == 0) f.particle("END_ROD", x, y, z, 2, 0.25f);
            } else if (t % 2 == 0) {
                frost(f, x - spear[2], y, z - spear[3], 3, 0.15f);
            }
        }
        for (int kind = 0; kind < 3; kind++) {
            for (int i = used[kind]; i < POOL; i++) f.bone(looks[kind][i]).hide();
        }
        for (int i = 0; i < volleys; i++) {
            int age = t - launch(i);
            if (age == 0) f.sound("item.trident.throw", 0, 2, 0, 4f, 0.8f);
            if (age == (int) Math.ceil(HALT_AT / pace)) f.sound("block.beacon.deactivate", 0, 2, 0, 3f, 1.8f);
            if (age == (int) (HALT_AT / pace) + halt) f.sound("item.trident.return", 0, 2, 0, 4f, 1.4f);
        }
        if (t % 4 == 0) frost(f, sin(t * 0.3) * 7, 2.5f + sin(t * 0.11), cos(t * 0.17) * 7, 6, 3);
        if (t == 2) f.notice("The storm stops and starts: duck, hop, step aside", 0x9FE8FF);
    }
}
