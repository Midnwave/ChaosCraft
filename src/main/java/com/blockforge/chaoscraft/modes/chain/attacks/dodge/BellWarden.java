package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The keeper of the bell. It tolls rings that bounce back off the walls at the other height, hushes the
 * yard so nobody may move, hums a standing wave that only quiet bands escape, and shakes loose chimes
 * that crash down and ripple. Times match the cc_bell_warden model's animations.
 */
public class BellWarden extends ChainBossScript {
    private static final Vector3f MIDDLE = new Vector3f(0, 0, 4);
    private static final float INNER = 1.5f, YARD = 10f;
    /** How far a ring travels before it comes back, and how fast. Far enough past the yard that a
     *  jump at the chain has landed before the echo wants a sneak. */
    private static final float ECHO = 13.8f, RING = 0.35f;
    private static final float TOLL_EVERY = 3.6f, TOLL_AT = 1.0f;
    private static final float BAND = 1.8f;
    private static final int BANDS = 5, BEATS = 5, HUSHES = 3, MOST_CHIMES = 10;
    private static final float CHIME_AT = 1.2f, CHIME_EVERY = 0.45f, CHIME = 1.3f, HUSH_CHIME = 1.6f;
    private static final float RIPPLE = 3.5f;
    /** Which falling chimes a hush's three marks wear: plain ones. */
    private static final int[] PLAIN = {1, 2, 4};
    private static final int ORANGE = 0xFFA030, PURPLE = 0xB060FF;

    /** A small bell on its way down. */
    private record Chime(Vector3f spot, int lands, boolean great) {}

    /** True for a toll that goes out at head height. */
    private final Map<Act, boolean[]> tolls = new HashMap<>();
    /** The quiet band of a wave's first beat, and how far it moves along each beat. */
    private final Map<Act, int[]> waves = new HashMap<>();
    private final Map<Act, Vector3f[]> hushes = new HashMap<>();
    private final Map<Act, List<Chime>> peals = new HashMap<>();

    private Bone low, high, hush;
    private final Bone[] bands = new Bone[BANDS];
    private final Bone[] chimes = new Bone[MOST_CHIMES];
    private final Bone[] ripples = new Bone[3];

    @Override
    public String model() {
        return "cc_bell_warden";
    }

    // ---- the running order ----

    @Override
    protected void plan() {
        pos.set(MIDDLE);
        add("spawn", 0, 0, 2.4f);
        int attacks = Math.round(stage.option("attacks"));
        List<String> bag = new ArrayList<>();
        String last = "toll";
        for (int i = 0; i < attacks; i++) {
            if (i == 1) bag.addAll(List.of("silence", "wave", "peal"));
            else if (i > 1 && bag.isEmpty()) bag.addAll(List.of("toll", "silence", "wave", "peal"));
            if (!bag.isEmpty()) {
                Collections.shuffle(bag, stage.random);
                if (bag.size() > 1 && bag.getFirst().equals(last)) Collections.swap(bag, 0, 1);
                last = bag.removeFirst();
            }
            int travel = i == 0 ? 0 : ticks(1.0f);
            switch (last) {
                case "toll" -> add(last, travel, TOLL_AT, stage.option("tolls") * every() * speed / 20f + 0.7f);
                case "silence" -> add(last, travel, HUSH_CHIME, HUSHES * cycle() * speed / 20f);
                case "wave" -> add(last, travel, 0.65f, BEATS * 1.3f + 0.3f);
                default -> add(last, travel, CHIME_AT, CHIME_AT + (stage.option("chimes") - 1) * CHIME_EVERY + 1.2f);
            }
        }
        add("death", 0, 0, 2.0f);
        buildBlocks();
        rail(Fence.ring(MIDDLE.x, MIDDLE.z, INNER, YARD));
    }

