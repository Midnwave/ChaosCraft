package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * Warheads come in from one side at a time. Four blast doors lie flat around you: punch the lever of
 * the door facing the warhead and get behind it before the flash.
 */
public class BlastDoors extends DoomScript {
    private static final float EYE = 16;

    private final Bone[] doors = new Bone[4];
    private final Bone[] levers = new Bone[4];
    private final float[] offset = new float[4];
    private final int[] raised = {-1, -1, -1, -1};
    private final int[] lowers = new int[4];
    private Bone warhead, cloud;
    private int[] sides;
    private int now;

    @Override
    protected void build() {
        sides = new int[Math.round(stage.option("rounds"))];
        for (int r = 0; r < sides.length; r++) {
            sides[r] = stage.random.nextInt(4);
            while (r > 0 && sides[r] == sides[r - 1]) sides[r] = stage.random.nextInt(4);
        }
        float width = stage.option("door-width") * Math.max(1, Math.min(1.2f, stage.size()));
        for (int k = 0; k < 4; k++) {
            offset[k] = stage.random.nextBoolean() ? 1 : -1;
            Bone door = bone();
            door.add(Kit.block("iron_block", 0, 1.5f, 0, width, 3, 0.35f));
            for (int i = -1; i <= 1; i++) {
                door.add(Kit.block("yellow_concrete", i * width / 3, 1.5f, -0.2f, 0.3f, 2.4f, 0.08f).rotZ(0.6));
                door.add(Kit.block("black_concrete", i * width / 3 + 0.4f, 1.5f, -0.2f, 0.2f, 2.4f, 0.08f).rotZ(0.6));
            }
            door.add(Kit.block("netherite_block", 0, 3.05f, 0, width + 0.2f, 0.2f, 0.5f));
            doors[k] = door;
            Bone lever = bone();
            lever.add(Kit.block("polished_blackstone", 0, 0.45f, 0, 0.5f, 0.9f, 0.5f));
            lever.add(Kit.block("iron_block", 0, 1.1f, 0, 0.14f, 0.6f, 0.14f).rotZ(0.5));
            lever.add(Kit.block("redstone_block", -0.18f, 1.4f, 0, 0.3f, 0.3f, 0.3f).glow(0xFF2222));
            levers[k] = lever;
        }
        warhead = bone();
        warhead.add(Kit.block("iron_block", 0, 0, 0, 1.2f, 1.2f, 3));
        warhead.add(Kit.block("iron_block", 0, 0, 0, 1.15f, 1.15f, 3).rotZ(Math.PI / 4));
        warhead.add(Kit.block("red_concrete", 0, 0, 1.9f, 0.9f, 0.9f, 0.9f).rotZ(Math.PI / 4));
        warhead.add(Kit.block("red_concrete", 0, 0, 2.5f, 0.45f, 0.45f, 0.6f));
        warhead.add(Kit.block("yellow_concrete", 0, 0, 0.6f, 1.3f, 1.3f, 0.3f));
        warhead.add(Kit.block("red_nether_bricks", 0, 0, -1.3f, 2.6f, 0.15f, 0.8f));
        warhead.add(Kit.block("red_nether_bricks", 0, 0, -1.3f, 0.15f, 2.6f, 0.8f));
        warhead.add(Kit.block("shroomlight", 0, 0, -1.8f, 0.7f, 0.7f, 0.5f));
        cloud = bone();
        for (int i = 0; i < 5; i++) {
            cloud.add(Kit.block(i % 2 == 0 ? "orange_stained_glass" : "gray_concrete", 0, i * 1.2f, 0, 1.6f, 1.2f, 1.6f).rotY(i * 0.7));
        }
        Kit.ball(cloud, "magma_block", 2.2f, 7);
        Kit.ball(cloud, "light_gray_concrete", 1.6f, 8.4f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private int flight() {
        return Math.max(36, ticks(stage.option("missile-ticks")));
    }

    private int blast(int round) {
        return stage.warn() + 12 + round * (flight() + 10);
    }

    private int appears(int round) {
        return Math.max(0, blast(round) - flight());
    }

    @Override
    public int duration() {
        return blast(sides.length - 1) + 30;
    }

    private float doorDistance() {
        return 5 * Math.max(0.85f, Math.min(1.2f, stage.size()));
    }

    /** A spot given as distance out toward a side and sideways toward that door's half. */
    private float[] spot(int side, float out, float across) {
        double a = Math.PI / 2 * side;
        float s = sin(a), c = cos(a);
        return new float[]{s * out + c * across * offset[side], c * out - s * across * offset[side]};
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone door : doors) if (door == bone) return true;
        return false;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("lever")) return;
        int side = id.charAt(5) - '0';
        for (int r = 0; r < sides.length; r++) {
            if (now <= blast(r)) {
                raised[side] = now;
                lowers[side] = blast(r) + 8;
                return;
            }
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        now = t;
        int round = 0;
        while (round < sides.length - 1 && t > blast(round) + 6) round++;
        int side = sides[round];
        int blast = blast(round);
        double a = Math.PI / 2 * side;
        float appear = smooth(t / 14f);

        for (int k = 0; k < 4; k++) {
            float[] door = spot(k, doorDistance(), 1.8f);
            boolean up = raised[k] >= 0 && t < lowers[k];
            float lift = up ? smooth((t - raised[k]) / 4f) : 0;
            put(f, doors[k], door[0], -3.2f * (1 - appear) + 0.1f, door[1]).rotY(Math.PI / 2 * k)
                    .rotX((1 - lift) * Math.PI / 2);
            float[] lever = spot(k, 4.2f, -0.6f);
            put(f, levers[k], lever[0], -1.6f * (1 - appear), lever[1]).rotY(Math.PI / 2 * k).rotX(up ? 0.5f : 0);
            if (!up && t >= appears(round) && t < blast) f.target("lever" + k, lever[0], 1.1f + ground, lever[1], 0.6f);
            if (raised[k] == t - 1) {
                sound(f, "block.iron_door.open", door[0], door[1], 3f, 0.6f);
                burst(f, "CAMPFIRE_COSY_SMOKE", door[0], 0.3f, door[1], 6, 1f);
            }
        }

        boolean incoming = t >= appears(round) && t < blast;
        float u = clamp01((t - appears(round)) / (float) Math.max(1, blast - appears(round)));
        float out = lerp(34, EYE, u), height = lerp(15, 2.5f, u * u);
        Frame.State missile = put(f, warhead, sin(a) * out, height, cos(a) * out).rotY(a + Math.PI).rotX(0.2f + u * 0.5f);
        if (!incoming) missile.hide();
        if (incoming) {
            if (t % 2 == 0) burst(f, "LARGE_SMOKE", sin(a) * (out + 2), height + 0.6f, cos(a) * (out + 2), 3, 0.3f);
            if (t % 3 == 0) {
                for (int d = 7; d < 15; d += 2) dust(f, 0xFF2222, sin(a) * d, 0.3f, cos(a) * d, 1, 0.1f, 1.8f);
            }
            int left = blast - t;
            if (t % Math.max(3, left / 4) == 0) {
                sound(f, "block.note_block.bit", sin(a) * 6, cos(a) * 6, 2f, left > 16 ? 1f : 1.6f);
            }
            if (t == appears(round)) {
                sound(f, "entity.firework_rocket.launch", sin(a) * 12, cos(a) * 12, 3f, 0.5f);
                if (round == 0) f.notice("Punch the lever facing the warhead, then hide behind the door", 0xFFAA33);
            }
        }
        if (t == blast) {
            f.hit(new Hit.Gaze(new Vector3f(sin(a) * EYE, 2.5f + ground, cos(a) * EYE), 0, 0, 13));
            sound(f, "entity.generic.explode", sin(a) * 8, cos(a) * 8, 3f, 0.5f);
            sound(f, "entity.lightning_bolt.thunder", 0, 0, 3f, 0.6f);
            burst(f, "EXPLOSION_EMITTER", sin(a) * EYE, 2, cos(a) * EYE, 3, 1.5f);
            burst(f, "FLASH", sin(a) * 9, 3, cos(a) * 9, 1, 0);
        }
        int after = t - blast;
        Frame.State mushroom = put(f, cloud, sin(a) * EYE, 0, cos(a) * EYE);
        if (after < 0 || after > 16) mushroom.hide();
        else mushroom.scale(0.4f + after / 14f);
        if (after > 0 && after < 10) {
            float front = EYE - after * 2.6f;
            for (int i = -6; i <= 6; i++) {
                double b = a + i * 0.09;
                float px = sin(a) * EYE - sin(b) * (EYE - front), pz = cos(a) * EYE - cos(b) * (EYE - front);
                dust(f, 0xFF8833, px, 0.8f, pz, 3, 0.5f, 2.2f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int round = 0;
        while (round < sides.length && t > blast(round)) round++;
        if (round >= sides.length || t < appears(round)) return Coach.NONE;
        int side = sides[round];
        float[] cover = spot(side, doorDistance() - 1.4f, 2.0f);
        if (raised[side] >= 0 && lowers[side] > t) return Coach.run(cover[0], cover[1], "Get behind the door!");
        float[] lever = spot(side, 4.2f, -0.6f);
        if (me.distanceXZ(lever[0], lever[1]) <= 3.8f) {
            return Coach.run(cover[0], cover[1], "Punch the lever!").striking("lever" + side);
        }
        return Coach.run(lever[0], lever[1], "Get to the lever facing the warhead");
    }
}
