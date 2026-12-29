package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Rules;
import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Stuff;
import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Watcher;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The houses, and how well each of them gets somebody through the day. */
class HousePlanTest {
    /** What the sun passes, by the end of its name. The server looks at the shape instead. */
    private static final List<String> THIN = List.of("torch", "button", "lantern", "ladder", "_wall", "air", "flower_pot");
    /** 9:30 with 4 breaks of 25 seconds, as the settings have it. */
    private static final int DAY = 570, LAST = 510;
    private static final String STRONG = "citadel";
    private static final ShadeBreaks BREAKS = new ShadeBreaks(4, 500, LAST * 20);

    private static final Siege.Rules SIEGE = new Siege.Rules(usual(SunSetting.CAMP_SECONDS), usual(SunSetting.CAMP_GROWS),
            usual(SunSetting.CAMP_REACH), usual(SunSetting.CAMP_FORGETS));
    /** At its worst there are three times as many attacks as usual. */
    private static final double MORE = usual(SunSetting.CAMP_ATTACKS) / usual(SunSetting.ATTACKS_MOST);

    private static double usual(SunSetting setting) {
        return setting.field().fallback();
    }

    /** A house on a wide plain, and one day over it. */
    private static final class Day implements HeatMap.World, HeatMap.Fate {
        final HousePlan plan;
        final Stuff[][][] blocks;
        final HeatMap heat = new HeatMap(this, this);
        double x, y, z;
        final Siege.Stay stay = new Siege.Stay();
        /** Somewhere else, where nothing happens to the house. */
        boolean away;
        int firstLight = -1, lit;
        double hot, worst;
        int spares;

        Day(HousePlan plan) {
            this.plan = plan;
            blocks = new Stuff[plan.wide()][plan.high()][plan.deep()];
            SunBlocks table = new SunBlocks(SunBlocks.USUAL, 10);
            for (int bx = 0; bx < plan.wide(); bx++) {
                for (int by = 0; by < plan.high(); by++) {
                    for (int bz = 0; bz < plan.deep(); bz++) {
                        String words = plan.at(bx, by, bz);
                        if (words == null) continue;
                        String kind = words.replaceAll("\\[.*", "");
                        if (THIN.stream().anyMatch(kind::endsWith)) continue;
                        SunBlocks.Row row = table.of(kind.toUpperCase(Locale.ROOT));
                        blocks[bx][by][bz] = new Stuff(row.name(), row.seconds(), kind.contains("glass") && !kind.equals("tinted_glass"), false);
                    }
                }
            }
            stand(plan.startX(), plan.startY(), plan.startZ());
        }

        void stand(int x, int y, int z) {
            this.x = x + 0.5;
            this.y = y + 0.9;
            this.z = z + 0.5;
        }

        static double angle(double second) {
            double time = (23100 + second * (24000 + 12900 - 23100) / DAY) / 24000 - 0.25;
            time -= Math.floor(time);
            double angle = (time * 2 + 0.5 - Math.cos(time * Math.PI) / 2) / 3 * 360;
            return angle > 180 ? angle - 360 : angle;
        }

        static double strength(int second) {
            if (second >= LAST) return 3;
            double high = Math.sin(Math.PI * second / DAY);
            return BREAKS.at(second * 20) >= 0 ? 0 : 1 + high * high;
        }

        boolean isLit(Vector way) {
            if (way.getY() < 0.05) return false;
            HeatMap.Line line = new HeatMap.Line(x + way.getX() * 60, y + way.getY() * 60, way.getX(), way.getY());
            for (; line.gone < 60 && !(line.x == Math.floor(x) && line.y == Math.floor(y)); line.step()) {
                Stuff stuff = at(line.x, line.y, (int) z);
                if (stuff != null && !stuff.glass()) return false;
            }
            return true;
        }

        /** Blasts of the attacks, about so many a second while the sun is out, each like that of a lump of magma. */
        double blasts;
        final java.util.Random chance = new java.util.Random(7);