    private void buildBlocks() {
        low = bone().addAll(Shapes.ring("orange_stained_glass", 1f, 40, 0.05f, 0.3f, 0.2f));
        high = bone().addAll(Shapes.ring("magenta_stained_glass", 1f, 40, 0.05f, 0.3f, 1.95f));
        hush = bone().addAll(Shapes.ring("purple_stained_glass", YARD, 40, 0.25f, 0.35f, 0f));
        low.parts.forEach(Part::ghost);
        high.parts.forEach(Part::ghost);
        hush.parts.forEach(Part::ghost);
        for (int i = 0; i < BANDS; i++) {
            bands[i] = bone();
            float mid = mid(i);
            int tiles = Math.round((float) (Math.PI * 2) * mid / 1.6f);
            for (int k = 0; k < tiles; k++) {
                float a = (float) (Math.PI * 2 * k / tiles);
                bands[i].add(Part.box("purple_stained_glass", sin(a) * mid, 0.03f, cos(a) * mid,
                        (float) (Math.PI * 2) * mid / tiles * 0.9f, 0.05f, BAND - 0.3f).rotY(a).ghost());
            }
        }
        for (int i = 0; i < chimes.length; i++) {
            chimes[i] = bone();
            float s = size;
            for (int turn = 0; turn < 2; turn++) {
                chimes[i].add(Part.box(great(i) ? "gold_block" : "copper_block", 0, 0.75f * s, 0, 0.9f * s,
                        0.8f * s, 0.9f * s).rotY(turn * Math.PI / 4).ghost());
                chimes[i].add(Part.box(great(i) ? "raw_gold_block" : "exposed_copper", 0, 0.25f * s, 0, 1.3f * s,
                        0.25f * s, 1.3f * s).rotY(turn * Math.PI / 4).ghost());
            }
            chimes[i].add(Part.box("gold_block", 0, 1.3f * s, 0, 0.35f * s, 0.35f * s, 0.35f * s).ghost());
            chimes[i].add(Part.box("iron_block", 0, 0.05f * s, 0, 0.3f * s, 0.3f * s, 0.3f * s).ghost());
            chimes[i].add(Part.box("iron_chain[axis=y]", 0, 2.1f * s, 0, 0.6f, 1.4f * s, 0.6f).ghost());
        }
        for (int i = 0; i < ripples.length; i++) {
            ripples[i] = bone().addAll(Shapes.ring("waxed_cut_copper", 1f, 24, 0.14f, 0.3f, 0.2f));
            ripples[i].parts.forEach(Part::ghost);
        }
    }

    // ---- timing ----

    /** From one toll to the next: long enough that a jump over the last echo has landed first. */
    private int every() {
        return Math.max(ticks(TOLL_EVERY), outward() * 2 + 14);
    }

    private int strike(Act act, int toll) {
        return act.go + toll * every() + ticks(TOLL_AT);
    }

    private int outward() {
        return Math.max(1, Math.round((ECHO - INNER) / (RING * speed)));
    }

    /** How far out a toll's ring, or its echo, is during tick t; -1 while it is not about. */
    private float radius(int born, boolean echo, int t) {
        int out = outward(), into = t - born;
        float step = (ECHO - INNER) / out;
        if (!echo) return into >= 0 && into <= out ? INNER + into * step : -1;
        return into > out && into <= out * 2 ? ECHO - (into - out) * step : -1;
    }

    /** Ticks from the start of a hush until its chime lands. */
    private int marked() {
        return Math.max(ticks(HUSH_CHIME), stage.warn() + 2);
    }

    private int cycle() {
        return marked() + ticks(0.3f) + ticks(1.3f) + ticks(0.4f);
    }

    private int beat(Act act, int j) {
        return act.go + j * ticks(1.3f) + ticks(0.65f);
    }

    private static float mid(int band) {
        return INNER + BAND * (band + 0.5f);
    }

    private static boolean quiet(int[] wave, int band, int j) {
        return Math.floorMod(band - wave[0] - wave[1] * j, 3) == 0;
    }

    private int lands(Act act, int chime) {
        return act.go + ticks(CHIME_AT) + chime * ticks(CHIME_EVERY);
    }

    /** Every third chime is a golden one, which sends a ripple out where it lands. */
    private static boolean great(int chime) {
        return chime % 3 == 0;
    }

    private int chimeWarning() {
        return Math.max(24, stage.warn());
    }

