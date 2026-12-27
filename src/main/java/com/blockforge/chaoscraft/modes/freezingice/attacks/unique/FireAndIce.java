package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A frost oni has swallowed the village's embers and spits them back, mixed with snowballs. Its own fire is
 * the only thing that hurts it: punch the embers home. A snowball punched bursts in your face.
 */
public class FireAndIce extends FrostJob {
    private static final float OX = 0, OY = 3.0f, OZ = 8.6f;

    private int need, shots, flight, rest;
    private boolean[] ember;
    /** Where each shot is aimed, set as it leaves. */
    private float[][] aim;
    private int returned, turnedAt = -100, turnedShot = -1, burst = -1;
    private final float[] turned = new float[3];
    private Bone head, jaw, coal, ball;
    private final Bone[] horns = new Bone[5];

    @Override
    protected void make() {
        need = Math.round(stage.option("returns"));
        shots = need * 2 + 3;
        flight = Math.max(22, Math.round(34 / stage.speed()));
        rest = Math.max(10, Math.round(18 / stage.speed()));
        ember = new boolean[shots];
        aim = new float[shots][];
        int placed = 0;
        while (placed < need + 2) {
            int i = stage.random.nextInt(shots);
            if (!ember[i]) {
                ember[i] = true;
                placed++;
            }
        }
        head = bone();
        box(head, "blue_ice", 0, 0, 0, 3.6f, 2.6f, 1.8f);
        box(head, "packed_ice", 0, 0.2f, 0, 3.0f, 3.2f, 2.0f).rotY(0.1);
        box(head, "light_blue_concrete", 0, 0.55f, -0.95f, 3.0f, 0.5f, 0.4f);
        for (int side = -1; side <= 1; side += 2) {
            box(head, "black_concrete", side * 0.8f, 0.2f, -1.05f, 0.75f, 0.45f, 0.15f);
            box(head, "ochre_froglight", side * 0.75f, 0.2f, -1.14f, 0.3f, 0.3f, 0.1f).glow(0xFFAA00);
            beam(head, "bone_block", side * 1.1f, -0.9f, -1.0f, side * 1.3f, -0.15f, -1.25f, 0.28f);
            beam(head, "packed_ice", side * 1.8f, -0.6f, 0, side * 3.0f, -3.0f, -0.3f, 0.7f);
            box(head, "blue_ice", side * 3.0f, -3.0f, -0.3f, 1.1f, 0.7f, 1.1f);
        }
        jaw = bone();
        box(jaw, "blue_ice", 0, 0, 0, 2.8f, 0.6f, 1.6f);
        for (int i = -3; i <= 3; i++) spike(jaw, i * 0.36f, 0.3f, -0.6f, 0.35f + Math.abs(i % 2) * 0.2f, 0.2f);
        for (int i = 0; i < horns.length; i++) {
            Bone horn = horns[i] = bone();
            float side = (i - 2) * 0.75f;
            spike(horn, side, 1.6f, 0, 1.8f - Math.abs(i - 2) * 0.3f, 0.45f);
        }
        coal = bone();
        orb(coal, "magma_block", 0, 0, 0, 0.42f);
        box(coal, "orange_stained_glass", 0, 0, 0, 0.85f, 0.85f, 0.85f).rotY(0.6);
        ball = bone();
        orb(ball, "snow_block", 0, 0, 0, 0.45f);
    }

    private int launch(int i) {
        return stage.warn() + 6 + i * (flight + rest);
    }

    @Override
    protected int window() {
        return Math.round((6 + shots * (flight + rest) + 20) * stage.speed());
    }

