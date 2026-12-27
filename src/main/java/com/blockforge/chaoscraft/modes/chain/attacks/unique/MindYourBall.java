package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A ball and chain is clamped to your ankle and drags behind you. Iron drops on you, then on the ball,
 * then in a long row: neither you nor the ball may be under it, because a crushed ball rips your leg out
 * from under you. More shackles mean more chain to drag clear.
 */
public class MindYourBall extends DodgeScript {
    private static final float YARD = 9.5f;
    private static final float PACE = 0.23f;

    private static final class Drop {
        int lands;
        Hit zone;
    }

    private final List<Drop> drops = new ArrayList<>();
    private Bone ball, cuff, weight, row;
    private Bone[] chain;
    private float bx, bz, length;
    private int count, interval, lead;
    private boolean punished;
    private int planFor = -1;
    private float[] plan;

    @Override
    protected void build() {
        count = Math.round(stage.option("drops"));
        lead = Math.max(36, Math.min(44, stage.warn() + 8));
        interval = Math.max(lead + 8, Math.round(stage.option("beat-ticks") / stage.speed()));
        length = stage.option("chain-length");
        bx = 0;
        bz = -length;
        ball = bone();
        Irons.ball(ball, 0.5f);
        cuff = bone();
        Irons.ring(cuff, "iron_block", 0.36f, 10, 0.12f, 0.14f, 0);
        chain = Irons.rope(this::bone, 8, 0.18f);
        weight = bone();
        Irons.box(weight, "netherite_block", 0, 0.7f, 0, 1.7f, 1.4f, 1.7f);
        Irons.box(weight, "iron_block", 0, 1.5f, 0, 1.2f, 0.3f, 1.2f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            Irons.box(weight, "iron_block", sin(a) * 1.15f, 0.3f, cos(a) * 1.15f, 0.22f, 0.6f, 0.22f).rotY(a);
        }
        Irons.chain(weight, 0, 1.6f, 0, 0, 4.6f, 0, 0.18f);
        row = bone();
        Irons.box(row, "polished_blackstone", 0, 1.3f, 0, 0.5f, 0.4f, 16);
        for (int i = -7; i <= 7; i++) {
            Irons.box(row, "iron_block", 0, 0.6f, i * 1.1f, 0.3f, 1.2f, 0.8f);
            Irons.box(row, "iron_block", 0, 0.1f, i * 1.1f, 0.2f, 0.4f, 0.4f).rotX(Math.PI / 4);
        }
        rail(fence(0));
    }

