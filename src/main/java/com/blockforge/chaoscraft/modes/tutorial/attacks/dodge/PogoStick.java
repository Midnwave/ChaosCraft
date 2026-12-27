package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant pogo stick bounces after you. First move out from under its foot, then hop over the ripple
 * it leaves in the floor.
 */
class PogoStick extends Lesson {
    private static final int RING = 24;

    private Bone body, spring, foot, mark;
    private Bone[][] ripples;
    private int hops, hop;
    private float crush, reach;
    private int[] lands;
    private Vector3f[] spots;

    @Override
    protected void build() {
        hops = Math.round(stage.option("hops"));
        hop = beat(stage.option("hop-ticks"), 28);
        crush = 1.25f * stage.size();
        reach = stage.option("ripple-reach") * stage.size();
        lands = new int[hops];
        spots = new Vector3f[hops + 1];
        spots[0] = new Vector3f(0, 0, 8);
        // Between hops it sits gathering itself, long enough for the last ripple to get past
        int rest = beat(28, 22);
        for (int i = 0; i < hops; i++) lands[i] = Math.max(stage.warn() + 4, hop + 6) + i * (hop + rest);

        body = bone();
        body.add(Props.box("red_concrete", 0, 3.1f, 0, 0.5f, 2.6f, 0.5f));
        body.add(Props.box("white_concrete", 0, 2.6f, 0, 0.58f, 0.3f, 0.58f));
        body.add(Props.box("white_concrete", 0, 3.6f, 0, 0.58f, 0.3f, 0.58f));
        body.add(Props.box("yellow_concrete", 0, 1.85f, 0, 2.3f, 0.22f, 0.55f));
        body.add(Props.box("blue_concrete", 0, 4.55f, 0, 2.2f, 0.28f, 0.28f));
        for (int side = -1; side <= 1; side += 2) {
            body.add(Props.box("black_concrete", side * 1.2f, 4.55f, 0, 0.55f, 0.42f, 0.42f));
            body.add(Props.box("black_concrete", side * 0.9f, 1.99f, 0, 0.55f, 0.1f, 0.6f));
        }
        spring = bone();
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 10;
            spring.add(Props.box("light_gray_concrete", cos(a) * 0.45f, i * 0.032f, sin(a) * 0.45f, 0.14f, 0.14f, 0.34f)
                    .rotY(-a));
        }
        foot = bone();
        foot.add(Props.box("iron_block", 0, 0.45f, 0, 0.36f, 0.5f, 0.36f));
        foot.add(Props.box("black_concrete", 0, 0.15f, 0, 1.1f, 0.3f, 1.1f));
        foot.add(Props.box("black_concrete", 0, 0.15f, 0, 1.1f, 0.29f, 1.1f).rotY(Math.PI / 4));
        mark = bone().addAll(Shapes.ring("red_concrete", crush, 24, 0.18f, 0.06f, 0.05f));
        Props.ghost(mark);
        ripples = new Bone[hops][RING];
        for (int h = 0; h < hops; h++) {
            for (int i = 0; i < RING; i++) {
                ripples[h][i] = bone().add(Props.box("orange_concrete", 0, 0.18f, 0, 0.34f, 0.36f, 1));
            }
        }
    }

    @Override
    public int duration() {
        return lands[hops - 1] + (int) Math.ceil(reach / ringSpeed()) + 20;
    }

    private float ringSpeed() {
        return Math.max(0.16f, 0.22f * stage.speed());
    }

    private float radius(int h, int t) {
        return crush + (t - lands[h] - 6) * ringSpeed();
    }

    private boolean rippling(int h, int t) {
        return spots[h + 1] != null && t >= lands[h] + 6 && radius(h, t) <= reach;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int h = 0; h < hops; h++) {
            Vector3f at = spots[h + 1];
            if (at == null) continue;
            if (t >= lands[h] && t < lands[h] + 3) hits.add(new Hit.Circle(at.x, at.z, crush, 0, 3));
            if (rippling(h, t)) hits.add(new Hit.Ring(at.x, at.z, radius(h, t), 0.4f, 0, 0.5f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int h = 0;
        while (h < hops - 1 && t >= lands[h]) h++;
        int leaves = lands[h] - hop;
        if (t == leaves) {
            spots[h + 1] = ahead(stage.target, lands[h] - t, null);
            replan();
            f.sound("entity.slime.jump", spots[h].x, 1, spots[h].z, 3f, 0.6f);
        }
        Vector3f from = spots[h];
        Vector3f to = spots[h + 1] == null ? from : spots[h + 1];
        float u = spots[h + 1] == null ? 0 : clamp01((t - leaves) / (float) (lands[h] - leaves));
        float x = lerp(from.x, to.x, u);
        float z = lerp(from.z, to.z, u);
        float y = 4 * 3.2f * u * (1 - u);
        // The spring squashes on landing and while it gathers itself
        float squash = 1;
        for (int i = 0; i < hops; i++) {
            int since = t - lands[i];
            if (since >= 0 && since < 6) squash = 0.45f + since * 0.09f;
        }
        if (spots[h + 1] == null && t > leaves - 10) squash = 0.65f;
        float away = smooth((t - lands[hops - 1] - 10) / 16f);
        y += away * 14 + (1 - smooth(t / 16f)) * 8;
        float lean = sin(u * Math.PI) * 0.25f;
        float heading = (float) Math.atan2(to.x - from.x, to.z - from.z);
        float drop = (1 - squash) * 1.1f;
        f.bone(foot).at(x, y, z);
        f.bone(spring).at(x, y + 0.6f, z).scale(1, squash, 1).rotY(t * 0.02);
        Frame.State top = f.bone(body).at(x, y - drop, z);
        top.rotY(heading).rotX(lean);
        if (away >= 1) hide(f, body, spring, foot);

        if (spots[h + 1] != null && t < lands[h]) {
            f.bone(mark).at(to.x, 0, to.z);
            mark(f, t, new Hit.Circle(to.x, to.z, crush, 0, 3));
        } else {
            hide(f, mark);
        }
        for (int k = 0; k < hops; k++) {
            Vector3f at = spots[k + 1];
            if (at != null && t == lands[k]) {
                f.sound("item.mace.smash_ground", at.x, 0, at.z, 2f, 0.9f);
                f.sound("block.slime_block.fall", at.x, 0, at.z, 3f, 0.6f);
                f.particle("CLOUD", at.x, 0.2f, at.z, 30, crush);
            }
            if (at != null && t == lands[k] + 6) f.sound("block.note_block.snare", at.x, 0, at.z, 2f, 0.7f);
            float r = rippling(k, t) ? radius(k, t) : 0;
            float length = (float) (Math.PI * 2 * r / RING) * 1.06f;
            for (int i = 0; i < RING; i++) {
                Frame.State state = f.bone(ripples[k][i]);
                if (r <= 0) {
                    state.hide();
                    continue;
                }
                double a = Math.PI * 2 * i / RING;
                state.at(at.x + cos(a) * r, 0, at.z + sin(a) * r).rotY(-a).scale(1, 1, length);
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
