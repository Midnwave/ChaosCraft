package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Carry the candle to your bed. The bed is in no hurry to be reached: as you come close it slides off
 * to the other side of the room, and floorboards spring up in your way.
 */
final class CloserYouGet extends Vigil {
    private static final float RIM = 8.5f;

    private Bone bed, candle, flame, boardA, boardB, halo;
    private int flees, slips, every, beats;
    private float candleX, candleZ, bedAngle, fromAngle, turnBy;
    private int slid = -1000;
    private UUID holder;
    private boolean delivered;
    private float[] board;
    private int boardTick = -100;

    @Override
    protected void make() {
        flees = count("flees") + (fear().worst() >= 3 ? 1 : 0);
        slips = flees;
        every = timed(stage.option("board-ticks"), 32);
        float turn = roll(0, TAU);
        float[] at = polar(turn, 4.5f);
        candleX = at[0];
        candleZ = at[1];
        bedAngle = turn + PI;
        fromAngle = bedAngle;

        float s = Math.max(0.85f, Math.min(1.25f, stage.size()));
        bed = bone();
        Decor.bed(bed, "crimson_planks", "red_wool", 2.0f * s, 3.0f * s);
        candle = bone();
        box(candle, "bone_block", 0, 0, 0, 0.4f, 0.9f, 0.4f);
        box(candle, "gold_block", 0, -0.5f, 0, 0.75f, 0.12f, 0.75f);
        box(candle, "gold_block", 0.45f, -0.35f, 0, 0.1f, 0.35f, 0.25f);
        flame = bone();
        box(flame, "shroomlight", 0, 0.15f, 0, 0.24f, 0.34f, 0.24f);
        box(flame, "orange_stained_glass", 0, 0.4f, 0, 0.14f, 0.24f, 0.14f);
        boardA = bone();
        boardB = bone();
        for (Bone plank : new Bone[]{boardA, boardB}) {
            box(plank, "spruce_planks", 0, 0, 0, 3.4f, 0.22f, 0.5f);
            for (int i = -1; i <= 1; i++) box(plank, "iron_block", i * 1.3f, 0.25f, 0, 0.08f, 0.35f, 0.08f);
        }
        halo = ring(bone(), "yellow_stained_glass", 1.8f, 18, 0.18f, 0.05f, 0);
    }

    @Override
    protected int window() {
        return 190 + slips * 100;
    }

    @Override
    protected String task() {
        return "Carry the candle to your bed";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    private float bedAngle(int t) {
        return fromAngle + turnBy * smooth((t - slid) / 16f);
    }

    private float[] bedAt(int t) {
        return polar(bedAngle(t), RIM);
    }

    private Actor holding() {
        for (Actor actor : stage.actors) if (actor.id.equals(holder)) return actor;
        return null;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        Actor who = holding();
        if (who == null) {
            holder = null;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(candleX, candleZ) <= 1.3f && actor.air < 1.3f) {
                    holder = actor.id;
                    who = actor;
                    f.sound("item.flintandsteel.use", candleX, 1, candleZ, 3f, 1.0f);
                    break;
                }
            }
        }
        if (who != null) {
            candleX = who.pos.x;
            candleZ = who.pos.z;
            float[] goal = bedAt(t);
            float far = who.distanceXZ(goal[0], goal[1]);
            if (flees > 0 && far <= 3.6f && t > slid + 16) {
                flees--;
                fromAngle = bedAngle(t);
                turnBy = (stage.random.nextBoolean() ? 1 : -1) * roll(1.8f, 2.6f);
                slid = t;
                f.sound("block.wooden_door.open", goal[0], 1, goal[1], 4f, 0.5f);
                f.notice("The bed backs away", 0xFF8080);
            } else if (flees <= 0 && far <= 1.8f && t > slid + 16) {
                delivered = true;
            }
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % every == 0) {
            for (Actor actor : stage.actors) {
                if (beats % 2 == 1) threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.4f * big(), 0, 2.4f), t + lead(), 5);
            }
            Actor prey = who != null ? who : stage.target;
            float[] goal = who != null ? bedAt(t) : new float[]{candleX, candleZ};
            float dx = goal[0] - prey.pos.x;
            float dz = goal[1] - prey.pos.z;
            float far = Math.max(0.5f, (float) Math.hypot(dx, dz));
            float ahead = beats % 2 == 0 ? Math.min(3, far) : 0;
            float cx = prey.pos.x + dx / far * ahead;
            float cz = prey.pos.z + dz / far * ahead;
            float yaw = (float) Math.atan2(dx, dz);
            board = new float[]{cx, cz, yaw};
            boardTick = t + lead();
            float sideX = cos(yaw) * 1.7f;
            float sideZ = -sin(yaw) * 1.7f;
            threats.add(new Hit.Lane(cx - sideX, cz - sideZ, cx + sideX, cz + sideZ, 0.6f, 0, ANKLE), t + lead(), 5);
            beats++;
        }
    }

    @Override
    protected boolean done() {
        return delivered;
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
        float rise = smooth(t / 24f);
        float[] at = bedAt(t);
        float angle = bedAngle(t);
        boolean sliding = t > slid && t < slid + 16;
        put(f, bed, at[0], -2.6f * (1 - rise) + (sliding ? Math.abs(sin(t * 0.9f)) * 0.3f : 0), at[1]).rotY(angle);
        put(f, halo, at[0], 0.1f, at[1]).rotY(t * 0.05);
        if (succeeded()) hide(f, halo);
        if (sliding && t % 3 == 0) f.particle("CLOUD", at[0], 0.3f, at[1], 8, 0.8f);
        float x = succeeded() ? at[0] : candleX;
        float z = succeeded() ? at[1] : candleZ;
        float y = succeeded() ? 1.5f : holder != null ? 2.7f : 0.65f;
        put(f, candle, x, y, z).rotY(t * 0.03);
        put(f, flame, x, y + 0.45f + sin(t * 0.7f) * 0.03f, z).rotY(t * 0.2);
        if (t % 4 == 0) f.particle("SMALL_FLAME", x, y + 0.8f, z, 2, 0.06f);
        int since = t - boardTick;
        if (board == null || succeeded() || since < -lead() || since > 10) {
            hide(f, boardA, boardB);
        } else {
            float up = since < 0 ? -0.05f : 0.45f * (1 - since / 10f);
            float sideX = cos(board[2]) * 0.0f;
            put(f, boardA, board[0] + sideX, up, board[1]).rotY(board[2]);
            hide(f, boardB);
            if (since == 0) {
                f.sound("block.wood.break", board[0], 0, board[1], 4f, 0.6f);
                f.particle("CRIT", board[0], 0.3f, board[1], 14, 1.2f);
            }
        }
        if (t % 40 == 5 && !succeeded()) f.sound("entity.phantom.ambient", 0, 4, 0, 1.5f, 0.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        if (holder == null) return Coach.run(candleX, candleZ, "Pick up the candle");
        if (!holder.equals(me.id)) return Coach.NONE;
        float[] at = bedAt(t + 6);
        return Coach.run(at[0], at[1], "To the bed");
    }
}