    // ---- what it commits to ----

    @Override
    protected void leave(Act act) {
        act.at.set(pos);
        if (act.commit == act.start) return;
        // It drifts somewhere else near the middle, never on top of you
        for (int tries = 0; tries < 12; tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 0.6f + stage.random.nextFloat() * 1.2f;
            Vector3f spot = new Vector3f(MIDDLE.x + sin(a) * r, 0, MIDDLE.z + cos(a) * r);
            if (spot.distance(stage.target.pos.x, 0, stage.target.pos.z) >= 3.5f) {
                act.at.set(spot);
                return;
            }
        }
    }

    @Override
    protected void commit(Act act) {
        pos.set(act.at);
        Vector3f target = stage.target.pos;
        act.yaw = heading(pos, target);
        act.aim.set(target.x, 0, target.z);
        switch (act.kind) {
            case "toll" -> {
                boolean[] tall = new boolean[Math.round(stage.option("tolls"))];
                for (int i = 0; i < tall.length; i++) tall[i] = stage.random.nextBoolean();
                tolls.put(act, tall);
            }
            case "wave" -> {
                float far = act.at.distance(act.aim);
                int band = Math.max(0, Math.min(BANDS - 1, (int) ((far - INNER) / BAND)));
                // Where you stand is never quiet on the first beat
                waves.put(act, new int[]{(band + 1 + stage.random.nextInt(2)) % 3, 1 + stage.random.nextInt(2)});
            }
            case "silence" -> hushes.put(act, new Vector3f[HUSHES]);
            case "peal" -> peals.put(act, new ArrayList<>());
            default -> {
            }
        }
    }

    /** A spot kept inside the yard. */
    private Vector3f inside(Act act, float x, float z) {
        Vector3f spot = new Vector3f(x, 0, z);
        Fence.ring(act.at.x, act.at.z, INNER, YARD).hold(spot);
        return spot;
    }

