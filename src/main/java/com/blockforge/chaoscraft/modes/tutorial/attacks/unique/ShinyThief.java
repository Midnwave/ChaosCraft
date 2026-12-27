package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A magpie is after the class's gold stars and dives at whoever has the most. Stand in the lit cage
 * until it picks its spot, then step out, so the cage drops on the thief instead.
 */
class ShinyThief extends LessonJob {
    private static final int FLY = 30;

    private final float[][] cages = new float[3][];
    private Bone[] frames;
    private Bone body, leftWing, rightWing;
    private final Drops twigs = new Drops();
    private int need, caught, every, armed, fly, lockedAt = -1000, gotAt = -100, dived = -1, got = -1;
    private float spotX, spotZ;
    private final Vector3f from = new Vector3f(), perch = new Vector3f();

    @Override
    protected void make() {
        need = Math.round(stage.option("catches"));
        every = beat(stage.option("dive-gap"), 66);
        fly = beat(FLY, 26);
        double base = stage.random.nextDouble() * Math.PI * 2;
        frames = new Bone[3];
        for (int i = 0; i < 3; i++) {
            cages[i] = polar(base + Math.PI * 2 * i / 3, 6);
            Bone b = bone();
            for (int k = 0; k < 8; k++) {
                double a = Math.PI * 2 * k / 8;
                b.add(School.box("iron_bars", sin(a) * 1.25f, 1.0f, cos(a) * 1.25f, 0.9f, 2.0f, 0.9f).rotY(a));
            }
            b.add(School.box("iron_block", 0, 2.1f, 0, 2.2f, 0.2f, 2.2f));
            b.add(School.box("iron_chain[axis=y]", 0, 3.2f, 0, 0.5f, 2.0f, 0.5f));
            frames[i] = b;
        }
        armed = stage.random.nextInt(3);
        body = bone();
        body.add(School.box("black_concrete", 0, 0, 0, 0.8f, 0.7f, 1.3f));
        body.add(School.box("white_concrete", 0, -0.22f, 0.1f, 0.84f, 0.4f, 0.8f));
        body.add(School.box("black_concrete", 0, 0.4f, 0.8f, 0.6f, 0.6f, 0.6f));
        body.add(School.box("gray_concrete", 0, 0.34f, 1.28f, 0.16f, 0.16f, 0.5f));
        body.add(School.box("black_concrete", 0, 0.1f, -1.2f, 0.35f, 0.14f, 1.4f));
        body.add(School.box("cyan_concrete", 0, 0.16f, -1.9f, 0.4f, 0.1f, 0.6f));
        for (int k = -1; k <= 1; k += 2) body.add(School.box("yellow_concrete", k * 0.3f, 0.52f, 0.9f, 0.08f, 0.14f, 0.14f));
        leftWing = wing(-1);
        rightWing = wing(1);
        perch.set(0, 7, 10);
        from.set(perch);
    }

    private Bone wing(int side) {
        Bone b = bone();
        b.add(School.box("black_concrete", side * 0.7f, 0, 0, 1.3f, 0.12f, 0.9f));
        b.add(School.box("white_concrete", side * 1.5f, 0, -0.1f, 0.7f, 0.1f, 0.7f));
        b.add(School.box("black_concrete", side * 2.0f, 0, -0.25f, 0.5f, 0.08f, 0.4f));
        return b;
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((need + 1) * stage.option("dive-gap")) + 110;
    }

    @Override
    protected String task() {
        return "Bait the magpie into the lit cage";
    }

    /** Whoever has the most stars; the one it was sent for when nobody has more. */
    private Actor shiniest() {
        Actor best = stage.target;
        for (Actor actor : stage.actors) if (stage.stacks(actor) > stage.stacks(best)) best = actor;
        return best;
    }

