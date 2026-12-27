package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * You wake up in your own bedroom. One thing in it is still dreaming: punch it and you wake again,
 * one layer up, with something else wrong. Morning keeps sweeping the room all the while.
 */
final class FalseAwakening extends Vigil {
    private static final String[] NAMES = {"clock", "candle", "window", "chair", "portrait"};
    private static final float PLACE = 6.5f;

    private Bone clock, hand, candle, flame, window, sun, moon, chair, portrait, gaze, floor;
    private int layers, period, wake;
    private int layer, broke = -1000, wrong;
    private final int[] seat = {0, 1, 2, 3, 4};
    private final int[] before = {0, 1, 2, 3, 4};
    private float turn;
    private final List<Actor> fooled = new ArrayList<>();

    @Override
    protected void make() {
        layers = count("layers") + (fear().worst() >= 3 ? 1 : 0);
        period = timed(stage.option("sweep-ticks"), 70);
        wake = timed(stage.option("wake-ticks"), 16);
        turn = roll(0, TAU);
        wrong = stage.random.nextInt(NAMES.length);
        shuffle();
        System.arraycopy(seat, 0, before, 0, seat.length);

        floor = bone();
        box(floor, "spruce_planks", 0, 0.02f, 0, 6, 0.04f, 8);
        box(floor, "red_wool", 0, 0.05f, 0, 3, 0.04f, 5);
        clock = bone();
        box(clock, "dark_oak_planks", 0, 1.0f, 0, 0.7f, 2.0f, 0.5f);
        wheel(clock, "smooth_quartz", 0, 2.6f, 0, 0.8f, 0.3f);
        for (int i = 0; i < 4; i++) {
            box(clock, "black_concrete", sin(PI / 2 * i) * 0.6f, 2.6f + cos(PI / 2 * i) * 0.6f, -0.18f, 0.1f, 0.14f, 0.05f);
        }
        hand = bone();
        box(hand, "black_concrete", 0, 0.3f, 0, 0.1f, 0.65f, 0.05f);
        candle = bone();
        box(candle, "bone_block", 0, 0, 0, 0.5f, 1.3f, 0.5f);
        box(candle, "gold_block", 0, -0.72f, 0, 0.8f, 0.14f, 0.8f);
        flame = bone();
        box(flame, "shroomlight", 0, 0.2f, 0, 0.3f, 0.4f, 0.3f);
        box(flame, "orange_stained_glass", 0, 0.5f, 0, 0.18f, 0.3f, 0.18f);
        window = bone();
        box(window, "stripped_oak_wood", 0, 3.4f, 0, 2.6f, 0.2f, 0.3f);
        box(window, "stripped_oak_wood", 0, 1.0f, 0, 2.8f, 0.24f, 0.45f);
        box(window, "stripped_oak_wood", -1.3f, 2.2f, 0, 0.2f, 2.4f, 0.3f);
        box(window, "stripped_oak_wood", 1.3f, 2.2f, 0, 0.2f, 2.4f, 0.3f);
        box(window, "stripped_oak_wood", 0, 2.2f, -0.05f, 0.1f, 2.4f, 0.1f);
        box(window, "red_wool", -1.55f, 2.3f, -0.1f, 0.35f, 2.6f, 0.2f);
        box(window, "red_wool", 1.55f, 2.3f, -0.1f, 0.35f, 2.6f, 0.2f);
        sun = bone();
        box(sun, "light_blue_stained_glass", 0, 0, 0.05f, 2.4f, 2.2f, 0.06f);
        wheel(sun, "ochre_froglight", 0.5f, 0.35f, -0.02f, 0.45f, 0.06f);
        moon = bone();
        box(moon, "black_concrete", 0, 0, 0.05f, 2.4f, 2.2f, 0.06f);
        wheel(moon, "pearlescent_froglight", -0.4f, 0.3f, -0.02f, 0.45f, 0.06f);
        wheel(moon, "black_concrete", -0.22f, 0.45f, -0.06f, 0.36f, 0.06f);
        chair = bone();
        box(chair, "oak_planks", 0, 0.9f, 0, 1.2f, 0.18f, 1.2f);
        box(chair, "oak_planks", 0, 1.7f, 0.52f, 1.2f, 1.5f, 0.16f);
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) box(chair, "stripped_oak_log", x * 0.5f, 0.45f, z * 0.5f, 0.16f, 0.9f, 0.16f);
        }
        portrait = bone();
        box(portrait, "gold_block", 0, 2.2f, 0, 1.9f, 2.3f, 0.16f);
        box(portrait, "brown_wool", 0, 2.2f, -0.06f, 1.5f, 1.9f, 0.1f);
        box(portrait, "smooth_quartz", 0, 2.35f, -0.13f, 0.8f, 0.95f, 0.06f);
        box(portrait, "black_wool", 0, 1.6f, -0.13f, 1.1f, 0.55f, 0.06f);
        box(portrait, "black_concrete", 0, 2.95f, -0.15f, 0.95f, 0.3f, 0.06f);
        box(portrait, "dark_oak_planks", 0, 0.5f, 0, 0.3f, 1.1f, 0.3f);
        gaze = bone();
        box(gaze, "black_concrete", -0.18f, 0, 0, 0.14f, 0.12f, 0.04f);
        box(gaze, "black_concrete", 0.18f, 0, 0, 0.14f, 0.12f, 0.04f);
    }

    private void shuffle() {
        for (int i = seat.length - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = seat[i];
            seat[i] = seat[j];
            seat[j] = swap;
        }
    }

    @Override
    protected int window() {
        return layers * 110 + 190;
    }

    @Override
    protected String task() {
        return "You're awake. Punch the one thing still dreaming";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private boolean waking(int t) {
        return t < broke + wake;
    }

    private float[] spot(int thing) {
        return polar(turn + TAU * seat[thing] / NAMES.length, PLACE);
    }

    @Override
    protected List<Hit> live(int t) {
        int first = stage.warn() + 16;
        if (t < first) return List.of();
        int round = (t - first) / period;
        int age = t - first - round * period;
        if (round % 2 == 0) {
            float side = round % 4 == 0 ? 1 : -1;
            float z = side * (10 - 0.3f * pace() * age);
            return Math.abs(z) > 10 || side * z < -10 ? List.of()
                    : List.of(new Hit.Lane(-11, z, 11, z, 0.5f, NECK, 2.4f));
        }
        float radius = 0.34f * pace() * age;
        return radius > 11 ? List.of() : List.of(new Hit.Ring(0, 0, radius, 0.5f, 0, ANKLE));
    }

    @Override
    protected void work(int t, Frame f) {
        for (Actor actor : fooled) {
            fear().frighten(f, actor);
            f.notice("You're still dreaming!", 0xFF3030);
        }
        fooled.clear();
        for (int i = 0; i < NAMES.length; i++) {
            if (layer >= layers || waking(t) || t < stage.warn()) break;
            float[] at = spot(i);
            f.target(NAMES[i], at[0], i == 3 && wrong == 3 ? 2.2f : 1.6f, at[1], 0.9f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (layer >= layers || waking(now)) return;
        if (!id.equals(NAMES[wrong])) {
            if (!fooled.contains(by)) fooled.add(by);
            return;
        }
        layer++;
        broke = now;
        System.arraycopy(seat, 0, before, 0, seat.length);
        shuffle();
        wrong = (wrong + 1 + stage.random.nextInt(NAMES.length - 1)) % NAMES.length;
    }

    @Override
    protected boolean done() {
        return layer >= layers;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
        f.notice("This time you really wake up", 0xFFF0A0);
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        float sunk = -4 * (1 - rise);
        put(f, floor, 0, sunk * 0.02f, 0);
        if (t - broke == 1) {
            f.sound("block.glass.break", 0, 2, 0, 3f, 0.6f);
            f.sound("entity.chicken.ambient", 0, 3, 0, 2f, 0.5f);
            f.particle("END_ROD", 0, 2, 0, 80, 3f);
            if (layer < layers) f.notice("You woke up... didn't you?", 0xFFF0A0);
        }
        float slide = smooth((t - broke) / (float) wake);
        boolean over = succeeded();
        for (int i = 0; i < NAMES.length; i++) {
            float from = turn + TAU * before[i] / NAMES.length;
            float to = turn + TAU * seat[i] / NAMES.length;
            float angle = from + wrap(to - from) * slide;
            float x = sin(angle) * PLACE;
            float z = cos(angle) * PLACE;
            boolean odd = !over && wrong == i && !waking(t);
            // Everything faces the middle of the room
            float face = angle;
            switch (i) {
                case 0 -> {
                    put(f, clock, x, sunk, z).rotY(face);
                    put(f, hand, x - sin(angle) * 0.22f, sunk + 2.6f, z - cos(angle) * 0.22f).rotY(face)
                            .rotZ(odd ? t * 0.45 : -t * 0.02);
                    if (t % 20 == 0) f.sound("block.note_block.hat", x, 2, z, 1f, 0.8f);
                }
                case 1 -> {
                    float high = sunk + (odd ? 2.5f : 1.0f);
                    put(f, candle, x, high, z).rotY(face);
                    Frame.State fire = put(f, flame, x, high + (odd ? -0.8f : 0.62f), z).rotY(face);
                    if (odd) fire.rotZ(PI);
                    if (t % 6 == 0) f.particle("SMALL_FLAME", x, high + (odd ? -1.2f : 1.1f), z, 2, 0.08f);
                }
                case 2 -> {
                    put(f, window, x, sunk, z).rotY(face);
                    put(f, sun, x, sunk + 2.2f, z).rotY(face);
                    put(f, moon, x, sunk + 2.2f, z).rotY(face);
                    hide(f, odd ? sun : moon);
                    if (odd && t % 10 == 0) f.particle("SOUL", x * 0.95f, 2, z * 0.95f, 2, 0.6f);
                }
                case 3 -> {
                    Frame.State seatState = put(f, chair, x, sunk + (odd ? 1.2f + sin(t * 0.1f) * 0.3f : 0), z)
                            .rotY(face);
                    if (odd) seatState.rotY(t * 0.06).rotZ(0.25);
                }
                default -> {
                    put(f, portrait, x, sunk, z).rotY(face);
                    float glance = odd ? sin(t * 0.18f) * 0.14f : 0;
                    put(f, gaze, x - sin(angle) * 0.2f + cos(angle) * glance, sunk + 2.45f,
                            z - cos(angle) * 0.2f - sin(angle) * glance).rotY(face);
                    if (odd && t % 6 == 0) {
                        f.dust(0xFF2020, x - sin(angle) * 0.35f + cos(angle) * glance, 2.45f,
                                z - cos(angle) * 0.35f - sin(angle) * glance, 3, 0.1f, 0.9f);
                    }
                }
            }
            if (odd && urgency() > 0.6f && t % 8 == 0) f.particle("END_ROD", x, 3.8f, z, 3, 0.2f);
        }
        if (over) return;
        List<Hit> bar = live(t);
        if (!bar.isEmpty() && playing(t)) {
            if (bar.get(0) instanceof Hit.Lane lane) {
                for (int i = 0; i < 22; i++) {
                    float x = -10.5f + i;
                    f.dust(0xFFE070, x, 1.85f, lane.z1(), 2, 0.2f, 1.6f);
                    if (i % 3 == 0) f.particle("END_ROD", x, 2.1f, lane.z1(), 1, 0.1f);
                }
                if (t % 8 == 0) f.sound("block.bell.use", 0, 2, lane.z1(), 2f, 1.4f);
            } else if (bar.get(0) instanceof Hit.Ring ring) {
                int dots = Math.min(70, Math.round(ring.radius() * 8) + 6);
                for (int i = 0; i < dots; i++) {
                    float a = TAU * i / dots;
                    f.dust(0xFFE070, sin(a) * ring.radius(), 0.25f, cos(a) * ring.radius(), 1, 0.05f, 1.4f);
                }
                if (t % 8 == 0) f.sound("block.note_block.bass", 0, 1, 0, 2f, 0.6f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (layer >= layers || waking(t) || t < stage.warn()) return Coach.NONE;
        float[] at = spot(wrong);
        return punch(me, at[0], at[1], NAMES[wrong], "Punch the thing that is wrong");
    }
}
