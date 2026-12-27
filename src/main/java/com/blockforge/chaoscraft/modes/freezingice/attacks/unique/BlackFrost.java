package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A lump of the Long Night's own frost, to be carried to the pyre and burned. It creeps into whoever holds
 * it, and the ice behind them shoots up into spikes, so there is no turning back. A friend who runs close
 * can take it off your hands.
 */
public class BlackFrost extends FrostJob {
    private static final int GROW = 26, STAND = 46, SPIKES = 22;

    private int orbs, burned, heldSince, lastDrop, lastGust;
    private float px, pz;
    private float[][] from;
    private float x, z;
    private UUID holder;
    /** x, z, the tick it shoots up */
    private final List<float[]> trail = new ArrayList<>();
    /** x1, z1, x2, z2, the tick it bites */
    private final List<float[]> gusts = new ArrayList<>();
    private Bone orb, pyre, fire, halo;
    private final Bone[] spikes = new Bone[SPIKES];
    private Bone drift;

    @Override
    protected void make() {
        orbs = Math.round(stage.option("orbs"));
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        px = sin(a) * 8;
        pz = cos(a) * 8;
        from = new float[orbs][];
        for (int i = 0; i < orbs; i++) {
            float turn = a + (float) Math.PI + (i == 0 ? 0 : i % 2 == 1 ? 1.1f : -1.1f);
            from[i] = new float[]{sin(turn) * 7.5f, cos(turn) * 7.5f};
        }
        x = from[0][0];
        z = from[0][1];
        orb = bone();
        orb(orb, "blue_ice", 0, 0, 0, 0.36f);
        for (int i = 0; i < 6; i++) {
            double turn = i * Math.PI / 3;
            beam(orb, "black_stained_glass", 0, 0, 0, sin(turn) * 0.75f, (i % 2 - 0.5f) * 0.8f, cos(turn) * 0.75f, 0.12f);
        }
        pyre = bone();
        ColdKit.firewood(pyre, 1.6f);
        for (int i = 0; i < 4; i++) {
            double turn = i * Math.PI / 2 + 0.78;
            beam(pyre, "spruce_log", sin(turn) * 1.7f, 0, cos(turn) * 1.7f, sin(turn) * 0.3f, 2.4f, cos(turn) * 0.3f, 0.28f);
        }
        fire = bone();
        ColdKit.flames(fire, 1.5f);
        halo = bone();
        ring(halo, "black_stained_glass", 1.1f, 16, 0.14f, 0.08f, 0.06f);
        for (int i = 0; i < SPIKES; i++) {
            Bone spikeBone = spikes[i] = bone();
            spike(spikeBone, 0, 0, 0, 1.3f, 0.42f);
            beam(spikeBone, "blue_ice", 0, 0, 0, 0.5f, 0.8f, 0.2f, 0.16f);
            beam(spikeBone, "black_stained_glass", 0, 0, 0, -0.4f, 0.7f, -0.35f, 0.16f);
        }
        drift = bone();
        orb(drift, "snow_block", 0, 0, 0, 0.7f);
    }

    @Override
    protected int window() {
        return Math.round((90 + orbs * 160) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Carry the black frost to the pyre. Never turn back into your own trail";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] spot : trail) {
            if (t >= spot[2] && t < spot[2] + STAND) zones.add(new Hit.Circle(spot[0], spot[1], 0.7f, 0, 1.6f));
        }
        for (float[] gust : gusts) {
            if (t >= gust[4] && t < gust[4] + 3) {
                zones.add(new Hit.Lane(gust[0], gust[1], gust[2], gust[3], 1.4f, 0, 2.2f));
            }
        }
        return zones;
    }

    private Actor holding() {
        for (Actor actor : stage.actors) if (actor.id.equals(holder)) return actor;
        return null;
    }

