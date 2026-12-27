package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * An eye the size of a cart circles a lonely tomb. When it opens wide, have the stone between you and it,
 * then slip round as it moves on.
 */
final class TombCover extends ReflexHunt {
    private static final float ORBIT = 7, HIGH = 4.2f, BEHIND = 1.6f;

    private Bone eye, lid, shade;
    private Bone[] tombs;
    private final Vector3f[] spots = new Vector3f[2];
    private float[] bearing;
    private int looks, look, stones, first, stone = -1;

    @Override
    protected void build() {
        looks = count("looks");
        look = span(stage.option("look-ticks"), 32);
        stones = Math.min(count("stones"), looks);
        first = Math.max(14, stage.warn() - look + 14);
        bearing = new float[looks];

        tombs = bones(2);
        for (Bone tomb : tombs) {
            box(tomb, "cobbled_deepslate", 0, 1.3f, 0, 1.9f, 2.6f, 1.9f);
            box(tomb, "mossy_cobblestone", 0, 0.2f, 0, 2.2f, 0.4f, 2.2f);
            box(tomb, "polished_blackstone", 0, 2.7f, 0, 1.5f, 0.3f, 1.5f);
            box(tomb, "polished_blackstone", 0, 3.3f, 0, 0.3f, 1.0f, 0.3f);
            box(tomb, "polished_blackstone", 0, 3.45f, 0, 0.9f, 0.25f, 0.28f);
        }
        eye = bone();
        orb(eye, "smooth_quartz", 0, 0, 0, 1.1f);
        wheel(eye, "yellow_concrete", 0, 0, 1.08f, 0.6f, 0.1f);
        box(eye, "black_concrete", 0, 0, 1.18f, 0.22f, 0.8f, 0.06f);
        for (int i = 0; i < 5; i++) beam(eye, "red_concrete", 0, 0, 1.05f, sin(i * 1.26f) * 1.0f, cos(i * 1.26f) * 1.0f, 0.5f, 0.07f);
        lid = bone();
        box(lid, "nether_wart_block", 0, 0, 0, 2.3f, 1.2f, 0.3f);
        shade = bone();
        box(shade, "black_concrete", 0, 0.02f, 1.6f, 1.8f, 0.04f, 1.4f);
    }

    @Override
    public int duration() {
        return first + looks * look + 14;
    }

    private int index(int t) {
        return Math.max(0, Math.min(looks - 1, (t - first) / look));
    }

    private int stoneOf(int i) {
        return i * stones / looks;
    }

    private Vector3f eyeAt(Vector3f tomb, float angle) {
        return new Vector3f(tomb.x + sin(angle) * ORBIT, HIGH, tomb.z + cos(angle) * ORBIT);
    }

    /** Raises a tomb near the player and works out where the eye will stop for each look at it. */
    private void raise(int s) {
        stone = s;
        Actor prey = victim(s);
        float[] offset = polar(roll(0, TAU), roll(2.2f, 3.2f));
        float[] at = within(prey.pos.x + offset[0], prey.pos.z + offset[1], 5);
        spots[s % 2] = new Vector3f(at[0], 0, at[1]);
        // The first look at each stone comes from your own side of it
        float angle = TombCover.bearing(at[0], at[1], prey.pos.x, prey.pos.z) + roll(-0.7f, 0.7f);
        for (int i = 0; i < looks; i++) {
            if (stoneOf(i) != s) continue;
            bearing[i] = angle;
            angle += roll(1.8f, 2.6f) * (stage.random.nextBoolean() ? 1 : -1);
        }
    }

    @Override
    protected List<Hit> live(int t) {
        if (stone < 0 || t < first) return List.of();
        int i = index(t);
        int into = t - first - i * look;
        if (into < look - 4 || into >= look - 1) return List.of();
        Vector3f tomb = spots[stoneOf(i) % 2];
        return List.of(new Hit.Gaze(eyeAt(tomb, bearing[i]), 0, 0, 40));
    }

    @Override
    protected void step(int t, Frame f) {
        int i = index(t);
        int into = t - first - i * look;
        if (stoneOf(i) != stone && t >= Math.max(1, first - 12)) {
            raise(stoneOf(i));
            f.sound("block.stone.break", spots[stone % 2].x, 1, spots[stone % 2].z, 5, 0.5f);
        }
        if (stone < 0) {
            hide(f, eye, lid, shade, tombs[0], tombs[1]);
            return;
        }
        Vector3f tomb = spots[stone % 2];
        int raised = stone == 0 ? first - 12 : first + i * look;
        for (int k = 0; k < i && stone > 0 && stoneOf(i - k - 1) == stone; k++) raised -= look;
        float up = smooth((t - raised) / 10f);
        put(f, tombs[stone % 2], tomb.x, -4 * (1 - up), tomb.z);
        Vector3f old = spots[(stone + 1) % 2];
        Frame.State gone = f.bone(tombs[(stone + 1) % 2]);
        if (old == null || t - raised > 9) gone.hide();
        else gone.at(old.x, -4 * up, old.z);

        float previous = i > 0 && stoneOf(i - 1) == stone ? bearing[i - 1] : bearing[i] - 2;
        float turn = smooth(into / (look * 0.45f));
        float angle = previous + wrap(bearing[i] - previous) * turn;
        Vector3f at = eyeAt(tomb, angle);
        float rise = 1 - smooth(t / 20f);
        boolean opening = into >= look - 14;
        put(f, eye, at.x, at.y + rise * 8 + sin(t * 0.1f) * 0.15f, at.z).rotY(angle + PI)
                .scale(into >= look - 4 && into < look ? 1.25f : 1);
        float open = smooth((into - (look - 14)) / 8f) * (1 - smooth((into - look + 1) / 3f));
        put(f, lid, at.x - sin(angle) * 1.45f, at.y + rise * 8 + open * 1.7f, at.z - cos(angle) * 1.45f).rotY(angle);
        put(f, shade, tomb.x, 0, tomb.z).rotY(angle + PI);
        if (opening && into < look - 4 && t % 2 == 0) {
            f.dust(0xFFD020, at.x, at.y, at.z, 14, 1.4f, 1.8f);
        }
        if (into == look - 14) f.sound("block.bell.use", at.x, at.y, at.z, 5, 0.6f);
        if (into == look - 8) f.sound("block.note_block.pling", at.x, at.y, at.z, 4, 1.4f);
        if (into == look - 4) {
            f.sound("entity.guardian.attack", at.x, at.y, at.z, 5, 1.6f);
            for (int k = 1; k < 9; k++) {
                float go = k / 9f;
                f.particle("END_ROD", lerp(at.x, tomb.x, go), lerp(at.y, 1.5f, go), lerp(at.z, tomb.z, go), 3, 0.15f);
            }
            f.particle("FLASH", at.x, at.y, at.z, 1, 0);
        }
        if (t == 4) f.notice("Keep the tomb between you and the eye", 0xFFE060);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (stone < 0 || t < 6 || t >= first + looks * look) return Coach.NONE;
        int i = index(t);
        if (stoneOf(i) != stone) return Coach.NONE;
        Vector3f tomb = spots[stone % 2];
        return runTo(me, tomb.x - sin(bearing[i]) * BEHIND, tomb.z - cos(bearing[i]) * BEHIND, "Get behind the tomb");
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == tombs[0] || bone == tombs[1];
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
