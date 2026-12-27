package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Spears fly from giant keyholes through the spot you are heading for. The lines follow you, then lock:
 * that is the moment to change direction. Later volleys cross two and three lines at once.
 */
public class KeyholePortals extends DodgeScript {
    private static final float REACH = 10;
    private static final int LINES = 3;

    private final Bone[] entries = new Bone[LINES];
    private final Bone[] exits = new Bone[LINES];
    private final Bone[] spears = new Bone[LINES];
    private final Bone[] paths = new Bone[LINES];
    private float lockedX, lockedZ;
    private double angle;

    @Override
    protected void build() {
        for (int i = 0; i < LINES; i++) {
            entries[i] = keyhole();
            exits[i] = keyhole();
            Bone spear = bone();
            spear.add(Part.box("iron_block", 0, 0, 0, 0.28f, 0.28f, 3.4f));
            spear.add(Part.box("netherite_block", 0, 0, 1.95f, 0.5f, 0.5f, 0.7f));
            spear.add(Part.box("iron_block", 0, 0, 2.45f, 0.26f, 0.26f, 0.45f).rotZ(Math.PI / 4));
            spear.add(Part.box("red_wool", 0, 0, -1.55f, 0.7f, 0.08f, 0.6f).ghost());
            spear.add(Part.box("red_wool", 0, 0, -1.55f, 0.08f, 0.7f, 0.6f).ghost());
            spears[i] = spear;
            paths[i] = bone().add(Part.box("orange_stained_glass", 0, 0.05f, 0, 0.5f, 0.07f, REACH * 2)
                    .glow(0xFF8800).ghost());
        }
    }

    private Bone keyhole() {
        Bone hole = bone();
        for (int i = 0; i < 14; i++) {
            double a = -Math.PI * 0.25 + Math.PI * 1.5 * i / 13;
            hole.add(Part.box("polished_blackstone_bricks", cos(a) * 1.15f, 2.35f + sin(a) * 1.15f, 0,
                    0.55f, 0.55f, 0.6f).rotZ(a).ghost());
        }
        for (float side : new float[]{-0.75f, 0.75f}) {
            hole.add(Part.box("polished_blackstone_bricks", side, 0.8f, 0, 0.45f, 1.6f, 0.6f).rotZ(side * 0.12).ghost());
        }
        hole.add(Part.box("polished_blackstone", 0, 0.08f, 0, 2.1f, 0.16f, 0.8f).ghost());
        for (Part part : Shapes.disc("black_stained_glass", 0.9f, 0.08f, 0, 3)) {
            part.center.set(0, 2.35f, 0);
            part.rotX(Math.PI / 2);
            hole.add(part.ghost());
        }
        hole.add(Part.box("gold_block", 0, 3.75f, 0, 0.45f, 0.45f, 0.45f).rotZ(Math.PI / 4).ghost());
        return hole;
    }

    private int shots() {
        return Math.round(stage.option("shots"));
    }

    private static int linesIn(int shot) {
        return Math.min(LINES, 1 + shot / 2);
    }

    private int telegraph() {
        return stage.warn();
    }

    /** Ticks between the lines locking and the spears leaving. */
    private int lockTicks() {
        return Math.max(7, Math.round(10 / stage.speed()));
    }

    private float pace() {
        return 1.1f * stage.speed();
    }

    private int flight() {
        return (int) Math.ceil(REACH * 2 / pace());
    }

    private int cycle() {
        return telegraph() + flight() + 6;
    }

    @Override
    public int duration() {
        return shots() * cycle() + 4;
    }

    private double lineAngle(int line) {
        return angle + line * Math.PI / LINES;
    }

