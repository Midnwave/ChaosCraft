package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The village well has gone bad and is about to boil over. Carry each vial of antidote to it while the
 * black roots it has grown sweep round the floor like the hands of a clock.
 */
public class CarrionWell extends BlightJob {
    private static final float WZ = 5;

    private Tasks.Carry[] vials;
    private Bone well, water, roof, mound;
    private Bone[] arms;
    private int trips, count, at, lastDelivery = -100;
    private float omega, start;

    @Override
    protected void make() {
        trips = Math.round(stage.option("vials"));
        count = Math.round(stage.option("roots"));
        omega = 0.055f * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        start = stage.random.nextFloat() * 6.283f;
        vials = new Tasks.Carry[trips];
        for (int i = 0; i < trips; i++) {
            double a = Math.PI + (i % 2 == 0 ? 1 : -1) * (0.35 + stage.random.nextDouble() * 0.9);
            vials[i] = new Tasks.Carry(sin(a) * 8f, cos(a) * 8f, 0, WZ);
        }

        well = bone();
        for (int course = 0; course < 3; course++) {
            for (int i = 0; i < 12; i++) {
                double a = Math.PI / 6 * i + course * 0.26;
                String block = (i + course) % 4 == 0 ? "sculk" : (i + course) % 3 == 0 ? "cobblestone" : "mossy_cobblestone";
                well.add(Rot.box(block, sin(a) * 1.55f, 0.22f + course * 0.42f, cos(a) * 1.55f, 0.82f, 0.42f, 0.4f).rotY(a));
            }
        }
        roof = bone();
        for (int side = -1; side <= 1; side += 2) {
            roof.add(Rot.beam("stripped_dark_oak_log", side * 1.6f, 1.2f, 0, side * 1.6f, 3.9f, 0, 0.3f));
            for (int k = 0; k < 4; k++) {
                roof.add(Rot.box(k % 2 == 0 ? "dark_oak_planks" : "warped_planks", 0, 4.7f - k * 0.28f, side * (0.2f + k * 0.42f),
                        4.2f - k * 0.05f, 0.18f, 0.5f));
            }
        }
        roof.add(Rot.box("dark_oak_log[axis=x]", 0, 3.4f, 0, 3.4f, 0.24f, 0.24f));
        roof.add(Rot.box("iron_chain[axis=y]", 0.2f, 2.5f, 0, 0.14f, 1.7f, 0.14f));
        roof.add(Rot.box("cauldron", 0.2f, 1.5f, 0, 0.6f, 0.5f, 0.6f));
        water = bone();
        Rot.disc(water, "black_concrete", 1.4f, 0.12f, 0);
        water.add(Rot.box("sculk_vein[down=true]", 0, 0.09f, 0, 1.8f, 0.04f, 1.8f));
        mound = bone();
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i + 0.2;
            mound.add(Rot.beam("muddy_mangrove_roots", sin(a) * 1.7f, 0.5f, cos(a) * 1.7f,
                    sin(a) * 2.7f, 0.02f, cos(a) * 2.7f, 0.4f));
        }

