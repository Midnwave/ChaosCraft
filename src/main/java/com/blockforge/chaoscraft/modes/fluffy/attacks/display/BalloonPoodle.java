package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

/**
 * A balloon animal poodle is being blown up past all reason. Pop the knots round it before it bursts;
 * every time it bounces, a shockwave runs along the floor.
 */
final class BalloonPoodle extends FluffyJob {
    private static final float DOG_Z = 7;

    private Bone dog, tail;
    private Bone[] knots;
    private float[][] spots;
    private final Tasks.WeakPoints points = new Tasks.WeakPoints();
    private int every, hops, thumps;
    private boolean[] popped;
    private String struck;

    private static void balloon(Bone b, Vector3f from, Vector3f to, float thick) {
        b.add(Shapes.beam("pink_concrete", from, to, thick).ghost());
        FluffyShapes.ball(b, "pink_concrete", from.x, from.y, from.z, thick * 0.55f);
        FluffyShapes.ball(b, "pink_concrete", to.x, to.y, to.z, thick * 0.55f);
    }

    @Override
    protected void make() {
        size = stage.size();
        int count = Math.round(stage.option("knots"));
        thumps = Math.round(stage.option("thumps"));
        every = beat(stage.option("bounce-every"));

        // Built facing +z: legs, body, neck, head, snout, ears and a pompom tail
        dog = bone();
        for (int side = -1; side <= 1; side += 2) {
            balloon(dog, new Vector3f(side * 0.9f, 0.4f, 1.3f), new Vector3f(side * 0.6f, 2.4f, 1.1f), 0.7f);
            balloon(dog, new Vector3f(side * 0.9f, 0.4f, -1.5f), new Vector3f(side * 0.6f, 2.4f, -1.2f), 0.7f);
            balloon(dog, new Vector3f(side * 0.55f, 5.2f, 2.0f), new Vector3f(side * 1.3f, 3.6f, 1.8f), 0.75f);
            FluffyShapes.ball(dog, "black_concrete", side * 0.34f, 5.15f, 2.95f, 0.17f);
        }
        balloon(dog, new Vector3f(0, 2.6f, -1.3f), new Vector3f(0, 2.7f, 1.0f), 1.35f);
        balloon(dog, new Vector3f(0, 2.9f, 1.1f), new Vector3f(0, 4.6f, 1.9f), 0.8f);
        FluffyShapes.ball(dog, "pink_concrete", 0, 4.95f, 2.1f, 0.95f);
        balloon(dog, new Vector3f(0, 4.7f, 2.6f), new Vector3f(0, 4.55f, 3.6f), 0.6f);
        FluffyShapes.ball(dog, "black_concrete", 0, 4.7f, 3.95f, 0.25f);
        FluffyShapes.ball(dog, "magenta_wool", 0, 5.85f, 2.0f, 0.55f);
        tail = bone();
        balloon(tail, new Vector3f(0, 0, 0), new Vector3f(0, 1.6f, -0.7f), 0.5f);
        FluffyShapes.ball(tail, "magenta_wool", 0, 1.95f, -0.85f, 0.55f);

        float turn = stage.random.nextFloat() * 6.28f;
        knots = new Bone[count];
        spots = new float[count][];
        popped = new boolean[count];
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, 2.6f, turn);
            spots[i] = new float[]{at[0], DOG_Z + at[1]};
            points.add("knot" + i, spots[i][0], 1.2f, spots[i][1], 0.6f, thumps);
            knots[i] = bone();
            FluffyShapes.ball(knots[i], "white_wool", 0, 0, 0, 0.45f);
            FluffyShapes.ball(knots[i], "red_concrete", 0, 0.4f, 0, 0.18f);
            knots[i].add(Shapes.beam("white_concrete", new Vector3f(),
                    new Vector3f(-at[0] * 0.6f, 1.2f, -at[1] * 0.6f), 0.1f).ghost());
        }
        for (int s = stage.warn(); s + 14 < deadline(); s += every) {
            int land = s + 14;
            float pace = 0.32f * stage.speed();
            // It only has its bite once it is out past the knots
            dangers.add(land + (int) (1.6f / pace), land + (int) (17 / pace),
                    t -> new Hit.Ring(0, DOG_Z, 1.5f + (t - land) * pace, 0.6f * size, 0, 0.55f));
        }
        hops = (deadline() - stage.warn()) / every + 1;
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("knots") * (36 + 12 * stage.option("thumps")) + 140);
    }

    @Override
    protected String task() {
        return "Pop every knot before it bursts";
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (points.strike(id, now)) struck = id;
    }

    @Override
    protected void work(int t, Frame f) {
        if (struck == null) return;
        int i = Integer.parseInt(struck.substring(4));
        struck = null;
        float x = spots[i][0], z = spots[i][1];
        f.sound("entity.slime.squish", x, 1, z, 3f, 1.8f);
        f.particle("CRIT", x, 1.3f, z, 10, 0.3f);
        if (points.broken("knot" + i) && !popped[i]) {
            popped[i] = true;
            f.sound("entity.firework_rocket.blast", x, 1, z, 3f, 1.6f);
            f.particle("POOF", x, 1.2f, z, 25, 0.6f);
            FluffyShapes.confetti(f, x, 1.4f, z, 0.9f, 8);
        }
    }

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    @Override
    protected void pose(int t, Frame f) {
        if (!succeeded()) points.declare(f);
        float rise = smooth(t / 16f);
        int since = t - stage.warn();
        float hop = 0;
        if (since >= 0 && since / every < hops && since % every < 14 && !succeeded()) {
            hop = sin(since % every / 14f * Math.PI) * 2.6f;
            if (since % every == 0) f.sound("block.slime_block.step", 0, 1, DOG_Z, 3f, 0.6f);
        }
        if (since >= 14 && (since - 14) % every == 0 && !succeeded()) {
            f.sound("block.slime_block.fall", 0, 0, DOG_Z, 4f, 0.5f);
            f.particle("GUST", 0, 0.5f, DOG_Z, 6, 1.5f);
        }
        for (Hit hit : hazards(t)) {
            if (hit instanceof Hit.Ring ring) {
                int dots = Math.min(26, Math.round(ring.radius() * 3));
                for (int i = 0; i < dots; i++) {
                    double a = Math.PI * 2 * i / dots;
                    float x = sin(a) * ring.radius(), z = DOG_Z + cos(a) * ring.radius();
                    if (Math.hypot(x, z) < 12) f.dust(0xFF6FB5, x, 0.3f, z, 1, 0.1f, 1.5f);
                }
            }
        }
        float puff = succeeded() ? lerp(1.3f, 0.35f, smooth((t - succeededAt()) / 24f)) : 0.85f + 0.45f * urgency();
        float fly = succeeded() ? (t - succeededAt()) : 0;
        f.bone(dog).at(sin(fly * 0.9) * fly * 0.08f, hop - 6 * (1 - rise) + fly * 0.22f,
                        DOG_Z + cos(fly * 0.7) * fly * 0.05f)
                .rotY(Math.PI + fly * 0.35).scale(puff);
        f.bone(tail).at(0, 2.9f * puff + hop - 6 * (1 - rise) + fly * 0.22f, DOG_Z + 1.5f * puff)
                .rotY(Math.PI).rotZ(0.5 * sin(t * 0.5)).scale(puff);
        if (succeeded() && since % 3 == 0) {
            f.particle("CLOUD", 0, 2 + fly * 0.2f, DOG_Z, 8, 0.6f);
            if (t == succeededAt() + 1) f.sound("entity.puffer_fish.blow_out", 0, 3, DOG_Z, 4f, 0.5f);
        }
        if (!succeeded() && t % 20 == 0 && t > 0) f.sound("block.slime_block.place", 0, 3, DOG_Z, 2f,
                0.5f + urgency());
        for (int i = 0; i < knots.length; i++) {
            Frame.State knot = f.bone(knots[i]).at(spots[i][0], 1.2f + 0.1f * sin(t * 0.2 + i), spots[i][1]);
            if (popped[i] || succeeded()) knot.hide();
            else knot.scale(rise * (0.6f + 0.4f * points.health("knot" + i) / Math.max(1, thumps)));
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return points.coach(me, "Pop the knots");
    }
}
