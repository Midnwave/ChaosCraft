package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * A wind-up racing car the size of a cart. It steers round toy block towers it can see, but if you hide
 * one behind you and jump aside at the last moment, it ploughs straight into it.
 */
final class WindUpRacer extends FluffyJob {
    private static final float EDGE = 10.5f;
    private static final float TOWERS = 6.5f;

    private enum Phase { TRACK, REV, CHARGE, REST }

    private Bone car, key;
    private Bone[] towers;
    private float[][] spots;
    private boolean[] standing;
    private int[] fellAt;
    private float carX, carZ, heading, dirX, dirZ, fromX, fromZ, runFor, speed, aimX, aimZ, sideX, sideZ;
    private Phase phase = Phase.TRACK;
    private int since, track, rev, charge, crashes, dents, hit = -1;

    @Override
    protected void make() {
        size = stage.size();
        crashes = Math.round(stage.option("crashes"));
        int count = Math.max(crashes, Math.round(stage.option("towers")));
        track = beat(52);
        rev = beat(stage.option("rev-ticks"));
        speed = 0.65f * stage.speed();
        carX = 0;
        carZ = 9.5f;
        heading = (float) Math.PI;
        since = stage.warn() - 20;

        car = bone();
        FluffyShapes.add(car, "red_concrete", 0, 0.85f, 0, 2.2f, 0.8f, 3.2f);
        FluffyShapes.add(car, "red_concrete", 0, 1.55f, -0.5f, 1.7f, 0.7f, 1.4f);
        FluffyShapes.add(car, "light_blue_stained_glass", 0, 1.6f, 0.25f, 1.5f, 0.55f, 0.1f);
        FluffyShapes.add(car, "white_concrete", 0, 1.27f, 0.9f, 0.5f, 0.08f, 1.4f);
        FluffyShapes.add(car, "gray_concrete", 0, 0.65f, 1.68f, 2.3f, 0.35f, 0.25f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(car, "white_concrete", side * 0.6f, 1.05f, 1.63f, 0.6f, 0.6f, 0.12f);
            FluffyShapes.add(car, "black_concrete", side * 0.55f, 1.0f, 1.71f, 0.28f, 0.32f, 0.06f);
            for (int end = -1; end <= 1; end += 2) {
                car.add(FluffyShapes.box("black_concrete", side * 1.2f, 0.5f, end * 1.05f, 0.4f, 0.95f, 0.95f));
                car.add(FluffyShapes.box("black_concrete", side * 1.2f, 0.5f, end * 1.05f, 0.4f, 0.95f, 0.95f)
                        .rotX(Math.PI / 4));
                FluffyShapes.add(car, "yellow_concrete", side * 1.42f, 0.5f, end * 1.05f, 0.06f, 0.35f, 0.35f);
            }
        }
        key = bone();
        FluffyShapes.add(key, "gold_block", 0, 0.45f, 0, 0.25f, 0.9f, 0.25f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ring(key, "gold_block", side * 0.55f, 1.1f, 0, 0.4f, 10, 0.16f, 0.16f);
        }

        String[] colours = {"yellow_concrete", "lime_concrete", "light_blue_concrete", "orange_concrete",
                "magenta_concrete", "cyan_concrete"};
        towers = new Bone[count];
        spots = new float[count][];
        standing = new boolean[count];
        fellAt = new int[count];
        for (int i = 0; i < count; i++) {
            double a = Math.PI / 3 + Math.PI * 4 / 3 * (i + 0.5) / count + (stage.random.nextDouble() - 0.5) * 0.25;
            spots[i] = new float[]{sin(a) * TOWERS, cos(a) * TOWERS};
            standing[i] = true;
            towers[i] = bone();
            for (int level = 0; level < 3; level++) {
                String colour = colours[(i + level) % colours.length];
                towers[i].add(FluffyShapes.box(colour, 0, 0.8f + level * 1.55f, 0, 1.5f, 1.5f, 1.5f).rotY(level * 0.3));
                towers[i].add(FluffyShapes.box("white_concrete", 0, 0.8f + level * 1.55f, 0, 1.56f, 0.7f, 0.25f)
                        .rotY(level * 0.3));
                towers[i].add(FluffyShapes.box("white_concrete", 0, 0.8f + level * 1.55f, 0, 0.25f, 0.7f, 1.56f)
                        .rotY(level * 0.3));
            }
        }
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return crashes * 3 * 140 + 80;
    }

