package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The tallyman counts irons and goes to whoever wears the most. They leap on them, whirl their flail at
 * ankle height round where they landed, then slam their ledger shut across whatever stands before them.
 * Every shackle makes the leap wider and the flail longer.
 */
public class TheTallyman extends ZoneScript {
    private static final float YARD = 11;

    private static final class Entry {
        int start, lands, whirls, stops, slams;
        float x, z, fromX, fromZ, splash, reach, angle, facing = Float.NaN;
    }

    private final List<Entry> entries = new ArrayList<>();
    private Bone man, ledger, ball;
    private Bone[] chain;
    private int count, lead, turns;
    private float omega;

    @Override
    protected void build() {
        count = Math.round(stage.option("entries"));
        lead = Math.max(34, Math.min(40, stage.warn() + 6));
        omega = stage.option("flail-speed") * Math.min(1.25f, stage.speed());
        turns = Math.round((float) (Math.PI * 2) / omega);
        man = bone();
        Irons.warder(man, 1.5f);
        Irons.box(man, "black_concrete", 0, 4.9f, 0, 0.8f, 0.8f, 0.8f);
        Irons.box(man, "black_concrete", 0, 4.55f, 0, 1.3f, 0.12f, 1.3f);
        ledger = bone();
        for (int s = -1; s <= 1; s += 2) {
            Irons.box(ledger, "brown_wool", s * 0.62f, 0, 0, 1.2f, 0.18f, 1.6f);
            Irons.box(ledger, "white_concrete", s * 0.58f, 0.14f, 0, 1.06f, 0.1f, 1.46f);
            for (int k = -2; k <= 2; k++) Irons.box(ledger, "black_concrete", s * 0.55f, 0.2f, k * 0.24f, 0.7f, 0.04f, 0.06f);
        }
        ball = bone();
        Irons.ball(ball, 0.55f);
        chain = Irons.rope(this::bone, 8, 0.2f);
        rail(fence(0));
    }

    private int span() {
        return lead + 14 + turns + 30 + 12;
    }

    @Override
    public int duration() {
        return stage.warn() + count * span() + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private Actor most() {
        Actor most = stage.target;
        for (Actor actor : stage.actors) if (stage.stacks(actor) > stage.stacks(most)) most = actor;
        return most;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Entry e : entries) {
            if (t >= e.lands && t < e.lands + 3) hits.add(new Hit.Circle(e.x, e.z, e.splash, 0, 2.8f));
            if (t >= e.whirls && t < e.stops) {
                float a = e.angle + omega * (t - e.whirls);
                float bx = e.x + sin(a) * e.reach, bz = e.z + cos(a) * e.reach;
                hits.add(new Hit.Lane(e.x + sin(a) * 0.6f, e.z + cos(a) * 0.6f, bx, bz, 0.3f, 0, 0.45f));
                hits.add(new Hit.Circle(bx, bz, 0.6f, 0, 0.5f));
            }
            if (!Float.isNaN(e.facing) && t >= e.slams && t < e.slams + 3) {
                hits.add(new Hit.Sector(e.x, e.z, 0, 6.5f, e.facing - 0.65f, e.facing + 0.65f, 0, 2.8f));
            }
        }
        return hits;
    }

