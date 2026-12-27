package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * You have come apart in the dream. The pieces of you lie about, your legs run from you, and the
 * dream's shears cross on you as you go. Whatever catches you shakes the last piece loose again.
 */
final class PullTogether extends Vigil {
    private static final String[] WHAT = {"torso", "head", "legs", "left arm", "right arm"};
    private static final float BACK = 14;
    // Where each piece sits once it is back on the body
    private static final float[][] SOCKET = {{0, 3.1f}, {0, 5.0f}, {0, 0.9f}, {-1.7f, 3.3f}, {1.7f, 3.3f}};

    private Bone[] pieces, halos;
    private Bone bladeA, bladeB;
    private int count, snip, snips;
    private float flee;
    private float[][] at;
    private boolean[] home;
    private final List<Integer> order = new ArrayList<>();
    private final Map<UUID, Integer> shaken = new HashMap<>();
    private float cutX, cutZ, cutYaw;
    private int cutTick = -100;

    @Override
    protected void make() {
        count = count("pieces");
        snip = timed(stage.option("snip-ticks"), 34);
        flee = stage.option("flee-speed") + (fear().worst() >= 3 ? 0.03f : 0);
        at = new float[count][];
        home = new boolean[count];
        float turn = roll(0, TAU);
        for (int i = 0; i < count; i++) at[i] = polar(turn + TAU * i / count, roll(5.5f, 8.5f));
        pieces = bones(5);
        box(pieces[0], "cyan_wool", 0, 0, 0, 2.0f, 2.2f, 1.1f);
        box(pieces[0], "blue_wool", 0, -1.0f, -0.02f, 2.05f, 0.3f, 1.15f);
        box(pieces[1], "stripped_birch_wood", 0, 0, 0, 1.5f, 1.5f, 1.5f);
        box(pieces[1], "black_concrete", -0.35f, 0.15f, -0.78f, 0.3f, 0.18f, 0.06f);
        box(pieces[1], "black_concrete", 0.35f, 0.15f, -0.78f, 0.3f, 0.18f, 0.06f);
        box(pieces[1], "red_concrete", 0, -0.4f, -0.78f, 0.6f, 0.14f, 0.06f);
        box(pieces[1], "brown_wool", 0, 0.75f, 0.05f, 1.6f, 0.3f, 1.6f);
        box(pieces[2], "blue_wool", -0.5f, 0, 0, 0.8f, 1.8f, 0.8f);
        box(pieces[2], "blue_wool", 0.5f, 0, 0, 0.8f, 1.8f, 0.8f);
        box(pieces[2], "gray_wool", -0.5f, -0.9f, -0.12f, 0.85f, 0.3f, 1.1f);
        box(pieces[2], "gray_wool", 0.5f, -0.9f, -0.12f, 0.85f, 0.3f, 1.1f);
        for (int i = 3; i < 5; i++) {
            box(pieces[i], "cyan_wool", 0, 0.3f, 0, 0.7f, 1.2f, 0.7f);
            box(pieces[i], "stripped_birch_wood", 0, -0.7f, 0, 0.65f, 0.9f, 0.65f);
        }
        halos = bones(count);
        for (Bone halo : halos) ring(halo, "yellow_stained_glass", 1.0f, 12, 0.14f, 0.05f, 0);
        bladeA = bone();
        bladeB = bone();
        for (Bone blade : new Bone[]{bladeA, bladeB}) {
            box(blade, "iron_block", 0, 0, 0, 0.3f, 0.9f, 8);
            box(blade, "polished_blackstone", 0, 0.5f, 0, 0.42f, 0.2f, 8);
            box(blade, "red_concrete", 0, -0.45f, 0, 0.32f, 0.08f, 8);
        }
    }

    @Override
    protected int window() {
        return count * 75 + 200;
    }

