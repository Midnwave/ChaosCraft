package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import org.joml.Vector3f;

/**
 * A glitter cannon hops round a giant toy block. Keep the block between you and the barrel. It likes to
 * hop again at the last moment.
 */
final class GlitterCannon extends Reflex {
    private static final float CRATE_Z = 3, ORBIT = 6;

    private Bone crate, cannon;
    private int shots, aimTicks, late, slot;
    private float side;
    private float[] angle, hop;

    @Override
    protected float yard() {
        return sized(6.5f);
    }

    @Override
    protected void make() {
        shots = Math.round(stage.option("shots"));
        late = Math.max(17, beat(18));
        aimTicks = Math.max(late + 10, beat(stage.option("aim-ticks")));
        side = stage.option("crate") * Math.min(1.3f, size);
        slot = aimTicks + 14;
        end = stage.warn() + shots * slot + 6;
        angle = new float[shots];
        hop = new float[shots];
        float a = (float) Math.PI;
        for (int k = 0; k < shots; k++) {
            if (k > 0) {
                a += (stage.random.nextBoolean() ? 1 : -1) * (1.6f + stage.random.nextFloat() * 1.3f);
                if (k > 1 && stage.random.nextFloat() < 0.5f) {
                    hop[k] = (stage.random.nextBoolean() ? 1 : -1) * (1.0f + stage.random.nextFloat() * 0.55f);
                }
            }
            angle[k] = a;
            a += hop[k];
        }

        crate = bone();
        float tall = 2.4f;
        FluffyShapes.add(crate, "stripped_birch_log", 0, tall / 2, 0, side, tall, side);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(crate, "red_concrete", s * (side / 2 + 0.02f), tall / 2, 0, 0.06f, tall * 0.55f, side * 0.55f);
            FluffyShapes.add(crate, "blue_concrete", 0, tall / 2, s * (side / 2 + 0.02f), side * 0.55f, tall * 0.55f, 0.06f);
            FluffyShapes.add(crate, "yellow_concrete", 0, tall / 2, s * (side / 2 + 0.05f), side * 0.16f, tall * 0.4f, 0.06f);
        }
        FluffyShapes.add(crate, "lime_concrete", 0, tall + 0.08f, 0, side * 0.6f, 0.16f, side * 0.6f);

