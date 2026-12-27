package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Musical chairs in hell. While the music box turns you keep walking, clear of the thrones. When it
 * sticks, one throne's candle burns: be sitting there before everything else does.
 */
final class MusicalThrones extends DreamScript {
    private static final int THRONES = 5;
    private static final float RING = 3.3f;
    private static final float YARD = 5;

    private final Bone[] thrones = new Bone[THRONES];
    private final Bone[] flames = new Bone[THRONES];
    private final Bone[] curses = new Bone[THRONES];
    private final Bone[] pyres = new Bone[10];
    private Bone box, dancer;
    private int rounds;
    private int[] stopAt, startAt, chosen;
    private float turned;

    @Override
    protected int lead() {
        return Math.max(28, super.lead());
    }

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        turned = roll(0, TAU);
        startAt = new int[rounds];
        stopAt = new int[rounds];
        chosen = new int[rounds];
        int at = stage.warn();
        int last = -1;
        for (int i = 0; i < rounds; i++) {
            startAt[i] = at;
            stopAt[i] = at + ticks(roll(34, 66));
            int pick = stage.random.nextInt(THRONES);
            if (pick == last) pick = (pick + 2) % THRONES;
            chosen[i] = last = pick;
            at = stopAt[i] + lead() + ticks(14) + rest();
        }
        startAt[0] = stage.warn();

