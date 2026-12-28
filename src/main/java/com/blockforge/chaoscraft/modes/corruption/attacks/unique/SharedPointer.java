package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Your corrupted copy mirrors you through the middle and shares your memory: whatever lands on it lands on
 * you. Only the real falling blocks are drawn, so a safe spot must be clear on your side and on its side.
 */
public class SharedPointer extends DodgeScript {
    private static final float YARD = 8.5f;

    private int volleys, zones, gap, notice;
    private float radius;
    private final Map<Integer, List<Hit>> real = new HashMap<>();
    private final Map<Integer, List<Hit>> both = new HashMap<>();
    private final List<float[]> falling = new ArrayList<>();
    private Bone[] cubes;
    private Bone twin, pillar, green;
    private float[] cure;
    private int cureUntil, cures, given;
    private Dodger dodger;

    @Override
    protected void build() {
        volleys = Math.round(stage.option("volleys"));
        zones = Math.round(stage.option("zones"));
        cures = Math.round(stage.option("cures"));
        radius = stage.option("radius") * stage.size();
        notice = Math.max(34, Math.min(60, stage.warn() + 4));
        gap = Math.max(30, Math.round(stage.option("gap-ticks") / stage.speed()));
        cubes = new Bone[18];
        for (int i = 0; i < cubes.length; i++) {
            cubes[i] = bone();
            Sys.missing(cubes[i], 0, 0.7f, 0, 1.4f);
        }
        twin = bone();
        for (int s = -1; s <= 1; s += 2) {
            twin.add(Sys.box("magenta_stained_glass", s * 0.13f, 0.38f, 0, 0.24f, 0.76f, 0.24f));
            twin.add(Sys.box("cyan_stained_glass", s * 0.37f, 1.1f, 0, 0.22f, 0.7f, 0.22f));
        }
        twin.add(Sys.box("purple_stained_glass", 0, 1.12f, 0, 0.5f, 0.74f, 0.28f));
        twin.add(Sys.box("black_concrete", 0, 1.74f, 0, 0.46f, 0.46f, 0.46f));
        twin.add(Sys.box("sea_lantern", -0.1f, 1.78f, 0.24f, 0.09f, 0.09f, 0.03f));
        twin.add(Sys.box("sea_lantern", 0.1f, 1.78f, 0.24f, 0.09f, 0.09f, 0.03f));
        pillar = bone();
        pillar.add(Sys.box("amethyst_block", 0, 3.4f, 0, 0.6f, 0.6f, 0.6f).rotY(0.78).rotZ(0.78));
        pillar.add(Sys.box("purple_stained_glass", 0, 3.4f, 0, 0.9f, 0.9f, 0.9f).rotX(0.78));
        green = bone();
        Sys.outline(green, "lime_concrete", 0.9f, 0.9f, 0.16f, 0.09f);
        Bone border = bone();
        Sys.border(border, Fence.circle(0, 0, YARD));
        boundary(border);
    }

    private int strike(int v) {
        return 6 + v * gap + notice;
    }