    @Override
    protected String task() {
        return "Crash the racer into " + crashes + (crashes == 1 ? " tower" : " towers");
    }

    @Override
    protected boolean done() {
        return dents >= crashes;
    }

    /** Fixes the charge: straight through the aim point, into a tower behind it or on to the edge. */
    private void lock(int t) {
        float[] at = aim(stage.target, 0.6f);
        aimX = at[0];
        aimZ = at[1];
        fromX = carX;
        fromZ = carZ;
        float dx = aimX - carX, dz = aimZ - carZ, far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        dirX = dx / far;
        dirZ = dz / far;
        heading = (float) Math.atan2(dirX, dirZ);
        float b = carX * dirX + carZ * dirZ;
        float c = carX * carX + carZ * carZ - EDGE * EDGE;
        runFor = Math.max(2, -b + (float) Math.sqrt(Math.max(0, b * b - c)));
        hit = -1;
        for (int i = 0; i < spots.length; i++) {
            if (!standing[i]) continue;
            float tx = spots[i][0] - carX, tz = spots[i][1] - carZ;
            float along = tx * dirX + tz * dirZ;
            float off = Math.abs(tx * dirZ - tz * dirX);
            // It steers round anything it can see: only a tower beyond its target catches it out
            if (off < 1.5f && along > far - 0.3f && along - 1.7f < runFor) {
                runFor = Math.max(1, along - 1.7f);
                hit = i;
            }
        }
        // Step off the line, toward the middle of the yard
        float px = dirZ, pz = -dirX;
        if ((aimX * px + aimZ * pz) > 0) {
            px = -px;
            pz = -pz;
        }
        sideX = aimX + px * 3.4f;
        sideZ = aimZ + pz * 3.4f;
        charge = Math.max(1, (int) Math.ceil(runFor / speed));
        int start = t + rev;
        float reach = runFor, x = fromX, z = fromZ, ux = dirX, uz = dirZ;
        dangers.add(start, start + charge + 1, tick -> {
            float gone = Math.min(reach, (tick - start) * speed);
            return new Hit.Circle(x + ux * gone, z + uz * gone, 1.2f * size, 0, 2.6f);
        });
    }

