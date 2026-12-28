package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Blight;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/**
 * Carrion phantoms circle the gallows and strafe the field in formation: in files with gaps between,
 * skimming the grass, swooping at head height, or two crossing on top of you.
 */
public class CarrionFlock extends Blight {
    private static final int FILES = 0, SKIM = 1, SWOOP = 2, CROSS = 3;

    private static final class Run {
        int kind, lanes;
        float[][] offset = new float[10][2];
    }

    private final Nimble nimble = new Nimble();
    private Bone gallows;
    private Run[] runs;
    private int waves, every;

    @Override
    protected void build() {
        waves = Math.round(stage.option("flights"));
        every = notice() + Math.max(14, ticks(stage.option("gap-ticks")));
        runs = new Run[waves];
        gallows = bone();
        for (int i = 0; i < 8; i++) {
            float a = 0.4f + i * 0.785f;
            float x = sin(a) * 13.5f, z = cos(a) * 13.5f;
            gallows.add(Rot.box("dark_oak_log", x, 2.8f, z, 0.6f, 5.6f, 0.6f).rotY(a));
            gallows.add(Rot.beam("dark_oak_log", x, 5.4f, z, x * 0.86f, 5.4f, z * 0.86f, 0.35f));
            gallows.add(Rot.box("iron_chain[axis=y]", x * 0.87f, 4.5f, z * 0.87f, 0.22f, 1.6f, 0.22f));
            gallows.add(Rot.box("bone_block", x * 0.87f, 3.4f, z * 0.87f, 0.6f, 0.9f, 0.5f).rotY(a).rotZ(0.2));
            gallows.add(Rot.box("bone_block", x * 1.04f, 0.3f, z * 1.04f, 1.3f, 0.5f, 0.4f).rotY(a + 0.6));
        }
        yard(Fence.circle(0, 0, 12));
    }

    /** A formation is a set of straight runs, each {heading, offset from the middle}. */
    private void muster(int n) {
        Run run = new Run();
        runs[n] = run;
        run.kind = n < 4 ? new int[]{FILES, SKIM, SWOOP, CROSS}[n] : stage.random.nextInt(4);
        float heading = stage.random.nextFloat() * 6.283f;
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        int hit = stage.warn() + n * every + notice();
        float spacing = run.kind == FILES ? 4.4f : 2.4f;
        int count = run.kind == CROSS ? 2 : run.kind == FILES ? 7 : 10;
        for (int i = 0; i < count; i++) {
            float h = run.kind == CROSS && i == 1 ? heading + 1.571f : heading;
            // Offset is measured across the way they fly; one run goes right through you
            float across = px * cos(h) - pz * sin(h);
            float off = run.kind == CROSS ? across : across + (i - count / 2) * spacing;
            if (Math.abs(off) > 13) continue;
            run.offset[run.lanes][0] = h;
            run.offset[run.lanes][1] = off;
            run.lanes++;
            float cx = cos(h) * off, cz = -sin(h) * off;
            float width = (run.kind == CROSS ? 2.6f : 1.8f) * Math.min(run.kind == FILES ? 1.15f : 1.5f, stage.size());
            float low = run.kind == SWOOP ? 1.55f : 0;
            float high = run.kind == SKIM ? 0.4f : 3;
            plan(hit, 3, new Hit.Lane(cx - sin(h) * 14, cz - cos(h) * 14, cx + sin(h) * 14, cz + cos(h) * 14, width, low, high));
        }
    }

    @Override
    public int duration() {
        return stage.warn() + waves * every + 25;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - stage.warn();
        if (since >= 0 && since % every == 0 && since / every < waves) {
            int n = since / every;
            muster(n);
            int kind = runs[n].kind;
            f.sound("entity.phantom.ambient", 0, 8, 0, 4f, 0.6f + kind * 0.2f);
            f.notice(kind == FILES ? "BETWEEN THE FILES" : kind == SKIM ? "THEY SKIM: JUMP"
                    : kind == SWOOP ? "THEY SWOOP: SNEAK" : "THEY CROSS", kind == SKIM ? Rot.AMBER : kind == SWOOP ? Rot.SOUL : Rot.BLOOD);
        }
        Rot.pose(f, gallows).at(0, -7 * (1 - smooth(t / 30f)), 0);
        int n = since < 0 ? -1 : Math.min(waves - 1, since / every);
        int into = n < 0 ? -1 : since - n * every;
        int hit = notice();
        boolean diving = n >= 0 && into >= hit - 9 && into <= hit + 9;
        int used = 0;
        if (diving) {
            Run run = runs[n];
            float height = run.kind == SKIM ? 0.25f : run.kind == SWOOP ? 1.9f : 0.9f;
            float dip = Math.abs(into - hit - 1) / 9f;
            for (int i = 0; i < run.lanes && used < 20; i++) {
                float h = run.offset[i][0], off = run.offset[i][1];
                float along = (into - hit - 1) * 1.8f;
                for (int k = 0; k < 2; k++) {
                    float d = along - k * 5.5f;
                    float x = cos(h) * off + sin(h) * d, z = -sin(h) * off + cos(h) * d;
                    f.prop("dive" + used++, "mob:phantom", x, height + dip * dip * 6, z, (float) -Math.toDegrees(h), 1.6f);
                    f.particle("SOUL", x, height + 0.3f + dip * dip * 6, z, 2, 0.4f);
                }
            }
        }
        // The rest of the flock wheels overhead
        for (int i = 0; i < 10; i++) {
            float a = t * 0.05f + i * 0.628f;
            float r = 8 + (i % 3) * 1.5f;
            f.prop("wheel" + i, "mob:phantom", sin(a) * r, 9 + sin(t * 0.08 + i), cos(a) * r, -a * 57.3f - 90, 1);
        }
        if (n >= 0 && into < hit && t % 6 == 0) {
            Run run = runs[n];
            int colour = run.kind == SKIM ? Rot.AMBER : run.kind == SWOOP ? Rot.SOUL : Rot.BLOOD;
            float y = run.kind == SWOOP ? 1.9f : 0.2f;
            for (int i = 0; i < run.lanes; i++) {
                float h = run.offset[i][0], off = run.offset[i][1];
                Rot.trail(f, colour, cos(h) * off - sin(h) * 9, -sin(h) * off - cos(h) * 9,
                        cos(h) * off + sin(h) * 9, -sin(h) * off + cos(h) * 9, y, 12);
            }
        }
        if (n >= 0 && into == hit) {
            f.sound("entity.phantom.swoop", 0, 2, 0, 4f, 0.7f);
            f.sound("entity.phantom.bite", 0, 1, 0, 4f, 0.6f);
        }
        if (t % 9 == 0) f.particle("ASH", 0, 5, 0, 40, 9f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return nimble.advise(t, me, this::at, leash(t), Coach.NONE);
    }
}
