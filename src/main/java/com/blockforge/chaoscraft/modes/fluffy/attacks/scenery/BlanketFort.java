package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Vector3f;

/**
 * A bedtime storm breaks over the garden. Only the blanket fort keeps the lightning off, and the wind
 * keeps dragging it somewhere new: everybody has to get inside before the big flash.
 */
final class BlanketFort extends FluffyYard {
    private static final String[] CLOTH = {"pink_wool", "light_blue_wool", "yellow_wool", "lime_wool",
            "magenta_wool", "orange_wool"};

    private Bone fort;
    private Bone[] clouds;
    private float[][] spots;
    private float radius;
    private int rounds, length, strays;

    @Override
    protected float yard() {
        return 13;
    }

    @Override
    protected int lead() {
        return Math.max(32, super.lead());
    }

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        length = Math.max(40, beat(stage.option("round-ticks")));
        strays = Math.round(stage.option("stray-bolts"));
        radius = stage.option("fort-radius") * (0.85f + 0.15f * size);

        spots = new float[rounds][];
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        for (int r = 0; r < rounds; r++) {
            spots[r] = pick(px, pz, r == 0);
            px = spots[r][0];
            pz = spots[r][1];
            float x = px, z = pz;
            dangers.add(flash(r), flash(r) + 3, t -> Hit.outside(x, z, radius, -1, 30));
        }

