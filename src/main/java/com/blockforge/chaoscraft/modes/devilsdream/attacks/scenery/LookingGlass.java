package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The real stars are only in the mirror. Walk so that your reflection gathers them. The stars on your own
 * side of the glass are not there at all, and bite; meanwhile the mirror sheds pieces onto you.
 */
final class LookingGlass extends NightTask {
    private static final float GLASS = 13;

    private Bone frame, sheen;
    private Bone[] twins, shards, cracks;
    private final Tasks.Pickups stars = new Tasks.Pickups();
    private float[][] fakes;
    private int count, every, thrown;
    private final float[][] shardAt = new float[6][];
    private final int[] shardTick = {-200, -200, -200, -200, -200, -200};
    private boolean laid;
    private int crackAt = -200;
    private float crackX;

    @Override
    protected void make() {
        count = Math.round(stage.option("stars"));
        every = Math.max(22, ticks(stage.option("shard-ticks")));
        int lies = Math.round(stage.option("fakes"));
        float[][] real = new float[count][];
        for (int i = 0; i < count; i++) {
            float[] spot = null;
            for (int tries = 0; tries < 200; tries++) {
                float[] at = polar(roll(0, TAU), roll(4.5f, 10.4f));
                boolean apart = true;
                for (int j = 0; j < i; j++) apart &= Math.hypot(at[0] - real[j][0], at[1] - real[j][1]) > 3.4;
                spot = at;
                if (apart) break;
            }
            real[i] = spot;
            stars.add(spot[0], spot[1]);
        }
        List<float[]> false_ = new ArrayList<>();
        for (int tries = 0; tries < 400 && false_.size() < lies; tries++) {
            float[] at = polar(roll(0, TAU), roll(3.2f, 10.6f));
            boolean apart = true;
            for (float[] spot : real) apart &= Math.hypot(at[0] - spot[0], at[1] - spot[1]) > 2.7;
            for (float[] spot : false_) apart &= Math.hypot(at[0] - spot[0], at[1] - spot[1]) > 2.8;
            if (apart) false_.add(at);
        }
        fakes = false_.toArray(new float[0][]);

        frame = bone();
        box(frame, "gold_block", 0, 7.6f, 0, 26, 0.8f, 0.6f);
        box(frame, "gold_block", -12.8f, 3.8f, 0, 0.8f, 7.6f, 0.6f);
        box(frame, "gold_block", 12.8f, 3.8f, 0, 0.8f, 7.6f, 0.6f);
        box(frame, "gold_block", 0, 0.12f, 0, 26, 0.24f, 0.6f);
        for (int i = -2; i <= 2; i++) {
            box(frame, "raw_gold_block", i * 5.2f, 8.3f, 0, 1.4f, 0.8f, 0.8f);
            box(frame, "amethyst_block", i * 5.2f, 8.3f, -0.45f, 0.5f, 0.5f, 0.2f);
        }
        sheen = bone();
        for (int i = 0; i < 7; i++) {
            sheen.add(com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys
                    .part("white_stained_glass", -10.2f + i * 3.4f, 3.8f + (i % 3), 0, 0.18f, 3.2f, 0.05f).rotZ(-0.6));
        }
        twins = bones(2);
        for (Bone twin : twins) {
            box(twin, "black_concrete", -0.14f, 0.4f, 0, 0.25f, 0.8f, 0.25f);
            box(twin, "black_concrete", 0.14f, 0.4f, 0, 0.25f, 0.8f, 0.25f);
            box(twin, "purple_concrete", 0, 1.15f, 0, 0.6f, 0.75f, 0.32f);
            box(twin, "black_concrete", 0, 1.75f, 0, 0.48f, 0.48f, 0.48f);
            box(twin, "sea_lantern", -0.11f, 1.78f, -0.25f, 0.1f, 0.07f, 0.03f);
            box(twin, "sea_lantern", 0.11f, 1.78f, -0.25f, 0.1f, 0.07f, 0.03f);
        }
        shards = bones(shardAt.length);
        for (Bone shard : shards) {
            beam(shard, "light_blue_stained_glass", 0, 0, 0, 0.5f, 2.2f, 0, 0.45f);
            beam(shard, "white_stained_glass", 0, 0, 0, -0.6f, 1.4f, 0.2f, 0.3f);
            beam(shard, "light_blue_stained_glass", 0, 0, 0, 0.1f, 1.0f, -0.7f, 0.3f);
        }
        cracks = bones(8);
        for (Bone crack : cracks) box(crack, "white_stained_glass", 0, 0, 0, 0.3f, 0.45f, 1);
    }

    @Override
    protected int window() {
        return count * 120 + 280;
    }

