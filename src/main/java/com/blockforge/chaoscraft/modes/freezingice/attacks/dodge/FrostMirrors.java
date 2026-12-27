package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Three tall ice mirrors ring you. A face forms in one of them: when its eyes open you must not be
 * looking at it, and the same moment it fires a lance of frost at where you stood.
 */
public class FrostMirrors extends ZoneScript {
    private static final float RING = 8.5f;

    private int[] which;
    private Vector3f[] aims;
    private float turned;
    private final Bone[] mirrors = new Bone[3], faces = new Bone[3], eyes = new Bone[3];
    private Bone lance;

    @Override
    protected void build() {
        turned = (float) (stage.random.nextDouble() * Math.PI * 2);
        which = new int[Math.round(stage.option("faces"))];
        aims = new Vector3f[which.length];
        for (int i = 0; i < which.length; i++) {
            which[i] = i == 0 ? stage.random.nextInt(3) : (which[i - 1] + 1 + stage.random.nextInt(2)) % 3;
        }
        for (int m = 0; m < 3; m++) {
            Bone mirror = mirrors[m] = bone();
            box(mirror, "light_blue_stained_glass", 0, 2.6f, 0, 2.6f, 4.4f, 0.12f);
            box(mirror, "blue_ice", 0, 2.6f, 0.14f, 2.6f, 4.4f, 0.06f);
            for (int side = -1; side <= 1; side += 2) {
                box(mirror, "quartz_pillar", side * 1.55f, 2.6f, 0, 0.45f, 4.8f, 0.5f);
                box(mirror, "quartz_block", side * 1.55f, 5.2f, 0, 0.7f, 0.35f, 0.7f);
                icicle(mirror, side * 1.55f, 5.05f, -0.35f, 1.1f, 0.22f);
                spike(mirror, side * 1.55f, 5.35f, 0, 1.1f, 0.35f);
            }
            box(mirror, "quartz_block", 0, 5.0f, 0, 3.0f, 0.4f, 0.55f);
            box(mirror, "quartz_block", 0, 0.25f, 0, 3.6f, 0.5f, 0.9f);
            box(mirror, "diamond_block", 0, 5.55f, 0, 0.6f, 0.6f, 0.2f).rotZ(Math.PI / 4);

            Bone face = faces[m] = bone();
            box(face, "black_concrete", -0.5f, 3.4f, -0.12f, 0.65f, 0.5f, 0.06f).rotZ(0.25);
            box(face, "black_concrete", 0.5f, 3.4f, -0.12f, 0.65f, 0.5f, 0.06f).rotZ(-0.25);
            box(face, "black_concrete", 0, 2.75f, -0.12f, 0.18f, 0.45f, 0.06f);
            for (int i = -3; i <= 3; i++) {
                box(face, "black_concrete", i * 0.25f, 1.9f + Math.abs(i % 2) * 0.22f, -0.12f, 0.2f, 0.3f, 0.06f);
            }
            box(face, "white_concrete", 0, 4.2f, -0.1f, 1.7f, 0.12f, 0.04f);
            Bone eye = eyes[m] = bone();
            box(eye, "redstone_block", -0.5f, 3.4f, -0.18f, 0.24f, 0.24f, 0.06f).glow(0xFF2222);
            box(eye, "redstone_block", 0.5f, 3.4f, -0.18f, 0.24f, 0.24f, 0.06f).glow(0xFF2222);
        }
        lance = bone();
        box(lance, "blue_stained_glass", 0, 0.9f, 0.5f, 1.1f, 0.5f, 1);
        box(lance, "packed_ice", 0, 0.9f, 0.5f, 0.4f, 0.9f, 1);
        box(lance, "sea_lantern", 0, 0.9f, 0.5f, 0.18f, 0.18f, 1);
    }

    private float mx(int m) {
        return sin(turned + m * Math.PI * 2 / 3) * RING;
    }

    private float mz(int m) {
        return cos(turned + m * Math.PI * 2 / 3) * RING;
    }

    private int period() {
        return lead() + 24;
    }

    private int startOf(int i) {
        return stage.warn() + i * period();
    }

    @Override
    public int duration() {
        return startOf(which.length) + 12;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 7);
    }

    private Hit lanceZone(int i) {
        int m = which[i];
        float dx = aims[i].x - mx(m), dz = aims[i].z - mz(m);
        float d = Math.max(0.1f, length(dx, dz));
        return new Hit.Lane(mx(m), mz(m), mx(m) + dx / d * 18, mz(m) + dz / d * 18, 1.3f, 0, 3);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < which.length; i++) {
            if (aims[i] == null) continue;
            int open = startOf(i) + lead();
            if (t >= open && t < open + 10) hits.add(new Hit.Stare(mx(which[i]), mz(which[i]), 0, 0, 24));
            if (t >= open + 4 && t < open + 7) hits.add(lanceZone(i));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 22f);
        int now = -1;
        for (int i = 0; i < which.length; i++) {
            if (t == startOf(i)) {
                aims[i] = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
                replan();
                int m = which[i];
                f.sound("entity.illusioner.mirror_move", mx(m), 2, mz(m), 3f, 0.7f);
                f.sound("entity.elder_guardian.ambient", mx(m), 2, mz(m), 1.5f, 1.4f);
            }
            if (t >= startOf(i) && t < startOf(i) + period()) now = i;
        }
        for (int m = 0; m < 3; m++) {
            float yaw = heading(mx(m), mz(m));
            f.bone(mirrors[m]).at(mx(m), -6 * (1 - rise), mz(m)).rotY(yaw);
            boolean active = now >= 0 && which[now] == m;
            int into = active ? t - startOf(now) : 0;
            Frame.State face = f.bone(faces[m]).at(mx(m), 0, mz(m)).rotY(yaw);
            if (!active || into >= lead() + 14) face.hide();
            Frame.State eye = f.bone(eyes[m]).at(mx(m), 0, mz(m)).rotY(yaw);
            if (!active || into < lead() || into >= lead() + 14) eye.hide();
            if (!active) continue;
            if (into < lead() && into % 4 == 0) {
                f.dust(0x66CCFF, mx(m) * 0.95f, 3, mz(m) * 0.95f, 8, 0.8f, 1.6f);
                f.sound("block.amethyst_block.chime", mx(m), 3, mz(m), 2f, 0.5f + into / (float) lead());
            }
            if (into == lead()) {
                f.sound("entity.warden.sonic_boom", mx(m), 3, mz(m), 2f, 1.6f);
                f.particle("FLASH", mx(m) * 0.94f, 3.4f, mz(m) * 0.94f, 1, 0);
            }
        }
        Frame.State beam = f.bone(lance);
        boolean fired = false;
        if (now >= 0) {
            int into = t - startOf(now) - lead();
            if (into >= 4 && into < 10 && lanceZone(now) instanceof Hit.Lane lane) {
                fired = true;
                float len = length(lane.x2() - lane.x1(), lane.z2() - lane.z1());
                beam.at(lane.x1(), 0, lane.z1()).rotY(heading(lane.x2() - lane.x1(), lane.z2() - lane.z1()))
                        .scale(1, 1, len * smooth((into - 3) / 2f));
                if (into == 4) {
                    f.sound("block.glass.break", aims[now].x, 1, aims[now].z, 3f, 0.6f);
                    shatter(f, aims[now].x, 1, aims[now].z);
                    chill(f, 3, aims[now].x, aims[now].z, 3);
                }
            }
        }
        if (!fired) beam.hide();
    }
}
