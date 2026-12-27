package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The moon's archer. Fans of moon arrows (stand in the gaps, then change gap), a rain of arrows that
 * walks in on you, and a great piercing volley that only a moon-stone between you and the bow will stop.
 */
final class SeleneHunter extends LunarBoss {
    private static final int FAN = 7, RAIN = 6, STONES = 3;
    private static final float SPAN = 0.34f, REACH = 16;

    private final Bone[] lines = new Bone[FAN];
    private final Bone[] arrows = new Bone[FAN];
    private final Bone[] marks = new Bone[RAIN];
    private final Bone[] sheaves = new Bone[RAIN];
    private final Bone[] stones = new Bone[STONES];
    private Bone volley;
    private final float[][] drops = new float[RAIN][2];
    private final float[][] spots = new float[STONES][2];

    @Override
    public String model() {
        return "cursed_archer";
    }

    @Override
    protected float modelScale() {
        return 1.05f;
    }

    @Override
    protected float reach() {
        return 7;
    }

    @Override
    protected void plan(int count) {
        for (int i = 0; i < FAN; i++) {
            lines[i] = Lunar.link(bone(), "red_stained_glass", 0.09f);
            arrows[i] = arrow(1);
        }
        for (int i = 0; i < RAIN; i++) {
            marks[i] = bone();
            Lunar.floorRing(marks[i], "red_concrete", 1.5f, 14);
            sheaves[i] = bone();
            for (int k = 0; k < 7; k++) {
                float a = Lunar.TAU * k / 7;
                float r = k == 0 ? 0 : 0.9f;
                sheaves[i].add(Lunar.box("end_rod", sin(a) * r, 0.7f + (k % 3) * 0.25f, cos(a) * r, 1f, 1.5f, 1f));
                sheaves[i].add(Lunar.box("light_blue_stained_glass", sin(a) * r, 1.7f + (k % 3) * 0.25f, cos(a) * r,
                        0.3f, 0.3f, 0.06f).rotY(a));
            }
        }
        for (int i = 0; i < STONES; i++) {
            stones[i] = bone();
            stones[i].add(Lunar.box("end_stone_bricks", 0, 1.5f, 0, 1.8f, 3f, 1.2f));
            stones[i].add(Lunar.box("chiseled_stone_bricks", 0, 3.2f, 0, 1.5f, 0.45f, 1f));
            stones[i].add(Lunar.box("pearlescent_froglight", 0, 2.1f, 0, 0.6f, 0.6f, 1.3f).rotZ(Lunar.PI / 4));
            stones[i].add(Lunar.box("calcite", 0, 0.2f, 0, 2.2f, 0.4f, 1.6f));
        }
        volley = bone();
        for (int i = 0; i < 40; i++) {
            float x = (i % 10 - 4.5f) * 1.9f + (i / 10) * 0.45f;
            float y = 0.5f + (i / 10) * 0.6f;
            volley.add(Lunar.box("end_rod", x, y, (i * 7 % 10) * 0.35f, 0.9f, 1.4f, 0.9f).rotX(Lunar.PI / 2));
        }
        for (String move : order(count, "fan", "rain", "pierce")) {
            switch (move) {
                case "fan" -> add("fan", 30, 15, 66);
                case "rain" -> add("rain", 30, 28, 90);
                default -> addWaiting("pierce", 24, Math.max(24, stage.warn() + 14 - ticks(45)), 90);
            }
        }
        dies(134);
    }

    private Bone arrow(float size) {
        Bone arrow = bone();
        arrow.add(Lunar.box("stripped_birch_log[axis=z]", 0, 0, 0, 0.12f * size, 0.12f * size, 1.4f * size));
        arrow.add(Lunar.box("diamond_block", 0, 0, 0.85f * size, 0.28f, 0.1f, 0.4f).rotY(Lunar.PI / 4));
        arrow.add(Lunar.box("light_blue_stained_glass", 0, 0, -0.75f * size, 0.5f, 0.06f, 0.4f));
        arrow.add(Lunar.box("light_blue_stained_glass", 0, 0, -0.75f * size, 0.06f, 0.5f, 0.4f));
        return arrow;
    }

