package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon slides down to one side of the sky and everything loose falls toward it: fallen trunks
 * along the ground, sheets of ice at head height, whole boulders. Then it swings round to another.
 */
final class SidewaysSky extends MoonDodge {
    private static final float HALF = 9;
    private static final float REACH = 12;
    private static final int LOG = 0, ICE = 1, ROCK = 2;

    private static final class Piece {
        int start, kind, side;
        /** Where the gap in a row of boulders is. */
        float gap;
    }

    private final List<Piece> pieces = new ArrayList<>();
    private final Bone[] logs = new Bone[6];
    private final Bone[] ice = new Bone[6];
    private final Bone[] rocks = new Bone[24];
    private Bone moon;
    private int waves, each, apart, rest;
    private float speed;
    private int[] sides;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        each = Math.round(stage.option("pieces"));
        apart = Math.max(15, Math.round(stage.option("gap-ticks") / stage.speed()));
        // Faster than a walk, so nothing can be run alongside
        speed = 0.34f * clamp(stage.speed(), 0.9f, 1.2f);
        rest = 44;
        sides = new int[waves];
        sides[0] = stage.random.nextInt(4);
        for (int w = 1; w < waves; w++) sides[w] = (sides[w - 1] + 1 + stage.random.nextInt(3)) % 4;
        int at = stage.warn();
        for (int w = 0; w < waves; w++) {
            int last = -1;
            for (int i = 0; i < each; i++) {
                Piece piece = new Piece();
                piece.side = sides[w];
                piece.start = at;
                piece.kind = stage.random.nextInt(3);
                if (piece.kind == last && piece.kind == ROCK) piece.kind = LOG;
                if (w == 0 && i == 0) piece.kind = ROCK;
                // The very first row is shut across the middle
                piece.gap = w == 0 && i == 0 ? (stage.random.nextBoolean() ? 4.5f : -4.5f)
                        : (stage.random.nextInt(5) - 2) * 2.5f;
                last = piece.kind;
                pieces.add(piece);
                at += piece.kind == ROCK ? apart + 8 : apart;
            }
            // The next pull waits until this one has mostly gone by
            at += rest + Math.round((REACH + HALF) / speed);
        }
        for (int i = 0; i < logs.length; i++) {
            logs[i] = bone();
            logs[i].add(box("stripped_spruce_log", 0, 0.28f, 0, HALF * 2, 0.55f, 0.6f));
            logs[i].add(box("moss_block", 0, 0.56f, 0, HALF * 1.4f, 0.08f, 0.4f));
        }
        for (int i = 0; i < ice.length; i++) {
            ice[i] = bone();
            ice[i].add(box("blue_ice", 0, 2.05f, 0, HALF * 2, 0.45f, 0.45f));
            for (int k = -4; k <= 4; k += 2) ice[i].add(box("packed_ice", k * 1.8f, 2.4f, 0, 0.4f, 0.4f, 0.35f));
        }
        for (int i = 0; i < rocks.length; i++) {
            rocks[i] = bone();
            orb(rocks[i], i % 2 == 0 ? "cobbled_deepslate" : "tuff", 1.3f, 0, 0, 0);
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 2.6f * stage.size(), 2);
        rail(Fence.box(0, 0, HALF, HALF));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.box(0, 0, HALF, HALF) : null;
    }

    @Override
    public int duration() {
        return pieces.get(pieces.size() - 1).start + Math.round((REACH + HALF) / speed) + 30;
    }

    private static float[] pull(int side) {
        return side == 0 ? new float[]{0, 1} : side == 1 ? new float[]{1, 0} : side == 2 ? new float[]{0, -1}
                : new float[]{-1, 0};
    }

    /** How far along its way a piece is, or NaN when it is not on the floor. */
    private float along(Piece piece, int t) {
        float at = (t - piece.start) * speed - REACH;
        return t >= piece.start && at <= REACH ? at : Float.NaN;
    }

    /** The places across the yard of a row of boulders: everywhere but two gaps, half a row apart. */
    private static List<Float> row(Piece piece) {
        List<Float> places = new ArrayList<>();
        float other = piece.gap > 0 ? piece.gap - 7.5f : piece.gap + 7.5f;
        for (float x = -7.5f; x <= 7.5f; x += 2.5f) {
            if (Math.abs(x - piece.gap) > 1.3f && Math.abs(x - other) > 1.3f) places.add(x);
        }
        return places;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Piece piece : pieces) {
            float at = along(piece, t);
            if (Float.isNaN(at)) continue;
            float[] p = pull(piece.side);
            float cx = p[0] * at, cz = p[1] * at;
            // Across the pull
            float ax = p[1], az = -p[0];
            if (piece.kind == ROCK) {
                for (float x : row(piece)) hits.add(new Hit.Circle(cx + ax * x, cz + az * x, 1.2f, 0, 2.6f));
            } else {
                float low = piece.kind == LOG ? 0 : 1.55f, top = piece.kind == LOG ? 0.55f : 2.6f;
                hits.add(new Hit.Lane(cx - ax * HALF, cz - az * HALF, cx + ax * HALF, cz + az * HALF, 0.6f, low, top));
            }
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float x = me.pos.x, z = me.pos.z;
        for (Piece piece : pieces) {
            if (piece.kind != ROCK || piece.start > t + 30) continue;
            float[] p = pull(piece.side);
            if ((t - piece.start) * speed - REACH > me.pos.x * p[0] + me.pos.z * p[1] + 1.5f) continue;
            // Line up with the nearer of the two gaps in the next row of boulders
            float ax = p[1], az = -p[0];
            float across = me.pos.x * ax + me.pos.z * az;
            float other = piece.gap > 0 ? piece.gap - 7.5f : piece.gap + 7.5f;
            float want = Math.abs(across - piece.gap) < Math.abs(across - other) ? piece.gap : other;
            x += ax * (want - across);
            z += az * (want - across);
            break;
        }
        return MoonKit.plan(this::at, t, me, leash(t), x, z, "Find the gap");
    }

    private int wave(int t) {
        int i = 0;
        for (int k = 0; k < pieces.size(); k += each) {
            if (t >= pieces.get(k).start - 34) i = k / each;
        }
        return i;
    }

    @Override
    protected void pose(int t, Frame f) {
        int w = wave(t);
        float[] p = pull(sides[w]);
        float came = smooth((t - pieces.get(w * each).start + 34) / 24f);
        float[] before = pull(sides[Math.max(0, w - 1)]);
        f.bone(moon).at(lerp(before[0], p[0], came) * 16, 4 + 5 * sin(PI * came) * (w == 0 ? 0 : 1) + 1,
                lerp(before[1], p[1], came) * 16).rotY(t * 0.02);
        int log = 0, sheet = 0, rock = 0;
        for (Piece piece : pieces) {
            float at = along(piece, t);
            if (t == piece.start) {
                float[] d = pull(piece.side);
                f.sound(piece.kind == LOG ? "block.wood.break" : piece.kind == ICE ? "block.glass.break"
                        : "block.anvil.land", -d[0] * HALF, 1, -d[1] * HALF, 4f, 0.6f);
            }
            if (Float.isNaN(at)) continue;
            float[] d = pull(piece.side);
            float cx = d[0] * at, cz = d[1] * at, yaw = heading(d[0], d[1]);
            if (piece.kind == LOG && log < logs.length) {
                f.bone(logs[log++]).at(cx, 0, cz).rotY(yaw);
                if (t % 4 == 0) f.particle("POOF", cx, 0.3f, cz, 3, 1.5f);
            } else if (piece.kind == ICE && sheet < ice.length) {
                f.bone(ice[sheet++]).at(cx, 0, cz).rotY(yaw);
                if (t % 4 == 0) f.particle("SNOWFLAKE", cx, 2, cz, 6, 2);
            } else if (piece.kind == ROCK) {
                for (float x : row(piece)) {
                    if (rock >= rocks.length) break;
                    f.bone(rocks[rock++]).at(cx + d[1] * x, 1.2f, cz - d[0] * x).rotY(yaw).rotX(at * 0.8);
                }
            }
        }
        for (int i = log; i < logs.length; i++) f.bone(logs[i]).hide();
        for (int i = sheet; i < ice.length; i++) f.bone(ice[i]).hide();
        for (int i = rock; i < rocks.length; i++) f.bone(rocks[i]).hide();
        // The light are tugged after the moon, now and then
        if (t >= stage.warn() && t % 24 == 0) {
            for (Actor actor : stage.actors) {
                int carried = Math.min(3, stage.stacks(actor));
                if (carried > 0) {
                    f.push(actor.pos.x, actor.pos.z, 0.3f, p[0] * 0.12f * carried, 0, p[1] * 0.12f * carried);
                }
            }
        }
        if (t % 4 == 0) {
            UniqueKit.motes(f, stage.random, 9, 3);
            for (int i = -2; i <= 2; i++) {
                float x = p[1] * i * 3.5f - p[0] * 6 + p[0] * (t % 24) * 0.5f;
                float z = -p[0] * i * 3.5f - p[1] * 6 + p[1] * (t % 24) * 0.5f;
                f.particle("END_ROD", x, 3.5f, z, 1, 0.1f);
            }
        }
    }
}
