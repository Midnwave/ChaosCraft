package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * An infected mail server is spamming you. Punch a letter as it arrives and it flies off the way you are
 * looking: aim each one into an infected relay until none are left. Every relay you burn cures a stack.
 */
public class ReturnSender extends SysJob {
    private static final float SX = 0, SZ = 9.5f, SY = 3.2f;
    private static final int BACK = 14;
    private static final double AIM = Math.toRadians(24);

    private int count, flight, pause;
    private float[][] relay;
    private boolean[] burnt;
    private int launched, nextLaunch, sentAt = -1;
    private float tx, tz;
    private boolean flying;
    private float[] turned;
    private float endX, endZ;
    private int into = -1;
    private Bone server, letter, reply;
    private Bone[] relays;

    @Override
    protected void make() {
        count = Math.round(stage.option("relays"));
        flight = Math.max(20, ticks(stage.option("flight-ticks")));
        pause = Math.max(6, ticks(14));
        nextLaunch = stage.warn();
        relay = new float[count][];
        burnt = new boolean[count];
        for (int i = 0; i < count; i++) {
            // Spread round the back and sides, well away from the server
            double a = Math.PI * (0.45 + 1.1 * (count == 1 ? 0.5 : i / (count - 1.0)));
            relay[i] = new float[]{sin(a) * 8.2f, cos(a) * 8.2f};
        }
        server = bone();
        Sys.rack(server, SX - 1.2f, SZ, "redstone_block");
        Sys.rack(server, SX + 1.2f, SZ, "redstone_block");
        server.add(Sys.box("red_concrete", SX, SY, SZ - 0.3f, 1.2f, 0.9f, 0.9f));
        server.add(Sys.box("black_concrete", SX, SY, SZ - 0.77f, 0.8f, 0.22f, 0.08f));
        letter = envelope("white_concrete", "red_concrete");
        reply = envelope("lime_concrete", "white_concrete");
        relays = new Bone[count];
        for (int i = 0; i < count; i++) {
            relays[i] = bone();
            Sys.virus(relays[i], 0, 1.4f, 0, 0.5f);
            relays[i].add(Sys.box("iron_block", 0, 0.45f, 0, 0.24f, 0.9f, 0.24f));
        }
        int every = Math.max(50, ticks(stage.option("ring-ticks")));
        float speed = 0.28f * stage.speed();
        for (int from = stage.warn() + every / 2; from < deadline(); from += every) {
            for (int k = 0; k * speed < 20 && from + k < deadline(); k++) {
                plan(from + k, 1, new Hit.Ring(SX, SZ, 1.5f + k * speed, 0.5f, 0, Sys.LOW));
            }
        }
    }

    private Bone envelope(String paper, String seal) {
        Bone bone = bone();
        bone.add(Sys.box(paper, 0, 0, 0, 1.1f, 0.7f, 0.16f));
        bone.add(Sys.beam("light_gray_concrete", -0.52f, 0.33f, 0.1f, 0, -0.02f, 0.1f, 0.06f));
        bone.add(Sys.beam("light_gray_concrete", 0.52f, 0.33f, 0.1f, 0, -0.02f, 0.1f, 0.06f));
        bone.add(Sys.box(seal, 0, -0.04f, 0.12f, 0.24f, 0.24f, 0.08f));
        bone.add(Sys.box(seal, 0, -0.04f, -0.12f, 0.24f, 0.24f, 0.08f));
        return bone;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 80 + count * 2 * (Math.round(stage.option("flight-ticks")) + 14);
    }

    @Override
    protected String task() {
        return "Punch each letter while looking at a relay: it flies where you look.";
    }

    private float[] at(int t) {
        float p = clamp01((t - launched) / (float) flight);
        return new float[]{lerp(SX, tx, p), lerp(SY, 1.3f, p) + sin(p * Math.PI) * 2.4f, lerp(SZ - 0.8f, tz, p)};
    }

    private int burntCount() {
        int n = 0;
        for (boolean b : burnt) if (b) n++;
        return n;
    }

