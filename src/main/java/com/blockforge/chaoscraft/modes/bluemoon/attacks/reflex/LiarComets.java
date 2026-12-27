package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Two falls are marked at once, one on you and one all round you, but only one comet is real: it burns
 * and shrieks. The other is pale glass and falls in silence. Real one on you: step out. Real ones round
 * you: do not move.
 */
final class LiarComets extends Snap {
    private static final int ROUND = 6;
    private static final float RING = 2.6f;

    private static final class Fall {
        int at, lands;
        boolean around, aimed;
        float x, z, turn;
    }

    private Fall[] falls;
    private float middle, inner, outer;
    private Bone real, ghost;
    private final Bone[] littleReal = new Bone[ROUND], littleGhost = new Bone[ROUND];

    @Override
    protected void build() {
        middle = 1.4f * stage.size();
        inner = 1.55f * clamp(stage.size(), 0.9f, 1.3f);
        outer = Math.max(inner + 1.4f, stage.option("ring"));
        float time = stage.option("fall-ticks") / stage.speed();
        falls = new Fall[Math.round(stage.option("rounds"))];
        int t = stage.warn(), same = 0;
        boolean last = false;
        for (int i = 0; i < falls.length; i++) {
            Fall fall = new Fall();
            fall.around = i == 1 || i > 1 && stage.random.nextBoolean();
            // Never the same answer four times running
            if (i > 0 && same >= 2 && fall.around == last) fall.around = !last;
            same = i > 0 && fall.around == last ? same + 1 : 0;
            last = fall.around;
            fall.turn = stage.random.nextFloat() * TAU;
            fall.at = t;
            fall.lands = t + Math.max(15, Math.round(time * (1 - 0.2f * i / falls.length)));
            t = fall.lands + 9;
            falls[i] = fall;
        }
        float s = stage.size();
        real = comet(bone(), "sea_lantern", "blue_ice", "shroomlight", 0.75f * s);
        ghost = comet(bone(), "gray_stained_glass", "white_stained_glass", "white_stained_glass", 0.6f * s);
        for (int k = 0; k < ROUND; k++) {
            littleReal[k] = comet(bone(), "sea_lantern", "blue_ice", "shroomlight", 0.45f * s);
            littleGhost[k] = comet(bone(), "gray_stained_glass", "white_stained_glass", "white_stained_glass", 0.36f * s);
        }
        rail(fence(0));
    }

    private static Bone comet(Bone bone, String body, String skin, String tail, float radius) {
        orb(bone, body, radius * 0.8f, 0, 0, 0);
        bone.add(box(skin, 0.3f * radius, 0.4f * radius, 0, radius, radius, radius).rotY(0.5).rotX(0.6));
        for (int k = 1; k <= 4; k++) {
            float w = radius * (1.1f - k * 0.2f);
            bone.add(box(tail, 0, radius * (0.4f + k * 0.85f), 0, w, radius * 0.8f, w).rotY(k * 0.7));
        }
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5);
    }

    @Override
    public int duration() {
        return falls[falls.length - 1].lands + 22;
    }

    @Override
    protected void play(int t, Frame f) {
        Fall fall = null;
        for (Fall next : falls) {
            if (t >= next.at) fall = next;
        }
        if (fall == null) return;
        Hit centre;
        Hit around;
        if (!fall.aimed) {
            fall.aimed = true;
            fall.x = tx();
            fall.z = tz();
            centre = new Hit.Circle(fall.x, fall.z, middle, 0, 3);
            around = new Hit.Sector(fall.x, fall.z, inner, outer, -PI, PI, 0, 3);
            blow(t, fall.lands, 3, fall.around ? around : centre);
        }
        centre = new Hit.Circle(fall.x, fall.z, middle, 0, 3);
        around = new Hit.Sector(fall.x, fall.z, inner, outer, -PI, PI, 0, 3);
        // Both are marked alike: only the sky tells them apart
        if (t < fall.lands && (t == fall.at || t % 4 == 0)) {
            f.warn(centre, warningColour());
            f.warn(around, warningColour());
        }
        float u = clamp((t - fall.at) / (float) (fall.lands - fall.at), 0, 1);
        float y = 11 * (1 - u * u) + 0.5f;
        if (t < fall.lands + 2) {
            Bone big = fall.around ? ghost : real;
            on(f, big).at(fall.x, y, fall.z).rotY(t * 0.15);
            for (int k = 0; k < ROUND; k++) {
                float a = fall.turn + TAU * k / ROUND;
                float r = Math.min(RING, (inner + outer) / 2);
                on(f, fall.around ? littleReal[k] : littleGhost[k]).at(fall.x + sin(a) * r, y, fall.z + cos(a) * r).rotY(t * 0.2 + k);
                if (fall.around && t % 3 == 0 && k % 2 == t / 3 % 2) f.particle("SOUL_FIRE_FLAME", fall.x + sin(a) * r, y + 1, fall.z + cos(a) * r, 3, 0.2f);
            }
            if (!fall.around && t % 2 == 0) f.particle("SOUL_FIRE_FLAME", fall.x, y + 1.6f, fall.z, 8, 0.4f);
        }
        if (t == fall.at) f.sound("block.amethyst_block.chime", fall.x, 4, fall.z, 2, 0.8f);
        // Only the real one can be heard
        if (t == fall.at + 3) {
            float x = fall.around ? fall.x + sin(fall.turn) * RING : fall.x;
            float z = fall.around ? fall.z + cos(fall.turn) * RING : fall.z;
            f.sound("entity.ghast.warn", x, 4, z, 1.4f, fall.around ? 1.8f : 1.1f);
        }
        if (t == fall.lands) {
            if (fall.around) {
                for (int k = 0; k < ROUND; k++) {
                    float a = fall.turn + TAU * k / ROUND;
                    float r = Math.min(RING, (inner + outer) / 2);
                    f.particle("EXPLOSION", fall.x + sin(a) * r, 0.5f, fall.z + cos(a) * r, 1, 0.2f);
                    f.particle("SNOWFLAKE", fall.x + sin(a) * r, 0.6f, fall.z + cos(a) * r, 16, 0.6f);
                }
                f.sound("entity.generic.explode", fall.x, 0.5f, fall.z, 2.5f, 0.9f);
                f.sound("block.glass.break", fall.x, 0.5f, fall.z, 2.5f, 0.6f);
            } else {
                burst(f, fall.x, 0.5f, fall.z, 2.5f);
            }
        }
    }
}