    @Override
    protected String task() {
        return "Pull yourself together";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private boolean needed(int i) {
        return !home[i];
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        move(t);
        for (int i = 0; i < count; i++) {
            if (!needed(i)) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(at[i][0], at[i][1]) <= 1.3f && actor.air < 1.3f) {
                    home[i] = true;
                    order.add(i);
                    f.sound("block.slime_block.place", at[i][0], 1, at[i][1], 3f, 0.7f);
                    f.particle("HEART", at[i][0], 1.4f, at[i][1], 6, 0.5f);
                    break;
                }
            }
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % snip == 0) {
            if (snips % 2 == 0) {
                Actor prey = victim(snips / 2);
                float[] aim = within(prey.pos.x + prey.velocity.x * 10, prey.pos.z + prey.velocity.z * 10, 11);
                cutX = aim[0];
                cutZ = aim[1];
                cutYaw = roll(0, PI);
                cutTick = t + lead();
                for (int side = -1; side <= 1; side += 2) {
                    float a = cutYaw + side * PI / 4;
                    threats.add(new Hit.Lane(cutX - sin(a) * 4, cutZ - cos(a) * 4, cutX + sin(a) * 4,
                            cutZ + cos(a) * 4, 0.9f, 0, 2.4f), t + lead(), 4);
                }
            } else {
                for (int k = 0; k < 30; k++) {
                    threats.addUnmarked(new Hit.Ring(0, 0, 0.5f + k * 0.42f, 0.5f, 0, ANKLE), t + lead() + k, 1);
                }
            }
            snips++;
        }
    }

    private void move(int t) {
        for (int i = 0; i < count; i++) {
            if (!needed(i)) continue;
            if (i == 2) {
                Actor near = stage.target;
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(at[i][0], at[i][1]) < near.distanceXZ(at[i][0], at[i][1])) near = actor;
                }
                float far = near.distanceXZ(at[i][0], at[i][1]);
                if (far > 5.5f || far < 0.01f) continue;
                float ax = (at[i][0] - near.pos.x) / far;
                float az = (at[i][1] - near.pos.z) / far;
                float[] next = within(at[i][0] + ax * flee, at[i][1] + az * flee, 10);
                if (Math.hypot(next[0] - at[i][0], next[1] - at[i][1]) < flee * 0.6f) {
                    // Against the wall: slide along it instead
                    next = within(at[i][0] + az * flee, at[i][1] - ax * flee, 10);
                }
                at[i] = next;
            } else if (i == 1) {
                at[i] = within(at[i][0] + sin(t * 0.025f) * 0.035f, at[i][1] + cos(t * 0.025f) * 0.035f, 10);
            }
        }
    }

    /** Whatever catches someone shakes the piece they found last loose again. */
    private void shake(int t, Frame f) {
        for (Actor actor : stage.actors) {
            if (t < shaken.getOrDefault(actor.id, 0)) continue;
            for (Hit hit : threats.at(t)) {
                if (!HitMath.touches(hit, null, actor, List.of())) continue;
                shaken.put(actor.id, t + 20);
                if (!order.isEmpty()) {
                    int lost = order.removeLast();
                    home[lost] = false;
                    at[lost] = polar(roll(0, TAU), roll(5, 9));
                    f.sound("entity.item.break", at[lost][0], 1, at[lost][1], 3f, 0.6f);
                    fear().frighten(f, actor);
                }
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return order.size() >= count;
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
        if (playing(t)) shake(t, f);
        float rise = smooth(t / 24f);
        for (int i = 0; i < 5; i++) {
            if (i >= count) {
                hide(f, pieces[i]);
                continue;
            }
            if (home[i] || succeeded()) {
                put(f, pieces[i], SOCKET[i][0], SOCKET[i][1] + (succeeded() ? sin(t * 0.2f) * 0.15f : 0), BACK)
                        .rotY(0);
                hide(f, halos[i]);
            } else {
                boolean runs = i == 2;
                float y = i == 2 ? 1.1f : i == 1 ? 0.75f : 0.8f;
                Frame.State piece = put(f, pieces[i], at[i][0], y - 3 * (1 - rise), at[i][1]);
                if (runs) piece.rotZ(sin(t * 0.8f) * 0.18f);
                else if (i == 1) piece.rotZ(t * 0.04);
                else piece.rotZ(1.2).rotY(i);
                put(f, halos[i], at[i][0], 0.08f, at[i][1]).rotY(t * 0.04);
                if (t % 9 == i) f.particle("END_ROD", at[i][0], 2.2f, at[i][1], 2, 0.3f);
            }
        }
        int since = t - cutTick;
        if (since < -lead() || since > 10 || succeeded()) {
            hide(f, bladeA, bladeB);
        } else {
            float height = since < -5 ? 4.2f : since < 0 ? 4.2f - 3.7f * (since + 5) / 5f : 0.6f;
            put(f, bladeA, cutX, height, cutZ).rotY(cutYaw - PI / 4);
            put(f, bladeB, cutX, height + 0.2f, cutZ).rotY(cutYaw + PI / 4);
            if (since == -lead() + 2) f.sound("item.trident.return", cutX, 4, cutZ, 2f, 1.6f);
            if (since == 0) {
                f.sound("entity.sheep.shear", cutX, 1, cutZ, 4f, 0.5f);
                f.particle("SWEEP_ATTACK", cutX, 1, cutZ, 12, 2f);
            }
        }
        if (playing(t)) {
            for (Hit hit : threats.at(t)) {
                if (hit instanceof Hit.Ring ring) {
                    int dots = Math.min(60, Math.round(ring.radius() * 7) + 6);
                    for (int i = 0; i < dots; i++) {
                        float a = TAU * i / dots;
                        f.dust(0x9030C0, sin(a) * ring.radius(), 0.25f, cos(a) * ring.radius(), 1, 0.05f, 1.4f);
                    }
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int best = -1;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            if (!needed(i)) continue;
            // The legs are run down last, when nothing else is left
            float far = me.distanceXZ(at[i][0], at[i][1]) + (i == 2 ? 100 : 0);
            if (far < nearest) {
                nearest = far;
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(at[best][0], at[best][1], "Grab your " + WHAT[best]);
    }
}
