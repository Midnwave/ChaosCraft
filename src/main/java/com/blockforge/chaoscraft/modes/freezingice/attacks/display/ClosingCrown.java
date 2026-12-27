package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The Winter King's crown falls round you and draws tight, its one broken tooth circling. Get out
 * through the gap, then hop the burst when it closes.
 */
public class ClosingCrown extends ZoneScript {
    private static final int FALL = 30, SEGMENTS = 18;

    private static final class Crown {
        int start;
        float x, z, gap, spin;
        boolean dropped;
    }

    private Crown[] crowns;
    private float radius, pace, width;
    private final Bone[] teeth = new Bone[SEGMENTS];
    private Bone jewel, rim;

    @Override
    protected void build() {
        radius = 6.8f * clamp(stage.size(), 0.85f, 1.2f);
        pace = 0.06f * clamp(stage.speed(), 0.7f, 1.45f);
        width = stage.option("gap-width");
        crowns = new Crown[Math.round(stage.option("crowns"))];
        for (int i = 0; i < crowns.length; i++) {
            Crown c = crowns[i] = new Crown();
            c.start = stage.warn() + i * (closed() + 46);
            c.gap = (float) (stage.random.nextDouble() * Math.PI * 2);
            c.spin = (stage.random.nextBoolean() ? 1 : -1) * 0.011f * clamp(stage.speed(), 0.7f, 1.45f);
        }
        for (int i = 0; i < SEGMENTS; i++) {
            Bone tooth = teeth[i] = bone();
            float h = i % 2 == 0 ? 2.5f : 1.7f;
            box(tooth, "gold_block", 0, 0.22f, 0, 0.5f, 0.3f, 1.0f);
            box(tooth, "packed_ice", 0, 0.75f, 0, 0.36f, 0.8f, 0.8f);
            spike(tooth, 0, 1.1f, 0, h, 0.5f);
            if (i % 2 == 0) {
                box(tooth, "amethyst_block", 0.22f, 0.75f, 0, 0.14f, 0.34f, 0.34f).rotX(Math.PI / 4).glow(0xBB88FF);
                box(tooth, "gold_block", 0, 1.2f, 0, 0.42f, 0.16f, 0.55f);
            }
        }
        jewel = bone();
        orb(jewel, "amethyst_block", 0, 0, 0, 0.45f);
        orb(jewel, "purple_stained_glass", 0, 0, 0, 0.65f);
        rim = bone();
        IceShapes.rim(rim, 12.4f);
    }

    /** Ticks into a crown's turn at which it has drawn fully tight. */
    private int closed() {
        return FALL + (int) Math.ceil((radius - 1.4f) / pace);
    }

