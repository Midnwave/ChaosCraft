package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A great lens hangs under the roof and burns a spot onto the floor that creeps after you. The roof is
 * held up by chains on iron anchors: lead the burning spot across each one and let it melt through.
 */
public class BurningGlass extends JailTask {
    private static final int MELT = 15;

    private float[][] anchors;
    private int[] melted;
    private Bone[] posts, stumps, glows;
    private Bone lens, beam, spotRing;
    private float spotX, spotZ;
    private int nextShard;
    private boolean moving;

    @Override
    protected void make() {
        int count = Math.round(stage.option("anchors"));
        anchors = new float[count][];
        melted = new int[count];
        posts = new Bone[count];
        stumps = new Bone[count];
        glows = new Bone[count];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            double a = turn + Math.PI * 2 * i / count;
            float x = sin(a) * 6.2f, z = cos(a) * 6.2f;
            anchors[i] = new float[]{x, z};
            Bone post = posts[i] = bone();
            Yard.post(post, 0, 0, 3.0f, 0.55f);
            Yard.box(post, "iron_block", 0, 3.1f, 0, 0.9f, 0.3f, 0.9f);
            Yard.chain(post, 0, 3.2f, 0, -x * 0.45f, 8.6f, -z * 0.45f, 0.16f);
            Yard.ring(post, "orange_concrete", 1.7f, 16, 0.12f, 0.05f, 0.05f);
            Bone stump = stumps[i] = bone();
            Yard.box(stump, "polished_blackstone", 0, 0.25f, 0, 0.9f, 0.5f, 0.9f);
            Yard.part(stump, "iron_block", 0.2f, 0.7f, 0, 0.55f, 0.8f, 0.55f).rotZ(0.4);
            Yard.part(stump, "magma_block", 0, 0.55f, 0, 0.75f, 0.25f, 0.75f).glow(0xFF6A10);
            Yard.part(stump, "iron_chain[axis=x]", 0.9f, 0.12f, 0.3f, 1.4f, 0.4f, 0.4f).rotY(0.5);
            glows[i] = bone();
            Yard.part(glows[i], "orange_stained_glass", 0, 0, 0, 0.8f, 1, 0.8f);
        }
        // Start the spot on the far side of the yard from where you are
        double from = turn + Math.PI / count;
        spotX = sin(from) * 8.5f;
        spotZ = cos(from) * 8.5f;
        lens = bone();
        Yard.ring(lens, "gold_block", 2.0f, 24, 0.32f, 0.3f, 0);
        Yard.ring(lens, "polished_blackstone", 2.35f, 24, 0.2f, 0.2f, 0);
        Yard.disc(lens, "light_blue_stained_glass", 1.9f, 0.12f, 0);
        Yard.disc(lens, "white_stained_glass", 1.1f, 0.22f, 0);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            Yard.chain(lens, sin(a) * 2.3f, 0, cos(a) * 2.3f, sin(a) * 3.4f, 2.8f, cos(a) * 3.4f, 0.1f);
        }
        beam = bone();
        Yard.part(beam, "orange_stained_glass", 0, 0, 0.5f, 0.55f, 0.55f, 1).glow(0xFFA030);
        Yard.part(beam, "shroomlight", 0, 0, 0.5f, 0.2f, 0.2f, 1);
        spotRing = bone();
        Yard.ring(spotRing, "magma_block", 1.0f, 18, 0.2f, 0.06f, 0.07f);
        Yard.disc(spotRing, "yellow_stained_glass", 0.7f, 0.06f, 0.05f);
        nextShard = stage.warn() + pace(40);
    }

    @Override
    protected int window() {
        return 260 + anchors.length * 180;
    }

    @Override
    protected String task() {
        return "Lead the burning spot over each chain anchor!";
    }

    private float spotRadius() {
        return 1.15f * stage.size();
    }

    private float spotSpeed() {
        return stage.option("spot-speed") * stage.speed();
    }

    private int next() {
        int best = -1;
        for (int i = 0; i < anchors.length; i++) {
            if (melted[i] < MELT && (best < 0 || Math.hypot(anchors[i][0] - spotX, anchors[i][1] - spotZ)
                    < Math.hypot(anchors[best][0] - spotX, anchors[best][1] - spotZ))) best = i;
        }
        return best;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn()) {
            moving = true;
            Actor who = stage.target;
            float dx = who.pos.x - spotX, dz = who.pos.z - spotZ;
            float away = (float) Math.hypot(dx, dz);
            if (away > 0.05f) {
                float step = Math.min(away, spotSpeed());
                spotX += dx / away * step;
                spotZ += dz / away * step;
            }
            for (int i = 0; i < anchors.length; i++) {
                if (melted[i] >= MELT || Math.hypot(anchors[i][0] - spotX, anchors[i][1] - spotZ) > 1.7f * stage.size()) {
                    continue;
                }
                melted[i]++;
                if (melted[i] % 5 == 0) {
                    f.sound("block.lava.extinguish", anchors[i][0], 2, anchors[i][1], 2.5f, 0.7f + melted[i] / 30f);
                    f.particle("LAVA", anchors[i][0], 2.6f, anchors[i][1], 8, 0.4f);
                }
                if (melted[i] >= MELT) {
                    f.sound("block.chain.break", anchors[i][0], 4, anchors[i][1], 3f, 0.5f);
                    f.sound("block.anvil.destroy", anchors[i][0], 1, anchors[i][1], 2f, 0.7f);
                    f.particle("EXPLOSION", anchors[i][0], 2.5f, anchors[i][1], 6, 0.7f);
                }
            }
        }
        if (t >= nextShard) {
            float x = stage.target.pos.x, z = stage.target.pos.z;
            strike(new Hit.Circle(x, z, 1.5f * stage.size(), 0, 2.4f), t, lead(), 4);
            nextShard = t + pace(stage.option("shard-ticks"));
        }
    }

    @Override
    protected boolean done() {
        for (int m : melted) if (m < MELT) return false;
        return true;
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        if (!moving) return;
        // Where the spot will be, if you stay where you are
        Actor who = stage.target;
        float dx = who.pos.x - spotX, dz = who.pos.z - spotZ;
        float away = (float) Math.hypot(dx, dz);
        float go = Math.min(away, spotSpeed() * Math.max(0, t - now));
        float x = away > 0.05f ? spotX + dx / away * go : spotX;
        float z = away > 0.05f ? spotZ + dz / away * go : spotZ;
        out.add(new Hit.Circle(x, z, spotRadius(), 0, 2.4f));
    }

    /** The spot follows you, so the coach treats where it is now as something to keep well clear of. */
    @Override
    protected void shun(int t, List<Hit> out) {
        if (moving) out.add(new Hit.Circle(spotX, spotZ, spotRadius() + 0.5f, 0, 2.4f));
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        boolean over = succeeded();
        for (int i = 0; i < anchors.length; i++) {
            float x = anchors[i][0], z = anchors[i][1];
            boolean gone = melted[i] >= MELT;
            if (gone) {
                f.bone(posts[i]).hide();
                f.bone(stumps[i]).at(x, 0, z);
                f.bone(glows[i]).hide();
                if (t % 6 == 0) f.particle("SMOKE", x, 1, z, 6, 0.4f);
                continue;
            }
            f.bone(stumps[i]).hide();
            f.bone(posts[i]).at(x, -6 * (1 - rise), z);
            float heat = melted[i] / (float) MELT;
            if (heat > 0) f.bone(glows[i]).at(x, 1.5f, z).scale(1, 3 * heat, 1);
            else f.bone(glows[i]).hide();
        }
        float lx = spotX * 0.35f, lz = spotZ * 0.35f;
        float drop = over ? smooth((t - succeededAt()) / 20f) : 0;
        f.bone(lens).at(lx, 9.5f - 8.8f * drop + 5 * (1 - rise), lz).rotX(spotZ * 0.03f + drop * 0.6f)
                .rotZ(-spotX * 0.03f);
        if (over || t < stage.warn()) {
            f.bone(beam).hide();
        } else {
            float dx = spotX - lx, dy = -9.4f, dz = spotZ - lz;
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            f.bone(beam).at(lx, 9.4f, lz).rotY(Math.atan2(dx, dz)).rotX(Math.asin(-dy / length)).scale(1, 1, length);
        }
        if (over) {
            f.bone(spotRing).hide();
        } else {
            f.bone(spotRing).at(spotX, 0, spotZ).scale(spotRadius(), 1, spotRadius()).rotY(t * 0.11);
            if (t % 2 == 0) {
                f.particle("FLAME", spotX, 0.15f, spotZ, 7, spotRadius() * 0.45f);
                if (t % 6 == 0) f.particle("LAVA", spotX, 0.2f, spotZ, 2, 0.5f);
            }
            if (t >= stage.warn() && t % 12 == 0) f.sound("block.fire.ambient", spotX, 0, spotZ, 3f, 0.8f);
        }
        if (t == 2) f.sound("block.beacon.activate", 0, 8, 0, 3f, 0.7f);
        for (Strike strike : strikes) {
            if (!(strike.zone instanceof Hit.Circle c)) continue;
            int left = strike.from - t;
            if (left > 0 && left <= 10) {
                f.prop("shard" + strike.from, "item:amethyst_shard", c.x(), left * 0.8f, c.z(), t * 0.3f, 2.4f);
                f.particle("END_ROD", c.x(), left * 0.8f, c.z(), 1, 0.1f);
            }
            if (left == 0) {
                f.sound("block.glass.break", c.x(), 0, c.z(), 3f, 0.6f);
                f.particle("CRIT", c.x(), 0.3f, c.z(), 24, 0.9f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int i = next();
        if (i < 0) return Coach.NONE;
        // Stand past the anchor, seen from the spot, so it has to cross the anchor to reach you
        float ax = anchors[i][0], az = anchors[i][1];
        float dx = ax - spotX, dz = az - spotZ;
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.3f) {
            dx = ax;
            dz = az;
            length = (float) Math.hypot(dx, dz);
        }
        float gx = ax + dx / length * 3.4f, gz = az + dz / length * 3.4f;
        float out = (float) Math.hypot(gx, gz);
        if (out > yardRadius() - 0.6f) {
            gx *= (yardRadius() - 0.6f) / out;
            gz *= (yardRadius() - 0.6f) / out;
        }
        // Too close: get some distance back before setting it up again
        if (moving && me.distanceXZ(spotX, spotZ) < spotRadius() + 1.6f) return away(me, gx, gz);
        // Do not walk through the spot to get there
        float mx = gx - me.pos.x, mz = gz - me.pos.z;
        float run = (float) Math.hypot(mx, mz);
        float clear = spotRadius() + 1.3f;
        if (run > 0.5f && fromLine(spotX, spotZ, me.pos.x, me.pos.z, gx, gz) < clear) {
            float side = (mx * (me.pos.z - spotZ) - mz * (me.pos.x - spotX)) > 0 ? -1 : 1;
            float px = -mz / run * side, pz = mx / run * side;
            float wx = spotX + px * (clear + 1), wz = spotZ + pz * (clear + 1);
            if (Math.hypot(wx, wz) > yardRadius() - 0.6f) {
                wx = spotX - px * (clear + 1);
                wz = spotZ - pz * (clear + 1);
            }
            return Coach.run(wx, wz, "Round the spot");
        }
        return Coach.run(gx, gz, "Draw it over the anchor");
    }

    private Coach away(Actor me, float gx, float gz) {
        float bx = me.pos.x, bz = me.pos.z, best = -1000;
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            float x = me.pos.x + sin(a) * 4, z = me.pos.z + cos(a) * 4;
            if (Math.hypot(x, z) > yardRadius() - 0.8f) continue;
            float score = (float) Math.hypot(x - spotX, z - spotZ) - 0.2f * (float) Math.hypot(x - gx, z - gz)
                    + fromLine(spotX, spotZ, me.pos.x, me.pos.z, x, z);
            if (score > best) {
                best = score;
                bx = x;
                bz = z;
            }
        }
        return Coach.run(bx, bz, "Stay ahead of the spot");
    }
}
