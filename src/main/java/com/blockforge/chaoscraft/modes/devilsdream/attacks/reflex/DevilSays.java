package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The devil calls the steps and counts three. With his horns alight he means it: jump, sneak, move or
 * stop. With dark horns it is a trick, and anyone who jumps or walks is burned.
 */
final class DevilSays extends ReflexHunt {
    private static final int JUMP = 0, DUCK = 1, MOVE = 2, STOP = 3;
    private static final String[] WORD = {"JUMP", "SNEAK", "MOVE", "STOP"};
    private static final float YARD = 8, BACK = 11;

    private Bone face, jaw, lit, dark, glare, blade, floor;
    private final Bone[] signs = new Bone[4], pips = new Bone[3];
    private int[] kind;
    private boolean[] trick;
    private int orders, react, cycle, first;

    @Override
    protected void build() {
        orders = count("orders");
        react = span(stage.option("react-ticks"), 22);
        cycle = react + 12;
        first = Math.max(2, stage.warn() - react + 6);
        kind = new int[orders];
        trick = new boolean[orders];
        int[] opening = {JUMP, DUCK, MOVE, STOP};
        for (int i = 3; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            int swap = opening[i];
            opening[i] = opening[k];
            opening[k] = swap;
        }
        for (int i = 0; i < orders; i++) kind[i] = i < 4 ? opening[i] : stage.random.nextInt(4);
        for (int left = Math.min(count("tricks"), orders - 2), tries = 0; left > 0 && tries < 300; tries++) {
            int i = 2 + stage.random.nextInt(orders - 2);
            if (!trick[i] && !trick[i - 1]) {
                trick[i] = true;
                if (kind[i] == STOP) kind[i] = stage.random.nextInt(3);
                left--;
            }
        }

        face = bone();
        box(face, "red_concrete", 0, 0.3f, 0, 5, 4.2f, 2);
        box(face, "red_nether_bricks", 0, 2.6f, 0, 4.2f, 0.6f, 2.1f);
        box(face, "red_nether_bricks", 0, 0.1f, -1.2f, 0.8f, 1.3f, 0.6f);
        for (int side = -1; side <= 1; side += 2) {
            box(face, "black_concrete", side * 1.2f, 1.1f, -1.02f, 1.3f, 0.75f, 0.1f);
            box(face, "shroomlight", side * 1.2f, 1.05f, -1.1f, 0.45f, 0.45f, 0.08f);
            beam(face, "black_wool", side * 0.4f, 1.6f, -1.1f, side * 2.0f, 2.3f, -1.1f, 0.32f);
            beam(face, "red_concrete", side * 2.5f, 0.6f, 0, side * 3.6f, 1.7f, 0, 0.7f);
        }
        jaw = bone();
        box(jaw, "red_concrete", 0, -2.6f, 0, 3.8f, 1.1f, 1.8f);
        box(jaw, "black_wool", 0, -3.5f, 0, 0.8f, 1.0f, 0.6f);
        for (int i = -3; i <= 3; i++) box(jaw, "bone_block", i * 0.48f, -1.95f, -0.85f, 0.28f, 0.5f, 0.2f);
        lit = horns("shroomlight");
        dark = horns("polished_blackstone");
        for (int i = 0; i < 4; i++) signs[i] = bone();
        beam(signs[JUMP], "lime_concrete", 0, -1.1f, 0, 0, 0.6f, 0, 0.55f);
        beam(signs[JUMP], "lime_concrete", -0.95f, 0.15f, 0, 0, 1.15f, 0, 0.45f);
        beam(signs[JUMP], "lime_concrete", 0.95f, 0.15f, 0, 0, 1.15f, 0, 0.45f);
        beam(signs[DUCK], "light_blue_concrete", 0, 1.1f, 0, 0, -0.6f, 0, 0.55f);
        beam(signs[DUCK], "light_blue_concrete", -0.95f, -0.15f, 0, 0, -1.15f, 0, 0.45f);
        beam(signs[DUCK], "light_blue_concrete", 0.95f, -0.15f, 0, 0, -1.15f, 0, 0.45f);
        beam(signs[MOVE], "yellow_concrete", -1.2f, 0, 0, 1.2f, 0, 0, 0.5f);
        for (int side = -1; side <= 1; side += 2) {
            beam(signs[MOVE], "yellow_concrete", side * 1.45f, 0, 0, side * 0.6f, 0.75f, 0, 0.4f);
            beam(signs[MOVE], "yellow_concrete", side * 1.45f, 0, 0, side * 0.6f, -0.75f, 0, 0.4f);
        }
        Sculpt.palm(signs[STOP], "white_concrete", "white_concrete", 0.95f);
        for (int i = 0; i < 3; i++) {
            pips[i] = bone();
            orb(pips[i], "glowstone", 0, 0, 0, 0.35f);
        }
        glare = bone();
        for (int side = -1; side <= 1; side += 2) box(glare, "redstone_block", side * 1.2f, 1.05f, -1.18f, 1.2f, 0.65f, 0.08f);
        blade = bone();
        ring(blade, "iron_block", 1, 24, 0.12f, 0.12f, 0);
        floor = bone();
        for (float r : new float[]{2, 4, 6, 8}) ring(floor, "magma_block", r, Math.round(r * 5), 0.5f, 0.1f, 0.05f);
        hold(Fence.circle(0, 0, YARD));
    }

