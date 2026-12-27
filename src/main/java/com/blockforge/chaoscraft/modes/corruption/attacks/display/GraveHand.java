package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A rotting hand as big as a barn. It slaps where you stand, drums its fingers, sweeps the floor flat
 * and closes a pinch round you that has to be hopped.
 */
public class GraveHand extends Blight {
    private static final int SLAP = 0, DRUM = 1, SWEEP = 2, PINCH = 3;

    private static final class Move {
        int kind, at;
        float x, z, angle;
    }

    private Bone palm, arm;
    private Bone[] fingers;
    private Move[] moves;
    private int count, gap;

    @Override
    protected void build() {
        count = Math.round(stage.option("strikes"));
        gap = notice() + Math.max(22, ticks(stage.option("gap-ticks")));
        moves = new Move[count];
        palm = bone();
        palm.add(Rot.box("green_terracotta", 0, 0, 0, 2.8f, 0.9f, 2.6f));
        palm.add(Rot.box("mud", 0, 0.5f, -0.2f, 2.2f, 0.4f, 1.8f));
        palm.add(Rot.box("nether_wart_block", 0.6f, 0.62f, 0.4f, 0.8f, 0.2f, 0.9f).rotY(0.4));
        palm.add(Rot.box("bone_block", -0.7f, 0.65f, -0.3f, 0.35f, 0.25f, 1.6f));
        fingers = new Bone[5];
        for (int i = 0; i < 5; i++) {
            fingers[i] = bone();
            float wide = i == 4 ? 0.75f : 0.6f;
            fingers[i].add(Rot.box("green_terracotta", 0, 0, 0.7f, wide, 0.6f, 1.4f));
            fingers[i].add(Rot.box("bone_block[axis=z]", 0, 0, 1.55f, wide * 0.75f, 0.45f, 0.35f));
            fingers[i].add(Rot.box("mud", 0, -0.02f, 2.2f, wide * 0.9f, 0.52f, 1.1f));
            fingers[i].add(Rot.box("bone_block[axis=z]", 0, 0, 2.9f, wide * 0.6f, 0.36f, 0.3f));
            fingers[i].add(Rot.box("black_concrete", 0, -0.05f, 3.45f, wide * 0.45f, 0.28f, 0.9f).rotX(0.2));
        }
        arm = bone();
        arm.add(Rot.box("mud", 0, 0, -2.6f, 1.7f, 0.85f, 3f));
        arm.add(Rot.box("bone_block[axis=z]", 0.5f, 0.3f, -3.2f, 0.4f, 0.4f, 2.4f));
        arm.add(Rot.box("rooted_dirt", 0, -0.1f, -4.6f, 2.1f, 1.3f, 1.4f));
        int[] order = {SLAP, DRUM, SWEEP, PINCH};
        for (int i = 3; i > 1; i--) {
            int k = 1 + stage.random.nextInt(i);
            int swap = order[i];
            order[i] = order[k];
            order[k] = swap;
        }
        for (int i = 0; i < count; i++) {
            moves[i] = new Move();
            moves[i].kind = order[i % 4];
            moves[i].at = stage.warn() + 4 + i * gap;
        }
        yard(Fence.circle(0, 0, 10));
    }

    /** Fixes where a strike goes, long enough ahead for it to be read. */
    private void aim(Move move) {
        float size = stage.size();
        int hit = move.at + notice();
        move.x = stage.target.pos.x;
        move.z = stage.target.pos.z;
        move.angle = stage.random.nextFloat() * 6.283f;
        switch (move.kind) {
            case SLAP -> plan(hit, 3, new Hit.Circle(move.x, move.z, 3f * size, 0, 2.6f));
            case DRUM -> {
                float wx = sin(move.angle) * 10, wz = cos(move.angle) * 10;
                float toward = (float) Math.atan2(move.x - wx, move.z - wz);
                for (int i = 0; i < 5; i++) {
                    float a = toward + (i - 2) * 0.23f;
                    int when = i % 2 == 0 ? hit : hit + 16;
                    plan(when, 3, new Hit.Lane(wx, wz, wx + sin(a) * 20, wz + cos(a) * 20, 1.2f * size, 0, 2.4f));
                }
            }
            case SWEEP -> {
                // A flat hand crossing the whole yard, passing through where you stand
                float dx = sin(move.angle), dz = cos(move.angle);
                float speed = 0.42f * stage.speed();
                for (int i = 0; i * speed < 24; i++) {
                    float along = -12 + i * speed;
                    float cx = dx * along, cz = dz * along;
                    plan(hit + i, 1, new Hit.Lane(cx + dz * 12, cz - dx * 12, cx - dz * 12, cz + dx * 12,
                            0.7f * size, 0, 0.4f));
                }
            }
            default -> {
                float speed = 0.2f * stage.speed();
                for (int i = 0; 6f - i * speed > 0.3f; i++) {
                    plan(hit + i, 1, new Hit.Ring(move.x, move.z, 6f - i * speed, 0.6f * size, 0, 0.4f));
                }
            }
        }
    }

