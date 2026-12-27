package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Krampus of the Long Night. Three cracks of the chain whip, each aimed afresh; trails of black ice
 * split three ways; a roar that hears anything that moves; and the chain that drags you in for a kick.
 */
public class LongNightKrampus extends FrostBoss {
    private static final int WHIPS = 0, TRAILS = 1, HUSH = 2, DRAG = 3;
    private static final int GAP = 28;

    private final Bone[] chain = new Bone[16];
    private final Bone[][] rows = new Bone[3][9];
    private Bone circle;

    private int lashes() {
        return Math.round(stage.option("lashes"));
    }

    /** The moment the hush ends; the slam follows once you have had time to slide clear. */
    private int hushEnd() {
        return 34 + Math.round(stage.option("freeze-ticks"));
    }

    @Override
    public String model() {
        return "krampusklausrage";
    }

    @Override
    float baseScale() {
        return 1.2f;
    }

    @Override
    int kinds() {
        return 4;
    }

    @Override
    int hold(int kind) {
        return kind == HUSH ? 8 : 14;
    }

    @Override
    int span(int kind) {
        return switch (kind) {
            case WHIPS -> lashes() * GAP;
            case TRAILS -> 56;
            case HUSH -> hushEnd() + 30;
            default -> 60;
        };
    }

    @Override
    int tail(int kind) {
        return 8;
    }

    @Override
    float standoff(int kind) {
        return switch (kind) {
            case WHIPS -> 7;
            case TRAILS -> 8;
            case HUSH -> 4;
            default -> 7;
        };
    }

    @Override
    String walking() {
        return "walking";
    }

    @Override
    String waiting() {
        return "waiting";
    }

    @Override
    int introTicks() {
        return 50;
    }

    @Override
    String introAnimation() {
        return "riseup";
    }

    @Override
    public String deathAnimation() {
        return "die";
    }

    @Override
    int deathTicks() {
        return 24;
    }

    @Override
    String animation(Act act, int into) {
        return switch (act.kind) {
            case WHIPS -> "whip";
            case TRAILS -> "spiketrail";
            case HUSH -> into < ticks(40) ? "roar" : "waiting";
            default -> "pullandkick";
        };
    }

    @Override
    int animationStart(Act act, int into) {
        return switch (act.kind) {
            case WHIPS -> Math.min(lashes() - 1, into / ticks(GAP)) * ticks(GAP);
            case HUSH -> into < ticks(40) ? 0 : ticks(40);
            default -> 0;
        };
    }

    /** Lash n is aimed as the one before it lands. */
    private void mark(Act act, int n) {
        Actor prey = stage.actors.get((act.number + n) % stage.actors.size());
        float a = heading(prey.pos.x - act.x, prey.pos.z - act.z);
        if (length(prey.pos.x - act.x, prey.pos.z - act.z) < 0.4f) a = act.yaw;
        act.spots.add(new float[]{a});
        replan();
    }

    @Override
    void aim(Act act) {
        if (act.kind == WHIPS) mark(act, 0);
    }

    @Override
    void carry(Act act, int into) {
        if (act.kind != WHIPS) return;
        int n = Math.min(lashes() - 1, into / ticks(GAP));
        if (n >= act.spots.size()) mark(act, n);
        yaw = act.spots.get(n)[0];
    }

    private float[] along(Act act, float angle, float far) {
        return new float[]{act.x + sin(angle) * far, act.z + cos(angle) * far};
    }

    /** However fast the fight runs, stopping dead on ice takes a while to get going again from. */
    private int slamAt() {
        return ticks(hushEnd()) + Math.max(16, ticks(16));
    }

