package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A great bell hung over the lava, anchored by chains. Break every anchor before the last toll; each
 * toll rolls a low ring of sound across the floor that has to be jumped.
 */
public class DoomsdayBell extends DoomJob {
    private static final float Z = 13;

    private final Tasks.WeakPoints anchors = new Tasks.WeakPoints();
    private Bone frame, bell, clapper;
    private Bone[] chains, posts;
    private float[][] spots;
    private int count;

    @Override
    protected void make() {
        count = Math.round(stage.option("bolts"));
        frame = bone();
        for (float x : new float[]{-4.6f, 4.6f}) {
            frame.add(block("polished_blackstone_bricks", x, 5, Z, 1.3f, 10, 1.3f));
            frame.add(block("chiseled_polished_blackstone", x, 0.3f, Z, 2.0f, 0.6f, 2.0f));
            frame.add(block("chiseled_polished_blackstone", x, 10.2f, Z, 1.7f, 0.5f, 1.7f));
            frame.add(block("polished_blackstone_wall", x, 11, Z, 0.8f, 1.2f, 0.8f));
            frame.add(block("soul_lantern", x, 11.9f, Z, 0.7f, 0.7f, 0.7f));
        }
        frame.add(block("stripped_crimson_stem[axis=x]", 0, 9.8f, Z, 10, 0.8f, 0.8f));
        bell = bone();
        float[][] tiers = {{0.9f, -1.2f}, {1.35f, -2.1f}, {1.55f, -3f}, {1.75f, -3.9f}};
        for (float[] tier : tiers) band(bell, "waxed_exposed_cut_copper", tier[0], 12, 0.45f, 0.95f, tier[1]);
        band(bell, "gilded_blackstone", 2.15f, 16, 0.4f, 0.4f, -4.55f);
        add(bell, Shapes.disc("waxed_copper_block", 1.0f, 0.35f, -0.75f, 3));
        bell.add(block("iron_block", 0, -0.35f, 0, 0.6f, 0.6f, 0.6f));
        clapper = bone();
        clapper.add(block("iron_chain[axis=y]", 0, -2.2f, 0, 0.6f, 4, 0.6f));
        ball(clapper, "obsidian", 0.55f, 0, -4.6f, 0);

        chains = new Bone[count];
        posts = new Bone[count];
        spots = new float[count][];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, 6.5f, turn);
            float x = spots[i][0], z = spots[i][1];
            posts[i] = bone();
            posts[i].add(block("polished_blackstone", x, 0.5f, z, 0.9f, 1, 0.9f));
            posts[i].add(block("crying_obsidian", x, 1.2f, z, 0.6f, 0.5f, 0.6f).glow(0xAA44FF));
            chains[i] = add(bone(), Shapes.chain(new Vector3f(x, 1.4f, z), new Vector3f(x * 0.15f, 10, Z), 0.3f));
            anchors.add("anchor" + i, x, 1.2f, z, 0.8f, Math.round(stage.option("hits")));
        }
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return 130 + count * (50 + Math.round(stage.option("hits")) * 12);
    }

    @Override
    protected String task() {
        return "Smash the bell's anchors!";
    }

    private int first() {
        return stage.warn() + ticks(30);
    }

    private int every() {
        return ticks(stage.option("toll-every"));
    }

    private float ringSpeed() {
        return stage.option("ring-speed") * stage.speed();
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int toll = first(); toll <= t; toll += every()) {
            float radius = (t - toll) * ringSpeed();
            if (radius <= 24) hits.add(new Hit.Ring(0, Z, radius, 0.6f * stage.size(), 0, 0.7f));
        }
        return hits;
    }

    @Override
    protected int colour() {
        return 0xC9A227;
    }

    @Override
    public void onStrike(String id, Actor by) {
        anchors.strike(id, now);
    }

    @Override
    protected boolean done() {
        return anchors.allBroken();
    }

    @Override
    protected void draw(int t, Frame f) {
        if (!succeeded() && t < deadline()) anchors.declare(f);
        float rise = smooth(t / 18f);
        float fallen = succeeded() ? smooth((t - succeededAt()) / 16f) : 0;
        int since = t < first() ? 1000 : (t - first()) % every();
        float swing = (float) (Math.sin(since * 0.22) * 0.5 * Math.exp(-since / 26.0));
        if (since > 900) swing = sin(t * 0.08) * 0.06f;
        f.bone(frame).at(0, -11 * (1 - rise), 0);
        f.bone(bell).at(0, 9.6f - 11 * (1 - rise) - fallen * 4.6f, Z).rotX(swing * (1 - fallen)).rotZ(fallen * 0.5f);
        f.bone(clapper).at(0, 9.4f - 11 * (1 - rise) - fallen * 4.6f, Z).rotX(-swing * 1.6f * (1 - fallen));
        for (int i = 0; i < count; i++) {
            boolean broken = anchors.broken("anchor" + i);
            if (broken) {
                f.bone(chains[i]).hide();
                f.bone(posts[i]).at(0, -0.6f, 0);
                if (t % 6 == 0) f.particle("SMOKE", spots[i][0], 0.8f, spots[i][1], 4, 0.3f);
            } else {
                f.bone(chains[i]).at(0, -12 * (1 - rise), 0);
                f.bone(posts[i]);
                if (t % 5 == 0) f.particle("SOUL_FIRE_FLAME", spots[i][0], 1.7f, spots[i][1], 2, 0.25f);
            }
        }
        if (t == 0) f.sound("block.bell.resonate", 0, 3, 6, 3f, 0.5f);
        if (!succeeded() && t >= first() && since == 0 && t < deadline()) {
            f.sound("block.bell.use", 0, 5, 8, 4f, 0.5f);
            f.sound("block.bell.resonate", 0, 5, 8, 3f, 0.6f);
            f.particle("END_ROD", 0, 5, Z - 1, 20, 1.5f);
        }
        if (!succeeded() && t >= first() && t % 3 == 0 && t < deadline()) {
            float radius = since * ringSpeed();
            if (radius <= 24) {
                for (int i = -5; i <= 5; i++) {
                    double a = PI + i * 0.11;
                    f.particle("CRIT", sin(a) * radius, 0.3f, Z + cos(a) * radius, 2, 0.15f);
                }
            }
        }
        if (succeeded() && t == succeededAt() + 14) {
            f.sound("block.anvil.land", 0, 1, 10, 3f, 0.5f);
            f.particle("CAMPFIRE_COSY_SMOKE", 0, 1, Z, 40, 2f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return anchors.coach(me, "Smash an anchor");
    }
}
