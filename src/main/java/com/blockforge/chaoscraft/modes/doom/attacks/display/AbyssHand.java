package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A giant's hand reaches out of the lava. It slaps flat (stand between the fingers), rakes its edge
 * across the floor (jump) and snatches with its whole fist (get out from under).
 */
public class AbyssHand extends DoomShow {
    private static final int LOCK = 30;

    private Bone hand, edge;
    private Bone[] claws;
    private float[][] at;
    private boolean[] known;
    private float turned;

    @Override
    protected void build() {
        int grabs = Math.round(stage.option("grabs"));
        at = new float[grabs][];
        known = new boolean[grabs];
        turned = stage.random.nextFloat() * TAU;
        float gap = gap();
        hand = bone();
        hand.add(block("polished_blackstone", 0, -0.4f, -1.5f, 2.6f, 1.6f, 5));
        hand.add(block("magma_block", 0, -0.35f, -2.8f, 2.8f, 0.4f, 0.6f));
        hand.add(block("blackstone", 0, 0, 2.5f, gap * 4 + 1, 0.9f, 3));
        for (int i = -2; i <= 2; i++) {
            float x = i * gap;
            hand.add(block("blackstone", x, 0, 5.6f, 1.05f, 0.85f, 3.4f));
            hand.add(block("magma_block", x, 0, 7.45f, 0.75f, 0.6f, 0.4f));
            hand.add(block("blackstone", x, 0, 9.3f, 0.95f, 0.75f, 3.4f));
            hand.add(block("magma_block", x, 0, 11.15f, 0.65f, 0.5f, 0.4f));
            hand.add(block("blackstone", x, 0, 12.8f, 0.85f, 0.65f, 3));
            hand.add(block("polished_basalt[axis=z]", x, 0.15f, 14.7f, 0.4f, 0.3f, 1.3f).rotX(0.25));
            hand.add(block("magma_block", x, 0.46f, 5.6f, 0.25f, 0.1f, 3.2f));
        }
        edge = bone();
        for (int i = -5; i <= 5; i++) {
            edge.add(block("blackstone", i * 1.3f, 0.3f + (i % 2 == 0 ? 0.06f : 0), 0, 1.35f, 0.55f, 0.7f));
            if (i % 2 == 0) edge.add(block("magma_block", i * 1.3f, 0.45f, 0, 0.5f, 0.35f, 0.9f));
        }
        claws = new Bone[5];
        for (int i = 0; i < 5; i++) {
            claws[i] = bone();
            claws[i].add(block("blackstone", 0, 1.3f, 0, 1, 2.8f, 1));
            claws[i].add(block("magma_block", 0, 2.8f, 0, 0.8f, 0.35f, 0.8f));
            claws[i].add(block("blackstone", 0, 3.6f, -0.45f, 0.85f, 1.8f, 0.85f).rotX(-0.55));
            claws[i].add(block("polished_basalt", 0, 4.6f, -1.25f, 0.4f, 1.2f, 0.4f).rotX(-1.15));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    /** Ticks after its strike before the raking edge has left the far side. */
    private int raking() {
        return (int) Math.ceil(14 / sweepSpeed()) - 6;
    }

    /** How long grab i goes on after it strikes. */
    private int tail(int i) {
        return i % 3 == 1 ? Math.max(36, raking() + 8) : 36;
    }

    private int strike(int i) {
        int at = stage.warn() + LOCK + 4;
        for (int k = 0; k < i; k++) at += Math.max(ticks(62), tail(k) + 8);
        return at;
    }

    @Override
    public int duration() {
        return strike(at.length - 1) + tail(at.length - 1);
    }

    private float gap() {
        return stage.option("finger-gap");
    }

    private float fingerWidth() {
        return Math.min(1.1f * stage.size(), gap() - 1.2f);
    }

    private float clench() {
        return Math.min(4.2f, stage.option("clench-radius") * stage.size());
    }

    private float sweepSpeed() {
        return stage.option("sweep-speed") * stage.speed();
    }

    /** Way the fingers point for grab i. */
    private float heading(int i) {
        return turned + i * 2.3f;
    }

    /** How far the edge has raked past the locked spot. */
    private float raked(int i, int t) {
        return -7 + (t - (strike(i) - 6)) * sweepSpeed();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < at.length; i++) {
            if (!known[i]) continue;
            float h = heading(i), s = sin(h), c = cos(h);
            float x = at[i][0], z = at[i][1];
            boolean down = t >= strike(i) && t < strike(i) + 4;
            if (i % 3 == 0 && down) {
                for (int finger = -2; finger <= 2; finger++) {
                    float ox = c * finger * gap(), oz = -s * finger * gap();
                    hits.add(new Hit.Lane(x + ox - s * 5, z + oz - c * 5, x + ox + s * 7, z + oz + c * 7,
                            fingerWidth(), 0, 3));
                }
            } else if (i % 3 == 1) {
                float along = raked(i, t);
                if (t >= strike(i) - 6 && along <= 7) {
                    float mx = x + s * along, mz = z + c * along;
                    hits.add(new Hit.Lane(mx + c * 7, mz - s * 7, mx - c * 7, mz + s * 7, 0.5f, 0, 0.6f));
                }
            } else if (i % 3 == 2 && down) {
                hits.add(new Hit.Circle(x, z, clench(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State flat = f.bone(hand).hide();
        Frame.State rake = f.bone(edge).hide();
        for (Bone claw : claws) f.bone(claw).hide();
        for (int i = 0; i < at.length; i++) {
            if (t == strike(i) - LOCK) {
                at[i] = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 7);
                known[i] = true;
                replan();
                f.sound("entity.warden.emerge", at[i][0], 1, at[i][1], 2f, 0.8f);
            }
            int since = t - strike(i);
            int gone = i % 3 == 1 ? Math.max(24, raking()) : 24;
            if (!known[i] || since < -LOCK || since > gone) continue;
            float h = heading(i), s = sin(h), c = cos(h);
            float x = at[i][0], z = at[i][1];
            float up = smooth((since + LOCK) / 16f);
            float sink = smooth((since - gone + 14) / 14f) * 6;
            if (i % 3 == 0) {
                float raised = since < -8 ? 1 : clamp01(-since / 8f);
                flat.visible = true;
                flat.at(x - s * 8, -6 * (1 - up) + raised * 3 + 0.45f - sink, z - c * 8).rotY(h).rotX(-raised * 0.9f);
                if (since < 0 && t % 4 == 0) {
                    for (int finger = -2; finger <= 2; finger++) {
                        for (float d = -4; d <= 6; d += 2) {
                            f.dust(0xFF4411, x + c * finger * gap() + s * d, 0.15f, z - s * finger * gap() + c * d, 1,
                                    0.1f, 1.2f);
                        }
                    }
                }
                if (since == 0) boom(f, x, z, "item.mace.smash_ground_heavy");
            } else if (i % 3 == 1) {
                float along = Math.max(-7, Math.min(7, raked(i, t)));
                rake.visible = true;
                rake.at(x + s * along, -4 * (1 - up) - sink, z + c * along).rotY(h);
                if (t % 2 == 0 && raked(i, t) <= 7 && since >= -6) {
                    f.particle("LAVA", x + s * along, 0.3f, z + c * along, 4, 2f);
                    f.particle("LARGE_SMOKE", x + s * along, 0.3f, z + c * along, 6, 2.5f);
                }
                if (since == -6) f.sound("block.grindstone.use", x, 1, z, 3f, 0.5f);
            } else {
                float closed = clamp01((since + 6) / 8f);
                for (int k = 0; k < 5; k++) {
                    double a = TAU * k / 5 + h;
                    float r = lerp(clench() + 0.6f, clench() * 0.35f, closed);
                    Frame.State claw = f.bone(claws[k]);
                    claw.visible = true;
                    claw.at(x + sin(a) * r, -5 * (1 - up) - sink, z + cos(a) * r).rotY(a)
                            .rotX(since < -6 ? 0.25 : -0.35 * closed);
                }
                if (since < 0 && t % 4 == 0) halo(f, 0xFF4411, x, z, clench(), 0.15f, Math.round(clench() * 7));
                if (since == 0) boom(f, x, z, "entity.ravager.stunned");
            }
        }
        if (t % 20 == 0) f.particle("LAVA", sin(turned) * 9, 0.3f, cos(turned) * 9, 8, 1.5f);
    }

    private void boom(Frame f, float x, float z, String sound) {
        f.sound(sound, x, 1, z, 3f, 0.6f);
        f.sound("entity.generic.explode", x, 1, z, 2f, 0.7f);
        f.particle("EXPLOSION", x, 0.4f, z, 6, 2.2f);
        f.particle("LAVA", x, 0.3f, z, 30, 2.5f);
    }
}
