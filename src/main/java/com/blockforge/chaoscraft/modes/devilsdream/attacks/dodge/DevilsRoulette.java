package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * You are standing on the devil's roulette wheel as it turns. A lamp names a colour and every pocket of
 * that colour goes up, while the skull that serves as the ball rattles round at ankle height.
 */
final class DevilsRoulette extends DreamScript {
    private static final float YARD = 8;
    private static final int POCKETS = 12;

    private Bone wheel, spindle, red, black, ball;
    private final Bone[] fires = new Bone[POCKETS];
    private int spins, first, period, way;
    private boolean[] colour;
    private float turned;

    @Override
    protected void build() {
        spins = Math.round(stage.option("spins"));
        first = stage.warn();
        period = lead() + ticks(30) + rest();
        way = stage.random.nextBoolean() ? 1 : -1;
        turned = roll(0, TAU);
        colour = new boolean[spins];
        for (int i = 0; i < spins; i++) colour[i] = stage.random.nextBoolean();

        wheel = bone();
        float slice = TAU / POCKETS;
        for (int i = 0; i < POCKETS; i++) {
            float a = slice * (i + 0.5f);
            String paint = i % 2 == 0 ? "red_concrete" : "black_concrete";
            for (int k = 0; k < 4; k++) {
                float r = 2.4f + k * 1.65f;
                wheel.add(Dream.part(paint, sin(a) * r, 0.03f + (i % 2) * 0.004f, cos(a) * r,
                        (float) (2 * Math.tan(slice / 2) * (r - 0.6f)), 0.05f, 1.66f).rotY(a));
            }
            double edge = slice * i;
            wheel.add(Dream.part("gold_block", sin(edge) * 5, 0.09f, cos(edge) * 5, 0.1f, 0.12f, 6.4f).rotY(edge));
        }
        Dream.ring(wheel, "dark_oak_planks", YARD + 0.6f, 40, 0.8f, 0.5f, 0.25f);
        for (int i = 0; i < POCKETS; i++) {
            fires[i] = bone();
            for (int k = 0; k < 4; k++) {
                float r = 2.5f + k * 1.65f;
                float wide = (float) (Math.tan(slice / 2) * r);
                fires[i].add(Dream.part("orange_stained_glass", 0, 0.9f, r, wide * 1.2f, 1.8f + (k % 2) * 0.6f, 0.7f));
                Dream.box(fires[i], "shroomlight", 0, 0.45f, r, wide * 0.4f, 0.9f, 0.3f);
            }
        }
        spindle = bone();
        Dream.box(spindle, "gold_block", 0, 1.4f, 0, 0.8f, 2.8f, 0.8f);
        Dream.disc(spindle, "polished_blackstone", 1.6f, 0.4f, 0.2f, 5);
        for (int i = 0; i < 4; i++) {
            double a = PI / 2 * i;
            Dream.beam(spindle, "gold_block", 0, 2.2f, 0, sin(a) * 1.6f, 1.8f, cos(a) * 1.6f, 0.22f);
            Dream.orb(spindle, "gold_block", sin(a) * 1.7f, 1.8f, cos(a) * 1.7f, 0.25f);
        }
        red = bone();
        Dream.orb(red, "redstone_block", 0, 0, 0, 0.9f);
        black = bone();
        Dream.orb(black, "coal_block", 0, 0, 0, 0.9f);
        ball = bone();
        Dream.skull(ball, 0, 0, 0, 0.9f);
        hold(Fence.circle(0, 0, YARD));
    }

    private float wheelAt(int t) {
        return turned + way * 0.009f * stage.speed() * t;
    }

    private float[] ballAt(int t) {
        float angle = -way * 0.1f * Math.min(1.5f, stage.speed()) * t;
        return polar(angle, 5 + 2.4f * sin(t * 0.045));
    }

    private int callAt(int i) {
        return first + lead() + i * period;
    }

    private static boolean isRed(int pocket) {
        return pocket % 2 == 0;
    }

