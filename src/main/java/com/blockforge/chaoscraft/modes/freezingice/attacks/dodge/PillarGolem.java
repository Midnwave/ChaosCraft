package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * The Icebound Golem builds with what it fights with. It stamps rings out of the floor (jump), sends
 * rows of pillars erupting toward you, raises one great column and tips it over, and cages you in
 * ice before stamping on the middle: get out through the gap.
 */
public class PillarGolem extends FrostBoss {
    private static final int STOMP = 0, ROWS = 1, TOPPLE = 2, CAGE = 3;
    private static final int PER_ROW = 9, POSTS = 14;

    private final Bone[][] rows = new Bone[3][PER_ROW];
    private final Bone[] posts = new Bone[POSTS];
    private Bone column;

    @Override
    public String model() {
        return "mob_pillarbound_golem";
    }

    @Override
    float baseScale() {
        return 1.5f;
    }

    @Override
    String walking() {
        return "idle";
    }

    /** It has no walk, so it lumbers along in heavy hops. */
    @Override
    void stride(int t, Frame f) {
        lift = Math.abs(sin(t * 0.35)) * 0.45f;
        if (t % 9 == 0) f.particle("SNOWFLAKE", pos.x, 0.3f, pos.z, 14, 1.2f);
    }

    @Override
    int kinds() {
        return 4;
    }

    @Override
    int hold(int kind) {
        return kind == STOMP ? 10 : kind == CAGE ? 10 : 8;
    }

    @Override
    int span(int kind) {
        return switch (kind) {
            case STOMP -> 76;
            case ROWS -> 60;
            case TOPPLE -> 56;
            default -> 90;
        };
    }

    @Override
    int tail(int kind) {
        return kind == STOMP ? 20 : 6;
    }

    @Override
    float standoff(int kind) {
        return switch (kind) {
            case STOMP -> 3.5f;
            case ROWS -> 7;
            case TOPPLE -> 6;
            default -> 7;
        };
    }

    @Override
    int deathTicks() {
        return 36;
    }

    @Override
    String animation(Act act, int into) {
        return switch (act.kind) {
            case STOMP -> into < ticks(38) ? "stomp_left" : "stomp_right";
            case ROWS -> into < ticks(12) ? "create_left" : into < ticks(24) ? "create_right" : "create_mid";
            case TOPPLE -> into < ticks(30) ? "create_mid" : "stomp_right";
            default -> into < ticks(38) ? "create_mid" : "stomp_left";
        };
    }

    @Override
    int animationStart(Act act, int into) {
        return switch (act.kind) {
            case STOMP -> into < ticks(38) ? 0 : ticks(38);
            case ROWS -> into < ticks(12) ? 0 : into < ticks(24) ? ticks(12) : ticks(24);
            case TOPPLE -> into < ticks(30) ? 0 : ticks(30);
            default -> into < ticks(38) ? 0 : ticks(38);
        };
    }

    private float[] rowEnd(Act act, int row, float far) {
        float a = act.yaw + (row - 1) * 0.42f;
        return new float[]{act.x + sin(a) * far, act.z + cos(a) * far};
    }

    /** The way out of the cage is off to the side, or toward the middle when that would be past the rim. */
    private float gap(Act act) {
        float a = act.yaw + (act.number % 2 == 0 ? 0.9f : -0.9f);
        float out = stage.option("cage-radius") + 1;
        if (length(act.px + sin(a) * out, act.pz + cos(a) * out) > YARD - 0.5f) a = heading(-act.px, -act.pz);
        return a;
    }

