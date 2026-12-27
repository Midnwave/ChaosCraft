package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant magnifying glass catches the sun and follows you about. The grass it has just crossed
 * catches light a moment later, so keep jogging and do not double back.
 */
class SunnySpot extends ToyZone {
    private static final float PEN = 8.5f;
    private static final float TRACK = 6.2f;

    private Bone glass, beam, grass;
    private Bone[] scorch;
    private final Vector3f spot = new Vector3f();
    private final List<float[]> marks = new ArrayList<>();
    private int chase, flare, every;
    private float speed, radius;
    private float way = 1;

    @Override
    protected void build() {
        chase = Math.round(stage.option("chase-ticks"));
        flare = beat(stage.option("flare-ticks"), 18);
        every = Math.max(8, beat(12, 8));
        speed = Math.min(0.17f, stage.option("spot-speed") * stage.speed());
        radius = Math.min(1.6f, stage.option("spot-size") * stage.size());
        // Well inside the running track, so joggers can stay ahead of it
        spot.set(0, 0, 2.6f);
        way = stage.random.nextBoolean() ? 1 : -1;

        // Lies flat above the spot, handle out toward +x
        glass = bone();
        Toy.ring(glass, "iron_block", 0, 0, 0, 1.7f, 22, 0.3f, 0.34f);
        Toy.ring(glass, "gold_block", 0, 0.2f, 0, 1.7f, 22, 0.16f, 0.12f);
        Toy.disc(glass, "light_blue_stained_glass", 0, 0, 0, 1.6f, 0.08f);
        glass.add(Toy.beam("iron_block", 1.8f, 0, 0, 2.6f, 0, 0, 0.45f));
        glass.add(Toy.beam("stripped_dark_oak_log", 2.6f, 0, 0, 4.6f, 0, 0, 0.55f));
        glass.add(Toy.box("gold_block", 4.7f, 0, 0, 0.25f, 0.65f, 0.65f));
        beam = bone();
        beam.add(Toy.box("yellow_stained_glass", 0, 0.5f, 0, 0.5f, 1, 0.5f));
        beam.add(Toy.box("orange_stained_glass", 0, 0.5f, 0, 0.3f, 1, 0.3f).rotY(Math.PI / 4));
        grass = bone();
        Toy.disc(grass, "lime_wool", 0, 0.02f, 0, PEN - 0.5f, 0.03f);
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4;
            float r = 2 + (i % 5) * 1.3f;
            grass.add(Toy.box(i % 2 == 0 ? "dandelion" : "poppy", sin(a) * r, 0.3f, cos(a) * r, 0.6f, 0.6f, 0.6f));
        }
        scorch = new Bone[16];
        for (int i = 0; i < scorch.length; i++) {
            scorch[i] = bone();
            Toy.disc(scorch[i], "black_wool", 0, 0.05f, 0, radius * 0.95f, 0.04f);
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, PEN);
    }

    @Override
    public int duration() {
        return stage.warn() + chase + flare + 30;
    }

    private boolean chasing(int t) {
        return t >= stage.warn() && t < stage.warn() + chase;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (chasing(t)) {
            hits.add(new Hit.Circle(spot.x, spot.z, radius * 0.8f, 0, 2));
            hits.add(new Hit.Idle(0, 0, PEN + 1));
        }
        for (float[] mark : marks) {
            int lit = (int) mark[2] + flare;
            if (t >= lit && t < lit + 8) hits.add(new Hit.Circle(mark[0], mark[1], radius, 0, 1.6f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        Actor p = stage.target;
        if (chasing(t)) {
            float dx = p.pos.x - spot.x;
            float dz = p.pos.z - spot.z;
            float away = (float) Math.hypot(dx, dz);
            if (away > 0.01f) {
                float step = Math.min(speed, away) / away;
                spot.x += dx * step;
                spot.z += dz * step;
            }
            if ((t - stage.warn()) % every == 0) marks.add(new float[]{spot.x, spot.z, t});
            replan();
        }
        float down = sunk(t);
        f.bone(grass).at(0, -down * 0.2f, 0);
        float gone = smooth((t - stage.warn() - chase) / 20f);
        float high = 6.5f + gone * 10 + down;
        f.bone(glass).at(spot.x, high + sin(t * 0.12) * 0.15f, spot.z).rotY(t * 0.01);
        if (gone > 0.05f) {
            hide(f, beam);
        } else {
            Vector3f top = new Vector3f(spot.x, high - 0.2f, spot.z);
            float pulse = 1 + sin(t * 0.7) * 0.15f;
            Frame.State ray = f.bone(beam).at(spot.x, 0, spot.z).scale(pulse, top.y, pulse);
            ray.rot.set(new Quaternionf());
        }
        int shown = 0;
        for (int i = marks.size() - 1; i >= 0 && shown < scorch.length; i--, shown++) {
            float[] mark = marks.get(i);
            int lit = (int) mark[2] + flare;
            Frame.State state = f.bone(scorch[i % scorch.length]);
            if (t >= lit + 30 || t < lit) {
                state.hide();
                if (t < lit) {
                    if (t % 3 == i % 3) f.particle("SMOKE", mark[0], 0.2f, mark[1], 2, radius * 0.5f);
                    if (t % 4 == 0) f.warn(new Hit.Circle(mark[0], mark[1], radius, 0, 1.6f), MARK);
                }
                continue;
            }
            state.at(mark[0], 0, mark[1]);
            if (t < lit + 8) {
                f.particle("FLAME", mark[0], 0.5f, mark[1], 8, radius * 0.6f);
                if (t == lit) f.sound("item.firecharge.use", mark[0], 0.5f, mark[1], 0.7f, 1.6f);
            }
        }
        for (int i = shown; i < scorch.length; i++) hide(f, scorch[i]);
        if (chasing(t)) {
            f.particle("END_ROD", spot.x, 0.3f, spot.z, 3, radius * 0.4f);
            f.dust(0xFFE060, spot.x, 0.15f, spot.z, 4, radius * 0.6f, 1.8f);
            if (t % 10 == 0) f.sound("block.campfire.crackle", spot.x, 0.5f, spot.z, 3f, 1.3f);
        }
        if (t == stage.warn() - 24) f.notice("Keep your feet moving!", 0xFFD040);
        if (t == 2) f.sound("block.beacon.activate", 0, 4, 6, 2f, 1.6f);
        cheer(t, f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        double mine = Math.atan2(me.pos.x, me.pos.z);
        double theirs = Math.atan2(spot.x, spot.z);
        if (t < stage.warn() - 20) return Coach.NONE;
        if (me.distanceXZ(0, 0) < 3.5f) {
            // Out to the running track, straight away from the glass
            double a = me.distanceXZ(spot.x, spot.z) > 0.2f ? Math.atan2(me.pos.x - spot.x, me.pos.z - spot.z)
                    : theirs + Math.PI + way * 0.6;
            return Coach.run(sin(a) * TRACK, cos(a) * TRACK, "Get out and jog round");
        }
        if (t >= stage.warn() + chase + flare) return Coach.NONE;
        // Turn about if the glass is close and in the way
        float ahead = (spot.x - me.pos.x) * cos(mine) * way - (spot.z - me.pos.z) * sin(mine) * way;
        if (me.distanceXZ(spot.x, spot.z) < 3.4f && ahead > 0.5f) way = -way;
        double a = mine + way * 0.55;
        return Coach.run(sin(a) * TRACK, cos(a) * TRACK, "Keep jogging round");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
