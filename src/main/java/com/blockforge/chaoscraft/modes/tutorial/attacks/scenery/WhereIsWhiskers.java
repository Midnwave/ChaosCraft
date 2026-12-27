package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * The class pet is hiding among clockwork copies. Only the real Whiskers purrs hearts; the toys spit
 * gear sparks. Punch a toy and its spring lets go.
 */
class WhereIsWhiskers extends ToyJob {
    private static final float YARD = 13f;
    private static final float RING = 7.4f;

    private Bone room;
    private Bone[] crates, yarn;
    private float[][] seats;
    private int cats, rounds, round, real, gap, purr, foundAt = -100, sprungAt = -100, sprung = -1;
    private float speed;
    private final List<float[]> balls = new ArrayList<>();
    private Tasks.WeakPoints pick;

    @Override
    protected void make() {
        cats = Math.round(stage.option("cats"));
        rounds = Math.round(stage.option("rounds"));
        purr = Math.round(stage.option("purr-ticks"));
        gap = beat(stage.option("yarn-gap"), 24);
        speed = 0.24f * stage.speed();
        seats = new float[cats][];
        hide();

        room = bone();
        for (int k = -1; k <= 1; k += 2) {
            room.add(Toy.box("stripped_oak_log", k * 11.5f, 2.0f, 4, 0.5f, 4, 0.5f));
            room.add(Toy.box("white_wool", k * 11.5f, 4.3f, 4, 2.2f, 0.4f, 2.2f));
            room.add(Toy.box("light_blue_wool", k * 11.5f, 0.3f, 4, 2.6f, 0.6f, 2.6f));
        }
        Toy.round(room, "red_wool", 0, 0, 11.8f, 1.6f, 0.4f);
        Toy.ball(room, "pink_wool", 0, 0.9f, 11.8f, 0.6f);
        crates = new Bone[cats];
        for (int i = 0; i < cats; i++) {
            Bone crate = bone();
            crate.add(Toy.box("barrel[facing=up]", 0, 0.5f, 0, 1.2f, 1.0f, 1.2f));
            crate.add(Toy.box(Toy.BRIGHT[i % Toy.BRIGHT.length].replace("concrete", "carpet"), 0, 1.06f, 0, 1.3f, 0.12f, 1.3f));
            crates[i] = crate;
        }
        yarn = new Bone[6];
        for (int i = 0; i < yarn.length; i++) {
            yarn[i] = bone();
            String wool = Toy.BRIGHT[(i * 3) % Toy.BRIGHT.length].replace("concrete", "wool");
            Toy.ball(yarn[i], wool, 0, 0, 0, 0.75f);
            yarn[i].add(Toy.box("white_wool", 0, 0, 0, 1.6f, 0.12f, 0.12f).rotZ(0.6));
        }
    }

