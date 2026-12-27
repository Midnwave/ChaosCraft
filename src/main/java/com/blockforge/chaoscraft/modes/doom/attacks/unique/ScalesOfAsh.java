package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import org.joml.Vector3f;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A great balance stands over the yard and coals rain into its two pans. Whichever side ends up
 * heavier burns, so count them as they fall. The more brands you owe, the more of them miss.
 */
class ScalesOfAsh extends DoomFree {
    private static final float WALL = 7.5f;
    private static final float DEEP = 6;
    private static final float BACK = 9;
    private static final float ARM = 5.5f;
    private static final float TOP = 8;
    private static final int MOST = 9;

    private Bone post, beam;
    private Bone[] pans, coals;
    private int rounds;
    /** For each round: the coals in order, each +1 for the right pan, -1 for the left, 0 for a miss. */
    private int[][] drops;
    private int[] heavy;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        int strays = Math.round(stage.option("strays")) + Math.min(2, stage.stacks(Brands.hottest(stage)));
        drops = new int[rounds][];
        heavy = new int[rounds];
        int first = stage.random.nextBoolean() ? 1 : -1;
        for (int k = 0; k < rounds; k++) {
            heavy[k] = k == 0 ? first : k == 1 ? -first : stage.random.nextBoolean() ? 1 : -1;
            int more = 4 + stage.random.nextInt(3);
            int fewer = more - 1 - stage.random.nextInt(2);
            java.util.List<Integer> list = new java.util.ArrayList<>();
            for (int i = 0; i < more; i++) list.add(heavy[k]);
            for (int i = 0; i < fewer; i++) list.add(-heavy[k]);
            for (int i = 0; i < strays; i++) list.add(0);
            java.util.Collections.shuffle(list, stage.random);
            drops[k] = list.stream().mapToInt(Integer::intValue).toArray();
        }

