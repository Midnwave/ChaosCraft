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

/** The five houses, and how well each of them gets somebody through the day. */
class HousePlanTest {
    /** What the sun passes, by the end of its name. The server looks at the shape instead. */
    private static final List<String> THIN = List.of("torch", "button", "lantern", "ladder", "_wall", "air", "flower_pot");
    /** 9:30 with 4 breaks of 25 seconds, as the settings have it. */
    private static final int DAY = 570, LAST = 510;
    private static final ShadeBreaks BREAKS = new ShadeBreaks(4, 500, LAST * 20);

    /** A house on a wide plain, and one day over it. */
    private static final class Day implements HeatMap.World, HeatMap.Fate {
        final HousePlan plan;
        final Stuff[][][] blocks;
        final HeatMap heat = new HeatMap(this, this);
        double x, y, z;
        double stayed;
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
                        blocks[bx][by][bz] = new Stuff(row.name(), row.seconds(), kind.contains("glass"), false);
                    }
                }
            }
            stand(plan.startX(), plan.startY(), plan.startZ());
        }

        void stand(int x, int y, int z) {
            if (Math.abs(x + 0.5 - this.x) + Math.abs(y + 0.9 - this.y) + Math.abs(z + 0.5 - this.z) > 6) stayed = 0;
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

        /** Lets the day go by. @param each what the player does every second */
        Day pass(java.util.function.ObjIntConsumer<Day> each) {
            for (int second = 0; second < DAY; second++) {
                each.accept(this, second);
                Vector way = SunLine.toSun(angle(second));
                double strength = strength(second);
                Watcher watcher = new Watcher(x, y, z, ++stayed > 90 ? 1.5 : 1);
                heat.begin(way.getX(), way.getY(), strength > 0 ? List.of(watcher) : List.of(), 1, strength,
                        new Rules(0.6, 1.5, 20, 16, true, 96, 0.2), 1);
                heat.finish();
                boolean light = strength > 0 && isLit(way);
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

    /** None is safe by itself, and in each of them somebody who steps out of the light gets nearly to the end. */
    @Test
    void eachGivesADecentChanceAndNoneIsASureWin() throws IOException {
        List<String> wrong = all().parallelStream().map(plan -> {
            Day idle = new Day(plan).pass((day, second) -> {});
            Day busy = new Day(plan);
            busy.spares = 64;
            busy.pass((day, second) -> {
                day.repair(second);
                day.flee(second);
            });
            boolean fine = idle.firstLight > DAY / 2 && idle.worst > 5 && busy.worst <= 45;
            return fine ? "" : plan.name() + ", doing nothing: " + idle + "; moving and repairing: " + busy;
        }).filter(text -> !text.isEmpty()).toList();
        assertEquals(List.of(), wrong);
    }
}
