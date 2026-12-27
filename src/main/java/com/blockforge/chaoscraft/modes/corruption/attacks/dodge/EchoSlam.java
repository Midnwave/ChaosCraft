package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Corrupted fists slam marked rings, one after another. Then the memory echoes: the same slams in the
 * same order, mirrored through the middle of the yard, with no rings. Remember where they went.
 */
public class EchoSlam extends DodgeScript {
    private static final float YARD = 8;
    private static final int MOST = 7;

    private record Slam(int at, float x, float z, boolean echo, int n) {}

    private final Bone[] fists = new Bone[MOST];
    private final Bone[] rings = new Bone[MOST];
    private Bone pivot, border;
    private final List<Slam> slams = new ArrayList<>();
    private final Map<Integer, List<Hit>> table = new HashMap<>();
    private int volleys, each, beat;
    private float radius;
    private Dodger dodger;

    @Override
    protected void build() {
        volleys = Math.round(stage.option("volleys"));
        each = Math.round(stage.option("slams"));
        beat = Math.max(10, Math.round(13 / stage.speed()));
        radius = 2.3f * stage.size();
        for (int i = 0; i < MOST; i++) {
            Bone b = bone();
            b.add(Glitch.box("sculk", 0, 0.9f, 0, 2.2f, 1.6f, 2));
            for (int k = 0; k < 4; k++) {
                b.add(Glitch.box("obsidian", (k - 1.5f) * 0.55f, 0.35f, 0.9f, 0.5f, 0.8f, 0.6f));
                b.add(Glitch.box("crying_obsidian", (k - 1.5f) * 0.55f, 0.1f, -0.2f, 0.45f, 0.3f, 1.2f));
            }
            b.add(Glitch.box("purpur_pillar", 0, 2.9f, -0.2f, 1.2f, 2.4f, 1.2f));
            b.add(Glitch.box("magenta_concrete", 0, 1.8f, 0, 2.3f, 0.2f, 2.1f));
            fists[i] = b;
            rings[i] = bone();
            Glitch.hoop(rings[i], "purple_concrete", radius, 18, 0.18f, 0.08f);
            // Pips on each ring count its place in the order
            for (int k = 0; k <= i; k++) {
                rings[i].add(Glitch.box("sea_lantern", (k - i / 2f) * 0.35f, 0.12f, 0, 0.22f, 0.12f, 0.6f));
            }
        }
        pivot = bone();
        pivot.add(Glitch.box("sea_lantern", 0, 0.5f, 0, 0.5f, 1, 0.5f));
        Glitch.hoop(pivot, "cyan_concrete", 0.8f, 10, 0.14f, 0.07f);
        border = bone();
        Glitch.border(border, fence(0));
        boundary(border);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int volleyLength() {
        return stage.warn() + each * beat * 2 + 34;
    }

    @Override
    public int duration() {
        return 4 + volleys * volleyLength() + 6;
    }

    private void volley(int t) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        for (int i = 0; i < each; i++) {
            if (i > 0) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                x += sin(a) * 3.4f;
                z += cos(a) * 3.4f;
                float d = (float) Math.hypot(x, z);
                if (d > YARD - 1.5f) {
                    x *= (YARD - 1.5f) / d;
                    z *= (YARD - 1.5f) / d;
                }
            }
            add(new Slam(t + stage.warn() + i * beat, x, z, false, i));
            add(new Slam(t + stage.warn() + each * beat + 22 + i * beat, -x, -z, true, i));
        }
        dodger = null;
    }

    private void add(Slam s) {
        slams.add(s);
        for (int t = s.at; t < s.at + 3; t++) {
            table.computeIfAbsent(t, k -> new ArrayList<>()).add(new Hit.Circle(s.x, s.z, radius, 0, 3));
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 12f);
        Glitch.pose(f, border).at(0, -1.6f * (1 - rise), 0);
        Glitch.pose(f, pivot).at(0, 0, 0).rotY(t * 0.05);
        for (Bone b : fists) f.bone(b).hide();
        for (Bone b : rings) f.bone(b).hide();
        int since = t - 4;
        if (since >= 0 && since % volleyLength() == 0 && since / volleyLength() < volleys) volley(t);
        for (Slam s : slams) {
            int to = s.at - t;
            if (to < -8) continue;
            if (!s.echo) {
                if (to <= stage.warn() && to >= 0) {
                    Glitch.pose(f, rings[s.n]).at(s.x, 0, s.z);
                    if (to % 4 == 0) f.warn(new Hit.Circle(s.x, s.z, radius, 0, 1), Glitch.PURPLE);
                }
                if (to == stage.warn() - 1) f.sound("block.note_block.chime", s.x, 1, s.z, 2f, 0.6f + s.n * 0.2f);
            }
            // The echo's fist only renders just before it lands
            if (to <= 12) {
                float drop = smooth((5f - to) / 5f);
                float y = to > 0 ? lerp(5, 0, drop * drop) : to < -4 ? (-4 - to) * 1.2f : 0;
                Glitch.pose(f, fists[s.n]).at(s.x, y, s.z).rotY(Math.atan2(-s.x, -s.z)).scale(stage.size());
            }
            if (to == 0) {
                f.hit(new Hit.Circle(s.x, s.z, radius, 0, 3));
                f.sound("item.mace.smash_ground", s.x, 0, s.z, 2f, 0.6f);
                f.particle("EXPLOSION", s.x, 0.4f, s.z, 3, 1f);
                Glitch.burst(f, s.x, 0.4f, s.z, 1.2f);
            } else if (to < 0 && to >= -2) {
                f.hit(new Hit.Circle(s.x, s.z, radius, 0, 3));
            }
            if (s.echo && to == each * beat) {
                if (s.n == 0) f.sound("entity.illusioner.prepare_mirror", 0, 2, 0, 3f, 0.6f);
            }
        }
        if (since >= 0 && since % volleyLength() == stage.warn() + each * beat) {
            f.notice("ECHO, MIRRORED", Glitch.CYAN);
            f.sound("block.bell.resonate", 0, 2, 0, 3f, 0.7f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (dodger == null) dodger = new Dodger(k -> table.getOrDefault(k, List.of()), 30);
        return dodger.coach(t, me, fence(t)).saying("Remember the order: the echo is mirrored");
    }

    @Override
    public int immunityTicks() {
        return 8;
    }
}