        post = bone();
        post.add(block("polished_blackstone", 0, 0.4f, 0, 3, 0.8f, 2));
        post.add(block("blackstone", 0, TOP / 2, 0, 0.9f, TOP, 0.9f));
        post.add(block("gold_block", 0, TOP + 0.5f, 0, 1.0f, 1.0f, 0.5f).rotZ(PI / 4));
        beam = bone();
        beam.add(block("iron_block", 0, 0, 0, ARM * 2 + 0.6f, 0.4f, 0.4f));
        beam.add(block("gold_block", -ARM, 0, 0, 0.6f, 0.6f, 0.6f));
        beam.add(block("gold_block", ARM, 0, 0, 0.6f, 0.6f, 0.6f));
        pans = new Bone[2];
        for (int s = 0; s < 2; s++) {
            pans[s] = bone();
            pans[s].add(block("waxed_copper_block", 0, -3.6f, 0, 3.8f, 0.25f, 1.6f));
            for (float x : new float[]{-1.8f, 1.8f}) {
                pans[s].add(Shapes.beam("iron_chain[axis=z]", new Vector3f(x, -3.5f, 0), new Vector3f(0, -0.2f, 0), 0.3f)
                        .ghost());
                pans[s].add(block("waxed_copper_block", x * 1.05f, -3.35f, 0, 0.15f, 0.4f, 1.6f));
            }
        }
        coals = new Bone[MOST * 2 + 5];
        for (int i = 0; i < coals.length; i++) {
            coals[i] = bone();
            coals[i].add(block("coal_block", 0, 0, 0, 0.6f, 0.6f, 0.6f));
            coals[i].add(block("orange_terracotta", 0, 0, 0, 0.45f, 0.45f, 0.66f).rotZ(PI / 4));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WALL, DEEP);
    }

    private int weighs() {
        return Math.max(90, ticks(stage.option("weigh-ticks")));
    }

    private int starts(int k) {
        return stage.warn() + k * (weighs() + 36);
    }

    private int verdict(int k) {
        return starts(k) + weighs();
    }

    @Override
    public int duration() {
        return verdict(rounds - 1) + 36;
    }

    /** The tick coal i of a round is let go; the last lands well before the verdict. */
    private int lets(int k, int i) {
        return starts(k) + 6 + i * (weighs() - 6 - 58) / Math.max(1, drops[k].length - 1);
    }

    private int round(int t) {
        int k = 0;
        while (k < rounds - 1 && t >= starts(k + 1)) k++;
        return k;
    }

    @Override
    protected void draw(int t, Frame f) {
        int k = round(t);
        int since = t - verdict(k);
        float rise = smooth(t / 20f);
        if (t == starts(k)) f.notice(k == 0 ? "Count the coals: the heavier side burns!" : "Weighing again!", 0xFFD84A);
        // The beam stays pinned until the very last moment
        float tip = clamp01((since + 8) / 8f) - clamp01((since - 20) / 12f);
        float tilt = heavy[k] * 0.3f * tip;
        f.bone(post).at(0, -(TOP + 1) * (1 - rise), BACK);
        f.bone(beam).at(0, TOP - (TOP + 1) * (1 - rise), BACK).rotZ(-tilt);
        float[][] ends = new float[2][];
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? -1 : 1;
            ends[s] = new float[]{side * ARM * cos(tilt), TOP - side * ARM * sin(tilt) - (TOP + 1) * (1 - rise)};
            f.bone(pans[s]).at(ends[s][0], ends[s][1], BACK);
        }

        int[] held = new int[2];
        int strayed = 0;
        for (Bone coal : coals) f.bone(coal).hide();
        for (int i = 0; i < drops[k].length; i++) {
            int gone = t - lets(k, i);
            if (gone < 0 || since > 24) continue;
            int side = drops[k][i];
            float fall = Math.min(1, gone / 14f);
            if (side == 0) {
                // A miss: it glances past the outside of a pan and lands behind
                int which = i % 2;
                int sign = which == 0 ? -1 : 1;
                if (gone > 30) continue;
                Frame.State coal = f.bone(coals[MOST * 2 + Math.min(4, strayed++)]);
                coal.visible = true;
                coal.at(sign * (ARM + 2.6f + fall * 0.6f), lerp(13, 0.4f, fall * fall), BACK + 1.6f).rotY(gone * 0.3).rotX(gone * 0.2);
                continue;
            }
            int s = side < 0 ? 0 : 1;
            int n = held[s]++;
            if (n >= MOST) continue;
            float x = ends[s][0] + (n % 5 - 2) * 0.68f + (n >= 5 ? 0.34f : 0);
            float rest = ends[s][1] - 3.17f + (n >= 5 ? 0.62f : 0);
            Frame.State coal = f.bone(coals[s * MOST + n]);
            coal.visible = true;
            coal.at(x, lerp(13, rest, fall * fall), BACK).rotY(n);
            if (gone == 14) {
                f.sound("block.copper.place", x, rest, BACK, 4f, 0.6f);
                f.particle("LAVA", x, rest + 0.3f, BACK, 3, 0.2f);
            }
        }

        // The middle always burns, so you must take a side
        if (t >= stage.warn() && t < verdict(rounds - 1) + 4) {
            if (since >= 0 && since < 4) {
                f.hit(new Hit.Rect(0, 0, 0.9f, DEEP + 1, 0, 0, 4));
                f.hit(new Hit.Rect(heavy[k] * 4.4f, 0, 3.5f, DEEP + 1, 0, 0, 4));
            }
        }
        if (t % 4 == 0 && since < 0) {
            f.warn(new Hit.Rect(0, 0, 0.9f, DEEP, 0, 0, 4), Brands.HOT);
            for (float z = -DEEP + 1; z < DEEP; z += 2) f.particle("SMALL_FLAME", 0, 0.2f, z, 3, 0.5f);
        }
        if (since < 0 && since > -40 && t % (since > -16 ? 4 : 8) == 0) {
            f.sound("block.note_block.hat", 0, 3, 0, 4f, 1.4f);
        }
        if (since == 0) {
            float x = heavy[k] * 4.4f;
            f.sound("block.anvil.land", heavy[k] * ARM, 3, BACK, 4f, 0.5f);
            f.sound("entity.blaze.shoot", x, 1, 0, 4f, 0.5f);
            for (float z = -DEEP + 1; z <= DEEP - 1; z += 2.5f) {
                f.particle("FLAME", x - 2, 0.6f, z, 16, 1.2f);
                f.particle("FLAME", x + 2, 0.6f, z, 16, 1.2f);
                f.particle("LAVA", x, 0.4f, z, 4, 1.5f);
            }
            if (k == rounds - 1) {
                for (Actor actor : stage.actors) {
                    if (actor.pos.x * heavy[k] < -1.3f && actor.distanceXZ(0, 0) < 16) stage.release(actor);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = round(t);
        if (t > verdict(k) + 3) return Coach.NONE;
        float x = -heavy[k] * 3.5f;
        float z = Brands.limit(me.pos.z, -DEEP + 1, DEEP - 1);
        return Coach.run(x, z, "The lighter side");
    }
}
