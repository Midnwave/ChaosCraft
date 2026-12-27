package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A rime leech that lives on body heat. It crawls after the warmest of you, swinging wide on the ice, and
 * too much heat at once is the one thing it cannot take: drag it through the braziers until it boils away.
 */
public class HeatLeech extends FrostJob {
    private static final int BRAZIERS = 5, ARMS = 6;
    private static final float RING = 6, EDGE = 9;

    private int need, burns, stunned, burntAt = -100;
    private float turn, x, z, vx, vz;
    private final int[] relight = new int[BRAZIERS];
    private final Bone[] bowls = new Bone[BRAZIERS], fires = new Bone[BRAZIERS];
    private final Bone[] arms = new Bone[ARMS];
    private Bone maw;

    @Override
    protected void make() {
        need = Math.round(stage.option("burns"));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        x = sin(turn + 0.63f) * 8;
        z = cos(turn + 0.63f) * 8;
        for (int i = 0; i < BRAZIERS; i++) {
            Bone bowl = bowls[i] = bone();
            box(bowl, "polished_blackstone", 0, 0.1f, 0, 1.3f, 0.2f, 1.3f);
            for (int side = 0; side < 4; side++) {
                double a = side * Math.PI / 2;
                box(bowl, "iron_block", sin(a) * 0.65f, 0.35f, cos(a) * 0.65f, 1.3f, 0.35f, 0.14f).rotY(a);
            }
            box(bowl, "magma_block", 0, 0.28f, 0, 1.0f, 0.18f, 1.0f);
            ColdKit.flames(fires[i] = bone(), 1.1f);
        }
        maw = bone();
        orb(maw, "blue_ice", 0, 0, 0, 0.55f);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            beam(maw, "quartz_block", sin(a) * 0.45f, cos(a) * 0.45f, 0.45f, sin(a) * 0.14f, cos(a) * 0.14f, 1.05f, 0.14f);
        }
        box(maw, "black_concrete", 0, 0, 0.55f, 0.45f, 0.45f, 0.2f);
        for (int i = 0; i < ARMS; i++) {
            Bone arm = arms[i] = bone();
            orb(arm, i % 2 == 0 ? "packed_ice" : "light_blue_stained_glass", 0, 0, 0, 0.45f - i * 0.05f);
            spike(arm, 0, 0.1f, 0, 0.7f - i * 0.07f, 0.2f);
        }
    }

    @Override
    protected int window() {
        return Math.round((160 + need * 170) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Lead the heat leech through the braziers";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float bx(int i) {
        return sin(turn + i * Math.PI * 2 / BRAZIERS) * RING;
    }

    private float bz(int i) {
        return cos(turn + i * Math.PI * 2 / BRAZIERS) * RING;
    }

    private float pace() {
        return Math.min(0.2f, stage.option("leech-speed") * stage.speed());
    }

    private final float[][] path = new float[ARMS * 4][];

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (t >= stunned) {
            Actor prey = ColdKit.warmest(stage);
            float dx = prey.pos.x - x, dz = prey.pos.z - z;
            float d = Math.max(0.1f, length(dx, dz));
            vx += (dx / d * pace() - vx) * 0.08f;
            vz += (dz / d * pace() - vz) * 0.08f;
            x += vx;
            z += vz;
            float out = length(x, z);
            if (out > EDGE + 0.5f) {
                x *= (EDGE + 0.5f) / out;
                z *= (EDGE + 0.5f) / out;
            }
        }
        // Only with warmth close ahead does it forget to mind the fire
        boolean keen = ColdKit.warmest(stage).distanceXZ(x, z) < 6.5f;
        for (int i = 0; i < BRAZIERS; i++) {
            if (!keen || t < relight[i] || t < stunned || length(x - bx(i), z - bz(i)) > 1.4f) continue;
            burns++;
            burntAt = t;
            relight[i] = t + 100;
            stunned = t + 34;
            vx = 0;
            vz = 0;
            f.sound("block.fire.extinguish", x, 1, z, 4f, 0.6f);
            f.sound("entity.vex.ambient", x, 1, z, 4f, 0.5f);
            f.particle("LAVA", x, 1, z, 24, 0.7f);
            f.particle("CLOUD", x, 1.2f, z, 30, 0.8f);
            for (Actor actor : stage.actors) ColdKit.warm(f, actor, 8);
        }
        for (Actor actor : stage.actors) {
            float d = actor.distanceXZ(x, z);
            if (t < stunned || d > 1.2f) continue;
            ColdKit.bite(f, actor);
            ColdKit.freeze(f, actor, 5);
            // Gorged, it slides back off them
            float dx = x - actor.pos.x, dz = z - actor.pos.z;
            float l = Math.max(0.1f, length(dx, dz));
            x += dx / l * 3;
            z += dz / l * 3;
            vx = 0;
            vz = 0;
            stunned = t + 30;
            f.sound("entity.generic.drink", x, 1, z, 3f, 0.6f);
        }
    }

    @Override
    protected boolean done() {
        return burns >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        for (int i = 0; i < BRAZIERS; i++) {
            f.bone(bowls[i]).at(bx(i), -1.2f * (1 - rise), bz(i));
            ColdKit.burn(f, t, fires[i], bx(i), 0.3f, bz(i), t < relight[i] ? 0 : rise);
            if (t < relight[i] && t % 8 == 0) f.particle("SMOKE", bx(i), 0.8f, bz(i), 5, 0.3f);
        }
        System.arraycopy(path, 0, path, 1, path.length - 1);
        path[0] = new float[]{x, z};
        float shrink = succeeded() ? 1 - smooth((t - succeededAt()) / 20f) : 1 - 0.3f * burns / need;
        float face = heading(vx == 0 && vz == 0 ? stage.target.pos.x - x : vx, vx == 0 && vz == 0 ? stage.target.pos.z - z : vz);
        boolean scalded = t - burntAt < 20;
        f.bone(maw).at(x + (scalded ? sin(t * 2.1) * 0.15f : 0), 1.0f + 0.18f * sin(t * 0.3), z).rotY(face)
                .scale(shrink * (0.3f + 0.7f * rise));
        for (int i = 0; i < ARMS; i++) {
            float[] at = path[Math.min(path.length - 1, (i + 1) * 3)];
            if (at == null) at = path[0];
            float wob = sin(t * 0.35 - i) * 0.25f;
            f.bone(arms[i]).at(at[0] - sin(face) * (i + 1) * 0.3f + cos(face) * wob, 0.8f - i * 0.08f,
                    at[1] - cos(face) * (i + 1) * 0.3f - sin(face) * wob).scale(shrink * rise);
        }
        if (!succeeded()) {
            if (t % 4 == 0) frost(f, x, 0.5f, z, 5, 0.5f);
            if (t % 5 == 0) {
                Actor prey = ColdKit.warmest(stage);
                float dx = prey.pos.x - x, dz = prey.pos.z - z;
                for (int k = 1; k <= 4; k++) f.dust(0xFF8866, x + dx * k / 6, 1.0f, z + dz * k / 6, 1, 0, 0.9f);
            }
            if (t % 34 == 0) f.sound("entity.vex.ambient", x, 1, z, 2f, 0.5f);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < stage.warn() || burns >= need) return Coach.NONE;
        // The lit brazier it can be dragged over soonest
        int best = -1;
        for (int i = 0; i < BRAZIERS; i++) {
            if (t + 30 < relight[i]) continue;
            if (best < 0 || length(x - bx(i), z - bz(i)) < length(x - bx(best), z - bz(best))) best = i;
        }
        if (best < 0) return Coach.NONE;
        float dx = bx(best) - x, dz = bz(best) - z;
        float d = Math.max(0.1f, length(dx, dz));
        float gx = bx(best) + dx / d * 2.8f, gz = bz(best) + dz / d * 2.8f;
        float out = length(gx, gz);
        if (out > EDGE) {
            gx *= EDGE / out;
            gz *= EDGE / out;
        }
        float mine = me.distanceXZ(x, z);
        // Go round it rather than through it
        if (mine < 7 && fromLine(x, z, me.pos.x, me.pos.z, gx, gz) < 2.2f && me.distanceXZ(gx, gz) > mine) {
            float mx = me.pos.x - x, mz = me.pos.z - z;
            float a = heading(mx, mz);
            float sense = wrap(heading(gx - x, gz - z) - a) >= 0 ? 1 : -1;
            float tx = x + sin(a + sense * 0.8f) * 4.2f, tz = z + cos(a + sense * 0.8f) * 4.2f;
            float far = length(tx, tz);
            if (far > EDGE) {
                // Against the rim: go the other way about
                tx = x + sin(a - sense * 0.8f) * 4.2f;
                tz = z + cos(a - sense * 0.8f) * 4.2f;
                far = length(tx, tz);
                if (far > EDGE) {
                    tx *= EDGE / far;
                    tz *= EDGE / far;
                }
            }
            gx = tx;
            gz = tz;
        }
        return Coach.run(gx, gz, "Put a fire between you and it");
    }
}
