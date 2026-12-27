package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

/**
 * A snowy camp night. Toast your marshmallow to golden by the fire while it spits burning embers at you
 * and flares out in rolling rings of flame.
 */
final class MarshmallowToast extends FluffyJob {
    private static final int EMBERS = 4;

    private Bone fire, camp, stick;
    private Bone[] mallow;
    private Bone[] flames;
    private Tasks.Charge toast;
    private float fireX, fireZ;
    private int every, flare, spat;
    private final float[][] ember = new float[EMBERS][];

    @Override
    protected void make() {
        size = stage.size();
        every = beat(stage.option("ember-every"));
        flare = beat(stage.option("flare-every"));
        float turn = stage.random.nextFloat() * 6.28f;
        fireX = sin(turn) * 9.5f;
        fireZ = cos(turn) * 9.5f;
        toast = new Tasks.Charge(sin(turn) * 6.0f, cos(turn) * 6.0f, 2.4f, Math.round(stage.option("toast-ticks")));

        fire = bone();
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            fire.add(FluffyShapes.box("cobblestone", sin(a) * 1.5f, 0.2f, cos(a) * 1.5f, 0.9f, 0.4f, 0.6f).rotY(a));
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * i / 4;
            fire.add(FluffyShapes.box("spruce_log[axis=z]", 0, 0.35f + 0.09f * i, 0, 0.45f, 0.45f, 2.3f).rotY(a));
        }
        flames = new Bone[3];
        String[] glow = {"shroomlight", "orange_stained_glass", "ochre_froglight"};
        for (int i = 0; i < 3; i++) {
            flames[i] = bone();
            flames[i].add(FluffyShapes.box(glow[i], 0, 0.6f, 0, 1.1f - 0.25f * i, 1.2f, 1.1f - 0.25f * i)
                    .rotY(i * 0.5));
            flames[i].add(FluffyShapes.box(glow[i], 0.1f, 1.4f, -0.1f, 0.55f - 0.1f * i, 0.8f, 0.55f - 0.1f * i)
                    .rotY(i * 0.9));
        }
        camp = bone();
        for (int side = -1; side <= 1; side += 2) {
            double a = turn + side * 2.2;
            float x = sin(a) * 10.6f, z = cos(a) * 10.6f;
            // Little tents
            camp.add(FluffyShapes.box(side < 0 ? "red_wool" : "cyan_wool", x - 0.75f, 1.0f, z, 0.2f, 2.6f, 2.6f)
                    .rotZ(-0.65));
            camp.add(FluffyShapes.box(side < 0 ? "red_wool" : "cyan_wool", x + 0.75f, 1.0f, z, 0.2f, 2.6f, 2.6f)
                    .rotZ(0.65));
            FluffyShapes.add(camp, "stripped_spruce_log", x, 2.2f, z, 0.2f, 0.2f, 2.9f);
        }
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            FluffyShapes.ball(camp, "snow_block", sin(a) * 12.6f, 0.1f, cos(a) * 12.6f, 0.7f + (i % 3) * 0.2f);
        }
        stick = bone();
        stick.add(Shapes.beam("stripped_oak_log", new Vector3f(0, -0.9f, -1.0f), new Vector3f(0, 0, 0), 0.14f)
                .ghost());
        mallow = new Bone[3];
        String[] shade = {"white_wool", "yellow_terracotta", "orange_terracotta"};
        for (int i = 0; i < 3; i++) {
            mallow[i] = bone();
            FluffyShapes.add(mallow[i], shade[i], 0, 0, 0, 0.6f, 0.7f, 0.6f);
            FluffyShapes.add(mallow[i], shade[i], 0, 0, 0, 0.72f, 0.5f, 0.72f);
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("toast-ticks") * 2.6f + 200);
    }

    @Override
    protected String task() {
        return "Toast your marshmallow golden";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && toast.update(stage.actors) && t % 10 == 0) {
            f.sound("block.campfire.crackle", toast.x, 1, toast.z, 3f, 0.8f + toast.fraction());
        }
    }

    @Override
    protected boolean done() {
        return toast.full();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(camp).at(0, -4 * (1 - rise), 0);
        f.bone(fire).at(fireX, -1.5f * (1 - rise), fireZ);
        boolean out = succeeded();
        int untilFlare = flare - Math.floorMod(t - stage.warn(), flare);
        float swell = untilFlare < 16 && t >= stage.warn() ? 1 - untilFlare / 16f : 0;
        for (int i = 0; i < 3; i++) {
            Frame.State flame = f.bone(flames[i]).at(fireX, 0.4f, fireZ).rotY(t * 0.1 * (i - 1))
                    .scale(rise * (1 + swell * 0.8f), rise * (1 + swell + sin(t * 0.5 + i * 2) * 0.18f),
                            rise * (1 + swell * 0.8f));
            if (out) flame.scale(0.4f);
        }
        f.bone(stick).at(toast.x, 2.6f, toast.z).rotY((float) Math.atan2(fireX - toast.x, fireZ - toast.z))
                .scale(rise);
        float done = toast.fraction();
        for (int i = 0; i < 3; i++) {
            Frame.State sweet = f.bone(mallow[i]).at(toast.x, 2.6f + sin(t * 0.1) * 0.08f, toast.z)
                    .rotY(t * 0.05).scale(rise);
            if (i != (done < 0.34f ? 0 : done < 0.75f ? 1 : 2)) sweet.hide();
        }
        if (!out && t % 4 == 0) {
            int dots = 26;
            for (int i = 0; i < dots; i++) {
                double a = Math.PI * 2 * i / dots;
                f.dust(i < dots * done ? 0xFFB030 : 0xFFFFFF, toast.x + sin(a) * toast.radius, 0.15f,
                        toast.z + cos(a) * toast.radius, 1, 0, 1.3f);
            }
        }
        for (int i = 0; i < 3; i++) {
            double a = i * 2.1 + Math.atan2(fireX, fireZ) + 1.2;
            float x = fireX + sin(a) * 2.6f, z = fireZ + cos(a) * 2.6f;
            f.prop("pup" + i, "mob:wolf", x, 0, z, (float) Math.atan2(fireX - x, fireZ - z), 1f);
        }
        f.particle("CAMPFIRE_COSY_SMOKE", fireX, 2.2f, fireZ, 2, 0.4f);
        f.particle("FLAME", fireX, 1.2f, fireZ, out ? 1 : 6, 0.5f);
        for (int i = 0; i < 6; i++) {
            f.particle("SNOWFLAKE", sin(t * 0.9 + i * 2.1) * (3 + i), 4 + i % 3, cos(t * 0.7 + i * 1.3) * (3 + i), 3,
                    1.2f);
        }
        if (t % 30 == 0) f.sound("block.campfire.crackle", fireX, 1, fireZ, 3f, 1f);
        if (out) return;

        int since = t - stage.warn();
        if (since >= -16 && (since + 16) % every == 0 && t + 40 < deadline()) {
            Actor who = stage.actors.get(spat % stage.actors.size());
            float[] spot = aim(who, 0.5f);
            int lands = t + 24;
            ember[spat++ % EMBERS] = new float[]{spot[0], spot[1], lands};
            dangers.add(lands, lands + 3, new Hit.Circle(spot[0], spot[1], 1.15f * size, 0, 2));
            f.sound("entity.blaze.shoot", fireX, 2, fireZ, 2f, 1.3f);
        }
        for (int i = 0; i < EMBERS; i++) {
            float[] e = ember[i];
            if (e == null || t > e[2] + 2) continue;
            float gone = clamp01(1 - (e[2] - t) / 24f);
            float x = lerp(fireX, e[0], gone), z = lerp(fireZ, e[1], gone);
            float y = lerp(1.6f, 0.2f, gone) + sin(gone * Math.PI) * 4;
            f.prop("ember" + i, "item:fire_charge", x, y, z, t * 0.5f, 1.8f);
            f.particle("SMOKE", x, y, z, 2, 0.15f);
            if (t == (int) e[2]) {
                f.particle("LAVA", e[0], 0.3f, e[1], 14, 0.6f);
                f.particle("FLAME", e[0], 0.3f, e[1], 30, 0.7f);
                f.sound("entity.generic.burn", e[0], 0, e[1], 2f, 1f);
            }
        }
        if (since >= 0 && since % flare == 0 && since > 0) {
            float pace = 0.3f * stage.speed();
            dangers.add(t, t + (int) (13 / pace),
                    k -> new Hit.Ring(fireX, fireZ, 0.5f + (k - t) * pace, 0.55f * size, 0, 0.55f));
            f.sound("entity.blaze.shoot", fireX, 1, fireZ, 4f, 0.5f);
        }
        for (Hit hit : hazards(t)) {
            if (!(hit instanceof Hit.Ring ring)) continue;
            int dots = Math.min(44, 10 + (int) (ring.radius() * 3));
            for (int i = 0; i < dots; i++) {
                double a = Math.PI * 2 * i / dots;
                float x = ring.x() + sin(a) * ring.radius(), z = ring.z() + cos(a) * ring.radius();
                if (Math.hypot(x, z) < yardRadius()) f.particle("FLAME", x, 0.2f, z, 1, 0.08f);
            }
        }
        if (since >= 0 && untilFlare == 16) f.notice("Flare coming: hop the ring!", 0xFF8030);
    }

    @Override
    protected Coach job(int t, Actor me) {
        float side = stage.actors.indexOf(me) == 0 ? -0.5f : 0.5f;
        if (stage.actors.size() == 1) side = 0;
        return Coach.run(toast.x + side, toast.z, "Toast it!");
    }
}
