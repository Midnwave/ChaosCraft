package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * The Snowfang Alpha, fast and close. It dashes through you three times in a row, rakes left and
 * right, howls the ground into biting frost that catches anyone who stands still, and pounces from
 * across the yard.
 */
public class SnowfangAlpha extends FrostBoss {
    private static final int DASH = 0, RAKE = 1, HOWL = 2, POUNCE = 3;

    private final Bone[] trail = new Bone[10];
    private Bone[] pools;
    private Bone fangs;

    private int dashes() {
        return Math.round(stage.option("dashes"));
    }

    @Override
    public String model() {
        return "hp3_werewolf";
    }

    @Override
    float baseScale() {
        return 1.6f;
    }

    @Override
    int kinds() {
        return 4;
    }

    @Override
    int hold(int kind) {
        return kind == RAKE ? 18 : kind == POUNCE ? 16 : 10;
    }

    @Override
    int span(int kind) {
        return switch (kind) {
            case DASH -> dashes() * 30;
            case RAKE -> 40;
            case HOWL -> 50 + Math.round(stage.option("pools")) * 11;
            default -> 40;
        };
    }

    @Override
    int tail(int kind) {
        return kind == POUNCE ? 24 : 4;
    }

    @Override
    float standoff(int kind) {
        return switch (kind) {
            case DASH -> 6;
            case RAKE -> 3;
            default -> 8;
        };
    }

    @Override
    String walking() {
        return "run";
    }

