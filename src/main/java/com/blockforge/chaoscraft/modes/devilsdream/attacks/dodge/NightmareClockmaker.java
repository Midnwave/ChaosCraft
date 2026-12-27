package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Clockmaker (demonio_reloj_gm). Its hands sweep low then high, it stops time, it fans out the hours
 * and sets a ring of alarms going around you.
 */
final class NightmareClockmaker extends DreamBoss {
    private Bone lowHand, highHand, face, dial;
    private final Bone[] spikes = new Bone[6];
    private final Bone[] alarms = new Bone[7];
    private final Bone[] booms = new Bone[7];
    private final Bone[] marks = new Bone[12];

    @Override
    public String model() {
        return "demonio_reloj_gm";
    }

    @Override
    protected int deathTicks() {
        return 63;
    }

    @Override
    protected float figureScale() {
        return 1.5f;
    }

    @Override
    protected String words() {
        return "Beat the clock";
    }

    @Override
    protected List<Move> moves() {
        lowHand = bone();
        Dream.box(lowHand, "gold_block", 0, 0, 0.5f, 0.45f, 0.3f, 1);
        Dream.box(lowHand, "black_concrete", 0, 0.17f, 0.5f, 0.12f, 0.06f, 0.96f);
        Dream.box(lowHand, "gold_block", 0, 0, 0.96f, 1.1f, 0.3f, 0.08f);
        highHand = bone();
        Dream.box(highHand, "iron_block", 0, 0, 0.5f, 0.5f, 0.35f, 1);
        Dream.box(highHand, "redstone_block", 0, 0.2f, 0.5f, 0.14f, 0.07f, 0.96f);
        Dream.box(highHand, "redstone_block", 0, 0, 0.94f, 0.9f, 0.4f, 0.1f);
        face = bone();
        Dream.ring(face, "gold_block", 3.0f, 36, 0.3f, 0.14f, 0.08f);
        Dream.disc(face, "smooth_quartz", 2.8f, 0.06f, 0.03f, 7);
        Dream.box(face, "black_concrete", 0, 0.1f, 0.8f, 0.2f, 0.08f, 1.8f);
        Dream.box(face, "black_concrete", 0.6f, 0.11f, 0, 1.3f, 0.08f, 0.26f);
        dial = bone();
        Dream.ring(dial, "gold_block", 1.6f, 24, 0.2f, 0.2f, 0);
        dial.parts.forEach(p -> {
            p.center.set(p.center.x, p.center.z, 0);
            p.rot.premul(new org.joml.Quaternionf().rotateX(PI / 2));
        });
        Dream.box(dial, "black_concrete", 0, 0.6f, 0, 0.16f, 1.2f, 0.1f);
        Dream.box(dial, "black_concrete", 0.45f, 0, 0, 0.9f, 0.16f, 0.1f);
        for (int i = 0; i < spikes.length; i++) spikes[i] = bar("gold_block", 0.4f, 0.4f);
        for (int i = 0; i < alarms.length; i++) {
            alarms[i] = bone();
            Dream.box(alarms[i], "red_concrete", 0, 0.9f, 0, 1.1f, 1.1f, 0.5f);
            Dream.box(alarms[i], "smooth_quartz", 0, 0.9f, -0.28f, 0.8f, 0.8f, 0.08f);
            Dream.box(alarms[i], "black_concrete", 0, 1.05f, -0.34f, 0.08f, 0.4f, 0.04f);
            Dream.box(alarms[i], "black_concrete", 0.14f, 0.9f, -0.34f, 0.3f, 0.08f, 0.04f);
            for (int x = -1; x <= 1; x += 2) {
                Dream.orb(alarms[i], "gold_block", x * 0.45f, 1.65f, 0, 0.26f);
                Dream.box(alarms[i], "iron_block", x * 0.4f, 0.18f, 0, 0.16f, 0.36f, 0.16f);
            }
            booms[i] = bone();
            Dream.ring(booms[i], "orange_stained_glass", 2.0f, 16, 0.4f, 1.2f, 0.6f);
            Dream.ring(booms[i], "shroomlight", 1.0f, 8, 0.3f, 0.8f, 0.4f);
        }
        for (int i = 0; i < marks.length; i++) {
            marks[i] = bone();
            Dream.box(marks[i], "polished_blackstone", 0, 0.8f, 0, 0.5f, 1.6f, 0.3f);
            Dream.box(marks[i], "gold_block", 0, 1.3f, -0.18f, 0.12f, 0.5f, 0.06f);
            if (i % 3 == 0) Dream.box(marks[i], "gold_block", 0, 0.6f, -0.18f, 0.3f, 0.12f, 0.06f);
        }
        return List.of(sweepHands(), stoppedTime(), hours(), alarmRound());
    }

