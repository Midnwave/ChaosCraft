package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * A mother duck as big as a shed has lost her ducklings. Carry each one back to her, one at a time,
 * while she stamps with worry and the floor ripples away from her feet.
 */
final class DucklingRescue extends FluffyJob {
    private static final float DUCK_Z = 7.5f, HOME_Z = 4;

    private Bone mama, pond;
    private Bone[] ducklings;
    private final List<Tasks.Carry> carries = new ArrayList<>();
    private final List<Integer> stamps = new ArrayList<>();
    private int count, home;
    private int[] homeAt;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("ducklings"));
        mama = bone();
        FluffyShapes.duck(mama, 2.6f);
        FluffyShapes.add(mama, "orange_concrete", -1.1f, 0.15f, 1.0f, 1.1f, 0.3f, 1.4f);
        FluffyShapes.add(mama, "orange_concrete", 1.1f, 0.15f, 1.0f, 1.1f, 0.3f, 1.4f);
        pond = bone();
        FluffyShapes.disc(pond, "light_blue_stained_glass", 0, 0.05f, 0, 3.4f, 0.1f);
        FluffyShapes.ring(pond, "mossy_cobblestone", 0, 0.12f, 0, 3.5f, 20, 0.45f, 0.3f);
        ducklings = new Bone[count];
        homeAt = new int[count];
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 0.5 + Math.PI * (i + 0.5) / count + (stage.random.nextDouble() - 0.5) * 0.3;
            float r = 6.3f + stage.random.nextFloat() * 2.2f;
            carries.add(new Tasks.Carry(sin(a) * r, cos(a) * r, 0, HOME_Z));
            ducklings[i] = bone();
            FluffyShapes.duck(ducklings[i], 0.55f);
        }
        int every = beat(stage.option("stamp-every"));
        for (int s = stage.warn() + 4; s < deadline(); s += every) {
            int from = s;
            float pace = 0.3f * stage.speed();
            stamps.add(from);
            dangers.add(from, from + (int) (18 / pace),
                    t -> new Hit.Ring(0, DUCK_Z, 1.5f + (t - from) * pace, 0.55f * size, 0, 0.55f));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return count * 90 + 130;
    }

    @Override
    protected String task() {
        return "Carry every duckling home to mum";
    }

    @Override
    protected void work(int t, Frame f) {
        // A delivered duckling still remembers who brought it, so only the ones on the way count
        boolean full = carries.stream().anyMatch(c -> c.held() && !c.delivered());
        for (int i = 0; i < count; i++) {
            Tasks.Carry carry = carries.get(i);
            if (full && !carry.held()) continue;
            boolean had = carry.held();
            carry.update(stage.actors);
            if (!had && carry.held()) {
                full = true;
                f.sound("entity.chicken.ambient", carry.x(), 1, carry.z(), 2f, 1.8f);
            }
            if (carry.delivered() && homeAt[i] == 0) {
                homeAt[i] = t;
                home++;
                f.sound("entity.player.levelup", 0, 2, HOME_Z, 2f, 1.7f);
                f.particle("HEART", 0, 3, HOME_Z + 1, 10, 0.9f);
                f.notice(home + " / " + count + " home", 0xFFE04A);
            }
        }
    }

    @Override
    protected boolean done() {
        return carries.stream().allMatch(Tasks.Carry::delivered);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        float hop = 0;
        for (int from : stamps) {
            if (t >= from - 10 && t < from) hop = sin((t - from + 10) / 10f * Math.PI) * 1.2f;
            if (t == from - 10) f.sound("entity.chicken.hurt", 0, 3, DUCK_Z, 3f, 0.5f);
            if (t == from && !succeeded()) {
                f.sound("entity.hoglin.step", 0, 0, DUCK_Z, 3f, 0.6f);
                f.sound("entity.generic.splash", 0, 0, DUCK_Z, 2f, 0.7f);
                f.particle("SPLASH", 0, 0.5f, DUCK_Z, 60, 2.6f);
            }
        }
        float peck = succeeded() ? sin((t - succeededAt()) * 0.35) * 0.2f : 0;
        f.bone(mama).at(0, -6 * (1 - rise) + (succeeded() ? 0 : hop), DUCK_Z).rotY(Math.PI).rotX(peck);
        f.bone(pond).at(0, -1.2f * (1 - rise), DUCK_Z - 1);

        if (!succeeded()) {
            for (Hit hit : hazards(t)) {
                if (hit instanceof Hit.Ring ring) {
                    int dots = Math.min(28, Math.round(ring.radius() * 3));
                    for (int i = 0; i < dots; i++) {
                        double a = Math.PI * 2 * i / dots;
                        float x = sin(a) * ring.radius(), z = DUCK_Z + cos(a) * ring.radius();
                        if (Math.hypot(x, z) < 11) f.dust(0x7FD8FF, x, 0.25f, z, 1, 0.1f, 1.4f);
                    }
                }
            }
        }
        for (int i = 0; i < count; i++) {
            Tasks.Carry carry = carries.get(i);
            Frame.State duck = f.bone(ducklings[i]);
            float wobble = 0.25f * sin(t * 0.5 + i * 2);
            if (carry.delivered()) {
                float side = i % 2 == 0 ? -1 : 1;
                duck.at(side * (1.3f + i * 0.45f), 0.05f, HOME_Z + 0.6f).rotY(Math.PI - side * 0.3).rotZ(wobble * 0.5);
            } else if (carry.held()) {
                duck.at(carry.x(), 2.3f, carry.z()).rotY(t * 0.15);
            } else {
                duck.at(carry.x(), -0.8f * (1 - rise), carry.z())
                        .rotY(Math.atan2(-carry.x(), DUCK_Z - carry.z())).rotZ(wobble);
                if (t % 10 == i * 2 % 10) f.particle("HEART", carry.x(), 1.3f, carry.z(), 1, 0.1f);
                if (t % 46 == i * 13 % 46) f.sound("entity.chicken.ambient", carry.x(), 1, carry.z(), 1.5f, 2f);
            }
        }
        if (t % 3 == 0 && !succeeded()) f.dust(0xFFE04A, 0, 0.3f, HOME_Z, 6, 1.0f, 1.2f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        Tasks.Carry pick = null;
        for (Tasks.Carry carry : carries) {
            if (carry.delivered()) continue;
            if (carry.held()) {
                Coach take = carry.coach(me, "", "Take it to mum");
                if (take != Coach.NONE) return take;
                continue;
            }
            if (pick == null || me.distanceXZ(carry.x(), carry.z()) < me.distanceXZ(pick.x(), pick.z())) pick = carry;
        }
        return pick == null ? Coach.NONE : pick.coach(me, "Fetch a duckling", "");
    }
}
