package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A dry storm of frost. Spires light up to draw it: each player needs a lit spire of their own when it
 * strikes, never two at one, while arcs crawl between the dark ones.
 */
public class FrostArcs extends FrostJob {
    private static final int RODS = 7;
    private static final float RING = 7.6f, NEAR = 2.2f;
    private static final int ARC = 34;

    private static final class Round {
        int strike;
        List<Integer> lit = new ArrayList<>();
        boolean chosen;
    }

    private int need, gap, good;
    private float turn;
    private Round[] rounds;
    private final List<float[]> arcs = new ArrayList<>();
    private Bone[] rods, crowns, bolts, clouds;

    @Override
    protected void make() {
        need = Math.round(stage.option("strikes"));
        gap = Math.max(66, Math.round(stage.option("strike-gap") / stage.speed()));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        rounds = new Round[need + 2];
        for (int i = 0; i < rounds.length; i++) {
            rounds[i] = new Round();
            rounds[i].strike = stage.warn() + (i + 1) * gap;
        }
        rods = new Bone[RODS];
        crowns = new Bone[RODS];
        for (int i = 0; i < RODS; i++) {
            Bone rod = rods[i] = bone();
            box(rod, "packed_ice", 0, 0.5f, 0, 1.0f, 1.0f, 1.0f);
            box(rod, "blue_ice", 0, 1.6f, 0, 0.6f, 1.4f, 0.6f).rotY(Math.PI / 4);
            box(rod, "lightning_rod", 0, 3.0f, 0, 0.6f, 1.6f, 0.6f);
            for (int k = 0; k < 3; k++) {
                double a = k * Math.PI * 2 / 3;
                beam(rod, "ice", sin(a) * 0.9f, 0, cos(a) * 0.9f, sin(a) * 0.15f, 1.9f, cos(a) * 0.15f, 0.2f);
            }
            Bone crown = crowns[i] = bone();
            ring(crown, "sea_lantern", NEAR, 18, 0.2f, 0.1f, 0.08f);
            box(crown, "light_blue_stained_glass", 0, 2.4f, 0, 0.9f, 0.9f, 0.9f).rotY(Math.PI / 4).glow(0x66DDFF);
        }
        bolts = new Bone[3];
        for (int i = 0; i < bolts.length; i++) bar(bolts[i] = bone(), "white_stained_glass", 0.3f);
        clouds = new Bone[8];
        for (int i = 0; i < clouds.length; i++) {
            Bone cloud = clouds[i] = bone();
            box(cloud, "gray_stained_glass", 0, 0, 0, 5.5f, 0.9f, 4.0f);
            box(cloud, "light_gray_stained_glass", 1.5f, -0.3f, 1.0f, 3.0f, 0.8f, 3.0f).rotY(0.5);
        }
    }

    @Override
    protected int window() {
        // The gaps are already timed for the speed, so undo the job clock's own scaling
        return Math.round(((need + 1) * gap + 40) * stage.speed());
    }

