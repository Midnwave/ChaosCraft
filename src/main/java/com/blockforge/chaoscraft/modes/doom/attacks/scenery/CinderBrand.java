package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Every player is branded with a ring of fire. When the fuse ends, your ring must not touch another
 * player's ring or have an oil drum inside it. One last drum drops where you stand, late.
 */
public class CinderBrand extends DoomFree {
    private static final float YARD = 13;
    private static final int LATE = 34;

    private Bone[] drums;
    private final List<float[]> placed = new ArrayList<>();
    private int rounds, most;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        most = Math.round(stage.option("drums"));
        drums = new Bone[most + 3];
        for (int i = 0; i < drums.length; i++) {
            drums[i] = bone();
            drums[i].add(block("red_concrete", 0, 0.7f, 0, 0.9f, 1.3f, 0.9f));
            drums[i].add(block("red_concrete", 0, 0.7f, 0, 0.89f, 1.29f, 0.89f).rotY(PI / 4));
            for (float y : new float[]{0.2f, 1.2f}) drums[i].add(block("black_concrete", 0, y, 0, 1.0f, 0.14f, 1.0f).rotY(PI / 8));
            drums[i].add(block("yellow_concrete", 0, 1.42f, 0, 0.35f, 0.12f, 0.35f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int fuse() {
        return Math.max(52, ticks(stage.option("fuse-ticks")));
    }

    private int start(int k) {
        return stage.warn() + k * (fuse() + ticks(30));
    }

    private int blow(int k) {
        return start(k) + fuse();
    }

    @Override
    public int duration() {
        return blow(rounds - 1) + 30;
    }

    private float ring() {
        return stage.option("halo") * Math.min(1.3f, stage.size());
    }

    private boolean near(Actor actor) {
        return actor.distanceXZ(0, 0) < 20;
    }

    /** Would someone standing here be caught when the fuse ends? */
    private boolean clear(float x, float z, Actor me, float margin) {
        for (float[] drum : placed) {
            if (Math.hypot(x - drum[0], z - drum[1]) < ring() + margin) return false;
        }
        for (Actor other : stage.actors) {
            if (!other.id.equals(me.id) && near(other) && other.distanceXZ(x, z) < ring() * 2 + margin) return false;
        }
        return true;
    }

    private void deal() {
        placed.clear();
        for (int tries = 0; tries < 400 && placed.size() < most; tries++) {
            double a = stage.random.nextDouble() * TAU;
            float r = (float) Math.sqrt(stage.random.nextFloat()) * 11.5f;
            float x = sin(a) * r, z = cos(a) * r;
            if (placed.stream().allMatch(d -> Math.hypot(x - d[0], z - d[1]) > 2.4f)) placed.add(new float[]{x, z});
        }
        // Never so crowded that there is nowhere left to go
        while (!placed.isEmpty() && nearest(stage.target, (x, z) -> Math.hypot(x, z) < YARD - 0.6f
                && clear(x, z, stage.target, 0.8f), 7) == null) {
            placed.remove(stage.random.nextInt(placed.size()));
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int k = 0; k < rounds; k++) {
            if (t == start(k)) {
                deal();
                f.sound("item.firecharge.use", 0, 2, 0, 4f, 0.5f);
                f.notice("Spread out - clear of the drums!", 0xFFAA33);
            }
            if (t == blow(k) - LATE) {
                float[] at = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 12.5f);
                placed.add(new float[]{at[0], at[1]});
                f.sound("entity.firework_rocket.launch", at[0], 6, at[1], 3f, 0.5f);
            }
        }
        int k = -1;
        for (int i = 0; i < rounds; i++) if (t >= start(i) && t < blow(i) + 16) k = i;
        for (int i = 0; i < drums.length; i++) {
            Frame.State drum = f.bone(drums[i]);
            if (k < 0 || i >= placed.size() || t >= blow(k)) {
                drum.hide();
                continue;
            }
            float[] at = placed.get(i);
            boolean late = i == placed.size() - 1 && t >= blow(k) - LATE;
            float u = late ? clamp01((t - (blow(k) - LATE)) / 20f) : clamp01((t - start(k)) / 14f);
            drum.at(at[0], 9 * (1 - u * u), at[1]).rotY(i);
            if (t % 5 == 0) {
                halo(f, late ? 0xFFDD22 : 0xFF3311, at[0], at[1], ring() - 0.3f, 0.15f, 12);
                f.particle("SMALL_FLAME", at[0], 1.7f, at[1], 2, 0.1f);
            }
        }
        if (k >= 0 && t < blow(k)) {
            float left = (blow(k) - t) / (float) fuse();
            for (Actor actor : stage.actors) {
                if (!near(actor) || t % 3 != 0) continue;
                boolean safe = clear(actor.pos.x, actor.pos.z, actor, 0);
                halo(f, safe ? 0x55FF66 : 0xFF5511, actor.pos.x, actor.pos.z, ring(), 0.3f, 24);
                f.particle("FLAME", actor.pos.x, 2.4f, actor.pos.z, 2, 0.15f);
            }
            if ((blow(k) - t) % Math.max(4, (int) (left * 16)) == 0) {
                f.sound("block.note_block.hat", 0, 1, 0, 4f, 1.9f - left);
            }
        }
        if (k >= 0 && t == blow(k)) {
            for (Actor actor : stage.actors) {
                if (near(actor) && !clear(actor.pos.x, actor.pos.z, actor, 0)) {
                    f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.05f, -1, 4));
                }
                if (near(actor)) f.particle("FLAME", actor.pos.x, 1, actor.pos.z, 30, 1.2f);
            }
            for (float[] at : placed) f.particle("EXPLOSION", at[0], 1, at[1], 3, 0.8f);
            f.sound("entity.generic.explode", 0, 2, 0, 4f, 0.6f);
        }
        if (t % 3 == 0) f.particle("LAVA", 0, 0.3f, 0, 6, 8);
        if (t % 6 == 0) f.particle("CAMPFIRE_COSY_SMOKE", 0, 0.5f, 0, 4, 8);
        if (t % 40 == 0) f.prop("watcher", "mob:blaze", 0, 7, 0, t * 0.05f, 1.6f);
        for (int i = 0; i < 4; i++) {
            double a = t * 0.03 + TAU * i / 4;
            f.prop("blaze" + i, "mob:blaze", sin(a) * 13.5f, 2.5f + sin(t * 0.1 + i) * 0.5f, cos(a) * 13.5f,
                    (float) a + PI, 1.2f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int k = 0; k < rounds; k++) {
            if (t < start(k) || t >= blow(k)) continue;
            float[] spot = nearest(me, (x, z) -> Math.hypot(x, z) < YARD - 0.6f && clear(x, z, me, 0.6f), 16);
            return spot == null ? Coach.NONE : Coach.run(spot[0], spot[1], "Keep your ring clear");
        }
        return Coach.NONE;
    }
}
