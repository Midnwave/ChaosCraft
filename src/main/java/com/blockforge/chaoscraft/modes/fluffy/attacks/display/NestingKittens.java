package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * Nesting kitten dolls of every size stand round you. Tap them from the smallest to the biggest; a wrong
 * tap stacks them all back up. They keep swapping places with a hop that shakes the floor.
 */
final class NestingKittens extends FluffyJob {
    private static final float RING = 6.3f;
    private static final int HOP = 22;
    private static final String[] COATS = {"red_concrete", "orange_concrete", "yellow_concrete", "lime_concrete",
            "light_blue_concrete", "magenta_concrete"};

    private Bone[] dolls;
    private float[] sizes;
    private float[][] slots;
    private int[] at, from;
    private final Tasks.WeakPoints points = new Tasks.WeakPoints();
    private int count, every, next, hopAt = -100;
    private String struck;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("dolls"));
        every = Math.max(HOP + 20, beat(stage.option("hop-every")));
        next = stage.warn() + every;
        float turn = stage.random.nextFloat() * 6.28f;
        slots = new float[6][];
        for (int i = 0; i < 6; i++) slots[i] = around(i, 6, RING, turn);
        dolls = new Bone[count];
        sizes = new float[count];
        at = new int[count];
        from = new int[count];
        int[] order = shuffled(6);
        for (int k = 0; k < count; k++) {
            sizes[k] = (0.55f + 0.85f * k / Math.max(1, count - 1)) * Math.min(1.2f, size);
            at[k] = from[k] = order[k];
            float s = sizes[k];
            points.add("doll" + k, slots[at[k]][0], 1.2f, slots[at[k]][1], 0.5f + 0.3f * s, 1);
            Bone d = dolls[k] = bone();
            String coat = COATS[(k * 5 + 1) % COATS.length];
            FluffyShapes.disc(d, coat, 0, 0.3f * s, 0, 0.75f * s, 0.6f * s);
            FluffyShapes.ball(d, coat, 0, 0.85f * s, 0, 0.72f * s);
            FluffyShapes.add(d, "white_concrete", 0, 0.8f * s, 0.62f * s, 0.75f * s, 0.75f * s, 0.2f * s);
            FluffyShapes.add(d, "pink_concrete", 0, 0.8f * s, 0.74f * s, 0.25f * s, 0.25f * s, 0.06f * s);
            FluffyShapes.disc(d, "gold_block", 0, 1.33f * s, 0, 0.55f * s, 0.12f * s);
            FluffyShapes.catHead(d, 1.82f * s, 0.5f * s, coat, "pink_concrete", "lime_concrete");
        }
    }

    private int[] shuffled(int n) {
        int[] order = new int[n];
        for (int i = 0; i < n; i++) order[i] = i;
        for (int i = n - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        return order;
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return count * 60 + 170;
    }

    @Override
    protected String task() {
        return "Tap the kittens: smallest first";
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now - hopAt >= HOP) struck = id;
    }

    @Override
    protected void work(int t, Frame f) {
        if (struck == null) return;
        String id = struck;
        struck = null;
        int k = Integer.parseInt(id.substring(4));
        float x = slots[at[k]][0], z = slots[at[k]][1];
        int standing = standing();
        if (points.strikeInOrder(id, t)) {
            f.sound("block.note_block.pling", x, 1.5f, z, 3f, 0.7f + 0.2f * (count - standing));
            f.sound("block.wood.break", x, 1, z, 2f, 1.6f);
            f.particle("POOF", x, 1, z, 14, 0.4f);
            FluffyShapes.confetti(f, x, 1.6f, z, 0.7f, 6);
        } else if (standing() > standing) {
            f.sound("block.note_block.didgeridoo", x, 1.5f, z, 3f, 1.2f);
            f.particle("ANGRY_VILLAGER", x, 3, z, 6, 0.5f);
            f.notice("Too big! Start again", 0xFF5555);
        }
    }

    private int standing() {
        int n = 0;
        for (int k = 0; k < count; k++) if (!points.broken("doll" + k)) n++;
        return n;
    }

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    private void hop(int t) {
        hopAt = t;
        int[] order = shuffled(6);
        boolean[] taken = new boolean[6];
        for (int k = 0; k < count; k++) from[k] = at[k];
        int used = 0;
        for (int k = 0; k < count; k++) {
            if (points.broken("doll" + k)) continue;
            while (taken[order[used]]) used++;
            at[k] = order[used];
            taken[order[used]] = true;
            float x = slots[at[k]][0], z = slots[at[k]][1];
            points.move("doll" + k, x, 1.2f, z);
            int land = t + HOP;
            float pace = 0.22f * stage.speed();
            dangers.add(land, land + (int) (3.4f / pace),
                    tick -> new Hit.Ring(x, z, 0.6f + (tick - land) * pace, 0.5f, 0, 0.55f));
        }
    }

    @Override
    protected void pose(int t, Frame f) {
        if (!succeeded() && t >= next && t + HOP + 10 < deadline()) {
            hop(t);
            next = t + every;
            f.sound("entity.cat.purreow", 0, 2, 0, 2f, 1.5f);
        }
        boolean hopping = t - hopAt < HOP;
        if (!succeeded() && !hopping) points.declare(f);
        float rise = smooth(t / 16f);
        float k01 = hopping ? (t - hopAt) / (float) HOP : 1;
        for (int k = 0; k < count; k++) {
            Frame.State doll = f.bone(dolls[k]);
            float x = lerp(slots[from[k]][0], slots[at[k]][0], smooth(k01));
            float z = lerp(slots[from[k]][1], slots[at[k]][1], smooth(k01));
            float y = hopping ? sin(k01 * Math.PI) * 3 : Math.abs(sin(t * 0.12 + k)) * 0.08f;
            float face = (float) Math.atan2(stage.target.pos.x - x, stage.target.pos.z - z);
            doll.at(x, y - 3.5f * (1 - rise), z).rotY(face).rotZ(hopping ? 0 : 0.07 * sin(t * 0.15 + k * 2));
            if (points.broken("doll" + k)) doll.hide();
            if (hopping && t - hopAt == HOP - 1) {
                f.sound("block.wood.fall", x, 0, z, 2f, 0.7f + 0.1f * (count - k));
                f.particle("CLOUD", x, 0.2f, z, 8, 0.6f);
            }
        }
        for (Hit hit : hazards(t)) {
            if (hit instanceof Hit.Ring ring && t % 2 == 0) {
                for (int i = 0; i < 10; i++) {
                    double a = Math.PI * 2 * i / 10;
                    f.dust(0xFFC0E0, ring.x() + sin(a) * ring.radius(), 0.2f, ring.z() + cos(a) * ring.radius(), 1,
                            0.1f, 1.3f);
                }
            }
        }
        if (t == 6) f.sound("block.note_block.xylophone", 0, 2, 0, 3f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        return points.coach(me, "Next smallest");
    }
}
