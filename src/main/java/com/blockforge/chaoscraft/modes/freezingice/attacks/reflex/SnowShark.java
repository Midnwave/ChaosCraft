package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A shark that swims in the snow. It hunts by coming up under your feet, so move. Then it lifts its head
 * out to listen, and the slightest movement brings it, so do not.
 */
final class SnowShark extends Reflex {
    private static final int LISTEN = 24;

    private int[] mark, burst, hear, deaf;
    private float[][] spot;
    private float radius;
    private Bone fin, jaws, head, bulge;

    @Override
    protected void make() {
        int n = count("hunts");
        int freeze = paced(stage.option("freeze-ticks"), 16), rise = paced(22, 18);
        radius = clamp(stage.option("burst-size") * stage.size(), 1.6f, 3);
        List<int[]> bites = new ArrayList<>();
        hear = new int[n];
        deaf = new int[n];
        int at = stage.warn();
        for (int i = 0; i < n; i++) {
            bites.add(new int[]{at, at + rise});
            at += rise;
            if (i % 2 == 1) {
                bites.add(new int[]{at + 6, at + 6 + rise});
                at += 6 + rise;
            }
            hear[i] = at + 8 + LISTEN;
            deaf[i] = hear[i] + freeze;
            at = deaf[i] + paced(14, 10);
        }
        mark = new int[bites.size()];
        burst = new int[bites.size()];
        spot = new float[bites.size()][];
        for (int i = 0; i < mark.length; i++) {
            mark[i] = bites.get(i)[0];
            burst[i] = bites.get(i)[1];
        }

        fin = bone();
        box(fin, "gray_concrete", 0, 0.55f, 0, 0.22f, 1.1f, 1.3f).rotX(-0.35);
        box(fin, "gray_concrete", 0, 1.3f, -0.45f, 0.18f, 0.8f, 0.6f).rotX(-0.6);
        box(fin, "light_gray_concrete", 0, 0.1f, -1.6f, 0.2f, 0.5f, 0.5f).rotX(-0.7);
        jaws = bone();
        ring(jaws, "gray_concrete", 1.15f, 12, 0.6f, 1.8f, 0.9f);
        ring(jaws, "red_concrete", 0.85f, 10, 0.3f, 1.6f, 0.9f);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            beam(jaws, "quartz_block", sin(a) * 1.05f, 1.7f, cos(a) * 1.05f, sin(a) * 0.55f, 2.6f, cos(a) * 0.55f, 0.24f);
        }
        head = bone();
        box(head, "gray_concrete", 0, 1.2f, 0, 1.7f, 2.4f, 1.5f).rotX(-0.2);
        box(head, "light_gray_concrete", 0, 2.7f, -0.3f, 1.2f, 1.0f, 1.1f).rotX(-0.35);
        box(head, "white_concrete", 0, 1.2f, -0.8f, 1.3f, 1.8f, 0.2f).rotX(-0.2);
        box(head, "gray_concrete", 0, 3.5f, -0.1f, 0.2f, 1.0f, 0.8f).rotX(-0.4);
        for (int side = -1; side <= 1; side += 2) {
            box(head, "black_concrete", side * 0.62f, 2.7f, -0.82f, 0.2f, 0.28f, 0.12f).glow(0x66FFFF);
            beam(head, "ice", side * 0.8f, 2.8f, 0, side * 1.9f, 3.5f, 0.3f, 0.3f);
        }
        bulge = bone();
        disc(bulge, "snow_block", 1, 0.3f, 0.15f, 4);
        disc(bulge, "powder_snow", 0.6f, 0.2f, 0.38f, 3);
    }

    @Override
    public int duration() {
        return deaf[deaf.length - 1] + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < mark.length; i++) {
            if (spot[i] != null && t >= burst[i] && t < burst[i] + 3) {
                hits.add(new Hit.Circle(spot[i][0], spot[i][1], radius, 0, 3));
            }
        }
        for (int i = 0; i < hear.length; i++) {
            if (t >= hear[i] && t < deaf[i]) hits.add(new Hit.Motion(0, 0, yard() + 1));
        }
        return hits;
    }

    private boolean listening(int t) {
        for (int i = 0; i < hear.length; i++) {
            if (t >= hear[i] - 16 && t < deaf[i]) return true;
        }
        return false;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (listening(t)) return new Coach(null, null, false, false, false, "Do not move!");
        for (int i = 0; i < mark.length; i++) {
            if (spot[i] == null || t >= burst[i] + 3 || me.distanceXZ(spot[i][0], spot[i][1]) > radius + 0.9f) continue;
            float dx = me.pos.x - spot[i][0], dz = me.pos.z - spot[i][1];
            float length = (float) Math.hypot(dx, dz);
            // Off the swell, leaning back toward the middle
            if (length < 0.5f || distance(spot[i][0], spot[i][1], 0, 0) > 3) {
                dx = -spot[i][0];
                dz = -spot[i][1];
                length = (float) Math.hypot(dx, dz);
                if (length < 0.5f) {
                    dx = 1;
                    dz = 0;
                    length = 1;
                }
            }
            float far = radius + 1.4f;
            return Coach.run(spot[i][0] + dx / length * far, spot[i][1] + dz / length * far, "Off the swelling snow!");
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(int t, Frame f) {
        Frame.State jaw = f.bone(jaws);
        Frame.State swell = f.bone(bulge);
        jaw.hide();
        swell.hide();
        for (int i = 0; i < mark.length; i++) {
            if (t == mark[i]) {
                spot[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                f.sound("block.powder_snow.break", spot[i][0], 0, spot[i][1], 4f, 0.5f);
                f.sound("entity.elder_guardian.ambient", spot[i][0], 0, spot[i][1], 2f, 0.6f);
            }
            if (spot[i] == null) continue;
            if (t >= mark[i] && t < burst[i]) {
                float k = (t - mark[i]) / (float) (burst[i] - mark[i]);
                swell.at(spot[i][0], -0.2f, spot[i][1]).scale(radius * k, 0.6f + k, radius * k);
                if (t % 3 == 0) f.particle("POOF", spot[i][0], 0.4f, spot[i][1], 6, radius * 0.5f);
            } else if (t >= burst[i] && t < burst[i] + 14) {
                float up = t < burst[i] + 3 ? 1 : 1 - (t - burst[i] - 3) / 11f;
                jaw.at(spot[i][0], -3 * (1 - up), spot[i][1]).rotY(t * 0.05f).scale(radius / 1.8f + 0.1f);
            }
            if (t == burst[i]) {
                thud(f, spot[i][0], spot[i][1]);
                f.sound("entity.ravager.roar", spot[i][0], 1, spot[i][1], 3f, 1.4f);
                chill(f, 2, spot[i][0], spot[i][1], radius);
            }
        }
        boolean under = false;
        Frame.State top = f.bone(head);
        top.hide();
        for (int i = 0; i < hear.length; i++) {
            int u = t - hear[i];
            if (u >= -LISTEN && t < deaf[i] + 6) {
                under = true;
                float up = smooth((u + LISTEN) / 10f) * (1 - smooth((t - deaf[i]) / 6f));
                top.at(0, -4.5f * (1 - up), yard() - 1).rotY(u < 0 ? 0 : 0.3f * sin(u * 0.2));
                if (u == -LISTEN) {
                    f.notice("It is listening! Stop!", 0x66FFFF);
                    f.sound("block.sculk_shrieker.shriek", 0, 2, yard(), 3f, 1.4f);
                }
                if (u >= 0 && u % 8 == 0) {
                    f.sound("block.note_block.bell", 0, 3, yard(), 2f, 0.5f);
                    float reach = 1 + u % 24 / 3f;
                    for (int k = 0; k < 24; k++) {
                        double a = Math.PI * 2 * k / 24;
                        f.dust(0x66FFFF, sin(a) * reach, 0.15f, yard() - 1 + cos(a) * reach, 1, 0.1f, 1.4f);
                    }
                }
            }
        }
        for (int i = 0; i < mark.length; i++) under |= t >= mark[i] && t < burst[i] + 14;
        Frame.State blade = f.bone(fin);
        if (under) {
            blade.hide();
            return;
        }
        float around = t * 0.07f;
        float x = sin(around) * 5.5f, z = cos(around) * 5.5f;
        blade.at(x, -1.5f * (1 - smooth(t / 14f)), z).rotY(around + (float) Math.PI / 2);
        if (t % 2 == 0) f.particle("SNOWFLAKE", x, 0.2f, z, 6, 0.4f);
        if (t % 10 == 0) f.sound("block.snow.step", x, 0, z, 3f, 0.6f);
    }
}
