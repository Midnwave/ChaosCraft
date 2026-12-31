package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Route.Step;
import com.blockforge.chaoscraft.api.terrain.Place;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import java.util.ArrayList;
import java.util.List;

/**
 * Takes something big along a {@link Route}, one tick after the other, and tears out what is in its way. It works out
 * by itself where it is. What players see only follows it, so it gets on just the same when nobody is there.
 */
public final class Walker {
    /** So many blocks ahead it already works on what is in its way. */
    private static final int AHEAD = 3;
    /** This close to a step it goes on to the next one, which also cuts the corners a little. */
    private static final double PASSED = 1.2;
    /** Falling, in blocks a tick: how much faster each tick, and the most. */
    private static final double PULL = 0.08, FASTEST_FALL = RouteFinder.FALL / 20;
    /** Falling faster than this it does not get hold of a wall any more. */
    private static final double SLIPS = 0.6;
    /** Going up a step in the ground, in blocks a tick, at the least. */
    private static final double RISE = 0.4;
    /** What is ahead of it is no further to its side than the first of these, in degrees. From there on it gets slower, until it hardly gets on at the second one, so it never goes sideways. */
    private static final double AHEAD_OF_IT = 30, BESIDE_IT = 90, TURNING = 0.1;
    /** So many ticks after the last block it is still in the middle of tearing. */
    private static final int LET_GO = 12;
    /** So far off its way it does not know how to go on. */
    private static final double LOST = 5;
    /** It looks this many blocks ahead along its way, so it does not turn at every little corner. */
    private static final double LOOK = 7;
    /** So high above a straight line it is in the middle of a leap, for each block of that. */
    private static final double HOP = 0.22;
    /** So many blocks it gets on without a floor under it before it falls. */
    private static final double MOMENTUM = 3.5;
    /** How much more it likes a wall that it has right in front of it. */
    private static final double KEEPS = 0.3;
    /** It has to get this far to have got anywhere. */
    private static final double ANYWHERE = 1.5;
    /** So many blocks up or down from one block to the next do not stop it when it runs straight on. */
    private static final int STRIDE = 3;
    /** When it rips through everything it does not step over what is no thicker than the first of these, in blocks. Where this much of the room it needs is full of rock it can go on for as many blocks as the second one. */
    private static final int WALL = 4, THICK = 8;
    private static final double ROCK = 0.6;
    /** It would rather go on in a room that is too low for it than on top of that, when no more than this is in its way there. */
    private static final double LOW = 0.4;
    /** There is no floor, or something is in its way. */
    private static final int NOWHERE = Integer.MIN_VALUE;

    private final Ground ground;
    /** The most blocks it takes away in one tick. */
    private int most;
    private Physique body;
    /** It goes no faster than this for now, in blocks a second. */
    private double pace = Double.MAX_VALUE;

    private double x, y, z;
    private float yaw;
    private Stance stance = Stance.UPRIGHT;
    private double falling;
    private Route route = Route.NONE;
    private int next;

    /** Work it can do right now, and how many blocks it has taken away in this tick. */
    private double power;
    private int torn, broke;
    /** Ticks until it tears into what is in its way, ticks since it last did, and until it is in another stance. */
    private int windingUp, sinceTorn = LET_GO, changing;
    private boolean climbing, hanging, wading, leaping;
    /** Somebody has told it which way to turn in this tick, so it does not turn to the wall it hangs on. */
    private boolean told;
    /** For so many ticks nothing is too hard for it. */
    private int bursting;
    /** Blocks it has gone with nothing under it. */
    private double floating;
    /** How far it got in the last tick, and how much of that its legs did. */
    private double went, strode;
    /** Where it last got to, and for how many ticks it has not got any further. */
    private double heldX, heldY, heldZ;
    private int held;
    /** Where the leap began that it is in the middle of, and the way to go after it. */
    private double offX, offY, offZ;
    private Route after;
    /** A leap to a place that is not on any way: where it lands, how many ticks that takes, and how many it has been in the air. */
    private double landX, landY, landZ;
    private int jump, jumped;
    /** A place on its way some blocks ahead, see {@link #ahead}. */
    private double aheadX, aheadZ;
    private int aheadY;
    /** What never breaks and it is on its way through. */
    private final LongOpenHashSet past = new LongOpenHashSet();
    /** What the last place it has looked at has in its way, and what it goes right through there. And whether anything there can never be torn out. */
    private final LongArrayList inTheWay = new LongArrayList(), soft = new LongArrayList();
    private boolean barred;

