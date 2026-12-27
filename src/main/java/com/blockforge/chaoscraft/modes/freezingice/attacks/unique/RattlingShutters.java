package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Snowed into the cabin with a blizzard outside. A shutter rattles before it bangs open and the storm cuts
 * straight across the room: find the patch of floor no rattling window points at. Then thaw by the stove.
 */
public class RattlingShutters extends ZoneScript {
    private static final int WINDOWS = 12, HELD = 6;
    private static final float HALF = 6, LANE = 4;

    private int gusts, open, gap, notice;
    private boolean[][] rattling;
    private final Bone[] shutters = new Bone[WINDOWS * 2], winds = new Bone[WINDOWS];
    private Bone walls, stove, fire;
    private final Map<UUID, float[]> picked = new HashMap<>();

    @Override
    protected void build() {
        gusts = Math.round(stage.option("gusts"));
        open = Math.round(stage.option("windows"));
        gap = Math.max(46, Math.round(stage.option("gust-gap") / stage.speed()));
        notice = Math.max(30, Math.round(40 / stage.speed()));
        rattling = new boolean[gusts][];
        rail(Fence.box(0, 0, HALF, HALF));
        walls = bone();
        for (int side = 0; side < 4; side++) {
            double a = side * Math.PI / 2;
            float s = sin(a), c = cos(a);
            box(walls, "spruce_planks", s * (HALF + 0.35f), 0.4f, c * (HALF + 0.35f), HALF * 2 + 1, 0.8f, 0.3f).rotY(a);
            box(walls, "stripped_spruce_log", s * (HALF + 0.35f), 2.8f, c * (HALF + 0.35f), HALF * 2 + 1, 0.4f, 0.4f).rotY(a);
            for (int k = -3; k <= 3; k += 2) {
                float along = k * 2;
                box(walls, "spruce_log", s * (HALF + 0.35f) + c * along, 1.5f, c * (HALF + 0.35f) - s * along, 0.4f, 3, 0.4f);
            }
        }
        for (int i = 0; i < WINDOWS; i++) {
            for (int leaf = 0; leaf < 2; leaf++) {
                Bone shutter = shutters[i * 2 + leaf] = bone();
                float out = leaf == 0 ? 1 : -1;
                box(shutter, "dark_oak_planks", out * 0.6f, 0, 0, 1.2f, 1.7f, 0.14f);
                box(shutter, "iron_block", out * 0.6f, 0.5f, -0.09f, 1.0f, 0.12f, 0.05f);
                box(shutter, "iron_block", out * 0.6f, -0.5f, -0.09f, 1.0f, 0.12f, 0.05f);
            }
            Bone wind = winds[i] = bone();
            box(wind, "white_stained_glass", 0, 1.0f, 0, LANE - 0.6f, 0.08f, HALF * 2);
            for (int k = 0; k < 5; k++) {
                box(wind, "white_wool", (k - 2) * 0.55f, 0.4f + (k % 3) * 0.5f, (k - 2) * 2.1f, 0.16f, 0.16f, 1.7f);
            }
        }
        stove = bone();
        box(stove, "polished_blackstone", 0, 0.5f, 0, 1.1f, 1.0f, 1.1f);
        box(stove, "polished_blackstone", 0, 2.1f, 0, 0.35f, 2.2f, 0.35f);
        fire = bone();
        box(fire, "shroomlight", 0, 0, 0, 0.6f, 0.4f, 0.1f).glow(0xFF8800);
    }

    /** Windows come three to a wall. Which wall, then how far along it. */
    private static float[] window(int i) {
        double a = (i / 3) * Math.PI / 2;
        float along = (i % 3 - 1) * 4;
        float s = sin(a), c = cos(a);
        return new float[]{s * HALF + c * along, c * HALF - s * along, (float) a};
    }

    private int rattleAt(int i) {
        return stage.warn() + i * gap;
    }

