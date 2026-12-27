package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A jelly of the polar night trailing four coloured lamps. It throws rings low, high and low (jump, sneak,
 * jump), lashes a cross and then the diagonals, and drops lamps round you before it comes down itself.
 * It sings a song of colours: watch the lamp stands, then punch them in the order they lit. A wrong one
 * starts the song's count again and bites with frost.
 * Times match the cc_fi_aurora_bell model's animations.
 */
public class AuroraBell extends FiBoss {
    private static final float STAND = 5.5f;
    private static final int LIT = 16;
    private static final String[] GLASS = {"light_blue_stained_glass", "cyan_stained_glass",
            "magenta_stained_glass", "lime_stained_glass", "yellow_stained_glass"};
    private static final String[] GLOW = {"blue_concrete", "cyan_concrete", "magenta_concrete", "lime_concrete",
            "yellow_concrete"};
    private static final String[] NAMES = {"blue", "teal", "pink", "green", "gold"};

    private Tasks.WeakPoints lamps;
    private final List<Integer> order = new ArrayList<>();
    private float[][] stands;
    private Bone[] posts, shines, waves, beams;
    private int showFrom, nextPulse, mistakes, shown = -1;
    private int struckAt = -1, struckLamp;
    private Actor striker;
    private final boolean[] out = new boolean[5];

    @Override
    public String model() {
        return "cc_fi_aurora_bell";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("pulse", 1.1f, 3.8f), new Move("sting", 1.2f, 3.0f), new Move("drop", 1.2f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 18;
    }

    @Override
    protected int jobFloor() {
        return 60 + count() * (LIT + 45);
    }

    private int count() {
        return Math.round(stage.option("lanterns"));
    }

    @Override
    protected String task() {
        return "Watch the lamps, then punch them in the same order!";
    }

    @Override
    protected void blocks() {
        int count = count();
        stands = new float[count][2];
        posts = new Bone[count];
        shines = new Bone[count];
        float start = stage.random.nextFloat() * 6.28f;
        for (int i = 0; i < count; i++) {
            Vector3f at = ahead(new Vector3f(), start + (float) (Math.PI * 2 * i / count), STAND);
            stands[i][0] = at.x;
            stands[i][1] = at.z;
            Bone post = posts[i] = bone();
            FrostKit.box(post, "polished_blackstone", 0, 0.1f, 0, 1.0f, 0.2f, 1.0f);
            FrostKit.box(post, "deepslate_tiles", 0, 0.65f, 0, 0.3f, 0.9f, 0.3f);
            FrostKit.box(post, GLASS[i], 0, 1.5f, 0, 0.8f, 0.8f, 0.8f);
            FrostKit.box(post, "polished_blackstone", 0, 1.97f, 0, 0.9f, 0.14f, 0.9f);
            Bone shine = shines[i] = bone();
            FrostKit.box(shine, GLOW[i], 0, 1.5f, 0, 0.66f, 0.66f, 0.66f);
            FrostKit.box(shine, "sea_lantern", 0, 2.3f, 0, 0.3f, 0.4f, 0.3f);
            FrostKit.ring(shine, GLOW[i], 0.9f, 14, 0.16f, 0.08f, 0.05f);
        }
        waves = new Bone[]{ringBone("cyan_concrete"), ringBone("magenta_concrete"), ringBone("cyan_concrete")};
        // The light each lamp throws on past its own reach when it lashes
        beams = new Bone[4];
        for (int i = 0; i < 4; i++) {
            Bone beam = beams[i] = bone();
            FrostKit.box(beam, GLASS[i], 0, 0.9f, 5.4f, 0.42f, 0.3f, 5.2f);
            FrostKit.box(beam, "sea_lantern", 0, 0.9f, 5.4f, 0.14f, 0.12f, 5.2f);
        }
    }

    /** Which of its two lashes is landing now, or -1. */
    private int lashing(Act act, int t) {
        if (!act.kind.equals("sting") || !act.set) return -1;
        if (during(act, t, 1.2f, 1.45f)) return 0;
        return during(act, t, 2.0f, 2.25f) ? 1 : -1;
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "pulse" -> beside(4.5f);
            case "sting" -> beside(4.0f);
            case "drop" -> beside(5.0f);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("drop")) {
            float away = (float) Math.hypot(act.aim.x, act.aim.z);
            if (away > EDGE) act.aim.mul(EDGE / away);
        }
    }

