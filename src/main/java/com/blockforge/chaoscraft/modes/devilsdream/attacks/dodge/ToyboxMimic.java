package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Toybox (mimic). It hops onto you, lashes its tongue low and back high, coughs up toys, and spits out
 * its own key: break the key before it swallows the room.
 */
final class ToyboxMimic extends DreamBoss {
    private static final int TOYS = 9;

    private Bone tongue, tip, key, suction;
    private Bone[] ripple;
    private final Bone[] toys = new Bone[TOYS];
    private final Bone[] shadows = new Bone[TOYS];
    private final Bone[] cubes = new Bone[8];
    private Aim hunting;

    @Override
    public String model() {
        return "mimic";
    }

    @Override
    protected int deathTicks() {
        return 30;
    }

    @Override
    protected float figureScale() {
        return 1.6f;
    }

    @Override
    protected String words() {
        return "Watch the toybox";
    }

    @Override
    protected List<Move> moves() {
        tongue = bar("red_wool", 0.6f, 0.35f);
        tip = bone();
        Dream.orb(tip, "pink_wool", 0, 0, 0, 0.55f);
        key = bone();
        Dream.ring(key, "gold_block", 0.5f, 12, 0.18f, 0.18f, 1.5f);
        Dream.box(key, "gold_block", 0, 0.7f, 0, 0.22f, 1.2f, 0.22f);
        Dream.box(key, "gold_block", 0.3f, 0.25f, 0, 0.45f, 0.18f, 0.18f);
        Dream.box(key, "gold_block", 0.25f, 0.6f, 0, 0.35f, 0.16f, 0.16f);
        Dream.box(key, "redstone_block", 0, 1.5f, 0, 0.3f, 0.3f, 0.3f);
        suction = bone();
        Dream.ring(suction, "purple_stained_glass", 9, 48, 0.3f, 0.5f, 0.25f);
        ripple = wave(30, "yellow_wool", "red_wool", 0.4f, 0.4f);
        for (int i = 0; i < TOYS; i++) {
            toys[i] = toy(i % 5);
            shadows[i] = bone();
            Dream.ring(shadows[i], "red_concrete", 1.5f, 14, 0.16f, 0.06f, 0.08f);
        }
        String[] paint = {"red_concrete", "yellow_concrete", "lime_concrete", "light_blue_concrete"};
        for (int i = 0; i < cubes.length; i++) {
            cubes[i] = bone();
            Dream.box(cubes[i], paint[i % 4], 0, 0.6f, 0, 1.2f, 1.2f, 1.2f);
            Dream.box(cubes[i], "smooth_quartz", 0, 0.6f, -0.62f, 0.5f, 0.7f, 0.06f);
            Dream.box(cubes[i], paint[(i + 2) % 4], 0.3f, 1.5f, 0.2f, 0.7f, 0.7f, 0.7f);
        }
        return List.of(chomp(), lash(), spill(), hungryKey());
    }

    private Bone toy(int kind) {
        Bone b = bone();
        switch (kind) {
            case 0 -> {
                Dream.orb(b, "red_wool", 0, 0.9f, 0, 0.85f);
                Dream.box(b, "white_wool", 0, 0.9f, 0, 1.75f, 0.3f, 1.75f);
            }
            case 1 -> {
                Dream.box(b, "blue_concrete", 0, 0.7f, 0, 1.4f, 1.4f, 1.4f);
                Dream.box(b, "yellow_concrete", 0, 0.7f, -0.72f, 0.7f, 0.9f, 0.08f);
            }
            case 2 -> {
                Dream.box(b, "red_concrete", 0, 0.6f, 0, 1.6f, 1.0f, 1.6f);
                Dream.box(b, "smooth_quartz", 0, 1.15f, 0, 1.5f, 0.12f, 1.5f);
                Dream.beam(b, "stripped_oak_log", -0.5f, 1.3f, -0.5f, 0.6f, 1.9f, 0.5f, 0.16f);
            }
            case 3 -> {
                for (int i = 0; i < 4; i++) Dream.box(b, i % 2 == 0 ? "lime_wool" : "orange_wool", 0, 0.25f + i * 0.4f, 0,
                        1.5f - i * 0.3f, 0.4f, 1.5f - i * 0.3f);
                Dream.orb(b, "yellow_wool", 0, 1.9f, 0, 0.25f);
            }
            default -> {
                Dream.box(b, "purple_concrete", 0, 0.5f, 0, 1.2f, 1.0f, 1.2f);
                Dream.box(b, "iron_chain[axis=y]", 0, 1.35f, 0, 0.5f, 0.7f, 0.5f);
                Dream.skull(b, 0, 2.0f, 0, 0.9f);
            }
        }
        return b;
    }