        /** Something comes from the sun at the player, goes off where it hits the house, and heats what it gets at. */
        private void blast(Vector way) {
            double aside = chance.nextGaussian() * 3, tz = z + chance.nextGaussian() * 2;
            HeatMap.Line line = new HeatMap.Line(x + way.getX() * 60 - way.getY() * aside, y + way.getY() * 60 + way.getX() * aside, way.getX(), way.getY());
            int cz = (int) Math.floor(tz);
            while (line.gone < 60 && at(line.x, line.y, cz) == null) line.step();
            if (at(line.x, line.y, cz) == null) return;
            // Every so often it is a boulder or a dying star
            boolean big = chance.nextInt(8) == 0;
            BlastWave.spread(line.x, line.y, cz, line.x + 0.5, line.y + 0.5, tz, big ? 7.5 : 3, new BlastWave.Target() {
                @Override
                public boolean free(int bx, int by, int bz) {
                    return at(bx, by, bz) == null;
                }

                @Override
                public boolean hit(int bx, int by, int bz, double far) {
                    heat.heat(bx, by, bz, (big ? 78 : 28) * (1 - 0.7 * far) / at(bx, by, bz).seconds());
                    return at(bx, by, bz) == null;
                }
            });
        }

        /** Lets the day go by. @param each what the player does every second */
        Day pass(java.util.function.ObjIntConsumer<Day> each) {
            for (int second = 0; second < DAY; second++) {
                each.accept(this, second);
                Vector way = SunLine.toSun(angle(second));
                double strength = strength(second);
                stay.pass(1, away ? x + 200 : x, z, strength > 0, false, SIEGE);
                double siege = away ? 0 : stay.share();
                Watcher watcher = new Watcher(x, y, z, 1 + siege * (usual(SunSetting.CAMP_SPEED) - 1));
                heat.begin(way.getX(), way.getY(), strength > 0 && !away ? List.of(watcher) : List.of(), 1, strength,
                        new Rules(0.6, 1.5, 20, 16, true, 96, 0.2), 1);
                heat.finish();
                if (strength > 0 && way.getY() > 0.05 && !away) {
                    for (double left = blasts * (second >= LAST ? 1.5 : 1) * (1 + MORE * siege); left > chance.nextDouble(); left--) blast(way);
                }
                boolean light = strength > 0 && !away && isLit(way);
                // As the settings have it: 6 seconds of morning sun until someone burns, 8 in the shade to cool down
                hot = Math.clamp(hot + (light ? strength / 6 : -1.0 / 8), 0, 1);
                if (!light) continue;
                lit++;
                if (hot >= 1) worst++;
                if (firstLight < 0) firstLight = second;
            }
            return this;
        }

        /** The nearest place inside that is still in the shade. */
        void flee(int second) {
            Vector way = SunLine.toSun(angle(second));
            double fromX = x, fromY = y, fromZ = z;
            if (strength(second) == 0 || !isLit(way)) return;
            record Spot(int x, int y, int z, double far) {}
            List<Spot> spots = new ArrayList<>();
            for (int bx = 1; bx < plan.wide() - 1; bx++) {
                for (int by = 1; by < plan.high() - 2; by++) {
                    for (int bz = 1; bz < plan.deep() - 1; bz++) {
                        double far = Math.abs(bx + 0.5 - fromX) + 2 * Math.abs(by + 0.9 - fromY) + Math.abs(bz + 0.5 - fromZ);
                        if (far < 26 && isRoom(bx, by, bz) && isRoom(bx, by + 1, bz) && at(bx, by - 1, bz) != null) spots.add(new Spot(bx, by, bz, far));
                    }
                }
            }
            spots.sort(Comparator.comparingDouble(Spot::far));
            for (Spot spot : spots) {
                stand(spot.x, spot.y, spot.z);
                if (!isLit(way)) return;
            }
            stand((int) fromX, (int) fromY, (int) fromZ);
        }

        private boolean isRoom(int x, int y, int z) {
            String words = plan.at(x, y, z);
            return words != null && (words.equals(HousePlan.AIR) || words.endsWith("_carpet"));
        }

