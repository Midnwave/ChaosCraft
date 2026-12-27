package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

/**
 * A kitten as tall as a house plays tennis with balls of yarn. Get under each serve and punch it back;
 * enough returns and the kitten gives up. Its tail sweeps the court while you play.
 */
final class KittenTennis extends FluffyJob {
    private static final float RACKET_X = 2.6f, RACKET_Y = 3.2f, RACKET_Z = 9.2f;

    private Bone cat, head, racket, net, ball, tail;
    private Tasks.Volley volley;
    private float toX, toZ;
    private int rally, flight, next, returned, served = -100, swingAt = -100;

    @Override
    protected void make() {
        size = stage.size();
        rally = Math.round(stage.option("rally"));
        flight = Math.max(18, beat(stage.option("flight-ticks")));
        next = stage.warn() + 4;

        cat = bone();
        FluffyShapes.ball(cat, "orange_wool", 0, 1.7f, 0, 1.7f);
        FluffyShapes.ball(cat, "white_wool", 0, 1.5f, 1.0f, 0.9f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(cat, "orange_wool", side * 1.3f, 0.6f, 0.9f, 0.6f);
            FluffyShapes.ball(cat, "white_wool", side * 1.35f, 0.3f, 1.5f, 0.4f);
        }
        head = bone();
        FluffyShapes.catHead(head, 0, 1.3f, "orange_wool", "pink_concrete", "lime_concrete");
        FluffyShapes.add(head, "red_concrete", 0, 1.05f, 0.4f, 2.0f, 0.25f, 1.7f);
        FluffyShapes.add(head, "white_concrete", 0, 1.25f, 0.4f, 2.05f, 0.14f, 1.72f);

        racket = bone();
        FluffyShapes.at(racket, FluffyShapes.turnX(Shapes.ring("red_concrete", 1.2f, 16, 0.22f, 0.22f, 0),
                Math.PI / 2), 0, 1.6f, 0);
        for (int i = -2; i <= 2; i++) {
            float reach = (float) Math.sqrt(1.44f - i * i * 0.2f);
            FluffyShapes.add(racket, "white_concrete", i * 0.45f, 1.6f, 0, 0.05f, reach * 2, 0.05f);
            FluffyShapes.add(racket, "white_concrete", 0, 1.6f + i * 0.45f, 0, reach * 2, 0.05f, 0.05f);
        }
        FluffyShapes.add(racket, "stripped_spruce_log", 0, -0.1f, 0, 0.3f, 1.2f, 0.3f);
        FluffyShapes.ball(racket, "orange_wool", 0, -0.4f, 0, 0.5f);

        net = bone();
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.candyCane(net, side * 4.6f, 0, 1.4f, 0.28f);
        }
        for (int i = 0; i < 4; i++) {
            FluffyShapes.add(net, "white_concrete", 0, 0.35f + i * 0.3f, 0, 9f, 0.05f, 0.05f);
        }
        for (int i = -8; i <= 8; i++) FluffyShapes.add(net, "white_concrete", i * 0.55f, 0.8f, 0, 0.05f, 0.95f, 0.05f);

        ball = bone();
        FluffyShapes.yarnBall(ball, 0, 0.6f * size, "lime_wool", "yellow_wool");

        tail = bone();
        for (int i = -10; i <= 10; i++) {
            FluffyShapes.add(tail, Math.floorMod(i, 3) == 0 ? "white_wool" : "orange_wool", i, 0.3f, 0, 1.05f, 0.5f,
                    0.5f);
        }
        int every = beat(stage.option("tail-every"));
        for (int s = stage.warn() + 60; s < deadline() + 40; s += every) {
            int from = s;
            float pace = 0.3f * stage.speed();
            float dir = (s / every) % 2 == 0 ? 1 : -1;
            dangers.add(from, from + (int) (22 / pace), t -> {
                float z = dir * (11 - (t - from) * pace);
                return new Hit.Lane(-10.5f, z, 10.5f, z, 0.45f, 0, 0.55f);
            });
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        float serve = stage.option("flight-ticks");
        return Math.round(rally * (serve * 1.5f + 26) + 110);
    }

    @Override
    protected String task() {
        return "Punch " + rally + " serves back at the kitten";
    }

