package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Masked Host (mf_fallen_devil) of a dinner that never ends. A cane low and then high, a maw in front
 * and then to the sides, a mask that circles and must not be met, and curtains with one way through.
 */
final class MaskedHost extends DreamBoss {
    private static final float WALL = 12;

    private Bone cane, bigMask;
    private final Bone[] fangs = new Bone[18];
    private final Bone[] petals = new Bone[3];
    private final Bone[] rings = new Bone[3];
    private final Bone[] drapes = new Bone[4];
    private final Bone[] valances = new Bone[4];
    private final Bone[] candelabra = new Bone[6];

    @Override
    public String model() {
        return "mf_fallen_devil";
    }

    @Override
    protected int deathTicks() {
        return 70;
    }

    @Override
    protected float figureScale() {
        return 0.9f;
    }

    @Override
    protected String words() {
        return "Dance for the Host";
    }

    @Override
    protected List<Move> moves() {
        cane = bone();
        Dream.box(cane, "black_concrete", 0, 0, 3.8f, 0.3f, 0.3f, 7.2f);
        Dream.orb(cane, "gold_block", 0, 0, 7.5f, 0.45f);
        Dream.box(cane, "gold_block", 0, 0, 0.6f, 0.4f, 0.4f, 0.5f);
        for (int i = 0; i < fangs.length; i++) {
            fangs[i] = bone();
            Dream.box(fangs[i], "nether_wart_block", 0, 0.2f, 0, 0.9f, 0.4f, 0.9f);
            fangs[i].add(Dream.part("bone_block", 0, 1.0f, 0, 0.45f, 1.3f, 0.45f).rotY(PI / 4));
            Dream.box(fangs[i], "bone_block", 0, 1.9f, 0, 0.22f, 0.6f, 0.22f);
        }
        bigMask = bone();
        Dream.mask(bigMask, "bone_block", "red_concrete", 1.9f);
        Dream.box(bigMask, "crimson_planks", -2.0f, 2.4f, 0.1f, 0.6f, 1.6f, 0.4f);
        Dream.box(bigMask, "crimson_planks", 2.0f, 2.4f, 0.1f, 0.6f, 1.6f, 0.4f);
        for (int i = 0; i < 3; i++) {
            petals[i] = bone();
            Dream.mask(petals[i], "smooth_quartz", "black_concrete", 0.9f);
            rings[i] = bone();
            Dream.ring(rings[i], "red_concrete", 2.0f, 18, 0.18f, 0.06f, 0.09f);
        }
        for (int i = 0; i < drapes.length; i++) {
            drapes[i] = bone();
            // Folds of cloth, built one block wide and stretched to the width each piece needs
            for (int k = 0; k < 8; k++) {
                Dream.box(drapes[i], k % 2 == 0 ? "red_wool" : "red_concrete", -0.4375f + k * 0.125f, 1.35f,
                        k % 2 == 0 ? 0.08f : -0.08f, 0.126f, 2.7f, 0.45f);
            }
            valances[i] = bone();
            Dream.box(valances[i], "gold_block", 0, 2.85f, 0, 1, 0.22f, 0.55f);
        }
        for (int i = 0; i < candelabra.length; i++) {
            candelabra[i] = bone();
            Dream.box(candelabra[i], "gold_block", 0, 1.4f, 0, 0.3f, 2.8f, 0.3f);
            Dream.box(candelabra[i], "gold_block", 0, 2.4f, 0, 1.8f, 0.18f, 0.18f);
            for (int k = -1; k <= 1; k++) {
                Dream.box(candelabra[i], "smooth_quartz", k * 0.8f, 2.85f, 0, 0.2f, 0.7f, 0.2f);
                Dream.box(candelabra[i], "shroomlight", k * 0.8f, 3.35f, 0, 0.14f, 0.24f, 0.14f);
            }
        }
        return List.of(caneWaltz(), dinner(), masquerade(), curtainCall());
    }

    @Override
    protected void scenery(int t, Frame f) {
        float rise = smooth(t / 36f);
        for (int i = 0; i < candelabra.length; i++) {
            float a = TAU * i / candelabra.length;
            on(f, candelabra[i], sin(a) * (YARD + 1.2f), -4 * (1 - rise), cos(a) * (YARD + 1.2f)).rotY(a);
        }
    }

