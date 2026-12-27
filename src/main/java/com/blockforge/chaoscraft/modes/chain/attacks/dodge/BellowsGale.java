package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A forge yard walled with spikes and four enormous bellows. One after another they blow the whole yard
 * toward the far wall: walk into the wind, and step round the coals that flare where you stand.
 */
public class BellowsGale extends DodgeScript {
    private static final float HALF = 7.5f;
    private static final int BLOW = 54, GAP = 14, FUSE = 24;
    private static final float COAL = 1.3f;

    private final List<float[]> coals = new ArrayList<>(); // x, z, tick it flares
    private final Bone[] nozzles = new Bone[4], lids = new Bone[4], embers = new Bone[6], flares = new Bone[6];
    private Bone spikes;
    private float[] detour;
    private int[] side;
    private int charge, every;
    private float push;

    @Override
    protected void build() {
        charge = Math.max(26, Math.round(32 / stage.speed()));
        every = Math.max(20, Math.round(26 / stage.speed()));
        push = stage.option("wind") * Math.min(1.3f, stage.speed());
        side = new int[Math.round(stage.option("gusts"))];
        for (int i = 0; i < side.length; i++) {
            side[i] = i == 0 ? stage.random.nextInt(4) : (side[i - 1] + 1 + stage.random.nextInt(3)) % 4;
        }
        for (int s = 0; s < 4; s++) {
            nozzles[s] = bone();
            IronWorks.box(nozzles[s], "iron_block", 0, 1.3f, -1.3f, 0.9f, 0.9f, 2.2f);
            IronWorks.box(nozzles[s], "netherite_block", 0, 1.3f, -2.45f, 1.2f, 1.2f, 0.25f);
            IronWorks.box(nozzles[s], "black_concrete", 0, 1.3f, -2.6f, 0.6f, 0.6f, 0.06f);
            IronWorks.box(nozzles[s], "dark_oak_planks", 0, 0.35f, 0.9f, 5, 0.4f, 2.8f);
            for (int x = -1; x <= 1; x += 2) {
                IronWorks.box(nozzles[s], "iron_block", x * 2.4f, 0.4f, 0.9f, 0.3f, 0.8f, 2.9f);
            }
            lids[s] = bone();
            IronWorks.box(lids[s], "dark_oak_planks", 0, 0, 1.4f, 5, 0.4f, 2.8f);
            IronWorks.box(lids[s], "brown_wool", 0, -0.7f, 1.6f, 4.4f, 1.2f, 2.2f);
            IronWorks.box(lids[s], "iron_block", 0, 0.22f, 2.7f, 5.1f, 0.2f, 0.25f);
            IronWorks.box(lids[s], "dark_oak_log", 0, 0.7f, 2.4f, 0.4f, 1.3f, 0.4f);
        }
        spikes = bone();
        for (int s = 0; s < 4; s++) {
            double a = Math.PI / 2 * s;
            IronWorks.box(spikes, "polished_blackstone", sin(a) * (HALF + 0.35f), 0.2f, cos(a) * (HALF + 0.35f),
                    HALF * 2 + 1, 0.4f, 0.4f).rotY(a);
            for (float along = -HALF + 0.4f; along < HALF; along += 0.8f) {
                float x = sin(a) * HALF + cos(a) * along;
                float z = cos(a) * HALF - sin(a) * along;
                IronWorks.box(spikes, "iron_block", sin(a) * (HALF + 0.05f) + cos(a) * along, 0.75f,
                        cos(a) * (HALF + 0.05f) - sin(a) * along, 0.14f, 0.14f, 0.8f).rotY(a);
                IronWorks.stake(spikes, x, z, 0.55f);
            }
        }
        for (int i = 0; i < 6; i++) {
            embers[i] = bone();
            IronWorks.disc(embers[i], "black_concrete", COAL, 0.06f, 0.04f);
            for (int k = 0; k < 7; k++) {
                double a = k * 0.9 + i;
                float r = k == 0 ? 0 : 0.8f;
                IronWorks.box(embers[i], "magma_block", sin(a) * r, 0.14f, cos(a) * r, 0.42f, 0.22f, 0.42f).rotY(a);
            }
            flares[i] = bone();
            IronWorks.box(flares[i], "orange_stained_glass", 0, 1.2f, 0, 1.6f, 2.4f, 1.6f);
            IronWorks.box(flares[i], "shroomlight", 0, 0.9f, 0, 0.8f, 1.8f, 0.8f).glow(0xFF7020).rotY(Math.PI / 4);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private int startOf(int gust) {
        return stage.warn() + gust * (charge + BLOW + GAP);
    }

    @Override
    public int duration() {
        return startOf(side.length) + 10;
    }

    private int gustAt(int t) {
        return Math.max(0, Math.min(side.length - 1, (t - stage.warn()) / (charge + BLOW + GAP)));
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float rise = smooth(t / (warn * 0.7f));
        int gust = gustAt(t);
        int since = t - startOf(gust);
        boolean blowing = since >= charge && since < charge + BLOW;
        for (int s = 0; s < 4; s++) {
            double a = Math.PI / 2 * s;
            float open = 0.25f;
            if (side[gust] == s && since >= 0) {
                open = since < charge ? 0.25f + 0.6f * smooth(since / (float) charge)
                        : 0.85f - 0.8f * smooth((since - charge) / (float) BLOW);
            }
            float x = sin(a) * (HALF + 3.6f);
            float z = cos(a) * (HALF + 3.6f);
            f.bone(nozzles[s]).at(x, -3 * (1 - rise), z).rotY(a);
            f.bone(lids[s]).at(x, 1.7f + open * 1.2f - 4 * (1 - rise), z).rotY(a).rotX(-open * 0.5);
        }
        f.bone(spikes).at(0, -1.2f * (1 - rise), 0);

        double a = Math.PI / 2 * side[gust];
        float fromX = sin(a);
        float fromZ = cos(a);
        if (since == 0) {
            f.sound("block.piston.extend", fromX * 10, 2, fromZ * 10, 3f, 0.5f);
            f.sound("entity.breeze.inhale", fromX * 10, 2, fromZ * 10, 3f, 0.6f);
            f.notice("The bellows are filling: get upwind", 0xFFA030);
        }
        if (since >= 0 && since < charge && t % 3 == 0) {
            f.particle("SMOKE", fromX * 8, 1.3f, fromZ * 8, 8, 0.5f);
            if (t % 6 == 0) f.dust(0xFFA030, fromX * 7, 0.6f, fromZ * 7, 14, 2, 1.6f);
        }
        if (since == charge) f.sound("entity.breeze.wind_burst", fromX * 8, 2, fromZ * 8, 3f, 0.5f);
        if (blowing) {
            f.push(0, 0, 14, -fromX * push, 0, -fromZ * push);
            for (int k = 0; k < 8; k++) {
                float along = 7.5f - ((since * 0.7f + k * 3.7f) % 15);
                float across = (k - 3.5f) * 1.8f;
                f.particle("CLOUD", fromX * along + fromZ * across, 0.6f + k % 3 * 0.4f, fromZ * along - fromX * across,
                        3, 0.3f);
            }
            if (since % 12 == 0) f.sound("entity.breeze.shoot", 0, 2, 0, 3f, 0.5f);
        }
        if (t >= warn) {
            for (int s = 0; s < 4; s++) {
                double w = Math.PI / 2 * s;
                float mx = sin(w) * HALF;
                float mz = cos(w) * HALF;
                f.hit(new Hit.Lane(mx + cos(w) * HALF, mz - sin(w) * HALF, mx - cos(w) * HALF, mz + sin(w) * HALF,
                        0.6f, 0, 1.2f));
            }
        }

        if (t >= warn + 6 && (t - warn - 6) % every == 0 && t + FUSE < duration() - 10) {
            coals.add(new float[]{stage.target.pos.x, stage.target.pos.z, t + FUSE});
            f.sound("item.flintandsteel.use", stage.target.pos.x, 0, stage.target.pos.z, 3f, 0.6f);
        }
        boolean[] used = new boolean[6];
        for (int i = 0; i < coals.size(); i++) {
            float[] coal = coals.get(i);
            int left = (int) coal[2] - t;
            if (left < -8) continue;
            int slot = i % 6;
            used[slot] = true;
            f.bone(embers[slot]).at(coal[0], 0, coal[1]).scale(1, 1 + (left > 0 ? 0 : 0.5f), 1);
            Frame.State flare = f.bone(flares[slot]).at(coal[0], 0, coal[1]);
            if (left > 0 || left < -5) flare.hide();
            Hit.Circle burn = new Hit.Circle(coal[0], coal[1], COAL, 0, 2.5f);
            if (left > 0 && t % 4 == 0) {
                f.warn(burn, 0xFF5020);
                f.particle("FLAME", coal[0], 0.2f, coal[1], 4, 0.6f);
            }
            if (left <= 0 && left > -3) f.hit(burn);
            if (left == 0) {
                f.sound("item.firecharge.use", coal[0], 1, coal[1], 3f, 0.7f);
                f.particle("LAVA", coal[0], 0.5f, coal[1], 20, 0.8f);
            }
        }
        for (int i = 0; i < 6; i++) {
            if (!used[i]) {
                f.bone(embers[i]).hide();
                f.bone(flares[i]).hide();
            }
        }
        if (t == 0) f.sound("block.blastfurnace.fire_crackle", 0, 1, 0, 3f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int gust = gustAt(t);
        double a = Math.PI / 2 * side[gust];
        float ux = sin(a);
        float uz = cos(a);
        // Hold a post upwind; when a coal is under it, shift the post sideways, clear of the coal
        float across = Math.max(-4, Math.min(4, me.pos.x * uz - me.pos.z * ux));
        for (int pass = 0; pass < 3; pass++) {
            for (float[] coal : coals) {
                float left = coal[2] - t;
                float at = coal[0] * uz - coal[1] * ux;
                if (left < -3 || left > FUSE || Math.abs(at - across) >= COAL + 0.6f) continue;
                across = at + (at > 0 ? -1 : 1) * (COAL + 0.8f);
            }
        }
        float x = ux * 4.5f + uz * across;
        float z = uz * 4.5f - ux * across;
        // A coal in the way there: go round it
        if (!clear(me, x, z, t)) {
            if (detour == null || !clear(me, detour[0], detour[1], t) || me.distanceXZ(detour[0], detour[1]) < 0.3f) {
                detour = nearest(me, (px, pz) -> Math.abs(px) < HALF - 1 && Math.abs(pz) < HALF - 1
                        && me.distanceXZ(px, pz) > 1 && clear(me, px, pz, t), 7);
            }
            if (detour != null) return Coach.run(detour[0], detour[1], "Round the coals");
        }
        return Coach.run(x, z, "Into the wind, off the coals");
    }

    /** Does the walk to a spot stay out of every coal at the moment it flares? */
    private boolean clear(Actor me, float x, float z, int t) {
        float dx = x - me.pos.x;
        float dz = z - me.pos.z;
        float d = (float) Math.hypot(dx, dz);
        for (float[] coal : coals) {
            for (int flare = 0; flare < 3; flare++) {
                int k = (int) coal[2] + flare - t + 1; // where you are after that many moves
                if (k < 1) continue;
                // The wind makes the pace uncertain, so both a slow and a full walk must be clear
                for (float pace : new float[]{0.14f, 0.21f, 0.28f}) {
                    float along = d < 0.01f ? 0 : Math.min(d, pace * k) / d;
                    if (Math.hypot(me.pos.x + dx * along - coal[0], me.pos.z + dz * along - coal[1]) < COAL + 0.45f) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}