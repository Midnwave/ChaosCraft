package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Burning spires around the yard topple through wherever you stand. Get off the line, then the trunk
 * breaks in two and the halves roll apart: hop whichever one comes at you.
 */
public class TopplingSpire extends DoomZones {
    private static final float YARD = 9;
    private static final float BASE = 10.5f;
    private static final float LENGTH = 20;

    private Bone[] towers;
    private Bone[][] drums;
    private float[][] base;
    private float[] heading;
    private boolean[] locked;

    @Override
    protected void build() {
        int count = Math.round(stage.option("spires"));
        towers = new Bone[count];
        drums = new Bone[count][2];
        base = new float[count][];
        heading = new float[count];
        locked = new boolean[count];
        double first = stage.random.nextDouble() * 0.8 - 0.4;
        for (int i = 0; i < count; i++) {
            double a = first + Kit.TAU * i / count + (i == 0 ? 0 : stage.random.nextDouble() * 0.6 - 0.3);
            base[i] = new float[]{sin(a) * BASE, cos(a) * BASE};
            heading[i] = Kit.angle(-base[i][0], -base[i][1]);
            towers[i] = tower();
            for (int side = 0; side < 2; side++) drums[i][side] = drum();
        }
        rail(fence(0));
    }

    private Bone tower() {
        Bone tower = bone();
        for (int k = 0; k < 8; k++) {
            float y = 1.2f + k * 2.4f;
            float thick = 2.6f - k * 0.08f;
            tower.add(Kit.block(k % 2 == 0 ? "polished_blackstone_bricks" : "cracked_polished_blackstone_bricks",
                    0, y, 0, thick, 2.1f, thick));
            tower.add(Kit.block("magma_block", 0, y + 1.2f, 0, thick * 0.8f, 0.35f, thick * 0.8f));
            if (k % 2 == 1) tower.add(Kit.block("chiseled_polished_blackstone", 0, y + 1.3f, 0, thick + 0.4f, 0.2f, thick + 0.4f));
        }
        for (int corner = 0; corner < 4; corner++) {
            float x = corner % 2 == 0 ? -0.8f : 0.8f;
            float z = corner < 2 ? -0.8f : 0.8f;
            tower.add(Kit.block("blackstone_wall", x, 19.9f, z, 0.6f, 1.2f, 0.6f));
        }
        tower.add(Kit.block("shroomlight", 0, 20.1f, 0, 0.9f, 0.9f, 0.9f).glow(0xFF7722));
        return tower;
    }

