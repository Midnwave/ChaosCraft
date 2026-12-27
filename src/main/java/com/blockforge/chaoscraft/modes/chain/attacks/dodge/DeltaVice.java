package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Three tall blades snap up around you into a turning triangle that closes. Only its corners are open.
 * Get out and it drops again, around wherever you are now.
 */
public class DeltaVice extends DodgeScript {
    private static final int PIECES = 10;
    private static final float HEIGHT = 2.5f;
    private static final int UP = 10;
    private static final int PAUSE = 8;

    private final Bone[][] sides = new Bone[3][PIECES];
    private final Bone[] corners = new Bone[3];
    private float first, turn, big;
    private float centreX, centreZ;

    @Override
    protected void build() {
        first = stage.random.nextFloat() * 6.283f;
        turn = (stage.random.nextBoolean() ? 1 : -1) * 0.013f * stage.speed();
        big = 7.5f * stage.size();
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

    private int vices() {
        return Math.round(stage.option("vices"));
    }

    private int closeTicks() {
        return Math.round(stage.option("close-ticks") / stage.speed());
    }

    /** Ticks a triangle stands before it starts to close. */
    private int standTicks(int vice) {
        return vice == 0 ? Math.max(UP, stage.warn()) : Math.max(UP + 4, Math.round(stage.warn() * 0.6f));
    }

    private int startOf(int vice) {
        int at = 0;
        for (int i = 0; i < vice; i++) at += standTicks(i) + closeTicks() + PAUSE;
        return at;
    }

    private int viceAt(int t) {
        int vice = 0;
        while (vice + 1 < vices() && t >= startOf(vice + 1)) vice++;
        return vice;
    }

    private float radiusAt(int t) {
        int vice = viceAt(t);
        return lerp(big, 0.3f, clamp01((t - startOf(vice) - standTicks(vice)) / (float) closeTicks()));
    }

    private float angleAt(int t, int corner) {
        return first + turn * t + corner * 2.0944f;
    }

    @Override
    public int duration() {
        return startOf(vices()) + 8;
    }

    @Override
    protected void frame(int t, Frame f) {
        int vice = viceAt(t);
        int tick = t - startOf(vice);
        if (tick == 0) {
            centreX = stage.target.pos.x;
            centreZ = stage.target.pos.z;
            f.sound("block.grindstone.use", centreX, 1, centreZ, 3f, 0.6f);
        }
        float radius = radiusAt(t);
        boolean gone = tick >= standTicks(vice) + closeTicks() + 6;
        float risen = smooth(tick / (float) UP);
        float sink = -HEIGHT * (1 - risen) - (risen == 0 ? 1 : 0);
        float side = radius * 1.732f;
        float opening = Math.min(stage.option("corner-gap"), side * 0.3f);
        float covered = side - 2 * opening;

        for (int s = 0; s < 3; s++) {
            float ax = centreX + cos(angleAt(t, s)) * radius, az = centreZ + sin(angleAt(t, s)) * radius;
            float bx = centreX + cos(angleAt(t, s + 1)) * radius, bz = centreZ + sin(angleAt(t, s + 1)) * radius;
            double yaw = Math.atan2(-(bz - az), bx - ax);
            float piece = covered / PIECES;
            for (int i = 0; i < PIECES; i++) {
                float along = (opening + (i + 0.5f) * piece) / side;
                Frame.State state = f.bone(sides[s][i]).at(lerp(ax, bx, along), sink, lerp(az, bz, along))
                        .rotY(yaw).scale(piece * 1.04f, 1, 1);
                if (tick >= UP && !gone) state.danger();
                if (covered < 0.2f || gone) state.hide();
            }
            Frame.State corner = f.bone(corners[s]).at(ax, 0.6f + 0.2f * sin(t * 0.2 + s), az).rotY(t * 0.1);
            if (gone) corner.hide();
            if (t % 4 == 0 && tick >= UP && !gone) f.dust(0x55FF55, ax, 1f, az, 4, 0.3f, 1.3f);
        }
        if (tick == standTicks(vice)) f.sound("item.trident.return", centreX, 1, centreZ, 3f, 0.5f);
        if (tick > standTicks(vice) && !gone && tick % 12 == 0) f.sound("block.chain.step", centreX, 1, centreZ, 3f, 0.6f);
        if (tick == standTicks(vice) + closeTicks()) {
            f.sound("block.anvil.land", centreX, 1, centreZ, 3f, 0.6f);
            f.particle("CRIT", centreX, 1, centreZ, 40, 1f);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float x = me.pos.x - centreX, z = me.pos.z - centreZ;
        float radius = radiusAt(t);
        if (Math.sqrt(x * x + z * z) > radius + 1.2f) {
            return new Coach(null, null, false, false, false, "Out. Watch for the next one");
        }
        // Head for the corner you are closest to, where it will be by the time you get there
        int later = t + Math.round(radius / 0.3f);
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int c = 0; c < 3; c++) {
            double d = Math.hypot(x - cos(angleAt(later, c)) * radiusAt(later), z - sin(angleAt(later, c)) * radiusAt(later));
            if (d < bestDistance) {
                bestDistance = d;
                best = c;
            }
        }
        float angle = angleAt(t + 3, best);
        // Get in line with the corner first, then go straight out through it
        float along = x * cos(angle) + z * sin(angle);
        float aside = z * cos(angle) - x * sin(angle);
        // The corner is a narrow way through: hold the line to it while it turns, not just head its way
        float reach = Math.abs(aside) > 0.5f && along < radiusAt(t + 3) * 0.7f
                ? Math.max(0, Math.min(along + 1, radiusAt(t + 3) * 0.6f))
                : Math.abs(aside) > 0.2f ? Math.max(0, along + 1) : radius + 3;
        return Coach.run(centreX + cos(angle) * reach, centreZ + sin(angle) * reach, "Slip out through a corner");
    }
}
