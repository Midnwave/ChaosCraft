package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Boss move. Two hands as big as cottages come down out of the moon. One rakes the floor (jump it), both
 * clap (get out from between them), or one slams flat on you (run from its shadow).
 */
final class MoonHands extends ZoneScript {
    private static final float YARD = 10;
    private static final int RAKE = 0, CLAP = 1, SLAM = 2;
    private static final int RAKE_TICKS = 30, CLAP_TICKS = 8;

    private static final class Move {
        int kind, lock, hits;
        float angle, x, z;
        boolean aimed;
    }

    private final Bone[] hands = new Bone[2];
    private final Bone[][] fingers = new Bone[2][5];
    private Bone face, mark, corridor;
    private final List<Move> moves = new ArrayList<>();

    @Override
    protected void build() {
        int count = Math.round(stage.option("blows"));
        int rest = Math.max(18, Math.round(stage.option("rest-ticks") / stage.speed()));
        int at = 4;
        int last = -1;
        for (int i = 0; i < count; i++) {
            Move move = new Move();
            do move.kind = stage.random.nextInt(3);
            while (move.kind == last);
            last = move.kind;
            move.lock = at;
            move.hits = at + stage.warn();
            move.angle = stage.random.nextFloat() * Lunar.TAU;
            moves.add(move);
            at = move.hits + (move.kind == RAKE ? RAKE_TICKS : CLAP_TICKS) + rest - stage.warn() / 2;
        }
        float s = stage.size();
        for (int h = 0; h < 2; h++) {
            hands[h] = bone();
            float side = h == 0 ? 1 : -1;
            hands[h].add(Lunar.box("calcite", 0, 0, 0, 3.4f * s, 1.1f * s, 3f * s));
            hands[h].add(Lunar.box("smooth_quartz", 0, 0.45f * s, -0.2f, 2.8f * s, 0.6f * s, 2.4f * s));
            hands[h].add(Lunar.box("light_gray_concrete", 0, 0, -2.1f * s, 2f * s, 0.95f * s, 1.4f * s));
            for (int k = 0; k < 4; k++) {
                hands[h].add(Lunar.box("light_blue_stained_glass", 0, 0, -3.3f * s - k * 0.9f, (1.7f - k * 0.3f) * s,
                        (0.9f - k * 0.15f) * s, 0.9f));
            }
            for (int i = 0; i < 5; i++) {
                Bone finger = bone();
                boolean thumb = i == 4;
                float length = (thumb ? 1.5f : i == 1 || i == 2 ? 2.4f : 2f) * s;
                finger.add(Lunar.box("calcite", 0, 0, length * 0.3f, 0.72f * s, 0.72f * s, length * 0.6f));
                finger.add(Lunar.box("smooth_quartz", 0, -0.1f, length * 0.74f, 0.6f * s, 0.6f * s, length * 0.36f));
                finger.add(Lunar.box("amethyst_block", 0, -0.18f, length, 0.3f * s, 0.3f * s, 0.55f * s));
                fingers[h][i] = finger;
            }
        }
        face = bone();
        Lunar.moon(face, "calcite", "light_gray_concrete", 2.8f, 38);
        for (int k = -1; k <= 1; k += 2) face.add(Lunar.box("redstone_block", k * 1f, 0.5f, -2.85f, 0.9f, 0.3f, 0.2f).rotZ(k * 0.35));
        mark = bone();
        Lunar.floorRing(mark, "red_concrete", 3f * s, 26);
        Lunar.ghosts(mark, Shapes.disc("black_stained_glass", 2.6f * s, 0.05f, 0.05f, 5));
        corridor = bone();
        corridor.add(Lunar.box("red_stained_glass", 0, 0.05f, 0, 4.2f * s, 0.06f, 19));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return moves.getLast().hits + RAKE_TICKS + 20;
    }