    @Override
    public int duration() {
        return rattleAt(gusts - 1) + notice + 30;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private static int column(float x) {
        return x < -2 ? 0 : x > 2 ? 2 : 1;
    }

    /**
     * Picks which shutters rattle: one is always pointed at the coldest, and never so many ways at once
     * that no patch of floor is left.
     */
    private void rattle(int i) {
        Actor prey = ColdKit.coldest(stage);
        int px = column(prey.pos.x + prey.velocity.x * notice), pz = column(prey.pos.z + prey.velocity.z * notice);
        // The column and row left standing, always next door to theirs
        int freeX = px != 1 ? 1 : stage.random.nextBoolean() ? 0 : 2;
        int freeZ = pz != 1 ? 1 : stage.random.nextBoolean() ? 0 : 2;
        boolean[] chosen = new boolean[WINDOWS];
        List<Integer> could = new ArrayList<>(), must = new ArrayList<>();
        for (int k = 0; k < WINDOWS; k++) {
            float[] at = window(k);
            boolean upDown = k / 3 % 2 == 0;
            int line = column(upDown ? at[0] : at[1]);
            if (line == (upDown ? freeX : freeZ)) continue;
            if (line == (upDown ? px : pz)) must.add(k);
            could.add(k);
        }
        chosen[must.get(stage.random.nextInt(must.size()))] = true;
        for (int n = 1; n < open && !could.isEmpty(); ) {
            int k = could.remove(stage.random.nextInt(could.size()));
            if (chosen[k]) continue;
            chosen[k] = true;
            n++;
        }
        rattling[i] = chosen;
        replan();
    }

    /** Straight to the nearest floor no rattling window points at. */
    @Override
    public Coach coach(int t, Actor me) {
        int i = -1;
        for (int k = 0; k < gusts; k++) if (rattling[k] != null && t < rattleAt(k) + notice + HELD) i = k;
        if (i < 0) return Coach.NONE;
        boolean[] chosen = rattling[i];
        Spot clear = (x, z) -> {
            if (Math.abs(x) > HALF - 0.2f || Math.abs(z) > HALF - 0.2f) return false;
            for (int k = 0; k < WINDOWS; k++) {
                if (!chosen[k]) continue;
                float[] at = window(k);
                if (Math.abs(k / 3 % 2 == 0 ? x - at[0] : z - at[1]) < LANE / 2 + 0.4f) return false;
            }
            return true;
        };
        float[] to = picked.get(me.id);
        if (to == null || !clear.is(to[0], to[1])) {
            to = nearest(me, clear, 16);
            if (to != null) picked.put(me.id, to);
        }
        return to == null ? Coach.NONE : Coach.run(to[0], to[1], "Out of the wind");
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < gusts; i++) {
            if (rattling[i] == null) continue;
            int age = t - rattleAt(i) - notice;
            if (age < 0 || age >= HELD) continue;
            for (int k = 0; k < WINDOWS; k++) {
                if (!rattling[i][k]) continue;
                float[] at = window(k);
                float inX = -sin(at[2]) * HALF * 2, inZ = -cos(at[2]) * HALF * 2;
                zones.add(new Hit.Rect(at[0] + inX / 2, at[1] + inZ / 2, LANE / 2 - 0.02f, HALF, at[2], 0, 3));
            }
        }
        return zones;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < gusts; i++) if (t == rattleAt(i)) rattle(i);
        int i = -1;
        for (int k = 0; k < gusts; k++) if (rattling[k] != null) i = k;
        float rise = smooth(t / 18f);
        float down = -3 * (1 - rise);
        f.bone(walls).at(0, down, 0);
        f.bone(stove).at(HALF - 0.9f, down, HALF - 0.9f);
        f.bone(fire).at(HALF - 0.9f, 0.55f + down, HALF - 1.5f).scale(0.9f + 0.15f * sin(t * 0.8), 1, 1);
        if (t % 5 == 0) f.particle("SMOKE", HALF - 0.9f, 3.4f, HALF - 0.9f, 3, 0.15f);
        boolean gusting = false;
        for (int k = 0; k < WINDOWS; k++) {
            float[] at = window(k);
            boolean lit = i >= 0 && rattling[i][k];
            int age = i < 0 ? -1 : t - rattleAt(i);
            float swing = 0, shake = 0;
            if (lit && age < notice) shake = sin(age * 2.1 + k) * 0.18f * Math.min(1, age / 8f);
            else if (lit && age < notice + 16) swing = 1.9f * (1 - smooth((age - notice - 10) / 6f));
            float c = cos(at[2]), s = sin(at[2]);
            for (int leaf = 0; leaf < 2; leaf++) {
                float out = leaf == 0 ? 1 : -1;
                f.bone(shutters[k * 2 + leaf]).at(at[0] - c * out * 1.2f + s * 0.2f, 1.7f + down, at[1] + s * out * 1.2f + c * 0.2f)
                        .rotY(at[2] + out * (swing - Math.abs(shake)));
            }
            Frame.State wind = f.bone(winds[k]);
            if (lit && age >= notice && age < notice + HELD) {
                gusting = true;
                wind.at(at[0] - s * HALF, 0, at[1] - c * HALF).rotY(at[2]).scale(1, 1 + 0.1f * sin(t * 2), 1);
                frost(f, at[0] - s * HALF, 1.2f, at[1] - c * HALF, 16, 2.5f);
                f.particle("CLOUD", at[0] - s * 3, 1.0f, at[1] - c * 3, 5, 0.6f);
            } else wind.hide();
            if (lit && age < notice) {
                if (age % 4 == 0) {
                    f.particle("SNOWFLAKE", at[0] - s * 0.3f, 1.8f, at[1] - c * 0.3f, 6, 0.5f);
                    f.dust(0xFF5533, at[0], 3.3f, at[1], 6, 0.3f, 1.8f);
                }
                if (age % 8 == k % 4 * 2) f.sound("block.wooden_trapdoor.close", at[0], 1.7f, at[1], 2.5f, 0.6f);
            }
            if (lit && age == notice) f.sound("block.wooden_trapdoor.open", at[0], 1.7f, at[1], 4f, 0.5f);
        }
        if (i >= 0 && t == rattleAt(i) + notice) {
            f.sound("entity.breeze.wind_burst", 0, 2, 0, 5f, 0.5f);
        }
        if (!gusting && t % 16 == 0 && t > stage.warn()) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(HALF - 0.9f, HALF - 0.9f) <= 2.4f) ColdKit.warm(f, actor, 3);
            }
        }
        if (t == 2) f.notice("Listen for the rattling shutters", 0x9FE8FF);
    }
}
