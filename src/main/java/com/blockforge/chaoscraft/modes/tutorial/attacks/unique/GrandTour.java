package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyZone;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The grand tour of the other modes: seven signposts, and one after another each gives a padded taste of
 * what its mode throws at you, chain, moon rocks, doom fire, ice, the devil's eye, yarn and rot.
 */
class GrandTour extends ToyZone {
    private static final float YARD = 9.5f;
    private static final float POSTS = 11f;
    private static final int CHAIN = 0, MOON = 1, DOOM = 2, ICE = 3, EYE = 4, YARN = 5, ROT = 6;
    private static final String[] NAMES = {"Chain: hop the chain", "Blue Moon: out from under the rocks",
            "Doom: duck the fire", "Freezing Ice: step between the spikes", "Devil's Dream: do not look at the eye",
            "Fluffy: out of the yarn's way", "Corruption: off the rot"};
    private static final String[] BANNERS = {"gray_wool", "light_blue_wool", "red_wool", "white_wool",
            "black_wool", "pink_wool", "purple_wool"};

    private int[] order;
    private float[][] aim;
    private int period, wind;
    private Bone[] signs, rocks, spikes;
    private Bone chain, eye, lid, yarn, rot;
    private final float[][] post = new float[7][];
    private final Set<UUID> touched = new HashSet<>();

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        int stops = Math.round(stage.option("stops"));
        period = Math.max(68, Math.round(stage.option("stop-ticks") / stage.speed()));
        wind = 38;
        List<Integer> all = new ArrayList<>(List.of(CHAIN, MOON, DOOM, ICE, EYE, YARN, ROT));
        Collections.shuffle(all, stage.random);
        order = new int[stops];
        for (int i = 0; i < stops; i++) order[i] = all.get(i);
        aim = new float[stops][];
        double base = stage.random.nextDouble() * Math.PI * 2;
        signs = new Bone[7];
        for (int i = 0; i < 7; i++) {
            double a = base + Math.PI * 2 * i / 7;
            post[i] = new float[]{sin(a) * POSTS, cos(a) * POSTS};
            signs[i] = bone();
            signs[i].add(School.box("stripped_oak_log", 0, 1.7f, 0, 0.3f, 3.4f, 0.3f));
            signs[i].add(School.box(BANNERS[i], 0, 3.1f, 0, 1.6f, 1.1f, 0.2f));
            School.sign(signs[i], (char) ('1' + i), 0, 3.1f, -0.16f, 0.18f, "yellow_concrete");
        }
        chain = bone();
        for (int k = -8; k < 8; k++) {
            chain.add(School.box("iron_chain[axis=x]", k + 0.5f, 0.3f, 0, 1f, 0.55f, 0.55f));
        }
        rocks = new Bone[3];
        for (int i = 0; i < rocks.length; i++) {
            rocks[i] = bone();
            for (Part part : Shapes.orb("end_stone", 0.75f)) rocks[i].add(part.ghost());
        }
        spikes = new Bone[2];
        for (int i = 0; i < spikes.length; i++) {
            spikes[i] = bone();
            for (int k = -5; k <= 5; k++) {
                spikes[i].add(School.box("packed_ice", 0, 0.5f, k * 1.7f, 0.7f, 1.0f, 0.7f).rotY(k));
                spikes[i].add(School.box("blue_ice", 0, 1.3f, k * 1.7f, 0.35f, 0.8f, 0.35f).rotY(k));
            }
        }
        eye = bone();
        eye.add(School.box("white_concrete", 0, 0, 0, 2.4f, 1.3f, 0.3f));
        eye.add(School.box("red_concrete", 0, 0, -0.18f, 1.0f, 1.0f, 0.1f).glow(0xFF2020));
        eye.add(School.box("black_concrete", 0, 0, -0.25f, 0.3f, 0.9f, 0.06f));
        lid = bone();
        lid.add(School.box("black_concrete", 0, 0, 0, 2.6f, 0.8f, 0.45f));
        yarn = bone();
        for (Part part : Shapes.orb("pink_wool", 0.95f)) yarn.add(part.ghost());
        yarn.add(School.box("white_wool", 0, 0, 0, 1.95f, 0.18f, 1.45f));
        rot = bone();
        for (Part part : Shapes.disc("warped_wart_block", 1, 0.1f, 0.06f, 4)) rot.add(part.ghost());
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int starts(int i) {
        return stage.warn() - 20 + i * period;
    }

