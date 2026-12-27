package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A ball of iron slams down at the edge of a chained-off yard and sends out rings: orange at your
 * ankles, purple at your head. Then it lifts, comes down somewhere else and does it again.
 */
public class RingRipple extends DodgeScript {
    private static final int SEGMENTS = 26;
    private static final float SOURCE = 10;
    private static final float REACH = 22;
    private static final float YARD = 8;

    private Bone ball, chain, marker;
    /** The sets of blocks that draw rings, and which set each ring uses: a set is reused once its ring is gone. */
    private Bone[][] rings;
    private int[][] slot;
    private boolean[][] high;
    private int[][] starts;
    private float[][] sources;

    @Override
    protected void build() {
        int volleys = Math.round(stage.option("volleys"));
        int count = Math.round(stage.option("rings"));
        slot = new int[volleys][count];
        high = new boolean[volleys][count];
        starts = new int[volleys][count];
        sources = new float[volleys][];
        double side = 0;
        int at = stage.warn();
        for (int v = 0; v < volleys; v++) {
            if (v > 0) side += (stage.random.nextBoolean() ? 1 : -1) * Math.PI / 2;
            sources[v] = new float[]{sin(side) * SOURCE, cos(side) * SOURCE};
            for (int r = 0; r < count; r++) {
                high[v][r] = r > 0 && (r == count - 1 || stage.random.nextBoolean());
                starts[v][r] = at;
                // Never so close together that one jump would have to clear two of them
                at += Math.max(14, Math.round((16 + stage.random.nextInt(6)) / Math.max(1, stage.speed())));
            }
            // The last ring has to leave the yard before the ball lands somewhere else
            at += (int) Math.ceil((SOURCE + YARD) / ringSpeed()) + 6;
        }
        buildRings();
        ball = bone().addAll(Shapes.orb("netherite_block", 1.4f * stage.size()));
        ball.addAll(Shapes.ring("iron_block", 1.55f * stage.size(), 18, 0.25f, 0.45f, 0));
        ball.parts.forEach(Part::ghost);
        chain = bone().addAll(Shapes.chain(new Vector3f(0, 0, 0), new Vector3f(0, 8, 0), 0.25f));
        chain.parts.forEach(Part::ghost);
        marker = bone().addAll(Shapes.ring("orange_stained_glass", 2f, 20, 0.35f, 0.08f, 0.06f));
        marker.parts.forEach(Part::ghost);
        rail(fence(0));
    }

    /** One set of each colour for as many rings of that colour as are ever rolling together. */
    private void buildRings() {
        List<Bone[]> sets = new ArrayList<>();
        List<boolean[]> colours = new ArrayList<>();
        List<Integer> freeAt = new ArrayList<>();
        int lasts = (int) Math.ceil(REACH / ringSpeed()) + 1;
        for (int v = 0; v < starts.length; v++) {
            for (int r = 0; r < starts[v].length; r++) {
                boolean tall = high[v][r];
                int use = 0;
                while (use < sets.size() && (colours.get(use)[0] != tall || freeAt.get(use) > starts[v][r])) use++;
                if (use == sets.size()) {
                    Bone[] set = new Bone[SEGMENTS];
                    for (int i = 0; i < SEGMENTS; i++) {
                        set[i] = bone();
                        set[i].add(Part.box(tall ? "purple_concrete" : "orange_concrete", 0, 0, 0,
                                0.45f, tall ? 0.55f : 0.5f, 1f).ghost());
                        set[i].add(Part.box("iron_block", 0, tall ? -0.3f : 0.28f, 0, 0.3f, 0.12f, 1f).ghost());
                    }
                    sets.add(set);
                    colours.add(new boolean[]{tall});
                    freeAt.add(0);
                }
                freeAt.set(use, starts[v][r] + lasts);
                slot[v][r] = use;
            }
        }
        rings = sets.toArray(Bone[][]::new);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float ringSpeed() {
        return 0.42f * stage.speed();
    }

    private float radiusOf(int volley, int ring, int t) {
        return (t - starts[volley][ring]) * ringSpeed();
    }

    @Override
    public int duration() {
        int[] last = starts[starts.length - 1];
        return last[last.length - 1] + (int) Math.ceil(REACH / ringSpeed()) + 4;
    }

    @Override
    protected void frame(int t, Frame f) {
        int count = starts[0].length;
        // The ball belongs to the newest volley that is about to land or has landed
        int volley = 0;
        while (volley + 1 < starts.length && t >= starts[volley + 1][0] - 20) volley++;
        int lands = starts[volley][0];
        int falls = volley == 0 ? lands : 20;
        float fall = clamp01((t - (lands - falls)) / (float) falls);
        float height = 1f + 15f * (1 - fall * fall);
        float x = sources[volley][0], z = sources[volley][1];
        f.bone(ball).at(x, height, z).rotY(t * 0.15);
        f.bone(chain).at(x, height + 1f, z);
        if (t >= lands) f.bone(chain).hide();
        f.bone(marker).at(x, 0, z).scale(t < lands ? 1f + 0.15f * sin(t * 0.6) : 0);
        if (t == lands - falls) f.sound("block.chain.break", x, 8, z, 3f, 0.5f);
        if (t == lands) {
            f.sound("item.mace.smash_ground_heavy", x, 1, z, 3f, 0.8f);
            f.particle("EXPLOSION", x, 0.5f, z, 4, 1.5f);
        }

        for (Bone[] set : rings) {
            for (Bone segment : set) f.bone(segment).hide();
        }
        for (int v = 0; v < starts.length; v++) {
            for (int r = 0; r < count; r++) {
                float radius = radiusOf(v, r, t);
                boolean live = radius > 0 && radius < REACH;
                float y = high[v][r] ? 1.9f : 0.3f;
                float length = (float) (2 * Math.PI * Math.max(radius, 0.1f) / SEGMENTS) * 1.08f;
                for (int i = 0; i < SEGMENTS && live; i++) {
                    Frame.State state = f.bone(rings[slot[v][r]][i]);
                    state.visible = true;
                    double a = 2 * Math.PI * i / SEGMENTS;
                    state.at(sources[v][0] + cos(a) * radius, y, sources[v][1] + sin(a) * radius)
                            .rotY(-a).scale(1, 1, length);
                }
                // The hit list keeps the same length every tick, so sweeping stays matched
                f.hit(live ? new Hit.Ring(sources[v][0], sources[v][1], radius, 0.45f,
                        high[v][r] ? 1.62f : 0, high[v][r] ? 2.2f : 0.55f)
                        : new Hit.Ring(0, -1000, 0, 0, 0, 0));
                if (t == starts[v][r]) {
                    f.sound(high[v][r] ? "block.bell.use" : "block.note_block.basedrum", sources[v][0], 1,
                            sources[v][1], 3f, high[v][r] ? 1.5f : 0.6f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int v = 0; v < starts.length; v++) {
            float distance = me.distanceXZ(sources[v][0], sources[v][1]);
            for (int r = 0; r < starts[v].length; r++) {
                float radius = radiusOf(v, r, t);
                if (radius < -1 || radius >= REACH) continue;
                float ahead = distance - radius;
                if (high[v][r] && Math.abs(ahead) < 1.5f) return Coach.duck();
                if (!high[v][r]) {
                    float ticks = (ahead - 0.55f) / ringSpeed();
                    if (ticks <= 2.6f && ahead > -0.2f) return Coach.jumpNow();
                }
            }
        }
        return new Coach(null, null, false, false, false, "Jump orange, sneak under purple");
    }
}
