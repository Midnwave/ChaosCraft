package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Route.Step;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Finds the quickest way for something too big for the game's own mobs to get anywhere: around what is in its
 * way or right through it, over the ground, through caves or down a shaft of its own. Everything costs the time
 * it takes, so a long way around a thick wall is worth it and one around a thin wall is not.
 */
public final class RouteFinder {
    /** Only every second place is looked at, as what goes there is at least five blocks wide. */
    private static final int GRID = 2;
    /** So many blocks up or down in one step, on its feet and in a tunnel. */
    private static final int STEP = 3, SLOPE = 2;
    /** So many places on its feet it gets over a gap in the ground. */
    private static final int LEAP = 4;
    /** So many places at a time it goes straight on where nothing is in its way. */
    private static final int STRAIGHT = 16;
    private static final int[][] WAYS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    /** Blocks a second when it falls. */
    static final double FALL = 25;
    /** Ground that its legs would have to dig through counts for more, as it can walk over most of that. */
    static final int LEGS = 3;
    /** What is no thicker than so many places is a wall, and not a hill. */
    private static final int THIN = 4;
    /** Seconds it goes out of its way for not breaking something small. */
    private static final double CARE = 0.1;
    /** Making a little more of what is left than it can be finds a good way much sooner. */
    private static final double TRUST = 1.2;
    /** When it does not get to somebody, what is still between them counts for so much less above it or below it than to its side: from right under them it can do the most. */
    private static final double HEIGHT = 0.25;
    /** So many places it looks at before it makes do with the best way so far. */
    private static final int MOST = 15_000;
    /** This close to the edge of what is known there is no point in going on. */
    private static final int EDGE = 10;

    /**
     * What is asked for.
     *
     * @param x         where it is, its middle and its floor
     * @param stance    how it carries itself right now
     * @param tears     it is in the middle of tearing something down
     * @param toX       the block of whoever it wants to get at
     * @param near      it is there with this many blocks between them, when there is no wall
     * @param digs      it may break its way. Otherwise it only shoves aside what does not slow it down
     * @param burrows   it may go under the ground for that. Otherwise it only gets out of a tunnel, but not into one
     * @param shaftFrom it digs down no closer to them than this, counted from its middle
     * @param shaftTo   and no further off than this
     */
    public record Trip(int x, int y, int z, Stance stance, boolean tears, int toX, int toY, int toZ, int near, boolean digs, boolean burrows, int shaftFrom, int shaftTo) {}

    private RouteFinder() {}

    /** Can be called from any thread. */
    public static Route find(Survey land, Physique body, Trip trip) {
        return new Search(land, body, trip).run();
    }

    private static final class Search {
        private final Survey land;
        private final Physique body;
        private final Trip trip;
        private final double fastest;
        /** Where to, or the last known place on the way there. */
        private final int toX, toZ;
        private final boolean beyond;

        /** The places that were found, each with its number: where, how long until there, from which other place. */
        private final Long2IntOpenHashMap numbers = new Long2IntOpenHashMap();
        private long[] places = new long[2048];
        private float[] costs = new float[2048], guesses = new float[2048];
        private int[] from = new int[2048];
        private boolean[] tearing = new boolean[2048], done = new boolean[2048];
        private int found;
        /** Those to look at next, the most promising one first. */
        private int[] heap = new int[1024];
        private float[] worth = new float[1024];
        private int waiting;
        /** Where it is closest to them of all the places it can stay at, and how far off that still is, in blocks. */
        private int closest;
        private double least = Double.MAX_VALUE;

        Search(Survey land, Physique body, Trip trip) {
            this.land = land;
            this.body = body;
            this.trip = trip;
            fastest = body.fastest();
            Survey.Area area = land.area;
            toX = Math.clamp(trip.toX, area.x() + EDGE, area.x() + area.sizeX() - 1 - EDGE);
            toZ = Math.clamp(trip.toZ, area.z() + EDGE, area.z() + area.sizeZ() - 1 - EDGE);
            beyond = toX != trip.toX || toZ != trip.toZ;
            numbers.defaultReturnValue(-1);
        }