        arms = new Bone[count];
        for (int k = 0; k < count; k++) {
            arms[k] = bone();
            for (int i = 0; i < 8; i++) {
                float z = 3.2f + i * 1.45f;
                float thick = 0.42f - i * 0.025f;
                arms[k].add(Rot.box(i % 2 == 0 ? "sculk" : "black_concrete", i % 2 == 0 ? 0.08f : -0.08f, 0.24f, z,
                        thick, thick, 1.5f));
                if (i % 2 == 1) arms[k].add(Rot.box("crying_obsidian", 0, 0.45f, z, 0.14f, 0.22f, 0.14f).rotX(0.6));
            }
        }
        for (int t = stage.warn() + 12; t < deadline(); t++) {
            for (int k = 0; k < count; k++) {
                float a = angle(k, t);
                plan(t, 1, new Hit.Lane(sin(a) * 2.9f, WZ + cos(a) * 2.9f, sin(a) * 14f, WZ + cos(a) * 14f,
                        0.4f, 0, 0.4f));
            }
        }
    }

    private float angle(int arm, int t) {
        return start + (t - stage.warn()) * omega + (float) (2 * Math.PI * arm / count);
    }

    @Override
    protected int window() {
        return 140 + trips * 160;
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected String task() {
        return "Carry the antidote to the well. Hop the roots.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (at >= trips) return;
        boolean held = vials[at].held();
        vials[at].update(stage.actors);
        if (!held && vials[at].held()) f.sound("item.bottle.fill", vials[at].x(), 1, vials[at].z(), 2f, 1.2f);
        if (vials[at].delivered()) {
            at++;
            lastDelivery = t;
            f.sound("item.bottle.empty", 0, 2, WZ, 3f, 0.8f);
            f.sound("block.fire.extinguish", 0, 1, WZ, 2f, 0.7f);
            f.particle("SPLASH", 0, 1.6f, WZ, 60, 1.2f);
            f.particle("HAPPY_VILLAGER", 0, 2, WZ, 20, 1.4f);
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 20f);
        float sink = -5 * (1 - rise);
        Rot.pose(f, well).at(0, sink, WZ);
        Rot.pose(f, roof).at(0, sink, WZ).rotZ(0.02 * sin(t * 0.1));
        Rot.pose(f, mound).at(0, sink * 0.3f, WZ);
        float boil = succeeded() ? 1 - smooth((t - succeededAt()) / 20f) : urgency() * (1 - 0.3f * at);
        Rot.pose(f, water).at(0, 0.35f + 0.95f * Math.max(0, boil) + 0.03f * sin(t * 0.7) + sink, WZ)
                .rotY(t * 0.03);
        for (int k = 0; k < count; k++) {
            float grow = smooth((t - stage.warn()) / 12f) * (succeeded() ? 1 - smooth((t - succeededAt()) / 10f) : 1);
            if (grow < 0.02f) f.bone(arms[k]).hide();
            else Rot.pose(f, arms[k]).at(0, 0, WZ).rotY(angle(k, t)).scale(1, 1, grow);
            if (t % 5 == 0 && grow > 0.9f) {
                float a = angle(k, t);
                f.particle("SQUID_INK", sin(a) * 6, 0.3f, WZ + cos(a) * 6, 2, 0.2f);
            }
        }
        if (at < trips && !succeeded()) {
            Tasks.Carry vial = vials[at];
            float y = vial.held() ? 2.3f : 0.7f + 0.15f * sin(t * 0.15);
            f.prop("vial", "item:honey_bottle", vial.x(), y, vial.z(), t * 0.1f, 1.3f);
            f.dust(Rot.AMBER, vial.x(), y, vial.z(), 3, 0.3f, 1f);
            if (!vial.held() && t % 4 == 0) Rot.ringDust(f, Rot.AMBER, vial.x(), vial.z(), 1.2f, 0.1f, 10);
        }
        if (!succeeded()) {
            if (t % 4 == 0) f.particle("BUBBLE_POP", 0, 1.3f, WZ, 6, 0.8f);
            if (t % 25 == 0) f.sound("block.lava.pop", 0, 1, WZ, 2.5f, 0.5f);
            if (t % 6 == 0) f.particle("LARGE_SMOKE", 0, 1.8f, WZ, 2, 0.5f);
        }
        if (t == lastDelivery + 6) f.sound("block.beacon.power_select", 0, 2, WZ, 2f, 1.4f);
        if (t == 1) f.sound("block.sculk_shrieker.shriek", 0, 2, WZ, 2f, 0.7f);
    }

    @Override
    protected boolean done() {
        return at >= trips;
    }

    @Override
    protected Coach job(int t, Actor me) {
        return at >= trips ? Coach.NONE : vials[at].coach(me, "Take the vial", "Pour it down the well");
    }
}