        // Four broom handles and a blanket roof with its sides tied up
        fort = bone();
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                float x = sx * radius * 0.72f, z = sz * radius * 0.72f;
                FluffyShapes.add(fort, "stripped_oak_log", x, 1.35f, z, 0.22f, 2.7f, 0.22f);
                FluffyShapes.ball(fort, "gold_block", x, 2.8f, z, 0.18f);
            }
        }
        float half = radius * 0.78f;
        for (int i = 0; i < 6; i++) {
            float x = (i - 2.5f) / 6 * half * 2;
            float sag = 3.15f - Math.abs(x) * 0.32f;
            fort.add(FluffyShapes.box(CLOTH[i], x, sag, 0, half / 3 + 0.04f, 0.14f, half * 2.1f).rotZ(-x * 0.14f));
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            float x = sin(a) * radius, z = cos(a) * radius;
            fort.add(FluffyShapes.box(CLOTH[(i + 2) % 6], x, 0.14f, z, radius * 0.55f, 0.28f, 0.45f).rotY(a));
            FluffyShapes.add(fort, "ochre_froglight", sin(a + 0.4) * half, 2.55f + 0.1f * (i % 2),
                    cos(a + 0.4) * half, 0.14f, 0.18f, 0.14f);
        }

        clouds = new Bone[6];
        for (int i = 0; i < clouds.length; i++) {
            clouds[i] = bone();
            String wool = i % 2 == 0 ? "gray_wool" : "light_gray_wool";
            FluffyShapes.ball(clouds[i], wool, 0, 0, 0, 1.6f);
            FluffyShapes.ball(clouds[i], wool, 1.5f, -0.2f, 0.3f, 1.1f);
            FluffyShapes.ball(clouds[i], wool, -1.4f, -0.3f, -0.2f, 1.0f);
        }
    }

    /** The next place for the fort: a short dash from the last one, inside the fence. */
    private float[] pick(float fromX, float fromZ, boolean first) {
        float room = yard() - radius - 0.5f;
        float[] best = {0, 0};
        float miss = Float.MAX_VALUE;
        for (int i = 0; i < 80 && miss > 0; i++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float far = 5 + stage.random.nextFloat() * 2;
            float x = fromX + sin(a) * far, z = fromZ + cos(a) * far;
            float off = Math.max(0, (float) Math.hypot(x, z) - room);
            if (first) {
                for (Actor actor : stage.actors) off += Math.max(0, actor.distanceXZ(x, z) - 8);
            }
            if (off < miss) {
                miss = off;
                float out = (float) Math.hypot(x, z);
                float pull = out > room ? room / out : 1;
                best = new float[]{x * pull, z * pull};
            }
        }
        return best;
    }

    private int flash(int round) {
        return stage.warn() + (round + 1) * length - 1;
    }

    @Override
    public int duration() {
        return stage.warn() + rounds * length + 24;
    }

    @Override
    protected void play(int t, Frame f) {
        int since = t - stage.warn();
        int r = Math.max(0, Math.min(rounds - 1, Math.floorDiv(since - 3, length)));
        int into = since - r * length;

        // The fort hops across to its new spot at the start of each round
        float[] to = spots[r];
        float[] from = r == 0 ? to : spots[r - 1];
        float hop = r == 0 ? 1 : smooth((into - 3) / 14f);
        float fx = lerp(from[0], to[0], hop), fz = lerp(from[1], to[1], hop);
        float rise = r == 0 ? smooth(t / 18f) : 1;
        f.bone(fort).at(fx, sin(hop * Math.PI) * 4 - 3 * (1 - rise), fz).rotZ(sin(hop * Math.PI * 2) * 0.12f)
                .scale(0.3f + 0.7f * rise);

        for (int i = 0; i < clouds.length; i++) {
            double a = t * 0.012 + i * Math.PI * 2 / clouds.length;
            float wide = 6 + 4 * (i % 3);
            f.bone(clouds[i]).at(sin(a) * wide, 11 + sin(t * 0.05 + i) * 0.5f, cos(a) * wide)
                    .scale(smooth(t / 30f));
        }
        for (int i = 0; i < 6; i++) {
            double a = -t * 0.07 + i * Math.PI / 3;
            f.prop("bat" + i, "mob:bat", sin(a) * 10, 5 + sin(t * 0.2 + i) * 1.2f, cos(a) * 10, (float) a, 1.3f);
        }
        for (int i = 0; i < 14; i++) {
            float x = sin(t * 2.4 + i * 1.7) * (2 + i % 7 * 1.7f), z = cos(t * 1.9 + i * 2.9) * (2 + i % 5 * 2.4f);
            if (Math.hypot(x - fx, z - fz) > radius) f.particle("RAIN", x, 0.2f + i % 3, z, 3, 0.8f);
        }
        if (t % 40 == 0) f.sound("weather.rain", 0, 3, 0, 2f, 1f);

        if (since >= 0 && since % length == 0 && since / length < rounds) {
            int round = since / length;
            f.sound("entity.breeze.jump", spots[round][0], 1, spots[round][1], 3f, 0.8f);
            f.notice("Everyone into the fort!", 0xFFD84A);
            for (int k = 0; k < strays; k++) {
                int at = t + 24 + k * 14;
                if (at + 3 > flash(round) - 30) break;
                Actor who = stage.actors.get((round + k) % stage.actors.size());
                float[] spot = aim(who, 1);
                // The first lands where you are; later ones hunt round the fort you are heading for
                if (k > 0) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    spot = new float[]{spots[round][0] + sin(a) * radius * 0.7f,
                            spots[round][1] + cos(a) * radius * 0.7f};
                }
                plan(at, at + 3, new Hit.Circle(spot[0], spot[1], 1.3f * size, -1, 3));
            }
        }
        // Stray bolts crackle down where their warnings were
        for (Hit hit : dangers.at(t)) {
            if (hit instanceof Hit.Circle bolt && !dangers.at(t - 1).contains(hit)) {
                f.lightning(bolt.x(), 0, bolt.z());
                f.particle("ELECTRIC_SPARK", bolt.x(), 0.6f, bolt.z(), 25, 0.5f);
                f.sound("entity.lightning_bolt.impact", bolt.x(), 1, bolt.z(), 2f, 1.3f);
            }
        }

        int now = Math.floorDiv(since, length);
        if (now >= 0 && now < rounds) {
            int left = flash(now) - t;
            if (left > 0 && left <= 40 && left % (left <= 16 ? 4 : 8) == 0) {
                f.sound("block.note_block.bit", fx, 1, fz, 3f, 2f - left / 40f);
                for (int i = 0; i < 20; i++) {
                    double a = Math.PI * 2 * i / 20;
                    f.dust(0x7CFF6B, fx + sin(a) * radius, 0.2f, fz + cos(a) * radius, 1, 0, 1.4f);
                }
            }
        }
        for (int k = 0; k < rounds; k++) {
            if (t != flash(k)) continue;
            float x = spots[k][0], z = spots[k][1];
            f.sound("entity.lightning_bolt.thunder", x, 2, z, 4f, 1f);
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * 2 * i / 6 + k;
                float lx = x + sin(a) * (radius + 2.5f), lz = z + cos(a) * (radius + 2.5f);
                f.lightning(lx, 0, lz);
                f.particle("ELECTRIC_SPARK", lx, 0.8f, lz, 20, 0.8f);
            }
            Vector3f top = new Vector3f(x, 3.4f, z);
            f.particle("END_ROD", top.x, top.y, top.z, 20, 0.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - stage.warn();
        int r = Math.max(0, Math.min(rounds - 1, Math.floorDiv(since - 3, length)));
        // Into the fort, on a part of the floor no stray bolt is about to hit
        float side = stage.actors.indexOf(me) == 0 || stage.actors.size() == 1 ? -0.35f : 0.35f;
        float[] to = {spots[r][0] + side, spots[r][1]};
        for (int i = 0; i < 16 && boltDue(t, to[0], to[1], 30); i++) {
            double a = i * Math.PI / 4;
            float far = (radius - 0.6f) * (i < 8 ? 0.55f : 1);
            to = new float[]{spots[r][0] + sin(a) * far, spots[r][1] + cos(a) * far};
        }
        // Do not run through a bolt as it lands: hold back a moment
        float x = me.pos.x, z = me.pos.z;
        for (int k = 0; k < 8; k++) {
            float dx = to[0] - x, dz = to[1] - z, far = (float) Math.hypot(dx, dz);
            if (far > 1e-3f) {
                float step = Math.min(Sim.SPRINT, far) / far;
                x += dx * step;
                z += dz * step;
            }
            for (Hit hit : dangers.at(t + k)) {
                if (!(hit instanceof Hit.Circle bolt) || Math.hypot(x - bolt.x(), z - bolt.z()) > bolt.radius() + 0.45f) {
                    continue;
                }
                float ax = me.pos.x - bolt.x(), az = me.pos.z - bolt.z(), off = (float) Math.hypot(ax, az);
                if (off > bolt.radius() + 0.45f) return new Coach(null, null, false, false, false, "Wait!");
                float out = bolt.radius() + 0.9f;
                if (off < 0.05f) {
                    ax = to[0] - bolt.x();
                    az = to[1] - bolt.z();
                    off = Math.max(0.05f, (float) Math.hypot(ax, az));
                }
                return Coach.run(bolt.x() + ax / off * out, bolt.z() + az / off * out, "Sidestep!");
            }
        }
        return Coach.run(to[0], to[1], "Into the fort!");
    }

    private boolean boltDue(int t, float x, float z, int within) {
        for (int k = 0; k < within; k++) {
            for (Hit hit : dangers.at(t + k)) {
                if (hit instanceof Hit.Circle bolt
                        && Math.hypot(x - bolt.x(), z - bolt.z()) < bolt.radius() + 0.45f) {
                    return true;
                }
            }
        }
        return false;
    }
}
