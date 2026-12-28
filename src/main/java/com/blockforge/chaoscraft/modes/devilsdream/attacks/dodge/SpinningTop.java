package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Steer;

import java.util.ArrayList;
import java.util.List;

/**
 * A child's spinning top, grown monstrous, wobbles after you scoring a burning line into the floor.
 * Now and then it throws off a skirt of sparks to hop. You cannot stop, and you cannot go back.
 */
final class SpinningTop extends DreamScript {
    private static final float YARD = 9;
    private static final int LEG = 30;
    private static final int EMBERS = 12;

    private Bone top, grip;
    private final Bone[] embers = new Bone[EMBERS];
    private Bone[] ripple;
    private int first, end;
    private final List<float[]> legs = new ArrayList<>();
    private float startX, startZ;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + Math.round(stage.option("active-ticks"));
        float[] start = polar(roll(0, TAU), 7);
        startX = start[0];
        startZ = start[1];
        float s = 1.1f * stage.size();
        top = bone();
        Dream.box(top, "iron_block", 0, 0.2f, 0, 0.2f, 0.45f, 0.2f);
        float[] radius = {0.45f, 0.85f, 1.3f, 1.55f, 1.15f, 0.7f};
        String[] paint = {"black_concrete", "red_concrete", "gold_block", "red_concrete", "black_concrete", "red_concrete"};
        for (int i = 0; i < radius.length; i++) {
            Dream.disc(top, paint[i], radius[i] * s, 0.36f, 0.6f + i * 0.34f, 4);
        }
        for (int i = 0; i < 8; i++) {
            double a = TAU * i / 8;
            Dream.beam(top, "iron_block", sin(a) * 1.4f * s, 1.6f, cos(a) * 1.4f * s,
                    sin(a + 0.6) * 1.85f * s, 1.6f, cos(a + 0.6) * 1.85f * s, 0.18f);
        }
        grip = bone();
        Dream.box(grip, "dark_oak_log", 0, 2.9f, 0, 0.3f, 1.2f, 0.3f);
        Dream.orb(grip, "gold_block", 0, 3.6f, 0, 0.3f);
        Dream.box(grip, "shroomlight", 0, 2.9f, -0.18f, 0.1f, 0.2f, 0.06f);
        for (int i = 0; i < EMBERS; i++) {
            embers[i] = bone();
            Dream.disc(embers[i], "magma_block", 0.85f, 0.08f, 0.04f, 3);
            embers[i].add(Dream.part("orange_stained_glass", 0, 0.6f, 0, 0.45f, 1.2f, 0.45f).rotY(PI / 4));
            Dream.box(embers[i], "shroomlight", 0, 0.3f, 0, 0.18f, 0.5f, 0.18f);
        }
        ripple = wave(30, "orange_stained_glass", "iron_block", 0.35f, 0.5f);
        hold(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return end + 20;
    }

    /** Where the top is (or was) on a tick. Beyond the leg it has chosen, it is where that leg ends. */
    private float[] topAt(int t) {
        if (t < first || legs.isEmpty()) return new float[]{startX, startZ};
        int leg = (t - first) / LEG;
        float part = (t - first - leg * LEG) / (float) LEG;
        if (leg >= legs.size()) {
            leg = legs.size() - 1;
            part = 1;
        }
        float fromX = leg == 0 ? startX : legs.get(leg - 1)[0];
        float fromZ = leg == 0 ? startZ : legs.get(leg - 1)[1];
        return new float[]{lerp(fromX, legs.get(leg)[0], part), lerp(fromZ, legs.get(leg)[1], part)};
    }

    private int emberEvery() {
        return 5;
    }

    /** When the ember in a slot was dropped, as of tick t; negative before the first. */
    private int dropped(int slot, int t) {
        int last = (t - first) / emberEvery();
        int index = last - Math.floorMod(last - slot, EMBERS);
        return index < 0 ? -1 : first + index * emberEvery();
    }

    private int sparkTicks() {
        return Math.max(34, ticks(stage.option("spark-ticks")));
    }

    private float pulse(int t) {
        if (t < first + 20 || t >= end) return -1;
        int since = (t - first - 20) % sparkTicks();
        return 1.4f + since * 0.3f * stage.speed();
    }

