package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A vulture the size of a wagon circles and stoops. Wings hung low mean it rakes your shins, so jump;
 * wings raised mean it comes at your head, so duck. Sometimes it pulls out of the dive early.
 */
class CarrionVulture extends Dart {
    private static final float RUN = 8, HALF = 3.5f, NEAR = 3.5f;

    private Bone body, head, gape, crest;
    private Bone[] wings;
    private boolean[] high, feint, known;
    private float[] way;
    private float[][] at;

    @Override
    protected void build() {
        int n = count("dives");
        high = new boolean[n];
        feint = new boolean[n];
        known = new boolean[n];
        way = new float[n];
        at = new float[n][];
        for (int i = 0; i < n; i++) {
            high[i] = stage.random.nextBoolean();
            way[i] = stage.random.nextFloat() * TAU;
        }
        if (n > 1) high[1] = !high[0];
        int feints = Math.min(count("feints"), n - 2);
        for (int k = 0; k < feints; ) {
            int i = 1 + stage.random.nextInt(n - 1);
            if (feint[i]) continue;
            feint[i] = true;
            k++;
        }
        // Built with its beak toward +z, its middle at height 0
        body = bone();
        body.add(block("brown_wool", 0, 0, -0.1f, 0.9f, 0.55f, 1.6f));
        body.add(block("black_wool", 0, 0.05f, -1.1f, 0.6f, 0.3f, 0.7f));
        body.add(block("black_wool", 0, 0.02f, -1.6f, 1.1f, 0.12f, 0.5f));
        body.add(block("white_wool", 0, 0.1f, 0.75f, 0.75f, 0.5f, 0.3f));
        for (float side : new float[]{-1, 1}) {
            body.add(block("yellow_terracotta", side * 0.25f, -0.38f, 0.2f, 0.14f, 0.35f, 0.14f));
        }
        head = bone();
        head.add(block("pink_terracotta", 0, 0.2f, 1.05f, 0.26f, 0.26f, 0.55f).rotX(-0.3));
        head.add(block("pink_terracotta", 0, 0.38f, 1.4f, 0.42f, 0.36f, 0.42f));
        head.add(block("yellow_terracotta", 0, 0.34f, 1.75f, 0.2f, 0.2f, 0.36f));
        head.add(block("black_concrete", 0, 0.24f, 1.93f, 0.14f, 0.16f, 0.14f));
        gape = bone();
        crest = bone();
        for (float side : new float[]{-1, 1}) {
            gape.add(block("redstone_block", side * 0.24f, 0.45f, 1.45f, 0.1f, 0.14f, 0.14f).glow(0xFF2222));
            crest.add(block("diamond_block", side * 0.24f, 0.45f, 1.45f, 0.1f, 0.14f, 0.14f).glow(0x33BBFF));
        }
        wings = new Bone[2];
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? -1 : 1;
            wings[k] = bone();
            wings[k].add(block("brown_wool", side * 1.25f, 0.05f, 0.1f, 1.8f, 0.22f, 1));
            wings[k].add(block("black_wool", side * 2.55f, 0.05f, -0.05f, 1, 0.16f, 0.85f));
            for (int q = 0; q < 3; q++) {
                wings[k].add(block("black_wool", side * (3.2f + q * 0.1f), 0.05f, 0.25f - q * 0.35f, 0.55f, 0.1f, 0.2f));
            }
        }
        rail(fence(0));
    }

    private int hover() {
        return ticks(24, 18);
    }

    private int dive() {
        return ticks(stage.option("dive-ticks"), 20);
    }

    private int start(int i) {
        return stage.warn() + hover() + i * (hover() + dive());
    }

    @Override
    public int duration() {
        return start(way.length - 1) + dive() + 26;
    }

    private float along(int i, int t) {
        return -RUN + 2 * RUN * (t - start(i)) / dive();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < way.length; i++) {
            if (!known[i] || feint[i] || t < start(i) || t > start(i) + dive()) continue;
            float d = along(i, t);
            if (Math.abs(d) > NEAR) continue;
            float s = sin(way[i]), c = cos(way[i]);
            float x = at[i][0] + s * d, z = at[i][1] + c * d;
            hits.add(new Hit.Lane(x - c * HALF, z + s * HALF, x + c * HALF, z - s * HALF, 0.7f * stage.size(),
                    high[i] ? HIGH : 0, high[i] ? 2.3f : LOW));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        // Circling overhead
        double turn = t * 0.07;
        float x = sin(turn) * 6, z = cos(turn) * 6, y = 7 + 6 * (1 - smooth(t / 24f));
        double yaw = turn + PI / 2;
        double flap = 0.45 * sin(t * 0.3);
        boolean low = false, up = false;
        for (int i = 0; i < way.length; i++) {
            if (t >= start(i) - hover() && t < start(i) + dive()) {
                // The pose is shown the whole time it lines you up
                low = !high[i];
                up = high[i];
                flap = high[i] ? 0.85 : -0.7;
                if (t == start(i) - hover() + 2) {
                    f.sound("entity.phantom.ambient", x, y, z, 3f, high[i] ? 1.6f : 0.5f);
                    f.notice(high[i] ? "Wings up - duck!" : "Wings down - jump!", high[i] ? 0x55CCFF : 0xFF5544);
                }
            }
            if (t == start(i)) {
                at[i] = spot(8);
                known[i] = true;
                replan();
                f.sound("entity.phantom.swoop", at[i][0], 3, at[i][1], 3f, 0.6f);
            }
            if (!known[i] || t < start(i) || t > start(i) + dive()) continue;
            float d = along(i, t), s = sin(way[i]), c = cos(way[i]);
            float level = high[i] ? 1.85f : 0.3f;
            // Down to its height before it reaches you, and away afterwards
            float height = level + 4.5f * smooth((Math.abs(d) - NEAR) / (RUN - NEAR));
            if (feint[i] && d > -5) {
                float k = (d + 5) / (RUN + 5);
                d = -5 + 3 * sin(PI * Math.min(1, k * 1.5f) / 2) + 5 * k;
                height = level + 1.6f + 8 * k;
                if (t == start(i) + dive() / 3) f.sound("entity.vex.ambient", at[i][0], 3, at[i][1], 3f, 0.6f);
            }
            x = at[i][0] + s * d;
            z = at[i][1] + c * d;
            y = height;
            yaw = way[i];
            if (Math.abs(d) < NEAR && !feint[i]) flap = 0;
            if (t % 2 == 0) f.particle("SMOKE", x, y, z, 5, 0.5f);
        }
        f.bone(body).at(x, y, z).rotY(yaw);
        f.bone(head).at(x, y, z).rotY(yaw);
        Frame.State red = f.bone(gape).at(x, y, z).rotY(yaw);
        Frame.State blue = f.bone(crest).at(x, y, z).rotY(yaw);
        if (!low) red.hide();
        if (!up) blue.hide();
        for (int k = 0; k < 2; k++) {
            f.bone(wings[k]).at(x, y, z).rotY(yaw).rotZ((k == 0 ? -1 : 1) * flap);
        }
        if ((low || up) && t % 3 == 0) f.dust(low ? 0xFF3322 : 0x44BBFF, x, y + 0.9f, z, 4, 0.3f, 1.8f);
    }
}
