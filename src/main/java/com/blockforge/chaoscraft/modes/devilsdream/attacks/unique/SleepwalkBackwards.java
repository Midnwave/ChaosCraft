package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * You walked in your sleep. Watch where your sleeping self put its feet, then walk the same prints
 * back to bed, the last one first. The toes show which way it went.
 */
final class SleepwalkBackwards extends Vigil {
    private static final int DWELL = 14;
    private static final float REACH = 0.85f;

    private Bone[] dull, lit;
    private Bone ghost, hand, bed;
    private float[][] spot;
    private int steps, each, show, grab, next, beats;
    private final Map<UUID, int[]> standing = new HashMap<>();
    private float[] grabbed;
    private int grabTick = -100;

    @Override
    protected void make() {
        steps = Math.min(10, count("steps") + (fear().worst() >= 3 ? 1 : 0));
        each = timed(12, 8);
        show = stage.warn() + steps * each + 14;
        grab = timed(stage.option("grab-ticks"), 32);
        next = steps - 1;
        spot = path(steps);
        dull = bones(steps);
        lit = bones(steps);
        for (int i = 0; i < steps; i++) {
            print(dull[i], "white_concrete");
            print(lit[i], "gold_block");
        }
        ghost = bone();
        Decor.person(ghost, "white_stained_glass", "light_blue_stained_glass", "white_stained_glass", 1.05f);
        box(ghost, "light_blue_wool", 0, 2.3f, 0, 0.5f, 0.3f, 0.5f);
        box(ghost, "white_wool", 0.2f, 2.5f, 0.1f, 0.22f, 0.22f, 0.22f);
        hand = bone();
        box(hand, "black_concrete", 0, 0.5f, 0, 0.55f, 1.0f, 0.55f);
        box(hand, "black_concrete", 0, 1.1f, 0, 0.9f, 0.3f, 0.7f);
        for (int i = -1; i <= 1; i++) box(hand, "gray_concrete", i * 0.32f, 1.5f, 0.1f, 0.2f, 0.6f, 0.2f);
        bed = bone();
        Decor.bed(bed, "dark_oak_planks", "blue_wool", 1.7f, 3f);
    }

    private static void print(Bone b, String block) {
        box(b, block, 0, 0.03f, -0.12f, 0.5f, 0.06f, 0.75f);
        for (int i = -1; i <= 1; i++) box(b, block, i * 0.2f, 0.03f, 0.45f - Math.abs(i) * 0.07f, 0.15f, 0.06f, 0.2f);
    }

    /** A wandering row of footprints, well apart, the last of them away from the middle. */
    private float[][] path(int n) {
        for (int attempt = 0; attempt < 300; attempt++) {
            float[][] made = new float[n][];
            float start = roll(0, TAU);
            float x = sin(start) * 5.5f;
            float z = cos(start) * 5.5f;
            float heading = start + (stage.random.nextBoolean() ? PI : -PI) / 2;
            made[0] = new float[]{x, z};
            int laid = 1;
            while (laid < n) {
                boolean placed = false;
                for (int k = 0; k < 24 && !placed; k++) {
                    float turned = heading + roll(-1.7f, 1.7f);
                    float nx = x + sin(turned) * 2.7f;
                    float nz = z + cos(turned) * 2.7f;
                    double far = Math.hypot(nx, nz);
                    if (far > 9 || far < 2.2 || !clear(made, laid, nx, nz)) continue;
                    x = nx;
                    z = nz;
                    heading = turned;
                    made[laid++] = new float[]{x, z};
                    placed = true;
                }
                if (!placed) break;
            }
            if (laid == n && Math.hypot(x, z) >= 4) return made;
        }
        float[][] round = new float[n][];
        for (int i = 0; i < n; i++) round[i] = polar(TAU * i / (n + 1), 6.5f);
        return round;
    }

    private static boolean clear(float[][] made, int laid, float x, float z) {
        for (int i = 0; i < laid; i++) {
            if (Math.hypot(x - made[i][0], z - made[i][1]) < 2.1) return false;
        }
        return true;
    }

    private float heading(int i) {
        int a = Math.min(i, steps - 2);
        return (float) Math.atan2(spot[a + 1][0] - spot[a][0], spot[a + 1][1] - spot[a][1]);
    }

    @Override
    protected int window() {
        return steps * 12 + 14 + steps * 44 + 150;
    }

