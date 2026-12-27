package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * Two plush twins, one at each end, take turns sending you their hiccup in a bubble. Punch it and the
 * hiccup is theirs again. While one blows, the other stamps a wave along the floor.
 */
final class SendItBack extends FluffyJob {
    private static final float FAR = 9.5f;

    private final Bone[] twins = new Bone[2];
    private Bone bubble;
    private Tasks.Volley shot;
    private int need, got, flight, side, nextShot, gotAt = -100;
    private float toX, toZ;
    private Actor puncher;

    @Override
    protected void make() {
        size = stage.size();
        need = Math.round(stage.option("returns"));
        flight = Math.max(26, beat(stage.option("flight-ticks")));
        nextShot = stage.warn() - 4;
        side = stage.random.nextInt(2);

        String[][] fur = {{"pink_wool", "white_wool"}, {"light_blue_wool", "white_wool"}};
        for (int i = 0; i < 2; i++) {
            twins[i] = bone();
            Hics.plush(twins[i], 1.4f, fur[i][0], fur[i][1]);
            Hics.ears(twins[i], 1.4f, fur[i][0], i == 0 ? 0.3f : 0.55f, i == 0 ? 1.3f : 0.55f);
        }
        bubble = bone();
        FluffyShapes.ball(bubble, "pink_stained_glass", 0, 0, 0, 0.75f);
        FluffyShapes.ball(bubble, "magenta_concrete", 0, 0, 0, 0.3f);
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((need * 130 + 100) * Math.min(1.2f, stage.speed()));
    }

    @Override
    protected String task() {
        return "Punch each hiccup back where it came from";
    }

    private float end(int which) {
        return which == 0 ? FAR : -FAR;
    }

    @Override
    public void onStrike(String id, Actor by) {
        puncher = by;
    }

    @Override
    protected void work(int t, Frame f) {
        if (puncher == null) return;
        if (shot != null && shot.strike(t)) {
            stage.release(puncher);
            f.sound("block.note_block.cow_bell", toX, 1, toZ, 3f, 1.6f);
            f.sound("entity.puffer_fish.blow_up", toX, 1, toZ, 2f, 1.8f);
        }
        puncher = null;
    }

    @Override
    protected boolean done() {
        return got >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && shot == null && t >= nextShot && t + flight < deadline()) {
            float[] spot = aim(stage.target, 3);
            toX = spot[0];
            toZ = Math.max(-5, Math.min(5, spot[1]));
            shot = new Tasks.Volley(0, 3.2f, end(side), toX, toZ, t, flight, 9999);
            Hics.hic(f, 0, 4, end(side));
            // The other one stamps while this one blows
            int start = t + beat(10);
            float from = end(1 - side), grow = Hics.ripple(0.3f, stage.speed());
            dangers.add(start, start + (int) (19 / grow),
                    tick -> new Hit.Ring(0, from, 1.5f + (tick - start) * grow, 0.6f, 0, 0.7f));
        }
        Frame.State orb = f.bone(bubble);
        if (shot == null || succeeded()) orb.hide();
        else {
            boolean landed = shot.update(f, t);
            float[] at = shot.at(t);
            float swell = size * (1 + sin(t * 0.5) * 0.08f);
            orb.at(at[0], at[1], at[2]).rotY(t * 0.2).scale(swell);
            f.particle("BUBBLE_POP", at[0], at[1], at[2], 3, 0.3f);
            if (!shot.returning() && t % 3 == 0) {
                f.warn(new Hit.Circle(toX, toZ, 1.5f * size, 0, 3), 0xFF55AA);
            }
            if (landed) {
                f.hit(new Hit.Circle(toX, toZ, 1.5f * size, 0, 3));
                f.sound("entity.puffer_fish.blow_out", toX, 1, toZ, 3f, 0.8f);
                f.particle("BUBBLE_POP", toX, 1, toZ, 50, 1.2f);
                next(t);
            } else if (shot.returned() > 0) {
                got++;
                gotAt = t;
                f.sound("entity.generic.explode", 0, 3, end(side), 1.5f, 1.8f);
                f.particle("HEART", 0, 5, end(side), 6, 1f);
                f.notice(got + " / " + need + " sent back", 0x7CFF6B);
                next(t);
            }
        }
        for (int i = 0; i < 2; i++) {
            // Whoever last had one back is swelling and jumping with it
            float swell = 1 + 0.06f * ((got + (i == side ? 1 : 0)) / 2);
            float jump = i != side && t - gotAt < 12 ? Hics.hop(t - gotAt, 12) * 1.2f : 0;
            f.bone(twins[i]).at(0, -6 * (1 - rise) + jump, end(i) + (i == 0 ? 1.6f : -1.6f))
                    .rotY(i == 0 ? Math.PI : 0).scale(swell);
        }
        if (t % 2 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Ring wave)) continue;
                for (int i = 0; i < 40; i++) {
                    double a = Math.PI * 2 * i / 40;
                    float x = wave.x() + sin(a) * wave.radius(), z = wave.z() + cos(a) * wave.radius();
                    if (Math.hypot(x, z) <= yardRadius()) f.dust(0xFFD23F, x, 0.25f, z, 1, 0, 1.6f);
                }
            }
        }
    }

    private void next(int t) {
        shot = null;
        side = 1 - side;
        nextShot = t + beat(14);
    }

    @Override
    protected Coach job(int t, Actor me) {
        return shot == null ? Coach.NONE : shot.coach(me, t, "Stand under it and punch");
    }
}