    @Override
    public int duration() {
        return starts(order.length - 1) + wind + 76;
    }

    private float size() {
        return Math.max(0.8f, Math.min(1.3f, stage.size()));
    }

    /** Where the chain or yarn of a stop is, so many ticks after it sets off. */
    private float[] along(int i, int since, float speed) {
        float[] a = aim[i];
        float run = since * speed - 11;
        return new float[]{a[2] * run + a[0] * (1 - Math.abs(a[2])), a[3] * run + a[1] * (1 - Math.abs(a[3]))};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < order.length; i++) {
            int since = t - starts(i) - wind;
            if (aim[i] == null || since < 0 || since > 70) continue;
            float x = aim[i][0];
            float z = aim[i][1];
            switch (order[i]) {
                case CHAIN -> {
                    float run = since * 0.4f - 11;
                    if (run > 11) break;
                    float ax = aim[i][2];
                    float az = aim[i][3];
                    hits.add(new Hit.Lane(ax * run - az * 9, az * run + ax * 9, ax * run + az * 9, az * run - ax * 9,
                            0.5f, 0, 0.55f));
                }
                case MOON -> {
                    if (since >= 3) break;
                    for (int k = -1; k <= 1; k++) {
                        hits.add(new Hit.Circle(x + k * aim[i][2] * 3, z + k * aim[i][3] * 3, 1.3f * size(), 0, 3));
                    }
                }
                case DOOM -> {
                    float radius = since * 0.45f;
                    if (radius <= 22) hits.add(new Hit.Ring(post[DOOM][0], post[DOOM][1], radius, 0.6f, 1.55f, 2.6f));
                }
                case ICE -> {
                    if (since >= 5) break;
                    for (int k = 0; k <= 1; k++) {
                        float sx = x + k * aim[i][2] * 3.4f;
                        hits.add(new Hit.Rect(sx, 0, 0.6f * size(), YARD, 0, 0, 2));
                    }
                }
                case EYE -> {
                    if (since < 14) hits.add(new Hit.Stare(post[EYE][0], post[EYE][1], 0, 0, 14));
                }
                case YARN -> {
                    float[] at = along(i, since, 0.45f);
                    if (since * 0.45f <= 22) hits.add(new Hit.Circle(at[0], at[1], 1.1f * size(), 0, 3));
                }
                default -> {
                    if (since < 24) hits.add(new Hit.Circle(x, z, Math.min(2.4f, 0.8f + since * 0.13f) * size(), 0, 0.6f));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float sink = sunk(t);
        for (int i = 0; i < 7; i++) {
            float bob = 0;
            for (int s = 0; s < order.length; s++) {
                if (order[s] == i && t >= starts(s) && t < starts(s) + period) bob = 0.4f + sin(t * 0.3) * 0.25f;
            }
            f.bone(signs[i]).at(post[i][0], bob - sink, post[i][1]).rotY(Math.atan2(post[i][0], post[i][1]));
        }
        hide(f, chain, lid, yarn, rot);
        for (Bone rock : rocks) f.bone(rock).hide();
        for (Bone spike : spikes) f.bone(spike).hide();
        boolean open = false;
        float ex = post[EYE][0] * 0.95f;
        float ez = post[EYE][1] * 0.95f;
        float eyeYaw = (float) Math.atan2(ex, ez);
        for (int i = 0; i < order.length; i++) {
            int into = t - starts(i);
            if (into == 0) {
                Vector3f p = ahead(stage.target, 8, fence(t));
                int stop = order[i];
                if (stop == CHAIN) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    aim[i] = new float[]{p.x, p.z, sin(a), cos(a)};
                } else if (stop == YARN) {
                    boolean x = stage.random.nextBoolean();
                    aim[i] = new float[]{p.x, p.z, x ? 1 : 0, x ? 0 : 1};
                } else if (stop == MOON) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    aim[i] = new float[]{p.x, p.z, sin(a), cos(a)};
                } else {
                    aim[i] = new float[]{p.x, p.z, p.x > 0 ? -1 : 1, 0};
                }
                replan();
                f.notice(NAMES[stop], 0xFFD84A);
                f.sound("block.note_block.chime", post[stop][0] * 0.6f, 3, post[stop][1] * 0.6f, 5f, 0.7f + stop * 0.15f);
            }
            if (aim[i] == null || into < 0 || into >= period) continue;
            int since = into - wind;
            float x = aim[i][0];
            float z = aim[i][1];
            switch (order[i]) {
                case CHAIN -> {
                    float run = Math.max(0, since) * 0.4f - 11;
                    if (run <= 11) {
                        float yaw = (float) Math.atan2(aim[i][2], aim[i][3]);
                        show(f, chain).at(aim[i][2] * run, 0, aim[i][3] * run).rotY(yaw);
                    }
                }
                case MOON -> {
                    for (int k = -1; k <= 1; k++) {
                        float rx = x + k * aim[i][2] * 3;
                        float rz = z + k * aim[i][3] * 3;
                        if (since < 4) show(f, rocks[k + 1]).at(rx, 0.7f + Math.max(0, -since) * 0.35f, rz).rotY(into * 0.2);
                        if (since == 0) {
                            f.sound("entity.generic.explode", rx, 1, rz, 2f, 1.4f);
                            f.particle("END_ROD", rx, 0.5f, rz, 14, 0.8f);
                        }
                    }
                }
                case DOOM -> {
                    float radius = since * 0.45f;
                    if (since >= 0 && radius <= 22 && t % 2 == 0) {
                        for (int k = 0; k < 64; k++) {
                            double a = Math.PI * 2 * k / 64;
                            float fx = post[DOOM][0] + sin(a) * radius;
                            float fz = post[DOOM][1] + cos(a) * radius;
                            if (Math.hypot(fx, fz) <= YARD + 1) f.particle("FLAME", fx, 1.95f, fz, 2, 0.15f);
                        }
                    }
                    if (since == 0) f.sound("entity.blaze.shoot", post[DOOM][0], 2, post[DOOM][1], 4f, 0.7f);
                }
                case ICE -> {
                    for (int k = 0; k <= 1; k++) {
                        float sx = x + k * aim[i][2] * 3.4f;
                        if (since >= -6 && since < 10) {
                            show(f, spikes[k]).at(sx, -1.7f * (1 - smooth((since + 6) / 6f)), 0);
                        }
                        if (since == 0) f.sound("block.glass.break", sx, 1, z, 3f, 0.6f);
                    }
                }
                case EYE -> {
                    if (since >= -16 && since < 16) {
                        open = true;
                        float wide = smooth((since + 16) / 16f);
                        show(f, eye).at(ex, 4.2f, ez).rotY(eyeYaw).scale(1, Math.max(0.1f, wide), 1);
                        if (since == 0) f.sound("entity.ender_eye.death", ex, 4, ez, 4f, 0.5f);
                    }
                }
                case YARN -> {
                    float[] at = along(i, Math.max(0, since), 0.45f);
                    if (since * 0.45f <= 22) {
                        float yaw = (float) Math.atan2(aim[i][2], aim[i][3]);
                        show(f, yarn).at(at[0], 0.95f, at[1]).rotY(yaw).rotX(since * 0.4);
                        if (since > 0 && t % 4 == 0) f.sound("block.wool.step", at[0], 1, at[1], 2f, 0.7f);
                    }
                }
                default -> {
                    if (since >= -12 && since < 24) {
                        float r = Math.min(2.4f, 0.8f + Math.max(0, since) * 0.13f) * size();
                        show(f, rot).at(x, 0, z).scale(since < 0 ? 0.4f : r, 1, since < 0 ? 0.4f : r);
                        if (t % 4 == 0) f.particle("WARPED_SPORE", x, 0.6f, z, 10, r / 2);
                    }
                }
            }
        }
        if (!open) f.bone(lid).at(ex, 4.2f - sink, ez).rotY(eyeYaw);
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Stare) {
                for (Actor actor : stage.actors) {
                    if (actor.looksAt(post[EYE][0], post[EYE][1], HitMath.STARE_ANGLE)) touched.add(actor.id);
                }
                continue;
            }
            for (Actor actor : stage.actors) {
                if (HitMath.touches(hit, null, actor, List.of())) touched.add(actor.id);
            }
        }
        if (t == duration() - 20) {
            f.notice("Tour over. You have met every mode", 0x80FF80);
            for (Actor actor : stage.actors) {
                if (!touched.contains(actor.id)) LessonJob.star(f, actor);
            }
        }
        cheer(t, f);
    }

    /** A bone that was hidden earlier in the tick, brought back. */
    private static Frame.State show(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }
}
