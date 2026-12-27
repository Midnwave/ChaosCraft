package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * The wind gets into the classroom and your homework goes everywhere. Gather every page while little
 * whirlwinds wander the yard.
 */
class HomeworkHurricane extends ToyJob {
    private static final float YARD = 13f;
    private static final int LAND = 36;

    private final Tasks.Pickups pages = new Tasks.Pickups();
    private Bone room;
    private Bone[] winds, desks;
    private int count, winding, took = -1, tookAt = -100;
    private float turn;
    private float[][] paths;

    @Override
    protected void make() {
        count = Math.round(stage.option("pages"));
        winding = Math.round(stage.option("whirlwinds"));
        turn = 0.024f * stage.option("whirl-speed") * stage.speed();
        double offset = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, 4.5f + stage.random.nextFloat() * 6, (float) offset);
            pages.add(at[0], at[1]);
        }
        paths = new float[winding][];
        for (int i = 0; i < winding; i++) {
            paths[i] = new float[]{(float) (Math.PI * 2 * i / winding + stage.random.nextDouble()),
                    stage.random.nextFloat() * 6.28f, i % 2 == 0 ? 1 : -1};
        }

        room = bone();
        room.add(Toy.box("black_concrete", 0, 2.6f, 13.8f, 8, 3.4f, 0.3f));
        room.add(Toy.box("stripped_oak_log[axis=x]", 0, 4.45f, 13.8f, 8.4f, 0.3f, 0.45f));
        room.add(Toy.box("stripped_oak_log[axis=x]", 0, 0.8f, 13.7f, 8.4f, 0.25f, 0.6f));
        for (int i = 0; i < 9; i++) {
            room.add(Toy.box("white_concrete", -3 + i * 0.72f, 3.2f - (i % 3) * 0.55f, 13.6f, 0.5f, 0.09f, 0.04f)
                    .rotZ((i % 4 - 1.5) * 0.12));
        }
        desks = new Bone[6];
        for (int i = 0; i < desks.length; i++) {
            desks[i] = bone();
            desks[i].add(Toy.box("oak_planks", 0, 0.9f, 0, 1.6f, 0.14f, 1.0f));
            for (int k = -1; k <= 1; k += 2) {
                desks[i].add(Toy.box("iron_block", k * 0.65f, 0.42f, 0, 0.1f, 0.84f, 0.8f));
            }
            desks[i].add(Toy.box("red_concrete", -0.3f, 1.02f, 0.1f, 0.5f, 0.1f, 0.65f));
        }
        winds = new Bone[winding];
        for (int i = 0; i < winding; i++) {
            winds[i] = bone();
            for (int level = 0; level < 5; level++) {
                Toy.ring(winds[i], level % 2 == 0 ? "light_gray_stained_glass" : "white_stained_glass",
                        sin(level * 1.3) * 0.15f, 0.3f + level * 0.65f, cos(level * 1.3) * 0.15f,
                        0.4f + level * 0.24f, 9, 0.14f, 0.3f);
            }
        }
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        return count * 40 + 180;
    }

    @Override
    protected String task() {
        return "Gather your homework";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < LAND + 4) return;
        int got = pages.take(stage.actors);
        if (got >= 0) {
            took = got;
            tookAt = t;
        }
    }

    /** Where a whirlwind is: round the yard, swinging in through the middle and out again. */
    private float[] wind(int i, int t) {
        float[] p = paths[i];
        float u = Math.max(0, t - stage.warn());
        float r = 4.5f + 4.5f * sin(p[1] + u * turn * 1.3f);
        float a = p[0] + u * turn * p[2];
        return new float[]{sin(a) * r, cos(a) * r};
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < winding; i++) {
            float[] p = wind(i, t);
            hits.add(new Hit.Circle(p[0], p[1], 1.0f, 0, 3.2f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return pages.all();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(room).at(0, -down, 0);
        for (int i = 0; i < desks.length; i++) {
            double a = Math.PI * 2 * i / desks.length + 0.5;
            float shake = !succeeded() && (t + i * 17) % 60 < 8 ? sin(t * 2) * 0.15f : 0;
            f.bone(desks[i]).at(sin(a) * 12, -down, cos(a) * 12).rotY(a + i).rotZ(shake);
        }
        for (int i = 0; i < winding; i++) {
            float[] p = wind(i, t);
            float calm = succeeded() ? 1 - smooth((t - succeededAt()) / 20f) : 1;
            f.bone(winds[i]).at(p[0], -down, p[1]).rotY(t * 0.5).scale(calm, calm, calm);
            if (succeeded()) continue;
            f.particle("CLOUD", p[0], 0.2f, p[1], 3, 0.7f);
            f.particle("WHITE_ASH", p[0], 2, p[1], 6, 1f);
            if (t % 14 == i * 5) f.sound("item.elytra.flying", p[0], 1, p[1], 0.7f, 1.7f);
        }
        for (int i = 0; i < count; i++) {
            if (pages.taken(i)) continue;
            float u = clamp01((t - 4) / (float) (LAND - 4));
            double swirl = (1 - u) * 6 + Math.PI * 2 * i / count;
            float x = lerp(sin(swirl) * 3, pages.x(i), u);
            float z = lerp(cos(swirl) * 3, pages.z(i), u);
            float y = 0.35f + (1 - u) * 5 + (u >= 1 ? Math.abs(sin(t * 0.09 + i)) * 0.25f : 0);
            f.prop("page" + i, "item:paper", x, y, z, t * (u < 1 ? 30 : 3) + i * 40, 1.6f);
            if (u >= 1 && t % 10 == i % 10 && t < deadline()) f.particle("END_ROD", x, 0.9f, z, 2, 0.2f);
        }
        if (t == 2) f.sound("item.elytra.flying", 0, 3, 0, 2f, 1.2f);
        if (t == tookAt && took >= 0) {
            int left = 0;
            for (int i = 0; i < count; i++) if (!pages.taken(i)) left++;
            f.sound("block.wool.place", pages.x(took), 1, pages.z(took), 3f, 1.8f);
            f.sound("block.note_block.pling", pages.x(took), 1, pages.z(took), 3f, 1.9f - left * 1.2f / count);
            f.particle("HAPPY_VILLAGER", pages.x(took), 1, pages.z(took), 12, 0.5f);
        }
        if (succeeded() && t == succeededAt() + 1) Toy.confetti(f, 0, 3, 0, 20);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < LAND + 4) return new Coach(null, null, false, false, false, "Watch where they land");
        return pages.coach(me, "Gather the pages");
    }
}
