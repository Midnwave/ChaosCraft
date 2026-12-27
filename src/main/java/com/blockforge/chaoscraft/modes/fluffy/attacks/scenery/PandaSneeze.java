package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

import java.util.ArrayList;
import java.util.List;

/**
 * A grove where everything makes the big panda sneeze. Each player carries a ring of itchy dust: by the
 * time the sneeze comes it must touch no flower, and no other player's ring.
 */
final class PandaSneeze extends DodgeScript {
    private static final float YARD = 12;
    private static final int POOL = 14;

    private Bone grove, head;
    private Bone[] flowers;
    private final List<float[]> blooms = new ArrayList<>();
    private float[][] slots;
    private int rounds, length;
    private float reach;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        rounds = Math.round(stage.option("rounds"));
        length = Math.max(44, Math.round(stage.option("round-ticks") / stage.speed()));
        reach = stage.option("mark-radius") * (0.8f + 0.2f * stage.size());

        grove = bone();
        for (int i = 0; i < 22; i++) {
            double a = Math.PI * 2 * i / 22 + 0.14;
            float x = sin(a) * (YARD + 1.2f), z = cos(a) * (YARD + 1.2f);
            if (z > YARD - 2 && Math.abs(x) < 5) continue;
            float tall = 3 + (i * 7 % 5) * 0.6f;
            FluffyShapes.add(grove, "bamboo_block", x, tall / 2, z, 0.3f, tall, 0.3f);
            FluffyShapes.add(grove, "lime_wool", x + 0.4f, tall - 0.2f, z, 0.8f, 0.12f, 0.3f);
            FluffyShapes.add(grove, "green_wool", x - 0.35f, tall - 0.9f, z, 0.7f, 0.12f, 0.3f);
        }
        head = bone();
        FluffyShapes.ball(head, "white_wool", 0, 0, 0, 2.6f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(head, "black_wool", side * 2.0f, 2.1f, 0, 0.9f);
            FluffyShapes.ball(head, "black_wool", side * 0.95f, 0.45f, -2.2f, 0.72f);
            FluffyShapes.add(head, "white_concrete", side * 0.85f, 0.6f, -2.98f, 0.32f, 0.32f, 0.14f);
            FluffyShapes.add(head, "black_concrete", side * 0.85f, 0.55f, -3.07f, 0.16f, 0.18f, 0.08f);
        }
        FluffyShapes.ball(head, "white_concrete", 0, -0.8f, -2.25f, 0.85f);
        FluffyShapes.add(head, "black_concrete", 0, -0.5f, -3.12f, 0.6f, 0.42f, 0.24f);
        FluffyShapes.add(head, "pink_concrete", 0, -1.3f, -2.95f, 0.5f, 0.26f, 0.16f);

