package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Two war ballistae. One drives a harpoon into the ground where you stand, then drags the taut chain
 * across the yard and back at ankle height. Get clear of the harpoon, then skip the chain.
 */
public class TriplineBallista extends DoomZones {
    private static final float AT = 12;
    private static final float CABLE = 24;

    private float arc() {
        return stage.option("swing");
    }

    private final Bone[] engines = new Bone[2];
    private Bone harpoon, cable;
    private float[][] aims;

    @Override
    protected void build() {
        aims = new float[Math.round(stage.option("shots"))][];
        for (int side = 0; side < 2; side++) {
            Bone engine = bone();
            engine.add(Kit.block("stripped_crimson_stem[axis=z]", 0, 1, 0, 0.6f, 0.5f, 3.4f));
            engine.add(Kit.block("polished_blackstone_bricks", 0, 0.45f, -0.6f, 1.6f, 0.9f, 1.4f));
            for (int i = -1; i <= 1; i += 2) {
                engine.add(Kit.block("iron_block", i * 1.1f, 1.2f, 0.9f, 1.8f, 0.3f, 0.35f).rotY(i * 0.35));
                engine.add(Kit.block("netherite_block", i * 2.0f, 1.2f, 0.55f, 0.35f, 0.6f, 0.35f));
                engine.add(Kit.block("iron_chain[axis=x]", i * 1.0f, 1.2f, 0.1f, 2, 0.4f, 0.4f).rotY(-i * 0.3));
                engine.add(Kit.block("polished_blackstone", i * 1.0f, 0.55f, -0.9f, 0.3f, 1.1f, 1.1f));
                engine.add(Kit.block("polished_blackstone", i * 1.0f, 0.55f, -0.9f, 0.29f, 1.1f, 1.1f).rotX(Math.PI / 4));
            }
            engines[side] = engine;
        }
        harpoon = bone();
        harpoon.add(Kit.block("polished_basalt[axis=z]", 0, 0, -1, 0.35f, 0.35f, 2.8f));
        harpoon.add(Kit.block("netherite_block", 0, 0, 0.6f, 0.7f, 0.7f, 0.6f).rotZ(Math.PI / 4));
        harpoon.add(Kit.block("iron_block", 0, 0, 1.0f, 0.3f, 0.3f, 0.5f));
        for (int i = -1; i <= 1; i += 2) {
            harpoon.add(Kit.block("iron_block", i * 0.45f, 0, 0.2f, 0.2f, 0.2f, 1).rotY(i * 0.6));
        }
        cable = bone();
        for (float d = 1; d < CABLE; d += 2) {
            cable.add(Kit.block("iron_chain[axis=z]", 0, 0, d, 0.6f, 0.6f, 2));
            if (((int) d) % 4 == 1) cable.add(Kit.block("redstone_block", 0, 0, d, 0.22f, 0.22f, 0.22f).glow(0xFF3300));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8);
    }

    private float baseX(int shot) {
        return shot % 2 == 0 ? -AT : AT;
    }

    private float turnRate() {
        return 0.055f * stage.speed();
    }

    private int leg() {
        return (int) Math.ceil(arc() / turnRate());
    }

    private int fires(int i) {
        return Math.max(1, stage.warn() - 14) + i * (ticks(16) + 10 + leg() * 4 + 16);
    }

    private int lands(int i) {
        return fires(i) + ticks(16);
    }

    /** How far the chain has swung from where the harpoon stuck, as a share of the whole arc. */
    private float swung(int tick) {
        float legs = tick / (float) leg();
        if (legs < 1) return legs;
        if (legs < 3) return 2 - legs;
        return Math.min(0, legs - 4);
    }

    @Override
    public int duration() {
        return lands(aims.length - 1) + 10 + leg() * 4 + 8;
    }

