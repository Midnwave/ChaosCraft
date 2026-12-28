package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.BlightJob;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/**
 * Swollen frogs squat round a black pond. Strike them by size: smallest first when the water is green,
 * biggest first when it turns red. Their tongues lash across, and their croaks roll over the mud.
 */
public class CroakingPond extends BlightJob {
    private float[][] seat;
    private int[][] seats;
    private int[] size;
    private Bone[] pads, waves, tongues;
    private Bone green, red, reeds;
    private int count, rounds, round, progress, struckAt = -100, changed = -100;
    private boolean bigFirst, firstBig;
    private final float[][] lash = new float[2][5];

    @Override
    protected void make() {
        count = Math.round(stage.option("frogs"));
        rounds = Math.round(stage.option("rounds"));
        firstBig = stage.random.nextBoolean();
        bigFirst = firstBig;
        seat = new float[count][];
        size = new int[count];
        seats = new int[rounds + 1][count];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            seat[i] = around(i, count, 7.2f, turn);
            size[i] = i;
            seats[0][i] = i;
        }
        for (int r = 1; r <= rounds; r++) {
            seats[r] = seats[r - 1].clone();
            for (int i = count - 1; i > 0; i--) {
                int k = stage.random.nextInt(i + 1);
                int swap = seats[r][i];
                seats[r][i] = seats[r][k];
                seats[r][k] = swap;
            }
        }
        // Frog i sits in seat seats[round][i]; shuffle the first seating too
        for (int i = count - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            int swap = seats[0][i];
            seats[0][i] = seats[0][k];
            seats[0][k] = swap;
        }
        pads = new Bone[count];
        for (int i = 0; i < count; i++) {
            pads[i] = bone();
            Rot.disc(pads[i], "moss_block", 1.5f, 0.2f, 0.1f);
            pads[i].add(Rot.box("frogspawn", 1.2f, 0.25f, 0.4f, 0.8f, 0.06f, 0.8f));
            pads[i].add(Rot.box("ochre_froglight", -1.2f, 0.3f, -0.5f, 0.3f, 0.3f, 0.3f));
        }
        green = bone();
        Rot.disc(green, "warped_wart_block", 2.8f, 0.08f, 0.03f);
        red = bone();
        Rot.disc(red, "nether_wart_block", 2.8f, 0.08f, 0.03f);
        reeds = bone();
        for (int i = 0; i < 40; i++) {
            float[] at = around(i, 40, 12.6f + (i % 3) * 0.5f, 0);
            float h = 1.4f + (i % 5) * 0.45f;
            reeds.add(Rot.box(i % 2 == 0 ? "muddy_mangrove_roots" : "warped_roots", at[0], h / 2, at[1], 0.35f, h, 0.35f)
                    .rotZ((i % 3 - 1) * 0.15));
        }
        waves = new Bone[2];
        for (int w = 0; w < 2; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "mud", 1, 28, 0.06f, 0.35f, 0.18f);
        }
        tongues = new Bone[2];
        for (int i = 0; i < 2; i++) {
            tongues[i] = bone();
            tongues[i].add(Rot.box("red_mushroom_block", 0, 0, 0.5f, 1, 1, 1));
            lash[i][4] = -1000;
        }
        int croak = Math.max(36, ticks(stage.option("croak-ticks")));
        float speed = 0.3f * stage.speed();
        for (int n = 0, start = stage.warn() + 26; start < deadline(); start += croak, n++) {
            float[] from = seat[n % count];
            for (int k = 0; k * speed < 18 && start + k < deadline(); k++) {
                plan(start + k, 1, new Hit.Ring(from[0], from[1], 1 + k * speed, 0.5f * stage.size(), 0, 0.4f));
            }
        }
    }

    /** How big frog i is drawn. */
    private float scale(int i) {
        return 1.6f + size[i] * (4.2f / Math.max(1, count - 1));
    }

    private float[] place(int i, int t) {
        float[] to = seat[seats[Math.min(round, rounds - 1)][i]];
        if (round == 0 || round >= rounds) return new float[]{to[0], to[1], 0};
        float p = smooth((t - changed) / 18f);
        float[] from = seat[seats[round - 1][i]];
        return new float[]{lerp(from[0], to[0], p), lerp(from[1], to[1], p), sin(p * Math.PI) * (3 + size[i] * 0.3f)};
    }

    /** The frog that has to be struck next. */
    private int next() {
        return bigFirst ? count - 1 - progress : progress;
    }

    @Override
    protected int window() {
        return 90 + rounds * (count * 60 + 40);
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected String task() {
        return firstBig ? "Red water: strike the frogs BIGGEST first." : "Green water: strike the frogs SMALLEST first.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == 2) {
            f.sign(bigFirst ? "RED: BIGGEST FIRST" : "GREEN: SMALLEST FIRST", 6, bigFirst ? Rot.BLOOD : Rot.SICK);
        }
        int every = Math.max(notice() + 8, ticks(stage.option("lash-ticks")));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t + notice() < deadline()) {
            int frog = stage.random.nextInt(count);
            float[] p = place(frog, t);
            float dx = stage.target.pos.x - p[0], dz = stage.target.pos.z - p[1];
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            float[] l = lash[(t - stage.warn()) / every % 2];
            l[0] = p[0];
            l[1] = p[1];
            l[2] = (float) Math.atan2(dx, dz);
            l[3] = length + 4;
            l[4] = t + notice();
            plan(t + notice(), 3, new Hit.Lane(p[0], p[1], p[0] + dx / length * l[3], p[1] + dz / length * l[3],
                    1.5f * stage.size(), 0.3f, 2.2f));
            f.sound("entity.frog.ambient", p[0], 1, p[1], 3f, 0.5f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(4));
        if (now - struckAt < 8 || round >= rounds) return;
        // Struck ones are gulping and cannot be hit again this round
        if (bigFirst ? size[i] > next() : size[i] < next()) return;
        struckAt = now;
        if (size[i] != next()) {
            progress = 0;
            plan(now + notice(), 3, new Hit.Circle(by.pos.x, by.pos.z, 2f, 0, 3));
            return;
        }
        if (++progress < count) return;
        progress = 0;
        round++;
        changed = now;
        bigFirst = !bigFirst;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 24f);
        boolean open = !succeeded() && t >= stage.warn() - 10 && t - changed >= 20 && round < rounds;
        Rot.pose(f, reeds).at(0, -4 * (1 - rise), 0);
        if (bigFirst) {
            f.bone(green).hide();
            Rot.pose(f, red).at(0, 0, 0).rotY(t * 0.01).scale(rise);
        } else {
            f.bone(red).hide();
            Rot.pose(f, green).at(0, 0, 0).rotY(t * 0.01).scale(rise);
        }
        for (int i = 0; i < count; i++) {
            Rot.pose(f, pads[i]).at(seat[i][0], -1 * (1 - rise), seat[i][1]).scale(1 + 0.02f * sin(t * 0.1 + i));
        }
        for (int i = 0; i < count; i++) {
            float[] p = place(i, t);
            boolean taken = bigFirst ? size[i] > next() : size[i] < next();
            float big = scale(i);
            float y = 0.2f + p[2] + (1 - rise) * 6 - (taken && !succeeded() ? 0.2f : 0);
            float yaw = (float) Math.toDegrees(Math.atan2(p[0], -p[1]));
            float throat = !taken && (t + i * 17) % 50 < 8 ? 1.12f : 1;
            f.prop("frog" + i, "mob:frog", p[0], y, p[1], yaw, big * throat * (taken ? 0.85f : 1));
            float wide = 0.6f + size[i] * (0.7f / Math.max(1, count - 1));
            if (open && !taken) f.target("frog" + i, p[0], 0.9f, p[1], wide);
            if (taken && !succeeded() && t % 6 == 0) f.particle("BUBBLE_POP", p[0], 1, p[1], 4, 0.4f);
            if ((t + i * 17) % 50 == 0) f.sound("entity.frog.ambient", p[0], 1, p[1], 3f, 1.6f - size[i] * 0.2f);
        }
        for (int i = 0; i < 2; i++) {
            float[] l = lash[i];
            int since = t - (int) l[4];
            if (since < -notice() || since > 8 || succeeded()) {
                f.bone(tongues[i]).hide();
                continue;
            }
            if (since < -5) {
                f.bone(tongues[i]).hide();
                if (t % 5 == 0) Rot.trail(f, Rot.BLOOD, l[0], l[1], l[0] + sin(l[2]) * l[3], l[1] + cos(l[2]) * l[3], 1, 16);
                continue;
            }
            float out = smooth((since + 5) / 5f) - smooth((since - 2) / 6f);
            Rot.pose(f, tongues[i]).at(l[0], 1.1f, l[1]).rotY(l[2]).scale(0.45f, 0.3f, Math.max(0.1f, l[3] * out));
            if (since == 0) f.sound("entity.frog.tongue", l[0], 1, l[1], 4f, 0.6f);
        }
        for (int w = 0; w < 2; w++) f.bone(waves[w]).hide();
        int slot = 0;
        if (!succeeded()) {
            for (Hit hit : planned(t)) {
                if (hit instanceof Hit.Ring ring && slot < waves.length) {
                    Rot.pose(f, waves[slot++]).at(ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
                    if (ring.radius() < 1 + 0.4f * stage.speed()) f.sound("entity.frog.long_jump", ring.x(), 1, ring.z(), 4f, 0.4f);
                }
            }
        }
        if (t == changed + 2 && round < rounds) {
            f.sign(bigFirst ? "RED: BIGGEST FIRST" : "GREEN: SMALLEST FIRST", 6, bigFirst ? Rot.BLOOD : Rot.SICK);
            f.sound("entity.frog.death", 0, 1, 0, 3f, 0.6f);
        }
        if (t % 5 == 0) f.particle("BUBBLE_POP", 0, 0.3f, 0, 10, 1.8f);
        if (t % 8 == 0) f.particle("SPORE_BLOSSOM_AIR", 0, 2, 0, 40, 8f);
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (round >= rounds || t < stage.warn() - 10) return Coach.NONE;
        int want = next();
        for (int i = 0; i < count; i++) {
            if (size[i] != want) continue;
            float[] p = place(i, Math.max(t, changed + 18));
            float length = (float) Math.max(0.5, Math.hypot(p[0], p[1]));
            Coach go = Coach.run(p[0] * (1 - 2.2f / length), p[1] * (1 - 2.2f / length), "Strike by size").lookingAt(p[0], p[1]);
            return t - struckAt >= 10 && t - changed >= 22 && me.distanceXZ(p[0], p[1]) <= 3.5f ? go.striking("frog" + i) : go;
        }
        return Coach.NONE;
    }
}
