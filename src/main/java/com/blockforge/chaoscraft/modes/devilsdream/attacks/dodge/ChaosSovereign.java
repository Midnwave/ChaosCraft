package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Chaos Sovereign (demon_of_chaos). Claws crossed both ways, a sky of falling rock, a breath that goes
 * over your head and comes back along the floor, and a heart that has to be broken before it bursts.
 */
final class ChaosSovereign extends DreamBoss {
    private static final int ROCKS = 9;

    private final Bone[] claws = new Bone[4];
    private final Bone[] rocks = new Bone[ROCKS];
    private final Bone[] craters = new Bone[ROCKS];
    private final Bone[] flames = new Bone[7];
    private final Bone[] altars = new Bone[6];
    private Bone heart, cage;
    private Bone[] ripple;
    private Aim heartAim;
    private int struckOn = -1;
    private int now;

    @Override
    public String model() {
        return "demon_of_chaos";
    }

    @Override
    protected String entrance() {
        return "spawn";
    }

    @Override
    protected int deathTicks() {
        return 48;
    }

    @Override
    protected float figureScale() {
        return 1.1f;
    }

    @Override
    protected String words() {
        return "Survive the Sovereign";
    }

    @Override
    protected List<Move> moves() {
        for (int i = 0; i < claws.length; i++) {
            claws[i] = bone();
            for (int k = -1; k <= 1; k++) {
                Dream.box(claws[i], "redstone_block", k * 0.55f, 0, 0, 0.16f, 0.14f, 1);
                Dream.box(claws[i], "netherite_block", k * 0.55f, 0.14f, 0, 0.3f, 0.18f, 0.92f);
            }
        }
        for (int i = 0; i < ROCKS; i++) {
            rocks[i] = bone();
            Dream.orb(rocks[i], i % 2 == 0 ? "blackstone" : "gilded_blackstone", 0, 1, 0, 1.0f);
            Dream.box(rocks[i], "magma_block", 0.5f, 1.5f, 0.3f, 0.7f, 0.7f, 0.7f);
            Dream.flame(rocks[i], 1.2f, "purple_stained_glass", "crying_obsidian");
            rocks[i].parts.subList(rocks[i].parts.size() - 2, rocks[i].parts.size())
                    .forEach(p -> p.center.add(0, 2.0f, 0));
            craters[i] = bone();
            Dream.ring(craters[i], "crying_obsidian", 1.8f, 18, 0.24f, 0.08f, 0.08f);
        }
        for (int i = 0; i < flames.length; i++) flames[i] = bar("orange_stained_glass", 0.7f, 0.5f);
        heart = bone();
        Dream.orb(heart, "nether_wart_block", -0.35f, 0.3f, 0, 0.55f);
        Dream.orb(heart, "nether_wart_block", 0.35f, 0.3f, 0, 0.55f);
        heart.add(Dream.part("redstone_block", 0, -0.2f, 0, 0.9f, 0.9f, 0.6f).rotZ(PI / 4));
        Dream.box(heart, "crimson_stem", -0.3f, 0.95f, 0, 0.3f, 0.7f, 0.3f);
        Dream.box(heart, "warped_stem", 0.35f, 1.0f, 0, 0.3f, 0.8f, 0.3f);
        Dream.box(heart, "shroomlight", 0, 0.2f, -0.55f, 0.3f, 0.3f, 0.1f);
        cage = bone();
        for (int i = 0; i < 6; i++) {
            double a = TAU * i / 6;
            Dream.beam(cage, "iron_block", sin(a) * 1.1f, -1.2f, cos(a) * 1.1f, sin(a) * 0.5f, 1.6f, cos(a) * 0.5f, 0.14f);
        }
        ripple = wave(32, "purple_stained_glass", "crying_obsidian", 0.4f, 0.45f);
        for (int i = 0; i < altars.length; i++) {
            altars[i] = bone();
            Dream.box(altars[i], "obsidian", 0, 0.8f, 0, 1.6f, 1.6f, 1.6f);
            altars[i].add(Dream.part("crying_obsidian", 0, 2.7f, 0, 0.8f, 2.2f, 0.8f).rotY(PI / 4));
            Dream.box(altars[i], "shroomlight", 0, 1.75f, 0, 0.9f, 0.3f, 0.9f);
        }
        return List.of(crossClaws(), fallingChaos(), breath(), heartOfChaos());
    }

    @Override
    protected void scenery(int t, Frame f) {
        now = t;
        float rise = smooth(t / 36f);
        for (int i = 0; i < altars.length; i++) {
            float a = TAU * i / altars.length + 0.5f;
            on(f, altars[i], sin(a) * (YARD + 1.5f), -5 * (1 - rise), cos(a) * (YARD + 1.5f)).rotY(a);
        }
    }

