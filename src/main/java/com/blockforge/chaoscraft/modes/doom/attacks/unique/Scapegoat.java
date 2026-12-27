package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A brand hunts you. Be beside the straw scapegoat as it locks and it takes the goat instead of you,
 * and you have a moment to get away before the goat goes up. Burn enough goats and you are free.
 */
class Scapegoat extends DoomJob {
    private static final int FALL = 26;
    private static final float NEAR = 2.8f;

    private Bone goat, stake, sigil, pyre;
    private int need, burned, cycle = -1, locked = -1;
    private boolean onGoat;
    private float gx, gz, mx, mz;
    private final List<float[]> strikes = new ArrayList<>();

    @Override
    protected void make() {
        need = Math.round(stage.option("goats"));
        goat = bone();
        goat.add(block("hay_block[axis=z]", 0, 0.95f, 0, 0.7f, 0.65f, 1.2f));
        goat.add(block("hay_block", 0, 1.45f, 0.65f, 0.5f, 0.5f, 0.5f));
        goat.add(block("hay_block", 0, 1.3f, 0.98f, 0.32f, 0.28f, 0.28f));
        for (float x : new float[]{-0.25f, 0.25f}) {
            for (float z : new float[]{-0.45f, 0.45f}) goat.add(block("stripped_oak_log", x, 0.33f, z, 0.16f, 0.66f, 0.16f));
            goat.add(block("bone_block", x, 1.85f, 0.55f, 0.12f, 0.45f, 0.12f).rotX(-0.6));
            goat.add(block("black_concrete", x * 0.7f, 1.55f, 0.91f, 0.09f, 0.09f, 0.03f));
        }
        goat.add(block("red_wool", 0, 1.3f, 0.45f, 0.76f, 0.14f, 0.2f));
        stake = bone();
        stake.add(block("stripped_dark_oak_log", 0, 1.3f, -0.85f, 0.18f, 2.6f, 0.18f));
        stake.add(block("red_wool", 0.3f, 2.45f, -0.85f, 0.5f, 0.3f, 0.05f));
        pyre = bone();
        add(pyre, Shapes.disc("coal_block", 1.0f, 0.2f, 0.1f, 3));
        for (int i = 0; i < 4; i++) {
            // Charred remains; the flames themselves are only sparks
            pyre.add(block("black_concrete", sin(i * PI / 2) * 0.4f, 0.7f, cos(i * PI / 2) * 0.4f, 0.22f, 1.2f, 0.22f)
                    .rotY(i).rotZ(0.25));
        }
        sigil = bone();
        band(sigil, "red_nether_bricks", 0.75f, 10, 0.14f, 0.14f, 0);
        sigil.add(block("orange_concrete", 0, 0, 0, 0.14f, 0.14f, 1.3f).rotY(0.5));
        sigil.add(block("orange_concrete", 0, 0, 0, 0.14f, 0.14f, 1.3f).rotY(-0.5));
        sigil.add(block("shroomlight", 0, 0, 0, 0.3f, 0.3f, 0.3f).glow(0xFF2200));
        gx = 0;
        gz = 5.5f;
        mx = 0;
        mz = -4;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private int round() {
        return Math.max(64, ticks(stage.option("hunt-ticks")));
    }

    @Override
    protected int window() {
        return Math.round((need + 1) * Math.max(64, stage.option("hunt-ticks")) + 60);
    }

    @Override
    protected String task() {
        return "Pass your brand to the straw goat!";
    }

    private float goatBlast() {
        return Brands.limit(2.3f * stage.size(), 1.9f, 3.0f);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] s : strikes) {
            if (t >= s[2] && t < s[2] + 3) hits.add(new Hit.Circle(s[0], s[1], s[3], 0, 4));
        }
        return hits;
    }

    /** A new goat somewhere that takes a moment to reach. */
    private void hop() {
        Actor me = stage.target;
        for (int tries = 0; tries < 60; tries++) {
            double a = stage.random.nextDouble() * TAU;
            float r = 5.2f + stage.random.nextFloat() * 1.6f;
            float x = me.pos.x + sin(a) * r, z = me.pos.z + cos(a) * r;
            if (Math.hypot(x, z) > 7.5f) continue;
            gx = x;
            gz = z;
            return;
        }
        float[] in = within(-me.pos.x, -me.pos.z, 0, 0, 5);
        gx = in[0];
        gz = in[1];
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || burned >= need) return;
        int k = (t - stage.warn()) / round();
        int lockAt = stage.warn() + k * round() + round() - 32;
        if (k != cycle) {
            cycle = k;
            locked = -1;
            hop();
            f.sound("entity.goat.ambient", gx, 1, gz, 4f, 0.7f);
            f.particle("CLOUD", gx, 1, gz, 20, 0.6f);
        }
        Actor hot = Brands.hottest(stage);
        if (locked < 0) {
            mx += (hot.pos.x - mx) * 0.2f;
            mz += (hot.pos.z - mz) * 0.2f;
            if (t >= lockAt && t + FALL < deadline()) {
                locked = t;
                onGoat = hot.distanceXZ(gx, gz) <= NEAR;
                mx = onGoat ? gx : hot.pos.x;
                mz = onGoat ? gz : hot.pos.z;
                strikes.add(new float[]{mx, mz, t + FALL, onGoat ? goatBlast() : 1.6f * Brands.limit(stage.size(), 0.8f, 1.3f)});
                f.sound(onGoat ? "entity.goat.screaming.ambient" : "block.anvil.place", mx, 1, mz, 4f, 0.7f);
            }
        } else if (t == locked + FALL && onGoat) {
            burned++;
            // Every second goat takes a brand off with it
            for (Actor actor : stage.actors) if (actor == hot && burned % 2 == 0) stage.release(actor);
        }
    }

    @Override
    protected boolean done() {
        return burned >= need;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 16f);
        boolean burning = locked >= 0 && onGoat && t >= locked + FALL;
        boolean over = succeeded() || t >= deadline();
        float face = angle(stage.target.pos.x - gx, stage.target.pos.z - gz);
        Frame.State body = f.bone(goat).at(gx, -2.4f * (1 - rise), gz).rotY(face);
        f.bone(stake).at(gx, -3 * (1 - rise), gz).rotY(face);
        if (burning || over && burned >= need) body.hide();
        Frame.State fire = f.bone(pyre).at(gx, 0, gz).rotY(t * 0.3);
        if (!burning || over) fire.hide();
        Frame.State mark = f.bone(sigil);
        if (over || t < stage.warn()) mark.hide();
        else {
            float y = 3.0f;
            if (locked >= 0) {
                int since = t - locked;
                if (since > FALL + 3) mark.hide();
                y = 3.0f - 2.6f * clamp01((since - FALL + 8) / 8f);
                if (since == FALL) {
                    f.sound("entity.blaze.shoot", mx, 1, mz, 4f, 0.5f);
                    f.sound("entity.generic.explode", mx, 1, mz, 3f, 0.9f);
                    f.particle("LAVA", mx, 0.6f, mz, 24, 1.2f);
                    f.particle("FLAME", mx, 1, mz, 50, 1.4f);
                }
            }
            mark.at(mx, y, mz).rotY(t * (locked >= 0 ? 0.4 : 0.12));
            if (t % 4 == 0 && locked < 0) {
                f.particle("SMALL_FLAME", mx, y - 0.4f, mz, 3, 0.2f);
                halo(f, 0xFFCC33, gx, gz, NEAR, 0.15f, 18);
            }
        }
        if (burning && !over && t % 3 == 0) f.particle("CAMPFIRE_COSY_SMOKE", gx, 2, gz, 2, 0.3f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (locked >= 0 && t < locked + FALL + 3) {
            if (!onGoat) return Coach.NONE;
            float[] off = Brands.away(me, gx, gz, goatBlast() + 1.6f, 9.4f);
            return Coach.run(off[0], off[1], "Away from the goat!");
        }
        float[] by = Brands.away(me, gx, gz, 1.7f, 9.4f);
        return Coach.run(by[0], by[1], "Stand by the goat");
    }
}
