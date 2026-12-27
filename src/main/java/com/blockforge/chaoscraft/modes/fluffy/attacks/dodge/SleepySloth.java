package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Snoozy Marmalade. A head-high swipe then one along the floor, a yawn that drags you to its mouth, and a
 * dream of pillows raining on every other square. It only nods off if the music box is kept wound:
 * stand by it and stay there.
 */
public class SleepySloth extends PetBoss {
    private static final float CELL = 2.2f, SWEEP = 1.75f;
    private static final int PADS = 13;

    private Bone high, low, gulp, base, lid, crank, gauge, halo;
    private Bone[] pads, pillows, zzz;

    private Tasks.Charge box;
    private int held;

    @Override
    public String model() {
        return "cc_fl_sloth";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("swipe", 1.2f, 3.2f), new Move("yawn", 2.6f, 3.6f), new Move("dream", 2.0f, 3.4f));
    }

    @Override
    protected float jobSeconds() {
        return 15;
    }

    @Override
    protected String task() {
        return "Lullaby time! Stand by the music box and keep it wound";
    }

    @Override
    protected String stepSound() {
        return "block.moss.step";
    }

    @Override
    protected void blocks() {
        high = wedgeBone("yellow_stained_glass", SWEEP, 0.6f, 6.5f);
        low = wedgeBone("orange_stained_glass", SWEEP, 0.6f, 6.5f);
        gulp = discBone("purple_stained_glass");
        pads = new Bone[PADS];
        pillows = new Bone[PADS];
        for (int i = 0; i < PADS; i++) {
            pads[i] = prop();
            FluffyShapes.add(pads[i], "light_blue_stained_glass", 0, 0.03f, 0, CELL - 0.15f, 0.05f, CELL - 0.15f);
            pillows[i] = prop();
            FluffyShapes.pillow(pillows[i], 0.35f, 1.7f, 1.7f, "white_wool", "light_blue_wool");
        }
        zzz = new Bone[]{ringBone("purple_wool"), ringBone("purple_wool")};
        base = prop();
        FluffyShapes.add(base, "dark_oak_planks", 0, 0.5f, 0, 1.8f, 1.0f, 1.3f);
        FluffyShapes.add(base, "gold_block", 0, 0.98f, 0, 1.9f, 0.12f, 1.4f);
        FluffyShapes.add(base, "gold_block", 0, 0.5f, 0.66f, 0.5f, 0.5f, 0.06f);
        lid = prop();
        FluffyShapes.add(lid, "dark_oak_planks", 0, 0.08f, 0.62f, 1.9f, 0.16f, 1.3f);
        FluffyShapes.add(lid, "purple_wool", 0, -0.02f, 0.62f, 1.6f, 0.06f, 1.0f);
        crank = prop();
        FluffyShapes.add(crank, "iron_block", 0.12f, 0, 0, 0.24f, 0.14f, 0.14f);
        FluffyShapes.add(crank, "iron_block", 0.3f, 0.3f, 0, 0.14f, 0.74f, 0.14f);
        FluffyShapes.add(crank, "red_concrete", 0.44f, 0.62f, 0, 0.28f, 0.22f, 0.22f);
        gauge = prop();
        FluffyShapes.add(gauge, "sea_lantern", 0, 0.5f, 0, 0.3f, 1, 0.3f);
        halo = ringBone("yellow_concrete");
    }

    @Override
    protected void aim(Act act) {
        switch (act.kind) {
            case "dream" -> {
                Vector3f middle = within(new Vector3f(act.aim), YARD - 4);
                act.v[0] = middle.x;
                act.v[1] = middle.z;
                // The first pillows fall on the square you are standing in
                float dx = act.aim.x - middle.x, dz = act.aim.z - middle.z;
                int across = Math.round((dx * cos(act.yaw) - dz * sin(act.yaw)) / CELL);
                int along = Math.round((dx * sin(act.yaw) + dz * cos(act.yaw)) / CELL);
                act.v[2] = Math.floorMod(across + along, 2);
            }
            default -> {}
        }
    }

    private static Vector3f cell(Act act, int across, int along) {
        float x = across * CELL, z = along * CELL;
        float c = cos(act.yaw), s = sin(act.yaw);
        return new Vector3f(act.v[0] + x * c + z * s, 0, act.v[1] - x * s + z * c);
    }

    /** Whether a square of the dream takes pillows in a wave. */
    private static boolean takes(Act act, int across, int along, int wave) {
        return Math.floorMod(across + along, 2) == ((int) act.v[2] + wave) % 2;
    }

    private Vector3f mouth(Act act) {
        return ahead(act.origin, act.yaw, 1.6f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "swipe" -> {
                if (during(act, t, 1.2f, 1.45f)) hits.add(wedge(act.origin, act.yaw, SWEEP, 0.6f, 6.5f, 1.5f, 3));
                if (during(act, t, 2.2f, 2.45f)) hits.add(wedge(act.origin, act.yaw, SWEEP, 0.6f, 6.5f, 0, 0.55f));
            }
            case "yawn" -> {
                if (during(act, t, 2.6f, 2.8f)) hits.add(circle(mouth(act), 2.8f));
            }
            case "dream" -> {
                int wave = during(act, t, 2.0f, 2.2f) ? 0 : during(act, t, 2.8f, 3.0f) ? 1 : -1;
                if (wave < 0) return;
                for (int i = -2; i <= 2; i++) {
                    for (int k = -2; k <= 2; k++) {
                        if (!takes(act, i, k, wave)) continue;
                        Vector3f at = cell(act, i, k);
                        hits.add(new Hit.Rect(at.x, at.z, CELL / 2 - 0.05f, CELL / 2 - 0.05f, act.yaw, 0, 2.4f));
                    }
                }
            }
            case "job" -> {
                if (box == null) return;
                for (float from = 2.0f; from <= u; from += 2.2f) {
                    if (u < from + 1.6f) hits.add(new Hit.Ring(0, 0, 1 + 6.5f * (u - from), 0.5f, 0, 0.55f));
                }
                for (float from = 4.2f; from <= u; from += 4.6f) {
                    if (u < from + 0.2f) hits.add(new Hit.Circle(box.x, box.z, 1.5f, 0, 2.4f));
                }
            }
            default -> {}
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "swipe" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.sniffer.idle", pos.x, 2, pos.z, 4f, 1.2f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.2f)) {
                    f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 4f, 0.7f);
                    Vector3f front = ahead(act.origin, act.yaw, 3.5f);
                    f.particle("SWEEP_ATTACK", front.x, moment(act, t, 1.2f) ? 2.2f : 0.3f, front.z, 8, 2);
                }
            }
            case "yawn" -> {
                Vector3f at = mouth(act);
                if (moment(act, t, 0.8f)) {
                    f.sound("entity.sniffer.sniffing", at.x, 2, at.z, 4f, 0.5f);
                    f.notice("A huge yawn... it's pulling you in!", 0xC080FF);
                }
                if (during(act, t, 0.8f, 2.0f)) {
                    for (Actor actor : stage.actors) {
                        float dx = at.x - actor.pos.x, dz = at.z - actor.pos.z, far = (float) Math.hypot(dx, dz);
                        if (far < 0.6f || far > 10) continue;
                        float pull = 0.08f * speed / far;
                        f.push(actor.pos.x, actor.pos.z, 0.35f, dx * pull, 0, dz * pull);
                    }
                    if (t % 2 == 0) {
                        for (int i = 0; i < 6; i++) {
                            float way = act.yaw + (i - 2.5f) * 0.35f;
                            Vector3f from = ahead(at, way, 6 - (t % 10) * 0.55f);
                            f.particle("CLOUD", from.x, 1.2f, from.z, 1, 0.1f);
                        }
                    }
                }
                if (moment(act, t, 2.6f)) {
                    f.sound("entity.player.burp", at.x, 1.5f, at.z, 4f, 0.6f);
                    f.particle("POOF", at.x, 1, at.z, 30, 1.8f);
                }
            }
            case "dream" -> {
                if (moment(act, t, 0.4f)) f.sound("item.armor.equip_leather", pos.x, 2, pos.z, 4f, 0.6f);
                if (moment(act, t, 1.2f)) f.sound("entity.breeze.shoot", pos.x, 3, pos.z, 4f, 0.7f);
                if (moment(act, t, 2.0f) || moment(act, t, 2.8f)) {
                    f.sound("block.wool.fall", act.v[0], 0, act.v[1], 5f, 0.7f);
                    f.particle("POOF", act.v[0], 0.5f, act.v[1], 30, 4);
                }
            }
            default -> {}
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f at = around(1, 6)[0];
        box = new Tasks.Charge(at.x, at.z, 2.2f, Math.round(110 / speed));
        held = 0;
        f.particle("NOTE", at.x, 2, at.z, 10, 0.6f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (box.update(stage.actors)) {
            held++;
            if (held % Math.max(1, ticks(2.0f)) == 0) {
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(box.x, box.z) <= box.radius) stage.release(actor);
                }
            }
            if (t % 5 == 0) {
                f.sound("block.note_block.chime", box.x, 1, box.z, 3f, 0.7f + box.fraction());
                f.particle("NOTE", box.x, 2.2f, box.z, 2, 0.5f);
            }
        }
        for (float from = 2.0f; from <= u; from += 2.2f) {
            if (moment(act, t, from)) f.sound("entity.sniffer.idle", 0, 2, 0, 3f, 1.6f);
        }
        for (float from = 4.2f; from <= u + 0.3f; from += 4.6f) {
            if (moment(act, t, from)) f.sound("block.wool.fall", box.x, 0, box.z, 4f, 0.8f);
        }
    }

    @Override
    protected boolean done() {
        return box.full();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return box.coach("Stand by the music box!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (!act.set || t < act.commit) return;
        switch (act.kind) {
            case "swipe" -> {
                if (u < 1.45f) {
                    Bone bone = high;
                    put(f, bone).at(act.origin.x, u < 1.2f ? 0 : 2.0f, act.origin.z).rotY(act.yaw);
                } else if (u < 2.45f) {
                    fan(f, low, act.origin, act.yaw);
                }
            }
            case "yawn" -> {
                Vector3f at = mouth(act);
                if (u < 2.8f) disc(f, gulp, at.x, at.z, 2.8f);
            }
            case "dream" -> {
                int wave = u < 2.2f ? 0 : u < 3.0f ? 1 : -1;
                if (wave < 0) return;
                float falls = wave == 0 ? 2.0f : 2.8f;
                int n = 0;
                for (int i = -2; i <= 2; i++) {
                    for (int k = -2; k <= 2; k++) {
                        if (!takes(act, i, k, wave) || n >= PADS) continue;
                        Vector3f at = cell(act, i, k);
                        put(f, pads[n]).at(at.x, 0, at.z).rotY(act.yaw);
                        float left = falls - u;
                        if (u >= 1.2f && left < 0.5f) {
                            put(f, pillows[n]).at(at.x, Math.max(0, left) * 14, at.z).rotY(act.yaw + (i + k) * 0.2f);
                        }
                        n++;
                    }
                }
            }
            case "job" -> poseBox(act, t, f, u);
            default -> {}
        }
    }

    private void poseBox(Act act, int t, Frame f, float u) {
        if (t < act.go || box == null || t >= failAt(act)) return;
        put(f, base).at(box.x, 0, box.z);
        put(f, lid).at(box.x, 1.04f, box.z - 0.62f).rotX(-box.fraction() * 1.5f);
        put(f, crank).at(box.x + 0.9f, 0.6f, box.z).rotX(held * 0.4f);
        put(f, gauge).at(box.x - 1.2f, 0, box.z).scale(1, 0.1f + box.fraction() * 2.6f, 1);
        if (finished(act)) return;
        ring(f, halo, box.x, box.z, box.radius);
        int i = 0;
        for (float from = 2.0f; from <= u; from += 2.2f) {
            if (u < from + 1.6f && i < zzz.length) ring(f, zzz[i++], 0, 0, 1 + 6.5f * (u - from));
        }
        for (float from = 4.2f; from <= u + 1.2f; from += 4.6f) {
            float left = from - u;
            if (left <= 1.2f && left > -0.2f) {
                put(f, pillows[0]).at(box.x, Math.max(0, left) * 7, box.z);
                disc(f, gulp, box.x, box.z, 1.5f);
            }
        }
    }
}
