package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Gaol Snail, which carries a whole tower of cells. It heaves lines of slime across the yard, tips the
 * tower so its stones come down in front and then to both sides, sweeps its eyes over at head height and
 * drops so hard the floor rolls three times. Its trick is salt: haul three sacks of it to the snail, round
 * the slime it keeps lobbing under your feet. Times match the cc_gaol_snail model.
 */
public class GaolSnail extends Fiend {
    private static final float PI = 3.14159f;

    private final Bone[] slimes = new Bone[6], bricks = new Bone[8], beams = new Bone[2], pools = new Bone[5];
    private Bone sack, mark;
    private Tasks.Carry carry;
    private final List<float[]> globs = new ArrayList<>();
    private int brought, noticed;

    @Override
    public String model() {
        return "cc_gaol_snail";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("slime", 1.2f, 3.0f), new Move("topple", 1.4f, 3.2f), new Move("glare", 1.3f, 3.4f),
                new Move("ring", 1.2f, 3.8f));
    }

    @Override
    protected float jobSeconds() {
        return 18.5f;
    }

    @Override
    protected String task() {
        return "Haul three sacks of salt to the snail!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < slimes.length; i++) {
            slimes[i] = bone();
            slimes[i].add(Part.box("slime_block", 0, 0.16f, 0, 2.2f, 0.3f, 1.3f).ghost());
            slimes[i].add(Part.box("slime_block", 0, 0.19f, 0, 1.3f, 0.32f, 2.2f).ghost());
        }
        for (int i = 0; i < pools.length; i++) {
            pools[i] = bone();
            pools[i].add(Part.box("slime_block", 0, 0.05f, 0, 2.4f, 0.08f, 1.5f).ghost());
            pools[i].add(Part.box("slime_block", 0, 0.06f, 0, 1.5f, 0.08f, 2.4f).ghost());
        }
        for (int i = 0; i < bricks.length; i++) {
            bricks[i] = bone();
            bricks[i].add(Part.box("stone_bricks", 0, 0, 0, 0.9f, 0.6f, 0.7f).ghost());
            bricks[i].add(Part.box("cracked_stone_bricks", 0.3f, 0.42f, -0.1f, 0.5f, 0.36f, 0.5f).ghost());
        }
        for (int i = 0; i < beams.length; i++) {
            beams[i] = bone();
            beams[i].add(Part.box("shroomlight", 0, 0, 5, 0.16f, 0.16f, 8).ghost());
            beams[i].add(Part.box("yellow_stained_glass", 0, 0, 5, 0.42f, 0.42f, 8).ghost());
        }
        sack = bone();
        sack.add(Part.box("white_wool", 0, 0, 0, 0.72f, 0.62f, 0.56f).ghost());
        sack.add(Part.box("white_wool", 0, 0.42f, 0, 0.4f, 0.24f, 0.34f).ghost());
        sack.add(Part.box("brown_wool", 0, 0.34f, 0, 0.5f, 0.1f, 0.44f).ghost());
        mark = bone();
        mark.add(Part.box("shroomlight", 0, 0, 0, 0.34f, 0.34f, 0.34f).ghost());
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "topple" -> beside(4);
            case "job" -> beside(6);
            default -> beside(5.5f);
        };
    }

    // ---- the moves ----

    /** The k-th splash along a line heaved at so many radians off its front. */
    private static Vector3f splash(Act act, float off, int k) {
        return ahead(act.origin, act.yaw + off, 2 + k * 2.1f);
    }

    private static float eye(Act act, int side, float u) {
        float s = clamp01((u - 1.3f) / 1.4f);
        return act.yaw + side * (1.5f - 1.8f * s);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "slime" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.slime.squish", pos.x, 2, pos.z, 4f, 0.5f);
                for (float at : new float[]{1.2f, 2.2f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("entity.slime.attack", pos.x, 1, pos.z, 4f, 0.5f);
                    f.sound("block.slime_block.place", act.aim.x, 0, act.aim.z, 4f, 0.5f);
                    float[] offs = at < 2 ? new float[]{0} : new float[]{-0.6f, 0.6f};
                    for (float off : offs) {
                        for (int k = 0; k < (at < 2 ? 5 : 3); k++) {
                            Vector3f v = splash(act, off, k);
                            f.particle("ITEM_SLIME", v.x, 0.5f, v.z, 10, 0.7f);
                        }
                    }
                }
            }
            case "topple" -> {
                if (moment(act, t, 0.5f)) f.sound("block.deepslate.break", pos.x, 3, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.55f)) f.notice("Now to the sides: get in front of it!", 0xFF6040);
                for (float at : new float[]{1.4f, 2.3f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.5f);
                    f.sound("entity.generic.explode", pos.x, 0, pos.z, 3f, 0.6f);
                }
            }
            case "glare" -> {
                if (moment(act, t, 0.4f)) f.notice("Its eyes sweep at head height: duck!", 0xC080FF);
                if (moment(act, t, 1.3f)) f.sound("block.beacon.activate", pos.x, 3, pos.z, 4f, 1.5f);
                if (moment(act, t, 2.7f)) f.sound("block.beacon.deactivate", pos.x, 3, pos.z, 4f, 1.5f);
            }
            case "ring" -> {
                for (float at : new float[]{1.2f, 2.2f, 3.2f}) {
                    if (moment(act, t, at - 0.5f)) f.sound("entity.slime.jump", pos.x, 2, pos.z, 4f, 0.5f);
                    if (!moment(act, t, at)) continue;
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.6f);
                    burst(f, "ITEM_SLIME", pos.x, pos.z, 2.4f, 18);
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "slime" -> {
                // One line marching out, then one to each side of it
                for (int k = 0; k < 5; k++) {
                    float at = 1.2f + k * 0.08f;
                    Vector3f v = splash(act, 0, k);
                    if (u >= at && u < at + 0.2f && v.length() < YARD) hits.add(spotHit(v.x, v.z, 1.2f));
                }
                if (u >= 2.2f && u < 2.4f) {
                    for (float off : new float[]{-0.6f, 0.6f}) {
                        for (int k = 0; k < 3; k++) {
                            Vector3f v = splash(act, off, k);
                            if (v.length() < YARD) hits.add(spotHit(v.x, v.z, 1.2f));
                        }
                    }
                }
            }
            case "topple" -> {
                if (u >= 1.4f && u < 1.6f) hits.add(wedge(act.origin, act.yaw, 0.6f, 0, 8, 0, 2.4f));
                if (u >= 2.3f && u < 2.5f) {
                    for (float side : new float[]{-1.5f, 1.5f}) {
                        hits.add(wedge(act.origin, wrap(act.yaw + side), 0.7f, 0, 8, 0, 2.4f));
                    }
                }
            }
            case "glare" -> {
                if (u < 1.3f || u >= 2.7f) return;
                for (int side : new int[]{-1, 1}) {
                    float a = eye(act, side, u);
                    Vector3f from = ahead(act.origin, a, 1), to = ahead(act.origin, a, 9);
                    hits.add(new Hit.Lane(from.x, from.z, to.x, to.z, 0.6f, 1.55f, 3));
                }
            }
            case "ring" -> {
                for (float from : new float[]{1.2f, 2.2f, 3.2f}) {
                    float r = 2.5f + (u - from) * 9;
                    if (u >= from && r <= 11.5f) hits.add(ripple(act.origin.x, act.origin.z, r));
                }
            }
            case "job" -> {
                for (float[] glob : globs) {
                    if (t >= glob[0] && t < glob[0] + glob[3]) hits.add(spotHit(glob[1], glob[2], 1.25f));
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: salt ----

    /** A sack well away from whoever is to fetch it, and the spot before its face to take it to. */
    private Tasks.Carry fetch() {
        Vector3f target = stage.target.pos, goal = ahead(pos, yaw, 3);
        float x = 0, z = 0, a = stage.random.nextFloat() * 2 * PI;
        // Five blocks from its face, so three trips fit in the time even at the fastest settings
        for (int tries = 0; tries < 40; tries++) {
            x = goal.x + sin(a) * 5;
            z = goal.z + cos(a) * 5;
            if (Math.hypot(x, z) <= YARD - 1.5f && Math.hypot(x - target.x, z - target.z) >= 4.5
                    && Math.hypot(x - pos.x, z - pos.z) >= 4) break;
            a += 0.4f;
        }
        return new Tasks.Carry(x, z, goal.x, goal.z);
    }

    @Override
    protected void begin(Act act, Frame f) {
        carry = fetch();
        globs.clear();
        brought = 0;
        noticed = 0;
    }

    @Override
    protected void jobFacing(Act act, int t) {
        // The salt is carried to its face, so it holds still
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        boolean held = carry.held();
        carry.update(stage.actors);
        if (!held && carry.held()) f.sound("block.sand.place", carry.x(), 1, carry.z(), 3f, 0.7f);
        if (carry.delivered() && brought < 3) {
            brought++;
            f.sound("block.sand.break", carry.goalX(), 1, carry.goalZ(), 4f, 0.5f);
            f.sound("entity.slime.death", pos.x, 2, pos.z, 4f, 0.6f);
            f.particle("SNOWFLAKE", carry.goalX(), 1.4f, carry.goalZ(), 40, 1.2f);
            if (brought < 3) {
                f.notice((3 - brought) + " more sacks!", 0xE0E0FF);
                carry = fetch();
            }
        }
        // Gobs of slime lobbed where you stand, which lie there a while
        if (t >= act.go + stage.warn() - ticks(1.4f)
                && (globs.isEmpty() || t >= globs.getLast()[0] + ticks(1.3f))) {
            Vector3f on = stage.target.pos;
            globs.add(new float[]{t + ticks(1.5f), on.x, on.z, ticks(1.2f)});
            replan();
        }
        for (float[] glob : globs) {
            if (t != (int) glob[0]) continue;
            f.sound("block.slime_block.fall", glob[1], 0, glob[2], 4f, 0.6f);
            f.particle("ITEM_SLIME", glob[1], 0.4f, glob[2], 24, 1);
        }
    }

    @Override
    protected boolean done() {
        return brought >= 3;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return carry.coach(me, "Fetch the salt", "Carry it to the snail's face");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 9 == 0) f.sound("block.slime_block.step", pos.x, 0, pos.z, 4f, 0.5f);
        if (t % 4 == 0) f.particle("ITEM_SLIME", pos.x, 0.1f, pos.z, 4, 0.8f);
    }

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (moment(act, t, 0.45f)) {
            f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.5f);
            burst(f, "LARGE_SMOKE", pos.x, pos.z, 2.4f, 24);
        }
        if (moment(act, t, 1.6f)) f.sound("entity.slime.squish", pos.x, 3, pos.z, 4f, 0.5f);
    }

    @Override
    protected boolean unmarked(Hit hit) {
        return hit instanceof Hit.Lane || hit instanceof Hit.Sector;
    }

    @Override
    protected int[] loopCount() {
        return new int[]{12, 0, 0, 1};
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        // The slime splashes stand up where they land
        boolean heaving = act.kind.equals("slime") && act.set;
        for (int i = 0; i < slimes.length; i++) {
            Frame.State slime = f.bone(slimes[i]);
            Vector3f at = null;
            if (heaving && u >= 1.2f && u < 1.75f && i < 5) at = splash(act, 0, i);
            else if (heaving && u >= 2.2f && u < 2.75f) at = splash(act, i < 3 ? -0.6f : 0.6f, i % 3);
            if (at == null || at.length() >= YARD) slime.hide();
            else slime.at(at.x, 0, at.z).rotY(i).scale(1, 1.6f - 2 * Math.max(0, (u % 1) - 0.4f), 1);
        }
        boolean falling = act.kind.equals("topple") && act.set && u >= 1.0f && u < 2.9f;
        for (int i = 0; i < bricks.length; i++) {
            Frame.State brick = f.bone(bricks[i]);
            if (!falling) {
                brick.hide();
                continue;
            }
            boolean sides = u >= 1.95f;
            float land = sides ? 2.3f : 1.4f;
            float off = sides ? (i % 2 == 0 ? -1.5f : 1.5f) + (i / 2 - 1.5f) * 0.3f : (i % 4 - 1.5f) * 0.3f;
            float d = sides ? 2.5f + i % 4 * 1.6f : 2.5f + i / 4 * 3 + i % 2;
            Vector3f at = ahead(act.origin, act.yaw + off, d);
            float left = clamp01((land - u) / 0.4f);
            if (u < land - 0.4f) brick.hide();
            else brick.at(at.x, 0.3f + 6 * left * left, at.z).rotY(i * 1.3f).rotX(left * 2);
        }
        boolean glaring = act.kind.equals("glare") && act.set && u >= 1.3f && u < 2.7f;
        for (int i = 0; i < 2; i++) {
            Frame.State beam = f.bone(beams[i]);
            if (!glaring) beam.hide();
            else beam.at(act.origin.x, 2.0f, act.origin.z).rotY(eye(act, i == 0 ? -1 : 1, u));
        }
        if (act.kind.equals("glare") && act.set && u >= 0 && u < 1.3f) {
            loop(f, RED, act.origin.x, act.origin.z, 1);
            for (int side : new int[]{-1, 1}) {
                Vector3f end = ahead(act.origin, eye(act, side, 1.3f), 9);
                strip(f, DUCK, act.origin.x, act.origin.z, end.x, end.z, 0.5f);
            }
        }
        if (act.kind.equals("slime") && act.set && u >= 0 && u < 1.2f) {
            Vector3f end = splash(act, 0, 4);
            strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, 2.3f);
        }
        if (act.kind.equals("topple") && act.set && u >= 0 && u < 2.3f) {
            float[] sides = u < 1.4f ? new float[]{-0.6f, 0.6f} : new float[]{-2.2f, -0.8f, 0.8f, 2.2f};
            for (float side : sides) {
                Vector3f end = ahead(act.origin, act.yaw + side, 8);
                strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, 0.4f);
            }
        }
        boolean asking = act.kind.equals("job") && working(act, t);
        Frame.State bag = f.bone(sack), over = f.bone(mark);
        if (!asking) {
            bag.hide();
            over.hide();
        } else {
            bag.at(carry.x(), carry.held() ? 2.4f : 0.4f, carry.z()).rotY(0.6f);
            over.at(carry.goalX(), 2.6f + 0.2f * sin(t * 0.3f), carry.goalZ()).rotY(t * 0.15f);
            loop(f, SAFE, carry.goalX(), carry.goalZ(), 1.6f);
        }
        int pool = 0;
        if (asking) {
            for (float[] glob : globs) {
                if (t < glob[0]) loop(f, RED, glob[1], glob[2], 1.25f);
                else if (t < glob[0] + glob[3] && pool < pools.length) f.bone(pools[pool++]).at(glob[1], 0, glob[2]);
            }
        }
        for (int i = pool; i < pools.length; i++) f.bone(pools[i]).hide();
    }

    @Override
    protected int[] stripCount() {
        return new int[]{8, 0, 2, 0};
    }
}
