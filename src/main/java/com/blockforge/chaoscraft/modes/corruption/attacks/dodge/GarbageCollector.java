package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A scavenger drone hangs over the yard. Anything that stops moving is collected, its low sweep arms
 * have to be skipped, and it dumps crushed rubbish where you are heading.
 */
public class GarbageCollector extends Planned {
    private static final float YARD = 9;

    private Bone drone, lamp;
    private Bone[] claws, arms, bales;
    private final float[][] drop = new float[2][2];
    private final int[] dropped = {-1000, -1000};
    private int beams, active, every;
    private float turn, start;

    @Override
    protected void build() {
        beams = Math.round(stage.option("beams"));
        active = Math.round(stage.option("active-ticks"));
        every = Math.max(stage.warn() + 6, ticks(Math.round(stage.option("dump-ticks"))));
        turn = 0.026f * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        start = (float) (Math.atan2(stage.target.pos.x, stage.target.pos.z) - Math.signum(turn) * 1.4);
        drone = bone();
        drone.add(Glitch.box("reinforced_deepslate", 0, 0, 0, 3.4f, 1, 3.4f).rotY(0.78));
        drone.add(Glitch.box("purpur_block", 0, 0.7f, 0, 2, 0.6f, 2));
        drone.add(Glitch.box("end_rod", 0, 1.5f, 0, 1, 1.2f, 1));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            drone.add(Glitch.box("iron_bars", sin(a) * 2.4f, 0.1f, cos(a) * 2.4f, 1.6f, 0.2f, 1.6f).rotY(a));
        }
        lamp = bone().add(Glitch.box("sea_lantern", 0, -0.7f, 0, 0.9f, 0.5f, 0.9f));
        claws = new Bone[4];
        for (int i = 0; i < 4; i++) {
            claws[i] = bone();
            claws[i].add(Glitch.box("purpur_pillar", 0, -0.8f, 1.2f, 0.28f, 1.7f, 0.28f).rotX(-0.4));
            claws[i].add(Glitch.box("obsidian", 0, -2.0f, 1.2f, 0.24f, 1.1f, 0.24f).rotX(0.5));
        }
        arms = new Bone[beams];
        for (int k = 0; k < beams; k++) {
            arms[k] = bone();
            for (int i = 0; i < 9; i++) {
                float z = 0.8f + i * 1.05f;
                arms[k].add(Glitch.box(i % 2 == 0 ? "lime_concrete" : "black_concrete", 0, 0.32f, z, 0.3f, 0.3f, 1.02f));
                if (i % 3 == 2) arms[k].add(Glitch.box("iron_bars", 0, 0.3f, z, 0.6f, 0.6f, 0.1f));
            }
        }
        bales = new Bone[2];
        for (int i = 0; i < 2; i++) {
            bales[i] = bone();
            Glitch.missing(bales[i], 0, 0.9f, 0, 1.8f * stage.size());
            Glitch.wire(bales[i], "iron_bars", 0, 0.9f, 0, 1.9f * stage.size(), 1.9f, 1.9f * stage.size(), 0.14f);
        }
        int warn = stage.warn();
        for (int t = warn; t < warn + active; t++) {
            plan(t, 1, new Hit.Idle(0, 0, 11));
            for (int k = 0; k < beams; k++) {
                float a = angle(k, t);
                plan(t, 1, new Hit.Lane(sin(a) * 0.6f, cos(a) * 0.6f, sin(a) * 10, cos(a) * 10, 0.4f, 0, 0.4f));
            }
        }
        yard(Fence.circle(0, 0, YARD));
    }

    private float angle(int beam, int t) {
        return start + (t - stage.warn()) * turn + (float) (2 * Math.PI * beam / beams);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 14;
    }

    @Override
    protected void paint(int t, Frame f) {
        boolean running = t >= stage.warn() && t < stage.warn() + active;
        int since = t - stage.warn() - 8;
        if (since >= 0 && since % every == 0 && t + stage.warn() < stage.warn() + active) {
            int slot = (since / every) % 2;
            // Aimed a little ahead of the way they are going
            drop[slot][0] = clampTo(stage.target.pos.x + stage.target.velocity.x * 10, 7);
            drop[slot][1] = clampTo(stage.target.pos.z + stage.target.velocity.z * 10, 7);
            dropped[slot] = t;
            plan(t + stage.warn(), 3, new Hit.Circle(drop[slot][0], drop[slot][1], 1.6f * stage.size(), 0, 2.4f));
            f.sound("block.piston.extend", drop[slot][0], 6, drop[slot][1], 2f, 0.5f);
        }
        float arrive = smooth(t / 25f);
        float leave = smooth((t - stage.warn() - active) / 12f);
        float height = 9 - 2 * arrive + 8 * leave;
        float x = sin(t * 0.03) * 2.5f, z = cos(t * 0.041) * 2.5f;
        Glitch.pose(f, drone).at(x, height, z).rotY(t * 0.04);
        Glitch.pose(f, lamp).at(x, height, z).scale(t % 20 < 10 ? 1 : 0.5f);
        for (int i = 0; i < 4; i++) {
            Glitch.pose(f, claws[i]).at(x, height, z).rotY(t * 0.04 + Math.PI / 2 * i).rotX(0.2 * sin(t * 0.2 + i));
        }
        for (int k = 0; k < beams; k++) {
            float grow = smooth((t - stage.warn() + 14) / 14f) * (1 - leave);
            Glitch.pose(f, arms[k]).at(0, 0, 0).rotY(angle(k, t)).scale(1, 1, Math.max(0.02f, grow));
        }
        for (int i = 0; i < 2; i++) {
            int since2 = t - dropped[i];
            if (since2 < 0 || since2 > stage.warn() + 14) {
                f.bone(bales[i]).hide();
                continue;
            }
            float fall = smooth((since2 - (stage.warn() - 14f)) / 14f);
            float y = lerp(height - 1, 0, fall * fall);
            Glitch.pose(f, bales[i]).at(drop[i][0], since2 > stage.warn() + 4 ? -(since2 - stage.warn() - 4) * 0.2f : y,
                    drop[i][1]).rotY(since2 < stage.warn() ? since2 * 0.2 : 0);
            if (since2 == stage.warn()) {
                Glitch.boom(f, drop[i][0], 0.4f, drop[i][1]);
                f.sound("block.anvil.land", drop[i][0], 0, drop[i][1], 2f, 0.6f);
            }
        }
        if (running && t % 20 == 0) f.sound("block.conduit.ambient.short", x, height, z, 3f, 0.6f);
        if (t == stage.warn() - 14) f.notice("NEVER STAND STILL", Glitch.GREEN);
        if (running && t % 5 == 0) {
            for (int k = 0; k < beams; k++) {
                float a = angle(k, t);
                f.particle("ELECTRIC_SPARK", sin(a) * 7, 0.4f, cos(a) * 7, 2, 0.2f);
            }
        }
    }

    /** Walk round the yard against the arms, so each one is past in a moment, and hop it. */
    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn() - 16 || t >= stage.warn() + active) return Coach.NONE;
        double to = Math.atan2(me.pos.x, me.pos.z) - Math.signum(turn) * 0.45;
        Coach move = Coach.go(sin(to) * 6, cos(to) * 6, "Walk against the arms and hop them");
        Actor probe = new Actor(me.id);
        for (int k = 0; k < 2; k++) {
            probe.pos.set(me.pos.x + me.velocity.x * (k + 1), 0, me.pos.z + me.velocity.z * (k + 1));
            for (Hit hit : planned(t + k)) {
                if (hit instanceof Hit.Lane && HitMath.touches(hit, null, probe, List.of())) return move.andJump();
            }
        }
        return move;
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
