package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A killing cold snap comes again and again, and only a lit brazier's warmth protects. Punch a brazier
 * to light it and stand by the flame; each snap blows that fire out. Icicles rain while you work.
 */
public class LastEmbers extends DodgeScript {
    private static final float RING = 6.5f, WARMTH = 2.6f, YARD = 10;
    private static final int BRAZIERS = 5, SNAP = 6, DROP = 22;

    private int snaps, gap;
    private float turned;
    private final boolean[] lit = new boolean[BRAZIERS];
    private final boolean[] spent = new boolean[BRAZIERS];
    private final Bone[] bowls = new Bone[BRAZIERS], flames = new Bone[BRAZIERS], halos = new Bone[BRAZIERS];
    private final float[][] drops = new float[3][];
    private final Bone[] icicles = new Bone[3], marks = new Bone[3];
    private Bone rim;

    @Override
    protected void build() {
        snaps = Math.round(stage.option("snaps"));
        gap = Math.max(72, Math.round(stage.option("snap-gap") / stage.speed()));
        turned = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < BRAZIERS; i++) {
            Bone bowl = bowls[i] = bone();
            box(bowl, "polished_blackstone", 0, 0.15f, 0, 1.0f, 0.3f, 1.0f);
            box(bowl, "iron_block", 0, 0.65f, 0, 0.3f, 0.8f, 0.3f);
            box(bowl, "polished_blackstone", 0, 1.15f, 0, 1.2f, 0.25f, 1.2f);
            for (int side = 0; side < 4; side++) {
                double a = side * Math.PI / 2;
                box(bowl, "iron_block", sin(a) * 0.56f, 1.4f, cos(a) * 0.56f, 1.2f, 0.3f, 0.14f).rotY(a);
                beam(bowl, "iron_block", sin(a) * 0.5f, 0.1f, cos(a) * 0.5f, sin(a) * 0.15f, 1.0f, cos(a) * 0.15f, 0.12f);
            }
            box(bowl, "coal_block", 0, 1.35f, 0, 0.9f, 0.2f, 0.9f);
            Bone flame = flames[i] = bone();
            box(flame, "shroomlight", 0, 1.75f, 0, 0.55f, 0.6f, 0.55f).rotY(0.5).glow(0xFF8800);
            box(flame, "orange_stained_glass", 0, 2.0f, 0, 0.75f, 0.9f, 0.75f).rotY(1.1).glow(0xFF8800);
            box(flame, "yellow_stained_glass", 0, 2.45f, 0, 0.35f, 0.6f, 0.35f).rotY(0.2).glow(0xFFCC00);
            Bone halo = halos[i] = bone();
            ring(halo, "orange_stained_glass", WARMTH, 24, 0.22f, 0.08f, 0.06f);
        }
        for (int i = 0; i < 3; i++) {
            icicles[i] = bone();
            icicle(icicles[i], 0, 3, 0, 3, 1.1f);
            marks[i] = bone();
            ring(marks[i], "black_concrete", 1.2f, 14, 0.18f, 0.05f, 0.05f);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    private float x(int i) {
        return sin(turned + i * Math.PI * 2 / BRAZIERS) * RING;
    }

    private float z(int i) {
        return cos(turned + i * Math.PI * 2 / BRAZIERS) * RING;
    }

    private int snapAt(int i) {
        return stage.warn() + gap * (i + 1);
    }

    private int nextSnap(int t) {
        for (int i = 0; i < snaps; i++) {
            if (t < snapAt(i) + SNAP) return i;
        }
        return -1;
    }

    @Override
    public int duration() {
        return snapAt(snaps - 1) + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(id.indexOf('_') + 1));
        if (i >= 0 && i < BRAZIERS && !spent[i]) lit[i] = true;
    }

