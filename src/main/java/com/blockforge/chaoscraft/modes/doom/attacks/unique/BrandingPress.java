package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;
import org.joml.Vector3f;

import java.util.*;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A great branding press hunts the hottest player and stamps a different mark every time. The whole
 * plate burns except the gaps in the mark, so read the shape above you and stand between the lines.
 */
class BrandingPress extends DoomShow {
    private static final int HANG = 36;
    private static final float HIGH = 7;
    private static final float WIDE = 1.5f;

    /** One stroke of a mark: a line, a ring or a dot, about the middle of the press. */
    private record Stroke(int kind, float ax, float az, float bx, float bz) {
        static Stroke line(float ax, float az, float bx, float bz) {
            return new Stroke(0, ax, az, bx, bz);
        }

        static Stroke ring(float radius) {
            return new Stroke(1, radius, 0, 0, 0);
        }

        static Stroke dot(float radius) {
            return new Stroke(2, radius, 0, 0, 0);
        }
    }

    private Bone[] plates;
    private Bone ram;
    private List<List<Stroke>> marks;
    private int presses;
    private int[] sigil;
    private float[] yaw;
    private float[][] spot;
    private float radius;
    private final Set<UUID> burnt = new HashSet<>();

    @Override
    protected void build() {
        presses = Math.round(stage.option("presses"));
        radius = 4.5f * Brands.limit(stage.size(), 0.85f, 1.3f);
        marks = marks(radius);
        sigil = new int[presses];
        yaw = new float[presses];
        spot = new float[presses][];
        List<Integer> order = new ArrayList<>(List.of(0, 1, 2, 3, 4));
        Collections.shuffle(order, stage.random);
        for (int i = 0; i < presses; i++) {
            sigil[i] = order.get(i % order.size());
            yaw[i] = stage.random.nextFloat() * TAU;
        }
        plates = new Bone[marks.size()];
        for (int m = 0; m < marks.size(); m++) {
            plates[m] = bone();
            for (Stroke s : marks.get(m)) {
                if (s.kind() == 0) {
                    float dx = s.bx() - s.ax(), dz = s.bz() - s.az();
                    Part bar = block("orange_concrete", (s.ax() + s.bx()) / 2, 0, (s.az() + s.bz()) / 2,
                            WIDE, 0.4f, (float) Math.hypot(dx, dz) + WIDE * 0.6f);
                    bar.rotY(angle(dx, dz));
                    plates[m].add(bar);
                } else if (s.kind() == 1) {
                    band(plates[m], "orange_concrete", s.ax(), 22, 1.0f, 0.4f, 0);
                } else {
                    add(plates[m], Shapes.disc("orange_concrete", s.ax(), 0.4f, 0, 3));
                }
            }
        }
        ram = bone();
        float rim = radius + 0.6f;
        band(ram, "blackstone", rim, 30, 0.5f, 0.55f, 0.35f);
        for (int i = 0; i < 4; i++) {
            float a = TAU * i / 4;
            ram.add(Shapes.beam("iron_block", new Vector3f(sin(a) * rim, 0.6f, cos(a) * rim),
                    new Vector3f(0, 2.6f, 0), 0.35f).ghost());
        }
        ram.add(block("polished_blackstone", 0, 3.0f, 0, 1.8f, 0.9f, 1.8f));
        ram.add(block("iron_block", 0, 6.4f, 0, 0.9f, 6, 0.9f));
        rail(fence(0));
    }

