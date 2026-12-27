package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A lighthouse rises from the deep and its lamp burns everything it can see. Rocks surface to hide
 * behind, but one of them is rotten and will slide under before the flash. Hop the swell while you wait.
 */
final class DrownedLighthouse extends DodgeScript {
    private static final float TOWER = 12.5f, LAMP = 9.2f;
    private static final int ROCKS = 3, RISE = 14, SINK = 14;

    private final Bone[] rocks = new Bone[ROCKS];
    private final Bone[] cracks = new Bone[ROCKS];
    private Bone tower, lamp, beam;
    private float[][][] spots;
    private int[] rotten;
    private int flashes, charge, round;
    private float ripple;

    @Override
    protected void build() {
        flashes = Math.round(stage.option("flashes"));
        charge = Math.max(38, Math.round(stage.option("charge-ticks") / stage.speed()));
        round = RISE + Math.max(charge, stage.warn()) + SINK;
        ripple = 0.3f * clamp(stage.speed(), 0.8f, 1.3f);
        spots = new float[flashes][ROCKS][];
        rotten = new int[flashes];
        float side = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < flashes; i++) {
            rotten[i] = stage.random.nextInt(ROCKS);
            for (int k = 0; k < ROCKS; k++) {
                // Three lanes of sea: left, right and a far one, never in front of where you begin
                float x = (k == 0 ? -1 : k == 1 ? 1 : side) * (3.2f + stage.random.nextFloat() * 3.3f);
                float z = k == 2 ? -6 + stage.random.nextFloat() * 4 : -1.5f + stage.random.nextFloat() * 6;
                spots[i][k] = new float[]{x, z};
            }
            side = -side;
        }
        float s = stage.size();
        tower = bone();
        for (int i = 0; i < 8; i++) {
            float wide = (3.4f - i * 0.22f) * s;
            String block = i % 2 == 0 ? "white_concrete" : "blue_concrete";
            tower.add(box(block, 0, 0.5f + i, 0, wide, 1, wide));
            tower.add(box(block, 0, 0.5f + i, 0, wide, 0.99f, wide).rotY(PI / 4));
        }
        tower.add(box("dark_prismarine", 0, 8.2f, 0, 2.8f * s, 0.3f, 2.8f * s));
        for (int i = 0; i < 4; i++) {
            float a = PI / 4 + TAU * i / 4;
            tower.add(box("polished_blackstone", sin(a) * 1.3f, LAMP + 0.1f, cos(a) * 1.3f, 0.2f, 1.7f, 0.2f));
        }
        tower.add(box("dark_prismarine", 0, LAMP + 1.1f, 0, 2.7f * s, 0.35f, 2.7f * s));
        tower.add(box("dark_prismarine", 0, LAMP + 1.5f, 0, 1.5f * s, 0.5f, 1.5f * s).rotY(PI / 4));
        lamp = bone();
        orb(lamp, "sea_lantern", 0.75f, 0, 0, 0);
        beam = bone();
        beam.add(box("white_stained_glass", 0, 0, 3, 0.45f, 0.45f, 5.4f));
        beam.add(box("light_blue_stained_glass", 0, 0, 8.5f, 0.9f, 0.9f, 5.6f));
        for (int k = 0; k < ROCKS; k++) {
            rocks[k] = bone();
            rocks[k].add(box("deepslate", 0, 1f, 0, 2.5f * s, 2f, 1.3f));
            rocks[k].add(box("blackstone", -0.2f, 2.3f, 0.05f, 1.9f * s, 1f, 1.1f).rotZ(0.12));
            rocks[k].add(box("prismarine", 0.35f, 3f, 0, 0.9f * s, 0.6f, 0.8f).rotZ(-0.3));
            rocks[k].add(box("dead_tube_coral_block", 0.9f, 0.4f, 0.4f, 1f, 0.8f, 0.9f).rotY(0.5));
            cracks[k] = bone();
            cracks[k].add(box("magma_block", 0, 1.4f, -0.72f, 0.16f, 2.4f, 0.12f).rotZ(0.5));
            cracks[k].add(box("magma_block", 0.4f, 1.8f, -0.72f, 0.12f, 1.4f, 0.12f).rotZ(-0.8));
        }
        rail(fence(0));
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone rock : rocks) {
            if (bone == rock) return true;
        }
        return false;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    @Override
    public int duration() {
        return round * flashes + 30;
    }

    private int flashAt(int i) {
        return i * round + RISE + Math.max(charge, stage.warn());
    }

    /** The swell at a tick: rings rolling out from the foot of the tower. */
    private Hit.Ring swell(int t) {
        int i = t / round;
        int since = t - (i * round + RISE + 12);
        // The sea goes flat just before the flash: a hop would lift your head over the rock
        if (i < flashes && since >= 0 && t < flashAt(i) - 14) {
            float r = 2 + since * ripple;
            if (r < 24) return new Hit.Ring(0, TOWER, r, 0.4f, 0, 0.55f);
        }
        return null;
    }

    @Override
    protected void frame(int t, Frame f) {
        int i = Math.min(flashes - 1, t / round);
        int into = t - i * round;
        float up = smooth(into / (float) RISE) * (1 - smooth((into - (round - SINK)) / (float) SINK));
        int flash = flashAt(i);
        float build = clamp01((t - i * round - RISE) / (float) (flash - i * round - RISE));
        float rise = smooth(t / 24f);
        f.bone(tower).at(0, -12 * (1 - rise), TOWER);
        float pulse = 1 + build * 0.6f + 0.1f * sin(t * (0.2 + build));
        f.bone(lamp).at(0, LAMP - 12 * (1 - rise), TOWER).rotY(t * 0.08).scale(t >= flash && t < flash + 6 ? 2.2f : pulse);
        float sweep = PI + 1.2f * sin(t * 0.05);
        if (t >= flash - 8) sweep = PI;
        f.bone(beam).at(0, LAMP - 12 * (1 - rise), TOWER).rotY(sweep).rotX(0.55);
        for (int k = 0; k < ROCKS; k++) {
            float[] p = spots[i][k];
            float face = heading(p[0], p[1] - TOWER);
            float crumble = k == rotten[i] ? smooth((t - flash + 22) / 14f) : 0;
            float y = -3.6f * (1 - up) - 3.6f * crumble;
            f.bone(rocks[k]).at(p[0], y, p[1]).rotY(face).rotZ(crumble * 0.5);
            if (k == rotten[i] && crumble < 0.9f && up > 0.3f) {
                f.bone(cracks[k]).at(p[0], y, p[1]).rotY(face).rotZ(crumble * 0.5);
                if (t % 3 == 0) f.particle("LARGE_SMOKE", p[0], 2.6f + y, p[1], 4, 0.5f);
            } else f.bone(cracks[k]).hide();
            if (into == 0) f.particle("SPLASH", p[0], 0.4f, p[1], 30, 1.2f);
        }
        if (into == 0 && t < round * flashes) f.sound("entity.player.splash", 0, 1, 0, 3f, 0.5f);
        if (t >= i * round + RISE && t < flash && t % 6 == 0) {
            f.sound("block.note_block.chime", 0, LAMP, TOWER, 5f, 0.6f + build * 1.3f);
            f.particle("END_ROD", 0, LAMP, TOWER - 1.2f, 4 + Math.round(build * 14), 0.9f);
        }
        if (t == flash - 22) f.sound("block.stone.break", spots[i][rotten[i]][0], 1, spots[i][rotten[i]][1], 5f, 0.5f);
        Hit.Ring ring = swell(t);
        if (ring != null) {
            f.hit(ring);
            if (t % 3 == 0) {
                for (int p = 0; p < 36; p++) {
                    float a = TAU * p / 36, x = sin(a) * ring.radius(), z = TOWER + cos(a) * ring.radius();
                    if (Math.hypot(x, z) < 11) f.dust(TIDE, x, 0.25f, z, 1, 0, 1.6f);
                }
            }
        }
        for (int ahead : new int[]{20, 10}) {
            Hit.Ring next = swell(t + ahead);
            if (next != null && t % 4 == 0) f.warn(next, TIDE);
        }
        if (t >= flash && t < flash + 2 && i < flashes) {
            f.hit(new Hit.Gaze(new Vector3f(0, LAMP, TOWER), 0, 0, 14));
        }
        if (t == flash) {
            f.sound("entity.warden.sonic_boom", 0, 4, 4, 4f, 1.5f);
            f.sound("block.beacon.deactivate", 0, 4, 4, 4f, 1.8f);
            f.particle("EXPLOSION_EMITTER", 0, LAMP, TOWER - 1.6f, 2, 0.3f);
            for (int p = 0; p < 40; p++) {
                f.particle("END_ROD", (stage.random.nextFloat() - 0.5f) * 18, 0.4f + stage.random.nextFloat() * 3,
                        (stage.random.nextFloat() - 0.5f) * 18, 2, 0.3f);
            }
        }
        if (t == 2) f.notice("Hide from the lamp. One rock is rotten", SILVER);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = Math.min(flashes - 1, t / round);
        float[] best = null;
        float away = 1000;
        for (int k = 0; k < ROCKS; k++) {
            if (k == rotten[i]) continue;
            float[] p = spots[i][k];
            float dx = p[0], dz = p[1] - TOWER, length = (float) Math.hypot(dx, dz);
            float x = p[0] + dx / length * 1.7f, z = p[1] + dz / length * 1.7f;
            if (Math.hypot(x, z) > 9.7f) continue;
            float far = me.distanceXZ(x, z);
            if (far < away) {
                away = far;
                best = new float[]{x, z};
            }
        }
        boolean jump = false;
        Hit.Ring soon = swell(t + 1);
        if (soon != null && me.air <= 0.001f) {
            Actor probe = new Actor(me.id);
            Hit.Ring now = swell(t);
            for (int k = 0; k <= 2; k++) {
                probe.pos.set(me.pos.x + me.velocity.x * k, 0, me.pos.z + me.velocity.z * k);
                jump |= HitMath.touches(soon, now, probe, List.of());
            }
        }
        if (best == null) return jump ? Coach.jumpNow() : Coach.NONE;
        return new Coach(best[0], best[1], jump, false, true, jump ? "Jump!" : "Get behind a sound rock");
    }
}