        Route run() {
            reach(-1, trip.x, trip.y, trip.z, trip.stance, 0, trip.tears || trip.stance.isUnderground());
            int looked = 0;
            while (waiting > 0 && looked < MOST) {
                int next = take();
                if (done[next]) continue;
                done[next] = true;
                looked++;
                if (isThere(next)) return route(next, !beyond, looked);
                look(next);
            }
            return route(closest, false, looked);
        }

        /** It can stay there. Is that the closest it gets? With two that are as good it is the first one, so it does not walk back and forth between them. */
        private void stays(int at, Stance stance, int x, int y, int z) {
            Room room = body.room(stance);
            double off = Math.hypot(aside(room, x, toX), aside(room, z, toZ));
            if (!beyond) off += HEIGHT * Math.max(0, Math.max(trip.toY - y - room.reach(), y - 2 - trip.toY));
            if (off >= least) return;
            least = off;
            closest = at;
        }

        /** How many blocks are missing to one side. */
        private int aside(Room room, int from, int to) {
            return Math.max(0, Math.abs(from - to) - room.width() / 2 - trip.near);
        }

        private boolean isThere(int at) {
            Stance stance = stance(at);
            if (stance == Stance.SHAFT) return false;
            int x = x(at), y = y(at), z = z(at);
            if (beyond) return Math.abs(x - toX) <= EDGE / 2 && Math.abs(z - toZ) <= EDGE / 2 && stands(stance, x, y, z);
            // It has to be able to stay there
            return body.room(stance).gets(land::in, x, y, z, toX, trip.toY, toZ, trip.near, body.rips) && (stands(stance, x, y, z) || stance == Stance.UPRIGHT && holds(x, y, z));
        }

        /** Seconds it takes from here, or a little more. In the open that is as if nothing were in its way. */
        private double guess(int x, int y, int z, Stance stance) {
            if (stance.isUnderground() && !beyond) return underground(x, y, z, stance);
            Room room = body.room(stance);
            double dx = aside(room, x, toX), dz = aside(room, z, toZ);
            double way = Math.sqrt(dx * dx + dz * dz) / fastest;
            if (beyond) return TRUST * way;
            int up = trip.toY - y - room.reach(), down = y - 2 - trip.toY;
            return TRUST * (way + (up > 0 ? up / body.climb : down > 0 ? down / FALL : 0));
        }

        /** In a shaft or a tunnel of its own it goes straight on, so what is in its way can be added up. */
        private double underground(int x, int y, int z, Stance stance) {
            double seconds = 0;
            if (stance == Stance.SHAFT) {
                Room shaft = body.room(stance);
                int down = y - trip.toY;
                if (down > 0) seconds = down / body.speed(stance) + body.tearing(land.in(shaft.low(x), trip.toY, shaft.low(z), shaft.high(x), y - 1, shaft.high(z)), true);
                y = Math.min(y, trip.toY);
                return seconds + body.change + Math.min(along(x, y, z, Stance.TUNNEL), along(x, y, z, Stance.FLAT));
            }
            return along(x, y, z, stance);
        }

        /** Seconds straight to the goal through whatever is there. */
        private double along(int x, int y, int z, Stance stance) {
            if (!body.can(stance)) return Double.MAX_VALUE / 4;
            Room room = body.room(stance);
            int up = trip.toY - y;
            double dx = aside(room, x, toX), dz = aside(room, z, toZ);
            double way = Math.sqrt(dx * dx + dz * dz + (double) up * up);
            if (way == 0) return 0;
            int x0 = Math.min(x, toX), x1 = Math.max(x, toX), y0 = Math.min(y, trip.toY), y1 = Math.max(y, trip.toY) + room.height() - 1, z0 = Math.min(z, toZ), z1 = Math.max(z, toZ);
            double each = (double) Toughness.work(land.in(x0, y0, z0, x1, y1, z1)) / ((x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1));
            return way * (1 / body.speed(stance) + body.tearing(each, room.width() * room.height()));
        }

        // ---- Where it can go from a place ----

