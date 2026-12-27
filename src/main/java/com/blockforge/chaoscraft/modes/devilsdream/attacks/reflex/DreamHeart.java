package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A torn-out heart the size of a cart beats on the floor, two rings to a beat, faster and faster.
 * Hop both. Now and then the second is only a pale shadow, and a heart that skips has moved.
 */
final class DreamHeart extends ReflexHunt {
    private static final float WIDTH = 0.35f, FAR = 17;

    private record Pulse(float x, float z, int at, boolean real) {}

    private final List<Pulse> pulses = new ArrayList<>();
    private Bone heart;
    private Bone[][] rings;
    private Bone[] pale;
    private int[] lub, dub;
    private boolean[] skip;
    private int beats, choose;
    private float speed, hx, hz, fromX, fromZ, toX, toZ;
    private int moved = -100;

    @Override
    protected void build() {
        beats = count("beats");
        speed = stage.option("ring-speed") * Math.max(0.8f, Math.min(1.3f, stage.speed()));
        float quicken = stage.option("quicken");
        choose = 16;
        lub = new int[beats];
        dub = new int[beats];
        skip = new boolean[beats];
        int at = Math.max(choose + 2, stage.warn() - 8);
        for (int i = 0; i < beats; i++) {
            lub[i] = at;
            dub[i] = at + span(16, 14);
            float part = beats < 2 ? 0 : i / (float) (beats - 1);
            at = dub[i] + span(30 - 12 * quicken * part, 17);
        }
        for (int left = Math.min(count("skips"), beats - 2), tries = 0; left > 0 && tries < 100; tries++) {
            int i = 1 + stage.random.nextInt(beats - 1);
            if (!skip[i]) {
                skip[i] = true;
                left--;
            }
        }
        float[] start = polar(roll(0, TAU), 7);
        hx = toX = fromX = start[0];
        hz = toZ = fromZ = start[1];

        float s = big();
        heart = bone();
        orb(heart, "red_nether_bricks", -0.55f * s, 0.55f * s, 0, 0.8f * s);
        orb(heart, "red_wool", 0.55f * s, 0.55f * s, 0, 0.8f * s);
        orb(heart, "nether_wart_block", 0, -0.15f * s, 0, 0.85f * s);
        orb(heart, "red_nether_bricks", 0, -0.8f * s, 0, 0.45f * s);
        beam(heart, "crimson_stem", -0.4f * s, 1.1f * s, 0, -0.9f * s, 2.2f * s, 0.2f, 0.4f * s);
        beam(heart, "crimson_stem", 0.2f * s, 1.1f * s, 0, 0.5f * s, 2.4f * s, -0.2f, 0.5f * s);
        beam(heart, "warped_stem", 0.6f * s, 1.0f * s, 0, 1.5f * s, 1.9f * s, 0, 0.3f * s);
        rings = new Bone[4][];
        for (int i = 0; i < rings.length; i++) rings[i] = circle(22, "redstone_block", 0.3f, 0.5f);
        pale = circle(22, "light_blue_stained_glass", 0.2f, 0.4f);
        hold(Fence.circle(0, 0, 9));
    }

    @Override
    public int duration() {
        return dub[beats - 1] + Math.round(14 / speed) + 16;
    }

    private float radius(Pulse pulse, int t) {
        return 1.4f + (t - pulse.at) * speed;
    }

    private void send(int at, boolean real) {
        pulses.add(new Pulse(toX, toZ, at, real));
        if (!real) return;
        for (int k = 0; 1.4f + k * speed < FAR; k++) {
            threats.addUnmarked(new Hit.Ring(toX, toZ, 1.4f + k * speed, WIDTH, -1, ANKLE), at + k, 1);
        }
    }

    @Override
    protected void step(int t, Frame f) {
        float beat = 0;
        for (int i = 0; i < beats; i++) {
            if (t == lub[i] - choose) {
                Actor prey = victim(i);
                fromX = hx;
                fromZ = hz;
                for (int tries = 0; tries < 30; tries++) {
                    float[] spot = polar(roll(0, TAU), 6.5f);
                    toX = prey.pos.x + spot[0];
                    toZ = prey.pos.z + spot[1];
                    if (Math.hypot(toX, toZ) <= 8.5) break;
                }
                float[] in = within(toX, toZ, 9);
                toX = in[0];
                toZ = in[1];
                moved = t;
                send(lub[i], true);
                send(dub[i], !skip[i]);
            }
            for (int at : new int[]{lub[i], dub[i]}) {
                if (t >= at - 3 && t < at + 6) beat = Math.max(beat, 1 - Math.abs(t - at - 1) / 5f);
                if (t == at) {
                    boolean real = at == lub[i] || !skip[i];
                    f.sound("entity.warden.heartbeat", hx, 1, hz, real ? 4 : 1.5f, at == lub[i] ? 0.8f : 1.2f);
                    if (real) f.particle("DAMAGE_INDICATOR", hx, 1.5f, hz, 10, 0.8f);
                    else f.particle("SOUL", hx, 1.5f, hz, 8, 0.8f);
                }
            }
        }
        float go = smooth((t - moved) / 10f);
        hx = lerp(fromX, toX, go);
        hz = lerp(fromZ, toZ, go);
        float rise = smooth(t / 14f);
        put(f, heart, hx, 1.5f * rise - 1 + Math.max(0, sin(go * PI)) * 0.8f, hz).scale(1 + 0.28f * beat)
                .rotY(sin(t * 0.04f) * 0.4f);

        pulses.removeIf(p -> t > p.at && radius(p, t) >= FAR);
        int shown = 0;
        boolean ghost = false;
        for (Pulse pulse : pulses) {
            if (t < pulse.at) continue;
            float r = radius(pulse, t);
            if (pulse.real) {
                if (shown < rings.length) pose(f, rings[shown++], pulse.x, pulse.z, r, 0.28f);
                if (t % 3 == 0) f.dust(0xC00020, pulse.x + sin(t) * r, 0.4f, pulse.z + cos(t) * r, 4, 0.2f, 1.2f);
            } else if (!ghost) {
                pose(f, pale, pulse.x, pulse.z, r, 0.22f);
                ghost = true;
            }
        }
        for (; shown < rings.length; shown++) hide(f, rings[shown]);
        if (!ghost) hide(f, pale);
        if (t == 4) f.notice("Hop every red beat. A pale one is a lie", 0xFF4060);
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