    /** The cane trips your ankles, then comes back for your head. */
    private Move caneWaltz() {
        return new Move("attack", 14, 52, 4) {
            private static final float LONG = 7.8f;

            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
            }

            private float angle(Aim aim, int into) {
                float along = into < 14 ? -2.0f + 0.45f * into : 2.0f - 0.45f * (into - 22);
                return aim.yaw + (aim.way ? 1 : -1) * Math.max(-2.0f, Math.min(2.0f, along));
            }

            private Hit slice(Aim aim, int into, float yMin, float yMax) {
                float a = angle(aim, into);
                return new Hit.Sector(aim.x, aim.z, 0.4f, LONG, a - 0.34f, a + 0.34f, yMin, yMax);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into <= 9) hits.add(slice(aim, into, 0, 0.55f));
                if (into >= 22 && into <= 31) hits.add(slice(aim, into, 1.65f, 2.5f));
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into < -12 || into > 34) return;
                float a = angle(aim, Math.max(0, Math.min(31, into)));
                float y = into <= 10 ? 0.28f : into < 20 ? 0.28f + 1.72f * (into - 10) / 10f : 2.0f;
                on(f, cane, aim.x, y, aim.z).rotY(a);
                if (into == 0 || into == 22) f.sound("entity.player.attack.sweep", aim.x, 1, aim.z, 4, 0.6f);
                if (into == 10) f.sound("entity.evoker.prepare_attack", aim.x, 2, aim.z, 3, 1.5f);
            }
        };
    }

    /** A mouth opens before the Host; a moment later, one on either side. */
    private Move dinner() {
        return new Move("eat", 20, 60, 6) {
            private Hit cone(Aim aim, float turn, float half, float length) {
                float a = aim.yaw + turn;
                return new Hit.Sector(aim.x, aim.z, 0.8f, length, a - half, a + half, 0, 2.8f);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 5) hits.add(cone(aim, 0, 0.55f, 9.5f));
                // The side bites are narrower and shorter, so there is time to get out from the middle of one
                if (into >= 24 && into < 29) {
                    hits.add(cone(aim, 1.5f, 0.6f, 8.5f));
                    hits.add(cone(aim, -1.5f, 0.6f, 8.5f));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < fangs.length; i++) {
                    int part = i / 6;
                    float turn = part == 0 ? 0 : part == 1 ? 1.5f : -1.5f;
                    int since = into - (part == 0 ? 0 : 24);
                    float a = aim.yaw + turn + (i % 2 == 0 ? -1 : 1) * (part == 0 ? 0.38f : 0.42f);
                    float r = 2.4f + (i % 6 / 2) * (part == 0 ? 3.0f : 2.6f);
                    if (since < -14 || since >= 10) continue;
                    // Gums show first, then the teeth burst up and lean inward
                    float up = since < 0 ? -1.9f : since < 5 ? 0 : -(since - 5) * 0.4f;
                    on(f, fangs[i], aim.x + sin(a) * r, up, aim.z + cos(a) * r)
                            .rotY(aim.yaw + turn).rotZ(since >= 0 ? (i % 2 == 0 ? -0.3f : 0.3f) : 0);
                }
                if (into == -18) f.sound("entity.warden.sniff", aim.x, 3, aim.z, 4, 0.5f);
                if (into == 0 || into == 24) {
                    f.sound("entity.evoker_fangs.attack", aim.x, 1, aim.z, 4, 0.5f);
                    f.sound("entity.generic.eat", aim.x, 2, aim.z, 4, 0.5f);
                }
            }
        };
    }

    /** A great mask circles the room: never meet its eyes while smaller ones crash down about you. */
    private Move masquerade() {
        return new Move("mask", 20, 84, 9) {
            private static final float FAR = 9.5f;

            @Override
            void aim(Aim aim) {
                aim.way = stage.random.nextBoolean();
                float turn = roll(0, TAU);
                aim.spots = new float[][]{{aim.tx, aim.tz},
                        {aim.tx + sin(turn) * 3, aim.tz + cos(turn) * 3},
                        {aim.tx - sin(turn) * 3, aim.tz - cos(turn) * 3}};
            }

            private float[] orbit(Aim aim, int into) {
                float a = aim.yaw + PI + (aim.way ? 1 : -1) * 0.045f * into;
                return new float[]{sin(a) * FAR, cos(a) * FAR};
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                if (into >= 0 && into < 48) {
                    float[] at = orbit(aim, into);
                    hits.add(new Hit.Stare(at[0], at[1], 0, 0, YARD + 2));
                }
                for (int i = 0; i < 3; i++) {
                    int since = into - 14 - i * 14;
                    if (since >= 0 && since < 4) {
                        hits.add(new Hit.Circle(aim.spots[i][0], aim.spots[i][1], 2.0f * bulk(), 0, 3));
                    }
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                if (into >= -18 && into < 52) {
                    float[] at = orbit(aim, Math.max(0, into));
                    float grow = into < 0 ? (into + 18) / 18f : into < 48 ? 1 : 1 - (into - 48) / 4f;
                    on(f, bigMask, at[0], 3.4f + sin(into * 0.15f) * 0.3f, at[1])
                            .rotY((float) Math.atan2(at[0], at[1])).scale(Math.max(0.05f, grow));
                    if (into % 4 == 0) f.dust(0xC01020, at[0], 3.4f, at[1], 10, 1.4f, 2);
                }
                for (int i = 0; i < 3; i++) {
                    int since = into - 14 - i * 14;
                    float x = aim.spots[i][0], z = aim.spots[i][1];
                    if (since > -20 && since < 0) on(f, rings[i], x, 0, z).scale(bulk(), 1, bulk());
                    if (since >= -12 && since < 8) {
                        float high = since < 0 ? -since * 0.7f : 0;
                        on(f, petals[i], x, 0.9f + high, z).rotY(i).rotX(since < 0 ? since * 0.25f : -PI / 2);
                    }
                    if (since == 0) {
                        f.sound("block.glass.break", x, 0.5f, z, 3, 0.6f);
                        f.particle("CRIT", x, 0.4f, z, 26, 1.4f);
                    }
                }
                if (into == -18) {
                    f.sound("entity.vex.charge", aim.x, 4, aim.z, 4, 0.5f);
                    f.notice("Turn your back on the circling mask", 0xE03040);
                }
            }
        };
    }

    /** Two curtains sweep across the room, each with its parting in a different place. */
    private Move curtainCall() {
        return new Move("mask", 20, 78, 10) {
            private static final float GAP = 1.2f;

            @Override
            void aim(Aim aim) {
                // Both partings are on the side toward the middle of the room, never out past the rail
                float side = -aim.x * cos(aim.yaw) + aim.z * sin(aim.yaw) >= 0 ? 1 : -1;
                aim.spots = new float[][]{{side * roll(2.6f, 3.2f)}, {side * roll(0, 0.5f)}};
            }

            private float distance(int curtain, int into) {
                int since = into - curtain * 22;
                float d = 1.5f + since * 0.36f;
                return since < 0 || d > 18 ? -1 : d;
            }

            private Hit piece(Aim aim, float d, float from, float to) {
                float[] at = aim.ahead(d, (from + to) / 2);
                return new Hit.Rect(at[0], at[1], (to - from) / 2, 0.45f, aim.yaw, 0, 2.7f);
            }

            @Override
            void hits(Aim aim, int into, List<Hit> hits) {
                for (int i = 0; i < 2; i++) {
                    float d = distance(i, into);
                    if (d < 0) continue;
                    float gap = aim.spots[i][0];
                    hits.add(piece(aim, d, -WALL, gap - GAP));
                    hits.add(piece(aim, d, gap + GAP, WALL));
                }
            }

            @Override
            void show(Aim aim, int into, Frame f) {
                for (int i = 0; i < 2; i++) {
                    float d = distance(i, into);
                    float gap = aim.spots[i][0];
                    // The first curtain hangs ready, so its parting can be read
                    if (d < 0) {
                        if (i > 0 || into >= 0) continue;
                        d = 1.5f;
                    }
                    for (int side = 0; side < 2; side++) {
                        float from = side == 0 ? -WALL : gap + GAP;
                        float to = side == 0 ? gap - GAP : WALL;
                        float[] at = aim.ahead(d, (from + to) / 2);
                        on(f, drapes[i * 2 + side], at[0], 0, at[1]).rotY(aim.yaw).scale(to - from, 1, 1);
                        on(f, valances[i * 2 + side], at[0], 0, at[1]).rotY(aim.yaw).scale(to - from, 1, 1);
                    }
                    float[] mid = aim.ahead(d, gap);
                    f.particle("END_ROD", mid[0], 0.3f, mid[1], 2, 0.3f);
                }
                if (into == -24) {
                    f.sound("item.elytra.flying", aim.x, 3, aim.z, 2, 0.5f);
                    f.notice("Curtain call: find the parting", 0xFF5050);
                }
                if (into == 0 || into == 22) f.sound("entity.ender_dragon.flap", aim.x, 2, aim.z, 4, 0.5f);
            }
        };
    }
}