    private boolean diving(int t) {
        return t >= lockedAt && t < lockedAt + fly + 14;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() + 20 && (t - stage.warn() - 20) % every == 0) {
            Actor prey = shiniest();
            spotX = prey.pos.x;
            spotZ = prey.pos.z;
            lockedAt = t;
            dived = got;
            f.sound("entity.parrot.imitate.phantom", spotX, 2, spotZ, 3f, 1.4f);
        }
        if (t == lockedAt + fly) {
            float x = cages[armed][0];
            float z = cages[armed][1];
            if (Math.hypot(spotX - x, spotZ - z) <= 1.3f) {
                caught++;
                got = armed;
                gotAt = t;
                armed = (armed + 1 + stage.random.nextInt(2)) % 3;
                if (caught < need) f.notice("Caged! It squeezes out, " + (need - caught) + " to go", GOOD);
            }
        }
        // Dropped twigs keep dawdlers moving between dives
        if (lockedAt > 0 && t == lockedAt + fly + 2) {
            for (Actor actor : stage.actors) twigs.add(actor.pos.x, actor.pos.z, fit(0.9f), t + 28);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>(twigs.hits(t));
        int into = t - lockedAt - fly;
        if (into >= 0 && into < 3) {
            hits.add(new Hit.Circle(spotX, spotZ, fit(1.0f), 0, 2.4f));
            if (into == 0 && t == gotAt) hits.add(new Hit.Circle(cages[got][0], cages[got][1], 1.5f, 0, 2.4f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return caught >= need;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        for (int i = 0; i < 3; i++) {
            float x = cages[i][0];
            float z = cages[i][1];
            boolean shut = got == i && t - gotAt < 30;
            float hang = shut ? Math.max(0, 3 - (t - gotAt) * 1.5f) : 3.4f;
            f.bone(frames[i]).at(x, hang + down, z);
            if (i == armed && running(t)) {
                if (t % 4 == 0) f.warn(new Hit.Circle(x, z, 1.3f, 0, 2), 0x60FF60);
                if (t % 5 == 0) f.particle("END_ROD", x, 5.6f, z, 3, 0.4f);
            }
        }
        float x;
        float y;
        float z;
        float yaw;
        if (diving(t) && !succeeded()) {
            float u = clamp01((t - lockedAt) / (float) fly);
            float away = clamp01((t - lockedAt - fly - 6) / 8f);
            x = lerp(lerp(from.x, spotX, u), perch.x, away);
            z = lerp(lerp(from.z, spotZ, u), perch.z, away);
            y = lerp(lerp(from.y, 0.9f, u * u), perch.y, away);
            yaw = (float) Math.atan2(spotX - from.x, spotZ - from.z);
            if (t % 4 == 0 && t < lockedAt + fly) f.warn(new Hit.Circle(spotX, spotZ, fit(1.0f), 0, 2.4f), 0xFF4030);
        } else {
            double a = t * 0.05;
            x = sin(a) * 9;
            z = cos(a) * 9;
            y = 7 + sin(t * 0.1) * 0.4f + down;
            yaw = (float) (a + Math.PI / 2);
            perch.set(x, y, z);
            from.set(x, y, z);
        }
        if (succeeded()) {
            x = cages[got][0];
            z = cages[got][1];
            y = 0.8f;
        }
        float flap = succeeded() ? 0.1f : sin(t * 0.7) * 0.6f;
        f.bone(body).at(x, y, z).rotY(yaw);
        f.bone(leftWing).at(x, y + 0.2f, z).rotY(yaw).rotZ(-flap);
        f.bone(rightWing).at(x, y + 0.2f, z).rotY(yaw).rotZ(flap);
        twigs.show(t, f, "stick");
        if (t == lockedAt + fly && !succeeded()) {
            f.sound("entity.player.attack.strong", spotX, 1, spotZ, 2f, 0.6f);
            f.particle("CRIT", spotX, 0.5f, spotZ, 20, 0.6f);
        }
        if (t == gotAt) {
            f.sound("block.anvil.land", cages[got][0], 1, cages[got][1], 2f, 1.3f);
            f.particle("WHITE_SMOKE", cages[got][0], 0.5f, cages[got][1], 25, 1f);
        }
        if (passed(t)) {
            f.notice("Thief caught, stars safe!", GOOD);
            star(f, shiniest());
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (me != shiniest()) return rest("Keep well clear");
        float x = cages[armed][0];
        float z = cages[armed][1];
        if (t >= lockedAt && t < lockedAt + fly + 4) {
            // Out toward the middle, away from both the dive and the cage
            float length = (float) Math.max(0.1, Math.hypot(spotX, spotZ));
            float out = Math.max(0, length - 3.2f) / length;
            return Coach.run(spotX * out, spotZ * out, "Now step out!");
        }
        return me.distanceXZ(x, z) < 0.4f ? rest("Wait for it to pick you") : Coach.run(x, z, "Wait in the lit cage");
    }
}
