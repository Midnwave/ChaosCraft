package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** An anchor is dragged along the very path you walked a couple of seconds ago. */
public class RewindAnchor extends DodgeScript {
    private static final int LINKS = 9;

    private Bone anchor, ghost;
    private final Bone[] links = new Bone[LINKS];
    private final List<Vector3f> path = new ArrayList<>();

    @Override
    protected void build() {
        float s = stage.size();
        anchor = bone();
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
        for (int i = 0; i < LINKS; i++) {
            links[i] = bone();
            links[i].add(Part.box("iron_chain[axis=z]", 0, 0, 0, 0.7f, 0.7f, 1f).ghost());
        }
        // A faint shape where the anchor will first appear
        ghost = bone().addAll(Shapes.ring("red_stained_glass", 1.3f, 16, 0.25f, 0.08f, 0.06f));
        ghost.parts.forEach(Part::ghost);
    }

    private int delay() {
        return Math.max(stage.warn(), Math.round(stage.option("delay-ticks")));
    }

    private int active() {
        return Math.round(stage.option("active-ticks"));
    }

    @Override
    public int duration() {
        return delay() + active() + 6;
    }

    private Vector3f past(int t) {
        return path.get(Math.max(0, Math.min(path.size() - 1, t)));
    }

    @Override
    protected void frame(int t, Frame f) {
        path.add(new Vector3f(stage.target.pos.x, 0, stage.target.pos.z));
        int delay = delay();
        boolean out = t >= delay && t < delay + active();
        Vector3f at = past(t - delay);
        Vector3f before = past(t - delay - 3);
        double heading = at.distanceSquared(before) > 0.001f ? Math.atan2(at.x - before.x, at.z - before.z) : t * 0.03;

        Frame.State body = f.bone(anchor).at(at.x, 0, at.z).rotY(heading + Math.PI / 2).rotZ(sin(t * 0.3) * 0.1);
        if (!out) body.hide();
        else if (t > delay + 4) body.danger();
        f.bone(ghost).at(at.x, 0, at.z).scale(t < delay ? 0.6f + 0.4f * sin(t * 0.4) : 0);

        for (int i = 0; i < LINKS; i++) {
            Vector3f a = past(t - delay + i * 2);
            Vector3f b = past(t - delay + i * 2 + 2);
            Frame.State link = f.bone(links[i]);
            float length = a.distance(b);
            if (!out || length < 0.05f) {
                link.hide();
                continue;
            }
            link.at((a.x + b.x) / 2, 0.15f, (a.z + b.z) / 2).rotY(Math.atan2(b.x - a.x, b.z - a.z))
                    .scale(1, 1, length * 1.1f);
        }
        if (t == 0) f.sound("block.conduit.activate", 0, 1, 0, 2f, 0.6f);
        if (t == delay) f.sound("block.anvil.land", at.x, 1, at.z, 3f, 0.5f);
        if (out && t % 4 == 0) {
            f.sound("block.chain.hit", at.x, 0.5f, at.z, 1.5f, 0.7f);
            f.particle("CRIT", at.x, 0.2f, at.z, 8, 0.4f);
        }
        if (t < delay && t % 6 == 0) f.dust(0xFF3333, 0, 0.3f, 0, 6, 0.6f, 1.3f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        // A steady circle never crosses its own tail within the delay
        double a = (t + 4) * Sim.WALK / 5.5;
        return Coach.go(5.5f - 5.5f * cos(a), 5.5f * sin(a), "Keep moving. Never double back");
    }
}
