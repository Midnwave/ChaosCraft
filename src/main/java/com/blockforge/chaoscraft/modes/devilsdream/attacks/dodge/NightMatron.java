package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Night Matron (mf_fallen_nun). A censer swung at head height and a rosary that rolls out underfoot,
 * two volleys of vigil candles, a veil you must not look at, and a lunge of penance with iron behind it.
 */
final class NightMatron extends DreamBoss {
    private Bone censer, veil;
    private Bone chain;
    private Bone[] beads;
    private final Bone[] candles = new Bone[11];
    private final Bone[] drops = new Bone[6];
    private final Bone[] blots = new Bone[6];
    private final Bone[] nails = new Bone[24];
    private final Bone[] pews = new Bone[8];

    @Override
    public String model() {
        return "mf_fallen_nun";
    }

    @Override
    protected int deathTicks() {
        return 66;
    }

    @Override
    protected float figureScale() {
        return 1.2f;
    }

    @Override
    protected String words() {
        return "Heed the Matron";
    }

    @Override
    protected List<Move> moves() {
        censer = bone();
        Dream.orb(censer, "gold_block", 0, 0, 0, 0.55f);
        Dream.ring(censer, "netherite_block", 0.62f, 10, 0.14f, 0.14f, 0);
        Dream.box(censer, "gold_block", 0, 0.75f, 0, 0.18f, 0.4f, 0.18f);
        Dream.box(censer, "shroomlight", 0, 0, -0.56f, 0.3f, 0.3f, 0.06f);
        chain = bar("iron_block", 0.14f, 0.14f);
        beads = bones(28);
        for (int i = 0; i < beads.length; i++) {
            Dream.orb(beads[i], i % 7 == 0 ? "gold_block" : "blackstone", 0, 0.05f, 0, 0.24f);
        }
        for (int i = 0; i < candles.length; i++) {
            candles[i] = bone();
            Dream.box(candles[i], "smooth_quartz", 0, 0, 0, 0.36f, 1.1f, 0.36f);
            Dream.box(candles[i], "bone_block", 0.2f, 0.35f, 0, 0.14f, 0.4f, 0.14f);
            Dream.box(candles[i], "orange_stained_glass", 0, 0.82f, 0, 0.34f, 0.5f, 0.34f);
            Dream.box(candles[i], "shroomlight", 0, 0.75f, 0, 0.16f, 0.26f, 0.16f);
        }
        veil = bone();
        for (int i = -3; i <= 3; i++) {
            Dream.box(veil, i % 2 == 0 ? "black_wool" : "black_concrete", i * 0.55f, -Math.abs(i) * 0.1f, 0, 0.56f,
                    3.4f - Math.abs(i) * 0.2f, 0.12f);
        }
        for (int x = -1; x <= 1; x += 2) Dream.box(veil, "redstone_block", x * 0.5f, 0.6f, -0.1f, 0.4f, 0.16f, 0.06f);
        for (int i = 0; i < drops.length; i++) {
            drops[i] = bone();
            Dream.orb(drops[i], "black_concrete", 0, 0.4f, 0, 0.45f);
            Dream.box(drops[i], "black_stained_glass", 0, 1.2f, 0, 0.3f, 0.9f, 0.3f);
            blots[i] = bone();
            Dream.disc(blots[i], "black_concrete", 1.5f, 0.07f, 0.04f, 4);
        }
        for (int i = 0; i < nails.length; i++) {
            nails[i] = bone();
            nails[i].add(Dream.part("iron_block", 0, 1.1f, 0, 0.3f, 2.2f, 0.3f).rotY(PI / 4));
            Dream.box(nails[i], "netherite_block", 0, 2.35f, 0, 0.7f, 0.2f, 0.7f);
            Dream.box(nails[i], "redstone_block", 0, 0.1f, 0, 0.5f, 0.12f, 0.5f);
        }
        for (int i = 0; i < pews.length; i++) {
            pews[i] = bone();
            Dream.box(pews[i], "dark_oak_planks", 0, 0.5f, 0, 2.6f, 0.2f, 0.8f);
            Dream.box(pews[i], "dark_oak_planks", 0, 1.1f, 0.35f, 2.6f, 1.0f, 0.15f);
            Dream.box(pews[i], "dark_oak_log", -1.25f, 0.55f, 0, 0.18f, 1.1f, 0.9f);
            Dream.box(pews[i], "dark_oak_log", 1.25f, 0.55f, 0, 0.18f, 1.1f, 0.9f);
        }
        return List.of(censerSweep(), vigil(), theVeil(), penance());
    }

