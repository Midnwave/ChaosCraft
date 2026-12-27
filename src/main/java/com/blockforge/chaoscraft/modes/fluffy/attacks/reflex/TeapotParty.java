package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import org.joml.Vector3f;

/**
 * A floating teapot wants you to stay for tea. A rattling lid means it boils over close by: back off. A
 * tipped pot pours a long way out: cuddle up to it. A whistle means hot steam in the eyes: turn away. And
 * sometimes it changes its mind.
 */
final class TeapotParty extends Reflex {
    private static final int BOIL = 0, POUR = 1, WHISTLE = 2;

    private Bone pot, lid;
    private int rounds, tell, late, slot;
    private float split, potZ;
    private int[] kind;
    private boolean[] fib;
    private float aim;

    @Override
    protected float yard() {
        return sized(6.5f);
    }

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        split = stage.option("reach") * size;
        potZ = 2.2f * size;
        tell = Math.max(19, beat(stage.option("tell-ticks")));
        late = Math.max(15, beat(16));
        slot = tell + 15;
        end = stage.warn() + rounds * slot + 16;
        kind = new int[rounds];
        fib = new boolean[rounds];
        for (int k = 1; k < rounds; k++) {
            kind[k] = stage.random.nextInt(3);
            if (k >= 2 && kind[k] == kind[k - 1] && kind[k] == kind[k - 2]) kind[k] = (kind[k] + 1) % 3;
            fib[k] = kind[k] != WHISTLE && stage.random.nextFloat() < 0.4f;
        }
        pot = bone();
        FluffyShapes.ball(pot, "white_concrete", 0, 0, 0, 1.45f);
        FluffyShapes.add(pot, "pink_concrete", 0, -1.4f, 0, 1.7f, 0.25f, 1.7f);
        FluffyShapes.add(pot, "light_blue_concrete", 0, 0.05f, 0, 2.45f, 0.25f, 2.45f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            FluffyShapes.add(pot, i % 2 == 0 ? "pink_wool" : "yellow_wool", sin(a) * 1.42f, 0.5f, cos(a) * 1.42f,
                    0.35f, 0.35f, 0.35f);
        }
        pot.add(Shapes.beam("white_concrete", new Vector3f(0, -0.3f, 1.2f), new Vector3f(0, 0.5f, 2.2f), 0.55f).ghost());
        pot.add(Shapes.beam("gold_block", new Vector3f(0, 0.5f, 2.2f), new Vector3f(0, 0.95f, 2.45f), 0.4f).ghost());
        FluffyShapes.at(pot, FluffyShapes.turnZ(Shapes.ring("white_concrete", 0.85f, 10, 0.35f, 0.35f, 0),
                Math.PI / 2), 0, 0.1f, -1.85f);
        lid = bone();
        FluffyShapes.disc(lid, "pink_concrete", 0, 0, 0, 0.8f, 0.25f);
        FluffyShapes.ball(lid, "gold_block", 0, 0.35f, 0, 0.28f);
    }

    private int strike(int k) {
        return stage.warn() + tell + k * slot;
    }

    private Hit zone(int what) {
        if (what == BOIL) return new Hit.Circle(0, potZ, split, 0, 3);
        return new Hit.Sector(0, potZ, split, 2 * yard() + 2, (float) -Math.PI, (float) Math.PI, 0, 3);
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Rattle: back off. Tipping: come close. Whistle: look away!", 0xFFB6D5);
        int k = Math.max(0, Math.min(rounds - 1, (t - stage.warn()) / slot));
        int hit = strike(k);
        int d = t - (hit - tell);
        if (d == 0) {
            float[] prey = aim(stage.target, 0);
            aim = heading(prey[0], prey[1] - potZ);
            if (kind[k] == WHISTLE) plan(hit, hit + 6, new Hit.Stare(0, potZ, 0, 0, yard() + 3));
        }
        // Every round's floor outline comes this late, fib or not, or the missing one would give a fib away
        if (kind[k] != WHISTLE && t == hit - late) {
            plan(hit, hit + 3, zone(kind[k]));
            if (fib[k]) {
                f.sound("block.note_block.pling", 0, 3, potZ, 4f, 2f);
                f.particle("WAX_ON", 0, 3.5f, potZ, 25, 1.4f);
            }
        }
        // A fib shows the other one until the last moment
        int shows = fib[k] && t < hit - late ? 1 - kind[k] : kind[k];
        boolean telling = d >= 0 && t < hit + 5;
        float grown = smooth(t / 16f);
        float y = 3.3f * grown - 2 * (1 - grown) + 0.12f * sin(t * 0.1);
        float tilt = telling && shows == POUR ? 0.65f * smooth(d / 8f) : 0;
        float shake = telling && shows == BOIL ? 0.09f * sin(t * 2.6) : 0;
        f.bone(pot).at(shake, y, potZ).rotY(aim).rotX(tilt).rotZ(shake);
        float rattle = telling && shows == BOIL ? Math.abs(sin(t * 1.7)) * 0.55f : 0;
        float[] top = turned(0, potZ, aim, 0, sin(tilt) * 1.5f);
        f.bone(lid).at(top[0], y + 1.45f * cos(tilt) + rattle, top[1]).rotY(aim).rotX(tilt).rotZ(rattle * 0.5);

        if (telling && t < hit && t % 3 == 0) {
            if (shows == BOIL) {
                ring(f, 0xFF4030, 0, 0.15f, potZ, split, 28);
                f.particle("CLOUD", 0, y + 1.7f, potZ, 5, 0.4f);
                f.sound("block.bubble_column.upwards_inside", 0, 2, potZ, 2f, 1f + d * 0.02f);
            } else if (shows == POUR) {
                ring(f, 0x40A0FF, 0, 0.15f, potZ, split, 28);
                float[] spout = turned(0, potZ, aim, 0, 2.7f);
                f.dust(0xC8862B, spout[0], y - 0.3f, spout[1], 6, 0.25f, 1.6f);
                f.sound("item.bottle.fill", 0, 2, potZ, 2f, 0.6f + d * 0.02f);
            } else {
                float[] spout = turned(0, potZ, aim, 0, 2.6f);
                f.particle("CLOUD", spout[0], y + 1.0f, spout[1], 8, 0.3f);
                ring(f, 0xD060FF, 0, y, potZ, 2.3f, 14);
                f.sound("block.note_block.flute", 0, 3, potZ, 3f, 1.2f + d * 0.03f);
            }
        }
        if (t == hit) {
            if (kind[k] == WHISTLE) {
                f.sound("entity.parrot.imitate.ghast", 0, 3, potZ, 3f, 1.8f);
                f.particle("CLOUD", 0, 2, potZ, 120, 3f);
            } else {
                f.sound("entity.generic.splash", 0, 1, potZ, 4f, kind[k] == BOIL ? 0.8f : 1.2f);
                float out = kind[k] == BOIL ? split * 0.65f : split + 2;
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    f.particle("SPLASH", sin(a) * out, 0.4f, potZ + cos(a) * out, 12, 0.6f);
                    f.dust(0xC8862B, sin(a) * out, 0.3f, potZ + cos(a) * out, 3, 0.6f, 1.8f);
                }
            }
        }
    }
}
