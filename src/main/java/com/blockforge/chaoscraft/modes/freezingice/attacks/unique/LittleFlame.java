package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The last little flame in the valley has to reach the beacon. Frost faces stand round the ice, and when
 * one draws breath whoever is looking at it is blown cold and the flame goes out: turn your back to it.
 */
public class LittleFlame extends FrostJob {
    private static final int FACES = 4, INHALE = 30, BLOW = 8;
    private static final float ROUND = 12;

    private int need, lit, gap;
    private float turn, hx, hz, bx, bz, x, z;
    private int[] order;
    private UUID holder;
    private final List<float[]> clumps = new ArrayList<>();
    private Bone hearth, candle, flame, beacon, blaze, clump;
    private final Bone[] faces = new Bone[FACES], calm = new Bone[FACES], wild = new Bone[FACES];

    @Override
    protected void make() {
        need = Math.round(stage.option("flames"));
        gap = Math.max(52, Math.round(stage.option("breath-gap") / stage.speed()));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        hx = sin(turn) * 5;
        hz = cos(turn) * 5;
        bx = -sin(turn) * 8;
        bz = -cos(turn) * 8;
        x = hx;
        z = hz;
        order = new int[64];
        int last = -1;
        for (int i = 0; i < order.length; i++) {
            int pick = stage.random.nextInt(FACES);
            if (pick == last) pick = (pick + 1) % FACES;
            order[i] = last = pick;
        }
        hearth = bone();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            box(hearth, "bricks", sin(a) * 0.9f, 0.3f, cos(a) * 0.9f, 0.6f, 0.6f, 0.4f).rotY(a);
        }
        candle = bone();
        box(candle, "quartz_block", 0, 0.25f, 0, 0.24f, 0.5f, 0.24f);
        box(candle, "copper_block", 0, -0.03f, 0, 0.5f, 0.1f, 0.5f);
        flame = bone();
        ColdKit.flames(flame, 0.45f);
        beacon = bone();
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.78;
            beam(beacon, "spruce_log", sin(a) * 1.3f, 0, cos(a) * 1.3f, sin(a) * 0.6f, 3.6f, cos(a) * 0.6f, 0.26f);
        }
        box(beacon, "spruce_planks", 0, 3.7f, 0, 1.6f, 0.22f, 1.6f);
        ring(beacon, "orange_stained_glass", 1.8f, 18, 0.18f, 0.08f, 0.06f);
        blaze = bone();
        ColdKit.flames(blaze, 1.6f);
        for (int i = 0; i < FACES; i++) {
            Bone face = faces[i] = bone();
            box(face, "packed_ice", 0, 2.0f, 0, 3.0f, 3.2f, 1.2f);
            box(face, "blue_ice", 0, 3.5f, 0.35f, 3.2f, 0.5f, 0.9f);
            box(face, "blue_ice", 0, 2.3f, 0.75f, 0.45f, 1.0f, 0.4f);
            box(face, "black_concrete", 0, 1.1f, 0.62f, 1.2f, 0.7f, 0.1f);
            for (int k = -2; k <= 2; k++) icicle(face, k * 0.55f, 0.75f + Math.abs(k) * 0.1f, 0.55f, 0.6f, 0.2f);
            calm[i] = bone();
            wild[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                box(calm[i], "light_blue_concrete", side * 0.75f, 2.85f, 0.65f, 0.55f, 0.18f, 0.1f);
                box(wild[i], "red_concrete", side * 0.75f, 2.85f, 0.68f, 0.65f, 0.55f, 0.1f).glow(0xFF2222);
            }
        }
        clump = bone();
        orb(clump, "snow_block", 0, 0, 0, 0.6f);
    }

    @Override
    protected int window() {
        return Math.round((90 + need * 160) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Carry the flame to the beacon. Turn your back when a face breathes in";
    }

    @Override
    protected float yardRadius() {
        return 14;
    }

    private float fx(int i) {
        return sin(turn + 0.78 + i * Math.PI / 2) * ROUND;
    }

    private float fz(int i) {
        return cos(turn + 0.78 + i * Math.PI / 2) * ROUND;
    }

    private int blowAt(int k) {
        return stage.warn() + INHALE + 6 + k * gap;
    }

    private int breath(int t) {
        for (int k = 0; k < order.length; k++) if (t < blowAt(k) + BLOW) return k;
        return order.length - 1;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        int k = breath(t);
        if (t >= blowAt(k)) zones.add(new Hit.Stare(fx(order[k]), fz(order[k]), 0, 0, 16));
        for (float[] drop : clumps) {
            if (t >= drop[2] && t < drop[2] + 3) zones.add(new Hit.Circle(drop[0], drop[1], 1.2f, 0, 3));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % 46 == 20) {
            Actor prey = ColdKit.coldest(stage);
            clumps.add(new float[]{prey.pos.x, prey.pos.z, t + 32});
            replan();
        }
        Actor carrier = null;
        for (Actor actor : stage.actors) if (actor.id.equals(holder)) carrier = actor;
        if (carrier == null) {
            holder = null;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(x, z) <= 1.3f && actor.air < 1.3f) {
                    holder = actor.id;
                    f.sound("item.firecharge.use", x, 1, z, 2f, 1.6f);
                    break;
                }
            }
            return;
        }
        x = carrier.pos.x;
        z = carrier.pos.z;
        int k = breath(t);
        if (t >= blowAt(k) && carrier.looksAt(fx(order[k]), fz(order[k]), HitMath.STARE_ANGLE)) {
            f.sound("block.fire.extinguish", x, 1, z, 4f, 0.8f);
            f.particle("LARGE_SMOKE", x, 1.6f, z, 14, 0.3f);
            ColdKit.freeze(f, carrier, 6);
            holder = null;
            x = hx;
            z = hz;
            return;
        }
        if (t % 30 == 0) ColdKit.warm(f, carrier, 2);
        if (length(x - bx, z - bz) <= 2.0f) {
            lit++;
            holder = null;
            x = hx;
            z = hz;
            f.sound("item.firecharge.use", bx, 4, bz, 4f, 0.6f);
            f.particle("LAVA", bx, 4, bz, 26, 0.6f);
            ColdKit.warm(f, carrier, 10);
        }
    }

    @Override
    protected boolean done() {
        return lit >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(hearth).at(hx, -0.8f * (1 - rise), hz);
        f.bone(beacon).at(bx, -4 * (1 - rise), bz);
        ColdKit.burn(f, t, blaze, bx, 3.8f, bz, lit == 0 ? 0 : 0.5f + 0.6f * lit / need);
        if (t % 5 == 0 && !succeeded()) f.dust(0xFFAA33, bx, 4.8f, bz, 8, 0.5f, 1.4f);
        if (lit >= need) {
            f.bone(candle).hide();
            f.bone(flame).hide();
        } else {
            boolean held = holder != null;
            float y = held ? 2.3f : 0.65f;
            f.bone(candle).at(x, y - 2 * (1 - rise), z);
            ColdKit.burn(f, t, flame, x, y + 0.45f, z, rise);
        }
        int k = breath(t);
        int left = blowAt(k) - t;
        for (int i = 0; i < FACES; i++) {
            boolean drawing = i == order[k] && left <= INHALE && !succeeded() && t >= stage.warn();
            float face = heading(-fx(i), -fz(i));
            float swell = drawing && left > 0 ? 1 + 0.18f * (INHALE - left) / INHALE : 1;
            float y = -5 * (1 - rise);
            f.bone(faces[i]).at(fx(i), y, fz(i)).rotY(face).scale(swell, swell, 1);
            Frame.State eyes = f.bone(drawing ? wild[i] : calm[i]).at(fx(i), y, fz(i)).rotY(face).scale(swell, swell, 1);
            f.bone(drawing ? calm[i] : wild[i]).hide();
            eyes.visible = true;
        }
        if (!succeeded() && t >= stage.warn()) {
            int i = order[k];
            float sx = fx(i), sz = fz(i);
            if (left == INHALE) {
                f.sound("entity.breeze.inhale", sx * 0.6f, 2, sz * 0.6f, 5f, 0.5f);
                f.notice("A face draws breath: turn away!", 0x9FE8FF);
            }
            if (left > 0 && left <= INHALE && t % 3 == 0) {
                float u = left / (float) INHALE;
                frost(f, sx * (0.7f + 0.25f * u), 1.4f, sz * (0.7f + 0.25f * u), 6, 0.6f);
            }
            if (left <= 0 && left > -BLOW) {
                float u = -left / (float) BLOW;
                for (int m = -2; m <= 2; m++) {
                    float px = sx * (0.9f - 1.4f * u) + cos(turn + 0.78 + i * Math.PI / 2) * m * 2;
                    float pz = sz * (0.9f - 1.4f * u) - sin(turn + 0.78 + i * Math.PI / 2) * m * 2;
                    f.particle("CLOUD", px, 1.3f, pz, 4, 0.6f);
                }
                if (left == 0) f.sound("entity.breeze.wind_burst", 0, 2, 0, 5f, 0.6f);
            }
        }
        float[] drop = clumps.isEmpty() ? null : clumps.getLast();
        int due = drop == null ? 99 : (int) drop[2] - t;
        if (drop == null || due < -4 || succeeded()) f.bone(clump).hide();
        else {
            float u = clamp01(due / 32f);
            f.bone(clump).at(drop[0], 0.5f + 9 * u * u, drop[1]).rotX(t * 0.3);
            if (due == 0) shatter(f, drop[0], 0.5f, drop[1]);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (lit >= need) return Coach.NONE;
        if (holder == null) return Coach.run(x, z, "Take the flame");
        return holder.equals(me.id) ? Coach.run(bx, bz, "To the beacon") : Coach.NONE;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        int k = breath(t);
        int left = blowAt(k) - t;
        if (succeeded() || t >= deadline() || t < stage.warn() || left > 12 || left < -BLOW) return coach;
        return coach.lookingAt(me.pos.x * 2 - fx(order[k]), me.pos.z * 2 - fz(order[k])).saying("Turn your back!");
    }
}
