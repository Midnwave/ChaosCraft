package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Time has stopped over a field of falling ice. A frost wall creeps up behind you: cross the field,
 * ducking under the rows that hang at head height, and get out from under the shards when time jolts on.
 */
final class FrozenMoment extends ZoneScript {
    private static final float HALF = 5, BACK = -4, END = 13;
    private static final float[] ROWS = {2f, 5.6f, 9.2f};
    private static final int FALLERS = 5;

    private final List<Bone> rows = new ArrayList<>();
    private Bone wall, goal;
    private Bone[][] shards;
    private float[][][] drop;
    private float[] slant;
    private int jolts, jolt;
    private float creep;

    @Override
    protected void build() {
        jolts = Math.round(stage.option("jolts"));
        jolt = Math.max(30, Math.round(stage.option("jolt-ticks") / stage.speed()));
        creep = 0.055f * Math.min(1.35f, stage.speed());
        slant = new float[ROWS.length];
        for (int r = 0; r < ROWS.length; r++) {
            slant[r] = (stage.random.nextFloat() - 0.5f) * 1.2f;
            Bone row = bone();
            for (int i = 0; i < 16; i++) {
                float x = -HALF + 0.35f + i * (HALF * 2 - 0.7f) / 15;
                float low = 1.6f + stage.random.nextFloat() * 0.12f;
                float z = slant[r] * x / HALF + (stage.random.nextFloat() - 0.5f) * 0.3f;
                row.add(Lunar.box("packed_ice", x, low + 0.75f, z, 0.45f, 0.7f, 0.45f).rotY(i));
                row.add(Lunar.box("blue_ice", x, low + 0.25f, z, 0.24f, 0.5f, 0.24f).rotY(i * 2));
                if (i % 2 == 0) row.add(Lunar.box("white_stained_glass", x, low + 1.35f, z, 0.6f, 0.5f, 0.6f));
            }
            rows.add(row);
        }
        shards = new Bone[2][FALLERS];
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < FALLERS; i++) {
                shards[s][i] = bone();
                shards[s][i].add(Lunar.box("blue_ice", 0, 1.4f, 0, 0.7f, 1.2f, 0.7f).rotY(0.6));
                shards[s][i].add(Lunar.box("packed_ice", 0, 0.55f, 0, 0.45f, 0.7f, 0.45f).rotY(1.3));
                shards[s][i].add(Lunar.box("sea_lantern", 0, 0.1f, 0, 0.2f, 0.4f, 0.2f));
                shards[s][i].add(Lunar.box("light_blue_stained_glass", 0, 2.4f, 0, 0.45f, 1f, 0.45f));
            }
        }
        // Where the shards hang: in the open ground between the rows, the same spots every run of it
        drop = new float[jolts][FALLERS][2];
        float[] open = {0.2f, 3.8f, 7.4f, 11f};
        for (int j = 0; j < jolts; j++) {
            for (int i = 0; i < FALLERS; i++) {
                float base = open[Math.min(3, j * 4 / jolts)];
                drop[j][i][0] = (i - 2) * 2.1f + (stage.random.nextFloat() - 0.5f) * 1.4f;
                drop[j][i][1] = base + (stage.random.nextFloat() - 0.5f) * 1f;
            }
        }
        wall = bone();
        for (int i = 0; i < 11; i++) {
            float x = -HALF + i;
            Lunar.spike(wall, "blue_ice", "sea_lantern", x, -0.5f, 2.6f + (i % 3) * 0.6f, 0.9f);
            wall.add(Lunar.box("light_blue_stained_glass", x, 0.9f, -0.9f, 1f, 1.8f, 0.3f));
        }
        goal = bone();
        for (int i = 0; i < 11; i++) goal.add(Lunar.box("pearlescent_froglight", -HALF + i, 0.04f, END - 1, 0.7f, 0.07f, 0.3f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, (BACK + END) / 2, HALF, (END - BACK) / 2);
    }

    private float wallAt(int t) {
        return Math.min(END - 2.6f, BACK - 0.5f + Math.max(0, t - stage.warn()) * creep);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round((END - 1.5f - BACK) / creep);
    }

    private int falls(int j) {
        return stage.warn() + 24 + j * jolt;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float front = wallAt(t);
        hits.add(new Hit.Rect(0, front - 10, HALF + 2, 10, 0, 0, 4));
        for (int r = 0; r < ROWS.length; r++) {
            hits.add(new Hit.Lane(-HALF, ROWS[r] - slant[r], HALF, ROWS[r] + slant[r], 0.9f, 1.58f, 3));
        }
        for (int j = 0; j < jolts; j++) {
            if (t < falls(j) || t >= falls(j) + 4) continue;
            for (int i = 0; i < FALLERS; i++) {
                hits.add(new Hit.Circle(drop[j][i][0], drop[j][i][1], 1.05f * stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float appear = smooth(t / 20f);
        for (int r = 0; r < ROWS.length; r++) {
            f.bone(rows.get(r)).at(0, (1 - appear) * 6, ROWS[r]);
        }
        f.bone(wall).at(0, 0, wallAt(t)).scale(1, appear, 1);
        f.bone(goal).at(0, 0, 0);
        for (int j = 0; j < jolts; j++) {
            Bone[] set = shards[j % 2];
            boolean shown = t >= falls(j) - Math.min(jolt, stage.warn()) && t < falls(j) + 12;
            for (int i = 0; i < FALLERS; i++) {
                if (!shown) continue;
                Frame.State shard = f.bone(set[i]);
                float fall = smooth((t - falls(j) + 3) / 3f);
                float tremble = t > falls(j) - 14 && fall == 0 ? 0.07f * sin(t * 2.5 + i) : 0;
                shard.at(drop[j][i][0] + tremble, lerp(5.2f, -0.1f, fall), drop[j][i][1]);
                if (t == falls(j)) {
                    f.particle("SNOWFLAKE", drop[j][i][0], 0.4f, drop[j][i][1], 20, 0.8f);
                    f.sound("block.glass.break", drop[j][i][0], 0.5f, drop[j][i][1], 1.6f, 0.6f);
                }
            }
            if (t == falls(j) - 14) f.sound("block.note_block.hat", 0, 2, wallAt(t) + 4, 3f, 0.5f);
            if (t == falls(j)) f.sound("block.bell.resonate", 0, 2, wallAt(t) + 4, 2f, 1.4f);
        }
        // Sets that are between jolts are put away
        for (int s = 0; s < 2; s++) {
            boolean used = false;
            for (int j = s; j < jolts; j += 2) {
                used |= t >= falls(j) - Math.min(jolt, stage.warn()) && t < falls(j) + 12;
            }
            if (!used) {
                for (Bone shard : shards[s]) f.bone(shard).hide();
            }
        }
        if (t % 4 == 0) {
            for (int k = 0; k < 8; k++) {
                f.particle("END_ROD", (stage.random.nextFloat() - 0.5f) * HALF * 2, 0.5f + stage.random.nextFloat() * 3,
                        wallAt(t) + stage.random.nextFloat() * 9, 1, 0);
            }
            f.particle("SNOWFLAKE", 0, 1, wallAt(t), 40, 2f);
        }
        if (t % 24 == 0) f.sound("block.powder_snow.step", 0, 1, wallAt(t), 3f, 0.5f);
        if (t == 2) {
            f.sound("block.beacon.deactivate", 0, 3, 3, 3f, 0.6f);
            f.notice("Cross the frozen field, and duck under what hangs", Lunar.FROST);
        }
    }

    private boolean under(float x, float z) {
        for (int r = 0; r < ROWS.length; r++) {
            if (Math.abs(z - (ROWS[r] + slant[r] * x / HALF)) < 0.9f) return true;
        }
        return false;
    }

    /** Ticks a walk to a spot stays safe, counting the slow going under the hanging rows. */
    private int safeFor(int t, Actor me, float tx, float tz) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x, z = me.pos.z;
        for (int k = 0; k < 34; k++) {
            float dx = tx - x, dz = tz - z;
            float far = (float) Math.hypot(dx, dz);
            float pace = under(x, z) || under(x + dx / Math.max(far, 0.01f) * 0.3f, z + dz / Math.max(far, 0.01f) * 0.3f)
                    ? Sim.SNEAK : Sim.SPRINT;
            if (far > 0.001f) {
                x += dx / far * Math.min(pace, far);
                z += dz / far * Math.min(pace, far);
            }
            probe.pos.set(x, 0, z);
            for (Hit hit : at(t + k)) {
                if (!(hit instanceof Hit.Lane) && HitMath.touches(hit, null, probe, List.of())) return k;
            }
        }
        return 34;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float px = me.pos.x, pz = me.pos.z;
        // Head up the field while the wall is near, otherwise hold
        boolean hurry = pz < wallAt(t) + 3.4f && pz < END - 1;
        float[] best = {px, pz};
        float score = -1000;
        for (float ahead : new float[]{-1.4f, -0.7f, 0, 0.7f, 1.4f, 2.2f, 3.2f}) {
            for (float side : new float[]{0, -0.8f, 0.8f, -1.6f, 1.6f, -2.6f, 2.6f, -3.8f, 3.8f}) {
                float x = Math.max(-HALF + 0.4f, Math.min(HALF - 0.4f, px + side));
                float z = Math.max(BACK + 0.4f, Math.min(END - 0.5f, pz + ahead));
                float value = safeFor(t, me, x, z) * 10 - Math.abs(side) * 0.3f
                        - (hurry ? Math.abs(ahead - 2.2f) : Math.abs(ahead)) * 0.5f;
                if (value > score) {
                    score = value;
                    best = new float[]{x, z};
                }
            }
        }
        boolean low = under(px, pz);
        float dx = best[0] - px, dz = best[1] - pz;
        float far = (float) Math.hypot(dx, dz);
        if (far > 0.3f) low |= under(px + dx / far * 0.3f, pz + dz / far * 0.3f);
        return new Coach(best[0], best[1], false, low, true, low ? "Duck under it" : "Keep ahead of the wall");
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
