package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import org.joml.Vector3f;

/**
 * A furnace mouth breathes fire across the gallery, and the only shade is an ore cart rolling past in
 * front of it. Walk along in the cart's shadow; while the furnace draws breath, find the next cart's.
 */
public class CartShadow extends DodgeScript {
    private static final float EYE = 11, RAIL = 4.2f, STAND = 1;
    private static final int BREATHE = 70, INHALE = 56;

    private final Vector3f mouth = new Vector3f(EYE, 3, 0);
    private final Bone[] carts = new Bone[2];
    private Bone furnace, track, shade, jaws;
    private int breaths, first, way;
    private float roll;

    @Override
    protected void build() {
        breaths = Math.round(stage.option("breaths"));
        first = Math.max(stage.warn(), 30) + 14;
        // Capped so the shadow never outruns the yard
        roll = Math.min(0.13f, stage.option("cart-speed") * stage.speed());
        way = stage.random.nextBoolean() ? 1 : -1;
        furnace = bone();
        for (int z = -2; z <= 2; z++) {
            for (int y = 0; y < 5; y++) {
                if (Math.abs(z) <= 1 && y >= 1 && y <= 3) continue;
                IronWorks.box(furnace, "polished_blackstone_bricks", EYE + 1.2f, 0.7f + y * 1.4f, z * 1.6f, 1.8f, 1.4f, 1.6f);
            }
        }
        IronWorks.box(furnace, "magma_block", EYE + 1.9f, 3.5f, 0, 0.4f, 4.2f, 4.8f);
        IronWorks.box(furnace, "shroomlight", EYE + 1.3f, 2.6f, 0, 0.5f, 1.6f, 2.4f).glow(0xFF7020);
        IronWorks.box(furnace, "brick_wall", EYE + 1.5f, 8.2f, 0, 1.2f, 2.4f, 1.2f);
        jaws = bone();
        for (int i = -3; i <= 3; i++) {
            IronWorks.box(jaws, "iron_block", EYE + 0.4f, 0, i * 0.65f, 0.3f, 3.0f, 0.22f);
        }
        track = bone();
        for (int s = -1; s <= 1; s += 2) {
            IronWorks.box(track, "iron_block", RAIL + s * 0.45f, 0.08f, 0, 0.14f, 0.12f, 22);
        }
        for (float z = -10.5f; z <= 10.6f; z += 1.2f) {
            IronWorks.box(track, "spruce_planks", RAIL, 0.04f, z, 1.6f, 0.08f, 0.35f);
        }
        for (int c = 0; c < 2; c++) {
            carts[c] = bone();
            IronWorks.box(carts[c], "iron_block", 0, 1.3f, 0, 1.0f, 1.8f, 2.3f);
            IronWorks.box(carts[c], "netherite_block", 0, 0.45f, 0, 1.1f, 0.3f, 2.1f);
            IronWorks.box(carts[c], "netherite_block", 0, 2.25f, 0, 1.15f, 0.2f, 2.45f);
            for (int k = -1; k <= 1; k++) {
                IronWorks.box(carts[c], k == 0 ? "raw_gold_block" : "raw_iron_block", 0, 2.55f, k * 0.65f, 0.8f, 0.5f, 0.7f)
                        .rotY(k * 0.5);
            }
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    IronWorks.box(carts[c], "polished_blackstone", x * 0.5f, 0.28f, z * 0.75f, 0.18f, 0.5f, 0.5f);
                }
            }
        }
        shade = bone();
        IronWorks.box(shade, "black_stained_glass", 0, 0.03f, 0, 1.6f, 0.03f, 2.4f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 2.5f, 9);
    }

    @Override
    public int duration() {
        return first + breaths * (BREATHE + INHALE) - INHALE + 16;
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == carts[0] || bone == carts[1];
    }

    private int breathAt(int t) {
        return Math.max(0, Math.min(breaths - 1, (t - first) / (BREATHE + INHALE)));
    }

    /** Which end of the track the cart of a breath starts from. */
    private int end(int breath) {
        return breath % 2 == 0 ? way : -way;
    }

    /** Where the cart that shelters breath b is along the track. */
    private float cart(int b, int t) {
        float since = Math.max(0, t - (first + b * (BREATHE + INHALE)));
        return end(b) * (3.6f - roll * Math.min(since, BREATHE + 4));
    }

    private boolean breathing(int t) {
        return t >= first && (t - first) % (BREATHE + INHALE) < BREATHE && (t - first) / (BREATHE + INHALE) < breaths;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(furnace).at(0, -9 * (1 - rise), 0);
        f.bone(track).at(0, -0.2f * (1 - rise), 0);
        int now = breathAt(t);
        int since = t - (first + now * (BREATHE + INHALE));
        f.bone(jaws).at(0, (breathing(t) ? 5.4f : 2.8f) - 9 * (1 - rise), 0);
        for (int c = 0; c < 2; c++) {
            // The cart in use, and the one rolling in for the next breath
            int b = now % 2 == c ? now : now + 1;
            float z = cart(b, t);
            float y = 0;
            if (b > now) {
                float in = smooth((since - BREATHE) / (float) (INHALE - 20));
                z = lerp(end(b) * 11, end(b) * 3.6f, in);
                if (b >= breaths || since < BREATHE) y = -5;
            } else if (since >= BREATHE + 4) {
                z = lerp(cart(b, t), -end(b) * 11, smooth((since - BREATHE - 4) / 30f));
            }
            f.bone(carts[c]).at(RAIL, y - 3.4f * (1 - rise), z);
            if (y == 0 && t % 4 == 0 && t > 20) f.particle("CRIT", RAIL, 0.2f, z, 3, 0.5f);
        }
        float shadowZ = cart(now, t) * (EYE - STAND) / (EYE - RAIL);
        Frame.State shadow = f.bone(shade).at(STAND, 0, shadowZ);
        if (t > first + now * (BREATHE + INHALE) + BREATHE) shadow.hide();

        if (breathing(t)) {
            if (since % 7 == 0) {
                f.hit(new Hit.Gaze(mouth, 0, 0, 30));
                f.sound("item.firecharge.use", EYE, 2, 0, 3f, 0.6f + 0.1f * (since / 7 % 3));
            }
            for (int k = 0; k < 10; k++) {
                float go = (t * 0.6f + k * 1.7f) % 13;
                float z = (k - 4.5f) * go * 0.16f;
                f.particle("FLAME", EYE - go, 1.2f + (k % 4) * 0.5f, z, 3, 0.35f);
            }
        }
        if (t == 0) f.sound("block.blastfurnace.fire_crackle", EYE, 2, 0, 3f, 0.5f);
        if (t == first - 24) f.notice("Walk in the cart's shadow!", 0xFF9030);
        if (since == -12 || since == BREATHE + INHALE - 12) f.sound("entity.blaze.ambient", EYE, 3, 0, 3f, 0.5f);
        if (since == BREATHE && now < breaths - 1) {
            f.sound("entity.breeze.inhale", EYE, 3, 0, 3f, 0.6f);
            f.notice("It draws breath: get to the next cart", 0xFFD060);
        }
        if (since >= BREATHE && t % 3 == 0 && now < breaths - 1) f.particle("SMOKE", EYE - 1, 2.5f, 0, 12, 1);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int now = breathAt(t);
        int since = t - (first + now * (BREATHE + INHALE));
        int b = since >= BREATHE && now < breaths - 1 ? now + 1 : now;
        float z = cart(b, t + 3) * (EYE - me.pos.x) / (EYE - RAIL);
        return Coach.run(STAND, z, "Stay in the cart's shadow");
    }
}
