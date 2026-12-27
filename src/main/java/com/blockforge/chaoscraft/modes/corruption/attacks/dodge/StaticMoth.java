package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A moth with a dead channel on its wings, drawn to the most infected. It beats a gust out at head height and
 * then a dust wave, shakes scales down in a checker, and flares its eyes (look away) before diving. Its job:
 * stand on a bug zapper until it lights, step off, and let the moth fly into it, twice.
 * Times match the cc_co_static_moth model's animations.
 */
public class StaticMoth extends Strain {
    private static final float SQUARE = 2.6f, PAD_AT = 6.5f, WIDE = 2.4f;

    private final Bone[] pads = new Bone[2], lamps = new Bone[2], husks = new Bone[2];
    private final float[][] spots = new float[2][2];
    private final boolean[] used = new boolean[2];
    private final int[] charge = new int[2];
    private final Vector3f from = new Vector3f(), to = new Vector3f();
    private int locked = -1, goAt, endAt, zapped, nextPulse;
    private Actor lure;

    @Override
    public String model() {
        return "cc_co_static_moth";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("gust", 1.2f, 3.0f), new Move("dust", 1.4f, 3.4f), new Move("flash", 1.4f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Light a bug zapper, step off, and let it dive in. Twice!";
    }

    @Override
    protected Actor prey() {
        return heaviest();
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "gust" -> beside(5);
            case "dust" -> beside(6);
            case "flash" -> beside(7);
            default -> super.spot(act);
        };
    }

    @Override
    protected void dress() {
        for (int i = 0; i < 2; i++) {
            Bone pad = pads[i] = bone();
            pad.add(Glitch.box("polished_blackstone", 0, 0.08f, 0, 2.0f, 0.16f, 2.0f));
            pad.add(Glitch.box("yellow_concrete", 0, 0.17f, 0, 1.5f, 0.04f, 1.5f).rotY(Math.PI / 4));
            for (int side = -1; side <= 1; side += 2) {
                pad.add(Glitch.box("iron_block", side * 1.0f, 1.3f, 0, 0.16f, 2.6f, 0.16f));
                pad.add(Glitch.box("iron_bars[east=true,west=true]", side * 0.6f, 2.4f, 0, 0.6f, 0.8f, 0.2f));
            }
            pad.add(Glitch.box("iron_block", 0, 2.9f, 0, 2.3f, 0.16f, 0.5f));
            Bone lamp = lamps[i] = bone();
            lamp.add(Glitch.box("sea_lantern", 0, 2.4f, 0, 0.55f, 0.9f, 0.55f).glow(0x80D0FF));
            Bone husk = husks[i] = bone();
            husk.add(Glitch.box("polished_blackstone", 0, 0.08f, 0, 2.0f, 0.16f, 2.0f));
            husk.add(Glitch.box("blackstone", 0.9f, 0.7f, 0, 0.16f, 1.6f, 0.16f).rotZ(0.6));
            husk.add(Glitch.box("blackstone", -0.7f, 0.3f, 0.2f, 0.16f, 1.4f, 0.16f).rotZ(1.3));
        }
    }

    // ---- moves ----

    @Override
    protected void plot(Act act) {
        Vector3f here = act.origin;
        switch (act.kind) {
            case "gust" -> {
                strike(act, 1.2f, 1.45f, wedge(here, act.yaw, 1.1f, 0, 11 * size, HEAD, TOP));
                roll(act, 2.0f, here.x, here.z, 1.5f, 12, 9);
            }
            case "dust" -> {
                int waves = Math.round(stage.option("waves"));
                for (int w = 0; w < waves; w++) {
                    java.util.List<Hit> squares = new java.util.ArrayList<>();
                    for (int i = -2; i <= 2; i++) {
                        for (int j = -2; j <= 2; j++) {
                            if (((i + j) & 1) != (w & 1)) continue;
                            Vector3f at = local(act.aim, act.yaw, i * SQUARE, j * SQUARE);
                            squares.add(new Hit.Rect(at.x, at.z, SQUARE / 2, SQUARE / 2, act.yaw, 0, FULL));
                        }
                    }
                    later(act, 1.4f + 0.8f * w, 1.55f + 0.8f * w, w == 0 ? -1 : 0.6f + 0.8f * w,
                            squares.toArray(new Hit[0]));
                }
            }
            case "flash" -> {
                float away = here.distance(act.aim);
                act.at.set(ahead(here, act.yaw, Math.min(away + 3, 13)));
                plan(when(act, 1.4f), Math.max(3, ticks(0.25f)), new Hit.Stare(here.x, here.z, 0, 0, YARD + 2));
                strike(act, 2.3f, 2.6f, strip(here, act.yaw, 0, Math.min(away + 4, 14), WIDE * size));
            }
            default -> {
            }
        }
    }