    /** The devil bets against you: he names whichever colour will be under your feet when it burns. */
    private void bet(int spin) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        if (Math.hypot(x, z) < 1) return;
        float slice = TAU / POCKETS;
        double on = (Math.atan2(x, z) - wheelAt(callAt(spin))) % TAU;
        if (on < 0) on += TAU;
        colour[spin] = isRed((int) (on / slice) % POCKETS);
        replan();
    }

    @Override
    public int duration() {
        return callAt(spins - 1) + 26;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(8);
        if (t >= callAt(spins - 1) + 8) return hits;
        hits.add(new Hit.Circle(0, 0, 1.7f, 0, 3));
        float[] skull = ballAt(t);
        hits.add(new Hit.Circle(skull[0], skull[1], 0.5f, 0, 0.55f));
        float slice = TAU / POCKETS;
        for (int i = 0; i < spins; i++) {
            int into = t - callAt(i);
            if (into < 0 || into >= 4) continue;
            for (int pocket = 0; pocket < POCKETS; pocket++) {
                if (isRed(pocket) != colour[i]) continue;
                float from = wrap(wheelAt(t) + slice * pocket);
                hits.add(new Hit.Sector(0, 0, 1.7f, YARD + 2, from, from + slice, 0, 2.6f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 16f);
        float spun = wheelAt(t);
        put(f, wheel, 0, -0.6f * (1 - rise), 0).rotY(spun);
        put(f, spindle, 0, -3 * (1 - rise), 0).rotY(spun);
        float[] skull = ballAt(t);
        boolean rolling = t >= first - 14 && t < callAt(spins - 1) + 8;
        Frame.State rolled = put(f, ball, skull[0], 0.4f, skull[1]).rotX(t * 0.5).rotY(t * 0.13);
        if (!rolling) rolled.hide();
        else if (t % 5 == 0) f.sound("block.bone_block.step", skull[0], 0.3f, skull[1], 3, 1.4f);

        int call = 0;
        while (call < spins - 1 && t > callAt(call) + 8) call++;
        boolean named = t >= callAt(call) - lead() && t <= callAt(call) + 8;
        float lampY = 4.2f + sin(t * 0.2) * 0.15f;
        Frame.State lit = put(f, red, 0, lampY, 0).rotY(t * 0.1);
        Frame.State dark = put(f, black, 0, lampY, 0).rotY(t * 0.1);
        if (!named || !colour[call]) lit.hide();
        if (!named || colour[call]) dark.hide();

        int into = t - callAt(call);
        for (int pocket = 0; pocket < POCKETS; pocket++) {
            Frame.State fire = put(f, fires[pocket], 0, 0, 0).rotY(spun + TAU * (pocket + 0.5f) / POCKETS);
            if (into < 0 || into >= 8 || isRed(pocket) != colour[call]) {
                fire.hide();
                continue;
            }
            fire.scale(1, into < 4 ? 1 : 1 - (into - 4) / 4f, 1);
            if (into == 0) {
                float a = spun + TAU * (pocket + 0.5f) / POCKETS;
                f.particle("FLAME", sin(a) * 5, 1, cos(a) * 5, 20, 1);
            }
        }
        for (int i = 0; i < spins; i++) {
            if (t == callAt(i) - lead()) {
                bet(i);
                f.sound("block.bell.use", 0, 4, 0, 3, colour[i] ? 1.4f : 0.6f);
                f.notice(colour[i] ? "RED burns. Get to black" : "BLACK burns. Get to red",
                        colour[i] ? 0xFF3030 : 0xA0A0A0);
            }
            if (t > callAt(i) - lead() && t < callAt(i) && t % 6 == 0) f.sound("block.note_block.hat", 0, 4, 0, 3, 1.6f);
            if (t == callAt(i)) {
                f.sound("entity.blaze.shoot", 0, 1, 0, 3, 0.5f);
                f.sound("item.firecharge.use", 0, 1, 0, 3, 0.5f);
            }
        }
        if (t == 0) f.sound("block.vault.activate", 0, 2, 0, 3, 0.5f);
    }

    /** The ball has to be hopped on the way to the other colour, so each path is walked out. */
    @Override
    public Coach coach(int t, Actor me) {
        return steer(t, me, "Change colour");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
