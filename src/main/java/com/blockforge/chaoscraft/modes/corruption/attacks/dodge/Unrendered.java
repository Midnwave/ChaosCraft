package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A beast that never finished loading. One claw then the other, a double slam that is out then back
 * in, a long pounce, and a burst of crystal along spokes around it, twice, turned.
 */
public class Unrendered extends Beast {
    private static final int CLAWS = 0, GRASP = 1, POUNCE = 2, BURST = 3;

    private Bone[] shards, broken;
    private final Vector3f from = new Vector3f();
    private Vector3f to;
    private Hit.Circle grab;
    private int burstAt, quakeAt;
    private float burstTurn;
    private final Vector3f burstFrom = new Vector3f();

    @Override
    public String model() {
        return "cursed_beast";
    }

    @Override
    protected float modelScale() {
        return 0.75f;
    }

    @Override
    protected Blow[] blows() {
        return new Blow[]{
                new Blow("basic_attack1", 10, 50, 4f, 0),
                new Blow("grasp", 40, 105, 4.5f, 0),
                new Blow("jump", 39, 75, 9f, ticks(24)),
                new Blow("burst", 30, 105, 6f, 0),
        };
    }

    @Override
    protected void dress() {
        shards = new Bone[24];
        for (int i = 0; i < shards.length; i++) {
            shards[i] = bone();
            Glitch.spike(shards[i], "crying_obsidian", 0, 0, 1.7f, 0.55f, i);
        }
        broken = new Bone[6];
        for (int i = 0; i < broken.length; i++) {
            broken[i] = bone();
            Glitch.missing(broken[i], 0, 0, 0, 0.5f + (i % 3) * 0.2f);
        }
    }

    private float spoke(int wave, int i) {
        return burstTurn + (float) (Math.PI / 4 * i + wave * Math.PI / 8);
    }

    @Override
    protected void aim(int kind, int hit, Frame f) {
        switch (kind) {
            case CLAWS -> {
                strike(hit, 3, slice(0, m(6.2f), 12, 120, 0, 3));
                strike(hit + ticks(14), 3, slice(0, m(6.2f), 120, 12, 0, 3));
                f.sound("entity.ravager.ambient", pos.x, 3, pos.z, 2f, 0.6f);
            }
            case GRASP -> {
                grab = stomp(0, m(4.5f), m(3.6f));
                strike(hit, 3, grab);
                // The second slam strikes everywhere but where the first did
                quakeAt = hit + ticks(20);
                strike(quakeAt, 3, new Hit.Sector(grab.x(), grab.z(), grab.radius(), 13, 0,
                        (float) (Math.PI * 2), 0, 3));
                f.notice("OUT, THEN BACK IN", Glitch.MAGENTA);
            }
            case POUNCE -> {
                from.set(pos);
                to = inside(stage.target.pos.x, stage.target.pos.z, YARD - 2);
                Hit.Circle land = new Hit.Circle(to.x, to.z, m(4f), 0, 3);
                strike(hit, 4, land);
                shockwave(hit + ticks(5), to.x, to.z, land.radius(), 11, 0.32f);
                f.sound("entity.ravager.roar", pos.x, 3, pos.z, 2.5f, 0.7f);
            }
            default -> {
                burstAt = hit;
                burstTurn = yaw;
                burstFrom.set(pos);
                for (int wave = 0; wave < 2; wave++) {
                    Hit[] spokes = new Hit[8];
                    for (int i = 0; i < 8; i++) {
                        float a = spoke(wave, i);
                        spokes[i] = new Hit.Lane(pos.x, pos.z, pos.x + sin(a) * 15, pos.z + cos(a) * 15, 1.4f * grow, 0, 3);
                    }
                    strike(hit + wave * ticks(18), 3, spokes);
                }
                f.sound("entity.ravager.stunned", pos.x, 2, pos.z, 2.5f, 0.6f);
            }
        }
    }

    @Override
    protected void act(int kind, int into, int t, Frame f) {
        switch (kind) {
            case CLAWS -> {
                if (into == ticks(9) || into == ticks(22)) f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 2.5f, 0.6f);
            }
            case GRASP -> {
                if (into == ticks(40) || into == ticks(60)) impact(f, grab.x(), grab.z());
            }
            case POUNCE -> {
                float p = clamp01((into - ticks(12)) / (float) Math.max(1, ticks(39) - ticks(12)));
                if (into >= 0 && into <= ticks(39) && to != null) {
                    pos.set(lerp(from.x, to.x, p), 0, lerp(from.z, to.z, p));
                    lift = 5 * 4 * p * (1 - p);
                } else {
                    lift = 0;
                }
                if (into == ticks(39)) impact(f, pos.x, pos.z);
            }
            default -> {
                if (into == ticks(30) || into == ticks(48)) {
                    f.sound("block.amethyst_block.break", pos.x, 1, pos.z, 3f, 0.5f);
                    f.sound("block.deepslate.break", pos.x, 1, pos.z, 3f, 0.5f);
                }
            }
        }
    }

    @Override
    protected void linger(int t, Frame f) {
        // Spikes erupt along whichever set of spokes is striking
        int since = t - burstAt;
        int wave = since >= ticks(18) ? 1 : 0;
        int age = since - wave * ticks(18);
        for (int i = 0; i < shards.length; i++) {
            if (burstAt == 0 || since < 0 || age > 10) {
                f.bone(shards[i]).hide();
                continue;
            }
            float a = spoke(wave, i % 8);
            float d = 3 + (i / 8) * 3.6f;
            float up = age < 6 ? 1 : 1 - (age - 6) / 4f;
            Glitch.pose(f, shards[i]).at(burstFrom.x + sin(a) * d, -1.8f * (1 - up), burstFrom.z + cos(a) * d).rotY(a)
                    .scale(1 + (i / 8) * 0.15f);
        }
        // The second slam throws up two rings of crystal round the only safe ground
        int quake = t - quakeAt;
        if (quakeAt > 0 && quake >= 0 && quake <= 8) {
            float up = quake < 5 ? 1 : 1 - (quake - 4) / 5f;
            for (int i = 0; i < shards.length; i++) {
                float a = (float) (i < 10 ? Math.PI * 2 * i / 10 : Math.PI * 2 * (i - 10) / 14);
                float d = grab.radius() + (i < 10 ? 0.9f : 3.4f);
                float x = grab.x() + sin(a) * d, z = grab.z() + cos(a) * d;
                Glitch.pose(f, shards[i]).at(x, -1.8f * (1 - up), z).rotY(a);
                if (quake == 0 && i % 3 == 0) Glitch.burst(f, x, 0.5f, z, 1.2f);
            }
        }
        for (int i = 0; i < broken.length; i++) {
            double a = t * 0.05 + i * 1.05;
            Glitch.pose(f, broken[i]).at(pos.x + sin(a) * 2.6f, 1 + i * 0.8f + lift, pos.z + cos(a) * 2.6f)
                    .rotX(t * 0.09 + i).rotY(t * 0.07);
            if (t % 23 == i * 3) f.bone(broken[i]).hide();
        }
    }
}
