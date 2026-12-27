package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * There you are, asleep, with something squatting on your chest. Knock it off and it hops to a
 * bedpost; keep after it until it lets you breathe. Its wings come at your head, its tail at your feet.
 */
final class OffYourChest extends Vigil {
    private static final float[][] PERCH = {{0, 0, 1.1f}, {-1.7f, 2.3f, 2.0f}, {1.7f, 2.3f, 2.0f},
            {-1.7f, -2.3f, 2.0f}, {1.7f, -2.3f, 2.0f}};

    private Bone bed, body, imp, wingA, wingB, tail;
    private float x, z, yaw;
    private int hits, beat, hop;
    private int struck, perch, last, hopped = -1000, attacks, move, moveAt = -1000;

    @Override
    protected void make() {
        hits = count("knocks") + (fear().worst() >= 2 ? 2 : 0);
        beat = timed(stage.option("beat-ticks"), 32);
        hop = count("hop-ticks");
        yaw = roll(0, TAU);
        float[] at = polar(yaw, 5.5f);
        x = at[0];
        z = at[1];

        bed = bone();
        Decor.bed(bed, "spruce_planks", "light_gray_wool", 3.2f, 4.6f);
        for (int i = 1; i < PERCH.length; i++) {
            box(bed, "spruce_planks", PERCH[i][0], 1.0f, PERCH[i][1], 0.24f, 2.0f, 0.24f);
            box(bed, "gold_block", PERCH[i][0], 2.05f, PERCH[i][1], 0.36f, 0.18f, 0.36f);
        }
        body = bone();
        Decor.person(body, "stripped_birch_wood", "white_wool", "light_blue_wool", 1.35f);
        imp = bone();
        box(imp, "red_nether_bricks", 0, 0.45f, 0, 0.8f, 0.8f, 0.6f);
        box(imp, "nether_wart_block", 0, 1.15f, -0.1f, 0.65f, 0.6f, 0.6f);
        box(imp, "shroomlight", -0.17f, 1.2f, -0.42f, 0.14f, 0.1f, 0.05f);
        box(imp, "shroomlight", 0.17f, 1.2f, -0.42f, 0.14f, 0.1f, 0.05f);
        for (int side = -1; side <= 1; side += 2) {
            beam(imp, "bone_block", side * 0.22f, 1.4f, -0.1f, side * 0.55f, 1.9f, 0, 0.14f);
            beam(imp, "red_nether_bricks", side * 0.3f, 0.35f, -0.2f, side * 0.6f, 0.0f, -0.55f, 0.2f);
        }
        wingA = bone();
        wingB = bone();
        for (int side = -1; side <= 1; side += 2) {
            Bone wing = side < 0 ? wingA : wingB;
            beam(wing, "black_concrete", 0, 0, 0, side * 1.1f, 0.7f, 0, 0.14f);
            box(wing, "black_wool", side * 0.6f, 0.0f, 0, 1.0f, 0.8f, 0.08f);
            box(wing, "black_wool", side * 1.05f, 0.35f, 0, 0.5f, 0.55f, 0.07f);
        }
        tail = bone();
        beam(tail, "red_nether_bricks", 0, 0, 0, 0.2f, -0.25f, 0.8f, 0.18f);
        beam(tail, "red_nether_bricks", 0.2f, -0.25f, 0.8f, -0.2f, -0.1f, 1.6f, 0.14f);
        box(tail, "redstone_block", -0.2f, -0.1f, 1.75f, 0.3f, 0.3f, 0.3f);
    }

    @Override
    protected int window() {
        return hits * 50 + 220;
    }

