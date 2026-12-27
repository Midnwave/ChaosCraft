package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The turnkey's eye circles you on its chain. While it is open you must keep watching it, and all the
 * while iron stakes burst out of the floor around your feet. Dodge them without ever turning away.
 */
public class TurnkeyEye extends ZoneScript {
    private static final float ORBIT = 8.5f, HEIGHT = 4.2f;
    private static final int SHUT = 26, STAKES = 6;

    private Bone eye, lidTop, lidBottom, chain;
    private final Bone[] stakes = new Bone[STAKES];
    private int blinks, way, wave, gape;
    private float[][][] spots;

    @Override
    protected void build() {
        blinks = Math.round(stage.option("blinks"));
        gape = Math.round(stage.option("open-ticks"));
        way = stage.random.nextBoolean() ? 1 : -1;
        wave = Math.max(34, Math.round(42 / stage.speed()));
        spots = new float[64][][];
        float s = stage.size();

        eye = bone();
        IronWorks.orb(eye, "smooth_quartz", 0, 0, 0, 1.1f * s);
        IronWorks.box(eye, "red_concrete", 0, 0, 1.05f * s, 1.0f * s, 1.0f * s, 0.2f).rotZ(Math.PI / 4).glow(0xFF2222);
        IronWorks.box(eye, "black_concrete", 0, 0, 1.18f * s, 0.35f * s, 0.8f * s, 0.12f);
        // A keyhole-shaped iron setting behind it
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            IronWorks.box(eye, "polished_blackstone", cos(a) * 1.55f * s, sin(a) * 1.55f * s, -0.2f, 0.45f * s, 0.62f * s,
                    0.5f).rotZ(a);
        }
        IronWorks.box(eye, "polished_blackstone", 0, -2.1f * s, -0.2f, 0.9f * s, 1.2f * s, 0.5f);
        IronWorks.box(eye, "gold_block", 0, 1.9f * s, -0.2f, 0.5f * s, 0.5f * s, 0.55f).rotZ(Math.PI / 4);

        lidTop = bone();
        lidBottom = bone();
        for (int i = -2; i <= 2; i++) {
            float x = i * 0.46f * s;
            float z = (1.25f - Math.abs(i) * 0.14f) * s;
            IronWorks.box(lidTop, "iron_block", x, 0, z, 0.5f * s, 1.1f * s, 0.14f);
            IronWorks.box(lidBottom, "iron_block", x, 0, z, 0.5f * s, 1.1f * s, 0.14f);
        }
        chain = bone();
        IronWorks.chain(chain, 0, 0, 0, 0, 7, 0, 0.3f);

