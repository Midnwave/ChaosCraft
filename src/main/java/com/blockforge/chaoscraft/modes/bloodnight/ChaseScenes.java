package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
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
import java.util.stream.Collectors;

/** The chase: wherever somebody hides and whatever somebody puts in its way, it gets there. */
final class ChaseScenes {
    private static final String PART = "chase";

    private ChaseScenes() {}

    static List<Scene> all() {
        return List.of(new Open(), new House("a box of planks", Material.OAK_PLANKS, 1), new House("a bunker with thick walls", Material.DEEPSLATE_BRICKS, 3),
                new House("a room made of obsidian", Material.OBSIDIAN, 2), new House("a room made of chests", Material.CHEST, 1), new Digger(false), new Digger(true),
                new Swimmer(), new Runner(), new Trapper(), new Killer());
    }

    /** What these scenes share: it comes for somebody, and nothing may keep it from getting there. */
    private abstract static class Hunt extends Scene {
        /** Seconds it may take, next to the time it needs to run there from as far away as it turns up. */
        private static final int PATIENCE = 25, FAR = 80;
        /** When it leaps or falls it is faster than when it runs, but only so much, and so many blocks in a tick are always fine. */
        private static final double FASTER = 2.2, FINE = 2;

        private final String name;
        StandIn hides;
        Location home;
        int x, y, z;
        /** How it has carried itself on the way. */
        private final Set<Stance> stances = EnumSet.noneOf(Stance.class);
        private Location last;
        private int hunted;
        private boolean got, jumped;

        Hunt(String name, String title) {
            super(PART, title, true);
            this.name = name;
        }

        @Override
        List<StandIn> cast(Location home) {
            this.home = home;
            x = home.getBlockX();
            y = home.getBlockY();
            z = home.getBlockZ();
            // Without that it could only look at a house from the outside
            mode.config().pretend(BloodSetting.BREAKS, 1);
            return List.of(hides = new StandIn(name, home));
        }

        /** It has to go everywhere, and may not suddenly be there. */
        @Override
        void watch() {
            Giant giant = mode.giant();
            Location at = giant == null ? null : giant.at();
            if (at != null) {
                stances.add(giant.stance());
                double far = last == null ? 0 : at.distance(last);
                if (!jumped && far > Math.max(FINE, FASTER * mode.config().number(BloodSetting.RUNS) / SECOND)) {
                    jumped = true;
                    test.problem(String.format(Locale.ROOT, "it got on by %.1f blocks in one tick, to where it %s", far, giant.says()));
                }
            }
            last = at;
        }

        /** Goes on to the chase, and waits until it is out of the ground. */
        final Script chase(Script script) {
            return script.then(() -> mode.skipTo(Phase.CHASE))
                    .until(SOON, "the chase did not begin", () -> mode.phase() == Phase.CHASE)
                    .until(10 * SECOND, "it does not come out of the ground", () -> !mode.giant().isActing());
        }

        /** What they do while it is after them, every tick. */
        void act() {}

        /** It has to get to them. @param who what they do, like "in the open" */
        final Script caught(Script script, String who) {
            int most = (int) (SECOND * (PATIENCE + FAR / mode.config().number(BloodSetting.RUNS)));
            return script.then(() -> {
                hunted = 0;
                stances.clear();
            }).until(most, () -> "it did not get to somebody " + who + " within " + most / SECOND + " seconds. They were at " + place(hides.at()) + ", and it "
                    + (mode.giant() == null ? "was gone" : mode.giant().says()), () -> {
                Giant giant = mode.giant();
                if (giant == null) return false;
                act();
                hunted++;
                return got = giant.reaches(hides.at());
            }).then(() -> {
                if (got) test.note(String.format(Locale.ROOT, "it needed %.1f seconds: %s", hunted / (double) SECOND, stances.stream().map(Stance::name).collect(Collectors.joining(", ")).toLowerCase(Locale.ROOT)));
            });
        }

        final boolean wasSeen(Stance stance) {
            return stances.contains(stance);
        }

