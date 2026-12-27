package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Five gaol rats whose tails have knotted into one, with their king sat on the knot. It scurries down a
 * lane, lashes its knot round (jump the tails), flings rats that land in a cross, and gnaws the middle and
 * then the ring round it. Its trick: five rats squat round the yard, one has the key, and they change
 * places. Watch it, then punch that one. Times match the cc_rat_king model.
 */
public class RatKing extends Fiend {
    private static final int RATS = 5, SWAPS = 5;
    private static final float RING = 7, SPIN = 1.4f, BAR = 0.5f;
    private static final float FAN = (float) (Math.PI * 2 / RATS);

    private final Bone[] rats = new Bone[RATS], tails = new Bone[RATS];
    private Bone crown, pack;

    /** The job: where each rat squats, which one has the key and who swaps with whom. */
    private float ringFrom;
    private final int[] slot = new int[RATS];
    private final int[][] swaps = new int[SWAPS][2];
    private int real, round, dropNext, dropsMade, wrongAt = -1;
    private boolean found, punished;
    private final Vector3f wrong = new Vector3f();
    private final List<float[]> drops = new ArrayList<>();

    @Override
    public String model() {
        return "cc_rat_king";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("scurry", 1.2f, 2.6f), new Move("lash", 1.2f, 3.0f), new Move("swarm", 1.3f, 2.8f),
                new Move("gnaw", 1.1f, 2.8f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "One rat has the key. Watch it change places, then punch it!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < RATS; i++) {
            Bone rat = rats[i] = bone();
            rat.add(Part.box("brown_terracotta", 0, 0.45f, 0, 0.72f, 0.6f, 1.05f).ghost());
            rat.add(Part.box("brown_terracotta", 0, 0.62f, 0.7f, 0.5f, 0.45f, 0.5f).ghost());
            rat.add(Part.box("pink_terracotta", 0, 0.54f, 1.01f, 0.16f, 0.14f, 0.12f).ghost());
            for (int side = -1; side <= 1; side += 2) {
                rat.add(Part.box("pink_terracotta", side * 0.24f, 0.96f, 0.62f, 0.22f, 0.26f, 0.08f).ghost());
                rat.add(Part.box("redstone_block", side * 0.14f, 0.72f, 0.96f, 0.09f, 0.09f, 0.05f).ghost());
                rat.add(Part.box("pink_terracotta", side * 0.3f, 0.07f, 0.3f, 0.2f, 0.14f, 0.34f).ghost());
                rat.add(Part.box("pink_terracotta", side * 0.34f, 0.07f, -0.36f, 0.22f, 0.14f, 0.42f).ghost());
            }
            rat.add(Part.box("iron_chain[axis=z]", 0, 0.3f, -0.9f, 0.5f, 0.5f, 0.8f).ghost());
            Bone tail = tails[i] = bone();
            for (int k = 0; k < 5; k++) {
                tail.add(Part.box("iron_chain[axis=z]", 0, 0.28f, 3.25f + k * 0.92f, 0.55f, 0.55f, 1).ghost());
            }
            tail.add(Part.box("polished_blackstone", 0, 0.28f, 7.6f, 0.5f, 0.5f, 0.5f).ghost());
        }
        pack = bone();
        for (int i = 0; i < 6; i++) {
            float x = (i % 2 == 0 ? -0.45f : 0.45f) + 0.1f * (i % 3), z = i * 0.75f - 2;
            pack.add(Part.box("brown_terracotta", x, 0.3f, z, 0.42f, 0.4f, 0.7f).ghost());
            pack.add(Part.box("pink_terracotta", x, 0.2f, z - 0.55f, 0.08f, 0.08f, 0.45f).ghost());
        }
        crown = bone();
        crown.add(Part.box("gold_block", 0, 0, 0, 0.14f, 0.7f, 0.14f).ghost().glow(0xFFD040));
        crown.add(Part.box("gold_block", 0, 0.45f, 0, 0.45f, 0.14f, 0.14f).ghost().glow(0xFFD040));
        crown.add(Part.box("gold_block", 0.14f, -0.28f, 0, 0.2f, 0.1f, 0.14f).ghost().glow(0xFFD040));
    }

