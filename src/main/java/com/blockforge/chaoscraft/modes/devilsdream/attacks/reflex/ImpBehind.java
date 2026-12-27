package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Something giggles at your back. Turn and punch the purple imp before its fork comes round; the burning
 * one cannot be touched, so run clear of it instead.
 */
final class ImpBehind extends ReflexHunt {
    private static final float BACK = 2.6f, SWING = 3.4f, BLAZE = 4.0f;

    private Bone purple, burning;
    private boolean[] fire, struck;
    private int imps, windup, period, first;
    private float x, z, offX, offZ, atX, atZ;

    @Override
    protected void build() {
        imps = count("imps");
        windup = span(stage.option("windup-ticks"), 22);
        period = windup + 12;
        first = Math.max(2, stage.warn() - windup + 10);
        fire = new boolean[imps];
        struck = new boolean[imps];
        for (int left = Math.min(count("burning"), imps - 2), tries = 0; left > 0 && tries < 200; tries++) {
            int i = 1 + stage.random.nextInt(imps - 1);
            if (!fire[i] && !fire[i - 1]) {
                fire[i] = true;
                left--;
            }
        }
        purple = imp("purple_concrete", "magenta_wool", "amethyst_block");
        burning = imp("magma_block", "orange_concrete", "shroomlight");
    }

    private Bone imp(String skin, String belly, String eyes) {
        Bone b = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(b, skin, side * 0.17f, 0.25f, 0, 0.18f, 0.5f, 0.2f);
            beam(b, skin, side * 0.3f, 0.95f, 0, side * 0.6f, 0.65f, 0.3f, 0.14f);
            beam(b, "black_concrete", side * 0.18f, 1.75f, 0, side * 0.45f, 2.15f, 0, 0.13f);
            box(b, eyes, side * 0.14f, 1.52f, 0.29f, 0.13f, 0.1f, 0.05f);
            beam(b, skin, side * 0.3f, 1.1f, -0.2f, side * 1.0f, 1.55f, -0.4f, 0.1f);
        }
        box(b, skin, 0, 0.8f, 0, 0.6f, 0.65f, 0.4f);
        box(b, belly, 0, 0.75f, 0.21f, 0.36f, 0.4f, 0.04f);
        box(b, skin, 0, 1.47f, 0, 0.6f, 0.55f, 0.55f);
        box(b, "black_concrete", 0, 1.32f, 0.29f, 0.32f, 0.09f, 0.04f);
        beam(b, skin, 0, 0.6f, -0.2f, 0, 0.3f, -0.9f, 0.09f);
        beam(b, "iron_block", 0.65f, 0.2f, 0.35f, 0.65f, 2.2f, 0.35f, 0.08f);
        box(b, "iron_block", 0.65f, 2.2f, 0.35f, 0.55f, 0.08f, 0.08f);
        for (int i = -1; i <= 1; i++) box(b, "iron_block", 0.65f + i * 0.24f, 2.4f, 0.35f, 0.08f, 0.35f, 0.08f);
        return b;
    }

    @Override
    public int duration() {
        return first + imps * period + 12;
    }

    private int lock(int i) {
        return windup - (fire[i] ? 14 : 4);
    }

    @Override
    protected List<Hit> live(int t) {
        int i = (t - first) / period;
        if (t < first || i >= imps || struck[i]) return List.of();
        int since = t - first - i * period;
        if (since < windup || since >= windup + 2) return List.of();
        return List.of(new Hit.Circle(atX, atZ, fire[i] ? BLAZE : SWING, -1, 3));
    }

    @Override
    protected void step(int t, Frame f) {
        int i = t < first ? -1 : (t - first) / period;
        if (i < 0 || i >= imps) {
            hide(f, purple, burning);
            return;
        }
        int since = t - first - i * period;
        Actor prey = victim(i);
        if (since == 0) {
            // It comes up behind whichever way you happen to be facing
            float fx = prey.facing.x, fz = prey.facing.z;
            float length = Math.max(0.1f, (float) Math.hypot(fx, fz));
            offX = -fx / length * BACK;
            offZ = -fz / length * BACK;
            f.sound(fire[i] ? "entity.blaze.ambient" : "entity.vex.ambient", prey.pos.x + offX, 1.5f,
                    prey.pos.z + offZ, 5, fire[i] ? 1.6f : 1.4f);
            f.sound("entity.witch.ambient", prey.pos.x + offX, 1.5f, prey.pos.z + offZ, 4, 1.8f);
        }
        Bone body = fire[i] ? burning : purple;
        hide(f, fire[i] ? purple : burning);
        if (since <= lock(i)) {
            x = prey.pos.x + offX;
            z = prey.pos.z + offZ;
            atX = x + prey.velocity.x * (since == lock(i) ? 4 : 0);
            atZ = z + prey.velocity.z * (since == lock(i) ? 4 : 0);
        }
        float facing = bearing(x, z, prey.pos.x, prey.pos.z);
        boolean gone = struck[i] || since >= windup + 7;
        float wind = clamp01((since - lock(i)) / (float) Math.max(1, windup - lock(i)));
        float spin = since >= windup ? clamp01((since - windup) / 5f) * TAU : -wind * 0.8f;
        Frame.State state = put(f, body, x, smooth(since / 6f) * 2 - 2 + 0.15f + Math.abs(sin(t * 0.4f)) * 0.12f, z)
                .rotY(facing + spin).scale(1.15f);
        if (gone) state.hide();
        if (gone) return;
        if (!fire[i] && since >= 3 && since < windup) f.target("imp" + i, x, 1.2f, z, 0.9f);
        float radius = fire[i] ? BLAZE : SWING;
        if (since > lock(i) && since < windup) outline(t, f, new Hit.Circle(atX, atZ, radius, 0, 2), fire[i] ? 0xFF8000 : 0xC040FF);
        if (t % 2 == 0) {
            if (fire[i]) f.particle("FLAME", x, 1.2f, z, 6, 0.4f);
            else f.dust(0xB040FF, x, 1.3f, z, 4, 0.5f, 1.1f);
        }
        if (since == lock(i)) f.sound("block.note_block.bell", x, 2, z, 4, fire[i] ? 0.6f : 1.6f);
        if (since == windup) {
            f.sound("entity.player.attack.sweep", atX, 1, atZ, 5, 0.6f);
            for (int n = 0; n < 24; n++) {
                float[] edge = polar(n * TAU / 24, radius * 0.8f);
                f.particle(fire[i] ? "FLAME" : "SWEEP_ATTACK", atX + edge[0], 1, atZ + edge[1], 1, 0.2f);
            }
        }
        if (t == 4 || since == 2 && i == 0) f.notice("Punch the purple imp. Run from the burning one", 0xD080FF);
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int i = 0; i < imps; i++) {
            if (!fire[i] && id.equals("imp" + i)) struck[i] = true;
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = t < first ? -1 : (t - first) / period;
        if (i < 0 || i >= imps || struck[i]) return Coach.NONE;
        int since = t - first - i * period;
        if (since < 1 || since > windup + 1) return Coach.NONE;
        if (!fire[i]) return Coach.NONE.lookingAt(x, z).striking("imp" + i).saying("Turn and punch it");
        if (since <= lock(i)) return Coach.NONE.saying("Wait for it to set its feet");
        float[] out = nearest(me, (px, pz) -> Math.hypot(px - atX, pz - atZ) > BLAZE + 0.6f, 8);
        return out == null ? Coach.NONE : runTo(me, out[0], out[1], "Run clear");
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
