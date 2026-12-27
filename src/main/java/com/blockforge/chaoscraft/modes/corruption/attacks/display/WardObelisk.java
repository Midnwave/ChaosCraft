package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A warding obelisk the rot has nearly taken. Stand in its ward circle until it is charged, then in
 * the next, hopping the pulses it throws and stepping out when its stones shear off above you.
 */
public class WardObelisk extends BlightJob {
    private static final float OZ = 6;
    private static final float[][] PLACES = {{-4.6f, 6}, {4.6f, 6}, {0, 10.6f}, {-3.4f, 2.6f}, {3.4f, 2.6f}};
    private static final float RADIUS = 1.7f;

    private Tasks.Charge[] wards;
    private Bone obelisk, cap, stone;
    private Bone[] rings, fills, waves, runes;
    private int count, hold, at, fed = -100, dropAt = -1000;
    private float dropX, dropZ;

    @Override
    protected void make() {
        count = Math.round(stage.option("wards"));
        hold = Math.round(stage.option("hold-ticks"));
        float[][] places = PLACES.clone();
        for (int i = places.length - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            float[] swap = places[i];
            places[i] = places[k];
            places[k] = swap;
        }
        wards = new Tasks.Charge[count];
        rings = new Bone[count];
        fills = new Bone[count];
        for (int i = 0; i < count; i++) {
            wards[i] = new Tasks.Charge(places[i][0], places[i][1], RADIUS, hold);
            rings[i] = bone();
            Rot.hoop(rings[i], "amethyst_block", RADIUS, 16, 0.18f, 0.1f, 0.07f);
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + 0.78;
                rings[i].add(Rot.box("end_rod", sin(a) * RADIUS, 0.5f, cos(a) * RADIUS, 0.3f, 0.9f, 0.3f));
            }
            fills[i] = bone();
            Rot.disc(fills[i], "sea_lantern", 1, 0.08f, 0.04f);
        }
        obelisk = bone();
        obelisk.add(Rot.box("polished_blackstone", 0, 0.4f, 0, 2.8f, 0.8f, 2.8f));
        obelisk.add(Rot.box("polished_blackstone_bricks", 0, 1.9f, 0, 1.9f, 2.4f, 1.9f));
        obelisk.add(Rot.box("deepslate_tiles", 0, 4.2f, 0, 1.55f, 2.4f, 1.55f));
        obelisk.add(Rot.box("polished_blackstone", 0, 6.3f, 0, 1.2f, 2.0f, 1.2f));
        runes = new Bone[3];
        for (int i = 0; i < 3; i++) {
            runes[i] = bone();
            float y = 2 + i * 1.9f, w = 1.5f - i * 0.2f;
            Rot.hoop(runes[i], "crying_obsidian", w, 8, 0.2f, 0.25f, y);
            for (int k = 0; k < 3; k++) {
                runes[i].add(Rot.beam("sculk_vein[down=true]", w * (k - 1) * 0.6f, y - 1.1f, -w * 0.8f,
                        w * (k - 1) * 0.3f, y, -w * 0.75f, 0.14f));
            }
        }
        cap = bone();
        cap.add(Rot.box("crying_obsidian", 0, 0, 0, 0.9f, 0.9f, 0.9f).rotX(0.78).rotZ(0.6));
        cap.add(Rot.box("amethyst_block", 0, 0.7f, 0, 0.35f, 0.7f, 0.35f));
        stone = bone();
        stone.add(Rot.box("deepslate", 0, 0, 0, 1.7f, 1.3f, 1.5f).rotY(0.4));
        stone.add(Rot.box("sculk", 0.3f, 0.7f, -0.2f, 1f, 0.6f, 1f).rotY(1.1));
        stone.add(Rot.box("crying_obsidian", -0.5f, -0.6f, 0.3f, 0.6f, 0.6f, 0.6f).rotZ(0.6));
        waves = new Bone[2];
        for (int w = 0; w < 2; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "crying_obsidian", 1, 24, 0.07f, 0.35f, 0.18f);
        }

        int beat = Math.max(20, ticks(stage.option("pulse-ticks")));
        float speed = 0.28f * stage.speed();
        for (int start = stage.warn() + 14; start < deadline(); start += beat) {
            for (int t = 0; t < 17 / speed && start + t < deadline(); t++) {
                plan(start + t, 1, new Hit.Ring(0, OZ, 1.4f + t * speed, 0.5f * stage.size(), 0, 0.4f));
            }
        }
    }

    @Override
    protected int window() {
        // Charging takes as long at any speed, so only the walking is hurried
        return Math.round(count * hold * stage.speed()) + count * 90 + 120;
    }

    @Override
    protected String task() {
        return "Stand in the ward until it is charged.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (at >= count) return;
        if (wards[at].update(stage.actors)) fed = t;
        int every = Math.max(notice() + 30, ticks(90));
        if (t >= stage.warn() && (t - stage.warn()) % every == 20 && t + notice() < deadline()) {
            dropX = wards[at].x;
            dropZ = wards[at].z;
            dropAt = t + notice();
            plan(dropAt, 3, new Hit.Circle(dropX, dropZ, 2.1f * stage.size(), 0, 3));
            f.sound("block.deepslate.break", dropX, 6, dropZ, 3f, 0.6f);
        }
        if (wards[at].full()) {
            f.sound("block.beacon.activate", wards[at].x, 1, wards[at].z, 3f, 1.2f + at * 0.15f);
            f.particle("END_ROD", wards[at].x, 1.5f, wards[at].z, 40, 1.2f);
            at++;
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 22f);
        float sink = -8 * (1 - rise);
        Rot.pose(f, obelisk).at(0, sink, OZ);
        for (int i = 0; i < 3; i++) {
            Rot.pose(f, runes[i]).at(0, sink, OZ).rotY(t * 0.02 * (i % 2 == 0 ? 1 : -1) + i);
        }
        Rot.pose(f, cap).at(0, sink + 8.2f + 0.3f * sin(t * 0.1), OZ).rotY(t * 0.06 + at * 2);
        for (int i = 0; i < count; i++) {
            Tasks.Charge ward = wards[i];
            boolean live = i == at && !succeeded();
            if (!live && i >= at && !succeeded()) {
                f.bone(rings[i]).hide();
                f.bone(fills[i]).hide();
                continue;
            }
            Rot.pose(f, rings[i]).at(ward.x, live ? 0 : -0.4f, ward.z).rotY(t * 0.03);
            float fill = Math.max(0.05f, RADIUS * ward.fraction());
            Rot.pose(f, fills[i]).at(ward.x, 0, ward.z).scale(fill, 1, fill);
            if (live && t % 5 == 0) {
                Rot.ringDust(f, t - fed <= 1 ? Rot.SICK : Rot.WHITE, ward.x, ward.z, RADIUS, 0.3f, 18);
                Rot.trail(f, Rot.SOUL, ward.x, ward.z, 0, OZ, 1.5f, 10);
            }
            if (live && t - fed <= 1 && t % 8 == 0) f.sound("block.note_block.chime", ward.x, 1, ward.z, 2f, 0.6f + ward.fraction());
        }
        if (at < count && t <= dropAt && dropAt - t <= notice()) {
            float fall = smooth((t - (dropAt - 10)) / 10f);
            Rot.pose(f, stone).at(dropX, lerp(7.5f, 0.6f, fall * fall), dropZ).rotY(t * 0.05);
            if (t % 4 == 0) f.particle("ASH", dropX, 4, dropZ, 10, 0.8f);
            if (t == dropAt) Rot.boom(f, dropX, 0.5f, dropZ);
        } else {
            f.bone(stone).hide();
        }
        int slot = 0;
        for (int w = 0; w < 2; w++) f.bone(waves[w]).hide();
        if (!succeeded()) {
            for (Hit hit : planned(t)) {
                if (hit instanceof Hit.Ring ring && slot < waves.length) {
                    Rot.pose(f, waves[slot++]).at(0, 0, OZ).scale(ring.radius(), 1, ring.radius());
                    if (ring.radius() < 1.4f + 0.3f * stage.speed()) f.sound("block.respawn_anchor.charge", 0, 1, OZ, 3f, 0.6f);
                }
            }
        }
        if (succeeded() && t == succeededAt()) {
            f.particle("END_ROD", 0, 8, OZ, 80, 2f);
            f.lightning(0, 8, OZ);
        }
        if (t % 10 == 0 && !succeeded()) f.particle("SCULK_SOUL", 0, 7.5f, OZ, 2, 0.6f);
    }

    @Override
    protected boolean done() {
        return at >= count;
    }

    @Override
    protected Coach job(int t, Actor me) {
        return at >= count ? Coach.NONE : wards[at].coach("Stand in the ward");
    }
}
