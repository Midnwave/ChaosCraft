package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * "Have a drink of water." Carry glass after glass to a baby elephant whose hiccups blow rings of
 * bubbles at head height. A hop spills the glass, so duck the rings and walk round the splashes.
 */
final class SippyCup extends FluffyJob {
    private static final float MOUTH = 6.5f;

    private Bone elephant, trunk;
    private Bone[] tables, glasses, blobs;
    private float[][] spots;
    private boolean[] delivered;
    private final float[][] splash = new float[3][];
    private int count, every, next, holding = -1, holder, spilledAt = -100, hics, hicAt = -100;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("glasses"));
        every = Math.max(34, beat(stage.option("hic-every")));
        next = stage.warn() + 6;

        elephant = bone();
        FluffyShapes.ball(elephant, "light_gray_wool", 0, 2.2f, 1.2f, 2.3f);
        FluffyShapes.ball(elephant, "light_gray_wool", 0, 4.4f, -0.3f, 1.6f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(elephant, "light_gray_wool", side * 2.4f, 4.7f, 0.2f, 1.8f, 2.4f, 0.3f);
            FluffyShapes.add(elephant, "pink_wool", side * 2.4f, 4.7f, 0.0f, 1.2f, 1.7f, 0.12f);
            FluffyShapes.add(elephant, "black_concrete", side * 0.6f, 4.9f, -1.85f, 0.3f, 0.4f, 0.14f);
            FluffyShapes.add(elephant, "white_concrete", side * 0.55f, 5.02f, -1.94f, 0.1f, 0.12f, 0.06f);
            FluffyShapes.ball(elephant, "light_gray_wool", side * 1.5f, 0.7f, -0.7f, 0.75f);
        }
        FluffyShapes.ball(elephant, "pink_wool", 0, 6.0f, -0.3f, 0.35f);
        trunk = bone();
        for (int i = 0; i < 6; i++) {
            FluffyShapes.ball(trunk, "light_gray_wool", 0, -i * 0.45f, -i * 0.3f - i * i * 0.04f, 0.5f - i * 0.04f);
        }

        tables = new Bone[count];
        glasses = new Bone[count];
        spots = new float[count][];
        delivered = new boolean[count];
        for (int i = 0; i < count; i++) {
            double a = Math.PI + (i - (count - 1) / 2f) * 0.85 + (stage.random.nextDouble() - 0.5) * 0.2;
            spots[i] = new float[]{sin(a) * 8.2f, cos(a) * 8.2f};
            tables[i] = bone();
            FluffyShapes.disc(tables[i], "pink_concrete", 0, 0.55f, 0, 0.8f, 0.14f);
            FluffyShapes.add(tables[i], "white_concrete", 0, 0.27f, 0, 0.3f, 0.55f, 0.3f);
            glasses[i] = bone();
            FluffyShapes.add(glasses[i], "light_blue_stained_glass", 0, 0.55f, 0, 0.7f, 1.1f, 0.7f);
            FluffyShapes.add(glasses[i], "blue_stained_glass", 0, 0.45f, 0, 0.55f, 0.8f, 0.55f);
            glasses[i].add(FluffyShapes.box("magenta_concrete", 0.15f, 1.25f, 0, 0.1f, 1.0f, 0.1f).rotZ(-0.3));
        }
        blobs = new Bone[splash.length];
        for (int i = 0; i < blobs.length; i++) {
            blobs[i] = bone();
            FluffyShapes.ball(blobs[i], "light_blue_stained_glass", 0, 0, 0, 0.75f);
        }
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((count * 140 + 170) * stage.speed());
    }

    @Override
    protected String task() {
        return "Water for the baby! Don't hop";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (holding < 0) {
            if (t - spilledAt < 16) return;
            for (int i = 0; i < count; i++) {
                for (int a = 0; a < stage.actors.size(); a++) {
                    Actor actor = stage.actors.get(a);
                    if (holding >= 0 || delivered[i] || actor.air > 0.2f
                            || actor.distanceXZ(spots[i][0], spots[i][1]) > 1.3f) continue;
                    holding = i;
                    holder = a;
                    f.sound("item.bottle.fill", spots[i][0], 1, spots[i][1], 2f, 1.2f);
                }
            }
            return;
        }
        if (holder >= stage.actors.size()) {
            holding = -1;
            return;
        }
        Actor actor = stage.actors.get(holder);
        if (actor.air > 0.25f) {
            f.sound("entity.generic.splash", actor.pos.x, 1, actor.pos.z, 2f, 1.4f);
            f.particle("SPLASH", actor.pos.x, 1.5f, actor.pos.z, 30, 0.6f);
            f.notice("You spilt it! Fetch it again", 0xFF5555);
            holding = -1;
            spilledAt = t;
        } else if (actor.distanceXZ(0, MOUTH) <= 2) {
            delivered[holding] = true;
            holding = -1;
            stage.release(actor);
            f.sound("entity.generic.drink", 0, 3, MOUTH, 3f, 0.8f);
            f.particle("HEART", 0, 4, MOUTH, 8, 1f);
        }
    }

    @Override
    protected boolean done() {
        for (boolean one : delivered) {
            if (!one) return false;
        }
        return true;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 20) {
            next = t + every;
            hicAt = t;
            hics++;
            Hics.hic(f, 0, 4, MOUTH);
            int start = t + beat(12);
            float grow = 0.3f * stage.speed();
            float width = 0.6f * size;
            dangers.add(start, start + (int) (20 / grow),
                    tick -> new Hit.Ring(0, MOUTH + 1, 1f + (tick - start) * grow, width, 1.5f, 2.5f));
            if (hics % 2 == 0) {
                float[] spot = aim(stage.target, 0.6f);
                int lands = t + beat(30);
                dangers.add(lands, lands + 3, new Hit.Circle(spot[0], spot[1], 1.3f * size, 0, 3));
                splash[hics / 2 % splash.length] = new float[]{spot[0], spot[1], lands, t};
            }
        }
        float bounce = Hics.hop(t - hicAt, 10) * 0.7f;
        f.bone(elephant).at(0, -7 * (1 - rise) + bounce, MOUTH + 2.6f);
        f.bone(trunk).at(0, 4.3f - 7 * (1 - rise) + bounce, MOUTH + 0.9f)
                .rotX(succeeded() ? -1.2 : sin(t * 0.08) * 0.15);

        for (int i = 0; i < count; i++) {
            f.bone(tables[i]).at(spots[i][0], 0, spots[i][1]).scale(rise);
            Frame.State glass = f.bone(glasses[i]);
            if (delivered[i]) glass.hide();
            else if (holding == i && holder < stage.actors.size()) {
                Actor actor = stage.actors.get(holder);
                glass.at(actor.pos.x, actor.pos.y + 2.2f, actor.pos.z).scale(0.6f);
                if (t % 6 == 0) f.particle("SPLASH", actor.pos.x, actor.pos.y + 2.9f, actor.pos.z, 2, 0.2f);
            } else {
                glass.at(spots[i][0], 0.65f, spots[i][1]).scale(rise);
                if (t % 8 == 0) f.particle("END_ROD", spots[i][0], 2.4f, spots[i][1], 1, 0.1f);
            }
        }
        for (int i = 0; i < blobs.length; i++) {
            float[] b = splash[i];
            Frame.State blob = f.bone(blobs[i]);
            if (b == null || t > b[2] || succeeded()) {
                blob.hide();
                continue;
            }
            float u = clamp01((t - b[3]) / Math.max(1, b[2] - b[3]));
            blob.at(lerp(0, b[0], u), lerp(4, 0.4f, u * u) + sin(Math.PI * u) * 5, lerp(MOUTH, b[1], u));
            if (t == (int) b[2]) {
                f.sound("entity.generic.splash", b[0], 0, b[1], 2f, 0.9f);
                f.particle("SPLASH", b[0], 0.3f, b[1], 60, 1.3f);
            }
        }
        // Bubbles riding each ring, so it can be seen coming at head height
        if (t % 3 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Ring ring)) continue;
                for (int i = 0; i < 28; i++) {
                    double a = Math.PI * 2 * i / 28;
                    float x = ring.x() + sin(a) * ring.radius(), z = ring.z() + cos(a) * ring.radius();
                    if (Math.hypot(x, z) <= yardRadius()) f.dust(0xFF9AD5, x, 1.95f, z, 2, 0.15f, 1.6f);
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (holding >= 0) {
            return stage.actors.indexOf(me) == holder ? Coach.run(0, MOUTH, "Gently... to the baby") : Coach.NONE;
        }
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (!delivered[i] && (best < 0 || me.distanceXZ(spots[i][0], spots[i][1])
                    < me.distanceXZ(spots[best][0], spots[best][1]))) {
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(spots[best][0], spots[best][1], "Fetch a glass");
    }
}
