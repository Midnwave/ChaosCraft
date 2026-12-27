package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A live octopus with power cables for arms. It whips one arm out, then the other, then both down the middle,
 * crashes its whole body down with two ripples, and spits ink you must keep moving in. Its job: it plugs
 * itself into four wall sockets. Punch each plug out, and hop the surges that run down the cables.
 * Times match the cc_co_surge_octopus model's animations.
 */
public class SurgeOctopus extends Strain {
    private static final int SOCKETS = 4;
    private static final float SPREAD = 0.4f, AT = 6.5f, ROOT = 2.4f;

    private final Bone[] sockets = new Bone[SOCKETS], plugs = new Bone[SOCKETS], cables = new Bone[SOCKETS],
            stubs = new Bone[SOCKETS];
    private Bone ink, rim;
    private final float[] angle = new float[SOCKETS];
    private final int[] yanks = new int[SOCKETS], last = new int[SOCKETS];
    private int popped, nextSurge, surging = -1, surgeAt;
    private int justOut = -1;

    @Override
    public String model() {
        return "cc_co_surge_octopus";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("lash", 1.2f, 3.0f), new Move("slam", 1.3f, 3.0f), new Move("ink", 1.4f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Punch its plugs out of the sockets. Hop the surges!";
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "lash", "slam" -> beside(5);
            case "ink" -> beside(6);
            default -> super.spot(act);
        };
    }

    @Override
    protected void dress() {
        for (int i = 0; i < SOCKETS; i++) {
            Bone socket = sockets[i] = bone();
            socket.add(Glitch.box("polished_blackstone", 0, 0.1f, 0.3f, 1.5f, 0.2f, 0.9f));
            socket.add(Glitch.box("quartz_block", 0, 1.0f, 0.45f, 1.3f, 1.7f, 0.3f));
            for (int side = -1; side <= 1; side += 2) {
                socket.add(Glitch.box("black_concrete", side * 0.25f, 1.15f, 0.28f, 0.14f, 0.45f, 0.06f));
            }
            socket.add(Glitch.box("black_concrete", 0, 0.62f, 0.28f, 0.2f, 0.2f, 0.06f));
            Bone plug = plugs[i] = bone();
            plug.add(Glitch.box("black_concrete", 0, 1.0f, -0.05f, 0.9f, 0.8f, 0.7f));
            plug.add(Glitch.box("purple_concrete", 0, 1.0f, -0.5f, 0.6f, 0.55f, 0.25f));
            plug.add(Glitch.box("ochre_froglight", 0, 1.45f, -0.05f, 0.3f, 0.12f, 0.3f).glow(0xFFE050));
            Bone cable = cables[i] = bone();
            cable.add(Glitch.box("purple_concrete", 0, 0, 0.5f, 0.26f, 0.26f, 1));
            Bone stub = stubs[i] = bone();
            stub.add(Glitch.box("purple_concrete", 0, 0.15f, 0, 0.26f, 0.26f, 1.2f));
            stub.add(Glitch.box("black_concrete", 0, 0.2f, -0.8f, 0.8f, 0.4f, 0.6f));
            stub.add(Glitch.box("copper_block", 0, 0.2f, -1.25f, 0.4f, 0.1f, 0.3f));
        }
        ink = bone();
        rim = bone();
        for (int i = 0; i < 4; i++) {
            ink.add(Glitch.box("black_concrete", 0, 0.03f + i * 0.002f, 0, 1.85f, 0.04f, 0.77f).rotY(Math.PI * i / 4));
        }
        Glitch.hoop(rim, "purple_stained_glass", 1, 16, 0.14f, 0.1f);
    }

    // ---- moves ----

    @Override
    protected void plot(Act act) {
        Vector3f here = act.origin;
        switch (act.kind) {
            case "lash" -> {
                float wide = 1.8f * size;
                strike(act, 1.2f, 1.35f, strip(here, act.yaw + SPREAD, 0, 9.5f, wide));
                later(act, 1.8f, 1.95f, 1.2f, strip(here, act.yaw - SPREAD, 0, 9.5f, wide));
                later(act, 2.4f, 2.55f, 1.8f, strip(here, act.yaw, 0, 9.5f, wide));
            }
            case "slam" -> {
                strike(act, 1.3f, 1.45f, circle(here, 3.5f * size));
                roll(act, 1.45f, here.x, here.z, 3.6f * size, 12, 9);
                roll(act, 2.1f, here.x, here.z, 2, 12, 9);
            }
            case "ink" -> {
                strike(act, 1.4f, 1.55f, circle(act.aim, 2.8f * size));
                int from = when(act, 2.0f);
                plan(from, Math.max(8, when(act, 3.1f) - from), new Hit.Idle(act.aim.x, act.aim.z, 3.6f * size));
            }
            default -> {
            }
        }
    }

