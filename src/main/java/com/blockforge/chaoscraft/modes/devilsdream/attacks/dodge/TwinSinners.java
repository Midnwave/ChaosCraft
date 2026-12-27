package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The Twin Sinners (mf_fallen_twins). Blades to the sides and then fore and aft, a lunging devouring bite,
 * a skipping rope that goes round them, and the riddle of which sister may be looked at.
 */
final class TwinSinners extends DreamBoss {
    private final Bone[] cleavers = new Bone[2];
    private Bone jaw, white, red, rope, spot;
    private final Bone[] knots = new Bone[2];
    private Bone[] ripple;
    private final Bone[] mirrors = new Bone[8];

    @Override
    public String model() {
        return "mf_fallen_twins";
    }

    @Override
    protected int deathTicks() {
        return 60;
    }

    @Override
    protected float figureScale() {
        return 1.3f;
    }

    @Override
    protected String words() {
        return "Mind both sisters";
    }

    @Override
    protected List<Move> moves() {
        for (int i = 0; i < 2; i++) {
            cleavers[i] = bone();
            Dream.box(cleavers[i], "dark_oak_log", 0, 0, 1.6f, 0.35f, 0.35f, 2.4f);
            Dream.box(cleavers[i], "iron_block", 0, 0, 4.6f, 0.22f, 1.5f, 3.8f);
            Dream.box(cleavers[i], "netherite_block", 0, 0.8f, 4.6f, 0.3f, 0.2f, 3.8f);
            Dream.box(cleavers[i], "redstone_block", 0, -0.72f, 4.6f, 0.26f, 0.1f, 3.6f);
            knots[i] = bone();
            Dream.orb(knots[i], "crimson_hyphae", 0, 0, 0, 0.35f);
        }
        jaw = bone();
        Dream.box(jaw, "nether_wart_block", 0, 0.15f, 0, 2.7f, 0.3f, 1.8f);
        Dream.box(jaw, "nether_wart_block", 0, 2.45f, -0.3f, 2.7f, 0.5f, 1.8f);
        for (int i = -2; i <= 2; i++) {
            Dream.box(jaw, "bone_block", i * 0.55f, 0.65f, 0.7f, 0.26f, 0.7f, 0.26f);
            Dream.box(jaw, "bone_block", i * 0.55f, 1.85f, 0.5f, 0.26f, 0.7f, 0.26f);
        }
        for (int x = -1; x <= 1; x += 2) Dream.box(jaw, "shroomlight", x * 0.8f, 2.8f, 0.4f, 0.4f, 0.3f, 0.3f);
        white = bone();
        Dream.mask(white, "smooth_quartz", "light_blue_concrete", 2.0f);
        red = bone();
        Dream.mask(red, "red_concrete", "black_concrete", 2.0f);
        rope = bar("crimson_hyphae", 0.3f, 0.3f);
        spot = bone();
        Dream.ring(spot, "red_concrete", 1.9f, 18, 0.18f, 0.06f, 0.09f);
        ripple = wave(28, "red_stained_glass", "bone_block", 0.35f, 0.4f);
        for (int i = 0; i < mirrors.length; i++) {
            mirrors[i] = bone();
            Dream.box(mirrors[i], "gold_block", 0, 2, 0, 2.0f, 4.0f, 0.25f);
            Dream.box(mirrors[i], i % 2 == 0 ? "light_gray_concrete" : "gray_concrete", 0, 2, -0.16f, 1.6f, 3.6f, 0.1f);
            Dream.box(mirrors[i], "gold_block", 0, 4.25f, 0, 1.0f, 0.5f, 0.3f);
        }
        return List.of(pairedBlades(), devour(), skippingSong(), whichSister());
    }

    @Override
    protected void scenery(int t, Frame f) {
        float rise = smooth(t / 36f);
        for (int i = 0; i < mirrors.length; i++) {
            float a = TAU * i / mirrors.length;
            on(f, mirrors[i], sin(a) * (YARD + 1.4f), -5 * (1 - rise), cos(a) * (YARD + 1.4f)).rotY(a);
        }
    }

