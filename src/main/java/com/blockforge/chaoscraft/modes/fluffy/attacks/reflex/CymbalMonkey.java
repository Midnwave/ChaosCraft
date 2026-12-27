package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

import java.util.ArrayList;
import java.util.List;

/**
 * A wind-up monkey as big as a shed clashes two cymbals over the garden, at your shins (hop) or your ears
 * (duck). It gets faster, and now and then it only pretends, then clashes at once.
 */
final class CymbalMonkey extends Reflex {
    private record Clash(int from, int strike, boolean high, boolean fake, float axis) {}

    private final List<Clash> clashes = new ArrayList<>();
    private Bone monkey, key;
    private final Bone[] cymbal = new Bone[2], arm = new Bone[2];
    private float cx, cz, high;

    @Override
    protected float yard() {
        return sized(7);
    }

    @Override
    protected void make() {
        int count = Math.round(stage.option("clashes"));
        float wind = stage.option("wind-ticks");
        int fakes = Math.min(count - 1, Math.round(stage.option("fakes")));
        boolean[] fake = new boolean[count];
        for (int i = 0; i < fakes; i++) {
            int at = 1 + stage.random.nextInt(count - 1);
            while (fake[at]) at = 1 + at % (count - 1);
            fake[at] = true;
        }
        int t = stage.warn();
        boolean one = false, two = false;
        for (int k = 0; k < count; k++) {
            int w = Math.max(17, beat(wind - k * 2));
            boolean up = stage.random.nextBoolean();
            if (k >= 2 && up == one && up == two) up = !up;
            two = one;
            one = up;
            float axis = stage.random.nextFloat() * (float) (Math.PI * 2);
            if (fake[k]) {
                int stop = t + Math.round(w * 0.75f);
                clashes.add(new Clash(t, stop, up, true, axis));
                t = stop + 7;
                w = 15;
            }
            clashes.add(new Clash(t, t + w, up, false, axis));
            t += w + 5;
        }
        end = t + 25;

        monkey = bone();
        FluffyShapes.add(monkey, "brown_wool", 0, 2.2f, 0, 2.6f, 2.6f, 1.8f);
        FluffyShapes.add(monkey, "stripped_birch_log", 0, 2.0f, 0.95f, 1.6f, 1.8f, 0.15f);
        FluffyShapes.ball(monkey, "brown_wool", 0, 4.4f, 0, 1.2f);
        FluffyShapes.ball(monkey, "stripped_birch_log", 0, 4.1f, 0.8f, 0.65f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(monkey, "brown_wool", side * 1.3f, 4.9f, 0, 0.5f);
            FluffyShapes.add(monkey, "white_concrete", side * 0.45f, 4.75f, 1.15f, 0.45f, 0.5f, 0.15f);
            FluffyShapes.add(monkey, "black_concrete", side * 0.45f, 4.7f, 1.25f, 0.2f, 0.26f, 0.08f);
            FluffyShapes.add(monkey, "brown_wool", side * 0.9f, 0.45f, 0.7f, 0.9f, 0.9f, 1.9f);
        }
        FluffyShapes.add(monkey, "red_concrete", 0, 5.75f, 0, 1.1f, 0.8f, 1.1f);
        FluffyShapes.add(monkey, "gold_block", 0, 6.3f, 0, 0.2f, 0.35f, 0.2f);
        FluffyShapes.add(monkey, "red_concrete", 0, 3.3f, 0.95f, 2.0f, 0.35f, 0.25f);
        key = bone();
        FluffyShapes.add(key, "gold_block", 0, 0, -0.4f, 0.25f, 0.25f, 0.8f);
        FluffyShapes.add(key, "gold_block", 0, 0, -0.9f, 1.5f, 0.6f, 0.25f);
        for (int i = 0; i < 2; i++) {
            cymbal[i] = bone();
            FluffyShapes.disc(cymbal[i], "gold_block", 0, 0, 0, 2.2f * size, 0.22f);
            FluffyShapes.disc(cymbal[i], "raw_gold_block", 0, 0.15f, 0, 0.8f * size, 0.16f);
            arm[i] = bone();
            FluffyShapes.add(arm[i], "brown_wool", 0, 0, 0.5f, 0.55f, 0.55f, 1);
        }
    }

