package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Stuff;

/**
 * How much of the day gets to a place the sun itself may not reach: whoever can see the sky is in daylight,
 * on whatever side the sun is. What keeps the sun out keeps the day out as well, so a closed door does and a
 * fence does not. A tunnel full of lava does too.
 *
 * <p>It uses no server types, so it can be tested on its own.
 */
final class Daylight {
    /** Who sees this much of the sky is as much in daylight as in an open field. */
    private static final double PLENTY = 0.05;
    private static final int LOOKS = 120;
    /** The lowest look, as its rise over one block of length. What is under it is the horizon and not the sky. */
    private static final double LOWEST = 0.15;
    /** How far it looks. What is under the open sky there has nothing more over it. */
    private static final double FAR = 64;
    private static final double[][] WAYS = new double[LOOKS][];

    static {
        // Turning by the golden angle while going down spreads them evenly over the sky
        double turn = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < LOOKS; i++) {
            double up = 1 - (i + 0.5) / LOOKS * (1 - LOWEST), out = Math.sqrt(1 - up * up);
            WAYS[i] = new double[]{Math.cos(i * turn) * out, up, Math.sin(i * turn) * out};
        }
    }

    private Daylight() {}

    /**
     * How much daylight there is at a place, 0 to 1.
     *
     * @param heat         knows which blocks with contents are so hot that light gets through
     * @param throughGlass what each layer of glass lets through
     */
    static double at(HeatMap.World world, HeatMap heat, double x, double y, double z, double throughGlass) {
        double seen = 0, enough = LOOKS * PLENTY;
        for (double[] way : WAYS) {
            seen += look(world, heat, x, y, z, way, throughGlass, null);
            if (seen >= enough) return 1;
        }
        return seen / enough;
    }

    /** Where some of the daylight at a place comes in: the last block on its way out to the sky. Null when there is none. */
    static int[] gap(HeatMap.World world, HeatMap heat, double x, double y, double z, double throughGlass) {
        int[] last = new int[3];
        for (double[] way : WAYS) if (look(world, heat, x, y, z, way, throughGlass, last) > 0) return last;
        return null;
    }

    /**
     * Goes one way until something is there.
     *
     * @param last is told the last place on the way that was not under the open sky; may be null
     * @return how much light comes from there
     */
    private static double look(HeatMap.World world, HeatMap heat, double x, double y, double z, double[] way, double throughGlass, int[] last) {
        int atX = (int) Math.floor(x), atY = (int) Math.floor(y), atZ = (int) Math.floor(z);
        int stepX = way[0] > 0 ? 1 : -1, stepZ = way[2] > 0 ? 1 : -1;
        double perX = 1 / Math.max(1e-9, Math.abs(way[0])), perY = 1 / way[1], perZ = 1 / Math.max(1e-9, Math.abs(way[2]));
        double nextX = (stepX > 0 ? atX + 1 - x : x - atX) * perX;
        double nextY = (atY + 1 - y) * perY;
        double nextZ = (stepZ > 0 ? atZ + 1 - z : z - atZ) * perZ;
        int highest = world.highest(atX >> 4, atZ >> 4);
        double light = 1;
        while (true) {
            double gone = Math.min(nextY, Math.min(nextX, nextZ));
            if (gone > FAR) return world.open(atX, atY, atZ) ? light : 0;
            if (gone == nextY) {
                nextY += perY;
                atY++;
            } else {
                int chunkX = atX >> 4, chunkZ = atZ >> 4;
                if (gone == nextX) {
                    nextX += perX;
                    atX += stepX;
                } else {
                    nextZ += perZ;
                    atZ += stepZ;
                }
                if (atX >> 4 != chunkX || atZ >> 4 != chunkZ) highest = world.highest(atX >> 4, atZ >> 4);
            }
            if (atY > highest) continue;
            Stuff stuff = world.at(atX, atY, atZ);
            if (last != null && !world.open(atX, atY, atZ)) {
                last[0] = atX;
                last[1] = atY;
                last[2] = atZ;
            }
            if (stuff == null) {
                if (world.lava(atX, atY, atZ)) return 0;
                continue;
            }
            if (stuff.keeps() && heat.through(atX, atY, atZ)) continue;
            if (!stuff.glass()) return 0;
            light *= throughGlass;
            if (light < 0.02) return 0;
        }
    }

    /**
     * What the sun, the day and the shade do to someone's heat, in points a second.
     *
     * @param light how much of the sun itself is on them, 0 to 1
     * @param day   how much daylight gets to them, 0 to 1
     * @param sun   points a second in the full sun
     * @param share what daylight does of that, 0 to 1
     * @param cool  points a second they lose where neither gets in
     */
    static double heat(double light, double day, double sun, double share, double cool) {
        return sun * Math.max(light, day * share) - (light > 0 ? 0 : cool * (1 - day));
    }
}