        cannon = bone();
        FluffyShapes.add(cannon, "pink_concrete", 0, 1.2f, 0.1f, 0.9f, 0.9f, 2.0f);
        FluffyShapes.add(cannon, "gold_block", 0, 1.2f, 1.2f, 1.15f, 1.15f, 0.3f);
        FluffyShapes.add(cannon, "black_concrete", 0, 1.2f, 1.37f, 0.6f, 0.6f, 0.06f);
        FluffyShapes.add(cannon, "gold_block", 0, 1.2f, -0.95f, 1.05f, 1.05f, 0.22f);
        for (int s = -1; s <= 1; s += 2) {
            cannon.add(Shapes.beam("spruce_planks", new Vector3f(s * 0.62f, 0.55f, -0.45f),
                    new Vector3f(s * 0.62f, 0.55f, 0.45f), 0.9f).ghost());
            FluffyShapes.add(cannon, "iron_block", s * 0.8f, 0.55f, 0, 0.16f, 0.3f, 0.3f);
        }
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == crate;
    }

    private int bang(int k) {
        return stage.warn() + k * slot + aimTicks;
    }

    private float[] muzzle(float a) {
        return new float[]{sin(a) * ORBIT, CRATE_Z + cos(a) * ORBIT};
    }

    /** Where the cannon stands for shot k at tick t, as an angle round the block. */
    private float stance(int k, int t) {
        float since = t - (bang(k) - late);
        return angle[k] + hop[k] * smooth(since / 5f);
    }

    private void fire(int k) {
        float a = angle[k] + hop[k];
        float[] eye = muzzle(a);
        float in = ORBIT - 1.4f;
        plan(bang(k), bang(k) + 3,
                new Hit.Gaze(new Vector3f(sin(a) * in, 1.2f, CRATE_Z + cos(a) * in), 0, 0, yard() + 2));
        // The block itself takes the blast: no hiding inside it
        plan(bang(k), bang(k) + 3, new Hit.Circle(0, CRATE_Z, side / 2 - 0.15f, 0, 3));
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Glitter cannon! Keep the toy block between you and it", 0xFF9BCB);
        f.bone(crate).at(0, -3 * (1 - smooth(t / 12f)), CRATE_Z);
        int k = t < stage.warn() ? 0 : Math.min(shots - 1, (t - stage.warn()) / slot);
        int d = t - stage.warn() - k * slot;
        if (t == bang(k) - late) fire(k);
        float a = t < stage.warn() ? angle[0] : stance(k, t);
        float y = -3 * (1 - smooth((t - 6f) / 12f));
        if (k > 0 && d < 9) {
            float p = smooth(d / 9f);
            a = lerp(angle[k - 1] + hop[k - 1], angle[k], p);
            y = sin(Math.PI * p) * 2;
        }
        int since = t - bang(k);
        boolean hopping = hop[k] != 0 && since >= -late && since < -late + 5;
        if (hopping) y = sin(Math.PI * (since + late) / 5f) * 1.6f;
        float[] at = muzzle(a);
        float yaw = a + (float) Math.PI;
        float kick = since >= 0 && since < 6 ? (6 - since) * 0.14f : 0;
        float[] body = turned(at[0], at[1], yaw, 0, -kick);
        f.bone(cannon).at(body[0], y, body[1]).rotY(yaw);
        float[] tip = turned(at[0], at[1], yaw, 0, 1.45f);

        if (t >= stage.warn() && d == 9) f.sound("block.note_block.bass", at[0], 1, at[1], 4f, 0.6f);
        if (hopping && since == -late) {
            f.sound("entity.slime.jump", at[0], 1, at[1], 4f, 1.4f);
            f.notice("It moved!", 0xFF5050);
        }
        if (t >= stage.warn() && d >= 9 && since < 0) {
            // A dotted line of sight up to the block
            if (t % 3 == 0) {
                for (float u = 1.6f; u < ORBIT - side / 2; u += 0.6f) {
                    float[] p = turned(at[0], at[1], yaw, 0, u);
                    f.dust(since > -12 ? 0xFF2040 : 0xFFB0E0, p[0], 1.2f, p[1], 1, 0, 1.0f);
                }
            }
            if (since > -late && since % 4 == 0) f.sound("block.note_block.hat", at[0], 1, at[1], 4f, 1.9f + since / 40f);
            if (since > -10) f.particle("END_ROD", tip[0], 1.2f, tip[1], 3, 0.2f);
        }
        if (since == 0) {
            f.sound("entity.firework_rocket.blast", at[0], 1, at[1], 4f, 0.8f);
            f.sound("block.amethyst_block.chime", at[0], 1, at[1], 4f, 1.8f);
            f.particle("FLASH", tip[0], 1.2f, tip[1], 1, 0);
            for (int i = -3; i <= 3; i++) {
                float b = yaw + i * 0.24f;
                for (float r = 2; r < 11; r += 2.4f) {
                    float x = at[0] + sin(b) * r, z = at[1] + cos(b) * r;
                    // Nothing gets through the block
                    if (Math.abs(i) <= 1 && r > ORBIT - side / 2) continue;
                    FluffyShapes.confetti(f, x, 1.2f, z, 0.6f, 1);
                    if (i % 2 == 0) f.particle("END_ROD", x, 1.2f, z, 3, 0.6f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = Math.floorDiv(t - stage.warn(), slot);
        if (t < stage.warn() - 14) return Coach.NONE;
        k = Math.max(0, k);
        if (k >= shots) return Coach.NONE;
        if (t > bang(k) + 3 && k + 1 < shots) k++;
        float a = t >= bang(k) - late ? angle[k] + hop[k] : angle[k];
        float far = side / 2 + 1.0f;
        float[] to = inside(-sin(a) * far, CRATE_Z - cos(a) * far, 0.1f);
        float dx = me.pos.x, dz = me.pos.z - CRATE_Z;
        float dist = (float) Math.hypot(dx, dz);
        // Round the block rather than through it
        float mine = heading(dx, dz), want = heading(to[0], to[1] - CRATE_Z);
        float turn = wrap(want - mine);
        if (dist > 0.2f && Math.abs(turn) > 0.7f) {
            float next = mine + Math.signum(turn) * 0.7f;
            to = inside(sin(next) * (far + 0.3f), CRATE_Z + cos(next) * (far + 0.3f), 0.1f);
        }
        return Coach.run(to[0], to[1], "Behind the block");
    }
}