    @Override
    public int duration() {
        return crowns[crowns.length - 1].start + closed() + 44;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 12);
    }

    @Override
    protected int lead() {
        return 24;
    }

    private float radiusAt(int into) {
        return radius - Math.max(0, into - FALL) * pace;
    }

    private float gapAt(Crown c, int into) {
        return c.gap + c.spin * (into - FALL);
    }

    private float burst(int into) {
        int since = into - closed();
        float r = 1.6f + since * 0.4f;
        return since >= 3 && r < 14 ? r : -1;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Crown c : crowns) {
            if (!c.dropped) continue;
            int into = t - c.start;
            if (into >= FALL && into < closed()) {
                float r = radiusAt(into), gap = gapAt(c, into);
                hits.add(new Hit.Sector(c.x, c.z, r - 0.4f, r + 0.4f, gap + width / 2,
                        gap - width / 2 + (float) (Math.PI * 2), 0, 3));
            }
            if (into >= closed() && into < closed() + 3) hits.add(new Hit.Circle(c.x, c.z, 1.8f, 0, 3));
            float r = burst(into);
            if (r > 0) hits.add(new Hit.Ring(c.x, c.z, r, 0.45f, 0, 0.6f));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        boolean jump = false;
        Coach go = Coach.NONE;
        for (Crown c : crowns) {
            if (!c.dropped) continue;
            int into = t - c.start;
            float d = me.distanceXZ(c.x, c.z);
            float ring = burst(into + 1);
            if (ring > 0 && d - ring > -0.3f && d - ring <= 1.0f && me.air <= 0.001f) jump = true;
            if (into < 0 || into >= closed()) continue;
            float r = radiusAt(into + 6), gap = gapAt(c, Math.max(FALL, into + 8));
            if (d > r + 1.1f) continue;
            float off = Math.abs(wrap(heading(me.pos.x - c.x, me.pos.z - c.z) - gap));
            float want = d < 0.8f || off < width * 0.28f ? radius + 1.6f : Math.max(0.3f, Math.min(d, r - 2.0f));
            go = Coach.run(c.x + sin(gap) * want, c.z + cos(gap) * want, "Out through the gap");
        }
        return jump ? go.andJump() : go;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 20f)), 0);
        for (int i = 0; i < crowns.length; i++) {
            if (t != crowns[i].start) continue;
            Actor prey = stage.actors.get(i % stage.actors.size());
            float x = prey.pos.x, z = prey.pos.z;
            float d = length(x, z);
            if (d > 3.4f) {
                x *= 3.4f / d;
                z *= 3.4f / d;
            }
            crowns[i].x = x;
            crowns[i].z = z;
            crowns[i].dropped = true;
            replan();
        }
        Crown c = null;
        for (Crown each : crowns) if (each.dropped && t >= each.start) c = each;
        if (c == null) {
            for (Bone tooth : teeth) f.bone(tooth).hide();
            f.bone(jewel).hide();
            if (t % 3 == 0) frost(f, 0, 6, 0, 20, 5);
            return;
        }
        int into = t - c.start;
        float r = into < closed() ? radiusAt(into) : radiusAt(closed());
        float gap = gapAt(c, Math.max(FALL, into));
        float fall = clamp01(into / (float) FALL);
        float y = 10 * (1 - fall * fall);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = gap + (i + 0.5f) * (float) (Math.PI * 2 / SEGMENTS);
            Frame.State tooth = f.bone(teeth[i]).at(c.x + sin(a) * r, y, c.z + cos(a) * r).rotY(a + (float) (Math.PI / 2))
                    .scale(1, 1, Math.max(0.3f, r / radius) * radius / 6.8f * 2.3f);
            if (Math.abs(wrap(a - gap)) < width / 2 + 0.05f || into > closed() + 2) tooth.hide();
        }
        Frame.State gem = f.bone(jewel).at(c.x, y + 3.5f + 0.3f * sin(t * 0.2), c.z).rotY(t * 0.1);
        if (into > closed()) gem.hide();

        if (into == 0) {
            f.sound("block.beacon.power_select", c.x, 4, c.z, 4f, 0.5f);
            f.notice("The crown falls. Find the gap", 0xCC99FF);
        }
        if (into == FALL) {
            f.sound("block.anvil.land", c.x, 1, c.z, 3f, 0.5f);
            f.sound("block.glass.break", c.x, 1, c.z, 4f, 0.5f);
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                frost(f, c.x + sin(a) * r, 0.3f, c.z + cos(a) * r, 8, 0.5f);
            }
        }
        if (into < closed() && t % 3 == 0) {
            // The way out is lit
            for (float out = -1; out <= 1.5f; out += 0.8f) {
                f.particle("END_ROD", c.x + sin(gap) * (r + out), 0.4f, c.z + cos(gap) * (r + out), 2, 0.1f);
            }
        }
        if (into > FALL && into < closed() && into % 12 == 0) {
            f.sound("block.grindstone.use", c.x, 1, c.z, 2f, 0.6f + 0.6f * (1 - r / radius));
        }
        if (into == closed()) {
            thud(f, c.x, c.z);
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * 2 * i / 12;
                shatter(f, c.x + sin(a) * 1.5f, 1.2f, c.z + cos(a) * 1.5f);
            }
            chill(f, 5, c.x, c.z, 2.5f);
        }
        float ring = burst(into);
        if (ring > 0 && t % 2 == 0) dustRing(f, c.x, c.z, ring, 0xE0C8FF, 56);
        if (t % 10 == 0) frost(f, c.x, 2, c.z, 10, r);
    }
}
