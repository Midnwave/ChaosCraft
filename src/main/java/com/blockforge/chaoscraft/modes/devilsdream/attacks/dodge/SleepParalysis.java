package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The night hag. When she rears up and stares, you are paralysed: move and she has you. When she puts
 * her face by yours, do not look. When her hands creep under the floor, get up and go.
 */
final class SleepParalysis extends DreamScript {
    private static final int FREEZE = 0, FACE = 1, CREEP = 2;
    private static final float YARD = 6;

    private Bone hag, face, arms, hair, eyes;
    private final Bone[] hands = new Bone[5];
    private int beats, first;
    private int[] kind;
    private float[][] spot;
    private float[][][] grabs;
    private float roost;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        first = stage.warn();
        kind = new int[beats];
        spot = new float[beats][];
        grabs = new float[beats][][];
        roost = roll(0, TAU);
        List<Integer> bag = new ArrayList<>();
        while (bag.size() < beats) {
            List<Integer> three = new ArrayList<>(List.of(FREEZE, FACE, CREEP));
            Collections.shuffle(three, stage.random);
            bag.addAll(three);
        }
        for (int i = 0; i < beats; i++) kind[i] = bag.get(i);

        float s = stage.size();
        hag = bone();
        Dream.box(hag, "black_wool", 0, 0.5f, 0.2f, 1.3f * s, 1.0f, 0.9f);
        Dream.box(hag, "gray_wool", 0, 1.4f, 0.05f, 0.95f * s, 1.0f, 0.65f);
        hag.add(Dream.part("black_wool", 0, -0.1f, 0.25f, 1.7f * s, 0.5f, 1.2f).rotY(PI / 4));
        face = bone();
        Dream.box(face, "pale_oak_planks", 0, 0, 0, 0.75f * s, 0.95f * s, 0.55f);
        Dream.box(face, "black_concrete", -0.18f * s, 0.14f * s, -0.29f, 0.22f, 0.2f, 0.04f);
        Dream.box(face, "black_concrete", 0.18f * s, 0.14f * s, -0.29f, 0.22f, 0.2f, 0.04f);
        Dream.box(face, "black_concrete", 0, -0.26f * s, -0.29f, 0.34f, 0.26f, 0.04f);
        eyes = bone();
        Dream.box(eyes, "redstone_block", -0.18f * s, 0.14f * s, -0.32f, 0.13f, 0.11f, 0.04f);
        Dream.box(eyes, "redstone_block", 0.18f * s, 0.14f * s, -0.32f, 0.13f, 0.11f, 0.04f);
        hair = bone();
        Dream.box(hair, "black_concrete", 0, 0.55f * s, 0.05f, 0.95f * s, 0.25f, 0.75f);
        for (int i = -3; i <= 3; i++) {
            if (i == 0) continue;
            Dream.box(hair, "black_concrete", i * 0.17f * s, -0.35f * s - Math.abs(i % 2) * 0.25f,
                    -0.3f + Math.abs(i) * 0.13f, 0.11f, 1.6f * s, 0.1f);
        }
        arms = bone();
        for (int side = -1; side <= 1; side += 2) {
            Dream.beam(arms, "gray_wool", side * 0.55f * s, 0, 0, side * 1.5f * s, -0.4f, -0.5f, 0.24f);
            Dream.beam(arms, "gray_wool", side * 1.5f * s, -0.4f, -0.5f, side * 1.1f * s, -1.3f, -1.4f, 0.18f);
            for (int k = -1; k <= 1; k++) {
                Dream.beam(arms, "bone_block", side * 1.1f * s, -1.3f, -1.4f,
                        side * (1.1f + k * 0.28f) * s, -1.75f, -1.9f, 0.08f);
            }
        }
        for (int i = 0; i < hands.length; i++) {
            hands[i] = bone();
            Dream.hand(hands[i], "gray_wool", "bone_block", 0.55f * s);
        }
        hold(Fence.circle(0, 0, YARD));
    }

    private int beatLength() {
        return lead() + ticks(44) + rest();
    }

    private int startOf(int i) {
        return Math.max(4, first - lead()) + i * beatLength();
    }

    private int strikeOf(int i) {
        return startOf(i) + lead();
    }

    @Override
    public int duration() {
        return startOf(beats) + 14;
    }

    private int holdTicks() {
        return Math.max(20, ticks(28));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(5);
        for (int i = 0; i < beats; i++) {
            int into = t - strikeOf(i);
            if (into < 0 || into >= holdTicks()) continue;
            if (kind[i] == FREEZE) hits.add(new Hit.Motion(0, 0, 10));
            else if (kind[i] == FACE && spot[i] != null) hits.add(new Hit.Stare(spot[i][0], spot[i][1], 0, 0, 10));
            else if (kind[i] == CREEP && grabs[i] != null && into < 5) {
                for (float[] grab : grabs[i]) hits.add(new Hit.Circle(grab[0], grab[1], 1.25f * stage.size(), 0, 2));
            }
        }
        return hits;
    }

    private void aim(int i) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        if (kind[i] == FACE) {
            float a = roll(0, TAU);
            spot[i] = within(px + sin(a) * 3, pz + cos(a) * 3, YARD - 0.5f);
            // Pushed against the edge she could land on top of you: then she comes from the other side
            if (Math.hypot(spot[i][0] - px, spot[i][1] - pz) < 2) {
                spot[i] = within(px - sin(a) * 3, pz - cos(a) * 3, YARD - 0.5f);
            }
        } else if (kind[i] == CREEP) {
            grabs[i] = new float[hands.length][];
            grabs[i][0] = new float[]{px, pz};
            float turn = roll(0, TAU);
            for (int k = 1; k < hands.length; k++) {
                grabs[i][k] = within(px + sin(turn + k * TAU / 4) * 3, pz + cos(turn + k * TAU / 4) * 3, YARD);
            }
        }
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        int beat = 0;
        while (beat + 1 < beats && t >= startOf(beat + 1)) beat++;
        if (t == startOf(beat)) aim(beat);
        int into = t - strikeOf(beat);
        boolean running = t >= startOf(beat) && into < holdTicks();

        // Where she is: perched at the edge, or swooping in to your face
        float[] perch = polar(roost + beat * 2.3f, 8);
        float x = perch[0], z = perch[1], y = 2.2f + sin(t * 0.08) * 0.3f;
        float size = 1;
        if (running && kind[beat] == FACE && spot[beat] != null) {
            float go = smooth((t - startOf(beat)) / (float) (lead() - 4));
            x = lerp(x, spot[beat][0], go);
            z = lerp(z, spot[beat][1], go);
            y = lerp(y, 0.9f, go);
        } else if (running && kind[beat] == FREEZE) {
            float up = smooth((t - startOf(beat)) / (float) lead());
            y += up * 2.5f;
            size += up * 0.8f;
        }
        float rise = smooth(t / 14f);
        y -= 6 * (1 - rise);
        float yaw = (float) Math.atan2(x - stage.target.pos.x, z - stage.target.pos.z);
        put(f, hag, x, y, z).rotY(yaw).scale(size);
        put(f, arms, x, y + 1.7f * size, z).rotY(yaw).scale(size);
        put(f, face, x, y + 2.35f * size, z).rotY(yaw).scale(size);
        put(f, hair, x, y + 2.35f * size, z).rotY(yaw).scale(size);
        Frame.State glow = put(f, eyes, x, y + 2.35f * size, z).rotY(yaw).scale(size);
        if (!running || kind[beat] == CREEP) glow.hide();

        for (Bone hand : hands) f.bone(hand).hide();
        if (running && kind[beat] == CREEP && grabs[beat] != null) {
            for (int k = 0; k < hands.length; k++) {
                float[] grab = grabs[beat][k];
                Frame.State hand = f.bone(hands[k]);
                hand.visible = into < 10;
                float up = into < 0 ? -0.05f : 0.9f;
                hand.at(grab[0], up, grab[1]).rotY(k * 1.7).rotX(into < 0 ? 0 : -1.2);
                if (into < 0 && t % 6 == 0) f.particle("SCULK_SOUL", grab[0], 0.2f, grab[1], 2, 0.6f);
                if (into == 0) {
                    f.sound("block.sculk_shrieker.break", grab[0], 0.5f, grab[1], 2, 0.6f);
                    f.particle("SOUL", grab[0], 0.6f, grab[1], 10, 0.6f);
                }
            }
        }
        if (t == startOf(beat)) {
            switch (kind[beat]) {
                case FREEZE -> {
                    f.sound("entity.warden.nearby_closest", x, y, z, 3, 0.6f);
                    f.notice("She rears up... do not move", 0x9FD4FF);
                }
                case FACE -> {
                    f.sound("entity.phantom.swoop", x, y, z, 3, 0.5f);
                    f.notice("She is coming for your face: look away", 0xFF5050);
                }
                default -> {
                    f.sound("block.sculk.charge", x, y, z, 3, 0.5f);
                    f.notice("Hands under the floor: move", 0xB090D0);
                }
            }
        }
        if (into == 0 && kind[beat] != CREEP) f.sound("entity.enderman.scream", x, y, z, 2, 0.5f);
        if (running && into >= 0 && kind[beat] == FREEZE && t % 4 == 0) {
            f.particle("ASH", stage.target.pos.x, 1.5f, stage.target.pos.z, 30, 2.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
