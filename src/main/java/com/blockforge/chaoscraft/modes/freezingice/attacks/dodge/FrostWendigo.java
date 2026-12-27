package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * The Frost Wendigo. Claws from one side then the other (cross to the safe side each time), a shrieking
 * shockwave (jump it), a headlong lunge (step off its line), and the stalk: it vanishes, reappears, and
 * must be stared down while its hunger bites at anyone looking elsewhere.
 */
public class FrostWendigo extends FrostBoss {
    private static final int CLAWS = 0, SHRIEK = 1, LUNGE = 2, STALK = 3;
    private Bone[] claws;
    private Bone eyes;

    @Override
    public String model() {
        return "wendigo";
    }

    @Override
    float baseScale() {
        return 1f;
    }

    @Override
    int kinds() {
        return 4;
    }

    @Override
    int hold(int kind) {
        return kind == CLAWS ? 16 : kind == LUNGE ? 26 : 14;
    }

    @Override
    int span(int kind) {
        return switch (kind) {
            case CLAWS -> 62;
            case SHRIEK -> 70;
            case LUNGE -> 76;
            default -> 80;
        };
    }

    @Override
    int tail(int kind) {
        return kind == SHRIEK ? 24 : 6;
    }

    @Override
    float standoff(int kind) {
        return kind == LUNGE ? 8 : kind == SHRIEK ? 5 : 3.2f;
    }

    @Override
    int introTicks() {
        return 100;
    }

    @Override
    String introAnimation() {
        return "spawn";
    }

    @Override
    int deathTicks() {
        return 40;
    }

    @Override
    String animation(Act act, int into) {
        return switch (act.kind) {
            case CLAWS -> into < ticks(32) ? "swing_1" : "swing_2";
            case SHRIEK -> "scream";
            case LUNGE -> into < ticks(14) ? "run" : "consume";
            default -> into < ticks(20) ? "idle" : "scream_layer";
        };
    }

    @Override
    int animationStart(Act act, int into) {
        return switch (act.kind) {
            case CLAWS -> into < ticks(32) ? 0 : ticks(32);
            case LUNGE -> into < ticks(14) ? 0 : ticks(14);
            case STALK -> into < ticks(20) ? 0 : ticks(20);
            default -> 0;
        };
    }