    private void begin(int t) {
        Actor prey = most();
        Entry e = new Entry();
        Entry last = entries.isEmpty() ? null : entries.get(entries.size() - 1);
        e.fromX = last == null ? 0 : last.x;
        e.fromZ = last == null ? 9 : last.z;
        e.x = prey.pos.x;
        e.z = prey.pos.z;
        float out = (float) Math.hypot(e.x, e.z);
        if (out > YARD - 1) {
            e.x *= (YARD - 1) / out;
            e.z *= (YARD - 1) / out;
        }
        int irons = Math.min(2, stage.stacks(prey));
        float grow = Math.max(0.85f, Math.min(1.2f, stage.size()));
        e.splash = (1.8f + 0.25f * irons) * grow;
        e.reach = (3.2f + 0.4f * irons) * grow;
        e.start = t;
        e.lands = t + lead;
        e.whirls = e.lands + 14;
        e.stops = e.whirls + turns;
        e.slams = e.stops + 30;
        e.angle = stage.random.nextFloat() * 6.283f;
        entries.add(e);
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        if (entries.size() < count && t == stage.warn() + entries.size() * span()) begin(t);
        float rise = smooth(t / (stage.warn() * 0.8f));
        if (entries.isEmpty()) {
            f.bone(man).at(0, -5 * (1 - rise), 9).rotY(Math.PI);
            f.bone(ledger).at(-1.1f, 2.6f - 5 * (1 - rise), 8.6f).rotY(Math.PI).rotX(-0.8);
            f.bone(ball).hide();
            Irons.hide(f, chain);
            return;
        }
        Entry e = entries.get(entries.size() - 1);
        Actor prey = most();
        if (t == e.stops) {
            e.facing = (float) Math.atan2(prey.pos.x - e.x, prey.pos.z - e.z);
            replan();
        }
        float u = clamp01((t - e.start) / (float) lead);
        float x = lerp(e.fromX, e.x, u), z = lerp(e.fromZ, e.z, u);
        float y = sin(Math.PI * u) * 5;
        float yaw = !Float.isNaN(e.facing) ? e.facing
                : t >= e.whirls ? e.angle + omega * (t - e.whirls) : (float) Math.atan2(prey.pos.x - x, prey.pos.z - z);
        f.bone(man).at(x, y, z).rotY(yaw);

        // The ledger is held open, raised over their head and then clapped down
        float raise = !Float.isNaN(e.facing) && t < e.slams ? smooth((t - e.stops) / 20f) : 0;
        boolean shut = !Float.isNaN(e.facing) && t >= e.slams && t < e.slams + 12;
        float lx = x + sin(yaw) * (shut ? 3.2f : 1.1f), lz = z + cos(yaw) * (shut ? 3.2f : 1.1f);
        f.bone(ledger).at(lx, shut ? 0.2f : y + 2.7f + raise * 2.6f, lz).rotY(yaw).rotX(shut ? 0 : -0.7)
                .scale(shut ? 2.4f : 1 + raise);

        if (t >= e.whirls - 10 && t < e.stops) {
            float a = e.angle + omega * Math.max(0, t - e.whirls);
            float bx = e.x + sin(a) * e.reach, bz = e.z + cos(a) * e.reach;
            f.bone(ball).at(bx, 0.35f, bz).rotY(t * 0.6);
            Irons.stretch(f, chain, e.x, 0.7f, e.z, bx, 0.3f, bz);
            if (t >= e.whirls && t % 2 == 0) f.particle("CRIT", bx, 0.2f, bz, 4, 0.25f);
            if ((t - e.whirls) % 12 == 0) f.sound("entity.player.attack.sweep", bx, 0.5f, bz, 2.5f, 0.6f);
        } else {
            f.bone(ball).at(x - cos(yaw) * 1.3f, y + 1.4f, z + sin(yaw) * 1.3f);
            Irons.stretch(f, chain, x - cos(yaw) * 0.9f, y + 2.4f, z + sin(yaw) * 0.9f,
                    x - cos(yaw) * 1.3f, y + 1.7f, z + sin(yaw) * 1.3f);
        }
        if (t == e.start) {
            f.sound("entity.ravager.roar", x, 3, z, 4f, 0.7f);
            f.sound("block.chain.break", x, 3, z, 3f, 0.5f);
            f.notice("The tallyman has counted you!", 0xFF6040);
        }
        if (t == e.lands) {
            f.sound("block.anvil.land", e.x, 0, e.z, 4f, 0.5f);
            f.particle("EXPLOSION", e.x, 0.5f, e.z, 6, e.splash * 0.5f);
        }
        if (t == e.stops) f.sound("block.note_block.basedrum", e.x, 4, e.z, 4f, 0.5f);
        if (!Float.isNaN(e.facing) && t == e.slams) {
            f.sound("block.wood.break", lx, 0.5f, lz, 4f, 0.4f);
            f.sound("entity.generic.explode", lx, 0.5f, lz, 2f, 0.9f);
            for (int i = 1; i <= 5; i++) {
                for (int k = -2; k <= 2; k++) {
                    double a = e.facing + k * 0.26;
                    f.particle("CLOUD", e.x + sin(a) * i * 1.2f, 0.3f, e.z + cos(a) * i * 1.2f, 3, 0.3f);
                }
            }
        }
    }
}
