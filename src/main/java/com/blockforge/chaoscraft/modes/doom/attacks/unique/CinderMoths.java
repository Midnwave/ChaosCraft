package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Moths the size of dogs, drawn to the heat of your brands: the more you carry, the more come. One
 * folds its wings and dives down a line at you, then lies stunned. Punch it while it is down.
 */
class CinderMoths extends DoomJob {
    private static final float ORBIT = 6;
    private static final int LEAD = 26;

    private Bone lamp;
    private Bone[] bodies, lefts, rights;
    private int moths, hits, turn;
    private final Tasks.WeakPoints points = new Tasks.WeakPoints();
    /** Per moth: when its dive was chosen (-1 none), and the line it takes. */
    private int[] chosen;
    private float[][] dive;
    private float[][] pos;
    private float spin;

    @Override
    protected void make() {
        Actor hot = Brands.hottest(stage);
        moths = Math.min(5, Math.round(stage.option("moths")) + Math.min(2, stage.stacks(hot)));
        hits = Math.round(stage.option("hits"));
        spin = stage.random.nextFloat() * TAU;
        chosen = new int[moths];
        dive = new float[moths][4];
        pos = new float[moths][3];
        lamp = bone();
        lamp.add(block("polished_blackstone", 0, 2.2f, 8.5f, 0.45f, 4.4f, 0.45f));
        lamp.add(block("shroomlight", 0, 4.9f, 8.5f, 1.1f, 1.1f, 1.1f).glow(0xFF8822));
        for (float x : new float[]{-0.62f, 0.62f}) lamp.add(block("iron_bars", x, 4.9f, 8.5f, 0.14f, 1.4f, 1.3f));
        lamp.add(block("polished_blackstone", 0, 5.65f, 8.5f, 1.4f, 0.3f, 1.4f));
        bodies = new Bone[moths];
        lefts = new Bone[moths];
        rights = new Bone[moths];
        for (int i = 0; i < moths; i++) {
            chosen[i] = -1;
            points.add("moth" + i, 0, 0.6f, 0, 0.9f, hits);
            bodies[i] = bone();
            bodies[i].add(block("black_wool", 0, 0, -0.2f, 0.4f, 0.4f, 0.9f));
            bodies[i].add(block("orange_terracotta", 0, 0.05f, 0.35f, 0.45f, 0.45f, 0.4f));
            for (float s : new float[]{-1, 1}) {
                bodies[i].add(block("shroomlight", s * 0.14f, 0.12f, 0.57f, 0.16f, 0.16f, 0.08f).glow(0xFF5500));
                bodies[i].add(block("end_rod[facing=up]", s * 0.16f, 0.45f, 0.55f, 0.1f, 0.5f, 0.1f).rotZ(-s * 0.5));
            }
            lefts[i] = wing(-1);
            rights[i] = wing(1);
        }
    }

    private Bone wing(float s) {
        Bone wing = bone();
        wing.add(block("orange_stained_glass", s * 0.75f, 0, 0.15f, 1.2f, 0.06f, 0.75f).rotY(s * 0.25));
        wing.add(block("red_stained_glass", s * 0.65f, 0, -0.45f, 0.9f, 0.05f, 0.6f).rotY(-s * 0.3));
        wing.add(block("black_stained_glass", s * 1.3f, 0.01f, 0.3f, 0.35f, 0.07f, 0.45f));
        return wing;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return moths * hits * diveEvery() * 2 + 200;
    }

    @Override
    protected String task() {
        return "Punch each moth after it dives!";
    }

    private int diveEvery() {
        return Math.max(34, Math.round(stage.option("dive-every")));
    }

    private int every() {
        return Math.max(32, ticks(stage.option("dive-every")));
    }

    private int rest() {
        return Math.max(34, ticks(stage.option("rest-ticks")));
    }

    private float wide() {
        return Brands.limit(1.3f * stage.size(), 1.0f, 2.0f);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> list = new ArrayList<>();
        for (int i = 0; i < moths; i++) {
            if (chosen[i] < 0 || points.broken("moth" + i)) continue;
            int since = t - chosen[i] - LEAD;
            if (since >= 0 && since < 6) {
                float[] d = dive[i];
                list.add(new Hit.Lane(d[0], d[1], d[2], d[3], wide(), 0, 2.2f));
            }
        }
        return list;
    }

    /** Whether a moth is lying stunned where its dive ended. */
    private boolean down(int i, int t) {
        if (chosen[i] < 0) return false;
        int since = t - chosen[i] - LEAD - 8;
        return since >= 0 && since < rest();
    }

