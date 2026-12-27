package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Brimstone Bombardier, a horned beetle with a boiling belly. It tosses with its horn, hoses the yard
 * from its tail, lobs shells that leave burning pools and flies up to land on you. Its job: it turns its back
 * and rolls sulphur bombs at you; punch one while it flashes white and it goes straight back.
 */
final class BrimstoneBombardier extends DoomFiend {
    private static final float BURST = 2.4f;
    /** Ticks before a bomb bursts that it starts to flash, and stops. */
    private static final int FLASH = 14, TOO_LATE = 2;
    private static final float STAND = 3.2f;

    private final float[] from = new float[2], to = new float[2], back = new float[2];
    private int launched = -1, roll, next, returned = -1, sent, needed;
    private Bone bomb, flash, flying;
    private Bone[] shells;

    @Override
    public String model() {
        return "cc_do_bombardier";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("gore", 1.2f, 2.4f), new Move("spray", 1.2f, 3.4f),
                new Move("mortar", 1.6f, 3.2f), new Move("dive", 2.0f, 2.8f));
    }

    @Override
    protected float reach(String kind) {
        return switch (kind) {
            case "gore" -> 4;
            case "spray" -> 6;
            case "mortar" -> 7;
            default -> 8;
        };
    }

    @Override
    protected float jobReach() {
        return 7;
    }

    @Override
    protected boolean watches() {
        return false;
    }

    private int rolling() {
        return Math.max(stage.warn() + FLASH, ticks(stage.option("roll-ticks")));
    }

    @Override
    protected float jobSeconds() {
        // Long enough for every bomb in turn, whatever the settings
        return (70 + Math.round(stage.option("returns")) * (rolling() + 14)) * speed / 20f;
    }

    @Override
    protected String task() {
        return "Punch its bombs back while they flash white!";
    }

    @Override
    protected void blocks() {
        bomb = bone();
        bomb.add(Kit.block("yellow_terracotta", 0, 0, 0, 0.95f, 0.8f, 0.95f));
        bomb.add(Kit.block("yellow_terracotta", 0, 0, 0, 0.8f, 0.95f, 0.8f).rotY(0.8));
        bomb.add(Kit.block("blackstone", 0, 0.55f, 0, 0.25f, 0.3f, 0.25f));
        flash = bone();
        flash.add(Kit.block("white_concrete", 0, 0, 0, 1.05f, 0.9f, 1.05f).rotY(0.4));
        flash.add(Kit.block("pearlescent_froglight", 0, 0, 0, 0.9f, 1.05f, 0.9f));
        flying = bone();
        flying.add(Kit.block("yellow_terracotta", 0, 0, 0, 0.8f, 0.8f, 0.8f));
        flying.add(Kit.block("shroomlight", 0, 0, 0, 0.55f, 0.95f, 0.55f).rotY(0.8));
        shells = new Bone[3];
        for (int i = 0; i < 3; i++) {
            shells[i] = bone();
            shells[i].add(Kit.block("yellow_terracotta", 0, 0, 0, 0.9f, 0.9f, 0.9f).rotY(i));
            shells[i].add(Kit.block("magma_block", 0, 0, 0, 0.65f, 1.05f, 0.65f).rotY(i + 0.8));
        }
    }

    // ---- moves ----

    @Override
    protected void aimed(Act act) {
        switch (act.kind) {
            case "mortar" -> {
                Actor who = quarry();
                float[] first = inside(who.pos.x, who.pos.z, 0.5f);
                float turn = stage.random.nextFloat() * Kit.TAU;
                act.spots = new float[][]{first,
                        inside(first[0] + sin(turn) * 3.4f, first[1] + cos(turn) * 3.4f, 0.8f),
                        inside(first[0] + sin(turn + 2.2f) * 3.4f, first[1] + cos(turn + 2.2f) * 3.4f, 0.8f)};
            }
            case "dive" -> act.spots = new float[][]{{x, z}, inside(act.aim[0], act.aim[1], 2.5f)};
            default -> act.spots = new float[][]{{x, z}};
        }
    }

    private float[] flown(Act act, float u) {
        float k = smooth((u - 1.2f) / 0.8f);
        return new float[]{lerp(act.spots[0][0], act.spots[1][0], k), lerp(act.spots[0][1], act.spots[1][1], k)};
    }

    /** How far round from straight ahead its tail hoses. */
    private static float hosed(float u) {
        return lerp(-0.35f, 0.35f, (u - 1.2f) / 1.4f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        float sx = act.spots[0][0], sz = act.spots[0][1];
        switch (act.kind) {
            case "gore" -> {
                if (during(act, t, 1.2f, 1.35f)) {
                    hits.add(wedge(sx, sz, act.yaw, 0.7f, 0, 5 * size, -1, 3));
                }
            }
            case "spray" -> {
                if (u >= 1.2f && u < 2.7f) {
                    hits.add(strip(sx, sz, act.yaw + hosed(u), 2.2f * size, 10 * size, 2.0f, -1, 2.2f));
                }
            }
            case "mortar" -> {
                for (int i = 0; i < 3; i++) {
                    float land = 1.6f + 0.5f * i;
                    float[] s = act.spots[i];
                    if (during(act, t, land, land + 0.15f)) hits.add(new Hit.Circle(s[0], s[1], 2.3f, -1, 3));
                    else if (u > land && u < land + 1.5f) hits.add(new Hit.Circle(s[0], s[1], 1.6f, -1, 0.6f));
                }
            }
            case "dive" -> {
                float[] end = act.spots[1];
                if (during(act, t, 2.0f, 2.15f)) hits.add(new Hit.Circle(end[0], end[1], 3 * size, -1, 3));
                if (u >= 2.1f && u < 2.8f) {
                    hits.add(new Hit.Ring(end[0], end[1], 3 * size + 7.5f * (u - 2.1f), 0.9f, -1, 0.5f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "gore" -> {
                if (moment(act, t, 1.2f)) {
                    float[] front = local(x, z, act.yaw, 0, 2.5f);
                    sound(f, "entity.ravager.attack", x, z, 3f, 0.7f);
                    burst(f, "EXPLOSION", front[0], 1, front[1], 4, 1.2f);
                    burst(f, "LARGE_SMOKE", front[0], 0.4f, front[1], 20, 1.4f);
                    f.push(front[0], front[1], 2.2f, 0, 0.5f, 0);
                }
            }
            case "spray" -> {
                if (moment(act, t, 1.2f)) sound(f, "block.brewing_stand.brew", x, z, 3f, 0.5f);
                if (u >= 1.2f && u < 2.7f) {
                    float a = act.yaw + hosed(u);
                    for (int i = 0; i < 12; i++) {
                        float d = (2.4f + i * 0.65f) * size;
                        burst(f, i % 3 == 0 ? "FLAME" : "CAMPFIRE_COSY_SMOKE", x + sin(a) * d, 1.1f,
                                z + cos(a) * d, i % 3 == 0 ? 4 : 1, 0.45f);
                        dust(f, 0xE0D020, x + sin(a) * d, 0.8f, z + cos(a) * d, 2, 0.5f, 1.8f);
                    }
                    if (t % 4 == 0) sound(f, "block.fire.extinguish", x, z, 2f, 0.5f);
                }
            }
            case "mortar" -> {
                for (int i = 0; i < 3; i++) {
                    if (moment(act, t, 0.9f + 0.25f * i)) sound(f, "entity.firework_rocket.launch", x, z, 3f, 0.5f);
                    float[] s = act.spots[i];
                    float land = 1.6f + 0.5f * i;
                    if (moment(act, t, land)) {
                        sound(f, "entity.generic.explode", s[0], s[1], 1.6f, 1.1f);
                        burst(f, "EXPLOSION", s[0], 0.6f, s[1], 3, 1f);
                        burst(f, "LAVA", s[0], 0.3f, s[1], 20, 1.4f);
                    }
                    if (u > land && u < land + 1.5f && t % 3 == 0) {
                        dust(f, 0xE0D020, s[0], 0.3f, s[1], 10, 1.1f, 1.6f);
                        burst(f, "FLAME", s[0], 0.2f, s[1], 3, 1f);
                    }
                }
            }
            case "dive" -> {
                float[] c = flown(act, u);
                x = c[0];
                z = c[1];
                if (moment(act, t, 0.55f)) sound(f, "entity.bee.loop_aggressive", x, z, 3f, 0.5f);
                if (moment(act, t, 2.0f)) {
                    sound(f, "entity.generic.explode", x, z, 2.5f, 0.6f);
                    burst(f, "LARGE_SMOKE", x, 0.4f, z, 40, 2f);
                    burst(f, "LAVA", x, 0.4f, z, 20, 1.6f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: send them back ----

    @Override
    protected void begin(Act act, int t, Frame f) {
        needed = Math.round(stage.option("returns"));
        sent = 0;
        launched = -1;
        returned = -1;
        next = t + seconds(0.6f);
        int every = Math.max(stage.warn() + 16, ticks(70));
        float cx = x, cz = z;
        for (int at = act.go + stage.warn() + 30; at < failAt(act) - seconds(1); at += every) {
            for (int k = 0; k < 28; k++) book(at + k, 1, new Hit.Ring(cx, cz, 2 + 0.36f * k, 0.9f, -1, 0.5f));
        }
    }

    /** Where the bomb has rolled to: quick off the mark, slowing as it arrives. */
    private float[] rolled(int t) {
        float k = 1 - clamp01((t - launched) / (float) roll);
        k = 1 - k * k;
        return new float[]{lerp(from[0], to[0], k), lerp(from[1], to[1], k)};
    }

    private boolean flashing(int t) {
        return launched >= 0 && t >= launched + roll - FLASH && t < launched + roll - TOO_LATE;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Actor who = stage.target;
        // Its back to you, so the bombs roll out from under its tail
        float away = wrap(Kit.angle(who.pos.x - x, who.pos.z - z) + Kit.PI);
        yaw = wrap(yaw + Math.max(-0.2f, Math.min(0.2f, wrap(away - yaw))));
        if (launched >= 0 && t >= launched + roll) {
            sound(f, "entity.generic.explode", to[0], to[1], 2.5f, 1.0f);
            burst(f, "EXPLOSION", to[0], 0.8f, to[1], 4, 1.2f);
            burst(f, "LAVA", to[0], 0.3f, to[1], 24, 1.5f);
            launched = -1;
            next = t + 12;
        }
        if (launched < 0 && t >= next && t + rolling() < failAt(act)) {
            roll = rolling();
            float[] start = inside(x + sin(Kit.angle(who.pos.x - x, who.pos.z - z)) * 2,
                    z + cos(Kit.angle(who.pos.x - x, who.pos.z - z)) * 2, 0.5f);
            float[] end = inside(who.pos.x, who.pos.z, 1);
            from[0] = start[0];
            from[1] = start[1];
            to[0] = end[0];
            to[1] = end[1];
            launched = t;
            book(t + roll, 3, new Hit.Circle(to[0], to[1], BURST, -1, 3));
            sound(f, "entity.tnt.primed", from[0], from[1], 2.5f, 0.8f);
        }
        if (launched >= 0) {
            float[] c = rolled(t);
            f.target("bomb", c[0], ground + 0.5f, c[1], 0.8f);
            if (flashing(t)) {
                if (t % 3 == 0) sound(f, "block.note_block.pling", c[0], c[1], 2.5f, 2f);
            } else if (t % 7 == 0) {
                sound(f, "block.note_block.hat", c[0], c[1], 1.5f, 0.8f);
            }
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!id.equals("bomb") || launched < 0) return;
        float[] c = rolled(now);
        float tx = to[0], tz = to[1];
        boolean ripe = flashing(now);
        unbook(hit -> hit instanceof Hit.Circle circle && circle.x() == tx && circle.z() == tz);
        if (ripe) {
            sent++;
            stage.release(by);
            back[0] = c[0];
            back[1] = c[1];
            returned = now;
        } else {
            // Punched before it was ripe: it goes off where it is
            book(now + 8, 3, new Hit.Circle(c[0], c[1], 2.0f, -1, 3));
        }
        launched = -1;
        next = now + 12;
    }

    @Override
    protected boolean done() {
        return sent >= needed && now >= returned + 8;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (launched < 0) return Coach.NONE;
        float dx = -to[0], dz = -to[1];
        if (dx * dx + dz * dz < 4) {
            dx = me.pos.x - to[0];
            dz = me.pos.z - to[1];
        }
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.1f) {
            dx = 1;
            dz = 0;
            length = 1;
        }
        Coach go = Coach.run(to[0] + dx / length * STAND, to[1] + dz / length * STAND, "Wait for it to flash white");
        float[] c = rolled(t);
        return flashing(t) && me.distanceXZ(c[0], c[1]) <= 4.2f ? go.striking("bomb") : go;
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        if (on && launched >= 0) {
            float[] c = rolled(t);
            float spin = (t - launched) * 0.3f;
            boolean white = flashing(t) && t % 4 < 2;
            if (white) {
                put(f, flash, c[0], 0.55f, c[1]).rotY(spin);
                f.bone(bomb).hide();
            } else {
                put(f, bomb, c[0], 0.55f, c[1]).rotX(spin);
                f.bone(flash).hide();
            }
            if (t % 2 == 0) burst(f, "SMOKE", c[0], 1.3f, c[1], 2, 0.15f);
            if (flashing(t) && t % 2 == 0) dust(f, 0xFFFFFF, c[0], 1.9f, c[1], 3, 0.2f, 1.6f);
        } else {
            f.bone(bomb).hide();
            f.bone(flash).hide();
        }
        int since = t - returned;
        if (returned >= 0 && since >= 0 && since <= 8 && act.kind.equals("job")) {
            float k = since / 8f;
            put(f, flying, lerp(back[0], x, k), lerp(0.6f, 2, k) + 2.5f * sin(Math.PI * k), lerp(back[1], z, k))
                    .rotX(since * 0.9);
            if (since == 8) {
                sound(f, "entity.generic.explode", x, z, 3f, 1.2f);
                burst(f, "EXPLOSION", x, 2, z, 6, 1.4f);
            }
        } else {
            f.bone(flying).hide();
        }
        for (int i = 0; i < 3; i++) {
            float u = act.kind.equals("mortar") && act.set && t >= act.go ? into(act, t) : -1;
            float launch = 0.9f + 0.25f * i, land = 1.6f + 0.5f * i;
            if (u < launch || u >= land) {
                f.bone(shells[i]).hide();
                continue;
            }
            float k = (u - launch) / (land - launch);
            float[] tail = local(x, z, yaw, 0, -1.8f * size);
            put(f, shells[i], lerp(tail[0], act.spots[i][0], k), lerp(2.6f, 0.4f, k) + 7 * sin(Math.PI * k),
                    lerp(tail[1], act.spots[i][1], k)).rotX(u * 6);
        }
    }
}
