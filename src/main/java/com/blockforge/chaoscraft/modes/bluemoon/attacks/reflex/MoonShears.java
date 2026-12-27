package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A pair of silver shears the length of a house opens round you. Red rivet: they snip shut, so get out
 * from between the blades. Blue rivet: they fly apart, so get in between them.
 */
final class MoonShears extends Snap {
    private static final float BACK = 4.5f, BLADE = 9.5f, ASIDE = 0.95f;
    private static final int PIECES = 7, CUT = 5;

    private static final class Snip {
        int at, shuts;
        boolean flare, aimed;
        float x, z, axis;
    }

    private Snip[] snips;
    private float half;
    private Bone left, right, rivetRed, rivetBlue;

    @Override
    protected void build() {
        half = clamp(0.42f * stage.size(), 0.3f, 0.55f);
        float lock = stage.option("lock-ticks") / stage.speed();
        float chance = stage.option("flare-chance");
        snips = new Snip[Math.round(stage.option("snips"))];
        int t = stage.warn();
        for (int i = 0; i < snips.length; i++) {
            Snip snip = new Snip();
            snip.flare = i > 0 && stage.random.nextFloat() < chance;
            snip.at = t;
            snip.shuts = t + Math.max(15, Math.round(lock * (1 - 0.2f * i / snips.length)));
            t = snip.shuts + 9;
            snips[i] = snip;
        }
        left = blade(bone(), -1);
        right = blade(bone(), 1);
        rivetRed = rivet(bone(), "redstone_block");
        rivetBlue = rivet(bone(), "lapis_block");
        rail(fence(0));
    }

    private static Bone blade(Bone bone, int side) {
        for (int k = 0; k < PIECES; k++) {
            float wide = 0.6f - k * 0.065f;
            float z = 0.7f + k * BLADE / PIECES;
            bone.add(box("iron_block", side * wide / 2, 0, z, wide, 0.2f, BLADE / PIECES * 1.04f));
            bone.add(box("light_blue_stained_glass", -side * 0.06f, 0, z, 0.12f, 0.12f, BLADE / PIECES * 1.04f));
        }
        // The handle and its ring, behind the pivot
        bone.add(box("quartz_block", side * 0.4f, 0, -0.9f, 0.3f, 0.2f, 1.7f).rotY(-side * 0.25));
        for (int k = 0; k < 8; k++) {
            float a = TAU * k / 8;
            bone.add(box("gold_block", side * 0.75f + sin(a) * 0.55f, 0, -2.2f + cos(a) * 0.55f, 0.46f, 0.22f, 0.2f).rotY(a));
        }
        return bone;
    }

    private static Bone rivet(Bone bone, String block) {
        bone.add(box(block, 0, 0, 0, 0.6f, 0.6f, 0.6f).rotY(PI / 4));
        bone.add(box("gold_block", 0, -0.45f, 0, 0.25f, 0.5f, 0.25f));
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Snip snip = null;
        for (Snip next : snips) {
            if (next.aimed && t < next.shuts + 3) snip = next;
        }
        if (snip == null) return Coach.NONE;
        Snip now = snip;
        float[] spot = nearest(me, (x, z) -> safe(now, x, z), 9);
        if (spot == null) return Coach.NONE;
        return Coach.run(spot[0], spot[1], now.flare ? "In between!" : "Out from between!");
    }

    private boolean safe(Snip snip, float x, float z) {
        if (far(x, z, 0, 0) > 4.8f) return false;
        float gap = far(x, z, snip.x, snip.z);
        float off = Math.abs(wrap(heading(x - snip.x, z - snip.z) - snip.axis));
        float room = (float) Math.atan2(0.5f, Math.max(0.5f, gap));
        return snip.flare ? off < half - room : off > half + room;
    }

    @Override
    public int duration() {
        return snips[snips.length - 1].shuts + 24;
    }

