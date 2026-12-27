package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A flash leaves a stone you standing where you were. Then the great eye comes round to look, and the
 * only thing in the dream that can hide you from it is yourself. What is left of you fidgets afterwards.
 */
final class HideBehindYourself extends Omen {
    private static final float YARD = 9;
    private static final float FAR = 14;
    private static final float HIGH = 5;
    private static final int STARE = 5;

    private record Opening(int at, float angle) {}

    private final List<Opening> openings = new ArrayList<>();
    private final List<float[]> stones = new ArrayList<>();
    private Bone[] statues;
    private Bone eye, lid, pupil;
    private int looks, look, period, first, cast, formed;
    private boolean twice;
    private float width, angle, was;

    @Override
    protected void build() {
        looks = count("looks");
        look = timed(stage.option("look-ticks"), 40);
        twice = fear().worst() >= 3;
        period = look + (twice ? 30 : 0) + 34;
        first = Math.max(stage.warn(), 20);
        width = stage.option("statue-width");
        angle = was = roll(0, TAU);
        hold(Fence.circle(0, 0, YARD));

        statues = bones(4);
        for (Bone statue : statues) {
            box(statue, "polished_andesite", -0.2f, 0.45f, 0, 0.36f, 0.9f, 0.4f);
            box(statue, "polished_andesite", 0.2f, 0.45f, 0, 0.36f, 0.9f, 0.4f);
            box(statue, "stone", 0, 1.15f, 0, width, 0.9f, 0.5f);
            box(statue, "stone", 0, 1.9f, 0, 0.66f, 0.66f, 0.6f);
            box(statue, "black_concrete", -0.14f, 1.96f, -0.31f, 0.12f, 0.12f, 0.04f);
            box(statue, "black_concrete", 0.14f, 1.96f, -0.31f, 0.12f, 0.12f, 0.04f);
            box(statue, "mossy_stone_bricks", 0, 0.05f, 0, width, 0.1f, 0.8f);
        }
        eye = bone();
        Decor.eyeball(eye, 1.7f, "magenta_concrete");
        pupil = bone();
        box(pupil, "redstone_block", 0, 0, -2.05f, 0.5f, 1.3f, 0.12f);
        lid = bone();
        box(lid, "black_wool", 0, 0, -2.0f, 3.6f, 1.8f, 0.3f);
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone statue : statues) if (statue == bone) return true;
        return false;
    }

    @Override
    public int duration() {
        return first + (looks - 1) * period + look + (twice ? 30 : 0) + 40;
    }

    private static Vector3f from(float angle) {
        return new Vector3f(sin(angle) * FAR, HIGH, cos(angle) * FAR);
    }

    @Override
    protected void step(int t, Frame f) {
        if (cast < looks && t == first + cast * period) {
            stones.clear();
            for (Actor actor : stage.actors) {
                if (stones.size() >= statues.length) break;
                stones.add(within(actor.pos.x, actor.pos.z, 6));
                f.particle("FLASH", actor.pos.x, 1.2f, actor.pos.z, 1, 0);
                f.sound("block.stone.place", actor.pos.x, 1, actor.pos.z, 3f, 0.6f);
            }
            was = angle;
            angle += (stage.random.nextBoolean() ? 1 : -1) * roll(1.8f, 2.8f);
            open(t + look, angle);
            float last = angle;
            if (twice) {
                last = angle + (stage.random.nextBoolean() ? 1.8f : -1.8f);
                open(t + look + 30, last);
                angle = last;
            }
            float[] mine = stones.get(0);
            Waves.send(threats, mine[0], mine[1], t + look + (twice ? 30 : 0) + 12, 9);
            formed = t;
            cast++;
        }
        if (t == duration() - 22) fear().sootheAll();
        scene(t, f);
    }

    private void open(int at, float angle) {
        openings.add(new Opening(at, angle));
        threats.addUnmarked(new Hit.Gaze(from(angle), 0, 0, YARD + 1.5f), at, STARE);
        for (float[] stone : stones) threats.addUnmarked(new Hit.Circle(stone[0], stone[1], 0.55f, 0, 3), at, STARE);
    }

    private Opening coming(int t) {
        for (Opening opening : openings) if (t < opening.at() + STARE) return opening;
        return null;
    }

    private void scene(int t, Frame f) {
        Opening next = coming(t);
        float rise = smooth((t - formed) / 10f);
        for (int i = 0; i < statues.length; i++) {
            if (i >= stones.size() || t > formed + period - 4) {
                hide(f, statues[i]);
                continue;
            }
            float[] s = stones.get(i);
            float toEye = next == null ? angle : next.angle();
            Vector3f from = from(toEye);
            put(f, statues[i], s[0], -2.4f * (1 - rise), s[1])
                    .rotY((float) Math.atan2(from.x - s[0], from.z - s[1]) + PI);
        }
        // The eye slides round to where it will look from next
        float now = angle;
        boolean open = false;
        if (next != null) {
            int index = openings.indexOf(next);
            float before = index == 0 ? was : openings.get(index - 1).angle();
            int since = index == 0 ? next.at() - look : openings.get(index - 1).at() + STARE;
            float travel = smooth((t - since) / Math.max(8f, (next.at() - since) * 0.6f));
            now = before + wrap(next.angle() - before) * travel;
            open = t >= next.at() - 2;
        }
        float rising = smooth(t / 24f);
        float ex = sin(now) * FAR;
        float ez = cos(now) * FAR;
        float ey = HIGH - 9 * (1 - rising);
        put(f, eye, ex, ey, ez).rotY(now);
        Frame.State red = put(f, pupil, ex, ey, ez).rotY(now);
        if (!open) red.hide();
        float squint = next == null ? 1 : open ? 0 : 0.7f + 0.3f * Math.min(1, (next.at() - t) / (float) look);
        Frame.State shut = put(f, lid, ex, ey + 1.7f * (1 - squint), ez).rotY(now);
        if (open) shut.hide();
        if (next == null) return;
        if (t == next.at() - 14) f.sound("entity.elder_guardian.curse", ex * 0.5f, 3, ez * 0.5f, 2f, 1.4f);
        if (t == next.at()) f.sound("entity.warden.sonic_boom", ex * 0.4f, 3, ez * 0.4f, 3f, 1.5f);
        if (t % 4 != 0) return;
        for (float[] s : stones) {
            f.warn(new Hit.Circle(s[0], s[1], 0.55f, 0, 3), 0xFF4030);
            float[] shade = behind(s, next.angle(), 1);
            float[] tail = behind(s, next.angle(), 2.2f);
            for (int i = 0; i <= 6; i++) {
                f.dust(0x303050, lerp(shade[0], tail[0], i / 6f), 0.2f, lerp(shade[1], tail[1], i / 6f), 2, 0.2f, 1.6f);
            }
        }
    }

    /** A spot on the far side of a statue from where the eye will be. */
    private static float[] behind(float[] stone, float eyeAngle, float away) {
        Vector3f eye = from(eyeAngle);
        float dx = eye.x - stone[0];
        float dz = eye.z - stone[1];
        float length = (float) Math.hypot(dx, dz);
        return new float[]{stone[0] - dx / length * away, stone[1] - dz / length * away};
    }

    @Override
    protected Coach wish(int t, Actor me) {
        Opening next = coming(t);
        if (next == null || stones.isEmpty()) return Coach.NONE;
        float[] mine = stones.get(0);
        for (float[] s : stones) if (me.distanceXZ(s[0], s[1]) < me.distanceXZ(mine[0], mine[1])) mine = s;
        float[] spot = behind(mine, next.angle(), 1.25f);
        return Coach.run(spot[0], spot[1], "Put your statue between you and the eye");
    }
}
