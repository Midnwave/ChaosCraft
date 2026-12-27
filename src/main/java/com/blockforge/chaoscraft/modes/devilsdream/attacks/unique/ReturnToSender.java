package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashSet;
import java.util.Set;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Sleeping faces breathe their dreams at you. Punch each one back into the mouth it came from. When a
 * face breathes with its eyes open it is a nightmare: that one is never to be touched.
 */
final class ReturnToSender extends Vigil {
    private static final int FACES = 4;
    private static final float RIM = 7.5f;
    private static final float MOUTH = 2.6f;

    private Bone[] posts, masks, lids, wide, bubbles;
    private Bone mark;
    private float turn;
    private int wanted, nightmares, flight, inhale;
    private final Set<Integer> bad = new HashSet<>();
    private Tasks.Volley volley;
    private int shot, begins, face, returned;
    private boolean out;
    private float markX, markZ;
    private Actor touched;

    @Override
    protected void make() {
        wanted = count("returns");
        int red = count("nightmares");
        nightmares = red + (red > 0 && fear().worst() >= 3 ? 1 : 0);
        flight = timed(stage.option("flight-ticks"), 26);
        inhale = timed(22, 14);
        // The first breath is never a nightmare
        while (bad.size() < nightmares) bad.add(1 + stage.random.nextInt(wanted + nightmares - 1));
        turn = roll(0, TAU);
        face = stage.random.nextInt(FACES);
        begins = -1;

        posts = bones(FACES);
        masks = bones(FACES);
        lids = bones(FACES);
        wide = bones(FACES);
        for (int i = 0; i < FACES; i++) {
            Decor.post(posts[i], "stripped_dark_oak_log", "purple_wool", 1.4f);
            Decor.face(masks[i], "smooth_quartz", 1.35f);
            box(masks[i], "blue_wool", 0, 1.75f, 0.1f, 1.7f, 0.6f, 0.6f);
            box(masks[i], "blue_wool", 0.9f, 2.0f, 0.1f, 0.7f, 0.4f, 0.4f);
            box(masks[i], "white_wool", 1.35f, 1.85f, 0.1f, 0.4f, 0.4f, 0.4f);
            Decor.eyes(lids[i], "black_concrete", 1.35f, 0.08f);
            Decor.eyes(wide[i], "redstone_block", 1.35f, 0.36f);
        }
        bubbles = bones(2);
        orb(bubbles[0], "light_blue_stained_glass", 0, 0, 0, 0.6f);
        box(bubbles[0], "sea_lantern", 0, 0, 0, 0.45f, 0.45f, 0.45f);
        orb(bubbles[1], "red_stained_glass", 0, 0, 0, 0.6f);
        box(bubbles[1], "crying_obsidian", 0, 0, 0, 0.55f, 0.55f, 0.55f);
        mark = ring(bone(), "white_stained_glass", 1.2f, 14, 0.16f, 0.05f, 0);
    }

    @Override
    protected int window() {
        int shots = wanted + nightmares;
        return Math.round(shots * (flight * 1.5f + inhale + 18) * stage.speed()) + 130;
    }

    @Override
    protected String task() {
        return "Punch their dreams back. Not the red ones";
    }

    @Override
    protected float yardRadius() {
        return 9;
    }

    private float[] seat(int i) {
        return polar(turn + TAU * i / FACES, RIM);
    }

    private boolean nightmare() {
        return bad.contains(shot);
    }

    private float[] drifting(int t) {
        float[] from = seat(face);
        float share = clamp01((t - begins - inhale) / (float) flight);
        return new float[]{lerp(from[0], markX, share), lerp(MOUTH, 1.2f, share), lerp(from[1], markZ, share)};
    }

    private void next(int t) {
        shot++;
        out = false;
        volley = null;
        begins = t + 12;
        face = (face + 1 + stage.random.nextInt(FACES - 1)) % FACES;
    }

