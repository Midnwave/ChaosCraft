package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Shout;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import com.blockforge.chaoscraft.modes.bloodnight.NightTest.Hit;
import com.blockforge.chaoscraft.modes.bloodnight.Teleports.Why;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.boat.OakBoat;
import org.bukkit.entity.minecart.RideableMinecart;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** The chase: wherever somebody hides and whatever somebody puts in its way, it gets there and strikes. */
final class ChaseScenes {
    private static final String PART = "chase";
    private static final int SECOND = Scene.SECOND;

    private ChaseScenes() {}

    static List<Scene> all() {
        return List.of(new Open(), new House("a box of planks", Material.OAK_PLANKS, 1), new House("a bunker with thick walls", Material.DEEPSLATE_BRICKS, 3),
                new House("a room made of obsidian", Material.OBSIDIAN, 2), new House("a room made of chests", Material.CHEST, 1), new Digger(false), new Digger(true),
                new Swimmer(false), new Swimmer(true), new Runner(), new Tower(1, 100), new Tower(7, 40), new Platform(false), new Platform(true),
                new Trapper(), new Jailer(), new Bystander(), new Escaper(), new Crowd(), new Last(), new Killer());
    }

    /** What these scenes share: it comes for somebody, and nothing may keep it from getting there. */
    private abstract static class Hunt extends Scene {
        /** Seconds it may take, next to the time it needs to run there from as far away as it turns up. */
        private static final int PATIENCE = 35, FAR = 80;
        /** When it leaps or falls it is faster than when it runs, but only so much, and so many blocks in a tick are always fine. */
        private static final double FASTER = 2.2, FINE = 2;

        private final String name;
        StandIn hides;
        /** How it has carried itself on the way. */
        private final Set<Stance> stances = EnumSet.noneOf(Stance.class);
        private Location last;
        private boolean jumped;
        /** How often it has turned up somewhere without going there. */
        private int turnedUp;
        /** For how many ticks it has been after them, when it got to them, and how many had been hit before that. */
        private int hunted, got, since;

        Hunt(String name, String title) {
            super(PART, title, true);
            this.name = name;
        }

        @Override
        List<StandIn> cast() {
            onlyChase();
            // Without that it could only look at a house from the outside
            on(BloodSetting.BREAKS);
            // It has to go there, and stays with them
            off(BloodSetting.TELEPORTS, BloodSetting.BREAKS_OFF);
            return List.of(hides = new StandIn(name, home));
        }

        /** It can teleport as well, with the pauses it usually has. */
        final void teleports() {
            on(BloodSetting.TELEPORTS, BloodSetting.TELEPORT_PAUSE, BloodSetting.TELEPORT_SAME, BloodSetting.TELEPORT_GRIP_1, BloodSetting.TELEPORT_GRIP_2,
                    BloodSetting.TELEPORT_GRIP_3, BloodSetting.TELEPORT_FAR, BloodSetting.TELEPORT_MOST);
        }

        /** The same, but only when it does not get to somebody in any other way. */
        final void teleportsAtLast() {
            teleports();
            mode.config().pretend(BloodSetting.TELEPORT_FAR, BloodSetting.TELEPORT_FAR.field().max());
        }

        final boolean hasTeleported(Why... whys) {
            return test.teleports().stream().anyMatch(one -> List.of(whys).contains(one.why()));
        }

        /** It has to go everywhere, and may not suddenly be there. */
        @Override
        void watch() {
            Giant giant = mode.giant();
            Location at = giant == null ? null : giant.at();
            if (at != null) {
                stances.add(giant.stance());
                double far = last == null || giant.turnedUp() != turnedUp ? 0 : at.distance(last);
                turnedUp = giant.turnedUp();
                if (!jumped && far > Math.max(FINE, FASTER * mode.config().number(BloodSetting.RUNS) / SECOND)) {
                    jumped = true;
                    test.problem(String.format(Locale.ROOT, "it got on by %.1f blocks in one tick, to where it %s", far, giant.says()));
                }
            }
            last = at;
        }

        /** What they do while it is after them, every tick. */
        void act() {}