    @Override
    int introTicks() {
        return 25;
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
            case DASH -> into % ticks(30) < ticks(18) ? "idle" : "run";
            case RAKE -> into < ticks(20) ? "attack1" : "attack2";
            case HOWL -> into < ticks(45) ? "roar" : "idle";
            default -> into < ticks(20) ? "run" : "attack2";
        };
    }

    @Override
    int animationStart(Act act, int into) {
        return switch (act.kind) {
            case DASH -> into / ticks(30) * ticks(30) + (into % ticks(30) < ticks(18) ? 0 : ticks(18));
            case RAKE -> into < ticks(20) ? 0 : ticks(20);
            case HOWL -> into < ticks(45) ? 0 : ticks(45);
            default -> into < ticks(20) ? 0 : ticks(20);
        };
    }

    /** Each dash is {from x, from z, to x, to z}, fixed a moment before it runs. */
    private void mark(Act act, int number) {
        float[] from = number == 0 ? new float[]{act.x, act.z}
                : new float[]{act.spots.get(number - 1)[2], act.spots.get(number - 1)[3]};
        Actor prey = stage.actors.get((act.number + number) % stage.actors.size());
        float dx = prey.pos.x - from[0], dz = prey.pos.z - from[1];
        float d = Math.max(0.1f, length(dx, dz));
        float x = prey.pos.x + dx / d * 4, z = prey.pos.z + dz / d * 4;
        float far = length(x, z);
        if (far > YARD - 1) {
            x *= (YARD - 1) / far;
            z *= (YARD - 1) / far;
        }
        act.spots.add(new float[]{from[0], from[1], x, z});
        replan();
    }

    @Override
    void aim(Act act) {
        if (act.kind == DASH) mark(act, 0);
    }

    /** The howl being made, so the coach knows to keep the player circling. */
    private Act howling;

    /** Standing bites and frost bursts where you were, so the answer is to keep running round the yard. */
    @Override
    public Coach coach(int t, Actor me) {
        if (howling != null) {
            int into = t - howling.strikeAt();
            if (into >= ticks(20) && into < howling.length) {
                double a = Math.atan2(me.pos.x, me.pos.z) + 0.5;
                return Coach.run((float) Math.sin(a) * 7, (float) Math.cos(a) * 7, "Keep running in a circle");
            }
        }
        return super.coach(t, me);
    }

    @Override
    void carry(Act act, int into) {
        howling = act.kind == HOWL ? act : null;
        if (act.kind == DASH) {
            int number = Math.min(dashes() - 1, into / ticks(30));
            if (number >= act.spots.size()) mark(act, number);
            float[] dash = act.spots.get(number);
            float u = clamp01((into - number * ticks(30) - ticks(18)) / (float) (ticks(30) - ticks(18) - 2));
            pos.x = lerp(dash[0], dash[2], u);
            pos.z = lerp(dash[1], dash[3], u);
            yaw = heading(dash[2] - dash[0], dash[3] - dash[1]);
        } else if (act.kind == POUNCE) {
            float u = clamp01(into / (float) ticks(20));
            float dx = act.px - act.x, dz = act.pz - act.z;
            float d = Math.max(0.1f, length(dx, dz));
            float stop = Math.max(0, d - 1.5f);
            pos.x = act.x + dx / d * stop * u;
            pos.z = act.z + dz / d * stop * u;
            lift = 5 * 4 * u * (1 - u);
        }
    }

    @Override
    void zones(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case DASH -> {
                for (int n = 0; n < act.spots.size(); n++) {
                    float[] dash = act.spots.get(n);
                    int since = into - n * ticks(30) - ticks(19);
                    if (since >= 0 && since < ticks(9)) {
                        hits.add(new Hit.Lane(dash[0], dash[1], dash[2], dash[3], 2.4f, 0, 2.5f));
                    }
                }
            }
            case RAKE -> {
                if (into >= ticks(2) && into <= ticks(5)) hits.add(slice(act, 0, 5.5f, -1.9f, 0.3f, 0, 3));
                if (into >= ticks(22) && into <= ticks(25)) hits.add(slice(act, 0, 5.5f, -0.3f, 1.9f, 0, 3));
            }
            case HOWL -> {
                if (into >= ticks(36) && into < ticks(94)) hits.add(new Hit.Idle(0, 0, 14));
                for (int i = 0; i < act.spots.size(); i++) {
                    float[] pool = act.spots.get(i);
                    int since = into - (int) pool[2];
                    if (since >= 0 && since < 3) hits.add(new Hit.Circle(pool[0], pool[1], 1.7f, 0, 2.5f));
                }
            }
            default -> {
                if (into >= ticks(20) && into <= ticks(23)) hits.add(new Hit.Circle(act.px, act.pz, 2.8f, 0, 3));
                int since = into - ticks(24);
                float r = 3f + since * 0.34f;
                if (since >= 0 && r < 11) hits.add(new Hit.Ring(act.px, act.pz, r, 0.5f, 0, 0.6f));
            }
        }
    }

    @Override
    void props() {
        for (int i = 0; i < trail.length; i++) {
            trail[i] = bone();
            box(trail[i], "packed_ice", -0.5f, 0.05f, 0, 0.18f, 0.08f, 0.9f).rotY(0.2);
            box(trail[i], "packed_ice", 0, 0.05f, 0.2f, 0.18f, 0.08f, 1.1f);
            box(trail[i], "packed_ice", 0.5f, 0.05f, 0, 0.18f, 0.08f, 0.9f).rotY(-0.2);
        }
        pools = new Bone[Math.round(stage.option("pools"))];
        for (int i = 0; i < pools.length; i++) {
            pools[i] = bone();
            disc(pools[i], "light_blue_stained_glass", 1.6f, 0.05f, 0.04f, 3);
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3 + i;
                spike(pools[i], sin(a) * 1.1f, 0, cos(a) * 1.1f, 0.8f, 0.3f);
            }
            spike(pools[i], 0, 0, 0, 1.3f, 0.5f);
        }
        fangs = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 4; k++) {
                beam(fangs, "quartz_block", side * 2.4f, 0, k * 1.0f - 1.5f, side * 1.2f, 1.6f, k * 1.0f - 1.5f, 0.35f);
            }
        }
    }

    @Override
    void stow(Frame f) {
        hide(f, trail);
        hide(f, pools);
        hide(f, fangs);
    }

    @Override
    void effects(Act act, int into, Frame f) {
        int since = into + act.hold;
        switch (act.kind) {
            case DASH -> {
                if (since == 0) f.sound("entity.wolf.growl", act.x, 2, act.z, 4f, 0.6f);
                int number = Math.min(act.spots.size() - 1, Math.max(0, into) / ticks(30));
                float[] dash = act.spots.get(number);
                int local = into - number * ticks(30);
                for (int i = 0; i < trail.length; i++) {
                    Frame.State claw = use(f, trail[i]);
                    if (into > act.length + 4) {
                        claw.hide();
                        continue;
                    }
                    float u = (i + 0.5f) / trail.length;
                    claw.at(lerp(dash[0], dash[2], u), 0, lerp(dash[1], dash[3], u))
                            .rotY(heading(dash[2] - dash[0], dash[3] - dash[1]));
                }
                if (local == 2 || local == -act.hold) f.sound("block.note_block.snare", dash[2], 1, dash[3], 3f, 0.6f);
                if (local == ticks(18)) {
                    f.sound("entity.wolf.hurt", dash[0], 2, dash[1], 4f, 0.5f);
                    f.sound("entity.player.attack.sweep", dash[0], 1, dash[1], 4f, 0.7f);
                }
                if (local >= ticks(18) && local < ticks(28)) frost(f, pos.x, 1, pos.z, 15, 1);
            }
            case RAKE -> {
                if (since == 0) f.sound("entity.wolf.growl", act.x, 2, act.z, 4f, 0.5f);
                if (into < 0 && since % 4 == 0) {
                    for (float r = 1.5f; r <= 5.5f; r += 1) {
                        float[] at = {act.x + sin(act.yaw - 1.0f) * r, act.z + cos(act.yaw - 1.0f) * r};
                        f.dust(0xFF5040, at[0], 0.3f, at[1], 2, 0.3f, 1.4f);
                    }
                }
                for (int rake = 0; rake < 2; rake++) {
                    if (into != ticks(2 + rake * 20)) continue;
                    float side = rake == 0 ? -1 : 1;
                    for (int k = 0; k < 7; k++) {
                        float a = act.yaw + side * (1.8f - k * 0.3f);
                        f.particle("SWEEP_ATTACK", act.x + sin(a) * 4, 1, act.z + cos(a) * 4, 2, 0.4f);
                    }
                    f.sound("entity.player.attack.sweep", act.x, 2, act.z, 4f, 0.6f);
                }
            }
            case HOWL -> {
                if (since == 0) {
                    f.sound("entity.wolf.ambient", act.x, 3, act.z, 4f, 0.5f);
                    f.notice("The howl freezes the ground: never stand still", 0x9FE8FF);
                }
                if (into == ticks(18)) f.sound("entity.warden.roar", act.x, 3, act.z, 3f, 1.7f);
                if (into >= ticks(36) && into < ticks(94) && into % 4 == 0) {
                    frost(f, act.x, 0.3f, act.z, 30, 7);
                    chill(f, 1, 0, 0, YARD);
                }
                // Frost bursts under someone every so often, so keep going somewhere new
                for (int n = 0; n < pools.length; n++) {
                    if (into == ticks(30 + n * 11) && act.spots.size() == n) {
                        Actor prey = stage.actors.get(n % stage.actors.size());
                        act.spots.add(new float[]{prey.pos.x, prey.pos.z, into + ticks(20)});
                        replan();
                        f.sound("block.amethyst_block.hit", prey.pos.x, 0, prey.pos.z, 4f, 0.7f);
                    }
                    Frame.State pool = use(f, pools[n]);
                    if (n >= act.spots.size() || into > act.length) {
                        pool.hide();
                        continue;
                    }
                    float[] spot = act.spots.get(n);
                    int local = into - (int) spot[2];
                    if (local > 12) pool.hide();
                    else pool.at(spot[0], local < 0 ? -0.95f : -1.2f * smooth((local - 6) / 6f), spot[1]);
                    if (local < 0 && into % 3 == 0) dustRing(f, spot[0], spot[1], 1.7f, 0x66CCFF);
                    if (local == 0) shatter(f, spot[0], 0.5f, spot[1]);
                }
            }
            default -> {
                if (since == 0) f.sound("entity.wolf.ambient", act.x, 2, act.z, 4f, 0.7f);
                if (into < ticks(20) && since % 4 == 0) dustRing(f, act.px, act.pz, 2.8f, 0xFF5040);
                Frame.State jaws = use(f, fangs);
                if (into >= ticks(18) && into < ticks(34)) {
                    float shut = smooth((into - ticks(18)) / 3f);
                    jaws.at(act.px, -2 * smooth((into - ticks(28)) / 6f), act.pz).rotY(act.yaw)
                            .scale(1.3f - 0.3f * shut, 0.4f + 0.6f * shut, 1);
                } else {
                    jaws.hide();
                }
                if (into == ticks(20)) {
                    thud(f, act.px, act.pz);
                    f.sound("entity.evoker_fangs.attack", act.px, 1, act.pz, 4f, 0.5f);
                }
                int local = into - ticks(24);
                float r = 3f + local * 0.34f;
                if (local >= 0 && r < 11 && local % 2 == 0) dustRing(f, act.px, act.pz, r, 0xFFFFFF);
            }
        }
    }
}
