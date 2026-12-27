package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A command block has been corrupted and is typing commands. Each one is read out, outlined and then run:
 * fill, anvils, kill everything near it, kill everything far from it, a shock ring and a sweeping beam.
 * Some come with a green /effect clear circle for anyone who dares step over to it.
 */
public class RogueCommand extends SysZone {
    private static final int FILL = 0, ANVIL = 1, NEAR = 2, FAR = 3, RING = 4, SWEEP = 5;
    private static final String[] TYPED = {"/fill ~-3 ~ ~-3 ~3 ~3 ~3 lava", "/setblock @p anvil",
            "/kill @e[distance=..6]", "/kill @e[distance=5..]", "/summon shockwave", "/data merge {sweep:1b}"};

    private int count, think, cures;
    private int[] kind, asks, runs;
    private float[][] aim, cure;
    private Bone block, halo, green;
    private Bone[] anvils, lava;

    @Override
    protected void build() {
        count = Math.round(stage.option("commands"));
        cures = Math.round(stage.option("cures"));
        think = Math.max(notice(), ticks(stage.option("think-ticks")));
        kind = new int[count];
        asks = new int[count];
        runs = new int[count];
        aim = new float[count][2];
        cure = new float[count][];
        int at = 6;
        for (int i = 0; i < count; i++) {
            if (i == 0) kind[i] = stage.random.nextBoolean() ? FILL : ANVIL;
            else kind[i] = (kind[i - 1] + 1 + stage.random.nextInt(5)) % 6;
            asks[i] = at;
            runs[i] = Math.max(stage.warn(), at + think);
            at = runs[i] + (kind[i] == RING || kind[i] == SWEEP ? ticks(44) : ticks(16));
        }
        block = bone();
        block.add(Sys.box("command_block", 0, 0, 0, 2f, 2f, 2f));
        for (int i = 0; i < 8; i++) {
            block.add(Sys.box("black_concrete", (i & 1) * 2.1f - 1.05f, (i >> 1 & 1) * 2.1f - 1.05f,
                    (i >> 2 & 1) * 2.1f - 1.05f, 0.3f, 0.3f, 0.3f));
        }
        halo = bone();
        for (int i = 0; i < 8; i++) {
            double a = Sys.TAU * i / 8;
            halo.add(Sys.box("black_stained_glass", sin(a) * 2.6f, 0, cos(a) * 2.6f, 1.2f, 0.8f, 0.08f).rotY(a));
            halo.add(Sys.box("lime_concrete", sin(a) * 2.66f, 0.1f, cos(a) * 2.66f, 0.8f, 0.09f, 0.04f).rotY(a));
        }
        green = bone();
        Sys.outline(green, "lime_concrete", 1.1f, 1.1f, 0.18f, 0.09f);
        green.add(Sys.box("lime_stained_glass", 0, 0.05f, 0, 2.1f, 0.06f, 2.1f));
        anvils = new Bone[3];
        for (int i = 0; i < 3; i++) {
            anvils[i] = bone();
            anvils[i].add(Sys.box("anvil", 0, 0.9f, 0, 1.8f, 1.8f, 1.8f));
        }
        lava = new Bone[5];
        for (int i = 0; i < 5; i++) {
            lava[i] = bone();
            float x = i == 0 ? 0 : (i % 2 == 0 ? 2f : -2f), z = i == 0 ? 0 : (i < 3 ? 2f : -2f);
            lava[i].add(Sys.box("magma_block", x, 0, z, 1.9f, 1f, 1.9f));
            lava[i].add(Sys.box("shroomlight", x * 0.9f, 0.55f, z * 0.9f, 0.7f, 0.2f, 0.7f));
        }
        yard(Fence.circle(0, 0, 11));
    }

    @Override
    public int duration() {
        return runs[count - 1] + ticks(50);
    }

