package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A gramophone the height of a house plays for you. While it plays you must dance (never stand still)
 * and hop the bass notes that roll out of its horn; when the needle lifts, you must not move at all.
 */
final class Phonograph extends DreamScript {
    private static final float HORN_Z = 11.5f;
    private static final float YARD = 8;

    private Bone cabinet, record, horn, needle;
    private final Bone[] notes = new Bone[6];
    private Bone[][] waves;
    private int verses, first;
    private int[] startAt, stopAt;
    private final List<Integer> beats = new ArrayList<>();

    @Override
    protected void build() {
        verses = Math.round(stage.option("verses"));
        first = stage.warn();
        startAt = new int[verses];
        stopAt = new int[verses];
        int at = first;
        float waveTime = (HORN_Z + YARD) / waveSpeed();
        for (int i = 0; i < verses; i++) {
            startAt[i] = at;
            stopAt[i] = at + Math.max((int) waveTime + 40, ticks(roll(96, 130)));
            // Bass notes, the last one gone before the needle lifts
            for (int beat = at + 14; beat + waveTime < stopAt[i] - 6; beat += Math.max(17, ticks(21))) beats.add(beat);
            at = stopAt[i] + lead() + silence() + 4 + rest();
        }

        cabinet = bone();
        Dream.box(cabinet, "dark_oak_planks", 0, 1.2f, 0, 5.0f, 2.4f, 4.0f);
        Dream.box(cabinet, "stripped_dark_oak_log", 0, 2.55f, 0, 5.4f, 0.3f, 4.4f);
        for (int x = -1; x <= 1; x += 2) Dream.box(cabinet, "gold_block", x * 2.3f, 0.15f, -1.8f, 0.5f, 0.3f, 0.5f);
        Dream.box(cabinet, "gold_block", 0, 1.2f, -2.05f, 1.6f, 0.7f, 0.12f);
        record = bone();
        Dream.disc(record, "black_concrete", 1.9f, 0.14f, 0, 6);
        Dream.disc(record, "red_concrete", 0.6f, 0.16f, 0.02f, 4);
        Dream.box(record, "bone_block", 0.4f, 0.12f, 0, 0.14f, 0.05f, 0.14f);
        horn = bone();
        Dream.beam(horn, "gold_block", 2.0f, 2.7f, 0.8f, 2.0f, 5.2f, 0.8f, 0.45f);
        Dream.beam(horn, "gold_block", 2.0f, 5.2f, 0.8f, 0.2f, 5.6f, -0.6f, 0.6f);
        for (int i = 0; i < 4; i++) {
            float radius = 0.6f + i * 0.55f;
            int sides = 8 + i * 3;
            for (int k = 0; k < sides; k++) {
                double a = TAU * k / sides;
                Part petal = Dream.part(i == 3 ? "red_nether_bricks" : "gold_block",
                        sin(a) * radius, 5.6f + cos(a) * radius, -0.9f - i * 0.55f,
                        (float) (TAU * radius / sides) * 1.1f, 0.18f, 0.6f);
                petal.rotZ(-a);
                horn.add(petal);
            }
        }
        Dream.disc(horn, "black_concrete", 0.55f, 0.1f, 0, 4);
        List<Part> mouth = horn.parts.subList(horn.parts.size() - 4, horn.parts.size());
        for (Part part : mouth) {
            part.rotX(PI / 2);
            part.center.set(0, 5.6f, -0.75f);
        }
        needle = bone();
        Dream.beam(needle, "iron_block", 0, 0, 0, -1.7f, 0, -0.9f, 0.14f);
        Dream.box(needle, "netherite_block", -1.7f, -0.1f, -0.9f, 0.25f, 0.3f, 0.25f);
        for (int i = 0; i < notes.length; i++) {
            notes[i] = bone();
            String ink = i % 2 == 0 ? "purple_concrete" : "magenta_concrete";
            Dream.orb(notes[i], ink, 0, 0, 0, 0.28f);
            Dream.box(notes[i], ink, 0.26f, 0.65f, 0, 0.1f, 1.3f, 0.1f);
            Dream.box(notes[i], ink, 0.55f, 1.15f, 0, 0.55f, 0.28f, 0.1f);
        }
        waves = new Bone[3][];
        for (int i = 0; i < waves.length; i++) waves[i] = wave(28, "purple_stained_glass", "note_block", 0.45f, 0.5f);
        hold(Fence.circle(0, 0, YARD));
    }

