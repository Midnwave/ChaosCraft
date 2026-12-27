package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The pattern on the wallpaper has crawled down onto the floor, and it will not hold still. Pick a
 * square and keep moving with it, and hop the shivers that run out from the middle.
 */
final class CrawlingWallpaper extends Omen {
    private static final float HALF = 8;

    private Bone[] across, along, buds;
    private int active, first, flare, sent;
    private float spacing, amp, rate, phaseX, phaseZ;

    @Override
    protected void build() {
        active = Math.max(100, ticks(stage.option("active-ticks")));
        spacing = stage.option("spacing");
        amp = Math.min(0.7f * spacing, HALF - spacing - 0.4f);
        // Never faster than a person can follow
        float wanted = 0.05f * stage.option("drift") * pace() * (1 + 0.04f * fear().worst());
        rate = Math.min(wanted, 0.17f / amp);
        flare = timed(stage.option("flare-ticks"), 40);
        first = Math.max(stage.warn(), 20) + 10;
        phaseX = stage.random.nextBoolean() ? 0 : PI;
        phaseZ = stage.random.nextBoolean() ? 0 : PI;
        hold(Fence.box(0, 0, HALF, HALF));

        across = bones(6);
        along = bones(6);
        for (Bone[] set : new Bone[][]{across, along}) {
            for (Bone vine : set) {
                box(vine, "crimson_hyphae", 0, 0.45f, 0, 0.3f, 0.3f, HALF * 2);
                box(vine, "nether_wart_block", 0, 0.12f, 0, 0.45f, 0.2f, HALF * 2);
                for (int i = -3; i <= 3; i++) {
                    box(vine, i % 2 == 0 ? "weeping_vines_plant" : "twisting_vines_plant", 0, 1.3f, i * 2.3f, 0.9f,
                            1.8f, 0.9f);
                }
            }
        }
        buds = bones(4);
        for (Bone bud : buds) orb(bud, "shroomlight", 0, 0, 0, 0.35f);
    }

    @Override
    public int duration() {
        return first + active + 30;
    }

    /** The vines show themselves; outlines of where they will be only muddle the floor. */
    @Override
    protected boolean foretell() {
        return false;
    }

    private float drift(int t, float phase, float speed) {
        return amp * sin(Math.max(0, t - first) * rate * speed) * (phase == 0 ? 1 : -1);
    }

    private float line(int i) {
        return (i - 2.5f) * spacing;
    }

    @Override
    protected List<Hit> live(int t) {
        if (t < first || t >= first + active) return List.of();
        List<Hit> out = new ArrayList<>(12);
        float dx = drift(t, phaseX, 1);
        float dz = drift(t, phaseZ, 0.8f);
        for (int i = 0; i < 6; i++) {
            float x = line(i) + dx;
            float z = line(i) + dz;
            if (Math.abs(x) <= HALF + 0.5f) out.add(new Hit.Lane(x, -HALF, x, HALF, 0.45f, 0, 2.4f));
            if (Math.abs(z) <= HALF + 0.5f) out.add(new Hit.Lane(-HALF, z, HALF, z, 0.45f, 0, 2.4f));
        }
        return out;
    }

    @Override
    protected void step(int t, Frame f) {
        if (t >= first + 20 && (t - first - 20) % flare == 0 && t + 40 < first + active) {
            // Quicker than other shivers: a player riding their square outwards must still be able to clear it
            Waves.send(threats, 0, 0, t + 24, 11.5f, 0.5f);
            f.sound("block.sculk.spread", 0, 0, 0, 4f, 0.6f);
            sent = t;
        }
        if (t == first + active) fear().sootheAll();
        scene(t, f);
    }

    private void scene(int t, Frame f) {
        float rise = smooth(t / (float) first);
        float dx = drift(t, phaseX, 1);
        float dz = drift(t, phaseZ, 0.8f);
        boolean gone = t >= first + active;
        for (int i = 0; i < 6; i++) {
            float x = line(i) + dx;
            float z = line(i) + dz;
            Frame.State a = put(f, across[i], x, -2.4f * (1 - rise), 0).scale(1, 1 + sin(t * 0.2f + i) * 0.08f, 1);
            Frame.State b = put(f, along[i], 0, -2.4f * (1 - rise), z).rotY(PI / 2)
                    .scale(1, 1 + cos(t * 0.2f + i) * 0.08f, 1);
            if (gone || Math.abs(x) > HALF + 0.3f) a.hide();
            if (gone || Math.abs(z) > HALF + 0.3f) b.hide();
        }
        for (int i = 0; i < buds.length; i++) {
            float x = line(2 + i % 2) + dx;
            float z = line(2 + i / 2) + dz;
            Frame.State bud = put(f, buds[i], x, 2.4f, z).scale(t - sent < 24 ? 1.6f : 1);
            if (gone || rise < 1) bud.hide();
        }
        if (t < first && t % 4 == 0) {
            for (int i = 1; i < 5; i++) {
                f.warn(new Hit.Lane(line(i), -HALF, line(i), HALF, 0.45f, 0, 1), 0xFF4060);
                f.warn(new Hit.Lane(-HALF, line(i), HALF, line(i), 0.45f, 0, 1), 0xFF4060);
            }
        }
        if (!gone && t % 30 == 0) f.sound("block.weeping_vines.place", 0, 1, 0, 3f, 0.5f);
        Waves.draw(f, threats.at(t), 0xFF60A0);
    }

    /** The middle of a square along one way, kept to the three squares nearest the middle. */
    private float cell(float at, float drifted) {
        int index = Math.max(-1, Math.min(1, Math.round((at - drifted) / spacing)));
        return index * spacing;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= first + active) return Coach.NONE;
        int soon = t + 2;
        float x = cell(me.pos.x, drift(t, phaseX, 1)) + drift(soon, phaseX, 1);
        float z = cell(me.pos.z, drift(t, phaseZ, 0.8f)) + drift(soon, phaseZ, 0.8f);
        Coach go = Coach.run(x, z, "Stay in your square and move with it");
        if (me.air > 0.001f) return go;
        // Leave the ground just as the shiver reaches the feet, not sooner
        float away = (float) Math.hypot(me.pos.x + me.velocity.x * 1.5f, me.pos.z + me.velocity.z * 1.5f);
        for (Hit hit : threats.at(t + 1)) {
            if (hit instanceof Hit.Ring ring && ring.radius() > away - 0.65f && ring.radius() < away + 0.6f) {
                return go.andJump();
            }
        }
        return go;
    }
}