        private void look(int at) {
            Stance stance = stance(at);
            int x = x(at), y = y(at), z = z(at);
            if (stance == Stance.SHAFT) {
                digDown(at, x, y, z);
                return;
            }
            boolean stands = stands(stance, x, y, z);
            if (stands) stays(at, stance, x, y, z);
            // Where it is right now it may just have run over an edge, so it can still get further away from it
            if (!stands && from[at] >= 0 && !(stance == Stance.UPRIGHT && holds(x, y, z))) {
                fall(at, stance, x, y, z);
                return;
            }
            // Like this it does not get anywhere, so all it can do is get up or down
            boolean tight = !body.can(stance);
            if (body.can(stance)) {
                for (int[] way : WAYS) tight |= !walk(at, stance, x, y, z, way[0] * GRID, way[1] * GRID);
                if (stance == Stance.UPRIGHT) climb(at, x, y, z);
                if (swims(stance, x, y, z)) dive(at, stance, x, y, z);
            }
            if (stands) change(at, stance, x, y, z, tight);
            else fall(at, stance, x, y, z);
        }

        /** One step to a side, as far up or down as the ground there is. @return whether that is free */
        private boolean walk(int at, Stance stance, int x, int y, int z, int dx, int dz) {
            boolean under = stance.isUnderground();
            int most = under ? SLOPE : STEP, bestY = 0, bestWork = 0;
            double flat = dx != 0 && dz != 0 ? 2.0 * GRID * GRID : GRID * GRID, best = Double.MAX_VALUE;
            for (int i = 0; i <= 2 * most; i++) {
                // Level first, then one up, one down, two up and so on
                int dy = (i & 1) == 1 ? (i + 1) / 2 : -i / 2;
                long there = entering(body.room(stance), x, y, z, x + dx, y + dy, z + dz);
                if (Toughness.blocked(there)) continue;
                int work = Toughness.work(there);
                if (!may(stance, work)) continue;
                boolean firm = stands(stance, x + dx, y + dy, z + dz);
                if (!firm && dy != 0) continue;
                double speed = body.speed(stance, work);
                if (swims(stance, x + dx, y + dy, z + dz)) speed = Math.min(speed, body.swim);
                double seconds = Math.sqrt(flat + dy * dy) / speed + tearing(at, stance, there);
                if (work == 0 && firm) {
                    // Right through a wall it could also step over
                    if (body.rips && best < Double.MAX_VALUE && bestY == y && isThin(stance, x, y, z, dx, dz)) reach(at, x + dx, y, z + dz, stance, best, false);
                    reach(at, x + dx, y + dy, z + dz, stance, seconds, false);
                    // Slanted through deep water as well, and not only level or straight down
                    int to = y + Math.clamp(trip.toY - y, -GRID, GRID);
                    if (dy == 0 && to != y && swims(stance, x + dx, to, z + dz) && Toughness.open(whole(body.room(stance), x + dx, to, z + dz))) {
                        reach(at, x + dx, to, z + dz, stance, Math.sqrt(flat + (to - y) * (to - y)) / speed, false);
                    }
                    return true;
                }
                if (under) {
                    // A tunnel can go up and down wherever it wants to
                    if (dy == 0 || (trip.toY - y) * dy > 0) reach(at, x + dx, y + dy, z + dz, stance, seconds, work > 0 || tearing[at]);
                } else if (seconds < best) {
                    best = seconds;
                    bestY = y + dy;
                    bestWork = work;
                }
            }
            if (best == Double.MAX_VALUE) return false;
            reach(at, x + dx, bestY, z + dz, stance, best, bestWork > body.shove);
            // Nothing in its way, only no floor
            if (stance == Stance.UPRIGHT && bestWork == 0 && bestY == y) leap(at, x, y, z, dx, dz);
            return false;
        }

        /** Is it free again on the other side of what is in its way there, just as high? */
        private boolean isThin(Stance stance, int x, int y, int z, int dx, int dz) {
            for (int i = 2; i <= THIN; i++) if (isOpen(stance, x + i * dx, y, z + i * dz)) return true;
            return false;
        }

        /** From one side of a gap in the ground to the other, when nothing is in its way above it. */
        private void leap(int at, int x, int y, int z, int dx, int dz) {
            for (int i = 2; i <= LEAP; i++) {
                int nx = x + i * dx, nz = z + i * dz;
                for (int j = 0; j <= 2 * STEP; j++) {
                    int dy = (j & 1) == 1 ? (j + 1) / 2 : -j / 2;
                    if (!isOpen(Stance.UPRIGHT, nx, y + dy, nz)) continue;
                    reach(at, nx, y + dy, nz, Stance.UPRIGHT, i * Math.hypot(dx, dz) / body.speed(Stance.UPRIGHT), false);
                    return;
                }
                if (!Toughness.open(whole(body.room(Stance.UPRIGHT), nx, y, nz))) return;
            }
        }

