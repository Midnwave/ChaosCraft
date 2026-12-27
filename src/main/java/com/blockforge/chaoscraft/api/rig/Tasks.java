package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ready-made jobs for a {@link TaskScript}. Each keeps track of one thing and knows the right way to
 * do it, so the script only has to draw it. Create them in {@code make()}.
 */
public final class Tasks {
    private Tasks() {}

    /** How close you have to walk to something to take it. */
    private static final float TAKE = 1.3f;

    private static boolean onIt(Actor actor, float x, float z, float radius) {
        return actor.distanceXZ(x, z) <= radius && actor.air < 1.3f;
    }

    /**
     * Things to punch. Use for breaking weak points, hitting them in order, or picking the real one:
     * call {@link #declare} from look() while they can be hit, and {@link #strike} from onStrike().
     * No more than six at once.
     */
    public static final class WeakPoints {
        /** Ticks between punches that count on one of them. */
        private static final int REST = 8;

        private static final class Point {
            String id;
            float x, y, z, radius;
            int full, health;
            int struckAt = -100;
        }

        private final List<Point> points = new ArrayList<>();

        public void add(String id, float x, float y, float z, float radius, int health) {
            Point p = new Point();
            p.id = id;
            p.x = x;
            p.y = y;
            p.z = z;
            p.radius = radius;
            p.full = health;
            p.health = health;
            points.add(p);
        }

        private Point find(String id) {
            for (Point p : points) if (p.id.equals(id)) return p;
            return null;
        }

        public void move(String id, float x, float y, float z) {
            Point p = find(id);
            if (p == null) return;
            p.x = x;
            p.y = y;
            p.z = z;
        }

        /** Offers every one still standing to be punched this tick. */
        public void declare(Frame f) {
            for (Point p : points) if (p.health > 0) f.target(p.id, p.x, p.y, p.z, p.radius);
        }

        /** Counts a punch. True when it landed on one still standing. */
        public boolean strike(String id, int now) {
            Point p = find(id);
            if (p == null || p.health <= 0 || now - p.struckAt < REST) return false;
            p.struckAt = now;
            p.health--;
            return true;
        }

        /** Like strike, but only the first one still standing counts; a wrong one mends them all. */
        public boolean strikeInOrder(String id, int now) {
            Point next = next();
            if (next != null && next.id.equals(id)) return strike(id, now);
            Point wrong = find(id);
            if (wrong != null && wrong.health > 0) points.forEach(p -> p.health = p.full);
            return false;
        }

        private Point next() {
            for (Point p : points) if (p.health > 0) return p;
            return null;
        }

        public int health(String id) {
            Point p = find(id);
            return p == null ? 0 : p.health;
        }

        public boolean broken(String id) {
            return health(id) <= 0;
        }

        public boolean allBroken() {
            return next() == null;
        }

        /** Walk up to the first one still standing and punch it. */
        public Coach coach(Actor me, String tip) {
            Point p = next();
            return p == null ? Coach.NONE : coach(me, p.id, tip);
        }

        /** Walk up to this one and punch it. */
        public Coach coach(Actor me, String id, String tip) {
            Point p = find(id);
            if (p == null || p.health <= 0) return Coach.NONE;
            float length = (float) Math.hypot(p.x, p.z);
            float back = length < 0.5f ? 0 : 2f / length;
            Coach go = Coach.run(p.x - p.x * back, p.z - p.z * back, tip).lookingAt(p.x, p.z);
            return me.distanceXZ(p.x, p.z) <= 3.5f ? go.striking(id) : go;
        }
    }

    /** Things lying about to be walked over. */
    public static final class Pickups {
        private final List<float[]> spots = new ArrayList<>();
        private final List<Boolean> taken = new ArrayList<>();

        public void add(float x, float z) {
            spots.add(new float[]{x, z});
            taken.add(false);
        }

        /** Takes whatever someone is standing on. Returns which one was just taken, or -1. */
        public int take(List<Actor> actors) {
            for (int i = 0; i < spots.size(); i++) {
                if (taken.get(i)) continue;
                for (Actor actor : actors) {
                    if (onIt(actor, spots.get(i)[0], spots.get(i)[1], TAKE)) {
                        taken.set(i, true);
                        return i;
                    }
                }
            }
            return -1;
        }

        public int size() {
            return spots.size();
        }

        public float x(int i) {
            return spots.get(i)[0];
        }

        public float z(int i) {
            return spots.get(i)[1];
        }

        public boolean taken(int i) {
            return taken.get(i);
        }

        public boolean all() {
            return !taken.contains(false);
        }

        /** Run to the nearest one still lying there. */
        public Coach coach(Actor me, String tip) {
            int best = -1;
            for (int i = 0; i < spots.size(); i++) {
                if (!taken.get(i) && (best < 0 || me.distanceXZ(x(i), z(i)) < me.distanceXZ(x(best), z(best)))) {
                    best = i;
                }
            }
            return best < 0 ? Coach.NONE : Coach.run(x(best), z(best), tip);
        }
    }

    /** One thing to pick up and take somewhere. Call {@link #update} from work(). */
    public static final class Carry {
        private final float goalX, goalZ;
        private float x, z;
        private UUID holder;
        private boolean delivered;

