package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The lesson on Devil's Dream: a heart thumps in the dark. Four beds bounce, but only the one with the
 * nightmare under it bounces in time with the heartbeat. Punch that one, while shadow hands grope for you.
 */
class UnderTheBed extends LessonJob {
    private static final int BEDS = 4;

    private final float[][] beds = new float[BEDS][];
    private Bone[] bedBones;
    private final Drops hands = new Drops();
    private int real, finds, found, beatGap, handGap, ready;
    private int wrongAt = -100, foundAt = -100;
    private float wrongX, wrongZ, lastX, lastZ;

    @Override
    protected void make() {
        finds = Math.round(stage.option("finds"));
        beatGap = beat(stage.option("beat-ticks"), 22);
        handGap = beat(stage.option("hand-gap"), 34);
        real = stage.random.nextInt(BEDS);
        ready = stage.warn();
        double base = stage.random.nextDouble() * Math.PI * 2;
        bedBones = new Bone[BEDS];
        for (int i = 0; i < BEDS; i++) {
            beds[i] = polar(base + Math.PI * 2 * i / BEDS, 7);
            Bone bed = bone();
            bed.add(School.box("spruce_planks", 0, 0.5f, 0, 1.6f, 0.3f, 2.4f));
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    bed.add(School.box("stripped_spruce_log", x * 0.72f, 0.2f, z * 1.1f, 0.18f, 0.4f, 0.18f));
                }
            }
            bed.add(School.box("blue_wool", 0, 0.8f, -0.3f, 1.55f, 0.35f, 1.7f));
            bed.add(School.box("white_wool", 0, 0.85f, 0.85f, 1.1f, 0.3f, 0.6f));
            bed.add(School.box("spruce_planks", 0, 1.1f, 1.25f, 1.6f, 1.1f, 0.14f));
            // Every bed has something peeking out, so looking is no help
            for (int x = -1; x <= 1; x += 2) {
                bed.add(School.box("redstone_block", x * 0.25f, 0.2f, -1.22f, 0.2f, 0.12f, 0.06f).glow(0xFF2020));
            }
            bedBones[i] = bed;
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return finds * 130 + 160;
    }

    @Override
    protected String task() {
        return "Punch the bed that bounces WITH the heartbeat";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % handGap == 0) {
            for (Actor actor : stage.actors) hands.add(actor.pos.x, actor.pos.z, fit(1.15f), t + 32);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        return new ArrayList<>(hands.hits(t));
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("bed") || now < ready) return;
        int hit = id.charAt(3) - '0';
        if (hit == real) {
            found++;
            foundAt = now;
            lastX = beds[real][0];
            lastZ = beds[real][1];
            real = (real + 1 + stage.random.nextInt(BEDS - 1)) % BEDS;
        } else {
            wrongAt = now;
            wrongX = by.pos.x;
            wrongZ = by.pos.z;
        }
        ready = now + 30;
    }

    @Override
    protected boolean done() {
        return found >= finds;
    }

    /** How high bed i is just now. */
    private float bounce(int i, int t) {
        int since = Math.floorMod(t - stage.warn(), beatGap);
        // The empty beds are all a little late, each by its own amount
        int lag = i == real ? 0 : Math.round(beatGap * (0.3f + 0.2f * Math.floorMod(i - real - 1, BEDS)));
        int u = Math.floorMod(since - lag, beatGap);
        return u < 8 ? sin(Math.PI * u / 8) * 0.55f : 0;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        boolean live = running(t);
        if (live && t >= stage.warn() - 30 && Math.floorMod(t - stage.warn(), beatGap) == 0) {
            f.sound("entity.warden.heartbeat", 0, 2, 0, 4f, 1f);
            f.particle("SCULK_SOUL", stage.target.pos.x, 2.6f, stage.target.pos.z, 1, 0.1f);
        }
        for (int i = 0; i < BEDS; i++) {
            float x = beds[i][0];
            float z = beds[i][1];
            float yaw = (float) Math.atan2(x, z);
            float up = live && t >= stage.warn() - 30 ? bounce(i, t) : 0;
            f.bone(bedBones[i]).at(x, up - down, z).rotY(yaw);
            if (live && t >= ready) f.target("bed" + i, x, 0.9f, z, 1.0f);
        }
        hands.show(t, f, "wither_rose");
        if (t == foundAt + 1) {
            f.sound("entity.phantom.death", lastX, 1, lastZ, 2f, 1.6f);
            f.particle("SQUID_INK", lastX, 1.2f, lastZ, 25, 0.5f);
            if (!succeeded()) f.notice("Found! It has crept under another bed", GOOD);
        }
        if (t == wrongAt + 1) {
            f.hit(new Hit.Circle(wrongX, wrongZ, 0.4f, 0, 3));
            f.particle("SQUID_INK", wrongX, 1.4f, wrongZ, 20, 0.4f);
            f.notice("Only a sock under that one. Boo!", BAD);
            f.sound("entity.ghast.scream", wrongX, 1, wrongZ, 1.5f, 1.6f);
        }
        if (passed(t)) {
            f.notice("Nightmare caught! In Devil's Dream, a Night Light calms dread", GOOD);
            f.particle("END_ROD", 0, 3, 0, 60, 2f);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float[] spot = shortOf(beds[real][0], beds[real][1], 3);
        Coach go = Coach.run(spot[0], spot[1], "Find the bed that keeps time");
        return t >= ready && me.distanceXZ(beds[real][0], beds[real][1]) <= 3.6f ? go.striking("bed" + real) : go;
    }
}
