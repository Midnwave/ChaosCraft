package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A bed far too big, and something underneath. It pushes up through the mattress where you lie (move),
 * rakes its claws over from the sides (jump), and drags the blanket up over your head (sneak).
 */
final class UnderTheBed extends DreamScript {
    private static final int BULGE = 0, CLAWS = 1, BLANKET = 2;
    private static final float HALF_X = 4.5f, HALF_Z = 6.5f;

    private final Bone[] lumps = new Bone[3];
    private final Bone[] heads = new Bone[3];
    private Bone mattress, ends, claws, blanket, eyes;
    private int[] kind, way;
    private float[][][] spots;
    private int beats, first;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        first = stage.warn();
        kind = new int[beats];
        way = new int[beats];
        spots = new float[beats][][];
        List<Integer> bag = new ArrayList<>();
        while (bag.size() < beats) {
            List<Integer> three = new ArrayList<>(List.of(BULGE, CLAWS, BLANKET));
            Collections.shuffle(three, stage.random);
            bag.addAll(three);
        }
        for (int i = 0; i < beats; i++) {
            kind[i] = bag.get(i);
            way[i] = stage.random.nextBoolean() ? 1 : -1;
        }

        mattress = bone();
        for (int x = -1; x <= 1; x++) {
            for (int z = -2; z <= 2; z++) {
                Dream.box(mattress, (x + z) % 2 == 0 ? "white_wool" : "light_gray_wool",
                        x * 3.2f, 0.02f, z * 2.8f, 3.15f, 0.06f, 2.75f);
            }
        }
        ends = bone();
        for (int side = -1; side <= 1; side += 2) {
            float z = side * (HALF_Z + 0.9f);
            float tall = side > 0 ? 3.6f : 1.8f;
            Dream.box(ends, "dark_oak_planks", 0, tall / 2, z, 9.6f, tall * 0.8f, 0.45f);
            Dream.box(ends, "crimson_planks", 0, tall * 0.92f, z, 8.6f, 0.45f, 0.55f);
            for (int x = -1; x <= 1; x += 2) {
                Dream.box(ends, "dark_oak_log", x * 5.0f, tall * 0.62f, z, 0.6f, tall * 1.25f, 0.6f);
                Dream.box(ends, "shroomlight", x * 5.0f, tall * 1.32f, z, 0.4f, 0.4f, 0.4f);
            }
        }
        Dream.box(ends, "white_wool", -2, 0.45f, HALF_Z + 0.1f, 3, 0.6f, 1.2f);
        Dream.box(ends, "white_wool", 2, 0.45f, HALF_Z + 0.1f, 3, 0.6f, 1.2f);
        for (int i = 0; i < 3; i++) {
            lumps[i] = bone();
            Dream.disc(lumps[i], "white_wool", 1.4f, 0.3f, 0.12f, 4);
            Dream.disc(lumps[i], "white_wool", 0.9f, 0.3f, 0.36f, 3);
            heads[i] = bone();
            Dream.skull(heads[i], 0, 1.4f, 0, 1.6f);
            Dream.box(heads[i], "black_wool", 0, 0.45f, 0, 0.8f, 0.9f, 0.6f);
            Dream.beam(heads[i], "bone_block", -0.4f, 0.6f, 0, -1.2f, 1.6f, -0.5f, 0.2f);
            Dream.beam(heads[i], "bone_block", 0.4f, 0.6f, 0, 1.2f, 1.6f, -0.5f, 0.2f);
        }
        claws = bone();
        for (int i = 0; i < 12; i++) {
            float z = -6.6f + 1.2f * i;
            Dream.box(claws, "blackstone", -0.5f, 0.3f, z, 0.7f, 0.35f, 0.5f);
            claws.add(Dream.part("bone_block", 0.15f, 0.22f, z, 0.75f, 0.2f, 0.22f).rotY(0.25));
        }
        blanket = bone();
        for (int i = 0; i < 9; i++) {
            float x = -4.4f + 1.1f * i;
            Dream.box(blanket, "red_wool", x, 2.0f, 0, 1.12f, 0.3f, 1.0f);
            Dream.box(blanket, "crimson_hyphae", x, 1.78f + (i % 2) * 0.05f, -0.4f, 0.5f, 0.18f, 0.2f);
        }
        eyes = bone();
        Dream.box(eyes, "redstone_block", -0.5f, 0, 0, 0.35f, 0.14f, 0.1f);
        Dream.box(eyes, "redstone_block", 0.5f, 0, 0, 0.35f, 0.14f, 0.1f);
        hold(Fence.box(0, 0, HALF_X, HALF_Z));
    }

    private int beatLength() {
        return lead() + ticks(34) + rest();
    }

    private int startOf(int i) {
        return Math.max(4, first - lead()) + i * beatLength();
    }

    private int strikeOf(int i) {
        return startOf(i) + lead();
    }

    @Override
    public int duration() {
        return startOf(beats) + 16;
    }

    private float sweepSpeed() {
        return 0.45f * stage.speed();
    }

    /** Where the claws (across x) or the blanket (along z) have got to. */
    private float swept(int i, int t) {
        float half = kind[i] == CLAWS ? HALF_X + 0.8f : HALF_Z + 0.8f;
        return way[i] * (-half + (t - strikeOf(i)) * sweepSpeed());
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(3);
        for (int i = 0; i < beats; i++) {
            int into = t - strikeOf(i);
            if (into < 0) continue;
            if (kind[i] == BULGE) {
                if (into >= 6 || spots[i] == null) continue;
                for (float[] spot : spots[i]) hits.add(new Hit.Circle(spot[0], spot[1], 1.5f * stage.size(), 0, 2.5f));
                continue;
            }
            float at = swept(i, t);
            if (kind[i] == CLAWS && Math.abs(at) <= HALF_X + 0.8f) {
                hits.add(new Hit.Lane(at, -HALF_Z - 1, at, HALF_Z + 1, 0.6f, 0, 0.55f));
            }
            if (kind[i] == BLANKET && Math.abs(at) <= HALF_Z + 0.8f) {
                hits.add(new Hit.Lane(-HALF_X - 1, at, HALF_X + 1, at, 0.8f, 1.65f, 2.3f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 14f);
        put(f, mattress, 0, -0.1f * (1 - rise), 0);
        put(f, ends, 0, -5 * (1 - rise), 0);
        hide(f, claws, blanket, eyes);
        for (int i = 0; i < 3; i++) hide(f, lumps[i], heads[i]);
        for (int i = 0; i < beats; i++) {
            if (kind[i] == BULGE && t == startOf(i)) {
                float[] mine = {stage.target.pos.x, stage.target.pos.z};
                spots[i] = new float[][]{mine,
                        {roll(-3.5f, 3.5f), roll(-5.5f, 5.5f)},
                        {Math.max(-4, Math.min(4, -mine[0] + roll(-1, 1))), roll(-5.5f, 5.5f)}};
                replan();
            }
            int into = t - strikeOf(i);
            if (kind[i] == BULGE) {
                if (spots[i] == null || t < startOf(i) || into >= 14) continue;
                for (int k = 0; k < 3; k++) {
                    float[] spot = spots[i][k];
                    if (into < 0) {
                        float grow = smooth((t - startOf(i)) / (float) lead());
                        put(f, lumps[k], spot[0], 0, spot[1])
                                .scale(stage.size(), grow * (1 + 0.25f * sin(t * 0.9)), stage.size()).visible = true;
                        if (t % 8 == k * 2) f.sound("block.sculk_sensor.clicking", spot[0], 0.3f, spot[1], 2, 0.5f);
                    } else {
                        float up = into < 8 ? 1 : 1 - (into - 8) / 6f;
                        put(f, heads[k], spot[0], -2 * (1 - up), spot[1]).scale(stage.size()).visible = true;
                        if (into == 0) {
                            f.sound("block.wool.break", spot[0], 0.5f, spot[1], 3, 0.6f);
                            f.sound("entity.wither_skeleton.ambient", spot[0], 1, spot[1], 2, 0.6f);
                            f.particle("CLOUD", spot[0], 0.3f, spot[1], 20, 0.8f);
                        }
                    }
                }
                continue;
            }
            if (t < startOf(i)) continue;
            float at = swept(i, t);
            float half = kind[i] == CLAWS ? HALF_X + 0.8f : HALF_Z + 0.8f;
            if (into < 0) {
                float edge = -way[i] * half;
                if (kind[i] == CLAWS) {
                    put(f, claws, edge - way[i] * 0.4f, 0, 0).rotY(way[i] > 0 ? 0 : PI).visible = true;
                    put(f, eyes, edge, 0.9f, 0).rotY(PI / 2).visible = true;
                } else {
                    put(f, blanket, 0, sin(t * 0.7) * 0.06f, edge).visible = true;
                }
                if (t == startOf(i)) {
                    f.sound(kind[i] == CLAWS ? "block.scaffolding.break" : "block.wool.place", 0, 1, 0, 3, 0.5f);
                    f.notice(kind[i] == CLAWS ? "Claws over the side: jump" : "The blanket: get under it", 0xD04040);
                }
            } else if (Math.abs(at) <= half) {
                if (kind[i] == CLAWS) {
                    put(f, claws, at, 0, 0).rotY(way[i] > 0 ? 0 : PI).visible = true;
                    if (t % 4 == 0) f.particle("SWEEP_ATTACK", at, 0.4f, stage.random.nextFloat() * 10 - 5, 2, 0.3f);
                } else {
                    put(f, blanket, 0, sin(t * 0.9) * 0.05f, at).visible = true;
                    if (into % 8 == 0) f.sound("entity.phantom.flap", 0, 2, at, 2, 0.5f);
                }
            }
        }
        if (t == 0) f.sound("entity.warden.nearby_close", 0, 1, 0, 2, 0.8f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
