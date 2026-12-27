package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The great forge is about to burst. Fetch water from the troughs round the yard and throw it on, while
 * the forge spits embers at your head and splits the floor toward you with seams of molten metal.
 */
public class ForgeQuench extends JailTask {
    private static final float FORGE_Z = 6.6f, DOUSE_Z = 4.3f;

    private final List<Tasks.Carry> buckets = new ArrayList<>();
    private final List<float[]> troughs = new ArrayList<>();
    private final boolean[] doused = new boolean[4];
    private final List<Bone> troughBones = new ArrayList<>();
    private Bone forge, hot, cooled, goalRing;
    private int nextEmber, nextSeam, poured;

    @Override
    protected void make() {
        int count = Math.round(stage.option("buckets"));
        double[] angles = {Math.PI * 0.55, -Math.PI * 0.55, Math.PI, Math.PI * 0.82};
        for (int i = 0; i < count; i++) {
            double a = angles[i] + (stage.random.nextDouble() - 0.5) * 0.3;
            float r = 8.6f + stage.random.nextFloat();
            float x = sin(a) * r, z = cos(a) * r;
            troughs.add(new float[]{x, z, (float) (a + Math.PI)});
            buckets.add(new Tasks.Carry(x, z, 0, DOUSE_Z));
            Bone trough = bone();
            Yard.box(trough, "stripped_spruce_log[axis=x]", 0, 0.45f, 0, 1.8f, 0.7f, 1.0f);
            Yard.box(trough, "light_blue_stained_glass", 0, 0.82f, 0, 1.5f, 0.12f, 0.75f);
            for (int side = -1; side <= 1; side += 2) {
                Yard.box(trough, "iron_block", side * 0.62f, 0.45f, 0, 0.14f, 0.8f, 1.08f);
                Yard.box(trough, "dark_oak_planks", side * 0.75f, 0.1f, 0, 0.3f, 0.2f, 1.2f);
            }
            Yard.post(trough, 1.35f, 0, 2.2f, 0.2f);
            Yard.box(trough, "iron_block", 0.9f, 2.1f, 0, 1.0f, 0.12f, 0.12f);
            Yard.part(trough, "lantern[hanging=true]", 0.5f, 1.72f, 0, 0.6f, 0.6f, 0.6f).glow(0x66CCFF);
            troughBones.add(trough);
        }

        forge = bone();
        Yard.box(forge, "polished_blackstone_bricks", 0, 0.5f, 0, 4.6f, 1.0f, 3.0f);
        Yard.box(forge, "deepslate_tiles", 0, 1.15f, 0, 4.0f, 0.3f, 2.6f);
        for (int side = -1; side <= 1; side += 2) {
            Yard.box(forge, "deepslate_bricks", side * 1.8f, 2.2f, 0.5f, 0.8f, 1.8f, 1.4f);
            Yard.post(forge, side * 2.55f, -1.0f, 3.2f, 0.35f);
            Yard.chain(forge, side * 2.55f, 3.2f, -1.0f, side * 1.0f, 5.6f, 0.5f, 0.12f);
        }
        Yard.box(forge, "deepslate_bricks", 0, 3.4f, 0.6f, 4.6f, 0.7f, 1.6f);
        Yard.box(forge, "polished_blackstone", 0, 4.6f, 0.8f, 2.0f, 1.8f, 1.3f);
        Yard.box(forge, "polished_blackstone", 0, 6.2f, 0.8f, 1.3f, 1.6f, 1.0f);
        Yard.box(forge, "netherite_block", 0, 7.1f, 0.8f, 1.6f, 0.25f, 1.3f);
        Yard.box(forge, "anvil", 0, 1.8f, -1.0f, 1.1f, 0.9f, 0.8f);
        hot = bone();
        Yard.part(hot, "magma_block", 0, 2.1f, 0.55f, 2.8f, 1.6f, 0.6f);
        Yard.part(hot, "shroomlight", 0, 2.0f, 0.2f, 1.6f, 0.9f, 0.3f).glow(0xFF6A10);
        Yard.part(hot, "orange_stained_glass", 0, 1.4f, -0.2f, 3.0f, 0.2f, 1.2f);
        cooled = bone();
        Yard.box(cooled, "crying_obsidian", 0, 2.1f, 0.55f, 2.8f, 1.6f, 0.6f);
        Yard.box(cooled, "obsidian", 0, 1.4f, -0.2f, 3.0f, 0.2f, 1.2f);
        goalRing = bone();
        Yard.ring(goalRing, "light_blue_concrete", 1.7f, 18, 0.18f, 0.06f, 0.06f);
        nextEmber = stage.warn() + 8;
        nextSeam = stage.warn() + pace(60);
    }

    @Override
    protected int window() {
        return 170 + buckets.size() * 90;
    }

