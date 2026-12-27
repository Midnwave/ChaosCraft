package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A drilling machine hunts under the floor by the tremor of still feet. Never stop walking, leave the
 * ground it marks before it bursts up, and do not walk back over the holes it leaves.
 */
public class UnderworldBore extends DoomShow {
    private static final int LOCK = 28;

    private Bone drill, mound;
    private Bone[] holes;
    private float[][] bursts;
    private float moundX, moundZ = 8;

    @Override
    protected void build() {
        bursts = new float[Math.round(stage.option("surges"))][];
        drill = bone();
        for (int k = 0; k < 7; k++) {
            float wide = 2.3f - k * 0.3f;
            drill.add(block(k % 2 == 0 ? "iron_block" : "netherite_block", 0, k * 0.6f, 0, wide, 0.6f, wide)
                    .rotY(k * 0.55));
            drill.add(block("gold_block", wide * 0.42f, k * 0.6f, 0, 0.3f, 0.28f, wide * 0.7f).rotY(k * 0.9));
        }
        drill.add(block("pointed_dripstone[vertical_direction=up,thickness=tip]", 0, 4.6f, 0, 0.8f, 1.3f, 0.8f));
        drill.add(block("polished_blackstone", 0, -0.8f, 0, 2.8f, 1, 2.8f));
        mound = bone();
        for (int i = 0; i < 9; i++) {
            double a = TAU * i / 9;
            float r = i % 3 == 0 ? 0.35f : 0.95f;
            mound.add(block(i % 2 == 0 ? "cracked_deepslate_tiles" : "magma_block", sin(a) * r, 0.14f, cos(a) * r,
                    0.7f, 0.4f, 0.7f).rotY(a).rotX(cos(a) * 0.4).rotZ(-sin(a) * 0.4));
        }
        holes = new Bone[4];
        for (int i = 0; i < holes.length; i++) {
            holes[i] = bone();
            add(holes[i], Shapes.disc("magma_block", 1.3f, 0.12f, 0.08f, 3));
            band(holes[i], "cracked_deepslate_bricks", 1.55f, 10, 0.4f, 0.3f, 0.14f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private int every() {
        return ticks(stage.option("surge-ticks"));
    }

    private int burst(int i) {
        return stage.warn() + 40 + i * every();
    }

    private float radius() {
        return Math.min(3.4f, stage.option("radius") * stage.size());
    }

    private int hot() {
        return Math.round(stage.option("hole-ticks"));
    }

    @Override
    public int duration() {
        return burst(bursts.length - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Idle(0, 0, 12));
        for (int i = 0; i < bursts.length; i++) {
            if (bursts[i] == null) continue;
            int since = t - burst(i);
            if (since >= 0 && since < 4) hits.add(new Hit.Circle(bursts[i][0], bursts[i][1], radius(), 0, 3.5f));
            if (since >= 10 && since < 10 + hot()) {
                hits.add(new Hit.Circle(bursts[i][0], bursts[i][1], 1.2f, 0, 0.4f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int i = 0; i < bursts.length; i++) {
            if (t == burst(i) - LOCK) {
                Actor target = stage.target;
                bursts[i] = within(target.pos.x + target.velocity.x * 8, target.pos.z + target.velocity.z * 8, 0, 0, 9);
                replan();
                f.sound("entity.warden.dig", bursts[i][0], 1, bursts[i][1], 2.5f, 0.8f);
            }
        }
        Frame.State spike = f.bone(drill).hide();
        for (Bone hole : holes) f.bone(hole).hide();
        float toX = stage.target.pos.x, toZ = stage.target.pos.z;
        for (int i = 0; i < bursts.length; i++) {
            if (bursts[i] == null) continue;
            int since = t - burst(i);
            float x = bursts[i][0], z = bursts[i][1];
            if (since < 0) {
                toX = x;
                toZ = z;
                if (t % 4 == 0) {
                    halo(f, 0xFF4411, x, z, radius(), 0.15f, Math.round(radius() * 8));
                    f.particle("LAVA", x, 0.2f, z, 4, radius() * 0.5f);
                }
                if (since % 7 == 0) f.sound("block.deepslate.break", x, 1, z, 3f, 0.5f);
            } else if (since < 20) {
                spike.visible = true;
                float up = since < 3 ? since / 3f : since < 10 ? 1 : 1 - (since - 10) / 10f;
                spike.at(x, -5 + 5.2f * up, z).rotY(since * 0.9);
                if (since == 0) {
                    f.sound("entity.generic.explode", x, 1, z, 3f, 0.7f);
                    f.sound("block.anvil.destroy", x, 1, z, 2f, 0.5f);
                    f.particle("EXPLOSION", x, 1, z, 8, 1.4f);
                    f.particle("LARGE_SMOKE", x, 0.5f, z, 30, 1.6f);
                }
            }
            if (since >= 10 && since < 10 + hot()) {
                Frame.State hole = f.bone(holes[i % holes.length]).at(x, 0, z);
                hole.visible = true;
                if (t % 5 == 0) f.particle("SMALL_FLAME", x, 0.3f, z, 5, 0.6f);
            }
        }
        float dx = toX - moundX, dz = toZ - moundZ;
        float far = (float) Math.hypot(dx, dz);
        float step = Math.min(far, 0.2f * stage.speed());
        if (far > 0.01f) {
            moundX += dx / far * step;
            moundZ += dz / far * step;
        }
        f.bone(mound).at(moundX, sin(t * 0.9f) * 0.08f - 0.6f * (1 - smooth(t / 14f)), moundZ).rotY(t * 0.25);
        if (t % 3 == 0) f.particle("DUST_PLUME", moundX, 0.3f, moundZ, 6, 0.6f);
        if (t % 9 == 0) f.sound("block.gravel.break", moundX, 1, moundZ, 2f, 0.5f);
        if (t == 2) f.notice("It hears you stop. Keep moving!", 0xFFAA33);
    }

    private float lap = 5.5f, round = 1;

    @Override
    public Coach coach(int t, Actor me) {
        // Try laps of several sizes both ways round, keeping the present one unless another is better
        int best = lasts(t, me, lap, round);
        for (float size : new float[]{5.5f, 7.5f, 3.5f, 9, 1.8f}) {
            for (float way : new float[]{round, -round}) {
                int good = lasts(t, me, size, way);
                if (good > best) {
                    best = good;
                    lap = size;
                    round = way;
                }
            }
        }
        float a = angle(me.pos.x, me.pos.z) + 0.45f * round;
        boolean jump = false;
        float x = me.pos.x, z = me.pos.z;
        for (int k = 0; k < 2; k++) {
            float[] next = stride(x, z, lap, round);
            x = next[0];
            z = next[1];
            jump |= under(t + k, me, x, z) == 1;
        }
        Coach go = Coach.run(sin(a) * lap, cos(a) * lap, "Keep moving!");
        return jump && me.air <= 0.001f
                ? new Coach(go.x(), go.z(), true, false, true, "Jump!", go.look(), go.strike())
                : go;
    }

    /** One stride of a lap: where it leads from here. */
    private float[] stride(float x, float z, float size, float way) {
        float a = angle(x, z) + 0.45f * way;
        float dx = sin(a) * size - x, dz = cos(a) * size - z;
        float far = Math.max(0.001f, (float) Math.hypot(dx, dz));
        float step = Math.min(Sim.SPRINT, far) / far;
        return new float[]{x + dx * step, z + dz * step};
    }

    /** 0 clear, 1 only something low to hop, 2 something that cannot be hopped. */
    private int under(int t, Actor me, float x, float z) {
        Actor probe = new Actor(me.id);
        probe.pos.set(x, 0, z);
        int found = 0;
        for (Hit hit : at(t)) {
            if (!(hit instanceof Hit.Circle circle) || !HitMath.touches(hit, null, probe, List.of())) continue;
            if (circle.yMax() > 0.9f) return 2;
            found = 1;
        }
        return found;
    }

    /** Ticks a lap of this size stays survivable. */
    private int lasts(int t, Actor me, float size, float way) {
        float x = me.pos.x, z = me.pos.z;
        int low = 0;
        for (int k = 0; k < 40; k++) {
            float[] next = stride(x, z, size, way);
            x = next[0];
            z = next[1];
            int found = under(t + k, me, x, z);
            low = found == 1 ? low + 1 : 0;
            if (found == 2 || low > 6) return k;
        }
        return 40;
    }
}
