package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Parasites circle you and take turns: one stops, takes aim and dives through you. A soft one can be
 * punched out of the air before it goes. A shelled one cannot: get out of its line.
 */
public class ParasiteOrbit extends Planned {
    private static final float ORBIT = 2.8f;

    private static final class Dive {
        int bug, lock, dive;
        float x, z, dx, dz;
        boolean shell, dead;
        Hit zone;
    }

    private Bone[] soft, shelled, lines;
    private Dive[] dives;
    private int count, every, aim;

    @Override
    protected void build() {
        count = Math.round(stage.option("parasites"));
        dives = new Dive[Math.round(stage.option("dives"))];
        aim = Math.max(stage.warn(), 26);
        every = Math.max(14, ticks(Math.round(stage.option("gap-ticks"))));
        float s = 0.42f * stage.size();
        soft = new Bone[count];
        shelled = new Bone[count];
        lines = new Bone[count];
        for (int i = 0; i < count; i++) {
            soft[i] = bone();
            Glitch.parasite(soft[i], "warped_wart_block", "magenta_stained_glass", s);
            soft[i].add(Glitch.box("verdant_froglight", 0, 0, 0, s * 1.6f, s * 0.5f, s * 1.6f));
            shelled[i] = bone();
            Glitch.parasite(shelled[i], "reinforced_deepslate", "crying_obsidian", s);
            Glitch.wire(shelled[i], "obsidian", 0, 0, 0, s * 2.4f, s * 2.4f, s * 2.4f, 0.12f);
            lines[i] = bone().add(Glitch.box("red_stained_glass", 0, 0.07f, 0, 0.18f, 0.06f, 1));
        }
        for (int n = 0; n < dives.length; n++) {
            Dive d = new Dive();
            d.bug = n % count;
            // The first one is shelled; after that a fair mix
            d.shell = n == 0 || n % 3 == 1 || stage.random.nextFloat() < 0.2f;
            // Later they sometimes come in pairs
            boolean pair = n > 2 && n % 4 == 3;
            d.lock = n == 0 ? stage.warn() : dives[n - 1].lock + (pair ? 3 : every + 10);
            d.dive = d.lock + aim;
            dives[n] = d;
        }
        yard(Fence.circle(0, 0, 9));
    }

    @Override
    public int duration() {
        return dives[dives.length - 1].dive + 24;
    }

    private void lock(int t, Dive d, Frame f) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        double a = orbit(t, d.bug);
        d.dx = sin(a);
        d.dz = cos(a);
        d.x = px + d.dx * ORBIT;
        d.z = pz + d.dz * ORBIT;
        d.zone = new Hit.Lane(d.x, d.z, px - d.dx * 3.5f, pz - d.dz * 3.5f, 1.4f, 0, 2.4f);
        plan(d.dive, 3, d.zone);
        f.sound(d.shell ? "block.sculk_shrieker.hit" : "entity.vex.charge", d.x, 1.3f, d.z, 2f, d.shell ? 0.6f : 1.2f);
    }

    private double orbit(int t, int bug) {
        return t * 0.055 + 2 * Math.PI * bug / count;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int i = 0; i < count; i++) {
            f.bone(soft[i]).hide();
            f.bone(shelled[i]).hide();
            f.bone(lines[i]).hide();
        }
        boolean[] busy = new boolean[count];
        for (int n = 0; n < dives.length; n++) {
            Dive d = dives[n];
            if (t == d.lock) lock(t, d, f);
            if (t < d.lock || t >= d.dive + 8) continue;
            busy[d.bug] = true;
            if (d.dead) continue;
            Bone body = d.shell ? shelled[d.bug] : soft[d.bug];
            float go = smooth((t - d.dive + 1) / 5f);
            float x = d.x - d.dx * go * (ORBIT + 3.5f), z = d.z - d.dz * go * (ORBIT + 3.5f);
            float shake = t < d.dive ? 0.07f * sin(t * 2.3) : 0;
            Glitch.pose(f, body).at(x + shake, 1.25f, z).rotY(t * 0.3).rotX(t * 0.2)
                    .scale(t < d.dive ? 1 + 0.25f * smooth((t - d.lock) / (float) aim) : 1);
            if (t < d.dive) {
                Glitch.pose(f, lines[d.bug]).at((d.x - d.dx * (ORBIT + 3.5f) + d.x) / 2, 0, (d.z - d.dz * (ORBIT + 3.5f) + d.z) / 2)
                        .rotY(Math.atan2(d.dx, d.dz)).scale(1, 1, ORBIT + 3.5f);
                if (!d.shell && t > d.lock) f.target("bug" + n, d.x, 1.25f, d.z, 0.65f);
                if (t % 4 == 0) f.dust(d.shell ? Glitch.RED : Glitch.GREEN, d.x, 1.9f, d.z, 3, 0.1f, 1.3f);
            }
            if (t == d.dive) {
                f.sound("item.trident.riptide_1", d.x, 1, d.z, 1.8f, 1.5f);
                Glitch.burst(f, d.x - d.dx * ORBIT, 1, d.z - d.dz * ORBIT, 0.5f);
            }
        }
        float appear = smooth(t / 20f);
        for (int i = 0; i < count; i++) {
            if (busy[i] || t >= dives[dives.length - 1].dive + 12) continue;
            double a = orbit(t, i);
            Glitch.pose(f, soft[i]).at(stage.target.pos.x + sin(a) * ORBIT * appear, 2.4f + 0.2f * sin(t * 0.2 + i),
                    stage.target.pos.z + cos(a) * ORBIT * appear).rotY(t * 0.1).scale(appear);
        }
        if (t == 1) f.sound("entity.endermite.ambient", 0, 2, 0, 3f, 0.5f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        Dive d = dives[Integer.parseInt(id.substring(3))];
        if (d.dead || d.shell) return;
        d.dead = true;
        cancel(d.zone);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach move = super.coach(t, me);
        for (int n = 0; n < dives.length; n++) {
            Dive d = dives[n];
            if (!d.shell && !d.dead && t > d.lock && t < d.dive && me.distanceXZ(d.x, d.z) < 4) {
                return move.striking("bug" + n).saying("Punch the soft one!");
            }
        }
        return move;
    }
}