    /** One half of a broken trunk: a row of stone drums lying along the fall line. */
    private Bone drum() {
        Bone drum = bone();
        for (float z = 2.5f; z < LENGTH; z += 2.3f) {
            drum.add(Kit.block("polished_basalt[axis=z]", 0, 0, z, 0.85f, 0.85f, 2.0f));
            drum.add(Kit.block("magma_block", 0, 0, z, 0.8f, 0.8f, 1.6f).rotZ(Math.PI / 4));
        }
        return drum;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int period() {
        // The next tower waits for slow halves to finish rolling, so it never pushes you along with them
        return Math.max(ticks(64), rollTicks() + 28);
    }

    private int impact(int i) {
        return stage.warn() + 8 + i * period();
    }

    private int lockAt(int i) {
        return Math.max(1, impact(i) - 24);
    }

    private float rollSpeed() {
        return stage.option("drum-speed") * stage.speed();
    }

    private int rollTicks() {
        return (int) Math.ceil(8 / rollSpeed());
    }

    private float width() {
        return Math.max(2.6f, stage.option("fall-width") * stage.size());
    }

    @Override
    public int duration() {
        return impact(towers.length - 1) + 12 + rollTicks() + 8;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < towers.length; i++) {
            if (!locked[i]) continue;
            int impact = impact(i);
            float x = base[i][0], z = base[i][1];
            if (t >= impact && t < impact + 3) hits.add(Kit.lane(x, z, heading[i], 0, LENGTH, width(), 0, 3));
            int roll = t - impact - 12;
            if (roll >= 0 && roll <= rollTicks()) {
                float away = roll * rollSpeed();
                float px = cos(heading[i]) * away, pz = -sin(heading[i]) * away;
                hits.add(Kit.lane(x + px, z + pz, heading[i], 2, LENGTH, 0.9f, 0, 0.7f));
                hits.add(Kit.lane(x - px, z - pz, heading[i], 2, LENGTH, 0.9f, 0, 0.7f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int i = 0; i < towers.length; i++) {
            float x = base[i][0], z = base[i][1];
            int impact = impact(i);
            if (t == lockAt(i)) {
                heading[i] = Kit.angle(stage.target.pos.x - x, stage.target.pos.z - z);
                locked[i] = true;
                replan();
                sound(f, "block.deepslate.break", x, z, 3f, 0.5f);
                sound(f, "entity.warden.nearby_closest", x, z, 2f, 0.6f);
            }
            float fall = locked[i] ? clamp01((t - lockAt(i)) / (float) Math.max(1, impact - lockAt(i))) : 0;
            float tilt = fall * fall * Kit.PI / 2;
            float shake = locked[i] && t < impact ? sin(t * 2.1) * 0.03f : 0;
            float rise = smooth(t / 20f);
            Frame.State state = put(f, towers[i], x, -20 * (1 - rise) + sin(tilt) * 0.9f, z)
                    .rotY(heading[i]).rotX(tilt).rotZ(shake).scale(width() / 3.2f, 1, width() / 3.2f);
            if (t >= impact + 12) state.hide();
            if (locked[i] && t < impact && t % 3 == 0) {
                burst(f, "CAMPFIRE_COSY_SMOKE", x, 0.5f, z, 3, 1.2f);
                for (int d = 3; d < LENGTH; d += 3) {
                    dust(f, 0xFF5511, x + sin(heading[i]) * d, 0.2f, z + cos(heading[i]) * d, 2, 0.4f, 1.3f);
                }
            }
            if (t == impact) {
                sound(f, "entity.generic.explode", x, z, 3f, 0.5f);
                sound(f, "item.mace.smash_ground_heavy", stage.target.pos.x, stage.target.pos.z, 2f, 0.6f);
                for (int d = 2; d < LENGTH; d += 3) {
                    float ix = x + sin(heading[i]) * d, iz = z + cos(heading[i]) * d;
                    burst(f, "EXPLOSION", ix, 0.6f, iz, 2, 0.8f);
                    burst(f, "LARGE_SMOKE", ix, 0.4f, iz, 8, 1f);
                }
            }
            int roll = t - impact - 12;
            float away = Math.max(0, Math.min(rollTicks(), roll)) * rollSpeed();
            for (int side = 0; side < 2; side++) {
                float offset = side == 0 ? away : -away;
                float dx = x + cos(heading[i]) * offset, dz = z - sin(heading[i]) * offset;
                Frame.State drum = put(f, drums[i][side], dx, 0.45f, dz).rotY(heading[i])
                        .rotZ((side == 0 ? -1 : 1) * away / 0.45f);
                if (roll < -12 || roll > rollTicks() + 4 || !locked[i] || t < impact) drum.hide();
                if (roll >= 0 && roll <= rollTicks() && t % 4 == 0) {
                    burst(f, "CRIT", dx + sin(heading[i]) * 10, 0.2f, dz + cos(heading[i]) * 10, 6, 2f);
                }
            }
            if (roll == 0) {
                sound(f, "block.basalt.break", stage.target.pos.x, stage.target.pos.z, 3f, 0.5f);
                sound(f, "block.grindstone.use", stage.target.pos.x, stage.target.pos.z, 1.5f, 0.5f);
            }
        }
    }
}