    @Override
    public int duration() {
        return strike(volleys - 1) + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** Would these real zones leave somewhere within reach that is clear on both sides? */
    private boolean escapable(List<float[]> centres, float px, float pz) {
        for (float r = 0; r <= 4.5f; r += 0.5f) {
            for (int i = 0; i < 24; i++) {
                double a = Sys.TAU * i / 24;
                float x = px + sin(a) * r, z = pz + cos(a) * r;
                if (Math.hypot(x, z) > YARD - 0.4f) continue;
                boolean clear = true;
                for (float[] c : centres) {
                    clear &= Sys.dist(x, z, c[0], c[1]) > radius + 0.7f && Sys.dist(-x, -z, c[0], c[1]) > radius + 0.7f;
                }
                if (clear) return true;
            }
        }
        return false;
    }

    private void deal(int v) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        List<float[]> centres = new ArrayList<>();
        // The one that always lands on the twin, so that standing still is no good
        centres.add(new float[]{-px, -pz});
        for (int tries = 0; tries < 60 && centres.size() < zones; tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float far = 1.8f + stage.random.nextFloat() * 3.5f;
            int side = stage.random.nextBoolean() ? 1 : -1;
            float x = side * px + sin(a) * far, z = side * pz + cos(a) * far;
            if (Math.hypot(x, z) > YARD) continue;
            centres.add(new float[]{x, z});
            if (!escapable(centres, px, pz)) centres.remove(centres.size() - 1);
        }
        int at = strike(v);
        List<Hit> seen = new ArrayList<>(), felt = new ArrayList<>();
        for (float[] c : centres) {
            seen.add(new Hit.Circle(c[0], c[1], radius, 0, Sys.ROOF));
            felt.add(new Hit.Circle(c[0], c[1], radius, 0, Sys.ROOF));
            felt.add(new Hit.Circle(-c[0], -c[1], radius, 0, Sys.ROOF));
            falling.add(new float[]{c[0], c[1], at});
        }
        for (int t = at; t < at + 3; t++) {
            real.put(t, seen);
            both.put(t, felt);
        }
        dodger = null;
        if (given < cures && v % Math.max(1, volleys / Math.max(1, cures)) == 0) {
            for (int tries = 0; tries < 20; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float x = px + sin(a) * 3.5f, z = pz + cos(a) * 3.5f;
                if (Math.hypot(x, z) > YARD - 1) continue;
                cure = new float[]{x, z};
                cureUntil = at + 4;
                given++;
                break;
            }
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        if (t >= 6 && (t - 6) % gap == 0 && (t - 6) / gap < volleys) {
            deal((t - 6) / gap);
            f.sound("block.respawn_anchor.charge", 0, 3, 0, 3f, 0.6f);
        }
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        for (Hit hit : both.getOrDefault(t, List.of())) f.hit(hit);
        // Only the real ones are outlined: working out the mirrored ones is the dodge
        if (t % 4 == 0) {
            for (int ahead : new int[]{28, 14}) {
                for (Hit hit : real.getOrDefault(t + ahead, List.of())) {
                    if (f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) f.warn(hit, Sys.VIRUS);
                }
            }
        }
        falling.removeIf(c -> t > c[2] + 8);
        for (int i = 0; i < cubes.length; i++) {
            if (i >= falling.size()) {
                f.bone(cubes[i]).hide();
                continue;
            }
            float[] c = falling.get(i);
            float drop = clamp01((t - (c[2] - 24)) / 24f);
            if (drop <= 0) {
                f.bone(cubes[i]).hide();
                continue;
            }
            float shrink = 1 - smooth((t - c[2] - 3) / 5f);
            Sys.pose(f, cubes[i]).at(c[0], 11 * (1 - drop * drop), c[1]).rotY(t * 0.1).scale(radius * 0.8f * shrink + 0.01f);
            if (t == (int) c[2]) Sys.boom(f, c[0], 0.6f, c[1]);
        }
        float facing = (float) Math.atan2(px, pz);
        Sys.pose(f, twin).at(-px, 0, -pz).rotY(facing).scale(smooth(t / 10f));
        Sys.pose(f, pillar).at(0, 0.15f * sin(t * 0.15), 0).rotY(t * 0.05);
        if (t % 4 == 0) {
            for (float p = 0.1f; p < 1; p += 0.1f) {
                f.dust(Sys.VIRUS, px * (1 - 2 * p), 0.2f, pz * (1 - 2 * p), 1, 0, 0.9f);
            }
        }
        if (t == 4) f.notice("IT SHARES YOUR MEMORY: what hits it hits you", Sys.VIRUS);
        if (cure != null && t < cureUntil) {
            Sys.pose(f, green).at(cure[0], 0, cure[1]);
            if (t % 5 == 0) f.particle("HAPPY_VILLAGER", cure[0], 0.5f, cure[1], 3, 0.5f);
            if (t == cureUntil - 1) f.affect("infection", -1, cure[0], cure[1], 1.2f);
        } else {
            f.bone(green).hide();
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (dodger == null) dodger = new Dodger(k -> both.getOrDefault(k, List.of()), 30);
        return dodger.coach(t, me, leash(t));
    }
}