    private float headingOf(int i) {
        return Kit.angle(aims[i][0] - baseX(i), aims[i][1]);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < aims.length; i++) {
            if (aims[i] == null) continue;
            if (t >= lands(i) && t < lands(i) + 2) {
                hits.add(new Hit.Circle(aims[i][0], aims[i][1], 1.7f * stage.size(), 0, 2.5f));
            }
            int sweep = t - lands(i) - 10;
            if (sweep >= 0 && sweep <= leg() * 4) {
                hits.add(Kit.lane(baseX(i), 0, headingOf(i) + swung(sweep) * arc(), 1.5f, CABLE, 0.3f, 0, 0.6f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        int now = 0;
        while (now < aims.length - 1 && t >= fires(now + 1) - 8) now++;
        if (t == fires(now)) {
            aims[now] = Kit.within(stage.target.pos.x, stage.target.pos.z, 0, 0, 7.5f);
            replan();
            sound(f, "item.crossbow.shoot", baseX(now), 0, 3f, 0.5f);
            sound(f, "item.trident.throw", baseX(now), 0, 3f, 0.5f);
        }
        float rise = smooth(t / 14f);
        for (int side = 0; side < 2; side++) {
            float x = side == 0 ? -AT : AT;
            float heading = side == 0 ? Kit.PI / 2 : -Kit.PI / 2;
            if (aims[now] != null && now % 2 == side) heading = headingOf(now);
            put(f, engines[side], x, -2.5f * (1 - rise), 0).rotY(heading);
        }
        Frame.State bolt = put(f, harpoon, 0, 0, 0);
        Frame.State chain = put(f, cable, 0, 0, 0);
        if (aims[now] == null || t < fires(now)) {
            bolt.hide();
            chain.hide();
            return;
        }
        float bx = baseX(now);
        float heading = headingOf(now);
        float reach = (float) Math.hypot(aims[now][0] - bx, aims[now][1]);
        int sweep = t - lands(now) - 10;
        if (t < lands(now)) {
            float u = (t - fires(now)) / (float) (lands(now) - fires(now));
            float x = lerp(bx, aims[now][0], u), z = lerp(0, aims[now][1], u);
            float y = 1.4f + 3 * u * (1 - u) - u;
            bolt.pos.set(x, y + ground, z);
            bolt.rotY(heading).rotX(-0.25f + 0.55f * u);
            chain.hide();
            burst(f, "CRIT", x, y, z, 4, 0.2f);
        } else {
            float angle = heading + (sweep < 0 ? 0 : swung(Math.min(sweep, leg() * 4)) * arc());
            bolt.pos.set(bx + sin(angle) * reach, 0.35f + ground, cos(angle) * reach);
            bolt.rotY(angle).rotX(0.3);
            chain.pos.set(bx, 0.35f + ground + (sweep < 0 ? 0.5f * (1 - clamp01((t - lands(now)) / 8f)) : 0), 0);
            chain.rotY(angle);
            if (sweep >= 0 && sweep <= leg() * 4) {
                if (t % 3 == 0) {
                    float d = Math.min(CABLE, reach);
                    burst(f, "CRIT", bx + sin(angle) * d, 0.3f, cos(angle) * d, 8, 0.3f);
                }
                if (sweep % leg() == 0) sound(f, "block.chain.hit", bx + sin(angle) * reach, cos(angle) * reach, 3f, 0.5f);
            }
            if (sweep > leg() * 4) {
                bolt.hide();
                chain.hide();
            }
        }
        if (t == lands(now)) {
            sound(f, "item.trident.hit_ground", aims[now][0], aims[now][1], 3f, 0.6f);
            sound(f, "block.anvil.land", aims[now][0], aims[now][1], 1.5f, 1.2f);
            burst(f, "EXPLOSION", aims[now][0], 0.3f, aims[now][1], 3, 0.6f);
            burst(f, "LARGE_SMOKE", aims[now][0], 0.3f, aims[now][1], 15, 0.9f);
        }
        if (t == lands(now) + 4) sound(f, "block.grindstone.use", aims[now][0], aims[now][1], 2f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
