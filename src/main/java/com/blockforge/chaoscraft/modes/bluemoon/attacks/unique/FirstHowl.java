package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The night is full of howls that answer one another. Every one of them is an echo but the first: watch
 * which wolf begins it, and go and punch that one.
 */
final class FirstHowl extends MoonJob {
    private static final float OUT = 8.5f, RING_SPEED = 0.42f;

    private final List<Integer> rings = new ArrayList<>();
    private final List<float[]> clods = new ArrayList<>();
    private final Bone[] snow = new Bone[4];
    private Bone[] rocks, collars, howls;
    private Bone moon;
    private float[][] spots;
    private int[] order;
    private int count, rounds, found, gap, choose, from, wrongAt = -100, nextClod, struck = -100;
    private boolean punished, right, wrong;
    private Actor striker;

    @Override
    protected void make() {
        count = Math.round(stage.option("wolves"));
        rounds = Math.round(stage.option("rounds"));
        gap = ticks(stage.option("howl-gap-ticks"), 9);
        choose = ticks(80, 60);
        from = stage.warn() + 8;
        nextClod = stage.warn() + 40;
        float turn = stage.random.nextFloat() * TAU;
        spots = new float[count][];
        rocks = new Bone[count];
        collars = new Bone[count];
        howls = new Bone[count];
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, OUT, turn);
            rocks[i] = bone();
            rocks[i].add(box("cobbled_deepslate", 0, 0.35f, 0, 1.6f, 0.7f, 1.4f).rotY(0.4 * i));
            rocks[i].add(box("polished_deepslate", 0, 0.85f, -0.1f, 1.1f, 0.35f, 1f).rotY(-0.3 * i));
            rocks[i].add(box("snow_block", 0.25f, 1.05f, 0.2f, 0.5f, 0.1f, 0.5f));
            collars[i] = bone();
            ring(collars[i], "sea_lantern", 1f, 14, 0.14f, 0.12f, 0);
            howls[i] = bone();
            ring(howls[i], "light_blue_stained_glass", 0.7f, 12, 0.1f, 0.1f, 0);
            ring(howls[i], "white_stained_glass", 1.2f, 16, 0.08f, 0.08f, 0.45f);
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 3f * stage.size(), 90);
        for (int i = 0; i < snow.length; i++) {
            snow[i] = bone();
            orb(snow[i], "snow_block", 0.6f, 0, 0, 0);
        }
        shuffle(-1);
    }

    /** A new pack order whose first is not the last one asked for. */
    private void shuffle(int previous) {
        order = new int[count];
        for (int i = 0; i < count; i++) order[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        if (order[0] == previous) {
            int swap = order[0];
            order[0] = order[1];
            order[1] = swap;
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        float round = count * stage.option("howl-gap-ticks") + 110;
        return Math.round((rounds * round + 160) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Punch the wolf that howls FIRST";
    }

    private int chorusEnd() {
        return from + count * gap;
    }

    private boolean choosing(int t) {
        return t >= chorusEnd() + 4 && t < chorusEnd() + 4 + choose;
    }

    private void howl(int wolf, Frame f) {
        float x = spots[wolf][0], z = spots[wolf][1];
        f.sound("entity.wolf.ambient", x, 2, z, 3f, 0.75f);
        f.particle("NOTE", x, 2.8f, z, 4, 0.5f);
        f.particle("END_ROD", x, 2.4f, z, 10, 0.3f);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < from || found >= rounds) return;
        if (t < chorusEnd() && (t - from) % gap == 0) howl(order[(t - from) / gap], f);
        if (t == chorusEnd()) {
            // The whole pack's voice comes back off the middle of the yard
            rings.add(t + 14);
            replan();
            f.sound("entity.wolf.growl", 0, 2, 0, 4f, 0.5f);
            f.notice("Who began it?", GOLD);
        }
        for (int i = 0; i < count && choosing(t); i++) {
            f.target("wolf" + i, spots[i][0], 1.6f, spots[i][1], 0.9f);
        }
        if (right) {
            right = false;
            found++;
            stage.release(striker);
            float x = spots[order[0]][0], z = spots[order[0]][1];
            chime(f, x, 2, z, 4f, 1.8f);
            f.particle("TOTEM_OF_UNDYING", x, 1.5f, z, 30, 0.6f);
            if (found < rounds) {
                f.notice(found + " of " + rounds + " packs silenced", GOLD);
                shuffle(order[0]);
                from = t + 24;
            }
        } else if (wrong) {
            wrong = false;
            wrongAt = t;
            if (!punished) f.affect(UniqueKit.STATUS, 1, striker.pos.x, striker.pos.z, 0.6f);
            punished = true;
            f.sound("entity.wolf.angry_growl", 0, 2, 0, 4f, 0.8f);
            f.notice("That was only an echo", BLOOD);
            shuffle(order[0]);
            from = t + 24;
        } else if (t == chorusEnd() + 4 + choose) {
            f.notice("The pack starts again", SILVER);
            shuffle(order[0]);
            from = t + 20;
        }
        if (t >= nextClod) {
            float[] at = UniqueKit.ahead(stage.target, 9, 10.5f);
            clods.add(new float[]{t + 30, at[0], at[1]});
            nextClod = t + ticks(46, 26);
            replan();
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("wolf") || !choosing(now) || now - struck < 12) return;
        struck = now;
        striker = by;
        if (id.equals("wolf" + order[0])) right = true;
        else wrong = true;
    }

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int born : rings) {
            float r = (t - born) * RING_SPEED;
            if (r >= 0 && r < 12.5f) hits.add(new Hit.Ring(0, 0, r, 0.4f, 0, 0.55f));
        }
        for (float[] clod : clods) {
            if (t >= clod[0] && t < clod[0] + 3) hits.add(new Hit.Circle(clod[1], clod[2], 1.1f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(moon).at(0, 16 - 10 * (1 - rise), 0).rotY(t * 0.005);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1], face = heading(-x, -z);
            f.bone(rocks[i]).at(x, -2 * (1 - rise), z);
            boolean calling = !succeeded() && found < rounds && t >= from && t < chorusEnd()
                    && order[(t - from) / gap] == i && (t - from) % gap < Math.max(8, gap - 4);
            f.prop("wolf" + i, "mob:wolf", x, 1f - 2 * (1 - rise) + (calling ? 0.25f : 0), z,
                    (float) Math.toDegrees(-face), calling ? 1.9f : 1.6f);
            if (calling) {
                int since = (t - from) % gap;
                f.bone(collars[i]).at(x, 1.15f, z).scale(1 + since * 0.03f);
                f.bone(howls[i]).at(x, 2.5f + since * 0.05f, z).scale(0.6f + since * 0.07f);
            } else {
                f.bone(collars[i]).hide();
                f.bone(howls[i]).hide();
                if (choosing(t) && t % 8 == 0) dustRing(f, FROST, x, 0.2f, z, 1.4f, 12);
            }
        }
        for (Hit hit : hurting(t)) {
            if (hit instanceof Hit.Ring r && t % 2 == 0 && r.radius() > 0.4f) {
                dustRing(f, TIDE, 0, 0.3f, 0, r.radius(), Math.min(48, Math.round(r.radius() * 6)));
            }
        }
        int slot = 0;
        for (float[] clod : clods) {
            float left = clod[0] - t;
            if (left < -5 || left > 30 || slot >= snow.length) continue;
            f.bone(snow[slot++]).at(clod[1], Math.max(0.3f, left * 0.35f), clod[2]).rotX(t * 0.2);
            if (left > 0 && t % 5 == 0) dustRing(f, SILVER, clod[1], 0.15f, clod[2], 1.1f, 10);
            if (left == 0) burst(f, clod[1], 0.3f, clod[2], 1.2f);
        }
        for (int i = slot; i < snow.length; i++) f.bone(snow[i]).hide();
        if (t - wrongAt < 12 && t % 3 == 0) f.particle("SCULK_SOUL", 0, 1.5f, 0, 10, 2f);
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 5);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (found >= rounds) return Coach.NONE;
        float x = spots[order[0]][0], z = spots[order[0]][1];
        if (!choosing(t)) return Coach.go(x * 0.3f, z * 0.3f, "Listen for the first howl");
        float back = 1 - 2f / OUT;
        Coach go = Coach.run(x * back, z * back, "Punch the one that began it").lookingAt(x, z);
        return me.distanceXZ(x, z) <= 3.5f ? go.striking("wolf" + order[0]) : go;
    }
}