    private Hit cut(Snip snip) {
        float from = snip.flare ? snip.axis + half : snip.axis - half;
        float to = snip.flare ? snip.axis + TAU - half : snip.axis + half;
        return new Hit.Sector(snip.x, snip.z, 0, BLADE + 1, from, to, 0, 2.5f);
    }

    @Override
    protected void play(int t, Frame f) {
        Snip snip = null;
        for (Snip next : snips) {
            if (t >= next.at) snip = next;
        }
        if (snip == null) return;
        if (!snip.aimed) {
            snip.aimed = true;
            float a = stage.random.nextFloat() * TAU;
            // Flying apart, they open beside you, so standing where you are is no good either
            float side = stage.random.nextBoolean() ? 1 : -1;
            if (snip.flare && far(tx(), tz(), 0, 0) > 1) {
                // Turned so the space between the blades lies toward the middle of the yard
                a = heading(-tx(), -tz()) - side * (ASIDE / 2 + PI / 2) + (stage.random.nextFloat() - 0.5f) * 0.6f;
            } else if (!snip.flare && far(tx(), tz(), 0, 0) > 2) {
                // Near the edge the hinge comes from the middle, so there is room to get out either side
                a = heading(tx(), tz()) + (stage.random.nextFloat() - 0.5f) * 0.8f;
            }
            snip.x = tx() - sin(a) * BACK;
            snip.z = tz() - cos(a) * BACK;
            snip.axis = snip.flare ? a + side * ASIDE : a;
            blow(t, snip.shuts, 3, cut(snip));
            f.sound("block.grindstone.use", tx(), 1.5f, tz(), 2.5f, snip.flare ? 1.7f : 0.7f);
            f.sound(snip.flare ? "block.note_block.chime" : "block.note_block.bass", tx(), 1.5f, tz(), 3, snip.flare ? 1.4f : 0.6f);
            f.notice(snip.flare ? "In between them!" : "Out from between!", snip.flare ? TIDE : BLOOD);
        }
        float open = half + 0.04f;
        float u = clamp((t - snip.shuts + CUT) / (float) CUT, 0, 1);
        if (snip.flare) {
            open = lerp(half + 0.02f, half + 1.5f, u * u);
        } else {
            open = lerp(half + 0.04f + 0.2f * smooth((t - snip.shuts + 12) / 7f), 0.02f, u * u);
        }
        float y = 0.75f - 3 * (1 - smooth(t / 14f));
        float glide = smooth((t - snip.at) / 6f);
        float x = snip.x, z = snip.z;
        on(f, left).at(x, y, z).rotY(snip.axis - open).scale(1, 1, glide);
        on(f, right).at(x, y + 0.12f, z).rotY(snip.axis + open).scale(1, 1, glide);
        on(f, snip.flare ? rivetBlue : rivetRed).at(x, y + 0.6f, z).rotY(t * 0.2);
        int colour = snip.flare ? TIDE : BLOOD;
        if (t < snip.shuts && t % 3 == 0) {
            for (int side = -1; side <= 1; side += 2) {
                float a = snip.axis + side * half;
                dustLine(f, colour, x, 0.15f, z, x + sin(a) * BLADE, 0.15f, z + cos(a) * BLADE, 18);
            }
        }
        if (t == snip.shuts) {
            f.sound("item.trident.return", x, 1, z, 3, 0.6f);
            f.sound("entity.player.attack.sweep", x + sin(snip.axis) * BACK, 1, z + cos(snip.axis) * BACK, 3, 0.6f);
            for (int k = 2; k < 9; k++) {
                float a = snip.axis + (snip.flare ? (k % 2 == 0 ? 1.1f : -1.1f) : 0);
                f.particle("SWEEP_ATTACK", x + sin(a) * k, 0.9f, z + cos(a) * k, 1, 0.1f);
                f.particle("CRIT", x + sin(a) * k, 0.9f, z + cos(a) * k, 6, 0.3f);
            }
        }
    }
}
