package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Two hands the size of rooms toy with you. They clap (get out of the line), drum their fingers across
 * you (step off the row), flick a ripple over the floor (jump) and bring a fist down (move, then jump).
 */
final class ColossalHands extends DreamScript {
    private static final int CLAP = 0, DRUM = 1, FLICK = 2, FIST = 3;
    private static final float REACH = 8;

    private Bone left, right, fist;
    private Bone[] ripple;
    private Bone[] taps;
    private int beats;
    private int[] kind, startAt;
    private float[][] aim;
    private float[] turn;
    private int end;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        kind = new int[beats];
        startAt = new int[beats];
        aim = new float[beats][];
        turn = new float[beats];
        List<Integer> bag = new ArrayList<>();
        while (bag.size() < beats) {
            List<Integer> four = new ArrayList<>(List.of(CLAP, DRUM, FLICK, FIST));
            Collections.shuffle(four, stage.random);
            bag.addAll(four);
        }
        int at = Math.max(4, stage.warn() - lead());
        for (int i = 0; i < beats; i++) {
            kind[i] = bag.get(i);
            turn[i] = roll(0, TAU);
            startAt[i] = at;
            int action = switch (kind[i]) {
                case CLAP -> 12;
                case DRUM -> ticks(30) + 6;
                case FLICK -> (int) Math.ceil(12 / ringSpeed());
                default -> 8 + (int) Math.ceil(9 / ringSpeed());
            };
            at += lead() + action + ticks(8) + rest();
        }
        end = at + 8;

