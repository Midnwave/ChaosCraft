package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Rescue only comes if every signal fire is seen at once, and none of them holds out for long in this cold.
 * The bigger the bowl the longer it burns, so the order you light them in is the whole plan.
 */
public class SignalFires extends FrostJob {
    private int count;
    private float turn;
    private int[] rank, burn, until;
    private Bone[] towers, flames;
    private final List<float[]> gusts = new ArrayList<>(), drops = new ArrayList<>();
    private Bone drift, shard;

    @Override
    protected void make() {
        count = Math.round(stage.option("fires"));
        int grace = Math.round(stage.option("spare-ticks"));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        rank = new int[count];
        burn = new int[count];
        until = new int[count];
        towers = new Bone[count];
        flames = new Bone[count];
        for (int i = 0; i < count; i++) rank[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            int swap = rank[i];
            rank[i] = rank[k];
            rank[k] = swap;
        }
        for (int i = 0; i < count; i++) {
            burn[i] = 90 + grace + (count - 1 - rank[i]) * 75;
            float bowl = 2.4f - rank[i] * 1.4f / Math.max(1, count - 1);
            Bone tower = towers[i] = bone();
            for (int k = 0; k < 3; k++) {
                double a = k * Math.PI * 2 / 3;
                beam(tower, "spruce_log", sin(a) * 1.0f, 0, cos(a) * 1.0f, sin(a) * 0.35f, 2.8f, cos(a) * 0.35f, 0.22f);
            }
            box(tower, "polished_blackstone", 0, 2.9f, 0, bowl, 0.25f, bowl);
            box(tower, "iron_block", 0, 3.15f, 0, bowl * 0.8f, 0.3f, bowl * 0.8f).rotY(Math.PI / 4);
            box(tower, "coal_block", 0, 3.35f, 0, bowl * 0.5f, 0.2f, bowl * 0.5f);
            ColdKit.flames(flames[i] = bone(), bowl * 0.65f);
        }
        drift = bone();
        orb(drift, "snow_block", 0, 0, 0, 0.7f);
        shard = bone();
        icicle(shard, 0, 2.6f, 0, 2.6f, 0.9f);
    }

    @Override
    protected int window() {
        return Math.round((230 + count * 110) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Have every signal fire burning at once. Big bowls burn longest";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private float x(int i) {
        return sin(turn + i * Math.PI * 2 / count) * 8;
    }

    private float z(int i) {
        return cos(turn + i * Math.PI * 2 / count) * 8;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(id.indexOf('_') + 1));
        if (now >= until[i]) {
            until[i] = now + burn[i];
            lit = i;
        }
    }

    private int lit = -1;

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] gust : gusts) {
            if (t >= gust[4] && t < gust[4] + 3) zones.add(new Hit.Lane(gust[0], gust[1], gust[2], gust[3], 1.6f, 0, 2));
        }
        for (float[] drop : drops) {
            if (t >= drop[2] && t < drop[2] + 3) zones.add(new Hit.Circle(drop[0], drop[1], 1.3f, 0, 3));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int gap = Math.max(34, Math.round(stage.option("wind-gap") / stage.speed()));
        Actor prey = ColdKit.coldest(stage);
        if ((t - stage.warn()) % gap == 12) {
            float a = (float) (stage.random.nextDouble() * Math.PI * 2);
            float dx = sin(a) * 9, dz = cos(a) * 9;
            gusts.add(new float[]{prey.pos.x - dx, prey.pos.z - dz, prey.pos.x + dx, prey.pos.z + dz, t + 34});
            replan();
        }
        if ((t - stage.warn()) % (gap * 2) == gap) {
            drops.add(new float[]{prey.pos.x, prey.pos.z, t + 32});
            replan();
        }
        for (int i = 0; i < count; i++) {
            if (t >= until[i]) f.target("signal_" + i, x(i), 1.3f, z(i), 0.9f);
            if (until[i] > 0 && t == until[i]) f.sound("block.fire.extinguish", x(i), 3, z(i), 4f, 0.7f);
        }
        if (lit >= 0) {
            f.sound("item.firecharge.use", x(lit), 3, z(lit), 4f, 0.8f);
            f.particle("LAVA", x(lit), 3.6f, z(lit), 20, 0.6f);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(x(lit), z(lit)) < 4) ColdKit.warm(f, actor, 6);
            }
            lit = -1;
        }
    }

    @Override
    protected boolean done() {
        for (int end : until) if (now >= end) return false;
        return true;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        for (int i = 0; i < count; i++) {
            f.particle("FIREWORK", x(i), 6, z(i), 30, 0.8f);
            f.sound("entity.firework_rocket.blast", x(i), 8, z(i), 4f, 1);
        }
        for (Actor actor : stage.actors) ColdKit.warm(f, actor, 16);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        for (int i = 0; i < count; i++) {
            f.bone(towers[i]).at(x(i), -3.6f * (1 - rise), z(i)).rotY(heading(-x(i), -z(i)));
            float left = succeeded() ? 1 : clamp01((until[i] - t) / (float) burn[i]);
            ColdKit.burn(f, t, flames[i], x(i), 3.4f, z(i), left <= 0 ? 0 : 0.4f + 0.6f * left);
            if (left > 0 && left < 0.25f && t % 4 == 0) {
                f.particle("LARGE_SMOKE", x(i), 4.2f, z(i), 4, 0.3f);
                f.sound("block.campfire.crackle", x(i), 3, z(i), 3f, 0.6f);
            }
        }
        float[] gust = gusts.isEmpty() ? null : gusts.getLast();
        int due = gust == null ? 99 : (int) gust[4] - t;
        if (gust == null || due > 8 || due < -8 || succeeded()) f.bone(drift).hide();
        else {
            float u = clamp01((8 - due) / 16f);
            float gx = lerp(gust[0], gust[2], u), gz = lerp(gust[1], gust[3], u);
            f.bone(drift).at(gx, 0.8f, gz).rotY(t * 0.7).rotX(t * 0.5);
            frost(f, gx, 0.9f, gz, 14, 0.6f);
            if (due == 0) f.sound("entity.breeze.wind_burst", gx, 1, gz, 2f, 0.8f);
        }
        float[] drop = drops.isEmpty() ? null : drops.getLast();
        int fall = drop == null ? 99 : (int) drop[2] - t;
        if (drop == null || fall < -5 || succeeded()) f.bone(shard).hide();
        else {
            float u = clamp01(fall / 32f);
            f.bone(shard).at(drop[0], 9 * u * u, drop[1]);
            if (fall == 0) shatter(f, drop[0], 0.4f, drop[1]);
        }
        if (t % 5 == 0) frost(f, sin(t * 0.09) * 7, 5, cos(t * 0.09) * 7, 12, 3);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        // The longest burner that is out
        int best = -1;
        for (int i = 0; i < count; i++) if (t >= until[i] && (best < 0 || rank[i] < rank[best])) best = i;
        if (best < 0) return Coach.NONE;
        float sx = x(best) * 0.78f, sz = z(best) * 0.78f;
        Coach coach = Coach.run(sx, sz, "Light the big bowls first").lookingAt(x(best), z(best));
        return me.distanceXZ(x(best), z(best)) <= 3.4f ? coach.striking("signal_" + best) : coach;
    }
}
