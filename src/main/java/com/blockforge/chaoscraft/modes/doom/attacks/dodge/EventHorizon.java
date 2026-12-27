package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A hole in the world opens and breathes. First it drags you in and crushes whatever is close, then
 * it breathes out two waves: jump the low one, sneak under the high one.
 */
public class EventHorizon extends DoomZones {
    private static final float CZ = 5;
    private static final float CRUSH = 4.2f;
    private static final float WAVE = 0.45f;
    private static final float REACH = 13;

    private Bone core, disc, ring, lowWave, highWave;
    private Bone[] rubble;
    private Dodger wary;

    @Override
    protected void build() {
        core = bone();
        Kit.ball(core, "black_concrete", 1.5f, 0);
        disc = bone();
        ring = bone();
        for (int i = 0; i < 20; i++) {
            double a = Kit.TAU * i / 20;
            disc.add(Kit.block(i % 3 == 0 ? "crying_obsidian" : "purple_stained_glass", sin(a) * 2.6f, 0, cos(a) * 2.6f,
                    0.9f, 0.2f, 0.4f).rotY(a));
            ring.add(Kit.block(i % 4 == 0 ? "shroomlight" : "magenta_stained_glass", sin(a) * 3.3f, cos(a) * 0.4f,
                    cos(a) * 3.3f, 1.1f, 0.12f, 0.2f).rotY(a));
        }
        lowWave = wave("magma_block", 0.3f, 0.5f);
        highWave = wave("purple_stained_glass", 2.05f, 0.75f);
        rubble = new Bone[10];
        String[] looks = {"end_stone", "cobbled_deepslate", "netherrack", "obsidian", "stone_bricks"};
        for (int i = 0; i < rubble.length; i++) {
            rubble[i] = bone();
            rubble[i].add(Kit.block(looks[i % looks.length], 0, 0, 0, 0.6f, 0.5f, 0.7f));
            rubble[i].add(Kit.block(looks[(i + 2) % looks.length], 0.4f, 0.2f, 0.2f, 0.3f, 0.3f, 0.3f).rotY(i));
        }
        rail(fence(0));
    }

