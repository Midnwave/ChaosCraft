package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Shout;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import com.blockforge.chaoscraft.modes.bloodnight.NightTest.Hit;
import com.blockforge.chaoscraft.modes.bloodnight.Teleports.Why;
import net.minecraft.world.level.block.Blocks;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** The chase: wherever somebody hides and whatever somebody puts in its way, it gets there and strikes. */
final class ChaseScenes {
    private static final String PART = "chase";
    private static final int SECOND = Scene.SECOND;

    private ChaseScenes() {}

    static List<Scene> all() {
        return List.of(new Open(), new House("a box of planks", Material.OAK_PLANKS, 1), new House("a bunker with thick walls", Material.DEEPSLATE_BRICKS, 3),
                new House("a room made of obsidian", Material.OBSIDIAN, 2), new House("a room made of chests", Material.CHEST, 1), new Digger(false), new Digger(true),
                new Swimmer(false), new Swimmer(true), new Ocean(Ocean.How.SWIMS), new Ocean(Ocean.How.DIVES), new Ocean(Ocean.How.RIDES),
                new Runner(), new Swerver(true), new Swerver(false), new Tower(1, 100, 0), new Tower(1, 40, 6), new Tower(7, 40, 0), new Pole(), new Platform(false), new Platform(true),
                new Trapper(), new Jailer(), new Bystander(), new Escaper(), new Crowd(), new Turned(), new Stampede(), new Buried(), new Course(Course.What.TREES), new Course(Course.What.WALLS),
                new Course(Course.What.SHALLOWS), new Surface(false), new Surface(true), new Breather(), new Dodger(false), new Dodger(true), new Chased(), new Killer());
    }

    /** What these scenes share: it comes for somebody, and nothing may keep it from getting there. */
    private abstract static class Hunt extends Scene {
        /** Seconds it may take, next to the time it needs to run there from as far away as it turns up. */
        private static final int PATIENCE = 35, FAR = 80;
        /** When it leaps or falls it is faster than when it runs, but only so much, and so many blocks in a tick are always fine. */
        private static final double FASTER = 2.2, FINE = 2;
        /** Its legs only take it ahead: this share of the way it gets on in one tick may be to its side, and for so many ticks in a row it may be more than that. */
        private static final double SIDEWAYS = 0.6;
        private static final int FEW = 3;
        /** So high up nothing is over a meadow, in blocks. */
        private static final int MEADOW = 14;

        private final String name;
        StandIn hides;
        /** How it has carried itself on the way. */
        private final Set<Stance> stances = EnumSet.noneOf(Stance.class);
        private Location last;
        private boolean jumped, grounded;
        private int sideways;
        /** How often it has turned up somewhere without going there. */
        private int turnedUp;
        /** For how many ticks it has been after them, when it got to them, and how many had been hit before that. */
        private int hunted, got, since;

        Hunt(String name, String title) {
            this(name, title, true);
        }

        Hunt(String name, String title, boolean fast) {
            super(PART, title, fast);
            this.name = name;
        }

        @Override
        List<StandIn> cast() {
            onlyChase();
            // Without the first of these it could only look at a house from the outside
            on(BloodSetting.BREAKS, BloodSetting.RIPS, BloodSetting.SWIMS, BloodSetting.TURNS, BloodSetting.HEELS, BloodSetting.CATCHES_UP, BloodSetting.RUNNERS);
            // It has to go there, and never stops
            off(BloodSetting.TELEPORTS, BloodSetting.LETS_RUN, BloodSetting.FOLLOWS, BloodSetting.IN_VAIN);
            return List.of(hides = new StandIn(name, home));
        }

