package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A giant balance stands over a chained-off yard. Weights drop into both pans; count them, because the
 * heavier pan slams down on whoever is under it. Later golden weights weigh nothing and black ones double.
 */
public class ScalesOfJudgement extends DodgeScript {
    private static final float REST_Y = 4.2f;
    private static final int IRON = 0, GOLD = 1, BLACK = 2;
    private static final int STAY = 12, RESET = 14;

    /** One weight: which pan, what it is, where on the pan, and when it is let go. */
    private record Weight(Bone bone, int round, int side, int kind, float x, float z, int at) {}

    private final Bone[] pans = new Bone[2];
    private final Bone[] links = new Bone[2];
    private Bone post, beam;
    private final List<Weight> weights = new ArrayList<>();
    private int rounds;
    private int[] starts, slams, heavy;
    private float half, deep;

    @Override
    protected void build() {
        half = 3.5f * stage.size();
        deep = 3f * stage.size();
        rounds = Math.round(stage.option("rounds"));
        starts = new int[rounds];
        slams = new int[rounds];
        heavy = new int[rounds];

        post = bone();
        IronWorks.box(post, "polished_blackstone_bricks", 0, 4.6f, deep + 1.4f, 1.1f, 9.2f, 1.1f);
        IronWorks.box(post, "netherite_block", 0, 0.4f, deep + 1.4f, 2.4f, 0.8f, 2.4f);
        IronWorks.box(post, "gold_block", 0, 9.6f, deep + 1.4f, 0.9f, 0.9f, 0.9f).rotZ(Math.PI / 4);
        IronWorks.beam(post, "polished_deepslate", 0, 8.8f, deep + 1.4f, 0, 8.8f, 0, 0.45f);
        beam = bone();
        IronWorks.box(beam, "waxed_copper_block", 0, 0, 0, half * 2, 0.45f, 0.45f);
        IronWorks.box(beam, "gold_block", 0, 0, 0, 0.8f, 0.8f, 0.7f).glow(0xFFD24A);
        for (int end = -1; end <= 1; end += 2) IronWorks.orb(beam, "gold_block", end * half, 0, 0, 0.35f);

        for (int side = 0; side < 2; side++) {
            pans[side] = bone();
            IronWorks.box(pans[side], "waxed_cut_copper", 0, 0.15f, 0, half * 2 - 0.2f, 0.3f, deep * 2);
            for (int edge = -1; edge <= 1; edge += 2) {
                IronWorks.box(pans[side], "waxed_copper_block", edge * (half - 0.2f), 0.45f, 0, 0.22f, 0.3f, deep * 2);
                IronWorks.box(pans[side], "waxed_copper_block", 0, 0.45f, edge * (deep - 0.12f), half * 2 - 0.2f, 0.3f, 0.22f);
            }
            links[side] = bone();
            for (int cx = -1; cx <= 1; cx += 2) {
                for (int cz = -1; cz <= 1; cz += 2) {
                    IronWorks.beam(links[side], "iron_chain[axis=z]", cx * (half - 0.3f), 0.05f, cz * (deep - 0.3f),
                            0, 1, 0, 0.3f);
                }
            }
        }

        int first = stage.random.nextBoolean() ? 0 : 1;
        int gap = Math.max(6, Math.round(stage.option("drop-ticks") / stage.speed()));
        int at = 0;
        for (int r = 0; r < rounds; r++) {
            heavy[r] = r == 0 ? first : stage.random.nextBoolean() ? 1 : 0;
            // Never the same side every time
            if (r == rounds - 1 && allSame(first)) heavy[r] = 1 - first;
            starts[r] = at;
            int rule = r == 0 ? 0 : 1 + (r - 1) % 2;
            List<int[]> drops = new ArrayList<>();
            for (int kind : load(rule, true)) drops.add(new int[]{heavy[r], kind});
            for (int kind : load(rule, false)) drops.add(new int[]{1 - heavy[r], kind});
            Collections.shuffle(drops, stage.random);
            int when = at + (r == 0 ? stage.warn() : 14);
            int[] placed = new int[2];
            for (int[] drop : drops) {
                int side = drop[0];
                int n = placed[side]++;
                float x = (n % 3 - 1) * half * 0.55f;
                float z = (n / 3 - 0.5f) * deep * 0.8f;
                weights.add(new Weight(weight(drop[1]), r, side, drop[1], x, z, when));
                when += gap;
            }
            slams[r] = when + Math.max(18, Math.round(22 / stage.speed())) + tip();
            at = slams[r] + STAY + RESET;
        }
        rail(fence(0));
    }

    private boolean allSame(int side) {
        for (int r = 1; r < rounds - 1; r++) if (heavy[r] != side) return false;
        return true;
    }

    /** What goes into the heavier or the lighter pan. The heavier one often holds fewer pieces. */
    private List<Integer> load(int rule, boolean heavier) {
        int iron, gold = 0, black = 0;
        if (rule == 0) {
            iron = heavier ? 4 : 2 + stage.random.nextInt(2);
        } else if (rule == 1) {
            iron = heavier ? 3 : 2;
            gold = heavier ? 0 : 2 + stage.random.nextInt(2);
        } else {
            iron = heavier ? 1 : 4;
            black = heavier ? 2 : 0;
        }
        List<Integer> load = new ArrayList<>();
        for (int i = 0; i < iron; i++) load.add(IRON);
        for (int i = 0; i < gold; i++) load.add(GOLD);
        for (int i = 0; i < black; i++) load.add(BLACK);
        return load;
    }

