package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The floor of a sweet factory: four conveyor belts running opposite ways, crates of rock candy riding
 * them and a giant press that stamps wherever you are standing.
 */
public class CandyFactory extends ZoneScript {
    private static final float[] LANE = {-3.75f, -1.25f, 1.25f, 3.75f};
    private static final float HALF_X = 5;
    private static final float HALF_Z = 8;
    private static final float RUN = 10;

    private record Crate(int lane, int from) {}

    private record Stamp(int from, int hit, float x, float z) {}

    private final List<Crate> crates = new ArrayList<>();
    private final List<Stamp> stamps = new ArrayList<>();
    private Bone frame, fence;
    private Bone[] arrows, boxes, presses, rods;
    private int active, way, nextCrate, nextStamp, made;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        active = Math.round(stage.option("active-ticks"));
        way = stage.random.nextBoolean() ? 1 : -1;
        nextCrate = stage.warn() - 24;
        nextStamp = stage.warn() + 6;
        frame = bone();
        for (int i = 0; i < 4; i++) {
            FluffyShapes.add(frame, "gray_concrete", LANE[i], 0.02f, 0, 2.3f, 0.04f, HALF_Z * 2);
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(frame, "iron_block", LANE[i], 0.25f, side * (HALF_Z + 0.3f), 2.3f, 0.5f, 0.5f);
                // A hatch the crates come out of
                FluffyShapes.add(frame, i % 2 == 0 ? "pink_concrete" : "light_blue_concrete", LANE[i], 2.2f,
                        side * (RUN + 0.3f), 2.3f, 1.2f, 0.8f);
                FluffyShapes.add(frame, "black_concrete", LANE[i], 0.8f, side * (RUN + 0.3f), 1.7f, 1.6f, 0.4f);
            }
        }
        for (int i = 0; i <= 4; i++) {
            FluffyShapes.add(frame, "polished_andesite", -HALF_X + i * 2.5f, 0.09f, 0, 0.14f, 0.18f, HALF_Z * 2);
        }
        arrows = new Bone[4];
        for (int i = 0; i < 4; i++) {
            arrows[i] = bone();
            for (int k = -3; k <= 3; k++) {
                for (int side = -1; side <= 1; side += 2) {
                    arrows[i].add(FluffyShapes.box("yellow_concrete", side * 0.38f, 0.06f, k * 2.2f, 0.9f, 0.02f, 0.24f)
                            .rotY(side * 0.6));
                }
            }
        }
        boxes = new Bone[14];
        String[] wraps = {"red_concrete", "lime_concrete", "magenta_concrete", "orange_concrete"};
        for (int i = 0; i < boxes.length; i++) {
            boxes[i] = bone();
            FluffyShapes.gift(boxes[i], null, 1.75f, wraps[i % 4], "white_concrete");
        }
        presses = new Bone[3];
        rods = new Bone[3];
        for (int i = 0; i < 3; i++) {
            presses[i] = bone();
            FluffyShapes.disc(presses[i], "red_concrete", 0, 0.45f, 0, 1.45f * size, 0.6f);
            FluffyShapes.disc(presses[i], "white_concrete", 0, 0.1f, 0, 1.3f * size, 0.14f);
            FluffyShapes.disc(presses[i], "iron_block", 0, 1.0f, 0, 0.9f * size, 0.5f);
            rods[i] = bone().add(FluffyShapes.box("polished_andesite", 0, 2.5f, 0, 0.6f, 3, 0.6f));
            FluffyShapes.add(rods[i], "gray_concrete", 0, 4.3f, 0, 1.6f, 0.6f, 1.6f);
        }
        fence = bone();
        FluffyShapes.candyFenceBox(fence, HALF_X + 0.4f, HALF_Z);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF_X, HALF_Z);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 30;
    }

    private float speed() {
        return Math.min(0.24f, 0.17f * stage.speed());
    }

    /** Half way through, every belt throws itself into reverse. */
    private int turnAt() {
        return stage.warn() + active / 2 + 16;
    }

    private int way(int lane, int t) {
        return (lane % 2 == 0 ? way : -way) * (t < turnAt() ? 1 : -1);
    }

    private float z(Crate crate, int t) {
        if (t < crate.from()) return Float.NaN;
        int sign = way(crate.lane(), crate.from());
        int turn = turnAt();
        int ticks = crate.from() < turn && t > turn ? (turn - crate.from()) - (t - turn) : t - crate.from();
        float z = (-RUN + ticks * speed()) * sign;
        return Math.abs(z) > RUN + 0.01f ? Float.NaN : z;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Crate crate : crates) {
            float z = z(crate, t);
            if (!Float.isNaN(z)) {
                hits.add(new Hit.Rect(LANE[crate.lane()], z, 0.98f, 0.9f, 0, 0, 1.9f));
            }
        }
        for (Stamp stamp : stamps) {
            if (t >= stamp.hit() && t <= stamp.hit() + 2) {
                hits.add(new Hit.Circle(stamp.x(), stamp.z(), 1.45f * size, 0, 3));
            }
        }
        return hits;
    }

    /** Tries a spread of spots and takes the one that stays clear longest for the walk there. */
    @Override
    @SuppressWarnings("unchecked")
    public Coach coach(int t, Actor me) {
        List<Hit>[] ahead = new List[34];
        for (int k = 0; k < ahead.length; k++) ahead[k] = danger(t + k);
        float[] offsets = {0, -1.2f, 1.2f, -2.5f, 2.5f, -4, 4, -6, 6};
        float bestX = me.pos.x, bestZ = me.pos.z, best = -1;
        for (float dz : offsets) {
            for (float cx = -4.5f; cx <= 4.5f; cx += 0.5f) {
                float cz = Math.max(-HALF_Z + 0.2f, Math.min(HALF_Z - 0.2f, me.pos.z + dz));
                float x = me.pos.x, z = me.pos.z;
                int clear = 0;
                for (; clear < ahead.length; clear++) {
                    float toX = cx - x, toZ = cz - z, far = (float) Math.hypot(toX, toZ);
                    if (far > Sim.SPRINT) {
                        x += toX / far * Sim.SPRINT;
                        z += toZ / far * Sim.SPRINT;
                        // The belt underfoot adds its own drift
                        int lane = (int) Math.floor((x + HALF_X) / 2.5f);
                        if (lane >= 0 && lane < 4) z += way(lane, t + clear) * 0.05f;
                    } else {
                        x = cx;
                        z = cz;
                    }
                    if (touched(ahead[clear], x, z)) break;
                }
                float score = clear * 100 - (float) Math.hypot(cx - me.pos.x, cz - me.pos.z) - Math.abs(cz) * 0.8f;
                if (score > best) {
                    best = score;
                    bestX = cx;
                    bestZ = cz;
                }
            }
        }
        return Coach.run(bestX, bestZ, "Weave through!");
    }

    private static boolean touched(List<Hit> hits, float x, float z) {
        float body = 0.45f;
        for (Hit hit : hits) {
            if (hit instanceof Hit.Rect r && Math.abs(x - r.x()) < r.halfX() + body && Math.abs(z - r.z()) < r.halfZ() + body) {
                return true;
            }
            if (hit instanceof Hit.Circle c && Math.hypot(x - c.x(), z - c.z()) < c.radius() + body) return true;
        }
        return false;
    }

    @Override
    protected void show(int t, Frame f) {
        int warn = stage.warn();
        boolean running = t < warn + active;
        if (running && t >= nextCrate) {
            // Crates favour the belts somebody is standing on
            Actor prey = stage.actors.get(made % stage.actors.size());
            int lane = stage.random.nextInt(4);
            if (made % 2 == 0) lane = Math.max(0, Math.min(3, (int) Math.floor((prey.pos.x + HALF_X) / 2.5f)));
            crates.add(new Crate(lane, t));
            made++;
            nextCrate = t + Math.max(11, Math.round(14 / stage.speed()));
            replan();
        }
        if (running && t >= nextStamp && t >= warn) {
            Actor prey = stage.actors.get(stamps.size() % stage.actors.size());
            stamps.add(new Stamp(t, t + Math.max(22, Math.round(26 / stage.speed())), prey.pos.x, prey.pos.z));
            nextStamp = t + Math.max(34, Math.round(42 / stage.speed()));
            replan();
        }

        float rise = smooth(t / 16f);
        f.bone(frame).at(0, -3.5f * (1 - rise), 0);
        for (int i = 0; i < 4; i++) {
            float shift = (float) (Math.floorMod(Math.round(t * speed() * 100), 220) / 100.0) * way(i, t);
            Frame.State marks = f.bone(arrows[i]).at(LANE[i], 0, shift);
            if (way(i, t) < 0) marks.rotY(Math.PI);
            if (t < 10) marks.hide();
        }
        boolean[] used = new boolean[boxes.length];
        for (int i = 0; i < crates.size(); i++) {
            float z = z(crates.get(i), t);
            if (Float.isNaN(z)) continue;
            int slot = i % boxes.length;
            used[slot] = true;
            Frame.State box = f.bone(boxes[slot]).at(LANE[crates.get(i).lane()], 0, z);
            if (Math.abs(z) < HALF_Z) box.danger();
        }
        for (int i = 0; i < boxes.length; i++) if (!used[i]) f.bone(boxes[i]).hide();

        boolean[] pressing = new boolean[3];
        for (int i = 0; i < stamps.size(); i++) {
            Stamp stamp = stamps.get(i);
            if (t > stamp.hit() + 14) continue;
            int slot = i % 3;
            pressing[slot] = true;
            int left = stamp.hit() - t;
            float y = left > 8 ? 5.5f : left > 0 ? 5.5f * left / 8f : t - stamp.hit() < 6 ? 0 : (t - stamp.hit() - 6) * 0.7f;
            float shake = left > 8 && left < 16 ? sin(t * 2.6) * 0.12f : 0;
            Frame.State head = f.bone(presses[slot]).at(stamp.x() + shake, y, stamp.z());
            if (left > 0) head.danger();
            f.bone(rods[slot]).at(stamp.x() + shake, y, stamp.z());
            if (left > 8 && left % 3 == 0) f.warn(new Hit.Circle(stamp.x(), stamp.z(), 1.45f * size, 0, 3), 0xFF3355);
            if (t == stamp.from()) f.sound("block.piston.extend", stamp.x(), 5, stamp.z(), 3f, 0.6f);
            if (left == 0) {
                f.sound("block.anvil.land", stamp.x(), 0, stamp.z(), 1.5f, 0.8f);
                f.particle("CRIT", stamp.x(), 0.3f, stamp.z(), 24, 1.3f);
                FluffyShapes.confetti(f, stamp.x(), 0.3f, stamp.z(), 1.3f, 5);
            }
        }
        for (int i = 0; i < 3; i++) {
            if (pressing[i]) continue;
            f.bone(presses[i]).hide();
            f.bone(rods[i]).hide();
        }

        // The belts carry everyone along
        if (t >= warn - 10 && running && t % 8 == 0) {
            for (Actor actor : stage.actors) {
                int lane = (int) Math.floor((actor.pos.x + HALF_X) / 2.5f);
                if (lane < 0 || lane > 3 || Math.abs(actor.pos.z) > HALF_Z) continue;
                f.push(actor.pos.x, actor.pos.z, 0.3f, 0, 0, way(lane, t) * 0.17f);
            }
        }
        if (t % 6 == 0 && t > 10) f.sound("block.piston.contract", 0, 0, 0, 0.4f, 1.8f);
        if (t == 4) f.notice("Mind the crates and the press", 0xFFAA44);
        if (t == turnAt() - 24) {
            f.sound("block.bell.use", 0, 3, 0, 3f, 1.2f);
            f.notice("Belts reversing!", 0xFF5555);
        }
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }
}
