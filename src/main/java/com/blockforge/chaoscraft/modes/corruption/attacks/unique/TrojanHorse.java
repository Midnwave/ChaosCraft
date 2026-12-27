package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A wooden horse somebody left at the gate. It follows whoever is most infected: lead it into the
 * sandbox, where it can do no harm, by keeping the sandbox between you and it.
 */
public class TrojanHorse extends SysJob {
    private static final float LIMIT = 9.6f;

    private int horses, caught, stomp, stompAt = -1;
    private float hx, hz, bx, bz, yaw, speed;
    private double angle;
    private int caughtAt = -100;
    private Bone body, neck, sandbox, lid;
    private Bone[] legs, wheels;

    @Override
    protected void make() {
        horses = Math.round(stage.option("horses"));
        speed = stage.option("horse-speed") * stage.speed();
        stomp = Math.max(36, ticks(stage.option("stomp-ticks")));
        // Neighbouring seeds draw nearly the same first number, so the second one picks the side
        stage.random.nextDouble();
        angle = stage.random.nextDouble() * Math.PI * 2;
        deal();
        body = bone();
        body.add(Sys.box("oak_planks", 0, 1.9f, 0, 1.5f, 1.5f, 2.6f));
        for (int i = -1; i <= 1; i++) body.add(Sys.box("stripped_spruce_log[axis=x]", 0, 1.9f, i * 1f, 1.62f, 0.24f, 0.24f));
        body.add(Sys.box("dark_oak_trapdoor", 0.76f, 1.8f, 0, 0.08f, 0.9f, 0.9f));
        body.add(Sys.box("magenta_concrete", 0.78f, 1.8f, 0.2f, 0.06f, 0.14f, 0.14f));
        body.add(Sys.beam("spruce_planks", 0, 2.3f, -1.3f, 0, 1.3f, -2.1f, 0.3f));
        neck = bone();
        neck.add(Sys.beam("oak_planks", 0, 2.3f, 1f, 0, 3.6f, 1.75f, 0.7f));
        neck.add(Sys.box("oak_planks", 0, 3.75f, 2.1f, 0.75f, 0.7f, 1.2f));
        neck.add(Sys.box("stripped_oak_log", 0, 3.5f, 2.7f, 0.5f, 0.4f, 0.4f));
        for (int s = -1; s <= 1; s += 2) {
            neck.add(Sys.box("spruce_planks", s * 0.24f, 4.3f, 1.8f, 0.18f, 0.44f, 0.2f));
            neck.add(Sys.box("redstone_block", s * 0.38f, 3.88f, 2.3f, 0.08f, 0.18f, 0.18f));
        }
        for (int i = 0; i < 5; i++) {
            neck.add(Sys.box("spruce_planks", 0, 2.7f + i * 0.34f, 0.95f + i * 0.2f, 0.16f, 0.4f, 0.4f));
        }
        legs = new Bone[4];
        wheels = new Bone[4];
        for (int i = 0; i < 4; i++) {
            float lx = (i % 2 == 0 ? -1 : 1) * 0.55f, lz = i < 2 ? 0.95f : -0.95f;
            legs[i] = bone();
            legs[i].add(Sys.box("spruce_log", lx, 0.8f, lz, 0.34f, 1.1f, 0.34f));
            wheels[i] = bone();
            wheels[i].add(Sys.box("dark_oak_planks", 0, 0, 0, 0.2f, 0.6f, 0.6f));
            wheels[i].add(Sys.box("dark_oak_planks", 0, 0, 0, 0.18f, 0.6f, 0.6f).rotX(0.78));
        }
        sandbox = bone();
        sandbox.add(Sys.box("sand", 0, 0.03f, 0, 3.4f, 0.08f, 3.4f));
        for (int s = -1; s <= 1; s += 2) {
            sandbox.add(Sys.box("yellow_concrete", s * 1.85f, 0.18f, 0, 0.3f, 0.36f, 4f));
            sandbox.add(Sys.box("yellow_concrete", 0, 0.18f, s * 1.85f, 4f, 0.36f, 0.3f));
        }
        lid = bone();
        for (int i = -3; i <= 3; i++) {
            lid.add(Sys.box("light_blue_stained_glass", i * 0.55f, 0, 0, 0.1f, 5f, 0.1f));
            lid.add(Sys.box("light_blue_stained_glass", i * 0.55f, 0, -1.7f, 0.1f, 5f, 0.1f));
            lid.add(Sys.box("light_blue_stained_glass", i * 0.55f, 0, 1.7f, 0.1f, 5f, 0.1f));
        }
    }

