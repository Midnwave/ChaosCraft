package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Copies of you stand about the room and step as you step, except the one that is only wearing your
 * face: it goes the other way. Move to make them move, then punch the liar.
 */
final class BorrowedFace extends Vigil {
    private static final float HOME = 6.5f;
    private static final float STRAY = 2.5f;

    private Bone[] doubles, cracks;
    private int copies, rounds, stamp;
    private int round, broke = -1000, liar, stamps;
    private float turn, anchorX, anchorZ;
    private boolean anchored;
    private final List<Actor> fooled = new ArrayList<>();
    private final float[][] cracked = new float[10][];
    private final int[] crackTick = new int[10];

    @Override
    protected void make() {
        copies = Math.min(6, count("doubles") + (fear().worst() >= 3 ? 1 : 0));
        rounds = count("rounds");
        stamp = timed(stage.option("stamp-ticks"), 40);
        turn = roll(0, TAU);
        liar = stage.random.nextInt(copies);
        doubles = bones(copies);
        float s = Math.max(0.95f, Math.min(1.3f, stage.size()));
        for (Bone body : doubles) Decor.person(body, "stripped_birch_wood", "cyan_wool", "blue_wool", 1.1f * s);
        cracks = bones(10);
        for (Bone crack : cracks) {
            beam(crack, "black_concrete", -1, 0.06f, -0.5f, 0.2f, 0.06f, 0.1f, 0.12f);
            beam(crack, "black_concrete", 0.2f, 0.06f, 0.1f, 1, 0.06f, -0.3f, 0.1f);
            beam(crack, "black_concrete", 0.2f, 0.06f, 0.1f, 0.1f, 0.06f, 1, 0.1f);
        }
    }

    @Override
    protected int window() {
        return rounds * 150 + 170;
    }

    @Override
    protected String task() {
        return "One of you walks the wrong way. Punch it";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private boolean resetting(int t) {
        return t < broke + 20;
    }

    /** Where a double stands, going by how far the dreamer has strayed. */
    private float[] spot(int i) {
        float[] home = polar(turn + TAU * i / copies, HOME);
        if (!anchored) return home;
        float[] step = within(stage.target.pos.x - anchorX, stage.target.pos.z - anchorZ, STRAY);
        float way = i == liar ? -1 : 1;
        return new float[]{home[0] + way * step[0], home[1] + way * step[1]};
    }

    private void anchor() {
        anchorX = stage.target.pos.x;
        anchorZ = stage.target.pos.z;
        anchored = true;
    }

    @Override
    protected void work(int t, Frame f) {
        if (!anchored && t >= stage.warn() - 8) anchor();
        for (Actor actor : fooled) {
            fear().frighten(f, actor);
            liar = stage.random.nextInt(copies);
            anchor();
            f.sound("entity.witch.ambient", 0, 3, 0, 3f, 0.6f);
            f.notice("That one was you", 0xFF3030);
        }
        fooled.clear();
        if (round >= rounds || !anchored) return;
        if (!resetting(t)) {
            for (int i = 0; i < copies; i++) {
                float[] at = spot(i);
                f.target("you" + i, at[0], 1.1f, at[1], 0.8f);
            }
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % stamp == 0) {
            for (Actor actor : stage.actors) book(t, actor.pos.x, actor.pos.z, 1.6f);
            for (int i = 0; i < copies; i++) {
                float[] at = spot(i);
                book(t, at[0], at[1], 1.1f);
            }
        }
    }

    private void book(int t, float x, float z, float radius) {
        threats.add(new Hit.Circle(x, z, radius, 0, 2.6f), t + lead(), 4);
        int slot = stamps++ % cracked.length;
        cracked[slot] = new float[]{x, z, radius};
        crackTick[slot] = t + lead();
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (round >= rounds || resetting(now)) return;
        if (!id.equals("you" + liar)) {
            if (!fooled.contains(by)) fooled.add(by);
            return;
        }
        round++;
        broke = now;
        turn += roll(0.8f, 2.2f);
        liar = stage.random.nextInt(copies);
        anchored = false;
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        if (!anchored && t >= broke + 12 && broke > 0) anchor();
        float rise = smooth(t / 24f);
        if (t == broke + 1) {
            f.sound("block.glass.break", 0, 2, 0, 3f, 1.3f);
            f.particle("LARGE_SMOKE", 0, 2, 0, 20, 2f);
        }
        float yaw = (float) Math.atan2(stage.target.facing.x, stage.target.facing.z) + PI;
        float pace = (float) Math.hypot(stage.target.velocity.x, stage.target.velocity.z);
        for (int i = 0; i < copies; i++) {
            float[] at = spot(i);
            boolean gone = succeeded() || round >= rounds;
            Frame.State body = put(f, doubles[i], at[0], -2.6f * (1 - rise) + (pace > 0.04f ? Math.abs(sin(t * 0.6f)) * 0.14f : 0),
                    at[1]).rotY(yaw);
            if (gone) body.hide();
            if (!gone && t % 14 == i * 2) f.particle("SMOKE", at[0], 0.4f, at[1], 3, 0.3f);
        }
        for (int i = 0; i < cracks.length; i++) {
            float[] at = cracked[i];
            if (at == null || t < crackTick[i] || t > crackTick[i] + 14 || succeeded()) {
                hide(f, cracks[i]);
                continue;
            }
            put(f, cracks[i], at[0], 0, at[1]).rotY(i).scale(at[2]);
            if (t == crackTick[i]) {
                f.particle("LARGE_SMOKE", at[0], 0.5f, at[1], 10, at[2] * 0.4f);
                f.particle("CRIT", at[0], 0.8f, at[1], 16, at[2] * 0.5f);
                f.sound("entity.zombie.attack_wooden_door", at[0], 0, at[1], 1.5f, 0.6f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (round >= rounds || !anchored || resetting(t)) return Coach.NONE;
        float[] at = spot(liar);
        return punch(me, at[0], at[1], "you" + liar, "Punch the one walking the wrong way");
    }
}