        /** It has to get to them and strike. @param who what they do, like "in the open" */
        final Script caught(Script script, String who) {
            int most = (int) (SECOND * (PATIENCE + FAR / mode.config().number(BloodSetting.RUNS)));
            return script.then(() -> {
                hunted = got = 0;
                since = test.hits().size();
                stances.clear();
            }).until(most, () -> "it did not hit somebody " + who + " within " + most / SECOND + " seconds. "
                    + (got > 0 ? "It got to them after " + got / SECOND + " seconds" : "It never got to them") + ". They were at " + says(hides.at()) + ", and it "
                    + (mode.giant() == null ? "was gone" : mode.giant().says()), () -> {
                if (mode.giant() == null) return false;
                act();
                hunted++;
                if (got == 0 && mode.giant().reaches(hides.at())) got = hunted;
                return wasHit(hides, since);
            }).then(() -> {
                Hit hit = hit(hides, since);
                if (hit != null) test.note(String.format(Locale.ROOT, "%s after %.1f seconds: %s", hit.attack(), hunted / (double) SECOND,
                        stances.stream().map(Stance::name).collect(Collectors.joining(", ")).toLowerCase(Locale.ROOT)));
            });
        }

        final boolean wasSeen(Stance stance) {
            return stances.contains(stance);
        }

        private static String says(Location at) {
            return at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ();
        }

        /** Blocks all around it, also above and below. @return where it was then */
        final Location cage(Material walls) {
            int thick = 2, inside = 3, high = 12, side = inside + thick;
            Location at = mode.giant().at();
            for (int dx = -side; dx <= side; dx++) {
                for (int dz = -side; dz <= side; dz++) {
                    for (int dy = -thick; dy < high + thick; dy++) {
                        if (Math.abs(dx) <= inside && Math.abs(dz) <= inside && dy >= 0 && dy < high) continue;
                        test.build(hides, at.getBlockX() + dx, at.getBlockY() + dy, at.getBlockZ() + dz, walls);
                    }
                }
            }
            return at;
        }
    }

    /** Somebody who only stands there. */
    static final class Open extends Hunt {
        Open() {
            super("Sleeper", "It gets to somebody in the open");
        }

        @Override
        void write(Script script) {
            caught(chase(script), "in the open");
        }
    }

    /** Somebody with walls all around them, also above and below. */
    static final class House extends Hunt {
        private final String what;
        private final Material walls;
        private final int thick;
        private final List<Location> built = new ArrayList<>();

        House(String what, Material walls, int thick) {
            super("Builder", "It gets into " + what);
            this.what = what;
            this.walls = walls;
            this.thick = thick;
        }

        @Override
        void write(Script script) {
            script.then(this::build);
            caught(chase(script), "in " + what);
            if (walls == Material.CHEST) script.expect("chests were broken", () -> built.stream().allMatch(this::stands));
            else script.expect("it got to them and all the walls are still there", () -> !built.stream().allMatch(this::stands));
        }

        private boolean stands(Location at) {
            return at.getBlock().getType() == walls;
        }

