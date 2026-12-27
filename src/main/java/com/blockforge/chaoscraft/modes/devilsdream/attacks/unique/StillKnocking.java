package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Something in a small coffin will not lie still. Carry it to the open grave; when it knocks, do not
 * move at all until it stops, or it finds out you are there.
 */
final class StillKnocking extends Vigil {
    private static final int HANDS = 6;

    private Tasks.Carry carry;
    private Bone coffin, lid, grave, halo;
    private Bone[] hands;
    private int cycle, freeze, reach, grabs;
    private final float[][] handAt = new float[HANDS][];
    private final int[] handTick = new int[HANDS];

    @Override
    protected void make() {
        cycle = timed(stage.option("cycle-ticks"), 60);
        freeze = count("freeze-ticks") + (fear().worst() >= 3 ? 3 : 0);
        reach = count("hands");
        float turn = roll(0, TAU);
        float[] from = polar(turn, 4.5f);
        float[] to = polar(turn + PI + roll(-0.4f, 0.4f), 7.5f);
        carry = new Tasks.Carry(from[0], from[1], to[0], to[1]);

        float s = Math.max(0.9f, Math.min(1.3f, stage.size()));
        coffin = bone();
        box(coffin, "dark_oak_planks", 0, 0, 0, 1.0f * s, 0.6f * s, 1.7f * s);
        box(coffin, "iron_block", 0, 0, 0, 1.08f * s, 0.1f, 1.78f * s);
        lid = bone();
        box(lid, "spruce_planks", 0, 0.08f, 0, 1.1f * s, 0.18f, 1.8f * s);
        box(lid, "gold_block", 0, 0.2f, 0, 0.14f, 0.06f, 0.9f * s);
        box(lid, "gold_block", 0, 0.2f, 0.2f * s, 0.6f * s, 0.06f, 0.14f);
        grave = bone();
        box(grave, "black_concrete", 0, 0.04f, 0, 1.8f, 0.04f, 2.6f);
        box(grave, "coarse_dirt", -1.1f, 0.15f, 0, 0.4f, 0.3f, 2.8f);
        box(grave, "coarse_dirt", 1.1f, 0.15f, 0, 0.4f, 0.3f, 2.8f);
        box(grave, "stone_bricks", 0, 1.1f, 1.6f, 1.6f, 2.0f, 0.35f);
        box(grave, "stone_bricks", 0, 2.25f, 1.6f, 1.1f, 0.35f, 0.35f);
        box(grave, "black_concrete", 0, 1.35f, 1.42f, 0.12f, 0.8f, 0.04f);
        box(grave, "black_concrete", 0, 1.45f, 1.42f, 0.55f, 0.12f, 0.04f);
        halo = ring(bone(), "yellow_stained_glass", 1.8f, 18, 0.18f, 0.05f, 0);
        hands = bones(HANDS);
        for (Bone hand : hands) {
            box(hand, "moss_block", 0, 0.45f, 0, 0.8f, 0.9f, 0.5f);
            for (int i = 0; i < 4; i++) {
                beam(hand, "bone_block", -0.3f + i * 0.2f, 0.85f, 0, -0.45f + i * 0.3f, 1.8f, -0.2f, 0.14f);
            }
        }
    }

    @Override
    protected int window() {
        return cycle * 4 + 120;
    }

