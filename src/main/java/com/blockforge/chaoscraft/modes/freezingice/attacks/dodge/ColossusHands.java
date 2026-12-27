package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Something too big to see reaches out of the blizzard. Its hands slam flat on people, sweep the floor
 * (jump) and clap together with a strip of floor between them.
 */
public class ColossusHands extends ZoneScript {
    private static final float YARD = 9;

    private enum Act { SLAM, SWEEP, CLAP }
    private record Move(Act act, int lock, int strike, int hand) {}

    private Move[] moves;
    private float[][] marks;
    private Bone rim;
    private final Bone[] hands = new Bone[2];

    @Override
    protected void build() {
        int count = Math.round(stage.option("blows"));
        moves = new Move[count];
        marks = new float[count][];
        int at = stage.warn();
        Act last = null;
        for (int i = 0; i < count; i++) {
            Act act;
            if (i < 3) act = Act.values()[i];
            else do act = Act.values()[stage.random.nextInt(3)];
            while (act == last);
            last = act;
            int windup = Math.max(30, Math.round((act == Act.SLAM ? 34 : 42) / stage.speed()));
            moves[i] = new Move(act, at, at + windup, stage.random.nextInt(2));
            at += windup + (act == Act.SWEEP ? 40 : 24);
        }
        float s = clamp(stage.size(), 0.85f, 1.25f);
        for (int h = 0; h < 2; h++) {
            int side = h == 0 ? 1 : -1;
            Bone hand = hands[h] = bone();
            // Palm down, fingers toward +z
            box(hand, "packed_ice", 0, 0.55f, 0, 3.2f * s, 1.1f, 2.8f * s);
            box(hand, "blue_ice", 0, 1.15f, -0.2f, 2.6f * s, 0.25f, 2.0f * s);
            for (int finger = -1; finger <= 2; finger++) {
                float x = (finger - 0.5f) * 0.82f * s;
                box(hand, "packed_ice", x, 0.45f, 2.0f * s, 0.62f * s, 0.85f, 1.3f * s);
                box(hand, "ice", x, 0.35f, 3.05f * s, 0.55f * s, 0.65f, 0.9f * s);
                box(hand, "light_blue_stained_glass", x, 0.25f, 3.65f * s, 0.3f * s, 0.35f, 0.45f * s);
            }
            box(hand, "packed_ice", side * 2.0f * s, 0.45f, 0.3f, 1.0f * s, 0.8f, 1.6f * s).rotY(side * 0.5);
            box(hand, "ice", side * 2.55f * s, 0.35f, 1.3f * s, 0.6f * s, 0.6f, 0.9f * s).rotY(side * 0.4);
            box(hand, "blue_ice", 0, 0.6f, -2.3f * s, 2.0f * s, 1.3f, 2.0f);
            box(hand, "packed_ice", 0, 0.8f, -4.2f * s, 2.3f * s, 1.6f, 2.0f);
            for (int k = -2; k <= 2; k++) spike(hand, k * 0.55f, 1.25f, -0.9f, 0.9f - Math.abs(k) * 0.15f, 0.35f);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    @Override
    public int duration() {
        return moves[moves.length - 1].strike + 40;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** How far round a sweep has got, in blocks along x. */
    private float sweptTo(Move move, int since) {
        int way = move.hand == 0 ? 1 : -1;
        return way * (-YARD - 1 + since * 0.65f * clamp(stage.speed(), 0.8f, 1.3f));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < moves.length; i++) {
            Move move = moves[i];
            if (marks[i] == null) continue;
            int since = t - move.strike;
            float x = marks[i][0], z = marks[i][1];
            switch (move.act) {
                case SLAM -> {
                    if (since >= 0 && since < 3) hits.add(new Hit.Rect(x, z, 2.1f, 2.6f, marks[i][2], 0, 3));
                    if (since >= 3 && since < 22) hits.add(new Hit.Ring(x, z, 2.6f + (since - 3) * 0.32f, 0.5f, 0, 0.55f));
                }
                case SWEEP -> {
                    if (since < 0 || Math.abs(sweptTo(move, since)) > YARD + 1.5f && since > 8) continue;
                    float at = sweptTo(move, since);
                    hits.add(new Hit.Lane(at, -YARD, at, YARD, 0.9f, 0, 0.65f));
                }
                case CLAP -> {
                    if (since >= 0 && since < 3) hits.add(new Hit.Rect(0, z, YARD + 1, 2.2f, 0, 0, 3.5f));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 18f)), 0);
        int now = -1;
        for (int i = 0; i < moves.length; i++) {
            Move move = moves[i];
            if (t == move.lock) {
                Actor prey = stage.actors.get(i % stage.actors.size());
                float yaw = heading(prey.pos.x, prey.pos.z);
                marks[i] = new float[]{prey.pos.x, clamp(prey.pos.z, -YARD + 2, YARD - 2), yaw};
                replan();
                f.sound("entity.warden.emerge", marks[i][0], 4, marks[i][1], 2f, 1.6f);
                f.notice(move.act == Act.SLAM ? "A hand is coming down" : move.act == Act.SWEEP ? "Sweep: jump it"
                        : "It is going to clap: leave the strip", 0x9FE8FF);
            }
            if (t >= move.lock && marks[i] != null) now = i;
        }
        Frame.State left = f.bone(hands[0]), right = f.bone(hands[1]);
        if (now < 0) {
            left.hide();
            right.hide();
            return;
        }
        Move move = moves[now];
        float[] mark = marks[now];
        int since = t - move.strike;
        float raise = smooth((t - move.lock) / (float) (move.strike - move.lock - 8));
        float fall = clamp01((since + 5) / 5f);
        float leave = smooth((since - 16) / 14f);
        switch (move.act) {
            case SLAM -> {
                Frame.State hand = move.hand == 0 ? left : right;
                (move.hand == 0 ? right : left).hide();
                float height = lerp(12, 8, raise) * (1 - fall * fall) + 10 * leave;
                hand.at(mark[0], height, mark[1]).rotY(mark[2]).rotX(-0.5f * (1 - fall));
                if (since < 0 && t % 4 == 0) frost(f, mark[0], 0.3f, mark[1], 10, 1.6f);
                if (since >= 3 && since < 22) {
                    float r = 2.6f + (since - 3) * 0.32f;
                    for (int k = 0; k < 30; k++) {
                        double a = Math.PI * 2 * k / 30;
                        f.dust(0xDDF4FF, mark[0] + sin(a) * r, 0.2f, mark[1] + cos(a) * r, 1, 0.1f, 1.8f);
                    }
                }
            }
            case SWEEP -> {
                int way = move.hand == 0 ? 1 : -1;
                Frame.State hand = move.hand == 0 ? left : right;
                (move.hand == 0 ? right : left).hide();
                float at = since < 0 ? -way * (YARD + 1) : sweptTo(move, since);
                float height = since < 0 ? lerp(8, 0.1f, raise) : 0.05f;
                hand.at(at - way * 0.8f, height, 0).rotY(way * Math.PI / 2).rotZ(since < 0 ? 0 : way * 1.2f)
                        .scale(1.9f, 0.6f, 1);
                if (since >= 0 && Math.abs(at) > YARD + 1.5f) hand.hide();
                else if (since >= 0 && t % 3 == 0) frost(f, at, 0.4f, stage.random.nextFloat() * 14 - 7, 10, 1);
            }
            case CLAP -> {
                float apart = since < -6 ? 11 : lerp(11, 1.9f, clamp01((since + 6) / 6f)) + 9 * leave;
                float height = since < 0 ? lerp(8, 0.2f, raise) : 0.2f;
                left.at(-apart - 1, height, mark[1]).rotY(Math.PI / 2).scale(1.35f, 1.6f, 1);
                right.at(apart + 1, height, mark[1]).rotY(-Math.PI / 2).scale(1.35f, 1.6f, 1);
                if (since < 0 && t % 4 == 0) {
                    for (float x = -8; x <= 8; x += 2) f.dust(0x9FE8FF, x, 0.3f, mark[1], 3, 0.6f, 1.6f);
                }
            }
        }
        if (since == 0) {
            if (move.act == Act.SWEEP) f.sound("entity.ender_dragon.flap", 0, 1, 0, 4f, 0.5f);
            else {
                thud(f, move.act == Act.CLAP ? 0 : mark[0], mark[1]);
                f.sound("entity.iron_golem.attack", 0, 1, mark[1], 4f, 0.5f);
                chill(f, 3, 0, 0, YARD);
            }
        }
    }
}