    @Override
    protected void pose(int t, Frame f) {
        int age = t - since;
        if (!succeeded() && t >= stage.warn() - 20) {
            if (phase == Phase.TRACK) {
                float want = (float) Math.atan2(stage.target.pos.x - carX, stage.target.pos.z - carZ);
                heading = wrap(heading + Math.max(-0.12f, Math.min(0.12f, wrap(want - heading))));
                if (age % 3 == 0) {
                    for (float d = 2; d < 12; d += 1.4f) {
                        float x = carX + sin(heading) * d, z = carZ + cos(heading) * d;
                        if (Math.hypot(x, z) < 11) f.dust(0xFFD23F, x, 0.2f, z, 1, 0, 1.2f);
                    }
                }
                if (age >= track && t >= stage.warn()) {
                    lock(t);
                    phase = Phase.REV;
                    since = t;
                    f.sound("block.note_block.bit", carX, 2, carZ, 3f, 2f);
                }
            } else if (phase == Phase.REV) {
                if (age % 3 == 0) f.particle("LARGE_SMOKE", carX - dirX * 2, 0.5f, carZ - dirZ * 2, 6, 0.3f);
                if (age % 4 == 0) f.sound("block.dispenser.dispense", carX, 1, carZ, 2f, 1.4f + age * 0.02f);
                if (t % 4 == 0) {
                    f.warn(new Hit.Lane(carX, carZ, carX + dirX * runFor, carZ + dirZ * runFor, 2.4f * size, 0, 2.6f),
                            0xFF3030);
                }
                if (age >= rev) {
                    phase = Phase.CHARGE;
                    since = t;
                    f.sound("entity.minecart.riding", carX, 1, carZ, 3f, 1.8f);
                    f.sound("entity.firework_rocket.launch", carX, 1, carZ, 3f, 0.6f);
                }
            } else if (phase == Phase.CHARGE) {
                float gone = Math.min(runFor, age * speed);
                carX = fromX + dirX * gone;
                carZ = fromZ + dirZ * gone;
                f.particle("CRIT", carX - dirX, 0.4f, carZ - dirZ, 6, 0.4f);
                f.particle("CLOUD", carX - dirX * 1.6f, 0.4f, carZ - dirZ * 1.6f, 3, 0.2f);
                if (age >= charge) {
                    phase = Phase.REST;
                    since = t;
                    if (hit >= 0) {
                        standing[hit] = false;
                        fellAt[hit] = t;
                        dents++;
                        float x = spots[hit][0], z = spots[hit][1];
                        f.sound("entity.generic.explode", x, 1, z, 3f, 1.4f);
                        f.sound("block.bamboo_wood.break", x, 1, z, 3f, 0.6f);
                        f.particle("EXPLOSION", x, 1.5f, z, 8, 1.2f);
                        FluffyShapes.confetti(f, x, 2.5f, z, 1.8f, 16);
                        f.notice(dents + " / " + crashes + " crashes", 0x7CFF6B);
                    } else {
                        f.sound("block.note_block.didgeridoo", carX, 1, carZ, 3f, 0.6f);
                    }
                }
            } else if (age >= beat(20)) {
                phase = Phase.TRACK;
                since = t;
            }
        }
        float rise = smooth(t / 16f);
        float spun = succeeded() ? (t - succeededAt()) * 0.3f : 0;
        float shake = phase == Phase.REV ? sin(t * 2.6) * 0.12f : 0;
        float cx = carX + cos(heading) * shake, cz = carZ - sin(heading) * shake;
        f.bone(car).at(cx, -4 * (1 - rise), cz).rotY(heading + spun).rotZ(succeeded() ? Math.min(3.1, spun) : 0);
        float wind = phase == Phase.TRACK ? t * 0.35f : phase == Phase.CHARGE ? -t * 0.8f : t * 0.05f;
        f.bone(key).at(cx - sin(heading) * 1.1f, 1.8f - 4 * (1 - rise), cz - cos(heading) * 1.1f)
                .rotY(heading + wind);
        for (int i = 0; i < towers.length; i++) {
            Frame.State tower = f.bone(towers[i]).at(spots[i][0], -5 * (1 - rise), spots[i][1]);
            if (standing[i]) continue;
            int fallen = t - fellAt[i];
            if (fallen > 20) tower.hide();
            else tower.rotX(Math.min(1.5, fallen * 0.11)).at(spots[i][0], -Math.max(0, fallen - 12) * 0.4f,
                    spots[i][1]);
        }
        if (t == 4) f.sound("block.note_block.xylophone", 0, 2, 9, 3f, 0.8f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (phase == Phase.REV || phase == Phase.CHARGE) return Coach.run(sideX, sideZ, "Jump aside!");
        int best = -1;
        float bestFar = Float.MAX_VALUE, bx = 0, bz = 0;
        for (int i = 0; i < spots.length; i++) {
            if (!standing[i]) continue;
            float dx = carX - spots[i][0], dz = carZ - spots[i][1], far = (float) Math.hypot(dx, dz);
            if (far < 5) continue;
            float x = spots[i][0] + dx / far * 2.3f, z = spots[i][1] + dz / far * 2.3f;
            float away = me.distanceXZ(x, z);
            if (away < bestFar) {
                best = i;
                bestFar = away;
                bx = x;
                bz = z;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(bx, bz, "Put a tower behind you");
    }
}
