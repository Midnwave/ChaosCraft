package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Four furnaces with gargoyle heads rise round the yard and take turns spitting fire charges at the floor.
 * Be where each one is coming down and punch it back into the furnace that threw it, while the others
 * scorch lines across the yard.
 */
public class FurnaceGargoyles extends JailTask {
    private static final float RIM = 10.2f;

    private final Bone[] furnaces = new Bone[4];
    private final Bone[] jaws = new Bone[4];
    private final float[] fx = new float[4], fz = new float[4], face = new float[4];
    private final int[] crackedAt = {-1, -1, -1, -1};
    private Bone mark;
    private Tasks.Volley shot;
    private Strike landing;
    private int thrower = -1, nextShot, nextScorch;
    private float toX, toZ;

    @Override
    protected void make() {
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < 4; i++) {
            double a = turn + Math.PI / 2 * i;
            fx[i] = sin(a) * RIM;
            fz[i] = cos(a) * RIM;
            face[i] = (float) (a + Math.PI);
            Bone b = furnaces[i] = bone();
            Yard.box(b, "polished_blackstone_bricks", 0, 0.4f, 0, 3.2f, 0.8f, 2.4f);
            for (int side = -1; side <= 1; side += 2) {
                Yard.box(b, "deepslate_bricks", side * 1.15f, 2.0f, 0, 0.8f, 2.4f, 1.8f);
                Yard.box(b, "polished_blackstone", side * 1.15f, 3.35f, 0, 0.95f, 0.3f, 2.0f);
            }
            Yard.box(b, "deepslate_tiles", 0, 3.0f, -0.1f, 1.6f, 0.9f, 1.7f);
            Yard.box(b, "black_concrete", 0, 1.7f, -0.45f, 1.5f, 1.8f, 0.8f);
            Yard.part(b, "shroomlight", 0, 1.6f, 0.02f, 1.2f, 0.9f, 0.2f).glow(0xFF7A20);
            for (int bar = -2; bar <= 2; bar += 2) Yard.box(b, "netherite_block", bar * 0.22f, 1.7f, 0.75f, 0.12f, 1.8f, 0.12f);
            // The gargoyle squatting on the lintel
            Yard.box(b, "stone", 0, 3.95f, 0.3f, 1.0f, 0.9f, 0.9f);
            Yard.box(b, "andesite", 0, 3.85f, 0.9f, 0.7f, 0.4f, 0.55f);
            for (int side = -1; side <= 1; side += 2) {
                Yard.part(b, "redstone_block", side * 0.25f, 4.15f, 0.76f, 0.18f, 0.14f, 0.1f).glow(0xFF2A10);
                Yard.part(b, "blackstone", side * 0.55f, 4.6f, 0.2f, 0.2f, 0.7f, 0.2f).rotZ(-side * 0.5);
                Yard.part(b, "cobbled_deepslate", side * 1.0f, 3.9f, -0.2f, 0.9f, 0.9f, 0.18f).rotZ(side * 0.6);
            }
            jaws[i] = bone();
            Yard.box(jaws[i], "andesite", 0, -0.1f, 0.25f, 0.62f, 0.2f, 0.5f);
        }
        mark = bone();
        Yard.ring(mark, "orange_concrete", 1.6f * stage.size(), 20, 0.18f, 0.06f, 0.06f);
        nextShot = stage.warn() + 4;
        nextScorch = stage.warn() + pace(50);
    }

    @Override
    protected int window() {
        return 620;
    }

    @Override
    protected String task() {
        return "Punch the fire charges back into the furnaces!";
    }

    private int need() {
        return Math.round(stage.option("furnaces"));
    }

    private int cracked() {
        int n = 0;
        for (int at : crackedAt) if (at >= 0) n++;
        return n;
    }

    @Override
    protected void work(int t, Frame f) {
        if (shot == null && t >= nextShot) throwAt(t, f);
        if (shot != null) {
            if (shot.update(f, t)) {
                f.sound("entity.generic.explode", toX, 0, toZ, 2f, 1.2f);
                f.particle("LAVA", toX, 0.4f, toZ, 24, 0.9f);
                shot = null;
                nextShot = t + pace(14);
            } else if (shot.returned() > 0) {
                crackedAt[thrower] = t;
                f.sound("entity.generic.explode", fx[thrower], 2, fz[thrower], 3f, 0.7f);
                f.sound("block.deepslate_bricks.break", fx[thrower], 2, fz[thrower], 3f, 0.6f);
                f.particle("EXPLOSION", fx[thrower], 2, fz[thrower], 8, 1.2f);
                shot = null;
                nextShot = t + pace(12);
            }
        }
        if (t >= nextScorch) {
            scorch(t, f);
            nextScorch = t + pace(stage.option("scorch-ticks"));
        }
    }

    private void throwAt(int t, Frame f) {
        int pick = stage.random.nextInt(4);
        for (int i = 0; i < 4; i++) {
            int k = (pick + i) % 4;
            if (crackedAt[k] < 0 && k != thrower) {
                pick = k;
                break;
            }
        }
        thrower = pick;
        // It lobs at a spot a few strides from you, so you have to go and meet it
        Actor who = stage.target;
        double a = stage.random.nextDouble() * Math.PI * 2;
        float r = 3 + stage.random.nextFloat() * 1.5f;
        toX = who.pos.x + sin(a) * r;
        toZ = who.pos.z + cos(a) * r;
        float out = (float) Math.hypot(toX, toZ);
        if (out > 6) {
            toX *= 6 / out;
            toZ *= 6 / out;
        }
        int flight = pace(stage.option("flight-ticks"));
        shot = new Tasks.Volley(fx[thrower] * 0.9f, 2.1f, fz[thrower] * 0.9f, toX, toZ, t, flight, 0);
        landing = new Strike(new Hit.Circle(toX, toZ, 1.6f * stage.size(), 0, 2.4f), t + flight, t + flight + 8, false);
        strikes.add(landing);
        f.sound("entity.blaze.shoot", fx[thrower], 2, fz[thrower], 3f, 0.7f);
        f.particle("FLAME", fx[thrower] * 0.9f, 2, fz[thrower] * 0.9f, 30, 0.6f);
    }

    /** A line of fire from a furnace straight through where you are. */
    private void scorch(int t, Frame f) {
        int from = stage.random.nextInt(4);
        for (int i = 0; i < 4 && crackedAt[from] >= 0; i++) from = (from + 1) % 4;
        float dx = stage.target.pos.x - fx[from], dz = stage.target.pos.z - fz[from];
        float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float x2 = fx[from] + dx / length * 22, z2 = fz[from] + dz / length * 22;
        strike(new Hit.Lane(fx[from], fz[from], x2, z2, 1.3f * stage.size(), 0, 2), t, lead(), 8);
        f.sound("item.firecharge.use", fx[from], 2, fz[from], 3f, 0.6f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals(Tasks.Volley.ID) && shot != null && shot.strike(now)) strikes.remove(landing);
    }

    @Override
    protected boolean done() {
        return cracked() >= need();
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        for (int i = 0; i < 4; i++) {
            int broke = crackedAt[i] < 0 ? -1 : t - crackedAt[i];
            float sink = broke < 0 ? 0 : smooth(broke / 30f);
            f.bone(furnaces[i]).at(fx[i], -5 * (1 - rise) - 1.4f * sink, fz[i]).rotY(face[i]).rotZ(0.22 * sink);
            boolean throwing = shot != null && thrower == i && !shot.returning();
            float jaw = throwing ? 0.35f : broke >= 0 ? 0.3f : 0;
            f.bone(jaws[i]).at(fx[i] + sin(face[i]) * 0.65f, 3.6f - jaw - 5 * (1 - rise) - 1.4f * sink,
                    fz[i] + cos(face[i]) * 0.65f).rotY(face[i]).rotX(jaw);
            if (crackedAt[i] < 0) {
                f.prop("blaze" + i, "mob:blaze", fx[i], 4.7f - 5 * (1 - rise), fz[i], face[i], 0.9f);
                if (t % 5 == 0) f.particle("FLAME", fx[i] + sin(face[i]), 1.6f, fz[i] + cos(face[i]), 4, 0.35f);
            } else if (t % 6 == 0) {
                f.particle("CAMPFIRE_COSY_SMOKE", fx[i], 3.2f, fz[i], 2, 0.6f);
                f.particle("SMOKE", fx[i], 1.5f, fz[i], 8, 0.8f);
            }
        }
        if (shot != null && !succeeded()) {
            float[] at = shot.at(t);
            f.prop("charge", "item:fire_charge", at[0], at[1], at[2], t * 0.4f, 2.2f);
            f.particle("FLAME", at[0], at[1], at[2], 8, 0.25f);
            f.particle("SMOKE", at[0], at[1], at[2], 3, 0.2f);
            if (shot.returning()) f.bone(mark).hide();
            else f.bone(mark).at(toX, 0, toZ).rotY(t * 0.08);
        } else {
            f.bone(mark).hide();
        }
        // The burnt patches go on glowing where a line or a charge came down
        if (t % 4 == 0) {
            for (Strike strike : strikes) {
                if (t < strike.from || t > strike.from + 24) continue;
                if (strike.zone instanceof Hit.Lane lane) {
                    for (int k = 0; k <= 14; k++) {
                        float u = k / 14f;
                        f.particle("FLAME", lerp(lane.x1(), lane.x2(), u), 0.3f, lerp(lane.z1(), lane.z2(), u), 3, 0.35f);
                    }
                } else if (strike.zone instanceof Hit.Circle circle && t < strike.from + 12) {
                    f.particle("FLAME", circle.x(), 0.3f, circle.z(), 20, 1);
                }
            }
        }
        if (t == 0) f.sound("block.blastfurnace.fire_crackle", 0, 2, 0, 3f, 0.5f);
        if (t % 30 == 0) f.sound("block.furnace.fire_crackle", 0, 1, 0, 3f, 0.7f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (shot == null) return Coach.NONE;
        return shot.coach(me, t, "Punch it back!");
    }
}
