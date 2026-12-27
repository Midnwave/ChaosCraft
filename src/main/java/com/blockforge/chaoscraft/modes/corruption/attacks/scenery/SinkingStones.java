package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Blight;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

import java.util.ArrayList;
import java.util.List;

/**
 * The ground turns to sculk mire. Old tombs push up out of it: stand on a sound one before the flood.
 * The cracked ones go under with everything else. A ripple follows each flood.
 */
public class SinkingStones extends Blight {
    /** Half the width of the square the mire leaves alone round a sound stone, plus reach. */
    private static final float CUT = 2.15f;

    private final Nimble nimble = new Nimble();
    private Bone mire, trees, wave;
    private Bone[] stones, cracks;
    private int floods, solid, cracked, length, every;
    private final float[][] stone = new float[6][2];

    @Override
    protected void build() {
        floods = Math.round(stage.option("floods"));
        solid = Math.round(stage.option("stones"));
        cracked = Math.round(stage.option("cracked"));
        length = Math.max(14, ticks(stage.option("flood-ticks")));
        every = notice() + length + Math.max(34, ticks(44));
        mire = bone();
        Rot.disc(mire, "sculk", 9.6f, 0.1f, 0);
        for (int i = 0; i < 24; i++) {
            double a = i * 2.4;
            float r = 1.5f + (i % 8);
            mire.add(Rot.box(i % 3 == 0 ? "sculk_catalyst" : "black_concrete", sin(a) * r, 0.08f, cos(a) * r, 0.7f, 0.14f, 0.7f).rotY(a));
        }
        stones = new Bone[stone.length];
        cracks = new Bone[stone.length];
        for (int i = 0; i < stone.length; i++) {
            stones[i] = bone();
            stones[i].add(Rot.box("polished_deepslate", 0, -0.2f, 0, 2.3f, 0.6f, 2.3f));
            stones[i].add(Rot.box("deepslate_tiles", 0, 0.14f, 0, 1.9f, 0.1f, 1.9f));
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + 0.78;
                stones[i].add(Rot.box("chiseled_deepslate", sin(a) * 1.45f, 0.1f, cos(a) * 1.45f, 0.35f, 0.7f, 0.35f));
            }
            cracks[i] = bone();
            cracks[i].add(Rot.box("crying_obsidian", 0, 0.21f, 0, 2f, 0.06f, 0.2f).rotY(0.6));
            cracks[i].add(Rot.box("crying_obsidian", 0.2f, 0.22f, 0.1f, 1.5f, 0.06f, 0.16f).rotY(-0.9));
            cracks[i].add(Rot.box("black_concrete", -0.3f, 0.215f, -0.4f, 0.6f, 0.06f, 0.6f).rotY(0.3));
        }
        trees = bone();
        for (int i = 0; i < 9; i++) {
            double a = i * 0.7;
            Rot.deadTree(trees, sin(a) * 11.5f, cos(a) * 11.5f, i);
        }
        wave = bone();
        Rot.hoop(wave, "sculk", 1, 30, 0.05f, 0.35f, 0.18f);
        yard(Fence.circle(0, 0, 9));
    }

    /** Raises this flood's stones, sound ones first, and writes down where the mire will lie. */
    private void raise(int t) {
        int total = solid + cracked;
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        for (int i = 0; i < total; i++) {
            for (int tries = 0; tries < 60; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                // The first sound one is a short dash from you, the first cracked one tempting
                float r = i == 0 ? 3.6f + stage.random.nextFloat() * 1.6f
                        : i == solid ? 2.4f + stage.random.nextFloat() : 1 + stage.random.nextFloat() * 6;
                float x = (i == 0 || i == solid ? px : 0) + sin(a) * r;
                float z = (i == 0 || i == solid ? pz : 0) + cos(a) * r;
                boolean apart = Math.hypot(x, z) <= 6.6f;
                for (int k = 0; k < i; k++) apart &= Math.hypot(x - stone[k][0], z - stone[k][1]) > 3;
                if (apart || tries == 59) {
                    float far = (float) Math.hypot(x, z);
                    float keep = far > 6.6f ? 6.6f / far : 1;
                    stone[i][0] = x * keep;
                    stone[i][1] = z * keep;
                    break;
                }
            }
        }
        int hit = t + notice();
        List<Hit> flood = new ArrayList<>();
        for (int row = 0; row < 13; row++) {
            float z = -9 + row * 1.5f;
            float from = -9.6f;
            List<float[]> gaps = new ArrayList<>();
            for (int i = 0; i < solid; i++) {
                if (Math.abs(z - stone[i][1]) < CUT) gaps.add(new float[]{stone[i][0] - CUT, stone[i][0] + CUT});
            }
            gaps.sort((a, b) -> Float.compare(a[0], b[0]));
            for (float[] gap : gaps) {
                if (gap[0] > from) flood.add(new Hit.Lane(from, z, gap[0], z, 1.5f, 0, 1));
                from = Math.max(from, gap[1]);
            }
            if (from < 9.6f) flood.add(new Hit.Lane(from, z, 9.6f, z, 1.5f, 0, 1));
        }
        plan(hit, length, flood.toArray(new Hit[0]));
        float speed = 0.3f * stage.speed();
        float wx = stone[0][0], wz = stone[0][1];
        for (int k = 0; k * speed < 16; k++) {
            plan(hit + length + 8 + k, 1, new Hit.Ring(wx, wz, 1.6f + k * speed, 0.5f, 0, 0.4f));
        }
    }

    @Override
    public int duration() {
        return stage.warn() + floods * every + 20;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - stage.warn();
        if (since >= 0 && since % every == 0 && since / every < floods) {
            raise(t);
            f.sound("block.sculk.spread", 0, 0, 0, 4f, 0.5f);
            f.notice("GET ON A SOUND STONE", Rot.SOUL);
        }
        int n = since < 0 ? -1 : Math.min(floods - 1, since / every);
        int into = n < 0 ? -1 : since - n * every;
        int hit = notice();
        float flood = n < 0 ? 0 : smooth((into - (hit - 4)) / 4f) - smooth((into - hit - length) / 8f);
        Rot.pose(f, mire).at(0, lerp(-0.07f, 0.16f, flood), 0).rotY(t * 0.003);
        Rot.pose(f, trees).at(0, -8 * (1 - smooth(t / 30f)), 0);
        float up = n < 0 ? 0 : smooth(into / 14f) - smooth((into - hit - length - 10) / 10f);
        for (int i = 0; i < stone.length; i++) {
            boolean shown = i < solid + cracked && up > 0.02f;
            boolean bad = i >= solid;
            float sinking = bad ? smooth((into - hit + 2) / 8f) : 0;
            if (!shown) {
                f.bone(stones[i]).hide();
                f.bone(cracks[i]).hide();
                continue;
            }
            float shake = bad && into < hit ? 0.05f * sin(into * 1.9 + i) : 0;
            float y = lerp(-0.7f, 0.2f, up) - sinking * 0.9f;
            Rot.pose(f, stones[i]).at(stone[i][0] + shake, y, stone[i][1]).rotZ(sinking * 0.3);
            if (bad) Rot.pose(f, cracks[i]).at(stone[i][0] + shake, y, stone[i][1]).rotZ(sinking * 0.3);
            else f.bone(cracks[i]).hide();
            if (into < hit && t % 5 == 0) {
                if (bad) f.particle("LARGE_SMOKE", stone[i][0], 0.3f, stone[i][1], 3, 0.8f);
                else f.particle("SOUL", stone[i][0], 0.5f, stone[i][1], 2, 0.6f);
            }
        }
        if (n >= 0 && into == hit) {
            f.sound("block.mud.break", 0, 0, 0, 4f, 0.5f);
            f.sound("entity.warden.attack_impact", 0, 0, 0, 3f, 0.5f);
        }
        if (flood > 0.5f && t % 3 == 0) {
            for (int i = 0; i < 16; i++) {
                double a = stage.random.nextDouble() * 6.283;
                float r = stage.random.nextFloat() * 9;
                float x = sin(a) * r, z = cos(a) * r;
                boolean onStone = false;
                for (int k = 0; k < solid; k++) onStone |= Math.hypot(x - stone[k][0], z - stone[k][1]) < 1.8;
                if (!onStone) f.particle(i % 2 == 0 ? "SCULK_CHARGE_POP" : "SQUID_INK", x, 0.5f, z, 3, 0.3f);
            }
        }
        // Old bones come bobbing up while it floods
        for (int i = 0; flood > 0.5f && i < 6; i++) {
            double a = i * 2.4 + n;
            float r = 2.5f + (i * 1.7f) % 6;
            f.prop("bones" + i, i % 2 == 0 ? "item:skeleton_skull" : "item:bone", sin(a) * r,
                    0.2f + 0.12f * sin(t * 0.2 + i), cos(a) * r, t * 2 + i * 60, 1.5f);
        }
        f.bone(wave).hide();
        for (Hit hurt : planned(t)) {
            if (hurt instanceof Hit.Ring ring) Rot.pose(f, wave).at(ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
        }
        if (t % 8 == 0) f.particle("SCULK_SOUL", 0, 0.5f, 0, 14, 7f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return nimble.advise(t, me, this::at, fence(t), Coach.NONE);
    }
}