        private boolean may(Stance stance, int work) {
            return work <= (trip.digs && (body.rips || stance != Stance.FOURS) ? Integer.MAX_VALUE : body.shove);
        }

        /** One block up along a wall. */
        private void climb(int at, int x, int y, int z) {
            if (!holds(x, y + 1, z)) return;
            long there = entering(body.room(Stance.UPRIGHT), x, y, z, x, y + 1, z);
            if (Toughness.blocked(there) || !may(Stance.UPRIGHT, Toughness.work(there))) return;
            reach(at, x, y + 1, z, Stance.UPRIGHT, 1 / body.climb + tearing(at, Stance.UPRIGHT, there), Toughness.work(there) > body.shove);
        }

        /** One block up or down in deep water. */
        private void dive(int at, Stance stance, int x, int y, int z) {
            for (int to = y - 1; to <= y + 1; to += 2) {
                long there = entering(body.room(stance), x, y, z, x, to, z);
                if (swims(stance, x, to, z) && !Toughness.blocked(there) && may(stance, Toughness.work(there))) reach(at, x, to, z, stance, 1 / body.swim + tearing(at, stance, there), false);
            }
        }

        private void fall(int at, Stance stance, int x, int y, int z) {
            long there = entering(body.room(stance), x, y, z, x, y - 1, z);
            if (Toughness.blocked(there) || !may(stance, Toughness.work(there))) return;
            reach(at, x, y - 1, z, stance, 1 / FALL + tearing(at, stance, there), tearing[at]);
        }

        private double tearing(int at, Stance stance, long there) {
            int work = Toughness.work(there);
            return body.tearing(there, tearing[at]) + (work > 0 && work <= body.shove && !stance.isUnderground() ? CARE : 0);
        }

        /** @param tight something is in its way here, so it may be better off closer to the ground */
        private void change(int at, Stance stance, int x, int y, int z, boolean tight) {
            for (Stance to : Stance.ALL) {
                if (to == stance || !body.can(to)) continue;
                if (!trip.burrows && to.isUnderground() && (to == Stance.SHAFT || !stance.isUnderground())) continue;
                if (to == Stance.SHAFT) {
                    int off = Math.max(Math.abs(x - toX), Math.abs(z - toZ));
                    if (beyond || !trip.digs || y <= trip.toY + 2 || off < trip.shaftFrom || off > trip.shaftTo || swims(stance, x, y, z)) continue;
                } else if (to.isUnderground() && !stance.isUnderground() && !tight) {
                    continue;
                }
                becomes(at, stance, to, x, y, z);
            }
        }

        private void becomes(int at, Stance stance, Stance to, int x, int y, int z) {
            long there = more(body.room(stance), body.room(to), x, y, z);
            int work = Toughness.work(there);
            if (Toughness.blocked(there) || !may(to, work)) return;
            // It gets up where there is room for that, and does not make any
            if (stance.isUnderground() && !to.isUnderground() && work > body.shove) return;
            reach(at, x, y, z, to, body.change + body.tearing(there, tearing[at]), work > body.shove || to == Stance.SHAFT);
        }

        private void digDown(int at, int x, int y, int z) {
            if (y > trip.toY || !stands(Stance.SHAFT, x, y, z)) {
                long there = entering(body.room(Stance.SHAFT), x, y, z, x, y - 1, z);
                if (!Toughness.blocked(there)) {
                    reach(at, x, y - 1, z, Stance.SHAFT, (Toughness.work(there) == 0 ? 1 / FALL : 1 / body.speed(Stance.SHAFT)) + body.tearing(there, true), true);
                }
            }
            if (!stands(Stance.SHAFT, x, y, z)) return;
            for (Stance to : Stance.ALL) {
                if (to == Stance.SHAFT || !body.can(to)) continue;
                // Higher up it only leaves the shaft for a cave, and it only gets up in one
                if (to.isUnderground() ? y <= trip.toY + 2 : opens(to, x, y, z)) becomes(at, Stance.SHAFT, to, x, y, z);
            }
        }