    @Override
    protected void perform(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "lash" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.glow_squid.ambient", pos.x, 2, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.2f)) crack(f, act.yaw + SPREAD);
                if (moment(act, t, 1.8f)) crack(f, act.yaw - SPREAD);
                if (moment(act, t, 2.4f)) crack(f, act.yaw);
            }
            case "slam" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.guardian.attack", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.3f)) {
                    f.sound("entity.generic.explode", pos.x, 0, pos.z, 2f, 0.9f);
                    f.sound("block.slime_block.fall", pos.x, 0, pos.z, 3f, 0.5f);
                    puff(f, "ELECTRIC_SPARK", pos.x, pos.z, 3.5f * size, 18);
                    f.particle("EXPLOSION", pos.x, 0.4f, pos.z, 5, 2);
                }
                if (moment(act, t, 2.1f)) f.sound("block.conduit.attack.target", pos.x, 1, pos.z, 3f, 0.8f);
            }
            case "ink" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.puffer_fish.blow_up", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.4f)) {
                    f.sound("entity.squid.squirt", pos.x, 2, pos.z, 3f, 0.7f);
                    f.sound("entity.generic.splash", act.aim.x, 0, act.aim.z, 3f, 0.6f);
                    f.notice("Keep moving in the ink!", 0xC060FF);
                    float far = (float) Math.hypot(act.aim.x - pos.x, act.aim.z - pos.z);
                    for (float d = 1; d < far; d += 0.7f) {
                        float k = d / far;
                        f.particle("SQUID_INK", pos.x + (act.aim.x - pos.x) * k, 1.6f + sin(k * Math.PI),
                                pos.z + (act.aim.z - pos.z) * k, 3, 0.15f);
                    }
                    f.particle("SQUID_INK", act.aim.x, 0.4f, act.aim.z, 40, 1.6f);
                }
                if (u > 2.0f && u < 3.1f && t % 4 == 0) {
                    f.particle("SQUID_INK", act.aim.x, 0.3f, act.aim.z, 8, 2.2f);
                    f.particle("ELECTRIC_SPARK", act.aim.x, 0.3f, act.aim.z, 8, 2.2f);
                    f.sound("block.slime_block.step", act.aim.x, 0, act.aim.z, 2f, 0.5f);
                }
            }
            default -> {
            }
        }
    }

    private void crack(Frame f, float facing) {
        Vector3f tip = ahead(pos, facing, 9);
        f.sound("block.conduit.attack.target", tip.x, 0, tip.z, 3f, 1.4f);
        f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.6f);
        for (float d = 2; d <= 9.5f; d += 0.8f) {
            Vector3f p = ahead(pos, facing, d);
            f.particle("ELECTRIC_SPARK", p.x, 0.6f, p.z, 4, 0.3f);
        }
    }

    // ---- the sockets ----

    @Override
    protected void begin(Act act, Frame f) {
        float base = stage.random.nextFloat() * (float) Math.PI * 2;
        for (int i = 0; i < SOCKETS; i++) {
            angle[i] = base + (float) Math.PI * 2 * i / SOCKETS;
            yanks[i] = 0;
            last[i] = -20;
            f.particle("ELECTRIC_SPARK", sin(angle[i]) * AT, 1, cos(angle[i]) * AT, 20, 0.6f);
        }
        f.sound("block.iron_door.close", pos.x, 1, pos.z, 3f, 0.6f);
        popped = 0;
        justOut = -1;
        surging = -1;
        nextSurge = now + ticks(2.0f);
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (justOut >= 0) {
            float x = sin(angle[justOut]) * AT, z = cos(angle[justOut]) * AT;
            f.sound("block.iron_trapdoor.open", x, 1, z, 3f, 0.7f);
            f.sound("entity.firework_rocket.blast", x, 1, z, 3f, 1.2f);
            f.particle("ELECTRIC_SPARK", x, 1, z, 50, 0.9f);
            f.particle("FLASH", x, 1.2f, z, 1, 0);
            f.notice("Unplugged! " + popped + " / " + SOCKETS, 0x80E0FF);
            justOut = -1;
        }
        if (t >= nextSurge && t + lead() + 8 < failAt(act)) {
            surging = busiest();
            if (surging >= 0) {
                surgeAt = t + lead();
                Vector3f a = ahead(new Vector3f(), angle[surging], 1.5f);
                Vector3f b = ahead(new Vector3f(), angle[surging], AT + 1);
                Hit.Lane lane = new Hit.Lane(a.x, a.z, b.x, b.z, 1.6f, 0, LOW);
                plan(surgeAt, 3, lane);
                mark(t, surgeAt, lane);
                f.sound("block.respawn_anchor.charge", b.x, 1, b.z, 2f, 1.8f);
            }
            nextSurge = t + Math.max(lead() + 12, ticks(1.8f));
        }
        if (surging >= 0 && t == surgeAt) {
            for (float d = 1.5f; d <= AT; d += 0.6f) {
                f.particle("ELECTRIC_SPARK", sin(angle[surging]) * d, 0.3f, cos(angle[surging]) * d, 5, 0.2f);
            }
            f.sound("entity.lightning_bolt.impact", pos.x, 1, pos.z, 2f, 1.9f);
            surging = -1;
        }
    }

    /** The live cable with a player nearest its socket. */
    private int busiest() {
        int best = -1;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < SOCKETS; i++) {
            if (out(i)) continue;
            for (Actor actor : stage.actors) {
                float far = actor.distanceXZ(sin(angle[i]) * AT, cos(angle[i]) * AT);
                if (far < nearest) {
                    nearest = far;
                    best = i;
                }
            }
        }
        return best;
    }

    private boolean out(int i) {
        return yanks[i] >= Math.round(stage.option("hits"));
    }

    @Override
    protected void struck(String id, Actor by) {
        for (int i = 0; i < SOCKETS; i++) {
            if (!id.equals("plug" + i) || out(i) || now - last[i] < 6) continue;
            last[i] = now;
            yanks[i]++;
            if (out(i)) {
                popped++;
                justOut = i;
                stage.release(by);
            }
        }
    }

    @Override
    protected boolean done() {
        return popped >= SOCKETS;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < SOCKETS; i++) {
            if (out(i)) continue;
            float far = me.distanceXZ(sin(angle[i]) * AT, cos(angle[i]) * AT);
            if (far < nearest) {
                nearest = far;
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float x = sin(angle[best]), z = cos(angle[best]);
        Coach go = Coach.run(x * (AT - 1.9f), z * (AT - 1.9f), "Punch the plug out");
        return nearest <= 3.6f ? go.striking("plug" + best) : go;
    }

    @Override
    protected void pose(Act act, int t, boolean job, Frame f) {
        for (int i = 0; i < SOCKETS; i++) {
            if (!act.kind.equals("job") || t < act.go) {
                f.bone(sockets[i]).hide();
                f.bone(plugs[i]).hide();
                f.bone(cables[i]).hide();
                f.bone(stubs[i]).hide();
                continue;
            }
            float x = sin(angle[i]), z = cos(angle[i]);
            Glitch.pose(f, sockets[i]).at(x * AT, 0, z * AT).rotY(angle[i]);
            if (out(i)) {
                f.bone(plugs[i]).hide();
                f.bone(cables[i]).hide();
                Glitch.pose(f, stubs[i]).at(x * (AT - 1.1f), 0, z * (AT - 1.1f)).rotY(angle[i] + Math.PI + 0.5);
                if (t % 7 == 0) f.particle("SMOKE", x * AT, 1, z * AT, 3, 0.3f);
                continue;
            }
            f.bone(stubs[i]).hide();
            // A plug that has been punched hangs half out and shakes
            float loose = yanks[i] * 0.22f + (now - last[i] < 6 ? 0.12f * sin(now * 2.5) : 0);
            Glitch.pose(f, plugs[i]).at(x * (AT - loose), 0, z * (AT - loose)).rotY(angle[i]);
            Glitch.pose(f, cables[i]).at(x * ROOT, 0.45f, z * ROOT).rotY(angle[i]).scale(1, 1, AT - loose - ROOT - 0.4f);
            if (job) f.target("plug" + i, x * (AT - 0.2f), 1, z * (AT - 0.2f), 0.8f);
            if (t % 9 == i * 2) {
                float d = lerp(ROOT, AT, (t % 36) / 36f);
                f.particle("ELECTRIC_SPARK", x * d, 0.7f, z * d, 4, 0.15f);
            }
        }
        float wet = 0;
        if (act.kind.equals("ink") && t >= act.go) {
            float u = seconds(act, t);
            wet = u < 1.4f ? 0 : u < 1.6f ? (u - 1.4f) / 0.2f : u < 3.1f ? 1 : 0;
        }
        if (wet <= 0) {
            f.bone(ink).hide();
            f.bone(rim).hide();
        } else {
            float radius = 3.6f * size * wet;
            Glitch.pose(f, ink).at(act.aim.x, 0, act.aim.z).scale(radius, 1, radius);
            Glitch.pose(f, rim).at(act.aim.x, 0, act.aim.z).rotY(t * 0.05).scale(radius, 1, radius);
        }
    }
}
