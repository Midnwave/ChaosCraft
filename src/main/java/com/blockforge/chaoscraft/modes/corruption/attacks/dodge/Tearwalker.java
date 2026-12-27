package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A reaper that cuts holes in the world to get behind you. It leaps, draws a cross through where you
 * stand and then turns it, and tears a seam forward that two more follow.
 */
public class Tearwalker extends Beast {
    private static final int BEHIND = 0, LEAP = 1, CROSS = 2, TEAR = 3;

    private Bone[] seam;
    private Bone rift, scythe;
    private final Vector3f from = new Vector3f(), cut = new Vector3f();
    private Vector3f to;
    private Hit.Circle[] tears = new Hit.Circle[0];
    private int[] tearAt = new int[0];
    private int riftAt = -1000;

    @Override
    public String model() {
        return "fallenreaper2";
    }

    @Override
    protected float modelScale() {
        return 1.6f;
    }

    @Override
    protected Blow[] blows() {
        return new Blow[]{
                new Blow("attack7", 16, 42, 4f, 0),
                new Blow("leap1", 34, 78, 9f, ticks(20)),
                new Blow("attack5", 24, 60, 5f, 0),
                new Blow("attack6", 21, 42, 3f, ticks(8)),
        };
    }

    @Override
    protected void dress() {
        seam = new Bone[18];
        for (int i = 0; i < seam.length; i++) {
            seam[i] = bone();
            seam[i].add(Glitch.box("black_concrete", 0, 0.06f, 0, 2.2f, 0.1f, 0.5f).rotY(0.5 * (i % 3 - 1)));
            Glitch.spike(seam[i], "obsidian", -0.5f, 0.2f, 1.3f, 0.4f, i);
            Glitch.spike(seam[i], "crying_obsidian", 0.55f, -0.25f, 0.9f, 0.35f, i + 1);
        }
        rift = bone();
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            rift.add(Glitch.box(i % 2 == 0 ? "purple_concrete" : "magenta_concrete", sin(a) * 1.1f, 2 + cos(a) * 2, 0,
                    0.5f, 0.3f, 0.25f).rotZ(-a));
        }
        rift.add(Glitch.box("black_stained_glass", 0, 2, 0, 1.6f, 3.2f, 0.06f));
        scythe = bone();
        for (int i = 0; i < 12; i++) {
            float a = (i - 5.5f) * 0.3f;
            scythe.add(Glitch.box(i < 9 ? "purpur_block" : "amethyst_block", sin(a) * 4.2f, 0, cos(a) * 4.2f,
                    1.2f, 0.16f, 0.7f - i * 0.04f).rotY(a));
        }
    }

    @Override
    protected void aim(int kind, int hit, Frame f) {
        Actor target = stage.target;
        switch (kind) {
            case BEHIND -> {
                riftAt = now();
                cut.set(pos);
                pos.set(inside(target.pos.x - target.facing.x * 2.6f, target.pos.z - target.facing.z * 2.6f, YARD - 1));
                face(target.pos.x, target.pos.z, 180);
                strike(hit, 3, slice(0, m(3.2f), 105, 105, 0, 3));
                f.sound("entity.enderman.teleport", pos.x, 2, pos.z, 3f, 0.5f);
                f.notice("BEHIND YOU", Glitch.RED);
            }
            case LEAP -> {
                from.set(pos);
                to = inside(target.pos.x, target.pos.z, YARD - 2);
                Hit.Circle land = new Hit.Circle(to.x, to.z, m(2.2f), 0, 3);
                strike(hit, 4, land);
                shockwave(hit + ticks(5), to.x, to.z, land.radius(), 11, 0.3f);
            }
            case CROSS -> {
                for (int n = 0; n < 2; n++) {
                    Hit[] arms = new Hit[2];
                    for (int i = 0; i < 2; i++) {
                        float a = yaw + (float) (Math.PI / 2 * i + n * Math.PI / 4);
                        arms[i] = new Hit.Lane(target.pos.x - sin(a) * 10, target.pos.z - cos(a) * 10,
                                target.pos.x + sin(a) * 10, target.pos.z + cos(a) * 10, 1.7f * grow, 0, 3);
                    }
                    strike(hit + n * ticks(18), 3, arms);
                }
                f.sound("block.respawn_anchor.deplete", pos.x, 2, pos.z, 2f, 1.3f);
            }
            default -> {
                tears = new Hit.Circle[18];
                tearAt = new int[18];
                int n = 0;
                // A seam down the middle, then one either side of it
                for (int line = 0; line < 3; line++) {
                    float a = yaw + (line == 0 ? 0 : line == 1 ? 0.55f : -0.55f);
                    for (int i = 0; i < 6; i++, n++) {
                        float d = 2 + i * 2.1f;
                        tears[n] = new Hit.Circle(pos.x + sin(a) * d, pos.z + cos(a) * d, 1.25f * grow, 0, 3);
                        tearAt[n] = hit + (line == 0 ? 0 : ticks(18)) + i * 2;
                        strike(tearAt[n], 3, tears[n]);
                    }
                }
                f.sound("entity.phantom.swoop", pos.x, 2, pos.z, 3f, 0.5f);
            }
        }
    }

    @Override
    protected void act(int kind, int into, int t, Frame f) {
        switch (kind) {
            case BEHIND -> {
                if (into == ticks(14)) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.5f);
            }
            case LEAP -> {
                float p = clamp01(into / (float) ticks(34));
                if (into >= 0 && into < ticks(34) && to != null) {
                    pos.set(lerp(from.x, to.x, p), 0, lerp(from.z, to.z, p));
                    lift = 6 * 4 * p * (1 - p);
                } else {
                    lift = 0;
                }
                if (into == 0) f.sound("entity.ravager.step", from.x, 0, from.z, 3f, 0.5f);
                if (into == ticks(34)) {
                    play("land1", t);
                    impact(f, pos.x, pos.z);
                }
            }
            case CROSS -> {
                if (into == ticks(24) || into == ticks(42)) {
                    f.sound("item.trident.throw", pos.x, 2, pos.z, 3f, 0.5f);
                    f.sound("block.glass.break", pos.x, 1, pos.z, 2f, 0.5f);
                }
            }
            default -> {
                if (into == ticks(21)) f.sound("block.deepslate.break", pos.x, 0, pos.z, 3f, 0.5f);
            }
        }
    }

    @Override
    protected void linger(int t, Frame f) {
        for (int i = 0; i < seam.length; i++) {
            int age = i < tears.length && tears[i] != null ? t - tearAt[i] : -1;
            if (age < 0 || age > 14) {
                f.bone(seam[i]).hide();
                continue;
            }
            float up = age < 8 ? 1 : 1 - (age - 8) / 6f;
            Glitch.pose(f, seam[i]).at(tears[i].x(), -1.4f * (1 - up), tears[i].z()).rotY(i * 0.9);
            if (age == 0) f.particle("REVERSE_PORTAL", tears[i].x(), 0.5f, tears[i].z(), 10, 0.5f);
        }
        int age = t - riftAt;
        if (age >= 0 && age < 30) {
            float open = smooth(age / 6f) * (1 - smooth((age - 22) / 8f));
            Glitch.pose(f, rift).at(cut.x, 0, cut.z).rotY(t * 0.1).scale(open, 1, 1);
        } else {
            f.bone(rift).hide();
        }
        // A great ghost blade circles behind it
        Glitch.pose(f, scythe).at(pos.x, 1.2f + lift + 0.25f * sin(t * 0.1), pos.z).rotY(yaw + Math.PI + 0.5 * sin(t * 0.07))
                .scale(grow * 0.6f);
    }
}