    private Clash current(int t) {
        for (Clash clash : clashes) {
            if (t < clash.strike() + (clash.fake() ? 7 : 5)) return clash;
        }
        return clashes.getLast();
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) {
            f.notice("Low cymbals: hop. High cymbals: duck.", 0xFFD23F);
            float[] start = aim(stage.target, 1);
            cx = start[0];
            cz = start[1];
        }
        Clash now = current(t);
        float axis = now.axis(), y = now.high() ? 2.05f : 0.3f;
        int index = clashes.indexOf(now);
        // The clash straight after a pretend one stays put, so it lands where the monkey drew back from
        if (t == now.from() && (index == 0 || !clashes.get(index - 1).fake())) {
            float[] at = aim(stage.target, 1);
            cx = at[0];
            cz = at[1];
        }
        int d = t - now.from();
        high = lerp(high, y, 0.45f);

        float away;
        if (t < now.from()) {
            away = 6.5f;
        } else if (now.fake()) {
            float p = (t - now.from()) / (float) (now.strike() - now.from());
            away = p < 1 ? 6.5f - 4.7f * p * p : 1.8f + 3.2f * clamp01((t - now.strike()) / 7f);
        } else {
            float p = clamp01(d / (float) (now.strike() - now.from()));
            float start = d >= 0 ? 5.5f : 6.5f;
            away = t <= now.strike() ? start * (1 - p * p) : 4 * smooth((t - now.strike()) / 4f);
        }
        float rise = smooth(t / 18f);
        float side = axis + (float) Math.PI / 2;
        float mx = cx + sin(side) * 7, mz = cz + cos(side) * 7;
        float face = heading(cx - mx, cz - mz);
        f.bone(monkey).at(mx, -7 * (1 - rise), mz).rotY(face);
        f.bone(key).at(mx - sin(face) * 0.9f, 2.6f - 7 * (1 - rise), mz - cos(face) * 0.9f).rotY(face).rotZ(t * 0.2);
        for (int i = 0; i < 2; i++) {
            float sign = i == 0 ? -1 : 1;
            float out = away + 2.2f * size;
            float x = cx + sin(axis) * out * sign, z = cz + cos(axis) * out * sign;
            float tilt = t >= now.strike() && t < now.strike() + 5 && !now.fake() ? 0.12f * sin(t * 2.5) : 0;
            f.bone(cymbal[i]).at(x, high - 7 * (1 - rise), z).rotX(tilt);
            float[] shoulder = turned(mx, mz, face, -sign * 1.4f, 0.3f);
            stretch(f.bone(arm[i]), shoulder[0], 3.0f - 7 * (1 - rise), shoulder[1], x, high - 7 * (1 - rise), z);
        }

        if (t >= now.from() && t < now.strike() && t % 4 == 0) {
            int colour = now.high() ? 0xC77DFF : 0xFFD23F;
            for (int i = -8; i <= 8; i++) {
                f.dust(colour, cx + sin(axis) * i * 0.6f, y, cz + cos(axis) * i * 0.6f, 1, 0, 1.3f);
            }
        }
        if (d == 0) f.sound("block.lever.click", cx, 2, cz, 3f, now.high() ? 1.6f : 0.8f);
        if (d > 0 && t < now.strike() && d % 5 == 0) {
            f.sound("block.note_block.cow_bell", cx, 2, cz, 2f, (now.high() ? 1.3f : 0.7f) + d * 0.01f);
        }
        if (now.fake() && t == now.strike()) f.sound("block.note_block.chime", cx, y, cz, 3f, 2f);
        if (!now.fake() && t == now.strike() - 6) {
            plan(now.strike(), now.strike() + 3, new Hit.Circle(0, 0, yard() + 1,
                    now.high() ? 1.55f : 0, now.high() ? 2.5f : 0.55f));
        }
        if (!now.fake() && t == now.strike()) {
            f.sound("block.bell.use", cx, y, cz, 4f, now.high() ? 1.4f : 0.9f);
            f.sound("block.anvil.land", cx, y, cz, 2f, 1.8f);
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * i / 24;
                f.particle("CRIT", sin(a) * yard() * 0.6f, y, cos(a) * yard() * 0.6f, 4, 0.3f);
                f.dust(0xFFE680, sin(a) * yard() * 0.9f, y, cos(a) * yard() * 0.9f, 2, 0.2f, 1.8f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (Clash clash : clashes) {
            if (clash.fake() || t > clash.strike() + 3) continue;
            if (t < clash.from() - 2) return Coach.NONE;
            Coach way = Coach.NONE.lookingAt(cx, cz).saying(clash.high() ? "Duck as they meet" : "Hop as they meet");
            if (clash.high()) return t >= clash.strike() - 5 ? way.andSneak() : way;
            return t >= clash.strike() - 3 && t < clash.strike() && me.air <= 0.001f ? way.andJump() : way;
        }
        return Coach.NONE;
    }
}
