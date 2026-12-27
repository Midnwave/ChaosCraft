package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * A floor of boiled sweets as thin as a window. Every tile remembers how long it has been stood on, and
 * once it goes it stays broken and sharp. Keep moving, and never back over the same ones too often.
 */
final class CandyGlass extends FluffyYard {
    private static final float TILE = 2.6f;
    private static final int HALF = 3;
    private static final int SIDE = HALF * 2 + 1;

    private final Bone[] tiles = new Bone[SIDE * SIDE];
    private final Bone[] shards = new Bone[SIDE * SIDE];
    private final int[] worn = new int[SIDE * SIDE];
    private final int[] breakAt = new int[SIDE * SIDE];
    private final boolean[] there = new boolean[SIDE * SIDE];
    private int active, strength, goal = -1, stamps;

    @Override
    protected float yard() {
        // Small enough that there is sweet under every spot inside it
        return 8.5f;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 20;
    }

    private static float tileX(int i) {
        return (i % SIDE - HALF) * TILE;
    }

    private static float tileZ(int i) {
        return (i / SIDE - HALF) * TILE;
    }

    /** The tile under a spot, or -1. */
    private int under(float x, float z) {
        int col = Math.round(x / TILE) + HALF, row = Math.round(z / TILE) + HALF;
        if (col < 0 || col >= SIDE || row < 0 || row >= SIDE) return -1;
        int i = row * SIDE + col;
        return there[i] ? i : -1;
    }

    @Override
    protected void make() {
        active = Math.round(stage.option("active-ticks"));
        strength = Math.max(16, beat(stage.option("strength")));
        String[] sweets = {"pink_stained_glass", "yellow_stained_glass", "lime_stained_glass", "light_blue_stained_glass"};
        for (int i = 0; i < SIDE * SIDE; i++) {
            there[i] = Math.hypot(tileX(i), tileZ(i)) <= 9.6;
            if (!there[i]) continue;
            tiles[i] = bone();
            FluffyShapes.add(tiles[i], sweets[(i % SIDE + i / SIDE * 2) % sweets.length], 0, 0.06f, 0, TILE - 0.15f, 0.1f,
                    TILE - 0.15f);
            shards[i] = bone();
            for (int n = 0; n < 4; n++) {
                shards[i].add(FluffyShapes.box("red_stained_glass", (n % 2 - 0.5f) * 1.2f, 0.4f, (n / 2 - 0.5f) * 1.2f,
                        0.25f, 0.9f, 0.25f).rotX(n * 0.5 - 0.7).rotZ(0.4 - n * 0.3));
            }
        }
    }

    private void crack(int t, int i, Frame f) {
        breakAt[i] = t + Math.max(14, beat(18));
        float x = tileX(i), z = tileZ(i);
        f.sound("block.glass.hit", x, 0, z, 3f, 1.4f);
        f.particle("CRIT", x, 0.3f, z, 12, 0.9f);
        plan(breakAt[i], stage.warn() + active, new Hit.Rect(x, z, TILE / 2 - 0.15f, TILE / 2 - 0.15f, 0, 0, 2.5f));
    }

    @Override
    protected void play(int t, Frame f) {
        int since = t - stage.warn();
        boolean live = since >= 0 && since < active;
        if (live) {
            for (Actor actor : stage.actors) {
                int i = under(actor.pos.x, actor.pos.z);
                if (i < 0 || breakAt[i] > 0 || actor.air > 0.6f) continue;
                if (++worn[i] >= strength) crack(t, i, f);
            }
            // The kitchen hiccups and every tile with someone on it takes a thump
            int gap = Math.max(50, beat(90));
            if (since > 0 && since % gap == gap - 18) {
                f.sound("entity.fox.sniff", 0, 3, 0, 3f, 1.4f);
                f.notice("hic... a heavy hop is coming", 0xFF9AD5);
            }
            if (since > 0 && since % gap == 0) {
                stamps++;
                Hics.hic(f, 0, 3, 0);
                for (Actor actor : stage.actors) {
                    int i = under(actor.pos.x, actor.pos.z);
                    if (i < 0 || breakAt[i] > 0 || actor.sneaking) continue;
                    // The fuller of hiccups you are, the harder you land
                    worn[i] += strength / 4 + Math.min(strength / 4, stage.stacks(actor) * 3);
                    if (worn[i] >= strength) crack(t, i, f);
                }
            }
        }
        float rise = smooth(t / 16f);
        for (int i = 0; i < SIDE * SIDE; i++) {
            if (!there[i]) continue;
            float x = tileX(i), z = tileZ(i);
            boolean broken = breakAt[i] > 0 && t >= breakAt[i];
            boolean cracking = breakAt[i] > 0 && !broken;
            Frame.State tile = f.bone(tiles[i]).at(x, -0.3f * (1 - rise) + (cracking ? sin(t * 2.5) * 0.05f : 0), z);
            Frame.State sharp = f.bone(shards[i]).at(x, 0, z).scale(size);
            if (broken) {
                tile.hide();
                if (t == breakAt[i]) {
                    f.sound("block.glass.break", x, 0, z, 3f, 1f);
                    f.particle("FIREWORK", x, 0.6f, z, 20, 0.8f);
                }
            } else {
                sharp.hide();
                // The more worn a tile is, the more of it shows
                float part = worn[i] / (float) strength;
                if (part > 0.35f && (t + i) % 6 == 0) {
                    f.dust(part > 0.7f ? 0xFF2030 : 0xFFFFFF, x, 0.15f, z, part > 0.7f ? 6 : 3, 0.8f, 1f);
                }
            }
        }
    }

    /** Make for the freshest tile near by, and keep going until there. */
    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn() - 4 || t >= stage.warn() + active) return Coach.NONE;
        int here = under(me.pos.x, me.pos.z);
        if (goal < 0 || breakAt[goal] > 0 || me.distanceXZ(tileX(goal), tileZ(goal)) < 1.2f || goal == here) {
            float best = 1e9f;
            int from = goal;
            for (int i = 0; i < SIDE * SIDE; i++) {
                if (!there[i] || breakAt[i] > 0 || i == here || i == from) continue;
                float far = me.distanceXZ(tileX(i), tileZ(i));
                if (far > 6 || crossesBroken(me.pos.x, me.pos.z, tileX(i), tileZ(i))) continue;
                float cost = worn[i] * 2f + Math.abs(far - TILE) * 6 + (float) Math.hypot(tileX(i), tileZ(i)) * 0.4f;
                if (cost < best) {
                    best = cost;
                    goal = i;
                }
            }
        }
        return goal < 0 ? Coach.NONE : Coach.run(tileX(goal), tileZ(goal), "Keep moving, find a fresh one");
    }

    private boolean crossesBroken(float x1, float z1, float x2, float z2) {
        for (int i = 0; i < SIDE * SIDE; i++) {
            if (!there[i] || breakAt[i] == 0) continue;
            if (fromLine(tileX(i), tileZ(i), x1, z1, x2, z2) < TILE * 0.7f) return true;
        }
        return false;
    }
}
