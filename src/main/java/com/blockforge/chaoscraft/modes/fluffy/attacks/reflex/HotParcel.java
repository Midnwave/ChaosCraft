package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * Pass the parcel, the hard way. A teddy lobs presents at you: punch a plain one as it drops and back it
 * goes. The ones with a lit red fuse are rigged, so leave those alone and get out from under.
 */
final class HotParcel extends Reflex {
    private Bone teddy, arm, plain, plainLid, rigged, riggedLid, spark;
    private int parcels, flight, slot;
    private float wide, homeX, homeZ;
    private boolean[] trap;
    private float[][] drops;
    private int[] caught;
    private float[][] from;
    private int lastShown;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        parcels = Math.round(stage.option("parcels"));
        flight = Math.max(22, beat(stage.option("flight")));
        slot = flight + 22;
        wide = 1.6f * size;
        end = stage.warn() + parcels * slot + 8;
        trap = new boolean[parcels];
        drops = new float[parcels][];
        caught = new int[parcels];
        from = new float[parcels][];
        float share = stage.option("rigged") / 100;
        for (int i = 1; i < parcels; i++) trap[i] = stage.random.nextFloat() < share;
        homeX = 0;
        homeZ = yard() + 1.8f;

        teddy = bone();
        FluffyShapes.ball(teddy, "brown_wool", 0, 1.0f, 0, 1.2f);
        FluffyShapes.ball(teddy, "white_terracotta", 0, 0.95f, 0.7f, 0.7f);
        FluffyShapes.teddyHead(teddy, 2.85f, 0.85f, "brown_wool", "white_terracotta");
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.ball(teddy, "brown_wool", s * 0.9f, 0.45f, 0.7f, 0.5f);
        }
        FluffyShapes.add(teddy, "red_concrete", 0, 2.1f, 0.6f, 0.9f, 0.3f, 0.5f);
        FluffyShapes.add(teddy, "brown_wool", -1.3f, 1.4f, 0.2f, 0.55f, 1.1f, 0.55f);
        arm = bone();
        FluffyShapes.add(arm, "brown_wool", 0, 0.65f, 0, 0.55f, 1.3f, 0.55f);
        FluffyShapes.ball(arm, "brown_wool", 0, 1.35f, 0, 0.38f);
        plain = bone();
        plainLid = bone();
        FluffyShapes.gift(plain, plainLid, 1.2f, "light_blue_concrete", "yellow_concrete");
        rigged = bone();
        riggedLid = bone();
        FluffyShapes.gift(rigged, riggedLid, 1.2f, "purple_concrete", "red_concrete");
        spark = bone();
        FluffyShapes.add(spark, "black_concrete", 0, 0.2f, 0, 0.12f, 0.45f, 0.12f);
        FluffyShapes.add(spark, "shroomlight", 0, 0.55f, 0, 0.35f, 0.35f, 0.35f);
    }

    private int launch(int i) {
        return stage.warn() + i * slot;
    }

    private float[] spot(int i, float p) {
        float[] to = drops[i];
        return new float[]{lerp(homeX, to[0], p), lerp(3.0f, 1.0f, p) + sin(Math.PI * p) * 2.2f,
                lerp(homeZ, to[1], p)};
    }

    @Override
    protected void play(int t, Frame f) {
        lastShown = t;
        if (t == 4) f.notice("Punch the parcels back. NOT the fizzing ones!", 0xFFE66D);
        float rise = -5 * (1 - smooth(t / 16f));
        int i = t < stage.warn() ? -1 : Math.min(parcels - 1, (t - stage.warn()) / slot);
        int d = i < 0 ? -1 : t - launch(i);
        if (i >= 0 && d == 0) {
            float[] to = leading(stage.target, flight / 2, 0.4f);
            drops[i] = to;
            int n = i;
            plan(launch(n) + flight, launch(n) + flight + 3,
                    tick -> caught[n] > 0 ? null : new Hit.Circle(to[0], to[1], wide, 0, 3));
            f.notice(trap[i] ? "FIZZZ... don't touch!" : "Catch!", trap[i] ? 0xFF4040 : 0x70D8FF);
            f.sound("entity.snowball.throw", homeX, 3, homeZ, 4f, 0.6f);
            if (trap[i]) f.sound("entity.tnt.primed", homeX, 3, homeZ, 4f, 1.3f);
        }

        // The throwing arm, and a wobble when a parcel comes back
        boolean bonk = false;
        for (int n = 0; n < parcels; n++) {
            int back = caught[n] > 0 ? t - caught[n] : -1;
            if (back >= 8 && back < 18) bonk = true;
        }
        f.bone(teddy).at(homeX, rise, homeZ).rotY(Math.PI).rotZ(bonk ? sin(t * 1.6) * 0.18 : 0);
        float swing = d >= 0 && d < 6 ? 1.9f - d * 0.25f : d >= flight + 8 ? -0.9f : 0.4f;
        f.bone(arm).at(homeX - 1.15f, rise + 2.0f, homeZ).rotY(Math.PI).rotX(swing);

        Frame.State box = f.bone(plain).hide(), lid = f.bone(plainLid).hide();
        Frame.State bad = f.bone(rigged).hide(), badLid = f.bone(riggedLid).hide();
        Frame.State fuse = f.bone(spark).hide();
        if (i < 0 || drops[i] == null) return;
        Frame.State shell = trap[i] ? bad : box, cap = trap[i] ? badLid : lid;
        float x, y, z;
        if (caught[i] > 0) {
            int back = t - caught[i];
            if (back > 9) return;
            float p = back / 9f;
            x = lerp(from[i][0], homeX, p);
            y = lerp(from[i][1], 2.8f, p) + sin(Math.PI * p) * 1.5f;
            z = lerp(from[i][2], homeZ, p);
            if (back == 9) {
                f.sound("block.note_block.cow_bell", homeX, 3, homeZ, 4f, 1.2f);
                f.particle("HEART", homeX, rise + 4.2f, homeZ, 8, 0.7f);
                FluffyShapes.confetti(f, homeX, 3, homeZ, 0.8f, 5);
            }
        } else {
            if (d >= flight) {
                if (d == flight) {
                    float[] to = drops[i];
                    f.sound("entity.generic.explode", to[0], 0.5f, to[1], 2.5f, trap[i] ? 0.8f : 1.4f);
                    f.particle(trap[i] ? "EXPLOSION" : "POOF", to[0], 0.6f, to[1], 14, wide * 0.5f);
                    FluffyShapes.confetti(f, to[0], 1, to[1], wide * 0.6f, 5);
                }
                return;
            }
            float p = (d + 1f) / flight;
            float[] at = spot(i, p);
            x = at[0];
            y = at[1];
            z = at[2];
            mark(t, f, trap[i] ? 0xFF2030 : 0x40C0FF, new Hit.Circle(drops[i][0], drops[i][1], wide, 0, 3));
            if (d > 0 && d % 6 == 0) f.sound("block.note_block.hat", x, y, z, 4f, 0.8f + p);
            if (p >= 0.68f) {
                f.target("parcel" + i, x, y, z, 1.0f);
                if (!trap[i] && t % 2 == 0) f.particle("ELECTRIC_SPARK", x, y + 0.7f, z, 6, 0.6f);
            }
        }
        shell.visible = true;
        cap.visible = true;
        shell.at(x, y - 0.6f, z).rotY(t * 0.25);
        cap.at(x, y - 0.6f + 1.2f, z).rotY(t * 0.25);
        if (trap[i]) {
            fuse.visible = true;
            fuse.at(x, y + 0.8f, z).scale(1 + sin(t * 2.5) * 0.25f);
            f.particle("SMOKE", x, y + 1.5f, z, 3, 0.15f);
            f.particle("FLAME", x, y + 1.35f, z, 2, 0.1f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int i = 0; i < parcels; i++) {
            if (!id.equals("parcel" + i) || caught[i] > 0 || drops[i] == null) continue;
            // Punched out of the air: a rigged one goes off in your face
            int now = lastShown;
            float p = clamp01((now - launch(i) + 1f) / flight);
            from[i] = spot(i, p);
            caught[i] = Math.max(1, now);
            replan();
            if (trap[i]) {
                plan(now + 12, now + 15, new Hit.Circle(by.pos.x, by.pos.z, wide, 0, 3));
                from[i] = new float[]{by.pos.x, 1.4f, by.pos.z};
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = Math.floorDiv(t - stage.warn(), slot);
        if (i < 0 || i >= parcels || drops[i] == null || caught[i] > 0 || t - launch(i) > flight + 3) {
            return Coach.NONE;
        }
        float[] to = drops[i];
        if (!trap[i]) {
            Coach stay = Coach.go(to[0], to[1], "Punch it back!");
            return t - launch(i) >= flight * 0.68f ? stay.striking("parcel" + i) : stay;
        }
        float clear = wide + 0.8f;
        if (me.distanceXZ(to[0], to[1]) >= clear) return Coach.NONE.saying("Leave that one");
        float[] away = nearest(me, (x, z) -> Math.hypot(x - to[0], z - to[1]) >= clear + 0.1f
                && Math.hypot(x, z) <= yard() - 0.3f, 10);
        return away == null ? Coach.NONE : Coach.run(away[0], away[1], "Rigged! Get clear");
    }
}
