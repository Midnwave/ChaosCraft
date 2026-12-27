package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

/**
 * A ring of identical toy mice scurries about, but only one is alive: every fake has a key turning in
 * its back. Punch the real one. A fake goes off in your face. All the while a cat's paw hunts you.
 */
final class ClockworkMice extends FluffyJob {
    private static final float MID = 8;

    private Bone[] mice, keys;
    private Bone paw;
    private int count, rounds, found, real, shuffledAt = -40, every, next, wrongAt = -40;
    private float turn, pawX, pawZ, pawSize;
    private int pawAt = -100;
    private String struck;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("mice"));
        rounds = Math.round(stage.option("rounds"));
        every = beat(stage.option("paw-every"));
        next = stage.warn() - beat(30) + 6;
        turn = stage.random.nextFloat() * 6.28f;
        real = stage.random.nextInt(count);
        mice = new Bone[count];
        keys = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone m = mice[i] = bone();
            FluffyShapes.ball(m, "light_gray_wool", 0, 0.55f, -0.15f, 0.6f);
            FluffyShapes.ball(m, "light_gray_wool", 0, 0.5f, 0.45f, 0.4f);
            FluffyShapes.add(m, "pink_concrete", 0, 0.42f, 0.95f, 0.18f, 0.16f, 0.16f);
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.ball(m, "pink_wool", side * 0.34f, 0.98f, 0.35f, 0.24f);
                FluffyShapes.add(m, "black_concrete", side * 0.18f, 0.66f, 0.8f, 0.1f, 0.13f, 0.08f);
                m.add(Shapes.beam("white_concrete", new Vector3f(side * 0.1f, 0.42f, 0.85f),
                        new Vector3f(side * 0.7f, 0.5f, 0.8f), 0.04f).ghost());
            }
            m.add(Shapes.beam("pink_wool", new Vector3f(0, 0.4f, -0.7f), new Vector3f(0.45f, 0.2f, -1.5f), 0.12f)
                    .ghost());
            keys[i] = bone();
            FluffyShapes.add(keys[i], "gold_block", 0, 0.25f, 0, 0.12f, 0.5f, 0.12f);
            FluffyShapes.ring(keys[i], "gold_block", 0.3f, 0.55f, 0, 0.22f, 8, 0.1f, 0.1f);
            FluffyShapes.ring(keys[i], "gold_block", -0.3f, 0.55f, 0, 0.22f, 8, 0.1f, 0.1f);
        }
        paw = bone();
        pawSize = 1.25f * size;
        FluffyShapes.paw(paw, pawSize, "orange_wool", "pink_concrete");
        FluffyShapes.add(paw, "orange_wool", 0, 4.2f * pawSize, -0.5f * pawSize, 1.5f * pawSize, 6f * pawSize,
                1.4f * pawSize);
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return rounds * 110 + 110;
    }

    @Override
    protected String task() {
        return "Punch the mouse with no key";
    }

    private float[] mouse(int i, int t) {
        float a = turn + i * 6.2832f / count + (t - stage.warn()) * 0.018f * stage.speed();
        float r = 3 + sin(t * 0.06 + i * 1.7) * 0.9f;
        return new float[]{sin(a) * r, MID + cos(a) * r, a + (float) Math.PI / 2};
    }

    private boolean hiding(int t) {
        return t - shuffledAt < 20;
    }

    @Override
    public void onStrike(String id, Actor by) {
        struck = id;
    }

    @Override
    protected void work(int t, Frame f) {
        if (struck == null) return;
        int i = Integer.parseInt(struck.substring(5));
        struck = null;
        if (hiding(t) || found >= rounds) return;
        float[] at = mouse(i, t);
        if (i == real) {
            found++;
            shuffledAt = t;
            turn += 1 + stage.random.nextFloat() * 4;
            real = stage.random.nextInt(count);
            f.sound("entity.fox.screech", at[0], 1, at[1], 2f, 2f);
            f.sound("entity.player.levelup", at[0], 1, at[1], 2f, 1.6f);
            f.particle("TOTEM_OF_UNDYING", at[0], 0.8f, at[1], 25, 0.5f);
            f.notice(found + " / " + rounds + " caught", 0x7CFF6B);
        } else if (t - wrongAt > 12) {
            wrongAt = t;
            float x = at[0], z = at[1];
            dangers.add(t + 1, t + 3, new Hit.Circle(x, z, 4.5f, 0, 3));
            f.sound("block.note_block.didgeridoo", x, 1, z, 3f, 1.4f);
            f.particle("EXPLOSION", x, 0.8f, z, 6, 1.2f);
            f.notice("That one was clockwork!", 0xFF5555);
        }
    }

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected void pose(int t, Frame f) {
        if (!succeeded() && t >= next && t < deadline() - beat(30)) {
            float[] at = aim(stage.target, 0.8f);
            pawX = at[0];
            pawZ = at[1];
            pawAt = t + beat(30);
            dangers.add(pawAt, pawAt + 4, new Hit.Circle(pawX, pawZ, 1.6f * size, 0, 3));
            next = t + every;
        }
        float rise = smooth(t / 16f);
        for (int i = 0; i < count; i++) {
            float[] at = mouse(i, t);
            float scale = succeeded() ? 1 : hiding(t) ? Math.max(0.01f, Math.abs(t - shuffledAt - 10) / 10f) : rise;
            float hop = Math.abs(sin(t * 0.5 + i)) * 0.12f;
            f.bone(mice[i]).at(at[0], hop, at[1]).rotY(at[2]).scale(scale);
            Frame.State key = f.bone(keys[i]).at(at[0], 1.05f * scale + hop, at[1]).rotY(at[2])
                    .rotY(t * 0.25).scale(scale);
            if (i == real) {
                key.hide();
                if (t % 26 == 0 && !succeeded()) f.sound("entity.rabbit.ambient", at[0], 1, at[1], 1.2f, 1.9f);
            }
            if (!succeeded() && !hiding(t)) f.target("mouse" + i, at[0], 0.7f, at[1], 0.6f);
            if (hiding(t) && t % 4 == 0) f.particle("POOF", at[0], 0.6f, at[1], 4, 0.3f);
        }
        int left = pawAt - t;
        if (left > beat(30) || left < -14 || succeeded()) {
            f.bone(paw).hide();
        } else {
            float y = left > 8 ? 9 : left > 0 ? 9 * left / 8f : left < -6 ? (-6 - left) * 0.9f : 0;
            f.bone(paw).at(pawX, y, pawZ).rotY(Math.PI);
            if (left == beat(30)) f.sound("entity.cat.hiss", pawX, 5, pawZ, 2f, 0.6f);
            if (left == 0) {
                f.sound("block.wool.fall", pawX, 0, pawZ, 4f, 0.5f);
                f.sound("entity.generic.explode", pawX, 0, pawZ, 1.5f, 1.6f);
                f.particle("CLOUD", pawX, 0.3f, pawZ, 30, 1.4f);
            }
        }
        if (t == 4) f.sound("block.note_block.chime", 0, 2, MID, 3f, 1.8f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (hiding(t)) return Coach.NONE;
        float[] at = mouse(real, t);
        float dx = me.pos.x - at[0], dz = me.pos.z - at[1], far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        Coach go = Coach.run(at[0] + dx / far * 2.2f, at[1] + dz / far * 2.2f, "No key? Punch it")
                .lookingAt(at[0], at[1]);
        return far <= 3.6f ? go.striking("mouse" + real) : go;
    }
}