    @Override
    void zones(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case WHIPS -> {
                for (int n = 0; n < act.spots.size(); n++) {
                    int since = into - n * ticks(GAP) - ticks(12);
                    float a = act.spots.get(n)[0];
                    if (since >= 0 && since < 3) hits.add(lane(along(act, a, 1), along(act, a, 17), 2.2f, 0, 3));
                }
            }
            case TRAILS -> {
                if (into >= ticks(12) && into <= ticks(34)) {
                    float head = 2 + (into - ticks(12)) * 0.75f;
                    for (int k = -1; k <= 1; k++) {
                        float a = act.yaw + k * 0.5f;
                        hits.add(lane(along(act, a, 1.5f), along(act, a, Math.min(17, head)), 1.4f, 0, 0.7f));
                    }
                }
            }
            case HUSH -> {
                if (into >= ticks(34) && into < ticks(hushEnd())) hits.add(new Hit.Motion(0, 0, 16));
                int slam = slamAt();
                if (into >= slam && into < slam + 3) hits.add(new Hit.Circle(act.x, act.z, 5.5f, 0, 3));
            }
            default -> {
                if (into >= ticks(16) && into <= ticks(19)) hits.add(lane(local(act, 1, 0), local(act, 14, 0), 2.6f, 0, 3));
                if (into >= ticks(38) && into <= ticks(41)) hits.add(new Hit.Circle(act.x, act.z, 4.2f, 0, 3));
            }
        }
    }

    @Override
    void props() {
        for (int i = 0; i < chain.length; i++) {
            chain[i] = bone();
            box(chain[i], i % 2 == 0 ? "iron_block" : "polished_blackstone", 0, 0, 0, i % 2 == 0 ? 0.5f : 0.18f,
                    i % 2 == 0 ? 0.18f : 0.5f, 0.85f);
            if (i == chain.length - 1) spike(chain[i], 0, -0.2f, 0.3f, 0.9f, 0.55f);
        }
        for (Bone[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                row[i] = bone();
                box(row[i], "black_concrete", 0, 0.04f, 0, 1.0f, 0.06f, 1.8f);
                spike(row[i], -0.3f, 0, 0.4f, 0.8f, 0.35f);
                spike(row[i], 0.3f, 0, -0.3f, 1.0f, 0.4f);
            }
        }
        circle = bone();
        ring(circle, "redstone_block", 1, 36, 0.05f, 0.06f, 0.06f);
    }

    @Override
    void stow(Frame f) {
        hide(f, chain);
        for (Bone[] row : rows) hide(f, row);
        hide(f, circle);
    }

    /** The whip chain laid out along a heading, from the fist to a length. */
    private void lash(Frame f, Act act, float angle, float far, float y) {
        for (int i = 0; i < chain.length; i++) {
            Frame.State link = use(f, chain[i]);
            float r = 1.5f + (i + 0.5f) / chain.length * (far - 1.5f);
            if (far <= 1.6f) {
                link.hide();
                continue;
            }
            float[] at = along(act, angle, r);
            link.at(at[0], y + sin(i * 0.9) * 0.15f, at[1]).rotY(angle).scale(1, 1, Math.max(0.3f, far / 17));
        }
    }

    @Override
    void effects(Act act, int into, Frame f) {
        int since = into + act.hold;
        switch (act.kind) {
            case WHIPS -> {
                if (since == 0) f.sound("block.chain.place", act.x, 3, act.z, 4f, 0.5f);
                int n = Math.max(0, Math.min(act.spots.size() - 1, into / ticks(GAP)));
                float a = act.spots.get(n)[0];
                int local = into - n * ticks(GAP);
                if (into >= 0 && local >= ticks(8) && local < ticks(20)) {
                    lash(f, act, a, 17 * smooth((local - ticks(8)) / 4f), 1.0f);
                } else {
                    hide(f, chain);
                }
                if (into < act.length && local < ticks(12) && Math.floorMod(local, 3) == 0) {
                    for (float far = 2; far < 17; far += 1.5f) {
                        float[] at = along(act, a, far);
                        f.dust(0xFF5040, at[0], 0.2f, at[1], 2, 0.3f, 1.4f);
                    }
                }
                if (into >= 0 && local == ticks(12) && into < act.length) {
                    f.sound("entity.firework_rocket.blast", act.x, 2, act.z, 4f, 0.6f);
                    f.sound("block.chain.break", act.x, 1, act.z, 4f, 0.5f);
                    for (float far = 3; far < 17; far += 2) {
                        float[] at = along(act, a, far);
                        shatter(f, at[0], 0.6f, at[1]);
                    }
                }
            }
            case TRAILS -> {
                if (since == 0) f.sound("entity.ravager.roar", act.x, 3, act.z, 3f, 0.6f);
                if (into < ticks(12) && since % 4 == 0) {
                    for (int k = -1; k <= 1; k++) {
                        for (float far = 2; far < 17; far += 2) {
                            float[] at = along(act, act.yaw + k * 0.5f, far);
                            f.dust(0xFFA040, at[0], 0.2f, at[1], 2, 0.2f, 1.4f);
                        }
                    }
                }
                if (into == ticks(12)) f.sound("block.glass.break", act.x, 1, act.z, 4f, 0.5f);
                for (int k = -1; k <= 1; k++) {
                    float a = act.yaw + k * 0.5f;
                    for (int i = 0; i < rows[k + 1].length; i++) {
                        float far = 2 + i * 1.8f;
                        Frame.State state = use(f, rows[k + 1][i]);
                        int local = into - ticks(12) - Math.round((far - 2) / 0.75f);
                        if (local < 0 || into > ticks(40)) {
                            state.hide();
                            continue;
                        }
                        float[] at = along(act, a, far);
                        state.at(at[0], -1.1f * (1 - smooth(local / 3f)), at[1]).rotY(a);
                    }
                }
            }
            case HUSH -> {
                int end = ticks(hushEnd()), slam = slamAt();
                Frame.State ringState = use(f, circle);
                if (into >= end && into < slam + ticks(6)) ringState.at(act.x, 0, act.z).scale(5.5f, 1, 5.5f);
                else ringState.hide();
                if (since == 0) {
                    f.sound("entity.warden.angry", act.x, 3, act.z, 4f, 0.5f);
                    f.notice("When he roars, do not move a muscle", 0xFFD060);
                }
                if (into == ticks(14)) f.sound("entity.warden.roar", act.x, 3, act.z, 4f, 0.7f);
                if (into == ticks(30)) f.notice("FREEZE", 0xFF5050);
                if (into >= ticks(34) && into < end && into % 6 == 0) {
                    f.sound("entity.warden.heartbeat", act.x, 1, act.z, 4f, 0.8f);
                    dustRing(f, act.x, act.z, 2 + (into - ticks(34)) * 0.3f, 0x66FFFF);
                }
                if (into == end) f.notice("Now get away from him!", 0xFFD060);
                if (into == slam) {
                    thud(f, act.x, act.z);
                    chill(f, 5, act.x, act.z, 7);
                }
            }
            default -> {
                if (since == 0) {
                    f.sound("block.chain.step", act.x, 3, act.z, 4f, 0.5f);
                    f.notice("Stay off the chain or be dragged in", 0xFFD060);
                }
                if (into >= ticks(12) && into < ticks(36)) {
                    float out = smooth((into - ticks(12)) / 4f) - smooth((into - ticks(22)) / 12f);
                    lash(f, act, act.yaw, 1.5f + 12.5f * out, 1.2f);
                } else {
                    hide(f, chain);
                }
                if (into < ticks(16) && since % 4 == 0) {
                    for (float far = 2; far < 14; far += 1.5f) {
                        float[] at = local(act, far, 0);
                        f.dust(0xFF5040, at[0], 0.2f, at[1], 2, 0.4f, 1.4f);
                    }
                }
                if (into == ticks(16)) {
                    f.sound("item.trident.hit", act.x, 2, act.z, 4f, 0.5f);
                    for (Actor actor : stage.actors) {
                        float[] a = local(act, 1, 0), b = local(act, 14, 0);
                        if (fromLine(actor.pos.x, actor.pos.z, a[0], a[1], b[0], b[1]) < 1.6f) {
                            float dx = act.x - actor.pos.x, dz = act.z - actor.pos.z;
                            float d = Math.max(0.1f, length(dx, dz));
                            f.push(actor.pos.x, actor.pos.z, 0.4f, dx / d * 0.9f, 0.25f, dz / d * 0.9f);
                        }
                    }
                }
                if (into >= ticks(22) && into < ticks(38) && into % 3 == 0) dustRing(f, act.x, act.z, 4.2f, 0xFF5040);
                if (into == ticks(38)) thud(f, act.x, act.z);
            }
        }
    }
}
