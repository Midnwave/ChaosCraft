package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A black moon is sliding over the sun. Three moonstones feed it, and they open one at a time: run to
 * the open one and smash it, through the lances of shadow, before the eclipse closes and the yard burns.
 */
final class EclipseSeals extends ZoneScript {
    private static final float ORBIT = 7, YARD = 9.5f;
    private static final int STONES = 3;

    private final Bone[] stones = new Bone[STONES];
    private final Bone[] cracks = new Bone[STONES];
    private final Bone[] pedestals = new Bone[STONES];
    private final Bone[] tethers = new Bone[STONES];
    private final Bone[] cages = new Bone[STONES];
    private final int[] order = {0, 1, 2};
    private final boolean[] shattered = new boolean[STONES];
    private final Bone[] lances = new Bone[2];
    private Bone sun, shadow, corona, pillar;
    private final int[] struck = new int[STONES];
    private final int[] lastStrike = new int[STONES];
    private int punches, eclipse, every, shots;
    private float turn, way;
    private float[] aimX, aimZ, lanceAngle;
    private boolean[] aimed;
    private int tick;

    @Override
    protected void build() {
        punches = Math.round(stage.option("punches"));
        // Never less time than the punching itself takes
        eclipse = stage.warn() + Math.max(Math.round(stage.option("eclipse-ticks")), 150 + punches * 55);
        every = Math.max(20, Math.round(30 / stage.speed()));
        shots = Math.max(1, (eclipse - stage.warn() * 2) / every);
        aimX = new float[shots];
        aimZ = new float[shots];
        lanceAngle = new float[shots];
        aimed = new boolean[shots];
        for (int i = 0; i < shots; i++) lanceAngle[i] = stage.random.nextFloat() * Lunar.TAU;
        turn = stage.random.nextFloat() * Lunar.TAU;
        way = stage.random.nextBoolean() ? 1 : -1;
        for (int i = STONES - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1), kept = order[i];
            order[i] = order[k];
            order[k] = kept;
        }
        float s = stage.size();
        for (int i = 0; i < STONES; i++) {
            stones[i] = bone();
            Lunar.orb(stones[i], "calcite", 0.55f * s, 0, 0, 0);
            Lunar.crescent(stones[i], "sea_lantern", "blue_ice", 0.9f * s, 0.3f, 0, 9);
            cracks[i] = bone();
            cracks[i].add(Lunar.box("crying_obsidian", 0, 0, 0, 1.4f * s, 0.12f, 0.12f).rotZ(0.7));
            cracks[i].add(Lunar.box("crying_obsidian", 0, 0, 0, 0.12f, 1.4f * s, 0.12f).rotZ(0.3));
            pedestals[i] = bone();
            pedestals[i].add(Lunar.box("polished_blackstone", 0, 0.1f, 0, 1f, 0.2f, 1f));
            pedestals[i].add(Lunar.box("polished_blackstone_bricks", 0, 0.35f, 0, 0.45f, 0.5f, 0.45f).rotY(0.78));
            tethers[i] = Lunar.link(bone(), "purple_stained_glass", 0.18f);
            cages[i] = bone();
            for (int k = 0; k < 8; k++) {
                float a = Lunar.TAU * k / 8;
                cages[i].add(Lunar.box("crying_obsidian", sin(a) * 1.15f * s, 0, cos(a) * 1.15f * s, 0.12f, 2f * s, 0.12f));
            }
            Lunar.ghosts(cages[i], Shapes.ring("obsidian", 1.15f * s, 14, 0.2f, 0.2f, 1f * s));
        }
        sun = bone();
        Lunar.orb(sun, "ochre_froglight", 1.7f, 0, 0, 0);
        corona = bone();
        for (int i = 0; i < 14; i++) {
            float a = Lunar.TAU * i / 14;
            corona.add(Lunar.box("orange_stained_glass", sin(a) * 2.7f, cos(a) * 2.7f, 0, 0.3f, 1.2f, 0.2f).rotZ(-a));
        }
        shadow = bone();
        Lunar.orb(shadow, "black_concrete", 1.85f, 0, 0, 0);
        pillar = bone();
        for (int i = 0; i < 6; i++) {
            float size = 1.6f - i * 0.18f;
            pillar.add(Lunar.box(i % 2 == 0 ? "crying_obsidian" : "blackstone", 0, 0.5f + i * 0.9f, 0, size, 0.9f, size).rotY(i * 0.4));
        }
        for (int i = 0; i < lances.length; i++) {
            lances[i] = bone();
            for (int k = 0; k < 16; k++) {
                float high = 0.7f + (k % 3) * 0.5f;
                Lunar.spike(lances[i], "obsidian", "crying_obsidian", 0, k - 7.5f, high * 1.6f, 0.55f);
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return eclipse + 40;
    }

    private boolean broken(int i) {
        return struck[i] >= punches;
    }

    private boolean all() {
        for (int i = 0; i < STONES; i++) {
            if (!broken(i)) return false;
        }
        return true;
    }

    /** The one stone that can be hurt now, or -1 when all are broken. */
    private int open() {
        for (int i : order) {
            if (!broken(i)) return i;
        }
        return -1;
    }

    private float[] stone(int i, int t) {
        float a = turn + Lunar.TAU * i / STONES + way * 0.006f * stage.speed() * t;
        return new float[]{sin(a) * ORBIT, cos(a) * ORBIT};
    }

    private int strikes(int shot) {
        return stage.warn() + shot * every + stage.warn();
    }

    private Hit.Lane lance(int shot) {
        float dx = sin(lanceAngle[shot]) * 8, dz = cos(lanceAngle[shot]) * 8;
        return new Hit.Lane(aimX[shot] - dx, aimZ[shot] - dz, aimX[shot] + dx, aimZ[shot] + dz,
                1.5f * stage.size(), 0, 2.6f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < shots; i++) {
            if (aimed[i] && t >= strikes(i) && t <= strikes(i) + 4) hits.add(lance(i));
        }
        if (t >= eclipse && t <= eclipse + 4 && !all()) hits.add(new Hit.Circle(0, 0, 13, 0, 4));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        tick = t;
        for (int i = 0; i < shots; i++) {
            if (t == stage.warn() + i * every && !aimed[i] && !all()) {
                aimX[i] = stage.target.pos.x;
                aimZ[i] = stage.target.pos.z;
                aimed[i] = true;
                replan();
                f.sound("entity.vex.charge", aimX[i], 2, aimZ[i], 2f, 0.6f);
            }
        }
        float rise = smooth(t / 24f);
        float closing = clamp01((t - stage.warn()) / (float) (eclipse - stage.warn()));
        boolean done = all();
        f.bone(sun).at(0, 10 * rise, 2).rotY(t * 0.03);
        f.bone(corona).at(0, 10 * rise, 2.2f).rotZ(t * 0.02).scale(done ? 1.4f : 1 - closing * 0.4f);
        // The black moon creeps across; if the stones are gone it slides away again
        float off = done ? 7 : (1 - closing) * 4.2f;
        f.bone(shadow).at(off, 10 * rise, 0.3f).scale(done ? 0.5f : 1);
        f.bone(pillar).at(0, 0, 0).rotY(t * 0.02).scale(1, done ? 0.15f : rise, 1);

        for (int i = 0; i < STONES; i++) {
            float[] p = stone(i, t);
            f.bone(pedestals[i]).at(p[0], 0, p[1]);
            Frame.State gem = f.bone(stones[i]);
            Frame.State crack = f.bone(cracks[i]);
            Frame.State tether = f.bone(tethers[i]);
            Frame.State cage = f.bone(cages[i]);
            boolean mine = i == open() && t >= stage.warn();
            if (broken(i) || mine) cage.hide();
            if (broken(i)) {
                if (!shattered[i]) {
                    shattered[i] = true;
                    f.sound("block.amethyst_block.break", p[0], 1.4f, p[1], 4f, 0.5f);
                    f.particle("END_ROD", p[0], 1.4f, p[1], 30, 1f);
                }
                gem.hide();
                crack.hide();
                tether.hide();
                continue;
            }
            float y = 1.4f + 0.15f * sin(t * 0.2 + i * 2);
            gem.at(p[0], y, p[1]).rotY(t * 0.09 + i).scale(rise * (mine ? 1.25f + 0.1f * sin(t * 0.6) : 0.8f));
            if (!mine) cage.at(p[0], y, p[1]).rotY(-t * 0.05).scale(rise);
            if (struck[i] > 0) crack.at(p[0], y, p[1]).rotY(t * 0.09 + i).scale(1 + 0.2f * struck[i]);
            else crack.hide();
            Lunar.stretch(tether, p[0], y, p[1], 0, 5.4f, 0);
            if (t % 5 == 0) f.dust(Lunar.VIOLET, p[0] * 0.5f, (y + 5.4f) / 2, p[1] * 0.5f, 3, 0.4f, 1.2f);
            if (!mine) continue;
            if (t % 3 == 0) f.particle("END_ROD", p[0], y + 1.2f, p[1], 6, 0.5f);
            f.target("stone" + i, p[0], y, p[1], 0.9f);
        }
        for (int k = 0; k < lances.length; k++) {
            Frame.State lance = f.bone(lances[k]);
            int show = -1;
            for (int i = k; i < shots; i += 2) {
                if (aimed[i] && t >= strikes(i) - 4 && t <= strikes(i) + 10) show = i;
            }
            if (show < 0) {
                lance.hide();
                continue;
            }
            float up = smooth((t - strikes(show) + 2) / 3f) * (1 - smooth((t - strikes(show) - 5) / 5f));
            lance.at(aimX[show], 0, aimZ[show]).rotY(lanceAngle[show]).scale(1, Math.max(0.05f, up), 1);
            if (t == strikes(show)) {
                f.sound("entity.evoker_fangs.attack", aimX[show], 0.5f, aimZ[show], 3f, 0.6f);
                f.particle("SQUID_INK", aimX[show], 0.5f, aimZ[show], 25, 1.5f);
            }
        }
        if (t == 2) f.notice("The moonstones open one at a time: smash all three", Lunar.VIOLET);
        if (!done && t > stage.warn() && t < eclipse && (eclipse - t) % Math.max(8, (eclipse - t) / 6) == 0) {
            f.sound("block.bell.use", 0, 5, 0, 3f, 0.5f + closing);
        }
        if (t == eclipse && !done) {
            f.sound("entity.generic.explode", 0, 2, 0, 4f, 0.5f);
            f.sound("entity.wither.spawn", 0, 4, 0, 1f, 1.2f);
            for (int i = 0; i < 16; i++) {
                float a = Lunar.TAU * i / 16;
                f.particle("LARGE_SMOKE", sin(a) * 5, 1, cos(a) * 5, 14, 1.4f);
                f.particle("SOUL_FIRE_FLAME", sin(a) * 2.5f, 1, cos(a) * 2.5f, 8, 0.8f);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor actor) {
        int i = Integer.parseInt(id.substring(5));
        // One swing counts once, however often it is reported
        if (i != open() || tick - lastStrike[i] < 8) return;
        lastStrike[i] = tick;
        struck[i]++;
        replan();
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach safe = super.coach(t, me);
        if (all()) return safe;
        int near = open();
        float[] p = stone(near, t + 6);
        Coach coach = safe;
        float far = me.distanceXZ(p[0], p[1]);
        if (far > 3.4f) {
            // Straight there whenever no lance crosses the way, only as far as a sword needs to reach
            float x = p[0] + (me.pos.x - p[0]) / far * 3.2f, z = p[1] + (me.pos.z - p[1]) / far * 3.2f;
            if (clear(t, x, z, me)) coach = Coach.run(x, z, "Break the moonstones!");
        }
        return coach.striking("stone" + near);
    }

    /** Whether no lance crosses the way to a spot while walking there. */
    private boolean clear(int t, float x, float z, Actor me) {
        float far = Math.max(0.1f, me.distanceXZ(x, z));
        Actor probe = new Actor(me.id);
        for (int k = 0; k < 30; k++) {
            float u = Math.min(1, (k + 1) * Sim.SPRINT / far);
            probe.pos.set(lerp(me.pos.x, x, u), 0, lerp(me.pos.z, z, u));
            for (Hit hit : at(t + k)) {
                if (hit instanceof Hit.Lane && HitMath.touches(hit, null, probe, List.of())) return false;
            }
        }
        return true;
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
