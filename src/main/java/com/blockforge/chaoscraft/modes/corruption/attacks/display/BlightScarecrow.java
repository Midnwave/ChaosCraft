package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The scarecrow woke up wrong. It spins with its arms out: high arms are ducked under, and when it
 * stoops to drag them along the ground they are hopped. It lobs lanterns at you all the while.
 */
public class BlightScarecrow extends Blight {
    private static final float CZ = 6;
    private static final int REST = 18;

    private final Nimble nimble = new Nimble();
    private Bone post, crossbar, head;
    private Bone[] pumpkins;
    private int active, phase, every, volley;
    private float omega, start;
    private boolean firstHigh;
    private final float[][] lob = new float[3][2];
    private int lobbed = -1000;

    @Override
    protected void build() {
        active = Math.round(stage.option("spin-ticks"));
        phase = Math.max(50, ticks(90));
        every = Math.max(notice() + 8, ticks(stage.option("lob-ticks")));
        volley = Math.round(stage.option("lanterns"));
        omega = 0.07f * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        start = stage.random.nextFloat() * 6.283f;
        firstHigh = stage.random.nextBoolean();

        post = bone();
        post.add(Rot.box("stripped_dark_oak_log", 0, 2.2f, 0, 0.6f, 4.4f, 0.6f));
        post.add(Rot.box("black_wool", 0, 2.9f, 0, 1.5f, 1.6f, 0.9f));
        post.add(Rot.box("brown_wool", 0.2f, 1.9f, 0.1f, 1.2f, 0.9f, 0.8f).rotY(0.3));
        post.add(Rot.box("hay_block", 0, 3.85f, 0, 1.2f, 0.5f, 1.0f));
        for (int i = 0; i < 5; i++) {
            double a = 2 * Math.PI * i / 5;
            post.add(Rot.beam("muddy_mangrove_roots", 0, 0.7f, 0, sin(a) * 1.8f, 0, cos(a) * 1.8f, 0.35f));
        }
        head = bone();
        head.add(Rot.box("carved_pumpkin", 0, 0, 0, 1.3f, 1.3f, 1.3f));
        head.add(Rot.box("black_wool", 0, 0.75f, 0, 2.0f, 0.2f, 2.0f));
        head.add(Rot.box("black_wool", 0, 1.25f, -0.1f, 1.0f, 0.9f, 1.0f).rotZ(0.15));
        head.add(Rot.box("shroomlight", -0.28f, 0.15f, 0.66f, 0.28f, 0.22f, 0.08f));
        head.add(Rot.box("shroomlight", 0.28f, 0.15f, 0.66f, 0.28f, 0.22f, 0.08f));
        crossbar = bone();
        for (int side = -1; side <= 1; side += 2) {
            crossbar.add(Rot.box("oak_log[axis=z]", 0, 0, side * 4.8f, 0.34f, 0.34f, 9.4f));
            for (int i = 0; i < 4; i++) {
                crossbar.add(Rot.box(i % 2 == 0 ? "black_wool" : "gray_wool", 0, -0.02f, side * (2.6f + i * 1.9f), 0.5f, 0.42f, 1.0f));
            }
            for (int i = -1; i <= 1; i++) {
                crossbar.add(Rot.box("hay_block", i * 0.3f, 0, side * 9.7f, 0.18f, 0.18f, 0.9f).rotY(i * 0.3 * side));
            }
        }
        pumpkins = new Bone[3];
        for (int i = 0; i < 3; i++) {
            pumpkins[i] = bone();
            pumpkins[i].add(Rot.box("jack_o_lantern", 0, 0, 0, 0.9f, 0.9f, 0.9f));
            pumpkins[i].add(Rot.box("warped_stem", 0, 0.55f, 0, 0.18f, 0.3f, 0.18f));
        }

        int warn = stage.warn();
        for (int t = warn; t < warn + active; t++) {
            if (!spinning(t)) continue;
            float a = angle(t);
            boolean high = high(t);
            float dx = sin(a), dz = cos(a);
            plan(t, 1, new Hit.Lane(-dx * 10, CZ - dz * 10, dx * 10, CZ + dz * 10, 0.45f, high ? 1.55f : 0, high ? 3 : 0.4f));
        }
        yard(Fence.ring(0, CZ, 2.8f, 9.6f));
    }

    private boolean spinning(int t) {
        int since = t - stage.warn();
        return since >= 0 && since % phase >= REST;
    }

    private boolean high(int t) {
        return ((Math.max(0, t - stage.warn()) / phase) % 2 == 0) == firstHigh;
    }

