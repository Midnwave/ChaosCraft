package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Reaper of Sleep (demon_reaper). Low reap, high spin, crescents of soul fire, a gate that opens under
 * you and a leap that lands on your pillow.
 */
final class SleepReaper extends DreamBoss {
    private Bone[] blades, ripple, scythes, waves0, waves1, waves2, waves3, waves4;
    private Bone[][] soulWaves;
    private final Bone[] gates = new Bone[3];
    private final Bone[] pillars = new Bone[3];
    private final Bone[] graves = new Bone[10];
    private Bone mark;

    @Override
    public String model() {
        return "demon_reaper";
    }

    @Override
    protected String entrance() {
        return "spawn";
    }

    @Override
    protected int deathTicks() {
        return 90;
    }

    @Override
    protected float figureScale() {
        return 0.62f;
    }

    @Override
    protected String words() {
        return "Read the scythe";
    }

    @Override
    protected List<Move> moves() {
        blades = bones(4);
        for (Bone blade : blades) {
            Dream.box(blade, "red_stained_glass", 0, 0, 0.5f, 0.24f, 0.3f, 1);
            Dream.box(blade, "netherite_block", 0, 0, 0.5f, 0.08f, 0.12f, 1);
        }
        ripple = wave(32, "red_stained_glass", "bone_block", 0.35f, 0.45f);
        scythes = bones(2);
        for (Bone scythe : scythes) {
            Dream.beam(scythe, "dark_oak_log", 0, 0, 0.8f, 0, 0, 5.2f, 0.22f);
            Dream.beam(scythe, "iron_block", 0, 0, 5.2f, 1.1f, 0, 5.0f, 0.28f);
            Dream.beam(scythe, "iron_block", 1.1f, 0, 5.0f, 2.1f, 0, 4.2f, 0.2f);
            Dream.beam(scythe, "redstone_block", 2.1f, 0, 4.2f, 2.5f, 0, 3.6f, 0.12f);
        }
        soulWaves = new Bone[5][];
        for (int i = 0; i < soulWaves.length; i++) {
            soulWaves[i] = wave(5, "light_blue_stained_glass", "sea_lantern", 0.55f, 1.8f);
        }
        for (int i = 0; i < 3; i++) {
            gates[i] = bone();
            Dream.ring(gates[i], "crying_obsidian", 2.6f, 22, 0.35f, 0.14f, 0.1f);
            Dream.ring(gates[i], "nether_bricks", 1.7f, 14, 0.22f, 0.1f, 0.08f);
            for (int k = 0; k < 4; k++) {
                double a = PI / 2 * k;
                Dream.skull(gates[i], sin(a) * 2.6f, 0.4f, cos(a) * 2.6f, 0.7f);
            }
            pillars[i] = bone();
            for (int k = 0; k < 6; k++) {
                double a = TAU * k / 6;
                pillars[i].add(Dream.part("orange_stained_glass", sin(a) * 1.5f, 1.6f, cos(a) * 1.5f, 0.6f,
                        2.6f + (k % 3) * 0.6f, 0.6f).rotY(a));
            }
            Dream.box(pillars[i], "shroomlight", 0, 1.4f, 0, 0.9f, 2.8f, 0.9f);
        }
        mark = bone();
        Dream.ring(mark, "red_concrete", 3.2f, 26, 0.3f, 0.08f, 0.1f);
        Dream.box(mark, "red_concrete", 0, 0.1f, 0, 0.25f, 0.08f, 3.2f);
        Dream.box(mark, "red_concrete", 0, 0.1f, 0.6f, 1.6f, 0.08f, 0.25f);
        for (int i = 0; i < graves.length; i++) {
            graves[i] = bone();
            Dream.box(graves[i], "cracked_stone_bricks", 0, 0.7f, 0, 0.9f, 1.4f, 0.25f);
            Dream.box(graves[i], "stone_brick_slab", 0, 1.5f, 0, 0.7f, 0.3f, 0.3f);
            Dream.box(graves[i], "soul_soil", 0, 0.08f, -0.7f, 0.9f, 0.16f, 1.3f);
            Dream.box(graves[i], "soul_lantern", 0.6f, 0.3f, 0, 0.4f, 0.5f, 0.4f);
        }
        return List.of(sweep(), spin(), soulWave(), hellGate(), leap());
    }

