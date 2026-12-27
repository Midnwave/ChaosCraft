package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A monolith shatters and its shards fly outward, stop dead, slide sideways and rewind. The way home
 * is not the way out: the gap you used is exactly where a shard comes back.
 */
public class RewindShatter extends Planned {
    private static final float SOURCE = 6;
    private static final float REACH = 14;

    private Bone monolith;
    private Bone[] shards;
    private Bone[] trails;
    private int count, bursts, out, hold;
    private float speed;
    private double[] base;

    @Override
    protected void build() {
        count = Math.round(stage.option("shards"));
        bursts = Math.round(stage.option("bursts"));
        speed = 0.34f * stage.speed();
        out = Math.round((REACH - 1) / speed);
        hold = ticks(24) + 6;
        base = new double[bursts];
        float size = stage.size();
        monolith = bone();
        for (int i = 0; i < 6; i++) {
            monolith.add(Glitch.box(i % 2 == 0 ? "obsidian" : "crying_obsidian", 0, 0.6f + i * 0.9f, 0,
                    2 - i * 0.22f, 0.9f, 2 - i * 0.22f).rotY(i * 0.4));
        }
        monolith.add(Glitch.box("amethyst_block", 0, 6.4f, 0, 0.9f, 0.9f, 0.9f).rotY(0.7).rotX(0.7));
        shards = new Bone[count];
        trails = new Bone[count];
        for (int i = 0; i < count; i++) {
            shards[i] = bone();
            shards[i].add(Glitch.box("amethyst_block", 0, 0, 0, 0.7f * size, 0.7f * size, 1.8f * size).rotZ(0.78));
            shards[i].add(Glitch.box("purple_stained_glass", 0, 0, 0, 1.3f * size, 1.3f * size, 1 * size).rotZ(0.4));
            shards[i].add(Glitch.box("crying_obsidian", 0, 0, -0.9f * size, 0.4f * size, 0.4f * size, 0.8f * size));
            shards[i].add(Glitch.box("obsidian", 0.4f * size, 0.3f, 0, 0.3f, 0.3f, 1.2f * size).rotY(0.3));
            trails[i] = bone().add(Glitch.box("magenta_stained_glass", 0, 0.08f, 0.5f, 0.2f, 0.06f, 1));
        }
        yard(Fence.ring(0, SOURCE, 2.6f, 10));
    }

    /** One shard of each burst flies straight at whoever it is meant for. */
    private void aim(int b) {
        base[b] = Math.atan2(stage.target.pos.x, stage.target.pos.z - SOURCE);
        for (int k = 0; k < count; k++) {
            for (int i = 0; i <= out; i++) {
                plan(start(b) + i, 1, zone(b, k, false, i));
                plan(start(b) + out + hold + i, 1, zone(b, k, true, out - i));
            }
        }
    }

    private int lock(int b) {
        return start(b) - Math.max(20, stage.warn());
    }

    private int start(int burst) {
        // The rest between bursts is longer than the warning, so one is over before the next locks on
        int rest = Math.max(ticks(24), Math.max(20, stage.warn()) + 2);
        return stage.warn() + 6 + burst * (out * 2 + hold + rest);
    }

    private double angle(int burst, int shard, boolean back) {
        return base[burst] + 2 * Math.PI * (shard + (back ? 0.5 : 0)) / count;
    }

    private Hit zone(int burst, int shard, boolean back, int i) {
        float d = 1 + i * speed;
        double a = angle(burst, shard, back);
        return new Hit.Circle(sin(a) * d, SOURCE + cos(a) * d, 0.85f * stage.size(), 0, 2.2f);
    }

    @Override
    public int duration() {
        return start(bursts - 1) + out * 2 + hold + 14;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int n = 0; n < bursts; n++) {
            if (t == Math.max(2, lock(n))) aim(n);
        }
        int b = 0;
        while (b < bursts - 1 && t >= lock(b + 1)) b++;
        int into = t - start(b);
        float rise = smooth(t / 15f);
        boolean loose = into >= 0 && into <= out * 2 + hold;
        Glitch.pose(f, monolith).at(0, -7 * (1 - rise), SOURCE).rotY(into < 0 ? sin(t * 1.3) * 0.08 : 0)
                .scale(loose ? 0.45f : 1);
        if (into == -stage.warn() + 1 || t == 2) {
            f.sound("block.respawn_anchor.charge", 0, 3, SOURCE, 3f, 0.5f);
        }
        boolean back = into > out + hold / 2;
        for (int k = 0; k < count; k++) {
            if (!loose) {
                f.bone(shards[k]).hide();
                // Cracks glow where each shard is about to leave
                if (into < 0 && into > -stage.warn()) {
                    double a = angle(b, k, false);
                    Glitch.pose(f, trails[k]).at(0, 0, SOURCE).rotY(a).scale(1, 1, 3.5f);
                } else {
                    f.bone(trails[k]).hide();
                }
                continue;
            }
            float d;
            double a;
            if (into <= out) {
                d = 1 + into * speed;
                a = angle(b, k, false);
            } else if (into < out + hold) {
                d = 1 + out * speed;
                float turn = smooth((into - out) / (float) hold);
                a = lerp((float) angle(b, k, false), (float) angle(b, k, true), turn);
            } else {
                d = 1 + (out * 2 + hold - into) * speed;
                a = angle(b, k, true);
            }
            Glitch.pose(f, shards[k]).at(sin(a) * d, 1.1f, SOURCE + cos(a) * d).rotY(back ? a + Math.PI : a)
                    .rotZ(t * (back ? -0.4 : 0.4));
            Glitch.pose(f, trails[k]).at(0, 0, SOURCE).rotY(a).scale(1, 1, d);
            if (t % 4 == 0) f.particle("REVERSE_PORTAL", sin(a) * d, 1.1f, SOURCE + cos(a) * d, 4, 0.3f);
        }
        if (into == 0) {
            Glitch.boom(f, 0, 2, SOURCE);
            f.sound("block.amethyst_cluster.break", 0, 2, SOURCE, 3f, 0.5f);
        }
        if (into == out) {
            f.sound("block.beacon.deactivate", 0, 2, SOURCE, 3f, 1.8f);
            f.notice("◀◀ REWIND", Glitch.MAGENTA);
        }
        if (into == out + hold) f.sound("item.chorus_fruit.teleport", 0, 2, SOURCE, 3f, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
