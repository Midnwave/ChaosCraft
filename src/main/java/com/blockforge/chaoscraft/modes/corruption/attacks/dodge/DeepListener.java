package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A warden grown over with corruption. It hunts by sound: hop its sweeps, duck its scream, and when
 * it sinks into the floor to listen, be silent, then get off the spot it heard you on.
 */
public class DeepListener extends Beast {
    private static final int SWEEP = 0, CLAW = 1, SLAM = 2, SCREAM = 3, BURROW = 4;

    private Bone[] ears;
    private Vector3f heard;
    private int bursts;

    @Override
    public String model() {
        return "mega_warden";
    }

    @Override
    protected float modelScale() {
        return 1.2f;
    }

    @Override
    protected String entrance() {
        return "spawn";
    }

    @Override
    protected Blow[] blows() {
        return new Blow[]{
                new Blow("swipe_1", 11, 30, 2.6f, 0),
                new Blow("swipe_3", 7, 25, 3.2f, ticks(16)),
                new Blow("slam", 26, 45, 2.3f, ticks(26)),
                new Blow("blast", 20, 40, 4.5f, ticks(6)),
                // It listens for 22 ticks, waits out the warning, then needs time to burst out
                new Blow("submerge", 64, 80, 3f, Math.max(24, stage.warn()) + 22 + ticks(12)),
        };
    }

    @Override
    protected void dress() {
        ears = new Bone[8];
        for (int i = 0; i < ears.length; i++) {
            ears[i] = bone();
            ears[i].add(Glitch.box("sculk", 0, 0.5f, 0, 0.5f, 1, 0.5f));
            ears[i].add(Glitch.box("sculk_sensor", 0, 1.2f, 0, 0.8f, 0.4f, 0.8f));
            ears[i].add(Glitch.box("bone_block", 0.3f, 1.7f, 0, 0.14f, 0.7f, 0.14f).rotZ(-0.4));
            ears[i].add(Glitch.box("bone_block", -0.3f, 1.7f, 0, 0.14f, 0.7f, 0.14f).rotZ(0.4));
        }
    }

    private int listenFrom() {
        return ticks(64);
    }

    @Override
    protected void aim(int kind, int hit, Frame f) {
        switch (kind) {
            case SWEEP -> {
                strike(hit, 3, slice(0, m(3.8f), 110, 110, 0, 0.7f));
                f.sound("entity.warden.angry", pos.x, 2, pos.z, 2f, 0.8f);
            }
            case CLAW -> {
                strike(hit, 3, line(0, m(5.6f), m(1.8f), 0, 3));
                // The claw's wake splits to either side: step back to where it first struck
                strike(hit + ticks(16), 3, line(36, m(6.5f), m(1.6f), 0, 3), line(-36, m(6.5f), m(1.6f), 0, 3));
            }
            case SLAM -> {
                Hit.Circle where = stomp(0, m(2.3f), m(2.5f));
                strike(hit, 4, where);
                shockwave(hit + ticks(5), where.x(), where.z(), where.radius(), 11, 0.32f);
                f.sound("entity.warden.roar", pos.x, 3, pos.z, 2f, 0.9f);
            }
            case SCREAM -> {
                // Head height first, then a ripple along the floor
                strike(hit, 3, slice(0, 15, 80, 80, 1.6f, 3.4f));
                strike(hit + ticks(18), 3, slice(0, 15, 80, 80, 0, 0.6f));
                f.sound("entity.warden.sonic_charge", pos.x, 3, pos.z, 3f, 1f);
                f.notice("DUCK, THEN HOP", Glitch.CYAN);
            }
            default -> {
                heard = null;
                plan(hit, 22, new Hit.Motion(0, 0, YARD + 2));
                f.sound("entity.warden.dig", pos.x, 0, pos.z, 3f, 0.8f);
            }
        }
    }

    @Override
    protected void act(int kind, int into, int t, Frame f) {
        Hit.Circle where;
        switch (kind) {
            case SWEEP -> {
                if (into == ticks(10)) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 2f, 0.5f);
            }
            case CLAW -> {
                if (into == ticks(7)) f.sound("entity.warden.attack_impact", pos.x, 1, pos.z, 2f, 0.9f);
                if (into == ticks(23)) {
                    for (int side = -1; side <= 1; side += 2) {
                        for (int k = 2; k <= 5; k++) {
                            float a = yaw + side * 0.63f;
                            Glitch.burst(f, pos.x + sin(a) * k * 1.3f, 0.4f, pos.z + cos(a) * k * 1.3f, 0.5f);
                        }
                    }
                }
            }
            case SLAM -> {
                where = stomp(0, m(2.3f), m(2.5f));
                if (into == ticks(26)) impact(f, where.x(), where.z());
            }
            case SCREAM -> {
                if (into == ticks(20)) {
                    f.sound("entity.warden.sonic_boom", pos.x, 3, pos.z, 3f, 0.9f);
                    for (int k = -2; k <= 2; k++) {
                        float a = yaw + k * 0.55f;
                        for (int d = 3; d <= 12; d += 3) {
                            f.particle("SONIC_BOOM", pos.x + sin(a) * d, 2.2f, pos.z + cos(a) * d, 1, 0);
                        }
                    }
                }
            }
            default -> burrow(into, t, f);
        }
    }

    private void burrow(int into, int t, Frame f) {
        int quiet = listenFrom(), found = quiet + 22, up = found + Math.max(24, stage.warn());
        if (into == quiet - 24) f.notice("IT IS LISTENING: DO NOT MOVE", Glitch.CYAN);
        if (into >= quiet && into < found && into % 6 == 0) f.sound("block.sculk_sensor.clicking", 0, 1, 0, 3f, 0.7f);
        if (into == found) {
            heard = inside(stage.target.pos.x, stage.target.pos.z, YARD - 2);
            strike(t - into + up, 3, new Hit.Circle(heard.x, heard.z, m(2.3f), 0, 3));
            shockwave(t - into + up + 8, heard.x, heard.z, m(2.3f), 10, 0.3f);
            pos.set(heard.x, 0, heard.z);
            bursts = t - into + up;
            f.notice("IT HEARD YOU", Glitch.RED);
        }
        if (heard != null && into > found && into < up && t % 3 == 0) {
            f.particle("SCULK_SOUL", heard.x, 0.3f, heard.z, 8, 1.6f);
            f.sound("block.sculk_catalyst.bloom", heard.x, 0, heard.z, 2f, 0.6f);
        }
        // Stay out of sight between sinking and bursting out
        lift = into >= ticks(70) && into < up ? -8 : 0;
        if (into == up) {
            play("emerge", t);
            face(stage.target.pos.x, stage.target.pos.z, 180);
            impact(f, pos.x, pos.z);
            f.sound("entity.warden.emerge", pos.x, 1, pos.z, 3f, 1.2f);
        }
    }

    @Override
    protected void linger(int t, Frame f) {
        boolean listening = lift < 0 || animation().equals("submerge");
        for (int i = 0; i < ears.length; i++) {
            if (!listening) {
                f.bone(ears[i]).hide();
                continue;
            }
            double a = Math.PI * 2 * i / ears.length;
            Glitch.pose(f, ears[i]).at(sin(a) * 9, 0, cos(a) * 9).rotY(a).scale(1 + 0.1f * sin(t * 0.7 + i));
        }
    }
}