    /** Claws cross through where you stand, first one way, then the other. */
    private Move crossClaws() {
        return new Move("attack2", 16, 48, 6) {
            private static final float HALF = 12;

            private float angle(Aim aim, int i) {
                return aim.yaw + (i < 2 ? PI / 4 : 0) + (i % 2) * PI / 2;
            }

            private Hit claw(Aim aim, int i) {
                float a = angle(aim, i);
                return new Hit.Lane(aim.tx - sin(a) * HALF, aim.tz - cos(a) * HALF, aim.tx + sin(a) * HALF,
                        aim.tz + cos(a) * HALF, 1.9f, 0, 2.6f);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 4) {
                    hits.add(claw(aim, 0));
                    hits.add(claw(aim, 1));
                }
                if (into >= 17 && into < 21) {
                    hits.add(claw(aim, 2));
                    hits.add(claw(aim, 3));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < 4; i++) {
                    int since = into - (i < 2 ? 0 : 17);
                    if (since < -8 || since >= 8) continue;
                    // The gashes open from one end to the other, then tear upward
                    float length = since < 0 ? 2 * HALF * (since + 8) / 8f : 2 * HALF;
                    float a = angle(aim, i);
                    float along = -HALF + length / 2;
                    float high = since < 0 ? 0.3f : since < 4 ? 6 : 1;
                    on(f, claws[i], aim.tx + sin(a) * along, 0.15f, aim.tz + cos(a) * along).rotY(a)
                            .scale(1, high, Math.max(0.1f, length));
                    if (since == 0) {
                        f.sound("entity.player.attack.sweep", aim.tx, 1, aim.tz, 4, 0.5f);
                        f.sound("entity.zombie.attack_iron_door", aim.tx, 1, aim.tz, 2, 0.6f);
                    }
                }
            }
        };
    }

    /** Rocks out of the sky: one for you and the rest all round. */
    private Move fallingChaos() {
        return new Move("distanceattack1", 38, 78, 10) {
            @Override
            void aim(Aim aim) {
                aim.spots = new float[ROCKS][];
                aim.spots[0] = new float[]{aim.tx, aim.tz};
                for (int i = 1; i < ROCKS; i++) {
                    float a = TAU * i / (ROCKS - 1) + roll(-0.35f, 0.35f);
                    float r = i % 2 == 0 ? roll(2.4f, 3.4f) : roll(4.2f, 5.8f);
                    aim.spots[i] = new float[]{aim.tx + sin(a) * r, aim.tz + cos(a) * r};
                }
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int i = 0; i < ROCKS; i++) {
                    int since = into - i * 4;
                    if (since >= 0 && since < 4) {
                        hits.add(new Hit.Circle(aim.spots[i][0], aim.spots[i][1], 1.9f * bulk(), 0, 3.5f));
                    }
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < ROCKS; i++) {
                    int since = into - i * 4;
                    float x = aim.spots[i][0], z = aim.spots[i][1];
                    if (since < 0 && since > -30) on(f, craters[i], x, 0, z).scale(bulk(), 1, bulk());
                    if (since >= -22 && since < 6) {
                        float high = since < 0 ? -since * 0.75f : -since * 0.4f;
                        on(f, rocks[i], x, high, z).rotY(i + since * 0.1f).scale(bulk());
                    }
                    if (since == 0) {
                        f.sound("entity.generic.explode", x, 0.5f, z, 3, 0.7f);
                        f.particle("LAVA", x, 0.4f, z, 14, 0.9f);
                    }
                }
                if (into == -36) f.sound("entity.wither.shoot", aim.x, 5, aim.z, 4, 0.5f);
            }
        };
    }

    /** Fire over your head one way, and back again along the floor. */
    private Move breath() {
        return new Move("aliento_attack1", 40, 84, 6) {
            private static final float LONG = 13;

            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
            }

            private float angle(Aim aim, int into) {
                float along = into <= 24 ? -1.7f + 3.4f * into / 24f : 1.7f - 3.4f * (into - 38) / 24f;
                return aim.yaw + (aim.way ? 1 : -1) * Math.max(-1.7f, Math.min(1.7f, along));
            }

            private boolean high(int into) {
                return into >= 0 && into <= 24;
            }

            private boolean low(int into) {
                return into >= 38 && into <= 62;
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (!high(into) && !low(into)) return;
                float a = angle(aim, into);
                hits.add(new Hit.Sector(aim.x, aim.z, 0.6f, LONG, a - 0.24f, a + 0.24f, high(into) ? 1.65f : 0,
                        high(into) ? 2.8f : 0.55f));
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into < -12 || into > 64) return;
                float a = angle(aim, Math.max(0, Math.min(62, into)));
                float y = into <= 24 ? 2.2f : into < 38 ? 2.2f - 1.92f * (into - 24) / 14f : 0.28f;
                float length = into < 0 ? 2.5f : LONG;
                for (int i = 0; i < flames.length; i++) {
                    float at = a - 0.21f + 0.07f * i;
                    float reach = length * (0.8f + 0.2f * sin(into * 1.3f + i * 2));
                    onSpan(f, flames[i], aim.x, aim.z, aim.x + sin(at) * reach, aim.z + cos(at) * reach,
                            y + 0.1f * sin(into + i));
                }
                if (into % 3 == 0 && into >= 0) {
                    f.particle("FLAME", aim.x + sin(a) * 6, y, aim.z + cos(a) * 6, 14, 1.2f);
                    f.sound("item.firecharge.use", aim.x, 2, aim.z, 2, 0.5f);
                }
                if (into == -12) f.sound("entity.ravager.roar", aim.x, 4, aim.z, 4, 0.5f);
            }
        };
    }

    /** Its heart swells beside you while the floor ripples: break it, or nowhere is safe. */
    private Move heartOfChaos() {
        return new Move("attack3", 60, 72, 6) {
            @Override
            void aim(Aim aim) {
                float toMiddle = (float) Math.atan2(-aim.tx, -aim.tz);
                if (Math.hypot(aim.tx, aim.tz) < 1) toMiddle = aim.yaw + PI / 2;
                aim.spots = new float[][]{within(aim.tx + sin(toMiddle) * 3.5f, aim.tz + cos(toMiddle) * 3.5f,
                        YARD - 2)};
                heartAim = aim;
                struckOn = 0;
            }

            private float ripple(int into, int from) {
                return into >= from && into < from + 22 ? 1.5f + (into - from) * 0.45f : -1;
            }

            /** When the two ripples set off: never sooner than can be seen coming. */
            private int[] ripples() {
                int first = Math.max(-44, 8 - ticks(60));
                return new int[]{first, first + 22};
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int from : ripples()) {
                    float r = ripple(into, from);
                    if (r > 0) hits.add(new Hit.Ring(aim.x, aim.z, r, 0.45f, 0, 0.55f));
                }
                if (!aim.broken && into >= 0 && into < 5) hits.add(new Hit.Circle(0, 0, YARD + 3, 0, 4));
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                float x = aim.spots[0][0], z = aim.spots[0][1];
                for (int from : ripples()) {
                    float r = ripple(into, from);
                    if (r > 0) onArc(f, ripple, aim.x, aim.z, r, 0, TAU, 0.25f);
                    if (into == from) f.sound("entity.warden.sonic_charge", aim.x, 2, aim.z, 3, 1.2f);
                }
                if (aim.broken) return;
                if (into < 0) {
                    float swell = 1 + (66 + into) * 0.008f + 0.12f * Math.max(0, sin(into * 0.8f));
                    on(f, heart, x, 1.3f, z).rotY((float) Math.atan2(x - aim.tx, z - aim.tz)).scale(swell);
                    on(f, cage, x, 1.3f, z).rotY(into * 0.06f);
                    f.target("heart", x, 1.3f, z, 0.9f);
                    if (into % 10 == 0) f.sound("entity.warden.heartbeat", x, 1, z, 4, 1.2f);
                    if (into == -64) f.notice("Break the Heart of Chaos!", 0xC060FF);
                } else if (into < 6) {
                    f.particle("EXPLOSION", 0, 1, 0, 30, 9);
                    if (into == 0) f.sound("entity.generic.explode", 0, 1, 0, 4, 0.5f);
                }
            }

            @Override
            Coach coach(Aim aim, int into, Actor me, Coach usual) {
                if (aim.broken || into >= 0 || into < -62) return usual;
                float x = aim.spots[0][0], z = aim.spots[0][1];
                if (me.distanceXZ(x, z) <= 3.8f) return usual.striking("heart").saying("Break the heart!");
                Coach run = Coach.run(x, z, "Break the heart!");
                return usual.jump() ? run.andJump() : run;
            }
        };
    }

    /** It takes three blows to burst the heart. */
    @Override
    public void onStrike(String id, Actor by) {
        if (!id.equals("heart") || heartAim == null || heartAim.broken || struckOn < 0) return;
        if (++struckOn >= 3) {
            heartAim.broken = true;
            replan();
        }
    }
}
