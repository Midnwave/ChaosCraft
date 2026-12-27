package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A surge is coming that lasts far too long to jump. Pump the doomsmith's bellows until it is full,
 * then stand on its grate: it blows you up over the whole flood.
 */
class GreatBellows extends DoomFree {
    private static final float REACH = 5;
    private static final float THROW = 0.66f;

    private Bone floor, top, grate, post, tide, level, wave;
    private float[] turns;
    private int[] pumps;
    private int rounds, need, struck = -100, now;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        need = Math.round(stage.option("pumps"));
        turns = new float[rounds];
        pumps = new int[rounds];
        float turn = stage.random.nextFloat() * TAU;
        for (int k = 0; k < rounds; k++) {
            turn += PI / 2 + stage.random.nextFloat() * PI;
            turns[k] = turn;
        }
        floor = bone();
        floor.add(block("dark_oak_planks", 0, 0.3f, 2.2f, 2.6f, 0.4f, 3.0f));
        floor.add(block("iron_block", 0, 0.3f, 0.5f, 0.6f, 0.45f, 0.9f));
        for (float x : new float[]{-1.1f, 1.1f}) floor.add(block("brown_wool", x, 0.75f, 2.3f, 0.35f, 0.7f, 2.6f));
        top = bone();
        top.add(block("dark_oak_planks", 0, 0, 0, 2.6f, 0.35f, 3.0f));
        for (float z : new float[]{-1.2f, 0, 1.2f}) top.add(block("iron_block", 0, 0.2f, z, 2.7f, 0.1f, 0.2f));
        top.add(block("stripped_dark_oak_log", 0, 0.2f, 2.0f, 0.3f, 0.3f, 1.6f));
        grate = bone();
        band(grate, "polished_blackstone", 1.35f, 14, 0.3f, 0.2f, 0.1f);
        for (int i = -2; i <= 2; i++) grate.add(block("iron_bars", i * 0.5f, 0.1f, 0, 0.16f, 0.12f, 2.4f));
        post = bone();
        post.add(block("polished_blackstone", 0, 0.6f, 0, 0.35f, 1.2f, 0.35f));
        post.add(block("waxed_copper_block", 0, 1.35f, 0, 0.7f, 0.4f, 0.7f).glow(0xFFAA22));
        tide = bone();
        tide.add(block("glass", 0, 2.5f, 10, 0.8f, 5, 0.8f));
        for (float y : new float[]{0.15f, 5.15f}) tide.add(block("polished_blackstone", 0, y, 10, 1.1f, 0.3f, 1.1f));
        level = bone();
        level.add(block("red_stained_glass", 0, 0.5f, 0, 0.62f, 1, 0.62f));
        wave = bone();
        add(wave, Shapes.disc("light_gray_stained_glass", 10, 0.1f, 0.3f, 3));
        band(wave, "tuff", 9.5f, 36, 0.35f, 0.3f, 0.35f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private int interval() {
        return Math.max(105, ticks(stage.option("surge-every")));
    }

    private int surge(int k) {
        return stage.warn() + 10 + (k + 1) * interval();
    }

    private int lasts() {
        return Math.round(stage.option("surge-ticks"));
    }

    @Override
    public int duration() {
        return surge(rounds - 1) + lasts() + 20;
    }

    private int round(int t) {
        int k = 0;
        while (k < rounds && t >= surge(k) + lasts()) k++;
        return k;
    }

    private float[] pad(int k) {
        return new float[]{sin(turns[k]) * REACH * 0.55f, cos(turns[k]) * REACH * 0.55f};
    }

    /** The pumping post, beside the grate. */
    private float[] handle(int k) {
        float[] pad = pad(k);
        return new float[]{pad[0] + cos(turns[k]) * 2.4f, pad[1] - sin(turns[k]) * 2.4f};
    }

    @Override
    public void onStrike(String id, Actor by) {
        int k = round(now);
        if (k >= rounds || !id.equals("pump" + k) || now - struck < 8 || pumps[k] >= need) return;
        struck = now;
        pumps[k]++;
    }

    @Override
    protected void draw(int t, Frame f) {
        now = t;
        int k = Math.min(rounds - 1, round(t));
        float rise = smooth(t / 20f);
        float[] pad = pad(k), handle = handle(k);
        float yaw = turns[k];
        int left = surge(k) - t;
        boolean full = pumps[k] >= need;
        if (t == 2) f.notice("Pump the bellows, then ride it!", 0xFFAA33);
        if (k > 0 && t == surge(k - 1) + lasts()) f.sound("block.piston.extend", pad[0], 1, pad[1], 3f, 0.5f);

        float puffed = full ? 1 : pumps[k] / (float) need;
        if (left <= 0) puffed = Math.max(0, 1 + left / 5f);
        float sunk = -3 * (1 - rise);
        f.bone(floor).at(pad[0], sunk, pad[1]).rotY(yaw);
        f.bone(top).at(pad[0] + sin(yaw) * 2.2f, sunk + 0.7f + puffed * 1.3f, pad[1] + cos(yaw) * 2.2f).rotY(yaw)
                .rotX(-puffed * 0.22);
        f.bone(grate).at(pad[0], sunk, pad[1]);
        f.bone(post).at(handle[0], sunk - (t - struck < 4 ? 0.25f : 0), handle[1]);
        f.bone(tide).at(0, -6 * (1 - rise), 0);
        float fill = left <= 0 ? 1 : clamp01(1 - left / (float) interval());
        f.bone(level).at(0, 0.3f - 6 * (1 - rise), 10).scale(1, 0.1f + 4.7f * fill, 1);

        if (!full && left > 0) f.target("pump" + k, handle[0], 1.3f, handle[1], 0.7f);
        if (t == struck) {
            f.sound("item.firecharge.use", pad[0], 1, pad[1], 2f, 0.5f + 0.15f * pumps[k]);
            f.particle("CLOUD", pad[0], 0.6f, pad[1], 10, 0.5f);
        }
        if (full && left > 0 && t % 4 == 0) {
            halo(f, 0x55FF66, pad[0], pad[1], 1.3f, 0.35f, 16);
            f.particle("WHITE_SMOKE", pad[0], 0.3f, pad[1], 4, 0.6f);
        }
        if (left > 0 && left <= 50 && left % (left <= 20 ? 4 : 10) == 0) {
            f.sound("block.note_block.hat", 0, 2, 0, 4f, 1 + (50 - left) / 50f);
            halo(f, Brands.HOT, 0, 0, 9.5f, 0.2f, 60);
        }
        // Thrown once only: a second shove on the way up would be high enough to hurt on landing
        if (full && left == 2) {
            f.push(pad[0], pad[1], 1.4f, 0, THROW, 0);
            f.sound("entity.breeze.wind_burst", pad[0], 1, pad[1], 4f, 0.5f);
            f.particle("CLOUD", pad[0], 1, pad[1], 50, 0.8f);
            for (Actor actor : stage.actors) if (k % 2 == 1 && actor.distanceXZ(pad[0], pad[1]) <= 1.4f) stage.release(actor);
        }
        Frame.State flood = f.bone(wave).at(0, 0, 0).rotY(t * 0.05);
        if (left > 0 || -left >= lasts()) flood.hide();
        else {
            f.hit(new Hit.Circle(0, 0, 12, 0, 0.6f));
            if (left == 0) {
                f.sound("entity.blaze.shoot", 0, 1, 0, 4f, 0.4f);
                f.sound("entity.generic.explode", 0, 1, 0, 3f, 0.6f);
            }
            for (int i = 0; i < 12; i++) {
                double a = i * 2.4 + t;
                float r = 9 * (float) Math.sqrt((i + 0.5f) / 12);
                f.particle("FLAME", sin(a) * r, 0.5f, cos(a) * r, 6, 0.7f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = round(t);
        if (k >= rounds) return Coach.NONE;
        float[] pad = pad(k), handle = handle(k);
        if (pumps[k] < need && t < surge(k) - 2) {
            float x = lerp(handle[0], pad[0], 0.55f), z = lerp(handle[1], pad[1], 0.55f);
            Coach go = Coach.run(x, z, "Pump the bellows").lookingAt(handle[0], handle[1]);
            return me.distanceXZ(x, z) < 2 ? go.striking("pump" + k) : go;
        }
        return me.distanceXZ(pad[0], pad[1]) < 0.5f ? Coach.NONE : Coach.run(pad[0], pad[1], "Onto the grate");
    }
}
