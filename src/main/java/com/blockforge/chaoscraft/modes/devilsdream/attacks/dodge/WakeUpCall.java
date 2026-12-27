package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Alarm clocks ring in the dark. Punch a ringing white face before it goes off, or it takes the whole
 * room with it. Some rounds a red-faced one rings too: leave that one alone.
 */
final class WakeUpCall extends DreamScript {
    private static final float RING = 5.2f;
    private static final float BLAST = 14;

    private Bone face, trapFace, hammer, trapHammer, fuse, trapFuse;
    private Bone[] sweep;
    private int rounds, fuseTicks, first;
    private float[][] spots, traps;
    private boolean[] trapped, defused;
    private int[] sprung;
    private int now;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("alarms"));
        fuseTicks = Math.max(46, ticks(stage.option("fuse-ticks")));
        first = stage.warn();
        spots = new float[rounds][];
        traps = new float[rounds][];
        trapped = new boolean[rounds];
        defused = new boolean[rounds];
        sprung = new int[rounds];
        float angle = roll(0, TAU);
        for (int i = 0; i < rounds; i++) {
            angle += (stage.random.nextBoolean() ? 1 : -1) * roll(1.4f, 2.2f);
            spots[i] = polar(angle, RING);
            sprung[i] = -1;
            trapped[i] = i > 0 && stage.random.nextFloat() < 0.6f;
            traps[i] = polar(angle + PI * roll(0.7f, 1.3f), RING);
        }
        face = clock("smooth_quartz", "gold_block");
        trapFace = clock("red_concrete", "gold_block");
        hammer = hammer();
        trapHammer = hammer();
        fuse = bone();
        Dream.ring(fuse, "yellow_stained_glass", 1.6f, 18, 0.22f, 0.12f, 0);
        trapFuse = bone();
        Dream.ring(trapFuse, "red_stained_glass", 1.6f, 18, 0.22f, 0.12f, 0);
        sweep = wave(30, "gold_block", "yellow_stained_glass", 0.5f, 1.6f);
        hold(Fence.circle(0, 0, 8));
    }

    private Bone clock(String dial, String metal) {
        Bone b = bone();
        Dream.disc(b, metal, 0.95f, 0.5f, 0, 5);
        Dream.disc(b, dial, 0.78f, 0.54f, 0, 5);
        b.parts.forEach(p -> {
            p.rotX(PI / 2);
            p.center.set(0, 0, p.center.y);
        });
        Dream.box(b, "black_concrete", 0, 0.24f, -0.32f, 0.1f, 0.55f, 0.06f);
        Dream.box(b, "black_concrete", 0.18f, 0, -0.32f, 0.4f, 0.1f, 0.06f);
        for (int side = -1; side <= 1; side += 2) {
            Dream.orb(b, metal, side * 0.65f, 1.05f, 0, 0.34f);
            Dream.beam(b, "polished_blackstone", side * 0.4f, -0.7f, 0, side * 0.85f, -1.35f, 0, 0.2f);
        }
        Dream.box(b, "iron_block", 0, 1.15f, 0, 0.14f, 0.45f, 0.14f);
        return b;
    }

    private Bone hammer() {
        Bone b = bone();
        Dream.box(b, "iron_block", 0, 0.25f, 0, 0.1f, 0.5f, 0.1f);
        Dream.box(b, "netherite_block", 0, 0.55f, 0, 0.34f, 0.2f, 0.2f);
        return b;
    }

    private int startOf(int round) {
        return first + round * (fuseTicks + ticks(8));
    }

    private int roundAt(int t) {
        if (t < first) return 0;
        return Math.min(rounds - 1, (t - first) / (fuseTicks + ticks(8)));
    }

    @Override
    public int duration() {
        return startOf(rounds) + 10;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(1);
        for (int i = 0; i < rounds; i++) {
            boolean late = !defused[i] && t >= startOf(i) + fuseTicks && t < startOf(i) + fuseTicks + 3;
            boolean fooled = sprung[i] >= 0 && t >= sprung[i] && t < sprung[i] + 3;
            if (late || fooled) hits.add(new Hit.Circle(0, 0, BLAST, 0, 4));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int round = roundAt(now);
        if (now < startOf(round) || now >= startOf(round) + fuseTicks) return;
        if (id.equals("alarm") && !defused[round]) {
            defused[round] = true;
            replan();
        } else if (id.equals("liar") && sprung[round] < 0 && trapped[round]) {
            sprung[round] = now + 2;
            replan();
        }
    }

    @Override
    protected void show(int t, Frame f) {
        now = t;
        int round = roundAt(t);
        int into = t - startOf(round);
        float rise = smooth((t < first ? t : into + 8) / 8f);
        boolean ringing = into >= 0 && into < fuseTicks;
        float[] at = spots[round];
        float shake = ringing && !defused[round] ? sin(t * 2.4) * 0.14f : 0;
        boolean over = t >= startOf(rounds);
        if (over) hide(f, face, hammer, fuse);
        else {
            put(f, face, at[0], -1.6f + 3.0f * rise, at[1]).rotY(Math.atan2(at[0], at[1])).rotZ(shake);
            put(f, hammer, at[0], -1.6f + 3.0f * rise + 1.1f, at[1]).rotY(Math.atan2(at[0], at[1]))
                    .rotZ(ringing && !defused[round] ? sin(t * 3.1) * 0.7f : 0);
            float left = 1 - clamp01(into / (float) fuseTicks);
            if (ringing && !defused[round]) put(f, fuse, at[0], 0.12f, at[1]).scale(0.3f + 0.9f * left, 1, 0.3f + 0.9f * left);
            else hide(f, fuse);
        }
        float[] other = traps[round];
        boolean lie = !over && trapped[round] && into >= -6 && into < fuseTicks && sprung[round] < 0;
        if (!lie) hide(f, trapFace, trapHammer, trapFuse);
        else {
            put(f, trapFace, other[0], 1.4f, other[1]).rotY(Math.atan2(other[0], other[1])).rotZ(sin(t * 2.1) * 0.14f);
            put(f, trapHammer, other[0], 2.5f, other[1]).rotY(Math.atan2(other[0], other[1])).rotZ(sin(t * 2.9) * 0.7f);
            put(f, trapFuse, other[0], 0.12f, other[1]).scale(1, 1, 1);
        }

        if (ringing && !defused[round]) {
            f.target("alarm", at[0], 1.4f, at[1], 0.9f);
            if (into % 4 == 0) f.sound("block.note_block.bell", at[0], 1.5f, at[1], 3, into % 8 == 0 ? 1.6f : 1.9f);
            if (into % 6 == 0) f.dust(0xFFE066, at[0], 2.7f, at[1], 4, 0.4f, 1.2f);
        }
        if (lie && into >= 0) {
            f.target("liar", other[0], 1.4f, other[1], 0.9f);
            if (into % 4 == 2) f.sound("block.note_block.cow_bell", other[0], 1.5f, other[1], 2, 0.6f);
            if (into % 6 == 3) f.dust(0xFF3030, other[0], 2.7f, other[1], 4, 0.4f, 1.2f);
        }
        if (into == 0 && !over) f.sound("entity.warden.heartbeat", 0, 2, 0, 2, 1.4f);
        if (round == 0 && t == 1) f.notice("Punch the white alarms. Never the red one.", 0xFFE066);
        if (defused[round] && into >= 0 && into % 40 == 1) {
            f.sound("block.amethyst_block.chime", at[0], 1, at[1], 2, 1.4f);
        }

        boolean blasting = false;
        for (Hit hit : at(t)) blasting = true;
        if (blasting) {
            arc(f, sweep, 0, 0, 2 + (t % 3) * 3.5f, 0, TAU, 0.9f);
            f.particle("EXPLOSION", 0, 1, 0, 14, 5);
            f.sound("entity.generic.explode", 0, 1, 0, 3, 0.5f);
            f.sound("block.bell.use", 0, 2, 0, 3, 0.5f);
        } else {
            hide(f, sweep);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int round = roundAt(t);
        if (t >= startOf(rounds) || defused[round]) {
            return new Coach(null, null, false, false, false, "Silence. Wait for the next one");
        }
        float[] at = spots[round];
        if (me.distanceXZ(at[0], at[1]) <= 3.2f) {
            Coach stay = new Coach(null, null, false, false, false, "Punch the white clock!");
            return t >= startOf(round) ? stay.striking("alarm") : stay;
        }
        return Coach.run(at[0], at[1], "Reach the ringing clock");
    }
}