    @Override
    protected void scenery(int t, Frame f) {
        float rise = smooth(t / 36f);
        for (int i = 0; i < marks.length; i++) {
            float a = TAU * i / marks.length;
            on(f, marks[i], sin(a) * (YARD + 1), -2 * (1 - rise), cos(a) * (YARD + 1)).rotY(a);
        }
    }

    /** The minute hand scythes the floor, then the hour hand comes back the other way at head height. */
    private Move sweepHands() {
        return new Move("attack2", 20, 108, 3) {
            private static final float LONG = 8.5f;

            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
            }

            private float low(Aim aim, int into) {
                return aim.yaw + (aim.way ? 1 : -1) * (-2.6f + 0.13f * into);
            }

            private float high(Aim aim, int into) {
                return aim.yaw + (aim.way ? -1 : 1) * (-2.6f + 0.13f * (into - 50));
            }

            private Hit hand(Aim aim, float a, float yMin, float yMax) {
                return new Hit.Lane(aim.x, aim.z, aim.x + sin(a) * LONG, aim.z + cos(a) * LONG, 0.7f, yMin, yMax);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into <= 40) hits.add(hand(aim, low(aim, into), 0, 0.55f));
                if (into >= 50 && into <= 90) hits.add(hand(aim, high(aim, into), 1.65f, 2.5f));
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into >= -14 && into <= 40) {
                    on(f, lowHand, aim.x, 0.22f, aim.z).rotY(low(aim, Math.max(0, into))).scale(1, 1, LONG);
                    if (into >= 0 && into % 5 == 0) f.sound("block.note_block.hat", aim.x, 1, aim.z, 3, 0.7f);
                }
                if (into >= 30 && into <= 90) {
                    on(f, highHand, aim.x, 2.0f, aim.z).rotY(high(aim, Math.max(50, into))).scale(1, 1, LONG);
                    if (into >= 50 && into % 5 == 0) f.sound("block.note_block.hat", aim.x, 2, aim.z, 3, 1.4f);
                }
                if (into == 0 || into == 50) f.sound("entity.player.attack.sweep", aim.x, 1, aim.z, 3, 0.6f);
            }
        };
    }

    /** Time stops (do not move), and afterwards the spot where it stopped you bursts. */
    private Move stoppedTime() {
        return new Move("relojattack", 56, 106, 9) {
            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 18) hits.add(new Hit.Motion(0, 0, YARD + 1));
                if (into >= 36 && into < 41) hits.add(new Hit.Circle(aim.tx, aim.tz, 2.9f * bulk(), 0, 3.5f));
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                float spin = into < 0 ? into * 0.25f : into < 18 ? 0 : (into - 18) * 0.25f;
                if (into < 45) on(f, face, aim.tx, 0, aim.tz).rotY(spin).scale(bulk());
                on(f, dial, aim.x, 5.2f, aim.z).rotY(aim.yaw + PI).rotZ(-spin);
                if (into < 0 && into % 6 == 0) f.sound("block.note_block.hat", aim.tx, 1, aim.tz, 3, 1);
                if (into == -20) f.notice("Time is about to stop: freeze", 0xFFD700);
                if (into == 0) f.sound("block.bell.use", aim.x, 4, aim.z, 4, 0.5f);
                if (into >= 0 && into < 18 && into % 3 == 0) f.particle("END_ROD", 0, 2, 0, 30, 6);
                if (into == 18) f.sound("block.beacon.deactivate", aim.x, 4, aim.z, 4, 1.4f);
                if (into == 36) {
                    f.sound("entity.generic.explode", aim.tx, 0.5f, aim.tz, 3, 0.6f);
                    f.particle("EXPLOSION", aim.tx, 0.8f, aim.tz, 8, 1.6f);
                }
            }
        };
    }

    /** Hands fly out along five hours, then along the six between them. */
    private Move hours() {
        return new Move("attackdistance", 26, 58, 9) {
            private float angle(Aim aim, int volley, int k) {
                return aim.yaw + (volley == 0 ? (k - 2) * 0.42f : (k - 2.5f) * 0.42f);
            }

            private int count(int volley) {
                return volley == 0 ? 5 : 6;
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int v = 0; v < 2; v++) {
                    int since = into - v * 18;
                    if (since < 0 || since >= 4) continue;
                    for (int k = 0; k < count(v); k++) {
                        float a = angle(aim, v, k);
                        hits.add(new Hit.Lane(aim.x + sin(a), aim.z + cos(a), aim.x + sin(a) * 17,
                                aim.z + cos(a) * 17, 0.9f, 0, 2.6f));
                    }
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                int v = into < 8 ? 0 : 1;
                int since = into - v * 18;
                for (int k = 0; k < count(v); k++) {
                    float a = angle(aim, v, k);
                    // A thin mark first, then the hand shoots along it
                    float reach = since < -6 ? 3 : since < 0 ? 3 : since < 3 ? 3 + since * 7 : 17;
                    if (since >= 10) continue;
                    onSpan(f, spikes[k], aim.x + sin(a), aim.z + cos(a), aim.x + sin(a) * reach,
                            aim.z + cos(a) * reach, since < 0 ? 0.25f : 1.0f);
                }
                if (into == 0 || into == 18) {
                    f.sound("item.trident.throw", aim.x, 2, aim.z, 3, 0.6f);
                    f.particle("CRIT", aim.x, 1.4f, aim.z, 30, 2);
                }
            }
        };
    }

    /** Six alarms ring round you one after another, then the one under your feet. */
    private Move alarmRound() {
        return new Move("invocations", 40, 112, 6) {
            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
                float start = roll(0, TAU);
                aim.spots = new float[7][];
                for (int i = 0; i < 6; i++) {
                    float a = start + (aim.way ? 1 : -1) * TAU * i / 6;
                    aim.spots[i] = new float[]{aim.tx + sin(a) * 3.2f, aim.tz + cos(a) * 3.2f};
                }
                aim.spots[6] = new float[]{aim.tx, aim.tz};
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int i = 0; i < 7; i++) {
                    int since = into - i * 10;
                    if (since >= 0 && since < 4) {
                        hits.add(new Hit.Circle(aim.spots[i][0], aim.spots[i][1], 2.1f * bulk(), 0, 3));
                    }
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < 7; i++) {
                    float x = aim.spots[i][0], z = aim.spots[i][1];
                    int since = into - i * 10;
                    if (since < 0) {
                        float shake = since > -16 ? sin(into * 2.6f) * 0.12f : 0;
                        on(f, alarms[i], x + shake, 0, z).rotY((float) Math.atan2(x - aim.tx, z - aim.tz));
                        if (since > -16 && since % 4 == 0) f.sound("block.note_block.bell", x, 1, z, 2, 1.8f);
                    } else if (since < 8) {
                        on(f, booms[i], x, 0, z).scale(bulk() * (since < 4 ? 1 : 1 - (since - 4) / 5f));
                    }
                    if (since == 0) {
                        f.sound("block.anvil.land", x, 0.5f, z, 2, 1.4f);
                        f.particle("FLAME", x, 0.8f, z, 30, 1.2f);
                    }
                }
            }
        };
    }
}