    private void issue(int i, int t) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        aim[i][0] = px;
        aim[i][1] = pz;
        int go = runs[i];
        switch (kind[i]) {
            case FILL -> plan(go, 4, new Hit.Rect(px, pz, 3f * stage.size(), 3f * stage.size(), 0, 0, Sys.FULL));
            case ANVIL -> {
                for (int k = 0; k < 3; k++) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    float x = k == 0 ? px : px + sin(a) * 2.6f, z = k == 0 ? pz : pz + cos(a) * 2.6f;
                    plan(go + k * 8, 3, new Hit.Circle(x, z, 1.5f * stage.size(), 0, Sys.ROOF));
                }
            }
            case NEAR -> plan(go, 4, new Hit.Circle(0, 0, 6f, 0, Sys.FULL));
            case FAR -> plan(go, 4, Hit.outside(0, 0, 5f, 0, Sys.FULL));
            case RING -> {
                for (int k = 0; k * 0.35f * stage.speed() < 12; k++) {
                    plan(go + k, 1, new Hit.Ring(0, 0, 0.5f + k * 0.35f * stage.speed(), 0.5f, 0, Sys.LOW));
                }
            }
            default -> {
                int long_ = ticks(40);
                for (int k = 0; k < long_; k++) {
                    float a = Sys.TAU * k / long_;
                    plan(go + k, 1, new Hit.Sector(0, 0, 0, 12, a - 0.2f, a + 0.2f, Sys.HEAD, Sys.ROOF));
                }
            }
        }
        if (cures > 0 && i % Math.max(1, count / Math.max(1, cures)) == 0) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = px + sin(a) * 4, z = pz + cos(a) * 4;
            float far = (float) Math.hypot(x, z);
            if (far > 9) {
                x *= 9 / far;
                z *= 9 / far;
            }
            cure[i] = new float[]{x, z};
        }
    }

    @Override
    protected void paint(int t, Frame f) {
        int now = -1;
        for (int i = 0; i < count; i++) {
            if (t == asks[i]) {
                issue(i, t);
                f.sign(TYPED[kind[i]], 6.8f, kind[i] == NEAR || kind[i] == FAR ? Sys.BAD : Sys.GOLD);
                f.sound("block.note_block.bit", 0, 3, 0, 3f, 0.8f + kind[i] * 0.15f);
                f.sound("block.lever.click", 0, 3, 0, 3f, 1.4f);
            }
            if (t >= asks[i] && t < runs[i] + 30) now = i;
        }
        float swell = 1;
        for (int i = 0; i < count; i++) {
            if (t >= runs[i] && t < runs[i] + 6) swell = 1.3f;
            if (t >= asks[i] && t < asks[i] + 8 && t % 4 < 2) swell = 1.12f;
        }
        float bob = 0.2f * sin(t * 0.1);
        Sys.pose(f, block).at(0, 4.6f + bob, 0).rotY(t * 0.025).scale(swell * smooth(t / 10f));
        Sys.pose(f, halo).at(0, 4.6f + bob, 0).rotY(-t * 0.04);
        for (Bone bone : anvils) f.bone(bone).hide();
        for (Bone bone : lava) f.bone(bone).hide();
        f.bone(green).hide();
        if (now < 0) return;
        float px = aim[now][0], pz = aim[now][1];
        int go = runs[now];
        if (kind[now] == ANVIL) {
            // The anvils are drawn where their zones are, falling onto them
            int slot = 0;
            for (int k = 0; k < 3; k++) {
                for (Hit hit : planned(go + k * 8)) {
                    if (!(hit instanceof Hit.Circle c) || slot >= 3) continue;
                    float drop = clamp01((t - (go + k * 8 - 14)) / 14f);
                    if (t >= go - 20 && t < go + k * 8 + 10) {
                        Sys.pose(f, anvils[slot]).at(c.x(), 12 * (1 - drop * drop), c.z()).scale(stage.size());
                    }
                    if (t == go + k * 8) {
                        f.sound("block.anvil.land", c.x(), 0, c.z(), 2f, 0.7f);
                        f.particle("EXPLOSION", c.x(), 0.6f, c.z(), 2, 0.6f);
                    }
                    slot++;
                    break;
                }
            }
        }
        if (kind[now] == FILL && t >= go - 4 && t < go + 14) {
            float up = smooth((t - go + 4) / 4f) * (1 - smooth((t - go - 6) / 8f));
            for (int i = 0; i < 5; i++) {
                Sys.pose(f, lava[i]).at(px, -0.5f + up * 0.9f, pz).scale(stage.size());
            }
            if (t == go) {
                f.sound("item.bucket.empty_lava", px, 0, pz, 3f, 0.6f);
                f.particle("LAVA", px, 0.6f, pz, 30, 2f);
            }
        }
        if (t == go) {
            f.sound("block.respawn_anchor.deplete", 0, 4, 0, 3f, 0.8f);
            if (kind[now] == NEAR) {
                for (int k = 0; k < 24; k++) {
                    double a = Sys.TAU * k / 24;
                    f.particle("SCULK_SOUL", sin(a) * 4, 0.4f, cos(a) * 4, 2, 0.8f);
                }
            }
            if (kind[now] == FAR) {
                for (int k = 0; k < 24; k++) {
                    double a = Sys.TAU * k / 24;
                    f.particle("SCULK_SOUL", sin(a) * 8, 0.4f, cos(a) * 8, 2, 0.8f);
                }
            }
        }
        if (kind[now] == RING) {
            for (Hit hit : planned(t)) {
                if (hit instanceof Hit.Ring ring && t % 2 == 0) {
                    int dots = Math.min(70, Math.round(ring.radius() * 6) + 8);
                    for (int k = 0; k < dots; k++) {
                        double a = Sys.TAU * k / dots;
                        f.particle("ELECTRIC_SPARK", sin(a) * ring.radius(), 0.25f, cos(a) * ring.radius(), 1, 0.05f);
                    }
                }
            }
        }
        if (kind[now] == SWEEP) {
            for (Hit hit : planned(t)) {
                if (hit instanceof Hit.Sector sector) {
                    float a = (sector.from() + sector.to()) / 2;
                    for (float r = 1.5f; r < 11.5f; r += 0.6f) {
                        f.dust(Sys.DATA, sin(a) * r, 1.9f, cos(a) * r, 1, 0.05f, 1.6f);
                    }
                }
            }
        }
        if (cure[now] != null && t < go + 6) {
            Sys.pose(f, green).at(cure[now][0], 0, cure[now][1]);
            if (t % 5 == 0) f.particle("HAPPY_VILLAGER", cure[now][0], 0.6f, cure[now][1], 4, 0.7f);
            if (t == go + 4) f.affect("infection", -1, cure[now][0], cure[now][1], 1.3f);
        }
    }
}
