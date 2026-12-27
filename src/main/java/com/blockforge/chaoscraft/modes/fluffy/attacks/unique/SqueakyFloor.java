package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Dangers;

import java.util.List;

/**
 * The nursery floor squeaks. Fetch the lost toys without waking the puppy: walk or run and a squeaky
 * mallet comes down where you are heading, sneak and nothing does. The puppy hiccups in its sleep.
 */
final class SqueakyFloor extends TaskScript {
    private static final float BED = 9.5f;

    private final Dangers dangers = new Dangers();
    private final Tasks.Pickups toys = new Tasks.Pickups();
    private Bone floor, puppy;
    private Bone[] things, mallets;
    private final float[][] swing = new float[4][];
    private int[] noisy, squeaked;
    private int count, every, next, squeaks, hicAt = -100;
    private float size;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("toys"));
        every = Math.max(40, Math.round(stage.option("snore-every") / stage.speed()));
        next = stage.warn() + every;

        float turn = stage.random.nextFloat() * 6.28f;
        things = new Bone[count];
        String[] colours = {"red_wool", "lime_wool", "light_blue_wool", "yellow_wool", "magenta_wool"};
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, 5.5f, turn);
            toys.add(at[0], at[1]);
            Bone b = things[i] = bone();
            FluffyShapes.ball(b, colours[i % colours.length], 0, 0, 0, 0.45f);
            FluffyShapes.add(b, "white_concrete", 0, 0, 0, 1.0f, 0.16f, 0.16f);
            FluffyShapes.add(b, "gold_block", 0, 0.55f, 0, 0.2f, 0.2f, 0.2f);
        }
        floor = bone();
        String[] tiles = {"pink_wool", "white_wool", "yellow_wool", "light_blue_wool"};
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (x * x + z * z > 12) continue;
                FluffyShapes.add(floor, tiles[Math.floorMod(x + 2 * z, 4)], x * 2.5f, 0.03f, z * 2.5f, 2.4f, 0.04f, 2.4f);
            }
        }
        puppy = bone();
        FluffyShapes.ball(puppy, "brown_wool", 0, 1.0f, 0.5f, 1.2f);
        FluffyShapes.dogHead(puppy, 1.1f, 0.9f, "white_wool", "brown_wool");
        mallets = new Bone[swing.length];
        for (int i = 0; i < mallets.length; i++) {
            mallets[i] = bone();
            FluffyShapes.add(mallets[i], "red_concrete", 0, 0.7f, 0, 2.4f, 1.3f, 1.6f);
            FluffyShapes.add(mallets[i], "yellow_concrete", 0, 0.7f, 0, 2.5f, 0.4f, 1.7f);
            FluffyShapes.add(mallets[i], "stripped_birch_log", 0, 2.9f, 0, 0.45f, 3.2f, 0.45f);
        }
        noisy = new int[16];
        squeaked = new int[16];
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round((count * 105 + 150) * stage.speed());
    }

    @Override
    protected String task() {
        return "Fetch the toys without a squeak: SNEAK";
    }

    @Override
    protected boolean done() {
        return toys.all();
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int a = 0; a < Math.min(noisy.length, stage.actors.size()); a++) {
            Actor actor = stage.actors.get(a);
            boolean loud = !actor.sneaking && actor.air < 0.05f
                    && Math.hypot(actor.velocity.x, actor.velocity.z) > 0.09;
            noisy[a] = loud ? noisy[a] + 1 : 0;
            if (noisy[a] < 3 || t < squeaked[a]) continue;
            squeaked[a] = t + 14;
            int lead = Math.max(14, Math.round(18 / stage.speed()));
            float x = actor.pos.x + actor.velocity.x * lead, z = actor.pos.z + actor.velocity.z * lead;
            float out = (float) Math.hypot(x, z);
            if (out > yardRadius() - 0.5f) {
                x *= (yardRadius() - 0.5f) / out;
                z *= (yardRadius() - 0.5f) / out;
            }
            dangers.add(t + lead, t + lead + 3, new Hit.Circle(x, z, 1.5f * size, 0, 3));
            swing[squeaks++ % swing.length] = new float[]{x, z, t + lead};
            f.sound("entity.bat.ambient", actor.pos.x, 0, actor.pos.z, 2f, 1.8f);
            f.particle("NOTE", actor.pos.x, 0.4f, actor.pos.z, 4, 0.4f);
        }
        int took = toys.take(stage.actors);
        if (took >= 0) {
            f.sound("block.note_block.chime", toys.x(took), 1, toys.z(took), 2f, 1.8f);
            f.particle("HEART", toys.x(took), 1.2f, toys.z(took), 5, 0.5f);
        }
        if (toys.all()) Hics.cure(stage);
    }

    private List<Hit> hazards(int t) {
        return succeeded() || t < stage.warn() || t >= deadline() ? List.of() : dangers.at(t);
    }

    @Override
    protected void look(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 30) {
            next = t + every;
            hicAt = t;
            Hics.hic(f, 0, 2.5f, BED);
            int start = t + 16;
            float grow = Hics.ripple(0.26f, stage.speed());
            dangers.add(start, start + (int) (19 / grow),
                    tick -> new Hit.Ring(0, BED + 0.5f, 1.5f + (tick - start) * grow, 0.6f, 0, 0.7f));
        }
        f.bone(floor).at(0, -0.15f * (1 - rise), 0);
        float jolt = Hics.hop(t - hicAt, 10) * 0.6f;
        f.bone(puppy).at(0, -3 * (1 - rise) + jolt, BED + 1).rotY(Math.PI)
                .scale(1, 1 + sin(t * 0.09) * 0.05f, 1);
        if (t % 30 == 0 && !succeeded()) f.particle("CLOUD", 0.8f, 2.4f, BED, 2, 0.15f);
        for (int i = 0; i < count; i++) {
            Frame.State toy = f.bone(things[i]);
            if (toys.taken(i)) toy.hide();
            else toy.at(toys.x(i), (0.55f + sin(t * 0.1 + i) * 0.1f) * rise, toys.z(i)).rotY(t * 0.06 + i);
        }
        for (int i = 0; i < mallets.length; i++) {
            float[] s = swing[i];
            Frame.State mallet = f.bone(mallets[i]);
            if (s == null || t > s[2] + 8 || succeeded()) {
                mallet.hide();
                continue;
            }
            float left = s[2] - t;
            mallet.at(s[0], left > 0 ? Math.min(5, left * 0.6f) : 0, s[1]).scale(size);
            if (t == (int) s[2]) {
                f.sound("entity.puffer_fish.blow_up", s[0], 0, s[1], 3f, 2f);
                f.sound("block.wool.fall", s[0], 0, s[1], 3f, 0.6f);
                f.particle("CLOUD", s[0], 0.3f, s[1], 20, 1.2f);
            }
        }
        List<Hit> current = hazards(t);
        for (Hit hit : current) {
            f.hit(hit);
            if (hit instanceof Hit.Ring wave && t % 2 == 0) {
                for (int i = 0; i < 36; i++) {
                    double a = Math.PI * 2 * i / 36;
                    float x = wave.x() + sin(a) * wave.radius(), z = wave.z() + cos(a) * wave.radius();
                    if (Math.hypot(x, z) <= yardRadius()) f.particle("NOTE", x, 0.3f, z, 1, 0.05f);
                }
            }
        }
        if (t % 4 == 0) {
            for (Hit hit : hazards(t + 12)) {
                if (!current.contains(hit) && f.warnings.size() < 30) f.warn(hit, 0xFF4030);
            }
        }
    }

    /** Creeps from toy to toy and hops the snores. */
    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded()) return Coach.NONE;
        Coach to = toys.coach(me, "Sneak... not a squeak");
        boolean jump = false;
        // A jump takes two ticks to clear a ripple, so look that far ahead
        for (int k = 1; k <= 2 && me.air <= 0.001f; k++) {
            List<Hit> ahead = hazards(t + k);
            Hit[] earlier = HitMath.pair(ahead, hazards(t + k - 1));
            for (int i = 0; i < ahead.size(); i++) {
                jump |= ahead.get(i) instanceof Hit.Ring && HitMath.touches(ahead.get(i), earlier[i], me, List.of());
            }
        }
        // Hop on the spot: walking along with a ripple in mid air keeps you over it
        if (jump || me.air > 0.001f) return new Coach(null, null, jump, true, false, "Jump!");
        return new Coach(to.x(), to.z(), false, true, false, "Sneak... not a squeak");
    }
}
