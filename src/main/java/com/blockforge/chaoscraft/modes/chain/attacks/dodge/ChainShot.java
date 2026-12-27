package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The gaol's cannons fire chain shot: two iron balls joined by a whirling chain. Slip between the balls
 * and jump the chain when it flies low, or sneak under it when it flies high.
 */
public class ChainShot extends ZoneScript {
    private static final float FROM = 14;
    private static final float TO = -10;
    private static final int AIM = 18;

    private int count;
    private int[] fires, cannon;
    private boolean[] high;
    private float[][] paths;
    private Bone[] shots;
    private Bone[] cannons = new Bone[3];
    private float arm, ball;

    @Override
    protected void build() {
        count = Math.round(stage.option("shots"));
        arm = stage.option("chain-length") * stage.size() / 2;
        ball = 0.62f * stage.size();
        fires = new int[count];
        cannon = new int[count];
        high = new boolean[count];
        paths = new float[count][];
        shots = new Bone[count];
        int at = stage.warn() + 6;
        int first = stage.random.nextBoolean() ? 1 : 0;
        for (int i = 0; i < count; i++) {
            fires[i] = at;
            at += Math.max(22, Math.round((28 + stage.random.nextInt(8)) / stage.speed()));
            cannon[i] = stage.random.nextInt(3);
            high[i] = i < 2 ? i == first : stage.random.nextBoolean();
            shots[i] = shot(high[i]);
        }
        for (int c = 0; c < 3; c++) {
            cannons[c] = bone();
            IronWorks.box(cannons[c], "netherite_block", 0, 1.1f, 0.3f, 0.9f, 0.9f, 2.8f);
            IronWorks.ring(cannons[c], "iron_block", 0.6f, 8, 0.25f, 0.25f, 0);
            cannons[c].parts.subList(cannons[c].parts.size() - 8, cannons[c].parts.size())
                    .forEach(part -> part.rotX(Math.PI / 2).center.set(part.center.x, part.center.z + 1.1f, -1.1f));
            IronWorks.box(cannons[c], "black_concrete", 0, 1.1f, -1.15f, 0.55f, 0.55f, 0.12f);
            for (int side = -1; side <= 1; side += 2) {
                IronWorks.box(cannons[c], "dark_oak_planks", side * 0.65f, 0.55f, 0.6f, 0.25f, 0.5f, 1.8f);
                IronWorks.box(cannons[c], "stripped_dark_oak_log[axis=x]", side * 0.85f, 0.5f, 0.5f, 0.22f, 1.0f, 1.0f);
                IronWorks.box(cannons[c], "stripped_dark_oak_log[axis=x]", side * 0.85f, 0.5f, 0.5f, 0.22f, 1.0f, 1.0f)
                        .rotX(Math.PI / 4);
            }
        }
        rail(fence(0));
    }

    /** Built lying along x, centred on its own middle at the height it flies. */
    private Bone shot(boolean up) {
        Bone bone = bone();
        float y = up ? 1.9f : 0.3f;
        for (int side = -1; side <= 1; side += 2) {
            IronWorks.spikedBall(bone, side * arm, up ? 1.95f : 0.65f, 0, ball);
        }
        int links = Math.max(3, Math.round(arm * 2));
        for (int i = 0; i < links; i++) {
            float x = -arm + (i + 0.5f) * arm * 2 / links;
            IronWorks.box(bone, "iron_chain[axis=x]", x, y, 0, arm * 2 / links * 1.05f, 0.45f, 0.45f);
        }
        IronWorks.box(bone, up ? "purple_concrete" : "orange_concrete", 0, y, 0, arm * 2 - ball * 2, 0.12f, 0.12f);
        return bone;
    }

    private float pace() {
        return 0.38f * stage.speed();
    }

    /** Where the middle of a shot and its spin are on a tick: x, z, angle. */
    private float[] flight(int i, int t) {
        float[] p = paths[i];
        float along = pace() * (t - fires[i]);
        return new float[]{p[0] + p[2] * along, FROM + p[3] * along, p[4] + p[5] * (t - fires[i])};
    }

