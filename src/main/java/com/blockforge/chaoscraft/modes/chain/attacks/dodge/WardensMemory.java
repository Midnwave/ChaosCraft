package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The warden lights the five cells of the yard one by one, then the spikes come: each time they spare
 * only the cell that was lit, in the same order, and nothing shows which one any more.
 */
public class WardensMemory extends DodgeScript {
    private static final float[][] CELLS = {{0, 0}, {1, 1}, {-1, 1}, {-1, -1}, {1, -1}};

    private final List<int[]> lights = new ArrayList<>();  // {tick, cell}
    private final List<int[]> strikes = new ArrayList<>(); // {tick, cell}
    private final List<float[]> spikeSpots = new ArrayList<>();
    private final List<Bone> spikes = new ArrayList<>();
    private final Bone[] plates = new Bone[5];
    private final Bone[] lit = new Bone[5];
    private Bone warden, lamp;
    private float spread, safe;
    private int showFor, end;

    @Override
    protected void build() {
        spread = 3.6f * stage.size();
        safe = 2.0f * stage.size();
        showFor = Math.max(13, Math.round(18 / stage.speed()));
        int beat = Math.max(34, Math.round(40 / stage.speed()));
        int at = stage.warn();
        for (int round = 0; round < Math.round(stage.option("rounds")); round++) {
            int steps = Math.round(stage.option("steps")) + round;
            List<Integer> order = new ArrayList<>();
            int last = 0;
            while (order.size() < steps) {
                int next = stage.random.nextInt(5);
                // Never twice running, and never clear across the yard
                if (next == last || last != 0 && next == opposite(last)) continue;
                order.add(next);
                last = next;
            }
            for (int k = 0; k < steps; k++) lights.add(new int[]{at + k * showFor, order.get(k)});
            at += steps * showFor + 16;
            for (int k = 0; k < steps; k++) strikes.add(new int[]{at + k * beat, order.get(k)});
            at += steps * beat;
        }
        end = at + 8;

        for (int i = 0; i < 5; i++) {
            float x = CELLS[i][0] * spread;
            float z = CELLS[i][1] * spread;
            plates[i] = bone();
            IronWorks.disc(plates[i], "polished_blackstone", safe - 0.2f, 0.06f, 0.03f);
            IronWorks.ring(plates[i], "iron_block", safe - 0.1f, 14, 0.22f, 0.1f, 0.08f);
            // One, two, three, four or five pips, so the cells can be named
            for (int p = 0; p <= i; p++) {
                IronWorks.box(plates[i], "gold_block", (p - i / 2f) * 0.45f, 0.1f, 0, 0.3f, 0.06f, 0.3f);
            }
            lit[i] = bone();
            IronWorks.ring(lit[i], "ochre_froglight", safe - 0.45f, 12, 0.3f, 0.16f, 0.14f);
            IronWorks.box(lit[i], "yellow_stained_glass", 0, 1.6f, 0, 1.2f, 3.2f, 1.2f);
            IronWorks.box(lit[i], "sea_lantern", 0, 3.5f, 0, 0.7f, 0.7f, 0.7f).glow(0xFFE070).rotY(Math.PI / 4);
        }
        for (float x = -7.6f; x <= 7.7f; x += 1.9f) {
            for (float z = -7.6f; z <= 7.7f; z += 1.9f) {
                if (Math.hypot(x, z) > 8.6f) continue;
                Bone spike = bone();
                IronWorks.stake(spike, 0, 0, 1.3f);
                IronWorks.stake(spike, 0.55f, 0.4f, 0.9f);
                spikes.add(spike);
                spikeSpots.add(new float[]{x * stage.size(), z * stage.size()});
            }
        }
        warden = bone();
        for (int s = -1; s <= 1; s += 2) {
            IronWorks.box(warden, "polished_blackstone", s * 0.55f, 1.1f, 0, 0.7f, 2.2f, 0.7f);
            IronWorks.box(warden, "iron_block", s * 1.35f, 3.4f, 0, 0.55f, 1.9f, 0.55f).rotZ(s * 0.25);
        }
        IronWorks.box(warden, "iron_block", 0, 3.3f, 0, 2.1f, 2.3f, 1.1f);
        IronWorks.box(warden, "netherite_block", 0, 2.3f, 0, 2.2f, 0.35f, 1.2f);
        IronWorks.box(warden, "polished_blackstone", 0, 5.1f, 0, 1.2f, 1.2f, 1.2f);
        IronWorks.box(warden, "iron_block", 0, 5.85f, 0, 1.4f, 0.35f, 1.4f);
        IronWorks.box(warden, "redstone_block", -0.25f, 5.15f, -0.62f, 0.22f, 0.14f, 0.05f).glow(0xFF2020);
        IronWorks.box(warden, "redstone_block", 0.25f, 5.15f, -0.62f, 0.22f, 0.14f, 0.05f).glow(0xFF2020);
        IronWorks.key(warden, -1.7f, 2.0f, -0.2f, 1);
        lamp = bone();
        IronWorks.lantern(lamp, "ochre_froglight", 0xFFD36B, 0, 0.9f);
        IronWorks.chain(lamp, 0, 1.3f, 0, 0, 2.6f, 0, 0.2f);
        rail(fence(0));
    }