    // ---- what hurts ----

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        if (!act.set || t < act.go) return;
        float x = act.at.x, z = act.at.z;
        switch (act.kind) {
            case "toll" -> {
                boolean[] tall = tolls.get(act);
                for (int i = 0; i < tall.length; i++) {
                    for (int echo = 0; echo < 2; echo++) {
                        float r = radius(strike(act, i), echo == 1, t);
                        if (r < 0) continue;
                        boolean up = tall[i] != (echo == 1);
                        hits.add(new Hit.Ring(x + (i * 2 + echo) * 0.001f, z, r, 0.5f, up ? 1.62f : 0,
                                up ? 2.6f : 0.5f));
                    }
                }
            }
            case "silence" -> {
                Vector3f[] marks = hushes.get(act);
                for (int c = 0; c < HUSHES; c++) {
                    if (marks[c] == null) continue;
                    int mark = act.go + c * cycle() + marked(), from = mark + ticks(0.3f);
                    if (t >= mark && t < mark + 3) {
                        hits.add(new Hit.Circle(marks[c].x, marks[c].z, HUSH_CHIME * size, 0, 2.2f));
                    }
                    if (t >= from && t < from + ticks(1.3f)) hits.add(new Hit.Motion(x, z, YARD + 0.5f));
                }
            }
            case "wave" -> {
                int[] wave = waves.get(act);
                for (int j = 0; j < BEATS; j++) {
                    if (t < beat(act, j) || t >= beat(act, j) + 3) continue;
                    for (int i = 0; i < BANDS; i++) {
                        if (!quiet(wave, i, j)) {
                            hits.add(new Hit.Ring(x + i * 0.001f, z, mid(i), BAND - 0.3f, 0, 2.4f));
                        }
                    }
                }
            }
            case "peal" -> {
                for (Chime chime : peals.get(act)) {
                    Vector3f spot = chime.spot();
                    if (t >= chime.lands() && t < chime.lands() + 3) {
                        hits.add(new Hit.Circle(spot.x, spot.z, CHIME * size, 0, 2.2f));
                    }
                    float r = ripple(chime, t);
                    if (r > 0) hits.add(new Hit.Ring(spot.x, spot.z, r, 0.4f, 0, 0.45f));
                }
            }
            default -> {
            }
        }
    }

    private float ripple(Chime chime, int t) {
        int into = t - chime.lands() - 3;
        float r = CHIME * size + into * 0.3f * speed;
        return !chime.great() || into < 0 || r > RIPPLE * size ? -1 : r;
    }

    // ---- what it does and how it looks ----

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.ring(pos.x, pos.z, INNER, YARD);
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        if (!act.kind.equals("death")) face(stage.target.pos, 4);
        if (t < act.commit) {
            float k = smooth((t + 1 - act.start) / (float) (act.commit - act.start));
            pos.set(act.origin).lerp(act.at, k);
            play("glide", act.start);
            if (t == act.start) f.sound("block.amethyst_block.chime", pos.x, 2, pos.z, 2f, 0.6f);
        } else if (t < act.go) {
            idle(t);
        }
        hideBlocks(f);
        switch (act.kind) {
            case "spawn" -> {
                play("spawn", act.go);
                if (moment(act, t, 0.3f)) f.sound("block.bell.resonate", pos.x, 1, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.6f)) {
                    f.sound("block.bell.use", pos.x, 3, pos.z, 4f, 0.5f);
                    f.particle("SONIC_BOOM", pos.x, 2.2f, pos.z, 1, 0f);
                }
            }
            case "toll" -> tolling(act, t, f);
            case "silence" -> hushing(act, t, f);
            case "wave" -> humming(act, t, f);
            case "peal" -> pealing(act, t, f);
            case "death" -> {
                play("death", act.go);
                if (t == act.go) f.sound("block.bell.use", pos.x, 4, pos.z, 4f, 0.5f);
                if (moment(act, t, 0.9f)) {
                    f.sound("block.anvil.destroy", pos.x, 3, pos.z, 3f, 0.6f);
                    f.sound("block.bell.resonate", pos.x, 3, pos.z, 4f, 0.5f);
                    f.particle("END_ROD", pos.x, 3, pos.z, 60, 1.5f);
                    f.particle("WITCH", pos.x, 3, pos.z, 40, 1.5f);
                }
                if (moment(act, t, 1.3f)) {
                    f.sound("entity.generic.explode", pos.x, 1, pos.z, 2f, 0.7f);
                    f.particle("CLOUD", pos.x, 0.4f, pos.z, 40, 2f);
                }
            }
            default -> {
            }
        }
    }

    private void idle(int t) {
        if (!playing("idle")) play("idle", t);
    }

    private void hideBlocks(Frame f) {
        f.bone(low).hide();
        f.bone(high).hide();
        f.bone(hush).hide();
        for (Bone band : bands) f.bone(band).hide();
        for (Bone chime : chimes) f.bone(chime).hide();
        for (Bone ring : ripples) f.bone(ring).hide();
    }

    private void tolling(Act act, int t, Frame f) {
        if (t < act.go) return;
        boolean[] tall = tolls.get(act);
        for (int i = 0; i < tall.length; i++) {
            int from = act.go + i * every(), born = strike(act, i);
            if (t >= from) play(tall[i] ? "toll_high" : "toll_low", from);
            if (t == born) {
                f.sound("block.bell.use", act.at.x, 2, act.at.z, 4f, tall[i] ? 1.2f : 0.6f);
                f.particle("NOTE", act.at.x, 3.6f, act.at.z, 12, 1.2f);
                f.notice(tall[i] ? "A high toll: sneak!" : "A low toll: jump!", tall[i] ? PURPLE : ORANGE);
            }
            if (t == born + outward()) {
                f.sound("block.bell.resonate", act.at.x, 2, act.at.z, 4f, tall[i] ? 0.7f : 1.4f);
                f.notice(tall[i] ? "The echo comes back low" : "The echo comes back high",
                        tall[i] ? ORANGE : PURPLE);
            }
            for (int echo = 0; echo < 2; echo++) {
                float r = radius(born, echo == 1, t);
                if (r < 0) continue;
                boolean up = tall[i] != (echo == 1);
                Frame.State ring = f.bone(up ? high : low);
                ring.visible = true;
                ring.at(act.at.x, 0, act.at.z).scale(r, 1, r);
                for (int k = 0; k < 12; k++) {
                    double a = Math.PI * 2 * k / 12 + t * 0.2;
                    f.dust(up ? PURPLE : ORANGE, act.at.x + sin(a) * r, up ? 2.0f : 0.3f, act.at.z + cos(a) * r, 1,
                            0.1f, 1.4f);
                }
            }
        }
    }

    private void hushing(Act act, int t, Frame f) {
        if (t < act.go) return;
        Vector3f[] marks = hushes.get(act);
        int c = Math.min(HUSHES - 1, (t - act.go) / cycle());
        int start = act.go + c * cycle(), mark = start + marked(), from = mark + ticks(0.3f);
        if (t == start && marks[c] == null) {
            marks[c] = inside(act, stage.target.pos.x, stage.target.pos.z);
            replan();
            f.sound("block.note_block.chime", marks[c].x, 3, marks[c].z, 3f, 0.6f);
        }
        if (marks[c] == null) return;
        int raise = from - ticks(0.45f);
        if (t >= raise && t < from + ticks(1.3f)) play("silence", raise);
        else idle(t);
        drop(f, chimes[PLAIN[c]], marks[c], start, mark, t);
        if (t == mark) crash(f, marks[c]);
        if (t == raise) f.notice("Hush... then stand perfectly still", PURPLE);
        if (t == from) {
            f.sound("block.amethyst_block.resonate", act.at.x, 3, act.at.z, 4f, 0.5f);
            f.sound("block.sculk_shrieker.shriek", act.at.x, 3, act.at.z, 1f, 1.8f);
        }
        if (t >= from && t < from + ticks(1.3f)) {
            Frame.State ring = f.bone(hush);
            ring.visible = true;
            ring.at(act.at.x, 2.6f + 0.2f * sin(t * 0.5), act.at.z).rotY(t * 0.05);
            if (t % 3 == 0) {
                for (int k = 0; k < 16; k++) {
                    double a = Math.PI * 2 * k / 16;
                    float r = 3 + (k % 3) * 2.5f;
                    f.particle("WITCH", act.at.x + sin(a) * r, 1.2f, act.at.z + cos(a) * r, 2, 0.6f);
                }
            }
        }
    }

    private void humming(Act act, int t, Frame f) {
        if (t < act.commit) return;
        int[] wave = waves.get(act);
        if (t >= act.go) play("resonate", act.go);
        if (t == act.go) f.notice("Step to the quiet bands as it hums", PURPLE);
        int j = 0;
        while (j < BEATS && t >= beat(act, j) + 4) j++;
        if (j == BEATS) return;
        int hits = beat(act, j);
        if (t == hits) {
            f.sound("block.bell.use", act.at.x, 2, act.at.z, 3f, 0.8f + 0.12f * j);
            f.sound("block.note_block.bass", act.at.x, 2, act.at.z, 3f, 0.6f);
        }
        if (t < hits - ticks(0.9f)) return;
        for (int i = 0; i < BANDS; i++) {
            if (quiet(wave, i, j)) continue;
            Frame.State band = f.bone(bands[i]);
            band.visible = true;
            band.at(act.at.x, 0, act.at.z).scale(1, t >= hits ? 14 : 1, 1);
            if (t == hits) {
                for (int k = 0; k < 14; k++) {
                    double a = Math.PI * 2 * k / 14 + i;
                    f.particle("NOTE", act.at.x + sin(a) * mid(i), 0.9f, act.at.z + cos(a) * mid(i), 1, 0.4f);
                }
            }
        }
    }

    private void pealing(Act act, int t, Frame f) {
        if (t < act.commit) return;
        List<Chime> falling = peals.get(act);
        int next = falling.size(), count = Math.round(stage.option("chimes"));
        if (next < count && t >= lands(act, next) - chimeWarning()) {
            Vector3f target = stage.target.pos;
            float x = target.x, z = target.z;
            // Every other chime lands beside you, to cut off the way you would run
            if (next % 2 == 1) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = 2.5f + stage.random.nextFloat() * 1.5f;
                x += sin(a) * r;
                z += cos(a) * r;
            }
            Vector3f spot = inside(act, x, z);
            falling.add(new Chime(spot, Math.max(lands(act, next), t + chimeWarning()), great(next)));
            replan();
            f.sound("block.note_block.chime", spot.x, 3, spot.z, 2f, 0.8f + 0.1f * next);
        }
        if (t >= act.go) {
            if (t - act.go < ticks(2.8f)) play("peal", act.go);
            else idle(t);
        }
        for (float shake : new float[]{0.8f, 1.2f, 1.6f, 2.0f}) {
            if (moment(act, t, shake)) f.sound("block.bell.use", act.at.x, 4, act.at.z, 3f, 1.6f);
        }
        int rippling = 0;
        for (int k = 0; k < falling.size(); k++) {
            Chime chime = falling.get(k);
            drop(f, chimes[k], chime.spot(), chime.lands() - chimeWarning(), chime.lands(), t);
            if (t == chime.lands()) crash(f, chime.spot());
            float r = ripple(chime, t);
            if (r > 0 && rippling < ripples.length) {
                Frame.State ring = f.bone(ripples[rippling++]);
                ring.visible = true;
                ring.at(chime.spot().x, 0, chime.spot().z).scale(r, 1, r);
            }
        }
    }

    /** A chime that leaves the sky at {@code from}, hits the floor at {@code down} and lies a moment. */
    private void drop(Frame f, Bone bone, Vector3f spot, int from, int down, int t) {
        if (t < from || t >= down + 10) return;
        float k = clamp01((t - from) / (float) Math.max(1, down - from));
        Frame.State chime = f.bone(bone);
        chime.visible = true;
        chime.at(spot.x, 11 * (1 - k * k), spot.z).rotY(t * 0.12);
        if (t > down) chime.at(spot.x, -0.05f * (t - down), spot.z).rotZ(0.25);
    }

    private void crash(Frame f, Vector3f spot) {
        f.sound("block.bell.use", spot.x, 1, spot.z, 3f, 1.5f);
        f.sound("block.anvil.land", spot.x, 1, spot.z, 1.2f, 1.2f);
        f.particle("CLOUD", spot.x, 0.3f, spot.z, 14, 1f);
        f.particle("CRIT", spot.x, 0.6f, spot.z, 18, 1.2f);
    }

    // ---- the dodge ----

    /** During the wave: get to the nearest band that stays quiet on the next beat. */
    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (act.kind.equals("toll") && act.set) return stayDown(t, me, super.coach(t, me));
        if (act.kind.equals("peal") && act.set) return stepClear(t, me, act);
        if (!act.kind.equals("wave") || !act.set) return super.coach(t, me);
        int[] wave = waves.get(act);
        int j = 0;
        while (j < BEATS && t >= beat(act, j) + 3) j++;
        if (j == BEATS) return super.coach(t, me);
        float dx = me.pos.x - act.at.x, dz = me.pos.z - act.at.z;
        float far = (float) Math.hypot(dx, dz);
        float best = far, gap = Float.MAX_VALUE;
        for (int i = 0; i < BANDS; i++) {
            float middle = Math.min(mid(i), YARD - 0.4f);
            if (quiet(wave, i, j) && Math.abs(middle - far) < gap) {
                gap = Math.abs(middle - far);
                best = middle;
            }
        }
        if (gap < 0.4f) return new Coach(null, null, false, false, false, "Hold this band");
        float ux = far > 0.01f ? dx / far : 0, uz = far > 0.01f ? dz / far : 1;
        return Coach.run(act.at.x + ux * best, act.at.z + uz * best, "Step to a quiet band");
    }

    /** Under falling chimes: run out from under them, and hop a ripple as it reaches you. */
    private Coach stepClear(int t, Actor me, Act act) {
        float[] spot = nearest(me, (x, z) -> open(act, t, me, x, z), 8);
        float dx = spot == null ? 0 : spot[0] - me.pos.x, dz = spot == null ? 0 : spot[1] - me.pos.z;
        float far = (float) Math.hypot(dx, dz);
        Coach coach = far < 0.05f ? Coach.NONE : Coach.run(spot[0], spot[1], "Out from under it!");
        Actor probe = new Actor(me.id);
        if (me.air > 0.001f) {
            // Do not run along with the ripple you are hopping: hang back and let it pass under,
            // unless a chime is about to come down where you would be hanging
            probe.pos.set(me.pos.x, 0, me.pos.z);
            for (int k = 0; k <= 5; k++) {
                for (Hit hit : at(t + k)) {
                    if (hit instanceof Hit.Circle && HitMath.touches(hit, null, probe, List.of())) return coach;
                }
            }
            // Stay put if the ripple is under you now, or if running on would land you in it
            for (int k = 0; k <= 5; k++) {
                float gone = far < 0.05f ? 0 : Math.min(far, Sim.SPRINT * (k + 1)) / far;
                for (Hit hit : at(t + k)) {
                    if (!(hit instanceof Hit.Ring ring)) continue;
                    Hit before = sameRing(t + k - 1, ring);
                    probe.pos.set(me.pos.x, 0, me.pos.z);
                    boolean here = k <= 3 && HitMath.touches(ring, before, probe, List.of());
                    probe.pos.set(me.pos.x + dx * gone, 0, me.pos.z + dz * gone);
                    if (here || HitMath.touches(ring, before, probe, List.of())) {
                        return Coach.go(me.pos.x, me.pos.z, "Let it pass under you");
                    }
                }
            }
            return coach;
        }
        for (int k = 1; k <= 3; k++) {
            float gone = far < 0.05f ? 0 : Math.min(far, Sim.SPRINT * (k + 1)) / far;
            probe.pos.set(me.pos.x + dx * gone, 0, me.pos.z + dz * gone);
            for (Hit hit : at(t + k)) {
                if (hit instanceof Hit.Ring ring && HitMath.touches(ring, sameRing(t + k - 1, ring), probe, List.of())) {
                    return coach.andJump();
                }
            }
        }
        return coach;
    }

    /** Can you run there and stay without a chime coming down on you? */
    private boolean open(Act act, int t, Actor me, float x, float z) {
        if (!Fence.ring(act.at.x, act.at.z, INNER, YARD).contains(x, z, -0.15f)) return false;
        float dx = x - me.pos.x, dz = z - me.pos.z;
        float far = (float) Math.hypot(dx, dz);
        Actor probe = new Actor(me.id);
        int riding = 0;
        for (int k = 0; k < lead(); k++) {
            float gone = far < 0.01f ? 0 : Math.min(far, Sim.SPRINT * (k + 1)) / far;
            probe.pos.set(me.pos.x + dx * gone, 0, me.pos.z + dz * gone);
            boolean ringed = false;
            for (Hit hit : at(t + k)) {
                if (hit instanceof Hit.Circle && HitMath.touches(hit, null, probe, List.of())) return false;
                if (hit instanceof Hit.Ring ring) {
                    ringed |= HitMath.touches(ring, sameRing(t + k - 1, ring), probe, List.of());
                }
            }
            // Running along with a ripple lasts longer than a jump does
            riding = ringed ? riding + 1 : 0;
            if (riding > 5) return false;
        }
        return true;
    }

    /** The same ring a tick earlier, which its movement is measured from. */
    private Hit sameRing(int t, Hit.Ring ring) {
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Ring last && last.x() == ring.x() && last.z() == ring.z()) return last;
        }
        return null;
    }

    /** A high ring still has you on the tick it moves past, so stay down until it has gone. */
    private Coach stayDown(int t, Actor me, Coach coach) {
        Actor standing = new Actor(me.id);
        standing.pos.set(me.pos.x, 0, me.pos.z);
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Ring ring && ring.yMin() > 1
                    && HitMath.touches(ring, sameRing(t - 1, ring), standing, List.of())) {
                return coach.andSneak();
            }
        }
        return coach;
    }
}