    /** A new sandbox, and a new horse across the yard from it. */
    private void deal() {
        bx = sin(angle) * 4.5f;
        bz = cos(angle) * 4.5f;
        hx = -sin(angle) * 9;
        hz = -cos(angle) * 9;
        yaw = (float) angle;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 60 + horses * 200;
    }

    @Override
    protected String task() {
        return "Lead the horse into the sandbox: keep the sandbox between you and it.";
    }

    @Override
    protected List<Hit> hazardsAt(int t) {
        List<Hit> hits = new ArrayList<>(planned(t));
        if (t >= stage.warn() && caught < horses && t >= caughtAt + 30) {
            hits.add(new Hit.Circle(hx, hz, 1.3f * stage.size(), 0, Sys.ROOF));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || t < caughtAt + 30) return;
        Actor hunted = Sys.heaviest(stage);
        float dx = hunted.pos.x - hx, dz = hunted.pos.z - hz;
        float length = (float) Math.hypot(dx, dz);
        if (length > 0.05f) {
            float step = Math.min(speed, length);
            hx += dx / length * step;
            hz += dz / length * step;
            yaw = (float) Math.atan2(dx, dz);
        }
        if (stompAt < t) stompAt = t + Math.max(notice(), stomp);
        if (stompAt - t == notice()) {
            float ring = 0.3f * stage.speed();
            for (int k = 0; k * ring < 9; k++) {
                plan(stompAt + k, 1, new Hit.Ring(hx, hz, 0.8f + k * ring, 0.5f, 0, Sys.LOW));
            }
        }
        if (t == stompAt) {
            f.sound("entity.horse.angry", hx, 2, hz, 3f, 0.5f);
            f.sound("block.wood.break", hx, 1, hz, 3f, 0.5f);
        }
        if (Sys.dist(hx, hz, bx, bz) < 1.8f) {
            caught++;
            caughtAt = t;
            hx = bx;
            hz = bz;
            stage.release(hunted);
            Sys.ding(f, bx, 3, bz);
            f.sound("block.iron_door.close", bx, 1, bz, 3f, 0.6f);
        } else if (t == deadline() - 1) {
            // Time is up with a horse still loose: what was inside gets out
            f.affect("infection", 1, hx, hz, 40);
        }
    }

    @Override
    protected boolean done() {
        return caught >= horses;
    }

    @Override
    protected void look(int t, Frame f) {
        // The next horse and box arrive once the caught one has been shut away
        if (caught > 0 && caught < horses && t == caughtAt + 30) {
            angle += 2.1;
            deal();
        }
        hazards(t, f);
        float grow = smooth(t / 16f);
        boolean shut = t >= caughtAt && t < caughtAt + 30 || succeeded();
        float trot = shut || t < stage.warn() ? 0 : sin(t * 0.7) * 0.08f;
        Sys.pose(f, body).at(hx, trot, hz).rotY(yaw).scale(grow);
        Sys.pose(f, neck).at(hx, trot * 1.6f, hz).rotY(yaw).scale(grow);
        for (int i = 0; i < 4; i++) {
            float lx = (i % 2 == 0 ? -1 : 1) * 0.66f, lz = i < 2 ? 0.95f : -0.95f;
            Sys.pose(f, legs[i]).at(hx, trot * 0.5f, hz).rotY(yaw).scale(grow);
            float wx = hx + cos(yaw) * lx + sin(yaw) * lz, wz = hz - sin(yaw) * lx + cos(yaw) * lz;
            Sys.pose(f, wheels[i]).at(wx, 0.3f, wz).rotY(yaw).rotX(shut ? 0 : t * 0.25).scale(grow);
        }
        Sys.pose(f, sandbox).at(bx, -0.4f * (1 - grow), bz);
        if (shut) Sys.pose(f, lid).at(bx, 2.5f * smooth((t - caughtAt) / 8f), bz).scale(1, smooth((t - caughtAt) / 8f), 1);
        else f.bone(lid).hide();
        if (t % 6 == 0 && !shut) {
            com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot.ringDust(f, Sys.GOLD, bx, bz, 1.8f, 0.2f, 16);
        }
        if (t % 9 == 0 && !shut && t >= stage.warn()) f.sound("block.wood.step", hx, 0, hz, 2f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (caught >= horses || t < caughtAt + 30) return Coach.NONE;
        float dx = bx - hx, dz = bz - hz;
        float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
        float x = bx + dx / length * 3.6f, z = bz + dz / length * 3.6f;
        float far = (float) Math.hypot(x, z);
        if (far > LIMIT) {
            x *= LIMIT / far;
            z *= LIMIT / far;
        }
        return Coach.run(x, z, "Lead it into the sandbox");
    }
}
