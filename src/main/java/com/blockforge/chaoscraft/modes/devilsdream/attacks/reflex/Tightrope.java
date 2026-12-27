package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The floor falls away but for one swaying rope, and the circus keeps throwing sabres along it. Balance,
 * jump the low ones, sneak under the high ones.
 */
final class Tightrope extends ReflexHunt {
    private static final float LONG = 9, FROM = 9;

    private Bone rope, chasm;
    private Bone[] sabres;
    private boolean[] high;
    private int clubs, gap, first, flight, end;
    private float width, sway, speed, period;
    private float[][] thrown;

    @Override
    protected void build() {
        clubs = count("clubs");
        gap = span(stage.option("gap-ticks"), 20);
        speed = 0.42f * pace();
        flight = (int) Math.ceil(FROM * 2 / speed);
        width = stage.option("rope") * Math.max(1, big());
        sway = stage.option("sway");
        period = Math.max(130, 160 / stage.speed());
        first = Math.max(2, stage.warn() - 8);
        end = first + clubs * gap + flight;
        high = new boolean[clubs];
        thrown = new float[clubs][];
        for (int i = 0; i < clubs; i++) {
            high[i] = i == 1 || i > 1 && stage.random.nextBoolean();
        }

        rope = bone();
        for (int i = 0; i < 18; i++) {
            box(rope, i % 2 == 0 ? "stripped_oak_wood" : "brown_wool", 0, 0.05f, i - 8.5f, 0.34f, 0.1f, 1.02f);
        }
        for (int side = -1; side <= 1; side += 2) {
            box(rope, "red_wool", side * width / 2, 0.03f, 0, 0.1f, 0.06f, 18);
            box(rope, "polished_blackstone", 0, 0.8f, side * (LONG + 0.3f), width + 0.4f, 1.6f, 0.4f);
            box(rope, "gold_block", 0, 1.75f, side * (LONG + 0.3f), 0.4f, 0.4f, 0.4f);
        }
        chasm = bone();
        for (int i = 0; i < 12; i++) {
            float z = -8.25f + i * 1.5f;
            for (int side = -1; side <= 1; side += 2) {
                float out = width / 2 + 0.7f + (i * 7 % 5) * 0.45f;
                box(chasm, "crying_obsidian", side * out, 0.02f, z, 0.5f, 0.04f, 0.9f);
                box(chasm, "black_concrete", side * (out + 1.6f), 0.02f, z + 0.6f, 1.6f, 0.04f, 1.1f);
            }
        }
        sabres = bones(4);
        for (Bone sabre : sabres) {
            box(sabre, "iron_block", 0, 0, 0, 0.55f, 0.14f, 4.2f);
            box(sabre, "gold_block", 0, 0, -2.3f, 0.9f, 0.3f, 0.3f);
            box(sabre, "red_concrete", 0, 0, -2.8f, 0.3f, 0.3f, 0.7f);
            sabre.add(part("iron_block", 0, 0, 2.25f, 0.4f, 0.14f, 0.4f).rotY(PI / 4));
        }
        hold(Fence.box(0, 0, 8, LONG));
    }

    @Override
    public int duration() {
        return end + 14;
    }

    /** Where the middle of the rope is. */
    private float middle(int t) {
        return t < stage.warn() ? 0 : sway * sin(TAU * (t - stage.warn()) / period);
    }

    @Override
    protected List<Hit> live(int t) {
        if (t < stage.warn() || t >= end) return List.of();
        float x = middle(t), out = width / 2 + 7;
        return List.of(new Hit.Rect(x - out, 0, 7, LONG + 1, 0, -1, 3),
                new Hit.Rect(x + out, 0, 7, LONG + 1, 0, -1, 3));
    }

    @Override
    protected void step(int t, Frame f) {
        int i = (t - first) / gap;
        if (t >= first && i < clubs && (t - first) % gap == 0) {
            Actor prey = victim(i);
            float z = Math.max(-LONG + 1, Math.min(LONG - 1, prey.pos.z + prey.velocity.z * 18));
            float side = stage.random.nextBoolean() ? 1 : -1;
            thrown[i] = new float[]{side, z};
            float low = high[i] ? NECK : -1, top = high[i] ? 2.7f : ANKLE;
            for (int k = 0; k < flight; k++) {
                float x = side * (FROM - speed * (k + 0.5f));
                threats.addUnmarked(new Hit.Rect(x, z, speed / 2 + 0.3f, 2.3f, 0, low, top), t + k + 1, 1);
            }
            f.sound("item.trident.throw", side * FROM, 1.5f, z, 5, high[i] ? 1.5f : 0.8f);
            f.sound("block.note_block.bit", side * FROM, 1.5f, z, 4, high[i] ? 1.9f : 0.6f);
        }
        float rise = smooth(t / 18f) * (1 - smooth((t - end) / 12f));
        float x = middle(t);
        put(f, rope, x, -0.4f * (1 - rise), 0);
        Frame.State deep = put(f, chasm, x, -1.5f * (1 - smooth((t - stage.warn() + 10) / 14f)), 0);
        if (t < stage.warn() - 10 || t >= end) deep.hide();
        for (int k = 0; k < sabres.length; k++) sabre(f, k, t);
        if (t < stage.warn() && t % 4 == 0 && t > 4) {
            float out = width / 2 + 5;
            for (int side = -1; side <= 1; side += 2) {
                f.warn(new Hit.Rect(side * out, 0, 5, LONG, 0, 0, 1), 0x8020C0);
            }
        }
        if (t >= stage.warn() && t < end && t % 3 == 0) {
            for (int side = -1; side <= 1; side += 2) {
                for (int n = 0; n < 5; n++) {
                    f.particle("PORTAL", x + side * (width / 2 + 0.6f + n % 3), 0.2f, -8 + (n * 4 + t / 3) % 16, 5, 0.6f);
                }
            }
        }
        if (t % 40 == 0 && t < end) f.sound("entity.phantom.ambient", x, 0, 0, 3, 0.5f);
        if (t == 4) f.notice("Get on the rope and keep your balance", 0xC080FF);
    }

    /** Shows the sabre in one slot of the pool, if one is flying. */
    private void sabre(Frame f, int slot, int t) {
        Frame.State state = f.bone(sabres[slot]);
        for (int i = clubs - 1; i >= 0; i--) {
            if (i % sabres.length != slot || thrown[i] == null) continue;
            int since = t - (first + i * gap) - 1;
            if (since >= flight) break;
            float side = thrown[i][0];
            state.at(side * (FROM - speed * (since + 0.5f)), high[i] ? 2.0f : 0.35f, thrown[i][1])
                    .rotZ(sin(t * 0.8f) * 0.06f);
            if (t % 2 == 0) {
                f.dust(high[i] ? 0x60D0FF : 0xFFD040, side * (FROM - speed * since), high[i] ? 2.0f : 0.35f,
                        thrown[i][1], 6, 0.5f, 1.2f);
            }
            return;
        }
        state.hide();
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < 6 || t >= end) return Coach.NONE;
        Coach coach = runTo(me, middle(t + 4), me.pos.z, "Stay on the rope");
        return reflexes(t, me, coach);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
