package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/** Three tall blades form a turning triangle that closes. Only its corners are open. */
public class DeltaVice extends DodgeScript {
    private static final int PIECES = 10;
    private static final float HEIGHT = 2.5f;

    private final Bone[][] sides = new Bone[3][PIECES];
    private final Bone[] corners = new Bone[3];
    private float first, turn, big;

    @Override
    protected void build() {
        first = stage.random.nextFloat() * 6.283f;
        turn = (stage.random.nextBoolean() ? 1 : -1) * 0.006f * stage.speed();
        big = 11f * stage.size();
        for (int s = 0; s < 3; s++) {
            for (int i = 0; i < PIECES; i++) {
                sides[s][i] = bone()
                        .add(Part.box("iron_block", 0, HEIGHT / 2, 0, 1f, HEIGHT, 0.3f))
                        .add(Part.box("netherite_block", 0, HEIGHT + 0.12f, 0, 1f, 0.24f, 0.45f))
                        .add(Part.box("red_nether_bricks", 0, 0.12f, 0, 1f, 0.24f, 0.45f).ghost());
            }
            corners[s] = bone().addAll(Shapes.orb("gilded_blackstone", 0.6f));
            corners[s].parts.forEach(Part::ghost);
        }
    }

    private int closeTicks() {
        return Math.round(stage.option("close-ticks") / stage.speed());
    }

    private float radiusAt(int t) {
        return lerp(big, 0.3f, clamp01((t - stage.warn()) / (float) closeTicks()));
    }

    private float angleAt(int t, int corner) {
        return first + turn * Math.max(0, t - stage.warn()) + corner * 2.0944f;
    }

    @Override
    public int duration() {
        return stage.warn() + closeTicks() + 16;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float radius = radiusAt(t);
        float risen = smooth(t / (warn * 0.8f));
        float sink = -HEIGHT * (1 - risen) - (risen == 0 ? 1 : 0);
        float side = radius * 1.732f;
        float opening = Math.min(stage.option("corner-gap"), side * 0.3f);
        float covered = side - 2 * opening;

        for (int s = 0; s < 3; s++) {
            float ax = cos(angleAt(t, s)) * radius, az = sin(angleAt(t, s)) * radius;
            float bx = cos(angleAt(t, s + 1)) * radius, bz = sin(angleAt(t, s + 1)) * radius;
            double yaw = Math.atan2(-(bz - az), bx - ax);
            float piece = covered / PIECES;
            for (int i = 0; i < PIECES; i++) {
                float along = (opening + (i + 0.5f) * piece) / side;
                Frame.State state = f.bone(sides[s][i]).at(lerp(ax, bx, along), sink, lerp(az, bz, along))
                        .rotY(yaw).scale(piece * 1.04f, 1, 1);
                if (t >= warn && t < warn + closeTicks() + 6) state.danger();
                if (covered < 0.2f) state.hide();
            }
            f.bone(corners[s]).at(ax, 0.6f + 0.2f * sin(t * 0.2 + s), az).rotY(t * 0.1);
            if (t % 4 == 0 && t >= warn) f.dust(0x55FF55, ax, 1f, az, 4, 0.3f, 1.3f);
        }
        if (t == 0) f.sound("block.grindstone.use", 0, 1, 0, 3f, 0.6f);
        if (t == warn) f.sound("item.trident.return", 0, 1, 0, 3f, 0.5f);
        if (t > warn && (t - warn) % 24 == 0) f.sound("block.chain.step", 0, 1, 0, 3f, 0.6f);
        if (t == warn + closeTicks()) {
            f.sound("block.anvil.land", 0, 1, 0, 3f, 0.6f);
            f.particle("CRIT", 0, 1, 0, 40, 1f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        float radius = radiusAt(t);
        if (Math.sqrt(me.pos.x * me.pos.x + me.pos.z * me.pos.z) > radius + 1.5f) {
            return new Coach(null, null, false, false, false, "Out. Stay clear");
        }
        // Head for the corner you are closest to, where it will be by the time you get there
        int later = t + Math.round(radius / 0.3f);
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int c = 0; c < 3; c++) {
            double d = Math.hypot(me.pos.x - cos(angleAt(later, c)) * radiusAt(later),
                    me.pos.z - sin(angleAt(later, c)) * radiusAt(later));
            if (d < bestDistance) {
                bestDistance = d;
                best = c;
            }
        }
        float angle = angleAt(t + 4, best);
        // Get in line with the corner first, then go straight out through it
        float along = me.pos.x * cos(angle) + me.pos.z * sin(angle);
        float aside = me.pos.z * cos(angle) - me.pos.x * sin(angle);
        float reach = Math.abs(aside) > 0.6f && along < radiusAt(t + 4) * 0.7f
                ? Math.max(0, Math.min(along + 1, radiusAt(t + 4) * 0.6f)) : radius + 3;
        return Coach.run(cos(angle) * reach, sin(angle) * reach, "Slip out through a corner");
    }
}
