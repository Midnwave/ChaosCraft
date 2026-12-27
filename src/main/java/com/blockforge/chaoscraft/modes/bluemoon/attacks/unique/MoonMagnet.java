package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The sickness makes you a little moon, and moons pull. Stones lift all round you and fall inward, one
 * more for every dose you carry; slip out between them, then dodge the lump they make.
 */
final class MoonMagnet extends MoonDodge {
    private static final float YARD = 12;
    private static final float OUT = 6;

    private static final class Volley {
        int born, hang, fall;
        float x, z, turn;
        int stones;
        /** The lump's heading, once it has been let go. */
        float rollX, rollZ;
        boolean rolled;

        int meet() {
            return born + hang + fall;
        }
    }

    private final List<Volley> volleys = new ArrayList<>();
    private final Bone[] stones = new Bone[8];
    private Bone lump;
    private int count, period, hang, fall, next;

    @Override
    protected void build() {
        count = Math.round(stage.option("volleys"));
        hang = ticks(stage.option("hang-ticks"), 14);
        fall = ticks(22, 17);
        period = hang + fall + ticks(stage.option("rest-ticks"), 44);
        next = stage.warn();
        for (int i = 0; i < stones.length; i++) {
            stones[i] = bone();
            orb(stones[i], i % 2 == 0 ? "end_stone" : "blackstone", 0.65f, 0, 0, 0);
            stones[i].add(box("amethyst_block", 0, 0.35f, 0, 0.3f, 0.3f, 0.3f).rotY(PI / 4));
        }
        lump = bone();
        ball(lump, "tuff", 1.1f * stage.size(), 2, 0, 0, 0);
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    @Override
    public int duration() {
        return stage.warn() + count * period + 30;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= next && volleys.size() < count) {
            Volley v = new Volley();
            v.born = t;
            v.hang = hang;
            v.fall = fall;
            // Kept off the rim, so there is always room to get out on any side.
            float far = (float) Math.hypot(stage.target.pos.x, stage.target.pos.z);
            float keep = far > 6 ? 6 / far : 1;
            v.x = stage.target.pos.x * keep;
            v.z = stage.target.pos.z * keep;
            v.turn = stage.random.nextFloat() * TAU;
            v.stones = Math.min(stones.length, 5 + stage.stacks(stage.target));
            volleys.add(v);
            next = t + period;
            replan();
            f.sound("block.beacon.power_select", v.x, 2, v.z, 5f, 0.5f);
        }
        if (volleys.isEmpty()) return;
        Volley v = volleys.get(volleys.size() - 1);
        if (!v.rolled && t >= v.meet() + 2) {
            float dx = stage.target.pos.x - v.x, dz = stage.target.pos.z - v.z;
            float length = (float) Math.hypot(dx, dz);
            float a = length < 0.3f ? stage.random.nextFloat() * TAU : heading(dx, dz);
            v.rollX = sin(a);
            v.rollZ = cos(a);
            v.rolled = true;
            replan();
        }
    }

    private static float[] stoneAt(Volley v, int i, float gone) {
        float a = v.turn + TAU * i / v.stones, r = OUT * (1 - gone);
        return new float[]{v.x + sin(a) * r, v.z + cos(a) * r};
    }

    /** How far the lump has rolled, or a negative number while it is not moving. */
    private float rolled(Volley v, int t) {
        float gone = (t - v.meet() - 20) * 0.45f;
        return v.rolled && gone >= 0 && gone <= 11 ? gone : -1;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Volley v : volleys) {
            int since = t - v.born - v.hang;
            if (since >= 0 && since < v.fall) {
                float u = since / (float) v.fall;
                for (int i = 0; i < v.stones; i++) {
                    float[] at = stoneAt(v, i, u * u * 0.4f + u * 0.6f);
                    hits.add(new Hit.Circle(at[0], at[1], 0.6f, 0, 2.6f));
                }
            }
            if (t >= v.meet() && t < v.meet() + 3) hits.add(new Hit.Circle(v.x, v.z, 2.4f, 0, 3));
            float gone = rolled(v, t);
            if (gone >= 0) {
                hits.add(new Hit.Circle(v.x + v.rollX * gone, v.z + v.rollZ * gone, 1.1f, 0, 2.6f));
            }
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        Volley v = volleys.isEmpty() ? null : volleys.get(volleys.size() - 1);
        for (int i = 0; i < stones.length; i++) {
            if (v == null || i >= v.stones || t >= v.meet()) {
                f.bone(stones[i]).hide();
                continue;
            }
            int since = t - v.born - v.hang;
            float u = clamp(since / (float) v.fall, 0, 1);
            float[] at = stoneAt(v, i, u * u * 0.4f + u * 0.6f);
            float lift = smooth((t - v.born) / (float) v.hang);
            f.bone(stones[i]).at(at[0], -0.5f + 1.7f * lift, at[1]).rotX(t * 0.1 + i).rotY(t * 0.07);
            if (since < 0 && t % 4 == 0) {
                dustLine(f, VIOLET, at[0], 1.2f, at[1], v.x, 1.2f, v.z, 9);
            }
        }
        if (v != null) {
            if (since(v, t) == 0) f.sound("entity.breeze.shoot", v.x, 1, v.z, 4f, 0.5f);
            if (t < v.meet() && t % 5 == 0) dustRing(f, BLOOD, v.x, 0.15f, v.z, 2.4f, 18);
            if (t == v.meet()) {
                burst(f, v.x, 1.2f, v.z, 2.4f);
                f.sound("block.anvil.land", v.x, 1, v.z, 4f, 0.7f);
            }
        }
        float gone = v == null ? -1 : rolled(v, t);
        if (v != null && t >= v.meet() && t < v.meet() + 20) {
            f.bone(lump).at(v.x, 1.2f, v.z).scale(1 + 0.08f * sin(t)).rotY(t * 0.3);
            if (v.rolled && t % 3 == 0) {
                dustLine(f, BLOOD, v.x, 0.2f, v.z, v.x + v.rollX * 11, 0.2f, v.z + v.rollZ * 11, 18);
            }
        } else if (gone >= 0) {
            f.bone(lump).at(v.x + v.rollX * gone, 1.2f, v.z + v.rollZ * gone).rotY(heading(v.rollX, v.rollZ))
                    .rotX(gone * 0.9);
            f.particle("CLOUD", v.x + v.rollX * gone, 0.2f, v.z + v.rollZ * gone, 3, 0.4f);
        } else {
            f.bone(lump).hide();
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    private static int since(Volley v, int t) {
        return t - v.born - v.hang;
    }
}
