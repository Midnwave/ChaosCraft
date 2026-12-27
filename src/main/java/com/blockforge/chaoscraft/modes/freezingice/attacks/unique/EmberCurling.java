package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Curling with fire in it. A hearth stands cold and the ember stone that would light it is out on the ice.
 * A punch sends the stone sliding straight away from whoever struck it, and it does not stop until it meets
 * a pillar or the boards: stop it on the pillar, then turn it into the hearth.
 */
public class EmberCurling extends FrostJob {
    private static final float RINK = 6.5f, PACE = 0.42f, BACK = 1.9f;

    private static final class Lay {
        float[] start, bank, goal, pillar, first, second;
    }

    private final List<Lay> lays = new ArrayList<>();
    private final List<float[]> drops = new ArrayList<>();
    private int stones, lit, home = -1;
    private float x, z, dx, dz;
    private boolean sliding;
    private Bone rink, stone, hearth, pillar, icicle;
    private Bone flame;

    @Override
    protected void make() {
        stones = Math.round(stage.option("stones"));
        for (int i = 0; i < stones; i++) {
            int turn = stage.random.nextInt(4);
            float mirror = stage.random.nextBoolean() ? 1 : -1;
            Lay lay = new Lay();
            lay.start = turned(-4 * mirror, -3.5f, turn);
            lay.bank = turned(3 * mirror, -3.5f, turn);
            lay.pillar = turned(4.5f * mirror, -3.5f, turn);
            lay.goal = turned(3 * mirror, 2.5f, turn);
            lay.first = turned(mirror, 0, turn);
            lay.second = turned(0, 1, turn);
            lays.add(lay);
        }
        x = lays.getFirst().start[0];
        z = lays.getFirst().start[1];

        rink = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(rink, "spruce_planks", side * (RINK + 0.8f), 0.18f, 0, 0.25f, 0.36f, RINK * 2 + 1.6f);
            box(rink, "spruce_planks", 0, 0.18f, side * (RINK + 0.8f), RINK * 2 + 1.6f, 0.36f, 0.25f);
            box(rink, "red_concrete", side * 2.2f, 0.03f, 0, 0.12f, 0.02f, RINK * 2);
        }
        stone = bone();
        disc(stone, "polished_andesite", 0.75f, 0.4f, 0.25f, 3);
        disc(stone, "polished_blackstone", 0.62f, 0.16f, 0.5f, 3);
        box(stone, "magma_block", 0, 0.66f, 0, 0.5f, 0.2f, 0.5f).glow(0xFF6600);
        beam(stone, "red_concrete", -0.35f, 0.75f, 0, -0.25f, 1.05f, 0, 0.14f);
        beam(stone, "red_concrete", -0.25f, 1.05f, 0, 0.35f, 1.05f, 0, 0.14f);
        hearth = bone();
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            box(hearth, "deepslate_bricks", sin(a) * 1.15f, 0.2f, cos(a) * 1.15f, 0.55f, 0.4f, 0.4f).rotY(a);
        }
        box(hearth, "soul_soil", 0, 0.03f, 0, 1.7f, 0.04f, 1.7f).rotY(Math.PI / 4);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.78;
            beam(hearth, "iron_block", sin(a) * 1.25f, 0, cos(a) * 1.25f, sin(a) * 0.8f, 2.0f, cos(a) * 0.8f, 0.14f);
        }
        flame = bone();
        ColdKit.flames(flame, 1.3f);
        pillar = bone();
        box(pillar, "packed_ice", 0, 0.7f, 0, 1.1f, 1.4f, 1.1f);
        box(pillar, "blue_ice", 0, 1.6f, 0, 0.8f, 0.5f, 0.8f).rotY(0.6);
        box(pillar, "snow_block", 0, 1.95f, 0, 0.9f, 0.2f, 0.9f).rotY(0.3);
        icicle = bone();
        icicle(icicle, 0, 2.8f, 0, 2.8f, 0.9f);
    }

    private static float[] turned(float x, float z, int quarters) {
        for (int i = 0; i < quarters; i++) {
            float old = x;
            x = z;
            z = -old;
        }
        return new float[]{x, z};
    }

    @Override
    protected int window() {
        return Math.round((110 + stones * 150) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Punch the ember stone: it slides until something stops it. Get it into the hearth";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private Lay lay() {
        return lays.get(Math.min(lit, stones - 1));
    }

    private boolean at(float[] spot) {
        return Math.hypot(x - spot[0], z - spot[1]) < 0.6;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (sliding || home >= 0 || lit >= stones) return;
        float wayX = x - by.pos.x, wayZ = z - by.pos.z;
        if (Math.abs(wayX) > Math.abs(wayZ)) {
            dx = Math.signum(wayX);
            dz = 0;
        } else {
            dx = 0;
            dz = Math.signum(wayZ);
        }
        sliding = true;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] drop : drops) {
            if (t >= drop[2] && t < drop[2] + 3) zones.add(new Hit.Circle(drop[0], drop[1], 1.2f, 0, 3));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int gap = Math.round(stage.option("icicle-gap") / stage.speed());
        if (t >= stage.warn() && (t - stage.warn()) % Math.max(24, gap) == 0) {
            Actor prey = ColdKit.coldest(stage);
            drops.add(new float[]{prey.pos.x, prey.pos.z, t + 34});
            replan();
        }
        Lay lay = lay();
        if (home >= 0 && t >= home) {
            home = -1;
            x = lay.start[0];
            z = lay.start[1];
            f.sound("block.snow.place", x, 0.5f, z, 3f, 0.8f);
            f.particle("SNOWFLAKE", x, 0.6f, z, 20, 0.5f);
        }
        if (sliding) slide(t, f, lay);
        else if (home < 0) f.target("stone", x, 0.7f, z, 0.8f);
    }

    private void slide(int t, Frame f, Lay lay) {
        float pace = PACE * stage.speed();
        float nx = x + dx * pace, nz = z + dz * pace;
        boolean stopped = false;
        if (Math.hypot(nx - lay.pillar[0], nz - lay.pillar[1]) < 1.5) {
            nx = lay.pillar[0] - dx * 1.5f;
            nz = lay.pillar[1] - dz * 1.5f;
            stopped = true;
        } else if (Math.abs(nx) > RINK || Math.abs(nz) > RINK) {
            nx = clamp(nx, -RINK, RINK);
            nz = clamp(nz, -RINK, RINK);
            stopped = true;
        }
        x = nx;
        z = nz;
        if (t % 2 == 0) {
            f.particle("FLAME", x - dx * 0.6f, 0.3f, z - dz * 0.6f, 4, 0.1f);
            f.sound("block.grindstone.use", x, 0.3f, z, 0.6f, 1.6f);
        }
        if (fromLine(lay.goal[0], lay.goal[1], x - dx * pace, z - dz * pace, x, z) < 0.8f) {
            sliding = false;
            lit++;
            f.sound("item.firecharge.use", x, 1, z, 4f, 0.7f);
            f.particle("LAVA", x, 1, z, 30, 0.6f);
            for (Actor actor : stage.actors) ColdKit.warm(f, actor, 15);
            if (lit < stones) {
                x = lays.get(lit).start[0];
                z = lays.get(lit).start[1];
            } else {
                x = lay.goal[0];
                z = lay.goal[1];
            }
            return;
        }
        if (stopped) {
            sliding = false;
            f.sound("block.glass.break", x, 0.5f, z, 2f, 0.9f);
            f.particle("ITEM_SNOWBALL", x, 0.5f, z, 14, 0.4f);
            // Anywhere but the pillar is a dead end, so the stone thaws back to where it began
            if (!at(lay.bank)) home = t + 24;
        }
    }

    @Override
    protected boolean done() {
        return lit >= stones;
    }

    @Override
    protected void pose(int t, Frame f) {
        Lay lay = lay();
        float rise = smooth(t / 16f);
        f.bone(rink).at(0, -0.6f * (1 - rise), 0);
        f.bone(pillar).at(lay.pillar[0], -2.2f * (1 - rise), lay.pillar[1]);
        f.bone(hearth).at(lay.goal[0], -2.2f * (1 - rise), lay.goal[1]);
        Frame.State puck = f.bone(stone).at(x, -1.2f * (1 - rise), z);
        if (sliding) puck.rotY(t * 0.6);
        // The hearth burns higher with every ember brought home
        ColdKit.burn(f, t, flame, lay.goal[0], 0, lay.goal[1], lit == 0 ? 0 : 0.6f + 0.35f * lit);
        if (t % 8 == 0 && !succeeded()) {
            f.dust(0xFF9933, lay.goal[0], 2.4f, lay.goal[1], 6, 0.3f, 1.4f);
            if (!sliding && home < 0) {
                // Where the next punch from where you stand would send it
                Actor me = stage.target;
                float wayX = x - me.pos.x, wayZ = z - me.pos.z;
                boolean alongX = Math.abs(wayX) > Math.abs(wayZ);
                for (int i = 1; i <= 5; i++) {
                    float step = 0.8f + i * 0.7f;
                    f.dust(0xFFCC55, x + (alongX ? Math.signum(wayX) * step : 0), 0.25f,
                            z + (alongX ? 0 : Math.signum(wayZ) * step), 1, 0, 1.2f);
                }
            }
        }
        float[] drop = drops.isEmpty() ? null : drops.getLast();
        int left = drop == null ? 99 : (int) drop[2] - t;
        if (drop == null || left < -5 || succeeded()) f.bone(icicle).hide();
        else {
            float u = clamp01(left / 34f);
            f.bone(icicle).at(drop[0], 9 * u * u, drop[1]);
            if (left == 0) shatter(f, drop[0], 0.4f, drop[1]);
        }
    }

    /** Where to stand so that a punch sends it the way it should go, or null while there is nothing to do. */
    private float[] behind() {
        if (sliding || home >= 0 || lit >= stones) return null;
        Lay lay = lay();
        float[] way = at(lay.start) ? lay.first : at(lay.bank) ? lay.second : null;
        return way == null ? null : new float[]{x - way[0] * BACK, z - way[1] * BACK};
    }

    @Override
    protected Coach wish(int t, Actor me) {
        float[] spot = behind();
        if (spot == null) return Coach.NONE;
        Coach coach = Coach.run(spot[0], spot[1], "Line up behind the stone").lookingAt(x, z);
        return me.distanceXZ(spot[0], spot[1]) < 0.6f ? coach.striking("stone").saying("Punch it!") : coach;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        float[] spot = behind();
        // Never punch from the wrong side while stepping out of the way of something
        if (coach.strike() != null && (spot == null || me.distanceXZ(spot[0], spot[1]) >= 0.6f)) {
            return new Coach(coach.x(), coach.z(), coach.jump(), coach.sneak(), coach.sprint(), coach.tip(),
                    coach.look(), null);
        }
        return coach;
    }
}