    private float[] orbit(int i, int t) {
        double a = spin + TAU * i / moths + t * 0.025;
        return new float[]{sin(a) * ORBIT, 3.2f + sin(t * 0.09 + i * 2) * 0.5f, cos(a) * ORBIT};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % every() == 0 && t < deadline() - LEAD - 10) {
            for (int tries = 0; tries < moths; tries++) {
                int i = turn++ % moths;
                if (points.broken("moth" + i)) continue;
                // Still out on its last dive
                if (chosen[i] >= 0 && t < chosen[i] + LEAD + 8 + rest() + 12) continue;
                float[] from = orbit(i, t);
                float[] aim = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 8);
                float dx = aim[0] - from[0], dz = aim[1] - from[2];
                float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
                float[] end = within(aim[0] + dx / length * 2.2f, aim[1] + dz / length * 2.2f, 0, 0, 8.5f);
                dive[i] = new float[]{from[0], from[2], end[0], end[1]};
                chosen[i] = t;
                f.sound("entity.phantom.swoop", from[0], from[1], from[2], 3f, 1.3f);
                break;
            }
        }
        for (int i = 0; i < moths; i++) points.move("moth" + i, pos[i][0], pos[i][1], pos[i][2]);
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int i = 0; i < moths; i++) {
            if (id.equals("moth" + i) && down(i, now)) points.strike(id, now);
        }
    }

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        for (Actor actor : stage.actors) stage.release(actor);
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(lamp).at(0, -6 * (1 - rise), 0);
        for (int i = 0; i < moths; i++) {
            boolean dead = points.broken("moth" + i);
            float[] home = orbit(i, t);
            float x = home[0], y = home[1], z = home[2];
            float yaw = angle(home[0], home[2]) + PI / 2;
            float flap = sin(t * 0.9 + i) * 0.8f;
            if (chosen[i] >= 0) {
                float[] d = dive[i];
                int since = t - chosen[i];
                float heading = angle(d[2] - d[0], d[3] - d[1]);
                float[] from = orbit(i, chosen[i]);
                if (since < LEAD) {
                    // Hangs where it chose, shivering, before it drops
                    float u = smooth(since / (float) LEAD);
                    x = from[0] + sin(t * 2.6) * 0.12f;
                    y = from[1] + u * 0.8f;
                    z = from[2];
                    yaw = heading;
                    flap = sin(t * 2.2) * 0.3f;
                } else if (since < LEAD + 8) {
                    float u = clamp01((since - LEAD) / 7f);
                    x = lerp(d[0], d[2], u);
                    z = lerp(d[1], d[3], u);
                    y = lerp(from[1], 0.6f, Math.min(1, u * 2));
                    yaw = heading;
                    flap = -1.1f;
                    f.particle("FLAME", x, y, z, 6, 0.3f);
                } else if (since < LEAD + 8 + rest()) {
                    x = d[2];
                    z = d[3];
                    y = 0.6f;
                    yaw = heading;
                    flap = sin(t * 0.25) * 0.12f - 0.15f;
                    if (!dead && t % 4 == 0) {
                        halo(f, 0xFFFF66, x, z, 0.9f, 1.4f, 8);
                        f.particle("SMOKE", x, 0.9f, z, 3, 0.3f);
                    }
                } else {
                    float u = smooth((since - LEAD - 8 - rest()) / 12f);
                    x = lerp(d[2], home[0], u);
                    y = lerp(0.6f, home[1], u);
                    z = lerp(d[3], home[2], u);
                }
            }
            pos[i] = new float[]{x, y, z};
            Frame.State body = f.bone(bodies[i]).at(x, y - 6 * (1 - rise), z).rotY(yaw);
            Frame.State left = f.bone(lefts[i]).at(x, y - 6 * (1 - rise), z).rotY(yaw).rotZ(-flap);
            Frame.State right = f.bone(rights[i]).at(x, y - 6 * (1 - rise), z).rotY(yaw).rotZ(flap);
            if (dead || succeeded()) {
                body.hide();
                left.hide();
                right.hide();
                continue;
            }
            if (down(i, t)) f.target("moth" + i, x, y, z, 0.9f);
            if (t % 6 == i) f.particle("SMALL_FLAME", x, y, z, 2, 0.5f);
        }
        for (Hit hit : hazard(t + 14)) {
            if (hit instanceof Hit.Lane lane && t % 4 == 0 && !succeeded()) f.warn(lane, Brands.HOT);
        }
        if (t % 30 == 0 && !succeeded()) f.sound("entity.bee.loop_aggressive", 0, 3, 0, 1.5f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        for (int i = 0; i < moths; i++) {
            if (!points.broken("moth" + i) && down(i, t) && down(i, t + 8)) {
                return points.coach(me, "moth" + i, "Punch the fallen moth");
            }
        }
        return Coach.NONE;
    }
}