    @Override
    protected void commit(Act act) {
        for (int i = 0; i < RAIN; i++) {
            if (i % 2 == 0) {
                drops[i][0] = act.aim.x + (i == 0 ? 0 : (stage.random.nextFloat() - 0.5f) * 2);
                drops[i][1] = act.aim.z + (i == 0 ? 0 : (stage.random.nextFloat() - 0.5f) * 2);
            } else {
                float a = stage.random.nextFloat() * Lunar.TAU;
                drops[i][0] = act.aim.x + sin(a) * 3;
                drops[i][1] = act.aim.z + cos(a) * 3;
            }
        }
        // The stones rise between it and the far side of the arena
        float toward = act.yaw;
        for (int i = 0; i < STONES; i++) {
            float a = toward + (i - 1) * 0.75f;
            Vector3f spot = inside(ahead(act.from, a, 5.2f), 8);
            spots[i][0] = spot.x;
            spots[i][1] = spot.z;
        }
    }

    @Override
    protected String animation(Act act) {
        return switch (act.kind) {
            case "fan" -> "shoot_1";
            case "rain" -> "shoot_2";
            default -> "shoot_3";
        };
    }

    /** The heading of arrow {@code i} of a volley; the second volley fills the gaps of the first. */
    private float line(Act act, int wave, int i) {
        return act.yaw + (i - (FAN - 1) / 2f) * SPAN + wave * SPAN / 2;
    }

    private int fanStrike(Act act, int wave) {
        return act.go + ticks(15) + 6 + wave * 22;
    }

    private int drop(Act act, int i) {
        return act.go + ticks(28) + 6 + i * 6;
    }

