package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Pip, a small golem who thinks it is a big one. A stomp with a wave after it (step out, then jump),
 * six rows of stones (stand in a gap), and a burrow: keep moving until Pip pops up, then get clear.
 */
class PipGolem extends Teacher {
    private static final float STOMP = 2.1f;
    private static final float SPOKE = 10f;

    private Bone garden, chalk, chunks, mound, popMark;
    private Bone[] pebbles, spikes;
    private Bone[] ring;

    @Override
    public String model() {
        return "mob_mini_golem_1";
    }

    @Override
    protected float baseScale() {
        return 3.5f;
    }

    @Override
    protected Act[] acts() {
        return new Act[]{
                new Act("melee", 33, 0.8f, 18, 52, 2.6f),
                new Act("summon", 21, 0.7f, 32, 50, 3.6f),
                new Act("idle", 2000, 1f, 74, 96, 4f)};
    }

    @Override
    protected void props() {
        garden = bone();
        for (Part part : Shapes.ring("mossy_cobblestone", ARENA + 0.3f, 48, 0.35f, 0.18f, 0.09f)) garden.add(part.ghost());
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6 + 0.3;
            float x = sin(a) * (ARENA + 1.6f);
            float z = cos(a) * (ARENA + 1.6f);
            garden.add(Props.box("stone", x, 0.6f, z, 1.5f, 1.2f, 1.3f).rotY(a));
            garden.add(Props.box("cobblestone", x, 1.5f, z, 1f, 0.7f, 1f).rotY(a + 0.6));
            garden.add(Props.box("moss_block", x, 1.95f, z, 0.8f, 0.2f, 0.8f).rotY(a));
            garden.add(Props.box(i % 2 == 0 ? "poppy" : "dandelion", x, 2.3f, z, 0.6f, 0.6f, 0.6f));
        }
        chalk = effect();
        for (Part part : Shapes.ring("red_concrete", STOMP, 22, 0.2f, 0.08f, 0.06f)) chalk.add(part.ghost());
        chunks = effect();
        for (int i = 0; i < 12; i++) {
            double a = i * 2.4;
            float r = 0.3f + i % 4 * 0.45f;
            chunks.add(Props.box(i % 2 == 0 ? "cobblestone" : "andesite", cos(a) * r, 0.3f, sin(a) * r, 0.5f, 0.55f,
                    0.45f).rotY(a));
        }
        pebbles = new Bone[Math.round(stage.option("rows"))];
        spikes = new Bone[pebbles.length];
        for (int i = 0; i < pebbles.length; i++) {
            pebbles[i] = effect();
            spikes[i] = effect();
            for (int k = 0; k < 8; k++) {
                float z = 1.2f + k * (SPOKE - 1.2f) / 8;
                pebbles[i].add(Props.box("gravel", 0, 0.1f, z, 0.3f, 0.2f, 0.3f).rotY(k));
                spikes[i].add(Props.box("stone", 0, 0.45f, z, 0.75f, 0.9f, 0.75f).rotY(k));
                spikes[i].add(Props.box("cobblestone", 0, 1.15f, z, 0.45f, 0.7f, 0.45f).rotY(k + 0.7));
                spikes[i].add(Props.box("andesite", 0, 1.7f, z, 0.2f, 0.5f, 0.2f));
            }
        }
        mound = effect();
        for (int i = 0; i < 10; i++) {
            double a = i * 2.4;
            float r = 0.15f + i % 3 * 0.4f;
            mound.add(Props.box(i % 2 == 0 ? "coarse_dirt" : "rooted_dirt", cos(a) * r, 0.2f + (2 - i % 3) * 0.18f,
                    sin(a) * r, 0.65f, 0.45f, 0.65f).rotY(a));
        }
        popMark = effect();
        for (Part part : Shapes.ring("orange_concrete", STOMP + 0.2f, 22, 0.24f, 0.09f, 0.07f)) popMark.add(part.ghost());
        ring = wave("cobblestone", "stone", 36);
    }

    @Override
    protected void scenery(int t, Frame f) {
        f.bone(garden).at(0, -4 * (1 - smooth(t / 20f)), 0);
    }

    private float radius(Turn turn, int t) {
        return 2.4f + (t - turn.strike() - 9) * 0.3f;
    }

    /** When, in a burrow, Pip chooses where to come up. */
    private int choice(Turn turn) {
        return Math.max(20, turn.hit - beat(26, 22));
    }

    @Override
    protected List<Hit> blow(Turn turn, int t) {
        int into = t - turn.go();
        int after = t - turn.strike();
        if (turn.kind == 0) {
            if (after >= 0 && after < 3) return List.of(new Hit.Circle(turn.aim.x, turn.aim.z, STOMP, 0, 2.4f));
            if (after >= 9 && radius(turn, t) <= 9) {
                return List.of(new Hit.Ring(turn.aim.x, turn.aim.z, radius(turn, t), 0.45f, 0, 0.5f));
            }
        } else if (turn.kind == 1 && after >= 0 && after < 4) {
            Hit[] spokes = new Hit[pebbles.length];
            for (int i = 0; i < spokes.length; i++) {
                float a = turn.yaw + (float) (Math.PI * 2 / spokes.length * i);
                spokes[i] = new Hit.Lane(turn.stand.x + sin(a), turn.stand.z + cos(a), turn.stand.x + sin(a) * SPOKE,
                        turn.stand.z + cos(a) * SPOKE, 0.9f, 0, 2);
            }
            return List.of(spokes);
        } else if (turn.kind == 2) {
            if (into >= 14 && into < choice(turn) - 2) return List.of(new Hit.Idle(0, 0, ARENA + 1));
            if (turn.done && after >= 0 && after < 3) {
                return List.of(new Hit.Circle(turn.other.x, turn.other.z, STOMP + 0.2f, 0, 2.4f));
            }
        }
        return List.of();
    }

    @Override
    protected void perform(Turn turn, int into, Frame f) {
        int after = into - turn.hit;
        float x = turn.stand.x;
        float z = turn.stand.z;
        int t = turn.go() + into;
        if (turn.kind == 0) {
            float ax = turn.aim.x;
            float az = turn.aim.z;
            if (after < 3) put(f, chalk).at(ax, 0, az);
            if (into == 0) f.sound("entity.iron_golem.attack", x, 1, z, 3f, 1.6f);
            if (after >= 0 && after < 10) put(f, chunks).at(ax, after < 5 ? 0 : -(after - 5) * 0.15f, az);
            if (after == 0) {
                f.sound("entity.iron_golem.hurt", ax, 0, az, 2f, 1.5f);
                f.sound("block.stone.break", ax, 0, az, 3f, 0.6f);
                f.particle("CLOUD", ax, 0.3f, az, 20, 1.2f);
            }
            if (after == 5) f.notice("And the wave: jump!", 0xFFD040);
            if (after >= 9 && radius(turn, t) <= 9) ringOf(f, ring, ax, 0.2f, az, radius(turn, t), 0.45f, 0.4f);
        } else if (turn.kind == 1) {
            if (into == 0) {
                f.sound("entity.evoker.prepare_summon", x, 1, z, 3f, 1.5f);
                f.notice("Stand between the rows of stones!", 0xFFD040);
            }
            for (int i = 0; i < pebbles.length; i++) {
                float a = turn.yaw + (float) (Math.PI * 2 / pebbles.length * i);
                if (after < 0) put(f, pebbles[i]).at(x, -0.2f * (1 - smooth(into / 10f)), z).rotY(a);
                if (after >= 0 && after < 14) {
                    float up = smooth(after / 3f) - smooth((after - 8) / 6f);
                    put(f, spikes[i]).at(x, -2f * (1 - up), z).rotY(a);
                }
            }
            if (after == 0) {
                f.sound("block.pointed_dripstone.land", x, 0, z, 4f, 0.6f);
                f.sound("block.stone.place", x, 0, z, 3f, 0.5f);
            }
        } else {
            int choice = choice(turn);
            if (into == choice) {
                Vector3f aim = ahead(stage.target, turn.hit - choice, Fence.circle(0, 0, ARENA - 0.5f));
                turn.other.set(aim.x, 0, aim.z);
                turn.done = true;
                replan();
                f.sound("block.note_block.pling", aim.x, 1, aim.z, 3f, 0.8f);
            }
            if (into == 0) {
                f.sound("block.gravel.break", x, 0, z, 3f, 0.6f);
                f.notice("Pip's digging: keep moving!", 0xFFD040);
            }
            float deep = 3 * scale / 3.5f;
            if (into < choice) {
                // Sinks, then the mound wanders after the player
                pos.y = -deep * smooth(into / 12f);
                float u = smooth((into - 12) / (float) Math.max(1, choice - 12));
                float mx = lerp(x, stage.target.pos.x, u);
                float mz = lerp(z, stage.target.pos.z, u);
                put(f, mound).at(mx, 0, mz).scale(smooth(into / 12f));
                if (into % 4 == 0) {
                    f.particle("CAMPFIRE_COSY_SMOKE", mx, 0.3f, mz, 2, 0.4f);
                    f.sound("block.rooted_dirt.break", mx, 0, mz, 2f, 0.7f);
                }
            } else {
                int rise = turn.hit - 8;
                pos.set(turn.other.x, -deep * (1 - smooth((into - rise) / 8f)), turn.other.z);
                if (into == rise) play("summon", t, 1f);
                if (into == turn.hit + 16) play("idle", t, 1);
                if (after < 0) {
                    put(f, mound).at(turn.other.x, 0, turn.other.z).scale(1 + sin(into * 1.4) * 0.1f);
                    put(f, popMark).at(turn.other.x, 0, turn.other.z);
                }
                if (after >= 0 && after < 10) put(f, chunks).at(turn.other.x, 0, turn.other.z);
                if (after == 0) {
                    f.sound("entity.generic.explode", turn.other.x, 0, turn.other.z, 2f, 1.6f);
                    f.particle("POOF", turn.other.x, 0.5f, turn.other.z, 30, 1.2f);
                }
            }
        }
    }
}
