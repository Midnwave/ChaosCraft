package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A mammoth that froze on its feet walks again. Its trunk scours everything far from it, so keep close;
 * but it stamps with the foot nearest you, and sometimes drops its belly on whoever hides beneath.
 */
final class FrozenMammoth extends Reflex {
    private static final int TRUNK = 0, STOMP = 1, BELLY = 2, BLOW = 3, TELL = 26;
    private static final float PATH = 6;
    private static final float[][] LEGS = {{1.5f, 1.5f}, {-1.5f, 1.5f}, {1.5f, -1.5f}, {-1.5f, -1.5f}};

    private int[] kind, hit, leg;
    private float speed, scale, reach;
    private Bone body, head, trunk, sweep;
    private final Bone[] legs = new Bone[4];

    @Override
    protected float yard() {
        return 10.5f;
    }

    @Override
    protected void make() {
        int n = count("attacks");
        scale = clamp(stage.size(), 0.85f, 1.3f);
        reach = stage.option("trunk-reach") * scale;
        speed = fast(0.017f, 0.01f, 0.022f);
        int gap = paced(stage.option("gap"), 30);
        kind = new int[n];
        hit = new int[n];
        leg = new int[n];
        List<Integer> bag = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (bag.isEmpty()) {
                Collections.addAll(bag, TRUNK, STOMP, BELLY);
                Collections.shuffle(bag, stage.random);
            }
            kind[i] = i == 0 ? TRUNK : bag.remove(bag.size() - 1);
            if (i == 0) bag.remove(Integer.valueOf(TRUNK));
            hit[i] = stage.warn() + 30 + i * gap;
            leg[i] = -1;
        }