        String[] petals = {"pink_wool", "yellow_wool", "magenta_wool", "orange_wool", "white_wool"};
        flowers = new Bone[POOL];
        for (int i = 0; i < POOL; i++) {
            Bone b = bone();
            flowers[i] = b;
            FluffyShapes.add(b, "lime_concrete", 0, 0.35f, 0, 0.12f, 0.7f, 0.12f);
            for (int p = 0; p < 5; p++) {
                double a = Math.PI * 2 * p / 5;
                b.add(FluffyShapes.box(petals[i % petals.length], sin(a) * 0.32f, 0.75f, cos(a) * 0.32f,
                        0.36f, 0.1f, 0.42f).rotY(a));
            }
            FluffyShapes.ball(b, "gold_block", 0, 0.82f, 0, 0.16f);
        }
    }

    @Override
    public int duration() {
        return stage.warn() + rounds * length + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** The tick the sneeze of a round comes. */
    private int sneeze(int round) {
        return stage.warn() + (round + 1) * length - 1;
    }

    /** Picks a safe spot for each player first, then plants the flowers round them. */
    private void plant() {
        int players = stage.actors.size();
        slots = new float[players][];
        for (int i = 0; i < players; i++) {
            Actor actor = stage.actors.get(i);
            float[] best = {0, 0};
            float worst = Float.MAX_VALUE;
            for (int tries = 0; tries < 200 && worst > 0; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float far = reach + 1.8f + stage.random.nextFloat();
                float x = actor.pos.x + sin(a) * far, z = actor.pos.z + cos(a) * far;
                float wrong = Math.max(0, (float) Math.hypot(x, z) - (YARD - 1));
                for (int j = 0; j < i; j++) {
                    wrong += Math.max(0, 2 * reach + 0.7f - (float) Math.hypot(x - slots[j][0], z - slots[j][1]));
                }
                if (wrong < worst) {
                    worst = wrong;
                    best = new float[]{x, z};
                }
            }
            slots[i] = best;
        }

        blooms.clear();
        for (Actor actor : stage.actors) {
            // One right by everyone, so standing still is always a sneeze
            for (int tries = 0; tries < 60; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float far = stage.random.nextFloat() * (tries < 40 ? 0.9f : reach - 0.3f);
                float x = actor.pos.x + sin(a) * far, z = actor.pos.z + cos(a) * far;
                if (clearOfSlots(x, z)) {
                    blooms.add(new float[]{x, z});
                    break;
                }
            }
        }
        int wanted = blooms.size() + Math.round(stage.option("flowers"));
        for (int tries = 0; tries < 400 && blooms.size() < Math.min(POOL, wanted); tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float far = (float) Math.sqrt(stage.random.nextDouble()) * (YARD - 1);
            float x = sin(a) * far, z = cos(a) * far;
            if (!clearOfSlots(x, z)) continue;
            boolean crowded = false;
            for (float[] other : blooms) crowded |= Math.hypot(x - other[0], z - other[1]) < 2.2f;
            if (!crowded) blooms.add(new float[]{x, z});
        }
    }

    private boolean clearOfSlots(float x, float z) {
        for (float[] slot : slots) {
            if (Math.hypot(x - slot[0], z - slot[1]) < reach + 0.35f) return false;
        }
        return true;
    }

    private boolean itchy(Actor actor) {
        for (float[] bloom : blooms) {
            if (actor.distanceXZ(bloom[0], bloom[1]) <= reach) return true;
        }
        for (Actor other : stage.actors) {
            if (other != actor && actor.distanceXZ(other.pos.x, other.pos.z) < 2 * reach) return true;
        }
        return false;
    }

    @Override
    protected void frame(int t, Frame f) {
        int since = t - stage.warn();
        if (t == 1 || since > 0 && since % length == 0 && since / length < rounds) {
            plant();
            f.sound("block.grass.place", 0, 1, 0, 3f, 1.3f);
            f.notice("Keep your dust ring off the flowers!", 0xFFD84A);
        }
        int round = Math.max(0, Math.min(rounds - 1, Math.floorDiv(since, length)));
        int left = sneeze(round) - t;

        float rise = smooth(t / 20f);
        // Head back for the "ah... ah...", then forward
        float back = left >= 0 && left < 22 ? smooth((22 - left) / 16f) : 0;
        float lunge = left < 0 && left > -10 ? 1 : since > 0 && since % length < 8 && round > 0 ? 1 - (since % length) / 8f : 0;
        f.bone(head).at(0, 3.2f - 8 * (1 - rise) + back * 0.8f - lunge * 1.2f, YARD + 3.2f + back * 0.6f - lunge * 2)
                .rotX(back * 0.5 - lunge * 0.55);
        f.bone(grove).at(0, -5 * (1 - rise), 0);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            f.prop("panda" + i, "mob:panda", sin(a) * (YARD + 0.4f), 0, cos(a) * (YARD + 0.4f), (float) (a + Math.PI),
                    1.1f);
        }

        for (int i = 0; i < POOL; i++) {
            if (i >= blooms.size()) {
                f.bone(flowers[i]).hide();
                continue;
            }
            float grow = since < 0 ? smooth((t - 1) / 12f) : smooth((since % length) / 8f);
            if (since > 0 && since / length >= rounds) grow = 1;
            float[] at = blooms.get(i);
            f.bone(flowers[i]).at(at[0], 0, at[1]).rotY(i + sin(t * 0.1 + i) * 0.2f).scale(0.2f + 0.8f * grow);
            if (t % 6 == i % 6) f.particle("WAX_ON", at[0], 1, at[1], 1, 0.3f);
            if (t % 4 == 0 && since < rounds * length) {
                f.warn(new Hit.Circle(at[0], at[1], Math.max(0.3f, reach - 0.3f), -1, 3), 0xFF7AB8);
            }
        }

        if (since < rounds * length && t % 2 == 0) {
            for (Actor actor : stage.actors) {
                int colour = itchy(actor) ? 0xFF3040 : 0x6CFF6C;
                for (int i = 0; i < 18; i++) {
                    double a = Math.PI * 2 * i / 18 + t * 0.05;
                    f.dust(colour, actor.pos.x + sin(a) * reach, 0.15f, actor.pos.z + cos(a) * reach, 1, 0, 1.2f);
                }
            }
        }
        if (left == 22) f.sound("entity.panda.pre_sneeze", 0, 4, YARD, 4f, 0.6f);
        if (left >= 0 && left <= 40 && left % 8 == 0) f.sound("block.note_block.hat", 0, 1, 0, 3f, 2f - left / 40f);

        if (since >= 0 && since < rounds * length && t == sneeze(round)) {
            f.sound("entity.panda.sneeze", 0, 4, YARD, 4f, 0.5f);
            f.particle("SNEEZE", 0, 2, YARD - 1, 40, 2.5f);
            f.particle("GUST", 0, 2, YARD - 2, 8, 3f);
            for (float[] bloom : blooms) {
                f.hit(new Hit.Circle(bloom[0], bloom[1], Math.max(0.3f, reach - 0.3f), -1, 3));
                f.particle("POOF", bloom[0], 0.8f, bloom[1], 10, 0.5f);
            }
            for (Actor actor : stage.actors) {
                for (Actor other : stage.actors) {
                    if (other == actor || actor.distanceXZ(other.pos.x, other.pos.z) >= 2 * reach) continue;
                    f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.1f, -1, 3));
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (slots == null) return Coach.NONE;
        int index = Math.max(0, stage.actors.indexOf(me));
        if (index >= slots.length) return Coach.NONE;
        return Coach.run(slots[index][0], slots[index][1], "Find a clear patch!");
    }
}
