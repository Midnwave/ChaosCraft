package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Biscuit the Bandit. A dustbin lid that flies and bounces round the yard, a loot sack slammed down with
 * sweets flying after it, and an ear cupped for the smallest sound. Then he hides behind one of five
 * cardboard copies: the wind tips the empty ones, so punch the one that stands firm.
 */
public class BanditRaccoon extends PetBoss {
    private static final int BOUNCES = 3, COPIES = 5, SWEETS = 5;
    private static final float LID_SPEED = 16, LID_RUN = 22, WALL = 10;

    private Bone disc, slam;
    private Bone[] path, drops, falling, copies, blots, goodies;

    private Tasks.WeakPoints found;
    private Vector3f[] stands;
    private final boolean[] down = new boolean[COPIES];
    private int real;
    private boolean caught;
    private Actor fooled;
    private float nextSweet;
    private final List<float[]> lobbed = new ArrayList<>();

    @Override
    public String model() {
        return "cc_fl_raccoon";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("lid", 1.0f, 2.8f), new Move("sack", 1.2f, 2.6f), new Move("listen", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 13;
    }

    @Override
    protected String task() {
        return "He's hiding! The wind tips the empty copies: punch the firm one";
    }

    @Override
    protected String stepSound() {
        return "entity.fox.sniff";
    }

    @Override
    protected void blocks() {
        disc = prop();
        FluffyShapes.disc(disc, "light_gray_concrete", 0, 0, 0, 0.8f, 0.2f);
        FluffyShapes.disc(disc, "gray_concrete", 0, 0.1f, 0, 0.45f, 0.1f);
        FluffyShapes.add(disc, "gold_block", 0, 0.22f, 0, 0.5f, 0.14f, 0.14f);
        path = new Bone[BOUNCES];
        for (int i = 0; i < BOUNCES; i++) path[i] = stripBone("orange_stained_glass");
        slam = discBone("brown_stained_glass");
        drops = new Bone[SWEETS];
        falling = new Bone[SWEETS];
        String[] sweets = {"pink_concrete", "lime_concrete", "yellow_concrete", "light_blue_concrete", "purple_concrete"};
        for (int i = 0; i < SWEETS; i++) {
            drops[i] = discBone("magenta_stained_glass");
            falling[i] = prop();
            FluffyShapes.add(falling[i], sweets[i], 0, 0, 0, 0.7f, 0.5f, 0.5f);
            FluffyShapes.add(falling[i], "white_wool", -0.5f, 0, 0, 0.3f, 0.36f, 0.36f);
            FluffyShapes.add(falling[i], "white_wool", 0.5f, 0, 0, 0.3f, 0.36f, 0.36f);
        }
        copies = new Bone[COPIES];
        for (int i = 0; i < COPIES; i++) {
            copies[i] = prop();
            cutout(copies[i]);
        }
        blots = new Bone[4];
        goodies = new Bone[4];
        for (int i = 0; i < blots.length; i++) {
            blots[i] = discBone("pink_stained_glass");
            goodies[i] = prop();
            FluffyShapes.ball(goodies[i], "pink_concrete", 0, 0.4f, 0, 0.5f);
            FluffyShapes.add(goodies[i], "white_concrete", 0, 0.4f, 0, 0.8f, 0.2f, 0.2f);
        }
    }

    /** A flat cardboard raccoon on a stick, facing +z. */
    private static void cutout(Bone b) {
        FluffyShapes.add(b, "spruce_planks", 0, 0.2f, 0, 1.3f, 0.3f, 0.6f);
        FluffyShapes.add(b, "light_gray_concrete", 0, 1.1f, 0, 1.3f, 1.5f, 0.22f);
        FluffyShapes.add(b, "white_concrete", 0, 1.0f, 0.04f, 0.8f, 1.0f, 0.22f);
        FluffyShapes.add(b, "light_gray_concrete", 0, 2.4f, 0, 1.7f, 1.1f, 0.24f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(b, "black_concrete", side * 0.4f, 2.5f, 0.05f, 0.7f, 0.42f, 0.24f);
            FluffyShapes.add(b, "yellow_concrete", side * 0.36f, 2.5f, 0.12f, 0.22f, 0.22f, 0.14f);
            FluffyShapes.add(b, "gray_concrete", side * 0.62f, 3.12f, 0, 0.42f, 0.46f, 0.2f);
        }
        FluffyShapes.add(b, "white_concrete", 0, 2.08f, 0.08f, 0.7f, 0.42f, 0.24f);
        FluffyShapes.add(b, "black_concrete", 0, 2.2f, 0.18f, 0.26f, 0.2f, 0.12f);
        for (int i = 0; i < 4; i++) {
            FluffyShapes.add(b, i % 2 == 0 ? "black_concrete" : "light_gray_concrete", 0.95f, 0.5f + i * 0.38f,
                    -0.04f, 0.46f, 0.38f, 0.2f);
        }
    }

    @Override
    protected void aim(Act act) {
        switch (act.kind) {
            case "lid" -> bounce(act);
            case "sack" -> {
                float far = Math.max(2.5f, Math.min(5, flat(act.origin, act.aim)));
                Vector3f at = ahead(act.origin, act.yaw, far);
                act.v[0] = at.x;
                act.v[1] = at.z;
                float turn = stage.random.nextFloat() * 2 * PI;
                for (int i = 0; i < SWEETS; i++) {
                    Vector3f sweet = within(ahead(at, turn + 2 * PI * i / SWEETS, 3.6f), YARD - 0.8f);
                    act.v[2 + i * 2] = sweet.x;
                    act.v[3 + i * 2] = sweet.z;
                }
            }
            default -> {}
        }
    }

    /** The lid's way: straight through you to the wall, then off it twice. */
    private void bounce(Act act) {
        Vector3f from = ahead(act.origin, act.yaw, 0.8f);
        float wall = Math.max(WALL, (float) Math.hypot(act.aim.x, act.aim.z) + 0.6f);
        float dx = sin(act.yaw), dz = cos(act.yaw);
        float x = from.x, z = from.z;
        act.v[0] = x;
        act.v[1] = z;
        for (int i = 1; i <= BOUNCES; i++) {
            float b = x * dx + z * dz, c = x * x + z * z - wall * wall;
            float reach = -b + (float) Math.sqrt(Math.max(0, b * b - c));
            x += dx * reach;
            z += dz * reach;
            act.v[i * 2] = x;
            act.v[i * 2 + 1] = z;
            float nx = x / wall, nz = z / wall, into = dx * nx + dz * nz;
            dx -= 2 * into * nx;
            dz -= 2 * into * nz;
            // Off a little skew, so it never runs back down its own line
            float cos = cos(0.35f), sin = sin(0.35f);
            float turned = dx * cos - dz * sin;
            dz = dx * sin + dz * cos;
            dx = turned;
        }
    }

    /** Where the lid is after running so many blocks. */
    private static Vector3f along(Act act, float run) {
        float left = Math.max(0, run);
        for (int i = 0; i < BOUNCES; i++) {
            float ax = act.v[i * 2], az = act.v[i * 2 + 1], bx = act.v[i * 2 + 2], bz = act.v[i * 2 + 3];
            float length = (float) Math.hypot(bx - ax, bz - az);
            if (left <= length || i == BOUNCES - 1) {
                float k = length < 0.001f ? 0 : clamp01(left / length);
                return new Vector3f(lerp(ax, bx, k), 0, lerp(az, bz, k));
            }
            left -= length;
        }
        return new Vector3f();
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "lid" -> {
                float run = LID_SPEED * (u - 1.0f);
                if (run >= -1e-3f && run <= LID_RUN) {
                    Vector3f a = along(act, run - LID_SPEED * speed / 20), b = along(act, run);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 1.4f, 0, 2.2f));
                }
            }
            case "sack" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(new Hit.Circle(act.v[0], act.v[1], 2.4f, 0, 2.4f));
                if (during(act, t, 2.1f, 2.3f)) {
                    for (int i = 0; i < SWEETS; i++) {
                        hits.add(new Hit.Circle(act.v[2 + i * 2], act.v[3 + i * 2], 1.1f, 0, 2.4f));
                    }
                }
            }
            case "listen" -> {
                if (during(act, t, 1.2f, 2.6f)) hits.add(new Hit.Motion(act.origin.x, act.origin.z, 30));
            }
            case "job" -> {
                for (float[] sweet : lobbed) {
                    if (t >= sweet[0] && t < sweet[0] + 4) {
                        hits.add(new Hit.Circle(sweet[1], sweet[2], 1.5f, 0, 2.4f));
                    }
                }
            }
            default -> {}
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "lid" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.fox.ambient", pos.x, 2, pos.z, 3f, 0.8f);
                if (moment(act, t, 1.0f)) f.sound("item.shield.block", pos.x, 1, pos.z, 4f, 1.4f);
                float run = LID_SPEED * (u - 1.0f);
                if (run >= 0 && run <= LID_RUN) {
                    Vector3f at = along(act, run);
                    f.particle("CRIT", at.x, 1.0f, at.z, 6, 0.3f);
                    if (t % 6 == 0) f.sound("block.copper.hit", at.x, 0, at.z, 3f, 1.6f);
                }
            }
            case "sack" -> {
                if (moment(act, t, 0.4f)) f.sound("item.bundle.insert", pos.x, 2, pos.z, 4f, 0.6f);
                if (moment(act, t, 1.2f)) {
                    f.sound("block.wool.fall", act.v[0], 0, act.v[1], 5f, 0.5f);
                    f.particle("POOF", act.v[0], 0.4f, act.v[1], 30, 1.8f);
                }
                if (moment(act, t, 2.1f)) {
                    f.sound("item.bundle.drop_contents", act.v[0], 1, act.v[1], 4f, 1.2f);
                    FluffyShapes.confetti(f, act.v[0], 0.6f, act.v[1], 3, 10);
                }
            }
            case "listen" -> {
                if (moment(act, t, 0.3f)) {
                    f.notice("Shh... he's listening. Don't move!", 0xFFD040);
                    f.sound("entity.fox.sleep", pos.x, 2, pos.z, 4f, 1.4f);
                }
                if (during(act, t, 1.2f, 2.6f) && t % 4 == 0) f.particle("NOTE", pos.x, 4.2f, pos.z, 2, 0.6f);
            }
            default -> {}
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        stands = around(COPIES, 7);
        real = stage.random.nextInt(COPIES);
        found = new Tasks.WeakPoints();
        for (int i = 0; i < COPIES; i++) {
            down[i] = false;
            found.add("copy" + i, stands[i].x, 1.4f, stands[i].z, 0.9f, 1);
        }
        caught = false;
        fooled = null;
        nextSweet = 2.6f;
        lobbed.clear();
        animate("vanish", act.go);
    }

    private static boolean gusting(float u) {
        return u >= 2.2f && (u - 2.2f) % 1.4f < 0.6f;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (moment(act, t, 0.9f)) {
            f.sound("entity.fox.screech", pos.x, 2, pos.z, 3f, 1.2f);
            f.particle("LARGE_SMOKE", pos.x, 1.5f, pos.z, 30, 1.2f);
        }
        if (u >= 1.3f) {
            // Behind his copy, out of reach until he is found
            pos.set(stands[real]);
            height = -30;
            if (moment(act, t, 1.3f)) {
                for (Vector3f at : stands) f.particle("POOF", at.x, 1.5f, at.z, 20, 0.8f);
            }
            found.declare(f);
        }
        if (gusting(u)) {
            if (moment(act, t, 2.2f) || (t - act.go) % ticks(1.4f) == 0) {
                f.sound("item.elytra.flying", 0, 2, 0, 0.5f, 1.8f);
            }
            for (int i = 0; i < COPIES; i++) {
                if (t % 3 == 0 && !down[i]) f.particle("CLOUD", stands[i].x, 2.2f, stands[i].z, 3, 1);
            }
        }
        if (fooled != null) {
            f.affect("hiccups", 1, fooled.pos.x, fooled.pos.z, 0.5f);
            f.sound("entity.villager.no", fooled.pos.x, 2, fooled.pos.z, 3f, 1.4f);
            f.notice("Just cardboard! Watch the wind", 0xFF6060);
            fooled = null;
        }
        if (u >= nextSweet) {
            Vector3f at = within(new Vector3f(stage.target.pos.x, 0, stage.target.pos.z), YARD - 1);
            lobbed.add(new float[]{t + ticks(1.4f), at.x, at.z});
            nextSweet += 2.2f;
            replan();
        }
        for (float[] sweet : lobbed) {
            if (t == (int) sweet[0]) {
                f.sound("item.bundle.drop_contents", sweet[1], 0, sweet[2], 3f, 1.4f);
                FluffyShapes.confetti(f, sweet[1], 0.5f, sweet[2], 1.2f, 8);
            }
        }
    }

    @Override
    protected boolean done() {
        if (!caught) return false;
        stage.actors.forEach(stage::release);
        return true;
    }

    @Override
    protected void struck(String id, Actor by) {
        if (caught || !found.strike(id, now)) return;
        int i = id.charAt(id.length() - 1) - '0';
        if (i == real) {
            caught = true;
            pos.set(stands[real]);
        } else {
            down[i] = true;
            fooled = by;
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        // Nothing to tell them apart until the wind has blown once
        if (seconds(act, t) < 2.4f) return Coach.NONE;
        return found.coach(me, "copy" + real, "Punch the one the wind can't tip!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (!act.set || t < act.commit) return;
        switch (act.kind) {
            case "lid" -> {
                float run = LID_SPEED * (u - 1.0f);
                float done = 0;
                for (int i = 0; i < BOUNCES; i++) {
                    Vector3f a = new Vector3f(act.v[i * 2], 0, act.v[i * 2 + 1]);
                    Vector3f b = new Vector3f(act.v[i * 2 + 2], 0, act.v[i * 2 + 3]);
                    float length = flat(a, b);
                    float shown = Math.min(length, LID_RUN - done);
                    if (shown > 0.1f && run < done + length) strip(f, path[i], a, heading(a, b), 0, shown, 0.9f);
                    done += length;
                }
                if (run >= 0 && run <= LID_RUN) {
                    Vector3f at = along(act, run);
                    put(f, disc).at(at.x, 1.0f, at.z).rotY(u * 18);
                }
            }
            case "sack" -> {
                if (u < 1.4f) disc(f, slam, act.v[0], act.v[1], 2.4f);
                if (u >= 1.2f && u < 2.3f) {
                    float k = clamp01((u - 1.2f) / 0.9f);
                    for (int i = 0; i < SWEETS; i++) {
                        float x = act.v[2 + i * 2], z = act.v[3 + i * 2];
                        disc(f, drops[i], x, z, 1.1f);
                        put(f, falling[i]).at(lerp(act.v[0], x, k), 0.3f + sin(PI * k) * 4, lerp(act.v[1], z, k))
                                .rotY(u * 6 + i);
                    }
                }
            }
            case "job" -> {
                if (t < act.go || stands == null || u < 1.3f) return;
                if (finished(act) || t >= failAt(act)) return;
                for (int i = 0; i < COPIES; i++) {
                    Frame.State state = put(f, copies[i]).at(stands[i].x, 0, stands[i].z)
                            .rotY(Math.atan2(-stands[i].x, -stands[i].z));
                    if (down[i]) state.rotX(-1.4);
                    else if (i != real && gusting(u)) state.rotZ(sin(t * 0.9f + i * 2) * 0.45f);
                }
                for (int i = lobbed.size() - 1, n = 0; i >= 0 && n < blots.length; i--) {
                    float[] sweet = lobbed.get(i);
                    if (t >= sweet[0] + 4) continue;
                    float left = Math.max(0, (sweet[0] - t) / (float) ticks(1.4f));
                    disc(f, blots[n], sweet[1], sweet[2], 1.5f);
                    put(f, goodies[n]).at(sweet[1], 9 * left, sweet[2]).rotY(t * 0.3f);
                    n++;
                }
            }
            default -> {}
        }
    }
}