    @Override
    protected void work(int t, Frame f) {
        if (!flying && t >= nextLaunch) {
            flying = true;
            launched = t;
            tx = stage.target.pos.x;
            tz = stage.target.pos.z;
            f.sound("block.dispenser.launch", SX, SY, SZ, 3f, 0.8f);
        }
        if (flying) {
            float[] p = at(t);
            if (t - launched >= flight) {
                flying = false;
                nextLaunch = t + pause;
                f.hit(new Hit.Circle(tx, tz, 2f * stage.size(), 0, Sys.ROOF));
                f.affect("infection", 1, tx, tz, 2f * stage.size());
                Sys.boom(f, tx, 0.6f, tz);
            } else if (t - launched > flight * 0.6f) {
                f.target("letter", p[0], p[1], p[2], 0.9f);
            }
        }
        if (sentAt >= 0 && t == sentAt + BACK && into >= 0) {
            burnt[into] = true;
            stage.release(stage.target);
            Sys.boom(f, relay[into][0], 1.4f, relay[into][1]);
            Sys.ding(f, relay[into][0], 2, relay[into][1]);
            into = -1;
        }
    }

    @Override
    protected boolean done() {
        return burntCount() >= count;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 14f);
        Sys.pose(f, server).at(0, -3 * (1 - grow), 0);
        if (flying && !succeeded()) {
            float[] p = at(t);
            Sys.pose(f, letter).at(p[0], p[1], p[2]).rotY(Math.atan2(SX - tx, SZ - tz)).rotZ(0.25 * sin(t * 0.4));
            if (t % 3 == 0) f.dust(Sys.BAD, tx, 0.15f, tz, 6, 0.8f, 1.2f);
        } else {
            f.bone(letter).hide();
        }
        if (sentAt >= 0 && t - sentAt < BACK) {
            float p = (t - sentAt) / (float) BACK;
            float x = lerp(turned[0], endX, p), z = lerp(turned[2], endZ, p);
            Sys.pose(f, reply).at(x, lerp(turned[1], 1.4f, p), z).rotY(t * 0.6);
            f.particle("END_ROD", x, lerp(turned[1], 1.4f, p), z, 2, 0.1f);
        } else {
            f.bone(reply).hide();
        }
        for (int i = 0; i < count; i++) {
            if (burnt[i]) {
                f.bone(relays[i]).hide();
                continue;
            }
            Sys.pose(f, relays[i]).at(relay[i][0], 0, relay[i][1]).rotY(t * 0.03).scale(grow);
            if (t % 10 == i * 3 % 10) f.particle("WITCH", relay[i][0], 1.4f, relay[i][1], 3, 0.5f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!flying) return;
        float[] p = at(now);
        flying = false;
        nextLaunch = now + BACK + pause;
        sentAt = now;
        turned = p;
        float heading = (float) Math.atan2(by.facing.x, by.facing.z);
        double best = AIM;
        into = -1;
        for (int i = 0; i < count; i++) {
            if (burnt[i]) continue;
            double off = Math.abs(wrap(Math.atan2(relay[i][0] - by.pos.x, relay[i][1] - by.pos.z) - heading));
            if (off < best) {
                best = off;
                into = i;
            }
        }
        endX = into >= 0 ? relay[into][0] : p[0] + by.facing.x * 10;
        endZ = into >= 0 ? relay[into][1] : p[2] + by.facing.z * 10;
    }

    @Override
    protected Coach job(int t, Actor me) {
        int aim = -1;
        for (int i = 0; i < count; i++) {
            if (!burnt[i] && i != into) {
                aim = i;
                break;
            }
        }
        if (aim < 0 || !flying) return Coach.NONE;
        Coach go = Coach.run(tx, tz, "Aim at a relay and punch").lookingAt(relay[aim][0], relay[aim][1]);
        float[] p = at(t);
        return t - launched > flight * 0.6f + 2 && me.distanceXZ(p[0], p[2]) <= 3.4f ? go.striking("letter") : go;
    }
}
