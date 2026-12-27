package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * You are the meal. A giant fork stabs down (stand between the tines), a bread knife saws across the
 * plate (jump it), and a spoon swats where you are, then where you ran to.
 */
final class LastSupper extends DreamScript {
    private static final int FORK = 0, KNIFE = 1, SPOON = 2;
    private static final float[] TINES = {-2.2f, 0, 2.2f, 4.4f};
    private static final float PLATE = 6;

    private Bone plate, candles, fork, knife, spoon, secondSpoon, drop;
    private int courses, first;
    private int[] kind;
    private float[][] spot, again;
    private float[] turn;

    @Override
    protected void build() {
        courses = Math.round(stage.option("courses"));
        first = stage.warn();
        kind = new int[courses];
        spot = new float[courses][];
        again = new float[courses][];
        turn = new float[courses];
        List<Integer> bag = new ArrayList<>();
        while (bag.size() < courses) {
            List<Integer> three = new ArrayList<>(List.of(FORK, KNIFE, SPOON));
            Collections.shuffle(three, stage.random);
            bag.addAll(three);
        }
        for (int i = 0; i < courses; i++) {
            kind[i] = bag.get(i);
            turn[i] = roll(0, TAU);
        }
        plate = bone();
        Dream.disc(plate, "smooth_quartz", PLATE, 0.08f, 0.02f, 7);
        Dream.ring(plate, "gold_block", PLATE + 0.2f, 40, 0.3f, 0.16f, 0.08f);
        Dream.ring(plate, "crimson_planks", PLATE - 1.0f, 32, 0.12f, 0.1f, 0.07f);
        candles = bone();
        for (int i = 0; i < 4; i++) {
            double a = PI / 4 + PI / 2 * i;
            float x = sin(a) * (PLATE + 1.6f), z = cos(a) * (PLATE + 1.6f);
            Dream.box(candles, "gold_block", x, 0.25f, z, 0.8f, 0.5f, 0.8f);
            Dream.box(candles, "bone_block", x, 1.7f, z, 0.45f, 2.4f, 0.45f);
            Dream.box(candles, "shroomlight", x, 3.15f, z, 0.22f, 0.4f, 0.22f);
        }
        float wide = Math.min(1.2f, stage.size());
        fork = bone();
        for (float offset : TINES) {
            Dream.box(fork, "iron_block", offset, 1.6f, 0, 0.55f * wide, 3.2f, 0.4f);
            Dream.box(fork, "iron_block", offset, 0.15f, 0, 0.3f, 0.5f, 0.25f);
            // The tine's edge lying along the lane it will pierce
            Dream.box(fork, "iron_block", offset, 0.35f, 0, 0.2f, 0.2f, 6.4f);
        }
        Dream.box(fork, "iron_block", 1.1f, 3.4f, 0, 7.2f, 0.5f, 0.55f);
        Dream.box(fork, "iron_block", 1.1f, 5.2f, 0, 0.9f, 3.2f, 0.45f);
        Dream.box(fork, "netherite_block", 1.1f, 8.0f, 0, 1.2f, 2.8f, 0.7f);
        knife = bone();
        for (int i = 0; i < 12; i++) {
            float z = -5.5f + i;
            Dream.box(knife, "iron_block", 0, 0.32f, z, 0.22f, 0.34f, 1.02f);
            knife.add(Dream.part("iron_block", 0, 0.12f, z, 0.2f, 0.22f, 0.22f).rotX(PI / 4));
        }
        Dream.box(knife, "dark_oak_planks", 0, 0.35f, 7.4f, 0.55f, 0.55f, 2.8f);
        Dream.box(knife, "gold_block", 0, 0.35f, 6.0f, 0.65f, 0.7f, 0.25f);
        spoon = spoonBone();
        secondSpoon = spoonBone();
        drop = bone();
        Dream.ring(drop, "red_stained_glass", 2.0f * stage.size(), 22, 0.2f, 0.08f, 0.12f);
        hold(Fence.circle(0, 0, PLATE));
    }

    private Bone spoonBone() {
        Bone b = bone();
        float s = stage.size();
        Dream.disc(b, "iron_block", 2.0f * s, 0.35f, 0.35f, 4);
        Dream.ring(b, "light_gray_concrete", 2.0f * s, 20, 0.3f, 0.75f, 0.6f);
        Dream.beam(b, "iron_block", 0, 0.8f, 1.9f * s, 0, 5.5f, 6.5f * s, 0.55f);
        Dream.beam(b, "netherite_block", 0, 5.5f, 6.5f * s, 0, 7.4f, 8.4f * s, 0.8f);
        return b;
    }

    private int courseLength() {
        return lead() + ticks(40) + rest();
    }

    private int startOf(int i) {
        return Math.max(4, first - lead()) + i * courseLength();
    }

    private int strikeOf(int i) {
        return startOf(i) + lead();
    }

    @Override
    public int duration() {
        return startOf(courses) + 12;
    }