    @Override
    protected String task() {
        return "Knock the thing off your sleeping body";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    /** Where a perch is in the room: {x, height, z}. */
    private float[] place(int i) {
        float lx = PERCH[i][0];
        float lz = PERCH[i][1];
        return new float[]{x + lx * cos(yaw) + lz * sin(yaw), PERCH[i][2], z - lx * sin(yaw) + lz * cos(yaw)};
    }

    private boolean hopping(int t) {
        return t < hopped + hop;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (!hopping(t)) {
            float[] at = place(perch);
            f.target("imp", at[0], at[1] + 0.6f, at[2], 0.9f);
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % beat == 0) {
            move = attacks++ % 3;
            moveAt = t + lead();
            float[] from = place(perch);
            if (move < 2) {
                float low = move == 0 ? 0 : NECK;
                float high = move == 0 ? ANKLE : 2.3f;
                for (int k = 0; k < 34; k++) {
                    threats.addUnmarked(new Hit.Ring(from[0], from[2], 0.6f + k * 0.36f, 0.5f, low, high), t + lead() + k, 1);
                }
            } else {
                for (Actor actor : stage.actors) {
                    threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.3f * big(), 0, 2.4f), t + lead(), 5);
                }
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (struck >= hits || hopping(now)) return;
        struck++;
        hopped = now;
        last = perch;
        perch = (perch + 1 + stage.random.nextInt(PERCH.length - 1)) % PERCH.length;
        if (struck % 3 == 0) fear().sootheAll();
    }

    @Override
    protected boolean done() {
        return struck >= hits;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        float sunk = -3 * (1 - rise);
        put(f, bed, x, sunk, z).rotY(yaw);
        float breathe = sin(t * 0.09f) * 0.04f;
        float[] feet = {x - sin(yaw) * 1.45f, z - cos(yaw) * 1.45f};
        put(f, body, feet[0], sunk + 0.9f + breathe, feet[1]).rotY(yaw).rotX(PI / 2);
        float[] to = place(perch);
        float[] from = place(last);
        float share = smooth((t - hopped) / (float) hop);
        float ix = lerp(from[0], to[0], share);
        float iz = lerp(from[2], to[2], share);
        float iy = lerp(from[1], to[1], share) + (hopping(t) ? sin(share * PI) * 2 : 0);
        if (succeeded()) iy += (t - succeededAt()) * 0.3f;
        float face = (float) Math.atan2(stage.target.pos.x - ix, stage.target.pos.z - iz) + PI;
        float fatter = 1 + (hits - count("knocks")) * 0.12f;
        put(f, imp, ix, sunk + iy, iz).rotY(face).scale(fatter);
        boolean winding = playing(t) && t >= moveAt - lead() && t < moveAt + 10;
        float spread = winding && move == 1 ? 1.5f : 1.0f;
        float flap = winding && move == 1 ? sin(t * 1.3f) * 0.5f : sin(t * 0.2f) * 0.2f;
        put(f, wingA, ix - cos(face) * 0.3f, sunk + iy + 0.8f, iz + sin(face) * 0.3f).rotY(face).rotZ(-flap).scale(spread);
        put(f, wingB, ix + cos(face) * 0.3f, sunk + iy + 0.8f, iz - sin(face) * 0.3f).rotY(face).rotZ(flap).scale(spread);
        put(f, tail, ix + sin(face) * 0.3f, sunk + iy + 0.3f, iz + cos(face) * 0.3f).rotY(face)
                .rotX(winding && move == 0 ? -1.1 : 0).scale(winding && move == 0 ? 1.6f : 1);
        if (hopping(t) && t - hopped == 1) f.sound("entity.vex.hurt", ix, iy, iz, 3f, 0.6f);
        if (succeeded()) return;
        if (winding && t == moveAt - lead() && move < 2) {
            f.sound("entity.vex.charge", ix, iy, iz, 3f, move == 0 ? 0.6f : 1.6f);
        }
        if (winding && t < moveAt && move < 2 && t % 4 == 0) {
            f.dust(move == 0 ? 0xFF2020 : 0xF0F0FF, ix, iy + (move == 0 ? 0.1f : 1.8f), iz, 14, 0.4f, 1.7f);
        }
        if (playing(t)) {
            for (Hit hit : threats.at(t)) {
                if (!(hit instanceof Hit.Ring ring)) continue;
                boolean head = ring.yMin() > 1;
                int dots = Math.min(70, Math.round(ring.radius() * 7) + 6);
                for (int i = 0; i < dots; i++) {
                    float a = TAU * i / dots;
                    f.dust(head ? 0xF0F0FF : 0xFF2020, ring.x() + sin(a) * ring.radius(), head ? 1.8f : 0.25f,
                            ring.z() + cos(a) * ring.radius(), 1, 0.05f, 1.5f);
                }
            }
        }
        if (t % 40 == 0) f.sound("entity.warden.heartbeat", x, 1, z, 2f, 0.6f + 0.4f * struck / hits);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || hopping(t)) return Coach.NONE;
        float[] at = place(perch);
        return punch(me, at[0], at[2], "imp", "Knock it off");
    }
}
