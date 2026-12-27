package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A runaway popcorn machine bursts in every direction. Before each burst a couple of school desks flip
 * up on end: duck in behind one of them.
 */
class PopcornPanic extends Lesson {
    private static final float Z = 5f;
    private static final float RING = 4.5f;
    private static final int DESKS = 6;

    private Bone cart, glass, lid;
    private final Bone[] desks = new Bone[DESKS];
    private final Bone[] legs = new Bone[DESKS];
    private Bone[] kernels, volley;
    private final float[] angles = new float[DESKS];
    private int count, every;
    private final List<List<Integer>> ups = new ArrayList<>();
    private final boolean[] standing = new boolean[DESKS];

    @Override
    protected void build() {
        count = Math.round(stage.option("pops"));
        every = beat(stage.option("pop-ticks"), 40);
        for (int i = 0; i < count; i++) ups.add(null);
        double toStart = Math.PI;

        cart = bone();
        cart.add(Props.box("red_concrete", 0, 0.8f, Z, 2.2f, 0.9f, 1.8f));
        cart.add(Props.box("gold_block", 0, 1.28f, Z, 2.3f, 0.1f, 1.9f));
        for (int k = -1; k <= 1; k += 2) {
            for (int q = 0; q < 2; q++) {
                cart.add(Props.box("black_concrete", k * (1.2f + q * 0.01f), 0.45f, Z, 0.2f, 0.9f, 0.9f).rotX(Math.PI / 4 * q));
            }
            for (int j = -1; j <= 1; j += 2) {
                cart.add(Props.box("gold_block", k * 1.0f, 2.3f, Z + j * 0.8f, 0.14f, 2f, 0.14f));
            }
        }
        glass = bone();
        glass.add(Props.box("glass", 0, 2.3f, Z, 2f, 1.9f, 1.6f));
        lid = bone();
        for (int i = 0; i < 6; i++) {
            lid.add(Props.box(i % 2 == 0 ? "red_concrete" : "white_concrete", -1.0f + i * 0.4f, 3.45f, Z, 0.4f, 0.3f, 1.95f));
        }
        lid.add(Props.box("red_concrete", 0, 3.75f, Z, 1.6f, 0.35f, 1.2f));
        kernels = new Bone[14];
        for (int i = 0; i < kernels.length; i++) {
            kernels[i] = bone();
            kernels[i].add(Props.box(i % 3 == 0 ? "yellow_wool" : "white_wool", 0, 0, 0, 0.34f, 0.3f, 0.32f));
            kernels[i].add(Props.box("white_wool", 0.12f, 0.12f, 0.05f, 0.22f, 0.22f, 0.22f));
        }
        volley = new Bone[36];
        for (int i = 0; i < volley.length; i++) {
            volley[i] = bone();
            volley[i].add(Props.box(i % 3 == 0 ? "yellow_wool" : "white_wool", 0, 0, 0, 0.45f, 0.4f, 0.42f));
            volley[i].add(Props.box("white_wool", 0.16f, 0.16f, 0.07f, 0.3f, 0.3f, 0.3f));
        }
        // A desk top, standing on its lower edge; laid flat it tips away from the machine
        for (int i = 0; i < DESKS; i++) {
            angles[i] = (float) (toStart + Math.PI / 6 + Math.PI / 3 * i);
            desks[i] = bone();
            desks[i].add(Part.box("oak_planks", 0, 0.95f, 0, 2.3f, 1.9f, 0.22f).ghost());
            desks[i].add(Props.box("stripped_oak_wood", 0, 0.95f, 0.13f, 1.9f, 1.5f, 0.05f));
            desks[i].add(Props.box("red_wool", 0.5f, 1.3f, 0.17f, 0.55f, 0.7f, 0.06f));
            desks[i].add(Props.box("white_concrete", -0.45f, 0.9f, 0.17f, 0.7f, 0.5f, 0.05f));
            legs[i] = bone();
            for (int k = -1; k <= 1; k += 2) {
                for (int j = 0; j <= 1; j++) {
                    legs[i].add(Props.box("iron_block", k * 1.0f, 0.2f, 0.25f + j * 1.4f, 0.14f, 0.4f, 0.14f));
                }
            }
        }
        rail(fence(0));
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (int i = 0; i < DESKS; i++) {
            if (desks[i] == bone) return standing[i];
        }
        return false;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, Z, 9);
    }

    private int lock(int i) {
        return Math.max(4, stage.warn() + 6 - every) + i * every;
    }

    private int pop(int i) {
        return lock(i) + every - 6;
    }

    @Override
    public int duration() {
        return pop(count - 1) + 34;
    }

    private float x(int desk) {
        return sin(angles[desk]) * RING;
    }

    private float z(int desk) {
        return Z + cos(angles[desk]) * RING;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < count; i++) {
            if (t == pop(i) || t == pop(i) + 1) return List.of(new Hit.Gaze(new Vector3f(0, 2.1f, Z), 0, Z, 12));
        }
        return List.of();
    }

    /** One desk near the player, and others anywhere. */
    private List<Integer> choose() {
        Actor p = stage.target;
        int near = 0;
        for (int i = 1; i < DESKS; i++) {
            if (p.distanceXZ(x(i), z(i)) < p.distanceXZ(x(near), z(near))) near = i;
        }
        if (stage.random.nextBoolean()) near = (near + (stage.random.nextBoolean() ? 1 : DESKS - 1)) % DESKS;
        List<Integer> set = new ArrayList<>(List.of(near));
        int wanted = Math.round(stage.option("desks-up"));
        while (set.size() < wanted) {
            int other = stage.random.nextInt(DESKS);
            if (!set.contains(other)) set.add(other);
        }
        return set;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        int i = 0;
        while (i < count - 1 && t >= lock(i + 1)) i++;
        if (t == lock(i)) {
            ups.set(i, choose());
            f.sound("block.barrel.open", 0, 1, 0, 3f, 0.8f);
        }
        List<Integer> set = ups.get(i);
        int until = pop(i) - t;
        float shake = until >= 0 && until < 20 ? sin(t * 2.4) * 0.08f * (1 - until / 20f) : 0;
        f.bone(cart).at(shake, -5 * (1 - rise), 0);
        f.bone(glass).at(shake, -5 * (1 - rise), 0);
        f.bone(lid).at(shake, -5 * (1 - rise) + (until <= 0 && until > -8 ? (8 + until) * 0.14f : 0), 0);
        for (int k = 0; k < kernels.length; k++) {
            float busy = until >= 0 && until < 30 ? 1 - until / 30f : 0.15f;
            float hop = Math.abs(sin(t * (0.2 + 0.4 * busy) + k * 1.7)) * (0.25f + busy);
            f.bone(kernels[k]).at((k % 5 - 2) * 0.36f + shake, 1.55f + hop * 0.9f - 5 * (1 - rise), Z + (k / 5 - 1) * 0.42f)
                    .rotY(k + t * 0.1 * busy).rotX(k * 0.7);
        }
        // The burst itself: popcorn flying out in every direction
        int since = -1;
        for (int k = 0; k <= i; k++) {
            if (t >= pop(k) && t < pop(k) + 9) since = t - pop(k);
        }
        for (int k = 0; k < volley.length; k++) {
            if (since < 0) {
                hide(f, volley[k]);
                continue;
            }
            double a = Math.PI * 2 * k / volley.length;
            float r = 1.2f + since * 1.1f + k % 3 * 0.6f;
            f.bone(volley[k]).at(sin(a) * r, 0.6f + k % 4 * 0.45f, Z + cos(a) * r).rotY(a + since).rotX(since);
        }
        for (int d = 0; d < DESKS; d++) {
            float up = 0;
            for (int k = 0; k <= i; k++) {
                if (ups.get(k) == null || !ups.get(k).contains(d)) continue;
                up = Math.max(up, smooth((t - lock(k)) / 8f) * (1 - smooth((t - pop(k) - 8) / 8f)));
            }
            standing[d] = up > 0.9f;
            f.bone(desks[d]).at(x(d), 0.4f * (1 - up) - 3 * (1 - rise), z(d)).rotY(angles[d])
                    .rotX((1 - up) * Math.PI / 2);
            f.bone(legs[d]).at(x(d), -3 * (1 - rise), z(d)).rotY(angles[d]).scale(1, 1 - up * 0.6f, 1);
            if (set != null && set.contains(d) && t < pop(i) && t % 8 == 0) {
                f.dust(0x60FF60, x(d), 2.2f, z(d), 4, 0.4f, 1.4f);
            }
        }
        if (until > 0 && until <= 30 && until % (until > 14 ? 6 : 3) == 0) {
            f.sound("block.note_block.hat", 0, 2, Z, 3f, 2f - until / 30f);
        }
        if (until == 30) f.notice("Get behind a desk!", 0xFFD040);
        if (until == 0) {
            f.sound("entity.firework_rocket.large_blast", 0, 2, Z, 3f, 1.3f);
            f.sound("entity.generic.explode", 0, 2, Z, 1.5f, 1.8f);
            for (int k = 0; k < 24; k++) {
                double a = Math.PI * 2 * k / 24;
                for (int r = 2; r <= 8; r += 3) {
                    f.particle("POOF", sin(a) * r, 1.2f, Z + cos(a) * r, 2, 0.3f);
                    f.particle("FIREWORK", sin(a) * r, 1.8f, Z + cos(a) * r, 1, 0.2f);
                }
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = 0;
        while (i < count - 1 && t >= pop(i) + 2) i++;
        List<Integer> set = ups.get(i);
        if (set == null) return new Coach(null, null, false, false, false, "Watch which desks flip up");
        float bx = 0;
        float bz = 0;
        double best = Double.MAX_VALUE;
        for (int d : set) {
            float sx = sin(angles[d]) * (RING + 0.9f);
            float sz = Z + cos(angles[d]) * (RING + 0.9f);
            double away = me.distanceXZ(sx, sz);
            if (away < best) {
                best = away;
                bx = sx;
                bz = sz;
            }
        }
        return Coach.run(bx, bz, "Get behind a standing desk");
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