    /** One sister cuts to each side, then together fore and aft. */
    private Move pairedBlades() {
        return new Move("attack", 20, 54, 3.5f) {
            private static final float LONG = 7.5f;

            private Hit cut(Aim aim, float turn, float half) {
                float a = aim.yaw + turn;
                return new Hit.Sector(aim.x, aim.z, 0.4f, LONG, a - half, a + half, 0, 2.6f);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 4) {
                    hits.add(cut(aim, PI / 2, 1.1f));
                    hits.add(cut(aim, -PI / 2, 1.1f));
                }
                if (into >= 20 && into < 24) {
                    hits.add(cut(aim, 0, 0.62f));
                    hits.add(cut(aim, PI, 0.62f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                int which = into < 8 ? 0 : 1;
                int since = into - which * 20;
                // Raised, then brought down flat across its part of the floor
                float drop = since < -5 ? -1.1f : since < 0 ? -1.1f * (-since / 5f) : 0;
                for (int i = 0; i < 2; i++) {
                    float turn = which == 0 ? (i == 0 ? PI / 2 : -PI / 2) : i * PI;
                    on(f, cleavers[i], aim.x, 1.2f, aim.z).rotY(aim.yaw + turn).rotX(drop);
                    if (since == 0) {
                        float a = aim.yaw + turn;
                        f.particle("SWEEP_ATTACK", aim.x + sin(a) * 4, 0.8f, aim.z + cos(a) * 4, 14, 2);
                    }
                }
                if (since == 0) f.sound("entity.player.attack.sweep", aim.x, 1, aim.z, 4, 0.5f);
                if (since == 0) f.sound("block.anvil.land", aim.x, 1, aim.z, 2, 1.2f);
            }
        };
    }

    /** They lunge as one mouth, and the bite shakes the floor where it ends. */
    private Move devour() {
        return new Move("devour", 40, 74, 10) {
            private float[] end(Aim aim) {
                float[] to = aim.ahead(12, 0);
                return within(to[0], to[1], 8.5f);
            }

            @Override
            float[] stand(Aim aim, int into) {
                if (into < 0) return new float[]{aim.x, 0, aim.z};
                float part = smooth(into / 10f);
                float[] to = end(aim);
                return new float[]{lerp(aim.x, to[0], part), 0, lerp(aim.z, to[1], part)};
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 5) {
                    float[] far = aim.ahead(17, 0);
                    hits.add(new Hit.Lane(aim.x, aim.z, far[0], far[1], 2.8f, 0, 3));
                }
                if (into >= 12 && into < 32) {
                    float[] to = end(aim);
                    hits.add(new Hit.Ring(to[0], to[1], 2 + (into - 12) * 0.44f, 0.45f, 0, 0.55f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into < 8) {
                    float d = into < 0 ? 1.8f : 1.8f + into * 2.2f;
                    float[] at = aim.ahead(d, 0);
                    on(f, jaw, at[0], 0, at[1]).rotY(aim.yaw).scale(into > 5 ? 1 - (into - 5) * 0.3f : 1);
                    if (into > 0) f.particle("LARGE_SMOKE", at[0], 1, at[1], 14, 1);
                }
                if (into >= 12 && into < 32) {
                    float[] to = end(aim);
                    onArc(f, ripple, to[0], to[1], 2 + (into - 12) * 0.44f, 0, TAU, 0.22f);
                }
                if (into == -26) f.sound("entity.ravager.roar", aim.x, 3, aim.z, 3, 0.6f);
                if (into == 0) f.sound("entity.evoker_fangs.attack", aim.x, 1, aim.z, 4, 0.5f);
                if (into == 12) f.sound("entity.generic.explode", aim.x, 1, aim.z, 2, 0.8f);
            }
        };
    }

    /** A rope swung round the pair of them: skip it every time it comes by. */
    private Move skippingSong() {
        return new Move("walk", 26, 100, 5) {
            private static final float LONG = 10;

            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
            }

            private float angle(Aim aim, int into) {
                return aim.yaw + PI / 2 + (aim.way ? 1 : -1) * 0.11f * into;
            }

            private Hit half(Aim aim, float a) {
                return new Hit.Lane(aim.x + sin(a) * 1.9f, aim.z + cos(a) * 1.9f, aim.x + sin(a) * LONG,
                        aim.z + cos(a) * LONG, 0.35f, 0, 0.55f);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into < 0 || into >= 70) return;
                hits.add(new Hit.Circle(aim.x, aim.z, 1.6f, 0, 3));
                hits.add(half(aim, angle(aim, into)));
                hits.add(half(aim, angle(aim, into) + PI));
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into < -20 || into >= 72) return;
                float a = angle(aim, Math.max(0, into));
                float dx = sin(a) * LONG, dz = cos(a) * LONG;
                onSpan(f, rope, aim.x - dx, aim.z - dz, aim.x + dx, aim.z + dz, 0.25f);
                on(f, knots[0], aim.x + dx, 0.3f, aim.z + dz);
                on(f, knots[1], aim.x - dx, 0.3f, aim.z - dz);
                if (into >= 0 && into % 14 == 0) {
                    f.sound("block.note_block.chime", aim.x, 2, aim.z, 3, into % 28 == 0 ? 0.8f : 1.2f);
                }
                if (into == -20) f.notice("Skip the rope", 0xFF8090);
            }
        };
    }

