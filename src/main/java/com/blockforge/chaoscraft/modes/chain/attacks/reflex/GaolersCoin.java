package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The gaoler tosses a huge coin. Gold key up: stand on the coin. Iron skull up: get well away from it. Read it
 * as it lands, and watch it: sometimes it wobbles and turns over.
 */
public class GaolersCoin extends Reflex {
    private static final float KEEP = 1.6f, FLEE = 3.0f;
    private static final int WOBBLE = 8;

    private int fly, read;
    private int[] starts, face;
    private boolean[] gold, turns;
    private float[][] at;
    private Bone coin, keySide, skullSide;

    @Override
    protected void build() {
        int tosses = Math.round(stage.option("tosses"));
        fly = beat(20, 16);
        read = beat(stage.option("read-ticks"), 22);
        starts = new int[tosses];
        face = new int[tosses];
        gold = new boolean[tosses];
        turns = new boolean[tosses];
        at = new float[tosses][];
        for (int i = 0; i < tosses; i++) {
            starts[i] = stage.warn() - 10 + i * (fly + WOBBLE + read + 12);
            gold[i] = i == 1 || (i > 1 && stage.random.nextBoolean());
            turns[i] = i > 0 && stage.random.nextFloat() < 0.35f;
            face[i] = -1;
        }
        float s = 1.3f;
        coin = bone();
        for (int i = 0; i < 6; i++) {
            Gear.box(coin, "polished_blackstone", 0, 0, 0, s * 1.72f, 0.2f, s * 1.72f).rotY(Math.PI / 12 * i);
        }
        keySide = bone();
        Gear.disc(keySide, "gold_block", s * 0.95f, 0.06f, 0.12f);
        Gear.box(keySide, "black_concrete", 0.1f, 0.2f, 0, 1.4f, 0.04f, 0.24f);
        Gear.box(keySide, "black_concrete", 0.6f, 0.2f, 0.24f, 0.2f, 0.04f, 0.34f);
        Gear.box(keySide, "black_concrete", 0.3f, 0.2f, 0.2f, 0.18f, 0.04f, 0.26f);
        Gear.box(keySide, "black_concrete", -0.65f, 0.2f, 0, 0.55f, 0.04f, 0.55f).rotY(Math.PI / 4);
        Gear.box(keySide, "gold_block", -0.65f, 0.22f, 0, 0.22f, 0.04f, 0.22f).rotY(Math.PI / 4);
        // The skull hangs under the coin and shows when it lands that way up
        skullSide = bone();
        Gear.disc(skullSide, "iron_block", s * 0.95f, 0.06f, -0.18f);
        Gear.box(skullSide, "bone_block", 0, -0.24f, 0.15f, 1.05f, 0.06f, 0.95f);
        Gear.box(skullSide, "bone_block", 0, -0.24f, -0.45f, 0.65f, 0.06f, 0.35f);
        for (int x = -1; x <= 1; x += 2) {
            Gear.box(skullSide, "black_concrete", x * 0.25f, -0.28f, 0.15f, 0.32f, 0.04f, 0.32f);
        }
        Gear.box(skullSide, "black_concrete", 0, -0.28f, -0.17f, 0.16f, 0.04f, 0.16f).rotY(Math.PI / 4);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + fly + WOBBLE + read + 16;
    }

    private int lands(int i) {
        return starts[i] + fly;
    }

    private int verdict(int i) {
        return lands(i) + WOBBLE + read;
    }

    private Hit zone(int i, boolean isGold) {
        return isGold ? new Hit.Sector(at[i][0], at[i][1], KEEP, 40, (float) -Math.PI, (float) Math.PI, 0, 3)
                : new Hit.Circle(at[i][0], at[i][1], FLEE, 0, 3);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            if (face[i] >= 0 && t >= verdict(i) && t < verdict(i) + 3) hits.add(zone(i, face[i] == 1));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int i = 0;
        while (i < starts.length - 1 && t >= starts[i + 1]) i++;
        boolean early = turns[i] != gold[i];
        if (t == starts[i]) {
            float[] to = ahead(fly + WOBBLE + read);
            double a = stage.random.nextDouble() * Math.PI * 2;
            at[i] = new float[]{to[0] + sin(a) * 1.9f, to[1] + cos(a) * 1.9f};
            f.sound("entity.firework_rocket.launch", at[i][0], 2, at[i][1], 3f, 1.4f);
            f.sound("block.note_block.chime", at[i][0], 2, at[i][1], 3f, 1.2f);
        }
        if (at[i] == null) return;
        float x = at[i][0], z = at[i][1];
        if (t == lands(i)) {
            face[i] = early ? 1 : 0;
            replan();
            call(f, x, z, early);
        }
        if (t == lands(i) + WOBBLE && face[i] != (gold[i] ? 1 : 0)) {
            face[i] = gold[i] ? 1 : 0;
            replan();
            call(f, x, z, gold[i]);
        }
        float u = clamp01((t - starts[i]) / (float) fly);
        float y = 0.3f + 6 * 4 * u * (1 - u);
        double over = (early ? 0 : Math.PI) + (t < lands(i) ? (fly - (t - starts[i])) * Math.PI * 4 / fly : 0);
        if (turns[i] && t >= lands(i)) {
            float flip = smooth((t - lands(i) - WOBBLE + 4) / 5f);
            over += Math.PI * flip;
            y += 1.6f * sin(Math.PI * flip) + (flip == 0 ? 0.1f * Math.abs(sin(t * 1.4)) : 0);
        }
        float gone = smooth((t - verdict(i) - 5) / 6f);
        put(f, coin, x, y + 7 * gone, z).rotX(over);
        put(f, keySide, x, y + 7 * gone, z).rotX(over);
        put(f, skullSide, x, y + 7 * gone, z).rotX(over);
        if (face[i] >= 0 && t < verdict(i)) {
            boolean isGold = face[i] == 1;
            mark(f, t, new Hit.Ring(x, z, isGold ? KEEP : FLEE, 0.3f, 0, 0.5f), isGold ? 0xFFD030 : 0xFF2020);
            int left = verdict(i) - t;
            if (left % (left > 10 ? 7 : 3) == 0) f.sound("block.note_block.hat", x, 1, z, 2.5f, 1.1f);
        }
        if (t == verdict(i)) {
            boolean isGold = face[i] == 1;
            f.sound(isGold ? "block.anvil.land" : "entity.generic.explode", x, 1, z, 3f, 0.8f);
            f.particle(isGold ? "END_ROD" : "EXPLOSION", x, 1, z, 4, 0.8f);
            for (int k = 0; k < 16; k++) {
                double a = Math.PI * 2 * k / 16;
                float r = isGold ? KEEP + 0.8f + (k % 2) * 1.5f : FLEE * (0.4f + 0.3f * (k % 3));
                f.particle("CRIT", x + cos(a) * r, 0.6f, z + sin(a) * r, 6, 0.3f);
            }
        }
    }

    private void call(Frame f, float x, float z, boolean isGold) {
        f.notice(isGold ? "GOLD: stand on the coin" : "SKULL: get away from it", isGold ? 0xFFD030 : 0xFF3030);
        f.sound(isGold ? "block.note_block.bell" : "block.note_block.didgeridoo", x, 1, z, 3f, isGold ? 1.4f : 0.6f);
        f.sound("block.anvil.place", x, 0.3f, z, 2f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