    @Override
    protected void frame(int t, Frame f) {
        int tick = t % cycle();
        int shot = t / cycle();
        boolean on = shot < shots();
        int locks = telegraph() - lockTicks();
        if (on && tick == 0) angle = stage.random.nextDouble() * Math.PI * 2;
        if (on && tick <= locks) {
            lockedX = stage.target.pos.x;
            lockedZ = stage.target.pos.z;
        }
        if (on && tick == locks) {
            // Aimed at where you will be when they arrive, so running straight on does not help
            float ahead = lockTicks() + REACH / pace();
            float leadX = stage.target.velocity.x * ahead;
            float leadZ = stage.target.velocity.z * ahead;
            float length = (float) Math.sqrt(leadX * leadX + leadZ * leadZ);
            float cap = length > 6 ? 6 / length : 1;
            lockedX += leadX * cap;
            lockedZ += leadZ * cap;
            f.sound("block.iron_trapdoor.close", lockedX, 1, lockedZ, 2f, 1.6f);
        }
        float appear = smooth(tick / 6f) * (1 - smooth((tick - telegraph() - flight()) / 6f));
        float travelled = -REACH + (tick - telegraph()) * pace();

        for (int i = 0; i < LINES; i++) {
            boolean used = on && i < linesIn(shot);
            double a = lineAngle(i);
            float dx = sin(a);
            float dz = cos(a);
            float scale = used ? appear : 0;
            f.bone(exits[i]).at(lockedX - dx * REACH, 0, lockedZ - dz * REACH).rotY(a).scale(scale);
            f.bone(entries[i]).at(lockedX + dx * REACH, 0, lockedZ + dz * REACH).rotY(a).scale(scale);
            Frame.State path = f.bone(paths[i]).at(lockedX, 0, lockedZ).rotY(a);
            if (!used || tick >= telegraph()) path.hide();
            else path.scale(tick >= locks && tick % 4 < 2 ? 2f : 1f, 1, 1);

            boolean flying = used && tick >= telegraph() && tick < telegraph() + flight();
            Frame.State shaft = f.bone(spears[i]).at(lockedX + dx * travelled, 1.05f, lockedZ + dz * travelled).rotY(a);
            if (flying) {
                shaft.danger();
                f.particle("CRIT", lockedX + dx * (travelled - 2), 1.05f, lockedZ + dz * (travelled - 2), 4, 0.1f);
            } else {
                shaft.hide();
            }
            if (used && tick == 0) f.sound("block.ender_chest.open", lockedX - dx * REACH, 2, lockedZ - dz * REACH, 3f, 0.7f);
            if (used && tick == telegraph()) f.sound("item.trident.throw", lockedX - dx * REACH, 1, lockedZ - dz * REACH, 3f, 0.8f);
            if (used && tick < telegraph() && tick % 4 == 0) {
                for (int k = -4; k <= 4; k++) {
                    f.dust(0xFF8800, lockedX + dx * k * 2.2f, 1.05f, lockedZ + dz * k * 2.2f, 1, 0, 1f);
                }
            }
        }
        if (on && tick == 0) f.sound("block.note_block.pling", lockedX, 1, lockedZ, 1.5f, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    /** How far a spot is from the nearest locked line. */
    private float clearance(float px, float pz, int lines) {
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < lines; i++) {
            double a = lineAngle(i);
            nearest = Math.min(nearest, Math.abs((px - lockedX) * cos(a) - (pz - lockedZ) * sin(a)));
        }
        return nearest;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int tick = t % cycle();
        int shot = t / cycle();
        if (shot >= shots() || tick < telegraph() - lockTicks()) {
            return new Coach(null, null, false, false, false, "Wait for the lines to lock");
        }
        int lines = linesIn(shot);
        if (clearance(me.pos.x, me.pos.z, lines) > 0.85f) {
            return new Coach(null, null, false, false, false, "Clear of the lines");
        }
        float bestX = me.pos.x, bestZ = me.pos.z;
        double best = Double.MAX_VALUE;
        for (int k = 0; k < 24; k++) {
            double a = Math.PI * 2 * k / 24;
            for (float reach = 1.2f; reach <= 3f; reach += 0.3f) {
                float px = lockedX + cos(a) * reach, pz = lockedZ + sin(a) * reach;
                if (clearance(px, pz, lines) < 0.95f) continue;
                double distance = Math.hypot(px - me.pos.x, pz - me.pos.z);
                if (distance < best) {
                    best = distance;
                    bestX = px;
                    bestZ = pz;
                }
            }
        }
        return Coach.run(bestX, bestZ, "Step off the orange lines");
    }
}