        body = bone();
        box(body, "brown_wool", 0, 3.5f, -0.2f, 3.4f, 2.4f, 4.0f);
        box(body, "brown_wool", 0, 4.8f, 0.5f, 2.8f, 0.9f, 2.4f);
        box(body, "snow_block", 0, 5.35f, 0.5f, 2.4f, 0.24f, 2.0f);
        box(body, "packed_ice", 0, 4.8f, -1.5f, 2.6f, 0.3f, 1.2f);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 5; i++) icicle(body, side * 1.7f, 2.5f, -2.0f + i * 0.9f, 0.6f + (i % 2) * 0.4f, 0.26f);
        }
        beam(body, "brown_wool", 0, 4.0f, -2.2f, 0, 2.4f, -2.8f, 0.34f);
        head = bone();
        box(head, "brown_wool", 0, 0, 0, 2.2f, 2.2f, 1.6f);
        box(head, "brown_terracotta", 0, 1.2f, -0.1f, 1.5f, 0.6f, 1.2f);
        for (int side = -1; side <= 1; side += 2) {
            box(head, "brown_terracotta", side * 1.5f, 0.1f, -0.3f, 0.9f, 1.8f, 0.25f).rotY(side * -0.35);
            box(head, "black_concrete", side * 0.7f, 0.35f, 0.82f, 0.22f, 0.22f, 0.08f).glow(0x88EEFF);
            beam(head, "bone_block", side * 0.75f, -0.7f, 0.7f, side * 1.4f, -2.2f, 1.6f, 0.34f);
            beam(head, "quartz_block", side * 1.4f, -2.2f, 1.6f, side * 1.0f, -2.3f, 2.9f, 0.26f);
            beam(head, "smooth_quartz", side * 1.0f, -2.3f, 2.9f, side * 0.5f, -1.6f, 3.4f, 0.18f);
        }
        trunk = bone();
        beam(trunk, "brown_terracotta", 0, 0, 0, 0, -1.2f, 0.4f, 0.7f);
        beam(trunk, "brown_terracotta", 0, -1.2f, 0.4f, 0, -2.4f, 0.5f, 0.55f);
        beam(trunk, "brown_wool", 0, -2.4f, 0.5f, 0, -3.1f, 1.1f, 0.4f);
        for (int i = 0; i < 4; i++) {
            legs[i] = bone();
            box(legs[i], "brown_wool", 0, 1.45f, 0, 1.0f, 2.3f, 1.0f);
            box(legs[i], "brown_terracotta", 0, 0.25f, 0, 1.15f, 0.5f, 1.15f);
            for (int k = -1; k <= 1; k++) box(legs[i], "bone_block", k * 0.36f, 0.14f, 0.6f, 0.24f, 0.26f, 0.12f);
        }
        sweep = bone();
        beam(sweep, "packed_ice", 0, 0, 0, 0, 0, 3, 0.5f);
        box(sweep, "brown_terracotta", 0, 0, 3.3f, 0.7f, 0.7f, 0.7f);
    }

    private float angle(int t) {
        return speed * t;
    }

    private float[] centre(int t) {
        return new float[]{sin(angle(t)) * PATH, cos(angle(t)) * PATH};
    }

    private float yaw(int t) {
        return angle(t) + (float) Math.PI / 2;
    }

    private float[] foot(int i, int t) {
        float[] c = centre(t);
        float yaw = yaw(t), x = LEGS[i][0] * scale, z = LEGS[i][1] * scale;
        return new float[]{c[0] + x * cos(yaw) + z * sin(yaw), c[1] - x * sin(yaw) + z * cos(yaw)};
    }

    @Override
    public int duration() {
        return hit[hit.length - 1] + 26;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < hit.length; i++) {
            if (t < hit[i] || t >= hit[i] + BLOW) continue;
            float[] c = centre(hit[i]);
            if (kind[i] == TRUNK) {
                hits.add(Hit.outside(c[0], c[1], reach, 0, 3));
            } else if (kind[i] == BELLY) {
                hits.add(new Hit.Circle(c[0], c[1], 1.7f * scale, 0, 3));
            } else if (leg[i] >= 0) {
                float[] p = foot(leg[i], hit[i]);
                hits.add(new Hit.Circle(p[0], p[1], 1.4f * scale, 0, 3));
            }
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < hit.length; i++) {
            if (t >= hit[i] + BLOW) continue;
            boolean soon = t >= hit[i] - TELL;
            float[] c = centre(soon ? hit[i] : t + 6);
            float dx = me.pos.x - c[0], dz = me.pos.z - c[1];
            float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
            if (soon && kind[i] == STOMP && leg[i] >= 0) {
                float[] p = foot(leg[i], hit[i]);
                return steer(me, c[0] + (c[0] - p[0]) * 0.6f, c[1] + (c[1] - p[1]) * 0.6f, "Away from that foot!");
            }
            float want = Math.min(reach - 0.8f, 1.7f * scale + 0.9f);
            return steer(me, c[0] + dx / far * want, c[1] + dz / far * want, "Stay close to it!");
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f), sink = -7 * (1 - rise);
        float[] c = centre(t);
        float yaw = yaw(t);
        float sit = 0, raise = 0, swing = 99;
        int lifted = -1;
        float lift = 0;
        for (int i = 0; i < hit.length; i++) {
            if (t == hit[i] - TELL) {
                if (kind[i] == STOMP) {
                    float least = 99;
                    for (int k = 0; k < 4; k++) {
                        float[] p = foot(k, hit[i]);
                        float d = stage.target.distanceXZ(p[0], p[1]);
                        if (d < least) {
                            least = d;
                            leg[i] = k;
                        }
                    }
                    replan();
                    f.sound("entity.polar_bear.warning", c[0], 2, c[1], 4f, 0.5f);
                } else if (kind[i] == TRUNK) {
                    f.sound("item.goat_horn.sound.2", c[0], 4, c[1], 4f, 0.6f);
                    f.notice("The trunk goes up: get close!", 0xFFCC66);
                } else {
                    f.sound("entity.ravager.roar", c[0], 3, c[1], 3f, 0.5f);
                    f.notice("It is sitting down: out from under!", 0x99DDFF);
                }
            }
            int u = t - hit[i];
            if (u < -TELL || u > 14) continue;
            float go = u < 0 ? smooth((u + TELL) / 10f) : 1 - smooth((u - 4) / 10f);
            if (kind[i] == TRUNK) {
                raise = u < 0 ? go : 0;
                if (u >= -1 && u < 9) swing = u;
            } else if (kind[i] == BELLY) {
                sit = u < -5 ? -0.35f * go : u < 0 ? lerp(-0.35f, 1.6f, (u + 5) / 5f) : 1.6f * go;
            } else if (leg[i] >= 0) {
                lifted = leg[i];
                lift = u < -3 ? 1.5f * go : u < 0 ? 1.5f * -u / 3f : 0;
                if (u < 0 && t % 4 == 0) {
                    float[] p = foot(leg[i], hit[i]);
                    f.dust(0xFF5533, p[0], 0.2f, p[1], 10, 1.0f * scale, 1.8f);
                }
            }
            if (u == 0) {
                if (kind[i] == TRUNK) {
                    f.sound("entity.breeze.wind_burst", c[0], 2, c[1], 4f, 0.5f);
                    f.sound("entity.generic.explode", c[0], 1, c[1], 2f, 1.2f);
                    for (int k = 0; k < 24; k++) {
                        double a = Math.PI * 2 * k / 24;
                        f.particle("CLOUD", c[0] + sin(a) * (reach + 1.5f), 1, c[1] + cos(a) * (reach + 1.5f), 6, 1.2f);
                    }
                } else if (kind[i] == BELLY) {
                    thud(f, c[0], c[1]);
                    chill(f, 3, c[0], c[1], 1.7f * scale);
                } else if (leg[i] >= 0) {
                    float[] p = foot(leg[i], hit[i]);
                    thud(f, p[0], p[1]);
                }
            }
        }
        float step = 0.3f * sin(t * 0.25);
        f.bone(body).at(c[0], sink - sit * scale, c[1]).rotY(yaw).scale(scale);
        float hx = sin(yaw) * 2.4f * scale, hz = cos(yaw) * 2.4f * scale;
        f.bone(head).at(c[0] + hx, (4.1f - sit) * scale + sink, c[1] + hz).rotY(yaw).scale(scale);
        f.bone(trunk).at(c[0] + hx + sin(yaw) * 0.9f * scale, (3.9f - sit) * scale + sink,
                c[1] + hz + cos(yaw) * 0.9f * scale).rotY(yaw).rotX(-2.2f * raise).scale(scale);
        for (int i = 0; i < 4; i++) {
            float[] p = foot(i, t);
            float high = i == lifted ? lift : Math.max(0, i % 3 == 0 ? step : -step);
            f.bone(legs[i]).at(p[0], high + sink, p[1]).rotY(yaw).scale(scale, scale * (1 - sit * 0.25f), scale);
        }
        Frame.State flail = f.bone(sweep);
        if (swing > 9) {
            flail.hide();
        } else {
            double a = swing * 0.75;
            flail.at(c[0] + sin(a) * reach, 1.2f, c[1] + cos(a) * reach).rotY(a + Math.PI / 2);
        }
        if (t % 12 == 0) f.sound("entity.ravager.step", c[0], 0.5f, c[1], 3f, 0.5f);
        if (t % 3 == 0) f.particle("SNOWFLAKE", c[0], 2, c[1], 8, 2);
    }
}
