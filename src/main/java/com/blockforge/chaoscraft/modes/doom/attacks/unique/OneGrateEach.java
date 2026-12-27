package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.*;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Cold air comes up through a few grates, enough for one player on each and no more: share a grate
 * and it cannot cool either of you. The rest are choked and dead. Steam pipes burst across your way.
 */
class OneGrateEach extends DoomFree {
    private static final float YARD = 12;
    private static final float ON = 1.3f;
    private static final int LEAD = 30;

    private Bone[] live, dead, pipes;
    private int rounds, spare;
    private float[][][] grates;
    private int[] count;
    private final Map<UUID, Integer> assigned = new HashMap<>();
    private final List<float[]> jets = new ArrayList<>();
    private int assignedRound = -1;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        spare = Math.round(stage.option("dead-grates"));
        grates = new float[rounds][][];
        count = new int[rounds];
        live = new Bone[6];
        dead = new Bone[spare];
        for (int i = 0; i < live.length; i++) live[i] = grate("iron_block", "light_blue_stained_glass", "sea_lantern");
        for (int i = 0; i < spare; i++) dead[i] = grate("polished_blackstone", "black_stained_glass", "coal_block");
        pipes = new Bone[2];
        for (int i = 0; i < pipes.length; i++) {
            pipes[i] = bone();
            pipes[i].add(block("waxed_exposed_copper", 0, 0.15f, 0, 0.45f, 0.3f, 24));
            for (float z = -10; z <= 10; z += 4) pipes[i].add(block("iron_block", 0, 0.18f, z, 0.6f, 0.38f, 0.3f));
        }
        rail(fence(0));
    }

    private Bone grate(String rim, String glass, String heart) {
        Bone bone = bone();
        band(bone, rim, 1.35f, 14, 0.28f, 0.24f, 0.12f);
        add(bone, Shapes.disc(glass, 1.1f, 0.08f, 0.1f, 3));
        for (int i = -1; i <= 1; i++) bone.add(block("iron_bars", i * 0.6f, 0.2f, 0, 0.14f, 0.12f, 2.3f));
        bone.add(block(heart, 0, 0.05f, 0, 0.7f, 0.1f, 0.7f));
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int round() {
        return Math.max(75, ticks(stage.option("round-ticks")));
    }

    private int starts(int k) {
        return stage.warn() + k * (round() + 25);
    }

    private int surge(int k) {
        return starts(k) + round();
    }

    @Override
    public int duration() {
        return surge(rounds - 1) + 30;
    }

    private boolean near(Actor actor) {
        return actor.distanceXZ(0, 0) < 20;
    }

    private void deal(int k) {
        int players = 0;
        for (Actor actor : stage.actors) if (near(actor)) players++;
        count[k] = Math.max(1, Math.min(live.length, players));
        grates[k] = new float[count[k] + spare][];
        for (int i = 0; i < grates[k].length; i++) {
            float[] best = null;
            float room = -1;
            for (int tries = 0; tries < 80; tries++) {
                double a = stage.random.nextDouble() * TAU;
                float r = 3 + stage.random.nextFloat() * 6.5f;
                float x = sin(a) * r, z = cos(a) * r;
                float away = stage.target.distanceXZ(x, z);
                float clear = Float.MAX_VALUE;
                for (int j = 0; j < i; j++) clear = Math.min(clear, (float) Math.hypot(x - grates[k][j][0], z - grates[k][j][1]));
                // Far enough to be a run, near enough to be made
                float score = Math.min(clear, 6) + (away >= 3.5f && away <= 10 ? 10 : 0);
                if (score > room) {
                    room = score;
                    best = new float[]{x, z};
                }
            }
            grates[k][i] = best;
        }
    }

    private List<Hit> steam(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] jet : jets) {
            if (t >= jet[5] && t < jet[5] + 4) {
                hits.add(new Hit.Lane(jet[0], jet[1], jet[2], jet[3], Brands.limit(1.3f * stage.size(), 1.0f, 1.9f), 0, 2.4f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        int k = -1;
        for (int i = 0; i < rounds; i++) if (t >= starts(i)) k = i;
        if (k >= 0 && t == starts(k)) {
            deal(k);
            f.sound("block.iron_trapdoor.open", 0, 1, 0, 4f, 0.6f);
            f.notice(k == 0 ? "One grate each!" : "New grates!", 0x55CCFF);
        }
        if (k >= 0 && t > starts(k) && t < surge(k) - 40 && (t - starts(k)) % Math.max(30, ticks(34)) == 4) {
            Actor me = stage.target;
            double a = stage.random.nextDouble() * Math.PI;
            float dx = sin(a) * 13, dz = cos(a) * 13;
            jets.add(new float[]{me.pos.x - dx, me.pos.z - dz, me.pos.x + dx, me.pos.z + dz, (float) a, t + LEAD});
        }
        float rise = k < 0 ? 0 : smooth((t - starts(k)) / 10f);
        for (int i = 0; i < live.length; i++) {
            Frame.State grate = f.bone(live[i]);
            if (k < 0 || i >= count[k] || t > surge(k) + 10) grate.hide();
            else grate.at(grates[k][i][0], -0.5f * (1 - rise), grates[k][i][1]);
        }
        for (int i = 0; i < spare; i++) {
            Frame.State grate = f.bone(dead[i]);
            if (k < 0 || t > surge(k) + 10) grate.hide();
            else grate.at(grates[k][count[k] + i][0], -0.5f * (1 - rise), grates[k][count[k] + i][1]);
        }
        if (k >= 0 && t <= surge(k)) {
            for (int i = 0; i < count[k]; i++) {
                if (t % 4 != 0) break;
                f.particle("SNOWFLAKE", grates[k][i][0], 0.8f, grates[k][i][1], 6, 0.6f);
                halo(f, Brands.COOL, grates[k][i][0], grates[k][i][1], ON, 0.35f, 12);
            }
            if (t % 5 == 0) {
                for (int i = count[k]; i < grates[k].length; i++) {
                    f.particle("SMOKE", grates[k][i][0], 0.6f, grates[k][i][1], 5, 0.5f);
                }
            }
            int left = surge(k) - t;
            if (left <= 50 && left % (left <= 20 ? 4 : 10) == 0) {
                f.sound("block.note_block.hat", 0, 2, 0, 4f, 1 + (50 - left) / 50f);
                halo(f, Brands.HOT, 0, 0, YARD * left / 50f + 0.5f, 0.2f, 60);
            }
        }
        if (k >= 0 && t == surge(k)) {
            List<Actor> safe = new ArrayList<>();
            for (Actor actor : stage.actors) {
                if (!near(actor)) continue;
                boolean cool = false;
                for (int i = 0; i < count[k]; i++) {
                    if (actor.distanceXZ(grates[k][i][0], grates[k][i][1]) > ON) continue;
                    cool = true;
                    for (Actor other : stage.actors) {
                        cool &= other.id.equals(actor.id) || other.distanceXZ(grates[k][i][0], grates[k][i][1]) > ON + 0.3f;
                    }
                }
                if (cool) safe.add(actor);
                else Brands.burn(f, actor);
            }
            if (k == rounds - 1) safe.forEach(stage::release);
            f.sound("entity.generic.explode", 0, 1, 0, 4f, 0.5f);
            f.sound("entity.blaze.shoot", 0, 1, 0, 4f, 0.5f);
            for (int i = 0; i < 40; i++) {
                double a = i * 2.4;
                float r = YARD * (float) Math.sqrt(i / 40f);
                f.particle("FLAME", sin(a) * r, 0.5f, cos(a) * r, 8, 0.8f);
            }
        }
        int shown = 0;
        for (int i = jets.size() - 1; i >= 0 && shown < pipes.length; i--) {
            float[] jet = jets.get(i);
            int since = t - (int) jet[5];
            if (since < -LEAD || since > 6) continue;
            f.bone(pipes[shown++]).at((jet[0] + jet[2]) / 2, since < -LEAD + 6 ? -0.3f : 0, (jet[1] + jet[3]) / 2).rotY(jet[4]);
            if (since >= 0 && since < 4) {
                for (int d = 0; d <= 8; d++) {
                    float u = d / 8f;
                    f.particle("CLOUD", lerp(jet[0], jet[2], u), 1, lerp(jet[1], jet[3], u), 6, 0.5f);
                }
                if (since == 0) f.sound("block.lava.extinguish", (jet[0] + jet[2]) / 2, 1, (jet[1] + jet[3]) / 2, 4f, 0.6f);
            } else if (since < 0 && t % 4 == 0) {
                f.warn(new Hit.Lane(jet[0], jet[1], jet[2], jet[3], 1.3f, 0, 2.4f), 0xDDDDDD);
            }
        }
        while (shown < pipes.length) f.bone(pipes[shown++]).hide();
        steam(t).forEach(f::hit);
        if (t % 4 == 0) f.particle("ASH", 0, 3, 0, 20, 8);
    }

    /** Gives each player a grate of their own, nearest pairs first. */
    private void assign(int k) {
        assigned.clear();
        assignedRound = k;
        List<Actor> players = new ArrayList<>(stage.actors);
        players.removeIf(a -> !near(a));
        boolean[] taken = new boolean[count[k]];
        while (!players.isEmpty()) {
            Actor who = null;
            int which = -1;
            float best = Float.MAX_VALUE;
            for (Actor actor : players) {
                for (int i = 0; i < count[k]; i++) {
                    float far = actor.distanceXZ(grates[k][i][0], grates[k][i][1]);
                    if (!taken[i] && far < best) {
                        best = far;
                        who = actor;
                        which = i;
                    }
                }
            }
            if (who == null) return;
            assigned.put(who.id, which);
            taken[which] = true;
            players.remove(who);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int k = 0; k < rounds; k++) {
            if (t < starts(k) || t > surge(k) || grates[k] == null) continue;
            if (assignedRound != k) assign(k);
            Integer i = assigned.get(me.id);
            if (i == null) return Coach.NONE;
            Coach go = Coach.run(grates[k][i][0], grates[k][i][1], "Your own grate");
            return DoomParts.weave(t, me, go, this::steam, fence(t));
        }
        return Coach.NONE;
    }
}