    /** A ring of blocks one unit across, stretched to the size of the wave. */
    private Bone wave(String block, float y, float thick) {
        Bone wave = bone();
        for (int i = 0; i < 40; i++) {
            double a = Kit.TAU * i / 40;
            wave.add(Kit.block(block, sin(a), y, cos(a), 0.165f, thick, 0.05f).rotY(a));
        }
        return wave;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, CZ, 11);
    }

    private int apart() {
        // The high wave of one breath is past everyone before the next begins
        return ticks(30) + 8 + Math.max(18, ticks(18)) + (int) Math.ceil(10 / pace());
    }

    private int starts(int i) {
        return Math.max(1, stage.warn() - 20) + i * apart();
    }

    private int crush(int i) {
        return starts(i) + ticks(30);
    }

    private int cycles() {
        return Math.round(stage.option("breaths"));
    }

    private float pace() {
        return Math.min(0.55f, WAVE * stage.speed());
    }

    private int low(int i) {
        return crush(i) + 8;
    }

    private int high(int i) {
        // Always time to land from the low wave before this one arrives
        return low(i) + Math.max(18, ticks(18));
    }

    @Override
    public int duration() {
        return high(cycles() - 1) + (int) Math.ceil(REACH / pace()) + 8;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(0, CZ, 1.7f, 0, 3));
        for (int i = 0; i < cycles(); i++) {
            if (t >= crush(i) && t < crush(i) + 3) hits.add(new Hit.Circle(0, CZ, CRUSH * stage.size(), 0, 3));
            float inner = 1.5f + (t - low(i)) * pace();
            if (t > low(i) && inner <= REACH) hits.add(new Hit.Ring(0, CZ, inner, 0.6f, 0, 0.6f));
            float outer = 1.5f + (t - high(i)) * pace();
            if (t > high(i) && outer <= REACH) hits.add(new Hit.Ring(0.001f, CZ, outer, 0.6f, 1.6f, 2.5f));
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xCC33FF;
    }

    @Override
    protected void draw(int t, Frame f) {
        float grow = smooth(t / 20f);
        boolean breathing = false;
        float low = 0, high = 0;
        for (int i = 0; i < cycles(); i++) {
            if (t >= starts(i) && t < crush(i)) {
                breathing = true;
                if (t == starts(i)) {
                    sound(f, "entity.breeze.inhale", 0, CZ, 4f, 0.4f);
                    sound(f, "block.portal.ambient", 0, CZ, 3f, 0.5f);
                    f.notice("It is pulling you in!", 0xCC66FF);
                }
                if ((t - starts(i)) % 3 == 0) {
                    float dx = -stage.target.pos.x, dz = CZ - stage.target.pos.z;
                    float away = (float) Math.sqrt(dx * dx + dz * dz);
                    float pull = stage.option("pull");
                    // Each player in turn, so everyone is drawn toward the hole from where they stand
                    for (Actor actor : stage.actors) {
                        float ax = -actor.pos.x, az = CZ - actor.pos.z;
                        float far = (float) Math.sqrt(ax * ax + az * az);
                        if (far > 1.5f && far < 14) f.push(actor.pos.x, actor.pos.z, 0.3f, ax / far * pull, 0, az / far * pull);
                    }
                    if (away > 1.5f) {
                        for (int k = 1; k < 5; k++) {
                            dust(f, 0xCC66FF, stage.target.pos.x + dx * k / 5f, 1, stage.target.pos.z + dz * k / 5f, 1, 0.3f, 1.4f);
                        }
                    }
                }
            }
            if (t == crush(i)) {
                sound(f, "entity.warden.sonic_boom", 0, CZ, 4f, 0.6f);
                sound(f, "entity.generic.explode", 0, CZ, 4f, 0.5f);
                burst(f, "SONIC_BOOM", 0, 1.5f, CZ, 3, 1.5f);
                burst(f, "REVERSE_PORTAL", 0, 1, CZ, 120, 3.5f);
            }
            if (t == low(i)) sound(f, "entity.ender_dragon.flap", 0, CZ, 4f, 0.5f);
            if (t == high(i)) sound(f, "entity.ender_dragon.flap", 0, CZ, 4f, 0.8f);
            float a = 1.5f + (t - low(i)) * pace();
            if (t > low(i) && a <= REACH) low = a;
            float b = 1.5f + (t - high(i)) * pace();
            if (t > high(i) && b <= REACH) high = b;
        }
        float swell = grow * (breathing ? 1.15f + sin(t * 0.7) * 0.1f : 1);
        put(f, core, 0, 2.2f, CZ).rotY(t * 0.11).rotX(t * 0.07).scale(Math.max(0.01f, swell));
        put(f, disc, 0, 2.2f, CZ).rotZ(0.25).rotY(t * (breathing ? 0.3 : 0.08)).scale(Math.max(0.01f, grow));
        put(f, ring, 0, 1.4f, CZ).rotX(-0.2).rotY(-t * (breathing ? 0.22 : 0.06)).scale(Math.max(0.01f, grow));
        Frame.State first = put(f, lowWave, 0, 0, CZ);
        if (low == 0) first.hide();
        else first.scale(low, 1, low);
        Frame.State second = put(f, highWave, 0, 0, CZ);
        if (high == 0) second.hide();
        else second.scale(high, 1, high);
        for (int k = 0; k < rubble.length; k++) {
            float phase = ((t * (breathing ? 3 : 1) + k * 23) % 60) / 60f;
            float r = 9 - phase * 7.5f;
            double a = Kit.TAU * k / rubble.length + t * 0.05 + phase * 3;
            put(f, rubble[k], sin(a) * r, 0.5f + phase * 1.8f, CZ + cos(a) * r).rotY(t * 0.2 + k).rotX(t * 0.13)
                    .scale(Math.max(0.05f, grow * (1 - phase * 0.6f)));
        }
        // The mark of how far the crush will reach
        if (t % 3 == 0) {
            float r = CRUSH * stage.size();
            for (int k = 0; k < 30; k++) {
                double a = Kit.TAU * k / 30 - t * 0.03;
                dust(f, breathing ? 0xFF2266 : 0x8844AA, sin(a) * r, 0.2f, CZ + cos(a) * r, 1, 0, 1.2f);
            }
        }
    }

    /** Running from the hole while it pulls; the zones alone do not show the pull. */
    @Override
    public Coach coach(int t, Actor me) {
        float away = me.distanceXZ(0, CZ);
        Coach coach = null;
        for (int i = 0; i < cycles(); i++) {
            if (t >= starts(i) - 4 && t < crush(i) + 3) {
                float want = CRUSH * stage.size() + 2.4f;
                float ux = away < 0.05f ? 0 : me.pos.x / away;
                float uz = away < 0.05f ? -1 : (me.pos.z - CZ) / away;
                coach = away >= want ? Coach.NONE.saying("Stay clear of the hole")
                        : Coach.run(ux * (want + 0.5f), CZ + uz * (want + 0.5f), "Run from the hole!");
                break;
            }
        }
        if (coach == null) {
            if (wary == null) wary = new Dodger(this::at, lead());
            coach = wary.coach(t, me, fence(t));
        }
        // The high wave sweeps between ticks, so stay down until it is fully past
        List<Hit> now = at(t), before = at(t - 1);
        for (int i = 0; i < now.size(); i++) {
            if (!(now.get(i) instanceof Hit.Ring ring) || ring.yMin() < 1.5f) continue;
            Actor standing = new Actor(me.id);
            standing.pos.set(me.pos);
            Hit earlier = i < before.size() ? before.get(i) : null;
            if (HitMath.touches(ring, earlier, standing, List.of())) return coach.andSneak();
        }
        return coach;
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