        /** One block a second: a hole over their head, or else the most cracked one of the walls inside that is in the way. */
        void repair(int second) {
            if (spares == 0 || strength(second) == 0) return;
            Vector way = SunLine.toSun(angle(second));
            HeatMap.Line line = new HeatMap.Line(x + way.getX() * 6, y + way.getY() * 6, way.getX(), way.getY());
            for (; isLit(way) && line.gone < 6; line.step()) {
                if (!"obsidian".equals(plan.at(line.x, line.y, (int) z))) continue;
                blocks[line.x][line.y][(int) z] = new Stuff("*OBSIDIAN", 75, false, false);
                spares--;
                return;
            }
            double across = x * way.getY() - y * way.getX();
            List<HeatMap.Hot> cracked = new ArrayList<>();
            for (HeatMap.Hot block : heat.hot()) {
                Stuff stuff = at(block.x, block.y, block.z);
                boolean inTheWay = Math.abs((block.x + 0.5) * way.getY() - (block.y + 0.5) * way.getX() - across) < 1.6
                        && Math.abs(block.z + 0.5 - z) < 1.1;
                if (inTheWay && block.stage() >= 6 && stuff != null && stuff.kind().contains("OBSIDIAN")) cracked.add(block);
            }
            cracked.stream().max(Comparator.comparingInt(HeatMap.Hot::stage)).ifPresent(block -> {
                heat.forget(block.x, block.y, block.z);
                spares--;
            });
        }

        @Override
        public Stuff at(int x, int y, int z) {
            return x < 0 || y < 0 || z < 0 || x >= plan.wide() || y >= plan.high() || z >= plan.deep() ? null : blocks[x][y][z];
        }

        @Override
        public boolean placed(int x, int y, int z) {
            return true;
        }

        @Override
        public boolean doomed(int x, int y, int z) {
            return false;
        }

        @Override
        public int highest(int chunkX, int chunkZ) {
            return plan.high();
        }

        @Override
        public boolean cloudy(double p, int z) {
            return false;
        }

        @Override
        public boolean open(int x, int y, int z) {
            return true;
        }

        @Override
        public void cracked(HeatMap.Hot block, int stage) {}

        @Override
        public void burned(int x, int y, int z, Stuff stuff) {
            blocks[x][y][z] = null;
        }

        @Override
        public String toString() {
            return (firstLight < 0 ? "no sun inside" : "sun inside after " + firstLight / 60 + ":" + String.format("%02d", firstLight % 60))
                    + ", " + lit + " s in it, " + (int) worst + " s on fire, " + spares + " spare blocks left";
        }
    }

    private static List<HousePlan> all() throws IOException {
        List<HousePlan> plans = new ArrayList<>();
        for (String name : HousePlan.NAMES) plans.add(HousePlan.load(name));
        return plans;
    }

    @Test
    void eachHasRoomForWhoeverIsInside() throws IOException {
        for (HousePlan plan : all()) {
            assertFalse(plan.title().isBlank());
            assertFalse(plan.about().isBlank());
            String under = plan.at(plan.startX(), plan.startY() - 1, plan.startZ());
            assertTrue(under != null && !under.equals(HousePlan.AIR), plan.name() + " has a floor");
            for (int up = 0; up < 2; up++) {
                String there = plan.at(plan.startX(), plan.startY() + up, plan.startZ());
                assertTrue(there.equals(HousePlan.AIR) || there.endsWith("_carpet"), plan.name() + " has " + there + " where the player is");
            }
            assertTrue(plan.ground() >= 0 && plan.ground() < plan.high());
        }
    }

    @Test
    void eachIsMadeOfBlocksThatAreKnownAndUsedAndHasALightAndADoor() throws IOException {
        for (HousePlan plan : all()) {
            Set<Character> used = new java.util.HashSet<>();
            for (List<String> layer : plan.layers()) for (String row : layer) for (char kind : row.toCharArray()) used.add(kind);
            for (char kind : used) assertTrue(kind == '~' || plan.kinds().containsKey(kind), plan.name() + " does not say what " + kind + " is");
            for (Map.Entry<Character, String> kind : plan.kinds().entrySet()) {
                assertTrue(used.contains(kind.getKey()), plan.name() + " has no " + kind.getValue());
            }
            assertTrue(plan.kinds().containsValue("sea_lantern"), plan.name() + " is dark inside");
            assertTrue(plan.kinds().values().stream().anyMatch(kind -> kind.contains("_door[")), plan.name() + " has no door");
            assertTrue(plan.kinds().containsValue(plan.spare()), plan.name() + " cannot be repaired with what comes with it");
        }
    }