    @Override
    protected void scenery(int t, Frame f) {
        float rise = smooth(t / 36f);
        for (int i = 0; i < graves.length; i++) {
            float a = TAU * i / graves.length + 0.3f;
            on(f, graves[i], sin(a) * (YARD + 1.2f), -2 * (1 - rise), cos(a) * (YARD + 1.2f)).rotY(a);
        }
    }

    /** A low reap across the front, then the cut ripples outward. */
    private Move sweep() {
        return new Move("c_right_slash", 11, 50, 4.5f) {
            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
            }

            private float angle(Aim aim, int into) {
                return aim.yaw + (aim.way ? 1 : -1) * (-2.0f + 4.0f * into / 7f);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 8) {
                    float a = angle(aim, into);
                    hits.add(new Hit.Sector(aim.x, aim.z, 0.4f, 7.5f * bulk(), a - 0.34f, a + 0.34f, 0, 0.55f));
                }
                if (into >= 16 && into < 38) {
                    hits.add(new Hit.Ring(aim.x, aim.z, 2 + (into - 16) * 0.44f, 0.45f, 0, 0.55f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into >= -10 && into < 9) {
                    float a = angle(aim, Math.max(0, Math.min(7, into)));
                    for (int k = 0; k < blades.length; k++) {
                        float at = a - 0.3f + 0.2f * k;
                        on(f, blades[k], aim.x, into < 0 ? 0.12f : 0.3f, aim.z).rotY(at).scale(1, 1, 7.5f * bulk());
                    }
                }
                if (into >= 16 && into < 38) {
                    onArc(f, ripple, aim.x, aim.z, 2 + (into - 16) * 0.44f, 0, TAU, 0.25f);
                }
                if (into == 0) {
                    f.sound("entity.player.attack.sweep", aim.x, 1, aim.z, 3, 0.5f);
                    f.particle("SWEEP_ATTACK", aim.x + sin(aim.yaw) * 3, 0.6f, aim.z + cos(aim.yaw) * 3, 12, 2);
                }
                if (into == 16) f.sound("entity.warden.sonic_boom", aim.x, 1, aim.z, 2, 1.6f);
            }
        };
    }

    /** The whole scythe goes round at neck height, and its wind follows along the floor. */
    private Move spin() {
        return new Move("c_left_slash_spin", 14, 52, 4) {
            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 4) hits.add(new Hit.Circle(aim.x, aim.z, 6.2f * bulk(), 1.65f, 2.6f));
                if (into >= 20 && into < 38) {
                    hits.add(new Hit.Ring(aim.x, aim.z, 1.6f + (into - 20) * 0.45f, 0.45f, 0, 0.55f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into >= -12 && into < 8) {
                    float turn = into < 0 ? aim.yaw - 0.04f * -into : aim.yaw + into * 1.6f;
                    for (int k = 0; k < scythes.length; k++) {
                        on(f, scythes[k], aim.x, 2.0f, aim.z).rotY(turn + PI * k).scale(bulk());
                    }
                }
                if (into >= 20 && into < 38) {
                    onArc(f, ripple, aim.x, aim.z, 1.6f + (into - 20) * 0.45f, 0, TAU, 0.25f);
                }
                if (into == -12) f.sound("item.trident.riptide_3", aim.x, 2, aim.z, 3, 0.5f);
                if (into == 0) f.sound("entity.player.attack.sweep", aim.x, 2, aim.z, 3, 0.6f);
                if (into == 20) f.particle("SOUL", aim.x, 0.4f, aim.z, 40, 1.5f);
            }
        };
    }