    private Vector3f eye(Act act) {
        return new Vector3f(act.from.x, 3.0f, act.from.z);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        switch (act.kind) {
            case "fan" -> {
                for (int wave = 0; wave < 2; wave++) {
                    int strike = fanStrike(act, wave);
                    if (t < strike || t > strike + 3) continue;
                    for (int i = 0; i < FAN; i++) {
                        Vector3f end = ahead(act.from, line(act, wave, i), REACH);
                        Vector3f start = ahead(act.from, line(act, wave, i), 2);
                        hits.add(new Hit.Lane(start.x, start.z, end.x, end.z, 0.55f, 0, 2.4f));
                    }
                }
            }
            case "rain" -> {
                for (int i = 0; i < RAIN; i++) {
                    if (t >= drop(act, i) && t <= drop(act, i) + 3) {
                        hits.add(new Hit.Circle(drops[i][0], drops[i][1], 1.5f, 0, 4));
                    }
                }
            }
            default -> {
                for (int volleys = 0; volleys < 2; volleys++) {
                    int strike = act.go + ticks(45) + volleys * 12;
                    if (t == strike) hits.add(new Hit.Gaze(eye(act), 0, 0, YARD + 3));
                }
            }
        }
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone stone : stones) if (stone == bone) return true;
        return false;
    }

    @Override
    protected void tidy(Frame f) {
        for (Bone b : lines) Lunar.on(f,b).hide();
        for (Bone b : arrows) Lunar.on(f,b).hide();
        for (Bone b : marks) Lunar.on(f,b).hide();
        for (Bone b : sheaves) Lunar.on(f,b).hide();
        for (Bone b : stones) Lunar.on(f,b).hide();
        Lunar.on(f,volley).hide();
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        if (!act.set) return;
        switch (act.kind) {
            case "fan" -> {
                int wave = t <= fanStrike(act, 0) + 3 ? 0 : 1;
                int strike = fanStrike(act, wave);
                for (int i = 0; i < FAN; i++) {
                    float a = line(act, wave, i);
                    if (t < strike) {
                        Vector3f start = ahead(act.from, a, 2), end = ahead(act.from, a, REACH);
                        Lunar.stretch(Lunar.on(f,lines[i]), start.x, 0.1f, start.z, end.x, 0.1f, end.z);
                    } else if (t <= strike + 6) {
                        Vector3f p = ahead(act.from, a, 3 + (t - strike) * 2.4f);
                        Lunar.on(f,arrows[i]).at(p.x, 1.2f, p.z).rotY(a).scale(2, 2, 2.5f);
                        f.particle("END_ROD", p.x, 1.2f, p.z, 4, 0.3f);
                    }
                }
                if (t == strike) f.sound("item.crossbow.shoot", pos.x, 2, pos.z, 4f, 0.6f);
                if (t == act.go) f.sound("item.crossbow.loading_start", pos.x, 2, pos.z, 3f, 0.7f);
            }
            case "rain" -> {
                for (int i = 0; i < RAIN; i++) {
                    int due = drop(act, i);
                    if (t < due) {
                        Lunar.on(f,marks[i]).at(drops[i][0], 0, drops[i][1]).rotY(t * 0.1);
                        if (t >= due - 8) Lunar.on(f,sheaves[i]).at(drops[i][0], (due - t) * 1.6f, drops[i][1]).rotY(i);
                    } else if (t < due + 16) {
                        Lunar.on(f,sheaves[i]).at(drops[i][0], -0.1f, drops[i][1]).rotY(i)
                                .scale(1, 1 - smooth((t - due - 8) / 8f) * 0.95f, 1);
                    }
                    if (t == due) {
                        f.sound("entity.arrow.hit", drops[i][0], 0, drops[i][1], 3f, 0.6f);
                        f.particle("CRIT", drops[i][0], 0.5f, drops[i][1], 20, 0.8f);
                    }
                }
                if (t == act.go + ticks(28)) f.sound("entity.arrow.shoot", pos.x, 3, pos.z, 4f, 0.5f);
            }
            default -> {
                int strike = act.go + ticks(45);
                float up = smooth((t - act.commit) / 12f) * (1 - smooth((t - strike - 20) / 8f));
                for (int i = 0; i < STONES; i++) {
                    Lunar.on(f,stones[i]).at(spots[i][0], 0, spots[i][1])
                            .rotY(Lunar.heading(spots[i][0] - act.from.x, spots[i][1] - act.from.z))
                            .scale(1, Math.max(0.01f, up), 1);
                    if (t == act.commit) f.particle("CLOUD", spots[i][0], 0.3f, spots[i][1], 15, 0.9f);
                }
                if (t == act.commit) {
                    f.notice("Get BEHIND a moon-stone, out of the bow's sight", Lunar.BLOOD);
                    f.sound("block.deepslate.break", pos.x, 1, pos.z, 4f, 0.5f);
                }
                if (t >= act.go && t < strike && t % 3 == 0) {
                    f.particle("ENCHANTED_HIT", pos.x, 3, pos.z, 10, 0.6f);
                    for (int k = 2; k <= 8; k += 2) {
                        Vector3f p = ahead(act.from, act.yaw, k);
                        f.dust(0xFFFFFF, p.x, 2.6f, p.z, 1, 0.1f, 1.2f);
                    }
                }
                for (int volleys = 0; volleys < 2; volleys++) {
                    int at = strike + volleys * 12;
                    if (t >= at && t < at + 8) {
                        Vector3f p = ahead(act.from, act.yaw, 1 + (t - at) * 2.2f);
                        Lunar.on(f,volley).at(p.x, 0, p.z).rotY(act.yaw);
                    }
                    if (t == at) {
                        f.sound("item.trident.riptide_1", pos.x, 2, pos.z, 5f, 0.6f);
                        f.sound("entity.arrow.shoot", pos.x, 2, pos.z, 5f, 0.4f);
                    }
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (act.set && act.kind.equals("pierce") && t <= act.go + ticks(45) + 13) {
            float best = Float.MAX_VALUE;
            float x = me.pos.x, z = me.pos.z;
            for (float[] stone : spots) {
                float dx = stone[0] - act.from.x, dz = stone[1] - act.from.z;
                float length = (float) Math.hypot(dx, dz);
                float bx = stone[0] + dx / length * 1.5f, bz = stone[1] + dz / length * 1.5f;
                float far = me.distanceXZ(bx, bz);
                if (far < best && Math.hypot(bx, bz) < YARD - 0.4f) {
                    best = far;
                    x = bx;
                    z = bz;
                }
            }
            return Coach.run(x, z, "Behind the stone!");
        }
        return super.coach(t, me);
    }

    @Override
    protected String tip(Act act) {
        return switch (act.kind) {
            case "fan" -> "Stand between the arrow lines, then change gap";
            case "rain" -> "Keep stepping out of the circles";
            case "pierce" -> "Put a moon-stone between you and the bow";
            default -> "Selene's Hunter";
        };
    }
}
