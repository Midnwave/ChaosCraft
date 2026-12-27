package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Ghasts circle the arena throwing fire. A ghast shrugs off its own, so punch each fireball while
 * looking at a different ghast and it flies that way. Their scalding tears fall the whole time.
 */
public class GhastGunnery extends DoomJob {
    private static final float RIM = 12;
    private static final float HIGH = 4.5f;

    private final List<float[]> tears = new ArrayList<>();
    private Bone[] braziers;
    private float[][] home;
    private int[] downed;
    private int count, shooter, launched, struck = -1, victim = -1, missed = -100, back;
    private float spotX, spotZ, hitX, hitY, hitZ, endX, endZ;
    private int aim = -1, aimFor = -1;

    @Override
    protected void make() {
        count = Math.round(stage.option("ghasts"));
        home = new float[count][];
        downed = new int[count];
        java.util.Arrays.fill(downed, -1);
        float turn = stage.random.nextFloat() * TAU;
        braziers = new Bone[count];
        for (int i = 0; i < count; i++) {
            home[i] = around(i, count, RIM, turn);
            braziers[i] = bone();
            braziers[i].add(block("polished_blackstone_wall", home[i][0], 0.7f, home[i][1], 0.8f, 1.4f, 0.8f));
            braziers[i].add(block("soul_soil", home[i][0], 1.55f, home[i][1], 1.4f, 0.3f, 1.4f));
        }
        shooter = stage.random.nextInt(count);
        launched = stage.warn();
        pick(0, 0);
    }

    private void pick(float fromX, float fromZ) {
        for (int i = 0; i < 40; i++) {
            double a = stage.random.nextDouble() * TAU;
            float r = stage.random.nextFloat() * 5.5f;
            spotX = sin(a) * r;
            spotZ = cos(a) * r;
            float far = (float) Math.hypot(spotX - fromX, spotZ - fromZ);
            if (far >= 3.5f && far <= 6) return;
        }
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    /** A missed fireball bursts where it lands. */
    private float burst() {
        return Math.min(2, 1.7f * stage.size());
    }

    private int flight() {
        // Long enough to get behind the landing place even at the fastest settings
        return Math.max(40, ticks(stage.option("flight-ticks")));
    }

    @Override
    protected int window() {
        // A fireball never flies faster than 40 ticks, so fast settings must still leave time for that
        return 150 + count * (Math.max(64, Math.round(stage.option("flight-ticks"))) * 2 + 60);
    }

    @Override
    protected String task() {
        return "Hit one ghast's fire into another!";
    }

    private int alive() {
        int alive = 0;
        for (int hit : downed) if (hit < 0) alive++;
        return alive;
    }

    private float[] ghast(int i, int t) {
        return new float[]{home[i][0] + sin(t * 0.04 + i * 2) * 0.8f, HIGH + sin(t * 0.07 + i) * 0.5f,
                home[i][1] + cos(t * 0.04 + i * 2) * 0.8f};
    }

    private float[] shot(int t) {
        if (struck >= 0) {
            float u = clamp01((t - struck) / (float) back);
            float toY = victim < 0 ? 0.5f : HIGH + 1;
            return new float[]{lerp(hitX, endX, u), lerp(hitY, toY, u), lerp(hitZ, endZ, u)};
        }
        float u = clamp01((t - launched) / (float) flight());
        float[] from = ghast(shooter, launched);
        return new float[]{lerp(from[0], spotX, u), lerp(from[1] + 0.5f, 1.3f, u) + 5 * u * (1 - u),
                lerp(from[2], spotZ, u)};
    }

    private boolean reachable(int t) {
        return struck < 0 && t >= launched + flight() - 14 && t < launched + flight();
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] tear : tears) {
            int land = (int) tear[2] + 30;
            if (t >= land && t < land + 3) hits.add(new Hit.Circle(tear[0], tear[1], 1.3f * stage.size(), 0, 2.5f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        int every = ticks(stage.option("tears-every"));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t < deadline() - 30) {
            float[] at = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 12);
            tears.add(new float[]{at[0], at[1], t});
        }
        if (struck >= 0) {
            if (t < struck + back) return;
            if (victim >= 0 && downed[victim] < 0) {
                downed[victim] = t;
                f.sound("entity.ghast.death", endX, HIGH, endZ, 4f, 0.9f);
                f.particle("EXPLOSION_EMITTER", endX, HIGH, endZ, 2, 0.8f);
            } else {
                f.particle("POOF", endX, 1, endZ, 20, 0.6f);
            }
            struck = -1;
            reload(t);
        } else if (t == launched + flight()) {
            missed = t;
            f.sound("entity.generic.explode", spotX, 1, spotZ, 3f, 0.7f);
            f.particle("EXPLOSION", spotX, 0.8f, spotZ, 6, 1.4f);
            f.particle("LAVA", spotX, 0.6f, spotZ, 18, 1.2f);
            reload(t);
        } else if (t == launched - 1 && t > stage.warn()) {
            pick(stage.target.pos.x, stage.target.pos.z);
        }
    }

