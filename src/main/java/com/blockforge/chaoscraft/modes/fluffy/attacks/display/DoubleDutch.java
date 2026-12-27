package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Two giant bunnies turn a skipping rope with you inside it. Hop it as it slaps the floor, and when the
 * second rope is dipped, duck between hops. The bunnies change the tempo to trip you up.
 */
final class DoubleDutch extends FluffyYard {
    private static final float HALF_X = 3.6f, HALF_Z = 1.8f;
    private static final float END = 5.6f;
    private static final int LINKS = 12;

    private Bone[] rope, second, bunnies;
    private int[] beats;
    private boolean[] dips;
    private int skips;

    @Override
    protected float yard() {
        return 5;
    }

    @Override
    protected void edge(Bone bone) {
        FluffyShapes.candyFenceBox(bone, HALF_X, HALF_Z);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF_X, HALF_Z);
    }

    @Override
    protected void make() {
        skips = Math.round(stage.option("skips"));
        int highEvery = Math.round(stage.option("high-every"));
        boolean tempo = Math.round(stage.option("tempo-changes")) > 0;
        int[] paces = {24, 18, 33, 21};
        beats = new int[skips + 2];
        dips = new boolean[skips + 2];
        int at = stage.warn() + 6;
        int first = stage.random.nextInt(4);
        for (int k = 0; k < beats.length; k++) {
            beats[k] = at;
            dips[k] = k % highEvery == highEvery - 1 && k < skips - 1;
            float plain = tempo ? paces[(first + k / 4) % paces.length] : 24;
            int gap = Math.max(17, Math.round(plain / stage.speed()));
            if (dips[k]) gap = Math.max(30, gap + 8);
            at += gap;
        }
        rope = new Bone[LINKS];
        second = new Bone[LINKS];
        for (int i = 0; i < LINKS; i++) {
            rope[i] = bone();
            FluffyShapes.add(rope[i], i % 2 == 0 ? "pink_wool" : "white_wool", 0, 0, 0.5f, 0.22f, 0.22f, 1.04f);
            second[i] = bone();
            FluffyShapes.add(second[i], i % 2 == 0 ? "purple_wool" : "light_blue_wool", 0, 0, 0.5f, 0.2f, 0.2f, 1.04f);
        }
        bunnies = new Bone[2];
        for (int i = 0; i < 2; i++) {
            bunnies[i] = bone();
            FluffyShapes.bunny(bunnies[i], 2.6f, i == 0 ? "white_wool" : "brown_wool");
        }
        for (int k = 0; k < skips; k++) {
            dangers.add(beats[k] - 1, beats[k] + 2, new Hit.Rect(0, 0, HALF_X + 0.5f, HALF_Z + 0.5f, 0, 0, 0.55f));
            if (dips[k]) {
                int mid = (beats[k] + beats[k + 1]) / 2;
                dangers.add(mid - 1, mid + 2, new Hit.Rect(0, 0, HALF_X + 0.5f, HALF_Z + 0.5f, 0, 1.55f, 2.4f));
            }
        }
    }

    @Override
    public int duration() {
        return beats[skips - 1] + 30;
    }

    private int skip(int t) {
        int k = 0;
        while (k < beats.length - 2 && t >= beats[k + 1]) k++;
        return k;
    }

    /** Lays a rope as a curve: its middle at the given height and depth, its ends in the paws. */
    private void lay(Frame f, Bone[] links, float y, float z, float grow) {
        Vector3f last = new Vector3f(-END, 2.4f, 0);
        for (int i = 1; i <= LINKS; i++) {
            float x = -END + 2 * END * i / LINKS;
            float bend = (float) Math.pow(Math.max(0, Math.sin(Math.PI * i / LINKS)), 0.45);
            Vector3f next = new Vector3f(x, lerp(2.4f, y, bend), z * bend);
            Vector3f way = next.sub(last, new Vector3f());
            float length = way.length();
            Frame.State link = f.bone(links[i - 1]).at(last.x, last.y, last.z).scale(1, 1, length * grow);
            link.rot.set(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), way.normalize()));
            last = next;
        }
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 18f);
        int k = skip(t);
        float frac;
        if (t < beats[0]) frac = -0.5f * clamp01((beats[0] - t) / (float) Math.max(1, beats[0]));
        else frac = clamp01((t - beats[k]) / (float) (beats[k + 1] - beats[k]));
        float turn = (float) (Math.PI * 2) * frac;
        float y = 1.75f - 1.6f * cos(turn);
        float z = 1.6f * sin(turn);
        boolean over = t > beats[skips - 1] + 6;
        if (over) {
            y = 0.15f;
            z = 0;
        }
        lay(f, rope, y, z, rise);
        // The second rope circles high overhead and only dips on the beats that are marked
        float dip = 0;
        if (!over && t >= beats[0] && dips[k]) dip = sin(clamp01((frac - 0.2f) / 0.6f) * Math.PI);
        float high = 3.6f + 0.6f * cos(turn) - dip * (1.65f - 0.6f * (cos(turn) + 1));
        lay(f, second, high, -1.3f * sin(turn) * (1 - dip), rise);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1;
            float bob = sin(turn) * 0.25f + (!over && dips[k] && frac < 0.5f ? -0.45f : 0);
            f.bone(bunnies[i]).at(side * (END + 0.9f), -5 * (1 - rise) + bob, 0).rotY(-side * Math.PI / 2);
        }
        if (t < beats[0] || over) {
            if (t == 4) f.notice("Skip! Hop when the rope hits the floor", 0xFF6FB5);
            return;
        }
        if (k < skips && t == beats[k]) {
            int gap = beats[k + 1] - beats[k];
            f.sound("block.note_block.snare", 0, 0, 0, 3f, gap < 22 ? 1.8f : gap > 28 ? 0.7f : 1.2f);
            f.particle("CLOUD", 0, 0.1f, 0, 14, 2.2f);
        }
        if (k < skips && dips[k] && t == beats[k] + 2) {
            f.sound("block.note_block.bell", 0, 3, 0, 3f, 0.6f);
            f.notice("Duck!", 0xC77DFF);
        }
        if (k < skips && t == (beats[k] + beats[k + 1]) / 2) {
            f.sound("block.note_block.hat", 0, 3, 0, 2f, 1.5f);
            if (dips[k]) f.particle("WITCH", 0, 2.1f, 0, 25, 2.4f);
        }
        if (t == beats[skips - 1] + 6) f.sound("entity.player.levelup", 0, 2, 0, 2f, 1.5f);
    }
}
