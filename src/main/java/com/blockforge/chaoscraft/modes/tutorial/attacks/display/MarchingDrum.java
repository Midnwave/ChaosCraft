package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A marching band's bass drum and cymbals. Every BOOM sends a low ring to jump, every CRASH a high
 * ring to sneak under. Listen: the sound tells you which is coming.
 */
class MarchingDrum extends ToyZone {
    private static final float DRUM_Z = 9.5f;
    private static final float REACH = 19f;

    private Bone drum, face, stands;
    private final Bone[] sticks = new Bone[2];
    private final Bone[] cymbals = new Bone[2];
    private int beats;
    private float ringSpeed;
    private int[] when;
    private boolean[] crash;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        int tempo = beat(stage.option("tempo-ticks"), 17);
        float high = stage.option("cymbal-share");
        ringSpeed = Math.max(0.28f, stage.option("ring-speed") * stage.speed());
        when = new int[beats];
        crash = new boolean[beats];
        int t = Math.max(8, stage.warn() - 24);
        for (int i = 0; i < beats; i++) {
            when[i] = t;
            crash[i] = i > 0 && stage.random.nextFloat() < high;
            // Quicker pairs now and then, but only of the same kind
            boolean pair = i + 1 < beats && i % 4 == 2;
            t += pair ? Math.max(16, tempo * 3 / 4) : tempo;
            if (pair) {
                crash[i + 1] = crash[i];
                when[i + 1] = t;
                t += tempo + 6;
                i++;
            }
        }

        // The drum lies on its side, its skin toward the player
        drum = bone();
        Toy.wheel(drum, "red_concrete", 0, 2.7f, DRUM_Z + 0.2f, 2.4f, 1.4f);
        for (int k = -1; k <= 1; k += 2) {
            Toy.wheel(drum, "gold_block", 0, 2.7f, DRUM_Z + 0.2f + k * 0.72f, 2.46f, 0.14f);
        }
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            drum.add(Toy.beam("white_wool", sin(a) * 2.35f, 2.7f + cos(a) * 2.35f, DRUM_Z - 0.5f,
                    sin(a + 0.3) * 2.35f, 2.7f + cos(a + 0.3) * 2.35f, DRUM_Z + 0.9f, 0.1f));
        }
        face = bone();
        Toy.wheel(face, "white_concrete", 0, 0, 0, 2.05f, 0.12f);
        Toy.wheel(face, "blue_concrete", 0, 0, -0.08f, 0.6f, 0.1f);
        stands = bone();
        for (int k = -1; k <= 1; k += 2) {
            stands.add(Toy.beam("iron_block", k * 2.2f, 0, DRUM_Z - 0.6f, k * 1.2f, 1.4f, DRUM_Z + 0.2f, 0.25f));
            stands.add(Toy.beam("iron_block", k * 2.2f, 0, DRUM_Z + 1, k * 1.2f, 1.4f, DRUM_Z + 0.2f, 0.25f));
            stands.add(Toy.box("iron_block", k * 3.6f, 2.6f, DRUM_Z + 0.4f, 0.18f, 5.2f, 0.18f));
        }
        for (int s = 0; s < 2; s++) {
            sticks[s] = bone();
            sticks[s].add(Toy.beam("stripped_birch_log", 0, 0, 0, 0, 0, 2.4f, 0.2f));
            Toy.ball(sticks[s], "white_wool", 0, 0, 2.5f, 0.42f);
            cymbals[s] = bone();
            Toy.wheel(cymbals[s], "gold_block", 0, 0, 0, 1.1f, 0.12f);
            Toy.ball(cymbals[s], "gold_block", 0, 0, -0.1f, 0.3f);
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8);
    }

    @Override
    public int duration() {
        return when[beats - 1] + (int) Math.ceil(REACH / ringSpeed) + 16;
    }

    private Hit.Ring ring(int i, int t) {
        float radius = 1 + (t - when[i]) * ringSpeed;
        if (t < when[i] || radius > REACH) return null;
        return crash[i] ? new Hit.Ring(0, DRUM_Z, radius, 0.6f, 1.5f, 2.6f) : new Hit.Ring(0, DRUM_Z, radius, 0.5f, 0, 0.55f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < beats; i++) {
            Hit.Ring ring = ring(i, t);
            if (ring != null) hits.add(ring);
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(drum).at(0, -down, 0);
        f.bone(stands).at(0, -down, 0);
        float squash = 0;
        for (int i = 0; i < beats; i++) {
            if (!crash[i] && t >= when[i] && t < when[i] + 5) squash = 1 - (t - when[i]) / 5f;
        }
        f.bone(face).at(0, 2.7f - down, DRUM_Z - 0.55f + squash * 0.25f).scale(1 + squash * 0.06f, 1 + squash * 0.06f, 1);
        int boom = -1;
        int clap = -1;
        for (int i = beats - 1; i >= 0; i--) {
            if (when[i] >= t - 4) {
                if (crash[i]) clap = i;
                else boom = i;
            }
        }
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? -1 : 1;
            float raise = 0.5f;
            if (boom >= 0 && when[boom] - t < 14 && boom % 2 == s) {
                int left = when[boom] - t;
                raise = left > 0 ? lerp(1.3f, 0.5f, left / 14f) * (left > 4 ? 1 : left / 4f) : 0;
            }
            f.bone(sticks[s]).at(side * 2.6f, 2.7f - down, DRUM_Z - 3).rotY(-side * 0.55).rotX(-raise);
            float apart = 1.6f;
            if (clap >= 0 && when[clap] - t < 14) {
                int left = when[clap] - t;
                apart = left > 3 ? 1.6f + (14 - left) * 0.14f : Math.max(0.1f, left * 0.8f);
            }
            f.bone(cymbals[s]).at(side * apart * 1.7f, 6f - down, DRUM_Z - 0.2f).rotY(side * 1.2);
        }
        for (int i = 0; i < beats; i++) {
            if (when[i] - t == 12) {
                f.sound(crash[i] ? "block.note_block.chime" : "block.note_block.basedrum", 0, 3, DRUM_Z, 3f,
                        crash[i] ? 1.8f : 1.2f);
                f.notice(crash[i] ? "CRASH: sneak!" : "BOOM: jump!", crash[i] ? 0x60D0FF : 0xFF6050);
            }
            if (t == when[i]) {
                if (crash[i]) {
                    f.sound("block.anvil.land", 0, 6, DRUM_Z, 2f, 1.9f);
                    f.particle("ELECTRIC_SPARK", 0, 6, DRUM_Z - 0.3f, 40, 0.8f);
                } else {
                    f.sound("block.note_block.basedrum", 0, 1, DRUM_Z, 4f, 0.5f);
                    f.sound("entity.generic.explode", 0, 1, DRUM_Z, 0.6f, 1.8f);
                    f.particle("CLOUD", 0, 0.4f, DRUM_Z - 1, 20, 1f);
                }
            }
            Hit.Ring ring = ring(i, t);
            if (ring != null && t % 3 == 0) {
                float y = crash[i] ? 1.9f : 0.25f;
                for (int k = 0; k < 16; k++) {
                    double a = Math.PI * 0.55 + Math.PI * 0.9 * k / 15;
                    f.dust(crash[i] ? 0x40C0FF : 0xFF5040, sin(a) * ring.radius(), y, DRUM_Z + cos(a) * ring.radius(), 1, 0, 1.6f);
                }
            }
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
