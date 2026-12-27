package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A colossal squirting duck sits inside a toy train set. Its jet goes everywhere at once, so the only
 * dry spot is behind the tall boxcar as it trundles round, backs up and trundles again. It also
 * skates bars of soap under the train at your ankles.
 */
public class ChooChooCover extends DodgeScript {
    private static final float DX = 0, DZ = 6;
    private static final float TRACK = 4.5f;
    private static final float STAND = 6.2f;

    private Bone duck, track, boxcar, engine, caboose, fence, inner;
    private Bone[] soaps;
    private int[] soapFrom;
    private float[] soapAngle;
    private int squirts, every, first, flips;
    private float omega, start;
    private final List<Integer> turns = new ArrayList<>();

    @Override
    protected void build() {
        squirts = Math.round(stage.option("squirts"));
        flips = Math.round(stage.option("reversals"));
        every = Math.max(28, Math.round(40 / stage.speed()));
        first = stage.warn() + 50;
        omega = Math.min(0.04f, 0.028f * stage.speed()) * (stage.random.nextBoolean() ? 1 : -1);
        // The boxcar starts near the player
        start = (float) Math.PI + (stage.random.nextBoolean() ? 1 : -1) * (0.5f + stage.random.nextFloat() * 0.5f);
        int length = first + squirts * every;
        for (int i = 0; i < flips; i++) {
            turns.add(first + (i + 1) * (length - first) / (flips + 1) + stage.random.nextInt(20) - 10);
        }
        soapFrom = new int[squirts];
        soapAngle = new float[squirts];
        for (int i = 0; i < squirts; i++) soapFrom[i] = -1000;

        duck = bone();
        FluffyShapes.duck(duck, 2.4f);
        track = bone();
        FluffyShapes.ring(track, "iron_block", 0, 0.08f, 0, TRACK - 0.45f, 48, 0.12f, 0.12f);
        FluffyShapes.ring(track, "iron_block", 0, 0.08f, 0, TRACK + 0.45f, 48, 0.12f, 0.12f);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            track.add(FluffyShapes.box("stripped_spruce_log", (float) Math.sin(a) * TRACK, 0.04f,
                    (float) Math.cos(a) * TRACK, 0.35f, 0.07f, 1.3f).rotY(a + Math.PI / 2));
        }
        boxcar = bone();
        FluffyShapes.add(boxcar, "red_concrete", 0, 1.8f, 0, 3.8f, 2.6f, 1.2f);
        FluffyShapes.add(boxcar, "yellow_concrete", 0, 3.25f, 0, 4.1f, 0.35f, 1.5f);
        FluffyShapes.add(boxcar, "black_concrete", 0, 0.45f, 0, 3.6f, 0.25f, 0.9f);
        for (int i = -1; i <= 1; i++) {
            FluffyShapes.add(boxcar, "light_blue_stained_glass", i * 1.2f, 2.3f, 0.62f, 0.7f, 0.7f, 0.06f);
            FluffyShapes.add(boxcar, "white_concrete", i * 1.2f, 1.2f, 0.62f, 0.8f, 0.18f, 0.06f);
        }
        wheels(boxcar, 1.3f);
        engine = bone();
        FluffyShapes.add(engine, "blue_concrete", 0.3f, 1.0f, 0, 1.6f, 0.9f, 1.0f);
        FluffyShapes.add(engine, "blue_concrete", -0.8f, 1.35f, 0, 0.8f, 1.6f, 1.1f);
        FluffyShapes.add(engine, "black_concrete", 0.75f, 1.75f, 0, 0.35f, 0.65f, 0.35f);
        FluffyShapes.add(engine, "gold_block", 1.15f, 1.0f, 0, 0.15f, 0.5f, 0.5f);
        wheels(engine, 0.7f);
        caboose = bone();
        FluffyShapes.add(caboose, "lime_concrete", 0, 0.9f, 0, 1.8f, 0.5f, 1.0f);
        FluffyShapes.ball(caboose, "pink_wool", -0.3f, 1.4f, 0, 0.5f);
        FluffyShapes.ball(caboose, "cyan_wool", 0.4f, 1.35f, 0, 0.45f);
        wheels(caboose, 0.6f);
        soaps = new Bone[3];
        String[] colours = {"pink_concrete", "light_blue_concrete", "lime_concrete"};
        for (int i = 0; i < soaps.length; i++) {
            soaps[i] = bone();
            FluffyShapes.add(soaps[i], colours[i], 0, 0.28f, 0, 1.1f, 0.45f, 0.75f);
            FluffyShapes.add(soaps[i], "white_concrete", 0, 0.52f, 0, 0.55f, 0.05f, 0.35f);
            FluffyShapes.ball(soaps[i], "white_stained_glass", 0.35f, 0.5f, -0.5f, 0.2f);
            FluffyShapes.ball(soaps[i], "white_stained_glass", -0.4f, 0.4f, -0.75f, 0.15f);
        }
        fence = bone();
        FluffyShapes.candyFence(fence, 8.4f);
        inner = bone();
        FluffyShapes.candyFence(inner, 5.2f);
    }

    private static void wheels(Bone b, float at) {
        for (int i = -1; i <= 1; i += 2) {
            for (int j = -1; j <= 1; j += 2) {
                b.add(FluffyShapes.box("gray_concrete", i * at, 0.3f, j * 0.55f, 0.5f, 0.5f, 0.18f).rotZ(0.78));
            }
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(DX, DZ, 5.4f, 8.4f);
    }

    @Override
    public int duration() {
        return first + (squirts - 1) * every + 30;
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == boxcar;
    }

    /** Where the boxcar is round the track at a tick. */
    private float angle(int t) {
        float a = start;
        int direction = 1;
        int last = stage.warn();
        for (int turn : turns) {
            if (t <= turn) break;
            a += direction * omega * Math.max(0, turn - last);
            last = turn;
            direction = -direction;
        }
        return a + direction * omega * Math.max(0, t - last);
    }

    private int current(int t) {
        for (int i = 0; i < squirts; i++) if (t <= first + i * every + 3) return i;
        return squirts;
    }

    private float soapRadius(int t, int i) {
        return 1.6f + (t - soapFrom[i]) * 0.3f;
    }

    @Override
    protected void frame(int t, Frame f) {
        int shot = current(t);
        int left = shot < squirts ? first + shot * every - t : 100;
        // A soap bar is skated at somebody between two squirts
        if (shot > 0 && shot < squirts && left == every - 4) {
            Actor prey = stage.actors.get(shot % stage.actors.size());
            soapFrom[shot] = t + 6;
            soapAngle[shot] = (float) Math.atan2(prey.pos.x - DX, prey.pos.z - DZ);
        }

        float rise = smooth(t / 16f);
        float a = angle(t);
        float spin = left <= 0 ? -left * 1.6f : 0;
        Frame.State bird = f.bone(duck).at(DX, -5 * (1 - rise), DZ);
        float look = (float) Math.atan2(stage.target.pos.x - DX, stage.target.pos.z - DZ);
        bird.rotY(look + spin);
        if (left < 14 && left > 0) bird.rotX(-0.2f * (1 - left / 14f));
        f.bone(track).at(DX, -0.3f * (1 - rise), DZ);
        ride(f, boxcar, a, -4 * (1 - rise));
        ride(f, engine, a + 0.68f, -4 * (1 - rise));
        ride(f, caboose, a - 0.68f, -4 * (1 - rise));

        if (left <= 0 && shot < squirts) {
            f.hit(new Hit.Gaze(new Vector3f(DX, 2.6f, DZ), DX, DZ, 10));
        }
        if (shot < squirts) {
            if (left == 24 || left == 16 || left == 8) {
                f.sound("block.note_block.bit", DX, 3, DZ, 3f, 1.8f - left / 30f);
                f.particle("BUBBLE_POP", DX, 4, DZ, 20, 1.2f);
            }
            if (left == 10) f.sound("entity.puffer_fish.blow_up", DX, 3, DZ, 3f, 0.6f);
            if (left == 0) {
                f.sound("entity.puffer_fish.blow_out", DX, 3, DZ, 3f, 0.6f);
                f.sound("entity.generic.splash", DX, 1, DZ, 3f, 1f);
                for (int i = 0; i < 40; i++) {
                    double b = i * Math.PI / 20;
                    for (float r = 3; r <= 8; r += 2.5f) {
                        float x = DX + (float) Math.sin(b) * r, z = DZ + (float) Math.cos(b) * r;
                        // Nothing lands in the train's shadow
                        double off = Math.abs(Math.atan2(Math.sin(b - a), Math.cos(b - a)));
                        if (r < TRACK || off > 0.4) f.particle("SPLASH", x, 1.2f, z, 6, 0.4f);
                    }
                }
            }
        }
        if (turns.contains(t)) {
            f.sound("block.bell.use", DX + sin(a) * TRACK, 2, DZ + cos(a) * TRACK, 3f, 1.4f);
            f.notice("The train is backing up!", 0xFF5555);
        }
        if (t > stage.warn() && t % 9 == 0) {
            f.sound("block.piston.extend", DX + sin(a) * TRACK, 1, DZ + cos(a) * TRACK, 1f, 1.8f);
            f.particle("WHITE_SMOKE", DX + sin(a + 0.82f) * TRACK, 2.4f, DZ + cos(a + 0.82f) * TRACK, 3, 0.2f);
        }
        if (t == stage.warn()) f.notice("Keep the tall car between you and the duck", 0xFFEE55);

        int used = 0;
        for (int i = 0; i < squirts; i++) {
            int age = t - soapFrom[i];
            if (age < -6 || age > 30) continue;
            float b = soapAngle[i];
            float r = age < 0 ? 1.6f : soapRadius(t, i);
            float x = DX + sin(b) * r, z = DZ + cos(b) * r;
            Frame.State soap = f.bone(soaps[used % soaps.length]).at(x, 0, z).rotY(b);
            used++;
            if (age < 0) {
                soap.at(x + sin(t * 2.4) * 0.1f, 0, z);
                if (age == -6) {
                    f.sound("block.slime_block.place", x, 0, z, 3f, 1.6f);
                    f.warn(new Hit.Lane(DX + sin(b) * 2, DZ + cos(b) * 2, DX + sin(b) * 9, DZ + cos(b) * 9, 1.2f, 0, 0.6f),
                            0x66DDFF);
                }
            } else {
                soap.danger();
                f.hit(new Hit.Circle(x, z, 0.55f, 0, 0.55f));
                if (age == 0) f.sound("block.slime_block.fall", x, 0, z, 3f, 1.4f);
            }
        }
        for (int i = used; i < soaps.length; i++) f.bone(soaps[i]).hide();
        f.bone(fence).at(DX, -1.4f * (1 - rise), DZ);
        f.bone(inner).at(DX, -1.4f * (1 - rise), DZ);
    }

    private void ride(Frame f, Bone car, float a, float y) {
        f.bone(car).at(DX + sin(a) * TRACK, y, DZ + cos(a) * TRACK).rotY(a);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float mine = (float) Math.atan2(me.pos.x - DX, me.pos.z - DZ);
        int shot = current(t);
        // Head for where the boxcar will be shortly, round the ring rather than across it
        int ahead = shot < squirts ? Math.max(0, Math.min(8, first + shot * every - t)) : 0;
        float goal = angle(t + ahead);
        float diff = (float) Math.atan2(Math.sin(goal - mine), Math.cos(goal - mine));
        float next = mine + Math.max(-0.35f, Math.min(0.35f, diff));
        float x = DX + sin(next) * STAND, z = DZ + cos(next) * STAND;
        Coach go = Math.abs(diff) > 0.3f ? Coach.run(x, z, "Behind the train!") : Coach.go(x, z, "Behind the train!");
        // Hop a soap bar that would meet you in the next few ticks of the walk
        float dx = x - me.pos.x, dz = z - me.pos.z, far = (float) Math.hypot(dx, dz);
        float walk = far < 0.01f ? 0 : Math.abs(omega) * STAND / far;
        for (int i = 0; i < squirts; i++) {
            for (int k = 0; k <= 2; k++) {
                if (t + k < soapFrom[i] || t + k - soapFrom[i] > 30) continue;
                float out = soapRadius(t + k, i);
                if (Math.hypot(me.pos.x + dx * walk * k - DX - sin(soapAngle[i]) * out,
                        me.pos.z + dz * walk * k - DZ - cos(soapAngle[i]) * out) < 1) return go.andJump();
            }
        }
        return go;
    }
}
