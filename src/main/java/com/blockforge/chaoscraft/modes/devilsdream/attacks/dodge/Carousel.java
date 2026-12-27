package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The carousel of the damned. Outer horses and inner goats turn opposite ways: the ones that gallop low
 * you hop, the ones that leap high you duck under.
 */
final class Carousel extends DreamScript {
    private static final float YARD = 7;
    private static final int GOATS = 3;

    private int count;
    private Bone[] horses;
    private final Bone[] goats = new Bone[GOATS];
    private Bone pole, canopy, deck;
    private boolean[] horseLow;
    private final boolean[] goatLow = new boolean[GOATS];
    private int first, end, way;
    private float turned;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + Math.round(stage.option("active-ticks"));
        way = stage.random.nextBoolean() ? 1 : -1;
        turned = roll(0, TAU);
        count = Math.round(stage.option("horses"));
        horses = new Bone[count];
        horseLow = new boolean[count];
        for (int i = 0; i < count; i++) horseLow[i] = i % 2 == 0 ? stage.random.nextFloat() < 0.8f : stage.random.nextFloat() < 0.3f;
        for (int i = 0; i < GOATS; i++) goatLow[i] = i == 0 || i == 1 && stage.random.nextBoolean();
        for (int i = 0; i < count; i++) horses[i] = beast(horseLow[i] ? "bone_block" : "crimson_stem",
                horseLow[i] ? "soul_sand" : "shroomlight", 4.4f, 7.2f, horseLow[i], false);
        for (int i = 0; i < GOATS; i++) goats[i] = beast(goatLow[i] ? "bone_block" : "warped_stem",
                goatLow[i] ? "soul_sand" : "shroomlight", 1.9f, 3.65f, goatLow[i], true);
        pole = bone();
        Dream.box(pole, "gold_block", 0, 2.6f, 0, 0.7f, 5.2f, 0.7f);
        for (int i = 0; i < 4; i++) {
            double a = PI / 2 * i;
            Dream.box(pole, "smooth_quartz", sin(a) * 1.0f, 1.6f, cos(a) * 1.0f, 0.18f, 3.2f, 0.18f);
            Dream.skull(pole, sin(a) * 1.0f, 3.5f, cos(a) * 1.0f, 0.6f);
        }
        canopy = bone();
        for (int i = 0; i < 16; i++) {
            double a = TAU * i / 16;
            String cloth = i % 2 == 0 ? "red_wool" : "black_wool";
            Dream.beam(canopy, cloth, sin(a) * 0.4f, 6.4f, cos(a) * 0.4f, sin(a) * 7.0f, 5.0f, cos(a) * 7.0f, 1.0f);
            Dream.box(canopy, "gold_block", sin(a) * 7.0f, 4.65f, cos(a) * 7.0f, 0.3f, 0.4f, 0.3f);
        }
        Dream.orb(canopy, "gold_block", 0, 6.8f, 0, 0.5f);
        deck = bone();
        Dream.ring(deck, "gilded_blackstone", YARD + 0.5f, 36, 0.5f, 0.16f, 0.08f);
        Dream.ring(deck, "polished_blackstone", 4.0f, 24, 0.14f, 0.06f, 0.05f);
        hold(Fence.circle(0, 0, YARD));
    }

    /** A mount spanning its ring along +z: hooves on the floor, or in mid leap at head height. */
    private Bone beast(String hide, String mane, float from, float to, boolean low, boolean goat) {
        Bone b = bone();
        float middle = (from + to) / 2;
        float half = (to - from) / 2;
        float y = low ? 0.34f : 1.95f;
        Dream.box(b, hide, 0, y, middle, 0.5f, 0.4f, half * 1.5f);
        Dream.box(b, hide, 0, y + 0.45f, middle + half * 0.8f, 0.36f, 0.8f, 0.4f);
        Dream.box(b, hide, 0, y + 0.95f, middle + half * 1.0f, 0.4f, 0.4f, 0.75f);
        Dream.box(b, "redstone_block", 0, y + 1.05f, middle + half * 1.15f, 0.44f, 0.1f, 0.1f);
        for (int k = 0; k < 4; k++) Dream.box(b, mane, 0, y + 0.3f + k * 0.2f, middle + half * (0.45f + 0.12f * k), 0.14f, 0.3f, 0.2f);
        Dream.box(b, mane, 0, y + 0.1f, from + 0.2f, 0.16f, 0.16f, 0.6f);
        for (int k = -1; k <= 1; k += 2) {
            // Legs stretch out flat, so the whole line of them is what hits
            Dream.box(b, hide, 0.14f * k, low ? 0.14f : 1.75f, middle + k * half * 0.85f, 0.2f, 0.22f, half * 0.5f);
            Dream.box(b, "netherite_block", 0.14f * k, low ? 0.14f : 1.72f, middle + k * half * 1.05f, 0.22f, 0.24f, 0.22f);
        }
        if (goat) {
            Dream.beam(b, "blackstone", -0.14f, y + 1.15f, middle + half * 0.95f, -0.3f, y + 1.6f, middle + half * 0.6f, 0.12f);
            Dream.beam(b, "blackstone", 0.14f, y + 1.15f, middle + half * 0.95f, 0.3f, y + 1.6f, middle + half * 0.6f, 0.12f);
        }
        Dream.box(b, "gold_block", 0, low ? 3.0f : 3.8f, middle, 0.12f, low ? 4.6f : 3.2f, 0.12f);
        return b;
    }

    @Override
    public int duration() {
        return end + 20;
    }

    private float horseAngle(int i, int t) {
        return turned + TAU * i / count + way * 0.05f * pace() * t;
    }

    private float goatAngle(int i, int t) {
        return turned + 0.5f + TAU * i / GOATS - way * 0.09f * pace() * t;
    }

    private float pace() {
        return Math.max(0.9f, Math.min(1.4f, stage.speed()));
    }

    private static Hit mount(float angle, float from, float to, boolean low) {
        return new Hit.Lane(sin(angle) * from, cos(angle) * from, sin(angle) * to, cos(angle) * to, 0.35f,
                low ? 0 : 1.65f, low ? 0.55f : 2.4f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(10);
        if (t >= end) return hits;
        hits.add(new Hit.Circle(0, 0, 1.7f, 0, 3));
        for (int i = 0; i < count; i++) hits.add(mount(horseAngle(i, t), 4.4f, 7.3f, horseLow[i]));
        for (int i = 0; i < GOATS; i++) hits.add(mount(goatAngle(i, t), 1.9f, 3.65f, goatLow[i]));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / (float) Math.max(12, first));
        float gone = t < end ? 0 : smooth((t - end) / 18f);
        float lift = 7 * (1 - rise) + 9 * gone;
        put(f, pole, 0, -6 * (1 - rise) - 6 * gone, 0).rotY(way * t * 0.05);
        put(f, canopy, 0, lift, 0).rotY(way * t * 0.048);
        put(f, deck, 0, -0.3f * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            put(f, horses[i], 0, lift + (horseLow[i] ? 0 : sin(t * 0.25 + i) * 0.05f), 0).rotY(horseAngle(i, t));
        }
        for (int i = 0; i < GOATS; i++) put(f, goats[i], 0, lift, 0).rotY(goatAngle(i, t));
        if (t >= first && t < end && t % 4 == 0) {
            float[] tune = {1.0f, 0.94f, 1.12f, 1.0f, 0.84f, 0.79f, 0.89f, 1.19f};
            f.sound("block.note_block.flute", 0, 4, 0, 2, tune[(t / 4) % tune.length]);
            float[] at = polar(horseAngle(0, t), 5.5f);
            f.particle("SOUL", at[0], 0.5f, at[1], 2, 0.3f);
        }
        if (t == 0) f.sound("block.bell.use", 0, 4, 0, 3, 1.2f);
        if (t == 4) f.notice("Hop the low mounts, duck the leaping ones", 0xE8B030);
        if (t == end) f.sound("entity.horse.death", 0, 3, 0, 3, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return steer(t, me, "Ride the gaps");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
