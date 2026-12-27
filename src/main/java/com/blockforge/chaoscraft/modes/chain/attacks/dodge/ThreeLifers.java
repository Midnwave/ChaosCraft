package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Three convicts on one chain: a squat one, a tall one and a one-eyed one. They bowl their balls down
 * three lanes, two of them swing the chain like a skipping rope, they swing the tall one round the yard and
 * they throw down spare irons. Their trick: each wears a lock on the chest. Punch the three locks in the
 * order shown over their heads and the chain lets go; a wrong one starts you again. Times match the
 * cc_three_lifers model.
 */
public class ThreeLifers extends Fiend {
    private static final float APART = 2.25f, BALL = 0.75f, SWING = 2.6f, HALF_PI = 1.5708f;
    private static final String[] COLOUR = {"red_concrete", "yellow_concrete", "light_blue_concrete"};

    private final Bone[] balls = new Bone[3], locks = new Bone[3], drops = new Bone[3], rope = new Bone[2];
    private final Bone[][] shown = new Bone[5][3];
    private final int[] wanted = new int[5];
    private final List<float[]> lobs = new ArrayList<>();
    private int step, struckAt = -100;

    @Override
    public String model() {
        return "cc_three_lifers";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("bowl", 1.2f, 2.8f), new Move("skip", 1.2f, 3.4f), new Move("fling", 1.4f, 3.2f),
                new Move("cuff", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 17;
    }

    @Override
    protected String task() {
        return "Punch their locks in the order shown over their heads!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < 3; i++) {
            balls[i] = bone();
            for (Part part : Shapes.orb("polished_blackstone", 0.62f)) balls[i].add(part.ghost());
            balls[i].add(Part.box("iron_block", 0, 0, 0, 1.36f, 0.14f, 1.36f).ghost());
            drops[i] = bone();
            for (Part part : Shapes.orb("polished_blackstone", 0.55f)) drops[i].add(part.ghost());
            drops[i].add(Part.box("iron_block", 0, 0, 0, 1.2f, 0.12f, 1.2f).ghost());
            locks[i] = bone();
            locks[i].add(Part.box(COLOUR[i], 0, 0, 0, 0.42f, 0.42f, 0.42f).ghost());
        }
        for (int slot = 0; slot < 5; slot++) {
            for (int c = 0; c < 3; c++) {
                shown[slot][c] = bone();
                shown[slot][c].add(Part.box(COLOUR[c], 0, 0, 0, 0.4f, 0.4f, 0.16f).ghost());
            }
        }
        for (int i = 0; i < 2; i++) {
            rope[i] = bone();
            for (int k = 0; k < 9; k++) {
                float at = 2.6f + k * 0.53f;
                rope[i].add(Part.box(k % 2 == 0 ? "iron_block" : "polished_blackstone", 0, 0, at,
                        k % 2 == 0 ? 0.34f : 0.14f, k % 2 == 0 ? 0.14f : 0.34f, 0.58f).ghost());
            }
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "bowl", "cuff" -> beside(6);
            case "job" -> beside(7);
            default -> beside(4.5f);
        };
    }

    // ---- the moves ----

    private Vector3f rolled(Act act, int lane, float u) {
        return ahead(act.origin, act.yaw + lane * 0.55f, 1.2f + (u - 1.2f) * 9);
    }

    private float ropeAt(Act act, float u) {
        return act.yaw + HALF_PI + SWING * Math.max(0, Math.min(u, 2.8f) - 1.2f);
    }