        /** Can it go on from here like that without digging? */
        private boolean opens(Stance stance, int x, int y, int z) {
            for (int[] way : WAYS) {
                long there = entering(body.room(stance), x, y, z, x + way[0] * GRID, y, z + way[1] * GRID);
                if (!Toughness.blocked(there) && Toughness.work(there) <= body.shove) return true;
            }
            return false;
        }

        // ---- What is there ----

        private boolean stands(Stance stance, int x, int y, int z) {
            Room room = body.room(stance);
            int feet = room.footing();
            return Toughness.firm(land.in(x - feet, y - 1, z - feet, x + feet, y - 1, z + feet)) >= room.support() || swims(stance, x, y, z);
        }

        /** Is the water so deep there that it swims? It can stay at any height in that. */
        private boolean swims(Stance stance, int x, int y, int z) {
            return body.swim > 0 && stance != Stance.SHAFT && land.isWet(x, y, z, body.draft);
        }

        /** Is there a wall next to it that it can climb? */
        private boolean holds(int x, int y, int z) {
            Room room = body.room(Stance.UPRIGHT);
            int low = y + room.holdLow(), high = y + room.holdHigh(), grip = Room.GRIP;
            long around = land.in(room.low(x) - grip, low, room.low(z) - grip, room.high(x) + grip, high, room.high(z) + grip) - land.in(room.low(x), low, room.low(z), room.high(x), high, room.high(z));
            return Toughness.firm(around) >= room.hold();
        }

        /** Can it be there without breaking anything, and with a floor under it? */
        private boolean isOpen(Stance stance, int x, int y, int z) {
            return Toughness.open(whole(body.room(stance), x, y, z)) && stands(stance, x, y, z);
        }

        private long whole(Room room, int x, int y, int z) {
            int leg = Room.leg();
            long sides = land.in(room.low(x), y + room.clear(), room.low(z), room.high(x), y + room.height() - 1, room.high(z));
            return room.clear() == 0 ? sides : sides + land.in(x - leg, y, z - leg, x + leg, y + room.clear() - 1, z + leg);
        }

        /** Everything in the place it goes to that was not already around it in the last one. */
        private long entering(Room room, int x, int y, int z, int nx, int ny, int nz) {
            long sides = added(room.low(x), y + room.clear(), room.low(z), room.high(x), y + room.height() - 1, room.high(z),
                    room.low(nx), ny + room.clear(), room.low(nz), room.high(nx), ny + room.height() - 1, room.high(nz));
            if (room.clear() == 0) return sides;
            int leg = Room.leg();
            return sides + LEGS * added(x - leg, y, z - leg, x + leg, y + room.clear() - 1, z + leg,
                    nx - leg, ny, nz - leg, nx + leg, ny + room.clear() - 1, nz + leg);
        }

        /** What is in its way when it takes up another room in the same place. */
        private long more(Room was, Room is, int x, int y, int z) {
            long sides = added(was.low(x), y + was.clear(), was.low(z), was.high(x), y + was.height() - 1, was.high(z),
                    is.low(x), y + is.clear(), is.low(z), is.high(x), y + is.height() - 1, is.high(z));
            if (is.clear() == 0 || was.clear() == 0) return sides;
            int leg = Room.leg(), low = Math.min(was.clear(), is.clear());
            return sides + land.in(x - leg, y + low, z - leg, x + leg, y + is.clear() - 1, z + leg);
        }

        /** The second box without what it has in common with the first one. */
        private long added(int ax0, int ay0, int az0, int ax1, int ay1, int az1, int bx0, int by0, int bz0, int bx1, int by1, int bz1) {
            long all = land.in(bx0, by0, bz0, bx1, by1, bz1);
            // Something that never breaks and that it is already in the middle of does not hold it
            return all == 0 ? 0 : all - land.in(Math.max(ax0, bx0), Math.max(ay0, by0), Math.max(az0, bz0), Math.min(ax1, bx1), Math.min(ay1, by1), Math.min(az1, bz1));
        }

        // ---- The places ----