    private float[] pulseFrom(int t) {
        int every = sparkTicks();
        return topAt(t - (t - first - 20) % every);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(EMBERS + 2);
        if (t >= end) return hits;
        float[] now = topAt(t);
        hits.add(new Hit.Circle(now[0], now[1], 1.5f * stage.size(), 0, 3));
        for (int slot = 0; slot < EMBERS; slot++) {
            int when = dropped(slot, t);
            // An ember takes a moment to catch, so the one just laid does not bite
            if (when < 0 || t - when < 6) continue;
            float[] spot = topAt(when);
            hits.add(new Hit.Circle(spot[0], spot[1], 0.8f, 0, 1.6f));
        }
        float radius = pulse(t);
        if (radius >= 0 && radius < 7) {
            float[] from = pulseFrom(t);
            hits.add(new Hit.Ring(from[0], from[1], radius, 0.4f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        if (t >= first && t < end && (t - first) % LEG == 0) {
            float[] here = legs.isEmpty() ? new float[]{startX, startZ} : legs.getLast();
            float dx = stage.target.pos.x - here[0], dz = stage.target.pos.z - here[1];
            float length = (float) Math.max(0.001, Math.hypot(dx, dz));
            // It overshoots you a little, so standing and watching it never works
            float go = Math.min(length + 1, 0.19f * stage.speed() * LEG);
            legs.add(within(here[0] + dx / length * go, here[1] + dz / length * go, YARD - 0.5f));
            replan();
            f.sound("block.grindstone.use", here[0], 1, here[1], 3, 1.5f);
        }
        float rise = smooth(t / (float) Math.max(12, first));
        float gone = t < end ? 0 : smooth((t - end) / 16f);
        float[] now = topAt(t);
        float wobble = 0.12f + 0.08f * sin(t * 0.07) + gone * 1.3f;
        float y = 6 * (1 - rise) - 0.6f * gone;
        float turn = t * 0.6f * (1 - gone);
        put(f, top, now[0], y, now[1]).rotX(sin(t * 0.17) * wobble).rotZ(cos(t * 0.17) * wobble).rotY(turn);
        put(f, grip, now[0], y, now[1]).rotX(sin(t * 0.17) * wobble).rotZ(cos(t * 0.17) * wobble).rotY(turn * 0.5);
        for (int slot = 0; slot < EMBERS; slot++) {
            int when = dropped(slot, t);
            Frame.State ember = f.bone(embers[slot]);
            if (when < 0 || t >= end) {
                ember.hide();
                continue;
            }
            float[] spot = topAt(when);
            float grown = smooth((t - when) / 6f);
            ember.at(spot[0], 0, spot[1]).rotY(slot).scale(1, grown * (1 + 0.2f * sin(t * 0.8 + slot)), 1);
        }
        float radius = pulse(t);
        if (radius >= 0 && radius < 7) {
            float[] from = pulseFrom(t);
            arc(f, ripple, from[0], from[1], radius, 0, TAU, 0.28f);
            if (radius == 1.4f) {
                f.sound("item.trident.riptide_1", from[0], 1, from[1], 2, 0.7f);
                f.particle("FLAME", from[0], 0.4f, from[1], 40, 0.8f);
            }
        } else {
            hide(f, ripple);
        }
        if (t % 8 == 0 && t < end) f.sound("entity.breeze.idle_ground", now[0], 1, now[1], 2, 0.6f);
        if (t % 2 == 0 && t >= first && t < end) f.particle("CRIT", now[0], 0.2f, now[1], 4, 0.6f);
        if (t == 4) f.notice("The top is coming: keep moving, never cross its line", 0xFF8030);
    }

    private final Steer circling = new Steer();

    /** Standing till the last moment walks into corners: keep going round the yard, away from the top. */
    @Override
    public Coach coach(int t, Actor me) {
        Coach want = Coach.NONE;
        if (t >= first - 20 && t < end) {
            float[] it = topAt(t);
            double mine = Math.atan2(me.pos.x, me.pos.z);
            double way = wrap(mine - Math.atan2(it[0], it[1])) >= 0 ? 1 : -1;
            float[] ahead = polar((float) (mine + way * 0.7), 6);
            want = Coach.run(ahead[0], ahead[1], "Keep ahead of it");
        }
        return circling.coach(t, me, want, this::at, lead(), leash(t));
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
