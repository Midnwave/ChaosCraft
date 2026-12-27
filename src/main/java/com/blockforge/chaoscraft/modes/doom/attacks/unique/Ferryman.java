package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The ferryman rows across the drowned yard. Step out from under the hull, duck the oars, jump the
 * wake. Punch his toll bowl and he takes a brand for payment and leaves you be.
 */
class Ferryman extends DoomShow {
    private static final float FROM = -18;
    private static final float TO = 18;

    private Bone boat, rower, bowl;
    private Bone[] oars;
    private int passes;
    private float[] heading, offset;
    private boolean[] placed;
    private int[] paid;
    private int tolls;
    private Actor payer;
    private int now;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        heading = new float[passes];
        offset = new float[passes];
        placed = new boolean[passes];
        paid = new int[passes];
        java.util.Arrays.fill(paid, -1);
        for (int i = 0; i < passes; i++) heading[i] = stage.random.nextInt(4) * PI / 2;
        boat = bone();
        boat.add(block("dark_oak_planks", 0, 0.5f, 0, 2.2f, 0.9f, 4.0f));
        boat.add(block("stripped_dark_oak_log[axis=z]", -1.2f, 1.05f, 0, 0.35f, 0.4f, 4.4f));
        boat.add(block("stripped_dark_oak_log[axis=z]", 1.2f, 1.05f, 0, 0.35f, 0.4f, 4.4f));
        boat.add(block("dark_oak_planks", 0, 0.9f, 2.3f, 1.4f, 1.0f, 1.0f).rotX(-0.4));
        boat.add(block("dark_oak_planks", 0, 0.9f, -2.3f, 1.4f, 1.0f, 1.0f).rotX(0.4));
        boat.add(block("bone_block", 0, 2.1f, 2.7f, 0.5f, 0.5f, 0.6f));
        boat.add(block("iron_chain[axis=y]", 0, 1.8f, -2.5f, 0.3f, 1.4f, 0.3f));
        boat.add(block("lantern", 0, 2.7f, -2.5f, 0.6f, 0.6f, 0.6f).glow(0x55CCFF));
        rower = bone();
        rower.add(block("black_wool", 0, 1.8f, -1.2f, 0.9f, 1.8f, 0.7f));
        rower.add(block("bone_block", 0, 3.0f, -1.2f, 0.55f, 0.6f, 0.55f));
        rower.add(block("black_wool", 0, 3.2f, -1.35f, 0.75f, 0.6f, 0.5f));
        bowl = bone();
        bowl.add(block("gold_block", 0, 1.35f, 2.95f, 0.8f, 0.2f, 0.8f));
        for (float[] side : new float[][]{{-0.4f, 2.95f, 0.15f, 0.8f}, {0.4f, 2.95f, 0.15f, 0.8f},
                {0, 2.55f, 0.8f, 0.15f}, {0, 3.35f, 0.8f, 0.15f}}) {
            bowl.add(block("raw_gold_block", side[0], 1.6f, side[1], side[2], 0.35f, side[3]));
        }
        oars = new Bone[4];
        for (int i = 0; i < 4; i++) {
            int side = i < 2 ? -1 : 1;
            oars[i] = bone();
            oars[i].add(block("stripped_spruce_log[axis=x]", side * 1.5f, 0, 0, 3.0f, 0.22f, 0.22f));
            oars[i].add(block("spruce_planks", side * 3.0f, 0, 0, 0.9f, 0.55f, 0.16f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 8, 8);
    }

    private float speed() {
        return Brands.limit(0.4f * stage.speed(), 0.3f, 0.6f);
    }

    private int every() {
        return Math.max((int) ((TO - FROM) / speed()) + 14, ticks(stage.option("pass-every")));
    }

    private int starts(int k) {
        return Math.max(4, stage.warn() - 20) + k * every();
    }

    @Override
    public int duration() {
        return starts(passes - 1) + (int) ((TO - FROM) / speed()) + 20;
    }

    /** A spot given as so far along the boat's path and so far to the side of it. */
    private static float[] spot(float h, float along, float side) {
        return new float[]{sin(h) * along + cos(h) * side, cos(h) * along - sin(h) * side};
    }

    private float along(int k, int t) {
        return FROM + speed() * (t - starts(k));
    }

    private boolean sailing(int k, int t) {
        return placed[k] && t >= starts(k) && along(k, t) <= TO && (paid[k] < 0 || t < paid[k]);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float big = Brands.limit(stage.size(), 0.85f, 1.3f);
        for (int k = 0; k < passes; k++) {
            if (!sailing(k, t)) continue;
            float h = heading[k], u = along(k, t), w = offset[k];
            float[] hull = spot(h, u, w);
            hits.add(new Hit.Rect(hull[0], hull[1], 1.4f * big, 2.5f * big, h, 0, 3));
            for (float at : new float[]{-1.2f, 1.2f}) {
                for (int side = -1; side <= 1; side += 2) {
                    float[] oar = spot(h, u + at * big, w + side * 2.9f * big);
                    hits.add(new Hit.Rect(oar[0], oar[1], 1.5f * big, 0.3f, h, 1.5f, 2.6f));
                }
            }
            for (int side = -1; side <= 1; side += 2) {
                float[] from = spot(h, u - 3.2f * big, w);
                float[] to = spot(h, u - 8.4f * big, w + side * 4.5f * big);
                hits.add(new Hit.Lane(from[0], from[1], to[0], to[1], 0.5f, 0, 0.6f));
            }
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int k = 0; k < passes; k++) {
            if (id.equals("toll" + k) && paid[k] < 0 && tolls < 2) {
                paid[k] = now + 1;
                tolls++;
                payer = by;
                replan();
            }
        }
    }

    private final Brands.Debt debt = new Brands.Debt();

    @Override
    protected void draw(int t, Frame f) {
        now = t;
        for (int k = 0; k < passes; k++) {
            if (t != starts(k)) continue;
            Actor me = stage.target;
            float h = heading[k];
            // He steers for where you are headed, so running ahead of him does not help
            float x = Brands.limit(me.pos.x + me.velocity.x * 40, -8, 8);
            float z = Brands.limit(me.pos.z + me.velocity.z * 40, -8, 8);
            offset[k] = Brands.limit(x * cos(h) - z * sin(h), -6, 6);
            placed[k] = true;
            replan();
            float[] from = spot(h, -11, offset[k]);
            f.sound("item.goat_horn.sound.2", from[0], 3, from[1], 5f, 0.6f);
            if (k == 0) f.notice("Punch his bowl and he takes a brand instead", 0x55CCFF);
        }
        if (payer != null) {
            debt.brand(f, payer);
            f.sound("block.amethyst_block.chime", payer.pos.x, 2, payer.pos.z, 4f, 0.6f);
            payer = null;
        }
        int shown = -1;
        for (int k = 0; k < passes; k++) if (placed[k] && t >= starts(k)) shown = k;
        Frame.State hull = f.bone(boat);
        Frame.State man = f.bone(rower);
        Frame.State toll = f.bone(bowl);
        boolean there = shown >= 0 && along(shown, t) <= TO && (paid[shown] < 0 || t < paid[shown] + 20);
        if (!there) {
            hull.hide();
            man.hide();
            toll.hide();
            for (Bone oar : oars) f.bone(oar).hide();
        } else {
            boolean leaving = paid[shown] >= 0;
            float sink = leaving ? -(t - paid[shown]) * 0.2f : 0;
            float h = heading[shown];
            float u = along(shown, leaving ? paid[shown] : t), w = offset[shown];
            float[] at = spot(h, u, w);
            float big = Brands.limit(stage.size(), 0.85f, 1.3f);
            float bob = sin(t * 0.12) * 0.08f;
            hull.at(at[0], sink + bob, at[1]).rotY(h).scale(big, 1, big);
            man.at(at[0], sink + bob, at[1]).rotY(h).rotX(sin(t * 0.2) * 0.12);
            toll.at(at[0], sink + bob, at[1]).rotY(h).scale(big, 1, big);
            for (int i = 0; i < 4; i++) {
                int side = i < 2 ? -1 : 1;
                float[] oar = spot(h, u + (i % 2 == 0 ? -1.2f : 1.2f) * big, w + side * 1.4f * big);
                f.bone(oars[i]).at(oar[0], 1.85f + sink, oar[1]).rotY(h + sin(t * 0.2) * 0.1 * side).scale(big, 1, 1);
            }
            if (!leaving) {
                float[] front = spot(h, u + 2.95f * big, w);
                if (paid[shown] < 0 && tolls < 2 && Math.hypot(front[0], front[1]) < 13) {
                    f.target("toll" + shown, front[0], 1.4f, front[1], 0.9f);
                    if (t % 4 == 0) f.particle("WAX_ON", front[0], 2.1f, front[1], 4, 0.3f);
                }
                if (t % 3 == 0) {
                    for (int side = -1; side <= 1; side += 2) {
                        for (int d = 0; d <= 5; d++) {
                            float v = d / 5f;
                            float[] p = spot(h, u - (3.2f + 5.2f * v) * big, w + side * 4.5f * v * big);
                            f.particle("SPLASH", p[0], 0.3f, p[1], 3, 0.2f);
                            f.dust(0x88DDFF, p[0], 0.25f, p[1], 1, 0, 1.5f);
                        }
                    }
                }
                if (t % 22 == 0) f.sound("entity.boat.paddle_water", at[0], 1, at[1], 4f, 0.5f);
            }
        }
        if (t % 4 == 0) f.particle("ASH", 0, 3, 0, 20, 7);
    }
}
