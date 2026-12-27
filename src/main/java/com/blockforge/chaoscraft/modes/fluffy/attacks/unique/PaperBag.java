package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * "Breathe into a paper bag." You are the one in the bag. It crumples in as it breathes, then swells out
 * with a hiccup that bursts in the middle: stay between the paper and the pop, and hop the scraps.
 */
final class PaperBag extends FluffyYard {
    private static final float WIDE = 10;
    private static final float TIGHT = 3.4f;
    private static final int WALLS = 20;
    private static final int SCRAPS = 4;

    private final Bone[] walls = new Bone[WALLS];
    private final Bone[] scraps = new Bone[SCRAPS];
    private final float[][] rolling = new float[SCRAPS][];
    private int breaths, period, sent;
    private float middle;

    @Override
    protected float yard() {
        return 10.5f;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("breaths")) * period() + 30;
    }

    private int period() {
        return Math.max(68, beat(stage.option("breath-ticks")));
    }

    @Override
    protected void edge(Bone bone) {
        // The bag itself is the fence
    }

    @Override
    protected void make() {
        breaths = Math.round(stage.option("breaths"));
        period = period();
        middle = Math.max(3.8f, Math.min(5.2f, 4.4f * size));
        for (int i = 0; i < WALLS; i++) {
            Bone b = walls[i] = bone();
            float fold = i % 2 == 0 ? 0.2f : -0.2f;
            b.add(FluffyShapes.box(i % 2 == 0 ? "stripped_birch_wood" : "birch_planks", 0, 2.4f, 0.35f, 1, 4.8f, 0.15f)
                    .rotX(fold * 0.3));
            FluffyShapes.add(b, "stripped_birch_log", 0, 5.0f, 0.3f, 0.6f, 0.4f, 0.2f);
        }
        for (int i = 0; i < SCRAPS; i++) {
            scraps[i] = bone();
            for (int n = 0; n < 3; n++) {
                scraps[i].add(FluffyShapes.box("birch_planks", 0, 0, 0, 0.55f, 0.55f, 0.55f).rotY(n * 0.55).rotX(n * 0.8));
            }
        }
        int start = stage.warn();
        plan(start, start + breaths * period, t -> Hit.outside(0, 0, radius(t), 0, 4));
        for (int i = 0; i < breaths; i++) {
            int pop = start + i * period + period * 3 / 4;
            plan(pop, pop + 4, new Hit.Circle(0, 0, middle, 0, 4));
        }
    }

    /** Wide, then crumpled to its tightest halfway through a breath, then wide again. */
    private float radius(int t) {
        int since = t - stage.warn();
        if (since < 0 || since >= breaths * period) return WIDE;
        float part = since % period / (float) period;
        return TIGHT + (WIDE - TIGHT) * (0.5f + 0.5f * cos(Math.PI * 2 * part));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10.5f);
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 16f);
        int since = t - stage.warn();
        boolean live = since >= 0 && since < breaths * period;
        float r = radius(t);
        float wide = (float) (2 * Math.PI * r / WALLS) * 1.08f;
        for (int i = 0; i < WALLS; i++) {
            double a = Math.PI * 2 * i / WALLS;
            f.bone(walls[i]).at(sin(a) * r, -5 * (1 - rise), cos(a) * r).rotY(a).scale(wide, 1, 1);
        }
        if (live) {
            int phase = since % period;
            // It is the oldest cure there is: every whole breath in the bag takes one hiccup away
            if (phase == period - 1) Hics.cure(stage);
            if (phase == 2) f.sound("entity.ghast.ambient", 0, 3, 0, 1.5f, 0.6f);
            if (phase == 2) f.notice("...breathing in", 0xE8D8B0);
            if (phase == period * 3 / 4 - 24) {
                f.sound("entity.fox.sniff", 0, 2, 0, 3f, 1.2f);
                f.notice("hic... get out of the middle!", 0xFF9AD5);
            }
            if (phase == period * 3 / 4) {
                Hics.hic(f, 0, 2, 0);
                f.sound("entity.generic.explode", 0, 1, 0, 1.6f, 1.6f);
                f.particle("EXPLOSION", 0, 1, 0, 8, middle * 0.5f);
                f.particle("POOF", 0, 0.5f, 0, 60, middle * 0.6f);
            }
            // A scrap torn off the side rolls across on the way in
            if (phase == 8) {
                Actor who = stage.actors.get(sent % stage.actors.size());
                float x = who.pos.x, z = who.pos.z, out = (float) Math.hypot(x, z);
                // Aimed where the paper will have herded them, and rolling across the way they move
                if (out > 0.5f) {
                    float most = Math.max(1, radius(t + 24) - 0.8f);
                    if (out > most) {
                        x *= most / out;
                        z *= most / out;
                    }
                }
                double a = out > 0.5f ? Math.atan2(x, z) + (stage.random.nextBoolean() ? 1 : -1) * Math.PI / 2
                        : stage.random.nextDouble() * Math.PI * 2;
                float ux = sin(a), uz = cos(a);
                float pace = Math.max(0.28f, 0.34f * stage.speed());
                float[] roll = {x, z, ux, uz, t + 24, pace};
                rolling[sent++ % SCRAPS] = roll;
                plan(t + 14, t + 24 + (int) (8 / pace), tick -> {
                    float gone = (tick - roll[4]) * pace;
                    return new Hit.Circle(roll[0] + ux * gone, roll[1] + uz * gone, 0.6f, 0, 0.7f);
                });
            }
        }
        for (int i = 0; i < SCRAPS; i++) {
            float[] roll = rolling[i];
            Frame.State scrap = f.bone(scraps[i]);
            if (roll == null || t < roll[4] - 10 || t > roll[4] + 8 / roll[5]) {
                scrap.hide();
                continue;
            }
            float gone = (t - roll[4]) * roll[5];
            scrap.at(roll[0] + roll[2] * gone, 0.45f, roll[1] + roll[3] * gone).rotX(t * 0.35).rotY(t * 0.1);
            if (t % 5 == 0) f.sound("item.book.page_turn", roll[0] + roll[2] * gone, 0, roll[1] + roll[3] * gone, 2f, 0.7f);
        }
        if (t % 4 == 0 && live) {
            int to = period * 3 / 4 - since % period;
            if (to > 0 && to < 30) {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    f.dust(0xFF55AA, sin(a) * middle, 0.15f, cos(a) * middle, 1, 0, 1.4f);
                }
            }
        }
    }

    private boolean popping(int t) {
        int since = t - stage.warn();
        if (since < 0 || since >= breaths * period) return false;
        int phase = since % period - period * 3 / 4;
        return phase >= 0 && phase < 4;
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Work back from a few seconds ahead: how far out may you be now and still make everything?
        float near = 0, far = WIDE;
        float pace = 0.24f;
        for (int k = 50; k >= 1; k--) {
            far = Math.min(radius(t + k) - 0.45f, far + pace);
            near = Math.max(popping(t + k) ? middle + 0.45f : 0, near - pace);
        }
        float out = (float) Math.hypot(me.pos.x, me.pos.z);
        float keep = near > far ? (near + far) / 2
                : Math.max(near, Math.min(far, Math.max(1, Math.min(middle + 0.8f, far - 0.3f))));
        double a = out < 0.2f ? 0 : Math.atan2(me.pos.x, me.pos.z);
        boolean jump = false;
        // Leave the ground two ticks before a scrap reaches your feet
        for (int k = 1; k <= 2 && me.air <= 0.001f; k++) {
            for (Hit hit : at(t + k)) {
                jump |= hit instanceof Hit.Circle scrap && scrap.radius() < 1
                        && me.distanceXZ(scrap.x(), scrap.z()) < scrap.radius() + Actor.RADIUS + 0.05f;
            }
        }
        float x = sin(a) * keep, z = cos(a) * keep;
        // In the air, stay put if there is room: drifting along with a scrap keeps you over it
        boolean safe = out >= near && out <= far - 0.2f;
        if (me.distanceXZ(x, z) < 0.25f || me.air > 0.001f && safe) return jump ? Coach.jumpNow() : Coach.NONE;
        Coach coach = Coach.run(x, z, "Between the paper and the middle");
        return jump ? coach.andJump() : coach;
    }
}