    @Override
    protected String task() {
        return "Watch your steps, then walk them back: last one first";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private int under(Actor actor) {
        if (actor.air > 0.2f) return -1;
        for (int i = 0; i < steps; i++) {
            if (Math.hypot(actor.pos.x - spot[i][0], actor.pos.z - spot[i][1]) <= REACH) return i;
        }
        return -1;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= show) {
            for (Actor actor : stage.actors) {
                int print = under(actor);
                if (print >= 0 && print == next) {
                    next--;
                    f.sound("block.note_block.chime", spot[print][0], 0.5f, spot[print][1], 3f, 1.8f - next * 0.1f);
                    f.particle("END_ROD", spot[print][0], 0.5f, spot[print][1], 14, 0.3f);
                }
                int[] held = standing.computeIfAbsent(actor.id, k -> new int[]{-1, 0});
                if (print < 0 || print >= next) {
                    held[0] = -1;
                    continue;
                }
                if (held[0] != print) {
                    held[0] = print;
                    held[1] = 0;
                }
                if (++held[1] == DWELL && next < steps - 1) {
                    next++;
                    fear().frighten(f, actor);
                    f.notice("Wrong footprint: one step lost", 0xFF3030);
                    f.sound("block.note_block.didgeridoo", actor.pos.x, 1, actor.pos.z, 3f, 0.5f);
                }
            }
        }
        int lands = t + lead();
        if (lands >= show + 10 && (lands - show - 10) % grab == 0 && lands + 8 < deadline()) {
            if (beats++ % 2 == 0) {
                for (Actor actor : stage.actors) {
                    threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.3f * big(), 0, 2.6f), lands, 5);
                    if (actor == stage.target) {
                        grabbed = new float[]{actor.pos.x, actor.pos.z};
                        grabTick = lands;
                    }
                }
            } else {
                Waves.send(threats, 0, 0, lands, 13);
            }
        }
    }

    @Override
    protected boolean done() {
        return next < 0;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        for (int i = 0; i < steps; i++) {
            boolean laid = t >= stage.warn() + i * each;
            boolean got = i > next;
            float turn = heading(i);
            Frame.State plain = put(f, dull[i], spot[i][0], 0, spot[i][1]).rotY(turn);
            Frame.State gold = put(f, lit[i], spot[i][0], 0, spot[i][1]).rotY(turn);
            if (!laid || got) plain.hide();
            if (!got) gold.hide();
        }
        // The bed it got up from sits just behind the first print
        float back = heading(0);
        put(f, bed, spot[0][0] - sin(back) * 2.4f, -1.4f * (1 - smooth(t / 20f)), spot[0][1] - cos(back) * 2.4f)
                .rotY(back + PI);
        if (t < show - 6) {
            float walked = Math.max(0, (t - stage.warn()) / (float) each);
            int from = Math.min(steps - 1, (int) walked);
            int to = Math.min(steps - 1, from + 1);
            float part = Math.min(1, walked - from);
            float x = lerp(spot[from][0], spot[to][0], part);
            float z = lerp(spot[from][1], spot[to][1], part);
            put(f, ghost, x, Math.abs(sin(walked * PI)) * 0.12f, z).rotY(heading(from) + PI);
            if (t >= stage.warn() && (t - stage.warn()) % each == 0) {
                f.sound("block.wool.step", x, 0.2f, z, 3f, 0.7f);
            }
        } else {
            hide(f, ghost);
        }
        if (t == show) {
            f.notice("Now walk it back", 0xFFD84A);
            f.sound("block.bell.use", 0, 2, 0, 3f, 0.7f);
        }
        int since = t - grabTick;
        if (grabbed == null || succeeded() || since < -6 || since > 10) {
            hide(f, hand);
        } else {
            put(f, hand, grabbed[0], since < 0 ? since * 0.28f : 0, grabbed[1]);
            if (since == 0) f.sound("entity.evoker_fangs.attack", grabbed[0], 0, grabbed[1], 3f, 0.6f);
        }
        if (!playing(t)) return;
        Waves.draw(f, threats.at(t), 0x8090FF);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (next < 0) return Coach.NONE;
        if (t < show) return Coach.go(spot[steps - 1][0], spot[steps - 1][1], "Watch where it walks");
        return Coach.run(spot[next][0], spot[next][1], "Walk back over your prints, last first");
    }
}
