package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * You are inside something that is asleep. The walls draw in as it breathes, the middle bursts as it
 * lets go, and its tongue feels round the floor in between. The more afraid you are, the faster it pants.
 */
final class RoomBreathes extends Omen {
    private static final float WIDE = 9;
    private static final float YARD = 8;
    private static final int WALLS = 18;

    private Bone[] walls, ribs;
    private Bone tongue, lung;
    private int breaths, breath, first, pulled;
    private float smallest, burst, turn, spin;

    @Override
    protected void build() {
        breaths = count("breaths");
        float quick = 1 - 0.05f * fear().worst();
        breath = timed(stage.option("breath-ticks") * quick, 64);
        smallest = stage.option("smallest");
        burst = smallest - 1.1f;
        first = Math.max(stage.warn(), 20);
        turn = roll(0, TAU);
        spin = stage.random.nextBoolean() ? 1 : -1;
        hold(Fence.circle(0, 0, YARD));

        walls = bones(WALLS);
        for (Bone wall : walls) {
            box(wall, "crimson_hyphae", 0, 1.6f, 0.3f, 3.3f, 3.2f, 0.5f);
            box(wall, "nether_wart_block", 0, 0.8f, 0, 2.2f, 1.6f, 0.4f);
            box(wall, "bone_block", -0.8f, 3.3f, 0, 0.3f, 0.7f, 0.3f);
            box(wall, "bone_block", 0.8f, 3.3f, 0, 0.3f, 0.7f, 0.3f);
        }
        ribs = bones(4);
        for (Bone rib : ribs) {
            beam(rib, "bone_block", -0.3f, 0, 0, 0, 3.8f, -0.8f, 0.45f);
            beam(rib, "bone_block", 0, 3.8f, -0.8f, 0.2f, 5.0f, -2.6f, 0.35f);
        }
        lung = bone();
        orb(lung, "shroomlight", 0, 0, 0, 0.8f);
        tongue = bone();
        box(tongue, "red_concrete", 0, 0.12f, 0.5f, 0.55f, 0.22f, 1);
    }

    @Override
    public int duration() {
        return first + breaths * breath + 24;
    }

    /** How far in the walls stand on a tick. */
    private float reach(int t) {
        if (t < first || t >= first + breaths * breath) return WIDE;
        float p = (t - first) / (float) breath % 1f;
        if (p < 0.38f) return lerp(WIDE, smallest, smooth(p / 0.38f));
        if (p < 0.5f) return smallest;
        return p < 0.66f ? lerp(smallest, WIDE, smooth((p - 0.5f) / 0.16f)) : WIDE;
    }

    /** The tongue's heading while it is out, or null. It only feels about between breaths. */
    private Float tongueAt(int t) {
        if (t < first || t >= first + breaths * breath) return null;
        int in = (t - first) % breath;
        if (in < breath * 0.72f) return null;
        return turn + spin * (t - first) * 0.022f * pace();
    }

    @Override
    protected List<Hit> live(int t) {
        List<Hit> out = new ArrayList<>(2);
        if (reach(t) < WIDE - 0.05f) out.add(Hit.outside(0, 0, reach(t), 0, 4));
        Float a = tongueAt(t);
        if (a != null) out.add(new Hit.Lane(sin(a) * 2.2f, cos(a) * 2.2f, sin(a) * YARD, cos(a) * YARD, 0.55f, 0, 0.35f));
        return out;
    }

    @Override
    protected int warningColour() {
        return 0xFF5060;
    }

    @Override
    protected void step(int t, Frame f) {
        if (pulled < breaths && t == first + pulled * breath + Math.round(breath * 0.38f) - lead() / 2) {
            int lets = first + pulled * breath + Math.round(breath * 0.66f);
            threats.add(new Hit.Circle(0, 0, burst, 0, 3), lets, 4);
            Waves.send(threats, 0, 0, lets + 3, YARD + 0.5f);
            pulled++;
        }
        if (t == duration() - 16) fear().sootheAll();
        scene(t, f);
    }

    private void scene(int t, Frame f) {
        float r = reach(t);
        float rise = smooth(t / 24f);
        float shown = r + 0.35f;
        for (int i = 0; i < WALLS; i++) {
            float a = TAU * i / WALLS;
            put(f, walls[i], sin(a) * shown, -4.4f * (1 - rise), cos(a) * shown).rotY(a)
                    .scale(shown / WIDE * 0.95f + 0.05f, 1, 1);
        }
        for (int i = 0; i < ribs.length; i++) {
            float a = TAU * (i + 0.5f) / ribs.length;
            put(f, ribs[i], sin(a) * (shown + 0.2f), -5.5f * (1 - rise), cos(a) * (shown + 0.2f)).rotY(a);
        }
        put(f, lung, 0, 6 + sin(t * 0.1f) * 0.2f, 0).scale(0.4f + (WIDE - r) / (WIDE - smallest) * 1.3f);
        Float a = tongueAt(t);
        if (a != null) {
            put(f, tongue, sin(a) * 2.2f, 0, cos(a) * 2.2f).rotY(a).scale(1, 1, YARD - 2.2f);
        } else {
            hide(f, tongue);
        }
        if (t >= first && t < first + breaths * breath) {
            int in = (t - first) % breath;
            if (in == 0) f.sound("entity.warden.sniff", 0, 2, 0, 4f, 0.6f);
            if (in == Math.round(breath * 0.66f)) {
                f.sound("entity.ravager.roar", 0, 2, 0, 3f, 1.3f);
                f.particle("CAMPFIRE_COSY_SMOKE", 0, 0.5f, 0, 30, burst * 0.6f);
            }
        }
        Waves.draw(f, threats.at(t), 0xFF80A0);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        float out = (float) Math.hypot(me.pos.x, me.pos.z);
        float wanted = smallest - 0.55f;
        if (out < 0.01f) return Coach.run(0, wanted, "Stay between the walls and the middle");
        return Coach.run(me.pos.x / out * wanted, me.pos.z / out * wanted, "Stay between the walls and the middle");
    }
}
