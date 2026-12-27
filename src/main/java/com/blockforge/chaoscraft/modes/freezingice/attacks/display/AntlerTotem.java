package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A wendigo's totem of antlers. Skull posts light up one after another; punch them in that order while
 * the totem's long antler sweeps the snow and has to be hopped.
 */
public class AntlerTotem extends FrostJob {
    private static final float TZ = 5, RING = 6.6f, REACH = 15.5f;

    private final Tasks.WeakPoints weak = new Tasks.WeakPoints();
    private int count, hits, arms;
    private float[][] posts;
    private int[] order;
    private float start, turn;
    private Bone totem, halo;
    private Bone[] skulls, lamps, sweep;
    private final boolean[] gone = new boolean[6];

    @Override
    protected void make() {
        count = Math.round(stage.option("skulls"));
        hits = Math.round(stage.option("hits"));
        arms = Math.round(stage.option("arms"));
        start = (float) (stage.random.nextDouble() * Math.PI * 2);
        turn = 0.08f * clamp(stage.speed(), 0.8f, 1.2f) * (stage.random.nextBoolean() ? 1 : -1);
        float s = clamp(stage.size(), 0.85f, 1.2f);

        order = new int[count];
        for (int i = 0; i < count; i++) order[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[k];
            order[k] = swap;
        }

        totem = bone();
        box(totem, "spruce_log", 0, 1.5f * s, 0, 1.0f * s, 3.0f * s, 1.0f * s);
        box(totem, "stripped_spruce_log", 0, 3.4f * s, 0, 0.8f * s, 0.8f * s, 0.8f * s);
        for (int tier = 0; tier < 3; tier++) {
            float y = (0.9f + tier * 1.15f) * s;
            box(totem, "bone_block", 0, y, -0.55f * s, 0.7f * s, 0.65f * s, 0.35f * s);
            box(totem, "black_concrete", -0.17f * s, y + 0.08f * s, -0.74f * s, 0.17f, 0.17f, 0.06f).glow(0x66FFFF);
            box(totem, "black_concrete", 0.17f * s, y + 0.08f * s, -0.74f * s, 0.17f, 0.17f, 0.06f).glow(0x66FFFF);
        }
        for (int side = -1; side <= 1; side += 2) {
            beam(totem, "dripstone_block", 0, 3.6f * s, 0, side * 1.9f * s, 5.0f * s, 0, 0.32f);
            beam(totem, "dripstone_block", side * 0.9f * s, 4.25f * s, 0, side * 0.8f * s, 5.6f * s, 0, 0.24f);
            beam(totem, "dripstone_block", side * 1.9f * s, 5.0f * s, 0, side * 2.0f * s, 6.2f * s, 0, 0.2f);
            icicle(totem, side * 1.5f * s, 4.6f * s, 0, 0.9f, 0.22f);
        }

        halo = bone();
        ring(halo, "blue_ice", 1.5f, 16, 0.3f, 0.2f, 0.1f);

        posts = new float[count][];
        skulls = new Bone[count];
        lamps = new Bone[count];
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, RING, (float) (Math.PI / count));
            posts[i] = at;
            Bone post = skulls[i] = bone();
            box(post, "bone_block", 0, 2.0f, 0, 0.85f, 0.75f, 0.8f);
            box(post, "bone_block", 0, 1.55f, -0.18f, 0.55f, 0.25f, 0.45f);
            box(post, "black_concrete", -0.2f, 2.08f, -0.42f, 0.22f, 0.22f, 0.06f);
            box(post, "black_concrete", 0.2f, 2.08f, -0.42f, 0.22f, 0.22f, 0.06f);
            for (int side = -1; side <= 1; side += 2) {
                beam(post, "dripstone_block", side * 0.3f, 2.3f, 0, side * 1.0f, 2.9f, 0, 0.17f);
                beam(post, "dripstone_block", side * 0.65f, 2.6f, 0, side * 0.6f, 3.2f, 0, 0.13f);
            }
            box(post, "spruce_log", 0, 0.75f, 0, 0.3f, 1.5f, 0.3f);
            box(post, "snow_block", 0, 0.08f, 0, 1.0f, 0.16f, 1.0f);
            Bone lamp = lamps[i] = bone();
            box(lamp, "sea_lantern", 0, 3.5f, 0, 0.45f, 0.45f, 0.45f).rotY(Math.PI / 4).glow(0x66FFFF);
            box(lamp, "light_blue_stained_glass", 0, 3.5f, 0, 0.7f, 0.7f, 0.7f).glow(0x66FFFF);
        }
        for (int k = 0; k < count; k++) {
            int i = order[k];
            weak.add("skull" + i, posts[i][0], 2.0f, posts[i][1], 0.7f, hits);
        }

        sweep = new Bone[arms];
        for (int a = 0; a < arms; a++) {
            Bone arm = sweep[a] = bone();
            float length = REACH - 1.6f;
            box(arm, "bone_block", 0, 0.35f, 1.6f + length / 2, 0.45f, 0.35f, length);
            for (float z = 2.2f; z < REACH; z += 1.3f) {
                beam(arm, "dripstone_block", 0, 0.35f, z, 0.45f * (((int) z) % 2 == 0 ? 1 : -1), 0.65f, z + 0.3f, 0.14f);
            }
        }
    }

    @Override
    protected int window() {
        return count * (55 + hits * 10) + 110;
    }

    @Override
    protected String task() {
        return "Punch the skulls in the order they light. Hop the antler";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float angle(int arm, int t) {
        return start + turn * (t - stage.warn()) + (float) Math.PI * 2 * arm / arms;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int a = 0; a < arms; a++) {
            float way = angle(a, t);
            zones.add(new Hit.Lane(sin(way) * 1.7f, TZ + cos(way) * 1.7f, sin(way) * REACH, TZ + cos(way) * REACH,
                    0.8f, 0, 0.65f));
        }
        return zones;
    }

    @Override
    public void onStrike(String id, Actor by) {
        weak.strikeInOrder(id, now);
    }

    @Override
    protected boolean done() {
        return weak.allBroken();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(totem).at(0, -6 * (1 - rise), TZ).rotY(Math.sin(t * 0.03) * 0.25);
        f.bone(halo).at(0, 0, TZ).rotY(t * 0.05).scale(rise);
        for (int a = 0; a < arms; a++) {
            Frame.State arm = f.bone(sweep[a]).at(0, -1.2f * (1 - smooth((t - stage.warn() + 14) / 14f)), TZ)
                    .rotY(angle(a, Math.max(t, stage.warn())));
            if (succeeded()) arm.hide();
            else if (t >= stage.warn() && t % 3 == 0) {
                float way = angle(a, t);
                for (float r = 3; r < 13; r += 2.5f) frost(f, sin(way) * r, 0.3f, TZ + cos(way) * r, 2, 0.2f);
            }
        }

        // The order is played over and over: one skull after another from the first still standing
        int left = 0;
        for (int i = 0; i < count; i++) if (!weak.broken("skull" + i)) left++;
        int beat = Math.floorMod(t - 4, count * 14 + 30);
        for (int i = 0; i < count; i++) {
            boolean broken = weak.broken("skull" + i);
            f.bone(skulls[i]).at(posts[i][0], -3 * (1 - rise), posts[i][1]).rotY(heading(posts[i][0], posts[i][1]));
            Frame.State lamp = f.bone(lamps[i]).at(posts[i][0], 0, posts[i][1]).rotY(t * 0.2);
            int place = 0;
            for (int k = 0; k < count && order[k] != i; k++) if (!weak.broken("skull" + order[k])) place++;
            boolean lit = !broken && !succeeded() && t >= 4 && beat >= place * 14 && beat < place * 14 + 10;
            if (!lit) lamp.hide();
            else if (beat == place * 14) {
                f.sound("block.note_block.chime", posts[i][0], 3, posts[i][1], 3f, 0.6f + place * 0.2f);
                f.particle("SOUL_FIRE_FLAME", posts[i][0], 3.5f, posts[i][1], 12, 0.3f);
            }
            if (broken && !gone[i]) {
                shatter(f, posts[i][0], 2, posts[i][1]);
                f.sound("entity.skeleton.death", posts[i][0], 2, posts[i][1], 2f, 0.7f);
            }
            gone[i] = broken;
            if (broken && t % 6 == 0) f.particle("SOUL", posts[i][0], 2, posts[i][1], 2, 0.3f);
        }
        if (!succeeded()) weak.declare(f);
        if (t == 2) f.sound("entity.warden.emerge", 0, 3, TZ, 3f, 1.4f);
        if (t % 26 == 0 && !succeeded()) {
            f.sound("block.bone_block.break", 0, 2, TZ, 2f, 0.5f);
            chill(f, 1, 0, 0, 10);
        }
        if (left == 0 && t == succeededAt()) thud(f, 0, TZ);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return weak.coach(me, "Punch the skulls in order");
    }
}
