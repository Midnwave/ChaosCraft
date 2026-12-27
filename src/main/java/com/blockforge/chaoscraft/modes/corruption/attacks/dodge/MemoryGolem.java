package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A golem that hoards broken memories. It lobs corrupted cubes that stay where they land, then calls
 * them all home along straight lines: remember where they lie. It also slams, and spins them overhead.
 */
public class MemoryGolem extends Beast {
    private static final int THROW = 0, RECALL = 1, SLAM = 2, ORBIT = 3;
    private static final int MOST = 8;

    /** A cube in flight, lying, or coming home. */
    private static final class Cube {
        final Vector3f from = new Vector3f(), at = new Vector3f();
        int thrown, lands, home = -1;
    }

    private final Bone[] boxes = new Bone[MOST];
    private final Bone[] lifted = new Bone[6];
    private final List<Cube> cubes = new ArrayList<>();
    private final Vector3f heart = new Vector3f();
    private int orbitAt = -1000;

    @Override
    public String model() {
        return "experience_golem";
    }

    @Override
    protected float modelScale() {
        return 1.5f;
    }

    @Override
    protected Blow[] blows() {
        return new Blow[]{
                new Blow("throw", 34, 60, 7f, 0),
                new Blow("skill1", 18, 35, 4f, ticks(14)),
                new Blow("attack", 24, 70, 2.2f, 0),
                new Blow("skill1", 18, 60, 3f, 0),
        };
    }

    @Override
    protected void dress() {
        for (int i = 0; i < MOST; i++) {
            boxes[i] = bone();
            Glitch.missing(boxes[i], 0, 0.6f, 0, 1.2f);
            Glitch.wire(boxes[i], "lime_concrete", 0, 0.6f, 0, 1.3f, 1.3f, 1.3f, 0.1f);
        }
        for (int i = 0; i < lifted.length; i++) {
            lifted[i] = bone();
            Glitch.missing(lifted[i], 0, 0, 0, 0.9f);
            lifted[i].add(Glitch.box("verdant_froglight", 0, 0, 0, 0.5f, 1.1f, 0.5f));
        }
    }

    private void lob(float x, float z, int hit) {
        Cube cube = new Cube();
        Vector3f spot = inside(x, z, YARD - 1);
        cube.from.set(pos.x, 4, pos.z);
        cube.at.set(spot);
        cube.thrown = hit - ticks(34) + ticks(18);
        cube.lands = hit;
        cubes.add(cube);
        while (cubes.size() > MOST) cubes.removeFirst();
        strike(hit, 3, new Hit.Circle(spot.x, spot.z, 1.7f * grow, 0, 3));
    }

    /** Every lying cube flies home: a line from each to the golem. */
    private void recall(int hit) {
        // Too few lying about: it remembers some more
        for (int i = cubes.size(); i < 4; i++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            Cube cube = new Cube();
            cube.at.set((float) Math.sin(a) * 8, 0, (float) Math.cos(a) * 8);
            cube.from.set(cube.at);
            cube.thrown = now();
            cube.lands = now();
            cubes.add(cube);
        }
        for (Cube cube : cubes) {
            cube.home = hit;
            strike(hit, 3, new Hit.Lane(cube.at.x, cube.at.z, pos.x, pos.z, 1.4f * grow, 0, 3));
        }
        heart.set(pos);
    }

    @Override
    protected void aim(int kind, int hit, Frame f) {
        Actor target = stage.target;
        switch (kind) {
            case THROW -> {
                float dx = target.pos.x - pos.x, dz = target.pos.z - pos.z;
                float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
                lob(target.pos.x, target.pos.z, hit);
                for (int side = -1; side <= 1; side += 2) {
                    lob(target.pos.x + dz / far * 4.2f * side, target.pos.z - dx / far * 4.2f * side, hit + ticks(8));
                }
                f.sound("entity.experience_orb.pickup", pos.x, 3, pos.z, 3f, 0.5f);
            }
            case RECALL -> {
                recall(hit);
                f.sound("block.beacon.power_select", pos.x, 3, pos.z, 3f, 0.6f);
                f.notice("THE MEMORIES COME HOME", Glitch.GREEN);
            }
            case SLAM -> {
                Hit.Circle where = stomp(0, m(2f), m(2.2f));
                strike(hit, 4, where);
                shockwave(hit + ticks(5), where.x(), where.z(), where.radius(), 11, 0.3f);
                f.sound("entity.iron_golem.attack", pos.x, 3, pos.z, 3f, 0.6f);
            }
            default -> {
                orbitAt = hit;
                heart.set(pos);
                for (int k = 0; k < 3; k++) {
                    strike(hit + k * ticks(8), 3, new Hit.Sector(pos.x, pos.z, 0.5f, 7.5f, 0, (float) (Math.PI * 2),
                            1.6f, 3.4f));
                }
                f.sound("block.conduit.activate", pos.x, 3, pos.z, 3f, 1.6f);
                f.notice("DUCK", Glitch.CYAN);
            }
        }
    }

    @Override
    protected void act(int kind, int into, int t, Frame f) {
        if (kind == SLAM && into == ticks(24)) {
            Hit.Circle where = stomp(0, m(2f), m(2.2f));
            impact(f, where.x(), where.z());
        }
        if (kind == THROW && into == ticks(18)) f.sound("entity.snowball.throw", pos.x, 4, pos.z, 3f, 0.4f);
    }

    @Override
    protected void linger(int t, Frame f) {
        for (Bone b : boxes) f.bone(b).hide();
        cubes.removeIf(c -> c.home >= 0 && t > c.home + 4);
        for (int i = 0; i < cubes.size() && i < MOST; i++) {
            Cube c = cubes.get(i);
            if (t < c.thrown) continue;
            Frame.State box = Glitch.pose(f, boxes[i]);
            if (t < c.lands) {
                float p = (t - c.thrown) / (float) Math.max(1, c.lands - c.thrown);
                box.at(lerp(c.from.x, c.at.x, p), lerp(c.from.y, 0, p * p), lerp(c.from.z, c.at.z, p))
                        .rotX(t * 0.25).rotY(t * 0.17);
            } else if (c.home >= 0 && t >= c.home - 3) {
                float p = clamp01((t - c.home + 3) / 6f);
                box.at(lerp(c.at.x, heart.x, p), 0.3f, lerp(c.at.z, heart.z, p)).rotY(t * 0.6);
            } else {
                // Lying there; it shivers as the call goes out
                float shake = c.home >= 0 ? 0.12f * sin(t * 2.2) : 0;
                box.at(c.at.x + shake, c.home >= 0 ? 0.2f : 0, c.at.z).rotY(i * 0.7).scale(grow);
            }
            if (t == c.lands && c.lands > c.thrown) Glitch.boom(f, c.at.x, 0.5f, c.at.z);
            if (t == c.home) {
                Glitch.burst(f, c.at.x, 0.5f, c.at.z, 0.6f);
                f.sound("entity.experience_orb.pickup", c.at.x, 1, c.at.z, 1.5f, 1.4f);
            }
        }
        int age = t - orbitAt;
        for (int i = 0; i < lifted.length; i++) {
            if (orbitAt < 0 || age < -ticks(16) || age > ticks(20)) {
                f.bone(lifted[i]).hide();
                continue;
            }
            float out = smooth((age + ticks(16)) / (float) ticks(16));
            double a = i * Math.PI / 3 + t * 0.28;
            float r = 1.5f + 4 * out;
            Glitch.pose(f, lifted[i]).at(heart.x + sin(a) * r, 2.2f, heart.z + cos(a) * r).rotX(t * 0.2).rotY(t * 0.3);
        }
    }
}
