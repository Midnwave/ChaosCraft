package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * The Glacier Titan. It scythes the floor with its hand (jump), brings both fists down and splits a
 * shockwave out of the ground, slams and then backhands sideways, and raises monoliths before a roar
 * that freezes anything it can still see.
 */
public class GlacierTitan extends FrostBoss {
    private static final int SWEEP = 0, SLAM = 1, BACKHAND = 2, ROAR = 3;

    private final Bone[] monoliths = new Bone[3];
    private Bone slab;

    @Override
    public String model() {
        return "boss_runestone_titan";
    }

    @Override
    float baseScale() {
        return 1.15f;
    }

    @Override
    int kinds() {
        return 4;
    }

    @Override
    int hold(int kind) {
        return kind == SWEEP ? 14 : kind == BACKHAND ? 16 : 8;
    }

    @Override
    int span(int kind) {
        return switch (kind) {
            case SWEEP -> 55;
            case SLAM -> 70;
            case BACKHAND -> 57;
            default -> 69;
        };
    }

    @Override
    int tail(int kind) {
        return kind == SLAM ? 14 : 4;
    }

    @Override
    float standoff(int kind) {
        return switch (kind) {
            case SWEEP -> 4;
            case SLAM -> 7.2f;
            case BACKHAND -> 5.2f;
            default -> 8;
        };
    }

    @Override
    int deathTicks() {
        return 74;
    }

