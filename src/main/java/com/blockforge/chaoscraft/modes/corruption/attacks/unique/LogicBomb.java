package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A logic bomb with a fuse from each side of the yard. Sparks crawl down the wires; punch each wire's
 * splice before its spark passes it. The sparks are not all as fast: read which one is nearest.
 */
public class LogicBomb extends SysJob {
    private static final float BZ = 3;

    private int wires, hits;
    private float[][] start, splice;
    private int[] reaches, cut;
    private Bone bomb, clock;
    private Bone[] early, late, splices, sparks;
    private final Tasks.WeakPoints points = new Tasks.WeakPoints();
    private int blown = -1;

    @Override
    protected void make() {
        wires = Math.round(stage.option("wires"));
        hits = Math.round(stage.option("splice-hits"));
        start = new float[wires][];
        splice = new float[wires][];
        reaches = new int[wires];
        cut = new int[wires];
        double turn = stage.random.nextDouble() * 6.283;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < wires; i++) order.add(i);
        java.util.Collections.shuffle(order, stage.random);
        int length = deadline() - stage.warn();
        for (int i = 0; i < wires; i++) {
            double a = turn + Sys.TAU * i / wires;
            start[i] = new float[]{sin(a) * 11, cos(a) * 11};
            splice[i] = new float[]{lerp(start[i][0], 0, 0.45f), lerp(start[i][1], BZ, 0.45f)};
            reaches[i] = stage.warn() + Math.round(length * (0.62f + 0.33f * order.get(i) / Math.max(1, wires - 1)));
            cut[i] = -1;
            points.add("splice" + i, splice[i][0], 0.7f, splice[i][1], 0.6f, hits);
        }
        bomb = bone();
        bomb.add(Sys.box("tnt", 0, 0.8f, 0, 1.6f, 1.6f, 1.6f));
        bomb.add(Sys.box("iron_block", 0, 1.7f, 0, 0.6f, 0.2f, 0.6f));
        bomb.add(Sys.box("redstone_block", 0, 1.95f, 0, 0.2f, 0.34f, 0.2f));
        clock = bone();
        clock.add(Sys.box("black_concrete", 0, 0, 0, 1.3f, 0.7f, 0.14f));
        clock.add(Sys.box("red_concrete", -0.3f, 0, 0.09f, 0.14f, 0.44f, 0.04f));
        clock.add(Sys.box("red_concrete", 0.3f, 0, 0.09f, 0.14f, 0.44f, 0.04f));
        early = new Bone[wires];
        late = new Bone[wires];
        splices = new Bone[wires];
        sparks = new Bone[wires];
        for (int i = 0; i < wires; i++) {
            early[i] = bone();
            early[i].add(Sys.beam("redstone_block", start[i][0], 0.12f, start[i][1], splice[i][0], 0.12f, splice[i][1], 0.16f));
            early[i].add(Sys.box("redstone_lamp", start[i][0], 0.4f, start[i][1], 0.7f, 0.8f, 0.7f));
            late[i] = bone();
            late[i].add(Sys.beam("redstone_block", splice[i][0], 0.12f, splice[i][1], 0, 0.12f, BZ, 0.16f));
            splices[i] = bone();
            splices[i].add(Sys.box("gold_block", 0, 0.7f, 0, 0.55f, 0.4f, 0.55f));
            splices[i].add(Sys.box("iron_block", 0, 0.3f, 0, 0.2f, 0.45f, 0.2f));
            sparks[i] = bone();
            for (Part part : Shapes.orb("shroomlight", 0.4f)) sparks[i].add(part.ghost());
        }
        int every = Math.max(40, ticks(stage.option("pulse-ticks")));
        float speed = 0.3f * stage.speed();
        for (int from = stage.warn() + 30; from < deadline(); from += every) {
            for (int k = 0; k * speed < 16 && from + k < deadline(); k++) {
                plan(from + k, 1, new Hit.Ring(0, BZ, 1 + k * speed, 0.5f * stage.size(), 0, Sys.LOW));
            }
        }
    }

    @Override
    protected int window() {
        return 110 + wires * 75;
    }

    /** How far down its wire a spark is: 0 at the start, the splice at 0.45, the bomb at 1. */
    private float along(int i, int t) {
        return 0.45f * clamp01((t - stage.warn()) / (float) (reaches[i] - stage.warn()));
    }

    private float[] spark(int i, int t) {
        float p = along(i, t);
        return new float[]{lerp(start[i][0], 0, p), lerp(start[i][1], BZ, p)};
    }

    @Override
    protected List<Hit> hazardsAt(int t) {
        if (t < stage.warn()) return List.of();
        List<Hit> hits = new ArrayList<>(planned(t));
        for (int i = 0; i < wires; i++) {
            if (cut[i] >= 0 || t >= reaches[i]) continue;
            float[] s = spark(i, t);
            hits.add(new Hit.Circle(s[0], s[1], 1f * stage.size(), 0, Sys.FULL));
        }
        return hits;
    }

    @Override
    protected String task() {
        return "Cut every fuse at its gold splice before the spark gets past it.";
    }

    @Override
    protected void work(int t, Frame f) {
        points.declare(f);
        for (int i = 0; i < wires; i++) {
            if (cut[i] < 0 && points.broken("splice" + i)) {
                cut[i] = t;
                f.sound("block.tripwire.click_off", splice[i][0], 1, splice[i][1], 3f, 0.8f);
                Sys.burst(f, splice[i][0], 0.8f, splice[i][1], 0.5f);
            } else if (cut[i] < 0 && t == reaches[i] && blown < 0) {
                blown = t;
            }
        }
    }

    @Override
    protected boolean done() {
        return blown < 0 && points.allBroken();
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        if (blown >= 0 && t >= blown && t < blown + 3) {
            f.hit(new Hit.Circle(0, 0, yardRadius() + 1, -1, 30));
            if (t == blown) blast(f);
        }
        float grow = smooth(t / 14f);
        float throb = succeeded() ? 1 : 1 + 0.08f * sin(t * (0.2 + urgency() * 0.8));
        Sys.pose(f, bomb).at(0, 0, BZ).scale(grow * throb);
        float look = (float) Math.atan2(stage.target.pos.x, stage.target.pos.z - BZ);
        Sys.pose(f, clock).at(0, 3, BZ).rotY(look);
        for (int i = 0; i < wires; i++) {
            Sys.pose(f, early[i]).at(0, -1.5f * (1 - grow), 0);
            if (cut[i] >= 0) {
                f.bone(late[i]).hide();
                f.bone(splices[i]).hide();
                f.bone(sparks[i]).hide();
                continue;
            }
            Sys.pose(f, late[i]).at(0, -1.5f * (1 - grow), 0);
            Sys.pose(f, splices[i]).at(splice[i][0], 0, splice[i][1]).rotY(t * 0.1).scale(grow);
            float[] s = spark(i, t);
            Sys.pose(f, sparks[i]).at(s[0], 0.5f, s[1]).rotY(t * 0.4).rotX(t * 0.3).scale(grow * (t % 4 < 2 ? 1.15f : 0.9f));
            if (t % 3 == i % 3) f.particle("FLAME", s[0], 0.5f, s[1], 4, 0.3f);
            if (t % 14 == i * 4 % 14 && t >= stage.warn()) f.sound("block.redstone_torch.burnout", s[0], 0.5f, s[1], 1f, 1.6f);
            if (t % 8 == 0) f.dust(Sys.GOLD, splice[i][0], 1.6f, splice[i][1], 3, 0.1f, 1.4f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        boolean was = points.broken(id);
        points.strike(id, now);
        // The cut wire earths a stack out of whoever cut it
        if (!was && points.broken(id)) stage.release(by);
    }

    @Override
    protected Coach job(int t, Actor me) {
        int next = -1;
        for (int i = 0; i < wires; i++) {
            if (cut[i] < 0 && (next < 0 || reaches[i] < reaches[next])) next = i;
        }
        if (next < 0) return Coach.NONE;
        // Stand on the bomb's side of the splice, away from where the spark is coming from
        float dx = -splice[next][0], dz = BZ - splice[next][1];
        float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        Coach go = Coach.run(splice[next][0] + dx / length * 1.8f, splice[next][1] + dz / length * 1.8f, "Cut it")
                .lookingAt(splice[next][0], splice[next][1]);
        return me.distanceXZ(splice[next][0], splice[next][1]) <= 3.4f ? go.striking("splice" + next) : go;
    }
}
