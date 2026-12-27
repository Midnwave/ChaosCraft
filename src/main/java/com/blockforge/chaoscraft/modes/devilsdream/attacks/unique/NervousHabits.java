package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The devil's scythe comes for your shins or your neck, and some of its wind-ups are lies. Every
 * needless hop or duck is noted, and sent back to you as one swing more.
 */
final class NervousHabits extends Omen {
    private static final float AWAY = 8;
    private static final float BLADE = 14;
    private static final float ARC = 1.2f;

    private static final class Swing {
        int tell, from, ticks, side;
        boolean low, feint, taken;
    }

    private final List<Swing> swings = new ArrayList<>();
    private final List<Swing> spare = new ArrayList<>();
    private final Map<UUID, boolean[]> before = new HashMap<>();
    private final List<Actor> flinched = new ArrayList<>();
    private Bone devil, arm, blade, spareArm, spareBlade;
    private int end;

    @Override
    protected void build() {
        int real = count("swings");
        int feints = count("feints");
        int sweep = timed(24, 20);
        int gap = timed(stage.option("gap-ticks"), 30);
        int tell = timed(stage.option("tell-ticks"), 14);
        hold(Fence.circle(0, 0, 5));

        List<Boolean> lies = new ArrayList<>();
        for (int i = 0; i < real; i++) lies.add(false);
        for (int i = 0; i < feints; i++) lies.add(1 + stage.random.nextInt(lies.size()), true);
        int at = Math.max(stage.warn(), 20) - tell;
        at = Math.max(at, 8);
        for (boolean lie : lies) {
            Swing swing = new Swing();
            swing.tell = at;
            swing.from = at + tell;
            swing.ticks = sweep;
            swing.feint = lie;
            swing.low = swings.isEmpty() || stage.random.nextBoolean();
            swing.side = stage.random.nextBoolean() ? 1 : -1;
            swings.add(swing);
            // The blade from its other hand has room to pass in the pause that follows
            Swing extra = new Swing();
            extra.from = swing.from + sweep + 6;
            extra.tell = extra.from - 16;
            extra.ticks = Math.max(16, gap - 12);
            extra.side = -swing.side;
            spare.add(extra);
            at += tell + sweep + gap;
        }
        end = at + 16;

        devil = bone();
        Decor.person(devil, "red_concrete", "black_wool", "black_wool", 2.3f);
        for (int side = -1; side <= 1; side += 2) {
            beam(devil, "bone_block", side * 0.45f, 4.6f, 0, side * 1.1f, 5.6f, 0, 0.28f);
        }
        arm = bone();
        blade = bone();
        spareArm = bone();
        spareBlade = bone();
        for (Bone shaft : new Bone[]{arm, spareArm}) box(shaft, "stripped_crimson_stem", 0, 0, 0.5f, 0.26f, 0.26f, 1);
        for (Bone edge : new Bone[]{blade, spareBlade}) {
            box(edge, "iron_block", 0, 0, 0.5f, 0.6f, 0.14f, 1);
            box(edge, "redstone_block", 0, 0.09f, 0.5f, 0.12f, 0.06f, 1);
        }
    }

    @Override
    public int duration() {
        return end;
    }

    /** An outline ahead of time would give the lies away. */
    @Override
    protected boolean foretell() {
        return false;
    }

    private static float angle(Swing swing, int t) {
        float p = (t - swing.from) / (float) swing.ticks;
        return PI + swing.side * lerp(-ARC, ARC, Math.max(0, Math.min(1, p)));
    }

    private static boolean sweeping(Swing swing, int t) {
        return !swing.feint && t >= swing.from && t < swing.from + swing.ticks;
    }

    private static Hit.Lane edge(Swing swing, int t) {
        float a = angle(swing, t);
        float low = swing.low ? 0 : NECK;
        return new Hit.Lane(sin(a) * 2, AWAY + cos(a) * 2, sin(a) * BLADE, AWAY + cos(a) * BLADE, 0.6f, low,
                swing.low ? 0.35f : 2.4f);
    }

    @Override
    protected List<Hit> live(int t) {
        List<Hit> out = new ArrayList<>(2);
        for (Swing swing : swings) if (sweeping(swing, t)) out.add(edge(swing, t));
        for (Swing swing : spare) if (swing.taken && sweeping(swing, t)) out.add(edge(swing, t));
        return out;
    }