    /** It only turns while it is spinning, and turns the other way each time. */
    private float angle(int t) {
        int since = Math.max(0, t - stage.warn());
        float a = start;
        int phases = since / phase;
        for (int i = 0; i < phases; i++) a += (i % 2 == 0 ? 1 : -1) * omega * (phase - REST);
        a += (phases % 2 == 0 ? 1 : -1) * omega * Math.max(0, since % phase - REST);
        return a;
    }

    @Override
    public int duration() {
        return stage.warn() + active + 25;
    }

    @Override
    protected void paint(int t, Frame f) {
        int warn = stage.warn();
        float rise = smooth(t / 24f);
        float leave = smooth((t - warn - active) / 18f);
        float sink = -8 * (1 - rise) - 8 * leave;
        boolean running = t >= warn && t < warn + active;
        int since = t - warn - 6;
        if (since >= 0 && since % every == 0 && t + notice() < warn + active) {
            lobbed = t;
            for (int i = 0; i < volley; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                lob[i][0] = stage.target.pos.x + (i == 0 ? 0 : sin(a) * 3.2f);
                lob[i][1] = stage.target.pos.z + (i == 0 ? 0 : cos(a) * 3.2f);
                plan(t + notice(), 3, new Hit.Circle(lob[i][0], lob[i][1], 1.6f * stage.size(), 0, 2.4f));
            }
            f.sound("entity.evoker.cast_spell", 0, 5, CZ, 3f, 0.7f);
        }
        // Stoops until its arms drag, or stands up with them at head height
        float now = high(t) ? 2.25f : 0.34f;
        float before = high(t - REST) ? 2.25f : 0.34f;
        float change = t < warn ? 1 : smooth(((t - warn) % phase) / (float) REST);
        float height = lerp(before, now, change);
        Rot.pose(f, post).at(0, sink, CZ).scale(1, 0.75f + 0.25f * height / 2.25f, 1);
        Rot.pose(f, crossbar).at(0, height + sink, CZ).rotY(angle(t));
        float face = (float) Math.atan2(stage.target.pos.x, stage.target.pos.z - CZ);
        Rot.pose(f, head).at(0, 2.6f + height * 0.9f + sink, CZ).rotY(face).rotZ(0.15 * sin(t * 0.13));
        for (int i = 0; i < 3; i++) {
            int flight = t - lobbed;
            if (i >= volley || flight < 0 || flight > notice()) {
                f.bone(pumpkins[i]).hide();
                continue;
            }
            float p = flight / (float) notice();
            Rot.pose(f, pumpkins[i]).at(lerp(0, lob[i][0], p), lerp(4.5f, 0.45f, p) + sin(p * Math.PI) * 5,
                    lerp(CZ, lob[i][1], p)).rotX(t * 0.25).rotZ(t * 0.17);
            f.particle("FLAME", lerp(0, lob[i][0], p), lerp(4.5f, 0.45f, p) + sin(p * Math.PI) * 5,
                    lerp(CZ, lob[i][1], p), 2, 0.2f);
            if (flight == notice()) Rot.boom(f, lob[i][0], 0.4f, lob[i][1]);
        }
        for (int i = 0; i < 6; i++) {
            float a = t * 0.06f + i * 1.05f;
            f.prop("crow" + i, "mob:bat", sin(a) * 4, 7 + sin(t * 0.1 + i) - leave * 4, CZ + cos(a) * 4, a * 57.3f + 90, 1.4f);
        }
        if (running && !spinning(t) && t % 4 == 0) {
            f.dust(high(t) ? Rot.SOUL : Rot.BLOOD, 0, 6, CZ, 14, 1.2f, 1.8f);
        }
        if (running && (t - warn) % phase == 0) {
            f.notice(high(t) ? "ARMS HIGH: SNEAK" : "ARMS LOW: JUMP", high(t) ? Rot.SOUL : Rot.BLOOD);
            f.sound("block.wooden_trapdoor.open", 0, 3, CZ, 4f, 0.5f);
        }
        if (running && spinning(t) && t % 6 == 0) {
            float a = angle(t);
            f.particle("SWEEP_ATTACK", sin(a) * 7, height, CZ + cos(a) * 7, 1, 0);
            f.particle("SWEEP_ATTACK", -sin(a) * 7, height, CZ - cos(a) * 7, 1, 0);
            f.sound("entity.phantom.flap", sin(a) * 6, height, CZ + cos(a) * 6, 1.5f, 0.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return nimble.advise(t, me, this::at, fence(t), Coach.NONE);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