    private boolean flying(int i, int t) {
        if (paths[i] == null || t < fires[i]) return false;
        return flight(i, t)[1] > TO;
    }

    private void aim(int i) {
        float x = (cannon[i] - 1) * 3.2f;
        float dx = stage.target.pos.x - x;
        float dz = stage.target.pos.z - FROM;
        float length = Math.max(1, (float) Math.hypot(dx, dz));
        float spin = (stage.random.nextBoolean() ? 1 : -1) * 0.075f * stage.speed();
        // Turned so the chain, not a ball, is what reaches the spot aimed at
        float arrive = length / pace();
        paths[i] = new float[]{x, FROM, dx / length, dz / length,
                (stage.random.nextFloat() - 0.5f) * 0.5f - spin * arrive, spin};
        replan();
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 4, 5);
    }

    @Override
    public int duration() {
        return fires[count - 1] + (int) Math.ceil((FROM - TO) / pace()) + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (!flying(i, t)) continue;
            float[] s = flight(i, t);
            float ex = cos(s[2]) * arm;
            float ez = -sin(s[2]) * arm;
            float low = high[i] ? 1.3f : 0;
            float top = high[i] ? 2.6f : 1.3f;
            hits.add(new Hit.Circle(s[0] - ex, s[1] - ez, ball, low, top));
            hits.add(new Hit.Circle(s[0] + ex, s[1] + ez, ball, low, top));
            hits.add(new Hit.Lane(s[0] - ex, s[1] - ez, s[0] + ex, s[1] + ez, 0.3f, high[i] ? 1.55f : 0,
                    high[i] ? 2.2f : 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.7f));
        for (int i = 0; i < count; i++) {
            if (t == fires[i] - AIM) aim(i);
            Frame.State state = f.bone(shots[i]);
            if (!flying(i, t)) {
                state.hide();
            } else {
                float[] s = flight(i, t);
                state.at(s[0], 0, s[1]).rotY(s[2]);
                if (t % 2 == 0) f.particle("SMOKE", s[0], high[i] ? 1.9f : 0.3f, s[1], 3, 0.3f);
                if ((t - fires[i]) % 8 == 0) f.sound("entity.player.attack.sweep", s[0], 1, s[1], 2f, 0.6f);
            }
        }
        for (int c = 0; c < 3; c++) {
            float kick = 0;
            float x = (c - 1) * 3.2f;
            double yaw = 0;
            for (int i = 0; i < count; i++) {
                if (cannon[i] != c || paths[i] == null) continue;
                int since = t - fires[i];
                if (since > -AIM && since < 14) yaw = Math.atan2(-paths[i][2], -paths[i][3]);
                if (since >= 0 && since < 10) kick = 0.9f * (1 - since / 10f);
                if (since >= -AIM && since < 0 && t % 4 == 0) {
                    f.dust(high[i] ? 0xAA44FF : 0xFF8800, x, high[i] ? 2.0f : 1.1f, FROM - 1.4f, 8, 0.3f, 1.6f);
                }
                if (since == -AIM) f.sound(high[i] ? "block.note_block.bell" : "block.note_block.basedrum", x, 1, FROM, 3f,
                        high[i] ? 1.4f : 0.7f);
                if (since == 0) {
                    f.sound("entity.generic.explode", x, 1, FROM, 2f, 1.3f);
                    f.particle("LARGE_SMOKE", x, 1.1f, FROM - 1.8f, 20, 0.5f);
                    f.particle("FLAME", x, 1.1f, FROM - 1.6f, 14, 0.3f);
                }
            }
            f.bone(cannons[c]).at(x, -2.4f * (1 - rise), FROM + kick).rotY(yaw);
        }
        if (t == 2) f.notice("Jump the orange chain, sneak under the purple one", 0xFFA030);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
