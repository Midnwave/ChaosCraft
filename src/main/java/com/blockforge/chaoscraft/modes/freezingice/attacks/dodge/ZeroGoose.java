package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * The Absolute Zero Goose. Its breath swings across the yard at head height (sneak), it stamps and
 * sends a shock out (get clear, then jump), jabs twice on two different lines, and honks down a
 * clutch of frozen eggs that crack open where they land.
 */
public class ZeroGoose extends FrostBoss {
    private static final int BREATH = 0, SMASH = 1, PECK = 2, EGGS = 3;

    private Bone[] eggs;
    private final Bone[] shards = new Bone[8];

    @Override
    public String model() {
        return "mf_goosezilla_phase2";
    }

    @Override
    float baseScale() {
        return 0.42f;
    }

    @Override
    int kinds() {
        return 4;
    }

    @Override
    int hold(int kind) {
        return 8;
    }

    @Override
    int span(int kind) {
        return switch (kind) {
            case BREATH -> 100;
            case SMASH -> 70;
            case PECK -> 64;
            default -> 90;
        };
    }

    @Override
    int tail(int kind) {
        return kind == SMASH ? 16 : 6;
    }

    @Override
    float standoff(int kind) {
        return switch (kind) {
            case SMASH -> 5;
            case PECK -> 5;
            default -> 7;
        };
    }

    @Override
    int introTicks() {
        return 70;
    }

    @Override
    String introAnimation() {
        return "spawn";
    }

    @Override
    int deathTicks() {
        return 60;
    }

    @Override
    String animation(Act act, int into) {
        return switch (act.kind) {
            case BREATH -> "attack_ice";
            case SMASH -> "smash";
            case PECK -> "punch";
            default -> "summon";
        };
    }

    /** Where the breath points this many ticks into the move: it swings from one side to the other. */
    private float breath(Act act, int into) {
        float u = clamp01((into - ticks(58)) / (float) Math.max(1, ticks(94) - ticks(58)));
        float way = act.number % 2 == 0 ? 1 : -1;
        return way * lerp(-1.3f, 1.3f, u);
    }

    @Override
    void aim(Act act) {
        if (act.kind != EGGS) return;
        for (int i = 0; i < eggs.length; i++) {
            float x, z;
            if (i < 2) {
                Actor prey = stage.actors.get(i % stage.actors.size());
                x = prey.pos.x;
                z = prey.pos.z;
            } else {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float d = 2.5f + stage.random.nextFloat() * 6;
                x = act.px + sin(a) * d;
                z = act.pz + cos(a) * d;
            }
            act.spots.add(new float[]{x, z});
        }
    }

    private int lands(int egg) {
        return ticks(30 + egg * 8);
    }

