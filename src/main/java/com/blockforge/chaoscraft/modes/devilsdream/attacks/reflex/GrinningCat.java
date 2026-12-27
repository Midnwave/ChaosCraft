package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A striped cat as tall as a door prowls circles round you. Never take your eyes off it, and hop its
 * tail when it lashes. When it fades out, find the grin again.
 */
final class GrinningCat extends ReflexHunt {
    private static final float OFF = 5.5f, SWEEP = 0.95f;
    private static final int LASH = 8;

    private Bone body, head, grin, tail;
    private int[] sweeps, vanishes;
    private int first, end, tell, gone = -100, lash = -100;
    private float speed, angle, lashAim, cx, cz, lockX, lockZ;

    @Override
    protected void build() {
        int lashes = count("sweeps");
        int fades = count("vanishes");
        speed = 0.055f * stage.option("orbit") * pace();
        tell = span(16, 14);
        first = stage.warn();
        int every = span(52, 42);
        sweeps = new int[lashes];
        for (int i = 0; i < lashes; i++) sweeps[i] = first + 14 + i * every;
        end = sweeps[lashes - 1] + tell + LASH + 20;
        vanishes = new int[Math.min(fades, lashes - 1)];
        for (int i = 0; i < vanishes.length; i++) {
            vanishes[i] = sweeps[i * (lashes - 1) / vanishes.length] + tell + LASH + 2;
        }
        angle = (float) Math.atan2(stage.target.facing.x, stage.target.facing.z);
        float[] at = polar(angle, OFF);
        cx = at[0];
        cz = at[1];
        float s = big();
        body = bone();
        box(body, "purple_concrete", 0, 1.3f, -0.4f, 1.3f * s, 1.2f, 2.0f);
        for (int i = 0; i < 3; i++) box(body, "magenta_concrete", 0, 1.3f, -1.1f + i * 0.65f, 1.36f * s, 1.26f, 0.22f);
        for (int side = -1; side <= 1; side += 2) {
            box(body, "purple_concrete", side * 0.45f * s, 0.4f, 0.45f, 0.4f, 0.8f, 0.45f);
            box(body, "purple_concrete", side * 0.45f * s, 0.4f, -1.2f, 0.4f, 0.8f, 0.45f);
        }
        head = bone();
        box(head, "purple_concrete", 0, 2.65f, 0.75f, 2.0f * s, 1.6f, 1.2f);
        for (int side = -1; side <= 1; side += 2) {
            box(head, "magenta_concrete", side * 0.7f * s, 3.65f, 0.75f, 0.5f, 0.55f, 0.4f);
            box(head, "magenta_concrete", side * 0.8f * s, 4.05f, 0.75f, 0.24f, 0.3f, 0.25f);
            box(head, "verdant_froglight", side * 0.45f * s, 2.95f, 1.37f, 0.45f, 0.36f, 0.05f);
            box(head, "black_concrete", side * 0.45f * s, 2.95f, 1.41f, 0.1f, 0.32f, 0.03f);
            for (int i = -1; i <= 1; i++) {
                beam(head, "white_wool", side * 0.7f, 2.4f + i * 0.14f, 1.36f, side * 1.55f, 2.4f + i * 0.34f, 1.36f, 0.05f);
            }
        }
        box(head, "pink_concrete", 0, 2.6f, 1.38f, 0.24f, 0.18f, 0.06f);
        grin = bone();
        for (int i = -5; i <= 5; i++) {
            float lift = i * i * 0.022f;
            box(grin, "sea_lantern", i * 0.15f * s, 2.12f + lift, 1.39f, 0.14f, 0.24f, 0.05f);
        }
        tail = bone();
        for (int i = 0; i < 9; i++) {
            box(tail, i % 2 == 0 ? "purple_concrete" : "magenta_concrete", 0, 0, 0.45f + i * 0.9f, 0.42f - i * 0.025f,
                    0.34f, 0.92f);
        }
        hold(Fence.circle(0, 0, 9.5f));
    }

    @Override
    public int duration() {
        return end + 14;
    }

    private boolean unseen(int t) {
        return t - gone >= 0 && t - gone < 24;
    }

    @Override
    protected List<Hit> live(int t) {
        if (t < first || t >= end || unseen(t)) return List.of();
        return List.of(new Hit.Unseen(cx, cz, stage.target.pos.x, stage.target.pos.z, 2));
    }