        /** Three blocks wide, long and high inside. */
        private void build() {
            for (int dx = -1 - thick; dx <= 1 + thick; dx++) {
                for (int dz = -1 - thick; dz <= 1 + thick; dz++) {
                    for (int dy = -thick; dy < 3 + thick; dy++) {
                        if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && dy >= 0 && dy < 3) continue;
                        test.build(hides, x + dx, y + dy, z + dz, walls);
                        built.add(new Location(home.getWorld(), x + dx, y + dy, z + dz));
                    }
                }
            }
        }
    }

    /** Somebody at the end of a tunnel that is as narrow as it gets, with the way down closed behind them. */
    static final class Digger extends Hunt {
        private static final int DEEP = 20, LONG = 8;
        private final boolean flat;

        Digger(boolean flat) {
            super("Digger", flat ? "It squeezes itself flat to get to a tunnel" : "It digs a big tunnel to get to a small one");
            this.flat = flat;
        }

        @Override
        List<StandIn> cast() {
            on(flat ? BloodSetting.FLAT_TUNNEL : BloodSetting.FULL_TUNNEL);
            off(flat ? BloodSetting.FULL_TUNNEL : BloodSetting.FLAT_TUNNEL);
            return super.cast();
        }

        @Override
        void write(Script script) {
            script.then(() -> {
                for (int down = 1; down <= DEEP; down++) test.dig(hides, x, y - down, z);
                for (int far = 1; far <= LONG; far++) {
                    test.dig(hides, x + far, y - DEEP, z);
                    test.dig(hides, x + far, y - DEEP + 1, z);
                }
                test.build(hides, x, y - 1, z, Material.COBBLESTONE);
                hides.at(place(LONG, -DEEP, 0));
            });
            caught(chase(script), "in a tunnel under the ground")
                    .expect("it dug another kind of tunnel than it may", () -> !wasSeen(flat ? Stance.TUNNEL : Stance.FLAT));
        }
    }

    /** Somebody in the middle of a deep pool, or in a boat on it. */
    static final class Swimmer extends Hunt {
        private static final int WIDE = 7, DEEP = 8;
        /** So far around the pool what is left of the boat can be, in blocks, and it cannot be any older than this, in ticks. */
        private static final double AROUND = 20;
        private static final int FRESH = 40;
        private final boolean rides;
        private Boat boat;

        Swimmer(boolean rides) {
            super("Swimmer", rides ? "It smashes a boat with somebody in it" : "It gets to somebody in deep water");
            this.rides = rides;
        }

        @Override
        void write(Script script) {
            script.then(() -> {
                for (int dx = -WIDE; dx <= WIDE; dx++) {
                    for (int dz = -WIDE; dz <= WIDE; dz++) {
                        for (int down = 1; down <= DEEP; down++) {
                            test.dig(hides, x + dx, y - down, z + dz);
                            test.pour(hides, x + dx, y - down, z + dz);
                        }
                    }
                }
                if (!rides) {
                    hides.at(place(0, -1, 0));
                    return;
                }
                test.brings(boat = home.getWorld().spawn(home, OakBoat.class));
                hides.vehicle = boat;
            });
            caught(chase(script), rides ? "in a boat" : "in deep water");
            if (rides) script.expect("their boat is still whole", () -> hides.vehicle == null && !boat.isValid()).then(this::tidy);
        }

        /** The boat has dropped as an item, and nobody else will pick it up. */
        private void tidy() {
            home.getWorld().getNearbyEntitiesByType(Item.class, home, AROUND, item -> item.getItemStack().getType() == Material.OAK_BOAT && item.getTicksLived() < FRESH).forEach(Entity::remove);
        }
    }

    /** Somebody who runs away from it as fast as players can. */
    static final class Runner extends Hunt {
        private Vector way;

        Runner() {
            super("Runner", "It catches up with somebody who runs away");
        }

        @Override
        void write(Script script) {
            caught(chase(script), "who runs away");
        }

        @Override
        void act() {
            Location at = hides.at();
            if (way == null) way = at.toVector().subtract(mode.giant().at().toVector()).setY(0).normalize().multiply(SPRINTS / SECOND);
            hides.at(ground(at.add(way)));
        }
    }

    /** Somebody on top of a tower. A thin one it tears down, and on a thick one it climbs up to them. */
    static final class Tower extends Hunt {
        /** So much room there has to be over it, in blocks. */
        private static final int ROOM = 20;
        private final int wide, high;
        private boolean climbed;

        Tower(int wide, int high) {
            super("Climber", wide == 1 ? "It tears down a thin tower that is " + high + " blocks high" : "It climbs up a thick tower");
            this.wide = wide;
            this.high = high;
        }

        /** From down there it would throw something at them, and never climb. */
        @Override
        boolean allows(String attack) {
            return wide == 1 || !attack.equals("thrown_ground");
        }

        @Override
        void act() {
            climbed |= mode.giant().doing() == Pose.CLIMB;
            falls(hides);
        }

        @Override
        void write(Script script) {
            script.then(() -> {
                int top = Math.min(high, home.getWorld().getMaxHeight() - ROOM - y), side = wide / 2;
                for (int up = 0; up < top; up++) {
                    for (int dx = -side; dx <= side; dx++) for (int dz = -side; dz <= side; dz++) test.build(hides, x + dx, y + up, z + dz, Material.COBBLESTONE);
                }
                hides.at(place(0, top, 0));
            });
            caught(chase(script), "on a tower");
            if (wide == 1) script.expect("the tower still stands", () -> home.getBlock().getType() != Material.COBBLESTONE);
            else script.expect("it did not climb", () -> climbed);
        }
    }

    /** Somebody on a platform that nothing holds up. It throws the ground at a small one, and on a big one it suddenly stands next to them. */
    static final class Platform extends Hunt {
        private static final int HIGH = 40, SMALL = 2, BIG = 12;
        private final boolean big;

        Platform(boolean big) {
            super("Climber", big ? "It teleports onto a platform in the air when there is room for it" : "It throws the ground at a small platform in the air");
            this.big = big;
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            if (big) teleportsAtLast();
            return cast;
        }

        /** Otherwise it does not even have to go up there. */
        @Override
        boolean allows(String attack) {
            return !big || Melee.KINDS.stream().anyMatch(kind -> kind.id().equals(attack));
        }

        @Override
        void act() {
            falls(hides);
        }

        private boolean isWhole(int side) {
            for (int dx = -side; dx <= side; dx++) {
                for (int dz = -side; dz <= side; dz++) if (home.getWorld().getType(x + dx, y + HIGH, z + dz) != Material.OAK_PLANKS) return false;
            }
            return true;
        }

        @Override
        void write(Script script) {
            int side = big ? BIG : SMALL;
            script.then(() -> {
                for (int dx = -side; dx <= side; dx++) for (int dz = -side; dz <= side; dz++) test.build(hides, x + dx, y + HIGH, z + dz, Material.OAK_PLANKS);
                hides.at(place(0, HIGH + 1, 0));
            });
            caught(chase(script), "on a platform in the air");
            if (big) script.expect("it did not teleport to them because it had no other way", () -> hasTeleported(Why.NO_WAY));
            else script.expect("it did not break the platform", () -> !isWhole(side));
        }
    }

    /** Somebody who builds obsidian around it, takes the ground away under it, puts it into webs, and tries to have it carried off. */
    static final class Trapper extends Hunt {
        private static final int PIT = 6, DEEP = 18, AWAY = 10, WEBS = 2, HIGH = 12;
        private Location trap;

        Trapper() {
            super("Trapper", "Nothing holds it: a cage, a pit, webs, pistons, a minecart and a portal");
        }

        @Override
        void write(Script script) {
            chase(script).then(() -> trap = cage(Material.OBSIDIAN));
            isFree(script, "its cage").then(this::pit);
            caught(script, "who digs the ground away under it").then(this::webs);
            isFree(script, "webs with pistons all around them").then(this::carry);
        }

        private Script isFree(Script script, String from) {
            int free = mode.config().ticks(BloodSetting.FREE_AFTER) + 8 * SECOND;
            return script.until(free, () -> "it is still in " + from + " after " + free / SECOND + " seconds, it " + mode.giant().says(), () -> mode.giant().at().distance(trap) > AWAY);
        }

        private void pit() {
            Location at = mode.giant().at();
            for (int dx = -PIT; dx <= PIT; dx++) {
                for (int dz = -PIT; dz <= PIT; dz++) {
                    for (int down = 1; down <= DEEP; down++) test.dig(hides, at.getBlockX() + dx, at.getBlockY() - down, at.getBlockZ() + dz);
                }
            }
        }

        private void webs() {
            trap = mode.giant().at();
            hides.at(away());
            int side = WEBS + 1;
            for (int dx = -side; dx <= side; dx++) {
                for (int dz = -side; dz <= side; dz++) {
                    boolean inside = Math.abs(dx) <= WEBS && Math.abs(dz) <= WEBS;
                    String to = dx == -side ? "east" : dx == side ? "west" : dz < 0 ? "south" : "north";
                    for (int up = 0; up < HIGH; up++) {
                        test.build(hides, trap.getBlockX() + dx, trap.getBlockY() + up, trap.getBlockZ() + dz,
                                inside ? Material.COBWEB.createBlockData() : Material.PISTON.createBlockData("[extended=true,facing=" + to + "]"));
                    }
                }
            }
        }

        private void carry() {
            LivingEntity body = mode.giant() == null ? null : mode.giant().mob();
            if (body == null) {
                test.problem("nobody could hit it, as its body is gone");
                return;
            }
            expect("a minecart that picks it up", false, new EntityMountEvent(body, home.getWorld().createEntity(body.getLocation(), RideableMinecart.class)));
            expect("a portal it stands in", false, new EntityPortalEvent(body, body.getLocation(), home));
        }
    }

    /** Somebody who locks it in with blocks that it cannot break. */
    static final class Jailer extends Hunt {
        Jailer() {
            super("Jailer", "It teleports out of a cage that never breaks");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            teleportsAtLast();
            return cast;
        }

        @Override
        void write(Script script) {
            chase(script).then(() -> cage(Material.BEDROCK));
            caught(script, "who has locked it in").expect("it got out in some other way than with a teleport", () -> hasTeleported(Why.NO_WAY, Why.STUCK));
        }
    }

    /** Two who stand next to each other. It is only after one of them. */
    static final class Bystander extends Hunt {
        /** What hits them within so many ticks was the same sweep. */
        private static final int TOGETHER = 5;
        private StandIn other;

        Bystander() {
            super("Victim", "Its claws also hit whoever only stands next to somebody");
        }

        @Override
        List<StandIn> cast() {
            return List.of(super.cast().getFirst(), other = new StandIn("Bystander", place(2, 0, 0)));
        }

        @Override
        boolean allows(String attack) {
            return attack.equals("claw_sweep");
        }

        private boolean wereHitTogether() {
            UUID one = hides.player.getUniqueId(), two = other.player.getUniqueId();
            return test.hits().stream().filter(hit -> hit.who().equals(one))
                    .anyMatch(hit -> test.hits().stream().anyMatch(next -> next.who().equals(two) && Math.abs(next.at() - hit.at()) <= TOGETHER));
        }

        @Override
        void write(Script script) {
            caught(chase(script), "next to somebody else").until(20 * SECOND, "it never hits both of them at once", this::wereHitTogether);
        }
    }

    /** Somebody who gets away from it again and again. */
    static final class Escaper extends Hunt {
        /** They do that for so long, in seconds, each time when it has been so close to them for a second, in blocks. */
        private static final int LASTS = 80;
        private static final double CLOSE = 25;
        /** So often it teleports to them in that time at least. Without its grip on them it would be three times. */
        private static final int OFTEN = 5;
        private int close;
        private boolean told;

        Escaper() {
            super("Escaper", "It remembers whoever gets away, and turns up near them sooner each time");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            teleports();
            on(BloodSetting.GRIP_MOST, BloodSetting.GRIP_AWAY, BloodSetting.GRIP_UNSEEN, BloodSetting.STATIC_FAR, BloodSetting.STATIC_CLOSE);
            return cast;
        }

        /** This is not about that. */
        @Override
        boolean allows(String attack) {
            return false;
        }

        private String on(String what) {
            return mode.hud().value(hides.player.getUniqueId(), what);
        }

        @Override
        void act() {
            told |= !on("big").isEmpty();
            close = mode.giant().isUp() && !mode.mind().teleports().isOnItsWay() && mode.giant().distance(hides.at()) < CLOSE ? close + 1 : 0;
            if (close < SECOND) return;
            close = 0;
            hides.at(away());
        }

        @Override
        void write(Script script) {
            int most = (int) BloodSetting.GRIP_MOST.field().fallback();
            chase(script).during(LASTS * SECOND, this::act).then(() -> {
                int grip = mode.mind().grip().level(hides.player.getUniqueId()), often = test.teleports().size();
                test.note("it teleported to them " + often + " times in " + LASTS + " seconds");
                if (grip != most) test.problem("it remembers them " + grip + " times and not " + most);
                if (often < OFTEN) test.problem("it only teleports to them " + often + " times in " + LASTS + " seconds");
                if (test.strays() * 2 > often) test.problem("it cannot find a place close to them for more than half of its teleports");
            })
                    .expect("the screen does not say that it remembers them", () -> told || mode.config().shout(Shout.GRIP, "").isBlank())
                    .expect("the static goes away although it remembers them", () -> ScreenCheck.has(this::on, "static_" + NightScreen.STRENGTHS))
                    .expect("its teleports cannot be heard", () -> heard(hides, Text.TELEPORT) && heard(hides, Text.LAUGH) && heard(hides, Text.BIG_SCREAM));
        }
    }

    /** Four players, each of them somewhere else. */
    static final class Crowd extends Hunt {
        /** For so long, in seconds, and so far from the middle, in blocks. */
        private static final int LASTS = 120;
        private static final double APART = 40;
        /** It needs a moment to make up its mind, and some more until it is there, in seconds. */
        private static final int MOMENT = 5, WAY = 15;

        /** How long it has been after somebody in a row, how long they have been alone, and the longest of each, in ticks. */
        private static final class Turns {
            private int now, alone, longest, loneliest;
        }

        private final List<StandIn> all = new ArrayList<>();
        private final List<Turns> turns = new ArrayList<>();

        Crowd() {
            super("First", "It goes from one player to the next and leaves nobody alone");
        }

        @Override
        List<StandIn> cast() {
            all.addAll(super.cast());
            for (String name : List.of("Second", "Third", "Fourth")) all.add(new StandIn(name, home));
            all.forEach(who -> turns.add(new Turns()));
            teleports();
            on(BloodSetting.TURN_MOST, BloodSetting.TURN_ALONE, BloodSetting.TURN_RESTS, BloodSetting.GRIP_MOST, BloodSetting.GRIP_AWAY, BloodSetting.GRIP_UNSEEN,
                    BloodSetting.STRIKE_PAUSE, BloodSetting.KILL_POWER);
            return all;
        }

        private static int seconds(BloodSetting setting) {
            return (int) setting.field().fallback();
        }

        @Override
        void act() {
            Player prey = mode.mind().prey();
            for (int i = 0; i < all.size(); i++) {
                StandIn who = all.get(i);
                Turns turn = turns.get(i);
                boolean after = prey == who.player;
                turn.now = after ? turn.now + 1 : 0;
                turn.alone = after || mode.giant().distance(who.at()) <= Targets.WITH ? 0 : turn.alone + 1;
                turn.longest = Math.max(turn.longest, turn.now);
                turn.loneliest = Math.max(turn.loneliest, turn.alone);
            }
        }

        @Override
        void write(Script script) {
            chase(script).then(() -> {
                for (int i = 0; i < all.size(); i++) all.get(i).at(ground(place(Math.cos(i * Math.PI / 2) * APART, 0, Math.sin(i * Math.PI / 2) * APART)));
            }).during(LASTS * SECOND, this::act).then(() -> {
                for (int i = 0; i < all.size(); i++) look(all.get(i), turns.get(i));
            })
                    .then(() -> test.kill(all.getLast()))
                    .expect("a kill does not make it any stronger", () -> Math.abs(mode.mind().fierce() - 1 - BloodSetting.KILL_POWER.field().fallback()) < 0.001)
                    .pause(2)
                    .expect("it is still after somebody who is dead", () -> mode.mind().prey() != all.getLast().player);
        }

        private void look(StandIn who, Turns turn) {
            String name = who.player.getName();
            long hits = test.hits().stream().filter(hit -> hit.who().equals(who.player.getUniqueId())).count();
            test.note(name + " was hit " + hits + " times, chased for " + turn.longest / SECOND + " seconds in a row and alone for " + turn.loneliest / SECOND);
            if (hits == 0) test.problem(name + " was never hit in " + LASTS + " seconds");
            if (turn.longest > (seconds(BloodSetting.TURN_MOST) + MOMENT) * SECOND) test.problem(name + " was chased for " + turn.longest / SECOND + " seconds in a row");
            if (turn.loneliest > (seconds(BloodSetting.TURN_ALONE) + WAY) * SECOND) test.problem(name + " was left alone for " + turn.loneliest / SECOND + " seconds");
        }
    }

    /** The only one who is left. */
    static final class Last extends Hunt {
        /** So far away it comes back at least, in blocks. */
        private static final double LEAST = 25;

        Last() {
            super("Last", "The last one gets a rest after each hit, and then it comes back from somewhere else");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(BloodSetting.BREAKS_OFF);
            return cast;
        }

        @Override
        void write(Script script) {
            int rest = (int) BloodSetting.BREAKS_OFF.field().fallback() * SECOND;
            caught(chase(script), "who is the last one")
                    .until(5 * SECOND, "it does not leave them after a hit", () -> mode.giant().isGone())
                    .until(rest + 2 * SECOND, "it does not come back", () -> !mode.giant().isGone())
                    .expect("it comes back right where they are", () -> mode.giant().distance(hides.at()) >= LEAST);
            caught(script, "whom it has hit before");
        }
    }

    /** Somebody gets through all of its health. Nobody is supposed to, but then that has to count. */
    static final class Killer extends Hunt {
        private static final double SOME = 10, ALL = 1000;

        Killer() {
            super("Killer", "The night is over when it is really dead");
        }

        @Override
        List<StandIn> cast() {
            mode.config().pretend(BloodSetting.GIANT_HEALTH, ALL);
            return super.cast();
        }

        @Override
        void write(Script script) {
            chase(script).then(() -> strike(SOME))
                    .expect("a hit does not take away what it should", () -> mode.giant().health() == ALL - SOME)
                    .then(() -> strike(ALL))
                    .expect("it does not die", () -> mode.giant().isDead() && mode.isBossKilled())
                    .until(10 * SECOND, "the night goes on without it", () -> !mode.isActive())
                    .expect("whoever has killed it has not survived", () -> mode.hasSurvived(hides.player));
        }

        @SuppressWarnings("removal") // the game makes them in another way, but nobody else can
        private void strike(double amount) {
            LivingEntity body = mode.giant().mob();
            if (body == null) test.problem("nobody can hit it, as its body is gone");
            else test.show(new EntityDamageByEntityEvent(hides.player, body, DamageCause.ENTITY_ATTACK, DamageSource.builder(DamageType.PLAYER_ATTACK).build(), amount));
        }
    }
}