    @Override
    void zones(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case BREATH -> {
                if (into >= ticks(58) && into <= ticks(94)) {
                    hits.add(slice(act, 0, stage.option("breath-range"), breath(act, into - 1) - 0.12f,
                            breath(act, into) + 0.12f, 1.55f, 3.5f));
                }
            }
            case SMASH -> {
                float[] at = local(act, 5, 0);
                if (into >= ticks(34) && into <= ticks(37)) hits.add(new Hit.Circle(at[0], at[1], 3, 0, 3));
                int since = into - ticks(38);
                float r = 3.2f + since * 0.34f;
                if (since >= 0 && r < 13) hits.add(new Hit.Ring(at[0], at[1], r, 0.55f, 0, 0.6f));
            }
            case PECK -> {
                if (into >= ticks(34) && into <= ticks(37)) hits.add(lane(local(act, 1, 1), local(act, 11, 1.6f), 2.6f, 0, 3));
                if (into >= ticks(49) && into <= ticks(52)) {
                    hits.add(lane(local(act, 1, -1), local(act, 11, -1.6f), 2.6f, 0, 3));
                }
            }
            default -> {
                for (int i = 0; i < act.spots.size(); i++) {
                    float[] spot = act.spots.get(i);
                    int since = into - lands(i);
                    if (since >= 0 && since < 3) hits.add(new Hit.Circle(spot[0], spot[1], 1.9f, 0, 3));
                }
            }
        }
    }

    @Override
    void props() {
        eggs = new Bone[Math.round(stage.option("eggs"))];
        for (int i = 0; i < eggs.length; i++) {
            eggs[i] = bone();
            orb(eggs[i], "snow_block", 0, 0.5f, 0, 0.55f);
            orb(eggs[i], "white_concrete", 0, 1.05f, 0, 0.4f);
            box(eggs[i], "blue_ice", 0.3f, 0.8f, 0.45f, 0.25f, 0.3f, 0.15f).rotZ(0.5);
            box(eggs[i], "light_blue_concrete", -0.35f, 0.5f, 0.4f, 0.3f, 0.2f, 0.15f);
        }
        for (int i = 0; i < shards.length; i++) {
            shards[i] = bone();
            box(shards[i], i % 2 == 0 ? "light_blue_stained_glass" : "white_stained_glass", 0, 0, 0, 0.55f, 0.55f, 0.9f)
                    .rotZ(i * 0.6);
        }
    }

    @Override
    void stow(Frame f) {
        hide(f, eggs);
        hide(f, shards);
    }

    @Override
    void effects(Act act, int into, Frame f) {
        int since = into + act.hold;
        switch (act.kind) {
            case BREATH -> {
                if (since == 0) {
                    f.sound("entity.elder_guardian.curse", act.x, 4, act.z, 2f, 1.4f);
                    f.notice("Frost breath: SNEAK as it passes", 0xFFD060);
                }
                boolean blowing = into >= ticks(50) && into <= ticks(94);
                float a = act.yaw + breath(act, into);
                for (int i = 0; i < shards.length; i++) {
                    Frame.State shard = use(f, shards[i]);
                    if (!blowing) {
                        shard.hide();
                        continue;
                    }
                    float blow = stage.option("breath-range");
                    float r = 2 + (i * blow / shards.length + into * 0.9f) % (blow - 2);
                    shard.at(act.x + sin(a) * r, 2.15f + 0.25f * sin(into + i), act.z + cos(a) * r).rotY(a)
                            .scale(0.6f + r / blow);
                    frost(f, act.x + sin(a) * r, 2.1f, act.z + cos(a) * r, 6, 0.35f);
                }
                if (into < ticks(58) && since % 5 == 0) {
                    // The line where it will start
                    float from = act.yaw + breath(act, 0);
                    for (float r = 2; r < stage.option("breath-range"); r += 1.5f) {
                        f.dust(0xFFA040, act.x + sin(from) * r, 2f, act.z + cos(from) * r, 2, 0.2f, 1.6f);
                    }
                }
                if (blowing && into % 5 == 0) f.sound("entity.breeze.shoot", act.x, 3, act.z, 4f, 0.5f);
            }
            case SMASH -> {
                float[] at = local(act, 5, 0);
                if (since == 0) f.sound("entity.ravager.roar", act.x, 3, act.z, 3f, 1.5f);
                if (into < ticks(34) && since % 4 == 0) dustRing(f, at[0], at[1], 3, 0xFF5040);
                if (into == ticks(34)) {
                    thud(f, at[0], at[1]);
                    chill(f, 4, at[0], at[1], 5);
                }
                int local = into - ticks(38);
                float r = 3.2f + local * 0.34f;
                if (local >= 0 && r < 13 && local % 2 == 0) dustRing(f, at[0], at[1], r, 0xDDF4FF);
            }
            case PECK -> {
                if (since == 0) f.sound("entity.parrot.imitate.ravager", act.x, 4, act.z, 3f, 0.7f);
                for (int jab = 0; jab < 2; jab++) {
                    int moment = ticks(jab == 0 ? 34 : 49);
                    float side = jab == 0 ? 1 : -1;
                    if (into == moment) {
                        for (float far = 2; far <= 11; far += 1.5f) {
                            float[] at = local(act, far, side * (1 + far * 0.06f));
                            shatter(f, at[0], 0.6f, at[1]);
                        }
                        f.sound("entity.iron_golem.attack", act.x, 2, act.z, 4f, 0.5f);
                    }
                }
            }
            default -> {
                if (since == 0) {
                    f.sound("entity.evoker.prepare_summon", act.x, 4, act.z, 3f, 0.6f);
                    f.sound("entity.chicken.egg", act.x, 4, act.z, 4f, 0.5f);
                }
                for (int i = 0; i < eggs.length; i++) {
                    float[] spot = act.spots.get(i);
                    int local = into - lands(i);
                    Frame.State egg = use(f, eggs[i]);
                    if (local < -16 || local >= 0) {
                        egg.hide();
                    } else {
                        float u = 1 + local / 16f;
                        egg.at(spot[0], 11 * (1 - u * u), spot[1]).rotZ(local * 0.2f);
                        if (local % 3 == 0) dustRing(f, spot[0], spot[1], 1.9f, 0xFFA040);
                    }
                    if (local == 0) {
                        shatter(f, spot[0], 0.5f, spot[1]);
                        f.sound("entity.turtle.egg_break", spot[0], 0.5f, spot[1], 4f, 0.5f);
                        chill(f, 3, spot[0], spot[1], 2.5f);
                    }
                }
            }
        }
    }

    /** Ducks in good time for the breath: it moves quickly at the far end of the yard. */
    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        for (int ahead = 0; ahead <= 5; ahead++) {
            for (Hit hit : at(t + ahead)) {
                if (hit instanceof Hit.Sector sector && sector.yMin() > 1 && touches(sector, me, me.pos.x, me.pos.z)) {
                    return new Coach(null, null, false, true, false, "Sneak!");
                }
            }
        }
        return coach;
    }
}