    /** Would a swing of this height reach them within the next moment? */
    private boolean due(Actor actor, boolean low, int t) {
        for (int k = -2; k <= 18; k++) {
            for (Hit hit : live(t + k)) {
                if (hit instanceof Hit.Lane lane && lane.yMin() < 1 == low
                        && fromLine(actor.pos.x, actor.pos.z, lane.x1(), lane.z1(), lane.x2(), lane.z2()) < 1.4f) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void step(int t, Frame f) {
        for (Actor actor : stage.actors) {
            boolean up = actor.air > 0.05f;
            boolean down = actor.sneaking;
            boolean[] was = before.computeIfAbsent(actor.id, k -> new boolean[2]);
            boolean hopped = up && !was[0];
            boolean ducked = down && !was[1];
            was[0] = up;
            was[1] = down;
            if (t < swings.getFirst().tell) continue;
            if (hopped && !due(actor, true, t)) sendBack(t, f, actor, true);
            else if (ducked && !due(actor, false, t)) sendBack(t, f, actor, false);
        }
        if (t == end - 14) {
            for (Actor actor : stage.actors) {
                if (flinched.contains(actor)) continue;
                fear().soothe(actor);
                f.notice("You never flinched", 0x80FF80);
            }
        }
        scene(t, f);
    }

    private void sendBack(int t, Frame f, Actor actor, boolean low) {
        for (Swing extra : spare) {
            if (extra.taken || extra.tell < t + 2) continue;
            extra.taken = true;
            extra.low = low;
            f.notice(low ? "It saw you hop. Here's one more" : "It saw you duck. Here's one more", 0xFF3030);
            f.sound("entity.witch.celebrate", 0, 3, AWAY, 4f, 0.6f);
            if (!flinched.contains(actor)) {
                flinched.add(actor);
                fear().frighten(f, actor);
            }
            return;
        }
    }

    private void scene(int t, Frame f) {
        float rise = smooth(t / 20f);
        put(f, devil, 0, -6 * (1 - rise), AWAY + 0.6f);
        pose(t, f, swings, arm, blade, rise, false);
        pose(t, f, spare, spareArm, spareBlade, rise, true);
    }

    private void pose(int t, Frame f, List<Swing> list, Bone shaft, Bone edge, float rise, boolean extra) {
        Swing now = null;
        for (Swing swing : list) {
            if (extra && !swing.taken) continue;
            if (t >= swing.tell && t < swing.from + swing.ticks + 4) {
                now = swing;
                break;
            }
        }
        if (now == null) {
            if (extra || rise < 1) {
                hide(f, shaft, edge);
                return;
            }
            stretch(f, shaft, 1.2f, 3, AWAY, 2.4f, 4.5f, AWAY - 0.5f);
            stretch(f, edge, 2.4f, 4.5f, AWAY - 0.5f, -0.5f, 5.4f, AWAY - 1);
            return;
        }
        float a = angle(now, t);
        float raised = smooth((t - now.tell) / 8f);
        float height = lerp(3, now.low ? 0.18f : 1.9f, raised);
        // A lie is pulled back instead of swung
        if (now.feint && t >= now.from) height = lerp(height, 3.4f, smooth((t - now.from) / 8f));
        float sx = sin(a);
        float sz = cos(a);
        stretch(f, shaft, sx * 0.8f, 3, AWAY + sz * 0.8f, sx * 3, height, AWAY + sz * 3);
        stretch(f, edge, sx * 3, height, AWAY + sz * 3, sx * BLADE, height, AWAY + sz * BLADE);
        if (t == now.tell) {
            f.sound(now.low ? "item.trident.return" : "block.bell.resonate", 0, 2, AWAY, 4f, now.low ? 0.6f : 1.6f);
        }
        if (t == now.from && !now.feint) f.sound("entity.player.attack.sweep", 0, 1, 2, 4f, now.low ? 0.6f : 1.2f);
        // Lies are marked like the truth
        if (t % 4 == 0 && t < now.from) f.warn(edge(now, now.from + now.ticks / 2), now.low ? 0xFF8030 : 0x6080FF);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (me.distanceXZ(0, 0) > 4.6f) return Coach.run(0, 0, "Back to the middle");
        boolean jump = false;
        boolean duck = false;
        for (int k = 0; k <= 2; k++) {
            for (Hit hit : live(t + k)) {
                if (!(hit instanceof Hit.Lane lane)) continue;
                if (fromLine(me.pos.x, me.pos.z, lane.x1(), lane.z1(), lane.x2(), lane.z2()) > 1.25f) continue;
                if (lane.yMin() < 1) jump |= me.air <= 0.001f && k > 0;
                else duck = true;
            }
        }
        if (jump) return Coach.jumpNow();
        return duck ? Coach.duck() : Coach.NONE.saying("Hold your nerve");
    }
}