    private static final float[] PULSES = {1.1f, 2.1f, 3.1f};

    private float wave(float u, int i) {
        return u < PULSES[i] || u > PULSES[i] + 1.1f ? 0 : (2 + (u - PULSES[i]) * 8) * size;
    }

    /** The four corners its outer lamps come down on. */
    private Vector3f corner(Act act, int i) {
        return ahead(act.aim, act.yaw + (float) (Math.PI / 4 + Math.PI / 2 * i), 3.4f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "pulse" -> {
                for (int i = 0; i < 3; i++) {
                    float r = wave(u, i);
                    if (r <= 0) continue;
                    // The middle one is at head height
                    hits.add(new Hit.Ring(o.x, o.z, r, 0.45f, i == 1 ? 1.5f : 0, i == 1 ? 2.6f : 0.6f));
                }
            }
            case "sting" -> {
                for (int lash = 0; lash < 2; lash++) {
                    float at = lash == 0 ? 1.2f : 2.0f;
                    if (!during(act, t, at, at + 0.15f)) continue;
                    for (int i = 0; i < 4; i++) {
                        float way = act.yaw + (float) (Math.PI / 2 * i + Math.PI / 4 * lash);
                        hits.add(strip(o, way, 0, 8 * size, 1.2f * size));
                    }
                }
            }
            case "drop" -> {
                if (during(act, t, 1.2f, 1.35f)) {
                    for (int i = 0; i < 4; i++) {
                        Vector3f at = corner(act, i);
                        hits.add(new Hit.Circle(at.x, at.z, 1.6f * size, 0, 2.6f));
                    }
                }
                if (during(act, t, 1.8f, 1.95f)) {
                    hits.add(new Hit.Circle(act.aim.x, act.aim.z, 2.4f * size, 0, 2.6f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "pulse" -> {
                for (int i = 0; i < 3; i++) {
                    if (!moment(act, t, PULSES[i])) continue;
                    f.sound("block.beacon.deactivate", pos.x, 2, pos.z, 3f, i == 1 ? 1.8f : 1.2f);
                    f.sound("block.amethyst_block.chime", pos.x, 2, pos.z, 4f, i == 1 ? 1.5f : 0.8f);
                    if (i == 1) f.notice("High!", 0xE080FF);
                    burst(f, "END_ROD", pos.x, pos.z, 2.2f, 14);
                }
            }
            case "sting" -> {
                if (moment(act, t, 0.5f)) f.sound("block.beacon.ambient", pos.x, 3, pos.z, 4f, 1.6f);
                for (int lash = 0; lash < 2; lash++) {
                    if (!moment(act, t, lash == 0 ? 1.2f : 2.0f)) continue;
                    f.sound("entity.lightning_bolt.impact", pos.x, 1, pos.z, 2f, 1.6f);
                    for (int i = 0; i < 4; i++) {
                        float way = act.yaw + (float) (Math.PI / 2 * i + Math.PI / 4 * lash);
                        for (float d = 1; d < 8; d += 1.2f) {
                            Vector3f at = ahead(act.origin, way, d);
                            f.particle("END_ROD", at.x, 0.6f, at.z, 2, 0.15f);
                        }
                    }
                }
            }
            case "drop" -> {
                // It drifts over the spot it means to fall on
                float k = smooth(u / 1.05f);
                pos.set(act.origin.x + (act.aim.x - act.origin.x) * k, 0, act.origin.z + (act.aim.z - act.origin.z) * k);
                if (moment(act, t, 0.5f)) f.sound("block.beacon.power_select", pos.x, 4, pos.z, 4f, 0.6f);
                if (moment(act, t, 1.2f)) {
                    for (int i = 0; i < 4; i++) {
                        Vector3f at = corner(act, i);
                        f.sound("block.glass.break", at.x, 0.5f, at.z, 3f, 1.2f);
                        f.particle("END_ROD", at.x, 0.8f, at.z, 16, 0.8f);
                        chill(f, 5, at.x, at.z, 1.6f * size);
                    }
                }
                if (moment(act, t, 1.8f)) {
                    f.sound("item.mace.smash_ground_heavy", pos.x, 0, pos.z, 4f, 1.1f);
                    FrostKit.thud(f, pos.x, pos.z);
                    chill(f, 7, pos.x, pos.z, 2.4f * size);
                }
            }
            default -> {
            }
        }
    }

    // ---- the song ----

    @Override
    protected void begin(Act act, Frame f) {
        lamps = new Tasks.WeakPoints();
        order.clear();
        for (int i = 0; i < stands.length; i++) order.add(i);
        Collections.shuffle(order, stage.random);
        for (int i : order) lamps.add("lamp" + i, stands[i][0], 1.5f, stands[i][1], 1.0f, 1);
        for (int i = 0; i < out.length; i++) out[i] = false;
        showFrom = now + 16;
        nextPulse = songOver() + 30;
        struckAt = -1;
        shown = -1;
        mistakes = 0;
    }

    /** The tick the lamps have all been shown. */
    private int songOver() {
        return showFrom + order.size() * LIT;
    }

    /** Which lamp of the song is lit now, or -1. */
    private int singing(int t) {
        if (t < showFrom || t >= songOver()) return -1;
        int into = t - showFrom;
        return into % LIT >= LIT - 3 ? -1 : order.get(into / LIT);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int lit = singing(t);
        if (lit >= 0 && lit != shown) {
            f.sound("block.note_block.bell", stands[lit][0], 2, stands[lit][1], 4f, 0.6f + 0.2f * lit);
            f.sound("block.note_block.chime", pos.x, 3, pos.z, 4f, 0.6f + 0.2f * lit);
            f.notice("Lamp " + ((t - showFrom) / LIT + 1) + ": " + NAMES[lit], 0xB0F0FF);
        }
        shown = lit;
        if (t == songOver()) f.notice("Now punch them in order!", 0x60FF80);
        if (t >= songOver()) lamps.declare(f);
        if (struckAt >= 0) {
            float x = stands[struckLamp][0], z = stands[struckLamp][1];
            if (lamps.broken("lamp" + struckLamp)) {
                out[struckLamp] = true;
                f.sound("block.note_block.bell", x, 2, z, 4f, 0.6f + 0.2f * struckLamp);
                f.particle("END_ROD", x, 1.8f, z, 16, 0.5f);
                if (striker != null) thaw(f, striker, 3);
            } else {
                // Wrong lamp: they all come back and the frost bites
                for (int i = 0; i < out.length; i++) out[i] = false;
                mistakes++;
                f.sound("block.note_block.bass", x, 2, z, 4f, 0.5f);
                f.notice("Wrong lamp! Start again", 0xFF8070);
                if (striker != null) chill(f, 10, striker.pos.x, striker.pos.z, 0.3f);
            }
            struckAt = -1;
        }
        if (t >= nextPulse) {
            pulse(act, t, pos.x, pos.z);
            nextPulse = t + Math.round(90 / speed);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (lamps == null || !id.startsWith("lamp") || now < songOver()) return;
        int which = Integer.parseInt(id.substring(4));
        if (out[which]) return;
        lamps.strikeInOrder(id, now);
        struckAt = now;
        struckLamp = which;
        striker = by;
    }

    @Override
    protected boolean done() {
        return lamps != null && lamps.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (lamps == null || done()) return Coach.NONE;
        if (t < songOver()) return Coach.go(me.pos.x, me.pos.z, "Watch the lamps");
        return lamps.coach(me, "Punch the next lamp");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        for (int i = 0; i < 3; i++) {
            float r = act.kind.equals("pulse") && act.set ? wave(seconds(act, t), i) : 0;
            if (r <= 0) f.bone(waves[i]).hide();
            else f.bone(waves[i]).at(act.origin.x, i == 1 ? 1.9f : 0, act.origin.z).scale(r, 1, r);
        }
        int lash = lashing(act, t);
        for (int i = 0; i < 4; i++) {
            if (lash < 0) f.bone(beams[i]).hide();
            else f.bone(beams[i]).at(act.origin.x, 0, act.origin.z)
                    .rotY(act.yaw + Math.PI / 2 * i + Math.PI / 4 * lash);
        }
        boolean job = working(act, t) && lamps != null;
        for (int i = 0; i < posts.length; i++) {
            if (!job) {
                f.bone(posts[i]).hide();
                f.bone(shines[i]).hide();
                continue;
            }
            float rise = -2.4f * (1 - smooth((t - act.go) / 12f));
            f.bone(posts[i]).at(stands[i][0], rise, stands[i][1]);
            if (singing(t) == i || out[i]) f.bone(shines[i]).at(stands[i][0], 0, stands[i][1]).rotY(t * 0.15);
            else f.bone(shines[i]).hide();
        }
    }
}
