package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.Route;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Curling night, and you are the stone. When the horn sounds you must be inside the house and stopped dead,
 * which on this ice means letting go early. The colder you are the smaller the house is drawn.
 */
public class OnTheButton extends ZoneScript {
    private static final int HOLD = 5;

    private int rounds, gap;
    private float radius;
    private float[][] houses;
    private Bone house, button, stone, poles;
    private Route route;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        gap = Math.max(60, Math.round(stage.option("horn-gap") / stage.speed()));
        float chill = ColdKit.cold(stage, ColdKit.coldest(stage)) / 100f;
        radius = Math.max(1.8f, (stage.option("house") - chill * 0.7f) * stage.size());
        houses = new float[rounds][];
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        float x = 0, z = 0;
        for (int i = 0; i < rounds; i++) {
            float far = i == 0 ? 6.5f : 6;
            x = sin(a) * far;
            z = cos(a) * far;
            houses[i] = new float[]{x, z};
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.1f + stage.random.nextFloat() * 0.5f);
        }
        rail(Fence.circle(0, 0, 12));
        house = bone();
        ring(house, "red_concrete", 1.0f, 32, 0.16f, 0.06f, 0.03f);
        ring(house, "white_concrete", 0.74f, 24, 0.16f, 0.06f, 0.035f);
        ring(house, "blue_concrete", 0.48f, 18, 0.16f, 0.06f, 0.04f);
        button = bone();
        disc(button, "red_concrete", 0.65f, 0.06f, 0.05f, 4);
        stone = bone();
        disc(stone, "polished_andesite", 0.75f, 0.4f, 0.25f, 3);
        box(stone, "red_concrete", 0, 0.62f, 0, 0.7f, 0.16f, 0.16f);
        box(stone, "red_concrete", 0, 0.55f, 0, 0.16f, 0.14f, 0.16f);
        poles = bone();
        for (int i = 0; i < 4; i++) {
            double turn = i * Math.PI / 2 + 0.78;
            beam(poles, "spruce_log", sin(turn) * 1.12f, 0, cos(turn) * 1.12f, sin(turn) * 1.12f, 2.4f,
                    cos(turn) * 1.12f, 0.1f);
            box(poles, "red_wool", sin(turn) * 1.12f, 2.2f, cos(turn) * 1.12f, 0.3f, 0.3f, 0.3f);
        }
    }

    private int horn(int i) {
        return stage.warn() + 44 + i * gap;
    }

    private int round(int t) {
        for (int i = 0; i < rounds; i++) if (t < horn(i) + HOLD) return i;
        return rounds - 1;
    }

    /** A stone crosses halfway between two horns, to be hopped. */
    private float[] sweeper(int t) {
        int i = round(t);
        if (i == 0) return null;
        int middle = horn(i) - gap * 3 / 5;
        float at = (t - middle) * 0.45f;
        if (at < -9 || at > 9) return null;
        float[] to = houses[i];
        float a = heading(to[0], to[1]) + 1.57f;
        return new float[]{to[0] * 0.5f + sin(a) * at, to[1] * 0.5f + cos(a) * at};
    }

    @Override
    public int duration() {
        return horn(rounds - 1) + HOLD + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 12);
    }

    private List<Hit> sweeps(int t) {
        float[] sweep = sweeper(t);
        if (sweep == null || t < stage.warn()) return List.of();
        return List.of(new Hit.Circle(sweep[0], sweep[1], 0.7f, 0, 0.6f));
    }

    /** Makes for the house as soon as it is drawn, so there is time to slide to a stop. */
    @Override
    public Coach coach(int t, Actor me) {
        if (route == null) route = new Route(this::sweeps);
        float[] at = houses[round(t)];
        Coach wish = me.distanceXZ(at[0], at[1]) < radius * 0.6f ? Coach.go(me.pos.x, me.pos.z, "Stay stopped")
                : Coach.run(at[0], at[1], "Into the house early");
        return route.steer(t, me, fence(t), wish);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < rounds; i++) {
            if (t < horn(i) || t >= horn(i) + HOLD) continue;
            float[] at = houses[i];
            zones.add(Hit.outside(at[0], at[1], radius, 0, 30));
            zones.add(new Hit.Motion(at[0], at[1], radius));
        }
        zones.addAll(sweeps(t));
        return zones;
    }

    @Override
    protected void show(int t, Frame f) {
        int i = round(t);
        float[] at = houses[i];
        int since = i == 0 ? t : t - horn(i - 1) - HOLD;
        float open = smooth(since / 12f);
        f.bone(house).at(at[0], 0, at[1]).scale(radius * open, 1, radius * open);
        f.bone(button).at(at[0], 0, at[1]).scale(open);
        f.bone(poles).at(at[0], -2.6f * (1 - open), at[1]).scale(radius, 1, radius);
        float[] sweep = sweeper(t);
        if (sweep == null) f.bone(stone).hide();
        else {
            f.bone(stone).at(sweep[0], 0, sweep[1]).rotY(t * 0.4);
            if (t % 3 == 0) {
                f.particle("SNOWFLAKE", sweep[0], 0.2f, sweep[1], 6, 0.3f);
                f.sound("block.grindstone.use", sweep[0], 0.3f, sweep[1], 0.8f, 1.7f);
            }
        }
        int left = horn(i) - t;
        if (t == 2) f.notice("Be stood still in the house when the horn blows", 0xFFD84A);
        if (left > 0 && left <= 40 && left % 10 == 0) f.sound("block.note_block.hat", at[0], 1, at[1], 4f, 1.6f - left / 60f);
        if (left == 30) f.notice("Brake!", 0xFF6644);
        if (left > 0 && t % 5 == 0) dustRing(f, at[0], at[1], radius, left < 30 ? 0xFF4444 : 0xFFD84A, 24);
        if (left == 0) {
            f.sound("item.goat_horn.sound.1", at[0], 2, at[1], 5f, 1);
            for (int k = 0; k < 24; k++) {
                double a = Math.PI * 2 * k / 24;
                frost(f, at[0] + sin(a) * (radius + 2.5f), 1, at[1] + cos(a) * (radius + 2.5f), 8, 1);
            }
            for (Actor actor : stage.actors) {
                float d = actor.distanceXZ(at[0], at[1]);
                boolean moving = Math.hypot(actor.velocity.x, actor.velocity.z) > 0.04 || actor.air > 0.3f;
                if (d > radius || moving) ColdKit.freeze(f, actor, 8);
                else if (d < 0.9f) {
                    ColdKit.warm(f, actor, 10);
                    f.particle("HEART", actor.pos.x, 2.3f, actor.pos.z, 5, 0.3f);
                }
            }
        }
    }
}