    private Bone horns(String block) {
        Bone b = bone();
        Sculpt.horns(b, block, 2.7f, 1.7f, 1.7f);
        return b;
    }

    @Override
    public int duration() {
        return first + orders * cycle + 10;
    }

    @Override
    protected void step(int t, Frame f) {
        int i = Math.max(0, Math.min(orders - 1, (t - first) / cycle));
        int into = t - first - i * cycle;
        int k = kind[i];
        boolean fake = trick[i];
        if (into == 0) {
            int at = t + react;
            float all = YARD + 4;
            if (fake) {
                threats.addUnmarked(new Hit.Motion(0, 0, all), at - 4, 14);
            } else if (k == JUMP) {
                threats.addUnmarked(new Hit.Circle(0, 0, all, -1, ANKLE), at, 2);
            } else if (k == DUCK) {
                threats.addUnmarked(new Hit.Circle(0, 0, all, NECK, 2.8f), at, 3);
            } else if (k == MOVE) {
                for (Actor actor : stage.actors) {
                    threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.6f * big(), -1, 3), at, 3);
                }
            } else {
                threats.addUnmarked(new Hit.Motion(0, 0, all), at, 14);
            }
            f.sound("entity.illusioner.cast_spell", 0, 5, BACK, 5, fake ? 1.2f : 0.6f);
            f.sign(fake ? WORD[k].charAt(0) + WORD[k].substring(1).toLowerCase() + "..."
                    : "THE DEVIL SAYS " + WORD[k], 8, fake ? 0x909090 : 0xFF3020);
        }
        float rise = -12 * (1 - smooth(t / 20f));
        boolean calling = into >= 0 && into < react + 6;
        put(f, face, 0, 4.4f + rise, BACK);
        put(f, jaw, 0, 4.4f + rise - (into >= 0 && into < 10 ? Math.abs(sin(into * 0.9f)) * 0.6f : 0), BACK);
        Frame.State on = put(f, lit, 0, 4.4f + rise, BACK);
        Frame.State off = put(f, dark, 0, 4.4f + rise, BACK);
        if (fake || !calling) on.hide();
        else off.hide();
        if (calling && !fake) {
            for (int side = -1; side <= 1; side += 2) f.particle("FLAME", side * 3.2f, 8.3f + rise, BACK, 4, 0.3f);
        }
        for (int n = 0; n < 4; n++) {
            Frame.State sign = put(f, signs[n], 0, 7.6f + rise, BACK - 4);
            if (!calling || n != k) sign.hide();
            else sign.scale(1.3f + (into < 5 ? (5 - into) * 0.12f : 0));
        }
        for (int n = 0; n < 3; n++) {
            Frame.State pip = put(f, pips[n], (n - 1) * 1.1f, 6.0f + rise, BACK - 4);
            if (into < 0 || into >= react - react * n / 3 || !calling) pip.hide();
        }
        for (int n = 0; n < 4; n++) {
            if (into == react * n / 3) {
                f.sound("block.note_block.basedrum", 0, 4, 0, 5, n == 3 ? 1.6f : 1.0f);
                f.sound("block.note_block.bass", 0, 4, 0, 4, n == 3 ? 1.5f : 0.8f);
            }
        }
        int since = into - react;
        boolean struck = since >= 0 && since < 8;
        boolean wave = struck && !fake;
        Frame.State low = put(f, floor, 0, 0, 0);
        if (!(wave && k == JUMP || struck && fake)) low.hide();
        Frame.State high = put(f, blade, 0, 1.85f, 0).scale(1 + since * 1.3f, 1, 1 + since * 1.3f);
        if (!(wave && k == DUCK)) high.hide();
        Frame.State eyes = put(f, glare, 0, 4.4f + rise, BACK);
        if (!(wave && k == STOP)) eyes.hide();
        if (since == 0) {
            f.sound(k == DUCK && !fake ? "entity.player.attack.sweep" : "entity.blaze.shoot", 0, 1, 0, 5, 0.6f);
            if (fake || k == JUMP) {
                for (int n = 0; n < 40; n++) {
                    float[] at = polar(n * 2.4f, 1 + n % 8);
                    f.particle("FLAME", at[0], 0.2f, at[1], 3, 0.3f);
                }
            }
        }
        if (t == 4) f.notice("Obey only when his horns are alight", 0xFF6030);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
