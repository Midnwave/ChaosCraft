package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Drowned galleons sail through the arena on a sea that is not there. Keep clear of their hulls, and
 * when their guns run out, jump the low shot and step off the lines of the rest.
 */
final class GhostArmada extends ZoneScript {
    private static final float YARD = 10, RUN = 30;
    private static final int GUNS = 3, SHOT = 26;

    private static final class Voyage {
        int enters, fires;
        float x, way;
        /** Which side the broadside is fired from: toward the player. */
        float aim = 1;
        boolean aimed;
        final float[] gunZ = new float[GUNS];
        int low;
    }

    private final Bone[] ships = new Bone[2];
    private final Bone[] balls = new Bone[GUNS * 2];
    private final Bone[] lines = new Bone[GUNS * 2];
    private final List<Voyage> voyages = new ArrayList<>();
    private float sail;

    @Override
    protected void build() {
        int count = Math.round(stage.option("ships"));
        int gap = Math.max(40, Math.round(stage.option("gap-ticks") / stage.speed()));
        sail = 0.2f * Math.min(1.4f, stage.speed());
        for (int i = 0; i < count; i++) {
            Voyage voyage = new Voyage();
            voyage.enters = 6 + i * gap;
            voyage.way = i % 2 == 0 ? 1 : -1;
            voyage.fires = voyage.enters + stage.warn() + 22;
            voyage.low = stage.random.nextInt(GUNS);
            voyages.add(voyage);
        }
        for (int i = 0; i < ships.length; i++) ships[i] = ship(i == 0 ? "dark_oak_planks" : "warped_planks",
                i == 0 ? "light_blue_stained_glass" : "white_stained_glass");
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone();
            Lunar.orb(balls[i], "crying_obsidian", 0.4f, 0, 0, 0);
            balls[i].add(Lunar.box("light_blue_stained_glass", 0, 0, -0.55f, 0.4f, 0.4f, 0.6f));
            balls[i].add(Lunar.box("blue_stained_glass", 0, 0, -1.05f, 0.24f, 0.24f, 0.5f));
            lines[i] = Lunar.link(bone(), "red_stained_glass", 0.08f);
        }
        rail(fence(0));
    }

    /** A galleon with its bow toward +z. */
    private Bone ship(String plank, String canvas) {
        Bone ship = bone();
        for (int i = -3; i <= 3; i++) {
            float wide = 2.4f - Math.abs(i) * Math.abs(i) * 0.17f;
            ship.add(Lunar.box(plank, 0, 0.45f, i * 0.9f, wide, 0.9f, 0.92f));
            ship.add(Lunar.box("oxidized_copper", -wide / 2, 1.05f, i * 0.9f, 0.18f, 0.34f, 0.9f));
            ship.add(Lunar.box("oxidized_copper", wide / 2, 1.05f, i * 0.9f, 0.18f, 0.34f, 0.9f));
        }
        ship.add(Lunar.box(plank, 0, 1.4f, -2.7f, 1.8f, 1f, 1.4f));
        ship.add(Lunar.box("soul_lantern", 0.7f, 2.2f, -3.2f, 0.45f, 0.45f, 0.45f));
        ship.add(Lunar.box("soul_lantern", -0.7f, 2.2f, -3.2f, 0.45f, 0.45f, 0.45f));
        ship.add(Lunar.box(plank, 0, 1f, 3.8f, 0.18f, 0.18f, 1.6f).rotX(-0.35));
        for (int m = 0; m < 2; m++) {
            float z = m == 0 ? 1.2f : -1.2f;
            ship.add(Lunar.box("stripped_dark_oak_log", 0, 3.6f, z, 0.24f, 5.4f, 0.24f));
            for (int s = 0; s < 3; s++) {
                float w = 3f - s * 0.6f;
                ship.add(Lunar.box(canvas, 0, 2.6f + s * 1.35f, z + 0.3f, w, 1.05f, 0.1f).rotX(0.16));
                ship.add(Lunar.box("stripped_dark_oak_log", 0, 3.2f + s * 1.35f, z + 0.14f, w + 0.3f, 0.12f, 0.12f));
            }
        }
        for (int i = -1; i <= 1; i++) {
            ship.add(Lunar.box("blackstone", -1.25f, 0.6f, i * 1.6f, 0.5f, 0.34f, 0.34f));
            ship.add(Lunar.box("blackstone", 1.25f, 0.6f, i * 1.6f, 0.5f, 0.34f, 0.34f));
        }
        return ship;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return voyages.getLast().enters + Math.round(RUN / sail) + 10;
    }

    private float shipZ(Voyage voyage, int t) {
        return voyage.way * (-RUN / 2 + (t - voyage.enters) * sail);
    }

    private boolean sailing(Voyage voyage, int t) {
        float z = shipZ(voyage, t);
        return voyage.aimed && t >= voyage.enters && Math.abs(z) <= RUN / 2;
    }

    /** How far a shot has flown from the ship, or below zero before it is fired. */
    private float flown(Voyage voyage, int t) {
        int since = t - voyage.fires;
        return since < 0 || since > SHOT ? -1 : since * 0.85f;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Voyage voyage : voyages) {
            boolean here = sailing(voyage, t);
            hits.add(here && Math.abs(shipZ(voyage, t)) < YARD + 3
                    ? new Hit.Rect(voyage.x, shipZ(voyage, t), 1.3f, 3.4f, 0, 0, 4)
                    : new Hit.Rect(0, -1000, 0, 0, 0, 0, 0));
            float flown = flown(voyage, t);
            for (int g = 0; g < GUNS; g++) {
                if (flown < 0 || !voyage.aimed) {
                    hits.add(new Hit.Circle(0, -1000, 0, 0, 0));
                    continue;
                }
                float x = voyage.x + voyage.aim * (1.5f + flown);
                hits.add(new Hit.Circle(x, voyage.gunZ[g], 0.65f * stage.size(), 0, g == voyage.low ? 0.7f : 2.2f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int v = 0; v < voyages.size(); v++) {
            Voyage voyage = voyages.get(v);
            if (t == voyage.enters && !voyage.aimed) {
                // Sails past a few blocks to one side of where you are
                float px = stage.target.pos.x;
                float side = px > 0.5f ? -1 : px < -0.5f ? 1 : v % 4 < 2 ? 1 : -1;
                voyage.x = Math.max(-7, Math.min(7, px + side * 4.5f));
                voyage.aimed = true;
                replan();
                f.sound("block.bell.resonate", voyage.x, 3, -voyage.way * 10, 4f, 0.5f);
            }
            if (t == voyage.fires - stage.warn() && voyage.aimed) {
                // Led a little ahead of a player on the move
                float lead = Math.max(-YARD, Math.min(YARD, stage.target.pos.z + stage.target.velocity.z * 25));
                for (int g = 0; g < GUNS; g++) voyage.gunZ[g] = lead + (g - 1) * 2.4f;
                voyage.aim = stage.target.pos.x >= voyage.x ? 1 : -1;
                replan();
                f.sound("item.crossbow.loading_start", voyage.x, 2, shipZ(voyage, t), 4f, 0.5f);
            }
        }
        for (Bone ship : ships) Lunar.on(f,ship).hide();
        for (int i = 0; i < balls.length; i++) {
            Lunar.on(f,balls[i]).hide();
            Lunar.on(f,lines[i]).hide();
        }
        for (int v = 0; v < voyages.size(); v++) {
            Voyage voyage = voyages.get(v);
            if (sailing(voyage, t)) {
                float z = shipZ(voyage, t);
                float fade = smooth((RUN / 2 - Math.abs(z)) / 3f);
                Lunar.on(f,ships[v % 2]).at(voyage.x, 0.12f * sin(t * 0.11f + v), z).rotY(voyage.way > 0 ? 0 : Lunar.PI)
                        .rotZ(sin(t * 0.07f + v) * 0.05f).scale(Math.max(0.05f, fade));
                if (t % 4 == 0) {
                    f.particle("SPLASH", voyage.x, 0.2f, z + voyage.way * 3.4f, 14, 0.9f);
                    f.particle("SOUL", voyage.x, 0.5f, z - voyage.way * 3.6f, 2, 0.6f);
                }
                if (t % 30 == 0) f.sound("block.portal.ambient", voyage.x, 2, z, 0.8f, 0.6f);
            }
            float flown = flown(voyage, t);
            for (int g = 0; g < GUNS; g++) {
                int slot = v % 2 * GUNS + g;
                float height = g == voyage.low ? 0.4f : 1.1f;
                if (voyage.aimed && t >= voyage.fires - stage.warn() && t < voyage.fires) {
                    Lunar.stretch(Lunar.on(f,lines[slot]), voyage.x, height, voyage.gunZ[g],
                            voyage.x + voyage.aim * 22, height, voyage.gunZ[g]);
                }
                if (flown >= 0 && voyage.aimed) {
                    Lunar.on(f,balls[slot]).at(voyage.x + voyage.aim * (1.5f + flown), height, voyage.gunZ[g])
                            .rotY(voyage.aim * Lunar.PI / 2).rotZ(t * 0.6);
                }
            }
            if (t == voyage.fires && voyage.aimed) {
                for (int g = 0; g < GUNS; g++) {
                    f.particle("LARGE_SMOKE", voyage.x + voyage.aim * 1.5f, 0.8f, voyage.gunZ[g], 10, 0.4f);
                }
                f.sound("entity.firework_rocket.large_blast", voyage.x, 1, voyage.gunZ[1], 4f, 0.5f);
                f.sound("entity.generic.explode", voyage.x, 1, voyage.gunZ[1], 1.5f, 1.4f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        return Lunar.plan(this::at, t, me, fence(t), me.pos.x * 0.5f, me.pos.z, "Stand clear of the guns");
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