    @Override
    protected String task() {
        return "Carry water to the forge before it bursts!";
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < buckets.size(); i++) {
            Tasks.Carry bucket = buckets.get(i);
            if (bucket.delivered() || busyElsewhere(i)) continue;
            boolean had = bucket.held();
            bucket.update(stage.actors);
            if (!had && bucket.held()) f.sound("item.bucket.fill", bucket.x(), 1, bucket.z(), 2f, 1);
            if (bucket.delivered() && !doused[i]) {
                doused[i] = true;
                poured++;
                f.sound("block.fire.extinguish", 0, 2, FORGE_Z, 3f, 0.7f);
                f.sound("item.bucket.empty", 0, 2, FORGE_Z, 3f, 0.8f);
                f.particle("CLOUD", 0, 2.5f, FORGE_Z - 0.5f, 90, 1.5f);
            }
        }
        if (t >= nextEmber) {
            float x = stage.target.pos.x, z = stage.target.pos.z;
            strike(new Hit.Circle(x, z, 1.6f * stage.size(), 0, 2.4f), t, lead(), 5);
            nextEmber = t + pace(stage.option("ember-ticks"));
        }
        if (t >= nextSeam) {
            float dx = stage.target.pos.x, dz = stage.target.pos.z - FORGE_Z;
            float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            strike(new Hit.Lane(0, FORGE_Z, dx / length * 20, FORGE_Z + dz / length * 20, 1.2f * stage.size(), 0, 2),
                    t, lead(), 10);
            f.sound("block.lava.extinguish", 0, 1, FORGE_Z, 3f, 0.5f);
            nextSeam = t + pace(96);
        }
    }

    /** One pair of hands carries one bucket. */
    private boolean busyElsewhere(int which) {
        Tasks.Carry bucket = buckets.get(which);
        if (bucket.held()) return false;
        for (int i = 0; i < buckets.size(); i++) {
            if (i != which && buckets.get(i).held() && !buckets.get(i).delivered()
                    && Math.hypot(buckets.get(i).x() - bucket.x(), buckets.get(i).z() - bucket.z()) < 3) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean done() {
        return poured >= buckets.size();
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        boolean cold = succeeded();
        float shake = cold ? 0 : urgency() * urgency() * 0.12f;
        float sx = shake * sin(t * 2.3), sz = shake * cos(t * 1.7);
        f.bone(forge).at(sx, -7.5f * (1 - rise), FORGE_Z + sz);
        if (cold) {
            f.bone(cooled).at(0, 0, FORGE_Z);
            f.bone(hot).hide();
        } else {
            f.bone(cooled).hide();
            float pulse = 1 + (0.03f + urgency() * 0.09f) * sin(t * (0.3 + urgency() * 0.7));
            float left = 1 - 0.12f * poured;
            f.bone(hot).at(sx, -7.5f * (1 - rise), FORGE_Z + sz).scale(left * pulse, left * pulse, 1);
        }
        for (int i = 0; i < troughBones.size(); i++) {
            float[] at = troughs.get(i);
            f.bone(troughBones.get(i)).at(at[0], -3.5f * (1 - rise), at[1]).rotY(at[2]);
            Tasks.Carry bucket = buckets.get(i);
            if (bucket.delivered()) continue;
            float bob = bucket.held() ? 2.35f : 1.25f + 0.12f * sin(t * 0.2 + i);
            f.prop("bucket" + i, "item:water_bucket", bucket.x(), bob, bucket.z(), t * 0.05f, 1.6f);
            if (t % 6 == 0) f.particle("FALLING_WATER", bucket.x(), bob - 0.2f, bucket.z(), 4, 0.3f);
        }
        f.bone(goalRing).at(0, 0, DOUSE_Z).rotY(t * 0.05);
        for (int k = 0; k < 2; k++) {
            double a = t * 0.07 + Math.PI * k;
            if (!cold) f.prop("imp" + k, "mob:blaze", sin(a) * 2.4f, 4.6f + 0.3f * sin(t * 0.13 + k), FORGE_Z + cos(a) * 1.4f,
                    (float) a, 0.8f);
        }
        if (!cold && t % 3 == 0) {
            f.particle("FLAME", 0, 2, FORGE_Z - 0.7f, 3 + Math.round(urgency() * 14), 0.9f);
            f.particle("LARGE_SMOKE", 0, 7.6f, FORGE_Z + 0.8f, 2 + Math.round(urgency() * 6), 0.4f);
        }
        if (!cold && t % 20 == 0) f.sound("block.furnace.fire_crackle", 0, 2, FORGE_Z, 3f, 0.6f + urgency() * 0.6f);
        if (t % 4 == 0) {
            for (Strike strike : strikes) {
                if (t < strike.from || t > strike.from + 16) continue;
                if (strike.zone instanceof Hit.Circle circle) {
                    f.particle("LAVA", circle.x(), 0.3f, circle.z(), 6, 0.8f);
                } else if (strike.zone instanceof Hit.Lane lane) {
                    for (int k = 0; k <= 12; k++) {
                        float u = k / 12f;
                        f.particle("FLAME", lerp(lane.x1(), lane.x2(), u), 0.3f, lerp(lane.z1(), lane.z2(), u), 3, 0.3f);
                    }
                }
            }
        }
        for (Strike strike : strikes) {
            // Each ember can be seen falling to its mark
            if (strike.zone instanceof Hit.Circle circle && t < strike.from && strike.from - t <= 12) {
                float y = (strike.from - t) * 0.8f;
                f.particle("FLAME", circle.x(), y, circle.z(), 6, 0.2f);
                f.particle("LAVA", circle.x(), y + 0.5f, circle.z(), 1, 0.1f);
            }
            if (strike.zone instanceof Hit.Circle circle && t == strike.from) {
                f.sound("block.lava.pop", circle.x(), 0, circle.z(), 3f, 0.6f);
                f.particle("EXPLOSION", circle.x(), 0.4f, circle.z(), 2, 0.6f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        for (Tasks.Carry bucket : buckets) {
            if (!bucket.delivered() && bucket.held()) return bucket.coach(me, "Take a bucket", "Throw it on the forge");
        }
        Tasks.Carry best = null;
        for (Tasks.Carry bucket : buckets) {
            if (!bucket.delivered() && (best == null
                    || me.distanceXZ(bucket.x(), bucket.z()) < me.distanceXZ(best.x(), best.z()))) {
                best = bucket;
            }
        }
        return best == null ? Coach.NONE : best.coach(me, "Take a bucket", "Throw it on the forge");
    }
}
