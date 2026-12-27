package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Your own frost flowers out of you. Each bloom is a six-armed crystal rooted where you are heading, with
 * arms as long as your frostbite is deep: step into a gap between them. A lone brazier thaws it off you,
 * and the next blooms come out smaller.
 */
public class FrostBloom extends ZoneScript {
    private static final float YARD = 11;
    private static final int MOST_ARMS = 8;

    private int blooms, arms, gap, notice;
    /** x, z, turn, length */
    private float[][] flowers;
    private float bx, bz;
    private final Bone[][] petals = new Bone[2][MOST_ARMS];
    private final Bone[] hearts = new Bone[2];
    private Bone brazier, fire;

    @Override
    protected void build() {
        blooms = Math.round(stage.option("blooms"));
        arms = Math.round(stage.option("arms"));
        gap = Math.max(26, Math.round(stage.option("bloom-gap") / stage.speed()));
        notice = Math.max(26, Math.round(34 / stage.speed()));
        flowers = new float[blooms][];
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        bx = sin(a) * 7;
        bz = cos(a) * 7;
        rail(Fence.circle(0, 0, YARD));
        for (int k = 0; k < 2; k++) {
            hearts[k] = bone();
            orb(hearts[k], "blue_ice", 0, 0.3f, 0, 0.55f);
            spike(hearts[k], 0, 0, 0, 2.0f, 0.45f);
            for (int i = 0; i < arms; i++) {
                Bone petal = petals[k][i] = bone();
                beam(petal, "packed_ice", 0, 0.12f, 0, 0, 0.12f, 1, 0.22f);
                for (int j = 1; j <= 3; j++) {
                    float z = j * 0.27f;
                    spike(petal, 0, 0, z, 1.5f - j * 0.28f, 0.34f - j * 0.05f);
                    beam(petal, "ice", 0, 0.15f, z, 0.35f, 0.5f, z + 0.08f, 0.1f);
                    beam(petal, "ice", 0, 0.15f, z, -0.35f, 0.5f, z + 0.08f, 0.1f);
                }
            }
        }
        brazier = bone();
        ColdKit.firewood(brazier, 1.1f);
        ring(brazier, "orange_stained_glass", 2.0f, 20, 0.18f, 0.08f, 0.06f);
        fire = bone();
        ColdKit.flames(fire, 1.2f);
    }

    private int rootAt(int i) {
        return stage.warn() + i * gap;
    }

    @Override
    public int duration() {
        return rootAt(blooms - 1) + notice + 30;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private void root(int i) {
        Actor prey = ColdKit.coldest(stage);
        float x = prey.pos.x + prey.velocity.x * notice, z = prey.pos.z + prey.velocity.z * notice;
        float out = length(x, z);
        if (out > YARD - 1) {
            x *= (YARD - 1) / out;
            z *= (YARD - 1) / out;
        }
        float arm = (3.4f + ColdKit.cold(stage, prey) * 0.026f) * stage.size();
        flowers[i] = new float[]{x, z, (float) (stage.random.nextDouble() * Math.PI * 2), arm};
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < blooms; i++) {
            float[] flower = flowers[i];
            int age = t - rootAt(i) - notice;
            if (flower == null || age < 0 || age >= 5) continue;
            zones.add(new Hit.Circle(flower[0], flower[1], 1.3f * stage.size(), 0, 2.4f));
            for (int k = 0; k < arms; k++) {
                float a = flower[2] + (float) (k * Math.PI * 2 / arms);
                zones.add(new Hit.Lane(flower[0], flower[1], flower[0] + sin(a) * flower[3], flower[1] + cos(a) * flower[3],
                        0.6f, 0, 2.4f));
            }
        }
        return zones;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < blooms; i++) if (t == rootAt(i)) root(i);
        float rise = smooth(t / 18f);
        f.bone(brazier).at(bx, -1.4f * (1 - rise), bz);
        ColdKit.burn(f, t, fire, bx, 0, bz, rise);
        if (t % 12 == 0 && t >= stage.warn()) {
            for (Actor actor : stage.actors) if (actor.distanceXZ(bx, bz) <= 2.0f) ColdKit.warm(f, actor, 3);
        }
        for (int k = 0; k < 2; k++) {
            f.bone(hearts[k]).hide();
            for (int i = 0; i < arms; i++) f.bone(petals[k][i]).hide();
        }
        for (int i = 0; i < blooms; i++) {
            float[] flower = flowers[i];
            if (flower == null) continue;
            int age = t - rootAt(i);
            if (age > notice + 9) continue;
            int k = i % 2;
            // Flat frost first, then the crystals stand up all at once
            float up = age < notice ? 0.12f + 0.08f * age / notice : age < notice + 5 ? 1.2f : 1 - smooth((age - notice - 5) / 4f);
            float grow = smooth(age / (notice * 0.7f));
            Frame.State heart = f.bone(hearts[k]);
            heart.visible = true;
            heart.at(flower[0], 0, flower[1]).scale(grow, up, grow);
            for (int j = 0; j < arms; j++) {
                Frame.State petal = f.bone(petals[k][j]);
                petal.visible = true;
                petal.at(flower[0], 0, flower[1]).rotY(flower[2] + j * Math.PI * 2 / arms).scale(1, up, flower[3] * grow);
            }
            if (age == 0) f.sound("block.amethyst_block.chime", flower[0], 1, flower[1], 4f, 0.6f);
            if (age == notice) {
                f.sound("block.glass.break", flower[0], 1, flower[1], 4f, 0.7f);
                for (int j = 0; j < arms; j++) {
                    double a = flower[2] + j * Math.PI * 2 / arms;
                    frost(f, flower[0] + sin(a) * flower[3] * 0.6f, 0.8f, flower[1] + cos(a) * flower[3] * 0.6f, 8, 0.4f);
                }
            }
        }
        if (t % 6 == 0) frost(f, sin(t * 0.08) * 6, 3.5f, cos(t * 0.08) * 6, 10, 3);
    }
}
