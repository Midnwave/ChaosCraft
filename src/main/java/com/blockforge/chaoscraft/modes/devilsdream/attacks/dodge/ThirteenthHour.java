package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * You stand on the face of a clock that is wrong. The tall hour hand creeps on, so walk ahead of it; the
 * thin minute hand runs backwards at your ankles, so jump it. Now and then time skips and the hour hand
 * is suddenly somewhere else: a ghost shows where.
 */
final class ThirteenthHour extends DreamScript {
    private static final float INNER = 2.5f;
    private static final float OUTER = 7.5f;

    private Bone face, hour, minute, ghost, hub;
    private float start, minuteStart;
    private int[] skips;
    private float[] leaps;
    private int first, end;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + Math.round(stage.option("active-ticks"));
        start = roll(0, TAU);
        minuteStart = start + PI;
        int count = Math.round(stage.option("skips"));
        skips = new int[count];
        leaps = new float[count];
        for (int i = 0; i < count; i++) {
            skips[i] = first + (end - first) * (i + 1) / (count + 1);
            leaps[i] = (stage.random.nextBoolean() ? 1 : -1) * roll(1.2f, 2.0f);
        }
        face = bone();
        Dream.ring(face, "polished_blackstone", OUTER + 0.4f, 48, 0.6f, 0.14f, 0.07f);
        Dream.ring(face, "gold_block", OUTER + 0.8f, 48, 0.2f, 0.2f, 0.1f);
        for (int n = 0; n < 12; n++) {
            double a = TAU * n / 12;
            float x = sin(a) * (OUTER - 0.1f), z = cos(a) * (OUTER - 0.1f);
            int strokes = n % 3 == 0 ? 3 : 1;
            for (int s = 0; s < strokes; s++) {
                float off = (s - (strokes - 1) / 2f) * 0.3f;
                face.add(Dream.part("gold_block", x + cos(a) * off, 0.14f, z - sin(a) * off, 0.14f, 0.16f, 0.8f)
                        .rotY(a));
            }
        }
        hub = bone();
        Dream.disc(hub, "gilded_blackstone", INNER - 0.5f, 0.25f, 0.12f, 5);
        Dream.box(hub, "polished_blackstone", 0, 1.4f, 0, 0.8f, 2.8f, 0.8f);
        Dream.orb(hub, "gold_block", 0, 3.1f, 0, 0.55f);
        hour = hand("netherite_block", "crimson_planks", 1.1f, 2.6f);
        ghost = hand("red_stained_glass", "red_stained_glass", 0.8f, 2.4f);
        minute = bone();
        for (int i = 0; i < 7; i++) {
            float z = INNER - 0.6f + i * 0.85f;
            Dream.box(minute, "gold_block", 0, 0.32f, z, 0.35f, 0.14f, 0.88f);
        }
        Dream.box(minute, "iron_block", 0, 0.3f, OUTER + 0.2f, 0.6f, 0.1f, 0.6f);
        hold(Fence.circle(0, 0, OUTER));
    }

    private Bone hand(String spine, String body, float width, float height) {
        Bone b = bone();
        for (int i = 0; i < 6; i++) {
            float z = INNER - 0.4f + i * 1.0f;
            Dream.box(b, body, 0, height / 2, z, width * 0.8f, height - 0.3f * (i % 2), 1.04f);
            Dream.box(b, spine, 0, height - 0.1f, z, width, 0.2f, 0.7f);
        }
        b.add(Dream.part(spine, 0, height / 2, OUTER - 0.4f, width, height * 0.7f, 1.0f).rotY(PI / 4));
        return b;
    }

    @Override
    public int duration() {
        return end + 16;
    }

    private float hourAngle(int t) {
        float angle = start + 0.033f * stage.speed() * Math.max(0, t - first);
        for (int i = 0; i < skips.length; i++) if (t >= skips[i]) angle += leaps[i];
        return angle;
    }

    private float minuteAngle(int t) {
        return minuteStart - 0.085f * stage.speed() * Math.max(0, t - first);
    }

    private static Hit lane(float angle, float width, float high) {
        return new Hit.Lane(sin(angle) * INNER, cos(angle) * INNER, sin(angle) * OUTER, cos(angle) * OUTER,
                width, 0, high);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(3);
        // The spindle burns, so there is no standing in the middle
        hits.add(new Hit.Circle(0, 0, 1.7f, 0, 3));
        hits.add(lane(hourAngle(t), 1.0f, 2.8f));
        if (t >= first + 20) hits.add(lane(minuteAngle(t), 0.45f, 0.55f));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 14f);
        put(f, face, 0, -0.3f * (1 - rise), 0);
        put(f, hub, 0, -3.5f * (1 - rise), 0).rotY(t * 0.05);
        if (t >= end) {
            hide(f, hour, minute, ghost);
        } else {
            put(f, hour, 0, -2.6f * (1 - smooth((t - first + 14) / 12f)), 0).rotY(hourAngle(t));
            Frame.State thin = put(f, minute, 0, 0, 0).rotY(minuteAngle(t));
            if (t < first + 10) thin.hide();
            f.bone(ghost).hide();
            for (int i = 0; i < skips.length; i++) {
                if (t >= skips[i] - lead() && t < skips[i]) {
                    Frame.State state = f.bone(ghost);
                    state.visible = t % 4 < 3;
                    state.at(0, 0, 0).rotY(hourAngle(skips[i]));
                    if (t % 5 == 0) f.sound("block.note_block.hat", 0, 2, 0, 3, 0.7f + (t % 10) * 0.08f);
                }
                if (t == skips[i]) {
                    f.sound("block.bell.resonate", 0, 3, 0, 3, 0.6f);
                    f.sound("entity.enderman.teleport", 0, 3, 0, 3, 0.5f);
                    float angle = hourAngle(t);
                    f.particle("REVERSE_PORTAL", sin(angle) * 5, 1.3f, cos(angle) * 5, 60, 0.9f);
                }
            }
            if (t % 20 == 0) f.sound("block.note_block.basedrum", 0, 3, 0, 2, 0.6f);
            float angle = hourAngle(t);
            if (t % 3 == 0 && t >= first) f.particle("SMALL_FLAME", sin(angle) * 5, 2.7f, cos(angle) * 5, 6, 1.2f);
        }
        if (t >= first && t % 3 == 0) f.particle("SOUL_FIRE_FLAME", 0, 0.5f, 0, 10, 0.8f);
        if (t == 0) f.sound("block.bell.use", 0, 3, 0, 3, 0.5f);
        if (t == 4) f.notice("The thirteenth hour: stay ahead of the tall hand, jump the thin one", 0xE0B040);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
