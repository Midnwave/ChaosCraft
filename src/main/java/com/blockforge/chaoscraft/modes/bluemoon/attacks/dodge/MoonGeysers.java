package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The moon's gravity is weak here. A frost tide floods the whole crater for longer than any jump lasts,
 * and only the geyser that is boiling will throw you high enough to clear it. Hop the ripples between.
 */
final class MoonGeysers extends ZoneScript {
    private static final int PADS = 5, TIDE = 13, LEAD = 5;
    private static final float OUT = 5, YARD = 9, RING_SPEED = 0.5f;

    private final Bone[] rims = new Bone[PADS];
    private final Bone[] plumes = new Bone[PADS];
    private Bone sheet, crests;
    private final Bone[] ripple = new Bone[24];
    private final float[][] pad = new float[PADS][2];
    private int floods, cycle;
    private int[] boils;

    @Override
    protected void build() {
        floods = Math.round(stage.option("floods"));
        // Always long enough to land and cross to the far geyser
        cycle = Math.max(72, stage.warn() + Math.round(stage.option("rest-ticks") / stage.speed()));
        float turn = stage.random.nextFloat() * Lunar.TAU;
        for (int i = 0; i < PADS; i++) {
            pad[i][0] = sin(turn + Lunar.TAU * i / PADS) * OUT;
            pad[i][1] = cos(turn + Lunar.TAU * i / PADS) * OUT;
        }
        boils = new int[floods];
        boils[0] = stage.random.nextInt(PADS);
        for (int i = 1; i < floods; i++) boils[i] = (boils[i - 1] + 2 + stage.random.nextInt(2)) % PADS;
        float r = 1.25f * stage.size();
        for (int i = 0; i < PADS; i++) {
            rims[i] = bone();
            Lunar.ghosts(rims[i], Shapes.ring("calcite", r, 14, 0.4f, 0.35f, 0.18f));
            Lunar.ghosts(rims[i], Shapes.disc("light_blue_concrete", r - 0.2f, 0.08f, 0.05f, 4));
            plumes[i] = bone();
            for (int k = 0; k < 7; k++) {
                float s = 0.9f - k * 0.07f;
                plumes[i].add(Lunar.box("light_blue_stained_glass", 0, 0.5f + k * 0.75f, 0, s, 0.8f, s).rotY(k * 0.6));
            }
            Lunar.orb(plumes[i], "white_stained_glass", 0.6f, 0, 5.6f, 0);
        }
        sheet = bone();
        Lunar.ghosts(sheet, Shapes.disc("blue_stained_glass", YARD + 0.3f, 0.5f, 0.2f, 9));
        crests = bone();
        for (int i = 0; i < 30; i++) {
            float a = stage.random.nextFloat() * Lunar.TAU;
            float far = (float) Math.sqrt(stage.random.nextFloat()) * (YARD - 0.6f);
            Lunar.spike(crests, "packed_ice", "white_stained_glass", sin(a) * far, cos(a) * far, 0.9f, 0.45f);
        }
        for (int i = 0; i < ripple.length; i++) ripple[i] = Lunar.link(bone(), "snow_block", 0.3f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int tide(int i) {
        return i * cycle + stage.warn() + 10;
    }

    @Override
    public int duration() {
        return tide(floods - 1) + TIDE + 24;
    }

    /** A ripple from the middle, sent early enough to be landed from before the geyser blows. */
    private Hit.Ring ripple(int t) {
        for (int i = 0; i < floods; i++) {
            int born = i * cycle + 3;
            float r = (t - born) * RING_SPEED;
            if (born >= stage.warn() && r >= 0 && r < YARD + 1) return new Hit.Ring(0, 0, r, 0.45f, 0, 0.55f);
        }
        return new Hit.Ring(0, -1000, 0, 0, 0, 0);
    }

    @Override
    protected List<Hit> danger(int t) {
        Hit flood = new Hit.Circle(0, -1000, 0, 0, 0);
        for (int i = 0; i < floods; i++) {
            if (t >= tide(i) && t < tide(i) + TIDE) flood = new Hit.Circle(0, 0, YARD + 1, 0, 0.6f);
        }
        return List.of(ripple(t), flood);
    }

    @Override
    protected void show(int t, Frame f) {
        int now = Math.min(floods - 1, t / cycle);
        float rise = smooth(t / 20f);
        for (int i = 0; i < PADS; i++) {
            float x = pad[i][0], z = pad[i][1];
            f.bone(rims[i]).at(x, 0, z).scale(1, rise, 1);
            boolean mine = boils[now] == i;
            int go = tide(now) - LEAD;
            float spout = mine ? smooth((t - go) / 3f) * (1 - smooth((t - go - 14) / 8f)) : 0;
            Frame.State plume = f.bone(plumes[i]).at(x, 0, z);
            if (mine && t < go && t >= go - stage.warn()) {
                plume.rotY(t * 0.5).scale(1, 0.1f + 0.08f * sin(t * 1.3), 1);
                if (t % 3 == 0) f.particle("BUBBLE_POP", x, 0.6f, z, 12, 0.7f);
                if (t % 2 == 0) f.particle("CLOUD", x, 0.5f, z, 3, 0.4f);
                if ((go - t) % 8 == 0) f.sound("block.respawn_anchor.charge", x, 0.5f, z, 2f, 1.4f);
            } else if (spout > 0.02f) {
                plume.rotY(t * 0.3).scale(1, spout, 1);
                f.particle("CLOUD", x, 1 + spout * 3, z, 6, 0.5f);
            } else {
                plume.hide();
            }
            if (mine && t == go) {
                f.push(x, z, 1.4f * stage.size(), 0, 1.0f, 0);
                f.sound("entity.breeze.wind_burst", x, 1, z, 3f, 0.6f);
                f.particle("SPLASH", x, 1, z, 40, 0.8f);
            }
        }
        boolean flooding = false;
        float depth = 0;
        for (int i = 0; i < floods; i++) {
            if (t >= tide(i) - 3 && t < tide(i) + TIDE + 4) {
                flooding = true;
                depth = smooth((t - tide(i) + 3) / 3f) * (1 - smooth((t - tide(i) - TIDE) / 4f));
            }
            if (t == tide(i)) {
                f.sound("entity.player.hurt_freeze", 0, 0.5f, 0, 3f, 0.5f);
                f.sound("item.trident.riptide_3", 0, 0.5f, 0, 3f, 0.6f);
            }
            if (t == tide(i) - LEAD - 24) f.notice("The tide is coming: get on the boiling geyser", Lunar.TIDE);
        }
        Frame.State water = f.bone(sheet);
        Frame.State ice = f.bone(crests);
        if (flooding) {
            water.at(0, 0, 0).scale(1, Math.max(0.05f, depth), 1);
            ice.at(0, 0, 0).rotY(t * 0.03).scale(1, Math.max(0.05f, depth), 1);
        } else {
            water.hide();
            ice.hide();
        }
        Hit.Ring wave = ripple(t);
        for (int i = 0; i < ripple.length; i++) {
            Frame.State piece = f.bone(ripple[i]);
            if (wave.width() == 0 || wave.radius() < 0.3f) {
                piece.hide();
                continue;
            }
            float a = Lunar.TAU * i / ripple.length, b = Lunar.TAU * (i + 1) / ripple.length;
            Lunar.stretch(piece, sin(a) * wave.radius(), 0.25f, cos(a) * wave.radius(),
                    sin(b) * wave.radius(), 0.25f, cos(b) * wave.radius());
        }
        if (wave.width() > 0 && wave.radius() < RING_SPEED) f.sound("block.powder_snow.break", 0, 0.5f, 0, 3f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int now = floods - 1;
        for (int i = 0; i < floods; i++) {
            if (t < tide(i) - LEAD + 2) {
                now = i;
                break;
            }
        }
        float x = pad[boils[now]][0], z = pad[boils[now]][1];
        boolean jump = false;
        if (me.air <= 0.001f) {
            Actor ahead = new Actor(me.id);
            for (int k = 1; k <= 2; k++) {
                ahead.pos.set(me.pos.x + me.velocity.x * k, 0, me.pos.z + me.velocity.z * k);
                jump |= ripple(t + 1).width() > 0 && t + 1 >= stage.warn()
                        && HitMath.touches(ripple(t + 1), ripple(t), ahead, List.of());
            }
        }
        // Stay where you are in the air until you are clear of the tide
        if (t >= tide(now) - LEAD + 16) return Coach.NONE;
        Coach coach = me.distanceXZ(x, z) > 0.3f ? Coach.run(x, z, "To the boiling geyser!")
                : new Coach(null, null, false, false, false, "Wait for the geyser");
        return jump ? coach.andJump() : coach;
    }

    @Override
    protected int warningColour() {
        return Lunar.TIDE;
    }
}