    private boolean warm(float px, float pz) {
        for (int i = 0; i < BRAZIERS; i++) {
            if (lit[i] && length(px - x(i), pz - z(i)) <= WARMTH) return true;
        }
        return false;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        int snap = nextSnap(t);
        for (int i = 0; i < BRAZIERS; i++) {
            f.bone(bowls[i]).at(x(i), -2 * (1 - rise), z(i));
            Frame.State flame = f.bone(flames[i]).at(x(i), 0, z(i)).rotY(t * 0.15)
                    .scale(1, 0.9f + 0.15f * sin(t * 0.7 + i), 1);
            Frame.State halo = f.bone(halos[i]).at(x(i), 0, z(i));
            if (!lit[i]) {
                flame.hide();
                halo.hide();
                if (!spent[i] && t >= stage.warn() && snap >= 0) f.target("fire_" + i, x(i), 1.4f, z(i), 0.7f);
                if (spent[i] && t % 8 == 0) f.particle("SMOKE", x(i), 1.6f, z(i), 4, 0.2f);
            } else if (t % 6 == 0) {
                f.particle("FLAME", x(i), 2.2f, z(i), 4, 0.3f);
                f.sound("block.campfire.crackle", x(i), 1.5f, z(i), 2f, 1);
            }
        }
        if (t == 4) f.notice("Light a brazier and stand by it before the cold snap", 0xFFD060);
        if (snap >= 0 && t >= stage.warn()) {
            int at = snapAt(snap);
            int left = at - t;
            if (left == 40) {
                f.notice("Cold snap coming!", 0x9FE8FF);
                f.sound("entity.breeze.inhale", 0, 3, 0, 4f, 0.5f);
            }
            if (left > 0 && left <= 40 && left % 10 == 0) f.sound("block.note_block.bass", 0, 2, 0, 3f, 0.6f);
            if (left > 0 && left < 24 && t % 2 == 0) frost(f, 0, 3, 0, 40, 6);
            if (left == 0) {
                f.sound("entity.breeze.wind_burst", 0, 1, 0, 4f, 0.5f);
                f.sound("block.glass.break", 0, 1, 0, 4f, 0.5f);
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    frost(f, sin(a) * 4, 1, cos(a) * 4, 12, 2);
                }
            }
            if (left <= 0 && left > -3) {
                for (Actor actor : stage.actors) {
                    if (length(actor.pos.x, actor.pos.z) < YARD + 1 && !warm(actor.pos.x, actor.pos.z)) {
                        f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.02f, 0, 3));
                        chill(f, 6, actor.pos.x, actor.pos.z, 0.5f);
                    }
                }
            }
            if (left == -3) {
                for (int i = 0; i < BRAZIERS; i++) {
                    if (lit[i]) {
                        lit[i] = false;
                        spent[i] = true;
                        f.sound("block.fire.extinguish", x(i), 1.5f, z(i), 3f, 0.8f);
                    } else {
                        spent[i] = false;
                    }
                }
            }
        }
        rain(t, f);
    }

    /** Icicles keep hunting, pausing around each cold snap. */
    private void rain(int t, Frame f) {
        int snap = nextSnap(t);
        for (int k = 0; k < 3; k++) {
            int since = t - stage.warn() - k * 14;
            int phase = Math.floorMod(since, 42);
            // Nothing lands in the last two seconds before a snap: that time is for reaching a fire
            int before = snap < 0 ? 0 : snapAt(snap) - t - DROP;
            if (since >= 0 && phase == 0 && snap >= 0 && (before > 40 || before < -10)) {
                Actor prey = stage.actors.get(Math.floorMod(since / 42 + k, stage.actors.size()));
                drops[k] = new float[]{prey.pos.x, prey.pos.z, t};
            }
            Frame.State ice = f.bone(icicles[k]), mark = f.bone(marks[k]);
            float[] drop = drops[k];
            int fallen = drop == null ? 99 : t - (int) drop[2];
            if (fallen > DROP + 8) {
                ice.hide();
                mark.hide();
                continue;
            }
            float u = clamp01((fallen - DROP + 8) / 8f);
            ice.at(drop[0], 9 - 9 * u * u, drop[1]).scale(smooth(fallen / 6f));
            mark.at(drop[0], 0, drop[1]);
            if (fallen == DROP) {
                shatter(f, drop[0], 0.4f, drop[1]);
                chill(f, 2, drop[0], drop[1], 2);
            }
            if (fallen >= DROP && fallen < DROP + 3) f.hit(new Hit.Circle(drop[0], drop[1], 1.2f, 0, 3));
        }
    }

    /** The icicles already on their way down, as zones. */
    private java.util.List<Hit> falling(int t) {
        java.util.List<Hit> hits = new java.util.ArrayList<>();
        for (float[] drop : drops) {
            if (drop == null) continue;
            int fallen = t - (int) drop[2];
            if (fallen >= DROP && fallen < DROP + 3) hits.add(new Hit.Circle(drop[0], drop[1], 1.2f, 0, 3));
        }
        return hits;
    }

    private boolean under(int t, float px, float pz) {
        for (float[] drop : drops) {
            if (drop == null) continue;
            float left = drop[2] + DROP - t;
            if (left > -3 && left < 6 && length(px - drop[0], pz - drop[1]) < 1.8f) return true;
        }
        return false;
    }

    private Dodger dodger;

    @Override
    public Coach coach(int t, Actor me) {
        int snap = nextSnap(t);
        if (dodger == null) dodger = new Dodger(this::falling, 10);
        Coach dodge = dodger.coach(t, me, fence(t));
        // The snap comes first: nothing lands around it
        boolean snapping = snap >= 0 && Math.abs(snapAt(snap) - t) <= 6;
        if (dodge.x() != null && !snapping) return dodge;
        if (snap < 0) return Coach.NONE;
        // The nearest fire already burning, or else the nearest brazier that can be lit
        int best = -1;
        for (int i = 0; i < BRAZIERS; i++) {
            if (lit[i] && (best < 0 || me.distanceXZ(x(i), z(i)) < me.distanceXZ(x(best), z(best)))) best = i;
        }
        if (best < 0) {
            for (int i = 0; i < BRAZIERS; i++) {
                if (!spent[i] && (best < 0 || me.distanceXZ(x(i), z(i)) < me.distanceXZ(x(best), z(best)))) best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float sx = x(best) * 0.75f, sz = z(best) * 0.75f;
        float dx = sx - me.pos.x, dz = sz - me.pos.z;
        float d = length(dx, dz);
        boolean walk = d > 0.4f && !under(t, me.pos.x + dx / d * Math.min(d, 0.8f), me.pos.z + dz / d * Math.min(d, 0.8f));
        Coach coach = walk ? Coach.run(sx, sz, "Get to a brazier and light it")
                : new Coach(null, null, false, false, false, "Stay in the warmth");
        if (!lit[best] && me.distanceXZ(x(best), z(best)) < 3.8f) coach = coach.striking("fire_" + best);
        return coach;
    }
}
