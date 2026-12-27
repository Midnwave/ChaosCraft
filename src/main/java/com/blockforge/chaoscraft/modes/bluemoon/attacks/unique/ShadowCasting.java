package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon circles low, so every body throws a long shadow away from it. The runes it woke only burn out
 * under a shadow: stand between the moon and a rune. The moonsick, being barely there, cast longer ones.
 */
final class ShadowCasting extends MoonJob {
    private static final float MOON_OUT = 15, MOON_UP = 10, RUNE = 1.3f, RING_SPEED = 0.36f, OUT = 6.5f;

    private final List<Integer> rings = new ArrayList<>();
    private final Bone[] shadows = new Bone[4];
    private Bone moon, henge;
    private Bone[] runes, spent;
    private float[][] spots;
    private int count, need, filled, at, gap, nextRing;
    private float a0, pace;

    @Override
    protected void make() {
        count = Math.round(stage.option("runes"));
        need = ticks(stage.option("hold-ticks"), 20);
        gap = ticks(stage.option("ring-gap-ticks"), 30);
        nextRing = stage.warn() + 30;
        a0 = stage.random.nextFloat() * TAU;
        pace = (stage.random.nextBoolean() ? 1 : -1) * 0.006f * stage.option("moon-speed") * stage.speed();
        float turn = stage.random.nextFloat() * TAU;
        spots = new float[count][];
        runes = new Bone[count];
        spent = new Bone[count];
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, OUT, turn);
            runes[i] = bone();
            ring(runes[i], "amethyst_block", RUNE, 16, 0.25f, 0.12f, 0.07f);
            runes[i].add(box("sea_lantern", 0, 0.05f, 0, 0.3f, 0.06f, 1.5f));
            runes[i].add(box("sea_lantern", 0, 0.055f, 0, 1.5f, 0.06f, 0.3f));
            runes[i].add(box("pearlescent_froglight", 0, 0.06f, 0, 0.75f, 0.07f, 0.75f).rotY(PI / 4));
            spent[i] = bone();
            ring(spent[i], "blackstone", RUNE, 16, 0.25f, 0.1f, 0.05f);
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "light_blue_concrete", "blue_concrete", 2.6f * stage.size(), 70);
        henge = UniqueKit.henge(bone(), 14, 12);
        for (int i = 0; i < shadows.length; i++) {
            shadows[i] = bone();
            shadows[i].add(box("black_concrete", 0, 0.03f, 0.75f, 0.45f, 0.03f, 1.1f));
            shadows[i].add(box("black_concrete", 0, 0.035f, 1.75f, 0.8f, 0.03f, 1f));
            shadows[i].add(box("black_concrete", 0, 0.04f, 2.75f, 0.55f, 0.03f, 0.55f).rotY(PI / 4));
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return Math.round((count * (stage.option("hold-ticks") + 110) + 220) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Cast your shadow over the glowing rune";
    }

    private float[] moonAt(int t) {
        float a = a0 + pace * Math.max(0, t - stage.warn());
        return new float[]{sin(a) * MOON_OUT, cos(a) * MOON_OUT};
    }

    /** How long the shadow of someone is: longer the lighter the moon has made them. */
    private float length(Actor actor) {
        return (3 + 0.5f * Math.min(3, stage.stacks(actor))) * clamp(stage.size(), 0.9f, 1.2f);
    }

    /** The far end of someone's shadow. */
    private float[] tip(Actor actor, int t) {
        float[] m = moonAt(t);
        float dx = actor.pos.x - m[0], dz = actor.pos.z - m[1];
        float d = Math.max(0.1f, (float) Math.hypot(dx, dz)), l = length(actor);
        return new float[]{actor.pos.x + dx / d * l, actor.pos.z + dz / d * l};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || at >= count) return;
        if (t >= nextRing) {
            rings.add(t + 14);
            nextRing = t + gap;
            replan();
            f.sound("block.respawn_anchor.charge", spots[at][0], 1, spots[at][1], 3f, 1.2f);
        }
        boolean covering = false;
        for (Actor actor : stage.actors) {
            float[] tip = tip(actor, t);
            covering |= actor.air < 1.3f && far(tip[0], tip[1], spots[at][0], spots[at][1]) <= RUNE;
        }
        if (!covering) return;
        if (filled % 8 == 0) f.sound("block.amethyst_block.chime", spots[at][0], 1, spots[at][1], 3f, 0.7f + filled / (float) need);
        if (++filled < need) return;
        chime(f, spots[at][0], 0.6f, spots[at][1], 4f, 1.7f);
        f.particle("TOTEM_OF_UNDYING", spots[at][0], 0.5f, spots[at][1], 30, 0.8f);
        filled = 0;
        at++;
        rings.clear();
        nextRing = t + 28;
        replan();
        if (at < count) f.notice(at + " of " + count + " runes dark", GOLD);
    }

    @Override
    protected boolean done() {
        return at >= count;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        if (at >= count) return hits;
        for (int born : rings) {
            float r = (t - born) * RING_SPEED;
            if (r >= 0 && r < 9) hits.add(new Hit.Ring(spots[at][0], spots[at][1], r, 0.4f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float[] m = moonAt(t);
        float up = MOON_UP * rise + 2 + (succeeded() ? (t - succeededAt()) * 0.5f : 0);
        f.bone(moon).at(m[0], up, m[1]).rotY(heading(-m[0], -m[1]));
        f.bone(henge).at(0, -4 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1];
            boolean live = i >= at && !succeeded();
            if (live) {
                f.bone(runes[i]).at(x, i == at ? 0.02f : -0.04f, z).rotY(i == at ? t * 0.04 : 0);
                f.bone(spent[i]).hide();
            } else {
                f.bone(runes[i]).hide();
                f.bone(spent[i]).at(x, 0, z);
            }
        }
        if (!succeeded() && at < count) {
            float x = spots[at][0], z = spots[at][1];
            f.prop("flame", "end_crystal", x, 0.3f + 0.15f * sin(t * 0.2), z, t * 0.05f, 0.7f);
            if (t % 4 == 0) {
                dustRing(f, VIOLET, x, 0.2f, z, RUNE, 20);
                for (int i = 0; i < filled * 16 / Math.max(1, need); i++) {
                    float a = TAU * i / 16;
                    f.particle("END_ROD", x + sin(a) * 0.8f, 0.5f, z + cos(a) * 0.8f, 1, 0);
                }
                dustLine(f, FROST, m[0] * 0.75f, up * 0.75f, m[1] * 0.75f, x, 0.3f, z, 10);
            }
        }
        int slot = 0;
        for (Actor actor : stage.actors) {
            if (slot >= shadows.length || succeeded()) break;
            float yaw = heading(actor.pos.x - m[0], actor.pos.z - m[1]);
            f.bone(shadows[slot++]).at(actor.pos.x, 0, actor.pos.z).rotY(yaw).scale(1, 1, length(actor) / 3);
            if (t % 4 == 0) {
                float[] tip = tip(actor, t);
                f.dust(VIOLET, tip[0], 0.2f, tip[1], 5, 0.25f, 1.3f);
            }
        }
        for (int i = slot; i < shadows.length; i++) f.bone(shadows[i]).hide();
        for (Hit hit : hurting(t)) {
            if (hit instanceof Hit.Ring r && t % 2 == 0 && r.radius() > 0.4f) {
                dustRing(f, TIDE, r.x(), 0.3f, r.z(), r.radius(), Math.min(40, Math.round(r.radius() * 6)));
            }
        }
        if (succeeded() && t == succeededAt() + 1) {
            UniqueKit.relieve(stage);
            f.notice("The sickness leaves with your shadow", GOLD);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 5);
        if (t == 2) f.sound("entity.elder_guardian.curse", 0, 8, 0, 3f, 1.6f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (at >= count) return Coach.NONE;
        float[] m = moonAt(t + 4);
        float dx = spots[at][0] - m[0], dz = spots[at][1] - m[1];
        float d = Math.max(0.1f, (float) Math.hypot(dx, dz)), l = length(me);
        return Coach.run(spots[at][0] - dx / d * l, spots[at][1] - dz / d * l, "Put your shadow on the rune");
    }
}
