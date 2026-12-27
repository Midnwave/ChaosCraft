package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The gaol's great turnstile grinds round with you inside it. Walk with your quarter of it, turn when it
 * turns back, and shift in or out from under the coals that drop.
 */
public class IronTurnstile extends Reflex {
    private static final float CZ = 2.8f, HUB = 1.0f, TIP = 4.8f;

    private int arms, coalFall;
    private float[] phase;
    private int[] turns, drops;
    private float[][] coals;
    private Bone post, coal;
    private Bone[] gates;

    @Override
    protected void build() {
        arms = Math.round(stage.option("arms"));
        int active = Math.round(stage.option("spin-ticks"));
        coalFall = beat(18, 16);
        int every = beat(stage.option("coal-ticks"), coalFall + 8);
        phase = new float[stage.warn() + active + 16];
        // Linear speed where you walk, kept within a slowed player's stride
        float pace = Math.min(0.15f, 0.115f * stage.speed()) / 2.8f;
        int way = stage.random.nextBoolean() ? 1 : -1;
        int reverse = beat(62, 46);
        List<Integer> turned = new ArrayList<>();
        // You start in the middle of a quarter
        double a = Math.PI + Math.PI / arms;
        for (int t = 0; t < phase.length; t++) {
            int since = t - stage.warn();
            if (since > 0 && since % reverse == 0) {
                way = -way;
                turned.add(t);
            }
            // It grinds to a stop before turning back
            boolean stalling = since >= 0 && since % reverse >= reverse - 10;
            if (since >= 0 && !stalling && t < stage.warn() + active) a += way * pace;
            phase[t] = (float) a;
        }
        turns = turned.stream().mapToInt(Integer::intValue).toArray();
        drops = new int[Math.max(1, (active - coalFall - 10) / every)];
        coals = new float[drops.length][];
        for (int i = 0; i < drops.length; i++) drops[i] = stage.warn() + 16 + i * every;

        post = bone();
        Gear.post(post, "iron_block", 0, 0, 3.4f, 0.8f);
        Gear.ring(post, "polished_blackstone", TIP, 36, 0.3f, 0.25f, 3.3f);
        gates = new Bone[arms];
        for (int i = 0; i < arms; i++) {
            Bone gate = bone();
            float mid = (HUB + TIP) / 2;
            for (float y : new float[]{0.4f, 1.3f, 2.2f}) {
                Gear.box(gate, "iron_block", 0, y, mid, 0.18f, 0.18f, TIP - HUB);
            }
            for (float z = HUB + 0.2f; z <= TIP; z += 0.6f) {
                Gear.box(gate, "netherite_block", 0, 1.25f, z, 0.11f, 2.5f, 0.11f);
            }
            Gear.box(gate, "iron_chain[axis=z]", 0, 3.0f, mid, 0.5f, 0.5f, TIP - HUB);
            gates[i] = gate;
        }
        coal = bone();
        Gear.orb(coal, "magma_block", 0, 0, 0, 0.5f);
        Gear.orb(coal, "blackstone", -0.2f, 0.2f, 0, 0.3f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, CZ, HUB, TIP + 0.2f);
    }

    @Override
    public int duration() {
        return phase.length;
    }

    private double arm(int i, int t) {
        return phase[Math.min(phase.length - 1, t)] + Math.PI * 2 * i / arms;
    }

    private Hit gate(int i, int t) {
        double a = arm(i, t);
        return new Hit.Lane(sin(a) * HUB, CZ + cos(a) * HUB, sin(a) * TIP, CZ + cos(a) * TIP, 0.3f, 0, 2.5f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t < phase.length - 10) {
            for (int i = 0; i < arms; i++) hits.add(gate(i, t));
        }
        for (int i = 0; i < drops.length; i++) {
            int land = drops[i] + coalFall;
            if (coals[i] != null && t >= land && t < land + 2) {
                hits.add(new Hit.Circle(coals[i][0], coals[i][1], 0.9f, 0, 2.5f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 18f);
        put(f, post, 0, -3.8f * (1 - rise), CZ);
        for (int i = 0; i < arms; i++) put(f, gates[i], 0, -3.2f * (1 - rise), CZ).rotY(arm(i, t));
        if (t < stage.warn() && t % 4 == 0) {
            for (int i = 0; i < arms; i++) f.warn(gate(i, t), 0xFF4030);
        }
        if (t >= stage.warn() && t % 7 == 0) f.sound("block.grindstone.use", 0, 1, CZ, 1.4f, 0.5f);
        for (int turn : turns) {
            if (t == turn - 10) {
                f.sound("block.tripwire.click_on", 0, 2, CZ, 3f, 0.5f);
                f.sound("block.anvil.place", 0, 2, CZ, 2.5f, 0.6f);
                f.particle("LAVA", 0, 3.4f, CZ, 12, 0.5f);
                f.notice("It is turning back!", 0xFFB030);
            }
        }
        for (int i = 0; i < drops.length; i++) {
            if (t == drops[i]) {
                float[] to = ahead(2, 0, CZ, TIP - 0.6f);
                coals[i] = new float[]{to[0], to[1]};
                replan();
                f.sound("entity.firework_rocket.launch", to[0], 6, to[1], 2f, 0.6f);
            }
            if (coals[i] == null) continue;
            int land = drops[i] + coalFall;
            if (t >= drops[i] && t < land + 2) {
                float u = clamp01((t - drops[i]) / (float) coalFall);
                put(f, coal, coals[i][0], 0.3f + 8 * (1 - u * u), coals[i][1]).rotY(t * 0.2).rotX(t * 0.15);
                f.particle("FLAME", coals[i][0], 0.5f + 8 * (1 - u * u), coals[i][1], 3, 0.2f);
                if (t < land) mark(f, t, new Hit.Circle(coals[i][0], coals[i][1], 0.9f, 0, 2.5f), 0xFF8800);
            }
            if (t == land) {
                f.sound("entity.generic.extinguish_fire", coals[i][0], 0.3f, coals[i][1], 2f, 0.7f);
                f.particle("LAVA", coals[i][0], 0.3f, coals[i][1], 10, 0.4f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        double span = Math.PI * 2 / arms;
        double at = Math.atan2(me.pos.x, me.pos.z - CZ);
        double in = (at - phase[Math.min(phase.length - 1, t)]) % (Math.PI * 2);
        if (in < 0) in += Math.PI * 2;
        double mid = arm((int) (in / span), t + 2) + span / 2;
        // Near the post there is least to walk; go further out or in only for a coal
        float r = 2.4f;
        for (float want : new float[]{2.4f, 3.9f, 1.7f}) {
            r = want;
            if (free(t, sin(mid) * want, CZ + cos(mid) * want)) break;
        }
        return Coach.run(sin(mid) * r, CZ + cos(mid) * r, "Stay in your quarter");
    }

    private boolean free(int t, float x, float z) {
        for (int i = 0; i < drops.length; i++) {
            if (coals[i] == null || t >= drops[i] + coalFall + 2) continue;
            if (Math.hypot(x - coals[i][0], z - coals[i][1]) < 1.35f) return false;
        }
        return true;
    }
}