    @Override
    protected void work(int t, Frame f) {
        int gap = Math.max(34, Math.round(stage.option("gust-gap") / stage.speed()));
        if (t >= stage.warn() && t - lastGust >= gap) {
            lastGust = t;
            Actor prey = ColdKit.coldest(stage);
            // Across the way to the pyre, so it is stepped past and never backed away from
            float dx = px - prey.pos.x, dz = pz - prey.pos.z;
            float d = Math.max(0.5f, length(dx, dz));
            float nx = -dz / d * 6, nz = dx / d * 6;
            float ax = prey.pos.x + dx / d * 0.3f, az = prey.pos.z + dz / d * 0.3f;
            gusts.add(new float[]{ax - nx, az - nz, ax + nx, az + nz, t + 34});
            replan();
        }
        Actor carrier = holding();
        if (carrier == null) {
            holder = null;
            for (Actor actor : stage.actors) {
                if (burned < orbs && actor.distanceXZ(x, z) <= 1.3f && actor.air < 1.3f) {
                    holder = actor.id;
                    heldSince = t;
                    f.sound("block.powder_snow.step", x, 1, z, 3f, 0.5f);
                    break;
                }
            }
            return;
        }
        x = carrier.pos.x;
        z = carrier.pos.z;
        if (t - heldSince >= 30) {
            for (Actor other : stage.actors) {
                if (other != carrier && other.distanceXZ(x, z) <= 1.5f) {
                    holder = other.id;
                    heldSince = t;
                    f.sound("entity.allay.ambient_with_item", other.pos.x, 1, other.pos.z, 3f, 0.7f);
                    break;
                }
            }
        }
        if (t >= stage.warn() && t - lastDrop >= 5) {
            lastDrop = t;
            trail.add(new float[]{x, z, t + GROW});
            replan();
        }
        if ((t - heldSince) % 40 == 39) ColdKit.freeze(f, carrier, 3);
        if (length(x - px, z - pz) <= 2.0f) {
            burned++;
            holder = null;
            f.sound("entity.generic.explode", px, 1, pz, 3f, 1.3f);
            f.particle("LAVA", px, 1.5f, pz, 30, 0.8f);
            f.particle("LARGE_SMOKE", px, 2.5f, pz, 25, 0.6f);
            ColdKit.warm(f, carrier, 14);
            if (burned < orbs) {
                x = from[burned][0];
                z = from[burned][1];
            }
        }
    }

    @Override
    protected boolean done() {
        return burned >= orbs;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(pyre).at(px, -2.6f * (1 - rise), pz);
        ColdKit.burn(f, t, fire, px, 0, pz, rise * (1 + burned * 0.3f));
        Frame.State lump = f.bone(orb);
        Frame.State ring = f.bone(halo);
        if (burned >= orbs) {
            lump.hide();
            ring.hide();
        } else {
            boolean held = holder != null;
            lump.at(x, held ? 2.5f : 0.9f + 0.2f * sin(t * 0.15), z).rotY(t * 0.14);
            if (held) ring.hide();
            else ring.at(x, 0, z).rotY(t * 0.1);
            if (t % 4 == 0) f.particle("SMOKE", x, held ? 2.4f : 1.0f, z, 4, 0.3f);
        }
        // The newest of the trail wears the spikes
        int used = 0;
        for (int i = trail.size() - 1; i >= 0 && used < SPIKES; i--) {
            float[] spot = trail.get(i);
            int left = (int) spot[2] - t;
            if (left > 10 || left <= -STAND || succeeded()) continue;
            f.bone(spikes[used++]).at(spot[0], -1.1f * clamp01(left / 10f), spot[1]).rotY(i * 1.7);
            if (left == 0) f.sound("block.glass.break", spot[0], 0.5f, spot[1], 1.2f, 1.6f);
        }
        while (used < SPIKES) f.bone(spikes[used++]).hide();
        for (float[] spot : trail) {
            int left = (int) spot[2] - t;
            if (left > 0 && t % 5 == 0 && !succeeded()) f.dust(0x222244, spot[0], 0.15f, spot[1], 3, 0.3f, 1.4f);
        }
        float[] gust = gusts.isEmpty() ? null : gusts.getLast();
        int due = gust == null ? 99 : (int) gust[4] - t;
        if (gust == null || due > 8 || due < -6 || succeeded()) f.bone(drift).hide();
        else {
            float u = clamp01((8 - due) / 14f);
            float gx = lerp(gust[0], gust[2], u), gz = lerp(gust[1], gust[3], u);
            f.bone(drift).at(gx, 0.8f, gz).rotY(t * 0.7).rotX(t * 0.5);
            frost(f, gx, 0.9f, gz, 14, 0.6f);
            if (due == 0) f.sound("entity.breeze.wind_burst", gx, 1, gz, 2f, 0.8f);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (burned >= orbs) return Coach.NONE;
        if (holder == null) return Coach.run(x, z, "Pick up the black frost");
        return holder.equals(me.id) ? Coach.run(px, pz, "To the pyre, and do not turn back") : Coach.NONE;
    }
}