    /** One sister speaks: the white one must be watched, the red one must not. Her verdicts fall meanwhile. */
    private Move whichSister() {
        return new Move("idle", 36, 76, 8) {
            private final int[] at = {6, 18, 30};

            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
                float side = stage.random.nextBoolean() ? 7 : -7;
                float[] a = {aim.tx + cos(aim.yaw) * side, aim.tz - sin(aim.yaw) * side};
                float[] b = {aim.tx - cos(aim.yaw) * side, aim.tz + sin(aim.yaw) * side};
                float turn = roll(0, TAU);
                aim.spots = new float[][]{a, b, {aim.tx, aim.tz},
                        {aim.tx + sin(turn) * 3, aim.tz + cos(turn) * 3},
                        {aim.tx - sin(turn) * 3, aim.tz - cos(turn) * 3}};
            }

            private List<float[]> struck(Aim aim, int wave) {
                List<float[]> spots = new ArrayList<>();
                if (wave == 1) {
                    spots.add(aim.spots[3]);
                    spots.add(aim.spots[4]);
                } else {
                    spots.add(aim.spots[2]);
                }
                return spots;
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 34) {
                    float[] speaker = aim.spots[0];
                    hits.add(aim.way ? new Hit.Unseen(speaker[0], speaker[1], 0, 0, YARD + 2)
                            : new Hit.Stare(speaker[0], speaker[1], 0, 0, YARD + 2));
                }
                for (int w = 0; w < at.length; w++) {
                    int since = into - at[w];
                    if (since < 0 || since >= 4) continue;
                    for (float[] s : struck(aim, w)) hits.add(new Hit.Circle(s[0], s[1], 1.8f * bulk(), 0, 3));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                float[] speaker = aim.spots[0], other = aim.spots[1];
                float bob = sin(into * 0.2f) * 0.2f;
                if (into < 36) {
                    // The speaker wears the colour of her rule; the other sister hangs silent and small
                    Bone talking = aim.way ? white : red, quiet = aim.way ? red : white;
                    on(f, talking, speaker[0], 3.6f + bob, speaker[1])
                            .rotY((float) Math.atan2(speaker[0] - aim.tx, speaker[1] - aim.tz));
                    on(f, quiet, other[0], 2.2f - bob, other[1])
                            .rotY((float) Math.atan2(other[0] - aim.tx, other[1] - aim.tz)).scale(0.5f);
                    if (into % 4 == 0 && into > -20) {
                        f.dust(aim.way ? 0x9FD8FF : 0xFF2020, speaker[0], 3.6f, speaker[1], 10, 1.2f, 1.8f);
                    }
                }
                for (int w = 0; w < at.length; w++) {
                    int since = into - at[w];
                    for (float[] s : struck(aim, w)) {
                        if (since > -16 && since < 0) on(f, spot, s[0], 0, s[1]).scale(bulk(), 1, bulk());
                        if (since == 0) {
                            f.sound("item.mace.smash_ground", s[0], 0.5f, s[1], 3, 0.7f);
                            f.particle("SOUL", s[0], 0.6f, s[1], 30, 1.3f);
                        }
                    }
                }
                if (into == -24) {
                    f.sound("entity.allay.ambient_without_item", speaker[0], 4, speaker[1], 4, 0.5f);
                    f.notice(aim.way ? "The white sister speaks: keep your eyes on her"
                            : "The red sister speaks: do not look at her", aim.way ? 0x9FD8FF : 0xFF4040);
                }
            }
        };
    }
}
