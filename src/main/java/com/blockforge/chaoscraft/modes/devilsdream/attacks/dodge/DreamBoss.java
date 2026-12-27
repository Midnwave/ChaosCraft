package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A boss fight. It comes on, walks up, winds up, strikes where its animation shows it and works through
 * its moves in a fresh order each round. What a move does is aimed the moment its wind-up starts.
 */
abstract class DreamBoss extends DreamScript {
    protected static final float YARD = 11;
    private static final float ROAM = 6;

    /** Where a move was aimed: the boss, the way it faces and the player it picked. */
    protected static final class Aim {
        float x, z, yaw, tx, tz;
        float[][] spots;
        boolean way;
        boolean broken;

        /** A point ahead of the boss: {@code forward} along its facing, {@code side} across it. */
        float[] ahead(float forward, float side) {
            float s = sin(yaw), c = cos(yaw);
            return new float[]{x + s * forward + c * side, z + c * forward - s * side};
        }
    }

    /**
     * One attack. {@code lands} is how far into the animation the blow comes, {@code lasts} how long the
     * whole move takes (both in ticks at normal speed) and {@code reach} how near the boss walks first.
     */
    protected abstract static class Move {
        final String animation;
        final int lands, lasts;
        final float reach;

        Move(String animation, int lands, int lasts, float reach) {
            this.animation = animation;
            this.lands = lands;
            this.lasts = lasts;
            this.reach = reach;
        }

        /** Picks anything left to chance. */
        void aim(Aim aim) {}

        /** The danger, {@code into} ticks after the blow (negative during the wind-up). */
        abstract void hits(Aim aim, int into, List<Hit> hits);

        abstract void show(Aim aim, int into, Frame f);

        Coach coach(Aim aim, int into, Actor me, Coach usual) {
            return usual;
        }

        /** Where the boss is during the move, {x, height, z}. */
        float[] stand(Aim aim, int into) {
            return new float[]{aim.x, 0, aim.z};
        }
    }

    private record Slot(Move move, int walkAt, int windAt, int actAt, int blowAt, int endAt) {}

    private final List<Slot> slots = new ArrayList<>();
    private Aim[] aims;
    private float bossX, bossZ, facing;
    private String playing = "";
    private int since, intro, death;

    /** The blueprint's own arriving animation, or null to have it rise out of the floor. */
    protected String entrance() {
        return null;
    }

    protected abstract int deathTicks();

    protected abstract float figureScale();

    /** Makes the props and the moves. */
    protected abstract List<Move> moves();

    /** Props that are on show all fight long. */
    protected void scenery(int t, Frame f) {}

    protected abstract String words();

    protected final float bulk() {
        return Math.max(0.85f, Math.min(1.2f, stage.size()));
    }