    @Override
    void aim(Act act) {
        if (act.kind == LUNGE) {
            // Past where you stand, but not out of the yard
            float x = act.px + sin(act.yaw) * 2, z = act.pz + cos(act.yaw) * 2;
            float far = length(x, z);
            if (far > YARD - 1) {
                x *= (YARD - 1) / far;
                z *= (YARD - 1) / far;
            }
            act.spots.add(new float[]{x, z});
        }
        if (act.kind == STALK) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            act.spots.add(new float[]{sin(a) * 8, cos(a) * 8});
        }
    }

    @Override
    void carry(Act act, int into) {
        if (act.kind == LUNGE && into <= ticks(14)) {
            float u = into / (float) ticks(14);
            float[] end = act.spots.get(0);
            pos.x = lerp(act.x, end[0] - sin(act.yaw) * 2.5f, u);
            pos.z = lerp(act.z, end[1] - cos(act.yaw) * 2.5f, u);
        }
        if (act.kind == STALK) {
            float[] spot = act.spots.get(0);
            pos.x = spot[0];
            pos.z = spot[1];
            yaw = heading(stage.target.pos.x - pos.x, stage.target.pos.z - pos.z);
        }
    }

    @Override
    void zones(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case CLAWS -> {
                // The right claw rakes across to the middle, then the left claw does the same
                float reach = stage.option("reach");
                if (into >= ticks(12) && into <= ticks(15)) hits.add(slice(act, 0, reach, -2.1f, 0.35f, 0, 3));
                if (into >= ticks(44) && into <= ticks(47)) hits.add(slice(act, 0, reach, -0.35f, 2.1f, 0, 3));
            }
            case SHRIEK -> {
                for (int ring = 0; ring < rings(); ring++) {
                    int since = into - ticks(26 + ring * 22);
                    float r = 2 + since * 0.36f;
                    if (since >= 0 && r < 16) hits.add(new Hit.Ring(act.x, act.z, r, 0.5f, 0, 0.6f));
                }
            }
            case LUNGE -> {
                float[] end = act.spots.get(0);
                if (into <= ticks(14)) {
                    hits.add(new Hit.Lane(act.x, act.z, end[0], end[1], 2.6f, 0, 3));
                }
                if (into >= ticks(16) && into <= ticks(20)) hits.add(new Hit.Circle(end[0], end[1], 2.6f, 0, 3));
            }
            default -> {
                float[] spot = act.spots.get(0);
                if (into >= ticks(20) && into < ticks(76)) {
                    hits.add(new Hit.Unseen(spot[0], spot[1], 0, 0, 30));
                }
                for (int k = 0; k < 2; k++) {
                    int since = into - ticks(34 + k * 24);
                    if (since >= 0 && since < 3) {
                        float[] mark = act.spots.size() > k + 1 ? act.spots.get(k + 1) : null;
                        if (mark != null) hits.add(new Hit.Circle(mark[0], mark[1], 1.8f, 0, 3));
                    }
                }
            }
        }
    }

    private int rings() {
        return Math.round(stage.option("shriek-rings"));
    }

    @Override
    void props() {
        claws = new Bone[7];
        for (int i = 0; i < claws.length; i++) {
            claws[i] = bone();
            cluster(claws[i], 0, 0, 1.9f, 0.6f);
        }
        eyes = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(eyes, "sea_lantern", side * 0.3f, 0, 0, 0.3f, 0.16f, 0.1f).glow(0x66FFFF);
        }
    }

    @Override
    void stow(Frame f) {
        hide(f, claws);
        hide(f, eyes);
    }

    @Override
    void effects(Act act, int into, Frame f) {
        int since = into + act.hold;
        switch (act.kind) {
            case CLAWS -> {
                if (since == 0) f.sound("entity.warden.angry", act.x, 3, act.z, 2.5f, 1.4f);
                // Claws of ice tear up out of the floor along the arc that was just swept
                for (int rake = 0; rake < 2; rake++) {
                    int local = into - ticks(rake == 0 ? 12 : 44);
                    if (local < 0 || local >= 16) continue;
                    float side = rake == 0 ? -1 : 1;
                    float up = smooth(local / 3f) * (1 - smooth((local - 9) / 7f));
                    float r = stage.option("reach") * 0.72f;
                    for (int k = 0; k < claws.length; k++) {
                        float a = act.yaw + side * (2.0f - k * 0.38f);
                        use(f, claws[k]).at(act.x + sin(a) * r, -2.2f * (1 - up), act.z + cos(a) * r).rotY(a);
                    }
                }
                for (int strike : new int[]{ticks(12), ticks(44)}) {
                    if (into != strike) continue;
                    f.sound("entity.player.attack.sweep", act.x, 2, act.z, 3f, 0.5f);
                    f.sound("entity.polar_bear.warning", act.x, 2, act.z, 2f, 0.6f);
                    float side = strike == ticks(12) ? -1 : 1;
                    for (int k = 0; k < 9; k++) {
                        float a = act.yaw + side * (2.0f - k * 0.28f);
                        for (float r = 2; r <= stage.option("reach"); r += 2) {
                            f.particle("SWEEP_ATTACK", act.x + sin(a) * r, 1, act.z + cos(a) * r, 1, 0.2f);
                            frost(f, act.x + sin(a) * r, 0.6f, act.z + cos(a) * r, 3, 0.4f);
                        }
                    }
                }
            }
            case SHRIEK -> {
                if (since == 0) f.sound("entity.breeze.inhale", act.x, 4, act.z, 4f, 0.5f);
                for (int ring = 0; ring < rings(); ring++) {
                    int local = into - ticks(26 + ring * 22);
                    float r = 2 + local * 0.36f;
                    if (local == 0) f.sound("entity.warden.sonic_boom", act.x, 4, act.z, 3f, 1.4f);
                    if (local >= 0 && r < 16 && local % 2 == 0) dustRing(f, act.x, act.z, r, 0xBFEFFF);
                }
            }
            case LUNGE -> {
                float[] end = act.spots.get(0);
                if (since == 0) f.sound("entity.ravager.roar", act.x, 3, act.z, 3f, 1.3f);
                if (into < 0 && since % 4 == 0) {
                    for (float u = 0; u <= 1; u += 0.1f) {
                        f.dust(0xFF5040, lerp(act.x, end[0], u), 0.2f, lerp(act.z, end[1], u), 2, 0.3f, 1.4f);
                    }
                }
                if (into == ticks(16)) thud(f, end[0], end[1]);
            }
            default -> {
                float[] spot = act.spots.get(0);
                if (since == 0) {
                    f.sound("entity.illusioner.mirror_move", act.x, 3, act.z, 3f, 0.5f);
                    f.particle("LARGE_SMOKE", act.x, 2, act.z, 50, 1);
                    f.notice("It vanishes... find it and do not look away", 0x9FE8FF);
                }
                if (into == 0) {
                    f.particle("LARGE_SMOKE", spot[0], 2, spot[1], 50, 1);
                    f.sound("entity.warden.nearby_closer", spot[0], 3, spot[1], 4f, 0.5f);
                }
                // Icicles also fall where you stand while you stare it down
                for (int k = 0; k < 2; k++) {
                    if (into == ticks(34 + k * 24) - 20 && act.spots.size() == k + 1) {
                        Actor prey = stage.actors.get(k % stage.actors.size());
                        act.spots.add(new float[]{prey.pos.x, prey.pos.z});
                        replan();
                        f.sound("block.glass.hit", prey.pos.x, 3, prey.pos.z, 3f, 1.6f);
                    }
                    if (into == ticks(34 + k * 24) && act.spots.size() > k + 1) {
                        shatter(f, act.spots.get(k + 1)[0], 0.5f, act.spots.get(k + 1)[1]);
                    }
                }
                for (int k = 0; k < 2; k++) {
                    int local = into - ticks(34 + k * 24) + 8;
                    Frame.State ice = use(f, claws[k]);
                    if (act.spots.size() > k + 1 && local >= 0 && local < 22) {
                        float[] mark = act.spots.get(k + 1);
                        ice.at(mark[0], 7 - 7 * clamp01(local / 8f), mark[1]);
                    } else {
                        ice.hide();
                    }
                }
                Frame.State glare = use(f, eyes);
                if (into >= 0 && into < ticks(76)) glare.at(spot[0], 5.6f, spot[1]).rotY(yaw);
                else glare.hide();
            }
        }
    }
}