    /** Where a raking hand is, a share of the way across. */
    private float rakeAt(Move move, int t) {
        return -YARD - 1 + (t - move.hits) * (YARD * 2 + 2) / RAKE_TICKS;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Move move : moves) {
            if (!move.aimed) continue;
            float dx = sin(move.angle), dz = cos(move.angle);
            if (move.kind == RAKE) {
                if (t < move.hits || t > move.hits + RAKE_TICKS) continue;
                float along = rakeAt(move, t);
                hits.add(new Hit.Rect(dx * along, dz * along, YARD + 1, 0.55f, move.angle, 0, 0.7f));
            } else if (move.kind == CLAP) {
                if (t < move.hits || t > move.hits + 3) continue;
                hits.add(new Hit.Lane(move.x - dx * 9, move.z - dz * 9, move.x + dx * 9, move.z + dz * 9,
                        4.2f * stage.size(), 0, 3));
            } else if (t >= move.hits && t <= move.hits + 3) {
                hits.add(new Hit.Circle(move.x, move.z, 3f * stage.size(), 0, 4));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        Move now = null;
        for (Move move : moves) {
            if (t == move.lock && !move.aimed) {
                move.x = stage.target.pos.x;
                move.z = stage.target.pos.z;
                move.aimed = true;
                replan();
                String call = move.kind == RAKE ? "A hand rakes the floor: JUMP"
                        : move.kind == CLAP ? "Both hands: get out from between!" : "A hand above you: move!";
                f.notice(call, move.kind == RAKE ? Lunar.FROST : Lunar.BLOOD);
                f.sound("entity.warden.agitated", move.x, 6, move.z, 3f, 0.6f + move.kind * 0.2f);
            }
            if (move.aimed && t >= move.lock && t < move.hits + RAKE_TICKS) now = move;
        }
        float rise = smooth(t / Math.max(10f, stage.warn()));
        f.bone(face).at(0, 12 * rise, 13).rotY(sin(t * 0.04f) * 0.2f).scale(Math.max(0.05f, rise));
        f.bone(mark).hide();
        f.bone(corridor).hide();
        for (int h = 0; h < 2; h++) {
            float side = h == 0 ? 1 : -1;
            float x = side * 8, y = 8 + 0.3f * sin(t * 0.13f + h * 2), z = 6;
            float yaw = Lunar.PI, pitch = 0.2f, curl = 0.3f, roll = 0;
            if (now != null) {
                float dx = sin(now.angle), dz = cos(now.angle);
                float ready = smooth((t - now.lock) / 14f);
                float back = smooth((t - now.hits - CLAP_TICKS - 4) / 12f);
                float strike = smooth((t - now.hits + 5) / 5f);
                if (now.kind == RAKE && h == 0) {
                    float along = t < now.hits ? -YARD - 1 : rakeAt(now, t);
                    float leave = smooth((t - now.hits - RAKE_TICKS + 4) / 8f);
                    x = lerp(x, dx * along, ready * (1 - leave));
                    z = lerp(z, dz * along, ready * (1 - leave));
                    y = lerp(y, 1f, ready * (1 - leave));
                    yaw = lerp(yaw, now.angle, ready * (1 - leave));
                    pitch = 0;
                    curl = 0.5f;
                } else if (now.kind == CLAP) {
                    // From both sides of the corridor, palms facing
                    float ax = cos(now.angle), az = -sin(now.angle);
                    float out = lerp(8, 1.2f, strike * strike) + back * 7;
                    x = lerp(x, now.x + ax * side * out, ready);
                    z = lerp(z, now.z + az * side * out, ready);
                    y = lerp(y, 1.8f, ready);
                    yaw = now.angle;
                    pitch = 0;
                    curl = 0.1f;
                    roll = side * 1.45f * ready;
                    if (t < now.hits) Lunar.on(f, corridor).at(now.x, 0, now.z).rotY(now.angle);
                } else if (now.kind == SLAM && h == 1) {
                    float down = strike * strike * (1 - back);
                    x = lerp(x, now.x, ready * (1 - back));
                    z = lerp(z, now.z, ready * (1 - back));
                    y = lerp(lerp(y, 9, ready), 0.7f, down);
                    yaw = 0;
                    pitch = lerp(0.25f, 0, down);
                    curl = lerp(0.2f, 0.05f, down);
                    if (t < now.hits) Lunar.on(f, mark).at(now.x, 0, now.z).rotY(t * 0.05);
                }
            }
            f.bone(hands[h]).at(x, y, z).rotY(yaw).rotZ(roll).rotX(pitch);
            Frame.State palm = f.bone(hands[h]);
            float s = stage.size();
            for (int i = 0; i < 5; i++) {
                boolean thumb = i == 4;
                float fx = thumb ? side * 1.7f * s : (-1.25f + i * 0.83f) * s;
                float fz = thumb ? -0.2f : 1.45f * s;
                org.joml.Vector3f at = palm.rot.transform(new org.joml.Vector3f(fx, 0, fz)).add(palm.pos);
                float spread = thumb ? side * 0.8f : (i - 1.5f) * 0.09f;
                f.bone(fingers[h][i]).at(at.x, at.y, at.z).rotY(yaw).rotZ(roll).rotX(pitch).rotY(spread)
                        .rotX(curl + 0.06f * sin(t * 0.3f + i));
            }
        }
        for (Move move : moves) {
            if (!move.aimed || t != move.hits) continue;
            float dx = sin(move.angle), dz = cos(move.angle);
            if (move.kind == RAKE) {
                f.sound("entity.ender_dragon.flap", -dx * 8, 1, -dz * 8, 5f, 0.5f);
            } else if (move.kind == CLAP) {
                f.sound("entity.lightning_bolt.thunder", move.x, 2, move.z, 5f, 1.6f);
                for (int k = -8; k <= 8; k += 4) f.particle("EXPLOSION", move.x + dx * k, 1, move.z + dz * k, 2, 0.6f);
            } else {
                Lunar.impact(f, move.x, move.z, 5f);
                f.sound("item.mace.smash_ground_heavy", move.x, 1, move.z, 5f, 0.5f);
                for (int k = 0; k < 16; k++) {
                    float a = Lunar.TAU * k / 16;
                    f.particle("CLOUD", move.x + sin(a) * 3.2f, 0.3f, move.z + cos(a) * 3.2f, 4, 0.4f);
                }
            }
        }
        for (Move move : moves) {
            if (move.aimed && move.kind == RAKE && t > move.hits && t < move.hits + RAKE_TICKS && t % 3 == 0) {
                float along = rakeAt(move, t);
                f.particle("SWEEP_ATTACK", sin(move.angle) * along, 0.5f, cos(move.angle) * along, 2, 1.5f);
                f.sound("entity.player.attack.sweep", sin(move.angle) * along, 0.5f, cos(move.angle) * along, 2f, 0.5f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        return Lunar.plan(this::at, t, me, fence(t), me.pos.x * 0.7f, me.pos.z * 0.7f, "Watch the hands");
    }

    @Override
    protected int warningColour() {
        return 0xFF5050;
    }
}
