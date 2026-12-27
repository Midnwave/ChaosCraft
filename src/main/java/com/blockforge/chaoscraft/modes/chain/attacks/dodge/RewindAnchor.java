package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Anchors are dragged along the very path you walked, two and four seconds ago, inside a chained yard
 * too small to simply run off in. Keep moving and never cross your own trail.
 */
public class RewindAnchor extends DodgeScript {
    private static final int LINKS = 9;
    private static final float YARD = 6.5f;

    private Bone[] anchors;
    private Bone[][] links;
    private Bone ghost;
    private final List<Vector3f> path = new ArrayList<>();

    @Override
    protected void build() {
        int count = Math.round(stage.option("anchors"));
        anchors = new Bone[count];
        links = new Bone[count][LINKS];
        for (int n = 0; n < count; n++) {
            anchors[n] = anchor();
            for (int i = 0; i < LINKS; i++) {
                links[n][i] = bone().add(Part.box("iron_chain[axis=z]", 0, 0, 0, 0.7f, 0.7f, 1f).ghost());
            }
        }
        // A faint shape where the first anchor will appear
        ghost = bone().addAll(Shapes.ring("red_stained_glass", 1.3f, 16, 0.25f, 0.08f, 0.06f));
        ghost.parts.forEach(Part::ghost);
        rail(fence(0));
    }

    private Bone anchor() {
        float s = stage.size();
        Bone anchor = bone();
        anchor.add(Part.box("netherite_block", 0, 1.2f * s, 0, 0.34f * s, 2.3f * s, 0.34f * s));
        anchor.add(Part.box("iron_block", 0, 1.95f * s, 0, 1.3f * s, 0.24f * s, 0.24f * s));
        for (float side : new float[]{-1, 1}) {
            anchor.add(Part.box("netherite_block", side * 0.42f * s, 0.3f * s, 0, 0.95f * s, 0.32f * s, 0.32f * s)
                    .rotZ(side * 0.5));
            anchor.add(Part.box("iron_block", side * 0.86f * s, 0.62f * s, 0, 0.42f * s, 0.42f * s, 0.22f * s)
                    .rotZ(Math.PI / 4));
        }
        for (int i = 0; i < 10; i++) {
            double a = 2 * Math.PI * i / 10;
            anchor.add(Part.box("iron_block", cos(a) * 0.36f * s, 2.65f * s + sin(a) * 0.36f * s, 0,
                    0.2f * s, 0.26f * s, 0.2f * s).rotZ(a).ghost());
        }
        return anchor;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** How far behind you the first anchor runs. */
    private int delay() {
        return Math.round(stage.option("delay-ticks"));
    }

    /** When an anchor shows up: never before the warning is over. */
    private int appears(int anchor) {
        return Math.max(stage.warn(), delay() * (anchor + 1));
    }

    private int active() {
        return Math.round(stage.option("active-ticks"));
    }

    @Override
    public int duration() {
        return appears(0) + active() + 6;
    }

    private Vector3f past(int t) {
        return path.get(Math.max(0, Math.min(path.size() - 1, t)));
    }

    @Override
    protected void frame(int t, Frame f) {
        path.add(new Vector3f(stage.target.pos.x, 0, stage.target.pos.z));
        int delay = delay();
        int end = appears(0) + active();
        for (int n = 0; n < anchors.length; n++) {
            int behind = delay * (n + 1);
            int appears = appears(n);
            boolean out = t >= appears && t < end;
            Vector3f at = past(t - behind);
            Vector3f before = past(t - behind - 3);
            double heading = at.distanceSquared(before) > 0.001f ? Math.atan2(at.x - before.x, at.z - before.z) : t * 0.03;

            Frame.State body = f.bone(anchors[n]).at(at.x, 0, at.z).rotY(heading + Math.PI / 2).rotZ(sin(t * 0.3) * 0.1);
            if (!out) body.hide();
            else if (t > appears + 4) body.danger();

            for (int i = 0; i < LINKS; i++) {
                Vector3f a = past(t - behind + i * 2);
                Vector3f b = past(t - behind + i * 2 + 2);
                Frame.State link = f.bone(links[n][i]);
                float length = a.distance(b);
                if (!out || length < 0.05f) {
                    link.hide();
                    continue;
                }
                link.at((a.x + b.x) / 2, 0.15f, (a.z + b.z) / 2).rotY(Math.atan2(b.x - a.x, b.z - a.z))
                        .scale(1, 1, length * 1.1f);
            }
            if (t == appears) f.sound("block.anvil.land", at.x, 1, at.z, 3f, 0.5f);
            if (out && t % 4 == 0) {
                f.sound("block.chain.hit", at.x, 0.5f, at.z, 1.5f, 0.7f);
                f.particle("CRIT", at.x, 0.2f, at.z, 8, 0.4f);
            }
        }
        Vector3f first = past(t - delay);
        f.bone(ghost).at(first.x, 0, first.z).scale(t < appears(0) ? 0.6f + 0.4f * sin(t * 0.4) : 0);
        if (t == 0) f.sound("block.conduit.activate", 0, 1, 0, 2f, 0.6f);
        if (t < appears(0) && t % 6 == 0) f.dust(0xFF3333, 0, 0.3f, 0, 6, 0.6f, 1.3f);
    }

    /** Where round the circle the stand-in set off from. */
    private double startAngle;
    private int startTick = -1;

    @Override
    public Coach coach(int t, Actor me) {
        if (startTick < 0) {
            startTick = t;
            startAngle = Math.atan2(me.pos.z, me.pos.x);
        }
        // A steady circle never crosses its own tail, if it is long enough to stay ahead of every anchor
        double radius = Math.min(YARD - 0.8, Math.max(4.5, (delay() * anchors.length + 30) * Sim.WALK / (2 * Math.PI)));
        double a = startAngle + (t - startTick + 4) * Sim.WALK / radius;
        return Coach.go((float) (radius * Math.cos(a)), (float) (radius * Math.sin(a)),
                "Keep moving in a circle. Never double back");
    }
}
