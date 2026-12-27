package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A spider lets itself down beside you. While its legs are on the floor it feels every step, so do not
 * move a muscle; once it hauls itself up it spits web where you are. Sometimes it stops short.
 */
final class SpiderDrop extends ReflexHunt {
    private static final int CLIMB = 8, REST = 10;

    private Bone spider, silk, web, glob;
    private Bone[] legs;
    private int[] starts;
    private boolean[] feint;
    private int cycles, fall, freeze, spit;
    private float size, sx, sz, wx, wz;

    @Override
    protected void build() {
        int drops = count("drops");
        int feints = count("feints");
        fall = span(16, 12);
        freeze = span(stage.option("freeze-ticks"), 14);
        spit = span(18, 14);
        size = stage.option("web") * big();
        cycles = drops + feints;
        feint = new boolean[cycles];
        for (int left = feints, tries = 0; left > 0 && tries < 200; tries++) {
            int i = 1 + stage.random.nextInt(cycles - 1);
            if (!feint[i]) {
                feint[i] = true;
                left--;
            }
        }
        starts = new int[cycles + 1];
        starts[0] = Math.max(2, stage.warn() - fall);
        for (int i = 0; i < cycles; i++) {
            starts[i + 1] = starts[i] + (feint[i] ? fall + 12 : fall + freeze + CLIMB + spit + REST);
        }
        float[] first = polar(roll(0, TAU), 3.2f);
        sx = first[0];
        sz = first[1];

        spider = bone();
        orb(spider, "black_wool", 0, 0, -0.75f, 0.95f);
        orb(spider, "coal_block", 0, 0, 0.55f, 0.6f);
        box(spider, "red_wool", 0, 0.62f, -0.75f, 0.3f, 0.25f, 0.9f);
        for (int side = -1; side <= 1; side += 2) {
            box(spider, "redstone_block", side * 0.2f, 0.18f, 1.12f, 0.2f, 0.2f, 0.08f);
            box(spider, "redstone_block", side * 0.42f, 0.34f, 1.02f, 0.11f, 0.11f, 0.08f);
            box(spider, "bone_block", side * 0.18f, -0.4f, 1.1f, 0.14f, 0.4f, 0.14f);
        }
        legs = bones(8);
        for (int i = 0; i < 8; i++) {
            int side = i < 4 ? -1 : 1;
            beam(legs[i], "black_wool", 0, 0, 0, side * 1.25f, 0.85f, 0, 0.24f);
            beam(legs[i], "black_wool", side * 1.25f, 0.85f, 0, side * 2.1f, -0.95f, 0, 0.18f);
        }
        silk = bone();
        box(silk, "white_wool", 0, 0, 0, 0.08f, 0.08f, 1);
        web = bone();
        for (int i = 0; i < 4; i++) {
            float a = PI * i / 4;
            beam(web, "white_wool", -sin(a) * 1.4f, 0.06f, -cos(a) * 1.4f, sin(a) * 1.4f, 0.06f, cos(a) * 1.4f, 0.1f);
        }
        ring(web, "cobweb", 0.9f, 8, 0.5f, 0.3f, 0.2f);
        glob = bone();
        orb(glob, "white_wool", 0, 0, 0, 0.42f);
        hold(Fence.circle(0, 0, 9));
    }

    @Override
    public int duration() {
        return starts[cycles] + 14;
    }

