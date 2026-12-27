package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * The plush ghosts want to give you a fright "to help". They only creep while nobody is looking, so keep
 * your eyes on them and keep backing round. When one of them hics, they all hop closer, looking or not.
 */
final class BooBuddies extends DodgeScript {
    private static final float YARD = 11;
    private static final double SEEN = Math.toRadians(50);

    private Bone[] bodies, grins;
    private float[][] at;
    private int[] back;
    private boolean[] creeping;
    private int count, active, every, hics;
    private float pace, leap;
    /** The way the coach is running. */
    private double heading;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        count = Math.round(stage.option("ghosts"));
        active = Math.round(stage.option("active-ticks"));
        every = Math.max(36, Math.round(stage.option("hic-every") / stage.speed()));
        pace = Math.min(0.19f, stage.option("creep") * stage.speed());
        leap = 2.4f;

        bodies = new Bone[count];
        grins = new Bone[count];
        at = new float[count][];
        back = new int[count];
        creeping = new boolean[count];
        float turn = stage.random.nextFloat() * 6.28f;
        for (int i = 0; i < count; i++) {
            float a = turn + i * 6.2832f / count;
            at[i] = new float[]{sin(a) * 9.5f, cos(a) * 9.5f};
            Bone b = bodies[i] = bone();
            FluffyShapes.ball(b, "white_wool", 0, 1.7f, 0, 0.8f);
            FluffyShapes.add(b, "white_wool", 0, 1.05f, 0, 1.25f, 1.0f, 1.1f);
            for (int n = 0; n < 5; n++) {
                FluffyShapes.add(b, "white_wool", -0.5f + n * 0.25f, 0.45f - (n % 2) * 0.15f, 0, 0.22f, 0.3f, 0.9f);
            }
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(b, "black_concrete", side * 0.27f, 1.85f, 0.78f, 0.2f, 0.3f, 0.1f);
                FluffyShapes.add(b, "pink_concrete", side * 0.52f, 1.55f, 0.66f, 0.24f, 0.14f, 0.1f);
                FluffyShapes.ball(b, "white_wool", side * 0.8f, 1.25f, 0.25f, 0.25f);
                FluffyShapes.add(b, "magenta_wool", side * 0.22f, 2.55f, 0.1f, 0.36f, 0.3f, 0.18f);
            }
            // The face it only pulls while you are not looking
            grins[i] = bone();
            FluffyShapes.add(grins[i], "black_concrete", 0, 1.38f, 0.8f, 0.85f, 0.42f, 0.08f);
            for (int n = 0; n < 4; n++) {
                FluffyShapes.add(grins[i], "quartz_block", -0.3f + n * 0.2f, 1.52f, 0.86f, 0.12f, 0.16f, 0.05f);
                FluffyShapes.add(grins[i], "quartz_block", -0.3f + n * 0.2f, 1.25f, 0.86f, 0.12f, 0.14f, 0.05f);
            }
        }
    }

    @Override
    public int duration() {
        return stage.warn() + active + 20;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private boolean live(int t) {
        return t >= stage.warn() && t < stage.warn() + active;
    }

    private Actor nearest(float x, float z) {
        Actor best = stage.target;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(x, z) < best.distanceXZ(x, z)) best = actor;
        }
        return best;
    }

    /** Ticks into the current hiccup, counted from the first. */
    private int beatAt(int t) {
        return Math.floorMod(t - stage.warn() - every, every);
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 24f);
        boolean hopping = live(t) && t >= stage.warn() + every && beatAt(t) < 8;
        if (live(t) && t >= stage.warn() + every - 22 && beatAt(t) == every - 22) {
            f.sound("entity.fox.sniff", stage.target.pos.x, 2, stage.target.pos.z, 3f, 0.7f);
            f.notice("hic... they're about to hop!", 0xC8E8FF);
        }
        if (live(t) && t >= stage.warn() + every && beatAt(t) == 0) {
            hics++;
            Hics.hic(f, at[hics % count][0], 2, at[hics % count][1]);
            f.sound("entity.allay.hurt", at[hics % count][0], 2, at[hics % count][1], 3f, 0.6f);
        }
        // A proper fright cures hiccups: one that hops right up to your nose and stops short of you
        if (live(t) && t >= stage.warn() + every && beatAt(t) == 8) {
            for (Actor actor : stage.actors) {
                for (int i = 0; i < count; i++) {
                    float far = actor.distanceXZ(at[i][0], at[i][1]);
                    if (t >= back[i] && far < 2.8f * stage.size() && actor.looksAt(at[i][0], at[i][1], SEEN)) {
                        stage.release(actor);
                        f.particle("HEART", actor.pos.x, 2.3f, actor.pos.z, 4, 0.4f);
                        break;
                    }
                }
            }
        }
        for (int i = 0; i < count; i++) {
            float x = at[i][0], z = at[i][1];
            Actor prey = nearest(x, z);
            boolean watched = false;
            for (Actor actor : stage.actors) watched |= actor.looksAt(x, z, SEEN);
            creeping[i] = live(t) && !watched;
            float step = !live(t) || t < back[i] ? 0 : hopping ? leap / 8 : creeping[i] ? pace : 0;
            float dx = prey.pos.x - x, dz = prey.pos.z - z, far = (float) Math.hypot(dx, dz);
            if (step > 0 && far > 0.05f) {
                at[i][0] += dx / far * Math.min(step, far);
                at[i][1] += dz / far * Math.min(step, far);
                x = at[i][0];
                z = at[i][1];
            }
            float yaw = (float) Math.atan2(prey.pos.x - x, prey.pos.z - z);
            boolean gone = t < back[i];
            float y = hopping ? sin(Math.PI * beatAt(t) / 8) * 1.2f : sin(t * 0.12 + i * 2) * 0.12f;
            float scale = stage.size() * rise * (gone || t >= stage.warn() + active ? 0.2f : 1);
            Frame.State body = f.bone(bodies[i]).at(x, y, z).rotY(yaw).scale(scale);
            Frame.State grin = f.bone(grins[i]).at(x, y, z).rotY(yaw).scale(scale);
            if (gone) {
                body.hide();
                grin.hide();
                continue;
            }
            if (!creeping[i]) grin.hide();
            if (creeping[i] && t % 8 == i) f.sound("entity.allay.ambient_without_item", x, 1, z, 1.5f, 0.5f);
            if (!live(t)) continue;
            f.hit(new Hit.Circle(x, z, 0.85f * stage.size(), 0, 3));
            if (!creeping[i] && t % 6 == 0) f.dust(0x9FE8FF, x, 0.2f, z, 3, 0.4f, 1f);
            // Boo! Then it has to float off and start again from the edge
            if (prey.distanceXZ(x, z) < 0.85f * stage.size() + Actor.RADIUS) {
                f.sound("entity.fox.screech", x, 2, z, 3f, 1.8f);
                FluffyShapes.confetti(f, x, 2, z, 0.8f, 8);
                float away = (float) Math.atan2(-prey.pos.x, -prey.pos.z) + (stage.random.nextFloat() - 0.5f);
                at[i][0] = sin(away) * 9.5f;
                at[i][1] = cos(away) * 9.5f;
                back[i] = t + 30;
            }
        }
    }

    /** How well running one way, then bending off it, would go. */
    private float rehearse(int t, Actor me, double a, double bend) {
        float x = me.pos.x, z = me.pos.z, room = 6;
        float[][] ghosts = new float[count][];
        for (int i = 0; i < count; i++) ghosts[i] = at[i].clone();
        for (int k = 1; k <= 60; k++) {
            double heading = k <= 18 ? a : a + bend;
            x += sin(heading) * Sim.SPRINT;
            z += cos(heading) * Sim.SPRINT;
            float out = (float) Math.hypot(x, z);
            if (out > YARD - 0.5f) {
                x *= (YARD - 0.5f) / out;
                z *= (YARD - 0.5f) / out;
            }
            boolean hopping = live(t + k) && t + k >= stage.warn() + every && beatAt(t + k) < 8;
            float step = !live(t + k) ? 0 : hopping ? leap / 8 : pace;
            for (int i = 0; i < count; i++) {
                if (t + k < back[i]) continue;
                float dx = x - ghosts[i][0], dz = z - ghosts[i][1], far = (float) Math.hypot(dx, dz);
                // Sooner matters more than later
                room = Math.min(room, far - 0.85f * stage.size() + k * 0.05f);
                if (far > 0.05f) {
                    ghosts[i][0] += dx / far * Math.min(step, far);
                    ghosts[i][1] += dz / far * Math.min(step, far);
                }
            }
        }
        // All else equal, stay off the fence
        return room - Math.max(0, (float) Math.hypot(x, z) - 7.5f) * 0.25f;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (!live(t + 30)) return Coach.NONE;
        // Try running each way for a few seconds, as if they were never watched, and take the way that
        // keeps the nearest of them furthest off
        float best = -999;
        double chosen = heading;
        for (int n = 0; n < 24 && t % 3 == 0; n++) {
            double a = Math.PI * 2 * n / 24;
            for (double bend : new double[]{0, 1.2, -1.2}) {
                // Holding a course is worth a little, so it does not dither
                float score = rehearse(t, me, a, bend) + (float) Math.cos(a - heading) * 0.15f;
                if (score > best) {
                    best = score;
                    chosen = a;
                }
            }
        }
        heading = chosen;
        float bestX = me.pos.x + sin(heading) * 3, bestZ = me.pos.z + cos(heading) * 3;
        // Look where the most of them, and the nearest of them, can be seen at once
        float lookX = 0, lookZ = 1, most = -1;
        for (int n = 0; n < 24; n++) {
            double a = Math.PI * 2 * n / 24;
            float ux = sin(a), uz = cos(a), sum = 0;
            for (int i = 0; i < count; i++) {
                float dx = at[i][0] - me.pos.x, dz = at[i][1] - me.pos.z, far = Math.max(0.5f, (float) Math.hypot(dx, dz));
                if ((dx * ux + dz * uz) / far > Math.cos(SEEN - 0.1)) sum += 1f / (far * far);
            }
            if (sum > most) {
                most = sum;
                lookX = ux;
                lookZ = uz;
            }
        }
        Coach coach = me.distanceXZ(bestX, bestZ) < 0.4f ? Coach.NONE : Coach.run(bestX, bestZ, "Back away, eyes on them");
        return coach.lookingAt(me.pos.x + lookX * 5, me.pos.z + lookZ * 5);
    }
}