    /** Three crescents, then two more down the gaps they left. */
    private Move soulWave() {
        return new Move("slash_shot_slashwave", 24, 74, 9) {
            private final float[] turns = {-0.52f, 0, 0.52f, -0.26f, 0.26f};

            private float distance(int i, int into) {
                int since = into - (i < 3 ? 0 : 15);
                float d = 1.5f + since * 0.52f;
                return since < 0 || d > 17 ? -1 : d;
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int i = 0; i < turns.length; i++) {
                    float d = distance(i, into);
                    if (d < 0) continue;
                    float a = aim.yaw + turns[i];
                    hits.add(new Hit.Sector(aim.x, aim.z, d - 0.45f, d + 0.45f, a - 0.15f, a + 0.15f, 0, 2.4f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < turns.length; i++) {
                    float d = distance(i, into);
                    if (d < 0) continue;
                    float a = aim.yaw + turns[i];
                    onArc(f, soulWaves[i], aim.x, aim.z, d, a - 0.15f, a + 0.15f, 0.9f);
                    if (into % 3 == 0) f.particle("SOUL_FIRE_FLAME", aim.x + sin(a) * d, 0.8f, aim.z + cos(a) * d, 6, 0.4f);
                }
                if (into == 0 || into == 15) f.sound("entity.blaze.shoot", aim.x, 2, aim.z, 3, 0.5f);
            }
        };
    }

    /** A gate opens where you stand, then one on each side: step back into the first. */
    private Move hellGate() {
        return new Move("hellgate", 28, 62, 8) {
            @Override
            void aim(Aim aim) {
                float sx = cos(aim.yaw) * 3.4f, sz = -sin(aim.yaw) * 3.4f;
                aim.spots = new float[][]{{aim.tx, aim.tz}, {aim.tx + sx, aim.tz + sz}, {aim.tx - sx, aim.tz - sz}};
            }

            private int opens(int i) {
                return i == 0 ? 0 : 16;
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int i = 0; i < 3; i++) {
                    int since = into - opens(i);
                    if (since >= 0 && since < 5) {
                        hits.add(new Hit.Circle(aim.spots[i][0], aim.spots[i][1], 2.4f * bulk(), 0, 3.5f));
                    }
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < 3; i++) {
                    float x = aim.spots[i][0], z = aim.spots[i][1];
                    int since = into - opens(i);
                    if (since < 10) on(f, gates[i], x, 0, z).rotY(into * 0.12f).scale(bulk());
                    if (since >= -2 && since < 9) {
                        float high = since < 0 ? 0.3f : since < 5 ? 1 : 1 - (since - 5) / 4f;
                        on(f, pillars[i], x, 0, z).scale(1, high, 1).rotY(since * 0.2f);
                    }
                    if (since == -14) f.sound("block.portal.trigger", x, 1, z, 1, 1.8f);
                    if (since == 0) {
                        f.sound("item.firecharge.use", x, 1, z, 3, 0.5f);
                        f.particle("FLAME", x, 1.5f, z, 50, 1.4f);
                    }
                }
            }
        };
    }

    /** It leaps onto the spot you stood on, and the floor ripples out from the landing. */
    private Move leap() {
        return new Move("c_jump_slash_start", 18, 54, 12) {
            @Override
            float[] stand(Aim aim, int into) {
                if (into < -12) return new float[]{aim.x, 0, aim.z};
                float part = smooth((into + 12) / 12f);
                return new float[]{lerp(aim.x, aim.tx, part), sin(part * PI) * 5, lerp(aim.z, aim.tz, part)};
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 4) hits.add(new Hit.Circle(aim.tx, aim.tz, 3.2f * bulk(), 0, 3.5f));
                if (into >= 8 && into < 27) {
                    hits.add(new Hit.Ring(aim.tx, aim.tz, 3.4f + (into - 8) * 0.42f, 0.45f, 0, 0.55f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into < 4) on(f, mark, aim.tx, 0, aim.tz).rotY(aim.yaw).scale(bulk());
                if (into >= 8 && into < 27) {
                    onArc(f, ripple, aim.tx, aim.tz, 3.4f + (into - 8) * 0.42f, 0, TAU, 0.25f);
                }
                if (into == -12) f.sound("entity.breeze.jump", aim.x, 1, aim.z, 3, 0.5f);
                if (into == 0) {
                    f.sound("item.mace.smash_ground_heavy", aim.tx, 0.5f, aim.tz, 3, 0.6f);
                    f.particle("EXPLOSION", aim.tx, 0.8f, aim.tz, 6, 1.6f);
                }
            }
        };
    }
}
