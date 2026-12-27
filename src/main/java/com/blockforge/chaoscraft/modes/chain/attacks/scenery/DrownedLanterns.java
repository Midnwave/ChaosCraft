package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Fog fills the yard and drowned prisoners' lanterns circle in it. Only one still has its soul: it is
 * the one going round against the others. Catch and strike it, while chains lash out of the fog.
 */
public class DrownedLanterns extends JailTask {
    private static final float ORBIT = 6.6f, HEIGHT = 1.7f;

    private Bone[] lanterns;
    private Bone lashBone;
    private float[] base;
    private int count, rounds, round, truth, roundFrom, nextLash;
    private int struckAt = -100;
    private float speed;
    private float[] lashLine;
    private int lashAt = -100;

    @Override
    protected void make() {
        count = Math.round(stage.option("lanterns"));
        rounds = Math.round(stage.option("rounds"));
        speed = 0.017f * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        lanterns = new Bone[count];
        base = new float[count];
        for (int i = 0; i < count; i++) {
            Bone b = lanterns[i] = bone();
            Yard.box(b, "polished_blackstone", 0, 0.45f, 0, 0.7f, 0.14f, 0.7f);
            Yard.box(b, "polished_blackstone", 0, -0.45f, 0, 0.62f, 0.12f, 0.62f);
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 4 + Math.PI / 2 * k;
                Yard.box(b, "netherite_block", sin(a) * 0.4f, 0, cos(a) * 0.4f, 0.09f, 0.86f, 0.09f);
            }
            Yard.part(b, "sea_lantern", 0, 0, 0, 0.34f, 0.5f, 0.34f).glow(0x7FE8FF);
            Yard.box(b, "light_blue_stained_glass", 0, 0, 0, 0.6f, 0.76f, 0.6f);
            Yard.chain(b, 0, 0.5f, 0, 0, 1.3f, 0, 0.07f);
            Yard.chain(b, 0, -0.5f, 0, 0.1f, -1.1f, 0, 0.06f);
        }
        lashBone = bone();
        for (float d = -11; d <= 11; d += 0.95f) {
            Yard.part(lashBone, "iron_chain[axis=x]", d, 0.9f, 0, 1.0f, 0.55f, 0.55f);
        }
        Yard.part(lashBone, "soul_lantern", 11.4f, 0.9f, 0, 0.8f, 0.8f, 0.8f).glow(0x7FE8FF);
        deal(stage.warn());
        nextLash = stage.warn() + pace(36);
    }

    private void deal(int from) {
        roundFrom = from;
        truth = stage.random.nextInt(count);
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) base[i] = turn + 6.2831853f * i / count;
    }

    private float[] at(int i, int t) {
        float way = i == truth ? -speed : speed;
        float a = base[i] + way * (1 + 0.25f * round) * (t - roundFrom);
        float r = ORBIT + 0.7f * sin(t * 0.05 + i);
        return new float[]{sin(a) * r, HEIGHT + 0.25f * sin(t * 0.11 + i * 2), cos(a) * r};
    }

    /** The tick this round's lanterns can first be struck. */
    private int open() {
        return roundFrom + pace(34);
    }

    @Override
    protected int window() {
        return 120 + rounds * 170;
    }

    @Override
    protected String task() {
        return "Strike the lantern that goes the wrong way!";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextLash) {
            double a = stage.random.nextDouble() * Math.PI;
            float x = stage.target.pos.x, z = stage.target.pos.z;
            float dx = cos(a), dz = -sin(a);
            Strike s = strike(new Hit.Lane(x - dx * 11, z - dz * 11, x + dx * 11, z + dz * 11,
                    1.0f * stage.size(), 0, 2.2f), t, lead(), 6);
            lashAt = s.from;
            lashLine = new float[]{x, z, (float) a};
            f.sound("entity.vex.charge", x, 2, z, 2.5f, 0.5f);
            nextLash = t + pace(stage.option("lash-ticks"));
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now - struckAt < 10 || round >= rounds || now < open()) return;
        struckAt = now;
        int i = Integer.parseInt(id.substring(1));
        if (i == truth) {
            round++;
            if (round < rounds) deal(now);
        } else {
            strike(new Hit.Circle(by.pos.x, by.pos.z, 2.2f * stage.size(), 0, 2.4f), now, lead(), 5);
        }
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        for (int i = 0; i < count; i++) {
            float[] p = at(i, Math.max(t, roundFrom));
            if (succeeded()) {
                int since = t - succeededAt();
                f.bone(lanterns[i]).at(p[0], Math.max(0.5f, p[1] - since * since * 0.01f), p[2]).rotZ(since * 0.05);
                continue;
            }
            f.bone(lanterns[i]).at(p[0], p[1] * rise, p[2]).rotY(t * 0.03 + i).rotZ(0.12 * sin(t * 0.09 + i));
            f.prop("soul" + i, "mob:vex", p[0], p[1] - 1.5f + 0.9f * (1 - rise), p[2], t * 0.02f + i, 0.55f);
            if (t % 3 == 0) f.particle("SOUL_FIRE_FLAME", p[0], p[1] - 0.6f, p[2], 1, 0.12f);
            if (t >= open()) f.target("w" + i, p[0], p[1], p[2], 0.9f);
        }
        if (struckAt == t - 1 && !succeeded()) {
            boolean right = round > 0 && roundFrom == struckAt;
            f.sound(right ? "block.amethyst_block.chime" : "entity.vex.hurt", 0, 2, 0, 3f, right ? 0.8f : 0.6f);
        }
        if (roundFrom == t - 1 && t > stage.warn() + 2) f.notice("It has moved to another lantern!", 0x7FE8FF);
        if (t % 6 == 0) {
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * 2 * i / 12 + t * 0.01;
                float r = i % 2 == 0 ? 4.5f : 9.5f;
                f.particle("CAMPFIRE_COSY_SMOKE", sin(a) * r, 0.2f, cos(a) * r, 1, 1.4f);
                f.particle("CLOUD", sin(a) * r, 0.4f, cos(a) * r, 1, 1.6f);
            }
            f.particle("SOUL", 0, 0.5f, 0, 4, 5);
        }
        if (lashLine != null && t >= lashAt - 10 && t < lashAt + 10 && !succeeded()) {
            float shoot = t < lashAt ? -(lashAt - t) * 2.2f : 0;
            float cos = cos(lashLine[2]), sin = -sin(lashLine[2]);
            f.bone(lashBone).at(lashLine[0] + cos * shoot, 0, lashLine[1] + sin * shoot).rotY(lashLine[2])
                    .rotX(0.3 * sin(t * 1.1));
            if (t == lashAt) {
                f.sound("block.chain.break", lashLine[0], 1, lashLine[1], 3f, 0.6f);
                f.particle("SOUL_FIRE_FLAME", lashLine[0], 1, lashLine[1], 30, 1.5f);
            }
        } else {
            f.bone(lashBone).hide();
        }
        if (t % 50 == 0) f.sound("ambient.soul_sand_valley.mood", 0, 2, 0, 3f, 0.7f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        float[] p = at(truth, t);
        if (t < open()) return Coach.run(p[0] * 0.5f, p[2] * 0.5f, "Watch which one goes the other way")
                .lookingAt(p[0], p[2]);
        float[] soon = at(truth, t + 8);
        Coach go = Coach.run(soon[0] * 0.72f, soon[2] * 0.72f, "Strike the odd one").lookingAt(p[0], p[2]);
        return me.distanceXZ(p[0], p[2]) <= 3.6f ? go.striking("w" + truth) : go;
    }
}