        private void reach(int last, int x, int y, int z, Stance stance, double seconds, boolean tears) {
            long place = (long) (x - land.area.x()) << 40 | (long) (z - land.area.z()) << 20 | (long) (y - land.area.y()) << 3 | stance.ordinal();
            float cost = (float) ((last < 0 ? 0 : costs[last]) + seconds);
            int at = numbers.get(place);
            if (at < 0) {
                at = found++;
                if (at == places.length) grow();
                numbers.put(place, at);
                places[at] = place;
                guesses[at] = (float) guess(x, y, z, stance);
            } else if (done[at] || costs[at] <= cost) {
                return;
            }
            costs[at] = cost;
            from[at] = last;
            tearing[at] = tears;
            add(at, cost + guesses[at]);
        }

        private void grow() {
            int size = places.length * 2;
            places = Arrays.copyOf(places, size);
            costs = Arrays.copyOf(costs, size);
            guesses = Arrays.copyOf(guesses, size);
            from = Arrays.copyOf(from, size);
            tearing = Arrays.copyOf(tearing, size);
            done = Arrays.copyOf(done, size);
        }

        private int x(int at) {
            return (int) (places[at] >> 40) + land.area.x();
        }

        private int y(int at) {
            return (int) (places[at] >> 3 & 0x1FFFF) + land.area.y();
        }

        private int z(int at) {
            return (int) (places[at] >> 20 & 0xFFFFF) + land.area.z();
        }

        private Stance stance(int at) {
            return Stance.ALL[(int) (places[at] & 7)];
        }

        private Route route(int last, boolean arrives, int looked) {
            List<Step> steps = new ArrayList<>();
            for (int at = last; at >= 0; at = from[at]) {
                boolean leaps = from[at] >= 0 && Math.max(Math.abs(x(at) - x(from[at])), Math.abs(z(at) - z(from[at]))) > GRID;
                steps.add(new Step(x(at), y(at), z(at), stance(at), leaps));
            }
            Collections.reverse(steps);
            return new Route(straight(steps), arrives, costs[last], looked);
        }

        /** Without the corners that only come from looking at every second place. */
        private List<Step> straight(List<Step> steps) {
            List<Step> straight = new ArrayList<>();
            for (int at = 0; at < steps.size(); at++) {
                straight.add(steps.get(at));
                int to = at + 1;
                while (to + 1 < steps.size() && to - at < STRAIGHT && isFree(steps, at, to + 1)) to++;
                at = to - 1;
            }
            return straight;
        }

        /** Can it go straight from one step to a later one on the same height? */
        private boolean isFree(List<Step> steps, int from, int to) {
            Step a = steps.get(from), b = steps.get(to);
            for (int i = from + 1; i <= to; i++) if (steps.get(i).leaps() || steps.get(i).stance() != a.stance() || steps.get(i).y() != a.y()) return false;
            int parts = 2 * Math.max(Math.abs(b.x() - a.x()), Math.abs(b.z() - a.z()));
            for (int i = 0; i <= parts; i++) {
                double part = (double) i / Math.max(1, parts);
                if (!isOpen(a.stance(), (int) Math.floor(a.x() + 0.5 + (b.x() - a.x()) * part), a.y(), (int) Math.floor(a.z() + 0.5 + (b.z() - a.z()) * part))) return false;
            }
            return true;
        }

        // ---- A heap, by what they promise ----

        private void add(int at, float promise) {
            if (waiting == heap.length) {
                heap = Arrays.copyOf(heap, waiting * 2);
                worth = Arrays.copyOf(worth, waiting * 2);
            }
            int hole = waiting++;
            while (hole > 0) {
                int up = (hole - 1) >>> 1;
                if (worth[up] <= promise) break;
                heap[hole] = heap[up];
                worth[hole] = worth[up];
                hole = up;
            }
            heap[hole] = at;
            worth[hole] = promise;
        }

        private int take() {
            int first = heap[0], last = heap[--waiting];
            float promise = worth[waiting];
            int hole = 0;
            while (true) {
                int next = 2 * hole + 1;
                if (next >= waiting) break;
                if (next + 1 < waiting && worth[next + 1] < worth[next]) next++;
                if (worth[next] >= promise) break;
                heap[hole] = heap[next];
                worth[hole] = worth[next];
                hole = next;
            }
            heap[hole] = last;
            worth[hole] = promise;
            return first;
        }
    }
}
