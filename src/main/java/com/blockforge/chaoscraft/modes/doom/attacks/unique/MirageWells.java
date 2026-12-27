package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Wells stand all about, and all but one are tricks of the heat. A mirage wavers and winks; real
 * water drips. Punch the true well. Punch a false one and it flashes into your face.
 */
class MirageWells extends DoomJob {
    private static final float RING = 8;

    private final Brands.Debt debt = new Brands.Debt();
    private final List<float[]> flashes = new ArrayList<>();
    private Bone[] wells, water;
    private float[][] spot;
    private boolean[] popped;
    private int count, rounds, found, real, opened;
    private float turn;

    @Override
    protected void make() {
        count = Math.round(stage.option("wells"));
        rounds = Math.round(stage.option("rounds"));
        wells = new Bone[count];
        water = new Bone[count];
        spot = new float[count][];
        popped = new boolean[count];
        for (int i = 0; i < count; i++) {
            wells[i] = bone();
            band(wells[i], "mossy_stone_bricks", 1.0f, 10, 0.34f, 0.9f, 0.45f);
            band(wells[i], "stone_brick_slab", 1.05f, 10, 0.44f, 0.16f, 0.98f);
            for (float x : new float[]{-1.05f, 1.05f}) wells[i].add(block("stripped_oak_log", x, 1.9f, 0, 0.18f, 2.2f, 0.18f));
            wells[i].add(block("dark_oak_planks", 0, 3.25f, 0.42f, 2.6f, 0.16f, 1.1f).rotX(0.5));
            wells[i].add(block("dark_oak_planks", 0, 3.25f, -0.42f, 2.6f, 0.16f, 1.1f).rotX(-0.5));
            wells[i].add(block("iron_chain[axis=y]", 0, 2.35f, 0, 0.2f, 1.3f, 0.2f));
            wells[i].add(block("barrel[facing=up]", 0, 1.55f, 0, 0.45f, 0.45f, 0.45f));
            water[i] = bone();
            add(water[i], Shapes.disc("blue_stained_glass", 0.85f, 0.2f, 0.55f, 3));
        }
        turn = stage.random.nextFloat() * TAU;
        open(0);
    }

    private void open(int t) {
        turn += 0.6f + stage.random.nextFloat() * 2;
        for (int i = 0; i < count; i++) {
            spot[i] = around(i, count, RING, turn);
            popped[i] = false;
        }
        real = stage.random.nextInt(count);
        opened = t;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return rounds * 140 + 120;
    }

    @Override
    protected String task() {
        return "Only the real well drips. Punch it!";
    }

    private int every() {
        return Math.max(34, ticks(stage.option("ripple-every")));
    }

    private float pace() {
        return Math.min(0.42f, 0.26f * stage.speed());
    }

    private float flash() {
        return Brands.limit(2.3f * stage.size(), 1.9f, 2.8f);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        int last = Math.floorDiv(t - stage.warn() - 15, every());
        for (int w = Math.max(0, last - 2); w <= last; w++) {
            float radius = 0.8f + (t - stage.warn() - 15 - w * every()) * pace();
            if (radius < 14) hits.add(new Hit.Ring(0, 0, radius, 0.6f, 0, 0.7f));
        }
        for (float[] b : flashes) {
            if (t >= b[2] && t < b[2] + 3) hits.add(new Hit.Circle(b[0], b[1], flash(), 0, 3));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (found >= rounds || now < opened + 10) return;
        for (int i = 0; i < count; i++) {
            if (!id.equals("well" + i) || popped[i]) continue;
            if (i == real) {
                found++;
                stage.release(by);
                won = i;
            } else {
                popped[i] = true;
                flashes.add(new float[]{spot[i][0], spot[i][1], now + 24});
                wrong = by;
            }
        }
    }

    private Actor wrong;
    private int won = -1;

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth((t - opened) / 14f);
        if (wrong != null) {
            debt.brand(f, wrong);
            wrong = null;
        }
        if (won >= 0) {
            Brands.hiss(f, spot[won][0], 1.5f, spot[won][1]);
            f.sound("entity.generic.splash", spot[won][0], 1, spot[won][1], 4f, 0.8f);
            f.particle("SPLASH", spot[won][0], 1.6f, spot[won][1], 60, 1f);
            won = -1;
            if (found < rounds) open(t);
            rise = smooth((t - opened) / 14f);
        }
        for (int i = 0; i < count; i++) {
            float x = spot[i][0], z = spot[i][1];
            boolean fake = i != real;
            // A mirage winks out for a moment now and then, and never stands quite still
            boolean wink = fake && (t + i * 9) % 36 < 5;
            float waver = fake ? sin(t * 0.21 + i * 2) * 0.05f : 0;
            Frame.State well = f.bone(wells[i]).at(x, -3.8f * (1 - rise), z).rotY(angle(x, z))
                    .scale(1 - waver, 1 + waver, 1 - waver);
            Frame.State pool = f.bone(water[i]).at(x, -3.8f * (1 - rise), z);
            if (popped[i] || wink) {
                well.hide();
                pool.hide();
            }
            if (succeeded() || t >= deadline()) continue;
            if (!popped[i] && !wink && t >= opened + 10) f.target("well" + i, x, 1.2f, z, 1.1f);
            if (!fake && t % 6 == 0) {
                f.particle("DRIPPING_WATER", x, 1.45f, z, 6, 0.3f);
                f.particle("SPLASH", x, 0.75f, z, 5, 0.4f);
            }
            if (fake && !popped[i] && t % 9 == 0) f.particle("SMOKE", x, 0.3f, z, 3, 0.7f);
        }
        for (float[] b : flashes) {
            if (t == (int) b[2]) {
                f.sound("entity.blaze.shoot", b[0], 1, b[1], 4f, 0.6f);
                f.particle("FLAME", b[0], 1, b[1], 60, 1.4f);
                f.particle("LAVA", b[0], 0.5f, b[1], 16, 1.2f);
            }
        }
        if (t >= stage.warn() && !succeeded() && t < deadline()) {
            for (Hit hit : hazard(t)) {
                if (hit instanceof Hit.Ring ring && t % 2 == 0) {
                    halo(f, 0xFF9933, 0, 0, ring.radius(), 0.3f, Math.min(60, Math.round(ring.radius() * 5)));
                }
            }
            if (Math.floorMod(t - stage.warn() - 15, every()) == 0) f.sound("block.lava.pop", 0, 1, 0, 4f, 0.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        float[] p = spot[real];
        float far = (float) Math.max(0.1, Math.hypot(p[0], p[1]));
        float near = (far - 2) / far;
        Coach go = Coach.run(p[0] * near, p[1] * near, "The dripping one").lookingAt(p[0], p[1]);
        return me.distanceXZ(p[0], p[1]) <= 3.5f && t >= opened + 10 ? go.striking("well" + real) : go;
    }
}