    private Bone weight(int kind) {
        Bone bone = bone();
        float s = (kind == BLACK ? 1.25f : 0.95f) * Math.min(1.3f, stage.size());
        String block = kind == GOLD ? "gold_block" : kind == BLACK ? "coal_block" : "iron_block";
        IronWorks.box(bone, block, 0, s * 0.4f, 0, s, s * 0.8f, s);
        IronWorks.box(bone, block, 0, s * 0.9f, 0, s * 0.6f, s * 0.2f, s * 0.6f);
        IronWorks.ring(bone, "netherite_block", s * 0.22f, 6, 0.1f, 0.3f, s * 1.1f);
        if (kind == GOLD) bone.parts.forEach(part -> part.glow(0xFFD24A));
        return bone;
    }

    private int tip() {
        return Math.max(6, Math.round(8 / stage.speed()));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, half * 2 - 0.5f, deep - 0.2f);
    }

    @Override
    public int duration() {
        return slams[rounds - 1] + STAY + RESET;
    }

    private int roundAt(int t) {
        int round = 0;
        while (round + 1 < rounds && t >= starts[round + 1]) round++;
        return round;
    }

    /** How high a pan hangs: it swings down fast, sits, then lifts back. */
    private float panY(int side, int t) {
        int r = roundAt(t);
        float down = clamp01((t - (slams[r] - tip())) / (float) tip());
        float back = smooth((t - slams[r] - STAY) / (float) RESET);
        float swing = down * down * (1 - back);
        return REST_Y + swing * (side == heavy[r] ? -REST_Y + 0.05f : 2.4f);
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        int r = roundAt(t);
        float rise = smooth(t / (warn * 0.6f));
        float lift = 9 * (1 - rise);

        f.bone(post).at(0, -10 * (1 - smooth(t / 16f)), 0);
        float left = panY(0, t);
        float right = panY(1, t);
        double tilt = Math.atan2((right - left) * 0.5, half * 2);
        f.bone(beam).at(0, 8.8f + lift, 0).rotZ(tilt);
        for (int side = 0; side < 2; side++) {
            float x = side == 0 ? -half : half;
            float y = side == 0 ? left : right;
            float top = 8.8f + (float) Math.sin(tilt) * x;
            f.bone(pans[side]).at(x, y + lift, 0);
            f.bone(links[side]).at(x, y + 0.3f + lift, 0).scale(1, Math.max(0.2f, top - y - 0.3f), 1);
        }

        for (Weight w : weights) {
            Frame.State state = f.bone(w.bone);
            if (w.round != r || t < w.at) {
                state.hide();
                continue;
            }
            float fall = clamp01((t - w.at) / 7f);
            float y = (w.side == 0 ? left : right) + 0.3f + 6 * (1 - fall * fall);
            float x = (w.side == 0 ? -half : half) + w.x;
            state.at(x, y, w.z);
            if (t > slams[r] + STAY + 6) state.hide();
            if (t == w.at + 7) {
                f.sound(w.kind == BLACK ? "block.anvil.land" : w.kind == GOLD ? "block.note_block.bell" : "block.iron.place",
                        x, y, w.z, 2.5f, w.kind == BLACK ? 0.5f : 1f);
            }
        }

        int slam = slams[r];
        if (t >= slam && t < slam + 3) {
            float x = heavy[r] == 0 ? -half : half;
            f.hit(new Hit.Rect(x, 0, half, deep, 0, 0, 3));
        }
        if (t == slam) {
            float x = heavy[r] == 0 ? -half : half;
            f.sound("item.mace.smash_ground_heavy", x, 0, 0, 3f, 0.6f);
            f.sound("block.anvil.land", x, 0, 0, 3f, 0.5f);
            f.particle("EXPLOSION", x, 0.5f, 0, 5, half * 0.6f);
            for (int i = -1; i <= 1; i++) f.particle("CAMPFIRE_COSY_SMOKE", x + i * half * 0.6f, 0.3f, deep, 6, 0.5f);
        }
        if (t == starts[r] + 1) {
            int rule = r == 0 ? 0 : 1 + (r - 1) % 2;
            f.notice(rule == 0 ? "Count! Stand under the LIGHTER pan"
                    : rule == 1 ? "Golden weights weigh NOTHING" : "Black weights weigh DOUBLE", 0xFFD24A);
            f.sound("block.bell.use", 0, 8, 0, 3f, 0.8f);
        }
        if (t == slam - tip()) f.sound("block.grindstone.use", 0, 8, 0, 3f, 0.5f);
        if (t % 5 == 0) {
            for (int k = -2; k <= 2; k++) f.dust(0xC8A04A, 0, 0.15f, k * deep / 2.2f, 1, 0, 1.2f);
        }
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = roundAt(t);
        float x = (heavy[r] == 0 ? 1 : -1) * half * 0.6f;
        return Coach.run(x, Math.max(-deep + 0.6f, Math.min(deep - 0.6f, me.pos.z)), "Under the lighter pan");
    }
}
