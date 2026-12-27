package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The scales that weigh sleepers, with you on the plank between the pans. Whichever pan dips is coming
 * down: hop the barbed chain to the other end. Sometimes it takes the same side twice.
 */
final class DevilsScales extends ReflexHunt {
    private static final float PIVOT = 2.5f, ARM = 3.35f;

    private Bone post, beam, chain;
    private final Bone[] pans = new Bone[2], links = new Bone[2];
    private boolean[] far, again;
    private int slams, gap, first;

    @Override
    protected void build() {
        slams = count("slams");
        gap = span(stage.option("gap-ticks"), 28);
        first = stage.warn() + gap;
        far = new boolean[slams];
        again = new boolean[slams];
        for (int left = count("doubles"), tries = 0; left > 0 && tries < 100; tries++) {
            int i = 1 + stage.random.nextInt(slams - 1);
            if (!again[i] && !again[i - 1]) {
                again[i] = true;
                left--;
            }
        }
        post = bone();
        box(post, "polished_blackstone", 3.8f, 0.4f, 0, 1.6f, 0.8f, 1.6f);
        box(post, "dark_oak_log", 3.8f, 4.4f, 0, 0.6f, 8, 0.6f);
        box(post, "dark_oak_log", 1.9f, 8.3f, 0, 4.2f, 0.45f, 0.45f);
        orb(post, "gold_block", 3.8f, 9.1f, 0, 0.55f);
        box(post, "shroomlight", 3.8f, 6.6f, -0.34f, 0.35f, 0.25f, 0.06f);
        beam = bone();
        box(beam, "gold_block", 0, 0, 0, 0.4f, 0.4f, ARM * 2 + 0.6f);
        for (int side = -1; side <= 1; side += 2) orb(beam, "gold_block", 0, 0, side * (ARM + 0.4f), 0.35f);
        for (int k = 0; k < 2; k++) {
            pans[k] = bone();
            box(pans[k], "gold_block", 0, 0.3f, 0, 4.6f, 0.3f, 5.4f);
            box(pans[k], "yellow_terracotta", 0, 0.52f, 0, 4.0f, 0.14f, 4.8f);
            for (int x = -1; x <= 1; x++) {
                for (int z = -2; z <= 2; z++) {
                    box(pans[k], "polished_blackstone", x * 1.6f, 0, z * 1.1f, 0.3f, 0.35f, 0.3f);
                }
            }
            links[k] = bone();
            box(links[k], "iron_chain[axis=z]", 0, 0, 0, 0.6f, 0.6f, 1);
        }
        chain = bone();
        box(chain, "iron_chain[axis=x]", 0, 0.3f, 0, 5, 0.45f, 0.45f);
        for (int i = -4; i <= 4; i++) {
            chain.add(part("iron_block", i * 0.55f, 0.38f, 0, 0.14f, 0.45f, 0.14f).rotZ(i % 2 == 0 ? 0.5 : -0.5));
        }
        hold(Fence.box(0, PIVOT, 2.3f, 6));
    }

    private int at(int i) {
        return first + i * gap;
    }

    @Override
    public int duration() {
        return at(slams - 1) + 26;
    }

    /** When the pan for a slam starts to dip. */
    private int dips(int i) {
        return at(i) - gap + 2;
    }

    private static Hit.Rect half(boolean farSide) {
        return new Hit.Rect(0, PIVOT + (farSide ? ARM : -ARM), 2.3f, 2.7f, 0, -1, 4);
    }

    @Override
    protected List<Hit> live(int t) {
        if (t < stage.warn() || t >= duration() - 6) return List.of();
        return List.of(new Hit.Lane(-2.5f, PIVOT, 2.5f, PIVOT, 0.4f, -1, 0.6f));
    }

    @Override
    protected void step(int t, Frame f) {
        for (int i = 0; i < slams; i++) {
            if (t == dips(i)) {
                // The pan over your head dips, unless it means to take the same side twice
                far[i] = again[i] ? far[i - 1] : victim(i).pos.z > PIVOT;
                threats.addUnmarked(half(far[i]), at(i), 3);
                f.sound("block.chain.fall", 0, 5, PIVOT + (far[i] ? ARM : -ARM), 4, 0.6f);
            }
            if (t >= dips(i) && t < at(i)) outline(t, f, half(far[i]), 0xFF3020);
        }
        if (t >= stage.warn() - 16 && t % 8 == 0) f.warn(new Hit.Lane(-2.5f, PIVOT, 2.5f, PIVOT, 0.4f, 0, 1), 0xFFA000);

        float rise = -12 * (1 - smooth(t / 16f));
        float tilt = 0;
        for (int k = 0; k < 2; k++) {
            boolean side = k == 1;
            float y = 4.6f, shake = 0;
            for (int i = 0; i < slams; i++) {
                if (t < dips(i) || far[i] != side) continue;
                int since = t - at(i);
                if (since < -3) {
                    float u = smooth((t - dips(i)) / (gap - 5f));
                    y = Math.min(y, lerp(4.6f, 3.0f, u));
                    shake = sin(t * 2.2f) * 0.12f * u;
                } else if (since >= -3 && since < 0) {
                    y = Math.min(y, lerp(3.0f, 0.05f, (since + 3) / 3f));
                } else if (since >= 0 && since < 14) {
                    y = Math.min(y, since < 4 ? 0.05f : lerp(0.05f, 4.6f, smooth((since - 4) / 10f)));
                }
                if (since == 0) {
                    float z = PIVOT + (side ? ARM : -ARM);
                    f.sound("block.anvil.land", 0, 0.5f, z, 5, 0.5f);
                    f.sound("entity.generic.explode", 0, 0.5f, z, 3, 1.6f);
                    f.particle("CRIT", 0, 0.3f, z, 60, 1.8f);
                    f.particle("LARGE_SMOKE", 0, 0.3f, z, 30, 1.6f);
                }
            }
            float z = PIVOT + (side ? ARM : -ARM);
            // The beam leans toward whichever pan is lower
            float lean = (4.6f - y) / 4.6f;
            tilt += (side ? 1 : -1) * lean * 0.3f;
            put(f, pans[k], shake, y + rise, z);
            stretch(f, links[k], 0, 8.3f - lean * 1.0f + rise, z, shake, y + 0.55f + rise, z);
        }
        put(f, post, 0, rise, PIVOT);
        put(f, beam, 0, 8.3f + rise, PIVOT).rotX(tilt);
        put(f, chain, 0, -1.2f * (1 - smooth(t / 16f)), PIVOT);
        if (t == 4) f.notice("The dipping pan falls: hop the chain to the other end", 0xFFD040);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