    /** The next ghast that can still throw. */
    private void reload(int t) {
        launched = t + 18;
        for (int k = 1; k <= count; k++) {
            int next = (shooter + k) % count;
            if (downed[next] < 0) {
                shooter = next;
                return;
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!reachable(now)) return;
        float[] at = shot(now);
        hitX = at[0];
        hitY = at[1];
        hitZ = at[2];
        struck = now;
        victim = -1;
        float slack = (float) Math.toRadians(stage.option("aim-slack"));
        float looking = angle(by.facing.x, by.facing.z);
        for (int i = 0; i < count; i++) {
            if (downed[i] >= 0 || i == shooter && alive() > 1) continue;
            float[] g = ghast(i, now + 16);
            float off = Math.abs(wrap(angle(g[0] - by.pos.x, g[2] - by.pos.z) - looking));
            if (off <= slack) {
                slack = off;
                victim = i;
            }
        }
        back = ticks(16);
        if (victim >= 0) {
            float[] g = ghast(victim, now + back);
            endX = g[0];
            endZ = g[2];
        } else {
            endX = hitX + by.facing.x * 10;
            endZ = hitZ + by.facing.z * 10;
        }
    }

    @Override
    protected boolean done() {
        return alive() == 0;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 30f);
        for (int i = 0; i < count; i++) {
            f.bone(braziers[i]).at(0, -2 * (1 - rise), 0);
            if (t % 4 == 0) f.particle("SOUL_FIRE_FLAME", home[i][0], 1.9f, home[i][1], 4, 0.35f);
            float[] g = ghast(i, t);
            float fall = downed[i] < 0 ? 0 : (t - downed[i]) * 0.3f;
            if (fall > HIGH) continue;
            f.prop("ghast" + i, "mob:ghast", g[0], g[1] + 12 * (1 - rise) - fall, g[2], angle(-g[0], -g[2]), 0.6f);
            if (!succeeded() && t % 5 == 0 && alive() > 1 && i == shooter) {
                halo(f, 0xFF3311, g[0], g[2], 1.8f, g[1] + 1.2f, 16);
            }
        }
        if (t == 0) f.sound("entity.ghast.ambient", 0, 5, 8, 4f, 0.6f);
        if (t % 50 == 25 && !succeeded()) f.sound("entity.ghast.hurt", home[0][0], 5, home[0][1], 3f, 0.5f);
        if (t % 3 == 0) f.particle("ASH", 0, 5, 0, 30, 7);
        if (succeeded() || t >= deadline()) return;
        for (int i = 0; i < tears.size(); i++) {
            float[] tear = tears.get(i);
            int since = t - (int) tear[2];
            if (since < 0 || since > 30) continue;
            float y = 9 - 8.6f * since / 30f;
            if (since < 30) f.prop("tear" + i % 8, "item:ghast_tear", tear[0], y, tear[1], t * 0.3f, 1.6f);
            if (since % 3 == 0) f.particle("FALLING_WATER", tear[0], y, tear[1], 3, 0.2f);
            if (since == 30) {
                f.particle("SPLASH", tear[0], 0.3f, tear[1], 40, 1f);
                f.particle("CLOUD", tear[0], 0.4f, tear[1], 8, 0.5f);
                f.sound("block.fire.extinguish", tear[0], 1, tear[1], 2f, 0.7f);
            }
        }
        if (t == launched) f.sound("entity.ghast.shoot", home[shooter][0], 5, home[shooter][1], 4f, 0.8f);
        if (t >= launched || struck >= 0) {
            float[] at = shot(t);
            f.prop("shot", "item:fire_charge", at[0], at[1], at[2], 0, 2.2f);
            f.particle("FLAME", at[0], at[1], at[2], 6, 0.3f);
            if (reachable(t)) {
                f.target("shot", at[0], at[1], at[2], 0.9f);
                halo(f, 0x55FFFF, at[0], at[2], 0.9f, at[1], 10);
            }
            if (struck < 0 && t < launched + flight()) {
                if (t % 4 == 0) f.warn(new Hit.Circle(spotX, spotZ, burst(), 0, 2.5f), 0xFF8800);
                if (t == launched + flight() - 14) f.sound("block.note_block.bell", spotX, 1, spotZ, 2f, 1.5f);
            }
        }
        if (missed == t - 1 || missed == t - 2) f.hit(new Hit.Circle(spotX, spotZ, burst(), 0, 2.5f));
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (struck >= 0 || t < launched) return Coach.go(me.pos.x, me.pos.z, "Get ready");
        // Picked once for each fireball, so there is no dithering between two ghasts
        if (aimFor != launched) {
            aimFor = launched;
            aim = -1;
            float nearest = Float.MAX_VALUE;
            for (int i = 0; i < count; i++) {
                if (downed[i] >= 0 || i == shooter && alive() > 1) continue;
                float far = me.distanceXZ(home[i][0], home[i][1]);
                if (far < nearest) {
                    nearest = far;
                    aim = i;
                }
            }
        }
        if (aim < 0) return Coach.NONE;
        float[] g = ghast(aim, t + 16);
        // Just outside where it would burst, within arm's reach of it on the way down
        float dx = me.pos.x - spotX, dz = me.pos.z - spotZ;
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.1f) {
            dz = -1;
            length = 1;
        }
        Coach go = Coach.run(spotX + dx / length * 2.6f, spotZ + dz / length * 2.6f, "Look at the other ghast")
                .lookingAt(g[0], g[2]);
        float[] at = shot(t);
        return reachable(t) && me.distanceXZ(at[0], at[2]) <= 4.1f ? go.striking("shot") : go;
    }
}