        private static String place(Location at) {
            return at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ();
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
        List<StandIn> cast(Location home) {
            List<StandIn> cast = super.cast(home);
            mode.config().pretend(BloodSetting.FULL_TUNNEL, flat ? 0 : 1);
            mode.config().pretend(BloodSetting.FLAT_TUNNEL, flat ? 1 : 0);
            return cast;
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
                hides.at(home.clone().add(LONG, -DEEP, 0));
            });
            caught(chase(script), "in a tunnel under the ground")
                    .expect("it dug another kind of tunnel than it may", () -> !wasSeen(flat ? Stance.TUNNEL : Stance.FLAT));
        }
    }

    /** Somebody in the middle of a deep pool. */
    static final class Swimmer extends Hunt {
        private static final int WIDE = 7, DEEP = 8;

        Swimmer() {
            super("Swimmer", "It gets to somebody in deep water");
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
                hides.at(home.clone().subtract(0, 1, 0));
            });
            caught(chase(script), "in deep water");
        }
    }

    /** Somebody who runs away from it as fast as players can. */
    static final class Runner extends Hunt {
        private static final double SPRINTS = 5.6;
        private Vector away;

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
            if (away == null) away = at.toVector().subtract(mode.giant().at().toVector()).setY(0).normalize().multiply(SPRINTS / SECOND);
            at.add(away);
            int ground = mode.land().ground(at.getBlockX(), at.getBlockZ());
            if (ground > at.getWorld().getMinHeight()) at.setY(ground + 1);
            hides.at(at);
        }
    }

    /** Somebody who builds obsidian around it, takes the ground away under it, and tries to have it carried off. */
    static final class Trapper extends Hunt {
        private static final int WALLS = 2, INSIDE = 3, HIGH = 12, PIT = 6, DEEP = 18, AWAY = 10;
        private Location cage;

        Trapper() {
            super("Trapper", "Nothing holds it: a cage, a pit, a minecart and a portal");
        }

        @Override
        void write(Script script) {
            int free = mode.config().ticks(BloodSetting.FREE_AFTER) + 8 * SECOND;
            chase(script).then(this::cage)
                    .until(free, () -> "it is still in its cage after " + free / SECOND + " seconds, it " + mode.giant().says(), () -> mode.giant().at().distance(cage) > AWAY)
                    .then(this::pit);
            caught(script, "who digs the ground away under it").then(this::carry);
        }

        private void cage() {
            cage = mode.giant().at();
            int side = INSIDE + WALLS, cx = cage.getBlockX(), cy = cage.getBlockY(), cz = cage.getBlockZ();
            for (int dx = -side; dx <= side; dx++) {
                for (int dz = -side; dz <= side; dz++) {
                    for (int dy = -WALLS; dy < HIGH + WALLS; dy++) {
                        boolean inside = Math.abs(dx) <= INSIDE && Math.abs(dz) <= INSIDE && dy >= 0 && dy < HIGH;
                        if (!inside) test.build(hides, cx + dx, cy + dy, cz + dz, Material.OBSIDIAN);
                    }
                }
            }
        }

        private void pit() {
            Location at = mode.giant().at();
            for (int dx = -PIT; dx <= PIT; dx++) {
                for (int dz = -PIT; dz <= PIT; dz++) {
                    for (int down = 1; down <= DEEP; down++) test.dig(hides, at.getBlockX() + dx, at.getBlockY() - down, at.getBlockZ() + dz);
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

    /** Somebody gets through all of its health. Nobody is supposed to, but then that has to count. */
    static final class Killer extends Hunt {
        private static final double SOME = 10, ALL = 1000;

        Killer() {
            super("Killer", "The night is over when it is really dead");
        }

        @Override
        List<StandIn> cast(Location home) {
            mode.config().pretend(BloodSetting.GIANT_HEALTH, ALL);
            return super.cast(home);
        }

        @Override
        void write(Script script) {
            chase(script).then(() -> hit(SOME))
                    .expect("a hit does not take away what it should", () -> mode.giant().health() == ALL - SOME)
                    .then(() -> hit(ALL))
                    .expect("it does not die", () -> mode.giant().isDead() && mode.isBossKilled())
                    .until(10 * SECOND, "the night goes on without it", () -> !mode.isActive())
                    .expect("whoever has killed it has not survived", () -> mode.hasSurvived(hides.player));
        }

        @SuppressWarnings("removal") // the game makes them in another way, but nobody else can
        private void hit(double amount) {
            LivingEntity body = mode.giant().mob();
            if (body == null) test.problem("nobody can hit it, as its body is gone");
            else test.show(new EntityDamageByEntityEvent(hides.player, body, DamageCause.ENTITY_ATTACK, DamageSource.builder(DamageType.PLAYER_ATTACK).build(), amount));
        }
    }
}
