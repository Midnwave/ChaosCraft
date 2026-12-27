package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A knight stuck in a loop. It strikes, steps out of its own frame, and a glass copy left behind
 * does the same strike again. Get out of the way, and do not drift back too soon.
 */
public class RecursionKnight extends Beast {
    private static final int OVERHEAD = 0, STAB = 1, LOW = 2, HIGH = 3, SPIN = 4;

    private Bone ghost, blade;
    private final Vector3f left = new Vector3f();
    private float facing;
    private int echoAt = -1000;

    @Override
    public String model() {
        return "abyssal_knight";
    }

    @Override
    protected float modelScale() {
        return 1.2f;
    }

    private int echo() {
        return Math.max(26, ticks(34));
    }

    @Override
    protected Blow[] blows() {
        return new Blow[]{
                new Blow("overhead", 21, 50, 3f, echo()),
                new Blow("stab", 36, 65, 4.5f, echo() - ticks(10)),
                new Blow("right_sweep", 14, 48, 2.8f, echo()),
                new Blow("left_sweep", 20, 50, 2.8f, echo()),
                new Blow("spin_sweep", 18, 55, 2f, echo()),
        };
    }

    @Override
    protected void dress() {
        ghost = bone();
        for (int side = -1; side <= 1; side += 2) {
            ghost.add(Glitch.box("purple_stained_glass", side * 0.3f, 0.7f, 0, 0.4f, 1.4f, 0.45f));
            ghost.add(Glitch.box("magenta_stained_glass", side * 0.85f, 2.4f, 0, 0.55f, 0.5f, 0.6f));
            ghost.add(Glitch.box("purple_stained_glass", side * 0.9f, 1.7f, 0.2f, 0.3f, 1.1f, 0.3f));
        }
        ghost.add(Glitch.box("purple_stained_glass", 0, 2.0f, 0, 1.1f, 1.3f, 0.65f));
        ghost.add(Glitch.box("magenta_stained_glass", 0, 3.1f, 0, 0.7f, 0.7f, 0.7f));
        ghost.add(Glitch.box("sea_lantern", 0, 3.15f, 0.36f, 0.45f, 0.12f, 0.06f));
        blade = bone();
        blade.add(Glitch.box("crying_obsidian", 0, 0, 0.5f, 0.22f, 0.22f, 1.1f));
        blade.add(Glitch.box("purpur_block", 0, 0, 1.1f, 0.9f, 0.18f, 0.18f));
        blade.add(Glitch.box("magenta_stained_glass", 0, 0, 2.7f, 0.18f, 0.55f, 3.0f));
        blade.add(Glitch.box("end_rod", 0, 0, 4.4f, 0.6f, 0.6f, 0.6f).rotX(Math.PI / 2));
    }

    /** The strike now, and the same again from the copy. */
    private void twice(int hit, Hit... hits) {
        strike(hit, 3, hits);
        strike(hit + echo(), 3, hits);
    }

    @Override
    protected void aim(int kind, int hit, Frame f) {
        left.set(pos);
        facing = yaw;
        echoAt = hit + echo();
        switch (kind) {
            case OVERHEAD -> twice(hit, line(0, m(5.4f), m(2f), 0, 3));
            case STAB -> {
                strike(hit, 3, line(0, m(9f), m(1.5f), 0, 3));
                strike(hit + echo() - ticks(10), 3, line(0, m(9f), m(1.5f), 0, 3));
                echoAt = hit + echo() - ticks(10);
            }
            case LOW -> twice(hit, slice(0, m(4.4f), 120, 110, 0, 0.7f));
            case HIGH -> twice(hit, slice(0, m(4.4f), 110, 120, 1.6f, 3.2f));
            default -> {
                twice(hit, new Hit.Circle(pos.x, pos.z, m(3f), 0, 3));
                strike(hit + ticks(12), 3, new Hit.Sector(pos.x, pos.z, m(3f), m(6f), 0, (float) (Math.PI * 2), 0, 3));
            }
        }
        f.sound("block.bell.resonate", pos.x, 2, pos.z, 2f, kind == LOW ? 0.6f : kind == HIGH ? 1.6f : 1f);
    }

    @Override
    protected void act(int kind, int into, int t, Frame f) {
        int lands = kind == OVERHEAD ? 21 : kind == STAB ? 36 : kind == LOW ? 14 : kind == HIGH ? 20 : 18;
        if (into == ticks(lands)) {
            f.sound("entity.player.attack.sweep", left.x, 1, left.z, 2.5f, 0.6f);
            f.sound("item.trident.hit_ground", left.x, 1, left.z, 2f, 0.6f);
        }
        // It steps sideways out of the frame, leaving the copy to repeat the strike
        if (into == ticks(lands) + 6) {
            float side = stage.random.nextBoolean() ? 1 : -1;
            Vector3f away = inside(pos.x + cos(facing) * 3.5f * side, pos.z - sin(facing) * 3.5f * side, YARD - 3);
            Glitch.burst(f, pos.x, 2, pos.z, 1.2f);
            pos.set(away);
            Glitch.burst(f, pos.x, 2, pos.z, 1.2f);
            f.sound("entity.enderman.teleport", pos.x, 2, pos.z, 2f, 0.6f);
            play("idle", t);
        }
    }

    @Override
    protected void linger(int t, Frame f) {
        int to = echoAt - t;
        if (to > echo() - 8 || to < -10) {
            f.bone(ghost).hide();
            f.bone(blade).hide();
            return;
        }
        float raise = smooth((echo() - 8 - to) / 10f);
        float swing = smooth((5 - to) / 5f);
        float flicker = to > 6 && t % 6 == 0 ? 0.92f : 1;
        Glitch.pose(f, ghost).at(left.x, 0, left.z).rotY(facing).scale(m(1) * 0.85f * flicker);
        Glitch.pose(f, blade).at(left.x, 2.4f * m(1) * 0.85f * (1 - 0.6f * swing), left.z).rotY(facing)
                .rotX(-1.9 * raise * (1 - swing) + 0.35 * swing).scale(m(1) * 0.85f);
        if (to == 0) {
            f.sound("entity.illusioner.mirror_move", left.x, 2, left.z, 3f, 0.7f);
            Glitch.burst(f, left.x + sin(facing) * 3, 0.5f, left.z + cos(facing) * 3, 1.4f);
        }
    }
}
