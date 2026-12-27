package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * An auditor's eye must be watched the whole time, while it sends rows of teeth skimming across the
 * floor at you. Keep your eyes up, hop them, and turn when it moves.
 */
public class CrossCheck extends Quick {
    private static final float OUT = 6, AWAY = 9;

    private int sets, waves, spacing, setLength;
    private float pace;
    private float[] bearing;
    private Bone eye, lid, stalk;
    private Bone[] rows;

    @Override
    protected void build() {
        sets = Math.round(stage.option("sets"));
        waves = Math.round(stage.option("waves"));
        pace = Math.max(0.2f, Math.min(0.38f, stage.option("wave-speed") * stage.speed()));
        spacing = Math.max(20, ticks(26));
        setLength = 14 + (waves - 1) * spacing + travel() + 4;
        bearing = new float[sets];
        // It opens behind you
        bearing[0] = (float) Math.PI;
        for (int i = 1; i < sets; i++) bearing[i] = bearing[i - 1] + (float) (Math.PI / 2) * (1 + stage.random.nextInt(3));
        for (int i = 0; i < sets; i++) {
            float[] at = off(0, 0, bearing[i], AWAY);
            plan(begins(i) + 12, setLength - 12, new Hit.Unseen(at[0], at[1], 0, 0, 12));
            for (int w = 0; w < waves; w++) {
                for (int k = 0; k <= travel(); k++) {
                    float[] c = off(0, 0, bearing[i], OUT - pace * k);
                    float sx = cos(bearing[i]) * 6, sz = -sin(bearing[i]) * 6;
                    plan(starts(i, w) + k, 1, new Hit.Lane(c[0] - sx, c[1] - sz, c[0] + sx, c[1] + sz, 0.5f, 0, LOW));
                }
            }
        }
        eye = bone();
        eyeball(eye, "cyan_concrete", 1.3f * stage.size());
        lid = make(box("chiseled_deepslate", 0, 1.6f * stage.size(), 0.6f, 3f * stage.size(), 0.5f, 1.6f));
        stalk = make(box("purpur_pillar", 0, 1.2f, -0.4f, 0.6f, 2.4f, 0.6f),
                box("sculk", 0, 0.2f, -0.4f, 2.0f, 0.4f, 1.4f),
                box("iron_chain[axis=y]", 0.9f, 1.3f, -0.5f, 0.8f, 2.6f, 0.8f),
                box("iron_chain[axis=y]", -0.9f, 1.3f, -0.5f, 0.8f, 2.6f, 0.8f));
        rows = new Bone[waves];
        for (int w = 0; w < waves; w++) {
            rows[w] = bone();
            for (int i = 0; i < 14; i++) {
                float x = -5.85f + i * 0.9f;
                rows[w].add(box("sculk", x, 0.14f, 0, 0.88f, 0.28f, 0.45f));
                rows[w].add(box("bone_block", x, 0.36f, 0, 0.26f, 0.34f, 0.26f).rotY(0.78).rotZ(i % 2 == 0 ? 0.2 : -0.2));
            }
        }
        yard(Fence.circle(0, 0, 4));
    }

    private int travel() {
        return (int) Math.ceil(OUT * 2 / pace);
    }

    private int begins(int i) {
        return stage.warn() - 10 + i * setLength;
    }

    private int starts(int i, int w) {
        return begins(i) + 14 + w * spacing;
    }

    @Override
    public int duration() {
        return begins(sets) + 14;
    }

    @Override
    protected void paint(int t, Frame f) {
        int i = Math.max(0, Math.min(sets - 1, (t - begins(0)) / setLength));
        int into = t - begins(i);
        float[] at = off(0, 0, bearing[i], AWAY);
        float face = towards(at[0], at[1], 0, 0);
        float up = smooth(t / 14f);
        float y = 3.2f - 6 * (1 - up);
        float open = smooth(into / 12f);
        float s = 0.6f + 0.4f * open;
        pose(f, stalk).at(at[0], y - 3.2f, at[1]).rotY(face);
        pose(f, eye).at(at[0], y, at[1]).rotY(face).scale(s);
        pose(f, lid).at(at[0], y + (open - 1) * 1.2f * stage.size(), at[1]).rotY(face);
        if (into == 0 && i > 0) {
            f.sound("entity.enderman.teleport", at[0], 3, at[1], 2.5f, 0.8f);
            f.particle("REVERSE_PORTAL", at[0], 3, at[1], 40, 1);
        }
        if (into == 12) f.sound("entity.enderman.stare", at[0], 3, at[1], 2.5f, 1f);
        if (t % 5 == 0 && into >= 12) f.dust(0x20E0FF, at[0], y + 2, at[1], 5, 0.5f, 1.6f);
        hide(f, rows);
        for (int k = 0; k < sets; k++) {
            for (int w = 0; w < waves; w++) {
                int go = t - starts(k, w);
                if (go < -8 || go > travel()) continue;
                float[] c = off(0, 0, bearing[k], OUT - pace * Math.max(0, go));
                pose(f, rows[w]).at(c[0], -0.6f * (1 - smooth((go + 8) / 8f)), c[1]).rotY(bearing[k]);
                if (go == 0) f.sound("block.sculk_catalyst.bloom", c[0], 0.5f, c[1], 2.5f, 1.4f);
                if (go % 4 == 0) {
                    f.particle("SCULK_SOUL", c[0], 0.4f, c[1], 3, 0.6f);
                    f.sound("block.note_block.hat", c[0], 0.3f, c[1], 0.9f, 0.6f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
