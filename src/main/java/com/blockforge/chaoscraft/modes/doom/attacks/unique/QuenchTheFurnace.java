package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The great furnace spits back whatever it was fed. Blue ice it choked on can be punched back into
 * its mouth to put it out; the burning coals cannot, and punching one only brands you.
 */
class QuenchTheFurnace extends DoomJob {
    private static final float MOUTH = 10;

    private final Brands.Debt debt = new Brands.Debt();
    private final List<float[]> bursts = new ArrayList<>();
    private Bone furnace, jaw, glow, frost;
    private int need, got, shot, launched, flight, returned = -1;
    private boolean cold, pair;
    private float toX, toZ;
    private float[] turned;

    @Override
    protected void make() {
        need = Math.round(stage.option("ices"));
        furnace = bone();
        for (float x : new float[]{-2.6f, 2.6f}) {
            furnace.add(block("blackstone", x, 2.4f, MOUTH + 1.4f, 2.0f, 4.8f, 2.2f));
            furnace.add(block("polished_blackstone_bricks", x, 5.3f, MOUTH + 1.4f, 2.2f, 1.0f, 2.4f));
            furnace.add(block("shroomlight", x * 0.7f, 4.1f, MOUTH + 0.2f, 0.8f, 0.5f, 0.2f).glow(0xFF4400));
            furnace.add(block("blackstone", x * 0.8f, 6.8f, MOUTH + 1.6f, 0.9f, 2.2f, 0.9f).rotZ(-x * 0.1));
        }
        furnace.add(block("blackstone", 0, 4.6f, MOUTH + 1.4f, 3.4f, 1.6f, 2.0f));
        for (int i = -2; i <= 2; i++) furnace.add(block("bone_block", i * 0.6f, 3.6f, MOUTH + 0.4f, 0.3f, 0.6f, 0.3f));
        jaw = bone();
        jaw.add(block("polished_blackstone", 0, 0, 0, 3.4f, 0.7f, 1.4f));
        for (int i = -2; i <= 2; i++) jaw.add(block("bone_block", i * 0.6f, 0.55f, -0.4f, 0.28f, 0.5f, 0.28f));
        glow = bone();
        glow.add(block("orange_stained_glass", 0, 2.3f, MOUTH + 1.2f, 3.0f, 2.8f, 0.3f));
        glow.add(block("shroomlight", 0, 1.8f, MOUTH + 1.5f, 1.8f, 1.4f, 0.3f));
        frost = bone();
        frost.add(block("blue_ice", 0, 2.3f, MOUTH + 1.0f, 3.0f, 2.8f, 0.6f));
        frost.add(block("packed_ice", 0.4f, 2.0f, MOUTH + 0.6f, 1.2f, 1.2f, 0.5f).rotZ(0.6));
        launched = -1;
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    private int flies() {
        return Math.max(32, ticks(stage.option("flight-ticks")));
    }

    @Override
    protected int window() {
        return (need * 2 + 1) * (Math.round(stage.option("flight-ticks")) + 16) + 100;
    }

    @Override
    protected String task() {
        return "Punch the ice back - never the coals!";
    }

    private float splash() {
        return Brands.limit(2.2f * stage.size(), 1.7f, 3.0f);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] b : bursts) {
            if (t >= b[2] && t < b[2] + 3) hits.add(new Hit.Circle(b[0], b[1], splash(), 0, 2.5f));
        }
        return hits;
    }

    /** Where the shot is on tick t. */
    private float[] where(int t) {
        if (returned >= 0) {
            float u = clamp01((t - returned) / 14f);
            return new float[]{lerp(turned[0], 0, u), lerp(turned[1], 2.3f, u), lerp(turned[2], MOUTH, u)};
        }
        float u = clamp01((t - launched) / (float) flight);
        return new float[]{lerp(0, toX, u), lerp(2.3f, 1.1f, u) + 8 * u * (1 - u), lerp(MOUTH, toZ, u)};
    }

    private void fire(int t, Frame f) {
        // In each pair one is ice and one is coal, so neither runs for long
        if (shot % 2 == 0) pair = stage.random.nextBoolean();
        cold = shot % 2 == 0 ? pair : !pair;
        shot++;
        launched = t;
        flight = flies();
        returned = -1;
        float[] aim = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 6.5f);
        toX = aim[0];
        toZ = aim[1];
        if (!cold) bursts.add(new float[]{toX, toZ, t + flight});
        f.sound(cold ? "block.glass.break" : "entity.blaze.shoot", 0, 2, MOUTH, 4f, cold ? 0.6f : 0.8f);
        f.particle(cold ? "SNOWFLAKE" : "FLAME", 0, 2.3f, MOUTH - 0.5f, 25, 0.6f);
    }

    @Override
    protected void work(int t, Frame f) {
        if (got >= need) return;
        if (launched < 0) {
            if (t >= stage.warn() - 12) fire(t, f);
            return;
        }
        if (returned >= 0) {
            if (t >= returned + 14) {
                got++;
                for (Actor actor : stage.actors) if (got == need) stage.release(actor);
                Brands.hiss(f, 0, 2.3f, MOUTH - 0.4f);
                launched = -1;
                returned = -1;
            }
            return;
        }
        if (t >= launched + flight + 10) launched = -1;
        else if (t == launched + flight) {
            if (cold) {
                f.sound("block.glass.break", toX, 0.5f, toZ, 2f, 1.3f);
                f.particle("SNOWFLAKE", toX, 0.5f, toZ, 25, 0.7f);
            } else {
                f.sound("entity.generic.explode", toX, 0.5f, toZ, 3f, 1.0f);
                f.particle("EXPLOSION", toX, 0.6f, toZ, 4, 0.9f);
                f.particle("LAVA", toX, 0.4f, toZ, 16, 1f);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (launched < 0 || returned >= 0 || !id.equals("shot" + shot) || now >= launched + flight) return;
        if (cold) {
            turned = where(now);
            returned = now;
        } else {
            punched = by;
        }
    }

    private Actor punched;

    @Override
    protected boolean done() {
        return got >= need;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        float sunk = -8 * (1 - rise);
        float gape = launched >= 0 && returned < 0 && t - launched < 10 ? 0.7f : sin(t * 0.08) * 0.12f + 0.2f;
        f.bone(furnace).at(0, sunk, 0);
        f.bone(jaw).at(0, 1.0f - gape * 0.7f + sunk, MOUTH + 0.8f);
        float iced = need == 0 ? 0 : got / (float) need;
        f.bone(glow).at(0, sunk, 0);
        Frame.State ice = f.bone(frost).at(0, sunk, 0);
        if (got == 0) ice.hide();
        else {
            // It frosts over from the sill up
            ice.pos.y += 0.9f * (1 - iced);
            ice.scale(1, iced, 1);
        }
        if (punched != null) {
            Brands.burn(f, punched);
            debt.brand(f, punched);
            f.sound("entity.generic.explode", punched.pos.x, 1, punched.pos.z, 3f, 1.2f);
            punched = null;
            launched = -1;
        }
        if (launched >= 0 && !succeeded() && t < deadline()) {
            boolean flying = returned >= 0 || t < launched + flight;
            if (flying) {
                float[] at = where(t);
                f.prop("shot", cold ? "item:blue_ice" : "item:fire_charge", at[0], at[1], at[2], t * 0.3f, 2.0f);
                if (t % 2 == 0) f.particle(cold ? "SNOWFLAKE" : "FLAME", at[0], at[1], at[2], 4, 0.2f);
                if (returned < 0) f.target("shot" + shot, at[0], at[1], at[2], 0.9f);
                if (returned < 0 && t % 3 == 0) {
                    halo(f, cold ? Brands.COOL : Brands.HOT, toX, toZ, cold ? 1.0f : splash(), 0.15f, cold ? 10 : 18);
                }
            }
        }
        if (t % 4 == 0 && got < need) f.particle("FLAME", 0, 2.0f, MOUTH + 0.6f, 6, 0.9f);
        if (t % 5 == 0) f.particle("CAMPFIRE_COSY_SMOKE", 0, 6.6f, MOUTH + 1.6f, 2, 1.8f);
        if (t % 50 == 3 && got < need) f.sound("block.furnace.fire_crackle", 0, 2, MOUTH, 4f, 0.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (launched < 0 || returned >= 0 || t >= launched + flight) return Coach.NONE;
        if (!cold) {
            float[] off = Brands.away(me, toX, toZ, splash() + 1.3f, 9);
            return me.distanceXZ(toX, toZ) > splash() + 0.8f ? Coach.NONE : Coach.run(off[0], off[1], "Coal! Get clear");
        }
        Coach go = Coach.run(toX, toZ, "Punch the ice back").lookingAt(0, MOUTH);
        float[] at = where(t);
        return me.distanceXZ(at[0], at[2]) <= 3.2f ? go.striking("shot" + shot) : go;
    }
}
