package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;

/**
 * Cables on a server rack rear up and lash down where you stand. Step aside, then watch the one on the
 * floor: it is yanked back toward you and has to be hopped.
 */
public class LiveWires extends Quick {
    private static final float RACK = 9.5f, LONG = 17;

    private int lashes, length;
    private float swing, width, pace;
    private int[] lift, strike, yank;
    private float[] way, turn;
    private final Nimble nimble = new Nimble(26);
    private Bone rack;
    private Bone[] cables;

    @Override
    protected void build() {
        lashes = Math.round(stage.option("lashes"));
        swing = stage.option("swing");
        width = stage.option("cable-width") * stage.size();
        pace = Math.max(0.025f, Math.min(0.045f, 0.035f * stage.speed()));
        lift = new int[lashes];
        strike = new int[lashes];
        yank = new int[lashes];
        way = new float[lashes];
        turn = new float[lashes];
        int at = Math.max(2, stage.warn() - notice() + 4);
        for (int i = 0; i < lashes; i++) {
            lift[i] = at;
            strike[i] = at + notice();
            yank[i] = strike[i] + 1 + Math.max(24, notice());
            at = yank[i] + Math.max(6, ticks(10));
        }
        length = yank[lashes - 1] + sweep() + 16;
        rack = bone();
        rack.add(box("black_concrete", 0, 2.2f, RACK + 0.7f, 3.4f, 4.4f, 1.2f));
        for (int row = 0; row < 7; row++) {
            rack.add(box("gray_concrete", 0, 0.5f + row * 0.58f, RACK + 0.08f, 3.0f, 0.4f, 0.1f));
            for (int k = 0; k < 3; k++) {
                rack.add(box((row + k) % 3 == 0 ? "sea_lantern" : "verdant_froglight", -1.2f + k * 0.35f, 0.5f + row * 0.58f,
                        RACK, 0.14f, 0.14f, 0.08f));
            }
            rack.add(box("iron_bars", 0.6f, 0.5f + row * 0.58f, RACK, 1.4f, 0.36f, 0.04f));
        }
        cables = new Bone[2];
        for (int i = 0; i < 2; i++) {
            cables[i] = bone();
            for (int k = 0; k < 16; k++) {
                cables[i].add(box(k % 4 == 3 ? "yellow_concrete" : "black_concrete", sin(k * 1.3f) * 0.06f, 0.2f, k + 0.5f,
                        0.34f, 0.34f, 1.02f));
            }
            cables[i].add(box("iron_block", 0, 0.24f, 16.4f, 0.75f, 0.45f, 0.8f));
            for (int s = -1; s <= 1; s += 2) cables[i].add(box("gold_block", s * 0.18f, 0.24f, 17f, 0.12f, 0.12f, 0.5f));
        }
        yard(Fence.circle(0, 0, 6));
    }

    private int sweep() {
        return (int) Math.ceil(swing / pace);
    }

    @Override
    public int duration() {
        return length;
    }

    private float[] tip(float heading) {
        return off(0, RACK, heading, LONG);
    }

    @Override
    protected void paint(int t, Frame f) {
        pose(f, rack).at(0, -5 * (1 - smooth(t / 14f)), 0);
        for (int i = 0; i < lashes; i++) {
            if (t == lift[i]) {
                way[i] = towards(0, RACK, px(), pz());
                float[] end = tip(way[i]);
                plan(strike[i], 4, new Hit.Lane(0, RACK, end[0], end[1], width, 0, FULL));
                f.sound("block.respawn_anchor.charge", 0, 1, RACK, 2.5f, 1.5f);
            }
            if (t == strike[i] + 1) {
                // Yanked toward whichever side you went
                float went = wrap(towards(0, RACK, px(), pz()) - way[i]);
                turn[i] = went < 0 ? -1 : 1;
                for (int k = 0; k <= sweep(); k++) {
                    float[] end = tip(way[i] + turn[i] * Math.min(swing, k * pace));
                    plan(yank[i] + k, 1, new Hit.Lane(0, RACK, end[0], end[1], 0.6f, 0, 0.4f));
                }
            }
        }
        hide(f, cables);
        for (int i = 0; i < lashes; i++) {
            Bone cable = cables[i % 2];
            boolean followed = i + 2 < lashes && t >= lift[i + 2];
            if (t < lift[i] || followed || t > yank[i] + sweep() + 14) continue;
            float lifted = 0;
            if (t < strike[i] - 3) lifted = 0.6f * smooth((t - lift[i]) / 14f);
            else if (t < strike[i]) lifted = 0.6f * (strike[i] - t) / 3f;
            float heading = way[i] + turn[i] * Math.max(0, Math.min(swing, (t - yank[i]) * pace));
            float shake = t >= yank[i] - 8 && t < yank[i] ? sin(t * 2.7f) * 0.03f : 0;
            pose(f, cable).at(0, 0, RACK).rotY(heading + shake).rotX(-lifted).scale(1, 1, smooth((t - lift[i]) / 8f));
            float[] end = off(0, RACK, heading, LONG * (float) Math.cos(lifted));
            if (t % 3 == 0 && t < strike[i]) f.particle("ELECTRIC_SPARK", end[0], 0.4f + LONG * sin(lifted), end[1], 5, 0.3f);
            if (t == strike[i]) {
                f.sound("entity.generic.explode", px(), 0.5f, pz(), 1f, 1.6f);
                f.sound("item.mace.smash_ground_heavy", px(), 0.5f, pz(), 1.5f, 1.2f);
                for (float far = 3; far < LONG; far += 1.6f) {
                    float[] p = off(0, RACK, way[i], far);
                    f.particle("ELECTRIC_SPARK", p[0], 0.4f, p[1], 6, 0.3f);
                }
            }
            if (t == yank[i] - 8) {
                f.sound("block.tripwire.click_on", 0, 1, RACK, 3f, 0.6f);
                f.sound("block.sculk_sensor.clicking", 0, 1, RACK, 2f, 1.4f);
            }
            if (t == yank[i]) f.sound("entity.player.attack.sweep", 0, 0.5f, 0, 3f, 0.7f);
            if (t >= yank[i] && t <= yank[i] + sweep() && t % 2 == 0) {
                for (float far = 6; far < LONG; far += 2.5f) {
                    float[] p = off(0, RACK, heading, far);
                    f.particle("CRIT", p[0], 0.2f, p[1], 3, 0.2f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return nimble.advise(t, me, this::at, fence(t), Coach.NONE);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
