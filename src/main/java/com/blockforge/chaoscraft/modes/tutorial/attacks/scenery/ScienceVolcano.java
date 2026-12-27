package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyZone;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The science fair volcano works far too well. Lava bombs come down where you are heading, and long
 * fingers of lava creep across the floor to fence you in.
 */
class ScienceVolcano extends ToyZone {
    private static final float YARD = 11.5f;
    private static final float Z = 11f;
    private static final float REACH = 19f;
    private static final int STAYS = 40;

    private Bone fair, cone;
    private Bone[] fingers, bombs;
    private int eruptions, perShot, gap, fuse;
    private float width, flow, bomb;
    private float[][][] shots;
    private float[][] lava;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        eruptions = Math.round(stage.option("eruptions"));
        perShot = Math.round(stage.option("bombs"));
        width = stage.option("lava-width") * stage.size();
        gap = beat(stage.option("gap-ticks"), 36);
        fuse = beat(36, 28);
        flow = 0.55f * stage.speed();
        bomb = 1.4f * stage.size();
        shots = new float[eruptions][][];
        lava = new float[eruptions][];

        fair = bone();
        for (int k = -1; k <= 1; k += 2) {
            fair.add(Toy.box("white_wool", k * 6.2f, 3.0f, Z + 2.2f, 3.4f, 3.6f, 0.2f).rotY(-k * 0.35));
            fair.add(Toy.box("blue_wool", k * 6.2f, 4.4f, Z + 2.0f, 2.6f, 0.5f, 0.2f).rotY(-k * 0.35));
            fair.add(Toy.box("stripped_spruce_log", k * 6.2f, 0.7f, Z + 2.2f, 0.3f, 1.4f, 0.3f));
            fair.add(Toy.box("green_concrete", k * 6.0f, 3.0f, Z + 1.9f, 1.2f, 0.9f, 0.1f).rotY(-k * 0.35));
        }
        cone = bone();
        float[] radius = {3.2f, 2.6f, 2.0f, 1.5f, 1.05f};
        String[] rock = {"brown_terracotta", "brown_terracotta", "brown_concrete", "terracotta", "black_terracotta"};
        for (int i = 0; i < radius.length; i++) Toy.round(cone, rock[i], 0, i * 0.85f, 0, radius[i], 0.86f);
        Toy.disc(cone, "orange_concrete", 0, 4.3f, 0, 0.8f, 0.1f);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * (0.7 + i * 0.2);
            cone.add(Toy.beam(i % 2 == 0 ? "orange_concrete" : "red_concrete", sin(a) * 1.0f, 4.2f, cos(a) * 1.0f,
                    sin(a) * (2.6f + i % 2 * 0.4f), 1.4f - i % 2 * 0.6f, cos(a) * (2.6f + i % 2 * 0.4f), 0.34f));
        }
        fingers = new Bone[4];
        for (int i = 0; i < fingers.length; i++) {
            fingers[i] = bone();
            fingers[i].add(Toy.box("magma_block", 0, 0.08f, 0.5f, 1, 0.16f, 1));
            fingers[i].add(Toy.box("orange_concrete", 0, 0.17f, 0.5f, 0.4f, 0.04f, 0.98f));
        }
        bombs = new Bone[10];
        for (int i = 0; i < bombs.length; i++) {
            bombs[i] = bone();
            Toy.ball(bombs[i], "magma_block", 0, 0, 0, 0.55f);
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int start(int e) {
        return stage.warn() + e * gap;
    }

    @Override
    public int duration() {
        return start(eruptions - 1) + fuse + STAYS + 40;
    }

    /** Picks where this eruption's bombs will land and which way its lava runs. */
    private void aim(int e) {
        Actor p = stage.actors.get(e % stage.actors.size());
        Fence yard = Fence.circle(0, 0, YARD);
        List<float[]> list = new ArrayList<>();
        for (Actor actor : stage.actors) {
            Vector3f at = ahead(actor, fuse / 2, yard);
            list.add(new float[]{at.x, at.z});
        }
        for (int i = 1; i < perShot; i++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 2.6f + stage.random.nextFloat() * 3.4f;
            list.add(new float[]{p.pos.x + sin(a) * r, p.pos.z + cos(a) * r});
        }
        shots[e] = list.toArray(new float[0][]);
        // The lava runs past one side of them, never straight at them
        double toward = Math.atan2(p.pos.x, p.pos.z - Z);
        double off = (e % 2 == 0 ? 1 : -1) * (0.2 + stage.random.nextDouble() * 0.14);
        lava[e] = new float[]{(float) (toward + off)};
        replan();
    }

    /** How long lava finger {@code e} has grown by tick {@code t}; nothing before it starts or after. */
    private float length(int e, int t) {
        int since = t - start(e) - fuse;
        if (since < 0 || since > STAYS + 30) return 0;
        return Math.min(REACH, since * flow);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(0, Z, 3.0f, 0, 5));
        for (int e = 0; e < eruptions; e++) {
            if (shots[e] == null) continue;
            int land = start(e) + fuse;
            if (t >= land && t < land + 3) {
                for (float[] s : shots[e]) hits.add(new Hit.Circle(s[0], s[1], bomb, 0, 2.2f));
            }
            float grown = length(e, t);
            if (e % 2 == 1 && grown > 0.5f && t - land <= STAYS) {
                float a = lava[e][0];
                // Too hot to hop: it stays where it is, so walk round it
                hits.add(new Hit.Lane(0, Z, sin(a) * grown, Z + cos(a) * grown, width, 0, 1.3f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int e = 0; e < eruptions; e++) if (t == start(e)) aim(e);
        float down = sunk(t);
        f.bone(fair).at(0, -down, 0);
        float rumble = 0;
        for (int e = 0; e < eruptions; e++) {
            int since = t - start(e);
            if (since > -16 && since < 0) rumble = sin(t * 2.4) * 0.12f;
        }
        f.bone(cone).at(rumble, -down, Z);
        if (t % 3 == 0 && t < duration() - 30) {
            f.particle("LAVA", 0, 4.6f, Z, 2, 0.4f);
            f.particle("LARGE_SMOKE", 0, 5.2f, Z, rumble != 0 ? 8 : 2, 0.5f);
        }
        int flying = 0;
        for (int e = 0; e < eruptions; e++) {
            if (shots[e] == null) continue;
            int since = t - start(e);
            if (since == 0) {
                f.sound("entity.generic.explode", 0, 5, Z, 3f, 0.6f);
                f.particle("LAVA", 0, 5, Z, 40, 1f);
                f.particle("EXPLOSION", 0, 5.5f, Z, 3, 0.6f);
            }
            if (since >= 0 && since < fuse) {
                float u = since / (float) fuse;
                for (float[] s : shots[e]) {
                    if (t % 4 == 0) mark(f, t, new Hit.Circle(s[0], s[1], bomb, 0, 2.2f));
                    if (flying >= bombs.length) continue;
                    float y = lerp(4.6f, 0.4f, u) + 6 * 4 * u * (1 - u) * 0.6f;
                    f.bone(bombs[flying++]).at(lerp(0, s[0], u), y, lerp(Z, s[1], u)).rotX(t * 0.3).rotZ(t * 0.2);
                    if (t % 3 == 0) f.particle("FLAME", lerp(0, s[0], u), y, lerp(Z, s[1], u), 2, 0.15f);
                }
                if (e % 2 == 1 && t % 4 == 0) {
                    float a = lava[e][0];
                    mark(f, t, new Hit.Lane(0, Z, sin(a) * REACH, Z + cos(a) * REACH, width, 0, 1.3f));
                }
            } else if (since == fuse) {
                for (float[] s : shots[e]) {
                    f.particle("LAVA", s[0], 0.3f, s[1], 10, bomb * 0.4f);
                    f.particle("FLAME", s[0], 0.4f, s[1], 20, bomb * 0.6f);
                    f.sound("block.lava.pop", s[0], 0.5f, s[1], 3f, 0.7f);
                }
                if (e % 2 == 1) f.sound("item.bucket.empty_lava", 0, 1, Z, 4f, 0.8f);
            }
        }
        for (int i = flying; i < bombs.length; i++) f.bone(bombs[i]).hide();
        int shown = 0;
        for (int e = 1; e < eruptions && shown < fingers.length; e += 2) {
            float grown = shots[e] == null ? 0 : length(e, t);
            if (grown <= 0) continue;
            float a = lava[e][0];
            float fade = 1 - smooth((t - start(e) - fuse - STAYS) / 26f);
            f.bone(fingers[shown]).at(0, -down, Z).rotY(a).scale(Math.max(0.05f, width * 2 * fade), 1, grown);
            shown++;
            if (t % 4 == 0 && fade > 0.6f) {
                for (int k = 1; k <= 6; k++) {
                    float d = grown * k / 6f;
                    f.particle("SMALL_FLAME", sin(a) * d, 0.35f, Z + cos(a) * d, 2, width * 0.5f);
                }
            }
        }
        for (int i = shown; i < fingers.length; i++) f.bone(fingers[i]).hide();
        if (t == duration() - 24) f.notice("First prize! Very first prize", 0x80FF80);
        cheer(t, f);
    }
}