    @Override
    protected String task() {
        return "Punch the embers back into it. Leave the snowballs alone";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    /** The shot in the air, or -1. */
    private int current(int t) {
        for (int i = 0; i < shots; i++) {
            if (aim[i] != null && t >= launch(i) && t <= launch(i) + flight) return i;
        }
        return -1;
    }

    private float[] where(int i, int t) {
        float u = clamp01((t - launch(i)) / (float) flight);
        return new float[]{lerp(OX, aim[i][0], u), lerp(OY, 1.2f, u), lerp(OZ - 1.4f, aim[i][1], u)};
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = current(now);
        if (i < 0 || turnedShot == i || burst == i) return;
        if (id.equals("ember") && ember[i]) {
            System.arraycopy(where(i, now), 0, turned, 0, 3);
            turnedShot = i;
            turnedAt = now;
        } else if (id.equals("snow") && !ember[i]) {
            burst = i;
            fool = by;
        }
    }

    private Actor fool;

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < shots; i++) {
            if (!ember[i] && aim[i] != null && burst != i && t >= launch(i) + flight && t < launch(i) + flight + 3) {
                zones.add(new Hit.Circle(aim[i][0], aim[i][1], 1.5f, 0, 3));
            }
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < shots; i++) {
            if (t != launch(i)) continue;
            Actor prey = stage.actors.get(i % stage.actors.size());
            float ax = prey.pos.x, az = Math.min(prey.pos.z, 4.5f);
            float out = length(ax, az);
            if (out > 8) {
                ax *= 8 / out;
                az *= 8 / out;
            }
            aim[i] = new float[]{ax, az};
            replan();
            f.sound(ember[i] ? "item.firecharge.use" : "entity.snowball.throw", OX, OY, OZ, 4f, 0.6f);
        }
        if (fool != null) {
            ColdKit.bite(f, fool);
            ColdKit.freeze(f, fool, 6);
            shatter(f, fool.pos.x, 1.4f, fool.pos.z);
            fool = null;
        }
        int i = current(t);
        if (i >= 0 && turnedShot != i && burst != i) {
            float[] at = where(i, t);
            // A snowball can be punched too, which is the mistake
            f.target(ember[i] ? "ember" : "snow", at[0], at[1], at[2], 0.9f);
            if (t == launch(i) + flight) {
                if (ember[i]) {
                    f.hit(new Hit.Circle(aim[i][0], aim[i][1], 1.5f, 0, 3));
                    f.particle("LAVA", aim[i][0], 0.8f, aim[i][1], 16, 0.6f);
                } else {
                    shatter(f, aim[i][0], 0.8f, aim[i][1]);
                    chill(f, 4, aim[i][0], aim[i][1], 1.5f);
                }
            }
        }
        if (turnedShot >= 0 && t == turnedAt + 10) {
            returned++;
            f.sound("entity.generic.explode", OX, OY, OZ, 3f, 1.4f);
            f.sound("block.glass.break", OX, OY, OZ, 3f, 0.6f);
            f.particle("LAVA", OX, OY, OZ - 1.2f, 20, 0.8f);
            f.particle("CLOUD", OX, OY + 1, OZ - 1, 30, 1.2f);
            for (Actor actor : stage.actors) ColdKit.warm(f, actor, 6);
        }
    }

    @Override
    protected boolean done() {
        return returned >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float hurt = t - turnedAt >= 10 && t - turnedAt < 20 ? sin(t * 2.3) * 0.2f : 0;
        float slump = succeeded() ? smooth((t - succeededAt()) / 26f) : 0;
        float y = OY - 5 * (1 - rise) - slump * 3.5f;
        f.bone(head).at(OX + hurt, y, OZ).rotZ(slump * 0.4f);
        int i = current(t);
        boolean spitting = i >= 0 && t - launch(i) < 8;
        float nextIn = 99;
        for (int k = 0; k < shots; k++) if (launch(k) > t) nextIn = Math.min(nextIn, launch(k) - t);
        float open = spitting ? 0.7f : nextIn < 10 ? (10 - nextIn) * 0.05f : 0;
        f.bone(jaw).at(OX + hurt, y - 1.55f - open, OZ - 0.3f).rotZ(slump * 0.4f);
        for (int k = 0; k < horns.length; k++) {
            Frame.State horn = f.bone(horns[k]);
            // Each ember sent home breaks a horn off
            if (k < returned * horns.length / need) horn.hide();
            else horn.at(OX + hurt, y, OZ);
        }
        Frame.State fire = f.bone(coal), white = f.bone(ball);
        fire.hide();
        white.hide();
        if (i >= 0 && turnedShot != i && burst != i && !succeeded()) {
            float[] at = where(i, t);
            (ember[i] ? fire : white).at(at[0], at[1], at[2]).rotY(t * 0.6).rotX(t * 0.4);
            if (ember[i]) {
                fire.visible = true;
                f.prop("ember", "item:fire_charge", at[0], at[1] + 0.7f, at[2], 0, 1.3f);
                f.particle("FLAME", at[0], at[1], at[2], 8, 0.25f);
            } else {
                white.visible = true;
                f.particle("ITEM_SNOWBALL", at[0], at[1], at[2], 6, 0.2f);
            }
        }
        if (turnedShot >= 0 && t - turnedAt < 10) {
            float u = (t - turnedAt) / 10f;
            fire.visible = true;
            fire.at(lerp(turned[0], OX, u), lerp(turned[1], OY, u), lerp(turned[2], OZ - 1.2f, u)).rotY(t);
            f.particle("FLAME", fire.pos.x, fire.pos.y, fire.pos.z, 8, 0.2f);
        }
        if (t % 6 == 0) frost(f, OX + sin(t * 0.2) * 2, y - 1.6f, OZ - 1.2f, 6, 0.5f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        int i = current(t);
        if (i < 0 || !ember[i] || turnedShot == i) return Coach.NONE;
        int mine = ColdKit.index(stage, me);
        if (i % stage.actors.size() != mine) return Coach.NONE;
        float[] at = where(i, t);
        Coach coach = Coach.run(aim[i][0], aim[i][1], "Meet the ember").lookingAt(OX, OZ);
        return me.distanceXZ(at[0], at[2]) <= 3.3f ? coach.striking("ember") : coach;
    }
}