    @Override
    protected String task() {
        return "One player to each lit spire. Hop the arcs";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private float[] rod(int i) {
        return around(i, RODS, RING, turn);
    }

    private Round current(int t) {
        for (Round round : rounds) if (t <= round.strike) return round;
        return rounds[rounds.length - 1];
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] arc : arcs) {
            if (t < arc[2] || t >= arc[2] + 3) continue;
            float[] a = rod((int) arc[0]), b = rod((int) arc[1]);
            zones.add(new Hit.Lane(a[0], a[1], b[0], b[1], 0.6f, 0, 0.6f));
        }
        return zones;
    }

    /** Lights spires nobody is standing by, one for each player and one to spare. */
    private void light(Round round) {
        List<Integer> open = new ArrayList<>();
        for (int i = 0; i < RODS; i++) {
            float[] at = rod(i);
            boolean taken = false;
            for (Actor actor : stage.actors) taken |= actor.distanceXZ(at[0], at[1]) < 4.5f;
            if (!taken) open.add(i);
        }
        int want = Math.min(open.size(), stage.actors.size() + 1);
        while (round.lit.size() < want) {
            int pick = open.remove(stage.random.nextInt(open.size()));
            round.lit.add(pick);
        }
        round.chosen = true;
    }

    /** True when this player has a lit spire to themselves. */
    private boolean alone(Round round, Actor actor) {
        for (int i : round.lit) {
            float[] at = rod(i);
            if (actor.distanceXZ(at[0], at[1]) > NEAR) continue;
            for (Actor other : stage.actors) {
                if (!other.id.equals(actor.id) && other.distanceXZ(at[0], at[1]) <= NEAR) return false;
            }
            return true;
        }
        return false;
    }

    @Override
    protected void work(int t, Frame f) {
        Round round = current(t);
        if (!round.chosen && t >= 2) {
            light(round);
            f.sound("block.beacon.power_select", 0, 3, 0, 4f, 1.6f);
        }
        int left = round.strike - t;
        // Arcs crawl between two spires while you are still crossing
        if (t >= stage.warn() && left > 8 && (round.strike - t) % 26 == 0 && !round.lit.isEmpty()) {
            int a = stage.random.nextInt(RODS);
            arcs.add(new float[]{a, (a + 2 + stage.random.nextInt(RODS - 3)) % RODS, t + ARC});
            replan();
        }
        if (t != round.strike) return;
        boolean all = true;
        for (Actor actor : stage.actors) all &= alone(round, actor);
        if (all) good++;
    }

    @Override
    protected boolean done() {
        return good >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        Round round = current(t);
        for (int i = 0; i < RODS; i++) {
            float[] at = rod(i);
            f.bone(rods[i]).at(at[0], -5 * (1 - rise), at[1]);
            Frame.State crown = f.bone(crowns[i]).at(at[0], 0, at[1]).rotY(t * 0.05);
            boolean lit = round.chosen && round.lit.contains(i) && !succeeded();
            if (!lit) crown.hide();
            f.prop("orb" + i, "end_crystal", at[0], 3.6f - 5 * (1 - rise), at[1], 0, lit ? 0.9f : 0.4f);
            if (lit && t % 3 == 0) {
                f.particle("END_ROD", at[0], 4.5f, at[1], 3, 0.25f);
                f.particle("ELECTRIC_SPARK", at[0], 2, at[1], 5, 0.8f);
            }
        }
        for (int i = 0; i < clouds.length; i++) {
            float[] at = around(i, clouds.length, 7 + (i % 3) * 2, t * 0.006f);
            f.bone(clouds[i]).at(at[0], 11 + (i % 2) + 6 * (1 - rise), at[1]).rotY(i + t * 0.006);
        }

        for (Bone bolt : bolts) f.bone(bolt).hide();
        int used = 0;
        for (float[] arc : arcs) {
            int left = (int) arc[2] - t;
            if (succeeded() || left > ARC || left < -4) continue;
            float[] a = rod((int) arc[0]), b = rod((int) arc[1]);
            if (left > 0 && t % 3 == 0) {
                for (float u = 0.05f; u < 1; u += 0.07f) {
                    f.dust(0x66DDFF, lerp(a[0], b[0], u), 0.25f, lerp(a[1], b[1], u), 1, 0.08f, 1.3f);
                }
            }
            if (left <= 0 && used < bolts.length) {
                stretch(f, bolts[used++], a[0], 0.3f, a[1], b[0], 0.3f, b[1]).visible = true;
                for (float u = 0; u <= 1; u += 0.06f) {
                    f.particle("ELECTRIC_SPARK", lerp(a[0], b[0], u), 0.3f, lerp(a[1], b[1], u), 4, 0.25f);
                }
            }
            if (left == 0) f.sound("entity.breeze.shoot", 0, 1, 0, 3f, 1.6f);
        }

        int left = round.strike - t;
        if (!succeeded() && round.chosen) {
            if (left > 0 && left <= 30 && left % 6 == 0) f.sound("block.note_block.pling", 0, 3, 0, 4f, 1.8f - left / 40f);
            if (left > 0 && left < 20 && t % 2 == 0) f.particle("ELECTRIC_SPARK", 0, 9, 0, 30, 6);
            if (left == 0) {
                for (int i : round.lit) {
                    float[] at = rod(i);
                    f.lightning(at[0], 3.5f, at[1]);
                    f.particle("FIREWORK", at[0], 3, at[1], 30, 0.8f);
                }
                f.sound("entity.lightning_bolt.impact", 0, 2, 0, 5f, 1.4f);
                f.sound("block.glass.break", 0, 2, 0, 4f, 0.5f);
                for (Actor actor : stage.actors) {
                    if (alone(round, actor)) continue;
                    f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.02f, 0, 3));
                    f.lightning(actor.pos.x, 0, actor.pos.z);
                    chill(f, 6, actor.pos.x, actor.pos.z, 0.5f);
                }
            }
        }
        if (t % 5 == 0) f.particle("WHITE_ASH", sin(t * 0.11) * 6, 4, cos(t * 0.09) * 6, 30, 4);
        if (t % 50 == 10) f.sound("entity.lightning_bolt.thunder", 0, 8, 0, 2f, 1.6f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        Round round = current(t);
        if (!round.chosen) return Coach.NONE;
        // Each takes the nearest lit spire nobody before them in the list has claimed
        List<Integer> free = new ArrayList<>(round.lit);
        for (Actor actor : stage.actors) {
            int best = -1;
            for (int i : free) {
                float[] at = rod(i);
                if (best < 0 || actor.distanceXZ(at[0], at[1]) < actor.distanceXZ(rod(best)[0], rod(best)[1])) best = i;
            }
            if (best < 0) return Coach.NONE;
            if (actor.id.equals(me.id)) {
                float[] at = rod(best);
                return Coach.run(at[0] * 0.86f, at[1] * 0.86f, "Take a lit spire for yourself");
            }
            free.remove(Integer.valueOf(best));
        }
        return Coach.NONE;
    }
}
