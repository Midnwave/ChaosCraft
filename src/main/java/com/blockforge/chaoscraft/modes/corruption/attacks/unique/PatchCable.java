package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The network is down. Run a cable from the router to each dead port. The router keeps pushing corrupt
 * data down the cable you hold: jump as it reaches you. Every cable already plugged in crackles now and
 * then, so hop them when they spark.
 */
public class PatchCable extends SysJob {
    private static final float RZ = 4;
    private static final int TRIP = 26;

    private int ports, connected, pulseEvery, crackle, pulseAt = -1;
    private Tasks.Carry carry;
    private float[][] port;
    private int[] liveFrom;
    private Bone router, plug, cable, blob;
    private Bone[] sockets, live;

    @Override
    protected void make() {
        ports = Math.round(stage.option("ports"));
        pulseEvery = Math.max(36, ticks(stage.option("pulse-ticks")));
        crackle = Math.max(24, ticks(stage.option("crackle-ticks")));
        port = new float[ports][];
        liveFrom = new int[ports];
        float turn = stage.random.nextFloat() * 0.5f - 0.25f;
        for (int i = 0; i < ports; i++) {
            double a = Math.PI * (0.5 + (ports == 1 ? 0.5 : i / (ports - 1.0))) + turn;
            port[i] = new float[]{sin(a) * 8.5f, cos(a) * 8.5f};
        }
        carry = new Tasks.Carry(0, RZ, port[0][0], port[0][1]);
        router = bone();
        router.add(Sys.box("black_concrete", 0, 0.45f, RZ + 0.9f, 2.4f, 0.9f, 1f));
        for (int i = -1; i <= 1; i++) router.add(Sys.box("lime_concrete", i * 0.6f, 0.6f, RZ + 0.38f, 0.2f, 0.2f, 0.06f));
        for (int s = -1; s <= 1; s += 2) router.add(Sys.box("iron_block", s * 0.9f, 1.6f, RZ + 1.2f, 0.12f, 1.5f, 0.12f).rotZ(-s * 0.2));
        plug = bone();
        plug.add(Sys.box("yellow_concrete", 0, 0, 0, 0.5f, 0.4f, 0.7f));
        plug.add(Sys.box("iron_block", 0, 0, 0.45f, 0.3f, 0.24f, 0.24f));
        cable = bone();
        for (int i = 0; i < 12; i++) {
            cable.add(Sys.box(i % 2 == 0 ? "yellow_concrete" : "yellow_terracotta", 0, 0, (i + 0.5f) / 12, 0.16f, 0.16f,
                    1.05f / 12));
        }
        blob = bone();
        for (Part part : Shapes.orb("magenta_concrete", 0.4f)) blob.add(part.ghost());
        sockets = new Bone[ports];
        live = new Bone[ports];
        for (int i = 0; i < ports; i++) {
            sockets[i] = bone();
            sockets[i].add(Sys.box("iron_block", 0, 0.6f, 0, 1.1f, 1.2f, 1.1f));
            sockets[i].add(Sys.box("black_concrete", 0, 1.22f, 0, 0.6f, 0.08f, 0.6f));
            live[i] = bone();
            live[i].add(Sys.beam("yellow_concrete", 0, 0.14f, RZ, port[i][0], 0.14f, port[i][1], 0.18f));
        }
    }

    @Override
    protected int window() {
        return 60 + ports * 120;
    }

    @Override
    protected String task() {
        return "Run a cable to every port. Jump the data before it reaches you, and hop live cables.";
    }

    private boolean sparking(int t) {
        return (t - stage.warn()) % crackle < 4;
    }

