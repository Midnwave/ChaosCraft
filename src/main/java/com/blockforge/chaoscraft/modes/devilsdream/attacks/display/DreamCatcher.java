package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A dreamcatcher as wide as the room hangs overhead and slams flat. It turns before every drop so that
 * one of its threads lies right over you: only the holes in the web are safe.
 */
final class DreamCatcher extends NightHunt {
    private static final float RIM = 9.8f;
    private static final float[] SHARES = {0.25f, 0.49f, 0.74f};

    private Bone rim, web, shadow;
    private int drops, spokes, period, first, booked;
    private float width;
    private float[] turns, atX, atZ;
    private int[] slam;

    @Override
    protected void build() {
        drops = Math.round(stage.option("drops"));
        spokes = Math.round(stage.option("spokes"));
        width = 0.42f * Math.max(0.8f, Math.min(1.35f, stage.size()));
        period = Math.max(lead() + 16, ticks(56 + stage.option("rest-ticks")));
        first = stage.warn() + lead();
        // The last drop comes twice, half a spoke round the second time
        turns = new float[drops + 1];
        atX = new float[drops + 1];
        atZ = new float[drops + 1];
        slam = new int[drops + 1];
        for (int i = 0; i <= drops; i++) slam[i] = first + i * period;
        slam[drops] = slam[drops - 1] + Math.max(30, ticks(36));

        rim = bone();
        ring(rim, "stripped_oak_wood", RIM, 36, 0.55f, 0.45f, 0);
        ring(rim, "brown_wool", RIM - 0.35f, 30, 0.2f, 0.3f, 0.1f);
        for (int i = 0; i < 10; i++) {
            float[] at = polar(TAU * i / 10, RIM);
            box(rim, "brown_wool", at[0], -0.6f, at[1], 0.08f, 1.2f, 0.08f);
            box(rim, "quartz_block", at[0], -1.25f, at[1], 0.4f, 0.4f, 0.4f);
            box(rim, i % 2 == 0 ? "white_wool" : "light_blue_wool", at[0], -2.0f, at[1], 0.55f, 1.2f, 0.12f);
            box(rim, "black_wool", at[0], -2.8f, at[1], 0.3f, 0.5f, 0.1f);
        }
        web = bone();
        for (int i = 0; i < spokes; i++) {
            float[] end = polar(TAU * i / spokes, RIM);
            beam(web, "white_wool", 0, 0, 0, end[0], 0, end[1], width * 0.6f);
        }
        for (float share : SHARES) ring(web, "white_wool", RIM * share, 20, width * 0.6f, 0.14f, 0);
        disc(web, "lapis_block", 0.6f, 0.3f, 0, 4);
        orb(web, "amethyst_block", 0, 0.2f, 0, 0.4f);
        shadow = ring(bone(), "black_stained_glass", RIM, 30, 0.3f, 0.04f, 0);
        hold(Fence.circle(0, 0, 8));
    }

    @Override
    public int duration() {
        return slam[drops] + 30;
    }

    private void book(int i) {
        if (i < drops) {
            Actor prey = victim(i);
            float[] drift = i == 0 ? new float[]{0, 0} : polar(roll(0, TAU), roll(0.4f, 1.6f));
            atX[i] = drift[0];
            atZ[i] = drift[1];
            float dx = prey.pos.x - atX[i], dz = prey.pos.z - atZ[i];
            turns[i] = dx * dx + dz * dz < 0.04f ? roll(0, TAU) : (float) Math.atan2(dx, dz);
        } else {
            atX[i] = atX[i - 1];
            atZ[i] = atZ[i - 1];
            turns[i] = turns[i - 1] + PI / spokes;
        }
        for (int k = 0; k < spokes; k++) {
            float[] end = polar(turns[i] + TAU * k / spokes, RIM);
            threats.add(new Hit.Lane(atX[i], atZ[i], atX[i] + end[0], atZ[i] + end[1], width, -1, 2.6f), slam[i], 4);
        }
        for (float share : SHARES) {
            threats.add(new Hit.Ring(atX[i], atZ[i], RIM * share, width, -1, 2.6f), slam[i], 4);
        }
    }

    @Override
    protected void run(int t, Frame f) {
        // The double drop is booked together with the one it follows
        while (booked <= drops && t >= slam[Math.min(booked, drops - 1)] - lead()) book(booked++);
        int next = 0;
        while (next < slam.length - 1 && t > slam[next] + 7) next++;
        int before = Math.max(0, next - 1);
        float travel = next == 0 ? 1 : smooth((t - slam[before] - 8) / 16f);
        float x = lerp(atX[before], atX[next], travel);
        float z = lerp(atZ[before], atZ[next], travel);
        float turn = turns[before] + wrap(turns[next] - turns[before]) * travel;
        int until = slam[next] - t;
        float y;
        double tilt = 0;
        if (until > 5) {
            float risen = next == 0 ? smooth(t / 30f) : smooth((t - slam[before] - 6) / 14f);
            y = 0.2f + 6.8f * risen + sin(t * 0.12f) * 0.25f;
            tilt = sin(t * 0.07f) * 0.1f;
        } else if (until > 0) {
            y = 0.15f + 6.8f * (until / 5f) * (until / 5f);
        } else {
            y = 0.15f;
        }
        if (t > slam[drops] + 8) y = 0.15f + 14 * smooth((t - slam[drops] - 8) / 20f);
        put(f, rim, x, y, z).rotY(turn).rotZ(tilt);
        put(f, web, x, y, z).rotY(turn).rotZ(tilt);
        Frame.State cast = put(f, shadow, x, 0.04f, z);
        if (until <= 0 || t > slam[drops]) cast.hide();

        if (until == 26) f.sound("block.amethyst_block.resonate", x, 4, z, 3, 0.6f);
        if (until == 6) f.sound("entity.phantom.swoop", x, 4, z, 3, 0.6f);
        if (until == 0) {
            f.sound("block.wool.break", x, 1, z, 4, 0.5f);
            f.sound("block.amethyst_cluster.break", x, 1, z, 3, 0.7f);
            for (int k = 0; k < spokes; k++) {
                float[] end = polar(turns[next] + TAU * k / spokes, RIM);
                for (int d = 2; d <= 8; d += 2) {
                    f.particle("END_ROD", x + end[0] * d / 10f, 0.3f, z + end[1] * d / 10f, 2, 0.15f);
                }
            }
            f.particle("WHITE_ASH", x, 1, z, 120, 5);
        }
        if (t % 6 == 0) {
            float[] fall = polar(t * 0.37, 1 + (t % 37) / 37f * 7);
            f.particle("CHERRY_LEAVES", x + fall[0], y, z + fall[1], 2, 0.4f);
        }
        if (t == 4) f.notice("Stand in a hole of the web", 0xC8A0FF);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