    private float knifeAt(int i, int t) {
        return -7 + (t - strikeOf(i)) * 0.42f * stage.speed();
    }

    private int secondAfter() {
        return ticks(16);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(4);
        for (int i = 0; i < courses; i++) {
            int into = t - strikeOf(i);
            if (into < 0) continue;
            float dx = sin(turn[i]), dz = cos(turn[i]);
            if (kind[i] == KNIFE) {
                float at = knifeAt(i, t);
                if (at <= 7) {
                    hits.add(new Hit.Lane(dz * at - dx * 6, -dx * at - dz * 6, dz * at + dx * 6, -dx * at + dz * 6,
                            0.5f, 0, 0.55f));
                }
                continue;
            }
            if (spot[i] == null) continue;
            if (kind[i] == FORK && into < 6) {
                for (float offset : TINES) {
                    float x = spot[i][0] + dz * offset, z = spot[i][1] - dx * offset;
                    hits.add(new Hit.Lane(x - dx * 3, z - dz * 3, x + dx * 3, z + dz * 3,
                            0.55f * Math.min(1.2f, stage.size()), 0, 3));
                }
            }
            if (kind[i] == SPOON) {
                float radius = 2.0f * stage.size();
                if (into < 4) hits.add(new Hit.Circle(spot[i][0], spot[i][1], radius, 0, 3));
                if (again[i] != null && into >= secondAfter() && into < secondAfter() + 4) {
                    hits.add(new Hit.Circle(again[i][0], again[i][1], radius, 0, 3));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int i = 0;
        while (i + 1 < courses && t >= startOf(i + 1)) i++;
        if (t == startOf(i)) {
            // The fork's second tine is the one meant for you
            spot[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
            replan();
        }
        if (kind[i] == SPOON && t == strikeOf(i) + secondAfter() - lead() / 2 - 4 && again[i] == null) {
            again[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
            replan();
        }
        float rise = smooth(t / 14f);
        put(f, plate, 0, -0.2f * (1 - rise), 0);
        put(f, candles, 0, -4 * (1 - rise), 0);
        hide(f, fork, knife, spoon, secondSpoon, drop);
        if (t < startOf(i) || spot[i] == null) return;
        int into = t - strikeOf(i);
        float wind = smooth((t - startOf(i)) / (float) lead());
        float x = spot[i][0], z = spot[i][1];
        switch (kind[i]) {
            case FORK -> {
                float height = into < -4 ? 4.5f + 3 * (1 - wind) : into < 0 ? 4.5f * (-into / 4f)
                        : into < 8 ? 0 : (into - 8) * 0.6f;
                if (into < 20) put(f, fork, x, height, z).rotY(turn[i]).visible = true;
                if (into == 0) {
                    f.sound("item.trident.hit_ground", x, 0.3f, z, 3, 0.5f);
                    f.sound("block.anvil.place", x, 0.3f, z, 2, 1.3f);
                    f.particle("CRIT", x, 0.5f, z, 40, 2.5f);
                }
            }
            case KNIFE -> {
                float at = knifeAt(i, Math.max(t, strikeOf(i)));
                float saw = into >= 0 ? sin(t * 1.3) * 0.5f : 0;
                float dx = sin(turn[i]), dz = cos(turn[i]);
                if (at <= 7) {
                    put(f, knife, dz * at + dx * saw, -1.5f * (1 - wind), -dx * at + dz * saw).rotY(turn[i]).visible = true;
                    if (into >= 0 && t % 4 == 0) {
                        f.sound("block.grindstone.use", dz * at, 0.5f, -dx * at, 2, 1.6f);
                        f.particle("CRIT", dz * at, 0.3f, -dx * at, 5, 0.4f);
                    }
                }
            }
            default -> {
                slam(f, spoon, into, wind, x, z, turn[i]);
                if (again[i] != null) slam(f, secondSpoon, into - secondAfter(), 1, again[i][0], again[i][1], turn[i] + 2.4f);
                if (into < 0) put(f, drop, x, 0, z).visible = true;
                else if (again[i] != null && into < secondAfter()) put(f, drop, again[i][0], 0, again[i][1]).visible = true;
            }
        }
        if (t == startOf(i)) {
            String tip = kind[i] == FORK ? "Fork: stand between the tines" : kind[i] == KNIFE ? "Knife: jump it" : "Spoon!";
            f.notice(tip, 0xD8D8E8);
            f.sound("block.chain.place", x, 4, z, 3, 1.5f);
        }
    }

    private void slam(Frame f, Bone bone, int into, float wind, float x, float z, float yaw) {
        if (into > 12 || into < -lead()) return;
        float height = into < -5 ? 5 + 3 * (1 - wind) : into < 0 ? 5 * (-into / 5f) : into < 6 ? 0 : (into - 6) * 0.8f;
        put(f, bone, x, height, z).rotY(yaw).visible = true;
        if (into == 0) {
            f.sound("item.mace.smash_ground", x, 0.3f, z, 3, 0.7f);
            f.particle("CLOUD", x, 0.2f, z, 25, 1.4f);
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
