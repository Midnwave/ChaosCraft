package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A toy cannon lobs burning shot at a chalk mark: punch each one back down its barrel. Its tin soldiers
 * step out on the flanks, take aim along the line you are standing on and fire.
 */
final class TinBattery extends NightTask {
    private static final float EDGE = 11.6f;
    private static final float CANNON = 9;

    private Bone cannon, wheels, drummer, mark;
    private Bone[] soldiers;
    private Tasks.Volley volley;
    private float toX, toZ, width;
    private int needed, flight, fireEvery, rounds, shotsFired;
    private final float[][] aim = new float[4][];
    private final int[] firesAt = {-100, -100, -100, -100};

    @Override
    protected void make() {
        needed = Math.round(stage.option("returns"));
        flight = ticks(stage.option("flight-ticks"));
        fireEvery = Math.max(30, ticks(stage.option("fire-ticks")));
        width = 1.1f * Math.max(0.8f, Math.min(1.5f, stage.size()));
        toX = roll(-2, 2);
        toZ = roll(-5, -4);
        volley = new Tasks.Volley(0, 1.7f, CANNON - 1.6f, toX, toZ, stage.warn() + 10, flight, ticks(24));

        float s = stage.size();
        cannon = bone();
        box(cannon, "iron_block", 0, 1.7f * s, 0.2f, 1.2f * s, 1.2f * s, 3.0f * s);
        box(cannon, "netherite_block", 0, 1.7f * s, -1.35f * s + 0.2f, 1.5f * s, 1.5f * s, 0.3f * s);
        box(cannon, "black_concrete", 0, 1.7f * s, -1.52f * s + 0.2f, 0.7f * s, 0.7f * s, 0.06f);
        box(cannon, "netherite_block", 0, 1.7f * s, 1.8f * s, 1.45f * s, 1.45f * s, 0.4f * s);
        box(cannon, "gold_block", 0, 1.7f * s, 0.2f, 1.3f * s, 1.3f * s, 0.2f * s);
        box(cannon, "red_concrete", 0, 0.9f * s, 0.6f, 1.5f * s, 0.6f * s, 2.4f * s);
        wheels = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                wheels.add(part("dark_oak_planks", side * 1.05f * s, 0, 0, 0.3f, 2.2f * s * 0.72f, 2.2f * s * 0.72f)
                        .rotX(PI / 8 * i));
            }
            box(wheels, "gold_block", side * 1.25f * s, 0, 0, 0.14f, 0.45f, 0.45f);
        }
        drummer = bone();
        soldier(drummer, "blue_wool");
        disc(drummer, "red_concrete", 0.55f, 0.6f, 0.9f, 3);
        disc(drummer, "white_wool", 0.56f, 0.1f, 1.52f, 3);
        soldiers = bones(4);
        for (Bone man : soldiers) {
            soldier(man, "red_wool");
            box(man, "dark_oak_planks", 0.42f, 1.35f, 0.45f, 0.14f, 0.2f, 1.2f);
            box(man, "iron_block", 0.42f, 1.42f, 1.35f, 0.08f, 0.08f, 0.8f);
        }
        mark = ring(bone(), "red_stained_glass", 1.1f, 14, 0.2f, 0.05f, 0);
        ring(mark, "white_concrete", 0.4f, 8, 0.14f, 0.05f, 0);
    }

    private static void soldier(Bone man, String coat) {
        box(man, "blue_wool", -0.17f, 0.45f, 0, 0.24f, 0.9f, 0.26f);
        box(man, "blue_wool", 0.17f, 0.45f, 0, 0.24f, 0.9f, 0.26f);
        box(man, coat, 0, 1.3f, 0, 0.7f, 0.85f, 0.45f);
        box(man, "white_wool", 0, 1.3f, 0.24f, 0.12f, 0.8f, 0.04f);
        box(man, "stripped_birch_wood", 0, 1.98f, 0, 0.45f, 0.45f, 0.45f);
        box(man, "black_concrete", -0.1f, 2.02f, 0.23f, 0.08f, 0.08f, 0.03f);
        box(man, "black_concrete", 0.1f, 2.02f, 0.23f, 0.08f, 0.08f, 0.03f);
        box(man, "black_wool", 0, 2.55f, 0, 0.55f, 0.75f, 0.55f);
        box(man, "gold_block", 0, 2.32f, 0.29f, 0.3f, 0.14f, 0.04f);
    }

    @Override
    protected int window() {
        float shot = stage.option("flight-ticks") * 1.5f + 30;
        return Math.round(needed * shot) + 220;
    }

    @Override
    protected String task() {
        return "Punch the shot back into the cannon";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected void work(int t, Frame f) {
        if (volley.update(f, t)) {
            f.hit(new Hit.Circle(toX, toZ, 2.2f, 0, 3));
            f.particle("EXPLOSION", toX, 1, toZ, 4, 0.8f);
            f.sound("entity.generic.explode", toX, 1, toZ, 2, 1.2f);
        }
        if (roomFor(t) && (t - (stage.warn() - lead())) % fireEvery == 0) {
            // One soldier sights along the line you stand on, a second follows from the other side
            Actor prey = victim(shotsFired++);
            int pairs = rounds++ % 2;
            boolean across = stage.random.nextBoolean();
            int slot = pairs * 2;
            float side = stage.random.nextBoolean() ? 1 : -1;
            book(slot, across, side, across ? prey.pos.z : prey.pos.x, t + lead());
            float other = across ? prey.pos.x : prey.pos.z;
            book(slot + 1, !across, -side, Math.max(-9, Math.min(9, other + (stage.random.nextBoolean() ? 2.6f : -2.6f))),
                    t + lead() + 10);
        }
    }

    private void book(int slot, boolean across, float side, float line, int when) {
        aim[slot] = across ? new float[]{side * EDGE, line, -side * EDGE, line}
                : new float[]{line, -EDGE, line, EDGE};
        firesAt[slot] = when;
        threats.add(new Hit.Lane(aim[slot][0], aim[slot][1], aim[slot][2], aim[slot][3], width, 0, 3), when, 4);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals(Tasks.Volley.ID)) volley.strike(now);
    }

    @Override
    protected boolean done() {
        return volley.returned() >= needed;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        float sunk = -5 * (1 - rise);
        boolean wrecked = succeeded();
        put(f, cannon, 0, sunk, CANNON).rotX(wrecked ? 0.35 : 0);
        put(f, wheels, 0, sunk + 0.8f * stage.size(), CANNON + 0.5f);
        put(f, drummer, 3.4f, sunk + Math.abs(sin(t * 0.3f)) * 0.1f, CANNON).rotY(PI);
        put(f, mark, toX, 0.06f, toZ).rotY(t * 0.05);
        if (wrecked) hide(f, mark);

        for (int i = 0; i < soldiers.length; i++) {
            int when = firesAt[i];
            if (wrecked || aim[i] == null || t < when - lead() || t > when + 18) {
                hide(f, soldiers[i]);
                continue;
            }
            float[] l = aim[i];
            float up = smooth((t - (when - lead())) / 6f);
            double heading = Math.atan2(l[2] - l[0], l[3] - l[1]);
            put(f, soldiers[i], l[0], -2.8f * (1 - up), l[1]).rotY(heading).rotX(t > when && t < when + 6 ? -0.18 : 0);
            if (t == when - lead() + 2) {
                f.sound("item.crossbow.loading_start", l[0], 1.5f, l[1], 3, 0.8f);
            }
            if (t < when && t % 4 == 0) {
                for (int d = 1; d < 9; d++) {
                    float share = d / 9f;
                    f.dust(0xFFB000, l[0] + (l[2] - l[0]) * share, 1.4f, l[1] + (l[3] - l[1]) * share, 1, 0, 0.8f);
                }
            }
            if (t == when) {
                f.sound("entity.generic.explode", l[0], 1.5f, l[1], 2, 1.8f);
                f.particle("LARGE_SMOKE", l[0], 1.5f, l[1], 8, 0.4f);
                for (int d = 1; d < 20; d++) {
                    float share = d / 20f;
                    f.particle("CRIT", l[0] + (l[2] - l[0]) * share, 1.3f, l[1] + (l[3] - l[1]) * share, 3, 0.15f);
                }
            }
        }

        if (!wrecked && volley.flying(t) && t < deadline()) {
            float[] at = volley.at(t);
            f.prop("shot", "item:fire_charge", at[0], at[1], at[2], t * 24, 1.6f);
            f.particle("FLAME", at[0], at[1], at[2], 3, 0.12f);
            f.particle("SMOKE", at[0], at[1], at[2], 2, 0.1f);
        }
        if (t >= stage.warn() && t % 10 == 0 && !wrecked) f.sound("block.note_block.snare", 3.4f, 1, CANNON, 2, 1);
        if (wrecked && (t - succeededAt()) % 8 == 0 && t - succeededAt() < 25) {
            f.particle("EXPLOSION", 0, 2, CANNON, 6, 1.4f);
            f.sound("entity.generic.explode", 0, 2, CANNON, 3, 0.8f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return volley.coach(me, t, "Punch it back!");
    }
}
