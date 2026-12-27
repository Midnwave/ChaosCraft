package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The floor is a bed of coals: stop moving and your feet burn. Two wet stones give a rest, until you
 * have steamed them dry, and coal barrels keep rolling through the spot you are on.
 */
class HotCoals extends DoomFree {
    private static final float YARD = 9;
    private static final float STONE = 1.2f;

    private Bone coals;
    private Bone[] stones, barrels;
    private float[][] stone;
    private float[] left;
    private int[] moved;
    private int released, budget;
    private final List<float[]> rolls = new ArrayList<>();

    @Override
    protected void build() {
        budget = Math.round(stage.option("rest-ticks"));
        coals = bone();
        String[] kinds = {"coal_block", "blackstone", "blackstone", "gilded_blackstone"};
        for (float x = -YARD; x <= YARD; x += 1.6f) {
            for (float z = -YARD; z <= YARD; z += 1.6f) {
                if (Math.hypot(x, z) > YARD) continue;
                coals.add(block(kinds[stage.random.nextInt(kinds.length)], x, 0.02f + stage.random.nextFloat() * 0.03f, z,
                        1.45f, 0.08f, 1.45f).rotY(stage.random.nextFloat() * 0.3f));
            }
        }
        stones = new Bone[2];
        stone = new float[2][];
        left = new float[2];
        moved = new int[2];
        for (int i = 0; i < 2; i++) {
            stones[i] = bone();
            add(stones[i], Shapes.disc("mossy_cobblestone", STONE, 0.22f, 0.14f, 3));
            add(stones[i], Shapes.disc("blue_stained_glass", STONE * 0.7f, 0.06f, 0.28f, 3));
        }
        barrels = new Bone[3];
        for (int i = 0; i < barrels.length; i++) {
            barrels[i] = bone();
            barrels[i].add(block("polished_blackstone", 0, 0, 0, 2.4f, 0.62f, 0.62f));
            barrels[i].add(block("polished_blackstone", 0, 0, 0, 2.4f, 0.62f, 0.62f).rotX(PI / 4));
            for (float x : new float[]{-1.05f, 0, 1.05f}) {
                barrels[i].add(block("orange_terracotta", x, 0, 0, 0.3f, 0.78f, 0.78f));
                barrels[i].add(block("iron_block", x, 0, 0, 0.18f, 0.72f, 0.72f).rotX(PI / 4));
            }
        }
        for (int i = 0; i < 2; i++) place(i, 0);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int active() {
        return Math.round(stage.option("length-ticks"));
    }

    @Override
    public int duration() {
        return stage.warn() + active() + 30;
    }

    private int every() {
        return Math.max(30, ticks(stage.option("barrel-every")));
    }

    private float speed() {
        return Brands.limit(0.34f * stage.speed(), 0.28f, 0.44f);
    }

    private void place(int i, int t) {
        for (int tries = 0; tries < 60; tries++) {
            double a = stage.random.nextDouble() * TAU;
            float r = 3.5f + stage.random.nextFloat() * 3.5f;
            float x = sin(a) * r, z = cos(a) * r;
            stone[i] = new float[]{x, z};
            float[] other = stone[1 - i];
            boolean clear = other == null || Math.hypot(x - other[0], z - other[1]) > 6;
            for (Actor actor : stage.actors) clear &= actor.distanceXZ(x, z) > 3.5f;
            if (clear) break;
        }
        left[i] = budget;
        moved[i] = t;
    }

    /** A barrel rolls straight across, through a spot. */
    private List<Hit> rolling(int t) {
        List<Hit> hits = new ArrayList<>();
        float v = speed();
        for (float[] r : rolls) {
            float gone = (t - r[3]) * v;
            if (gone < 0 || gone > 24) continue;
            float dx = sin(r[2]), dz = cos(r[2]);
            float x = r[0] + dx * (gone - 12), z = r[1] + dz * (gone - 12);
            hits.add(new Hit.Lane(x - dz * 1.0f, z + dx * 1.0f, x + dz * 1.0f, z - dx * 1.0f, 0.7f, 0, 0.8f));
        }
        return hits;
    }

    private boolean burning(int t) {
        return t >= stage.warn() && t < stage.warn() + active();
    }

    private boolean resting(Actor actor) {
        for (int i = 0; i < 2; i++) if (Brands.on(actor, stone[i][0], stone[i][1], STONE)) return true;
        return false;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(coals).at(0, -0.3f * (1 - rise), 0);
        if (t == 3) f.notice("Keep moving! Rest only on the wet stones", 0xFF5522);
        if (burning(t) && t < stage.warn() + active() - 40 && (t - stage.warn()) % every() == 6) {
            Actor me = stage.target;
            double a = stage.random.nextDouble() * TAU;
            rolls.add(new float[]{me.pos.x, me.pos.z, (float) a, t});
            f.sound("entity.ravager.step", me.pos.x - sin(a) * 12, 1, me.pos.z - cos(a) * 12, 4f, 0.5f);
        }
        for (int i = 0; i < 2; i++) {
            boolean used = false;
            if (burning(t)) {
                for (Actor actor : stage.actors) {
                    if (!Brands.on(actor, stone[i][0], stone[i][1], STONE)) continue;
                    used = true;
                    if (--left[i] <= 0) {
                        Brands.hiss(f, stone[i][0], 0.6f, stone[i][1]);
                        if (released++ < 2) stage.release(actor);
                        place(i, t);
                        break;
                    }
                }
            }
            float up = smooth((t - moved[i]) / 8f);
            float wet = 0.35f + 0.65f * clamp01(left[i] / budget);
            f.bone(stones[i]).at(stone[i][0], -0.4f * (1 - up), stone[i][1]).scale(wet < 0.55f ? 0.95f : 1, 1, wet < 0.55f ? 0.95f : 1);
            if (t % (used ? 3 : 8) == 0) f.particle(used ? "CLOUD" : "DRIPPING_WATER", stone[i][0], 0.5f, stone[i][1], 5, 0.5f);
            if (t % 5 == 0) {
                // The ring shows how much cool is left in it
                int dots = Math.max(2, Math.round(18 * left[i] / budget));
                for (int d = 0; d < dots; d++) {
                    float a = TAU * d / 18;
                    f.dust(Brands.COOL, stone[i][0] + sin(a) * STONE, 0.4f, stone[i][1] + cos(a) * STONE, 1, 0, 1.2f);
                }
            }
        }
        if (burning(t)) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) > 20 || resting(actor)) continue;
                f.hit(new Hit.Idle(actor.pos.x, actor.pos.z, 0.05f));
                if (actor.still >= 2 && t % 2 == 0) f.particle("SMOKE", actor.pos.x, actor.air + 0.1f, actor.pos.z, 8, 0.3f);
            }
        }
        float v = speed();
        int shown = 0;
        for (int i = rolls.size() - 1; i >= 0 && shown < barrels.length; i--) {
            float[] r = rolls.get(i);
            float gone = (t - r[3]) * v;
            if (gone > 24) continue;
            float dx = sin(r[2]), dz = cos(r[2]);
            float x = r[0] + dx * (gone - 12), z = r[1] + dz * (gone - 12);
            f.bone(barrels[shown++]).at(x, 0.4f, z).rotY(r[2]).rotX(gone * 2.6);
            if (t % 2 == 0) f.particle("SMALL_FLAME", x - dx, 0.4f, z - dz, 4, 0.4f);
            if (t % 4 == 0 && gone < 12) {
                f.warn(new Hit.Lane(x, z, r[0] + dx * 3, r[1] + dz * 3, 2.4f, 0, 0.8f), 0xFFAA22);
            }
        }
        while (shown < barrels.length) f.bone(barrels[shown++]).hide();
        rolling(t).forEach(f::hit);
        if (burning(t) && t % 3 == 0) {
            double a = stage.random.nextDouble() * TAU;
            float r = (float) Math.sqrt(stage.random.nextFloat()) * YARD;
            f.particle("LAVA", sin(a) * r, 0.2f, cos(a) * r, 2, 0.3f);
            f.particle("SMALL_FLAME", -sin(a) * r, 0.2f, -cos(a) * r, 4, 0.8f);
        }
        if (burning(t) && t % 40 == 1) f.sound("block.furnace.fire_crackle", 0, 1, 0, 4f, 0.5f);
        if (t == stage.warn() + active()) Brands.hiss(f, 0, 1, 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn() - 10) return Coach.NONE;
        // Walk a slow lap: always on the move while the floor burns
        float a = DoomParts.angle(me.pos.x, me.pos.z) + 0.6f;
        Coach job = t < stage.warn() + active() ? Coach.go(sin(a) * 5, cos(a) * 5, "Keep moving") : Coach.NONE;
        return DoomParts.weave(t, me, job, k -> {
            List<Hit> hits = rolling(k);
            if (burning(k)) hits.add(new Hit.Idle(0, 0, 14));
            return hits;
        }, fence(t));
    }
}
