package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Two big hands cover a face that pops up right where you are looking. Be looking elsewhere by the time
 * they part. Sometimes they only twitch, and later there are two faces with one safe way to look.
 */
final class Peekaboo extends ReflexHunt {
    private static final float OFF = 6;

    private final Bone[] faces = new Bone[2], lefts = new Bone[2], rights = new Bone[2];
    private int[] starts, shown;
    private final float[][] angle = new float[2][];
    private int events, tell, open, cycle;

    @Override
    protected void build() {
        int peeks = count("peeks");
        int fakes = count("fakes");
        int pairs = Math.min(count("pairs"), Math.max(0, peeks - 2));
        tell = span(18, 14);
        open = span(stage.option("open-ticks"), 14);
        cycle = tell + open + 12;
        events = peeks + fakes;
        starts = new int[events];
        shown = new int[events];
        angle[0] = new float[events];
        angle[1] = new float[events];
        for (int i = 0; i < events; i++) shown[i] = 1;
        for (int left = fakes, tries = 0; left > 0 && tries < 200; tries++) {
            int i = 1 + stage.random.nextInt(events - 1);
            if (shown[i] == 1) {
                shown[i] = 0;
                left--;
            }
        }
        for (int left = pairs, i = events - 1; i > 0 && left > 0; i--) {
            if (shown[i] == 1) {
                shown[i] = 2;
                left--;
            }
        }
        int at = Math.max(2, stage.warn() - tell);
        for (int i = 0; i < events; i++) {
            starts[i] = at;
            at += shown[i] == 0 ? tell + 14 : cycle;
        }
        float s = big();
        for (int k = 0; k < 2; k++) {
            faces[k] = bone();
            Sculpt.face(faces[k], k == 0 ? "quartz_block" : "bone_block", 1.3f * s);
            Sculpt.pupils(faces[k], "redstone_block", 1.3f * s, 0.16f);
            box(faces[k], "black_wool", 0, 1.6f * s, 0.15f, 2.3f * s, 0.5f, 0.7f);
            lefts[k] = bone();
            rights[k] = bone();
            Sculpt.palm(lefts[k], "pink_terracotta", "black_concrete", 1.25f * s);
            Sculpt.palm(rights[k], "pink_terracotta", "black_concrete", 1.25f * s);
        }
    }

    @Override
    public int duration() {
        return starts[events - 1] + cycle + 6;
    }

    private int current(int t) {
        for (int i = events - 1; i >= 0; i--) if (t >= starts[i]) return i;
        return -1;
    }

    private float[] spot(int i, int k) {
        Actor prey = victim(i);
        float[] at = polar(angle[k][i], OFF);
        return new float[]{prey.pos.x + at[0], prey.pos.z + at[1]};
    }

    private boolean staring(int i, int t) {
        int into = t - starts[i];
        return shown[i] > 0 && into >= tell && into < tell + open;
    }

    @Override
    protected List<Hit> live(int t) {
        int now = current(t);
        if (now < 0 || !staring(now, t)) return List.of();
        List<Hit> hits = new ArrayList<>(2);
        Actor prey = victim(now);
        for (int k = 0; k < shown[now]; k++) {
            float[] at = spot(now, k);
            hits.add(new Hit.Stare(at[0], at[1], prey.pos.x, prey.pos.z, 3));
        }
        return hits;
    }

    @Override
    protected void step(int t, Frame f) {
        int i = current(t);
        if (i >= 0 && t == starts[i]) {
            Actor prey = victim(i);
            angle[0][i] = (float) Math.atan2(prey.facing.x, prey.facing.z) + roll(-0.3f, 0.3f);
            angle[1][i] = angle[0][i] + (stage.random.nextBoolean() ? 1 : -1) * roll(1.9f, 2.5f);
        }
        int into = i < 0 ? -1 : t - starts[i];
        for (int k = 0; k < 2; k++) {
            boolean here = i >= 0 && k < Math.max(1, shown[i]) && into < (shown[i] == 0 ? tell + 6 : tell + open + 6);
            if (!here) {
                hide(f, faces[k], lefts[k], rights[k]);
                continue;
            }
            float a = angle[k][i];
            float[] at = spot(i, k);
            float grow = smooth(into / 5f) * (1 - smooth((into - tell - open) / 6f));
            if (shown[i] == 0) grow = smooth(into / 5f) * (1 - smooth((into - tell) / 6f));
            float part = 0;
            if (shown[i] == 0) part = into > tell - 8 && into < tell ? 0.22f * Math.abs(sin(into * 0.8f)) : 0;
            else if (into >= tell - 3) part = smooth((into - tell + 3) / 4f) * (1 - smooth((into - tell - open) / 4f));
            else if (into > tell - 9) part = 0.12f * Math.abs(sin(into * 1.1f));
            float y = 2.4f + sin(t * 0.1f + k) * 0.1f;
            float shake = shown[i] > 0 && into > tell - 10 && into < tell ? sin(t * 2f) * 0.07f : 0;
            put(f, faces[k], at[0], y, at[1]).rotY(a).scale(grow);
            float nx = sin(a), nz = cos(a);
            for (int side = -1; side <= 1; side += 2) {
                float across = side * (0.85f + part * 2.0f) + shake;
                put(f, side < 0 ? lefts[k] : rights[k], at[0] - nx * 0.75f + nz * across, y - 0.35f,
                        at[1] - nz * 0.75f - nx * across).rotY(a).rotZ(-side * part * 0.7f).scale(grow);
            }
            if (into == 0) f.sound("entity.vex.ambient", at[0], y, at[1], 3, 0.6f);
            if (shown[i] > 0 && into == tell - 10) f.sound("block.note_block.xylophone", at[0], y, at[1], 4, 0.7f);
            if (shown[i] > 0 && into == tell) {
                f.sound("entity.enderman.stare", at[0], y, at[1], 2, 1.7f);
                f.particle("POOF", at[0] - nx, y, at[1] - nz, 16, 0.6f);
            }
            if (shown[i] == 0 && into == tell) f.sound("entity.witch.celebrate", at[0], y, at[1], 2, 1.8f);
            if (staring(i, t) && t % 3 == 0) f.dust(0xFF2030, at[0] - nx * 0.5f, y + 0.3f, at[1] - nz * 0.5f, 5, 0.6f, 1.2f);
        }
        if (t == 4) f.notice("When the hands part, do not be looking", 0xFFB0C0);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        int i = current(t);
        if (i < 0 || shown[i] == 0 || t - starts[i] < 2 || t - starts[i] >= tell + open) return Coach.NONE;
        double best = 0, most = -1;
        for (int n = 0; n < 48; n++) {
            double heading = TAU * n / 48;
            double nearest = Math.PI;
            for (int k = 0; k < shown[i]; k++) {
                float[] at = spot(i, k);
                double to = Math.atan2(at[0] - me.pos.x, at[1] - me.pos.z);
                nearest = Math.min(nearest, Math.abs(wrap(heading - to)));
            }
            if (nearest > most) {
                most = nearest;
                best = heading;
            }
        }
        return new Coach(null, null, false, false, false, "Look away!").lookingAt(
                me.pos.x + (float) Math.sin(best) * 6, me.pos.z + (float) Math.cos(best) * 6);
    }

    @Override
    public int immunityTicks() {
        return 24;
    }
}
