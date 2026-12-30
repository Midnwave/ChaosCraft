package com.blockforge.chaoscraft.api.path;

import java.util.EnumMap;
import java.util.Map;

/**
 * How big something is in each {@link Stance}, how fast it is and how strong. A {@link RouteFinder} asks this what
 * a way costs, and a {@link Walker} goes it by the same numbers, so what looks quickest is quickest.
 */
public final class Physique {
    /** Everything in a box of blocks added up, both corners included, see {@link Toughness}. */
    @FunctionalInterface
    interface Sum {
        long in(int x0, int y0, int z0, int x1, int y1, int z1);
    }

    /**
     * The room it takes.
     *
     * @param width  blocks from side to side, around the block its middle is in
     * @param height from the floor to the top
     * @param clear  so high above the floor its sides begin. Below that there are only its legs, so it stands on
     *               a slope without digging into it
     * @param reach  so high above its floor it gets at somebody
     */
    public record Room(int width, int height, int clear, int reach) {
        /** Legs stand on this many blocks to each side of the middle. */
        private static final int LEG = 1;
        /** So far from its sides it still gets hold of a wall. */
        static final int GRIP = 2;
        /** So many blocks it needs to hold on to for each block of its height. Less is only a pole. */
        private static final int HOLD = 5;

        /** The first block of its width when its middle is there. */
        public int low(int middle) {
            return middle - width / 2;
        }

        public int high(int middle) {
            return low(middle) + width - 1;
        }

        /** How far to each side of its middle there has to be a floor. */
        int footing() {
            return clear > 0 ? LEG : Math.max(LEG, width / 2 - 1);
        }

        /** So many blocks of that floor have to be there. One is enough for a foot, but not for all of it lying down. */
        int support() {
            int side = 2 * footing() + 1;
            return Math.max(1, side * side / 9);
        }

        static int leg() {
            return LEG;
        }

        /** The lowest and the highest block it holds on to when it climbs, above its feet. */
        int holdLow() {
            return 2;
        }

        int holdHigh() {
            return height - 3;
        }

        /** So many blocks there it needs. */
        int hold() {
            return HOLD * (holdHigh() - holdLow() + 1);
        }

        /**
         * Does it get at somebody from where it is, without a wall in between?
         *
         * @param x    where it is, its middle and its floor
         * @param toX  the block they are in
         * @param near with so many blocks between them it still does
         */
        boolean gets(Sum land, int x, int y, int z, int toX, int toY, int toZ, int near) {
            int sideX = Math.clamp(toX, low(x), high(x)), sideZ = Math.clamp(toZ, low(z), high(z));
            if (Math.max(Math.abs(toX - sideX), Math.abs(toZ - sideZ)) > near || toY < y - 2 || toY > y + reach) return false;
            if ((toX != sideX || toZ != sideZ) && Toughness.firm(land.in(Math.min(toX, sideX), toY, Math.min(toZ, sideZ), Math.max(toX, sideX), toY + 1, Math.max(toZ, sideZ))) > 0) return false;
            int top = y + height;
            if (toY <= top) return true;
            // Up there it only gets at them when there is no rock in between
            return Toughness.firm(land.in(low(x), top, low(z), high(x), toY, high(z))) * 2 <= width * width * (toY - top + 1);
        }
    }

    private final Map<Stance, Room> rooms = new EnumMap<>(Stance.class);
    private final double[] speeds = new double[Stance.ALL.length];
    /** Blocks a second up a wall, and on its feet through something it tears down. */
    final double climb, wade;
    /** Work a second, see {@link Toughness}. */
    final double strength;
    /** What it shoves aside without slowing down, in work. */
    final int shove;
    /** Seconds until it tears into something bigger than that, and until it is in another stance. */
    final double windUp, change;

    public Physique(double climb, double wade, double strength, int shove, double windUp, double change) {
        this.climb = climb;
        this.wade = wade;
        this.strength = strength;
        this.shove = shove;
        this.windUp = windUp;
        this.change = change;
    }

    /** @param speed blocks a second, or 0 when it never does that */
    public Physique with(Stance stance, Room room, double speed) {
        rooms.put(stance, room);
        speeds[stance.ordinal()] = speed;
        return this;
    }

    public Room room(Stance stance) {
        return rooms.get(stance);
    }

    /** Blocks a second. */
    public double speed(Stance stance) {
        return speeds[stance.ordinal()];
    }

    /** The same while there is so much work in its way. */
    double speed(Stance stance, int work) {
        double speed = speed(stance);
        return stance == Stance.UPRIGHT && work > shove ? Math.min(speed, wade) : speed;
    }

    public boolean can(Stance stance) {
        return speeds[stance.ordinal()] > 0;
    }

    double fastest() {
        double fastest = 0;
        for (double speed : speeds) fastest = Math.max(fastest, speed);
        return fastest;
    }

    /** Seconds to tear something out of the way. @param already it is in the middle of tearing */
    double tearing(int work, boolean already) {
        if (work <= 0) return 0;
        return work / strength + (work > shove && !already ? windUp : 0);
    }
}