    @Override
    protected void work(int t, Frame f) {
        if (volley == null) {
            if (t >= next && returned < rally) {
                float[] at = aim(stage.target, 1.2f);
                toX = at[0];
                toZ = at[1];
                volley = new Tasks.Volley(RACKET_X, RACKET_Y, RACKET_Z, toX, toZ, t, flight, 0);
                served = t;
                f.sound("entity.cat.purreow", RACKET_X, 3, RACKET_Z, 3f, 1.2f);
                f.sound("block.wool.hit", RACKET_X, 3, RACKET_Z, 3f, 0.6f);
            }
            return;
        }
        boolean landed = volley.update(f, t);
        if (landed) {
            f.hit(new Hit.Circle(toX, toZ, 2.0f * size, -1, 3));
            f.particle("EXPLOSION", toX, 0.5f, toZ, 6, 1.2f);
            f.sound("entity.generic.explode", toX, 0.5f, toZ, 2f, 1.3f);
            FluffyShapes.confetti(f, toX, 0.6f, toZ, 1.4f, 10);
            volley = null;
            next = t + beat(16);
        } else if (volley.returned() > 0) {
            returned++;
            f.sound("entity.cat.hurt", RACKET_X, 3, RACKET_Z, 3f, 1.4f);
            f.particle("ANGRY_VILLAGER", 0, 5.5f, 9.5f, 8, 1.2f);
            f.notice(returned + " / " + rally, 0x7CFF6B);
            volley = null;
            next = t + beat(16);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (volley != null && id.equals(Tasks.Volley.ID) && volley.strike(now)) swingAt = now;
    }

    @Override
    protected boolean done() {
        return returned >= rally;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        float down = -7 * (1 - rise);
        boolean beaten = succeeded();
        float lean = beaten ? smooth((t - succeededAt()) / 14f) * 0.9f : 0;
        f.bone(cat).at(0, down, 10.6f).rotY(Math.PI);
        f.bone(head).at(0, 4.3f + down - lean, 10.4f).rotY(Math.PI).rotX(lean)
                .rotZ(beaten ? 0.3 : 0.08 * sin(t * 0.09));
        float swing = (t - served) < 12 ? sin((t - served) / 12f * Math.PI) * 1.2f : 0;
        f.bone(racket).at(RACKET_X, 1.6f + down - lean * 1.5f, RACKET_Z).rotX(-swing)
                .rotZ(-0.35 - lean);
        f.bone(net).at(0, -1.6f * (1 - rise), 5.4f);

        if (volley != null && volley.flying(t)) {
            float[] at = volley.at(t);
            f.bone(ball).at(at[0], at[1], at[2]).rotX(t * 0.5).rotY(t * 0.2);
            f.particle("CRIT", at[0], at[1], at[2], 3, 0.2f);
            if (!volley.returning()) {
                if (t % 4 == 0) f.warn(new Hit.Circle(toX, toZ, 2.0f * size, 0, 3), 0xB8FF3A);
                if (t - swingAt > 10 && (t - served) % 8 == 0) {
                    f.sound("block.note_block.hat", at[0], at[1], at[2], 2f, 1.5f);
                }
            } else if (t == swingAt + 1) {
                f.sound("entity.player.attack.strong", at[0], at[1], at[2], 3f, 1.6f);
                f.particle("ENCHANTED_HIT", at[0], at[1], at[2], 20, 0.5f);
            }
        } else {
            f.bone(ball).hide();
        }

        Frame.State swish = f.bone(tail).hide();
        for (Hit hit : hazards(t)) {
            if (hit instanceof Hit.Lane lane) {
                swish.visible = true;
                swish.at(0, 0, lane.z1()).rotY(0.03 * sin(t * 0.4));
                if (t % 6 == 0) f.sound("block.wool.step", 0, 0.5f, lane.z1(), 2f, 0.7f);
            }
        }
        if (t == 4) f.sound("entity.cat.ambient", 0, 4, 9, 3f, 0.6f);
        if (succeeded() && t == succeededAt()) f.sound("entity.cat.purr", 0, 4, 9, 4f, 0.8f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (volley == null) return Coach.NONE;
        return volley.coach(me, t, "Punch it back!");
    }
}