    @Override
    protected final void build() {
        List<Move> moves = new ArrayList<>(moves());
        int rounds = Math.round(stage.option("rounds"));
        intro = Math.max(36, ticks(56));
        int at = intro;
        bossX = 0;
        bossZ = 7.5f;
        facing = PI;
        for (int round = 0; round < rounds; round++) {
            List<Move> order = new ArrayList<>(moves);
            Collections.shuffle(order, stage.random);
            for (Move move : order) {
                int lands = ticks(move.lands);
                int windAt = at + ticks(24);
                int actAt = windAt + Math.max(6, Math.max(lead(), stage.warn()) - lands);
                int endAt = actAt + ticks(move.lasts);
                slots.add(new Slot(move, at, windAt, actAt, actAt + lands, endAt));
                at = endAt;
            }
        }
        death = ticks(deathTicks());
        aims = new Aim[slots.size()];
        hold(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return slots.getLast().endAt() + death + 6;
    }

    private int slotAt(int t) {
        for (int i = 0; i < slots.size(); i++) {
            if (t >= slots.get(i).walkAt() && t < slots.get(i).endAt()) return i;
        }
        return -1;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (aims[i] != null && t >= slot.windAt() && t < slot.endAt()) {
                slot.move().hits(aims[i], t - slot.blowAt(), hits);
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (Bone bone : bones()) f.bone(bone).hide();
        scenery(t, f);
        int i = slotAt(t);
        String animation = "idle";
        float x = bossX, y = 0, z = bossZ;
        float speed = stage.speed();
        if (t < intro) {
            if (entrance() != null) animation = entrance();
            else y = -5 * (1 - smooth(t / (intro * 0.8f)));
            facing = (float) Math.atan2(stage.target.pos.x - bossX, stage.target.pos.z - bossZ);
            if (t % 6 == 0) f.particle("LARGE_SMOKE", x, 0.5f, z, 20, 1.6f);
        } else if (i < 0) {
            animation = "death";
            if (t == slots.getLast().endAt()) f.sound("entity.wither.death", x, 2, z, 2, 0.7f);
            if (t % 4 == 0) f.particle("SOUL", x, 1.5f, z, 10, 1);
        } else {
            Slot slot = slots.get(i);
            if (t < slot.windAt()) {
                float dx = stage.target.pos.x - bossX, dz = stage.target.pos.z - bossZ;
                float distance = (float) Math.sqrt(dx * dx + dz * dz);
                if (distance > 0.01f) facing = turnTo(facing, (float) Math.atan2(dx, dz), 0.2f);
                if (distance > slot.move().reach) {
                    float step = Math.min(distance - slot.move().reach, 0.17f * speed * stage.option("walk-speed"));
                    float[] next = within(bossX + dx / distance * step, bossZ + dz / distance * step, ROAM);
                    if (Math.hypot(next[0] - bossX, next[1] - bossZ) > 0.02) animation = "walk";
                    bossX = next[0];
                    bossZ = next[1];
                }
                x = bossX;
                z = bossZ;
            }
            if (t == slot.windAt()) {
                Aim aim = new Aim();
                aim.x = bossX;
                aim.z = bossZ;
                aim.tx = stage.target.pos.x;
                aim.tz = stage.target.pos.z;
                aim.yaw = (float) Math.atan2(aim.tx - bossX, aim.tz - bossZ);
                slot.move().aim(aim);
                facing = aim.yaw;
                aims[i] = aim;
                replan();
                f.sound("entity.evoker.prepare_attack", bossX, 3, bossZ, 2, 0.6f);
            }
            if (t >= slot.windAt() && aims[i] != null) {
                Aim aim = aims[i];
                int into = t - slot.blowAt();
                float[] at = slot.move().stand(aim, into);
                x = at[0];
                y = at[1];
                z = at[2];
                bossX = x;
                bossZ = z;
                facing = aim.yaw;
                if (t >= slot.actAt()) animation = slot.move().animation;
                slot.move().show(aim, into, f);
            }
        }
        if (!animation.equals(playing)) {
            playing = animation;
            since = t;
        }
        f.figure = new Frame.Figure(x, y, z, facing, animation, since, speed, figureScale() * bulk());
    }

    private static float turnTo(float from, float to, float most) {
        float off = (float) wrap(to - from);
        return from + Math.max(-most, Math.min(most, off));
    }

    /** Puts a prop on show at a spot. */
    protected static Frame.State on(Frame f, Bone bone, float x, float y, float z) {
        Frame.State state = f.bone(bone).at(x, y, z);
        state.visible = true;
        return state;
    }

    protected static void onArc(Frame f, Bone[] segments, float x, float z, float radius, float from, float to, float y) {
        if (radius <= 0.05f) return;
        for (Bone bone : segments) f.bone(bone).visible = true;
        arc(f, segments, x, z, radius, from, to, y);
    }

    protected static void onSpan(Frame f, Bone bar, float x1, float z1, float x2, float z2, float y) {
        span(f, bar, x1, z1, x2, z2, y).visible = true;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = steer(t, me, words());
        List<float[]> shun = new ArrayList<>();
        float[] watch = null;
        for (int k = 0; k < 8; k++) {
            for (Hit hit : at(t + k)) {
                if (k < 6 && hit instanceof Hit.Stare zone) shun.add(new float[]{zone.atX(), zone.atZ()});
                if (hit instanceof Hit.Unseen zone && watch == null) watch = new float[]{zone.atX(), zone.atZ()};
            }
        }
        if (!shun.isEmpty()) {
            float a = away(me, shun);
            coach = coach.lookingAt(me.pos.x + sin(a) * 4, me.pos.z + cos(a) * 4).saying("Don't look at it!");
        } else if (watch != null) {
            coach = coach.lookingAt(watch[0], watch[1]).saying("Keep your eyes on it!");
        }
        int i = slotAt(t);
        if (i >= 0 && aims[i] != null) coach = slots.get(i).move().coach(aims[i], t - slots.get(i).blowAt(), me, coach);
        return coach;
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