    private static Vector3f[] irons(Act act) {
        Vector3f[] out = new Vector3f[3];
        for (int i = 0; i < 3; i++) out[i] = ahead(act.aim, act.yaw + i * 2.0944f, 2.2f);
        return out;
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "bowl" -> {
                if (moment(act, t, 0.4f)) f.sound("block.chain.place", pos.x, 1, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.2f)) {
                    f.sound("block.anvil.place", pos.x, 0.5f, pos.z, 4f, 0.6f);
                    f.sound("entity.iron_golem.attack", pos.x, 1, pos.z, 4f, 0.7f);
                }
                if (u >= 1.2f && u < 2.5f && t % 4 == 0) f.sound("block.grindstone.use", pos.x, 0, pos.z, 3f, 0.5f);
            }
            case "skip" -> {
                if (moment(act, t, 0.3f)) f.notice("They're swinging the chain: jump it!", 0xFFA030);
                if (u >= 1.2f && u < 2.8f && t % 5 == 0) f.sound("block.chain.hit", pos.x, 0.5f, pos.z, 4f, 0.7f);
            }
            case "fling" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.ravager.roar", pos.x, 2, pos.z, 2f, 1.2f);
                if (u >= 1.4f && u < 2.2f && t % 4 == 0) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.7f)) f.notice("Now the chain comes over: duck!", 0xC080FF);
                if (moment(act, t, 2.5f)) f.sound("block.chain.break", pos.x, 2, pos.z, 4f, 0.5f);
            }
            case "cuff" -> {
                if (moment(act, t, 0.6f)) f.sound("block.chain.place", pos.x, 3, pos.z, 4f, 0.6f);
                for (float at : new float[]{1.2f, 2.3f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 4f, 0.7f);
                    if (at == 1.2f) for (Vector3f v : irons(act)) burst(f, "CRIT", v.x, v.z, 1.1f, 10);
                    else burst(f, "LARGE_SMOKE", act.aim.x, act.aim.z, 1.5f, 18);
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "bowl" -> {
                if (u < 1.2f || u >= 2.5f) return;
                for (int lane = -1; lane <= 1; lane++) {
                    Vector3f at = rolled(act, lane, u);
                    if (at.length() < YARD) hits.add(new Hit.Circle(at.x, at.z, BALL, 0, 1.5f));
                }
            }
            case "skip" -> {
                if (u < 1.2f || u >= 2.8f) return;
                float a = ropeAt(act, u);
                for (float arm : new float[]{a, a + 3.14159f}) {
                    hits.add(new Hit.Sector(act.origin.x, act.origin.z, 2.5f, 7, wrap(arm) - 0.08f, wrap(arm) + 0.08f,
                            0, 0.55f));
                }
            }
            case "fling" -> {
                if (u >= 1.4f && u < 2.1f) hits.add(wedge(act.origin, 0, 3.14159f, 3, 6, 0, 2.4f));
                if (u >= 2.5f && u < 2.7f) hits.add(new Hit.Circle(act.origin.x, act.origin.z, 7, 1.55f, 3));
            }
            case "cuff" -> {
                if (u >= 1.2f && u < 1.4f) for (Vector3f v : irons(act)) hits.add(spotHit(v.x, v.z, 1.4f));
                if (u >= 2.3f && u < 2.5f) hits.add(spotHit(act.aim.x, act.aim.z, 2));
            }
            case "job" -> {
                for (float[] lob : lobs) {
                    if (t >= lob[0] && t < lob[0] + 4) hits.add(spotHit(lob[1], lob[2], 1.5f));
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: three locks, in order ----

    /** Where one of them stands, so far in front of the middle of the three. */
    private Vector3f convict(int i, float forward) {
        return local(pos, yaw, (i - 1) * APART, forward);
    }

    @Override
    protected void begin(Act act, Frame f) {
        for (int i = 0; i < wanted.length; i++) wanted[i] = stage.random.nextInt(3);
        if (wanted[1] == wanted[0]) wanted[1] = (wanted[0] + 1) % 3;
        step = 0;
        struckAt = -100;
        lobs.clear();
    }

    @Override
    protected void jobFacing(Act act, int t) {
        // They stand square so the locks stay where they are
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        for (int i = 0; i < 3; i++) {
            Vector3f at = convict(i, 0.6f);
            f.target("lock" + i, at.x, 1.3f, at.z, 0.75f);
        }
        if (t >= act.go + stage.warn() - ticks(1.4f) && (lobs.isEmpty() || t >= lobs.getLast()[0] + ticks(0.9f))) {
            Vector3f on = stage.target.pos;
            lobs.add(new float[]{t + ticks(1.6f), on.x, on.z});
            replan();
        }
        for (float[] lob : lobs) {
            if (t != (int) lob[0]) continue;
            f.sound("block.anvil.land", lob[1], 0, lob[2], 3f, 0.8f);
            burst(f, "LARGE_SMOKE", lob[1], lob[2], 1, 10);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!id.startsWith("lock") || step >= wanted.length || now - struckAt < 8) return;
        struckAt = now;
        int which = id.charAt(4) - '0';
        if (which == wanted[step]) {
            step++;
            chime = 1;
        } else {
            chime = step > 0 ? -1 : 0;
            step = 0;
        }
    }

    private int chime;

    @Override
    protected boolean done() {
        return step >= wanted.length;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int which = wanted[Math.min(step, wanted.length - 1)];
        Vector3f lock = convict(which, 0.6f), stand = convict(which, 2.3f);
        Coach go = Coach.run(stand.x, stand.z, "Punch the locks in the order shown").lookingAt(lock.x, lock.z);
        return me.distanceXZ(lock.x, lock.z) <= 3.2f && now - struckAt >= 8 ? go.striking("lock" + which) : go;
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 7 == 0) f.sound("block.chain.step", pos.x, 0, pos.z, 4f, 0.6f);
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        boolean rolling = act.kind.equals("bowl") && act.set && u >= 1.2f && u < 2.5f;
        for (int lane = -1; lane <= 1; lane++) {
            Frame.State ball = f.bone(balls[lane + 1]);
            Vector3f at = rolling ? rolled(act, lane, u) : null;
            if (at == null || at.length() >= YARD) ball.hide();
            else ball.at(at.x, 0.65f, at.z).rotY(act.yaw + lane * 0.55f).rotX(u * 14);
            if (act.kind.equals("bowl") && act.set && u >= 0 && u < 1.2f) {
                Vector3f end = ahead(act.origin, act.yaw + lane * 0.55f, reach(act.origin, act.yaw + lane * 0.55f, YARD));
                strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, BALL * 2);
            }
        }
        boolean roping = act.kind.equals("skip") && act.set && u >= 0 && u < 2.8f;
        for (int i = 0; i < 2; i++) {
            Frame.State arm = f.bone(rope[i]);
            if (!roping) {
                arm.hide();
                continue;
            }
            float a = ropeAt(act, u) + i * 3.14159f;
            arm.at(act.origin.x, u < 1.2f ? 0.15f : 0.3f, act.origin.z).rotY(a);
            if (u < 1.2f) {
                strip(f, HOP, act.origin.x + sin(a) * 2.5f, act.origin.z + cos(a) * 2.5f, act.origin.x + sin(a) * 7,
                        act.origin.z + cos(a) * 7, 0.7f);
            }
        }
        boolean asking = act.kind.equals("job") && working(act, t);
        for (int i = 0; i < 3; i++) {
            Frame.State lock = f.bone(locks[i]);
            if (!asking) lock.hide();
            else {
                Vector3f at = convict(i, 0);
                lock.at(at.x, i == 1 ? 3.3f : 2.9f, at.z).rotY(t * 0.1f).rotX(0.6f);
            }
        }
        for (int slot = 0; slot < 5; slot++) {
            for (int c = 0; c < 3; c++) {
                Frame.State cube = f.bone(shown[slot][c]);
                if (!asking || wanted[slot] != c) {
                    cube.hide();
                    continue;
                }
                Vector3f at = local(pos, yaw, (slot - 2) * 0.66f, 0);
                float size = slot < step ? 0.35f : slot == step ? 1.45f + 0.15f * sin(t * 0.4f) : 1;
                cube.at(at.x, 4.3f, at.z).rotY(yaw).scale(size);
            }
        }
        for (int i = 0; i < drops.length; i++) {
            Frame.State ball = f.bone(drops[i]);
            float[] lob = null;
            int falling = 0;
            for (float[] each : lobs) {
                if (each[0] > t && asking && falling++ == i) lob = each;
            }
            if (lob == null) ball.hide();
            else ball.at(lob[1], 0.6f + 8 * clamp01((lob[0] - t) / ticks(1.6f)), lob[2]).rotY(t * 0.2f);
        }
        if (chime != 0) {
            f.sound(chime > 0 ? "block.note_block.chime" : "block.note_block.bass", pos.x, 2, pos.z, 3f,
                    chime > 0 ? 0.7f + step * 0.2f : 0.5f);
            if (chime < 0) f.notice("Wrong lock! From the start.", 0xFF4040);
            chime = 0;
        }
    }
}
