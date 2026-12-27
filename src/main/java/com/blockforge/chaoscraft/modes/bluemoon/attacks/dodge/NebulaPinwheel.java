package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A small galaxy lands and turns. Walk in the dark lane between two spiral arms, keep off its burning
 * core, and be ready for it to stop and spin the other way.
 */
final class NebulaPinwheel extends ZoneScript {
    private static final float IN = 2f, OUT = 9f, CURL = 0.26f, YARD = 8.5f;
    private static final int PIECES = 3;
    private static final float CENTRE = 4;

    private Bone core;
    private Bone[] arms;
    private float[] angle;
    private int active, flip;

    @Override
    protected void build() {
        int count = Math.round(stage.option("arms"));
        active = Math.round(stage.option("active-ticks"));
        arms = new Bone[count];
        String[] blocks = {"purple_stained_glass", "blue_stained_glass", "amethyst_block", "sea_lantern", "magenta_stained_glass"};
        for (int a = 0; a < count; a++) {
            arms[a] = bone();
            for (int i = 0; i < 30; i++) {
                float r = IN + (OUT - IN) * i / 29f;
                float turn = CURL * (r - IN);
                float side = 0.75f - i * 0.012f;
                float y = 0.35f + 0.55f * (i % 3) / 2f + (i % 7 == 0 ? 0.5f : 0);
                String block = blocks[stage.random.nextInt(blocks.length)];
                arms[a].add(Lunar.box(block, sin(turn) * r, y, cos(turn) * r, side, side, side)
                        .rotY(stage.random.nextFloat() * 3).rotX(stage.random.nextFloat()));
                if (i % 3 == 1) {
                    arms[a].add(Lunar.box("blue_stained_glass", sin(turn) * r, 0.12f, cos(turn) * r, 1f, 0.12f, 1.2f).rotY(turn));
                }
            }
        }
        core = bone();
        Lunar.orb(core, "pearlescent_froglight", 0.7f * stage.size(), 0, 0.9f, 0);
        Lunar.orb(core, "purple_stained_glass", 1.05f * stage.size(), 0, 0.9f, 0);
        Lunar.ghosts(core, Shapes.ring("amethyst_block", 1.6f * stage.size(), 18, 0.22f, 0.22f, 0.3f));
        spin();
        rail(fence(0));
    }

    private void spin() {
        angle = new float[duration() + 50];
        float way = stage.random.nextBoolean() ? 1 : -1;
        // Two arms leave more floor between them, so they turn a little faster
        float pace = (arms.length < 3 ? 0.037f : 0.03f) * Math.min(arms.length < 3 ? 1.3f : 1.5f, stage.speed());
        flip = stage.warn() + active / 2 + stage.random.nextInt(30) - 15;
        // Never turn back before the arms have swept every part of the floor once
        flip = Math.max(flip, stage.warn() + 10 + (int) Math.ceil(Lunar.TAU / arms.length / pace));
        flip = Math.min(flip, stage.warn() + active - 20);
        // Where you stand starts out in the middle of a lane
        float at = Lunar.PI - CURL * (CENTRE - IN) - Lunar.PI / arms.length;
        for (int t = 0; t < angle.length; t++) {
            angle[t] = at;
            if (t < stage.warn() + 10) continue;
            if (t >= flip && t < flip + 18) continue;
            at += (t < flip ? way : -way) * pace;
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, CENTRE, YARD);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 8;
    }

    @Override
    protected List<Hit> danger(int t) {
        if (t >= stage.warn() + active) return List.of();
        List<Hit> hits = new ArrayList<>();
        float turned = angle[Math.min(angle.length - 1, t)];
        for (int a = 0; a < arms.length; a++) {
            float base = turned + Lunar.TAU * a / arms.length;
            for (int i = 0; i < PIECES; i++) {
                float r1 = IN + (OUT - IN) * i / PIECES, r2 = IN + (OUT - IN) * (i + 1) / PIECES;
                float a1 = base + CURL * (r1 - IN), a2 = base + CURL * (r2 - IN);
                hits.add(new Hit.Lane(sin(a1) * r1, CENTRE + cos(a1) * r1, sin(a2) * r2, CENTRE + cos(a2) * r2,
                        1f * stage.size(), 0, 1.9f));
            }
        }
        hits.add(new Hit.Circle(0, CENTRE, 1.6f * stage.size(), 0, 2.5f));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float turned = angle[Math.min(angle.length - 1, t)];
        float grow = smooth(t / Math.max(10f, stage.warn() - 4f));
        float fade = t > stage.warn() + active ? 0.01f : 1;
        for (int a = 0; a < arms.length; a++) {
            f.bone(arms[a]).at(0, 0, CENTRE).rotY(turned + Lunar.TAU * a / arms.length)
                    .scale(Math.max(0.01f, grow * fade));
        }
        f.bone(core).at(0, 0, CENTRE).rotY(-t * 0.1).scale(grow * fade * (1 + 0.08f * sin(t * 0.35)));
        if (t == 2) f.sound("block.portal.trigger", 0, 1, CENTRE, 1.2f, 1.4f);
        if (t == stage.warn()) f.sound("block.respawn_anchor.charge", 0, 1, CENTRE, 3f, 0.6f);
        if (t == flip) {
            f.notice("The galaxy turns back", Lunar.VIOLET);
            f.sound("block.bell.resonate", 0, 2, CENTRE, 3f, 0.7f);
        }
        if (t == flip + 18) f.sound("block.respawn_anchor.charge", 0, 1, CENTRE, 3f, 1.2f);
        if (t >= stage.warn() && t % 14 == 0) f.sound("block.amethyst_block.resonate", 0, 1, CENTRE, 2.5f, 0.6f);
        if (t % 3 == 0 && grow >= 1 && fade == 1) {
            for (int i = 0; i < 10; i++) {
                float r = IN + stage.random.nextFloat() * (OUT - IN);
                float a = turned + CURL * (r - IN) + Lunar.TAU * stage.random.nextInt(arms.length) / arms.length;
                f.particle("END_ROD", sin(a) * r, 0.4f + stage.random.nextFloat(), CENTRE + cos(a) * r, 1, 0.2f);
            }
            f.dust(Lunar.VIOLET, 0, 1, CENTRE, 10, 1f, 1.4f);
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