    @Override
    protected void step(int t, Frame f) {
        Actor prey = stage.target;
        for (int at : vanishes) {
            if (t != at) continue;
            gone = t;
            f.particle("WITCH", cx, 2.5f, cz, 40, 0.9f);
            f.sound("entity.cat.hiss", cx, 2, cz, 3, 0.6f);
            angle += (stage.random.nextBoolean() ? 1 : -1) * roll(1.8f, 2.8f);
        }
        boolean lashing = t >= lash && t < lash + tell + LASH;
        if (!lashing) {
            angle += speed;
            float[] at = polar(angle, OFF);
            cx = prey.pos.x + at[0];
            cz = prey.pos.z + at[1];
        }
        for (int at : sweeps) {
            if (t != at) continue;
            lash = t;
            lockX = cx;
            lockZ = cz;
            lashAim = bearing(cx, cz, prey.pos.x, prey.pos.z);
            for (int k = 0; k < LASH; k++) {
                float from = lashAim - SWEEP + 2 * SWEEP * k / LASH;
                threats.addUnmarked(new Hit.Sector(lockX, lockZ, 1.2f, 10, from, from + 2 * SWEEP / LASH, -1, ANKLE),
                        t + tell + k, 1);
            }
            f.sound("entity.cat.purreow", cx, 2, cz, 4, 0.5f);
        }
        int since = t - lash;
        if (since >= 0 && since < tell + LASH) {
            outline(t, f, new Hit.Sector(lockX, lockZ, 1.2f, 10, lashAim - SWEEP, lashAim + SWEEP, 0, 1), 0xFF50D0);
        }

        float rise = smooth(t / 18f) * (1 - smooth((t - end) / 12f));
        float y = -5 * (1 - rise) + Math.abs(sin(t * 0.3f)) * (lashing ? 0 : 0.18f);
        float facing = bearing(cx, cz, prey.pos.x, prey.pos.z);
        boolean faded = t - gone >= 0 && t - gone < 10;
        boolean onlyGrin = t - gone >= 10 && t - gone < 18;
        Frame.State b = put(f, body, cx, y, cz).rotY(facing);
        Frame.State h = put(f, head, cx, y, cz).rotY(facing);
        if (faded || onlyGrin) {
            b.hide();
            h.hide();
        }
        Frame.State g = put(f, grin, cx, y, cz).rotY(facing);
        if (faded) g.hide();
        float lift = 1.3f;
        double swing = facing + PI + sin(t * 0.12f) * 0.5f;
        if (since >= 0 && since < tell) {
            lift = lerp(1.3f, 0.35f, smooth((since - tell + 6) / 6f));
            swing = lashAim - SWEEP;
        } else if (since >= tell && since < tell + LASH) {
            lift = 0.3f;
            swing = lashAim - SWEEP + 2 * SWEEP * (since - tell + 0.5f) / LASH;
        }
        Frame.State whip = put(f, tail, cx, lift + y, cz).rotY(swing);
        if (since >= 0 && since < tell) whip.rotX(-0.55 * (1 - smooth((since - tell + 6) / 6f)));
        if (faded || onlyGrin) whip.hide();
        if (since == tell) f.sound("entity.player.attack.sweep", lockX, 0.5f, lockZ, 5, 0.6f);
        if (since >= tell && since < tell + LASH) {
            for (int r = 3; r <= 9; r += 2) f.particle("CRIT", lockX + sin(swing) * r, 0.3f, lockZ + cos(swing) * r, 4, 0.3f);
        }
        if (t - gone == 10) {
            f.sound("entity.cat.purr", cx, 2, cz, 5, 1.6f);
            f.particle("END_ROD", cx, 2.3f, cz, 16, 0.8f);
        }
        if (!faded && t % 24 == 0 && t < end) f.sound("entity.cat.ambient", cx, 2, cz, 3, 0.6f);
        if (t % 5 == 0 && !faded && t < end) f.particle("WITCH", cx, 0.6f, cz, 3, 0.5f);
        if (t == 4) f.notice("Never lose sight of it. Hop the tail", 0xFF80FF);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < first - 14 || t >= end) return Coach.NONE;
        return new Coach(null, null, false, false, false, "Keep your eyes on it").lookingAt(cx, cz);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