    private static int opposite(int cell) {
        return (cell + 1) % 4 + 1;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, spread + 4.9f);
    }

    @Override
    public int duration() {
        return end;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.7f));
        for (int i = 0; i < 5; i++) {
            f.bone(plates[i]).at(CELLS[i][0] * spread, -0.3f * (1 - rise), CELLS[i][1] * spread);
        }
        int showing = -1;
        for (int[] light : lights) {
            if (t >= light[0] && t < light[0] + showFor - 4) {
                showing = light[1];
                if (t == light[0]) {
                    float x = CELLS[light[1]][0] * spread;
                    float z = CELLS[light[1]][1] * spread;
                    f.sound("block.note_block.chime", x, 1, z, 3f, 0.6f + 0.2f * light[1]);
                    f.sound("block.note_block.bell", x, 1, z, 3f, 0.6f + 0.2f * light[1]);
                    f.particle("END_ROD", x, 2, z, 25, 0.8f);
                }
            }
        }
        for (int i = 0; i < 5; i++) {
            Frame.State glow = f.bone(lit[i]).at(CELLS[i][0] * spread, 0, CELLS[i][1] * spread);
            if (i != showing) glow.hide();
        }

        int[] struck = null;
        for (int[] strike : strikes) {
            if (t >= strike[0] - 10 && t < strike[0] && (strike[0] - t) % 5 == 0) {
                f.sound("block.note_block.hat", 0, 2, 0, 3f, 0.8f);
            }
            if (t >= strike[0] && t < strike[0] + 12) struck = strike;
        }
        float cx = 0;
        float cz = 0;
        if (struck != null) {
            cx = CELLS[struck[1]][0] * spread;
            cz = CELLS[struck[1]][1] * spread;
            if (t < struck[0] + 4) f.hit(Hit.outside(cx, cz, safe, 0, 3));
            if (t == struck[0]) {
                f.sound("block.anvil.land", cx, 1, cz, 3f, 0.6f);
                f.sound("item.trident.hit_ground", cx, 1, cz, 3f, 0.6f);
                f.particle("CRIT", 0, 0.8f, 0, 200, 6);
                f.particle("HAPPY_VILLAGER", cx, 1, cz, 12, 0.8f);
            }
        }
        for (int i = 0; i < spikes.size(); i++) {
            float[] spot = spikeSpots.get(i);
            Frame.State state = f.bone(spikes.get(i));
            if (struck == null || Math.hypot(spot[0] - cx, spot[1] - cz) < safe + 0.1f) {
                state.hide();
                continue;
            }
            int since = t - struck[0];
            state.at(spot[0], -1.4f + 1.4f * smooth((since + 1) / 2f) - 1.4f * smooth((since - 7) / 5f), spot[1]);
        }

        float far = spread + 6.3f;
        f.bone(warden).at(0, -6.5f * (1 - rise), far);
        double turn = showing < 0 ? 0.3 * sin(t * 0.05) : Math.atan2(CELLS[showing][0] * spread,
                far - CELLS[showing][1] * spread);
        f.bone(lamp).at(1.9f - sin(turn) * 1.2f, 2.6f - 6.5f * (1 - rise), far - 1.2f).rotZ(0.15 * sin(t * 0.12));
        if (t == 0) f.sound("block.iron_door.close", 0, 3, far, 3f, 0.5f);
        if (t == stage.warn() - 12) f.notice("Remember which cells the warden lights", 0xFFD36B);
        if (t == strikes.get(0)[0] - 16) f.notice("Stand in them again, in the same order!", 0xFF6040);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int[] strike : strikes) {
            if (t < strike[0] + 4) {
                if (t < lights.get(0)[0]) return Coach.go(me.pos.x, me.pos.z, "Watch the warden's lights");
                return Coach.run(CELLS[strike[1]][0] * spread, CELLS[strike[1]][1] * spread,
                        "Stand in the cell that was lit");
            }
        }
        return Coach.NONE;
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
