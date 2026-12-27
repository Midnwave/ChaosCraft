package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import java.util.*;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * He counts what you owe on a great abacus and collects once for every bead: the more brands the
 * hottest of you carries, the longer the bill. A ring to jump, a ledger chain to step off, a hook to
 * duck under.
 */
class DebtCollector extends DoomShow {
    private static final float HOME = 8;
    private static final float DESK = 11.5f;
    private static final int LOCK = 30;

    private static final int RING = 0, SWEEP = 1, LANE = 2;

    private Bone body, head, arm, frame, hook, chain;
    private Bone[] beads;
    private int debt;
    private int[] kind;
    private float[] sweepFrom;
    private float[][] lanes;
    private final Set<UUID> burnt = new HashSet<>();

    @Override
    protected void build() {
        debt = Math.round(stage.option("beads")) + Math.min(3, stage.stacks(Brands.hottest(stage)));
        kind = new int[debt];
        sweepFrom = new float[debt];
        lanes = new float[debt][];
        // All three kinds come round, and never the same one twice running
        List<Integer> bag = new ArrayList<>();
        for (int i = 0; i < debt; i++) {
            if (bag.isEmpty()) {
                bag.addAll(List.of(RING, SWEEP, LANE));
                Collections.shuffle(bag, stage.random);
                if (i > 0 && bag.getFirst() == kind[i - 1]) Collections.swap(bag, 0, 1);
            }
            kind[i] = bag.removeFirst();
            sweepFrom[i] = stage.random.nextBoolean() ? 1 : -1;
        }

        body = bone();
        body.add(block("black_concrete", 0, 1.3f, 0, 2.2f, 2.6f, 1.2f));
        body.add(block("black_wool", 0, 3.2f, 0, 1.6f, 1.4f, 0.9f));
        body.add(block("black_wool", -1.1f, 3.4f, 0, 0.6f, 0.6f, 0.9f));
        body.add(block("black_wool", 1.1f, 3.4f, 0, 0.6f, 0.6f, 0.9f));
        body.add(block("gold_block", 0, 2.9f, -0.5f, 0.5f, 0.5f, 0.15f).rotZ(PI / 4));
        head = bone();
        head.add(block("bone_block", 0, 0.3f, 0, 0.8f, 0.8f, 0.7f));
        head.add(block("black_concrete", -0.18f, 0.4f, -0.36f, 0.18f, 0.18f, 0.05f));
        head.add(block("black_concrete", 0.18f, 0.4f, -0.36f, 0.18f, 0.18f, 0.05f));
        head.add(block("black_wool", 0, 0.55f, 0.15f, 1.1f, 0.9f, 0.7f));
        arm = bone();
        arm.add(block("black_wool", 0, 0, -0.8f, 0.4f, 0.4f, 1.6f));
        arm.add(block("bone_block", 0, 0, -1.75f, 0.3f, 0.3f, 0.4f));

        frame = bone();
        frame.add(block("dark_oak_log", -3.2f, 0, 0, 0.3f, 4.2f, 0.3f));
        frame.add(block("dark_oak_log", 3.2f, 0, 0, 0.3f, 4.2f, 0.3f));
        frame.add(block("dark_oak_log[axis=x]", 0, 2.1f, 0, 6.7f, 0.3f, 0.3f));
        frame.add(block("dark_oak_log[axis=x]", 0, -2.1f, 0, 6.7f, 0.3f, 0.3f));
        for (int row = 0; row < 3; row++) frame.add(block("iron_bars", 0, 1.3f - row * 1.3f, 0, 6.4f, 0.12f, 0.12f));
        beads = new Bone[debt];
        for (int i = 0; i < debt; i++) {
            beads[i] = bone();
            ball(beads[i], "gold_block", 0.34f, 0, 0, 0);
        }

        hook = bone();
        hook.add(block("iron_block", 0, 0, 7, 0.25f, 0.3f, 14));
        hook.add(block("iron_block", 0.8f, 0, 13.8f, 1.8f, 0.3f, 0.35f));
        hook.add(block("iron_block", 1.6f, 0, 13.1f, 0.35f, 0.3f, 1.6f));
        chain = bone();
        for (int i = 0; i < 14; i++) chain.add(block("iron_chain[axis=z]", 0, 0, i * 1.4f + 0.7f, 0.8f, 0.8f, 1.4f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private int every() {
        return Math.max(40, ticks(stage.option("collect-every")));
    }

    private int strike(int i) {
        return stage.warn() + LOCK + i * every();
    }

    private float ringSpeed() {
        return Brands.limit(0.5f * stage.speed(), 0.45f, 0.65f);
    }

    private int sweepTicks() {
        return Math.max(14, Math.min(28, ticks(20)));
    }

    @Override
    public int duration() {
        return strike(debt - 1) + 44;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < debt; i++) {
            int since = t - strike(i);
            if (since < 0) continue;
            if (kind[i] == RING) {
                float radius = 1.5f + since * ringSpeed();
                if (radius < 19) hits.add(new Hit.Ring(0, HOME, radius, 0.6f, 0, 0.6f));
            } else if (kind[i] == SWEEP) {
                if (since > sweepTicks()) continue;
                float a = sweepAngle(i, since / (float) sweepTicks());
                hits.add(new Hit.Sector(0, HOME, 1, 20, a - 0.13f, a + 0.13f, 1.5f, 2.6f));
            } else if (since < 3 && lanes[i] != null) {
                float[] l = lanes[i];
                hits.add(new Hit.Lane(l[0], l[1], l[2], l[3], Brands.limit(1.6f * stage.size(), 1.3f, 2.4f), 0, 3));
            }
        }
        return hits;
    }

    /** The hook swings from one side of the yard to the other; PI is straight toward the players. */
    private float sweepAngle(int i, float u) {
        return PI + sweepFrom[i] * lerp(-1.65f, 1.65f, u);
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        for (int i = 0; i < debt; i++) {
            if (t == strike(i) - LOCK && kind[i] == LANE) {
                Actor who = Brands.hottest(stage);
                float dx = who.pos.x, dz = who.pos.z - HOME;
                float far = (float) Math.max(0.5, Math.hypot(dx, dz));
                lanes[i] = new float[]{0, HOME, dx / far * 19, HOME + dz / far * 19};
                replan();
                f.sound("block.chain.place", 0, 2, HOME, 4f, 0.6f);
            }
            if (t == strike(i)) {
                f.sound(kind[i] == RING ? "entity.generic.explode" : kind[i] == SWEEP
                        ? "entity.player.attack.sweep" : "block.chain.break", 0, 1.5f, HOME, 4f, kind[i] == RING ? 1.4f : 0.5f);
                f.sound("block.note_block.bell", 0, 4, DESK, 4f, 0.7f);
            }
        }
        if (t == 4) f.notice("He collects: one blow for every bead", 0xFFD84A);

        int next = 0;
        while (next < debt - 1 && t >= strike(next)) next++;
        int left = strike(next) - t;
        boolean raised = left > 0 && left <= 24;
        f.bone(body).at(0, -6 * (1 - rise), DESK);
        f.bone(head).at(0, 4.0f - 6 * (1 - rise), DESK).rotZ(sin(t * 0.07) * 0.12);
        f.bone(arm).at(1.2f, 3.3f - 6 * (1 - rise), DESK - 0.2f).rotX(raised ? -0.9 : 0.35);
        f.bone(frame).at(0, 7.4f - 12 * (1 - rise), DESK + 0.9f);
        for (int i = 0; i < debt; i++) {
            int row = i / 3;
            float slid = smooth((t - strike(i)) / 6f);
            float from = -2.6f + (i % 3) * 0.75f;
            float to = 2.6f - (2 - i % 3) * 0.75f;
            f.bone(beads[i]).at(lerp(from, to, slid), 8.7f - row * 1.3f - 12 * (1 - rise), DESK + 0.9f);
        }

        Frame.State blade = f.bone(hook);
        Frame.State links = f.bone(chain);
        blade.hide();
        links.hide();
        for (int i = 0; i < debt; i++) {
            int since = t - strike(i);
            if (kind[i] == SWEEP && since >= -20 && since <= sweepTicks() + 4) {
                blade.visible = true;
                blade.at(0, 2.0f, HOME).rotY(sweepAngle(i, clamp01(since / (float) sweepTicks())));
            }
            if (kind[i] == LANE && lanes[i] != null && since >= -6 && since <= 8) {
                links.visible = true;
                float[] l = lanes[i];
                links.at(0, since < 0 ? 0.6f - since * 0.4f : 0.5f, HOME).rotY(angle(l[2] - l[0], l[3] - l[1]));
                if (since == 0) {
                    for (int d = 0; d < 14; d += 2) {
                        float u = d / 14f;
                        f.particle("CRIT", lerp(l[0], l[2], u), 0.6f, lerp(l[1], l[3], u), 10, 0.5f);
                    }
                }
            }
        }
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Ring ring && t % 2 == 0) {
                halo(f, 0xFFB300, 0, HOME, ring.radius(), 0.25f, Math.min(48, Math.round(ring.radius() * 4)));
            }
            for (Actor actor : stage.actors) {
                if (HitMath.touches(hit, null, actor, List.of())) burnt.add(actor.id);
            }
        }
        // Paid in full without a scratch: one brand is struck off
        if (t == strike(debt - 1) + 36) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) < 14 && !burnt.contains(actor.id)) {
                    stage.release(actor);
                    Brands.hiss(f, actor.pos.x, 1.5f, actor.pos.z);
                }
            }
        }
    }
}