    @Override
    protected void step(int t, Frame f) {
        int i = 0;
        while (i < cycles - 1 && t >= starts[i + 1]) i++;
        int into = t - starts[i];
        Actor prey = victim(i);
        if (into == 0) {
            float[] at = polar(roll(0, TAU), 3.2f);
            float[] in = within(prey.pos.x + at[0], prey.pos.z + at[1], 8);
            sx = in[0];
            sz = in[1];
            if (!feint[i]) threats.addUnmarked(new Hit.Motion(0, 0, 40), t + fall, freeze);
            f.sound("entity.spider.ambient", sx, 6, sz, 4, 0.5f);
        }
        int up = fall + freeze;
        int lock = up + CLIMB;
        if (into == lock && !feint[i]) {
            float[] aim = ahead(prey, spit, 8.5f);
            wx = aim[0];
            wz = aim[1];
            threats.add(new Hit.Circle(wx, wz, size, -1, 3), t + spit, 3);
            f.sound("entity.spider.hurt", sx, 4, sz, 4, 1.7f);
        }
        float y, spread = 1;
        if (into < 0) y = 9;
        else if (feint[i]) {
            y = into < fall ? lerp(9, 3.6f, smooth(into / (float) fall)) : lerp(3.6f, 9, smooth((into - fall) / 12f));
            spread = 0.6f;
        } else if (into < up) {
            y = lerp(9, 1.0f, clamp01(into / (float) fall));
            spread = into < fall ? 0.65f : 1;
        } else {
            y = lerp(1.0f, 6, smooth((into - up) / (float) CLIMB));
            spread = 0.75f;
            if (into > lock + spit) y = lerp(6, 9, smooth((into - lock - spit) / (float) REST));
        }
        if (t < starts[0] + 2) y = 9;
        float facing = bearing(sx, sz, prey.pos.x, prey.pos.z);
        boolean feeling = !feint[i] && into >= fall && into < up;
        float shiver = feeling ? sin(t * 1.9f) * 0.03f : 0;
        put(f, spider, sx + shiver, y, sz).rotY(facing);
        float c = cos(facing), s = sin(facing);
        for (int k = 0; k < 8; k++) {
            float along = 0.6f - (k % 4) * 0.45f;
            float fan = (k % 4 - 1.5f) * 0.38f * (k < 4 ? 1 : -1);
            float x = sx + shiver + c * (k < 4 ? -0.4f : 0.4f) + s * along;
            float z = sz - s * (k < 4 ? -0.4f : 0.4f) + c * along;
            float twitch = feeling ? 0 : sin(t * 0.5f + k) * 0.08f;
            put(f, legs[k], x, y, z).rotY(facing + fan).scale(spread, 1 + twitch, spread);
        }
        stretch(f, silk, sx, 14, sz, sx, y + 0.5f, sz);
        if (into == fall && !feint[i]) {
            f.sound("entity.spider.step", sx, 0.3f, sz, 5, 0.5f);
            f.sound("block.cobweb.place", sx, 0.3f, sz, 4, 0.5f);
            f.notice("It can feel you. Freeze", 0xFF4040);
        }
        if (feeling) {
            float r = 1.5f + (into - fall) % 10 * 0.5f;
            for (int k = 0; k < 10; k++) f.particle("WHITE_ASH", sx + sin(k * TAU / 10) * r, 0.1f, sz + cos(k * TAU / 10) * r, 2, 0.1f);
        }
        if (into == fall + 1 && feint[i]) f.sound("block.tripwire.click_off", sx, 4, sz, 4, 1.6f);
        int flying = into - lock;
        if (!feint[i] && flying >= 0 && flying < spit) {
            float u = flying / (float) spit;
            put(f, glob, lerp(sx, wx, u), lerp(y, 0.3f, u) + sin(u * PI) * 2.5f, lerp(sz, wz, u)).rotY(t);
        } else {
            f.bone(glob).hide();
        }
        if (!feint[i] && into >= lock + spit && into < lock + spit + 14) {
            put(f, web, wx, 0, wz).scale(size / 1.4f);
            if (into == lock + spit) {
                f.sound("block.cobweb.break", wx, 0.3f, wz, 5, 0.7f);
                f.particle("ITEM_COBWEB", wx, 0.5f, wz, 40, 0.8f);
            }
        } else {
            f.bone(web).hide();
        }
        if (t == 4) f.notice("Legs down: stand still. Legs up: dodge the web", 0xE0E0E0);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