    public Walker(Ground ground, Physique body, int most) {
        this.ground = ground;
        this.body = body;
        this.most = most;
    }

    public void body(Physique body, int most) {
        this.body = body;
        this.most = most;
    }

    /** From now on it goes no faster than that, however fast it is. @param most blocks a second */
    public void pace(double most) {
        pace = most;
    }

    /** Puts it somewhere else. When there is no room for it there it makes some as soon as it goes on. */
    public void place(double x, double y, double z, float yaw, Stance stance) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.stance = stance;
        falling = 0;
        changing = 0;
        windingUp = 0;
        sinceTorn = LET_GO;
        bursting = 0;
        past.clear();
        stop();
    }

    /** A way to go from now on. It joins it where it is closest to it. */
    public void follow(Route route) {
        if (leaping) {
            after = route;
            return;
        }
        this.route = route;
        next = 1;
        double least = Double.MAX_VALUE;
        for (int i = 1; i < Math.min(route.steps().size(), 12); i++) {
            double off = off(route.steps().get(i - 1), route.steps().get(i));
            // At the end of one part it goes on with the next one
            if (off > least + 0.01) continue;
            least = off;
            next = i;
        }
    }

    /**
     * The way towards a place in a straight line, up and down every step in the ground. It ends there, or in front of whatever it
     * would have to tear down or go around. When it {@link Physique#rips} it goes through a wall as well, but not through a hill.
     * There is one on its feet and on all fours, and none under the ground. A {@link RouteFinder} does not care whether a way is
     * straight.
     */
    public Route straight(double toX, double toY, double toZ) {
        List<Step> steps = new ArrayList<>(List.of(new Step(blockX(), blockY(), blockZ(), stance, false)));
        double dx = toX - x, dz = toZ - z, whole = Math.hypot(dx, dz);
        int by = blockY(), gap = 0, thick = 0, open = 1, wish = floor(toY + 0.01);
        Step before = steps.getFirst();
        for (double far = 1; far <= whole && !stance.isUnderground(); far++) {
            int bx = floor(x + dx / whole * far), bz = floor(z + dz / whole * far), there = isWall(by, dx / whole, dz / whole, far) ? by : level(bx, by, bz, wish);
            if (there == NOWHERE) {
                // It is so fast that it is over a small hole before it falls
                if (++gap > MOMENTUM - 1 || shoves(bx, by, bz) > (body.rips ? Integer.MAX_VALUE : body.shove)) break;
                continue;
            }
            by = there;
            gap = 0;
            thick = shoves(bx, by, bz) > body.shove && inTheWay.size() > ROCK * body.room(stance).blocks() ? thick + 1 : 0;
            if (thick > THICK) {
                // It ends in front of all that
                while (steps.size() > open) steps.removeLast();
                steps.set(open - 1, before);
                break;
            }
            Step to = new Step(bx, by, bz, stance, false);
            int last = steps.size() - 1;
            // As long as it is level that is one long step, and not a little one from the middle of each block to the next
            if (last > 0 && steps.get(last).y() == by && steps.get(last - 1).y() == by) steps.set(last, to);
            else steps.add(to);
            if (thick > 0) continue;
            open = steps.size();
            before = to;
        }
        return new Route(steps, true, Math.hypot(steps.getLast().x() - x, steps.getLast().z() - z) / body.speed(stance), steps.size());
    }

    public Route straight(double toX, double toZ) {
        return straight(toX, y, toZ);
    }

    /** Does something begin there that it goes right through, like the wall of a house, as there is a floor again behind it that is just as high? A single step in the ground is none. */
    private boolean isWall(int by, double dx, double dz, double far) {
        int bx = floor(x + dx * far), bz = floor(z + dz * far);
        if (!body.rips || !stands(bx, by, bz) || shoves(bx, by, bz) == 0 || stands(bx, by + 1, bz) && shoves(bx, by + 1, bz) == 0) return false;
        for (int i = 0; i < WALL + body.room(stance).width(); i++) {
            if (isRoom(floor(x + dx * (far + i)), by, floor(z + dz * (far + i)))) return true;
            if (barred) return false;
        }
        return false;
    }

    /** Has it got a floor there and room for its legs, and at most a low ceiling over that? */
    private boolean isRoom(int bx, int by, int bz) {
        Room room = body.room(stance);
        if (shoves(bx, by, bz) == Double.MAX_VALUE || inTheWay.size() > LOW * room.blocks()) return false;
        for (LongIterator all = inTheWay.iterator(); all.hasNext(); ) if (Place.y(all.nextLong()) < by + Math.max(1, room.clear())) return false;
        return stands(bx, by, bz);
    }

    /** How high it stands in the next place when it runs on: where the least is in its way, and as few blocks up or down as possible. @param wish in deep water it goes up or down to this */
    private int level(int bx, int by, int bz, int wish) {
        int swims = by + Integer.signum(wish - by);
        if (swims != by && floats(bx, swims, bz) && shoves(bx, swims, bz) == 0) return swims;
        int best = NOWHERE;
        double least = body.rips ? Integer.MAX_VALUE : body.shove;
        for (int i = 0; i <= 2 * STRIDE; i++) {
            int there = by + ((i & 1) == 1 ? (i + 1) / 2 : -i / 2);
            if (!stands(bx, there, bz)) continue;
            double work = shoves(bx, there, bz);
            if (work == 0) return there;
            if (work > least || work == least && best != NOWHERE) continue;
            least = work;
            best = there;
        }
        return best;
    }

    /** How much it would have to shove aside there. */
    private double shoves(int bx, int by, int bz) {
        int work = work(body.room(stance), bx, by, bz);
        return barred ? Double.MAX_VALUE : work;
    }

    /** How far it is from the straight line between two steps. */
    private double off(Step from, Step to) {
        double dx = to.x() - from.x(), dy = to.y() - from.y(), dz = to.z() - from.z(), length = dx * dx + dy * dy + dz * dz;
        double px = x - from.x() - 0.5, py = y - from.y(), pz = z - from.z() - 0.5;
        double part = length == 0 ? 0 : Math.clamp((px * dx + py * dy + pz * dz) / length, 0, 1);
        double ox = px - part * dx, oy = py - part * dy, oz = pz - part * dz;
        return Math.sqrt(ox * ox + oy * oy + oz * oz);
    }

    public void stop() {
        route = Route.NONE;
        next = 0;
        after = null;
        leaping = false;
        jump = 0;
        wading = false;
        floating = 0;
        held = 0;
    }

    /**
     * Leaps to a place, whatever its way was, and is there after so many ticks. What it can tear out on the way it does, and in
     * front of anything else the leap is over.
     */
    public void leapTo(double toX, double toY, double toZ, int ticks) {
        stop();
        leaping = true;
        jump = Math.max(1, ticks);
        jumped = 0;
        offX = x;
        offY = y;
        offZ = z;
        landX = toX;
        landY = toY;
        landZ = toZ;
    }

    /** Whatever holds it, it breaks out: for so many ticks nothing is too hard for it. */
    public void burst(int ticks) {
        bursting = ticks;
        held = 0;
    }

    // ---- One tick ----

    public void tick() {
        tick(true);
    }

    /** One tick in which it goes nowhere. It still falls when there is no floor under it, and lands when it is in the air. */
    public void stay() {
        tick(leaping);
    }

    private void tick(boolean goes) {
        double fromX = x, fromY = y, fromZ = z;
        torn = 0;
        broke = 0;
        // Holding on to a wall or in the middle of a leap it needs no floor
        boolean stands = leaping || stance == Stance.SHAFT || stands(blockY());
        hanging = !stands && stance == Stance.UPRIGHT && falling < SLIPS && holds(blockY());
        if (stands || hanging) floating = 0;
        climbing = false;
        sinceTorn = Math.min(sinceTorn + 1, LET_GO);
        bursting = Math.max(0, bursting - 1);
        // Whoever makes it stay where it is also says which way it looks
        if (goes) go();
        else rest(false);
        told = false;
        past.removeIf((long at) -> Math.abs(Place.x(at) - x) > 8 || Math.abs(Place.z(at) - z) > 8);
        double along = Math.hypot(x - fromX, z - fromZ);
        floating += along;
        went = Math.hypot(along, y - fromY);
        strode = climbing || stance == Stance.SHAFT ? went : along;
        if (!goes || isThere() || Math.abs(x - heldX) + Math.abs(y - heldY) + Math.abs(z - heldZ) > ANYWHERE) {
            heldX = x;
            heldY = y;
            heldZ = z;
            held = 0;
        } else {
            held++;
        }
    }

    private void go() {
        if (jump > 0) {
            jump();
            return;
        }
        if (changing > 0) {
            changing--;
            fall();
            return;
        }
        pass();
        if (isThere() || floating > MOMENTUM) {
            rest(!told);
            return;
        }
        Step to = route.steps().get(next);
        if (to.leaps() && to.stance() == stance) {
            leap(to);
            return;
        }
        if (to.stance() != stance) {
            if (clear(body.room(to.stance()), blockX(), blockY(), blockZ()) == 0) {
                stance = to.stance();
                changing = (int) Math.round(body.change * 20);
            }
            return;
        }
        if (to.x() == blockX() && to.z() == blockZ()) upOrDown(to);
        else walk(to);
    }

    /** Stands there, or hangs on to a wall. @param turns to that wall, that is */
    private void rest(boolean turns) {
        wading = false;
        if (hanging && floating <= MOMENTUM) {
            climbing = true;
            falling = 0;
            if (turns) faceWall();
        } else {
            fall();
        }
    }

    /** Leaves the steps behind that it is already past. */
    private void pass() {
        List<Step> steps = route.steps();
        while (next < steps.size()) {
            Step to = steps.get(next);
            // A leap is over when it lands
            if (to.stance() != stance || to.leaps()) return;
            boolean last = next == steps.size() - 1, turns = !last && steps.get(next + 1).x() == to.x() && steps.get(next + 1).z() == to.z();
            double off = Math.hypot(to.x() + 0.5 - x, to.z() + 0.5 - z);
            if (off > (last || turns ? 0.3 : PASSED) || Math.abs(to.y() - y) > (last ? 0.01 : 1)) return;
            next++;
        }
    }

    // ---- Along the ground ----

    /**
     * Follows its way for some blocks without going there.
     *
     * @return false when it ends before that, or goes on in another way
     */
    private boolean ahead(double blocks) {
        List<Step> steps = route.steps();
        double fromX = x, fromZ = z;
        int fromY = blockY();
        for (int at = next; at < steps.size(); at++) {
            Step to = steps.get(at);
            double dx = to.x() + 0.5 - fromX, dz = to.z() + 0.5 - fromZ, left = Math.hypot(dx, dz);
            if (to.stance() != stance || to.leaps() || left < 0.01 && at > next) return false;
            double part = left < 0.01 ? 1 : Math.min(1, blocks / left);
            aheadX = fromX + dx * part;
            aheadZ = fromZ + dz * part;
            // A step up comes first, a step down last
            aheadY = Math.max(fromY, to.y());
            if (blocks <= left) return true;
            blocks -= left;
            fromX = to.x() + 0.5;
            fromZ = to.z() + 0.5;
            fromY = to.y();
        }
        return false;
    }

    private void walk(Step to) {
        double dx = to.x() + 0.5 - x, dz = to.z() + 0.5 - z, left = Math.hypot(dx, dz);
        dx /= left;
        dz /= left;
        ahead(LOOK);
        // It looks around a corner before it gets there, but not so far that it would go sideways
        float way = yaw(dx, dz);
        boolean far = Math.hypot(aheadX - x, aheadZ - z) > 1;
        if (far) turn(way + (float) Math.clamp(wrap(yaw(aheadX - x, aheadZ - z) - way), -AHEAD_OF_IT, AHEAD_OF_IT));
        Room room = body.room(stance);
        int level = Math.max(blockY(), to.y());
        boolean swims = floats(blockX(), blockY(), blockZ());
        double speed = Math.min(body.speed(stance), pace) / 20;
        if (wading) speed = Math.min(speed, body.wade / 20);
        if (swims) speed = Math.min(speed, body.swim / 20);
        if (far) speed *= turned(way);
        double step = Math.min(speed, left);
        // First the place it is in after this tick, then those after it
        int waits = clear(room, floor(x + dx * step), level, floor(z + dz * step));
        for (int i = 1; waits == 0 && i <= AHEAD && ahead(i); i++) waits = clear(room, floor(aheadX), aheadY, floor(aheadZ));
        wading = stance == Stance.UPRIGHT && sinceTorn < LET_GO && waits > 0;
        for (double part = 1; part > 0.2; part /= 2) {
            int bx = floor(x + dx * step * part), bz = floor(z + dz * step * part);
            if ((bx != blockX() || bz != blockZ()) && work(room, bx, level, bz) > 0) continue;
            x += dx * step * part;
            z += dz * step * part;
            break;
        }
        if (to.y() > y) y = Math.min(to.y(), y + Math.max(RISE, speed));
        else if (to.y() < y && swims) swim(to.y());
        else if (to.y() < y) sink(to.y());
        else falling = 0;
    }

    /** How much of its speed it has while it still turns to where it goes: its legs only take it ahead. */
    private double turned(float way) {
        double off = Math.abs(wrap(way - yaw));
        return 1 - (1 - TURNING) * Math.clamp((off - AHEAD_OF_IT) / (BESIDE_IT - AHEAD_OF_IT), 0, 1);
    }

    // ---- In deep water ----

    /** Is the water so deep there that it swims, and does not walk along the bottom? */
    private boolean floats(int bx, int by, int bz) {
        if (body.swim <= 0 || stance == Stance.SHAFT) return false;
        for (int up = 0; up < body.draft; up++) if (!Toughness.wet(ground.cell(bx, by + up, bz))) return false;
        return true;
    }

    /** Straight up or down through water, as far as there is room. */
    private void swim(double to) {
        falling = 0;
        double next = y + Math.clamp(to - y, -body.swim / 20, body.swim / 20);
        if (floor(next + 0.01) == blockY() || clear(body.room(stance), blockX(), floor(next + 0.01), blockZ()) == 0) y = next;
    }

    /** Lower ground: it goes down as soon as there is room under it. */
    private void sink(int to) {
        int below = floor(y - 0.001);
        if (below < blockY() && work(body.room(stance), blockX(), below, blockZ()) > 0) {
            falling = 0;
            return;
        }
        drop(to);
    }

    private void drop(double to) {
        falling = Math.min(FASTEST_FALL, falling + PULL);
        double down = y - falling;
        // One block after the other, as it could be past a floor in one tick
        while (y > down && y > to) {
            int below = floor(y - 0.001);
            if (below < blockY() && (work(body.room(stance), blockX(), below, blockZ()) > 0 || blocked(below))) {
                // Even without a floor under its feet it lies on something
                y = blockY();
                falling = 0;
                floating = 0;
                return;
            }
            y = Math.max(Math.max(down, to), below);
        }
        if (y <= to) falling = 0;
    }

    /** Over a gap in one go. When it is much further down than far it takes its time, so that it is never suddenly there. */
    private void leap(Step to) {
        if (!leaping) {
            offX = x;
            offY = y;
            offZ = z;
        }
        double whole = Math.max(0.01, Math.hypot(to.x() + 0.5 - offX, to.z() + 0.5 - offZ));
        double dx = to.x() + 0.5 - x, dz = to.z() + 0.5 - z, left = Math.hypot(dx, dz), steep = Math.abs(to.y() - offY) / whole;
        double step = Math.min(body.speed(stance) / 20 / Math.max(1, steep), left);
        leaping = left - step > 0.01;
        falling = 0;
        face(to.x() + 0.5, to.z() + 0.5);
        if (left > 0) {
            x += dx / left * step;
            z += dz / left * step;
        }
        double part = Math.clamp(1 - (left - step) / whole, 0, 1);
        y = offY + (to.y() - offY) * part + 4 * HOP * whole * part * (1 - part);
        if (leaping) return;
        y = to.y();
        next++;
        goesOn();
    }

    private void goesOn() {
        if (after == null) return;
        Route then = after;
        after = null;
        follow(then);
    }

    /** One tick of a leap to a place. */
    private void jump() {
        double part = (double) ++jumped / jump, whole = Math.hypot(landX - offX, landZ - offZ);
        double nx = offX + (landX - offX) * part, ny = offY + (landY - offY) * part + 4 * HOP * whole * part * (1 - part), nz = offZ + (landZ - offZ) * part;
        int bx = floor(nx), by = floor(ny + 0.01), bz = floor(nz);
        falling = 0;
        if (whole > 0.5) face(landX, landZ);
        boolean stops = (bx != blockX() || by != blockY() || bz != blockZ()) && (clear(body.room(stance), bx, by, bz) > 0 || barred);
        if (!stops) {
            x = nx;
            y = ny;
            z = nz;
        }
        if (!stops && jumped < jump) return;
        windingUp = 0;
        jump = 0;
        leaping = false;
        goesOn();
    }

    // ---- Up and down ----

    private void upOrDown(Step to) {
        x += (to.x() + 0.5 - x) * 0.3;
        z += (to.z() + 0.5 - z) * 0.3;
        if (Math.abs(to.y() - y) < 0.01) {
            falling = 0;
            return;
        }
        if (floats(blockX(), blockY(), blockZ()) && floats(blockX(), to.y(), blockZ())) {
            swim(to.y());
            return;
        }
        Room room = body.room(stance);
        if (to.y() > y) {
            // Somebody took away what it holds on to
            if (!hanging && !stands(blockY()) && !holds(blockY() + 1)) {
                floating = MOMENTUM + 1;
                return;
            }
            falling = 0;
            climbing = true;
            faceWall();
            if (clear(room, blockX(), blockY() + 1, blockZ()) == 0) y = Math.min(to.y(), y + body.climb / 20);
            return;
        }
        int below = blockY() - 1;
        // What it digs through is torn out before it gets there, so that it goes down without stopping
        if (stance == Stance.SHAFT) {
            boolean digs = false;
            for (int i = 0; i < AHEAD && below - i >= lowest(); i++) {
                digs |= work(room, blockX(), below - i, blockZ()) > 0;
                if (clear(room, blockX(), below - i, blockZ()) > 0) break;
            }
            if (!digs && sinceTorn >= LET_GO) {
                drop(lowest());
            } else if (work(room, blockX(), floor(y - body.speed(stance) / 20), blockZ()) == 0) {
                falling = 0;
                y = Math.max(to.y(), y - body.speed(stance) / 20);
            }
            return;
        }
        if (clear(room, blockX(), below, blockZ()) == 0) drop(to.y());
    }

    /** How far down the steps go from here in the same column. */
    private int lowest() {
        List<Step> steps = route.steps();
        int at = next, lowest = steps.get(next).y();
        while (at < steps.size() && steps.get(at).x() == steps.get(next).x() && steps.get(at).z() == steps.get(next).z() && steps.get(at).stance() == stance) {
            lowest = Math.min(lowest, steps.get(at++).y());
        }
        return lowest;
    }

    /** With nothing to do it only stays on the ground. */
    private void fall() {
        if (stands(blockY())) {
            if (y > blockY()) drop(blockY());
            else falling = 0;
        } else {
            drop(-10_000);
        }
    }

    private boolean stands(int by) {
        return stands(blockX(), by, blockZ());
    }

    private boolean stands(int bx, int by, int bz) {
        Room room = body.room(stance);
        int feet = room.footing(), firm = 0;
        for (int cx = bx - feet; cx <= bx + feet; cx++) {
            for (int cz = bz - feet; cz <= bz + feet; cz++) firm += Toughness.firm(ground.cell(cx, by - 1, cz));
        }
        return firm >= room.support() || floats(bx, by, bz);
    }

    /** Is there a wall next to it that it can hold on to, like the one a {@link RouteFinder} looks for? */
    private boolean holds(int by) {
        Room room = body.room(stance);
        int bx = blockX(), bz = blockZ(), firm = 0, grip = Room.GRIP;
        for (int cx = room.low(bx) - grip; cx <= room.high(bx) + grip; cx++) {
            for (int cz = room.low(bz) - grip; cz <= room.high(bz) + grip; cz++) {
                if (cx >= room.low(bx) && cx <= room.high(bx) && cz >= room.low(bz) && cz <= room.high(bz)) continue;
                for (int cy = by + room.holdLow(); cy <= by + room.holdHigh(); cy++) firm += Toughness.firm(ground.cell(cx, cy, cz));
                if (firm >= room.hold()) return true;
            }
        }
        return false;
    }

    /** Turns towards the wall it holds on to. With walls on more than one side it stays with the one it has in front of it. */
    private void faceWall() {
        Room room = body.room(stance);
        int bx = blockX(), by = blockY(), bz = blockZ(), low = by + room.holdLow(), high = by + room.holdHigh(), grip = Room.GRIP;
        double most = 0;
        float to = yaw;
        for (int side = 0; side < 4; side++) {
            // South, west, north, east: that is how the game counts them
            int dx = side == 1 ? -1 : side == 3 ? 1 : 0, dz = side == 0 ? 1 : side == 2 ? -1 : 0;
            int x0 = dx < 0 ? room.low(bx) - grip : dx > 0 ? room.high(bx) + 1 : room.low(bx), z0 = dz < 0 ? room.low(bz) - grip : dz > 0 ? room.high(bz) + 1 : room.low(bz);
            int x1 = dx == 0 ? room.high(bx) : x0 + grip - 1, z1 = dz == 0 ? room.high(bz) : z0 + grip - 1;
            double firm = 0;
            for (int cx = x0; cx <= x1; cx++) {
                for (int cz = z0; cz <= z1; cz++) {
                    for (int cy = low; cy <= high; cy++) firm += Toughness.firm(ground.cell(cx, cy, cz));
                }
            }
            firm *= 1 + KEEPS * Math.cos(Math.toRadians(90 * side - yaw));
            if (firm <= most) continue;
            most = firm;
            to = 90 * side;
        }
        turn(to);
    }

    private boolean blocked(int by) {
        int feet = body.room(stance).footing(), bx = blockX(), bz = blockZ();
        for (int cx = bx - feet; cx <= bx + feet; cx++) {
            for (int cz = bz - feet; cz <= bz + feet; cz++) if (Toughness.blocked(ground.cell(cx, by, cz))) return true;
        }
        return false;
    }

    // ---- What is in its way ----

    /** Tears out what is in its way in some place, as much as it can in one tick. @return the work that is left */
    private int clear(Room room, int bx, int by, int bz) {
        int work = work(room, bx, by, bz);
        for (LongIterator all = soft.iterator(); all.hasNext() && torn < most; ) tear(all.nextLong());
        if (work == 0) return 0;
        boolean shoves = work <= body.shove || bursting > 0 || body.rips;
        if (!shoves && sinceTorn >= LET_GO) {
            if (++windingUp < body.windUp * 20) return work;
            power = 0;
        }
        windingUp = 0;
        if (!shoves) {
            sinceTorn = 0;
            if (torn == 0) power = Math.min(power + body.strength / 20, body.strength);
        }
        // From the middle of its chest outwards
        double midY = by + room.height() / 2.0;
        inTheWay.sort((a, b) -> Double.compare(off(a, midY), off(b, midY)));
        for (LongIterator all = inTheWay.iterator(); all.hasNext() && torn < most; ) {
            long at = all.nextLong();
            int each = Toughness.work(ground.cell(Place.x(at), Place.y(at), Place.z(at)));
            if (!shoves) {
                if (power < each) break;
                power -= each;
            }
            tear(at);
            work -= each;
        }
        return Math.max(0, work);
    }

    private void tear(long at) {
        int firm = Toughness.firm(ground.cell(Place.x(at), Place.y(at), Place.z(at)));
        if (ground.tear(Place.x(at), Place.y(at), Place.z(at))) broke += firm;
        else past.add(at);
        torn++;
    }

    private double off(long at, double midY) {
        double dx = Place.x(at) + 0.5 - x, dy = Place.y(at) + 0.5 - midY, dz = Place.z(at) + 0.5 - z;
        return dx * dx + dy * dy * 0.5 + dz * dz;
    }

    /** How much work is in its way there, and in {@link #inTheWay} the blocks that make it. What is {@link #soft} does not make any. */
    private int work(Room room, int bx, int by, int bz) {
        inTheWay.clear();
        soft.clear();
        barred = false;
        int work = work(room.low(bx), by + room.clear(), room.low(bz), room.high(bx), by + room.height() - 1, room.high(bz));
        int leg = Room.leg();
        return room.clear() == 0 ? work : work + work(bx - leg, by, bz - leg, bx + leg, by + room.clear() - 1, bz + leg);
    }

    private int work(int x0, int y0, int z0, int x1, int y1, int z1) {
        int work = 0;
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                for (int cy = y0; cy <= y1; cy++) {
                    long cell = ground.cell(cx, cy, cz);
                    barred |= Toughness.blocked(cell);
                    int each = Toughness.work(cell);
                    if (each == 0 && !Toughness.soft(cell)) continue;
                    long at = Place.pack(cx, cy, cz);
                    if (past.contains(at)) continue;
                    (each == 0 ? soft : inTheWay).add(at);
                    work += each;
                }
            }
        }
        return work;
    }

    /** Turns towards a place, as far as it can in one tick. On a wall it only turns back to that when nobody tells it to turn any more. */
    public void turnTo(double toX, double toZ) {
        told = true;
        face(toX, toZ);
    }

    public void turnTo(float to) {
        told = true;
        turn(to);
    }

    private void face(double toX, double toZ) {
        turn(yaw(toX - x, toZ - z));
    }

    private void turn(float to) {
        yaw += Math.clamp(wrap(to - yaw), -body.turn, body.turn);
    }

    /** Which way that is, as the game counts it. */
    private static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static float wrap(float degrees) {
        return degrees - 360 * (float) Math.floor((degrees + 180) / 360);
    }

    private static int floor(double at) {
        return (int) Math.floor(at);
    }

    // ---- How it is getting on ----

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    public int blockX() {
        return floor(x);
    }

    /** The first block above its floor. */
    public int blockY() {
        return floor(y + 0.01);
    }

    public int blockZ() {
        return floor(z);
    }

    public float yaw() {
        return yaw;
    }

    public Stance stance() {
        return stance;
    }

    /** Is there nowhere left to go? */
    public boolean isThere() {
        return next >= route.steps().size();
    }

    /** Has it ended up somewhere else than its way goes, like after a fall? */
    public boolean isLost() {
        return !isThere() && (floating > MOMENTUM || off(route.steps().get(next - 1), route.steps().get(next)) > LOST);
    }

    public boolean isTearing() {
        return windingUp > 0 || sinceTorn < LET_GO;
    }

    /** How many firm blocks it has torn out in the last tick, however fast it was. */
    public int broke() {
        return broke;
    }

    /** Is it in water that is so deep that it swims? */
    public boolean isSwimming() {
        return !leaping && floats(blockX(), blockY(), blockZ());
    }

    public boolean isClimbing() {
        return climbing;
    }

    /** Is it in the middle of a leap? Until it lands it keeps to the way it has. */
    public boolean isLeaping() {
        return leaping;
    }

    /** Is it in the air, and not just on its way down a step? */
    public boolean isFalling() {
        return falling > 0.45;
    }

    /** Does it get at somebody in that block right now, without a wall in between? @param near with so many blocks between them it still does */
    public boolean gets(int toX, int toY, int toZ, int near) {
        return stance != Stance.SHAFT && body.room(stance).gets(this::sum, blockX(), blockY(), blockZ(), toX, toY, toZ, near, body.rips);
    }

    private long sum(int x0, int y0, int z0, int x1, int y1, int z1) {
        long sum = 0;
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                for (int cy = y0; cy <= y1; cy++) sum += ground.cell(cx, cy, cz);
            }
        }
        return sum;
    }

    /** Blocks it got on in the last tick. */
    public double went() {
        return went;
    }

    /** How much of that its legs did. When it goes up a step in the ground that is quick, but it does not run for that. */
    public double strode() {
        return strode;
    }

    /** For how many ticks it has wanted to go somewhere and did not get anywhere, whether it was tearing or not. */
    public int held() {
        return held;
    }
}
