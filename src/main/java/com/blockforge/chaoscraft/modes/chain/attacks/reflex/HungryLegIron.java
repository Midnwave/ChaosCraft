package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A toothed leg-iron skitters about under your feet on its chain. When it clicks it has picked its spot, and
 * a little later (never quite the same moment) its jaws rear back and snap shut. Jump as they rear.
 */
public class HungryLegIron extends Reflex {
    /** How long before the bite the jaws rear back: what you jump on. */
    private static final int TEETH = 9, TELL = 9;

    private int[] arm, strike;
    private float[][] locked;
    private float radius, x, z, stakeX, stakeZ;
    private Bone left, right, hinge, peg;
    private Bone[] chain;

    @Override
    protected void build() {
        int snaps = Math.round(stage.option("snaps"));
        radius = stage.option("jaw-radius") * clampSize(0.8f, 1.4f);
        arm = new int[snaps];
        strike = new int[snaps];
        locked = new float[snaps][];
        int when = stage.warn();
        for (int i = 0; i < snaps; i++) {
            arm[i] = when + beat(22 - 2 * i, 10);
            strike[i] = arm[i] + beat(11 + stage.random.nextInt(9), 10);
            when = strike[i] + 9;
        }
        left = jaw(-1);
        right = jaw(1);
        hinge = bone();
        Gear.box(hinge, "polished_blackstone", 0, 0.08f, -radius, 0.6f, 0.16f, 0.35f);
        Gear.box(hinge, "iron_block", 0, 0.2f, -radius, 0.3f, 0.2f, 0.5f);
        Gear.disc(hinge, "iron_trapdoor", 0.45f, 0.08f, 0.04f);
        peg = bone();
        Gear.stake(peg, 0, 0, 1.3f);
        chain = rope(10, 0.45f);
    }

    /** Half of the ring: an arc of iron with its teeth pointing in. */
    private Bone jaw(int side) {
        Bone jaw = bone();
        for (int i = 0; i < TEETH; i++) {
            double a = -Math.PI / 2 + Math.PI * (i + 0.5) / TEETH;
            float px = (float) Math.cos(a) * radius * side, pz = (float) Math.sin(a) * radius;
            Gear.box(jaw, "iron_block", px, 0.14f, pz, 0.26f, 0.22f, (float) (Math.PI * radius / TEETH) * 1.1f)
                    .rotY(-side * a);
            Gear.box(jaw, "netherite_block", px * 0.84f, 0.3f, pz * 0.84f, 0.16f, 0.34f, 0.16f).rotY(Math.PI / 4);
        }
        return jaw;
    }

    @Override
    public int duration() {
        return strike[strike.length - 1] + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < strike.length; i++) {
            if (locked[i] != null && t >= strike[i] && t < strike[i] + 3) {
                hits.add(new Hit.Circle(locked[i][0], locked[i][1], radius, 0, 0.55f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int now = 0;
        while (now < strike.length - 1 && t >= strike[now] + 9) now++;
        if (t == 0) {
            x = stage.target.pos.x;
            z = stage.target.pos.z;
        }
        if (t == arm[now] && locked[now] == null) {
            locked[now] = ahead(strike[now] + 1 - t);
            replan();
        }
        boolean clicked = locked[now] != null && t < strike[now] + 9;
        float tx = clicked ? locked[now][0] : stage.target.pos.x;
        float tz = clicked ? locked[now][1] : stage.target.pos.z;
        float pull = clicked ? 0.6f : 0.3f;
        x += (tx - x) * pull;
        z += (tz - z) * pull;

        // Gaping while it hunts, reared back just before the bite, shut for a moment after it
        float shut = smooth((t - strike[now] + 3) / 3f) * (1 - smooth((t - strike[now] - 5) / 4f));
        float cock = smooth((t - strike[now] + TELL) / 3f) * (1 - shut);
        float shake = clicked && t < strike[now] ? (0.04f + 0.08f * cock) * sin(t * 2.6) : 0;
        float spread = 1 - 0.7f * shut + 0.15f * cock;
        float gape = (1 - shut) * 0.35f;
        float tilt = 0.3f * (1 - shut) + 0.5f * cock;
        float rise = smooth(t / 10f);
        put(f, left, x - gape + shake, 0.02f * rise, z).rotZ(-tilt).scale(spread, rise, spread);
        put(f, right, x + gape - shake, 0.02f * rise, z).rotZ(tilt).scale(spread, rise, spread);
        if (t == strike[now] - TELL) {
            f.sound("block.piston.contract", tx, 0.3f, tz, 3f, 1.4f);
            f.particle("ELECTRIC_SPARK", tx, 0.6f, tz, 16, radius * 0.5f);
        }
        put(f, hinge, x, 0, z);
        // It drags its torn-up stake along behind it
        if (t == 0) {
            stakeX = x;
            stakeZ = z + 6;
        }
        float dx = stakeX - x, dz = stakeZ - z;
        float far = (float) Math.hypot(dx, dz);
        if (far > 7) {
            stakeX = x + dx / far * 7;
            stakeZ = z + dz / far * 7;
        }
        put(f, peg, stakeX, 0, stakeZ);
        stretch(f, chain, stakeX, 0.5f, stakeZ, x, 0.2f, z - radius);

        if (t % 5 == 0 && !clicked) f.sound("block.chain.step", x, 0.3f, z, 1.2f, 1.3f);
        if (t == arm[now]) {
            f.sound("block.tripwire.click_on", x, 0.3f, z, 3f, 0.5f);
            f.sound("block.iron_trapdoor.open", tx, 0.3f, tz, 2f, 1.5f);
        }
        if (clicked && t < strike[now]) {
            mark(f, t, new Hit.Circle(tx, tz, radius, 0, 0.55f), 0xFF3020);
            if (t % 3 == 0) f.dust(0xFF3020, tx, 0.3f, tz, 6, radius * 0.5f, 1f);
        }
        if (t == strike[now]) {
            f.sound("block.iron_trapdoor.close", tx, 0.3f, tz, 3f, 0.5f);
            f.sound("item.trident.hit_ground", tx, 0.3f, tz, 2.5f, 0.6f);
            f.particle("CRIT", tx, 0.5f, tz, 30, radius * 0.4f);
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
