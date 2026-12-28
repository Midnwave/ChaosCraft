package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Boss move. A crescent blade longer than the arena swings down and sweeps round: at your shins, jump;
 * at your neck, duck. Then it splits and the two halves cross, and last it falls edge first.
 */
final class CrescentExecutioner extends ZoneScript {
    private static final float REACH = 10, YARD = 9.5f, SPIN = 0.115f;
    private static final int SEGMENTS = 14, CHOPS = 3;

    /** One full turn of a blade: when, which way, how high, and from where. */
    private record Sweep(int starts, float from, float way, boolean high) {}

    private final Bone[] blades = new Bone[2];
    private final Bone[] chains = new Bone[2];
    private Bone hub, moon, chopper;
    private final List<Sweep> sweeps = new ArrayList<>();
    private int turn, pairStart, chopStart, chopEvery;
    private float[] chopAngle;
    private boolean[] aimed;

    @Override
    protected void build() {
        int strokes = Math.round(stage.option("strokes"));
        float spin = SPIN * Math.min(1.25f, Math.max(0.85f, stage.speed()));
        turn = Math.round(Lunar.TAU / spin);
        int pause = Math.max(16, Math.round(stage.option("pause-ticks") / stage.speed()));
        int at = stage.warn();
        boolean high = stage.random.nextBoolean();
        for (int i = 0; i < strokes; i++) {
            float way = stage.random.nextBoolean() ? 1 : -1;
            sweeps.add(new Sweep(at, stage.random.nextFloat() * Lunar.TAU, way, high));
            at += turn + pause;
            high = stage.random.nextInt(3) == 0 == high;
        }
        // The crossing pair: the same height, opposite ways. Aimed later, to meet where the player is
        float from = stage.random.nextFloat() * Lunar.TAU;
        boolean pair = stage.random.nextBoolean();
        sweeps.add(new Sweep(at, from, 1, pair));
        sweeps.add(new Sweep(at, from + Lunar.PI, -1, pair));
        pairStart = at;
        chopStart = at + turn + pause;
        chopEvery = stage.warn() + 6;
        chopAngle = new float[CHOPS];
        aimed = new boolean[CHOPS];

        float s = stage.size();
        for (int b = 0; b < 2; b++) {
            blades[b] = bone();
            for (int i = 0; i < SEGMENTS; i++) {
                float z = 1.2f + i * (REACH - 1.2f) / SEGMENTS + 0.3f;
                float belly = sin(Math.PI * (i + 0.7f) / (SEGMENTS + 1));
                float wide = 0.3f + belly * 0.9f * s;
                float bend = belly * 1.1f;
                blades[b].add(Lunar.box("iron_block", bend - wide / 2, 0, z, wide, 0.22f, (REACH - 1.2f) / SEGMENTS + 0.06f));
                blades[b].add(Lunar.box("diamond_block", bend + 0.08f, 0, z, 0.16f, 0.14f, (REACH - 1.2f) / SEGMENTS + 0.06f));
                blades[b].add(Lunar.box("sea_lantern", bend - wide, 0, z, 0.14f, 0.3f, 0.2f));
            }
            chains[b] = bone().add(Lunar.box("iron_chain[axis=y]", 0, 0.5f, 0, 1.6f, 1, 1.6f));
        }
        hub = bone();
        Lunar.orb(hub, "polished_blackstone", 0.9f, 0, 0, 0);
        Lunar.ghosts(hub, Shapes.ring("chiseled_polished_blackstone", 1.4f, 14, 0.4f, 0.5f, 0));
        for (int i = 0; i < 6; i++) hub.add(Lunar.box("blackstone", 0, 0.8f + i * 0.9f, 0, 0.7f - i * 0.06f, 0.9f, 0.7f - i * 0.06f));
        moon = bone();
        Lunar.moon(moon, "sea_lantern", "light_blue_concrete", 2f, 30);
        chopper = bone();
        for (int i = -10; i <= 10; i++) {
            float belly = 1 - i * i / 110f;
            chopper.add(Lunar.box("iron_block", 0, 1.1f * belly + i * i * 0.012f, i, 0.3f, 2.2f * belly, 1.04f));
            chopper.add(Lunar.box("diamond_block", 0, i * i * 0.012f, i, 0.12f, 0.2f, 1.04f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int chops(int i) {
        return chopStart + stage.warn() + i * chopEvery;
    }

    @Override
    public int duration() {
        return chops(CHOPS - 1) + 30;
    }

    private float angle(Sweep sweep, int t) {
        return sweep.from + sweep.way * Lunar.TAU / turn * (t - sweep.starts);
    }

    private boolean sweeping(Sweep sweep, int t) {
        return t >= sweep.starts && t < sweep.starts + turn;
    }

    private Hit.Lane lane(float a, float yMin, float yMax) {
        return new Hit.Lane(sin(a) * 1.3f, cos(a) * 1.3f, sin(a) * REACH, cos(a) * REACH, 0.7f, yMin, yMax);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(0, 0, 1.6f, 0, 4));
        for (Sweep sweep : sweeps) {
            if (!sweeping(sweep, t)) continue;
            float a = angle(sweep, t);
            hits.add(sweep.high ? lane(a, 1.55f, 2.6f) : lane(a, 0, 0.55f));
        }
        for (int i = 0; i < CHOPS; i++) {
            if (!aimed[i] || t < chops(i) || t > chops(i) + 3) continue;
            float dx = sin(chopAngle[i]) * 10.5f, dz = cos(chopAngle[i]) * 10.5f;
            hits.add(new Hit.Lane(-dx, -dz, dx, dz, 2.2f * stage.size(), 0, 4));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        if (t == pairStart - 18) {
            // A quarter turn after they set off, both blades meet on the player's line
            float line = Lunar.heading(stage.target.pos.x, stage.target.pos.z + 0.01f) - Lunar.PI / 2;
            boolean high = sweeps.getLast().high;
            sweeps.set(sweeps.size() - 2, new Sweep(pairStart, line, 1, high));
            sweeps.set(sweeps.size() - 1, new Sweep(pairStart, line + Lunar.PI, -1, high));
            replan();
            f.notice(high ? "They cross: one DUCK" : "They cross: one JUMP", high ? Lunar.VIOLET : Lunar.FROST);
        }
        for (int i = 0; i < CHOPS; i++) {
            if (t == chops(i) - stage.warn() && !aimed[i]) {
                chopAngle[i] = Lunar.heading(stage.target.pos.x, stage.target.pos.z + 0.01f);
                aimed[i] = true;
                replan();
                f.sound("block.bell.use", 0, 8, 0, 4f, 0.5f);
            }
        }
        float rise = smooth(t / Math.max(10f, stage.warn()));
        boolean chopping = t >= chopStart;
        f.bone(hub).at(0, 1.2f * rise - 2 * (1 - rise), 0).rotY(t * 0.05).scale(chopping ? 0.4f : 1);
        f.bone(moon).at(0, 13 * rise + 2 * (1 - rise), 0).rotY(t * 0.02);
        for (int b = 0; b < 2; b++) {
            // The blade that is sweeping now, or about to
            Sweep mine = null;
            int seen = 0;
            for (Sweep sweep : sweeps) {
                if (t >= sweep.starts + turn || t < sweep.starts - 20) continue;
                if (seen++ == b) mine = sweep;
            }
            Frame.State blade = f.bone(blades[b]), chain = f.bone(chains[b]);
            if (mine == null) {
                blade.hide();
                chain.hide();
                continue;
            }
            float drop = smooth((t - mine.starts + 20) / 20f);
            float a = angle(mine, Math.max(t, mine.starts));
            float level = mine.high ? 1.95f : 0.3f;
            float y = lerp(10, level, drop);
            blade.at(0, y, 0).rotY(a).rotZ(0);
            if (mine.way > 0) blade.scale(1, 1, 1);
            else blade.scale(-1, 1, 1);
            float mx = sin(a) * 6, mz = cos(a) * 6;
            Lunar.stretch(chain, mx, y, mz, 0, 12.5f, 0);
            chain.scale(1, 1, 1);
            chain.rot.rotationTo(new org.joml.Vector3f(0, 1, 0), new org.joml.Vector3f(-mx, 12.5f - y, -mz).normalize());
            chain.scale(1, (float) Math.sqrt(36 + (12.5f - y) * (12.5f - y)), 1);
            if (t == mine.starts - 20 && mine.starts != pairStart) {
                f.notice(mine.high ? "Neck high: DUCK" : "Shin high: JUMP", mine.high ? Lunar.VIOLET : Lunar.FROST);
                f.sound(mine.high ? "block.bell.resonate" : "block.anvil.land", sin(a) * 5, 2, cos(a) * 5, 3f, mine.high ? 1.4f : 0.6f);
            }
            if (sweeping(mine, t)) {
                if (t % 5 == 0) f.sound("entity.player.attack.sweep", mx, level, mz, 3f, 0.5f);
                f.particle("SWEEP_ATTACK", mx, level, mz, 1, 0.5f);
                f.dust(mine.high ? Lunar.VIOLET : Lunar.FROST, sin(a) * 8, level, cos(a) * 8, 4, 0.2f, 1.6f);
            }
        }
        Frame.State chop = f.bone(chopper);
        int next = -1;
        for (int i = 0; i < CHOPS; i++) {
            if (aimed[i] && t < chops(i) + 16) {
                next = i;
                break;
            }
        }
        if (next < 0) {
            chop.hide();
            return;
        }
        float fall = clamp01((t - chops(next) + 6) / 6f);
        float lift = smooth((t - chops(next) - 8) / 8f);
        chop.at(0, lerp(lerp(9, -0.1f, fall * fall), 9, lift), 0).rotY(chopAngle[next]);
        if (t == chops(next)) {
            float dx = sin(chopAngle[next]), dz = cos(chopAngle[next]);
            f.sound("item.mace.smash_ground_heavy", 0, 1, 0, 5f, 0.5f);
            f.sound("block.anvil.land", 0, 1, 0, 3f, 0.5f);
            for (int k = -9; k <= 9; k += 3) {
                f.particle("EXPLOSION", dx * k, 0.5f, dz * k, 1, 0.3f);
                f.particle("CRIT", dx * k, 0.5f, dz * k, 14, 0.8f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        float far = (float) Math.hypot(me.pos.x, me.pos.z);
        float wish = Math.max(3, Math.min(6, far)) / Math.max(0.1f, far);
        float wx = far < 0.1f ? 0 : me.pos.x * wish, wz = far < 0.1f ? -3 : me.pos.z * wish;
        return Lunar.plan(this::at, t, me, leash(t), wx, wz, "Watch the height of the blade");
    }

    @Override
    protected int warningColour() {
        return 0xFF5050;
    }
}
