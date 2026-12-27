package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A teddy bear has found boxing gloves. Slip each quick jab with a short step, faster with every bout,
 * then duck the big swinging hook or get off the spot before the uppercut lands.
 */
final class TeddyBoxer extends Reflex {
    private record Bout(int from, int jabs, int lead, boolean hook, float perch, int way) {
        int jab(int j) {
            return from + 9 + lead + j * (lead + 5);
        }

        int finisher() {
            return jab(jabs - 1) + lead + 12;
        }
    }

    private Bout[] bouts;
    private Bone teddy;
    private final Bone[] glove = new Bone[2], arm = new Bone[2];
    private float width;
    private int sweep;
    private final float[][] lane = new float[2][];
    private final int[] thrown = {-100, -100};
    private float[] upper;

    @Override
    protected float yard() {
        return sized(5.5f);
    }

    @Override
    protected void make() {
        int count = Math.round(stage.option("bouts"));
        float punch = stage.option("punch-ticks");
        width = stage.option("glove") * size;
        sweep = Math.max(6, beat(7));
        bouts = new Bout[count];
        int at = stage.warn();
        float perch = stage.random.nextFloat() - 0.5f;
        for (int k = 0; k < count; k++) {
            int lead = Math.max(11, beat(punch + 1.5f - k * 0.5f));
            Bout bout = new Bout(at, 2 + (k % 3 == 0 ? 0 : 1), lead, k % 2 == 0, perch,
                    stage.random.nextBoolean() ? 1 : -1);
            bouts[k] = bout;
            if (bout.hook()) {
                float[] from = perch(bout);
                float middle = heading(-from[0], -from[1]);
                float step = (float) Math.toRadians(120) / sweep * bout.way();
                for (int j = 0; j < sweep; j++) {
                    float a = middle - step * sweep / 2 + step * (j + 0.5f);
                    float half = Math.abs(step) * 0.7f;
                    dangers.add(bout.finisher() + j, bout.finisher() + j + 1,
                            new Hit.Sector(from[0], from[1], 0, 2 * yard() + 4, a - half, a + half, 1.55f, 2.5f));
                }
            }
            at = bout.finisher() + sweep + 10;
            perch += (stage.random.nextBoolean() ? 1 : -1) * (1.2f + 1.4f * stage.random.nextFloat());
        }
        end = at + 16;

        teddy = bone();
        FluffyShapes.add(teddy, "brown_wool", 0, 1.9f, 0, 2.4f, 2.4f, 1.6f);
        FluffyShapes.add(teddy, "stripped_birch_log", 0, 1.8f, 0.85f, 1.5f, 1.6f, 0.12f);
        FluffyShapes.teddyHead(teddy, 4.0f, 1.1f, "brown_wool", "stripped_birch_log");
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(teddy, "brown_wool", s * 0.75f, 0.45f, 0.5f, 0.9f, 0.9f, 1.6f);
        }
        FluffyShapes.add(teddy, "gold_block", 0, 0.95f, 0.85f, 2.45f, 0.35f, 0.1f);
        for (int i = 0; i < 2; i++) {
            glove[i] = bone();
            FluffyShapes.ball(glove[i], "red_concrete", 0, 0, 0, 0.75f * size);
            FluffyShapes.add(glove[i], "red_concrete", (i == 0 ? 0.55f : -0.55f) * size, -0.15f, 0.1f * size,
                    0.45f * size, 0.5f * size, 0.6f * size);
            FluffyShapes.add(glove[i], "white_wool", 0, 0, -0.75f * size, 0.8f * size, 0.8f * size, 0.35f * size);
            arm[i] = bone();
            FluffyShapes.add(arm[i], "brown_wool", 0, 0, 0.5f, 0.55f, 0.55f, 1);
        }
    }

    private float[] perch(Bout bout) {
        float far = yard() + 1.8f;
        return new float[]{sin(bout.perch()) * far, cos(bout.perch()) * far};
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Jab, jab... step! Duck the hook!", 0xFF5050);
        int k = 0;
        while (k < bouts.length - 1 && t >= bouts[k + 1].from()) k++;
        Bout bout = bouts[k];
        float[] here = perch(bout);
        float x = here[0], z = here[1], y = -6 * (1 - smooth(t / 16f));
        if (k > 0 && t - bout.from() < 9) {
            float[] before = perch(bouts[k - 1]);
            float p = smooth((t - bout.from()) / 9f);
            x = lerp(before[0], x, p);
            z = lerp(before[1], z, p);
            y = sin(Math.PI * p) * 1.6f;
            if (t - bout.from() == 8) f.sound("block.wool.fall", x, 1, z, 4f, 0.5f);
        }
        float yaw = heading(-x, -z);
        float bounce = 0.15f * Math.abs(sin(t * 0.35));
        f.bone(teddy).at(x, y + bounce, z).rotY(yaw);
        if (t == bout.from() + 2) f.sound("block.bell.use", x, 3, z, 3f, 1.6f);

        for (int j = 0; j < bout.jabs(); j++) {
            int hit = bout.jab(j);
            int which = (j + (bout.way() > 0 ? 0 : 1)) % 2;
            if (t == hit - bout.lead()) {
                float[] prey = leading(stage.target, bout.lead() / 2, 0.3f);
                float[] from = turned(x, z, yaw, which == 0 ? 1.7f : -1.7f, 0.6f);
                float way = heading(prey[0] - from[0], prey[1] - from[1]);
                float far = (float) Math.hypot(prey[0] - from[0], prey[1] - from[1]);
                float[] to = turned(from[0], from[1], way, 0, far + 3);
                lane[which] = new float[]{from[0], from[1], to[0], to[1], far};
                thrown[which] = hit;
                plan(hit, hit + 2, new Hit.Lane(from[0], from[1], to[0], to[1], width, 0, 3));
                f.sound("item.armor.equip_leather", from[0], 2, from[1], 4f, 0.7f);
            }
        }
        if (!bout.hook() && t == bout.finisher() - Math.max(14, beat(16))) {
            upper = aim(stage.target, 0.3f);
            plan(bout.finisher(), bout.finisher() + 3, new Hit.Circle(upper[0], upper[1], width * 1.15f, 0, 3));
            f.sound("entity.breeze.inhale", upper[0], 1, upper[1], 4f, 0.8f);
        }

        int done = t - bout.finisher();
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.7f : -1.7f;
            float[] rest = turned(x, z, yaw, side, 1.3f);
            float gx = rest[0], gy = 2.3f + bounce * 2, gz = rest[1];
            float face = yaw;
            int since = t - thrown[i];
            if (thrown[i] >= 0 && since >= -bout.lead() && since < 7) {
                float[] l = lane[i];
                float way = heading(l[2] - l[0], l[3] - l[1]);
                face = way;
                float out;
                if (since < -4) out = -0.8f;
                else if (since < 2) out = l[4] * (since + 4) / 4f;
                else out = l[4] * 1.5f * (1 - (since - 2) / 5f);
                float[] at = turned(l[0], l[1], way, 0, out);
                gx = at[0];
                gz = at[1];
                gy = since < -4 ? 2.6f : 1.1f;
                if (since < 0) {
                    mark(t, f, 0xFF3A3A, new Hit.Lane(l[0], l[1], l[2], l[3], width, 0, 3));
                    f.dust(0xFF2020, gx, gy, gz, 5, 0.7f, 1.6f);
                }
                if (since == 0) {
                    f.sound("entity.player.attack.knockback", gx, 1, gz, 4f, 0.8f);
                    f.particle("CRIT", gx, 1, gz, 25, 0.6f);
                }
            }
            if (bout.hook() && done >= -12 && done < sweep + 3 && i == (bout.way() > 0 ? 1 : 0)) {
                float step = (float) Math.toRadians(120) / sweep * bout.way();
                float middle = heading(-here[0], -here[1]);
                float a = middle - step * sweep / 2 + step * (Math.max(0, Math.min(sweep - 1, done)) + 0.5f);
                float reach = done < 0 ? 2.5f : yard() * 1.6f + 1;
                float[] at = turned(here[0], here[1], a, 0, reach);
                gx = at[0];
                gz = at[1];
                gy = done < 0 ? 3.2f : 2.05f;
                face = a + (float) Math.PI / 2 * bout.way();
                if (done < 0 && t % 3 == 0) f.dust(0xC77DFF, gx, gy, gz, 8, 0.8f, 1.8f);
                if (done == -12) f.sound("block.note_block.bell", gx, 3, gz, 4f, 0.7f);
                if (done >= 0 && done < sweep) f.particle("SWEEP_ATTACK", (gx + here[0]) / 2, gy, (gz + here[1]) / 2,
                        2, 0.5f);
                if (done == 0) f.sound("entity.player.attack.sweep", here[0], 2, here[1], 4f, 0.6f);
            }
            float[] shoulder = turned(x, z, yaw, side * 0.75f, 0);
            f.bone(glove[i]).at(gx, gy + y - bounce, gz).rotY(face);
            stretch(f.bone(arm[i]), shoulder[0], 2.6f + y, shoulder[1], gx, gy + y - bounce, gz);
        }
        if (!bout.hook() && upper != null && done > -20 && done < 8) {
            if (done < 0) mark(t, f, 0xFFB020, new Hit.Circle(upper[0], upper[1], width * 1.15f, 0, 3));
            if (done == 0) {
                f.sound("entity.generic.explode", upper[0], 1, upper[1], 3f, 1.4f);
                f.particle("EXPLOSION", upper[0], 1, upper[1], 6, width * 0.6f);
            }
            if (done >= -3) {
                float up = smooth((done + 3) / 4f);
                f.bone(glove[0]).at(upper[0], -0.8f + 3.2f * up, upper[1]).rotX(-Math.PI / 2);
                stretch(f.bone(arm[0]), upper[0], -1.5f, upper[1], upper[0], -0.8f + 3.2f * up, upper[1]);
            }
        }
    }
}