        float s = 1.25f * stage.size();
        left = bone();
        Dream.hand(left, "deepslate_tiles", "bone_block", s);
        right = bone();
        Dream.hand(right, "deepslate_tiles", "bone_block", s);
        for (Bone hand : new Bone[]{left, right}) {
            Dream.box(hand, "crimson_hyphae", 0, 0, -2.4f * s, 1.0f * s, 0.55f * s, 1.6f * s);
            Dream.box(hand, "gold_block", 0, 0, -1.75f * s, 1.25f * s, 0.75f * s, 0.3f * s);
        }
        fist = bone();
        Dream.box(fist, "deepslate_tiles", 0, 1.3f, 0, 3.6f * s / 1.25f, 2.4f, 3.2f * s / 1.25f);
        for (int i = 0; i < 4; i++) {
            Dream.box(fist, "polished_deepslate", -1.2f + 0.8f * i, 0.35f, 1.5f, 0.7f, 0.7f, 0.8f);
        }
        Dream.box(fist, "crimson_hyphae", 0, 4.4f, -0.3f, 1.6f, 4, 1.6f);
        ripple = wave(36, "soul_sand", "bone_block", 0.45f, 0.5f);
        taps = bones(5);
        for (Bone tap : taps) {
            Dream.box(tap, "deepslate_tiles", 0, 1.8f, 0, 1.1f, 2.8f, 1.1f);
            Dream.box(tap, "polished_deepslate", 0, 3.6f, 0.2f, 1.0f, 1.2f, 1.0f);
            Dream.box(tap, "bone_block", 0, 0.25f, 0.2f, 0.7f, 0.5f, 0.9f);
        }
        hold(Fence.circle(0, 0, REACH));
    }

    private float ringSpeed() {
        return 0.4f * stage.speed();
    }

    private int strike(int i) {
        return startAt[i] + lead();
    }

    @Override
    public int duration() {
        return end;
    }

    private float[] tapSpot(int i, int k) {
        float gap = (k - 2) * 2.2f;
        return new float[]{aim[i][0] + sin(turn[i]) * gap, aim[i][1] + cos(turn[i]) * gap};
    }

    private int tapAt(int i, int k) {
        return strike(i) + k * ticks(6);
    }

    /** How far each clapping hand still is from the middle of the clap. */
    private float clapGap(int into) {
        return 7.5f * (1 - smooth(into / 8f));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(2);
        for (int i = 0; i < beats; i++) {
            int into = t - strike(i);
            if (aim[i] == null || into < 0) continue;
            float x = aim[i][0], z = aim[i][1];
            switch (kind[i]) {
                case CLAP -> {
                    if (into > 9) break;
                    float gap = clapGap(into);
                    float dx = cos(turn[i]), dz = -sin(turn[i]);
                    // Everything from each hand to the meeting point has been swept
                    hits.add(new Hit.Lane(x - dx * (gap + 1.2f), z - dz * (gap + 1.2f),
                            x + dx * (gap + 1.2f), z + dz * (gap + 1.2f), 2.4f * stage.size(), 0, 3.2f));
                }
                case DRUM -> {
                    for (int k = 0; k < 5; k++) {
                        int since = t - tapAt(i, k);
                        if (since >= 0 && since < 4) {
                            float[] spot = tapSpot(i, k);
                            hits.add(new Hit.Circle(spot[0], spot[1], 1.15f * stage.size(), 0, 3));
                        }
                    }
                }
                case FLICK -> {
                    float radius = 0.6f + into * ringSpeed();
                    if (radius < 12) hits.add(new Hit.Ring(x, z, radius, 0.5f, 0, 0.55f));
                }
                default -> {
                    if (into < 4) hits.add(new Hit.Circle(x, z, 2.3f * stage.size(), 0, 3.5f));
                    float radius = 2.5f + (into - 8) * ringSpeed();
                    if (into >= 8 && radius < 11) hits.add(new Hit.Ring(x, z, radius, 0.5f, 0, 0.55f));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < beats; i++) {
            if (aim[i] == null && t == startAt[i]) {
                if (kind[i] == FLICK) {
                    // A flick starts a few steps off to one side
                    float[] from = within(stage.target.pos.x + sin(turn[i]) * 5.5f,
                            stage.target.pos.z + cos(turn[i]) * 5.5f, 7);
                    aim[i] = from;
                } else {
                    aim[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                }
                replan();
            }
        }
        int beat = 0;
        while (beat + 1 < beats && t >= startAt[beat + 1]) beat++;
        float rise = smooth(t / 16f);
        float hover = sin(t * 0.09) * 0.25f;
        hide(f, fist);
        hide(f, ripple);
        hide(f, taps);
        Frame.State a = put(f, left, -7, 5 * rise + hover, 7).rotY(PI * 0.85);
        Frame.State b = put(f, right, 7, 5 * rise - hover, 7).rotY(PI * 1.15);
        if (t < startAt[beat] || aim[beat] == null) return;

        int into = t - strike(beat);
        float x = aim[beat][0], z = aim[beat][1];
        float wind = smooth((t - startAt[beat]) / (float) Math.max(8, lead() - 6));
        switch (kind[beat]) {
            case CLAP -> {
                float dx = cos(turn[beat]), dz = -sin(turn[beat]);
                float gap = into < 0 ? 7.5f : clapGap(into);
                if (into < 14) {
                    float y = lerp(4, 1.7f, wind);
                    a.pos.set(x - dx * (gap + 0.9f), y, z - dz * (gap + 0.9f));
                    a.rot.identity().rotateY(turn[beat] + PI / 2).rotateZ(PI / 2);
                    b.pos.set(x + dx * (gap + 0.9f), y, z + dz * (gap + 0.9f));
                    b.rot.identity().rotateY(turn[beat] - PI / 2).rotateZ(-PI / 2);
                }
                if (into == 8) {
                    f.sound("entity.generic.explode", x, 1.5f, z, 3, 0.8f);
                    f.sound("entity.warden.attack_impact", x, 1.5f, z, 3, 0.5f);
                    f.particle("EXPLOSION", x, 1.5f, z, 6, 0.8f);
                }
            }
            case DRUM -> {
                for (int k = 0; k < 5; k++) {
                    float[] spot = tapSpot(beat, k);
                    int since = t - tapAt(beat, k);
                    float high = since < -6 ? 5 : since < 0 ? 5 * (-since / 6f) : since < 6 ? 0 : (since - 6) * 0.5f;
                    if (since < 14) put(f, taps[k], spot[0], high + 3 * (1 - wind), spot[1]).visible = true;
                    if (since == 0) {
                        f.sound("block.deepslate.break", spot[0], 0.3f, spot[1], 3, 0.5f);
                        f.sound("block.note_block.basedrum", spot[0], 0.3f, spot[1], 3, 0.5f + k * 0.12f);
                        f.particle("LARGE_SMOKE", spot[0], 0.2f, spot[1], 10, 0.6f);
                    }
                }
            }
            case FLICK -> {
                if (into < 12) {
                    float curl = into < 0 ? wind : 1 - into / 4f;
                    a.pos.set(x, 1.4f, z);
                    a.rot.identity().rotateY(turn[beat] + PI).rotateX(-0.9f * Math.max(0, curl));
                }
                float radius = 0.6f + into * ringSpeed();
                if (into >= 0 && radius < 12) arc(f, ripple, x, z, radius, 0, TAU, 0.28f);
                if (into == 0) {
                    f.sound("entity.player.attack.knockback", x, 1, z, 3, 0.5f);
                    f.particle("CRIT", x, 0.5f, z, 30, 0.7f);
                }
            }
            default -> {
                float high = into < -5 ? 6 : into < 0 ? 6 * (-into / 5f) : into < 14 ? 0 : (into - 14) * 0.6f;
                if (into < 26) put(f, fist, x, high + 3 * (1 - wind), z).scale(stage.size()).visible = true;
                float radius = 2.5f + (into - 8) * ringSpeed();
                if (into >= 8 && radius < 11) arc(f, ripple, x, z, radius, 0, TAU, 0.28f);
                if (into == 0) {
                    f.sound("item.mace.smash_ground_heavy", x, 0.5f, z, 3, 0.6f);
                    f.particle("EXPLOSION", x, 0.5f, z, 8, 1.6f);
                }
            }
        }
        if (t == startAt[beat]) {
            String tip = switch (kind[beat]) {
                case CLAP -> "They are going to clap";
                case DRUM -> "Drumming fingers";
                case FLICK -> "A flick: jump the ripple";
                default -> "A fist! Move, then jump";
            };
            f.notice(tip, 0x9B59B6);
            f.sound("entity.evoker.prepare_attack", x, 3, z, 2, 0.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