        public Carry(float fromX, float fromZ, float goalX, float goalZ) {
            this.x = fromX;
            this.z = fromZ;
            this.goalX = goalX;
            this.goalZ = goalZ;
        }

        public void update(List<Actor> actors) {
            if (delivered) return;
            Actor carrying = null;
            for (Actor actor : actors) if (actor.id.equals(holder)) carrying = actor;
            if (carrying == null) {
                holder = null;
                for (Actor actor : actors) {
                    if (onIt(actor, x, z, TAKE)) {
                        holder = actor.id;
                        break;
                    }
                }
                return;
            }
            x = carrying.pos.x;
            z = carrying.pos.z;
            if (carrying.distanceXZ(goalX, goalZ) <= 1.8f) delivered = true;
        }

        /** Where the thing is now. */
        public float x() {
            return x;
        }

        public float z() {
            return z;
        }

        public float goalX() {
            return goalX;
        }

        public float goalZ() {
            return goalZ;
        }

        public boolean held() {
            return holder != null;
        }

        public boolean delivered() {
            return delivered;
        }

        public Coach coach(Actor me, String take, String bring) {
            if (delivered) return Coach.NONE;
            if (holder == null) return Coach.run(x, z, take);
            return holder.equals(me.id) ? Coach.run(goalX, goalZ, bring) : Coach.NONE;
        }
    }

    /** A circle that fills while someone stands in it. Call {@link #update} from work(). */
    public static final class Charge {
        public final float x, z, radius;
        private final int needed;
        private int filled;

        public Charge(float x, float z, float radius, int needed) {
            this.x = x;
            this.z = z;
            this.radius = radius;
            this.needed = Math.max(1, needed);
        }

        /** True while someone is standing in it. */
        public boolean update(List<Actor> actors) {
            for (Actor actor : actors) {
                if (onIt(actor, x, z, radius)) {
                    filled = Math.min(needed, filled + 1);
                    return true;
                }
            }
            return false;
        }

        public float fraction() {
            return filled / (float) needed;
        }

        public boolean full() {
            return filled >= needed;
        }

        public Coach coach(String tip) {
            return Coach.run(x, z, tip);
        }
    }

    /**
     * A shot thrown at a spot that can be punched back at whoever threw it. Call {@link #update} from
     * work() and {@link #strike} from onStrike() with {@link #ID}; draw it at {@link #at}.
     */
    public static final class Volley {
        public static final String ID = "volley";

        private final float fromX, fromY, fromZ, toX, toZ;
        private final int flight, pause;
        private int launched;
        private boolean returning;
        private final float[] turned = new float[3];
        private int returned;

        /**
         * @param first  the tick the first one leaves
         * @param flight ticks each takes to arrive; going back is twice as fast
         * @param pause  ticks between one ending and the next leaving
         */
        public Volley(float fromX, float fromY, float fromZ, float toX, float toZ, int first, int flight, int pause) {
            this.fromX = fromX;
            this.fromY = fromY;
            this.fromZ = fromZ;
            this.toX = toX;
            this.toZ = toZ;
            this.launched = first;
            this.flight = Math.max(10, flight);
            this.pause = Math.max(0, pause);
        }

        public boolean flying(int now) {
            return now >= launched;
        }

        public boolean returning() {
            return returning;
        }

        /** How many have been sent back into the thrower. */
        public int returned() {
            return returned;
        }

        /** Where the shot is, {x, y, z}. */
        public float[] at(int now) {
            if (returning) {
                float t = Math.min(1, (now - launched) / (flight / 2f));
                return new float[]{turned[0] + (fromX - turned[0]) * t, turned[1] + (fromY - turned[1]) * t,
                        turned[2] + (fromZ - turned[2]) * t};
            }
            float t = Math.max(0, Math.min(1, (now - launched) / (float) flight));
            return new float[]{fromX + (toX - fromX) * t, fromY + (1.2f - fromY) * t, fromZ + (toZ - fromZ) * t};
        }

        /**
         * Moves it on and offers it to be punched.
         *
         * @return true on the tick a shot nobody stopped lands, so the script can make it hurt there
         */
        public boolean update(Frame f, int now) {
            if (now < launched) return false;
            if (returning) {
                if (now - launched >= flight / 2) {
                    returned++;
                    returning = false;
                    launched = now + pause;
                }
                return false;
            }
            if (now - launched >= flight) {
                launched = now + pause;
                return true;
            }
            float[] at = at(now);
            f.target(ID, at[0], at[1], at[2], 0.9f);
            return false;
        }

        public boolean strike(int now) {
            if (returning || now < launched) return false;
            float[] at = at(now);
            System.arraycopy(at, 0, turned, 0, 3);
            returning = true;
            launched = now;
            return true;
        }

        /** Stand where it is headed and hit it as it comes. */
        public Coach coach(Actor me, int now, String tip) {
            Coach go = Coach.run(toX, toZ, tip).lookingAt(fromX, fromZ);
            if (returning || now < launched) return go;
            float[] at = at(now);
            return me.distanceXZ(at[0], at[2]) <= 3.5f ? go.striking(ID) : go;
        }
    }
}