    @Override
    protected void work(int t, Frame f) {
        if (begins < 0) begins = stage.warn();
        if (touched != null) {
            // Touching a nightmare fills your head with it
            fear().frighten(f, touched);
            threats.addUnmarked(new Hit.Circle(touched.pos.x, touched.pos.z, 0.8f, 0, 2.4f), t, 2);
            f.particle("SQUID_INK", touched.pos.x, 1.6f, touched.pos.z, 30, 0.4f);
            touched = null;
            next(t);
        }
        if (t < begins) return;
        if (t == begins) {
            float[] from = seat(face);
            f.sound(nightmare() ? "entity.witch.ambient" : "entity.fox.sleep", from[0], MOUTH, from[1], 3f, 0.6f);
        }
        if (t == begins + inhale && t + flight < deadline()) {
            float[] spot = within(stage.target.pos.x, stage.target.pos.z, 4.5f);
            markX = spot[0];
            markZ = spot[1];
            out = true;
            float[] from = seat(face);
            if (nightmare()) threats.add(new Hit.Circle(markX, markZ, 2.0f * big(), 0, 2.6f), t + flight, 6);
            else volley = new Tasks.Volley(from[0], MOUTH, from[1], markX, markZ, t, flight, 0);
        }
        if (!out) return;
        if (nightmare()) {
            float[] at = drifting(t);
            if (t < begins + inhale + flight) f.target("red", at[0], at[1], at[2], 0.9f);
            else if (t >= begins + inhale + flight + 6) next(t);
            return;
        }
        if (volley.update(f, t)) {
            threats.addUnmarked(new Hit.Circle(markX, markZ, 1.6f * big(), 0, 2.6f), t, 3);
            f.particle("EXPLOSION", markX, 1, markZ, 3, 0.5f);
            f.sound("entity.generic.explode", markX, 1, markZ, 2f, 1.4f);
            next(t);
        } else if (volley.returned() > 0) {
            returned++;
            float[] from = seat(face);
            f.sound("entity.player.burp", from[0], MOUTH, from[1], 3f, 0.7f);
            f.particle("HEART", from[0], MOUTH + 1, from[1], 8, 0.8f);
            next(t);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals("red")) touched = by;
        else if (id.equals(Tasks.Volley.ID) && volley != null) volley.strike(now);
    }

    @Override
    protected boolean done() {
        return returned >= wanted;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        boolean playing = playing(t) && begins >= 0;
        for (int i = 0; i < FACES; i++) {
            float[] at = seat(i);
            float yaw = (float) Math.atan2(-at[0], -at[1]) + PI;
            boolean speaking = playing && i == face && t >= begins;
            float swell = speaking && t < begins + inhale ? 1 + 0.2f * (t - begins) / inhale : 1;
            float sunk = -4.6f * (1 - rise);
            put(f, posts[i], at[0], sunk, at[1]);
            put(f, masks[i], at[0], MOUTH + 0.4f + sunk, at[1]).rotY(yaw).scale(swell);
            put(f, lids[i], at[0], MOUTH + 0.4f + sunk, at[1]).rotY(yaw).scale(swell);
            put(f, wide[i], at[0], MOUTH + 0.4f + sunk, at[1]).rotY(yaw).scale(swell);
            hide(f, speaking && nightmare() ? lids[i] : wide[i]);
            if (speaking && t < begins + inhale && t % 4 == 0) {
                f.dust(nightmare() ? 0xFF2030 : 0x90D0FF, at[0] * 0.9f, MOUTH, at[1] * 0.9f, 10, 0.5f, 1.4f);
            }
        }
        hide(f, bubbles[0], bubbles[1], mark);
        if (!playing || !out) return;
        put(f, mark, markX, 0.09f, markZ).rotY(t * 0.08);
        float[] at = nightmare() ? drifting(t) : volley.at(t);
        int which = nightmare() ? 1 : 0;
        f.bone(bubbles[which]).visible = true;
        put(f, bubbles[which], at[0], at[1], at[2]).rotY(t * 0.15).rotX(t * 0.09);
        f.particle(nightmare() ? "SMOKE" : "END_ROD", at[0], at[1], at[2], 2, 0.2f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (!out || nightmare() || volley == null) return Coach.NONE;
        return volley.coach(me, t, "Punch it back");
    }
}
