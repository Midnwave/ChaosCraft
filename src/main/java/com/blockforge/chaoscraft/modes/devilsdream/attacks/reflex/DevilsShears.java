package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A pair of shears longer than a house hangs open beside you and snips shut through where you stand.
 * The blades settle at your ankles or at your throat, sometimes only after pretending to do the other.
 */
final class DevilsShears extends ReflexHunt {
    private static final float BACK = 8, REACH = 12.5f, OPEN = 1.25f;

    private Bone pivot, one, two;
    private boolean[] high, feint;
    private float[] heading;
    private int snips, follow, tell, close, cycle, first;
    private float px, pz;

    @Override
    protected void build() {
        snips = count("snips");
        tell = span(stage.option("tell-ticks"), 12);
        boolean feints = stage.option("feints") >= 0.5f;
        follow = span(26, 18);
        close = span(9, 6);
        cycle = follow + tell + close + span(12, 8);
        first = Math.max(2, stage.warn() - follow - tell + 4);
        high = new boolean[snips];
        feint = new boolean[snips];
        heading = new float[snips];
        int flip = stage.random.nextInt(2);
        for (int i = 0; i < snips; i++) {
            high[i] = i < 2 ? (i + flip) % 2 == 1 : stage.random.nextBoolean();
            feint[i] = feints && i > 0 && stage.random.nextBoolean();
            heading[i] = roll(0, TAU);
        }
        pivot = bone();
        disc(pivot, "gold_block", 0.7f, 0.55f, 0, 4);
        box(pivot, "polished_blackstone", 0, 0, 0, 0.35f, 0.75f, 0.35f);
        one = blade("iron_block");
        two = blade("light_gray_concrete");
        hold(Fence.circle(0, 0, 9.5f));
    }

    private Bone blade(String metal) {
        Bone b = bone();
        float w = 0.6f * big();
        box(b, metal, 0, 0, 3.2f, w, 0.18f, 6.4f);
        box(b, metal, 0, 0, 8.4f, w * 0.72f, 0.16f, 4.0f);
        box(b, metal, 0, 0, 11.3f, w * 0.36f, 0.12f, 1.8f);
        box(b, "white_concrete", w * 0.45f, 0, 5.8f, 0.09f, 0.21f, 10.8f);
        box(b, "red_concrete", 0, 0, -1.3f, 0.4f, 0.32f, 2.6f);
        for (int i = 0; i < 10; i++) {
            float a = TAU * i / 10;
            b.add(part("red_concrete", sin(a) * 0.95f, 0, -3.4f + cos(a) * 0.95f, 0.66f, 0.34f, 0.36f).rotY(a));
        }
        return b;
    }

    @Override
    public int duration() {
        return first + snips * cycle + 16;
    }

    @Override
    protected void step(int t, Frame f) {
        int i = Math.max(0, Math.min(snips - 1, (t - first) / cycle));
        int into = t - first - i * cycle;
        float h = heading[i];
        Actor prey = victim(i);
        if (into <= follow) {
            float wantX = prey.pos.x - sin(h) * BACK, wantZ = prey.pos.z - cos(h) * BACK;
            float ease = into >= follow ? 1 : clamp01(0.15f + Math.max(0, into) / (float) follow);
            px = lerp(px, wantX, ease);
            pz = lerp(pz, wantZ, ease);
        }
        float low = high[i] ? NECK : -1, top = high[i] ? 2.6f : ANKLE;
        if (into == follow) {
            for (int k = 0; k < close; k++) {
                float from = OPEN * (1 - k / (float) close), to = OPEN * (1 - (k + 1) / (float) close);
                int at = t + tell + k;
                threats.addUnmarked(new Hit.Sector(px, pz, 0.6f, REACH, h + to, h + from, low, top), at, 1);
                threats.addUnmarked(new Hit.Sector(px, pz, 0.6f, REACH, h - from, h - to, low, top), at, 1);
            }
            f.sound("entity.sheep.shear", px, 1, pz, 4, 0.5f);
        }
        if (into >= 0 && into < follow + tell + close) {
            outline(t, f, new Hit.Sector(px, pz, 0.6f, REACH, h - OPEN, h + OPEN, 0, 3),
                    into < follow ? 0xC0C0C0 : 0xFF3030);
        }

        int since = into - follow;
        float target = high[i] ? 1.9f : 0.35f;
        float y = 1.1f;
        if (since >= 0) {
            if (feint[i]) {
                float wrong = high[i] ? 0.35f : 1.9f;
                y = lerp(1.1f, wrong, smooth(since / 4f));
                y = lerp(y, target, smooth((since - tell / 2f) / 3f));
            } else {
                y = lerp(1.1f, target, smooth(since / 4f));
            }
        }
        float open = OPEN;
        int closing = since - tell;
        if (closing >= 0) open = OPEN * Math.max(0, 1 - (closing + 1) / (float) close);
        if (into > follow + tell + close + 3) open = lerp(0, OPEN, smooth((into - follow - tell - close - 3) / 6f));
        float sunk = -4 * (1 - smooth(t / 14f));
        put(f, pivot, px, y + sunk, pz);
        put(f, one, px, y + sunk + 0.09f, pz).rotY(h + open);
        put(f, two, px, y + sunk - 0.09f, pz).rotY(h - open);

        if (closing == 0) {
            f.sound("item.shears.snip", px + sin(h) * BACK, 1, pz + cos(h) * BACK, 4, 0.5f);
        }
        if (closing >= 0 && closing < close) {
            for (int side = -1; side <= 1; side += 2) {
                for (float r = 4; r < REACH; r += 2.5f) {
                    f.particle("CRIT", px + sin(h + side * open) * r, y, pz + cos(h + side * open) * r, 3, 0.15f);
                }
            }
        }
        if (closing == close - 1) f.sound("block.anvil.land", px + sin(h) * BACK, 1, pz + cos(h) * BACK, 2, 1.8f);
        if (t == 4) f.notice("Low blades: jump. High blades: sneak", 0xFF6060);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
