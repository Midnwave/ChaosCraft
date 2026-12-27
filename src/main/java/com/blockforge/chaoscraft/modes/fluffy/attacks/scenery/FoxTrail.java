package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * A sly fox has walked a trail of giant paw prints. Watch the order they light up, then tread them in
 * that order from memory while acorns rain out of the trees. One wrong print and it starts over.
 */
final class FoxTrail extends FluffyJob {
    private static final float OUT = 8.5f;
    private static final int ACORNS = 6;

    private Bone trees;
    private Bone[] prints, lit, pips, acorns;
    private float[][] at;
    private int[] order;
    private final float[][] fall = new float[ACORNS][];
    private int count, every, shownUntil, dropped, progress;
    private int standing = -1;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("prints"));
        every = beat(stage.option("acorn-every"));
        shownUntil = stage.warn() + Math.round(stage.option("show-ticks"));

        float turn = stage.random.nextFloat() * 6.28f;
        at = new float[count][];
        order = new int[count];
        for (int i = 0; i < count; i++) {
            at[i] = around(i, count, OUT, turn);
            order[i] = i;
        }
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int keep = order[i];
            order[i] = order[j];
            order[j] = keep;
        }

        trees = bone();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6 + turn + 0.5;
            float x = sin(a) * 13.4f, z = cos(a) * 13.4f;
            FluffyShapes.add(trees, "spruce_log", x, 2.2f, z, 0.9f, 4.4f, 0.9f);
            FluffyShapes.ball(trees, "orange_wool", x, 5.4f, z, 1.6f);
            FluffyShapes.ball(trees, "red_wool", x + 0.8f, 4.7f, z + 0.4f, 0.9f);
        }

        prints = new Bone[count];
        lit = new Bone[count];
        pips = new Bone[count];
        for (int i = 0; i < count; i++) {
            prints[i] = paw("brown_concrete");
            lit[i] = paw("ochre_froglight");
        }
        for (int i = 0; i < count; i++) {
            int print = order[i];
            Bone b = bone();
            pips[print] = b;
            for (int n = 0; n <= i; n++) FluffyShapes.add(b, "sea_lantern", 0, n * 0.55f, 0, 0.4f, 0.4f, 0.4f);
        }
        acorns = new Bone[ACORNS];
        for (int i = 0; i < ACORNS; i++) {
            acorns[i] = bone();
            FluffyShapes.ball(acorns[i], "brown_wool", 0, 0.7f, 0, 0.75f);
            FluffyShapes.add(acorns[i], "spruce_planks", 0, 1.35f, 0, 1.3f, 0.45f, 1.3f);
            FluffyShapes.add(acorns[i], "spruce_log", 0, 1.75f, 0, 0.18f, 0.45f, 0.18f);
        }
    }

    private Bone paw(String block) {
        Bone b = bone();
        FluffyShapes.disc(b, block, 0, 0.05f, -0.15f, 0.7f, 0.1f);
        for (int i = 0; i < 4; i++) {
            float x = (i - 1.5f) * 0.48f;
            FluffyShapes.disc(b, block, x, 0.05f, i == 0 || i == 3 ? 0.55f : 0.85f, 0.22f, 0.1f);
        }
        return b;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("prints") * 80 + stage.option("show-ticks") * stage.speed() + 160);
    }

    @Override
    protected String task() {
        return "Watch the trail, then tread it in order";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int on = -1;
        for (Actor actor : stage.actors) {
            for (int i = 0; i < count; i++) {
                if (actor.air < 1.3f && actor.distanceXZ(at[i][0], at[i][1]) <= 1.3f) on = i;
            }
        }
        if (on >= 0 && on != standing) {
            if (on == order[progress]) {
                progress++;
                f.sound("block.note_block.chime", at[on][0], 1, at[on][1], 3f, 0.8f + 0.2f * progress);
                f.particle("WAX_ON", at[on][0], 0.6f, at[on][1], 20, 0.8f);
            } else if (!treaded(on)) {
                progress = 0;
                shownUntil = Math.max(shownUntil, t + 45);
                f.sound("entity.fox.screech", at[on][0], 1, at[on][1], 3f, 1.1f);
                f.particle("SMOKE", at[on][0], 0.6f, at[on][1], 30, 0.8f);
                f.notice("Wrong print! Start over", 0xFF5555);
            }
        }
        standing = on;
    }

    private boolean treaded(int print) {
        for (int i = 0; i < progress; i++) {
            if (order[i] == print) return true;
        }
        return false;
    }

    @Override
    protected boolean done() {
        return progress >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(trees).at(0, -7 * (1 - rise), 0);
        boolean showing = t < shownUntil && !succeeded();
        // The trail lights up one print after another while it is being shown
        int flash = showing ? order[Math.floorMod(t / 9, count + 1) % count] : -1;
        boolean gap = Math.floorMod(t / 9, count + 1) == count;
        for (int i = 0; i < count; i++) {
            float yaw = (float) Math.atan2(at[i][0], at[i][1]);
            boolean glow = succeeded() || treaded(i) || showing && !gap && flash == i;
            Frame.State plain = f.bone(prints[i]).at(at[i][0], 0, at[i][1]).rotY(yaw).scale(rise * 1.1f);
            Frame.State bright = f.bone(lit[i]).at(at[i][0], 0.02f, at[i][1]).rotY(yaw).scale(rise * 1.15f);
            if (glow) plain.hide();
            else bright.hide();
            Frame.State pip = f.bone(pips[i]).at(at[i][0], 1.9f + sin(t * 0.1 + i) * 0.1f, at[i][1]);
            if (!showing) pip.hide();
        }
        if (showing && !gap && t % 9 == 0) {
            int step = Math.floorMod(t / 9, count + 1);
            f.sound("block.note_block.bell", at[flash][0], 2, at[flash][1], 3f, 0.8f + 0.2f * step);
        }

        double roam = t * 0.035;
        f.prop("fox", "mob:fox", sin(roam) * 3.4f, 0, cos(roam) * 3.4f, (float) (roam + Math.PI / 2), 1.6f);

        if (succeeded()) {
            for (Bone acorn : acorns) f.bone(acorn).hide();
            return;
        }
        if (t >= stage.warn() - 16 && (t - stage.warn() + 16) % every == 0) {
            Actor who = stage.actors.get(dropped % stage.actors.size());
            float[] spot = aim(who, 0.5f);
            int lands = t + 24;
            fall[dropped++ % ACORNS] = new float[]{spot[0], spot[1], lands};
            dangers.add(lands, lands + 3, new Hit.Circle(spot[0], spot[1], 1.2f * size, 0, 2.5f));
        }
        for (int i = 0; i < ACORNS; i++) {
            float[] drop = fall[i];
            if (drop == null || t > drop[2] + 10) {
                f.bone(acorns[i]).hide();
                continue;
            }
            float left = clamp01((drop[2] - t) / 24f);
            f.bone(acorns[i]).at(drop[0], left * left * 11 + left * 2, drop[1]).rotZ(left * 2).scale(size);
            if (t == (int) drop[2]) {
                f.sound("block.wood.break", drop[0], 0, drop[1], 2f, 0.7f);
                f.particle("POOF", drop[0], 0.3f, drop[1], 14, 0.8f);
            }
        }
        if (t % 6 == 0) f.particle("CHERRY_LEAVES", 0, 5, 0, 10, 7);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || progress >= count) return Coach.NONE;
        float[] next = at[order[progress]];
        return Coach.run(next[0], next[1], "Tread print " + (progress + 1));
    }
}