    @Override
    protected int[] stripCount() {
        return new int[]{8, 5, 0, 0};
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "gnaw" -> beside(4);
            case "scurry" -> beside(7);
            default -> beside(5);
        };
    }

    // ---- the moves ----

    private float lashAngle(Act act, int k, float u) {
        return act.yaw + FAN * (k + 0.5f) + SPIN * (Math.max(1.2f, Math.min(2.8f, u)) - 1.2f);
    }

    private float run(Act act) {
        return Math.min(reach(act.origin, act.yaw, ROAM + 1), away(act.origin, act.aim) + 3);
    }

    /** Where the five thrown rats come down: on you, and in a square round you. */
    private Vector3f landing(Act act, int k) {
        return k == 0 ? act.aim : ahead(act.aim, act.yaw + FAN / 2 + k * (float) Math.PI / 2, 3.2f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "scurry" -> {
                float k = clamp01((u - 1.2f) / 0.8f);
                Vector3f at = ahead(act.origin, act.yaw, run(act) * k);
                pos.set(at);
                if (moment(act, t, 0.4f)) f.sound("entity.silverfish.ambient", pos.x, 1, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.2f)) f.sound("entity.ravager.roar", pos.x, 1, pos.z, 1.5f, 1.8f);
                if (during(act, t, 1.2f, 2.0f) && t % 3 == 0) {
                    f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 6, 1);
                    f.sound("block.chain.step", pos.x, 0, pos.z, 2f, 0.7f);
                }
            }
            case "lash" -> {
                if (moment(act, t, 0.4f)) f.sound("block.chain.place", pos.x, 1, pos.z, 3f, 0.5f);
                if (during(act, t, 1.2f, 2.8f) && t % 6 == 0) {
                    f.sound("entity.player.attack.sweep", pos.x, 0.5f, pos.z, 2f, 0.6f);
                    for (int k = 0; k < RATS; k++) {
                        Vector3f end = ahead(pos, lashAngle(act, k, u), 7);
                        f.particle("CRIT", end.x, 0.3f, end.z, 4, 0.3f);
                    }
                }
            }
            case "swarm" -> {
                if (moment(act, t, 0.9f)) f.sound("entity.silverfish.death", pos.x, 2, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.3f)) {
                    f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 1.5f, 1.4f);
                    for (int k = 0; k < RATS; k++) {
                        Vector3f at = landing(act, k);
                        f.particle("LARGE_SMOKE", at.x, 0.3f, at.z, 8, 0.6f);
                    }
                }
            }
            case "gnaw" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.silverfish.ambient", pos.x, 1, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.1f)) {
                    f.sound("entity.fox.bite", pos.x, 1, pos.z, 3f, 0.6f);
                    burst(f, "CRIT", pos.x, pos.z, 1.8f, 16);
                }
                if (moment(act, t, 1.9f)) {
                    f.sound("entity.fox.bite", pos.x, 1, pos.z, 3f, 0.5f);
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 1.5f, 1.2f);
                    burst(f, "CRIT", pos.x, pos.z, 3.9f, 24);
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "scurry" -> {
                if (u < 1.2f || u >= 2.05f) return;
                float front = run(act) * clamp01((u - 1.2f) / 0.8f);
                Vector3f a = ahead(act.origin, act.yaw, Math.max(0, front - 2.5f));
                Vector3f b = ahead(act.origin, act.yaw, front + 1.6f);
                hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 3, 0, 2.4f));
            }
            case "lash" -> {
                if (u < 1.2f || u >= 2.8f) return;
                for (int k = 0; k < RATS; k++) {
                    hits.add(sweep(act.origin, lashAngle(act, k, u), 2.8f, 7.6f));
                }
            }
            case "swarm" -> {
                if (u < 1.3f || u >= 1.5f) return;
                for (int k = 0; k < RATS; k++) {
                    Vector3f at = landing(act, k);
                    hits.add(spotHit(at.x, at.z, k == 0 ? 1.5f : 1.4f));
                }
            }
            case "gnaw" -> {
                if (u >= 1.1f && u < 1.3f) hits.add(spotHit(act.origin.x, act.origin.z, 2.6f));
                if (u >= 1.9f && u < 2.1f) {
                    hits.add(wedge(act.origin, 0, (float) Math.PI, 2.7f, 5.0f, 0, 2.4f));
                }
            }
            case "job" -> {
                for (float[] drop : drops) {
                    if (t < drop[0] || t >= drop[0] + 4) continue;
                    if (drop[3] < 0) hits.add(spotHit(drop[1], drop[2], 1.4f));
                    else hits.add(stampede(drop));
                }
            }
            default -> {
            }
        }
    }

    /** A tail dragged round along the floor. */
    private Hit.Lane sweep(Vector3f from, float heading, float inner, float outer) {
        Vector3f a = ahead(from, heading, inner), b = ahead(from, heading, outer);
        return new Hit.Lane(a.x, a.z, b.x, b.z, BAR, 0, 0.55f);
    }

    /** A pack running clean across the yard through where you were standing: {tick, x, z, heading}. */
    private static Hit.Lane stampede(float[] run) {
        float dx = sin(run[3]) * 13, dz = cos(run[3]) * 13;
        return new Hit.Lane(run[1] - dx, run[2] - dz, run[1] + dx, run[2] + dz, 2, 0, 2.4f);
    }    // ---- the job: find the rat with the key ----

    @Override
    protected void begin(Act act, Frame f) {
        found = false;
        punished = false;
        // Set the ring of rats so none of them squats next to you
        float best = -1;
        for (int i = 0; i < 24; i++) {
            float turn = FAN * i / 24, nearest = 99;
            for (int k = 0; k < RATS; k++) {
                nearest = Math.min(nearest, stage.target.distanceXZ(sin(turn + FAN * k) * RING,
                        cos(turn + FAN * k) * RING));
            }
            if (nearest > best) {
                best = nearest;
                ringFrom = turn;
            }
        }
        drops.clear();
        dropNext = act.go + stage.warn() + ticks(1.5f);
        deal(now);
    }

    /** Puts the rats back and chooses a new key and new swaps. */
    private void deal(int t) {
        round = t;
        for (int i = 0; i < RATS; i++) slot[i] = i;
        real = stage.random.nextInt(RATS);
        for (int[] swap : swaps) {
            swap[0] = stage.random.nextInt(RATS);
            swap[1] = (swap[0] + 1 + stage.random.nextInt(RATS - 1)) % RATS;
        }
    }

    private int show() {
        return ticks(1.4f);
    }

    private int swapTicks() {
        return Math.max(8, ticks(0.55f));
    }

    private boolean picking(int t) {
        return t - round >= show() + SWAPS * swapTicks() + 4;
    }

    private Vector3f slotAt(float index) {
        return new Vector3f(sin(ringFrom + FAN * index) * RING, 0, cos(ringFrom + FAN * index) * RING);
    }

    /** Where rat {@code i} is at tick {@code t} of the game, part way through a swap or not. */
    private Vector3f ratAt(int i, int t) {
        int[] where = new int[RATS];
        for (int k = 0; k < RATS; k++) where[k] = k;
        int into = t - round - show();
        for (int s = 0; s < SWAPS; s++) {
            int a = -1, b = -1;
            for (int k = 0; k < RATS; k++) {
                if (where[k] == swaps[s][0]) a = k;
                if (where[k] == swaps[s][1]) b = k;
            }
            float done = clamp01((into - s * swapTicks()) / (float) swapTicks());
            if (done < 1 && (a == i || b == i)) {
                if (done <= 0) break;
                Vector3f from = slotAt(where[i]), to = slotAt(where[i == a ? b : a]);
                // One goes the near way and one the far way, so you can tell them apart as they pass
                float bow = (float) Math.sin(Math.PI * done) * (i == a ? 1.6f : -1.6f);
                Vector3f side = new Vector3f(to.z - from.z, 0, from.x - to.x);
                if (side.lengthSquared() > 0.01f) side.normalize();
                return from.lerp(to, smooth(done)).add(side.mul(i == a ? bow : -bow));
            }
            if (done < 1) break;
            int keep = where[a];
            where[a] = where[b];
            where[b] = keep;
        }
        return slotAt(where[i]);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (wrongAt >= 0) {
            wrongAt = -1;
            f.notice("Wrong rat! They change places again.", 0xFF6040);
            f.sound("entity.silverfish.death", wrong.x, 1, wrong.z, 3f, 1.4f);
            f.particle("LARGE_SMOKE", wrong.x, 0.8f, wrong.z, 16, 0.6f);
            if (!punished) f.affect("shackles", 1, wrong.x, wrong.z, 4);
            punished = true;
        }
        if (t == round + show()) f.sound("entity.silverfish.ambient", 0, 1, 0, 3f, 1.3f);
        int into = t - round - show();
        if (into >= 0 && into < SWAPS * swapTicks() && into % swapTicks() == 0) {
            f.sound("block.chain.step", 0, 1, 0, 4f, 1.6f);
        }
        if (picking(t)) {
            for (int i = 0; i < RATS; i++) {
                Vector3f at = ratAt(i, t);
                f.target("rat" + i, at.x, 0.6f, at.z, 0.9f);
            }
        }
        // Rats out of the rafters and packs across the floor, turn and turn about
        if (t >= dropNext) {
            Vector3f on = stage.target.pos;
            float across = dropsMade++ % 2 == 0 ? -1 : stage.random.nextFloat() * 6.28f;
            drops.add(new float[]{t + ticks(1.5f), on.x, on.z, across});
            dropNext = t + ticks(1.8f);
            replan();
        }
    }
    @Override
    protected void struck(String id, Actor by) {
        if (found || !id.startsWith("rat") || !picking(now)) return;
        int hit = id.charAt(3) - '0';
        if (hit == real) {
            found = true;
            return;
        }
        wrong.set(by.pos);
        wrongAt = now;
        deal(now + 1);
    }

    @Override
    protected boolean done() {
        return found;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        Vector3f at = ratAt(real, t);
        if (!picking(t)) return new Coach(null, null, false, false, false, "Watch the key", new float[]{at.x, at.z}, null);
        float length = (float) Math.hypot(at.x, at.z);
        Coach go = Coach.run(at.x - at.x / length * 2, at.z - at.z / length * 2, "Punch the one with the key!")
                .lookingAt(at.x, at.z);
        return me.distanceXZ(at.x, at.z) <= 3.5f ? go.striking("rat" + real) : go;
    }

    // ---- looks ----

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        boolean job = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        for (int i = 0; i < RATS; i++) {
            Frame.State rat = f.bone(rats[i]);
            if (job) {
                Vector3f at = ratAt(i, t), before = ratAt(i, t - 1);
                boolean moving = at.distanceSquared(before) > 0.001f;
                float facing = moving ? heading(before, at) : heading(at, stage.target.pos);
                rat.at(at.x, moving && t % 4 < 2 ? 0.12f : 0, at.z).rotY(facing).scale(1.15f);
                continue;
            }
            if (act.kind.equals("swarm") && u >= 0.9f && u < 1.85f) {
                Vector3f to = landing(act, i);
                float k = clamp01((u - 0.9f) / 0.4f);
                float x = act.origin.x + (to.x - act.origin.x) * k, z = act.origin.z + (to.z - act.origin.z) * k;
                float y = 1.8f * (1 - k) + 4 * k * (1 - k) * 2.6f;
                rat.at(x, y, z).rotY(heading(act.origin, to) + (k >= 1 ? (u - 1.3f) * 9 : 0)).rotX(k < 1 ? k * 6.28 : 0);
            } else if (act.kind.equals("gnaw") && u >= 0.9f && u < 1.9f) {
                float out = u < 1.55f ? 3.5f - 2.4f * smooth((u - 0.9f) / 0.2f) : 1.1f + 2.8f * smooth((u - 1.6f) / 0.3f);
                float angle = FAN * i + (u - 0.9f) * 3;
                rat.at(act.origin.x + sin(angle) * out, 0, act.origin.z + cos(angle) * out).rotY(angle + 1.57f);
            } else if (act.kind.equals("death") && u >= 1.0f) {
                float angle = FAN * i + 0.4f, out = 1.5f + (u - 1) * 7;
                if (u < 2) rat.at(pos.x + sin(angle) * out, 0, pos.z + cos(angle) * out).rotY(angle);
                else rat.hide();
            } else {
                rat.hide();
            }
        }
        // The key over the true rat: shown while they are being looked at, gone once they move
        if (job && t < round + show()) {
            Vector3f at = ratAt(real, t);
            f.bone(crown).at(at.x, 2 + 0.15f * sin(t * 0.3f), at.z).rotY(t * 0.2f);
        } else if (act.kind.equals("job") && finished(act)) {
            f.bone(crown).at(pos.x, 4.6f, pos.z).rotY(t * 0.3f);
        } else {
            f.bone(crown).hide();
        }
        poseTails(act, t, u, f);
        poseRunners(act, t, f);
    }

    /** The pack itself, tearing along its lane as the lane bites. */
    private void poseRunners(Act act, int t, Frame f) {
        float[] run = null;
        for (float[] drop : drops) {
            if (act.kind.equals("job") && drop[3] >= 0 && t >= drop[0] - 4 && t < drop[0] + 6) run = drop;
        }
        if (run == null) {
            f.bone(pack).hide();
            return;
        }
        float along = (t - run[0] + 4) / 10f * 26 - 13;
        f.bone(pack).at(run[1] + sin(run[3]) * along, 0, run[2] + cos(run[3]) * along).rotY(run[3]);
        if (t == (int) run[0]) f.sound("entity.silverfish.step", run[1], 0, run[2], 4f, 0.6f);
    }

    private void poseTails(Act act, int t, float u, Frame f) {
        boolean lash = act.kind.equals("lash") && act.set && u < 2.95f;
        for (int k = 0; k < RATS; k++) {
            if (!lash) {
                f.bone(tails[k]).hide();
                continue;
            }
            float angle = lashAngle(act, k, u);
            // Laid out in orange before they move
            if (u < 1.2f) {
                Vector3f a = ahead(act.origin, angle, 2.8f), b = ahead(act.origin, angle, 7.6f);
                strip(f, HOP, a.x, a.z, b.x, b.z, BAR);
            }
            if (u >= 0.5f) f.bone(tails[k]).at(act.origin.x, 0, act.origin.z).rotY(angle);
            else f.bone(tails[k]).hide();
        }
        if (act.kind.equals("scurry") && act.set && u < 1.2f) {
            Vector3f end = ahead(act.origin, act.yaw, run(act) + 1.6f);
            strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, 3);
        }
    }
}