    private float waveSpeed() {
        return 0.42f * stage.speed();
    }

    private int silence() {
        return Math.max(24, ticks(30));
    }

    @Override
    public int duration() {
        return stopAt[verses - 1] + lead() + silence() + 16;
    }

    private boolean playing(int t) {
        for (int i = 0; i < verses; i++) if (t >= startAt[i] && t < stopAt[i] + lead()) return true;
        return false;
    }

    private boolean silent(int t) {
        for (int i = 0; i < verses; i++) {
            int into = t - (stopAt[i] + lead());
            if (into >= 0 && into < silence()) return true;
        }
        return false;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(4);
        // A few ticks to get going again after each silence
        for (int i = 0; i < verses; i++) {
            if (t >= startAt[i] + 12 && t < stopAt[i] + lead() - 6) hits.add(new Hit.Idle(0, 0, 10));
        }
        if (silent(t)) hits.add(new Hit.Motion(0, 0, 10));
        for (int beat : beats) {
            float radius = 2 + (t - beat) * waveSpeed();
            if (t >= beat && radius < HORN_Z + YARD + 1) hits.add(new Hit.Ring(0, HORN_Z, radius, 0.45f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        float sink = -8 * (1 - rise);
        boolean playing = playing(t);
        float spun = 0;
        for (int i = 0; i < verses; i++) {
            spun += Math.max(0, Math.min(t, stopAt[i] + lead()) - startAt[i]) * 0.2f;
        }
        put(f, cabinet, 0, sink, HORN_Z + 2);
        put(f, record, -0.6f, sink + 2.85f, HORN_Z + 2).rotY(spun);
        put(f, horn, 0, sink + (playing ? Math.abs(sin(t * 0.3)) * 0.12f : 0), HORN_Z + 1.2f);
        put(f, needle, 1.8f, sink + (playing ? 3.05f : 3.8f), HORN_Z + 2.8f);
        for (int i = 0; i < notes.length; i++) {
            float up = ((t + i * 17) % 100) / 100f;
            float side = sin(i * 2.6f) * 7;
            Frame.State note = put(f, notes[i], side + sin(t * 0.1 + i) * 0.7f, 4 + up * 3.5f, HORN_Z - 1 - up * 6)
                    .rotY(t * 0.05).scale(sin(up * PI));
            if (!playing) note.hide();
        }
        int used = 0;
        for (Bone[] wave : waves) hide(f, wave);
        for (int beat : beats) {
            float radius = 2 + (t - beat) * waveSpeed();
            if (t < beat || radius >= HORN_Z + YARD + 1 || used >= waves.length) continue;
            arc(f, waves[used++], 0, HORN_Z, radius, PI - 1.1f, PI + 1.1f, 0.28f);
            if (t == beat) {
                f.sound("block.note_block.bass", 0, 5, HORN_Z, 4, 0.5f);
                f.sound("block.note_block.basedrum", 0, 5, HORN_Z, 4, 0.6f);
            }
        }
        if (playing && t % 5 == 0) {
            float[] tune = {0.8f, 1.06f, 0.94f, 1.26f, 0.75f, 1.12f, 0.89f, 1.0f};
            f.sound("block.note_block.harp", 0, 5, HORN_Z, 3, tune[(t / 5) % tune.length]);
            f.particle("NOTE", 0, 5.6f, HORN_Z - 1.6f, 2, 1.5f);
        }
        for (int i = 0; i < verses; i++) {
            if (t == startAt[i]) f.notice("DANCE: never stand still, hop the bass", 0xD070E0);
            if (t == stopAt[i]) {
                f.sound("block.grindstone.use", 0, 4, HORN_Z, 4, 0.5f);
                f.notice("The needle is lifting...", 0xFFD24A);
            }
            if (t == stopAt[i] + lead()) {
                f.sound("block.beacon.deactivate", 0, 4, HORN_Z, 4, 0.6f);
                f.notice("SILENCE. Do not move", 0x9FD4FF);
            }
        }
        if (silent(t) && t % 4 == 0) {
            f.particle("END_ROD", stage.target.pos.x, 2.5f, stage.target.pos.z, 6, 3);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return steer(t, me, "Dance");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
