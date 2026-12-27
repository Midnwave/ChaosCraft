package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A wither split by the void, dragging two huge arms. It smashes and sends a ripple, swipes low or
 * high, and spits its own skulls in two fans that fly slowly enough to weave through.
 */
public class SplitSkull extends Beast {
    private static final int LEFT = 0, RIGHT = 1, LOW = 2, HIGH = 3, SKULLS = 4;
    private static final float FAN = 30;

    private Bone[] skulls;
    private int spat;
    private float aimed;
    private final Vector3f mouth = new Vector3f();

    @Override
    public String model() {
        return "toro_wither_terror";
    }

    @Override
    protected float modelScale() {
        return 0.65f;
    }

    @Override
    protected float hover() {
        return 1.2f;
    }

    @Override
    protected String entrance() {
        return "spawn";
    }

    @Override
    protected Blow[] blows() {
        return new Blow[]{
                new Blow("left_smash", 28, 80, 5.6f, 0),
                new Blow("right_smash2", 24, 80, 3.9f, 0),
                new Blow("left_swing", 17, 60, 6f, 0),
                new Blow("right_swing", 17, 60, 6f, 0),
                new Blow("shoot", 18, 40, 11f, ticks(40)),
        };
    }

    @Override
    protected void dress() {
        skulls = new Bone[10];
        for (int i = 0; i < skulls.length; i++) {
            Bone b = bone();
            b.add(Glitch.box("coal_block", 0, 0, 0, 1.0f, 0.9f, 0.9f));
            b.add(Glitch.box("black_concrete", 0, -0.6f, 0.05f, 0.7f, 0.3f, 0.75f));
            for (int side = -1; side <= 1; side += 2) {
                b.add(Glitch.box("sea_lantern", side * 0.24f, 0.08f, 0.47f, 0.24f, 0.2f, 0.06f));
                b.add(Glitch.box("crying_obsidian", side * 0.58f, 0.35f, -0.1f, 0.18f, 0.55f, 0.18f).rotZ(-side * 0.6));
            }
            b.add(Glitch.box("purple_stained_glass", 0, 0, -0.8f, 0.6f, 0.6f, 0.7f));
            b.add(Glitch.box("magenta_stained_glass", 0, 0, -1.35f, 0.34f, 0.34f, 0.45f));
            skulls[i] = b;
        }
    }

    private Hit.Circle smash(boolean left) {
        return left ? stomp(m(-0.8f), m(5.9f), m(4.2f)) : stomp(0, m(3.9f), m(3.8f));
    }

    private float pace() {
        return 0.55f * stage.speed();
    }

    private float way(int volley, int i) {
        return aimed + (float) Math.toRadians((i - 2) * FAN + volley * FAN / 2);
    }

    @Override
    protected void aim(int kind, int hit, Frame f) {
        switch (kind) {
            case LEFT, RIGHT -> {
                Hit.Circle where = smash(kind == LEFT);
                strike(hit, 4, where);
                shockwave(hit + ticks(5), where.x(), where.z(), where.radius(), 11, 0.3f);
                f.sound("entity.wither.ambient", pos.x, 4, pos.z, 2f, 0.6f);
            }
            case LOW -> {
                strike(hit, 3, slice(0.5f, m(9.5f), 115, 115, 0, 0.7f));
                f.notice("JUMP THE ARM", Glitch.GREEN);
            }
            case HIGH -> {
                strike(hit, 3, slice(0.5f, m(9.5f), 115, 115, 1.6f, 3.2f));
                f.notice("DUCK THE ARM", Glitch.CYAN);
            }
            default -> {
                spat = hit;
                aimed = yaw;
                mouth.set(pos);
                // Two fans, the second filling the gaps of the first
                for (int volley = 0; volley < 2; volley++) {
                    int from = hit + volley * ticks(16);
                    for (int i = 0; i < 5; i++) {
                        float a = way(volley, i);
                        draw(from + 6, new Hit.Lane(pos.x + sin(a) * 2, pos.z + cos(a) * 2, pos.x + sin(a) * 14,
                                pos.z + cos(a) * 14, 1.3f, 0, 3));
                        for (int k = 0; 2 + k * pace() < 17; k++) {
                            float d = 2 + k * pace();
                            plan(from + k, 1, new Hit.Circle(pos.x + sin(a) * d, pos.z + cos(a) * d, 0.55f * grow, 0, 3));
                        }
                    }
                }
                f.sound("entity.wither.shoot", pos.x, 4, pos.z, 2f, 0.6f);
            }
        }
    }

    @Override
    protected void act(int kind, int into, int t, Frame f) {
        switch (kind) {
            case LEFT, RIGHT -> {
                Hit.Circle where = smash(kind == LEFT);
                if (into == ticks(kind == LEFT ? 28 : 24)) impact(f, where.x(), where.z());
            }
            case LOW, HIGH -> {
                if (into == ticks(15)) f.sound("entity.ender_dragon.flap", pos.x, kind == LOW ? 0 : 3, pos.z, 3f, 0.6f);
            }
            default -> {
                if (into == ticks(18)) f.sound("entity.wither.shoot", pos.x, 4, pos.z, 3f, 0.8f);
            }
        }
    }

    @Override
    protected void linger(int t, Frame f) {
        for (int volley = 0; volley < 2; volley++) {
            int since = t - spat - volley * ticks(16);
            float d = 2 + since * pace();
            for (int i = 0; i < 5; i++) {
                Bone skull = skulls[volley * 5 + i];
                if (spat == 0 || since < 0 || d >= 17) {
                    f.bone(skull).hide();
                    continue;
                }
                float a = way(volley, i);
                float x = mouth.x + sin(a) * d, z = mouth.z + cos(a) * d;
                Glitch.pose(f, skull).at(x, 1.3f + 1.6f * Math.max(0, 1 - since / 6f), z).rotY(a)
                        .rotZ(0.15 * sin(t * 0.8 + i)).scale(grow);
                if ((t + i) % 4 == 0) f.particle("SOUL", x, 1.3f, z, 1, 0.2f);
            }
        }
    }
}
