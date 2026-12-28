package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.chain.attacks.dodge.Steer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The warden rains iron on the whole yard and offers you a bed. The iron coffins close by will keep it
 * off, but each one clips a shackle on whoever shelters in it. The honest way is the lamp-lit alcove, far
 * across the yard, and it moves after every downpour.
 */
public class WardensHospitality extends DodgeScript {
    private static final float ALCOVE = 1.5f, COFFIN = 1.0f, YARD = 10;
    private static final int RAIN = 14;

    private static final class Anvil {
        float x, z;
        int lands;
    }

    private final Bone[] coffin = new Bone[2], lid = new Bone[2];
    private final float[][] bed = new float[2][];
    private final Set<UUID> clipped = new HashSet<>();
    private final List<Anvil> anvils = new ArrayList<>();
    private float[][] alcove;
    private Bone arch, warden;
    private Bone[] rain, falling;
    private int showers, gap, nextAnvil;
    private Steer steer;

    @Override
    protected void build() {
        showers = Math.round(stage.option("showers"));
        gap = Math.max(70, Math.round(stage.option("shower-ticks") / stage.speed()));
        double turned = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 2; i++) {
            double a = turned + Math.PI * i;
            bed[i] = new float[]{sin(a) * 3.6f, cos(a) * 3.6f, (float) a};
            coffin[i] = bone();
            Irons.box(coffin[i], "polished_blackstone", 0, 0.06f, 0, 1.6f, 0.12f, 1.6f);
            Irons.box(coffin[i], "iron_block", 0, 1.35f, 0.72f, 1.5f, 2.6f, 0.16f);
            for (int s = -1; s <= 1; s += 2) {
                Irons.box(coffin[i], "iron_block", s * 0.72f, 1.35f, 0.3f, 0.16f, 2.6f, 0.8f);
                Irons.box(coffin[i], "netherite_block", s * 0.45f, 2.85f, 0.2f, 0.6f, 0.3f, 1.2f).rotZ(-s * 0.5f);
            }
            lid[i] = bone();
            Irons.box(lid[i], "iron_block", 0.66f, 1.35f, 0, 1.32f, 2.6f, 0.14f);
            for (int k = 0; k < 4; k++) Irons.box(lid[i], "netherite_block", 0.66f, 0.5f + k * 0.55f, 0.16f, 0.1f, 0.1f, 0.24f);
        }
        alcove = new float[showers][];
        double a = turned + Math.PI / 2 * (stage.random.nextBoolean() ? 1 : -1);
        for (int k = 0; k < showers; k++) {
            alcove[k] = new float[]{sin(a) * 7.8f, cos(a) * 7.8f, (float) a};
            a += (0.9 + stage.random.nextDouble() * 0.9) * (stage.random.nextBoolean() ? 1 : -1);
        }
        arch = bone();
        for (int s = -1; s <= 1; s += 2) Irons.box(arch, "deepslate_bricks", s * 1.5f, 1.5f, 0.4f, 0.6f, 3, 1.6f);
        Irons.box(arch, "deepslate_tiles", 0, 3.2f, 0.4f, 3.8f, 0.5f, 2.0f);
        Irons.box(arch, "deepslate_bricks", 0, 1.5f, 1.3f, 3.6f, 3, 0.3f);
        Irons.box(arch, "verdant_froglight", 0, 2.75f, -0.3f, 0.5f, 0.4f, 0.5f).glow(0x40FF60);
        Irons.ring(arch, "lime_concrete", ALCOVE, 16, 0.14f, 0.06f, 0.05f);
        warden = bone();
        Irons.warder(warden, 1.3f);
        rain = new Bone[14];
        for (int i = 0; i < rain.length; i++) {
            rain[i] = bone();
            if (i % 2 == 0) Irons.ball(rain[i], 0.45f);
            else Irons.manacle(rain[i], "iron_block", 0.5f);
        }
        falling = new Bone[4];
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            Irons.box(falling[i], "anvil", 0, 0.7f, 0, 1.6f, 1.4f, 1.6f);
        }
        nextAnvil = stage.warn() + 10;
        rail(fence(0));
    }

    private int lands(int k) {
        return stage.warn() + gap * (k + 1) - 6;
    }

    @Override
    public int duration() {
        return lands(showers - 1) + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int current(int t) {
        int k = 0;
        while (k < showers - 1 && t >= lands(k) + 4) k++;
        return k;
    }

    private List<Hit> anvilsAt(int t) {
        List<Hit> out = new ArrayList<>();
        for (Anvil anvil : anvils) {
            if (t >= anvil.lands && t < anvil.lands + 3) out.add(new Hit.Circle(anvil.x, anvil.z, 1.2f, 0, 2.4f));
        }
        return out;
    }

    @Override
    protected void frame(int t, Frame f) {
        int k = current(t);
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -5 * (1 - rise);
        int left = lands(k) - t;
        float[] haven = alcove[k];

        if (t >= nextAnvil && left > 34 && stage.target.distanceXZ(haven[0], haven[1]) > 3) {
            Anvil anvil = new Anvil();
            anvil.x = stage.target.pos.x;
            anvil.z = stage.target.pos.z;
            anvil.lands = t + 28;
            anvils.add(anvil);
            nextAnvil = t + Math.max(14, Math.round(34 / stage.speed()));
        }
        int shown = 0;
        for (Anvil anvil : anvils) {
            int due = anvil.lands - t;
            if (due < -4) continue;
            if (due > 0 && t % 4 == 0) f.warn(new Hit.Circle(anvil.x, anvil.z, 1.2f, 0, 2.4f), 0xFF4030);
            if (due <= 14 && shown < falling.length) {
                f.bone(falling[shown++]).at(anvil.x, Math.max(0, due * 0.6f), anvil.z);
            }
            if (due == 0) f.sound("block.anvil.land", anvil.x, 0, anvil.z, 2f, 0.8f);
        }
        while (shown < falling.length) f.bone(falling[shown++]).hide();
        anvilsAt(t).forEach(f::hit);

        for (int i = 0; i < 2; i++) {
            f.bone(coffin[i]).at(bed[i][0], sink, bed[i][1]).rotY(bed[i][2]);
            boolean shut = left <= 2 && left > -12;
            float yaw = bed[i][2];
            float hx = bed[i][0] - cos(yaw) * 0.66f - sin(yaw) * 0.72f, hz = bed[i][1] + sin(yaw) * 0.66f - cos(yaw) * 0.72f;
            f.bone(lid[i]).at(hx, sink, hz).rotY(yaw + (shut ? 0 : 2.0));
            if (t % 10 == 0 && !shut && t >= stage.warn()) f.dust(0xC060FF, bed[i][0], 3.3f, bed[i][1], 5, 0.3f, 1.3f);
            if (left == 2 && i == 0) f.sound("block.iron_door.close", bed[i][0], 1, bed[i][1], 4f, 0.5f);
        }
        float slide = k == 0 ? 1 : smooth((t - lands(k - 1) - 4) / 16f);
        float ax = k == 0 ? haven[0] : lerp(alcove[k - 1][0], haven[0], slide);
        float az = k == 0 ? haven[1] : lerp(alcove[k - 1][1], haven[1], slide);
        f.bone(arch).at(ax, sink - sin(Math.PI * slide) * 3, az).rotY(Math.atan2(ax, az));
        if (t % 6 == 0 && t >= stage.warn()) f.particle("HAPPY_VILLAGER", haven[0], 1.5f, haven[1], 4, 0.6f);
        double gaze = Math.atan2(haven[0], haven[1]) + Math.PI;
        f.bone(warden).at(sin(gaze) * 11, sink, cos(gaze) * 11).rotY(gaze + Math.PI);

        if (left == 60) {
            f.sound("block.bell.use", 0, 6, 0, 4f, 0.7f);
            f.notice("Take a bed, or take your chances!", 0xC060FF);
        }
        if (left > 0 && left <= 40 && left % 8 == 0) f.sound("block.chain.fall", 0, 8, 0, 4f, 0.6f);
        for (int i = 0; i < rain.length; i++) {
            double a = i * 2.39996 + k;
            float d = 2 + 7 * (float) Math.sqrt((i + 0.5f) / rain.length);
            float x = sin(a) * d, z = cos(a) * d;
            float y = left > RAIN ? 11 + (i % 3) * 0.6f : Math.max(0.4f, left * 0.75f + (i % 3) * 0.6f);
            boolean under = Math.hypot(x - haven[0], z - haven[1]) > ALCOVE + 1
                    && Math.hypot(x - bed[0][0], z - bed[0][1]) > 2 && Math.hypot(x - bed[1][0], z - bed[1][1]) > 2;
            if (t >= stage.warn() && left <= 30 && left > -8 && under) {
                f.bone(rain[i]).at(x, y, z).rotY(t * 0.2 + i).rotZ(i + Math.max(0, left) * 0.1);
            } else {
                f.bone(rain[i]).hide();
            }
        }
        if (left <= 0 && left > -4 && t >= stage.warn()) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(haven[0], haven[1]) <= ALCOVE) continue;
                int in = -1;
                for (int i = 0; i < 2; i++) if (actor.distanceXZ(bed[i][0], bed[i][1]) <= COFFIN) in = i;
                if (in < 0) Irons.catchOut(f, actor);
                else if (clipped.add(actor.id)) {
                    f.affect("shackles", 1, actor.pos.x, actor.pos.z, 0.4f);
                    f.sound("block.iron_trapdoor.close", bed[in][0], 1, bed[in][1], 3f, 0.6f);
                }
            }
        }
        if (left == 0) {
            f.sound("entity.generic.explode", 0, 1, 0, 3f, 0.7f);
            f.sound("block.anvil.land", 0, 1, 0, 3f, 0.4f);
            for (int i = 0; i < 80; i++) {
                double a = i * 2.39996;
                float d = YARD * (float) Math.sqrt((i + 0.5f) / 80);
                float x = sin(a) * d, z = cos(a) * d;
                if (Math.hypot(x - haven[0], z - haven[1]) > ALCOVE + 0.4f) f.particle("CRIT", x, 0.5f, z, 6, 0.4f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (steer == null) steer = new Steer(this::anvilsAt, 28);
        float[] haven = alcove[current(t)];
        Coach job = t < 8 ? Coach.NONE : Coach.run(haven[0], haven[1], "Reach the lamp");
        return steer.steer(t, me, job, leash(t));
    }
}
