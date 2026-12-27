package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The devil's goat paws the floor and follows you with its nose. It cannot turn once its eyes flare gold,
 * so hold your nerve until they do. A red flicker is only temper.
 */
final class BlackGoat extends ReflexHunt {
    private static final float RUN = 22;

    private Bone body, head, eyes, flare;
    private Bone[] legs;
    private int charges, stalk, wait, dash, cycle, first;
    private float speed, wide;
    private float[] angle;
    private int[][] flickers;
    private float x, z, heading, fromX, fromZ, dirX, dirZ = 1;

    @Override
    protected void build() {
        charges = count("charges");
        stalk = span(24, 16);
        wait = span(stage.option("lock-ticks"), 10);
        speed = 1.3f * pace();
        dash = (int) Math.ceil(RUN / speed);
        wide = stage.option("width") * big();
        cycle = stalk + wait + dash + 8;
        first = Math.max(2, stage.warn() - stalk - wait);
        angle = new float[charges];
        flickers = new int[charges][count("flickers")];
        for (int i = 0; i < charges; i++) {
            angle[i] = roll(0, TAU);
            for (int k = 0; k < flickers[i].length; k++) flickers[i][k] = 4 + stage.random.nextInt(Math.max(1, stalk - 9));
        }
        float[] start = polar(angle[0], 9);
        x = fromX = start[0];
        z = fromZ = start[1];

        body = bone();
        box(body, "black_wool", 0, 1.8f, 0, 1.6f, 1.4f, 2.5f);
        box(body, "black_wool", 0, 2.25f, 0.95f, 1.25f, 1.1f, 0.9f);
        box(body, "gray_wool", 0, 1.2f, -0.2f, 1.3f, 0.3f, 1.6f);
        beam(body, "black_wool", 0, 2.3f, -1.2f, 0, 3.0f, -1.6f, 0.3f);
        head = bone();
        box(head, "black_wool", 0, 0, 0.3f, 1.05f, 1.05f, 0.95f);
        box(head, "black_concrete", 0, -0.25f, 1.0f, 0.65f, 0.6f, 0.6f);
        box(head, "pink_concrete", 0, -0.2f, 1.32f, 0.3f, 0.18f, 0.05f);
        box(head, "gray_wool", 0, -0.85f, 0.75f, 0.28f, 0.65f, 0.22f);
        for (int side = -1; side <= 1; side += 2) {
            beam(head, "bone_block", side * 0.3f, 0.45f, 0.2f, side * 0.75f, 1.25f, -0.15f, 0.34f);
            beam(head, "bone_block", side * 0.75f, 1.25f, -0.15f, side * 1.3f, 1.35f, -0.7f, 0.26f);
            beam(head, "bone_block", side * 1.3f, 1.35f, -0.7f, side * 1.55f, 0.85f, -0.75f, 0.18f);
            beam(head, "black_wool", side * 0.5f, 0.2f, 0.1f, side * 1.15f, 0.0f, 0.1f, 0.24f);
        }
        eyes = bone();
        for (int side = -1; side <= 1; side += 2) box(eyes, "redstone_block", side * 0.3f, 0.12f, 0.8f, 0.24f, 0.14f, 0.08f);
        flare = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(flare, "gold_block", side * 0.32f, 0.14f, 0.82f, 0.42f, 0.28f, 0.12f);
            box(flare, "shroomlight", side * 0.32f, 0.14f, 0.9f, 0.18f, 0.14f, 0.06f);
        }
        legs = bones(4);
        for (Bone leg : legs) {
            box(leg, "black_wool", 0, -0.5f, 0, 0.42f, 1.0f, 0.42f);
            box(leg, "polished_blackstone", 0, -1.12f, 0.05f, 0.46f, 0.26f, 0.52f);
        }
        hold(Fence.circle(0, 0, 10));
    }

    @Override
    public int duration() {
        return first + charges * cycle + 16;
    }

    @Override
    protected void step(int t, Frame f) {
        int i = Math.max(0, Math.min(charges - 1, (t - first) / cycle));
        int into = t - first - i * cycle;
        Actor prey = victim(i);
        float stride = 0, paw = 0;
        if (into < stalk) {
            float[] spot = polar(angle[i], 9);
            float gx = prey.pos.x + spot[0], gz = prey.pos.z + spot[1];
            float go = clamp01(Math.max(0, into) / (stalk * 0.6f));
            if (into <= 0) {
                fromX = x;
                fromZ = z;
            }
            x = lerp(fromX, gx, smooth(go));
            z = lerp(fromZ, gz, smooth(go));
            heading = bearing(x, z, prey.pos.x, prey.pos.z);
            if (go < 1) stride = sin(t * 0.9f) * 0.6f;
            else paw = Math.max(0, sin(t * 0.8f)) * 0.9f;
            if (go >= 1 && t % 8 == 0) {
                f.sound("entity.goat.step", x, 0.2f, z, 3, 0.5f);
                f.particle("DUST_PLUME", x + sin(heading) * 1.4f, 0.1f, z + cos(heading) * 1.4f, 8, 0.3f);
            }
        }
        if (into == stalk) {
            float[] aim = ahead(prey, wait + Math.round(9 / speed), 9);
            heading = bearing(x, z, aim[0], aim[1]);
            fromX = x;
            fromZ = z;
            dirX = sin(heading);
            dirZ = cos(heading);
            for (int k = 0; k < dash; k++) {
                float mid = (k + 0.5f) * speed;
                threats.addUnmarked(new Hit.Rect(fromX + dirX * mid, fromZ + dirZ * mid, wide / 2, speed / 2 + 0.5f,
                        heading, -1, 3), t + wait + k, 1);
            }
            f.sound("entity.goat.screaming.prepare_ram", x, 2, z, 5, 0.6f);
            f.sound("block.bell.resonate", x, 2, z, 4, 1.8f);
        }
        boolean locked = into >= stalk && into < stalk + wait + dash;
        if (locked) {
            outline(t, f, new Hit.Lane(fromX, fromZ, fromX + dirX * RUN, fromZ + dirZ * RUN, wide, 0, 3), 0xFFC000);
        }
        int charging = into - stalk - wait;
        if (charging >= 0 && into < stalk + wait + dash + 8) {
            float gone = Math.min(RUN, (Math.min(charging, dash - 1) + 1) * speed);
            x = fromX + dirX * gone;
            z = fromZ + dirZ * gone;
            stride = charging < dash ? sin(t * 1.6f) : 0;
            if (charging < dash) {
                f.particle("LARGE_SMOKE", x - dirX, 0.4f, z - dirZ, 10, 0.5f);
                f.particle("FLAME", x - dirX, 0.2f, z - dirZ, 6, 0.4f);
                if (charging % 3 == 0) f.sound("entity.ravager.step", x, 0.5f, z, 4, 1.2f);
                if (charging == 0) f.sound("entity.goat.ram_impact", x, 1, z, 4, 0.5f);
            }
        }

        boolean temper = false;
        if (into >= 0 && into < stalk) {
            for (int at : flickers[i]) temper |= into >= at && into < at + 3;
            for (int at : flickers[i]) {
                if (into == at) f.sound("entity.goat.ambient", x, 2, z, 3, 0.5f);
            }
        }

        float rise = -5 * (1 - smooth(t / 14f));
        float c = cos(heading), s = sin(heading);
        float lower = locked ? 0.55f : 0;
        put(f, body, x, rise, z).rotY(heading).rotX(locked ? 0.12 : 0);
        float hx = x + s * 1.55f, hz = z + c * 1.55f, hy = 2.75f - lower + rise;
        put(f, head, hx, hy, hz).rotY(heading).rotX(lower * 0.6);
        boolean gold = locked;
        Frame.State red = put(f, eyes, hx, hy, hz).rotY(heading).rotX(lower * 0.6);
        if (gold) red.hide();
        else if (temper) red.scale(1.25f);
        Frame.State bright = put(f, flare, hx, hy, hz).rotY(heading).rotX(lower * 0.6);
        if (!gold) bright.hide();
        else if (into < stalk + 4) f.particle("FLASH", hx, hy, hz, 1, 0);
        for (int leg = 0; leg < 4; leg++) {
            float side = leg % 2 == 0 ? -0.55f : 0.55f;
            float along = leg < 2 ? 0.9f : -0.9f;
            float swing = stride * ((leg == 0 || leg == 3) ? 1 : -1);
            if (leg == 0) swing -= paw;
            put(f, legs[leg], x + c * side + s * along, 1.3f + rise, z - s * side + c * along).rotY(heading).rotX(swing);
        }
        if (t == 4) f.notice("Wait for the gold eyes, then step aside", 0xFFC000);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
