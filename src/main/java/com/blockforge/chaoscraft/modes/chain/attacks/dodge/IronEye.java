package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** A great eye opens overhead. Its gaze creeps after you and glares in pulses: get behind a pillar. */
public class IronEye extends DodgeScript {
    private static final float[][] PILLARS = {{-5, 1}, {5, -2}, {-2.5f, -6}, {3.5f, 4}};
    private static final float PILLAR_HEIGHT = 3.6f;

    private final Vector3f eye = new Vector3f(0, 9, 10);
    private Bone ball, iris, lidTop, lidBottom, spot;
    private final Bone[] pillars = new Bone[PILLARS.length];
    private float spotX = 0, spotZ = 9, radius;
    private Vector3f hide;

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
        for (int i = 0; i < PILLARS.length; i++) {
            Bone pillar = bone();
            pillar.add(Part.box("polished_blackstone_bricks", 0, PILLAR_HEIGHT / 2, 0, 1.8f, PILLAR_HEIGHT, 1.8f));
            pillar.add(Part.box("chiseled_polished_blackstone", 0, PILLAR_HEIGHT + 0.15f, 0, 2.1f, 0.3f, 2.1f));
            pillar.add(Part.box("iron_block", 0, 0.15f, 0, 2.1f, 0.3f, 2.1f));
            pillars[i] = pillar;
        }
        spot = bone().addAll(Shapes.ring("red_stained_glass", 2.2f * stage.size(), 20, 0.3f, 0.08f, 0.06f));
        spot.parts.forEach(Part::ghost);
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone pillar : pillars) if (pillar == bone) return true;
        return false;
    }

    private int active() {
        return Math.round(stage.option("active-ticks"));
    }

    @Override
    public int duration() {
        return stage.warn() + active() + 10;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float open = smooth((t - 4f) / Math.max(1, warn - 8));
        float rise = smooth(t / (warn * 0.7f));

        for (int i = 0; i < pillars.length; i++) {
            f.bone(pillars[i]).at(PILLARS[i][0], -PILLAR_HEIGHT * (1 - rise) - (rise == 0 ? 1 : 0), PILLARS[i][1]);
            if (t % 4 == 0 && rise < 1) f.particle("CAMPFIRE_COSY_SMOKE", PILLARS[i][0], 0.2f, PILLARS[i][1], 3, 0.7f);
        }

        boolean looking = t >= warn && t < warn + active();
        if (looking) {
            // The gaze creeps after the closest player, slower than they can walk
            Actor prey = stage.target;
            for (Actor a : stage.actors) if (a.distanceXZ(spotX, spotZ) < prey.distanceXZ(spotX, spotZ)) prey = a;
            float dx = prey.pos.x - spotX;
            float dz = prey.pos.z - spotZ;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            float step = Math.min(distance, 0.16f * stage.speed());
            if (distance > 1e-3f) {
                spotX += dx / distance * step;
                spotZ += dz / distance * step;
            }
        }

        Vector3f look = new Vector3f(spotX, 0, spotZ).sub(eye).normalize();
        f.bone(ball).at(eye.x, eye.y, eye.z);
        Frame.State state = f.bone(iris).at(eye.x + look.x * (radius + 0.12f), eye.y + look.y * (radius + 0.12f),
                eye.z + look.z * (radius + 0.12f));
        state.rot.rotationTo(new Vector3f(0, 1, 0), look);
        f.bone(lidTop).at(eye.x, eye.y + radius * (0.45f + 0.75f * open), eye.z);
        f.bone(lidBottom).at(eye.x, eye.y - radius * (0.45f + 0.75f * open), eye.z);

        int period = Math.max(16, Math.round(stage.option("glare-every-ticks")));
        int phase = looking ? (t - warn) % period : 0;
        boolean charging = looking && phase >= period - 10;
        float spotScale = looking ? (charging ? 1f : 0.85f) : 0;
        f.bone(spot).at(spotX, charging && t % 4 < 2 ? 0.12f : 0, spotZ).scale(spotScale);

        if (t == 1) f.sound("entity.warden.emerge", eye.x, eye.y, eye.z, 2f, 1.4f);
        if (looking && t % 3 == 0) {
            for (int i = 1; i <= 8; i++) {
                float s = i / 9f;
                f.dust(charging ? 0xFFFFFF : 0xFF2222, lerp(eye.x, spotX, s), lerp(eye.y, 0.1f, s),
                        lerp(eye.z, spotZ, s), 1, 0.05f, charging ? 1.8f : 1f);
            }
        }
        if (looking && phase == period - 10) f.sound("block.beacon.power_select", spotX, 1, spotZ, 2f, 1.6f);
        if (looking && phase == period - 1) {
            f.hit(new Hit.Gaze(new Vector3f(eye), spotX, spotZ, 2.2f * stage.size()));
            f.sound("entity.guardian.attack", spotX, 1, spotZ, 2f, 0.6f);
            f.particle("SONIC_BOOM", spotX, 1, spotZ, 1, 0);
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (hide == null) {
            float best = Float.MAX_VALUE;
            for (float[] pillar : PILLARS) {
                float dx = pillar[0] - eye.x;
                float dz = pillar[1] - eye.z;
                float length = (float) Math.sqrt(dx * dx + dz * dz);
                Vector3f behind = new Vector3f(pillar[0] + dx / length * 1.5f, 0, pillar[1] + dz / length * 1.5f);
                float distance = me.distanceXZ(behind.x, behind.z);
                if (distance < best) {
                    best = distance;
                    hide = behind;
                }
            }
        }
        return Coach.run(hide.x, hide.z, "Put a pillar between you and the eye");
    }
}
