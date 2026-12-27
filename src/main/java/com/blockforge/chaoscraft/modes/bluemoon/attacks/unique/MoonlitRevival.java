package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Someone has floated clean out of themselves. Gather up the soul and walk it home along the moonbeam:
 * the beam only travels while the bearer is inside it, and a soul left out of the light drifts back.
 */
final class MoonlitRevival extends MoonJob {
    private static final float BEAM = 2.2f;
    private static final float SWEEP = 0.28f;
    private static final int STRAY = 24;

    /** {tick it starts, heading of travel} */
    private final List<float[]> shadows = new ArrayList<>();
    private final List<float[]> frost = new ArrayList<>();
    private final Bone[] falling = new Bone[4];
    private Bone[] bodies, sweeps;
    private Bone soul, beam, floor;
    /** {soul x, soul z, body x, body z} */
    private float[][] trips;
    private int need, home, shadowGap, frostGap, nextShadow, nextFrost, stray;
    private float beamX, beamZ, pace;
    private Actor bearer;

    @Override
    protected void make() {
        need = Math.round(stage.option("souls"));
        shadowGap = ticks(stage.option("shadow-gap-ticks"), 32);
        frostGap = ticks(stage.option("frost-gap-ticks"), 24);
        pace = 0.14f * stage.option("beam-speed") * stage.speed();
        nextShadow = stage.warn() + 36;
        nextFrost = stage.warn() + 30;
        float turn = stage.random.nextFloat() * TAU;
        trips = new float[need][];
        bodies = new Bone[need];
        for (int i = 0; i < need; i++) {
            float[] from = around(0, 1, 7.5f, turn + i * 2.2f);
            float[] to = around(0, 1, 7.5f, turn + i * 2.2f + PI);
            trips[i] = new float[]{from[0], from[1], to[0], to[1]};
            bodies[i] = bone();
            // Somebody lying quite still
            bodies[i].add(box("light_gray_wool", 0, 0.25f, 0, 0.7f, 0.35f, 1f));
            bodies[i].add(box("calcite", 0, 0.3f, 0.75f, 0.45f, 0.4f, 0.45f));
            bodies[i].add(box("black_wool", 0, 0.2f, -0.9f, 0.55f, 0.25f, 0.85f));
            bodies[i].add(box("mossy_stone_bricks", 0, 0.06f, 0, 1.6f, 0.12f, 2.8f));
        }
        beamX = trips[0][0];
        beamZ = trips[0][1];
        soul = bone();
        orb(soul, "light_blue_stained_glass", 0.7f, 0, 0, 0);
        soul.add(box("sea_lantern", 0, 0, 0, 0.3f, 0.3f, 0.3f).rotY(PI / 4));
        beam = bone();
        for (int i = 0; i < 8; i++) {
            float a = TAU * i / 8;
            beam.add(box("white_stained_glass", sin(a) * BEAM, 5, cos(a) * BEAM, 0.12f, 10, 0.12f));
        }
        floor = ring(bone(), "sea_lantern", BEAM, 22, 0.14f, 0.06f, 0.05f);
        sweeps = new Bone[2];
        for (int i = 0; i < 2; i++) {
            sweeps[i] = bone();
            sweeps[i].add(box("black_stained_glass", 0, 0.25f, 0, 24, 0.5f, 0.8f));
        }
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            orb(falling[i], "packed_ice", 0.55f, 0, 0, 0);
        }
    }

    @Override
    protected float yardRadius() {
        return 11.5f;
    }

    @Override
    protected int window() {
        float walk = 15 / (0.14f * stage.option("beam-speed"));
        return Math.round((need * (walk * 1.5f + 150) + 100) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Carry the soul home, keeping inside the moonbeam";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        float[] trip = trips[home];
        if (bearer == null) {
            for (Actor actor : stage.actors) {
                if (actor.air < 1.3f && actor.distanceXZ(beamX, beamZ) <= 1.3f) {
                    bearer = actor;
                    stray = 0;
                    f.sound("entity.allay.item_given", beamX, 1, beamZ, 4f, 1.2f);
                    break;
                }
            }
        } else if (bearer.distanceXZ(beamX, beamZ) <= BEAM) {
            stray = 0;
            float dx = trip[2] - beamX, dz = trip[3] - beamZ;
            float left = (float) Math.hypot(dx, dz);
            if (left > pace) {
                beamX += dx / left * pace;
                beamZ += dz / left * pace;
            } else if (bearer.distanceXZ(trip[2], trip[3]) <= 1.9f) {
                home++;
                UniqueKit.relieve(stage);
                chime(f, trip[2], 1, trip[3], 5f, 1.3f);
                burst(f, trip[2], 1, trip[3], 1.4f);
                f.notice("Home: " + home + " of " + need, GOLD);
                bearer = null;
                if (home < need) {
                    beamX = trips[home][0];
                    beamZ = trips[home][1];
                }
            }
        } else if (++stray > STRAY) {
            bearer = null;
            f.sound("entity.allay.item_given", beamX, 1, beamZ, 4f, 0.5f);
            f.notice("The soul drifted back to the light", BLOOD);
        }
        if (t >= nextShadow) {
            shadows.add(new float[]{t + 4, stage.random.nextInt(8) * PI / 4});
            nextShadow = t + shadowGap;
            replan();
        }
        if (t >= nextFrost) {
            float[] at = UniqueKit.ahead(bearer == null ? stage.target : bearer, 4, 10.5f);
            frost.add(new float[]{t + 30, at[0], at[1]});
            nextFrost = t + frostGap;
            replan();
        }
    }

    @Override
    protected boolean done() {
        return home >= need;
    }

    /** Where a band of shadow is along its way, from one side of the yard to the other. */
    private Hit band(float[] shadow, int t) {
        float gone = (t - shadow[0]) * SWEEP - 12;
        float sx = sin(shadow[1]), sz = cos(shadow[1]);
        float x = sx * gone, z = sz * gone;
        return new Hit.Lane(x - sz * 12, z + sx * 12, x + sz * 12, z - sx * 12, 0.8f, 0, 0.55f);
    }

    private boolean passing(float[] shadow, int t) {
        float gone = (t - shadow[0]) * SWEEP - 12;
        return t >= shadow[0] && gone <= 12;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] shadow : shadows) {
            if (passing(shadow, t)) hits.add(band(shadow, t));
        }
        for (float[] one : frost) {
            if (t >= one[0] && t < one[0] + 3) hits.add(new Hit.Circle(one[1], one[2], 1.15f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < need; i++) {
            float x = trips[i][2], z = trips[i][3];
            boolean woken = i < home;
            f.bone(bodies[i]).at(x, -0.6f * (1 - rise) + (woken ? 0.3f : 0), z).rotY(heading(-x, -z))
                    .rotX(woken ? -1.1f : 0);
            if (!woken && i == home && t % 8 == 0) dustRing(f, GOLD, x, 0.2f, z, 1.6f, 14);
        }
        if (succeeded()) {
            f.bone(soul).hide();
            f.bone(beam).hide();
            f.bone(floor).hide();
        } else {
            float sx = bearer == null ? beamX : bearer.pos.x, sz = bearer == null ? beamZ : bearer.pos.z;
            float sy = bearer == null ? 1 + 0.2f * sin(t * 0.1f) : 2.6f;
            f.bone(soul).at(sx, sy * rise, sz).rotY(t * 0.1);
            f.bone(beam).at(beamX, -4 * (1 - rise), beamZ).rotY(t * 0.02);
            f.bone(floor).at(beamX, 0, beamZ).rotY(-t * 0.03);
            if (t % 3 == 0) f.particle("END_ROD", sx, sy, sz, 1, 0.2f);
            if (t % 8 == 0) dustLine(f, SILVER, beamX, 0.12f, beamZ, trips[home][2], 0.12f, trips[home][3], 14);
            if (bearer != null && stray > 0 && t % 4 == 0) {
                dustRing(f, BLOOD, beamX, 0.2f, beamZ, BEAM, 20);
                f.sound("block.note_block.pling", beamX, 2, beamZ, 3f, 0.6f);
            }
        }
        int sweep = 0;
        for (float[] shadow : shadows) {
            if (!passing(shadow, t) || sweep >= sweeps.length) continue;
            float gone = (t - shadow[0]) * SWEEP - 12;
            f.bone(sweeps[sweep++]).at(sin(shadow[1]) * gone, 0, cos(shadow[1]) * gone).rotY(shadow[1]);
        }
        for (int i = sweep; i < sweeps.length; i++) f.bone(sweeps[i]).hide();
        for (float[] shadow : shadows) {
            if (t == (int) shadow[0]) f.sound("entity.phantom.swoop", 0, 2, 0, 5f, 0.6f);
        }
        int slot = 0;
        for (float[] one : frost) {
            float left = one[0] - t;
            if (left < -5 || left > 30 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(one[1], Math.max(0.3f, left * 0.4f), one[2]).rotX(t * 0.3);
            if (left > 0 && t % 5 == 0) dustRing(f, FROST, one[1], 0.15f, one[2], 1.15f, 12);
            if (left == 0) burst(f, one[1], 0.3f, one[2], 1.2f);
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (bearer == null) return Coach.run(beamX, beamZ, "Gather up the soul");
        if (!bearer.id.equals(me.id)) return Coach.NONE;
        float dx = trips[home][2] - beamX, dz = trips[home][3] - beamZ;
        float left = (float) Math.max(0.001, Math.hypot(dx, dz));
        float ahead = Math.min(1.1f, left);
        return Coach.run(beamX + dx / left * ahead, beamZ + dz / left * ahead, "Walk the soul home in the light");
    }
}
