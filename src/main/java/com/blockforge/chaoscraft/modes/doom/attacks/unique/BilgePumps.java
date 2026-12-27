package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A rocking beam engine that pumps the flood back down. Only the raised treadle works, and each
 * stroke tips the beam the other way. Its boiler coughs rings of steam while you run between them.
 */
class BilgePumps extends DoomJob {
    private static final float Z = 2.5f;
    private static final float BOILER = 9.5f;

    private Bone frame, beam, boiler, gauge, level;
    private Bone[] treadles, rods;
    private Tasks.Charge charge;
    private int strokes, needed, side, length, flipped;

    @Override
    protected void make() {
        needed = Math.round(stage.option("strokes"));
        length = Math.round(stage.option("stroke-ticks"));
        side = stage.random.nextInt(2);
        frame = bone();
        for (float x : new float[]{-0.9f, 0.9f}) {
            frame.add(Shapes.beam("iron_block", new Vector3f(x, 0, 5.4f), new Vector3f(0, 4.6f, 5.6f), 0.35f).ghost());
            frame.add(Shapes.beam("iron_block", new Vector3f(x, 0, 5.8f), new Vector3f(0, 4.6f, 5.6f), 0.35f).ghost());
        }
        frame.add(block("polished_blackstone", 0, 4.6f, 5.6f, 0.9f, 0.6f, 0.9f));
        beam = bone();
        beam.add(block("stripped_dark_oak_log", 0, 0, 0, 12.6f, 0.45f, 0.45f));
        for (float x : new float[]{-6.3f, 6.3f}) beam.add(block("waxed_copper_block", x, 0, 0, 0.8f, 0.9f, 0.7f));
        treadles = new Bone[2];
        rods = new Bone[2];
        for (int i = 0; i < 2; i++) {
            treadles[i] = bone();
            add(treadles[i], Shapes.disc("waxed_cut_copper", 1.4f, 0.3f, 0, 3));
            add(treadles[i], Shapes.disc("iron_block", 0.6f, 0.34f, 0.02f, 3));
            band(treadles[i], "polished_blackstone", 1.55f, 14, 0.2f, 0.35f, 0);
            rods[i] = bone();
            rods[i].add(block("iron_chain[axis=y]", 0, 0, 0, 0.45f, 3.4f, 0.45f));
        }
        boiler = bone();
        for (float y : new float[]{0.6f, 1.5f, 2.4f}) band(boiler, "waxed_exposed_copper", 1.3f, 12, 0.35f, 0.85f, y);
        add(boiler, Shapes.disc("waxed_oxidized_copper", 1.25f, 0.4f, 3.0f, 3));
        boiler.add(block("iron_bars", 0, 3.9f, 0, 0.4f, 1.5f, 0.4f));
        boiler.add(block("shroomlight", 0, 0.8f, -1.45f, 0.8f, 0.6f, 0.2f));
        gauge = bone();
        gauge.add(block("glass", 0, 3.0f, 0, 0.7f, 6, 0.7f));
        gauge.add(block("polished_blackstone", 0, 0.2f, 0, 1.0f, 0.4f, 1.0f));
        gauge.add(block("polished_blackstone", 0, 6.2f, 0, 1.0f, 0.4f, 1.0f));
        level = bone();
        level.add(block("orange_stained_glass", 0, 0.5f, 0, 0.55f, 1, 0.55f));
        charge = next();
    }

    private Tasks.Charge next() {
        return new Tasks.Charge(side == 0 ? -6 : 6, Z, 1.5f, length);
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return needed * (length + 100) + 100;
    }

    @Override
    protected String task() {
        return "Pump it out - stand on the raised treadle!";
    }

    private int every() {
        return Math.max(34, ticks(stage.option("ring-every")));
    }

    private float pace() {
        return Math.min(0.45f, 0.3f * stage.speed());
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        int last = Math.floorDiv(t - stage.warn() - 30, every());
        for (int w = Math.max(0, last - 3); w <= last; w++) {
            float radius = 1.8f + (t - stage.warn() - 30 - w * every()) * pace();
            if (radius < 24) hits.add(new Hit.Ring(0, BOILER, radius, 0.6f * stage.size(), 0, 0.7f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (strokes >= needed) return;
        if (charge.update(stage.actors) && t % 6 == 0) {
            f.sound("block.piston.contract", charge.x, 1, charge.z, 1.5f, 0.6f + charge.fraction());
            f.particle("SPLASH", charge.x, 0.6f, charge.z, 8, 0.7f);
        }
        if (!charge.full()) return;
        strokes++;
        flipped = t;
        f.sound("block.piston.extend", charge.x, 1, charge.z, 3f, 0.5f);
        f.sound("block.anvil.land", charge.x, 1, charge.z, 1.5f, 0.8f);
        if (strokes % 2 == 0) {
            for (Actor actor : stage.actors) if (Brands.on(actor, charge.x, charge.z, 1.5f)) stage.release(actor);
        }
        side ^= 1;
        charge = next();
    }

    @Override
    protected boolean done() {
        return strokes >= needed;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        float sunk = -6 * (1 - rise);
        // The beam rocks over to the side whose treadle is waiting
        float swing = smooth((t - flipped) / 12f);
        float tilt = (side == 0 ? 1 : -1) * 0.2f * (strokes == 0 ? 1 : swing * 2 - 1);
        f.bone(frame).at(0, sunk, 0);
        f.bone(beam).at(0, 4.6f + sunk, 5.6f).rotZ(-tilt);
        f.bone(boiler).at(0, sunk, BOILER);
        f.bone(gauge).at(9.5f, sunk, 6);
        float water = succeeded() ? 0.4f : 1.0f + 4.6f * clamp01(urgency() * 0.8f + 0.2f - 0.7f * strokes / needed);
        f.bone(level).at(9.5f, 0.35f + sunk, 6).scale(1, water, 1);
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? -6 : 6;
            boolean up = i == side && !succeeded();
            float press = up ? (charge.fraction() * 0.55f) : 0;
            f.bone(treadles[i]).at(x, (up ? 0.75f - press : 0.15f) - 2 * (1 - rise), Z);
            float end = 4.6f + (i == 0 ? 1 : -1) * tilt * 6.3f;
            f.bone(rods[i]).at(x, end - 1.9f + sunk, 5.6f);
            if (up && t % 5 == 0) {
                halo(f, Brands.COOL, x, Z, 1.6f, 0.2f, 14);
                f.particle("END_ROD", x, 1.6f + sin(t * 0.3f) * 0.2f, Z, 1, 0.1f);
            }
        }
        if (!succeeded() && t < deadline()) {
            for (Hit hit : hazard(t)) {
                if (t >= stage.warn() && t % 3 == 0 && hit instanceof Hit.Ring ring) {
                    halo(f, 0xEEEEEE, 0, BOILER, ring.radius(), 0.35f, Math.min(60, Math.round(ring.radius() * 4)));
                }
            }
            int since = Math.floorMod(t - stage.warn() - 30, every());
            if (t >= stage.warn() + 30 && since == 0) {
                f.sound("entity.generic.extinguish_fire", 0, 3, BOILER, 3f, 0.6f);
                f.particle("CLOUD", 0, 3.6f, BOILER, 30, 0.6f);
            }
        }
        if (t % 4 == 0) f.particle("CAMPFIRE_COSY_SMOKE", 0, 4.8f, BOILER, 1, 0.2f);
        if (t % 10 == 0) f.particle("DRIPPING_WATER", 0, 4.2f, 5.6f, 3, 2.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        return charge.coach("Onto the raised treadle");
    }
}
