package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightHunt;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Everyone here is dreaming, and no two dreams may touch. Sleepwalkers shuffle in, one of them up to
 * you, and stop. When the bell goes, any ring that overlaps another bursts.
 */
final class SharedNightmare extends NightHunt {
    private static final float YARD = 12.5f;
    private static final int HELD = 46;

    private Bone[] walkers, beds;
    private int waves, count, period, first;
    private float mark;
    private float[][] from, to, safe;
    private int planned = -1;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        count = Math.round(stage.option("sleepers"));
        mark = stage.option("mark") * Math.max(0.85f, Math.min(1.1f, stage.size()));
        period = Math.max(HELD + 40, ticks(104));
        first = Math.max(2, stage.warn() - (period - HELD));
        from = new float[count + 2][2];
        to = new float[count + 2][2];
        safe = new float[8][];
        for (int i = 0; i < from.length; i++) {
            float[] at = polar(roll(0, TAU), 11.5f);
            to[i] = new float[]{at[0], at[1]};
            from[i] = new float[]{at[0], at[1]};
        }
        walkers = bones(count + 2);
        for (Bone walker : walkers) {
            box(walker, "white_wool", 0, 0.75f, 0, 0.8f, 1.5f, 0.55f);
            box(walker, "white_wool", 0, 0.12f, 0, 1.0f, 0.24f, 0.75f);
            box(walker, "stripped_birch_wood", 0, 1.8f, 0, 0.55f, 0.55f, 0.55f);
            box(walker, "black_concrete", -0.13f, 1.82f, 0.29f, 0.16f, 0.05f, 0.03f);
            box(walker, "black_concrete", 0.13f, 1.82f, 0.29f, 0.16f, 0.05f, 0.03f);
            box(walker, "blue_wool", 0, 2.15f, -0.05f, 0.62f, 0.22f, 0.62f);
            box(walker, "blue_wool", 0.2f, 2.35f, -0.2f, 0.3f, 0.3f, 0.3f);
            box(walker, "white_wool", -0.32f, 1.25f, 0.55f, 0.18f, 0.18f, 0.85f);
            box(walker, "white_wool", 0.32f, 1.25f, 0.55f, 0.18f, 0.18f, 0.85f);
        }
        beds = bones(6);
        for (Bone bed : beds) {
            box(bed, "dark_oak_planks", 0, 0.3f, 0, 1.6f, 0.4f, 2.8f);
            box(bed, "red_wool", 0, 0.6f, 0.3f, 1.5f, 0.2f, 2.0f);
            box(bed, "white_wool", 0, 0.65f, -1.0f, 1.2f, 0.25f, 0.6f);
            box(bed, "stripped_dark_oak_log", 0, 0.9f, -1.45f, 1.6f, 1.4f, 0.2f);
        }
        hold(Fence.circle(0, 0, YARD));
    }

    private int starts(int wave) {
        return first + wave * period;
    }

    private int bursts(int wave) {
        return starts(wave) + period - 4;
    }

    @Override
    public int duration() {
        return starts(waves) + 16;
    }

    @Override
    protected int lead() {
        return HELD;
    }

    private int people() {
        return Math.min(2, stage.actors.size());
    }

    /** Where they will stop: one up against each person, and always room left to get clear. */
    private void plan(int wave) {
        int people = people();
        int total = count + people;
        for (int i = 0; i < people; i++) {
            Actor actor = stage.actors.get(i);
            float[] spot = null;
            for (int tries = 0; tries < 200; tries++) {
                float[] off = polar(roll(0, TAU), roll(mark * 2 + 2.4f, mark * 2 + 4));
                float x = actor.pos.x + off[0], z = actor.pos.z + off[1];
                boolean apart = Math.hypot(x, z) < YARD - 1;
                for (int j = 0; j < i; j++) apart &= Math.hypot(x - safe[j][0], z - safe[j][1]) > mark * 2 + 1;
                spot = new float[]{x, z};
                if (apart) break;
            }
            safe[i] = spot;
        }
        for (int i = 0; i < from.length; i++) from[i] = new float[]{to[i][0], to[i][1]};
        for (int i = 0; i < total; i++) {
            float[] at = null;
            for (int tries = 0; tries < 400; tries++) {
                // A personal one that will not fit goes anywhere instead
                if (i < people && tries < 200) {
                    Actor actor = stage.actors.get(i);
                    float[] off = polar(roll(0, TAU), roll(1.3f, mark * 2 - 0.6f));
                    at = within(actor.pos.x + off[0], actor.pos.z + off[1], YARD - 0.5f);
                } else {
                    at = polar(roll(0, TAU), (float) Math.sqrt(stage.random.nextFloat()) * (YARD - 1));
                }
                boolean clear = true;
                for (int j = 0; j < people; j++) {
                    clear &= Math.hypot(at[0] - safe[j][0], at[1] - safe[j][1]) > mark * 2 + 0.9;
                }
                if (clear) break;
                at = null;
            }
            to[i] = at != null ? at : new float[]{-safe[0][0], -safe[0][1]};
        }
    }

    @Override
    protected void run(int t, Frame f) {
        int wave = t < first ? -1 : Math.min(waves - 1, (t - first) / period);
        int total = count + people();
        if (wave >= 0 && wave != planned) {
            planned = wave;
            plan(wave);
        }
        int held = wave < 0 ? 0 : bursts(wave) - HELD + 4;
        if (wave >= 0 && t == held) {
            for (int i = 0; i < total; i++) {
                threats.addUnmarked(new Hit.Circle(to[i][0], to[i][1], mark * 2 - 0.3f, -1, 4), bursts(wave), 3);
            }
            f.sound("block.bell.resonate", 0, 3, 0, 4, 1.2f);
            f.notice("Spread out: no rings may touch", 0xFFB0E0);
        }

        float rise = smooth(t / 20f);
        boolean over = wave >= 0 && t >= bursts(wave) + 6;
        for (int i = 0; i < walkers.length; i++) {
            if (i >= total || wave < 0) {
                f.bone(walkers[i]).hide();
                continue;
            }
            float go = smooth((t - starts(wave)) / (float) Math.max(10, held - starts(wave) - 2));
            float x = lerp(from[i][0], to[i][0], go), z = lerp(from[i][1], to[i][1], go);
            double yaw = Math.atan2(to[i][0] - from[i][0], to[i][1] - from[i][1]);
            float shuffle = go < 1 && go > 0 ? sin(t * 0.7f + i) * 0.1f : 0;
            put(f, walkers[i], x, -3 * (1 - rise), z).rotY(yaw).rotZ(shuffle);
            if (t % 3 == i % 3) ring(f, x, z, t >= held && !over ? 0xFF3060 : 0x8060C0);
            if (t % 30 == i * 7 % 30) f.particle("WITCH", x, 2.6f, z, 4, 0.2f);
        }
        if (t % 2 == 0 && t > 10) {
            for (Actor actor : stage.actors) ring(f, actor.pos.x, actor.pos.z, 0xFFE860);
        }
        for (int i = 0; i < beds.length; i++) {
            float[] at = polar(TAU * i / beds.length, 14.2f);
            put(f, beds[i], at[0], -2 * (1 - rise), at[1]).rotY(TAU * i / beds.length);
            if (t % 20 == i * 3) f.particle("NOTE", at[0], 1.8f, at[1], 1, 0.3f);
        }

        if (wave < 0 || t != bursts(wave)) return;
        // Two people's rings touching bursts both
        for (Actor a : stage.actors) {
            for (Actor b : stage.actors) {
                if (a != b && a.distanceXZ(b.pos.x, b.pos.z) < mark * 2) {
                    f.hit(new Hit.Circle(a.pos.x, a.pos.z, 0.1f, -1, 5));
                    break;
                }
            }
        }
        f.sound("entity.generic.explode", 0, 1, 0, 4, 0.9f);
        f.sound("entity.evoker.cast_spell", 0, 1, 0, 4, 0.6f);
        for (int i = 0; i < total; i++) f.particle("DRAGON_BREATH", to[i][0], 0.8f, to[i][1], 24, 1.6f);
    }

    private void ring(Frame f, float x, float z, int colour) {
        for (int k = 0; k < 16; k++) {
            double a = TAU * k / 16;
            f.dust(colour, x + sin(a) * mark, 0.15f, z + cos(a) * mark, 1, 0, 1.1f);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (planned < 0 || t < bursts(planned) - HELD + 4 || t >= bursts(planned) + 4) return Coach.NONE;
        int i = stage.actors.indexOf(me);
        if (i < 0) i = 0;
        float[] spot = safe[Math.min(i, people() - 1)];
        return Coach.run(spot[0], spot[1], "Get away from every ring");
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