        for (int i = 0; i < THRONES; i++) {
            thrones[i] = bone();
            Dream.box(thrones[i], "polished_blackstone_bricks", 0, 0.1f, 0, 2.0f, 0.2f, 2.0f);
            Dream.box(thrones[i], "red_carpet", 0, 0.24f, 0, 1.5f, 0.08f, 1.5f);
            Dream.box(thrones[i], "polished_blackstone", 0, 1.6f, 1.05f, 1.7f, 3.0f, 0.3f);
            Dream.box(thrones[i], "gold_block", 0, 3.25f, 1.05f, 2.0f, 0.3f, 0.4f);
            for (int side = -1; side <= 1; side += 2) {
                Dream.box(thrones[i], "gold_block", side * 1.0f, 0.75f, 0.45f, 0.25f, 0.25f, 1.3f);
                Dream.box(thrones[i], "polished_blackstone", side * 1.0f, 0.4f, -0.1f, 0.22f, 0.6f, 0.22f);
                Dream.box(thrones[i], "bone_block", side * 0.85f, 3.55f, 1.05f, 0.25f, 0.5f, 0.25f);
            }
            flames[i] = bone();
            Dream.box(flames[i], "bone_block", 0, 3.7f, 1.05f, 0.35f, 0.6f, 0.35f);
            flames[i].add(Dream.part("orange_stained_glass", 0, 4.45f, 1.05f, 0.7f, 1.0f, 0.7f).rotY(PI / 4));
            Dream.box(flames[i], "shroomlight", 0, 4.55f, 1.05f, 0.35f, 0.65f, 0.35f);
            curses[i] = bone();
            Dream.ring(curses[i], "crying_obsidian", 1.1f, 14, 0.22f, 0.2f, 0.34f);
        }
        for (int i = 0; i < pyres.length; i++) {
            pyres[i] = bone();
            pyres[i].add(Dream.part("orange_stained_glass", 0, 1.1f, 0, 0.7f, 2.2f, 0.7f).rotY(PI / 4));
            Dream.box(pyres[i], "magma_block", 0, 0.25f, 0, 1.0f, 0.5f, 1.0f);
            Dream.box(pyres[i], "shroomlight", 0, 0.9f, 0, 0.3f, 1.2f, 0.3f);
        }
        box = bone();
        Dream.box(box, "dark_oak_planks", 0, 0.45f, 0, 1.5f, 0.9f, 1.5f);
        Dream.ring(box, "gold_block", 0.95f, 12, 0.14f, 0.14f, 0.9f);
        dancer = bone();
        Dream.box(dancer, "gold_block", 0, 1.25f, 0, 0.14f, 0.7f, 0.14f);
        Dream.disc(dancer, "pink_stained_glass", 0.65f, 0.12f, 1.65f, 4);
        Dream.box(dancer, "white_concrete", 0, 2.05f, 0, 0.36f, 0.7f, 0.24f);
        Dream.box(dancer, "white_concrete", 0, 2.65f, 0, 0.36f, 0.36f, 0.36f);
        Dream.box(dancer, "black_concrete", 0, 2.66f, -0.19f, 0.28f, 0.08f, 0.02f);
        Dream.beam(dancer, "white_concrete", -0.18f, 2.3f, 0, -0.75f, 2.9f, 0, 0.1f);
        Dream.beam(dancer, "white_concrete", 0.18f, 2.3f, 0, 0.75f, 1.9f, 0, 0.1f);
        hold(Fence.circle(0, 0, YARD));
    }

    private float[] throne(int i) {
        return polar(turned + TAU * i / THRONES, RING);
    }

    private int roundAt(int t) {
        int round = 0;
        while (round + 1 < rounds && t >= startAt[round + 1]) round++;
        return round;
    }

    private int burnAt(int round) {
        return stopAt[round] + lead();
    }

    @Override
    public int duration() {
        return burnAt(rounds - 1) + 20;
    }

    private boolean playing(int t) {
        int round = roundAt(t);
        return t >= startAt[round] && t < stopAt[round];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(8);
        int round = roundAt(t);
        if (playing(t)) {
            hits.add(new Hit.Idle(0, 0, 9));
            for (int i = 0; i < THRONES; i++) {
                float[] at = throne(i);
                hits.add(new Hit.Circle(at[0], at[1], 0.85f, 0, 2));
            }
            hits.add(new Hit.Circle(0, 0, 0.9f, 0, 3));
        }
        int burn = t - burnAt(round);
        if (burn >= 0 && burn < 4) {
            float[] safe = throne(chosen[round]);
            hits.add(Hit.outside(safe[0], safe[1], 1.3f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int round = roundAt(t);
        boolean playing = playing(t);
        boolean stopped = t >= stopAt[round] && t < burnAt(round) + 4;
        float rise = smooth(t / 16f);
        for (int i = 0; i < THRONES; i++) {
            float[] at = throne(i);
            float yaw = (float) Math.atan2(at[0], at[1]);
            put(f, thrones[i], at[0], -4 * (1 - rise), at[1]).rotY(yaw);
            Frame.State flame = put(f, flames[i], at[0], -4 * (1 - rise), at[1]).rotY(yaw);
            if (stopped && chosen[round] != i) flame.hide();
            Frame.State curse = put(f, curses[i], at[0], 0, at[1]).rotY(t * 0.15);
            if (!playing) curse.hide();
            else if (t % 6 == i) f.particle("WITCH", at[0], 0.6f, at[1], 6, 0.6f);
            if (stopped && chosen[round] == i && t % 3 == 0) {
                f.dust(0xFFD24A, at[0], 4.8f, at[1], 6, 0.35f, 1.6f);
                f.particle("END_ROD", at[0], 1 + (t % 9) * 0.3f, at[1], 2, 0.3f);
            }
        }
        float spun = playing ? t * 0.22f : stopAt[round] * 0.22f;
        put(f, box, 0, -2 * (1 - rise), 0).rotY(spun);
        put(f, dancer, 0, -4 * (1 - rise), 0).rotY(spun);

        boolean burning = t >= burnAt(round) && t < burnAt(round) + 8;
        float[] safe = throne(chosen[round]);
        for (int i = 0; i < pyres.length; i++) {
            if (!burning) {
                f.bone(pyres[i]).hide();
                continue;
            }
            float a = TAU * i / pyres.length;
            float r = i % 2 == 0 ? 1.7f : 4.1f;
            float x = sin(a + round) * r, z = cos(a + round) * r;
            Frame.State pyre = put(f, pyres[i], x, 0, z).scale(1, smooth((t - burnAt(round) + 1) / 3f), 1);
            if (Math.hypot(x - safe[0], z - safe[1]) < 1.8) pyre.hide();
            else f.particle("FLAME", x, 1, z, 8, 0.6f);
        }

        if (playing && t % 6 == 0) {
            float[] tune = {1.0f, 1.19f, 1.5f, 1.33f, 1.19f, 0.9f, 1.0f, 1.41f};
            f.sound("block.note_block.chime", 0, 2, 0, 2.5f, tune[(t / 6) % tune.length]);
            f.particle("NOTE", sin(t * 0.2) * 1.4f, 3, cos(t * 0.2) * 1.4f, 1, 0.2f);
        }
        if (t == startAt[round]) f.notice("Keep walking while it plays", 0xE8A0C8);
        if (t == stopAt[round]) {
            f.sound("block.note_block.didgeridoo", 0, 2, 0, 3, 0.5f);
            f.notice("It stopped! Get to the lit throne", 0xFFD24A);
        }
        if (t == burnAt(round)) {
            f.sound("entity.blaze.shoot", 0, 1, 0, 3, 0.5f);
            f.sound("item.firecharge.use", 0, 1, 0, 3, 0.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int round = roundAt(t);
        if (t >= stopAt[round] && t < burnAt(round) + 4) {
            float[] safe = throne(chosen[round]);
            return Coach.run(safe[0], safe[1], "Sit on the lit throne");
        }
        // Stroll round between the music box and the thrones
        float[] next = polar((float) Math.atan2(me.pos.x, me.pos.z) + 0.45f, 1.7f);
        return Coach.go(next[0], next[1], "Keep walking, clear of the thrones");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
