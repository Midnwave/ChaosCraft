package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Eight convicts breaking rock stand round you, and every swing splits the floor from their feet inward.
 * Watch who raises their hammer and stand in the slice of one who is resting. The foreman sees to it that
 * whoever wears the most iron always has a hammer over them.
 */
public class RockBreakers extends ZoneScript {
    private static final int MEN = 8;
    private static final float RING = 7.2f, HALF = 0.36f;

    private final Convict[] men = new Convict[MEN];
    private final Bone[] hammer = new Bone[MEN], rock = new Bone[MEN];
    private final List<boolean[]> swings = new ArrayList<>();
    private int beats, span, hammers;
    private float base;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        hammers = Math.round(stage.option("hammers"));
        span = Math.max(34, Math.round(stage.option("beat-ticks") / stage.speed()));
        base = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < MEN; i++) {
            men[i] = new Convict(this::bone, "orange_concrete");
            hammer[i] = bone();
            Irons.box(hammer[i], "stripped_spruce_log[axis=z]", 0, 0, 0.8f, 0.16f, 0.16f, 1.6f);
            Irons.box(hammer[i], "iron_block", 0, 0, 1.65f, 0.42f, 0.8f, 0.42f);
            Irons.box(hammer[i], "white_concrete", 0, 0, 0.3f, 0.5f, 0.2f, 0.22f);
            rock[i] = bone();
            Irons.box(rock[i], "cobblestone", 0, 0.3f, 0, 0.9f, 0.6f, 0.8f).rotY(0.5);
            Irons.box(rock[i], "stone", 0.3f, 0.2f, 0.3f, 0.5f, 0.4f, 0.5f).rotY(1.1);
        }
        rail(fence(0));
    }

    @Override
    public int duration() {
        return stage.warn() + beats * span + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5.6f);
    }

    private int strikes(int i) {
        return stage.warn() + span * (i + 1) - 4;
    }

    private float angle(int man) {
        return base + (float) (Math.PI * 2 * man / MEN);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < swings.size(); i++) {
            if (t < strikes(i) || t >= strikes(i) + 3) continue;
            boolean[] up = swings.get(i);
            for (int man = 0; man < MEN; man++) {
                if (up[man]) hits.add(new Hit.Sector(0, 0, 0, 6.6f, angle(man) - HALF, angle(man) + HALF, 0, 2.6f));
            }
        }
        return hits;
    }

    /** Picks who swings: always the one over the most loaded prisoner, never everyone near them. */
    private void raise() {
        Actor most = stage.target;
        for (Actor actor : stage.actors) if (stage.stacks(actor) > stage.stacks(most)) most = actor;
        int over = Math.floorMod(Math.round(wrap(Math.atan2(most.pos.x, most.pos.z) - base) / (float) (Math.PI / 4)), MEN);
        boolean[] up = new boolean[MEN];
        up[over] = true;
        // One slice beside theirs is left alone, so there is always somewhere a slowed prisoner can reach
        int spare = Math.floorMod(over + (stage.random.nextBoolean() ? 1 : -1), MEN);
        for (int raised = 1; raised < hammers; ) {
            int man = stage.random.nextInt(MEN);
            if (up[man] || man == spare) continue;
            up[man] = true;
            raised++;
        }
        swings.add(up);
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        if (swings.size() < beats && t == stage.warn() + swings.size() * span) {
            raise();
            f.sound("block.note_block.basedrum", 0, 2, 0, 4f, 0.8f);
            f.sound("block.chain.step", 0, 1, 0, 3f, 0.6f);
        }
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -2.6f * (1 - rise);
        int i = swings.isEmpty() ? -1 : swings.size() - 1;
        for (int man = 0; man < MEN; man++) {
            float a = angle(man);
            float x = sin(a) * RING, z = cos(a) * RING;
            float yaw = a + (float) Math.PI;
            men[man].pose(f, x, sink, z, yaw, 0);
            f.bone(rock[man]).at(sin(a) * 6.1f, sink * 0.4f, cos(a) * 6.1f).rotY(a);
            // Resting on the rock, or hauled back overhead and then brought down
            float lift = 0.55f;
            if (i >= 0 && swings.get(i)[man]) {
                int left = strikes(i) - t;
                if (left > 3) lift = lerp(0.55f, -1.9f, smooth((t - (stage.warn() + i * span)) / 12f));
                else if (left > 0) lift = lerp(0.8f, -1.9f, left / 3f);
                else lift = left > -8 ? 0.8f : 0.55f;
                if (left > 0 && t % 5 == 0) f.dust(0xFF4030, x, 3.4f + sink, z, 4, 0.2f, 1.6f);
                if (left == 0) {
                    for (int k = 1; k <= 6; k++) {
                        float r = 6 - k * 0.95f;
                        f.particle("CAMPFIRE_COSY_SMOKE", sin(a) * r, 0.15f, cos(a) * r, 2, 0.35f);
                        f.particle("CRIT", sin(a) * r, 0.4f, cos(a) * r, 4, 0.35f);
                    }
                    f.sound("block.stone.break", sin(a) * 6, 0.5f, cos(a) * 6, 3f, 0.6f);
                }
            }
            f.bone(hammer[man]).at(x - sin(a) * 0.1f, 1.45f + sink, z - cos(a) * 0.1f).rotY(yaw).rotX(lift);
        }
        if (i >= 0 && t == strikes(i)) f.sound("block.anvil.land", 0, 0.5f, 0, 3f, 0.7f);
    }
}
