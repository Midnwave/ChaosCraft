package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** A spear leaves one giant keyhole, crosses the spot you stood on and vanishes into another. */
public class KeyholePortals extends DodgeScript {
    private static final float REACH = 10;

    private Bone entry, exit, spear, line;
    private final Vector3f locked = new Vector3f();
    private double angle;

    @Override
    protected void build() {
        entry = keyhole();
        exit = keyhole();
        spear = bone();
        spear.add(Part.box("iron_block", 0, 0, 0, 0.28f, 0.28f, 3.4f));
        spear.add(Part.box("netherite_block", 0, 0, 1.95f, 0.5f, 0.5f, 0.7f));
        spear.add(Part.box("iron_block", 0, 0, 2.45f, 0.26f, 0.26f, 0.45f).rotZ(Math.PI / 4));
        spear.add(Part.box("red_wool", 0, 0, -1.55f, 0.7f, 0.08f, 0.6f).ghost());
        spear.add(Part.box("red_wool", 0, 0, -1.55f, 0.08f, 0.7f, 0.6f).ghost());
        line = bone();
        line.add(Part.box("orange_stained_glass", 0, 0.05f, 0, 0.5f, 0.07f, REACH * 2).glow(0xFF8800).ghost());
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

    private int telegraph() {
        return stage.warn();
    }

    private int flight() {
        return (int) Math.ceil(REACH * 2 / (1.1f * stage.speed()));
    }

    private int cycle() {
        return telegraph() + flight() + 8;
    }

    @Override
    public int duration() {
        return shots() * cycle() + 4;
    }

    @Override
    protected void frame(int t, Frame f) {
        int tick = t % cycle();
        boolean on = t / cycle() < shots();
        if (on && tick == 0) {
            locked.set(stage.target.pos.x, 0, stage.target.pos.z);
            angle = stage.random.nextDouble() * Math.PI * 2;
        }
        float dx = sin(angle);
        float dz = cos(angle);
        float appear = smooth(tick / 6f) * (1 - smooth((tick - telegraph() - flight()) / 6f));
        float scale = on ? appear : 0;

        f.bone(exit).at(locked.x - dx * REACH, 0, locked.z - dz * REACH).rotY(angle).scale(scale);
        f.bone(entry).at(locked.x + dx * REACH, 0, locked.z + dz * REACH).rotY(angle).scale(scale);
        Frame.State path = f.bone(line).at(locked.x, 0, locked.z).rotY(angle);
        boolean flying = on && tick >= telegraph() && tick < telegraph() + flight();
        if (!on || tick >= telegraph()) path.hide();
        else path.scale(tick > telegraph() - 8 && tick % 4 < 2 ? 2f : 1f, 1, 1);

        float travelled = -REACH + (tick - telegraph()) * 1.1f * stage.speed();
        Frame.State shaft = f.bone(spear).at(locked.x + dx * travelled, 1.05f, locked.z + dz * travelled).rotY(angle);
        if (flying) shaft.danger();
        else shaft.hide();

        if (on && tick == 0) {
            f.sound("block.ender_chest.open", locked.x - dx * REACH, 2, locked.z - dz * REACH, 3f, 0.7f);
            f.sound("block.note_block.pling", locked.x, 1, locked.z, 1.5f, 0.6f);
        }
        if (on && tick == telegraph()) f.sound("item.trident.throw", locked.x - dx * REACH, 1, locked.z - dz * REACH, 3f, 0.8f);
        if (flying) f.particle("CRIT", locked.x + dx * (travelled - 2), 1.05f, locked.z + dz * (travelled - 2), 4, 0.1f);
        if (on && tick < telegraph() && tick % 4 == 0) {
            for (int i = -4; i <= 4; i++) {
                f.dust(0xFF8800, locked.x + dx * i * 2.2f, 1.05f, locked.z + dz * i * 2.2f, 1, 0, 1f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t % cycle() == 0) return Coach.NONE;
        // Step off the line, to whichever side you are already on
        float px = cos(angle);
        float pz = -sin(angle);
        float off = (me.pos.x - locked.x) * px + (me.pos.z - locked.z) * pz;
        float side = off >= 0 ? 1 : -1;
        return Coach.run(locked.x + px * side * 1.8f, locked.z + pz * side * 1.8f, "Step off the orange line");
    }
}
