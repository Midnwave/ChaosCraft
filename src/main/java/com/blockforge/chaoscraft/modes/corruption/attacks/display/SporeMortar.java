package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A toadstool bent into a mortar lobs spore bombs at the floor. Stand where one is coming down and
 * punch it back down its throat before it lands, while it coughs rot under your feet.
 */
public class SporeMortar extends BlightJob {
    private static final float MZ = 10, MY = 5.2f;

    private Bone stem, cap, roots, shell;
    private Bone[] puffs;
    private Tasks.Volley volley;
    private int needed, flight, pause, returned, patches;
    private float spotX, spotZ;
    private int fired = -1000, hit = -100;
    private final float[][] patch = new float[6][3];

    @Override
    protected void make() {
        needed = Math.round(stage.option("returns"));
        flight = Math.max(30, ticks(stage.option("flight-ticks")));
        pause = Math.max(10, ticks(stage.option("pause-ticks")));
        stem = bone();
        stem.add(Rot.box("mushroom_stem", 0, 1.2f, 0.4f, 2.4f, 2.4f, 2.4f));
        stem.add(Rot.box("mushroom_stem", 0, 3f, 0.1f, 1.9f, 1.8f, 1.9f).rotX(-0.25));
        stem.add(Rot.box("sculk", 0.9f, 1.4f, -0.5f, 0.9f, 1.6f, 0.9f).rotY(0.5));
        cap = bone();
        for (int ring = 0; ring < 3; ring++) {
            float radius = 2.6f - ring * 0.7f, y = ring * 0.55f;
            int pieces = 12 - ring * 2;
            for (int i = 0; i < pieces; i++) {
                double a = 2 * Math.PI * i / pieces;
                cap.add(Rot.box((i + ring) % 4 == 0 ? "shroomlight" : "warped_wart_block", sin(a) * radius, y, cos(a) * radius,
                        1.15f, 0.7f, 1.0f).rotY(a));
            }
        }
        cap.add(Rot.box("black_concrete", 0, 0.9f, 0, 1.8f, 0.5f, 1.8f));
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i;
            cap.add(Rot.box("crimson_hyphae", sin(a) * 1.05f, 1.25f, cos(a) * 1.05f, 0.9f, 0.5f, 0.45f).rotY(a));
        }
        roots = bone();
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i + 0.3;
            roots.add(Rot.beam("muddy_mangrove_roots", sin(a) * 1f, 0.9f, cos(a) * 1f, sin(a) * 3f, 0.05f, cos(a) * 3f, 0.45f));
            roots.add(Rot.box("brown_mushroom_block", sin(a) * 2.6f, 0.5f, cos(a) * 2.6f, 0.6f, 0.4f, 0.6f));
        }
        shell = bone();
        Rot.orb(shell, "warped_wart_block", 0, 0, 0, 0.55f);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i;
            shell.add(Rot.box("shroomlight", sin(a) * 0.55f, 0, cos(a) * 0.55f, 0.24f, 0.24f, 0.24f));
        }
        puffs = new Bone[patch.length];
        for (int i = 0; i < puffs.length; i++) {
            puffs[i] = bone();
            Rot.disc(puffs[i], "warped_wart_block", 1, 0.1f, 0.05f);
            puffs[i].add(Rot.box("warped_fungus", 0.3f, 0.35f, -0.2f, 0.7f, 0.7f, 0.7f));
        }
        for (float[] p : patch) p[2] = -1000;
    }

    @Override
    protected int window() {
        return 100 + needed * (Math.round(stage.option("flight-ticks")) + Math.round(stage.option("pause-ticks"))) * 2;
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected String task() {
        return "Punch the spore bombs back into the mortar.";
    }

    private void next(int launch) {
        double a = stage.random.nextDouble() * Math.PI * 2;
        float r = 3.8f + stage.random.nextFloat() * 1.4f;
        spotX = sin(a) * r;
        spotZ = cos(a) * r - 0.5f;
        volley = new Tasks.Volley(0, MY, MZ, spotX, spotZ, launch, flight, 0);
        fired = launch;
    }

    @Override
    protected void work(int t, Frame f) {
        if (volley == null) next(stage.warn());
        int back = volley.returned();
        if (volley.update(f, t)) {
            float radius = 2f * stage.size();
            f.hit(new Hit.Circle(spotX, spotZ, radius, 0, 2.6f));
            float[] p = patch[patches++ % patch.length];
            p[0] = spotX;
            p[1] = spotZ;
            p[2] = t;
            plan(t + 1, 46, new Hit.Circle(spotX, spotZ, radius * 0.8f, 0, 2));
            Rot.burst(f, spotX, 0.5f, spotZ, 1.2f);
            f.sound("block.slime_block.break", spotX, 0, spotZ, 3f, 0.6f);
            next(t + pause);
        } else if (volley.returned() > back) {
            returned++;
            hit = t;
            f.particle("EXPLOSION", 0, MY, MZ, 3, 0.8f);
            f.sound("entity.slime.hurt", 0, MY, MZ, 3f, 0.5f);
            if (returned < needed) next(t + pause);
        }
        int every = Math.max(notice() + 20, ticks(stage.option("cough-ticks")));
        if (t >= stage.warn() && (t - stage.warn()) % every == every / 2 && t + notice() < deadline()) {
            plan(t + notice(), 3, new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.5f * stage.size(), 0, 2.4f));
            f.sound("entity.slime.squish", 0, 4, MZ, 3f, 0.6f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals(Tasks.Volley.ID) && volley != null) volley.strike(now);
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 20f);
        float sink = -8 * (1 - rise);
        float recoil = t - fired >= 0 && t - fired < 10 ? sin((t - fired) / 10f * Math.PI) : 0;
        float wobble = t - hit < 16 ? sin(t * 1.6) * (1 - (t - hit) / 16f) * 0.3f : 0;
        float wilt = succeeded() ? smooth((t - succeededAt()) / 24f) : 0;
        Rot.pose(f, roots).at(0, sink * 0.3f, MZ);
        Rot.pose(f, stem).at(wobble, sink - wilt * 1.5f, MZ).scale(1, 1 - 0.25f * recoil - 0.3f * wilt, 1);
        Rot.pose(f, cap).at(wobble * 2, MY - 1.4f + sink - recoil * 0.8f - wilt * 3, MZ - 0.6f)
                .rotX(-0.55 - recoil * 0.2 - wilt * 0.6).rotZ(wobble).scale(1 - 0.05f * returned);
        boolean flying = volley != null && !succeeded() && t < deadline() && volley.flying(t);
        if (flying) {
            float[] at = volley.at(t);
            Rot.pose(f, shell).at(at[0], at[1], at[2]).rotX(t * 0.3).rotY(t * 0.2);
            f.particle("WARPED_SPORE", at[0], at[1], at[2], 8, 0.5f);
            f.prop("core", "item:slime_ball", at[0], at[1] - 0.2f, at[2], t * 0.4f, 1.6f);
            if (!volley.returning() && t % 4 == 0) Rot.ringDust(f, Rot.SICK, spotX, spotZ, 2f * stage.size(), 0.1f, 14);
        } else {
            f.bone(shell).hide();
        }
        if (flying && t == fired) f.sound("entity.firework_rocket.launch", 0, MY, MZ, 3f, 0.5f);
        for (int i = 0; i < puffs.length; i++) {
            int age = t - (int) patch[i][2];
            if (age > 46 || succeeded()) {
                f.bone(puffs[i]).hide();
                continue;
            }
            float r = 1.6f * stage.size() * smooth(age / 6f);
            Rot.pose(f, puffs[i]).at(patch[i][0], 0, patch[i][1]).scale(Math.max(0.1f, r), 1, Math.max(0.1f, r));
            if (t % 4 == 0) f.particle("WARPED_SPORE", patch[i][0], 0.8f, patch[i][1], 12, 1.2f);
        }
        if (t % 8 == 0 && !succeeded()) f.particle("CRIMSON_SPORE", 0, MY + 1, MZ - 0.6f, 12, 2f);
        if (t == 1) f.sound("block.fungus.break", 0, 2, MZ, 3f, 0.5f);
    }

    @Override
    protected boolean done() {
        return returned >= needed;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (volley == null) return Coach.NONE;
        return volley.coach(me, t, "Punch it back!");
    }
}