        for (int i = 0; i < STAKES; i++) {
            stakes[i] = bone();
            float r = 1.5f * s;
            IronWorks.stake(stakes[i], 0, 0, 2.4f);
            for (int k = 0; k < 6; k++) {
                double a = Math.PI * 2 * k / 6;
                IronWorks.stake(stakes[i], sin(a) * r * 0.65f, cos(a) * r * 0.65f, 1.5f);
            }
        }
        rail(fence(0));
    }

    private boolean open(int t) {
        int since = t - stage.warn();
        return since >= 0 && since / (gape + SHUT) < blinks && since % (gape + SHUT) < gape;
    }

    private double angle(int t) {
        // It starts behind your back and works its way round
        return Math.PI + way * 0.017 * stage.speed() * Math.max(0, t - stage.warn());
    }

    private float eyeX(int t) {
        return sin(angle(t)) * ORBIT;
    }

    private float eyeZ(int t) {
        return cos(angle(t)) * ORBIT;
    }

    private int firstWave() {
        return stage.warn();
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 6.5f);
    }

    @Override
    public int duration() {
        return stage.warn() + blinks * (gape + SHUT) + 6;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        int since = t - firstWave();
        if (since >= 0) {
            int w = since / wave;
            int tick = since % wave;
            float[][] round = w < spots.length ? spots[w] : null;
            if (round != null && tick >= 26 && tick < 30) {
                for (float[] p : round) hits.add(new Hit.Circle(p[0], p[1], 1.5f * stage.size(), 0, 3));
            }
        }
        if (open(t)) hits.add(new Hit.Unseen(eyeX(t), eyeZ(t), 0, 0, 12));
        return hits;
    }

    /** One cluster under you, the rest ringing you and spread about. */
    private void pick(int w) {
        float[][] round = new float[STAKES][];
        float x = stage.target.pos.x;
        float z = stage.target.pos.z;
        round[0] = new float[]{x, z};
        double turn = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 1; i < STAKES; i++) {
            double a = turn + Math.PI * 2 * i / (STAKES - 1);
            float r = 3.6f + stage.random.nextFloat() * 1.6f;
            round[i] = new float[]{x + sin(a) * r, z + cos(a) * r};
        }
        spots[w] = round;
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        int since = t - firstWave();
        int w = since < 0 ? -1 : since / wave;
        int tick = since < 0 ? 0 : since % wave;
        if (w >= 0 && w < spots.length && tick == 0 && firstWave() + w * wave + 30 < duration()) pick(w);
        float[][] round = w >= 0 && w < spots.length ? spots[w] : null;
        for (int i = 0; i < STAKES; i++) {
            Frame.State state = f.bone(stakes[i]);
            if (round == null || tick < 22 || tick > 38) {
                state.hide();
                continue;
            }
            float up = smooth((tick - 23) / 3f) * (1 - smooth((tick - 31) / 6f));
            state.at(round[i][0], 0, round[i][1]).scale(1, Math.max(0.06f, up), 1);
            if (tick == 26) f.particle("CRIT", round[i][0], 0.8f, round[i][1], 10, 0.7f);
        }
        if (round != null && tick == 26) f.sound("item.trident.hit_ground", round[0][0], 0, round[0][1], 3f, 0.6f);
        if (round != null && tick == 4) f.sound("block.tripwire.click_on", round[0][0], 0, round[0][1], 2f, 0.6f);

        int warn = stage.warn();
        float rise = smooth(t / (warn * 0.7f));
        float leave = 14 * smooth((t - duration() + 14) / 12f);
        float x = eyeX(t);
        float z = eyeZ(t);
        float y = HEIGHT + 10 * (1 - rise) + leave + 0.25f * sin(t * 0.12);
        Vector3f look = new Vector3f(stage.target.pos.x - x, 1 - y, stage.target.pos.z - z).normalize();
        Frame.State ball = f.bone(eye).at(x, y, z);
        ball.rot.rotationTo(new Vector3f(0, 0, 1), look);
        float shut = 1;
        if (since >= 0 && since / (gape + SHUT) < blinks) {
            int phase = since % (gape + SHUT);
            shut = phase < gape ? 1 - smooth(phase / 5f) : smooth((phase - gape) / 5f);
        }
        float s = stage.size();
        double face = Math.atan2(look.x, look.z);
        f.bone(lidTop).at(x, y + (0.55f + 1.0f * (1 - shut)) * s, z).rotY(face);
        f.bone(lidBottom).at(x, y - (0.55f + 1.0f * (1 - shut)) * s, z).rotY(face);
        f.bone(chain).at(x, y + 2.2f * s, z);

        if (open(t) && t % 4 == 0) {
            for (int i = 1; i <= 6; i++) {
                float u = i / 7f;
                f.dust(0xFF2222, lerp(x, stage.target.pos.x, u), lerp(y, 1.4f, u), lerp(z, stage.target.pos.z, u), 1,
                        0.05f, 0.9f);
            }
        }
        if (since >= -16 && since % (gape + SHUT) == gape + SHUT - 14 || since == -16) {
            f.sound("block.iron_trapdoor.open", x, y, z, 3f, 0.6f);
            f.notice("The eye is opening: LOOK at it", 0xFF3030);
        }
        if (since >= 0 && since % (gape + SHUT) == 0 && open(t)) f.sound("entity.enderman.stare", x, y, z, 2.5f, 1.2f);
        if (since >= 0 && since % (gape + SHUT) == gape) f.sound("block.iron_trapdoor.close", x, y, z, 3f, 0.8f);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
