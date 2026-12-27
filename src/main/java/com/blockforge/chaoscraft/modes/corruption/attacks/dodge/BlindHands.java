package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Infected hands claw out of the floor. They are blind: while they feel about, the slightest movement
 * gives you away, so freeze. When they clench and reach for where you are, get out from under.
 */
public class BlindHands extends Planned {
    private static final int HANDS = 5;

    private final Bone[] hands = new Bone[HANDS];
    private final Bone[] eyes = new Bone[HANDS];
    private final float[][] home = new float[HANDS][2];
    private final float[][] marks = new float[3][2];
    private int cycles, listen, strikeAfter;

    @Override
    protected void build() {
        cycles = Math.round(stage.option("cycles"));
        listen = Math.max(18, ticks(Math.round(stage.option("freeze-ticks"))));
        strikeAfter = Math.max(stage.warn(), 26);
        float s = stage.size();
        for (int i = 0; i < HANDS; i++) {
            double a = 2 * Math.PI * i / HANDS;
            home[i][0] = sin(a) * 7;
            home[i][1] = cos(a) * 7;
            Bone hand = bone();
            hand.add(Glitch.box("sculk", 0, 0.9f * s, 0, 0.6f * s, 1.8f * s, 0.5f * s));
            hand.add(Glitch.box("sculk", 0, 2.1f * s, 0, 1.4f * s, 0.9f * s, 0.55f * s));
            for (int k = 0; k < 4; k++) {
                float x = (k - 1.5f) * 0.37f * s;
                hand.add(Glitch.box("obsidian", x, 2.85f * s, 0, 0.27f * s, 0.75f * s, 0.3f * s));
                hand.add(Glitch.box("crying_obsidian", x, 3.45f * s, 0.14f * s, 0.23f * s, 0.6f * s, 0.26f * s)
                        .rotX(0.35));
                hand.add(Glitch.box("purple_concrete", x, 3.85f * s, 0.36f * s, 0.13f * s, 0.4f * s, 0.13f * s)
                        .rotX(0.8));
            }
            hand.add(Glitch.box("obsidian", 0.95f * s, 2.3f * s, 0.1f * s, 0.3f * s, 0.9f * s, 0.3f * s).rotZ(-0.7));
            hands[i] = hand;
            eyes[i] = bone().add(Glitch.box("sea_lantern", 0, 2.1f * s, 0.3f * s, 0.34f * s, 0.34f * s, 0.1f * s))
                    .add(Glitch.box("black_concrete", 0, 2.1f * s, 0.36f * s, 0.1f * s, 0.3f * s, 0.06f * s));
        }
        for (int c = 0; c < cycles; c++) {
            plan(start(c) + listenFrom(), listen - listenFrom(), new Hit.Motion(0, 0, 12));
        }
        yard(Fence.circle(0, 0, 9));
    }

    private int listenFrom() {
        return 12;
    }

    private int cycle() {
        return listen + strikeAfter + 10;
    }

    private int start(int c) {
        return stage.warn() - listenFrom() + c * cycle();
    }

    @Override
    public int duration() {
        return start(cycles - 1) + cycle() + 4;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - start(0);
        int c = since < 0 ? 0 : Math.min(cycles - 1, since / cycle());
        int into = since < 0 ? since : since - c * cycle();
        boolean feeling = into >= 0 && into < listen;
        boolean reaching = into >= listen && into < listen + strikeAfter + 6;
        if (into == listen) reach(t, f);
        float rise = smooth(t / 18f);
        for (int i = 0; i < HANDS; i++) {
            float x = home[i][0], z = home[i][1], y = -4.5f * (1 - rise);
            float tilt = 0;
            float yaw = (float) Math.atan2(-x, -z);
            if (reaching && i < 3) {
                int in = into - listen;
                float up = smooth(in / (strikeAfter * 0.55f));
                x = lerp(x, marks[i][0], up);
                z = lerp(z, marks[i][1], up);
                float high = 5.2f * up;
                float dive = smooth((in - (strikeAfter - 5f)) / 5f);
                y = lerp(high, 3.6f * stage.size(), dive);
                tilt = (float) Math.PI * smooth((in - strikeAfter * 0.5f) / (strikeAfter * 0.3f));
                if (in > strikeAfter + 3) y = 3.6f * stage.size();
            } else if (feeling) {
                yaw += 0.7f * sin(t * 0.11 + i * 2);
                tilt = 0.3f + 0.25f * sin(t * 0.17 + i);
            }
            Glitch.pose(f, hands[i]).at(x, y, z).rotY(yaw).rotX(tilt);
            if (feeling && into >= listenFrom() - 4) Glitch.pose(f, eyes[i]).at(x, y, z).rotY(yaw).rotX(tilt);
            else f.bone(eyes[i]).hide();
        }
        if (into == 0) {
            f.sound("entity.warden.listening", 0, 2, 0, 3f, 0.8f);
            f.notice("THEY ARE LISTENING: FREEZE", Glitch.CYAN);
        }
        if (feeling && t % 5 == 0) f.particle("SCULK_SOUL", 0, 1, 0, 12, 5f);
        if (into == listen - 1) f.sound("entity.warden.sonic_charge", 0, 2, 0, 1.5f, 1.6f);
    }

    private void reach(int t, Frame f) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        double a = stage.random.nextDouble() * Math.PI * 2;
        float r = 2.1f * stage.size();
        for (int i = 0; i < 3; i++) {
            marks[i][0] = px + (i == 0 ? 0 : sin(a + i * 2.3) * 3.1f);
            marks[i][1] = pz + (i == 0 ? 0 : cos(a + i * 2.3) * 3.1f);
            plan(t + strikeAfter, 3, new Hit.Circle(marks[i][0], marks[i][1], i == 0 ? r : r * 0.8f, 0, 3));
        }
        f.sound("entity.warden.attack_impact", px, 1, pz, 1.5f, 0.6f);
    }
}