    @Override
    protected void scenery(int t, Frame f) {
        float rise = smooth(t / 36f);
        for (int i = 0; i < pews.length; i++) {
            float a = TAU * i / pews.length + 0.4f;
            on(f, pews[i], sin(a) * (YARD + 1.3f), -2 * (1 - rise), cos(a) * (YARD + 1.3f)).rotY(a);
        }
    }

    /** The censer comes round at head height; then her rosary rolls out along the floor. */
    private Move censerSweep() {
        return new Move("attack", 26, 72, 4) {
            private static final float LONG = 7.5f;

            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
            }

            private float angle(Aim aim, int into) {
                return aim.yaw + (aim.way ? 1 : -1) * (-2.2f + 0.4f * into);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into <= 11) {
                    float a = angle(aim, into);
                    hits.add(new Hit.Sector(aim.x, aim.z, 0.4f, LONG, a - 0.34f, a + 0.34f, 1.65f, 2.5f));
                }
                if (into >= 22 && into < 42) {
                    hits.add(new Hit.Ring(aim.x, aim.z, 1.4f + (into - 22) * 0.45f, 0.45f, 0, 0.55f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into >= -16 && into <= 13) {
                    float a = angle(aim, Math.max(0, Math.min(11, into)));
                    float x = aim.x + sin(a) * (LONG - 0.8f), z = aim.z + cos(a) * (LONG - 0.8f);
                    onSpan(f, chain, aim.x, aim.z, x, z, 2.1f);
                    on(f, censer, x, 2.1f, z).rotY(a);
                    if (into % 2 == 0) f.particle("CAMPFIRE_COSY_SMOKE", x, 2.2f, z, 3, 0.3f);
                }
                if (into >= 22 && into < 42) {
                    float r = 1.4f + (into - 22) * 0.45f;
                    for (int i = 0; i < beads.length; i++) {
                        float a = TAU * i / beads.length;
                        on(f, beads[i], aim.x + sin(a) * r, 0.2f, aim.z + cos(a) * r);
                    }
                }
                if (into == -16) f.sound("block.chain.place", aim.x, 2, aim.z, 4, 0.5f);
                if (into == 0) f.sound("entity.player.attack.sweep", aim.x, 2, aim.z, 4, 0.5f);
                if (into == 22) f.sound("block.bone_block.break", aim.x, 0.5f, aim.z, 4, 0.5f);
            }
        };
    }

