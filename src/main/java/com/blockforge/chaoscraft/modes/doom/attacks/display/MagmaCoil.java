package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A magma serpent coils round you and draws tight. Slip out through the gap between head and tail,
 * then jump as it throws its whole body outward.
 */
public class MagmaCoil extends DoomShow {
    private static final int BODY = 30;
    private static final float WIDEST = 6.5f;
    private static final int FORM = 22;

    private Bone head;
    private Bone[] body;
    private float[][] centre;
    private float[] gapAt, turn;

    @Override
    protected void build() {
        int coils = Math.round(stage.option("coils"));
        centre = new float[coils][];
        gapAt = new float[coils];
        turn = new float[coils];
        for (int i = 0; i < coils; i++) {
            gapAt[i] = stage.random.nextFloat() * TAU;
            turn[i] = stage.random.nextBoolean() ? 0.008f : -0.008f;
        }
        body = new Bone[BODY];
        for (int i = 0; i < BODY; i++) {
            float thick = i < 6 ? 0.55f + i * 0.07f : 0.95f;
            body[i] = bone();
            body[i].add(block("polished_basalt[axis=x]", 0, 0, 0, 1.35f, thick, thick));
            body[i].add(block("magma_block", 0, 0, 0, 1.2f, thick * 0.75f, thick * 0.75f).rotX(PI / 4));
            body[i].add(block("blackstone", 0, thick * 0.65f, 0, 0.3f, 0.3f, 0.3f).rotZ(PI / 4));
        }
        head = bone();
        head.add(block("polished_blackstone", 0, 0.1f, 0, 1.7f, 1.2f, 1.5f));
        head.add(block("blackstone", 0.95f, 0.25f, 0, 0.9f, 0.55f, 1.1f));
        head.add(block("blackstone", 0.9f, -0.35f, 0, 0.8f, 0.3f, 1));
        for (float z : new float[]{-0.78f, 0.78f}) {
            head.add(block("shroomlight", 0.45f, 0.4f, z, 0.35f, 0.3f, 0.1f).glow(0xFFAA22));
            head.add(block("bone_block", -0.5f, 1f, z * 0.6f, 0.25f, 0.9f, 0.25f).rotZ(0.6));
            head.add(block("white_concrete", 1.3f, -0.1f, z * 0.45f, 0.14f, 0.4f, 0.14f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10.5f);
    }

    private int tighten() {
        return ticks(stage.option("tighten-ticks"));
    }

    private int burstTicks() {
        return ticks(28);
    }

    private int period() {
        return FORM + tighten() + burstTicks() + 10;
    }

    private int begin(int i) {
        return stage.warn() + i * period();
    }

    @Override
    public int duration() {
        return begin(centre.length) + 8;
    }

    private float radius(int since) {
        return lerp(WIDEST, 0.6f, clamp01((since - FORM) / (float) tighten()));
    }

    /** Half the gap, as an angle, when the coil has this radius. */
    private float half(float radius) {
        return Math.min(1.25f, stage.option("gap") / 2 / radius);
    }

    private float gap(int i, int since) {
        return gapAt[i] + turn[i] * stage.speed() * since;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < centre.length; i++) {
            if (centre[i] == null) continue;
            int since = t - begin(i);
            float x = centre[i][0], z = centre[i][1];
            float thick = 0.4f * stage.size();
            if (since >= FORM && since <= FORM + tighten()) {
                float r = radius(since), h = half(r), g = gap(i, since);
                hits.add(new Hit.Sector(x, z, Math.max(0, r - thick), r + thick, g + h, g + TAU - h, 0, 2.5f));
            } else if (since > FORM + tighten() && since <= FORM + tighten() + burstTicks()) {
                float u = (since - FORM - tighten()) / (float) burstTicks();
                hits.add(new Hit.Ring(x, z, u * 9, 0.6f * stage.size(), 0, 0.7f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        f.bone(head).hide();
        for (Bone segment : body) f.bone(segment).hide();
        for (int i = 0; i < centre.length; i++) {
            if (t == begin(i)) {
                centre[i] = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 3);
                replan();
                f.sound("entity.ravager.roar", centre[i][0], 1, centre[i][1], 2f, 1.3f);
                f.notice("Out through the gap!", 0xFFAA33);
            }
            int since = t - begin(i);
            if (centre[i] == null || since < 0 || since >= period()) continue;
            float x = centre[i][0], z = centre[i][1];
            boolean burst = since > FORM + tighten();
            float u = clamp01((since - FORM - tighten()) / (float) burstTicks());
            float r = burst ? u * 9 : radius(since);
            float h = burst ? 0 : half(Math.max(1.5f, r));
            float g = gap(i, Math.min(since, FORM + tighten()));
            float up = smooth(since / (float) FORM);
            float sink = smooth((since - FORM - tighten() - burstTicks()) / 10f) * 2;
            for (int k = 0; k < BODY; k++) {
                float a = g + h + (TAU - h * 2) * (k + 0.5f) / BODY;
                float y = burst ? 0.4f : 0.6f - 1.6f * (1 - up) + sin(k * 0.7f - t * 0.3f) * 0.08f;
                Frame.State segment = f.bone(body[k]).at(x + sin(a) * r, y - sink, z + cos(a) * r).rotY(a);
                // Short coils cannot hold the whole body side by side
                float fit = Math.min(1, Math.max(0.35f, r * (TAU - h * 2) / BODY));
                segment.scale(burst ? 1.4f : fit, burst ? 0.7f : 1, 1);
                segment.visible = true;
                if (burst && t % 3 == 0 && k % 3 == 0) f.particle("FLAME", x + sin(a) * r, 0.3f, z + cos(a) * r, 4, 0.4f);
            }
            if (!burst) {
                float a = g + h;
                Frame.State state = f.bone(head).at(x + sin(a) * r, 0.9f - 2 * (1 - up), z + cos(a) * r).rotY(a);
                state.visible = true;
                if (t % 3 == 0) f.particle("SMALL_FLAME", x + sin(a) * r, 0.7f, z + cos(a) * r, 4, 0.5f);
                if (t % 4 == 0 && since < FORM) halo(f, 0xFF5511, x, z, r, 0.15f, 36);
            }
            if (since == FORM + tighten() - 14) f.sound("entity.blaze.ambient", x, 1, z, 3f, 0.5f);
            if (since == FORM + tighten()) {
                f.sound("entity.generic.explode", x, 1, z, 2.5f, 1.1f);
                f.particle("LAVA", x, 0.5f, z, 30, 1f);
            }
            if (since % 14 == 0) f.sound("block.basalt.break", x, 1, z, 2f, 0.6f);
        }
    }
}