    @Override
    String animation(Act act, int into) {
        return switch (act.kind) {
            case SWEEP -> "melee_sweep_left";
            case SLAM -> "melee_slam_both";
            case BACKHAND -> "melee_slam_sweep_right";
            default -> "summon";
        };
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone monolith : monoliths) if (monolith == bone) return true;
        return false;
    }

    @Override
    void aim(Act act) {
        if (act.kind != ROAR) return;
        // Three monoliths round the yard, one of them close to the prey
        double turn = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) {
            float x, z;
            if (i == 0) {
                float dx = act.px - act.x, dz = act.pz - act.z;
                float d = Math.max(0.1f, length(dx, dz));
                double side = stage.random.nextBoolean() ? 1 : -1;
                x = act.px + (float) side * dz / d * 3;
                z = act.pz - (float) side * dx / d * 3;
            } else {
                double a = turn + i * Math.PI;
                x = sin(a) * 6.5f;
                z = cos(a) * 6.5f;
            }
            float far = length(x, z);
            if (far > 8.5f) {
                x *= 8.5f / far;
                z *= 8.5f / far;
            }
            if (length(x - act.x, z - act.z) < 4) {
                x = -x;
                z = -z;
            }
            act.spots.add(new float[]{x, z});
        }
    }

    @Override
    void zones(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case SWEEP -> {
                // One pass across the front, and the hand coming back
                for (int pass = 0; pass < 2; pass++) {
                    int from = ticks(pass == 0 ? 14 : 32), to = ticks(pass == 0 ? 20 : 40);
                    if (into < from || into > to) continue;
                    float now = (into - from) / (float) (to - from);
                    float before = Math.max(0, into - 1 - from) / (float) (to - from);
                    float way = pass == 0 ? 1 : -1;
                    hits.add(slice(act, 1.2f, stage.option("sweep-reach"), way * lerp(-1.9f, 1.9f, before),
                            way * lerp(-1.9f, 1.9f, now), 0, 0.6f));
                }
            }
            case SLAM -> {
                float[] at = local(act, 7.2f, 0);
                if (into >= ticks(28) && into <= ticks(31)) hits.add(new Hit.Circle(at[0], at[1], 3.2f, 0, 3));
                int since = into - ticks(32);
                float r = 3.4f + since * stage.option("shock-speed");
                if (since >= 0 && r < 14) hits.add(new Hit.Ring(at[0], at[1], r, 0.55f, 0, 0.6f));
            }
            case BACKHAND -> {
                float[] at = local(act, 5.2f, 0);
                if (into >= ticks(12) && into <= ticks(15)) hits.add(new Hit.Circle(at[0], at[1], 2.6f, 0, 3));
                if (into >= ticks(25) && into <= ticks(31)) {
                    float u = (into - ticks(25)) / (float) (ticks(31) - ticks(25));
                    hits.add(lane(local(act, 5.2f, u * 4), local(act, 5.2f, u * 4 + 5), 4, 0, 3));
                }
            }
            default -> {
                if (into >= ticks(50) && into <= ticks(53)) {
                    hits.add(new Hit.Gaze(new Vector3f(act.x, 4.5f, act.z), 0, 0, 30));
                }
            }
        }
    }

    @Override
    void props() {
        for (int i = 0; i < 3; i++) {
            Bone m = monoliths[i] = bone();
            box(m, "packed_ice", 0, 1.9f, 0, 2.0f, 3.8f, 2.0f);
            box(m, "blue_ice", 0, 1.7f, 0, 2.2f, 2.6f, 1.2f).rotY(Math.PI / 4);
            box(m, "snow_block", 0, 3.95f, 0, 2.2f, 0.3f, 2.2f);
            box(m, "chiseled_stone_bricks", 0, 2.4f, 0, 2.05f, 0.6f, 2.05f);
            spike(m, 0.4f, 4.1f, 0.3f, 1.2f, 0.6f);
            spike(m, -0.5f, 4.1f, -0.3f, 0.8f, 0.5f);
        }
        slab = bone();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            beam(slab, i % 2 == 0 ? "packed_ice" : "ice", sin(a) * 0.6f, 0, cos(a) * 0.6f,
                    sin(a) * 2.8f, 0.9f + (i % 3) * 0.4f, cos(a) * 2.8f, 0.55f);
        }
    }

    @Override
    void stow(Frame f) {
        hide(f, monoliths);
        hide(f, slab);
    }

    @Override
    void effects(Act act, int into, Frame f) {
        int since = into + act.hold;
        switch (act.kind) {
            case SWEEP -> {
                if (since == 0) {
                    f.sound("entity.iron_golem.repair", act.x, 2, act.z, 3f, 0.5f);
                    f.notice("Low hand: jump it, then jump it coming back", 0x9FE8FF);
                }
                for (int pass = 0; pass < 2; pass++) {
                    int from = ticks(pass == 0 ? 14 : 32), to = ticks(pass == 0 ? 20 : 40);
                    if (into == from) f.sound("entity.ender_dragon.flap", act.x, 1, act.z, 4f, 0.5f);
                    if (into >= from && into <= to) {
                        float a = act.yaw + (pass == 0 ? 1 : -1) * lerp(-1.9f, 1.9f, (into - from) / (float) (to - from));
                        for (float r = 2; r <= stage.option("sweep-reach"); r += 1.2f) {
                            frost(f, act.x + sin(a) * r, 0.4f, act.z + cos(a) * r, 5, 0.3f);
                            f.particle("CLOUD", act.x + sin(a) * r, 0.3f, act.z + cos(a) * r, 2, 0.2f);
                        }
                    }
                }
            }
            case SLAM -> {
                float[] at = local(act, 7.2f, 0);
                if (since == 0) f.sound("entity.warden.sonic_charge", act.x, 3, act.z, 3f, 0.5f);
                if (into < ticks(28) && since % 4 == 0) dustRing(f, at[0], at[1], 3.2f, 0xFF5040);
                if (into == ticks(28)) {
                    thud(f, at[0], at[1]);
                    thud(f, at[0], at[1]);
                    chill(f, 4, at[0], at[1], 5);
                }
                Frame.State burst = use(f, slab);
                if (into >= ticks(28) && into < ticks(62)) {
                    burst.at(at[0], -1.4f * smooth((into - ticks(50)) / (float) ticks(12)), at[1])
                            .scale(smooth((into - ticks(28) + 1) / 3f));
                } else {
                    burst.hide();
                }
                int local = into - ticks(32);
                float r = 3.4f + local * stage.option("shock-speed");
                if (local >= 0 && r < 14 && local % 2 == 0) dustRing(f, at[0], at[1], r, 0xFFFFFF);
            }
            case BACKHAND -> {
                float[] at = local(act, 5.2f, 0);
                if (since == 0) {
                    f.sound("entity.iron_golem.damage", act.x, 3, act.z, 3f, 0.5f);
                    f.notice("Slam, then a backhand toward its right", 0x9FE8FF);
                }
                if (into < ticks(12) && since % 4 == 0) {
                    dustRing(f, at[0], at[1], 2.6f, 0xFF5040);
                    for (float u = 1; u <= 9; u += 1) {
                        float[] p = local(act, 5.2f, u);
                        f.dust(0xFFA040, p[0], 0.2f, p[1], 3, 0.8f, 1.4f);
                    }
                }
                if (into == ticks(12)) thud(f, at[0], at[1]);
                if (into == ticks(25)) f.sound("entity.player.attack.sweep", at[0], 1, at[1], 4f, 0.5f);
                if (into >= ticks(25) && into <= ticks(31)) {
                    float[] p = local(act, 5.2f, 2 + (into - ticks(25)) * 1.1f);
                    frost(f, p[0], 0.8f, p[1], 25, 1.2f);
                }
            }
            default -> {
                if (since == 0) {
                    f.sound("block.beacon.power_select", act.x, 3, act.z, 4f, 0.5f);
                    f.notice("Get a monolith between you and the Titan!", 0xFFD060);
                }
                for (int i = 0; i < monoliths.length; i++) {
                    float[] spot = act.spots.get(i);
                    Frame.State state = use(f, monoliths[i]);
                    if (into > ticks(62)) state.hide();
                    else state.at(spot[0], -5 * (1 - smooth(since / 12f)) - 5 * smooth((into - ticks(55)) / 8f), spot[1]);
                    if (since == 1) f.particle("SNOWFLAKE", spot[0], 0.5f, spot[1], 40, 1.4f);
                }
                if (into >= ticks(30) && into < ticks(50)) {
                    frost(f, act.x, 4.5f, act.z, 20, 1.5f);
                    if (into % 6 == 0) f.sound("entity.breeze.inhale", act.x, 4, act.z, 3f, 0.6f);
                }
                if (into == ticks(50)) {
                    f.sound("entity.warden.roar", act.x, 4, act.z, 4f, 1.2f);
                    f.sound("block.glass.break", act.x, 1, act.z, 4f, 0.5f);
                    for (int k = 0; k < 24; k++) {
                        double a = Math.PI * 2 * k / 24;
                        frost(f, act.x + sin(a) * 6, 1.2f, act.z + cos(a) * 6, 12, 1.5f);
                    }
                    chill(f, 4, 0, 0, YARD);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        Act act = roaring(t);
        if (act == null) return coach;
        float[] best = null;
        double far = Double.MAX_VALUE;
        for (float[] spot : act.spots) {
            float dx = spot[0] - act.x, dz = spot[1] - act.z;
            float d = Math.max(0.1f, length(dx, dz));
            float x = spot[0] + dx / d * 2, z = spot[1] + dz / d * 2;
            if (length(x, z) > YARD - 0.3f) continue;
            double s = Math.hypot(x - me.pos.x, z - me.pos.z);
            if (s < far) {
                far = s;
                best = new float[]{x, z};
            }
        }
        return best == null ? coach : Coach.run(best[0], best[1], "Hide behind a monolith");
    }

    private Act roaring = null;

    @Override
    void carry(Act act, int into) {
        if (act.kind == ROAR && into <= ticks(53)) roaring = act;
        else if (roaring == act) roaring = null;
    }

    private Act roaring(int t) {
        return roaring != null && t <= roaring.strikeAt() + ticks(53) ? roaring : null;
    }
}
