package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A great eye circles a chained-off yard. Each time it glares, everything it can see is burned: only a
 * pillar between you and it saves you. It moves before every glare and breaks a pillar after each one.
 */
public class IronEye extends DodgeScript {
    private static final int PILLARS = 4;
    private static final float PILLAR_HEIGHT = 3.6f;
    private static final float RING = 6;
    private static final float YARD = 9;
    private static final float ORBIT = 11;
    private static final float EYE_HEIGHT = 9;

    private final Bone[] pillars = new Bone[PILLARS];
    private final float[][] spots = new float[PILLARS][2];
    /** Tick each pillar fell, or -1 while it stands. */
    private final int[] fell = {-1, -1, -1, -1};
    private Bone ball, iris, lidTop, lidBottom;
    private float radius, azimuth, from;
    private float[] hide = {0, 0};
    private final Vector3f eye = new Vector3f();

    @Override
    protected void build() {
        radius = 2.4f * stage.size();
        ball = bone().addAll(Shapes.sphere("smooth_quartz", radius, 70));
        iris = bone().addAll(Shapes.disc("red_concrete", radius * 0.55f, 0.18f, 0, 5));
        iris.addAll(Shapes.disc("black_concrete", radius * 0.26f, 0.2f, 0.12f, 4));
        lidTop = bone();
        lidBottom = bone();
        for (int i = 0; i < 9; i++) {
            double a = Math.toRadians(-80 + 20 * i);
            float x = sin(a) * (radius + 0.25f);
            float z = -cos(a) * (radius + 0.25f);
            lidTop.add(Part.box("iron_block", x, 0, z, 1.0f, radius * 0.9f, 0.35f).rotY(-a));
            lidBottom.add(Part.box("iron_block", x, 0, z, 1.0f, radius * 0.9f, 0.35f).rotY(-a));
        }
        double turned = stage.random.nextDouble() * Math.PI / 2;
        for (int i = 0; i < PILLARS; i++) {
            double a = turned + Math.PI / 2 * i;
            spots[i][0] = sin(a) * RING;
            spots[i][1] = cos(a) * RING;
            Bone pillar = bone();
            pillar.add(Part.box("polished_blackstone_bricks", 0, PILLAR_HEIGHT / 2, 0, 1.8f, PILLAR_HEIGHT, 1.8f));
            pillar.add(Part.box("chiseled_polished_blackstone", 0, PILLAR_HEIGHT + 0.15f, 0, 2.1f, 0.3f, 2.1f));
            pillar.add(Part.box("iron_block", 0, 0.15f, 0, 2.1f, 0.3f, 2.1f));
            pillars[i] = pillar;
        }
        from = azimuth = (float) (stage.random.nextDouble() * Math.PI * 2);
        rail(fence(0));
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone pillar : pillars) if (pillar == bone) return true;
        return false;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int period() {
        return Math.max(30, Math.round(stage.option("glare-every-ticks") / stage.speed()));
    }

    private int glares() {
        return Math.max(1, Math.round(stage.option("active-ticks") / period()));
    }

    @Override
    public int duration() {
        return stage.warn() + glares() * period() + 14;
    }

    /** The patch of shadow behind a pillar, seen from an eye on the given side. */
    private float[] shadow(int pillar, float side) {
        float dx = spots[pillar][0] - sin(side) * ORBIT;
        float dz = spots[pillar][1] - cos(side) * ORBIT;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        return new float[]{spots[pillar][0] + dx / length * 1.6f, spots[pillar][1] + dz / length * 1.6f};
    }