    @Override
    protected void scenery(int t, Frame f) {
        float rise = smooth(t / 36f);
        for (int i = 0; i < cubes.length; i++) {
            float a = TAU * i / cubes.length + 0.2f;
            on(f, cubes[i], sin(a) * (YARD + 1.3f), -3 * (1 - rise), cos(a) * (YARD + 1.3f)).rotY(a + i);
        }
    }

    /** A great hop onto where you were; the toys on the floor jump out of the way. */
    private Move chomp() {
        return new Move("attack", 6, 40, 9) {
            @Override
            float[] stand(Aim aim, int into) {
                if (into < -18) return new float[]{aim.x, 0, aim.z};
                float part = smooth((into + 18) / 18f);
                return new float[]{lerp(aim.x, aim.tx, part), sin(part * PI) * 6, lerp(aim.z, aim.tz, part)};
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 4) hits.add(new Hit.Circle(aim.tx, aim.tz, 3.0f * bulk(), 0, 3.5f));
                if (into >= 8 && into < 26) {
                    hits.add(new Hit.Ring(aim.tx, aim.tz, 3.2f + (into - 8) * 0.42f, 0.45f, 0, 0.55f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into < 0) on(f, shadows[0], aim.tx, 0, aim.tz).scale(2 * bulk(), 1, 2 * bulk());
                if (into >= 8 && into < 26) {
                    onArc(f, ripple, aim.tx, aim.tz, 3.2f + (into - 8) * 0.42f, 0, TAU, 0.22f);
                }
                if (into == -18) f.sound("entity.slime.jump", aim.x, 1, aim.z, 3, 0.5f);
                if (into == 0) {
                    f.sound("block.chest.close", aim.tx, 1, aim.tz, 4, 0.5f);
                    f.sound("item.mace.smash_ground", aim.tx, 1, aim.tz, 3, 0.8f);
                    f.particle("CLOUD", aim.tx, 0.4f, aim.tz, 50, 2);
                }
            }
        };
    }

    /** The tongue licks the floor one way and whips back at your face. */
    private Move lash() {
        return new Move("attack", 6, 56, 5) {
            private static final float LONG = 9;

            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
            }

            private float angle(Aim aim, int into) {
                float along = into < 22 ? -1.4f + 2.8f * into / 20f : 1.4f - 2.8f * (into - 28) / 20f;
                return aim.yaw + (aim.way ? 1 : -1) * Math.max(-1.4f, Math.min(1.4f, along));
            }

            private boolean low(int into) {
                return into >= 0 && into <= 20;
            }

            private boolean high(int into) {
                return into >= 28 && into <= 48;
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (!low(into) && !high(into)) return;
                float a = angle(aim, into);
                hits.add(new Hit.Lane(aim.x, aim.z, aim.x + sin(a) * LONG, aim.z + cos(a) * LONG, 0.7f,
                        low(into) ? 0 : 1.65f, low(into) ? 0.55f : 2.5f));
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into < -16 || into > 50) return;
                float a = angle(aim, Math.max(0, Math.min(48, into)));
                float y = into <= 20 ? 0.25f : into < 28 ? 0.25f + 1.75f * (into - 20) / 8f : 2.0f;
                float length = into < 0 ? 2.5f : LONG;
                onSpan(f, tongue, aim.x, aim.z, aim.x + sin(a) * length, aim.z + cos(a) * length, y);
                on(f, tip, aim.x + sin(a) * length, y, aim.z + cos(a) * length);
                if (into == 0 || into == 28) f.sound("entity.frog.tongue", aim.x, 1, aim.z, 4, 0.5f);
                if (into == 20) f.sound("entity.frog.long_jump", aim.x, 1, aim.z, 3, 0.5f);
            }
        };
    }

    /** It coughs up its toys; each lands where its ring is drawn. */
    private Move spill() {
        return new Move("hit", 10, 60, 8) {
            @Override
            void aim(Aim aim) {
                aim.spots = new float[TOYS][];
                aim.spots[0] = new float[]{aim.tx, aim.tz};
                for (int i = 1; i < TOYS; i++) {
                    float a = TAU * i / (TOYS - 1) + roll(-0.3f, 0.3f);
                    float r = i % 2 == 0 ? roll(2.2f, 3.2f) : roll(3.8f, 5.2f);
                    aim.spots[i] = new float[]{aim.tx + sin(a) * r, aim.tz + cos(a) * r};
                }
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int i = 0; i < TOYS; i++) {
                    int since = into - i * 5;
                    if (since >= 0 && since < 4) {
                        hits.add(new Hit.Circle(aim.spots[i][0], aim.spots[i][1], 1.6f * bulk(), 0, 3));
                    }
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < TOYS; i++) {
                    int since = into - i * 5;
                    float x = aim.spots[i][0], z = aim.spots[i][1];
                    if (since < 0) on(f, shadows[i], x, 0, z).scale(bulk());
                    if (since >= -18 && since < 12) {
                        float part = Math.min(1, (since + 18) / 18f);
                        float y = sin(part * PI) * 5 + (1 - part) * 2;
                        on(f, toys[i], lerp(aim.x, x, part), y, lerp(aim.z, z, part))
                                .rotY(i).rotX(since < 0 ? since * 0.3f : 0).scale(since < 6 ? 1 : 1 - (since - 6) / 7f);
                    }
                    if (since == -18) f.sound("entity.item.pickup", aim.x, 2, aim.z, 3, 0.5f + i * 0.1f);
                    if (since == 0) {
                        f.sound("block.wood.break", x, 0.5f, z, 3, 0.6f);
                        f.particle("CRIT", x, 0.4f, z, 16, 1);
                    }
                }
            }
        };
    }

    /** The key lands near you: break it, or the toybox takes everything close to it. */
    private Move hungryKey() {
        return new Move("hit", 64, 76, 8) {
            @Override
            void aim(Aim aim) {
                float toMiddle = (float) Math.atan2(-aim.tx, -aim.tz);
                if (Math.hypot(aim.tx, aim.tz) < 1) toMiddle = aim.yaw + PI / 2;
                float[] spot = {aim.tx + sin(toMiddle) * 4, aim.tz + cos(toMiddle) * 4};
                aim.spots = new float[][]{within(spot[0], spot[1], YARD - 2)};
                hunting = aim;
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (!aim.broken && into >= 0 && into < 5) hits.add(new Hit.Circle(aim.x, aim.z, 9, 0, 4));
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                float x = aim.spots[0][0], z = aim.spots[0][1];
                if (aim.broken || into >= 8) return;
                if (into < 0) {
                    float drop = Math.max(0, (-into - 56) * 0.6f);
                    on(f, key, x, drop + 0.15f * sin(into * 0.3f), z).rotY(into * 0.15f);
                    f.target("key", x, 1.0f, z, 0.8f);
                    on(f, suction, aim.x, 0, aim.z).scale(1 - 0.06f * Math.floorMod(into, 8) / 8f);
                    if (into % 8 == 0) {
                        f.sound("entity.breeze.inhale", aim.x, 1, aim.z, 3, 0.5f + (64 + into) * 0.015f);
                        f.particle("REVERSE_PORTAL", aim.x, 1, aim.z, 40, 4);
                    }
                    if (into == -56) f.notice("Break the key!", 0xFFD700);
                } else {
                    on(f, suction, aim.x, 0, aim.z).scale(1 - into / 8f);
                    if (into == 0) {
                        f.sound("block.chest.close", aim.x, 1, aim.z, 4, 0.5f);
                        f.sound("entity.generic.explode", aim.x, 1, aim.z, 3, 0.7f);
                        f.particle("EXPLOSION", aim.x, 1, aim.z, 20, 5);
                    }
                }
            }

            @Override
            Coach coach(Aim aim, int into, Actor me, Coach usual) {
                if (aim.broken || into >= 0 || into < -62) return usual;
                float x = aim.spots[0][0], z = aim.spots[0][1];
                if (me.distanceXZ(x, z) > 3) return Coach.run(x, z, "Break the key!");
                return Coach.NONE.striking("key").saying("Break the key!");
            }
        };
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals("key") && hunting != null && !hunting.broken) {
            hunting.broken = true;
            replan();
        }
    }
}