    /** The cats settle somewhere new, and one of them is the real one. */
    private void hide() {
        double turn = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < cats; i++) seats[i] = around(i, cats, RING - (i % 2) * 1.2f, (float) turn);
        real = stage.random.nextInt(cats);
        pick = new Tasks.WeakPoints();
        for (int i = 0; i < cats; i++) pick.add("cat" + i, seats[i][0], 1.5f, seats[i][1], 0.7f, 1);
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        // A purr takes as long as it takes, however fast the rest is
        return Math.round((rounds * (purr * 3 + 170) + 80) * (float) Math.sqrt(stage.speed()));
    }

    @Override
    protected String task() {
        return "Find the real Whiskers";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() - 8 && (t - stage.warn() + 8) % gap == 0) {
            Actor p = stage.actors.get(stage.random.nextInt(stage.actors.size()));
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = sin(a) * 12;
            float z = cos(a) * 12;
            float dx = p.pos.x - x;
            float dz = p.pos.z - z;
            float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            balls.add(new float[]{x, z, dx / length, dz / length, t + 8});
        }
        pick.declare(f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (succeeded() || now < stage.warn() || now < foundAt + 20 || now < sprungAt + 24) return;
        if (!pick.strike(id, now)) return;
        int i = Integer.parseInt(id.substring(3));
        if (i == real) {
            foundAt = now;
            round++;
            if (round < rounds) hide();
        } else {
            sprungAt = now;
            sprung = i;
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] b : balls) {
            float d = (t - b[4]) * speed;
            if (d >= 0 && d <= 24) hits.add(new Hit.Circle(b[0] + b[2] * d, b[1] + b[3] * d, 0.7f, 0, 1.6f));
        }
        if (sprung >= 0 && t >= sprungAt + 14 && t < sprungAt + 18) {
            hits.add(new Hit.Circle(seats[sprung][0], seats[sprung][1], 2.4f, 0, 3));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(room).at(0, -down, 0);
        float fresh = smooth((t - foundAt) / 20f);
        for (int i = 0; i < cats; i++) {
            float x = seats[i][0];
            float z = seats[i][1];
            boolean spring = i == sprung && t - sprungAt < 30;
            float hop = fresh < 1 && !succeeded() ? sin(Math.PI * fresh) * 1.6f : 0;
            float shake = spring && t - sprungAt < 14 ? sin(t * 2.5) * 0.12f : 0;
            float pop = spring && t - sprungAt >= 14 ? sin(Math.PI * (t - sprungAt - 14) / 16f) * 1.5f : 0;
            f.bone(crates[i]).at(x + shake, -down, z);
            float yaw = (float) Math.toDegrees(Math.atan2(x, -z));
            f.prop("cat" + i, "mob:cat", x + shake, 1.12f + hop + pop - down, z, yaw, 1.4f);
            if (succeeded() || t < 24) continue;
            // The tell: the real one purrs a heart now and then, the toys cough up sparks
            if (i == real && (t + 7) % purr < 3) {
                f.particle("HEART", x, 2.5f, z, 1, 0.2f);
                if ((t + 7) % purr == 0) f.sound("entity.cat.purr", x, 1.5f, z, 2f, 1.2f);
            } else if (i != real && (t + i * 13) % purr < 2) {
                f.particle("CRIT", x, 2.3f, z, 4, 0.25f);
                if ((t + i * 13) % purr == 0) f.sound("block.lever.click", x, 1.5f, z, 1.5f, 1.8f);
            }
        }
        if (succeeded() && t == succeededAt() + 2) Toy.confetti(f, seats[real][0], 3, seats[real][1], 25);
        for (int i = 0; i < yarn.length; i++) f.bone(yarn[i]).hide();
        for (int i = balls.size() - 1, shown = 0; i >= 0 && shown < yarn.length && !succeeded(); i--) {
            float[] b = balls.get(i);
            float d = (t - b[4]) * speed;
            if (d > 24) continue;
            if (d < 0) {
                if (t % 3 == 0) f.warn(new Hit.Lane(b[0], b[1], b[0] + b[2] * 18, b[1] + b[3] * 18, 1.6f, 0, 1.6f), 0xFF80B0);
                d = 0;
            }
            f.bone(yarn[shown]).at(b[0] + b[2] * d, 0.75f, b[1] + b[3] * d).rotY((float) Math.atan2(b[2], b[3])).rotX(d * 1.3);
            if (d > 0 && t % 4 == 0) f.particle("WHITE_ASH", b[0] + b[2] * d, 0.2f, b[1] + b[3] * d, 3, 0.3f);
            shown++;
        }
        if (sprung >= 0 && !succeeded()) {
            float x = seats[sprung][0];
            float z = seats[sprung][1];
            if (t - sprungAt < 14 && t % 3 == 0) f.warn(new Hit.Circle(x, z, 2.4f, 0, 3), 0xFF5030);
            if (t == sprungAt) {
                f.sound("block.tripwire.click_on", x, 1.5f, z, 3f, 0.7f);
                f.notice("That one was clockwork! Get back", 0xFF6060);
            }
            if (t == sprungAt + 14) {
                f.sound("entity.slime.jump", x, 1.5f, z, 3f, 0.6f);
                f.sound("entity.generic.explode", x, 1.5f, z, 1.5f, 1.8f);
                f.particle("POOF", x, 1.6f, z, 40, 1.2f);
                f.particle("CRIT", x, 1.8f, z, 50, 1.6f);
            }
        }
        if (t == foundAt && t > 0) {
            f.sound("entity.cat.ambient", 0, 2, 0, 3f, 1.3f);
            f.notice(succeeded() ? "Whiskers is safe!" : "Found! Whiskers has run off again", 0x80FF80);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        // Waits long enough to have seen a purr, then goes to the right one
        if (t < Math.max(stage.warn(), foundAt + 24) + purr) {
            return new Coach(null, null, false, false, false, "Watch for the hearts");
        }
        return pick.coach(me, "cat" + real, "That one purrs: punch it");
    }
}