    private float[] nearestShadow(float side, float px, float pz) {
        float[] best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < PILLARS; i++) {
            if (fell[i] >= 0) continue;
            float[] spot = shadow(i, side);
            double distance = Math.hypot(spot[0] - px, spot[1] - pz);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = spot;
            }
        }
        return best;
    }

    /** A new side to look from: the shadows have moved, but one can still be reached in time. */
    private void look(Actor prey) {
        float most = Math.min(8, (period() - 16) * 0.26f);
        float best = azimuth;
        double bestScore = Double.MAX_VALUE;
        for (int i = 0; i < 24; i++) {
            float side = (float) (stage.random.nextDouble() * Math.PI * 2);
            float[] spot = nearestShadow(side, prey.pos.x, prey.pos.z);
            double distance = Math.hypot(spot[0] - prey.pos.x, spot[1] - prey.pos.z);
            // Best is a shadow that takes a real run, but not an impossible one
            double score = distance > most ? 100 + distance : Math.abs(distance - most * 0.8);
            if (score < bestScore) {
                bestScore = score;
                best = side;
            }
        }
        from = azimuth;
        azimuth = best;
        hide = nearestShadow(azimuth, prey.pos.x, prey.pos.z);
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        int period = period();
        float open = smooth((t - 4f) / Math.max(1, warn - 8));
        float rise = smooth(t / (warn * 0.7f));

        int since = t - warn;
        boolean looking = since >= 0 && since < glares() * period;
        int phase = looking ? since % period : 0;
        int glare = looking ? since / period : 0;
        // Once a glare is over, the pillar that was used most likely gives way
        if (looking && phase == 0 && glare > 0 && standing() > 2) crumble(t, f);
        // The first side is picked at once, so there is the whole warning to reach its shadow
        if (t == 0 || looking && phase == 0 && glare > 0) {
            // Picked after the pillar has fallen, so there is always a shadow within reach
            look(stage.target);
            if (t > 0) f.sound("block.grindstone.use", 0, EYE_HEIGHT, 0, 3f, 1.4f);
        }

        float swing = t < warn ? 1 : smooth(phase / 12f);
        float side = from + wrap(azimuth - from) * swing;
        eye.set(sin(side) * ORBIT, EYE_HEIGHT, cos(side) * ORBIT);

        for (int i = 0; i < PILLARS; i++) {
            float fallen = fell[i] < 0 ? 0 : smooth((t - fell[i]) / 10f);
            float y = -PILLAR_HEIGHT * (1 - rise) - (rise == 0 ? 1 : 0) - (PILLAR_HEIGHT + 0.6f) * fallen;
            f.bone(pillars[i]).at(spots[i][0], y, spots[i][1]).rotZ(fallen * 0.3f);
            if (t % 4 == 0 && rise < 1) f.particle("CAMPFIRE_COSY_SMOKE", spots[i][0], 0.2f, spots[i][1], 3, 0.7f);
            if (fell[i] >= 0 && t - fell[i] < 10) f.particle("CLOUD", spots[i][0], 0.3f, spots[i][1], 8, 0.9f);
        }

        Vector3f look = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z).sub(eye).normalize();
        f.bone(ball).at(eye.x, eye.y, eye.z);
        Frame.State state = f.bone(iris).at(eye.x + look.x * (radius + 0.12f), eye.y + look.y * (radius + 0.12f),
                eye.z + look.z * (radius + 0.12f));
        state.rot.rotationTo(new Vector3f(0, 1, 0), look);
        f.bone(lidTop).at(eye.x, eye.y + radius * (0.45f + 0.75f * open), eye.z);
        f.bone(lidBottom).at(eye.x, eye.y - radius * (0.45f + 0.75f * open), eye.z);

        boolean charging = looking && phase >= period - 12;
        if (t == 1) f.sound("entity.warden.emerge", eye.x, eye.y, eye.z, 2f, 1.4f);
        if (looking && phase == period - 12) f.sound("block.beacon.power_select", 0, 1, 0, 3f, 1.6f);
        if (charging && t % 2 == 0) {
            // The whole yard is about to be lit
            for (int i = 0; i < 10; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = (float) Math.sqrt(stage.random.nextDouble()) * YARD;
                f.dust(0xFF2222, cos(a) * r, 0.2f, sin(a) * r, 1, 0.3f, 1.4f);
            }
        }
        if (looking && t % 3 == 0) {
            for (int i = 1; i <= 8; i++) {
                float s = i / 9f;
                f.dust(charging ? 0xFFFFFF : 0xFF2222, lerp(eye.x, stage.target.pos.x, s), lerp(eye.y, 0.1f, s),
                        lerp(eye.z, stage.target.pos.z, s), 1, 0.05f, charging ? 1.8f : 1f);
            }
        }
        if (looking && phase == period - 1) {
            f.hit(new Hit.Gaze(new Vector3f(eye), 0, 0, YARD + 3));
            f.sound("entity.guardian.attack", 0, 1, 0, 3f, 0.6f);
            f.particle("SONIC_BOOM", stage.target.pos.x, 1, stage.target.pos.z, 1, 0);
        }
    }

    private int standing() {
        int count = 0;
        for (int tick : fell) if (tick < 0) count++;
        return count;
    }

    private void crumble(int t, Frame f) {
        int nearest = -1;
        for (int i = 0; i < PILLARS; i++) {
            if (fell[i] >= 0) continue;
            if (nearest < 0 || stage.target.distanceXZ(spots[i][0], spots[i][1])
                    < stage.target.distanceXZ(spots[nearest][0], spots[nearest][1])) {
                nearest = i;
            }
        }
        if (nearest < 0) return;
        fell[nearest] = t;
        f.sound("block.deepslate.break", spots[nearest][0], 1, spots[nearest][1], 3f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 10;
    }

    @Override
    public Coach coach(int t, Actor me) {
        return Coach.run(hide[0], hide[1], "Put a pillar between you and the eye");
    }
}