    @Override
    protected String task() {
        return "Carry it to the grave. Freeze when it knocks";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    /** Ticks into the current cycle, or -1 before the first. */
    private int phase(int t) {
        int first = stage.warn() + 4;
        return t < first ? -1 : (t - first) % cycle;
    }

    private boolean knocking(int t) {
        int phase = phase(t);
        return phase >= cycle - 16 && phase < cycle - 16 + freeze
                || t - stage.warn() - 4 >= cycle && phase < freeze - 16;
    }

    @Override
    protected List<Hit> live(int t) {
        return knocking(t) ? List.of(new Hit.Motion(0, 0, 40)) : List.of();
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        boolean was = carry.held();
        carry.update(stage.actors);
        if (!was && carry.held()) f.sound("block.chest.locked", carry.x(), 1, carry.z(), 3f, 0.7f);
        if (phase(t) == 2 && t + lead() + 8 < deadline()) {
            if (reach > 0) book(t, carry.x(), carry.z());
            float dx = carry.goalX() - carry.x();
            float dz = carry.goalZ() - carry.z();
            float far = Math.max(1, (float) Math.hypot(dx, dz));
            for (int i = 1; i < reach; i++) {
                float side = i == 2 ? 1.6f : 0;
                book(t, carry.x() + dx / far * 3 * i - dz / far * side, carry.z() + dz / far * 3 * i + dx / far * side);
            }
        }
    }

    private void book(int t, float x, float z) {
        threats.add(new Hit.Circle(x, z, 1.2f * big(), 0, 2.4f), t + lead(), 5);
        int slot = grabs++ % HANDS;
        handAt[slot] = new float[]{x, z};
        handTick[slot] = t + lead();
    }

    @Override
    protected boolean done() {
        return carry.delivered();
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
        f.sound("block.gravel.break", carry.goalX(), 0, carry.goalZ(), 3f, 0.5f);
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        boolean buried = succeeded();
        put(f, grave, carry.goalX(), -2.6f * (1 - rise), carry.goalZ());
        put(f, halo, carry.goalX(), 0.1f, carry.goalZ()).rotY(t * 0.05);
        if (buried) hide(f, halo);
        int phase = phase(t);
        boolean knock = !buried && playing(t) && knocking(t);
        boolean warned = !buried && playing(t) && phase >= cycle - 30 && phase < cycle - 16;
        float x = carry.x();
        float z = carry.z();
        float y = buried ? Math.max(-0.8f, 0.4f - (t - succeededAt()) * 0.05f) : carry.held() ? 2.4f : 0.35f;
        float shake = knock ? sin(t * 2.6f) * 0.12f : warned && phase % 6 < 3 ? sin(t * 2.6f) * 0.08f : 0;
        put(f, coffin, x + shake, y, z).rotZ(shake);
        put(f, lid, x + shake, y + 0.34f + (knock ? Math.abs(sin(t * 1.5f)) * 0.35f : 0), z)
                .rotZ(shake + (knock ? sin(t * 1.5f) * 0.2f : 0));
        if (playing(t)) {
            if (phase == cycle - 30 || phase == cycle - 23) {
                f.sound("entity.zombie.attack_wooden_door", x, y, z, 4f, 0.8f);
                f.particle("CRIT", x, y + 0.6f, z, 10, 0.5f);
                if (phase == cycle - 30) f.notice("knock... knock...", 0xFF5050);
            }
            if (knock && t % 4 == 0) {
                f.sound("entity.warden.heartbeat", x, y, z, 3f, 1.4f);
                for (int i = 0; i < 24; i++) {
                    float a = TAU * i / 24;
                    f.dust(0xFF2020, x + sin(a) * 2.2f, 0.2f, z + cos(a) * 2.2f, 1, 0, 1.4f);
                }
            }
        }
        for (int i = 0; i < HANDS; i++) {
            float[] at = handAt[i];
            int when = handTick[i];
            if (at == null || buried || t < when - 6 || t > when + 14) {
                hide(f, hands[i]);
                continue;
            }
            float up = smooth((t - when + 4) / 5f) * (1 - smooth((t - when - 7) / 6f));
            put(f, hands[i], at[0], -2.2f * (1 - up), at[1]).rotY(i * 1.9f);
            if (t == when) {
                f.sound("block.gravel.break", at[0], 0, at[1], 3f, 0.6f);
                f.particle("LARGE_SMOKE", at[0], 0.3f, at[1], 10, 0.6f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        return carry.coach(me, "Pick up the box", "Carry it to the grave");
    }
}