    @Override
    public int duration() {
        return stage.warn() + 4 + count * gap + 30;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (Move move : moves) {
            if (t == move.at) {
                aim(move);
                f.sound("entity.zombie.ambient", move.x, 2, move.z, 3f, 0.4f);
                f.notice(move.kind == SLAP ? "IT SLAPS" : move.kind == DRUM ? "IT DRUMS"
                        : move.kind == SWEEP ? "IT SWEEPS: HOP IT" : "IT PINCHES: HOP IT", Rot.SICK);
            }
        }
        int index = Math.max(0, Math.min(count - 1, (t - stage.warn() - 4) / gap));
        Move move = moves[index];
        int since = t - move.at;
        int hit = notice();
        float rise = smooth(t / 24f);
        float leave = smooth((t - duration() + 30) / 20f);
        if (since < 0 || leave >= 1) {
            hand(f, 0, -6 + 9 * rise, 8, (float) Math.PI, 0.2f, 0);
            return;
        }
        switch (move.kind) {
            case SLAP -> {
                float fall = smooth((since - (hit - 7)) / 7f);
                float up = smooth((since - hit - 8) / 12f);
                float h = lerp(lerp(6 + smooth(since / 12f), 0.55f, fall * fall), 5, up);
                hand(f, move.x - sin(move.angle) * 1.8f, h, move.z - cos(move.angle) * 1.8f, move.angle,
                        since >= hit - 7 && up < 0.5f ? 0.02f : -0.35f, 0);
            }
            case DRUM -> {
                float wx = sin(move.angle) * 10, wz = cos(move.angle) * 10;
                float toward = (float) Math.atan2(move.x - wx, move.z - wz);
                Rot.pose(f, palm).at(wx, 2.4f, wz).rotY(toward);
                Rot.pose(f, arm).at(wx, 2.4f, wz).rotY(toward);
                for (int i = 0; i < 5; i++) {
                    float a = toward + (i - 2) * 0.23f;
                    int due = i % 2 == 0 ? hit : hit + 16;
                    float down = smooth((since - (due - 6)) / 6f) - smooth((since - due - 8) / 8f);
                    // The finger stretches down its whole lane as it lands
                    Rot.pose(f, fingers[i]).at(wx + sin(a) * 0.8f, lerp(3.4f, 0.4f, down), wz + cos(a) * 0.8f)
                            .rotY(a).rotX(lerp(-0.5f, 0, down)).scale(1, 1, 1 + 4.6f * down);
                    if (since == due) Rot.boom(f, wx + sin(a) * 9, 0.2f, wz + cos(a) * 9);
                }
            }
            case SWEEP -> {
                float dx = sin(move.angle), dz = cos(move.angle);
                float along = -12 + Math.max(0, since - hit) * 0.42f * stage.speed();
                float cx = dx * Math.min(14, along), cz = dz * Math.min(14, along);
                Rot.pose(f, palm).at(cx - dx * 0.5f, 0.3f, cz - dz * 0.5f).rotY(move.angle).scale(1.5f, 0.5f, 0.6f);
                Rot.pose(f, arm).at(cx - dx * 0.5f, 0.3f, cz - dz * 0.5f).rotY(move.angle).scale(1, 0.5f, 1);
                for (int i = 0; i < 5; i++) {
                    float side = (i - 2) * 4.6f;
                    Rot.pose(f, fingers[i]).at(cx + dz * side, 0.28f, cz - dx * side)
                            .rotY(move.angle + Math.PI / 2).scale(1, 0.5f, 1.3f);
                }
                if (since > hit && since % 3 == 0) {
                    f.particle("DUST_PLUME", cx, 0.2f, cz, 24, 3f);
                    f.sound("block.gravel.break", cx, 0, cz, 3f, 0.5f);
                }
            }
            default -> {
                float r = Math.max(0.3f, 6 - Math.max(0, since - hit) * 0.2f * stage.speed());
                float lift = since < hit ? 3 * (1 - smooth((since - hit + 10) / 10f)) : 0;
                for (int i = 0; i < 5; i++) {
                    float a = move.angle + (float) (2 * Math.PI * i / 5);
                    // Fingers round the ring, each pointing in
                    Rot.pose(f, fingers[i]).at(move.x + sin(a) * (r + 3.4f), 0.35f + lift, move.z + cos(a) * (r + 3.4f))
                            .rotY(a + Math.PI).rotX(0.04);
                }
                Rot.pose(f, palm).at(move.x, 7 - 2 * smooth(since / 20f), move.z).rotY(move.angle + since * 0.05).rotX(0.5);
                f.bone(arm).hide();
                if (t % 3 == 0 && since >= hit - 10) Rot.ringDust(f, Rot.SICK, move.x, move.z, r, 0.3f, 20);
            }
        }
        if (since == hit && move.kind == SLAP) {
            Rot.boom(f, move.x, 0.3f, move.z);
            Rot.burst(f, move.x, 0.5f, move.z, 2f);
            f.sound("entity.generic.big_fall", move.x, 0, move.z, 3f, 0.5f);
        }
        if (since == hit && move.kind == PINCH) f.sound("entity.zombie.attack_wooden_door", move.x, 1, move.z, 3f, 0.5f);
        if (t % 9 == 0) f.particle("SCULK_SOUL", move.x, 3, move.z, 3, 1.5f);
    }

    /** The whole hand, wrist at (x, y, z), reaching along a heading with its fingers curled down. */
    private void hand(Frame f, float x, float y, float z, float yaw, float curl, float spread) {
        float dx = sin(yaw), dz = cos(yaw);
        Rot.pose(f, palm).at(x, y, z).rotY(yaw);
        Rot.pose(f, arm).at(x, y, z).rotY(yaw);
        for (int i = 0; i < 5; i++) {
            if (i == 4) {
                Rot.pose(f, fingers[i]).at(x + dz * 1.3f, y, z - dx * 1.3f).rotY(yaw + 0.8 + spread).rotX(curl);
            } else {
                float side = -1 + i * 0.67f;
                Rot.pose(f, fingers[i]).at(x + dx * 1.2f + dz * side, y, z + dz * 1.2f - dx * side)
                        .rotY(yaw + side * (0.1 + spread)).rotX(curl);
            }
        }
    }
}
