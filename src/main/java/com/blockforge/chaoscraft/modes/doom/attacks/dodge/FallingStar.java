package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A dying star creeps up behind you. It flares, and only those looking straight at it are spared,
 * while the sparks it sheds crater the ground you are standing on: turn, watch, and step aside.
 */
public class FallingStar extends DoomZones {
    private static final float OUT = 14;
    private static final float HIGH = 6;

    private Bone star, halo, corona;
    private Bone[] sparks, marks;
    private float[][] places, craters;
    private int flares;

    @Override
    protected void build() {
        flares = Math.round(stage.option("flares"));
        places = new float[flares][];
        craters = new float[flares * 2][];
        star = bone();
        float s = stage.size();
        Kit.ball(star, "shroomlight", 1.2f * s, 0);
        for (int i = 0; i < 3; i++) {
            star.add(Kit.block("magma_block", 0, 0, 0, 1.9f * s, 1.9f * s, 1.9f * s).rotY(i * 0.55).rotX(i * 0.55));
        }
        halo = bone();
        corona = bone();
        for (int i = 0; i < 12; i++) {
            double a = Kit.TAU * i / 12;
            halo.add(Kit.block("orange_stained_glass", sin(a) * 2.3f * s, cos(a) * 2.3f * s, 0, 0.3f, 1.3f, 0.2f).rotZ(-a));
            corona.add(Kit.block(i % 2 == 0 ? "yellow_stained_glass" : "gold_block", sin(a) * 3.4f * s, cos(a) * 3.4f * s, 0,
                    0.22f, i % 2 == 0 ? 2.2f : 1.0f, 0.15f).rotZ(-a));
        }
        sparks = new Bone[2];
        marks = new Bone[2];
        for (int k = 0; k < 2; k++) {
            sparks[k] = bone();
            Kit.ball(sparks[k], "magma_block", 0.5f, 0);
            sparks[k].add(Kit.block("orange_stained_glass", 0, 0.8f, 0, 0.35f, 1.4f, 0.35f).rotY(0.7));
            marks[k] = bone();
            for (int i = 0; i < 8; i++) {
                double a = Kit.TAU * i / 8;
                marks[k].add(Kit.block("red_stained_glass", sin(a) * 1.7f * s, 0.06f, cos(a) * 1.7f * s, 1.25f * s, 0.1f, 0.22f).rotY(a));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private int flare(int i) {
        return stage.warn() + 24 + i * ticks(56);
    }

    private int lasts() {
        return ticks(stage.option("flare-ticks"));
    }

    private int moves(int i) {
        return Math.max(1, flare(i) - ticks(30));
    }

    private int locks(int crater) {
        int flare = flare(crater / 2);
        return crater % 2 == 0 ? flare - ticks(20) : flare;
    }

    private int lands(int crater) {
        int flare = flare(crater / 2);
        return crater % 2 == 0 ? flare + 2 : flare + ticks(20);
    }

    @Override
    public int duration() {
        return lands(flares * 2 - 1) + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < flares; i++) {
            if (places[i] != null && t >= flare(i) && t < flare(i) + lasts()) {
                hits.add(new Hit.Unseen(places[i][0], places[i][1], 0, 0, 30));
            }
        }
        for (int c = 0; c < craters.length; c++) {
            if (craters[c] != null && t >= lands(c) && t < lands(c) + 2) {
                hits.add(new Hit.Circle(craters[c][0], craters[c][1], 1.8f * stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFFCC33;
    }

    @Override
    protected void draw(int t, Frame f) {
        Actor who = stage.target;
        for (int i = 0; i < flares; i++) {
            if (t != moves(i)) continue;
            double behind = Math.atan2(who.facing.x, who.facing.z) + Math.PI + (stage.random.nextDouble() - 0.5) * 1.8;
            places[i] = new float[]{sin(behind) * OUT, cos(behind) * OUT};
            replan();
            sound(f, "block.amethyst_block.resonate", places[i][0], places[i][1], 3f, 0.6f);
            sound(f, "block.beacon.power_select", places[i][0], places[i][1], 3f, 0.6f);
        }
        for (int c = 0; c < craters.length; c++) {
            if (t != locks(c)) continue;
            craters[c] = Kit.within(who.pos.x + who.velocity.x * 6, who.pos.z + who.velocity.z * 6, 0, 0, 8.5f);
            replan();
            sound(f, "entity.blaze.shoot", craters[c][0], craters[c][1], 2f, 0.7f);
        }

        int now = 0;
        while (now < flares - 1 && t >= moves(now + 1)) now++;
        float x = 0, y = HIGH + 4, z = OUT + 3;
        if (places[now] != null) {
            float from0 = 0, from1 = OUT + 3;
            if (now > 0 && places[now - 1] != null) {
                from0 = places[now - 1][0];
                from1 = places[now - 1][1];
            }
            float u = smooth((t - moves(now)) / 10f);
            x = lerp(from0, places[now][0], u);
            z = lerp(from1, places[now][1], u);
            y = HIGH + sin(u * Math.PI) * 4;
        }
        int flare = flare(now);
        float build = clamp01((t - (flare - ticks(16))) / (float) ticks(16));
        boolean burning = t >= flare && t < flare + lasts();
        float swell = 1 + build * 0.35f + (burning ? 0.5f : 0) + sin(t * 0.5) * 0.05f;
        float face = Kit.angle(-x, -z);
        put(f, star, x, y, z).rotY(t * 0.07).rotX(t * 0.05).scale(swell * smooth(t / 14f));
        put(f, halo, x, y, z).rotY(face).rotZ(t * 0.05).scale(swell);
        Frame.State rays = put(f, corona, x, y, z).rotY(face).rotZ(-t * 0.11).scale(burning ? 1.6f : 0.2f + build);
        if (build <= 0) rays.hide();
        if (build > 0 && !burning && t < flare) {
            for (int i = 0; i < 4; i++) {
                double a = t * 0.6 + i * 1.57;
                float r = 4 * (1 - build) + 1;
                burst(f, "END_ROD", x + sin(a) * r * cos(face), y + cos(a) * r, z - sin(a) * r * sin(face), 1, 0);
            }
            if (t % Math.max(2, (flare - t) / 3) == 0) {
                sound(f, "block.note_block.chime", x, z, 3f, 0.6f + build * 1.2f);
            }
        }
        if (t == flare - ticks(16) && t > 0) f.notice("Look at the star!", 0xFFDD55);
        if (t == flare) {
            f.lightning(x, y - 4, z);
            sound(f, "entity.lightning_bolt.thunder", x, z, 3f, 1.4f);
            sound(f, "block.end_portal.spawn", who.pos.x, who.pos.z, 1f, 1.8f);
            burst(f, "FLASH", x, y, z, 1, 0);
        }
        if (burning && t % 2 == 0) burst(f, "END_ROD", x, y, z, 14, 2.5f);

        for (int k = 0; k < 2; k++) {
            // The pair that belongs to the flare now building
            int c = now * 2 + k;
            Frame.State spark = put(f, sparks[k], 0, 0, 0);
            Frame.State mark = put(f, marks[k], 0, 0, 0);
            if (craters[c] == null && k == 0 && now > 0) c = now * 2 - 1;
            if (craters[c] == null || t >= lands(c) + 2) {
                spark.hide();
                mark.hide();
                continue;
            }
            float u = clamp01((t - locks(c)) / (float) (lands(c) - locks(c)));
            mark.pos.set(craters[c][0], ground, craters[c][1]);
            mark.rotY(t * 0.08).scale(1.2f - u * 0.2f);
            spark.pos.set(lerp(x, craters[c][0], u * u), ground + lerp(y, 0.3f, u * u) + sin(u * Math.PI) * 5,
                    lerp(z, craters[c][1], u * u));
            spark.rotY(t * 0.4).rotX(t * 0.3);
            if (t == lands(c)) {
                sound(f, "entity.generic.explode", craters[c][0], craters[c][1], 2.5f, 1.2f);
                burst(f, "EXPLOSION", craters[c][0], 0.4f, craters[c][1], 4, 0.8f);
                burst(f, "LAVA", craters[c][0], 0.4f, craters[c][1], 12, 0.9f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
