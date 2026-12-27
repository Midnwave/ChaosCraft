package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Travellers stand frozen in the ice. Warm breath is all that gets them out: stand close and keep facing
 * one. The colder your own lungs the longer it takes, and the frost keeps reaching up under your feet.
 */
public class FrozenTravellers extends FrostJob {
    private static final float RING = 6, CLOSE = 2.2f;
    private static final double FACING = Math.toRadians(40);

    private int count, need, freed;
    private float turn;
    private float[] thaw;
    private int[] freedAt;
    private final List<float[]> grips = new ArrayList<>();
    private Bone[] people, shells;
    private Bone grip;

    @Override
    protected void make() {
        count = Math.round(stage.option("travellers"));
        need = Math.round(stage.option("thaw-ticks"));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        thaw = new float[count];
        freedAt = new int[count];
        people = new Bone[count];
        shells = new Bone[count];
        String[] coats = {"red_wool", "green_wool", "purple_wool", "orange_wool"};
        for (int i = 0; i < count; i++) {
            ColdKit.person(people[i] = bone(), coats[i % coats.length]);
            ColdKit.shell(shells[i] = bone(), 1.3f, 2.5f);
        }
        grip = bone();
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7;
            beam(grip, i % 2 == 0 ? "blue_ice" : "packed_ice", sin(a) * 1.2f, 0, cos(a) * 1.2f, sin(a) * 0.35f, 1.3f,
                    cos(a) * 0.35f, 0.22f);
        }
    }

    @Override
    protected int window() {
        return Math.round((90 + count * (need * 2 + 60)) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Stand close to each traveller and face them until your breath thaws them";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float x(int i) {
        return sin(turn + i * Math.PI * 2 / count) * RING;
    }

    private float z(int i) {
        return cos(turn + i * Math.PI * 2 / count) * RING;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] at : grips) {
            if (t >= at[2] && t < at[2] + 6) zones.add(new Hit.Circle(at[0], at[1], 1.3f, 0, 1.8f));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int gap = Math.max(36, Math.round(stage.option("grip-gap") / stage.speed()));
        if ((t - stage.warn()) % gap == 0) {
            Actor prey = ColdKit.coldest(stage);
            grips.add(new float[]{prey.pos.x, prey.pos.z, t + 32});
            replan();
        }
        for (int i = 0; i < count; i++) {
            if (thaw[i] >= 1) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(x(i), z(i)) > CLOSE || !actor.looksAt(x(i), z(i), FACING)) continue;
                thaw[i] += 1f / (need * (1 + ColdKit.cold(stage, actor) / 200f));
                if (t % 4 == 0) {
                    f.particle("CLOUD", (actor.pos.x + x(i)) / 2, 1.6f, (actor.pos.z + z(i)) / 2, 3, 0.2f);
                }
                if (t % 10 == 0) f.sound("block.fire.ambient", x(i), 1, z(i), 1.5f, 1.4f);
                if (thaw[i] >= 1) {
                    freed++;
                    freedAt[i] = t;
                    ColdKit.warm(f, actor, 10);
                    shatter(f, x(i), 1.3f, z(i));
                    f.sound("entity.player.levelup", x(i), 1, z(i), 2f, 1.5f);
                    f.particle("HEART", x(i), 2.4f, z(i), 8, 0.4f);
                }
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return freed >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        for (int i = 0; i < count; i++) {
            boolean out = thaw[i] >= 1;
            float face = heading(-x(i), -z(i));
            Frame.State body = f.bone(people[i]).at(x(i), -2.6f * (1 - rise), z(i)).rotY(face);
            if (out) {
                int since = t - freedAt[i];
                // Stretches, stamps and waves
                body.rotZ(sin(since * 0.4) * 0.12f);
                body.pos.y = Math.abs(sin(since * 0.3)) * 0.25f;
            }
            Frame.State ice = f.bone(shells[i]).at(x(i), -2.6f * (1 - rise), z(i)).rotY(face);
            if (out) ice.hide();
            else ice.scale(1 - 0.25f * thaw[i], 1 - 0.55f * thaw[i], 1 - 0.25f * thaw[i]);
            if (!out && t % 6 == 0 && !succeeded()) {
                int lamps = Math.round(thaw[i] * 8);
                for (int k = 0; k < 8; k++) {
                    f.dust(k < lamps ? 0xFFAA33 : 0x557799, x(i) + sin(k * Math.PI / 4) * 0.9f, 2.9f,
                            z(i) + cos(k * Math.PI / 4) * 0.9f, 1, 0, 1.1f);
                }
            }
        }
        float[] at = grips.isEmpty() ? null : grips.getLast();
        int left = at == null ? 99 : (int) at[2] - t;
        if (at == null || left > 10 || left < -10 || succeeded()) f.bone(grip).hide();
        else {
            f.bone(grip).at(at[0], -1.3f * clamp01(left / 10f), at[1]);
            if (left == 0) {
                shatter(f, at[0], 0.8f, at[1]);
                chill(f, 4, at[0], at[1], 1.3f);
            }
        }
        if (t % 6 == 0) frost(f, sin(t * 0.05) * 5, 3.5f, cos(t * 0.05) * 5, 10, 3);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (thaw[i] < 1 && (best < 0 || me.distanceXZ(x(i), z(i)) < me.distanceXZ(x(best), z(best)))) best = i;
        }
        if (best < 0) return Coach.NONE;
        return Coach.run(x(best) * (1 - 1.7f / RING), z(best) * (1 - 1.7f / RING), "Breathe on them")
                .lookingAt(x(best), z(best));
    }
}
