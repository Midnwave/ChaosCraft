package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon offers a safe place and does not mean it. Under the dome the meteor storm cannot touch you;
 * once the storm is spent the dome turns red and bursts. Be all in, then all out.
 */
final class SanctuaryLie extends MoonJob {
    private static final float YARD = 13;
    private static final int FUSE = 22;

    private final List<float[]> domes = new ArrayList<>();
    private final Bone[] rocks = new Bone[8];
    private Bone safe, lie, henge;
    private int need, kept, travel, storm;
    private float radius;
    private boolean spoiled;

    @Override
    protected void make() {
        need = Math.round(stage.option("domes"));
        travel = ticks(stage.option("travel-ticks"), 42);
        storm = ticks(stage.option("storm-ticks"), 16);
        radius = 3f * clamp(stage.size(), 0.9f, 1.35f);
        safe = dome("lime_stained_glass", "sea_lantern");
        lie = dome("red_stained_glass", "crying_obsidian");
        henge = UniqueKit.henge(bone(), 14.5f, 14);
        for (int i = 0; i < rocks.length; i++) {
            rocks[i] = bone();
            orb(rocks[i], i % 2 == 0 ? "end_stone" : "blackstone", 0.55f, 0, 0, 0);
        }
    }

    private Bone dome(String glass, String foot) {
        Bone bone = bone();
        for (int arc = 0; arc < 8; arc++) {
            float a = TAU * arc / 8;
            for (int k = 0; k < 4; k++) {
                float up = (k + 0.5f) / 4 * PI / 2;
                float r = cos(up) * radius;
                bone.add(box(glass, sin(a) * r, sin(up) * radius, cos(a) * r, 0.22f, radius * 0.42f, 0.22f)
                        .rotX(-up).rotY(a));
            }
            bone.add(box(foot, sin(a) * radius, 0.15f, cos(a) * radius, 0.4f, 0.3f, 0.4f).rotY(a));
        }
        ring(bone, glass, radius, 24, 0.2f, 0.12f, 0.08f);
        return bone;
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    /** One dome from appearing to bursting. */
    private int life() {
        return travel + storm + FUSE + 6;
    }

    @Override
    protected int window() {
        float each = stage.option("travel-ticks") + stage.option("storm-ticks") + 70;
        // One spare, for the dome somebody missed
        return Math.round(((need + 1) * each + 80) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Everyone into the dome for the storm, then out before it turns on you!";
    }

    private void raise(int t, Frame f) {
        float[] last = domes.isEmpty() ? new float[]{0, 0, 0} : domes.get(domes.size() - 1);
        float fromX = domes.isEmpty() ? stage.target.pos.x : last[1];
        float fromZ = domes.isEmpty() ? stage.target.pos.z : last[2];
        float[] spot = null;
        for (int tries = 0; tries < 60; tries++) {
            float[] at = UniqueKit.spot(stage.random, 3, 8, fromX, fromZ, 6);
            spot = at;
            if (far(at[0], at[1], fromX, fromZ) <= 9.5f) break;
        }
        domes.add(new float[]{t, spot[0], spot[1]});
        spoiled = false;
        replan();
        f.sound("block.beacon.activate", spot[0], 1, spot[1], 5f, 1.5f);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (domes.isEmpty()) {
            raise(t, f);
            return;
        }
        float[] dome = domes.get(domes.size() - 1);
        int since = t - (int) dome[0];
        if (since >= travel && since < travel + storm) {
            for (Actor actor : stage.actors) spoiled |= actor.distanceXZ(dome[1], dome[2]) > radius;
        }
        if (since == travel + storm) {
            if (!spoiled) {
                kept++;
                UniqueKit.relieve(stage);
                f.notice(kept + " of " + need + ": now get out!", GOLD);
                even(f);
            } else {
                f.notice("Someone was left outside. Get out!", BLOOD);
            }
        }
        if (since >= life() && kept < need) raise(t, f);
    }

    /** Under one roof the sickness is shared: the worst off passes one to whoever has least. */
    private void even(Frame f) {
        Actor most = stage.actors.get(0), least = most;
        for (Actor actor : stage.actors) {
            if (stage.stacks(actor) > stage.stacks(most)) most = actor;
            if (stage.stacks(actor) < stage.stacks(least)) least = actor;
        }
        if (stage.stacks(most) - stage.stacks(least) < 2) return;
        stage.release(most);
        f.affect(UniqueKit.STATUS, 1, least.pos.x, least.pos.z, 0.4f);
    }

    @Override
    protected boolean done() {
        // Only once the last one has burst, so nobody is left standing in it
        return kept >= need && now >= domes.get(domes.size() - 1)[0] + life() - 2;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] dome : domes) {
            int since = t - (int) dome[0];
            if (since >= travel && since < travel + storm) hits.add(Hit.outside(dome[1], dome[2], radius, 0, 6));
            if (since >= travel + storm + FUSE && since < travel + storm + FUSE + 3) {
                hits.add(new Hit.Circle(dome[1], dome[2], radius, 0, 5));
            }
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(henge).at(0, -4 * (1 - rise), 0);
        float[] dome = domes.isEmpty() ? null : domes.get(domes.size() - 1);
        int since = dome == null ? 0 : t - (int) dome[0];
        boolean red = since >= travel + storm && since < travel + storm + FUSE;
        if (dome == null || since >= travel + storm + FUSE + 2 || succeeded()) {
            f.bone(safe).hide();
            f.bone(lie).hide();
        } else if (red) {
            f.bone(safe).hide();
            f.bone(lie).at(dome[1], 0, dome[2]).rotY(t * 0.1).scale(1 + 0.05f * sin(t * 1.4));
            if (t % 3 == 0) {
                dustRing(f, BLOOD, dome[1], 0.3f, dome[2], radius, 26);
                f.sound("block.note_block.pling", dome[1], 2, dome[2], 4f, 1.2f + (since - travel - storm) / 20f);
            }
        } else {
            f.bone(lie).hide();
            f.bone(safe).at(dome[1], 0, dome[2]).rotY(t * 0.02).scale(1, smooth(since / 8f), 1);
            if (t % 6 == 0) dustRing(f, GOLD, dome[1], 0.2f, dome[2], radius, 26);
        }
        boolean storming = dome != null && since >= travel && since < travel + storm && !succeeded();
        boolean coming = dome != null && since >= travel - 30 && since < travel && !succeeded();
        if (dome != null && since == travel - 30) f.sound("entity.ender_dragon.growl", 0, 8, 0, 4f, 1.7f);
        for (int i = 0; i < rocks.length; i++) {
            if (!storming && !coming) {
                f.bone(rocks[i]).hide();
                continue;
            }
            // Rocks drive down outside the dome, thick and fast while the storm is on
            float a = TAU * i / rocks.length + (t / 12) * 2.4f;
            float x = dome[1] + sin(a) * (radius + 2 + i % 3 * 2), z = dome[2] + cos(a) * (radius + 2 + i % 3 * 2);
            float phase = ((t + i * 3) % 12) / 12f;
            float y = coming ? 12 - phase : 10 * (1 - phase);
            f.bone(rocks[i]).at(x, y, z).rotX(t * 0.4).rotY(i);
            if (storming) {
                f.particle("FLAME", x, y + 0.7f, z, 3, 0.2f);
                if (t % 4 == i % 4) f.particle("EXPLOSION", x, 0.4f, z, 1, 0.3f);
            }
        }
        if (storming && t % 4 == 0) {
            for (int i = 0; i < 14; i++) {
                float a = stage.random.nextFloat() * TAU, r = radius + 1 + stage.random.nextFloat() * 7;
                f.particle("LARGE_SMOKE", dome[1] + sin(a) * r, 0.5f, dome[2] + cos(a) * r, 1, 0.2f);
            }
            f.sound("entity.generic.explode", dome[1] + radius + 3, 1, dome[2], 2f, 0.8f);
        }
        if (dome != null && since == travel + storm + FUSE) {
            burst(f, dome[1], 1, dome[2], 5f);
            f.particle("EXPLOSION_EMITTER", dome[1], 1, dome[2], 2, 1f);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 12, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (domes.isEmpty()) return Coach.NONE;
        float[] dome = domes.get(domes.size() - 1);
        int since = t - (int) dome[0];
        if (since >= travel + storm) return Coach.run(me.pos.x, me.pos.z, "Out of the red dome!");
        float[] place = around(UniqueKit.seat(stage.actors, me), Math.max(1, stage.actors.size()), 1f, 0);
        return Coach.run(dome[1] + place[0], dome[2] + place[1], "Into the dome together");
    }
}
