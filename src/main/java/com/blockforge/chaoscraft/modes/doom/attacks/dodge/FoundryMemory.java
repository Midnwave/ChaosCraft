package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Four coloured furnaces flash in an order, then the foundry floor blows once for each flash: only
 * the pad of that colour holds. From the second round on the pads swap places after the flashes, so
 * remember colours, not directions. Nothing is marked for you.
 */
public class FoundryMemory extends DoomScript {
    private static final float OUT = 2.8f;
    private static final String[] BLOCKS = {"red_concrete", "blue_concrete", "lime_concrete", "yellow_concrete"};
    private static final String[] GLASS = {"red_stained_glass", "blue_stained_glass", "lime_stained_glass",
            "yellow_stained_glass"};
    private static final int[] COLOURS = {0xFF3030, 0x3366FF, 0x44FF44, 0xFFE033};
    private static final float[] PITCH = {0.6f, 0.8f, 1.05f, 1.4f};

    private final Bone[] pads = new Bone[4];
    private final Bone[] lamps = new Bone[4];
    private Bone fire;
    private int[][] order;
    private int[] starts, beats;
    private float offset;
    private int turn;

    @Override
    protected void build() {
        int rounds = Math.round(stage.option("rounds"));
        int length = Math.round(stage.option("sequence"));
        offset = (float) (stage.random.nextDouble() * Kit.TAU);
        turn = stage.random.nextBoolean() ? 1 : -1;
        order = new int[rounds][];
        starts = new int[rounds];
        beats = new int[rounds];
        int start = 10;
        for (int r = 0; r < rounds; r++) {
            order[r] = new int[length + r];
            for (int k = 0; k < order[r].length; k++) {
                order[r][k] = stage.random.nextInt(4);
                while (k > 0 && order[r][k] == order[r][k - 1]) order[r][k] = stage.random.nextInt(4);
            }
            starts[r] = start;
            beats[r] = start + order[r].length * gap() + 24;
            if (r == 0) beats[r] = Math.max(beats[r], stage.warn());
            start = beats[r] + (order[r].length - 1) * beat() + 14;
        }

        for (int p = 0; p < 4; p++) {
            Bone pad = bone();
            pad.add(Kit.block(BLOCKS[p], 0, 0.08f, 0, 2.2f, 0.16f, 2.2f));
            pad.add(Kit.block(BLOCKS[p], 0, 0.075f, 0, 2.2f, 0.15f, 2.2f).rotY(Math.PI / 4));
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 2 * i;
                pad.add(Kit.block("polished_blackstone", sin(a) * 1.35f, 0.14f, cos(a) * 1.35f, 0.9f, 0.28f, 0.2f).rotY(a));
            }
            // A little furnace on the outer side, in the pad's colour
            pad.add(Kit.block("polished_blackstone_bricks", 0, 0.8f, 2.3f, 1.3f, 1.6f, 1));
            pad.add(Kit.block(GLASS[p], 0, 0.8f, 1.75f, 0.8f, 0.8f, 0.15f));
            pad.add(Kit.block("shroomlight", 0, 0.8f, 1.82f, 0.55f, 0.55f, 0.1f));
            pad.add(Kit.block(BLOCKS[p], 0, 1.8f, 2.3f, 1.5f, 0.4f, 1.2f));
            pad.add(Kit.block("blackstone", 0, 2.5f, 2.3f, 0.5f, 1.0f, 0.5f));
            pads[p] = pad;
            Bone lamp = bone();
            lamp.add(Kit.block(GLASS[p], 0, 0, 0, 1.1f, 1.1f, 1.1f));
            lamp.add(Kit.block(BLOCKS[p], 0, 0, 0, 0.6f, 0.6f, 0.6f).rotY(0.78).rotX(0.78).glow(COLOURS[p]));
            lamps[p] = lamp;
        }
        fire = bone();
        fire.add(Kit.block("magma_block", 0, 0.4f, 0, 0.6f, 0.8f, 0.6f));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            flame(sin(a) * OUT, cos(a) * OUT, i);
        }
        for (int i = 0; i < 12; i++) flame(sin(Kit.TAU * i / 12) * 5.4f, cos(Kit.TAU * i / 12) * 5.4f, i);
        for (int i = 0; i < 12; i++) flame(sin(Kit.TAU * (i + 0.5) / 12) * 7.6f, cos(Kit.TAU * (i + 0.5) / 12) * 7.6f, i + 1);
    }

    private void flame(float x, float z, int n) {
        fire.add(Kit.block(n % 2 == 0 ? "orange_stained_glass" : "red_stained_glass", x, 1.1f, z, 0.6f, 2.2f, 0.6f).rotY(n));
        fire.add(Kit.block("magma_block", x, 0.2f, z, 0.9f, 0.4f, 0.9f).rotY(n * 0.6));
    }

    private int gap() {
        return Math.max(8, ticks(12));
    }

    private int beat() {
        return Math.max(22, ticks(26));
    }

    @Override
    public int duration() {
        int last = order.length - 1;
        return beats[last] + (order[last].length - 1) * beat() + 24;
    }

    /** How far the ring of pads has been turned by a tick. */
    private float turned(int t) {
        float angle = offset;
        for (int r = 1; r < order.length; r++) {
            angle += turn * Kit.PI / 2 * smooth((t - starts[r] - order[r].length * gap()) / 16f);
        }
        return angle;
    }

    private float[] pad(int p, int t) {
        float a = turned(t) + p * Kit.PI / 2;
        return new float[]{sin(a) * OUT, cos(a) * OUT};
    }

    @Override
    protected void draw(int t, Frame f) {
        int flashing = -1;
        int erupting = -1;
        for (int r = 0; r < order.length; r++) {
            int since = t - starts[r];
            int k = Math.floorDiv(since, gap());
            if (k >= 0 && k < order[r].length && since - k * gap() < gap() - 3) flashing = order[r][k];
            if (since == 0) {
                f.notice(r == 0 ? "Remember the order!" : "Again, and watch them move!", 0xFFCC33);
                sound(f, "block.anvil.use", 0, 0, 2f, 0.7f);
            }
            if (k >= 0 && k < order[r].length && since == k * gap()) {
                float[] at = pad(order[r][k], t);
                sound(f, "block.note_block.bell", at[0], at[1], 3f, PITCH[order[r][k]]);
                dust(f, COLOURS[order[r][k]], at[0], 2.6f, at[1], 20, 0.6f, 2f);
            }
            if (r > 0 && since == order[r].length * gap()) {
                sound(f, "block.piston.extend", 0, 0, 3f, 0.5f);
                sound(f, "block.grindstone.use", 0, 0, 3f, 0.7f);
            }
            for (int b = 0; b < order[r].length; b++) {
                int at = beats[r] + b * beat();
                int until = at - t;
                if (until == 12 || until == 8 || until == 4) {
                    sound(f, "block.note_block.hat", 0, 0, 3f, until == 4 ? 1.4f : 1f);
                }
                if (t >= at && t < at + 6) erupting = order[r][b];
                if (t >= at && t < at + 3) {
                    float[] safe = pad(order[r][b], t);
                    f.hit(Hit.outside(safe[0], safe[1], 1.5f / Math.max(0.85f, Math.min(1.2f, stage.size())), 0, 4));
                }
                if (t == at) {
                    sound(f, "entity.generic.explode", 0, 0, 3f, 0.6f);
                    sound(f, "item.firecharge.use", 0, 0, 3f, 0.5f);
                    float[] safe = pad(order[r][b], t);
                    for (int i = 0; i < 70; i++) {
                        double a = stage.random.nextDouble() * Kit.TAU;
                        float d = (float) Math.sqrt(stage.random.nextDouble()) * 9;
                        float x = sin(a) * d, z = cos(a) * d;
                        if (Math.hypot(x - safe[0], z - safe[1]) > 1.8) burst(f, "FLAME", x, 0.4f, z, 5, 0.3f);
                    }
                }
            }
        }
        float rise = smooth(t / 12f);
        for (int p = 0; p < 4; p++) {
            float a = turned(t) + p * Kit.PI / 2;
            float x = sin(a) * OUT, z = cos(a) * OUT;
            put(f, pads[p], x, -2.8f * (1 - rise), z).rotY(a);
            boolean lit = flashing == p || (erupting == p);
            put(f, lamps[p], x, 3.0f + (lit ? sin(t * 0.8) * 0.15f : 0), z).rotY(t * (lit ? 0.25 : 0.04))
                    .scale(rise * (lit ? 1.5f : 0.35f));
        }
        Frame.State flames = put(f, fire, 0, 0, 0).rotY(turned(t));
        if (erupting < 0) flames.hide();
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int r = 0; r < order.length; r++) {
            for (int b = 0; b < order[r].length; b++) {
                int at = beats[r] + b * beat();
                if (t > at + 3) continue;
                if (at - t > 40) return Coach.NONE;
                float[] safe = pad(order[r][b], at);
                return Coach.run(safe[0], safe[1], "Get to the right colour!");
            }
        }
        return Coach.NONE;
    }
}
