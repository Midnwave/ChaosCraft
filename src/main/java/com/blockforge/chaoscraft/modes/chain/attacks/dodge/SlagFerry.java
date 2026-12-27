package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The forge floor floods with slag. Iron rafts sway across it in three rows: ride them, hop the gaps as
 * they sweep under you, and leave a raft that starts to sink.
 */
public class SlagFerry extends DodgeScript {
    private static final float[] ROWS = {-3, 0, 3};
    private static final float LENGTH = 3.6f, PITCH = 5.2f, SWAY = 3f;
    private static final int BLINK = 44, UNDER = 30;

    private final Bone[][] rafts = new Bone[3][5];
    private final float[] offset = new float[3];
    private final int[] way = new int[3];
    private Bone floor;
    private int period, sinkEvery, sinkRow = -1, sinkRaft, sinkAt;
    private int[] goal; // the coach's raft: row, number

    @Override
    protected void build() {
        period = Math.round(200 / stage.speed());
        sinkEvery = Math.max(BLINK + UNDER + 8, Math.round(stage.option("sink-ticks") / stage.speed()));
        int first = stage.random.nextBoolean() ? 1 : -1;
        for (int row = 0; row < 3; row++) {
            offset[row] = row == 1 ? 0 : (stage.random.nextFloat() - 0.5f) * PITCH;
            way[row] = row == 1 ? first : -first;
            for (int i = 0; i < 5; i++) {
                Bone raft = bone();
                IronWorks.box(raft, "iron_block", 0, 0.08f, 0, LENGTH, 0.16f, 2.7f);
                for (int s = -1; s <= 1; s += 2) {
                    IronWorks.box(raft, "netherite_block", 0, 0.14f, s * 1.3f, LENGTH + 0.1f, 0.2f, 0.16f);
                    IronWorks.box(raft, "netherite_block", s * (LENGTH / 2 - 0.1f), 0.14f, 0, 0.2f, 0.2f, 2.7f);
                    IronWorks.box(raft, "polished_blackstone", s * 1.45f, 0.35f, 1.15f, 0.22f, 0.5f, 0.22f);
                    IronWorks.box(raft, "polished_blackstone", s * 1.45f, 0.35f, -1.15f, 0.22f, 0.5f, 0.22f);
                }
                rafts[row][i] = raft;
            }
        }
        floor = bone();
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 5; j++) {
                IronWorks.box(floor, (i * 3 + j) % 4 == 0 ? "magma_block" : "orange_concrete", -8 + i * 2, 0.02f,
                        -3.6f + j * 1.8f, 2, 0.04f, 1.8f);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            IronWorks.box(floor, "polished_blackstone_bricks", 0, 0.12f, s * 4.7f, 19, 0.3f, 0.5f);
            IronWorks.box(floor, "polished_blackstone_bricks", s * 9.2f, 0.12f, 0, 0.5f, 0.3f, 9);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 7.5f, 3.95f);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 10;
    }

    /** The middle of raft i in a row. */
    private float centre(int row, int i, int t) {
        float since = Math.max(0, t - stage.warn());
        return (i - 2) * PITCH + offset[row] + way[row] * SWAY * sin(Math.PI * 2 * since / period);
    }

    private boolean sunk(int row, int i, int t) {
        return row == sinkRow && i == sinkRaft && t >= sinkAt + BLINK && t < sinkAt + BLINK + UNDER;
    }

    private static int row(float z) {
        return z < -1.5f ? 0 : z > 1.5f ? 2 : 1;
    }

    /** The raft of a row whose middle is nearest. */
    private int under(int row, float x, int t) {
        int best = 0;
        for (int i = 1; i < 5; i++) {
            if (Math.abs(centre(row, i, t) - x) < Math.abs(centre(row, best, t) - x)) best = i;
        }
        return best;
    }

    /** Is this spot open slag on a tick? */
    private boolean slag(float x, float z, int t, float extra) {
        if (t < stage.warn() || t >= duration() - 10) return false;
        for (int row = 0; row < 3; row++) {
            if (Math.abs(z - ROWS[row]) > 1.15f + 0.3f) continue;
            for (int i = 0; i < 5; i++) {
                float c = centre(row, i, t);
                if (sunk(row, i, t) && Math.abs(x - c) <= LENGTH / 2 - 0.2f + 0.3f + extra) return true;
                if (i < 4 && Math.abs(x - c - PITCH / 2) <= (PITCH - LENGTH) / 2 - 0.25f + 0.3f + extra) return true;
            }
        }
        return false;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float rise = smooth(t / (warn * 0.7f));
        boolean live = t >= warn && t < duration() - 10;
        if (live && t >= warn + 24 && (t - warn - 24) % sinkEvery == 0 && t + BLINK + UNDER < duration() - 10) {
            sinkRow = row(stage.target.pos.z);
            sinkRaft = under(sinkRow, stage.target.pos.x, t);
            sinkAt = t;
            f.sound("block.chain.break", centre(sinkRow, sinkRaft, t), 1, ROWS[sinkRow], 3f, 0.5f);
        }
        f.bone(floor).at(0, -0.3f * (1 - rise), 0);
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 5; i++) {
                float x = centre(row, i, t);
                float y = -0.6f * (1 - rise);
                Frame.State state = f.bone(rafts[row][i]);
                if (row == sinkRow && i == sinkRaft) {
                    int since = t - sinkAt;
                    if (since < BLINK) {
                        y += since % 6 < 3 ? -0.05f : 0.03f;
                        if (since % 8 == 0) {
                            f.warn(new Hit.Rect(x, ROWS[row], LENGTH / 2, 1.3f, 0, 0, 0.5f), 0xFF2020);
                            f.dust(0xFF2020, x, 0.8f, ROWS[row], 12, 1.2f, 1.6f);
                            f.sound("block.note_block.hat", x, 1, ROWS[row], 3f, 0.6f + since * 0.02f);
                        }
                    } else if (since < BLINK + UNDER) {
                        y -= 1.2f * smooth((since - BLINK) / 4f);
                        if (since == BLINK) {
                            f.sound("block.lava.extinguish", x, 0, ROWS[row], 3f, 0.6f);
                            f.particle("LAVA", x, 0.4f, ROWS[row], 25, 1.2f);
                        }
                    } else {
                        y -= 1.2f * (1 - smooth((since - BLINK - UNDER) / 8f));
                    }
                }
                state.at(x, y, ROWS[row]);
                if (Math.abs(x) > 8) state.hide();
                if (!live || Math.abs(x) > 9) continue;
                if (i < 4) f.hit(new Hit.Rect(x + PITCH / 2, ROWS[row], (PITCH - LENGTH) / 2 - 0.25f, 1.15f, 0, 0, 0.35f));
                if (sunk(row, i, t)) f.hit(new Hit.Rect(x, ROWS[row], LENGTH / 2 - 0.2f, 1.15f, 0, 0, 0.35f));
            }
        }
        if (t % 4 == 0 && t > 6) {
            f.particle("FLAME", (t * 7 % 15) - 7, 0.15f, (t * 3 % 8) - 4, 6, 0.8f);
        }
        if (t == 0) f.sound("block.lava.pop", 0, 1, 0, 3f, 0.5f);
        if (t % 26 == 0) f.sound("block.lava.ambient", 0, 0, 0, 3f, 0.8f);
        if (t == warn - 18) f.notice("Ride the rafts and hop the gaps!", 0xFF9030);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    /** Where to head for, and whether a jump is due, to stay on raft i of a row. */
    private Coach ride(int row, int i, int t, float px, float pz, boolean grounded) {
        float x = Math.max(-7.4f, Math.min(7.4f, centre(row, i, t + 3)));
        Coach coach = Coach.run(x, ROWS[row], "Stay on a raft");
        if (!grounded) return coach;
        float dx = x - px;
        float dz = ROWS[row] - pz;
        float d = (float) Math.hypot(dx, dz);
        for (int k = 2; k <= 3; k++) {
            float step = d < 0.01f ? 0 : Math.min(d, 0.28f * k) / d;
            if (slag(px + dx * step, pz + dz * step, t + k - 1, 0.05f)) return coach.andJump();
        }
        return coach;
    }

    /** How many ticks a player heading for that raft would stay out of the slag. */
    private int lasts(int row, int i, int t, Actor me) {
        float x = me.pos.x;
        float z = me.pos.z;
        float air = 0;
        float rise = 0;
        for (int k = 0; k < 70; k++) {
            Coach coach = ride(row, i, t + k, x, z, air <= 0.001f);
            float dx = coach.x() - x;
            float dz = coach.z() - z;
            float d = (float) Math.hypot(dx, dz);
            float step = d > 0.28f ? 0.28f / d : 1;
            x = Math.max(-7.5f, Math.min(7.5f, x + dx * step));
            z += dz * step;
            if (coach.jump() && air <= 0.001f) rise = 0.42f;
            if (rise != 0 || air > 0) {
                air = Math.max(0, air + rise);
                rise = air == 0 ? 0 : (rise - 0.08f) * 0.98f;
            }
            if (air < 0.35f && slag(x, z, t + k, 0)) return k;
        }
        return 70;
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Choose a raft with both feet on the ground, then see the jump through
        if (me.air <= 0.001f || goal == null) {
            int row = row(me.pos.z);
            int here = under(row, me.pos.x, t);
            float best = -1e9f;
            for (int r = 0; r < 3; r++) {
                for (int i = 0; i < 5; i++) {
                    float c = centre(r, i, t + 20);
                    if (Math.abs(c) > 8 || Math.abs(centre(r, i, t) - me.pos.x) > 7.5f) continue;
                    float score = lasts(r, i, t, me) * 100 - Math.abs(c) * 0.5f
                            - (float) Math.hypot(centre(r, i, t) - me.pos.x, ROWS[r] - me.pos.z) * 3;
                    if (r == row && i == here) score += 6;
                    if (goal != null && goal[0] == r && goal[1] == i) score += 8;
                    if (score > best) {
                        best = score;
                        goal = new int[]{r, i};
                    }
                }
            }
        }
        return ride(goal[0], goal[1], t, me.pos.x, me.pos.z, me.air <= 0.001f);
    }
}