    /** Vigil candles fly in a fan of five, then in the six gaps. */
    private Move vigil() {
        return new Move("range_attack", 30, 78, 9) {
            private float angle(Aim aim, int i) {
                return aim.yaw + (i < 5 ? (i - 2) * 0.4f : (i - 7.5f) * 0.4f);
            }

            private float distance(int i, int into) {
                int since = into - (i < 5 ? 0 : 16);
                float d = 1.2f + since * 0.5f;
                return since < 0 || d > 17 ? -1 : d;
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int i = 0; i < candles.length; i++) {
                    float d = distance(i, into);
                    if (d < 0) continue;
                    float a = angle(aim, i);
                    hits.add(new Hit.Circle(aim.x + sin(a) * d, aim.z + cos(a) * d, 0.45f, 0, 2.4f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < candles.length; i++) {
                    float a = angle(aim, i);
                    float d = distance(i, into);
                    boolean first = i < 5;
                    // The first five hang lit in the air before they fly
                    if (d < 0 && !(first && into < 0 && into > -24)) continue;
                    float at = d < 0 ? 1.2f : d;
                    on(f, candles[i], aim.x + sin(a) * at, 1.1f, aim.z + cos(a) * at).rotY(a).rotX(d < 0 ? 0 : 0.35f);
                    if (into % 3 == 0 && d > 0) f.particle("SMALL_FLAME", aim.x + sin(a) * d, 1.6f, aim.z + cos(a) * d, 2, 0.2f);
                }
                if (into == -24) f.sound("item.flintandsteel.use", aim.x, 2, aim.z, 4, 0.5f);
                if (into == 0 || into == 16) f.sound("entity.blaze.shoot", aim.x, 2, aim.z, 4, 0.6f);
            }
        };
    }

    /** She draws her veil: do not look at her while her ink falls on you. */
    private Move theVeil() {
        return new Move("idle", 30, 72, 9) {
            private final int[] at = {4, 14, 14, 14, 14, 26};

            @Override
            void aim(Aim aim) {
                aim.spots = new float[6][];
                aim.spots[0] = new float[]{aim.tx, aim.tz};
                float turn = roll(0, PI / 2);
                for (int i = 0; i < 4; i++) {
                    float a = turn + PI / 2 * i;
                    aim.spots[1 + i] = new float[]{aim.tx + sin(a) * 3.1f, aim.tz + cos(a) * 3.1f};
                }
                aim.spots[5] = new float[]{aim.tx, aim.tz};
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 30) hits.add(new Hit.Stare(aim.x, aim.z, 0, 0, YARD + 2));
                for (int i = 0; i < drops.length; i++) {
                    int since = into - at[i];
                    if (since >= 0 && since < 4) {
                        hits.add(new Hit.Circle(aim.spots[i][0], aim.spots[i][1], 1.5f * bulk(), 0, 3));
                    }
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into > -22 && into < 34) {
                    float fall = into < 0 ? smooth((into + 22) / 18f) : into < 30 ? 1 : 1 - (into - 30) / 4f;
                    on(f, veil, aim.x + sin(aim.yaw) * 1.2f, 6.6f - 3.4f * fall, aim.z + cos(aim.yaw) * 1.2f)
                            .rotY(aim.yaw + PI);
                }
                for (int i = 0; i < drops.length; i++) {
                    int since = into - at[i];
                    float x = aim.spots[i][0], z = aim.spots[i][1];
                    if (since >= -14 && since < 0) on(f, drops[i], x, -since * 0.6f, z);
                    if (since >= 0 && since < 10) {
                        float grow = since < 6 ? 1 : 1 - (since - 6) / 5f;
                        on(f, blots[i], x, 0, z).scale(grow * bulk(), 1, grow * bulk());
                    }
                    if (since == 0) f.sound("block.slime_block.break", x, 0.4f, z, 3, 0.5f);
                }
                if (into == -22) {
                    f.sound("entity.elder_guardian.curse", aim.x, 4, aim.z, 1.5f, 1.3f);
                    f.notice("The veil: do not look at her", 0xE03030);
                }
                if (into >= 0 && into < 30 && into % 4 == 0) f.particle("WITCH", aim.x, 4, aim.z, 12, 0.8f);
            }
        };
    }

    /** A lunge down the middle, then iron on both sides of her path: step out, then back in. */
    private Move penance() {
        return new Move("stab", 60, 94, 9) {
            private static final float WIDE = 2.4f, BESIDE = 2.8f;

            private float[] end(Aim aim) {
                float[] to = aim.ahead(11, 0);
                return within(to[0], to[1], 9);
            }

            @Override
            float[] stand(Aim aim, int into) {
                if (into < -2) return new float[]{aim.x, 0, aim.z};
                float part = smooth((into + 2) / 6f);
                float[] to = end(aim);
                return new float[]{lerp(aim.x, to[0], part), 0, lerp(aim.z, to[1], part)};
            }

            private Hit lane(Aim aim, float side) {
                float[] a = aim.ahead(0.5f, side), b = aim.ahead(18, side);
                return new Hit.Lane(a[0], a[1], b[0], b[1], WIDE, 0, 2.7f);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 4) hits.add(lane(aim, 0));
                if (into >= 20 && into < 25) {
                    hits.add(lane(aim, BESIDE));
                    hits.add(lane(aim, -BESIDE));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < nails.length; i++) {
                    int row = i % 3;
                    float side = row == 0 ? 0 : row == 1 ? BESIDE : -BESIDE;
                    int since = into - (row == 0 ? 0 : 20) - (i / 3) / 3;
                    float[] at = aim.ahead(2 + (i / 3) * 2.1f, side);
                    if (since < -5 || since >= 12) continue;
                    float up = since < 0 ? -1.9f : since < 6 ? 0 : -(since - 6) * 0.4f;
                    on(f, nails[i], at[0], up, at[1]).rotY(i);
                }
                if (into == -30) f.sound("entity.illusioner.cast_spell", aim.x, 3, aim.z, 4, 0.5f);
                if (into == 0) {
                    f.sound("item.trident.riptide_2", aim.x, 2, aim.z, 4, 0.6f);
                    f.sound("block.anvil.land", aim.x, 1, aim.z, 3, 0.6f);
                }
                if (into == 20) {
                    f.sound("block.anvil.land", aim.x, 1, aim.z, 3, 0.8f);
                    float[] mid = aim.ahead(8, 0);
                    f.particle("CRIT", mid[0], 0.5f, mid[1], 60, 4);
                }
            }
        };
    }
}