    @Override
    protected java.util.List<Hit> hazardsAt(int t) {
        if (t < stage.warn() || connected == 0 || !sparking(t)) return planned(t);
        java.util.List<Hit> hits = new java.util.ArrayList<>(planned(t));
        for (int i = 0; i < connected && i < ports; i++) {
            // A cable just plugged in takes a moment to come alive
            if (t >= liveFrom[i]) hits.add(new Hit.Lane(0, RZ, port[i][0], port[i][1], 0.4f, 0, Sys.LOW));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (connected >= ports) return;
        carry.update(stage.actors);
        if (carry.held()) {
            if (pulseAt < 0) pulseAt = t + Math.max(12, pulseEvery / 2);
            if (t == pulseAt) f.sound("block.conduit.attack_target", 0, 1, RZ, 3f, 1.6f);
            if (t >= pulseAt + TRIP && t < pulseAt + TRIP + 3) {
                f.hit(new Hit.Circle(carry.x(), carry.z(), 0.5f, 0, Sys.LOW));
                if (t == pulseAt + TRIP) f.particle("ELECTRIC_SPARK", carry.x(), 0.4f, carry.z(), 20, 0.5f);
            }
            if (t >= pulseAt + TRIP + 3) pulseAt = t + pulseEvery;
        } else {
            pulseAt = -1;
        }
        if (carry.delivered()) {
            liveFrom[connected] = t + 30;
            connected++;
            pulseAt = -1;
            cureAll();
            Sys.ding(f, port[connected - 1][0], 1.8f, port[connected - 1][1]);
            f.sound("block.beacon.power_select", port[connected - 1][0], 1, port[connected - 1][1], 3f, 1.4f);
            if (connected < ports) carry = new Tasks.Carry(0, RZ, port[connected][0], port[connected][1]);
        }
    }

    @Override
    protected boolean done() {
        return connected >= ports;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 14f);
        Sys.pose(f, router).at(0, -2 * (1 - grow), 0);
        for (int i = 0; i < ports; i++) {
            Sys.pose(f, sockets[i]).at(port[i][0], -1.6f * (1 - grow), port[i][1]);
            if (i < connected) {
                Sys.pose(f, live[i]).at(0, sparking(t) && !succeeded() ? 0.12f : 0, 0);
                if (sparking(t) && !succeeded()) {
                    for (float p = 0.1f; p < 1; p += 0.12f) {
                        f.particle("ELECTRIC_SPARK", port[i][0] * p, 0.3f, lerp(RZ, port[i][1], p), 1, 0.15f);
                    }
                }
                if ((t - stage.warn()) % crackle == crackle - 10) f.dust(Sys.DATA, port[i][0] / 2, 0.6f,
                        (RZ + port[i][1]) / 2, 10, 0.5f, 1.5f);
            } else {
                f.bone(live[i]).hide();
                if (t % 8 == 0) f.dust(i == connected ? Sys.GOLD : Sys.BAD, port[i][0], 2, port[i][1], 3, 0.2f, 1.4f);
            }
        }
        if (connected >= ports || succeeded()) {
            Sys.hide(f, plug, cable, blob);
            return;
        }
        float px = carry.x(), pz = carry.z(), y = carry.held() ? 1f : 0.4f;
        float dx = px, dz = pz - RZ;
        float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        Sys.pose(f, plug).at(px, y, pz).rotY(Math.atan2(dx, dz));
        float pitch = (float) Math.atan2(y - 0.6f, length);
        Sys.pose(f, cable).at(0, 0.6f, RZ).rotY(Math.atan2(dx, dz)).rotX(-pitch)
                .scale(1, 1, (float) Math.hypot(length, y - 0.6f));
        if (pulseAt >= 0 && t >= pulseAt && t < pulseAt + TRIP) {
            float p = (t - pulseAt) / (float) TRIP;
            Sys.pose(f, blob).at(px * p, lerp(0.6f, y, p), RZ + dz * p).rotY(t * 0.5).rotX(t * 0.3);
            if (t % 2 == 0) f.particle("WITCH", px * p, lerp(0.6f, y, p), RZ + dz * p, 3, 0.2f);
        } else {
            f.bone(blob).hide();
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return connected >= ports ? Coach.NONE : carry.coach(me, "Take the cable", "Plug it in");
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach go = super.coach(t, me);
        int eta = pulseAt < 0 ? -1 : pulseAt + TRIP - t;
        return carry.held() && eta >= 0 && eta <= 2 && me.air <= 0.001f ? go.andJump() : go;
    }
}
