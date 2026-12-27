package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyZone;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The sports day firework show comes down a bit low. Each volley paints a picture on the field where
 * you are heading: find the space between the sparks.
 */
class SportsFireworks extends ToyZone {
    private static final float HALF = 9f;

    /** Each picture is a list of spots, in steps from its middle. */
    private static final float[][][] PICTURES = {
            // cross
            {{0, 0}, {0, 2}, {0, 4}, {0, -2}, {0, -4}, {2, 0}, {4, 0}, {-2, 0}, {-4, 0}},
            // ring with a dot
            {{0, 0}, {4, 0}, {3.5f, 2}, {2, 3.5f}, {0, 4}, {-2, 3.5f}, {-3.5f, 2}, {-4, 0}, {-3.5f, -2}, {-2, -3.5f},
                    {0, -4}, {2, -3.5f}, {3.5f, -2}},
            // stripes
            {{-3.5f, -3}, {-3.5f, -1}, {-3.5f, 1}, {-3.5f, 3}, {0, -3}, {0, -1}, {0, 1}, {0, 3}, {3.5f, -3},
                    {3.5f, -1}, {3.5f, 1}, {3.5f, 3}},
            // smiley
            {{-1.6f, 1.8f}, {1.6f, 1.8f}, {-3.2f, -0.6f}, {-2, -2.2f}, {0, -3}, {2, -2.2f}, {3.2f, -0.6f}, {0, 0},
                    {-4.4f, 2.2f}, {4.4f, 2.2f}},
            // checks
            {{0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}, {3, 3}, {-3, 3}, {3, -3}, {-3, -3}},
    };
    private static final String[] NAMES = {"Cross!", "Ring!", "Stripes!", "Smiley!", "Checks!"};

    private Bone stands;
    private Bone[] flags;
    private int volleys, gap, fuse;
    private float spark;
    private float[][][] spots;
    private int[] picture;
    private float[] turned;

    @Override
    protected void build() {
        rail(Fence.box(0, 0, HALF, HALF));
        volleys = Math.round(stage.option("volleys"));
        gap = beat(stage.option("gap-ticks"), 36);
        fuse = beat(stage.option("fall-ticks"), 26);
        spark = stage.option("spark-size") * stage.size();
        spots = new float[volleys][][];
        picture = new int[volleys];
        turned = new float[volleys];
        int last = -1;
        for (int i = 0; i < volleys; i++) {
            int next = stage.random.nextInt(PICTURES.length);
            if (next == last) next = (next + 1) % PICTURES.length;
            picture[i] = last = next;
            turned[i] = stage.random.nextInt(4) * (float) Math.PI / 4;
        }

        stands = bone();
        for (int k = -1; k <= 1; k += 2) {
            for (int step = 0; step < 3; step++) {
                stands.add(Toy.box(step % 2 == 0 ? "smooth_stone" : "stone", k * (10.6f + step * 0.9f), 0.35f + step * 0.5f, 0,
                        0.9f, 0.7f + step, 14));
            }
        }
        flags = new Bone[8];
        for (int i = 0; i < flags.length; i++) {
            flags[i] = bone();
            flags[i].add(Toy.box("stripped_birch_log", 0, 1.6f, 0, 0.18f, 3.2f, 0.18f));
            flags[i].add(Toy.box(Toy.BRIGHT[i].replace("concrete", "wool"), 0.55f, 2.8f, 0, 0.95f, 0.65f, 0.08f));
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private int start(int i) {
        return stage.warn() + i * gap;
    }

    @Override
    public int duration() {
        return start(volleys - 1) + fuse + 50;
    }

    /** Lays the volley's picture out around the player it is aimed at, one spot right on them. */
    private void aim(int v) {
        Actor p = stage.actors.get(v % stage.actors.size());
        Vector3f at = ahead(p, fuse / 2, Fence.box(0, 0, HALF, HALF));
        float[][] shape = PICTURES[picture[v]];
        float c = cos(turned[v]);
        float s = sin(turned[v]);
        float[] anchor = shape[stage.random.nextInt(shape.length)];
        float ox = at.x - (anchor[0] * c - anchor[1] * s);
        float oz = at.z - (anchor[0] * s + anchor[1] * c);
        spots[v] = new float[shape.length][];
        for (int i = 0; i < shape.length; i++) {
            spots[v][i] = new float[]{ox + shape[i][0] * c - shape[i][1] * s, oz + shape[i][0] * s + shape[i][1] * c};
        }
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int v = 0; v < volleys; v++) {
            int land = start(v) + fuse;
            if (spots[v] == null || t < land || t >= land + 3) continue;
            for (float[] s : spots[v]) {
                if (Math.abs(s[0]) < HALF + 1 && Math.abs(s[1]) < HALF + 1) {
                    hits.add(new Hit.Circle(s[0], s[1], spark, 0, 2.4f));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int v = 0; v < volleys; v++) if (t == start(v)) aim(v);
        float down = sunk(t);
        f.bone(stands).at(0, -down, 0);
        for (int i = 0; i < flags.length; i++) {
            float x = -10 + 20 * (i % 4) / 3f;
            float z = i < 4 ? 10.6f : -10.6f;
            f.bone(flags[i]).at(x, -down, z).rotY(sin(t * 0.12 + i) * 0.4);
        }
        int props = 0;
        for (int v = 0; v < volleys; v++) {
            if (spots[v] == null) continue;
            int since = t - start(v);
            int colour = Toy.SPARKS[v * 3 % Toy.SPARKS.length];
            if (since == 0) {
                f.sound("entity.firework_rocket.launch", 0, 3, 0, 4f, 0.8f);
                f.notice(NAMES[picture[v]], 0xFFD84A);
            }
            if (since >= 0 && since < fuse) {
                float u = since / (float) fuse;
                for (int i = 0; i < spots[v].length && props < 30; i++) {
                    float[] s = spots[v][i];
                    if (Math.abs(s[0]) >= HALF + 1 || Math.abs(s[1]) >= HALF + 1) continue;
                    // Up from the far end of the field, over, and down onto its spot
                    float x = lerp(s[0] * 0.3f, s[0], smooth(u * 1.3f));
                    float z = lerp(13, s[1], smooth(u * 1.3f));
                    float y = u < 0.6f ? 1 + 11 * smooth(u / 0.6f) : 12 - 11.5f * smooth((u - 0.6f) / 0.4f);
                    f.prop("r" + v % 2 + "_" + i, "item:firework_rocket", x, y, z, t * 25, 1.5f);
                    props++;
                    if (since % 3 == 0) f.dust(colour, x, y - 0.3f, z, 1, 0.1f, 1.3f);
                    mark(f, t, new Hit.Circle(s[0], s[1], spark, 0, 2.4f));
                }
            } else if (since == fuse) {
                f.sound("entity.firework_rocket.large_blast", 0, 2, 0, 4f, 1.1f);
                f.sound("entity.firework_rocket.twinkle", 0, 2, 0, 3f, 1f);
                for (float[] s : spots[v]) {
                    f.dust(colour, s[0], 0.8f, s[1], 20, spark * 0.6f, 2f);
                    f.particle("FIREWORK", s[0], 0.6f, s[1], 8, spark * 0.5f);
                }
            } else if (since > fuse && since < fuse + 14 && since % 4 == 0) {
                for (float[] s : spots[v]) f.particle("END_ROD", s[0], 0.4f, s[1], 1, spark * 0.5f);
            }
        }
        if (t == duration() - 30) {
            Toy.confetti(f, 0, 4, 0, 25);
            f.notice("What a show!", 0x80FF80);
        }
        cheer(t, f);
    }
}
