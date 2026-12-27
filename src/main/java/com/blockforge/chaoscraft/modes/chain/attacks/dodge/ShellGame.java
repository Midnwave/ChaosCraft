package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The gaoler's shell game. A golden key hangs in one of several cages, hoods drop over them all and they
 * trade places. When they stop, only the floor round the key's cage is spared.
 */
public class ShellGame extends DodgeScript {
    private static final float RING = 4.6f, SPARED = 1.8f;
    private static final int SHOW = 36, DROP = 10, REST = 26;

    private static final class Round {
        int start, keyCage, swapTicks, shuffle, blast, end;
        final List<int[]> swaps = new ArrayList<>(); // the two slots
        final List<int[]> slots = new ArrayList<>(); // slot of each cage before swap k
    }

    private final List<Round> rounds = new ArrayList<>();
    private Bone[] cages, hoods;
    private Bone key, jets;
    private int count;
    private double turn;

    @Override
    protected void build() {
        count = Math.round(stage.option("cages"));
        turn = stage.random.nextDouble() * Math.PI * 2;
        int[] slot = new int[count];
        for (int i = 0; i < count; i++) slot[i] = i;
        int at = stage.warn();
        for (int r = 0; r < Math.round(stage.option("rounds")); r++) {
            Round round = new Round();
            round.start = at;
            round.keyCage = stage.random.nextInt(count);
            round.swapTicks = Math.max(9, Math.round((18 - 3 * r) / stage.speed()));
            round.shuffle = at + SHOW + DROP;
            int swaps = 2 + r;
            round.slots.add(slot.clone());
            for (int k = 0; k < swaps; k++) {
                // The first swap of a round always moves the key
                int a = k == 0 ? slot[round.keyCage] : stage.random.nextInt(count);
                int b = (a + 1 + stage.random.nextInt(count - 1)) % count;
                round.swaps.add(new int[]{a, b});
                for (int c = 0; c < count; c++) {
                    if (slot[c] == a) slot[c] = b;
                    else if (slot[c] == b) slot[c] = a;
                }
                round.slots.add(slot.clone());
            }
            round.blast = round.shuffle + swaps * round.swapTicks + Math.max(34, Math.round(42 / stage.speed()));
            round.end = round.blast + REST;
            at = round.end;
            rounds.add(round);
        }
        cages = new Bone[count];
        hoods = new Bone[count];
        for (int i = 0; i < count; i++) {
            cages[i] = bone();
            IronWorks.cage(cages[i], 1.5f, 2.8f, 10);
            hoods[i] = bone();
            IronWorks.disc(hoods[i], "black_wool", 1.7f, 1.7f, 1.95f);
            IronWorks.disc(hoods[i], "black_wool", 1.2f, 0.5f, 3.05f);
            IronWorks.ring(hoods[i], "gold_block", 1.75f, 12, 0.14f, 0.2f, 1.1f);
            IronWorks.box(hoods[i], "gold_block", 0, 3.45f, 0, 0.35f, 0.35f, 0.35f).rotY(Math.PI / 4);
        }
        key = bone();
        IronWorks.key(key, 0, 0, 0, 1.2f);
        jets = bone();
        for (int ring = 1; ring <= 3; ring++) {
            float radius = ring * 2.3f;
            for (int i = 0; i < ring * 7; i++) {
                double a = Math.PI * 2 * i / (ring * 7) + ring;
                IronWorks.box(jets, "iron_block", sin(a) * radius, 0.05f, cos(a) * radius, 0.7f, 0.08f, 0.7f).rotY(a);
                IronWorks.box(jets, "black_concrete", sin(a) * radius, 0.1f, cos(a) * radius, 0.35f, 0.06f, 0.35f).rotY(a);
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 7.2f);
    }

    @Override
    public int duration() {
        return rounds.get(rounds.size() - 1).end;
    }

    private Round roundAt(int t) {
        for (Round round : rounds) {
            if (t < round.end) return round;
        }
        return rounds.get(rounds.size() - 1);
    }

    private double angle(int slot) {
        return turn + Math.PI * 2 * slot / count;
    }

    /** Where a cage stands on a tick: two that trade pass each other, one wide and one close. */
    private float[] where(int cage, int t) {
        Round round = roundAt(t);
        int k = Math.max(0, Math.min(round.swaps.size(), (t - round.shuffle) / round.swapTicks));
        if (t < round.shuffle) k = 0;
        int slot = round.slots.get(k)[cage];
        double a = angle(slot);
        float radius = RING;
        if (k < round.swaps.size() && t >= round.shuffle) {
            int to = round.slots.get(k + 1)[cage];
            if (to != slot) {
                float go = smooth((t - round.shuffle - k * round.swapTicks) / (float) round.swapTicks);
                a += wrap(angle(to) - angle(slot)) * go;
                radius += (to > slot ? 1.3f : -2.2f) * sin(Math.PI * go);
            }
        }
        return new float[]{sin(a) * radius, cos(a) * radius};
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float rise = smooth(t / (warn * 0.6f));
        Round round = roundAt(t);
        boolean burning = t >= round.blast && t < round.blast + 10;
        float hood = smooth((t - round.start - SHOW) / (float) DROP) * (1 - smooth((t - round.blast - 2) / 6f));
        for (int i = 0; i < count; i++) {
            float[] p = where(i, t);
            f.bone(cages[i]).at(p[0], -4.5f * (1 - rise), p[1]);
            Frame.State cover = f.bone(hoods[i]).at(p[0], 8 * (1 - hood) - 1, p[1]);
            if (hood <= 0.01f) cover.hide();
        }
        float[] chosen = where(round.keyCage, t);
        Frame.State golden = f.bone(key).at(chosen[0], 1.5f + 0.15f * sin(t * 0.2), chosen[1]).rotY(t * 0.12);
        boolean shown = t >= warn * 0.6f && t < round.start + SHOW + DROP / 2 || t >= round.blast;
        if (!shown) golden.hide();
        if (shown && t % 5 == 0) f.particle("WAX_OFF", chosen[0], 2, chosen[1], 8, 0.5f);
        f.bone(jets).at(0, -0.3f * (1 - rise), 0);

        if (t == round.start) f.sound("block.note_block.chime", chosen[0], 2, chosen[1], 3f, 1.6f);
        if (t == round.start + 6) f.notice("Watch the golden key", 0xFFD24A);
        if (t == round.start + SHOW) f.sound("block.iron_trapdoor.close", 0, 3, 0, 3f, 0.6f);
        if (t >= round.shuffle && (t - round.shuffle) % round.swapTicks == 0
                && (t - round.shuffle) / round.swapTicks < round.swaps.size()) {
            f.sound("block.chain.place", 0, 1, 0, 3f, 0.7f);
            f.sound("item.armor.equip_chain", 0, 1, 0, 3f, 0.8f);
        }
        if (t == round.shuffle + round.swaps.size() * round.swapTicks) {
            f.notice("Which one? Get to it!", 0xFF6040);
            f.sound("block.bell.use", 0, 3, 0, 3f, 1.2f);
        }
        int left = round.blast - t;
        if (left > 0 && left <= 30 && left % 6 == 0) {
            f.sound("block.note_block.hat", 0, 2, 0, 3f, 1.6f - left * 0.03f);
            f.particle("SMOKE", 0, 0.2f, 0, 60, 4);
        }
        if (t >= round.blast && t < round.blast + 4) f.hit(Hit.outside(chosen[0], chosen[1], SPARED, 0, 3));
        if (burning) {
            for (int i = 0; i < 40; i++) {
                double a = i * 2.4 + t;
                float radius = 1.5f + i % 10 * 0.65f;
                float x = sin(a) * radius;
                float z = cos(a) * radius;
                if (Math.hypot(x - chosen[0], z - chosen[1]) > SPARED) f.particle("FLAME", x, 0.6f, z, 6, 0.3f);
            }
        }
        if (t == round.blast) {
            f.sound("entity.blaze.shoot", 0, 1, 0, 3f, 0.5f);
            f.sound("item.firecharge.use", chosen[0], 1, chosen[1], 3f, 0.6f);
            f.particle("TOTEM_OF_UNDYING", chosen[0], 1.5f, chosen[1], 30, 0.8f);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Round round = roundAt(t);
        if (t < round.start) return Coach.NONE;
        float[] p = where(round.keyCage, t);
        return Coach.run(p[0], p[1], "Keep your eye on the key's cage");
    }
}
