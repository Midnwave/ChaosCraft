package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * Fireball practice. Three blaze coaches take turns lobbing fire charges: stand where it is headed and
 * punch it back, hopping the lines of flame that sweep the field.
 */
class FireballPractice extends ToyJob {
    private static final float YARD = 14f;
    private static final float FAR = 11.5f;

    private Bone field;
    private Bone[] podiums, walls;
    private final float[][] posts = new float[3][];
    private Tasks.Volley shot;
    private final float[] spot = new float[2];
    private int returns, scored, flight, gap, thrower, scoredAt = -100, missedAt = -100;
    private float[] missed;
    private final List<float[]> sweeps = new ArrayList<>();

    @Override
    protected void make() {
        returns = Math.round(stage.option("returns"));
        flight = beat(stage.option("flight-ticks"), 30);
        gap = beat(stage.option("wall-gap"), 36);
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians((i - 1) * 55);
            posts[i] = new float[]{sin(a) * FAR, cos(a) * FAR};
        }
        thrower = stage.random.nextInt(3);
        spot[0] = stage.random.nextBoolean() ? 3 : -3;
        spot[1] = 1;
        next(stage.warn() + 6);

        field = bone();
        Toy.ring(field, "white_concrete", 0, 0.04f, 0, 6.5f, 36, 0.2f, 0.05f);
        podiums = new Bone[3];
        for (int i = 0; i < 3; i++) {
            podiums[i] = bone();
            Toy.round(podiums[i], "red_nether_bricks", 0, 0, 0, 1.1f, 0.6f);
            Toy.round(podiums[i], "polished_blackstone", 0, 0.6f, 0, 0.8f, 0.7f);
            Toy.round(podiums[i], "gold_block", 0, 1.3f, 0, 0.95f, 0.18f);
            podiums[i].add(Toy.box("stripped_dark_oak_log", 1.5f, 1.6f, 0, 0.15f, 3.2f, 0.15f));
            podiums[i].add(Toy.box(i == 0 ? "red_wool" : i == 1 ? "yellow_wool" : "orange_wool", 1.95f, 2.85f, 0, 0.8f, 0.55f, 0.08f));
        }
        walls = new Bone[3];
        for (int i = 0; i < walls.length; i++) {
            walls[i] = bone();
            for (int k = -6; k <= 6; k++) {
                walls[i].add(Toy.box("fire", 0, 0.28f, k * 2.0f, 0.7f, 0.56f, 1.6f));
                if (k % 2 == 0) walls[i].add(Toy.box("magma_block", 0, 0.05f, k * 2.0f, 0.45f, 0.1f, 3.6f));
            }
        }
    }

    private void next(int first) {
        float[] p = posts[thrower];
        shot = new Tasks.Volley(p[0] * 0.9f, 2.4f, p[1] * 0.9f, spot[0], spot[1], first, flight, 0);
    }

    private void change() {
        thrower = (thrower + 1 + stage.random.nextInt(2)) % 3;
        for (int attempt = 0; attempt < 30; attempt++) {
            float x = stage.random.nextFloat() * 10 - 5;
            float z = stage.random.nextFloat() * 8 - 4;
            if (Math.hypot(x - spot[0], z - spot[1]) < 3) continue;
            spot[0] = x;
            spot[1] = z;
            return;
        }
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        return Math.round(returns * (stage.option("flight-ticks") + 55)) + 140;
    }

    @Override
    protected String task() {
        return "Punch the fireballs back";
    }

    @Override
    protected void work(int t, Frame f) {
        if (shot.update(f, t)) {
            missed = new float[]{spot[0], spot[1]};
            missedAt = t;
            change();
            next(t + beat(22, 16));
        }
        if (shot.returned() > 0) {
            scored++;
            scoredAt = t;
            change();
            next(t + beat(16, 12));
        }
        if (t >= stage.warn() + 20 && (t - stage.warn() - 20) % gap == 0) {
            sweeps.add(new float[]{t + 24, stage.random.nextBoolean() ? 1 : -1});
        }
    }

    private float wallSpeed() {
        return Math.max(0.24f, 0.27f * stage.speed());
    }

    private float wallAt(float[] sweep, int t) {
        return sweep[1] * (13 - (t - sweep[0]) * wallSpeed());
    }

    private boolean sweeping(float[] sweep, int t) {
        return t >= sweep[0] && wallAt(sweep, t) * sweep[1] > -13;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] sweep : sweeps) {
            if (!sweeping(sweep, t)) continue;
            float x = wallAt(sweep, t);
            hits.add(new Hit.Lane(x, -13, x, 13, 0.5f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals(Tasks.Volley.ID)) shot.strike(now);
    }

    @Override
    protected boolean done() {
        return scored >= returns;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(field).at(0, -down * 0.2f, 0);
        boolean live = !succeeded() && t < deadline();
        for (int i = 0; i < 3; i++) {
            float x = posts[i][0];
            float z = posts[i][1];
            float yaw = (float) Math.atan2(-x, -z);
            boolean winding = live && i == thrower && !shot.returning() && t < stage.warn() + 6;
            boolean struck = t - scoredAt < 14 && live;
            f.bone(podiums[i]).at(x, -down, z).rotY(yaw);
            float bob = sin(t * 0.12 + i * 2) * 0.15f + (i == thrower && live ? 0.35f : 0);
            float fall = succeeded() ? -smooth((t - succeededAt()) / 16f) * 0.4f : 0;
            f.prop("blaze" + i, "mob:blaze", x, 1.5f + bob + fall - down, z, (float) Math.toDegrees(-yaw), 1.3f);
            if (live && i == thrower && t % 3 == 0) f.particle("FLAME", x, 2.6f, z, winding ? 8 : 3, 0.5f);
            if (struck && t % 4 == 0) f.particle("LARGE_SMOKE", x, 2.4f, z, 1, 0.3f);
        }
        if (live && shot.flying(t)) {
            float[] at = shot.at(t);
            float y = at[1] + (shot.returning() ? 0 : sin(t * 0.2) * 0.1f);
            f.prop("fireball", "item:fire_charge", at[0], y, at[2], t * 35, 2.2f);
            f.particle(shot.returning() ? "END_ROD" : "FLAME", at[0], y + 0.2f, at[2], 3, 0.15f);
        }
        if (live && !shot.returning()) {
            if (t % 4 == 0) f.warn(new Hit.Circle(spot[0], spot[1], 1.4f, 0, 2), 0xFFE040);
            if (t % 6 == 0) f.dust(0xFF9020, spot[0], 0.2f, spot[1], 5, 0.5f, 1.4f);
            if (t >= stage.warn() && shot.flying(t) && !shot.flying(t - 1)) {
                f.sound("entity.blaze.shoot", posts[thrower][0], 2, posts[thrower][1], 3f, 1.1f);
            }
        }
        if (missed != null && t - missedAt <= 2) {
            f.hit(new Hit.Circle(missed[0], missed[1], 1.4f, 0, 2));
            if (t == missedAt) {
                f.sound("entity.generic.explode", missed[0], 0.5f, missed[1], 1.5f, 1.4f);
                f.particle("FLAME", missed[0], 0.6f, missed[1], 40, 1f);
                f.particle("LAVA", missed[0], 0.3f, missed[1], 12, 0.6f);
            }
        }
        if (t == scoredAt) {
            f.sound("entity.blaze.hurt", 0, 3, FAR, 3f, 1.3f);
            f.sound("block.note_block.bell", 0, 3, 0, 3f, 0.9f + scored * 0.12f);
            f.notice(scored >= returns ? "Coaches beaten!" : "Returns left: " + (returns - scored), 0x80FF80);
            if (succeeded()) Toy.confetti(f, 0, 3.5f, 5, 25);
        }
        int shown = 0;
        for (int i = Math.max(0, sweeps.size() - walls.length); i < sweeps.size(); i++) {
            float[] sweep = sweeps.get(i);
            Bone wall = walls[i % walls.length];
            shown++;
            if (!live || !(sweeping(sweep, t) || t < sweep[0])) {
                f.bone(wall).hide();
                continue;
            }
            float x = t < sweep[0] ? sweep[1] * 13 : wallAt(sweep, t);
            float grow = t < sweep[0] ? clamp01(1 - (sweep[0] - t) / 24f) : 1;
            f.bone(wall).at(x, 0, 0).scale(1, grow, 1);
            if (t < sweep[0] && t % 4 == 0) f.warn(new Hit.Lane(x, -13, x, 13, 0.9f, 0, 0.55f), 0xFF5020);
            if (t == (int) sweep[0]) f.sound("item.firecharge.use", x, 0.5f, 0, 3f, 0.6f);
            if (t % 3 == 0) {
                for (int k = -4; k <= 4; k += 2) f.particle("SMALL_FLAME", x, 0.4f, k * 2.5f, 2, 0.4f);
            }
        }
        for (int i = shown; i < walls.length; i++) f.bone(walls[i]).hide();
    }

    @Override
    protected Coach goal(int t, Actor me) {
        Coach go = shot.coach(me, t, "Stand on the mark and punch it back");
        return me.distanceXZ(spot[0], spot[1]) < 0.3f ? new Coach(null, null, false, false, false, go.tip(), go.look(),
                go.strike()) : go;
    }
}