        /** Is somebody deep in the ground, so that it may go there as well? */
        boolean mayDig() {
            return false;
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
                if (mode.phase() == Phase.CHASE && giant.stance().isUnderground() && !mayDig()) test.problem("it has gone into the ground, and nobody is down there");
                double far = last == null || giant.turnedUp() != turnedUp ? 0 : at.distance(last);
                turnedUp = giant.turnedUp();
                // In the air it goes wherever it has leapt to
                boolean walks = giant.isGrounded() && grounded && far > 0;
                grounded = giant.isGrounded();
                double most = SIDEWAYS * giant.speed() / SECOND;
                sideways = walks && Math.abs(Giant.seen(last, 1, at).right()) > most && Math.abs(Giant.seen(at, 1, last).right()) > most ? sideways + 1 : 0;
                if (sideways == FEW) test.problem("it goes sideways, when it " + giant.says());
                if (!jumped && far > Math.max(FINE, FASTER * giant.speed() / SECOND)) {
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
                    + (got > 0 ? "It got to them after " + got / SECOND + " seconds" : "It never got to them") + ". They were at " + says(hides.at()) + ". " + thinks(), () -> {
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

        // ---- What it needs for that ----

        /** A flat floor of grass with nothing on it, so many blocks to each side. */
        final void meadow(int sideX, int sideZ) {
            for (int dx = -sideX; dx <= sideX; dx++) {
                for (int dz = -sideZ; dz <= sideZ; dz++) {
                    test.lay(x + dx, y - 2, z + dz, Blocks.DIRT.defaultBlockState());
                    test.lay(x + dx, y - 1, z + dz, Blocks.GRASS_BLOCK.defaultBlockState());
                    for (int up = 0; up < MEADOW; up++) test.lay(x + dx, y + up, z + dz, Blocks.AIR.defaultBlockState());
                }
            }
        }

        /** They dig straight down and a little to the side, close the way behind them and stay there. */
        final void burrow(int deep, int far) {
            for (int down = 1; down <= deep; down++) test.dig(hides, x, y - down, z);
            for (int off = 1; off <= far; off++) {
                test.dig(hides, x + off, y - deep, z);
                test.dig(hides, x + off, y - deep + 1, z);
            }
            test.build(hides, x, y - 1, z, Material.COBBLESTONE);
            hides.at(place(far, -deep, 0));
        }

        /** It comes out of the ground there before it goes on. */
        final Script comesOut(Script script, Supplier<Location> where) {
            return script.then(() -> mode.giant().rise(where.get(), null)).until(5 * SECOND, "it does not come out of the ground", () -> !mode.giant().isActing());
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
        boolean mayDig() {
            return true;
        }

        @Override
        void write(Script script) {
            script.then(() -> burrow(DEEP, LONG));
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

    /** Somebody who runs away from it as fast as players can, again and again. */
    static final class Runner extends Hunt {
        private static final int OFTEN = 3;
        private Vector way;

        Runner() {
            super("Runner", "It catches up with somebody who runs away");
        }

        @Override
        void write(Script script) {
            chase(script);
            for (int i = 0; i < OFTEN; i++) caught(script.then(() -> way = null), "who runs away");
        }

        @Override
        void act() {
            way = flees(hides, way);
        }
    }

    /** Somebody on top of a tower. A thin one it tears down, and on a thick one it climbs up to them. */
    static final class Tower extends Hunt {
        /** So much room there has to be over it, in blocks. */
        private static final int ROOM = 20;
        private final int wide, high, from;
        private boolean climbed;

        /** @param from so many blocks are missing at the bottom, as after it has run through there */
        Tower(int wide, int high, int from) {
            super("Climber", wide > 1 ? "It climbs up a thick tower" : from > 0 ? "It tears down what is left of a tower when it has run right through it" : "It tears down a thin tower that is " + high + " blocks high");
            this.wide = wide;
            this.high = high;
            this.from = from;
        }

        /** From down there it would throw something at them, and never climb or tear anything down. */
        @Override
        boolean allows(String attack) {
            return !attack.equals("thrown_ground");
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
                for (int up = from; up < top; up++) {
                    for (int dx = -side; dx <= side; dx++) for (int dz = -side; dz <= side; dz++) test.build(hides, x + dx, y + up, z + dz, Material.COBBLESTONE);
                }
                hides.at(place(0, top, 0));
            });
            caught(chase(script), "on a tower");
            // What is lower than its own feet may stay
            if (wide == 1) script.expect("the tower still stands", () -> place(0, high / 2, 0).getBlock().getType() != Material.COBBLESTONE);
            else script.expect("it did not climb", () -> climbed);
        }
    }

    /** Somebody on top of a tower that never breaks and is too thin to climb. */
    static final class Pole extends Hunt {
        private static final int HIGH = 90;

        Pole() {
            super("Climber", "It throws the ground at somebody on a thin tower made of chests");
        }

        @Override
        void act() {
            falls(hides);
        }

        @Override
        void write(Script script) {
            script.then(() -> {
                for (int up = 0; up < HIGH; up++) test.build(hides, x, y + up, z, Material.CHEST);
                hides.at(place(0, HIGH, 0));
            });
            caught(chase(script), "on a tower made of chests").expect("chests were broken", () -> {
                for (int up = 0; up < HIGH; up++) if (home.getWorld().getType(x, y + up, z) != Material.CHEST) return false;
                return true;
            });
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
            return List.of(super.cast().getFirst(), other = new StandIn("Bystander", place(1, 0, 0)));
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
            // Only when staff want that
            mode.config().pretend(BloodSetting.STATIC_GRIP, 1);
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
        /** It needs a moment to make up its mind, some more until it is there, and no longer than this for one strike, in seconds. */
        private static final int MOMENT = 5, WAY = 15, DONE = 5;

        private final List<StandIn> all = new ArrayList<>();
        private final List<Turns> turns = new ArrayList<>();
        private double strength;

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
                boolean after = prey == all.get(i).player;
                turns.get(i).tick(after, after || mode.giant().distance(all.get(i).at()) <= Targets.WITH);
            }
        }

        @Override
        void write(Script script) {
            chase(script).then(() -> {
                for (int i = 0; i < all.size(); i++) all.get(i).at(ground(place(Math.cos(i * Math.PI / 2) * APART, 0, Math.sin(i * Math.PI / 2) * APART)));
            }).during(LASTS * SECOND, this::act).then(() -> {
                for (int i = 0; i < all.size(); i++) look(all.get(i), turns.get(i));
            })
                    .then(() -> {
                        strength = mode.mind().strength();
                        test.kill(all.getLast());
                    })
                    .expect("a kill does not make it any stronger", () -> Math.abs(mode.mind().strength() - strength - BloodSetting.KILL_POWER.field().fallback()) < 0.001)
                    // It may be in the middle of a strike, and gets done with that first
                    .until(DONE * SECOND, "it is still after somebody who is dead", () -> mode.mind().prey() != all.getLast().player);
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

    /** Two players. When the one it is after is dead it goes on to the other one, and that can be heard. */
    static final class Turned extends Hunt {
        private static final double BESIDE = 6;
        private StandIn other, next;

        Turned() {
            super("First", "Its big scream is for whoever it turns to, and it does not stand still for that");
        }

        @Override
        List<StandIn> cast() {
            super.cast();
            on(BloodSetting.SCREAM_NEW, BloodSetting.SCREAM_NEW_AGAIN, BloodSetting.BIG_SCREAM_RANGE);
            return List.of(hides, other = new StandIn("Second", place(BESIDE, 0, 0)));
        }

        /** This is not about that. */
        @Override
        boolean allows(String attack) {
            return false;
        }

        @Override
        void write(Script script) {
            // The scream with which the chase begins has to be long enough ago
            int again = (int) (BloodSetting.SCREAM_NEW_AGAIN.field().fallback() + 1) * SECOND;
            chase(script).pause(again).until(5 * SECOND, "it is after nobody", () -> mode.mind().prey() != null)
                    .then(() -> {
                        StandIn first = mode.mind().prey() == hides.player ? hides : other;
                        next = first == hides ? other : hides;
                        next.at(away());
                        next.heard.clear();
                        test.kill(first);
                    })
                    .until(3 * SECOND, "it does not scream at whoever it turns to", () -> heard(next, Text.BIG_SCREAM))
                    .expect("it stands still for that", () -> mode.giant().doing() != Pose.ROAR);
        }
    }

    /** So many players that it has no time for one after the other. Two of them are where it cannot just run them over. */
    static final class Stampede extends Hunt {
        /** They are all around, so far from the middle, in blocks, and the chase is only so long, in seconds. */
        private static final int MANY = 24, SHORT = 200;
        private static final double FROM = 12, TO = 45;
        /** For so long, in seconds, and so many of them are hit in that time at least, for each second. */
        private static final int LASTS = 110;
        private static final double EACH = 0.5;
        private static final int DEEP = 16, HIGH = 30;

        private final List<StandIn> all = new ArrayList<>();
        private int counted;
        private boolean single, again;
        /** Whom it was after in between, and for how many ticks. */
        private final Map<String, Integer> between = new LinkedHashMap<>();

        Stampede() {
            super("Deep", "With a crowd it runs right through everybody, and still gets those who are deep down or high up");
        }

        @Override
        List<StandIn> cast() {
            all.addAll(super.cast());
            for (int i = 2; i <= MANY; i++) all.add(new StandIn(i == 2 ? "High" : "Player " + i, home));
            teleports();
            on(BloodSetting.TURN_MOST, BloodSetting.TURN_ALONE, BloodSetting.TURN_RESTS, BloodSetting.STRIKE_PAUSE, BloodSetting.MERCY, BloodSetting.EACH_TAKES, BloodSetting.CROWD_FROM);
            mode.config().pretend(BloodSetting.CHASE, SHORT);
            all.forEach(this::canTake);
            return all;
        }

        /** It has to get all of them itself. */
        @Override
        boolean allows(String attack) {
            return !attack.equals(BuriedHand.ID);
        }

        @Override
        boolean mayDig() {
            return true;
        }

        /** The first one is at the bottom of a hole with a lid on it, the second one on a tower, and all the others stand around. */
        private void takePlaces() {
            for (int i = 0; i < all.size(); i++) {
                double angle = i * Math.PI * (3 - Math.sqrt(5)), far = FROM + (TO - FROM) * i / all.size();
                all.get(i).at(ground(place(Math.cos(angle) * far, 0, Math.sin(angle) * far)));
            }
            Location hole = hides.at(), tower = all.get(1).at();
            for (int down = 1; down <= DEEP; down++) test.dig(hides, hole.getBlockX(), hole.getBlockY() - down, hole.getBlockZ());
            test.build(hides, hole.getBlockX(), hole.getBlockY() - 1, hole.getBlockZ(), Material.COBBLESTONE);
            hides.at(hole.subtract(0, DEEP, 0));
            for (int up = 0; up < HIGH; up++) test.build(all.get(1), tower.getBlockX(), tower.getBlockY() + up, tower.getBlockZ(), Material.COBBLESTONE);
            all.get(1).at(tower.add(0, HIGH, 0));
        }

        @Override
        void act() {
            // Nobody may be left before the time is over
            if (mode.giant() == null || mode.phase() != Phase.CHASE) return;
            for (; counted < test.hits().size(); counted++) {
                Hit hit = test.hits().get(counted);
                all.stream().filter(who -> who.player.getUniqueId().equals(hit.who()) && mode.isPlaying(who.player)).forEach(who -> suffers(who, hit));
            }
            for (StandIn who : all.subList(0, 2)) if (mode.isPlaying(who.player)) falls(who);
            boolean runs = mode.mind().isRampant();
            Player prey = mode.mind().prey();
            if (!runs && prey != null) between.merge(prey.getName(), 1, Integer::sum);
            again |= single && runs;
            single |= !runs;
        }

        @Override
        void write(Script script) {
            script.then(this::takePlaces);
            chase(script).during(LASTS * SECOND, this::act).then(() -> {
                long never = all.stream().filter(who -> !wasHit(who, 0)).count(), over = test.hits().stream().filter(hit -> hit.attack().equals(Charge.ID)).count(),
                        out = all.stream().filter(who -> !mode.isPlaying(who.player)).count();
                test.note("it hit them " + test.hits().size() + " times in " + LASTS + " seconds, " + over + " times because it ran right through them. " + out + " of " + MANY + " were out then, and "
                        + never + " were not hit at all");
                test.note("in between it was after " + between.entrySet().stream().map(one -> one.getKey() + " for " + one.getValue() / SECOND + " s").collect(Collectors.joining(", ")));
                if (test.hits().size() < EACH * LASTS) test.problem("it only hit them " + test.hits().size() + " times in " + LASTS + " seconds");
                for (StandIn who : all.subList(0, 2)) if (!wasHit(who, 0)) test.problem(who.player.getName() + " was never hit");
            }).expect("it never ran through all of them", () -> test.hits().stream().anyMatch(hit -> hit.attack().equals(Charge.ID)))
                    .expect("it does not go on with that after it was after a single one", () -> again);
        }
    }

    /** Two of so many that it has no time for them. One stays where they are whatever happens, the other one leaves as soon as there are veins. */
    static final class Buried extends Hunt {
        /** The chase is only so long, in seconds. At first it does not hurry, for so long, and then it does. */
        private static final int SHORT = 60, CALM = 13, LASTS = 32;
        /** So often its hands get whoever stays in that time at least. */
        private static final int OFTEN = 3;
        /** The other one goes around in a circle, from one of so many places to the next, so far from the middle, in blocks. */
        private static final double AROUND = 32;
        private static final int PLACES = 8;
        private StandIn leaves;
        private int next;
        /** Who of them has seen veins. */
        private final Set<StandIn> warned = new HashSet<>();

        Buried() {
            super("Stayer", "When it has no time its hands come out of the ground where somebody stays, and whoever leaves in time is not hit");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = List.of(super.cast().getFirst(), leaves = new StandIn("Leaver", home));
            on(BloodSetting.HAND_COMES, BloodSetting.HAND_VEINS, BloodSetting.HAND_AROUND, BloodSetting.MERCY);
            off(BloodSetting.EACH_TAKES);
            mode.config().pretend(BloodSetting.CHASE, SHORT);
            return cast;
        }

        @Override
        boolean allows(String attack) {
            return attack.equals(BuriedHand.ID);
        }

        private Location stop(int which) {
            double angle = 2 * Math.PI * which / PLACES;
            return ground(place(Math.cos(angle) * AROUND, 0, Math.sin(angle) * AROUND));
        }

        @Override
        void act() {
            for (StandIn who : List.of(hides, leaves)) if (who.sees.values().stream().anyMatch(seen -> seen.getMaterial() == Material.REDSTONE_WIRE)) warned.add(who);
            Location at = leaves.at(), to = stop(next);
            Vector way = to.toVector().subtract(at.toVector()).setY(0);
            if (way.length() > 1) leaves.at(ground(at.add(way.normalize().multiply(SPRINTS / SECOND))));
            else if (mode.mind().hands().isUnder(leaves.player)) next++;
        }

        @Override
        void write(Script script) {
            script.then(() -> leaves.at(stop(next)));
            chase(script).during(CALM * SECOND, this::act)
                    .expect("its hands come although it has enough time", () -> test.hits().isEmpty() && warned.isEmpty())
                    .then(() -> on(BloodSetting.EACH_TAKES))
                    .during(LASTS * SECOND, this::act)
                    .then(() -> {
                        long stayed = test.hits().stream().filter(hit -> hit.who().equals(hides.player.getUniqueId())).count(), left = test.hits().size() - stayed;
                        test.note("whoever stayed was hit " + stayed + " times in " + LASTS + " seconds, and whoever left " + next + " times was hit " + left + " times");
                        if (stayed < OFTEN) test.problem("its hands only got whoever stayed " + stayed + " times");
                        if (left > 0) test.problem("its hands got somebody who left in time");
                    })
                    .expect("they do not see any veins", () -> warned.containsAll(List.of(hides, leaves)) && next > 0)
                    .expect("they do not hear it under the ground", () -> heard(hides, Text.VEINS) && heard(hides, Text.SCRATCHES))
                    .expect("it does not run any faster when it is in a hurry", () -> mode.giant().speed() > mode.config().number(BloodSetting.RUNS));
        }
    }

    /** Somebody behind something that would be in the way of anybody else. */
    static final class Course extends Hunt {
        /** What there is, for the report, and whether it can only get there when it tears that out. */
        enum What {
            TREES("Trees do not slow it down", Material.OAK_LOG), WALLS("Walls do not slow it down, however hard they are", Material.OBSIDIAN), SHALLOWS("Shallow water does not slow it down", null);

            private final String title;
            private final Material breaks;

            What(String title, Material breaks) {
                this.title = title;
                this.breaks = breaks;
            }
        }

        /** It goes on like that so far to each side, in blocks. It begins so far in front of that, and they stand as far behind it. */
        private static final int LONG = 20, WIDE = 12, AWAY = 8;
        /** There is a tree after so many blocks. */
        private static final int APART = 3, TRUNK = 7, LEAVES_FROM = 4, LEAVES_TO = 9;
        /** And a wall, which is so thick and so high. */
        private static final int EACH = 8, THICK = 2, HIGH = 9;
        /** It is there when it is so close to them, in blocks, and may need so many times as long as with nothing in the way, and a moment to set out, in seconds. */
        private static final double THERE = 6, SLOWER = 1.25, SETS_OUT = 0.6;
        private final What what;
        private int took;

        Course(What what) {
            super("Lumberjack", what.title);
            this.what = what;
        }

        @Override
        List<StandIn> cast() {
            on(BloodSetting.TREES, BloodSetting.RUNS);
            return super.cast();
        }

        /** It only has to get there. */
        @Override
        boolean allows(String attack) {
            return false;
        }

        private void grow() {
            meadow(LONG + AWAY + 3, WIDE);
            switch (what) {
                case TREES -> trees();
                case WALLS -> {
                    for (int dx = -LONG; dx <= LONG; dx += EACH) {
                        for (int dz = -WIDE; dz <= WIDE; dz++) {
                            for (int up = 0; up < HIGH; up++) for (int off = 0; off < THICK; off++) test.lay(x + dx + off, y + up, z + dz, Blocks.OBSIDIAN.defaultBlockState());
                        }
                    }
                }
                case SHALLOWS -> {
                    for (int dx = -LONG; dx <= LONG; dx++) for (int dz = -WIDE + 1; dz < WIDE; dz++) test.lay(x + dx, y - 1, z + dz, Blocks.WATER.defaultBlockState());
                }
            }
        }

        private void trees() {
            for (int dx = -LONG; dx <= LONG; dx += APART) {
                for (int dz = -WIDE + (dx + LONG) / APART % 2; dz <= WIDE; dz += APART) {
                    for (int up = 0; up < TRUNK; up++) test.lay(x + dx, y + up, z + dz, Blocks.OAK_LOG.defaultBlockState());
                }
                for (int side = -WIDE; side <= WIDE; side++) {
                    for (int up = LEAVES_FROM; up <= LEAVES_TO; up++) {
                        for (int off = 0; off < APART; off++) {
                            if (mode.land().state(x + dx + off, y + up, z + side).isAir()) test.lay(x + dx + off, y + up, z + side, Blocks.OAK_LEAVES.defaultBlockState());
                        }
                    }
                }
            }
        }

        private int left() {
            int left = 0;
            for (int dx = -LONG; dx <= LONG + THICK; dx++) {
                for (int dz = -WIDE; dz <= WIDE; dz++) for (int up = 0; up < HIGH; up++) if (home.getWorld().getType(x + dx, y + up, z + dz) == what.breaks) left++;
            }
            return left;
        }

        @Override
        void write(Script script) {
            int far = 2 * (LONG + AWAY);
            double best = (far - THERE) / BloodSetting.RUNS.field().fallback();
            int most = (int) Math.round((best * SLOWER + SETS_OUT) * SECOND);
            int[] before = new int[1];
            comesOut(chase(script).then(this::grow), () -> place(-LONG - AWAY, 0, 0)).then(() -> {
                hides.at(place(LONG + AWAY, 0, 0));
                before[0] = left();
            }).until(most, () -> String.format(Locale.ROOT, "it is not there after %.1f seconds, and with nothing in the way it would take %.1f. It %s", most / (double) SECOND, best, mode.giant().says()), () -> {
                took++;
                return mode.giant().distance(hides.at()) <= THERE;
            }).then(() -> test.note(String.format(Locale.ROOT, "it took %.1f seconds for %d blocks, and tore out %d of what was in its way", took / (double) SECOND, far, before[0] - left())))
                    .expect("it has gone around all of it", () -> what.breaks == null || left() < before[0]);
        }
    }

    /** Somebody on the ocean, far from any land. */
    static final class Ocean extends Hunt {
        enum How {
            SWIMS("It swims after somebody on the ocean"), DIVES("It dives down to somebody at the bottom of the ocean"), RIDES("It catches up with a boat on the ocean");

            private final String title;

            How(String title) {
                this.title = title;
            }
        }

        /** So far it goes to each side, and so deep it is, in blocks. */
        private static final int SIDE = 30, DEEP = 14;
        /** How fast that is, in blocks a second. */
        private static final double BOAT = 8;
        /** They go around in a circle that is so big, in blocks, and swim so deep that only their heads are out of the water. */
        private static final double AROUND = 18, UNDER = 1.2;
        private static final int FRESH = 40;
        private final How how;
        private Boat boat;
        private double angle;
        private boolean swam;

        Ocean(How how) {
            super("Swimmer", how.title);
            this.how = how;
        }

        /** It has to get there itself. */
        @Override
        boolean allows(String attack) {
            return !attack.equals("thrown_ground");
        }

        private void fill() {
            meadow(SIDE + 6, SIDE + 6);
            for (int dx = -SIDE - 1; dx <= SIDE + 1; dx++) {
                for (int dz = -SIDE - 1; dz <= SIDE + 1; dz++) {
                    boolean shore = Math.max(Math.abs(dx), Math.abs(dz)) > SIDE;
                    for (int down = 1; down <= DEEP + 1; down++) test.lay(x + dx, y - down, z + dz, (shore || down > DEEP ? Blocks.STONE : Blocks.WATER).defaultBlockState());
                }
            }
        }

        private Location there() {
            double up = how == How.DIVES ? -DEEP : how == How.SWIMS ? -UNDER : 0;
            Location there = place(Math.cos(angle) * AROUND, up, Math.sin(angle) * AROUND);
            there.setDirection(new Vector(-Math.sin(angle), 0, Math.cos(angle)));
            return there;
        }

        @Override
        void act() {
            swam |= mode.giant().isSwimming();
            if (how == How.DIVES) return;
            angle += (how == How.RIDES ? BOAT : SPRINTS) / SECOND / AROUND;
            hides.at(there());
            if (hides.vehicle != null) boat.teleport(there());
        }

        @Override
        void write(Script script) {
            chase(script).then(() -> {
                fill();
                hides.at(there());
                if (how != How.RIDES) return;
                test.brings(boat = home.getWorld().spawn(there(), OakBoat.class));
                hides.vehicle = boat;
            });
            comesOut(script, () -> place(-SIDE - 3, 0, 0));
            caught(script, "on the ocean").expect("it did not swim", () -> swam);
            if (how == How.RIDES) script.expect("their boat is still whole", () -> hides.vehicle == null && !boat.isValid()).then(this::tidy);
        }

        /** The boat has dropped as an item, and nobody else will pick it up. */
        private void tidy() {
            home.getWorld().getNearbyEntitiesByType(Item.class, home, SIDE + 10, item -> item.getItemStack().getType() == Material.OAK_BOAT && item.getTicksLived() < FRESH).forEach(Entity::remove);
        }
    }

    /** Somebody who was deep down and is out in the open again when it has come for them. */
    static final class Surface extends Hunt {
        /** So deep they are, so deep it has to be when they get out, and so far away they are then, in blocks. */
        private static final int DEEP = 24, DOWN = 14, AWAY = 30, SIDE = 8;
        /** It may take so long until it is out again as well, in seconds. */
        private static final int OUT = 15;
        private final boolean teleports;
        private boolean out;
        private int took;

        Surface(boolean teleports) {
            super("Miner", teleports ? "It teleports out of the ground when somebody gets out of there" : "It digs itself out of the ground when somebody gets out of there");
            this.teleports = teleports;
        }

        @Override
        boolean mayDig() {
            return !out;
        }

        @Override
        void write(Script script) {
            script.then(() -> burrow(DEEP, 2));
            chase(script);
            // Out of a hole that is still open it just climbs, and there may be a cave it gets to them through
            if (teleports) script.then(() -> mode.giant().breakOut(place(SIDE, -DEEP, 0), Stance.TUNNEL, Text.BIG_SCREAM));
            script.until(40 * SECOND, () -> "it does not dig down to them: " + thinks(), () -> mode.giant().stance().isUnderground() && y - mode.giant().at().getY() >= DOWN && (!teleports || mode.mind().isDeep()))
                    .then(() -> {
                        hides.at(ground(place(-AWAY, 0, 0)));
                        // Not any sooner, or it could be too soon for it to do that again
                        if (teleports) teleports();
                    })
                    .until(OUT * SECOND, () -> "it does not get out of the ground: " + thinks(), () -> {
                        took++;
                        return out = mode.giant().isUp() && !mode.giant().stance().isUnderground();
                    })
                    .then(() -> test.note(String.format(Locale.ROOT, "it was out of the ground after %.1f seconds", took / (double) SECOND)))
                    .expect("it did not teleport because it was too deep down", () -> !teleports || hasTeleported(Why.BELOW));
            caught(script, "who has got out of the ground");
        }
    }

    /** Somebody who plays alone and has just been hit. */
    static final class Breather extends Hunt {
        /** It may begin with that so late, and it may be so much longer or shorter than it should be, in ticks. */
        private static final int LATE = 3 * SECOND, ABOUT = SECOND / 2;
        /** For so long it lets them run then, in seconds. */
        private static final int LETS = 4;
        private int lets, before;
        private boolean gone;

        Breather() {
            super("Breather", "When that is turned on it screams after a hit and lets somebody who plays alone run, but it does not go away");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            mode.config().pretend(BloodSetting.LETS_RUN, LETS);
            return cast;
        }

        @Override
        void write(Script script) {
            int usual = LETS * SECOND;
            caught(chase(script), "whom it lets run after that")
                    .until(LATE, "it goes right on after a hit", () -> mode.mind().lets() > 0)
                    .then(() -> before = test.hits().size())
                    .until(usual + ABOUT, "it lets them run for too long", () -> {
                        lets++;
                        gone |= mode.giant().isGone();
                        return mode.mind().lets() == 0;
                    })
                    .expect("it does not let them run for long enough", () -> lets >= usual - ABOUT)
                    .expect("it goes away after a hit", () -> !gone)
                    .expect("it hits them while it lets them run", () -> test.hits().size() == before)
                    .expect("it does not scream when it has hit somebody", () -> heard(hides, Text.NATURAL_SCREAM));
            caught(script, "whom it has hit before");
        }
    }

    /** What those have in common who run from it all the time. They do that on a meadow. */
    private abstract static class Fleeing extends Hunt {
        private static final int SIDE = 38;
        /** It takes them so many ticks to see what it does. */
        private static final int REACTS = 6;
        private final Runaway runs = new Runaway(this::isInside, () -> REACTS);
        /** What it has done to them, and how often. */
        final Map<String, Integer> did = new HashMap<>();
        int attacks;
        private GiantAttack last;

        Fleeing(String name, String title, boolean fast) {
            super(name, title, fast);
        }

        /** Which way they go in this tick, one block long. */
        Vector way(Location at) {
            return runs.way(at);
        }

        @Override
        void act() {
            GiantAttack now = mode.strikes().doing();
            if (now != null && now != last) {
                attacks++;
                did.merge(now.getId(), 1, Integer::sum);
            }
            last = now;
            Location at = hides.at();
            Vector way = way(at);
            hides.sneaking = runs.ducks();
            Location next = at.clone().add(way.multiply((hides.sneaking ? SNEAKS : SPRINTS) / SECOND));
            if (isInside(next)) hides.at(next);
        }

        final boolean isInside(Location at) {
            return Math.max(Math.abs(at.getX() - home.getX()), Math.abs(at.getZ() - home.getZ())) <= SIDE;
        }

        /** It stands on one side of the meadow, and they are in the middle of it. */
        final Script begins(Script script) {
            return comesOut(chase(script).then(() -> meadow(SIDE + 2, SIDE + 2)), () -> place(-SIDE / 2.0, 0, 0)).then(() -> hides.at(home));
        }
    }

    /** Somebody who turns around all the time to get rid of it, as sharply as anybody could. It may only run after them. */
    static final class Swerver extends Fleeing {
        /** For so long, in seconds. They turn again after so many ticks, by so many degrees. */
        private static final int LASTS = 60, SLOWLY = 15, LEAST = 6, MOST = 30;
        private static final double BY_LEAST = 45, BY_MOST = 180;
        /** Once it is right behind them it never gets any further away than that, in blocks. */
        private static final double CAUGHT = 4.5, FAR = 9;
        /** So far its body may be turned away from where it goes for players, in degrees, and for so many ticks more than that. */
        private static final double TWISTED = 50;
        private static final int LONG = 6;
        /** The same way every time. */
        private final Random random = new Random(5);
        private Vector way = new Vector(1, 0, 0);
        private int turns, twisted;
        private boolean caught;
        private double furthest, sum, most;
        private int ticks;

        Swerver(boolean fast) {
            super("Swerver", fast ? "It does not lose somebody who turns around all the time" : "It always faces the way it goes", fast);
        }

        @Override
        boolean allows(String attack) {
            return false;
        }

        @Override
        Vector way(Location at) {
            if (--turns <= 0) {
                turns = LEAST + random.nextInt(MOST - LEAST);
                way.rotateAroundY(Math.toRadians((BY_LEAST + random.nextDouble() * (BY_MOST - BY_LEAST)) * (random.nextBoolean() ? 1 : -1)));
            }
            for (int i = 0; i < 8 && !isInside(at.clone().add(way)); i++) way.rotateAroundY(Math.toRadians(45));
            return way.clone();
        }

        @Override
        void act() {
            super.act();
            double far = mode.giant().distance(hides.at());
            caught |= far <= CAUGHT;
            if (!caught) return;
            ticks++;
            sum += far;
            furthest = Math.max(furthest, far);
            if (fast) return;
            double twist = mode.giant().twist();
            most = Math.max(most, twist);
            twisted = twist > TWISTED ? twisted + 1 : 0;
            if (twisted == LONG) test.problem(String.format(Locale.ROOT, "its body is turned %.0f degrees away from where it goes", twist));
        }

        @Override
        void write(Script script) {
            begins(script).during((fast ? LASTS : SLOWLY) * SECOND, this::act).then(() -> {
                if (!caught) {
                    test.problem("it never gets close to them: " + thinks());
                    return;
                }
                test.note(String.format(Locale.ROOT, "it was %.1f blocks away from them on average, and never more than %.1f", sum / ticks, furthest));
                if (furthest > FAR) test.problem(String.format(Locale.ROOT, "it was %.1f blocks away from them once", furthest));
                if (!fast) test.note(String.format(Locale.ROOT, "its body was never turned more than %.0f degrees away from where it went", most));
            });
        }
    }

    /** Somebody it never gets. */
    static final class Dodger extends Fleeing {
        /** It may take so long until it has had enough, and until it leaps at them again, in seconds. */
        private static final int HAS_ENOUGH = 40, AGAIN = 12;
        private final boolean teleports;
        private int before;

        Dodger(boolean teleports) {
            super("Dodger", teleports ? "It teleports to somebody it keeps missing" : "It falls back when it keeps missing somebody, and then it goes on", true);
            this.teleports = teleports;
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(BloodSetting.FOLLOWS, BloodSetting.IN_VAIN, BloodSetting.FALLS_BACK, BloodSetting.FALLS_BEHIND, BloodSetting.ENOUGH, BloodSetting.STRIKE_PAUSE);
            if (teleports) teleportsAtLast();
            return cast;
        }

        @Override
        boolean allows(String attack) {
            return attack.equals(Pounce.ID);
        }

        @Override
        void write(Script script) {
            int usual = (int) BloodSetting.IN_VAIN.field().fallback();
            begins(script).until(HAS_ENOUGH * SECOND, () -> "it goes on and on although it has missed them " + attacks + " times, " + test.hits().size() + " hits. " + thinks(), () -> {
                act();
                return teleports ? hasTeleported(Why.IN_VAIN) : mode.mind().falls() > 0;
            }).then(() -> {
                test.note("it had leapt at them " + attacks + " times then, and hit them " + test.hits().size() + " times");
                if (attacks < usual) test.problem("it has had enough after only " + attacks + " misses");
                if (!test.hits().isEmpty()) test.problem("it hits somebody who turns aside in time");
                before = attacks;
            }).until(AGAIN * SECOND, () -> "it is not after them any more: " + thinks(), () -> {
                act();
                return attacks > before;
            });
        }
    }

    /** Somebody who runs from it for a long time and always knows what to do. It may do all it can do. */
    static final class Chased extends Fleeing {
        /** For so long, in seconds, and at least once in so many of them it has to do something to them. When it lets them run, falls back or has only just turned up that does not count. */
        private static final int LASTS = 120, EACH = 8;
        /** Once it is there it is so close to them for this share of the time, and no longer further away than the second one for so many ticks, in blocks. */
        private static final double CLOSE = 10, NEARLY = 0.9, FAR = 16;
        private static final int LONG = SECOND;
        private final Doings doings = new Doings();
        private int chased, close, away, idle;
        /** How often it has turned up, and how often that was in front of them while they were running. */
        private int cameUp, inFront;
        /** For how many ticks it has done nothing to them. */
        private int spared;
        private boolean there;
        private double sum;

        Chased() {
            super("Runner", "It stays right behind somebody who runs, whatever they do", true);
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            teleports();
            on(BloodSetting.LETS_RUN, BloodSetting.FOLLOWS, BloodSetting.IN_VAIN, BloodSetting.FALLS_BACK, BloodSetting.FALLS_BEHIND, BloodSetting.ENOUGH, BloodSetting.STRIKE_PAUSE, BloodSetting.MERCY,
                    BloodSetting.HAND_COMES, BloodSetting.HAND_VEINS, BloodSetting.HAND_AROUND, BloodSetting.EACH_TAKES);
            return cast;
        }

        @Override
        void act() {
            int before = attacks;
            if (mode.giant().turnedUp() != cameUp) {
                cameUp = mode.giant().turnedUp();
                Vector runs = mode.strikes().way(hides.player), off = mode.giant().at().toVector().subtract(hides.at().toVector());
                if (runs.length() >= BloodSetting.RUNNERS.field().fallback() && off.dot(runs) > 0) inFront++;
            }
            super.act();
            if (attacks > before && before > 0 && spared < BloodSetting.FOLLOWS.field().fallback() * SECOND - 1) {
                test.problem(String.format(Locale.ROOT, "it does something to them again after only %.1f seconds", spared / (double) SECOND));
            }
            spared = mode.strikes().doing() == null ? spared + 1 : 0;
            boolean teleports = mode.mind().teleports().isOnItsWay();
            if (mode.giant().isGone() && !teleports) test.problem("it is gone, and does not teleport to anybody");
            doings.tick();
            // Where it turns up it stands there and screams first
            if (teleports || mode.mind().lets() > 0 || mode.mind().falls() > 0 || mode.giant().doing() == Pose.ROAR) {
                there = false;
                idle++;
                return;
            }
            double far = mode.giant().distance(hides.at());
            there |= far <= CLOSE;
            if (!there) return;
            chased++;
            sum += far;
            if (far <= CLOSE) close++;
            away = far > FAR ? away + 1 : 0;
            if (away == LONG) test.problem("it loses them: " + thinks());
        }

        @Override
        void write(Script script) {
            begins(script).during(LASTS * SECOND, this::act).then(() -> {
                int awake = LASTS - idle / SECOND;
                test.note("it did something to them " + attacks + " times in " + LASTS + " seconds: " + often(did, many -> " x" + many) + ". It hit them " + test.hits().size() + " times: "
                        + often(test.hits().stream().collect(Collectors.toMap(Hit::attack, hit -> 1, Integer::sum)), many -> " x" + many) + ". It teleported " + test.teleports().size() + " times");
                test.note(String.format(Locale.ROOT, "while it was after them it was %.1f blocks away on average, and closer than %.0f for %.0f%% of the time", sum / Math.max(1, chased), CLOSE, 100.0 * close / Math.max(1, chased)));
                test.note("how it spent its time: " + doings.says());
                if (close < NEARLY * chased) test.problem("it is not close enough to them all the time");
                if (inFront * 2 > test.teleports().size()) test.problem("it turned up in front of them " + inFront + " times while they were running");
                if (attacks * EACH < awake) test.problem("it only did something to them " + attacks + " times in the " + awake + " seconds in which it was after them");
            });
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