    @Override
    protected void perform(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "gust" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.phantom.flap", pos.x, 2, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.2f)) {
                    f.sound("entity.breeze.shoot", pos.x, 2, pos.z, 3f, 0.6f);
                    for (float a = -1.0f; a <= 1.0f; a += 0.4f) {
                        for (float d = 2; d < 10; d += 2.6f) {
                            Vector3f p = ahead(act.origin, act.yaw + a, d);
                            f.particle("GUST", p.x, 2.2f, p.z, 1, 0.3f);
                        }
                    }
                }
                if (moment(act, t, 2.0f)) f.sound("entity.breeze.slide", pos.x, 0, pos.z, 3f, 0.6f);
            }
            case "dust" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.phantom.flap", pos.x, 3, pos.z, 3f, 1.4f);
                if (t % 3 == 0 && u > 0.6f && u < 3.0f) {
                    f.particle("ASH", act.aim.x, 3.2f, act.aim.z, 60, 4f);
                    f.particle("WHITE_ASH", pos.x, 3, pos.z, 30, 1.5f);
                }
                int waves = Math.round(stage.option("waves"));
                for (int w = 0; w < waves; w++) {
                    if (!moment(act, t, 1.4f + 0.8f * w)) continue;
                    f.sound("block.sand.break", act.aim.x, 0, act.aim.z, 3f, 0.6f);
                    for (int i = -2; i <= 2; i++) {
                        for (int j = -2; j <= 2; j++) {
                            if (((i + j) & 1) != (w & 1)) continue;
                            Vector3f at = local(act.aim, act.yaw, i * SQUARE, j * SQUARE);
                            f.dust(0xC060FF, at.x, 0.4f, at.z, 8, 0.8f, 1.6f);
                        }
                    }
                }
            }
            case "flash" -> {
                if (moment(act, t, 0.05f)) f.notice("Its wings are charging: look away!", 0xFFE060);
                if (moment(act, t, 0.6f)) f.sound("block.beacon.power_select", pos.x, 2, pos.z, 3f, 1.8f);
                if (u < 1.4f && t % 3 == 0) f.particle("WAX_OFF", pos.x, 3, pos.z, 10, 1.6f);
                if (moment(act, t, 1.4f)) {
                    f.particle("FLASH", pos.x, 2.6f, pos.z, 1, 0);
                    f.sound("entity.elder_guardian.curse", pos.x, 2, pos.z, 2f, 1.6f);
                }
                if (u >= 2.2f && u <= 2.7f) {
                    float k = smooth((u - 2.2f) / 0.4f);
                    pos.set(act.origin).lerp(inside(new Vector3f(act.at), 10), k);
                    f.particle("REVERSE_PORTAL", pos.x, 1.5f, pos.z, 14, 0.8f);
                }
                if (moment(act, t, 2.2f)) f.sound("entity.phantom.swoop", pos.x, 2, pos.z, 3f, 0.7f);
            }
            default -> {
            }
        }
    }

    // ---- the zappers ----

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f target = stage.target.pos;
        double base = stage.random.nextDouble() * Math.PI * 2;
        for (int tries = 0; tries < 24; tries++) {
            boolean clear = true;
            for (int i = 0; i < 2; i++) {
                spots[i][0] = sin(base + Math.PI * i) * PAD_AT;
                spots[i][1] = cos(base + Math.PI * i) * PAD_AT;
                clear &= Math.hypot(spots[i][0] - target.x, spots[i][1] - target.z) > 4;
            }
            if (clear) break;
            base += 0.4;
        }
        locked = -1;
        zapped = 0;
        nextPulse = now + ticks(3.0f);
        for (int i = 0; i < 2; i++) {
            used[i] = false;
            charge[i] = 0;
            f.particle("ELECTRIC_SPARK", spots[i][0], 1.5f, spots[i][1], 20, 0.8f);
            f.sound("block.beacon.activate", spots[i][0], 1, spots[i][1], 2f, 1.6f);
        }
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t >= nextPulse && t + lead() + 20 < failAt(act)) {
            roll(t + lead(), 0, 0, 1.5f, 12, 8);
            nextPulse = t + ticks(5.0f);
        }
        if (locked < 0) {
            // Drift home, then wait for someone to light a zapper
            float away = (float) Math.hypot(pos.x, pos.z);
            if (away > 0.05f) {
                pos.mul(Math.max(0, away - 0.45f * speed) / away);
                return;
            }
            animate(null, 0);
            for (int i = 0; i < 2; i++) {
                if (used[i]) continue;
                Actor on = null;
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(spots[i][0], spots[i][1]) <= 1.3f) on = actor;
                }
                charge[i] = on == null ? Math.max(0, charge[i] - 1) : charge[i] + 1;
                if (on != null && charge[i] >= ticks(0.4f) && t + lead() + ticks(1.6f) < failAt(act)) {
                    lock(i, on, t, f);
                    return;
                }
            }
            return;
        }
        yaw = heading(from, to);
        if (t < goAt) {
            face(to, 180);
            if (t % 3 == 0) {
                for (float d = 1; d < from.distance(to); d += 1.5f) {
                    Vector3f p = ahead(from, yaw, d);
                    f.particle("ELECTRIC_SPARK", p.x, 0.3f, p.z, 2, 0.2f);
                }
            }
            return;
        }
        pos.set(from).lerp(to, clamp01((t - goAt) / (float) (endAt - goAt)));
        f.particle("REVERSE_PORTAL", pos.x, 1.5f, pos.z, 16, 0.8f);
        if (t < endAt) return;
        used[locked] = true;
        zapped++;
        float x = spots[locked][0], z = spots[locked][1];
        f.sound("entity.lightning_bolt.impact", x, 1, z, 3f, 1.6f);
        f.sound("entity.phantom.hurt", x, 2, z, 3f, 0.6f);
        f.particle("ELECTRIC_SPARK", x, 1.8f, z, 60, 1.4f);
        f.particle("FLASH", x, 2, z, 1, 0);
        stage.release(lure);
        f.notice("Zap! " + zapped + " / 2", 0x80E0FF);
        locked = -1;
        animate(null, 0);
    }

    private void lock(int pad, Actor by, int t, Frame f) {
        locked = pad;
        lure = by;
        goAt = t + Math.max(lead() + 6, ticks(0.8f) + 6);
        from.set(pos);
        to.set(spots[pad][0], 0, spots[pad][1]);
        float way = heading(from, to), length = from.distance(to) + 0.8f;
        to.set(ahead(from, way, length));
        int travel = Math.max(6, Math.round(length / (0.8f * speed)));
        endAt = goAt + travel;
        float before = 0;
        for (int k = 0; k < travel; k++) {
            float reach = length * (k + 1) / travel;
            plan(goAt + k, 2, strip(from, way, Math.max(0, before - 0.3f), reach, WIDE * size));
            before = reach;
        }
        mark(t, endAt, strip(from, way, 0, length, WIDE * size));
        animate("swoop", goAt - ticks(0.8f));
        f.notice("It's coming: step off!", 0xFFE060);
        f.sound("block.beacon.power_select", to.x, 2, to.z, 3f, 2f);
        f.sound("entity.phantom.swoop", pos.x, 2, pos.z, 3f, 0.6f);
    }

    @Override
    protected boolean done() {
        return zapped >= 2;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (locked >= 0) {
            float way = heading(from, to);
            Vector3f aside = local(to, way, 3.2f, -1);
            if (aside.length() > 10.5f) aside = local(to, way, -3.2f, -1);
            return Coach.run(aside.x, aside.z, "Step off the zapper!");
        }
        int best = -1;
        for (int i = 0; i < 2; i++) {
            if (!used[i] && (best < 0 || me.distanceXZ(spots[i][0], spots[i][1])
                    < me.distanceXZ(spots[best][0], spots[best][1]))) best = i;
        }
        return best < 0 ? Coach.NONE : Coach.run(spots[best][0], spots[best][1], "Stand on a zapper");
    }

    @Override
    protected void pose(Act act, int t, boolean job, Frame f) {
        for (int i = 0; i < 2; i++) {
            boolean shown = act.kind.equals("job") && t >= act.go;
            if (!shown) {
                Glitch.pose(f, pads[i]).hide();
                f.bone(lamps[i]).hide();
                f.bone(husks[i]).hide();
                continue;
            }
            float x = spots[i][0], z = spots[i][1];
            float turn = (float) Math.atan2(x, z);
            if (used[i]) {
                f.bone(pads[i]).hide();
                f.bone(lamps[i]).hide();
                Glitch.pose(f, husks[i]).at(x, 0, z).rotY(turn);
                if (t % 5 == 0) f.particle("SMOKE", x, 0.6f, z, 3, 0.4f);
                continue;
            }
            f.bone(husks[i]).hide();
            Glitch.pose(f, pads[i]).at(x, 0, z).rotY(turn);
            boolean lit = locked == i || charge[i] > 0 && t % 4 < 2;
            if (lit) Glitch.pose(f, lamps[i]).at(x, 0, z).rotY(turn);
            else f.bone(lamps[i]).hide();
        }
    }
}