    @Override
    protected String task() {
        return "Make your reflection gather the stars";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private float crackZ(int t) {
        return GLASS - 1 - (t - crackAt) * 0.34f;
    }

    @Override
    protected List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>(threats.at(t));
        if (t >= crackAt && t < crackAt + 74) hits.add(new Hit.Lane(-12, crackZ(t), 12, crackZ(t), 0.5f, -1, 0.7f));
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (!laid) {
            laid = true;
            for (float[] fake : fakes) {
                threats.addUnmarked(new Hit.Circle(fake[0], fake[1], 0.75f, -1, 3), stage.warn(), deadline());
            }
        }
        if (t < stage.warn()) return;
        int taken = stars.take(stage.actors);
        if (taken >= 0) {
            f.sound("block.amethyst_block.chime", stars.x(taken), 1, 2 * GLASS - stars.z(taken), 5, 1.4f);
            f.particle("END_ROD", stars.x(taken), 1.2f, 2 * GLASS - stars.z(taken), 24, 0.6f);
        }
        if (!roomFor(t) || (t - (stage.warn() - lead())) % every != 0) return;
        Actor prey = victim(thrown);
        int slot = thrown++ % shardAt.length;
        shardAt[slot] = new float[]{prey.pos.x, prey.pos.z};
        shardTick[slot] = t + lead();
        threats.add(new Hit.Circle(prey.pos.x, prey.pos.z, 1.2f, 0, 3), t + lead(), 4);
        if (thrown % 4 == 0 && t > crackAt + 80) crackAt = t + lead();
    }

    @Override
    protected boolean done() {
        return stars.all();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        boolean on = !succeeded() && t < deadline();
        put(f, frame, 0, -9 * (1 - rise), GLASS);
        put(f, sheen, sin(t * 0.04f) * 1.5f, -9 * (1 - rise), GLASS);
        for (int i = 0; i < twins.length; i++) {
            if (i >= stage.actors.size() || t < 14) {
                hide(f, twins[i]);
                continue;
            }
            Actor actor = stage.actors.get(i);
            put(f, twins[i], actor.pos.x, actor.air, 2 * GLASS - actor.pos.z)
                    .rotY(Math.atan2(actor.facing.x, -actor.facing.z) + PI);
        }
        for (int i = 0; i < stars.size(); i++) {
            if (stars.taken(i) || t < 16) continue;
            float z = 2 * GLASS - stars.z(i);
            f.prop("star" + i, "item:nether_star", stars.x(i), 0.9f + sin(t * 0.14f + i) * 0.15f, z, t * 6 + i * 50, 1.6f);
            if (t % 8 == i % 8) f.particle("END_ROD", stars.x(i), 1.4f, z, 4, 0.3f);
        }
        for (int i = 0; i < fakes.length; i++) {
            if (t < 16 || succeeded()) continue;
            f.prop("fake" + i, "item:nether_star", fakes[i][0], 0.9f + sin(t * 0.3f + i) * 0.1f, fakes[i][1], -t * 9, 1.4f);
            if (t % 9 == i % 9) f.particle("SOUL_FIRE_FLAME", fakes[i][0], 0.7f, fakes[i][1], 3, 0.25f);
        }
        for (int i = 0; i < shardAt.length; i++) {
            int since = t - shardTick[i];
            if (!on || since < -lead() || since > 16) {
                hide(f, shards[i]);
                continue;
            }
            float[] at = shardAt[i];
            float fall = since < -10 ? 1 : since < 0 ? -since / 10f : 0;
            put(f, shards[i], at[0], 6 * fall - (since > 8 ? (since - 8) * 0.25f : 0), at[1]).rotY(i + since * 0.05);
            if (since < 0 && t % 4 == 0) f.particle("ENCHANT", at[0], 0.6f, at[1], 8, 0.6f);
            if (since == 0) {
                f.sound("block.glass.break", at[0], 0.5f, at[1], 4, 0.8f);
                f.particle("CRIT", at[0], 0.5f, at[1], 30, 1);
            }
        }
        for (int i = 0; i < cracks.length; i++) {
            if (!on || t < crackAt - lead() || t >= crackAt + 74) {
                hide(f, cracks[i]);
                continue;
            }
            float z = t < crackAt ? GLASS - 1 : crackZ(t);
            float x0 = -12 + i * 3f, x1 = -12 + (i + 1) * 3f;
            span(f, cracks[i], x0, z + (i % 2 == 0 ? 0.25f : -0.25f), x1, z + (i % 2 == 0 ? -0.25f : 0.25f), 0.3f);
        }
        if (on && t == crackAt - 18) f.notice("A crack runs out of the glass: jump it", 0xB0E0FF);
        if (on && t == crackAt) f.sound("block.glass.break", 0, 1, GLASS, 5, 0.5f);
        if (t % 3 == 0 && t > 20) {
            float[] mote = polar(t * 0.7, (t % 23) / 2.3f);
            f.particle("END_ROD", mote[0], 1.5f + (t % 7), GLASS - 0.4f, 2, 0.3f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        return stars.coach(me, "Walk your reflection onto a star");
    }
}