    /** Seconds of full sun that the weakest side of a house takes; the same block again counts for less, as in the game. */
    private static double strength(HousePlan plan) {
        Day house = new Day(plan);
        double least = Double.MAX_VALUE;
        for (int[] way : new int[][]{{1, 0}, {-1, 0}, {0, 1}}) {
            Map<String, Integer> before = new java.util.HashMap<>();
            double seconds = 0;
            for (int i = 1; i < 60; i++) {
                Stuff stuff = house.at(plan.startX() + way[0] * i, plan.startY() + 1 + way[1] * i, plan.startZ());
                if (stuff != null) seconds += stuff.seconds() * Math.pow(0.6, before.merge(stuff.kind(), 1, Integer::sum) - 1);
            }
            least = Math.min(least, seconds);
        }
        return least;
    }

    private enum Habit {
        /** Stays, and does nothing about it. */
        SITS,
        /** Stays, repairs the walls and steps out of the light. */
        MENDS,
        /** The same, but is somewhere else in every shade break and for half a minute after it. */
        LEAVES
    }

    /** One day with the attacks in it, and what comes of the player in there. */
    private static Day storm(HousePlan plan, double blasts, int seed, Habit habit) {
        Day day = new Day(plan);
        day.blasts = blasts;
        day.chance.setSeed(seed);
        if (habit != Habit.SITS) day.spares = 64;
        return day.pass((now, second) -> {
            now.away = habit == Habit.LEAVES && java.util.stream.IntStream.of(0, 15, 30).anyMatch(ago -> second >= ago && BREAKS.at((second - ago) * 20) >= 0);
            if (habit == Habit.SITS || now.away) return;
            now.repair(second);
            now.flee(second);
        });
    }

    /** Nobody gets through the day in the Citadel without ever leaving it. Who leaves it now and then has a good chance. */
    @Test
    void theStrongOneHelpsALotButNotWhoNeverLeavesIt() throws IOException {
        HousePlan strong = HousePlan.load(STRONG);
        List<HousePlan> others = all().stream().filter(plan -> !plan.name().equals(STRONG)).toList();
        double times = strength(strong) / others.stream().mapToDouble(HousePlanTest::strength).average().orElseThrow();
        assertTrue(times > 2.6 && times < 3.4, "it is " + times + " times as strong as the others");

        record Try(Habit habit, double blasts, int seed) {}
        List<Try> tries = new ArrayList<>();
        for (Habit habit : Habit.values()) {
            for (double blasts : new double[]{0.8, 1.2}) for (int seed = 1; seed <= 8; seed++) tries.add(new Try(habit, blasts, seed));
        }
        Map<Habit, List<Day>> days = new java.util.concurrent.ConcurrentHashMap<>();
        tries.parallelStream().forEach(one -> days.computeIfAbsent(one.habit, habit -> java.util.Collections.synchronizedList(new ArrayList<>()))
                .add(storm(strong, one.blasts, one.seed, one.habit)));

        List<Day> sits = days.get(Habit.SITS), mends = days.get(Habit.MENDS), leaves = days.get(Habit.LEAVES);
        assertEquals(16, sits.stream().filter(day -> day.worst > 20).count(), "sitting there is no way through: " + sits);
        assertTrue(sits.stream().filter(day -> day.firstLight > DAY / 3).count() >= 14, "it holds for a good while: " + sits);
        assertTrue(mends.stream().filter(day -> day.worst > 10).count() >= 15, "neither is repairing it all day: " + mends);
        assertTrue(leaves.stream().filter(day -> day.lit == 0 || day.firstLight > LAST).count() >= 14, "but leaving it now and then is: " + leaves);
        assertTrue(leaves.stream().filter(day -> day.worst <= 5).count() >= 14, leaves.toString());

        for (HousePlan plan : others) {
            Day day = storm(plan, 0.8, 1, Habit.SITS);
            assertTrue(day.lit > 0 && day.firstLight < DAY / 3, plan.name() + ": " + day);
        }
    }

    /** Also without any attack none is safe for who stays in it, and each of them is for who does not. */
    @Test
    void eachGivesADecentChanceAndNoneIsASureWin() throws IOException {
        List<String> wrong = all().parallelStream().filter(plan -> !plan.name().equals(STRONG)).map(plan -> {
            Day sits = storm(plan, 0, 1, Habit.SITS), leaves = storm(plan, 0, 1, Habit.LEAVES);
            boolean fine = sits.firstLight > DAY / 3 && sits.worst > 20 && leaves.worst <= 5;
            return fine ? "" : plan.name() + ", never leaving: " + sits + "; leaving now and then: " + leaves;
        }).filter(text -> !text.isEmpty()).toList();
        assertEquals(List.of(), wrong);
    }
}