    @Override
    public int duration() {
        return stage.warn() + count * interval + lead + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float chainLength() {
        return length + 0.4f * Math.min(2, stage.stacks(stage.target));
    }

    private float zoneSize() {
        return Math.max(0.8f, Math.min(1.25f, stage.size()));
    }

    private void launch(int i) {
        Drop drop = new Drop();
        drop.lands = stage.warn() + i * interval + lead;
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        switch (i % 3) {
            case 0 -> drop.zone = new Hit.Circle(px, pz, 1.7f * zoneSize(), 0, 2.6f);
            case 1 -> drop.zone = new Hit.Circle(bx, bz, 1.5f * zoneSize(), 0, 2.6f);
            default -> {
                double a = stage.random.nextDouble() * Math.PI;
                drop.zone = new Hit.Lane(px - sin(a) * 9, pz - cos(a) * 9, px + sin(a) * 9, pz + cos(a) * 9,
                        1.8f * zoneSize(), 0, 2.6f);
            }
        }
        drops.add(drop);
    }

    private static boolean under(Hit zone, float x, float z, float margin) {
        if (zone instanceof Hit.Circle c) return Math.hypot(x - c.x(), z - c.z()) <= c.radius() + margin;
        Hit.Lane l = (Hit.Lane) zone;
        return fromLine(x, z, l.x1(), l.z1(), l.x2(), l.z2()) <= l.width() / 2 + margin;
    }

    @Override
    protected void frame(int t, Frame f) {
        Actor me = stage.target;
        if (t == 0) {
            bx = me.pos.x;
            bz = me.pos.z - chainLength();
        }
        float dx = me.pos.x - bx, dz = me.pos.z - bz;
        float far = (float) Math.hypot(dx, dz);
        float leash = chainLength();
        if (far > leash) {
            bx = me.pos.x - dx / far * leash;
            bz = me.pos.z - dz / far * leash;
        }
        if (drops.size() < count && t == stage.warn() + drops.size() * interval) {
            launch(drops.size());
            f.sound("block.chain.place", bx, 1, bz, 2f, 0.6f);
        }

        float rise = smooth(t / 12f);
        f.bone(ball).at(bx, 0.5f, bz).rotY(Math.atan2(me.pos.x - bx, me.pos.z - bz)).rotX((bx + bz) * 1.3f).scale(rise);
        f.bone(cuff).at(me.pos.x, me.pos.y + 0.16f, me.pos.z).scale(rise);
        Irons.stretch(f, chain, bx, 0.3f, bz, me.pos.x, me.pos.y + 0.16f, me.pos.z);
        f.bone(weight).hide();
        f.bone(row).hide();
        if (t % 9 == 0) f.sound("block.chain.step", bx, 0.2f, bz, 1f, 0.6f);

        for (Drop drop : drops) {
            if (t > drop.lands + 12) continue;
            int left = drop.lands - t;
            float height = left > 0 ? Math.min(9, left * 0.5f) : 0;
            if (left > 0 && t % 4 == 0) f.warn(drop.zone, drop.zone instanceof Hit.Circle ? 0xFF4030 : 0xFF9030);
            if (drop.zone instanceof Hit.Circle c) {
                f.bone(weight).at(c.x(), height, c.z()).rotY(t * 0.05).scale(c.radius() / 1.4f, 1, c.radius() / 1.4f);
            } else if (drop.zone instanceof Hit.Lane l) {
                f.bone(row).at((l.x1() + l.x2()) / 2, height, (l.z1() + l.z2()) / 2)
                        .rotY(Math.atan2(l.x2() - l.x1(), l.z2() - l.z1()));
            }
            if (left <= 0 && left > -3) {
                f.hit(drop.zone);
                if (under(drop.zone, bx, bz, 0)) {
                    Irons.catchOut(f, me);
                    if (!punished) {
                        punished = true;
                        f.affect("shackles", 1, me.pos.x, me.pos.z, 0.5f);
                        f.notice("Your ball is crushed!", 0xFF6040);
                    }
                }
            }
            if (left == 0) {
                Hit.Circle c = drop.zone instanceof Hit.Circle circle ? circle : null;
                float x = c == null ? me.pos.x : c.x(), z = c == null ? me.pos.z : c.z();
                f.sound("block.anvil.land", x, 0, z, 3f, 0.6f);
                f.particle("EXPLOSION", x, 0.4f, z, 3, 1f);
                f.particle("CAMPFIRE_COSY_SMOKE", x, 0.2f, z, 8, 1f);
            }
        }
    }

    /** Walks the path to a spot, dragging the ball, and says whether both are clear when the iron lands. */
    private boolean clears(Drop drop, int t, Actor me, float sx, float sz) {
        float x = me.pos.x, z = me.pos.z, cx = bx, cz = bz;
        float leash = chainLength();
        for (int k = t; k < drop.lands + 3; k++) {
            float dx = sx - x, dz = sz - z;
            float away = (float) Math.hypot(dx, dz);
            if (away > 1e-4f) {
                float step = Math.min(PACE, away) / away;
                x += dx * step;
                z += dz * step;
            }
            float tx = x - cx, tz = z - cz;
            float far = (float) Math.hypot(tx, tz);
            if (far > leash) {
                cx = x - tx / far * leash;
                cz = z - tz / far * leash;
            }
            if (k >= drop.lands && (under(drop.zone, x, z, 0.5f) || under(drop.zone, cx, cz, 0.3f))) return false;
        }
        return true;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < drops.size(); i++) {
            Drop drop = drops.get(i);
            if (t >= drop.lands + 3) continue;
            if (planFor != i || plan != null && !clears(drop, t, me, plan[0], plan[1])) {
                planFor = i;
                plan = nearest(me, (x, z) -> Math.hypot(x, z) <= YARD - 0.4f && clears(drop, t, me, x, z), 9);
            }
            return plan == null ? Coach.NONE : Coach.run(plan[0], plan[1], "Drag your ball clear");
        }
        return Coach.NONE;
    }
}
