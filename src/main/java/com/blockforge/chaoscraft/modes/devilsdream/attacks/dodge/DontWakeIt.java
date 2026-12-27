package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Something vast is asleep at the end of the room. Its snores roll across the floor (jump), its sighs
 * pass at your head (sneak), and every so often it stirs: then you do not move a muscle.
 */
final class DontWakeIt extends DreamScript {
    private static final float HEAD_Z = 9.5f;

    private Bone head, lids, eyes, jaw, snot;
    private Bone[] zees;
    private Bone[][] waves;
    private int rounds, first;
    private boolean[] highFirst;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        first = stage.warn();
        highFirst = new boolean[rounds];
        for (int i = 0; i < rounds; i++) highFirst[i] = i > 0 && stage.random.nextBoolean();

        float s = stage.size();
        head = bone();
        Dream.box(head, "red_nether_bricks", 0, 2.1f * s, 0.6f, 6.4f * s, 3.6f * s, 3.4f);
        Dream.box(head, "nether_wart_block", 0, 4.1f * s, 0.9f, 4.6f * s, 0.8f * s, 2.8f);
        Dream.box(head, "red_nether_bricks", 0, 1.5f * s, -1.45f, 1.5f * s, 1.3f * s, 0.9f);
        Dream.box(head, "black_concrete", -0.4f * s, 1.15f * s, -1.92f, 0.35f, 0.3f, 0.1f);
        Dream.box(head, "black_concrete", 0.4f * s, 1.15f * s, -1.92f, 0.35f, 0.3f, 0.1f);
        for (int side = -1; side <= 1; side += 2) {
            Dream.beam(head, "bone_block", side * 2.6f * s, 3.8f * s, 0.5f, side * 4.4f * s, 5.0f * s, 0.3f, 0.8f);
            Dream.beam(head, "bone_block", side * 4.4f * s, 5.0f * s, 0.3f, side * 4.6f * s, 6.3f * s, -0.4f, 0.5f);
            Dream.box(head, "red_nether_bricks", side * 3.6f * s, 2.3f * s, 0.8f, 0.9f, 1.2f * s, 0.6f);
        }
        jaw = bone();
        Dream.box(jaw, "nether_bricks", 0, 0.25f * s, -0.4f, 4.6f * s, 0.55f * s, 2.6f);
        Dream.box(jaw, "black_concrete", 0, 0.65f * s, -0.9f, 3.8f * s, 0.3f, 1.4f);
        for (int i = -3; i <= 3; i++) {
            Dream.box(jaw, "bone_block", i * 0.6f * s, 0.75f * s, -1.62f, 0.26f, 0.45f + (i % 2 == 0 ? 0.2f : 0), 0.26f);
        }
        lids = bone();
        eyes = bone();
        for (int side = -1; side <= 1; side += 2) {
            Dream.box(lids, "nether_bricks", side * 1.55f * s, 2.95f * s, -1.18f, 1.5f * s, 0.55f * s, 0.3f);
            Dream.box(lids, "black_concrete", side * 1.55f * s, 2.66f * s, -1.3f, 1.5f * s, 0.1f, 0.1f);
            Dream.box(eyes, "shroomlight", side * 1.55f * s, 2.7f * s, -1.3f, 1.3f * s, 0.24f * s, 0.16f);
            Dream.box(eyes, "black_concrete", side * 1.55f * s, 2.7f * s, -1.4f, 0.16f, 0.26f * s, 0.06f);
        }
        snot = bone();
        Dream.orb(snot, "light_blue_stained_glass", 0, 0, 0, 0.55f);
        zees = bones(3);
        for (Bone zee : zees) {
            Dream.box(zee, "white_concrete", 0, 0.35f, 0, 0.8f, 0.16f, 0.16f);
            Dream.box(zee, "white_concrete", 0, -0.35f, 0, 0.8f, 0.16f, 0.16f);
            zee.add(Dream.part("white_concrete", 0, 0, 0, 0.95f, 0.16f, 0.14f).rotZ(0.75));
        }
        waves = new Bone[rounds * 2][];
        for (int i = 0; i < waves.length; i++) {
            boolean high = (i % 2 == 0) == highFirst[i / 2];
            waves[i] = wave(24, high ? "purple_stained_glass" : "soul_sand", high ? "amethyst_block" : "bone_block",
                    0.45f, high ? 0.6f : 0.5f);
        }
        hold(Fence.box(0, 0, 5, 6));
    }

    private float waveSpeed() {
        return 0.42f * stage.speed();
    }

    /** Long enough for both waves to have left the floor before the sleeper stirs. */
    private int stirAfter() {
        return ticks(24) + (int) Math.ceil(17 / waveSpeed());
    }

    private int roundLength() {
        return stirAfter() + 30 + ticks(16) + rest();
    }

    private int startOf(int round) {
        return first + round * roundLength();
    }

    private int waveStart(int wave) {
        return startOf(wave / 2) + (wave % 2) * ticks(24);
    }

    private boolean stirring(int t) {
        int since = t - first;
        if (since < 0 || since / roundLength() >= rounds) return false;
        int into = since % roundLength() - stirAfter();
        return into >= 0 && into < 30;
    }

    @Override
    public int duration() {
        return startOf(rounds) + 12;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(3);
        for (int i = 0; i < waves.length; i++) {
            float radius = 1.5f + (t - waveStart(i)) * waveSpeed();
            boolean live = t >= waveStart(i) && radius < 18;
            boolean high = (i % 2 == 0) == highFirst[i / 2];
            hits.add(live ? new Hit.Ring(0, HEAD_Z, radius, 0.5f, high ? 1.65f : 0, high ? 2.3f : 0.55f)
                    : new Hit.Ring(0, -1000, 0, 0, 0, 0));
        }
        if (stirring(t)) hits.add(new Hit.Motion(0, 0, 12));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        float breath = sin(t * 0.11);
        float sink = -7 * (1 - rise);
        boolean stir = stirring(t);
        boolean almost = !stir && stirring(t + 18);
        put(f, head, 0, sink + 0.1f * breath, HEAD_Z);
        put(f, jaw, 0, sink - 0.1f * Math.max(0, breath), HEAD_Z - 0.6f);
        put(f, lids, 0, sink + 0.1f * breath + (stir ? 0.34f : almost && t % 4 < 2 ? 0.16f : 0), HEAD_Z);
        Frame.State glare = put(f, eyes, 0, sink, HEAD_Z);
        if (!stir && !almost) glare.hide();
        Frame.State bubble = put(f, snot, 0.7f, sink + 1.0f, HEAD_Z - 2.2f).scale(0.6f + 0.5f * Math.max(0, breath));
        if (stir) bubble.hide();
        for (int i = 0; i < zees.length; i++) {
            float up = ((t + i * 20) % 60) / 60f;
            Frame.State zee = put(f, zees[i], 2.6f + up * 2 + i * 0.3f, sink + 4.5f + up * 3, HEAD_Z - 1)
                    .scale(0.4f + up * 0.9f);
            if (stir || almost) zee.hide();
        }
        for (int i = 0; i < waves.length; i++) {
            float radius = 1.5f + (t - waveStart(i)) * waveSpeed();
            boolean high = (i % 2 == 0) == highFirst[i / 2];
            if (t < waveStart(i) || radius >= 18) {
                hide(f, waves[i]);
                continue;
            }
            arc(f, waves[i], 0, HEAD_Z, radius, PI - 1.3f, PI + 1.3f, high ? 1.95f : 0.28f);
            if (t == waveStart(i)) {
                f.sound(high ? "entity.warden.sniff" : "entity.ravager.ambient", 0, 2, HEAD_Z - 2, 3, high ? 0.7f : 0.5f);
                f.particle("CAMPFIRE_COSY_SMOKE", 0, high ? 2 : 0.6f, HEAD_Z - 2.5f, 20, 1.2f);
            }
        }
        if (t == 0) f.sound("entity.warden.ambient", 0, 3, HEAD_Z, 3, 0.5f);
        if (t == 4) f.notice("Do not wake it", 0xC0392B);
        if (t >= first && almost && t % 6 == 0) f.sound("entity.warden.heartbeat", 0, 3, HEAD_Z - 2, 3, 0.7f);
        if (almost && !stirring(t + 17) && stirring(t + 18)) f.notice("It is stirring... FREEZE", 0xFFD24A);
        if (stir && !stirring(t - 1)) f.sound("entity.warden.listening_angry", 0, 3, HEAD_Z - 2, 3, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