    @Override
    void zones(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case STOMP -> {
                for (int foot = 0; foot < 2; foot++) {
                    int since = into - ticks(13 + foot * 38);
                    float[] at = local(act, 1, foot == 0 ? -1.2f : 1.2f);
                    float r = 1.5f + since * 0.34f;
                    if (since >= 0 && r < 13) hits.add(new Hit.Ring(at[0], at[1], r, 0.55f, 0, 0.6f));
                }
            }
            case ROWS -> {
                for (int row = 0; row < 3; row++) {
                    int since = into - ticks(14 + row * 12);
                    if (since < 0 || since > 14) continue;
                    // The row runs away from the golem faster than you can
                    float head = 2 + since * 1.1f;
                    float reach = stage.option("row-reach");
                    if (head - 4 < reach - 1) {
                        hits.add(lane(rowEnd(act, row, Math.max(2, head - 4)), rowEnd(act, row, Math.min(reach, head)),
                                1.6f, 0, 2.5f));
                    }
                }
            }
            case TOPPLE -> {
                if (into >= ticks(42) && into <= ticks(46)) {
                    hits.add(lane(local(act, 2, 0), local(act, 12, 0), 3, 0, 3));
                }
            }
            default -> {
                float cage = stage.option("cage-radius");
                if (into >= ticks(8) && into < ticks(58)) {
                    float open = gap(act);
                    for (int i = 0; i < POSTS; i++) {
                        float a = i * (float) (Math.PI * 2 / POSTS);
                        if (Math.abs(wrap(a - open)) < 0.7f) continue;
                        hits.add(new Hit.Circle(act.px + sin(a) * cage, act.pz + cos(a) * cage, 0.6f, 0, 3));
                    }
                }
                if (into >= ticks(52) && into <= ticks(55)) hits.add(new Hit.Circle(act.px, act.pz, cage - 0.8f, 0, 3));
            }
        }
    }

    @Override
    void props() {
        for (Bone[] row : rows) {
            for (int i = 0; i < PER_ROW; i++) {
                row[i] = bone();
                box(row[i], "packed_ice", 0, 0.9f, 0, 0.9f, 1.8f, 0.9f).rotY(i);
                box(row[i], "blue_ice", 0, 2.0f, 0, 0.6f, 0.5f, 0.6f).rotY(i + 0.7);
                spike(row[i], 0.3f, 0, 0.3f, 1.2f, 0.4f);
            }
        }
        for (int i = 0; i < POSTS; i++) {
            posts[i] = bone();
            box(posts[i], "quartz_pillar", 0, 1.3f, 0, 0.7f, 2.6f, 0.7f);
            box(posts[i], "packed_ice", 0, 2.75f, 0, 0.95f, 0.35f, 0.95f);
            spike(posts[i], 0, 2.9f, 0, 0.8f, 0.4f);
        }
        column = bone();
        // Hinged at its foot, standing up; it tips toward +z
        box(column, "packed_ice", 0, 5, 0, 2.2f, 10, 1.4f);
        box(column, "blue_ice", 0, 5, 0, 2.4f, 8, 0.8f);
        for (int i = 0; i < 4; i++) box(column, "chiseled_quartz_block", 0, 1.2f + i * 2.7f, 0, 2.6f, 0.5f, 1.8f);
        spike(column, 0, 10, 0, 1.6f, 1.2f);
    }

    @Override
    void stow(Frame f) {
        for (Bone[] row : rows) hide(f, row);
        hide(f, posts);
        hide(f, column);
    }

    @Override
    void effects(Act act, int into, Frame f) {
        int since = into + act.hold;
        switch (act.kind) {
            case STOMP -> {
                if (since == 0) f.sound("entity.iron_golem.repair", act.x, 1, act.z, 3f, 0.6f);
                for (int foot = 0; foot < 2; foot++) {
                    int local = into - ticks(13 + foot * 38);
                    float[] at = local(act, 1, foot == 0 ? -1.2f : 1.2f);
                    if (local == 0) {
                        thud(f, at[0], at[1]);
                        f.sound("entity.ravager.step", at[0], 0, at[1], 4f, 0.5f);
                        chill(f, 3, at[0], at[1], 6);
                    }
                    float r = 1.5f + local * 0.34f;
                    if (local >= 0 && r < 13 && local % 2 == 0) dustRing(f, at[0], at[1], r, 0xDDF4FF);
                }
            }
            case ROWS -> {
                if (since == 0) f.sound("block.amethyst_block.resonate", act.x, 2, act.z, 4f, 0.5f);
                for (int row = 0; row < 3; row++) {
                    int local = into - ticks(14 + row * 12);
                    if (local == 0) f.sound("block.glass.break", act.x, 1, act.z, 4f, 0.5f + row * 0.2f);
                    rise(f, rows[row], rowEnd(act, row, 2), rowEnd(act, row, stage.option("row-reach")), local, 20);
                }
            }
            case TOPPLE -> {
                Frame.State state = use(f, column);
                float[] foot = local(act, 2, 0);
                if (into > ticks(52)) {
                    state.hide();
                } else {
                    float up = smooth(since / 20f);
                    float u = clamp01((into - ticks(32)) / (float) ticks(11));
                    state.at(foot[0], -10 * (1 - up), foot[1]).rotY(act.yaw).rotX(u * u * (Math.PI / 2 - 0.06));
                }
                if (since == 0) {
                    f.sound("block.deepslate.break", foot[0], 2, foot[1], 4f, 0.5f);
                    f.notice("The column is coming down: get off its line", 0xFFD060);
                }
                if (into == ticks(43)) {
                    for (float far = 3; far < 12; far += 3) {
                        float[] at = local(act, far, 0);
                        thud(f, at[0], at[1]);
                    }
                    chill(f, 4, local(act, 7, 0)[0], local(act, 7, 0)[1], 5);
                }
            }
            default -> {
                float open = gap(act);
                float cage = stage.option("cage-radius");
                for (int i = 0; i < POSTS; i++) {
                    float a = i * (float) (Math.PI * 2 / POSTS);
                    Frame.State state = use(f, posts[i]);
                    if (Math.abs(wrap(a - open)) < 0.7f || into > ticks(62)) {
                        state.hide();
                        continue;
                    }
                    state.at(act.px + sin(a) * cage, -3.6f * (1 - smooth((into - ticks(8) + 3) / 4f))
                            - 3.6f * smooth((into - ticks(56)) / 6f), act.pz + cos(a) * cage);
                }
                if (since == 0) {
                    f.sound("block.chain.place", act.px, 1, act.pz, 4f, 0.5f);
                    f.notice("A cage of ice: find the gap", 0xFFD060);
                }
                if (into < ticks(8) && since % 3 == 0) dustRing(f, act.px, act.pz, cage, 0xFF5040);
                if (into == ticks(8)) f.sound("block.glass.break", act.px, 1, act.pz, 4f, 0.6f);
                if (into >= ticks(20) && into < ticks(52) && into % 4 == 0) {
                    dustRing(f, act.px, act.pz, cage - 0.8f, 0xFF5040);
                }
                if (into == ticks(52)) {
                    thud(f, act.px, act.pz);
                    thud(f, act.px, act.pz);
                    f.lightning(act.px, 0, act.pz);
                }
            }
        }
    }
}