    private static List<List<Stroke>> marks(float r) {
        float d = r * 0.71f;
        List<Stroke> cross = List.of(Stroke.line(-d, -d, d, d), Stroke.line(-d, d, d, -d));
        List<Stroke> rings = List.of(Stroke.dot(0.9f), Stroke.ring(r * 0.43f), Stroke.ring(r));
        List<Stroke> bars = List.of(Stroke.line(0, -r, 0, r), Stroke.line(-r * 0.68f, -r * 0.7f, -r * 0.68f, r * 0.7f),
                Stroke.line(r * 0.68f, -r * 0.7f, r * 0.68f, r * 0.7f));
        List<Stroke> fork = List.of(Stroke.line(0, -r, 0, r), Stroke.line(0, 0, r * 0.68f, r * 0.73f),
                Stroke.line(0, 0, -r * 0.68f, r * 0.73f), Stroke.line(-r * 0.62f, -r * 0.55f, r * 0.62f, -r * 0.55f));
        List<Stroke> eye = new ArrayList<>();
        eye.add(Stroke.dot(1.5f));
        for (int i = 0; i < 6; i++) {
            float a = TAU * i / 6;
            eye.add(Stroke.line(sin(a) * r * 0.58f, cos(a) * r * 0.58f, sin(a) * r, cos(a) * r));
        }
        return List.of(cross, rings, bars, fork, eye);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private int every() {
        return Math.max(44, ticks(stage.option("press-every")));
    }

    private int locks(int i) {
        return Math.max(4, stage.warn() - 14) + i * every();
    }

    private int slams(int i) {
        return locks(i) + HANG;
    }

    @Override
    public int duration() {
        return slams(presses - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < presses; i++) {
            if (spot[i] == null || t < slams(i) || t >= slams(i) + 4) continue;
            float x = spot[i][0], z = spot[i][1];
            float s = sin(yaw[i]), c = cos(yaw[i]);
            for (Stroke k : marks.get(sigil[i])) {
                if (k.kind() == 0) {
                    hits.add(new Hit.Lane(x + k.ax() * c + k.az() * s, z - k.ax() * s + k.az() * c,
                            x + k.bx() * c + k.bz() * s, z - k.bx() * s + k.bz() * c, WIDE, 0, 3));
                } else if (k.kind() == 1) {
                    hits.add(new Hit.Ring(x, z, k.ax(), 1.0f, 0, 3));
                } else {
                    hits.add(new Hit.Circle(x, z, k.ax(), 0, 3));
                }
            }
            // Out to the far side of the yard, wherever on it the press has landed
            hits.add(new Hit.Sector(x, z, radius + 0.8f, 15, -PI, PI, 0, 3));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int i = 0; i < presses; i++) {
            if (t != locks(i)) continue;
            Actor who = Brands.hottest(stage);
            spot[i] = within(who.pos.x, who.pos.z, 0, 0, 4);
            replan();
            f.sound("block.anvil.place", spot[i][0], HIGH, spot[i][1], 3f, 0.5f);
            if (i == 0) f.notice("Stand in the gaps of the brand!", 0xFF5522);
        }
        int at = -1;
        for (int i = 0; i < presses; i++) if (t >= locks(i)) at = i;
        float x = 0, z = 0, y = HIGH + 3, turn = 0;
        if (at >= 0) {
            float[] from = at == 0 ? new float[]{0, 0} : spot[at - 1];
            float glide = smooth((t - locks(at)) / 14f);
            x = lerp(from[0], spot[at][0], glide);
            z = lerp(from[1], spot[at][1], glide);
            turn = yaw[at];
            int left = slams(at) - t;
            if (left > 7) y = HIGH + (at == 0 ? 3 * (1 - glide) : 0);
            else if (left > 0) y = 0.15f + HIGH * (left / 7f) * (left / 7f);
            else y = 0.15f + HIGH * smooth((-left - 5) / 12f);
            if (left == 0) {
                f.sound("block.anvil.land", x, 0.5f, z, 4f, 0.5f);
                f.sound("item.firecharge.use", x, 0.5f, z, 4f, 0.5f);
                for (int k = 0; k < 16; k++) {
                    float a = TAU * k / 16;
                    f.particle("FLAME", x + sin(a) * (radius + 1.2f), 0.5f, z + cos(a) * (radius + 1.2f), 6, 0.6f);
                    f.particle("LARGE_SMOKE", x + sin(a) * radius, 0.3f, z + cos(a) * radius, 2, 0.4f);
                }
            }
            if (left > 0 && left <= 24 && left % 8 == 0) f.sound("block.note_block.bass", x, 2, z, 3f, 0.6f);
        }
        for (int m = 0; m < plates.length; m++) {
            Frame.State plate = f.bone(plates[m]).at(x, y, z).rotY(turn);
            if (at < 0 || sigil[at] != m) plate.hide();
        }
        f.bone(ram).at(x, y, z);
        if (at >= 0 && y > 2 && t % 3 == 0) {
            f.particle("SMALL_FLAME", x, y - 0.4f, z, 8, radius * 0.5f);
        }

        // Keep a tally of who the press has caught
        for (Hit hit : at(t)) {
            for (Actor actor : stage.actors) {
                if (HitMath.touches(hit, null, actor, List.of())) burnt.add(actor.id);
            }
        }
        if (t == slams(presses - 1) + 8) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) < 14 && !burnt.contains(actor.id)) stage.release(actor);
            }
            f.sound("block.fire.extinguish", 0, 1, 0, 3f, 0.8f);
        }
    }
}
