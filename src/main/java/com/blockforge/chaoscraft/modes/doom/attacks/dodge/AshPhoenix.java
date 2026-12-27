package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A bird of ash and flame dives straight through you from a new side each time. Its body drags along
 * the ground, its burning wings pass at head height: get off the body's line, then duck the wing.
 */
public class AshPhoenix extends DoomZones {
    private static final float YARD = 9;
    private static final float RUN = 14;

    private Bone body, leftWing, rightWing, tail;
    private float[][] aims;
    private float[] headings;

    @Override
    protected void build() {
        int passes = Math.round(stage.option("passes"));
        aims = new float[passes][];
        headings = new float[passes];
        float s = stage.size();
        body = bone();
        body.add(Kit.block("blackstone", 0, 1.2f, 0, 1.5f * s, 1.3f, 2.2f));
        body.add(Kit.block("magma_block", 0, 1.2f, 0.1f, 1.6f * s, 0.7f, 1.7f));
        body.add(Kit.block("orange_terracotta", 0, 1.7f, 1.3f, 0.8f, 0.8f, 1).rotX(-0.4));
        body.add(Kit.block("blackstone", 0, 2.2f, 1.8f, 0.9f, 0.8f, 0.9f));
        body.add(Kit.block("gold_block", 0, 2.1f, 2.4f, 0.35f, 0.3f, 0.6f));
        body.add(Kit.block("shroomlight", -0.3f, 2.35f, 2.15f, 0.2f, 0.2f, 0.2f).glow(0xFFAA22));
        body.add(Kit.block("shroomlight", 0.3f, 2.35f, 2.15f, 0.2f, 0.2f, 0.2f).glow(0xFFAA22));
        for (int i = 0; i < 3; i++) body.add(Kit.block("orange_stained_glass", 0, 2.8f + i * 0.2f, 1.6f - i * 0.4f, 0.12f, 0.7f, 0.3f).rotX(-0.6));
        leftWing = wing(1, s);
        rightWing = wing(-1, s);
        tail = bone();
        for (int i = -2; i <= 2; i++) {
            tail.add(Kit.block(i % 2 == 0 ? "red_nether_bricks" : "orange_stained_glass", i * 0.45f, 1, -2.4f, 0.3f, 0.2f, 2.6f).rotY(-i * 0.14));
            tail.add(Kit.block("magma_block", i * 0.8f, 0.9f, -3.9f, 0.35f, 0.35f, 0.35f).rotY(0.8));
        }
        rail(fence(0));
    }

    private Bone wing(int side, float s) {
        Bone wing = bone();
        float step = (stage.option("wingspan") - 1.2f) / 5.2f;
        for (int i = 0; i < 6; i++) {
            float x = side * (0.9f + i * step) * s;
            float length = 1.7f - i * 0.2f;
            wing.add(Kit.block("blackstone", x, 0, 0.35f, 0.66f * s, 0.34f, 0.5f));
            wing.add(Kit.block(i % 2 == 0 ? "magma_block" : "orange_terracotta", x, -0.08f, -0.25f, 0.62f * s, 0.2f, length));
            wing.add(Kit.block("orange_stained_glass", x, -0.2f, -length * 0.6f - 0.3f, 0.4f, 0.12f, 0.8f));
        }
        return wing;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float speed() {
        return 0.8f * stage.speed();
    }

    private int starts(int i) {
        return Math.max(1, stage.warn() - 8) + i * ticks(36);
    }

    @Override
    public int duration() {
        return starts(headings.length - 1) + (int) Math.ceil(2 * RUN / speed()) + 8;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < headings.length; i++) {
            if (aims[i] == null) continue;
            float along = (t - starts(i)) * speed() - RUN;
            if (along < -RUN || along > RUN) continue;
            float s = sin(headings[i]), c = cos(headings[i]);
            float x = aims[i][0] + s * along, z = aims[i][1] + c * along;
            hits.add(Kit.lane(x, z, headings[i], -1.3f, 1.3f, 1.8f * stage.size(), 0, 3.2f));
            float reach = stage.option("wingspan") * stage.size();
            double across = headings[i] + Math.PI / 2;
            hits.add(Kit.lane(x, z, across, 1, reach, 0.9f, 1.6f, 2.8f));
            hits.add(Kit.lane(x, z, across, -reach, -1, 0.9f, 1.6f, 2.8f));
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFF7711;
    }

    @Override
    protected void draw(int t, Frame f) {
        int now = -1;
        for (int i = 0; i < headings.length; i++) {
            if (t == starts(i)) {
                aims[i] = Kit.within(stage.target.pos.x, stage.target.pos.z, 0, 0, YARD - 0.3f);
                headings[i] = (float) (i == 0 ? stage.random.nextDouble() * Kit.TAU
                        : headings[i - 1] + 1.4 + stage.random.nextDouble() * 3.4);
                replan();
                float from = -RUN * 0.6f;
                sound(f, "entity.phantom.swoop", aims[i][0] + sin(headings[i]) * from,
                        aims[i][1] + cos(headings[i]) * from, 3f, 0.6f);
                sound(f, "entity.ender_dragon.growl", aims[i][0], aims[i][1], 1.5f, 1.6f);
            }
            if (t >= starts(i) && (t - starts(i)) * speed() <= 2 * RUN) now = i;
        }
        float x = 0, y = 7 + sin(t * 0.1) * 0.5f, z = 13;
        float heading = Kit.PI;
        float flap;
        if (now >= 0) {
            float along = (t - starts(now)) * speed() - RUN;
            heading = headings[now];
            x = aims[now][0] + sin(heading) * along;
            z = aims[now][1] + cos(heading) * along;
            // It swoops down to the floor as it reaches you and climbs away again
            float high = smooth((Math.abs(along) - 4) / 8f);
            y = high * 5;
            flap = sin(t * 0.7) * 0.5f * high;
            if (t >= starts(now)) {
                for (float d = -RUN; d < RUN; d += 2.2f) {
                    if (d > along && t % 3 == 0) {
                        dust(f, 0xFF6611, aims[now][0] + sin(heading) * d, 0.25f, aims[now][1] + cos(heading) * d, 1, 0.2f, 1.6f);
                    }
                }
            }
            burst(f, "FLAME", x - sin(heading) * 2.5f, y + 1, z - cos(heading) * 2.5f, 8, 0.7f);
            burst(f, "WHITE_ASH", x, y + 1.5f, z, 14, 2.5f);
        } else {
            flap = sin(t * 0.35) * 0.6f;
            y += 2;
        }
        float rise = smooth(t / 12f);
        float height = y + (1 - rise) * 8;
        put(f, body, x, height, z).rotY(heading);
        put(f, tail, x, height, z).rotY(heading);
        put(f, leftWing, x, height + 1.9f, z).rotY(heading).rotZ(flap);
        put(f, rightWing, x, height + 1.9f, z).rotY(heading).rotZ(-flap);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
