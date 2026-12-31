package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Random;

/** How the giant gets to somebody without going there. It goes into the ground, and comes out close to them where nobody is looking. */
final class Teleports {
    /** Why it does that. Without one of these reasons it runs. */
    enum Why {
        FAR("they were far away"), NO_WAY("it could not get to them"), STUCK("it was stuck"), LEFT_ALONE("they had been left alone for too long");

        /** For staff. */
        final String says;

        Why(String says) {
            this.says = says;
        }
    }

    /** Somewhere it could come out. @param solid how much of what is around it there is rock, 0 when it stands in the open */
    private record Place(Location at, Stance stance, double solid) {}

    /** It does not come out closer to them than this, and no further above or below them than this, in blocks. */
    private static final double LEAST = 6;
    private static final int UP = 6;
    /** So many places it looks at in one tick. For so many ticks it only takes one that nobody sees, then one that they do not see themselves, and in the end any one that is near. */
    private static final int TRIES = 40, UNSEEN = 20, GIVES_UP = 40;
    private static final double OTHERWISE_FROM = 16, OTHERWISE_TO = 40;
    /** What may be in its way where it comes out in the open, in blocks of stone, and how much has to be rock where it breaks out of the rock. */
    private static final int BUSHES = 15;
    private static final double ROCK = 0.6;

    private final BloodNightMode mode;
    private final Giant giant;
    private final Footholds footholds;
    private final Grip grip;
    private final Random random;
    private final Pauses pauses = new Pauses();
    /** How many hearts still beat when the chase began. */
    private int hearts;
    /** Ticks since the chase began. */
    private int age;

    /** Whom it is on its way to, or null, for how many ticks the pictures are still up, and for how many it has looked for a place since then. */
    private Player to;
    private int left, late;

    Teleports(BloodNightMode mode, Giant giant, Footholds footholds, Grip grip, Random random) {
        this.mode = mode;
        this.giant = giant;
        this.footholds = footholds;
        this.grip = grip;
        this.random = random;
    }

    /** The chase begins. @param hearts how many blood hearts still beat */
    void begin(int hearts) {
        this.hearts = hearts;
    }

    int hearts() {
        return hearts;
    }

    // ---- When ----

    /** Has it been long enough since the last time? */
    boolean isReady(Player who) {
        return mode.config().on(BloodSetting.TELEPORTS) && to == null && left(who) == 0;
    }

    /** Ticks until it may go to somebody. */
    int left(Player who) {
        return pauses.left(Pauses.Rules.of(mode.config(), hearts), who.getUniqueId(), grip.level(who.getUniqueId()), age);
    }

    /** It gets to somebody in a way that nobody sees, also when that is no teleport: then the pauses begin again. */
    void went(Player who) {
        went(who, null);
    }

    private void went(Player who, Why why) {
        if (mode.test() != null) mode.test().went(who, why);
        pauses.went(who.getUniqueId(), age);
    }

    boolean isOnItsWay() {
        return to != null;
    }

    // ---- Going there ----

    /** Goes into the ground, and they see the pictures. @return false when there is nowhere it could come out */
    boolean go(Player who, Why why) {
        if (!isReady(who) || find(who, everyone()) == null) return false;
        to = who;
        late = 0;
        left = Math.max(Giant.DIVING, mode.hud().teleport(who));
        went(who, why);
        giant.dive();
        return true;
    }

    /** One tick. While it is on its way it does nothing else. */
    void tick() {
        age++;
        if (to == null || --left > 0 || !giant.isGone()) return;
        if (mode.isPlaying(to)) {
            Place place = find(to, late < UNSEEN ? everyone() : List.of(to.getEyeLocation()));
            if (place == null && ++late < GIVES_UP) return;
            if (place != null) {
                Location at = place.at.setDirection(to.getLocation().toVector().subtract(place.at.toVector()).setY(0));
                if (place.stance == Stance.UPRIGHT) giant.rise(at, Text.BIG_SCREAM);
                else giant.breakOut(at, place.stance, Text.BIG_SCREAM);
                to = null;
                return;
            }
        }
        Location near = to.getWorld().equals(mode.world()) ? to.getLocation() : giant.at();
        to = null;
        comeOut(near, OTHERWISE_FROM, OTHERWISE_TO, Text.BIG_SCREAM);
    }

    /** Comes out on the ground somewhere around a place, where nobody sees it if that is possible. */
    void comeOut(Location near, double from, double most, Text voice) {
        Location at = footholds.findUnseen(giant.room(), near, from, most, everyone());
        if (at == null) at = giant.out();
        giant.rise(at.setDirection(near.toVector().subtract(at.toVector()).setY(0)), voice);
    }

    /** Where everybody's eyes are. */
    private List<Location> everyone() {
        return mode.playing().stream().map(Player::getEyeLocation).toList();
    }

    // ---- Where ----

    /** The best place it can find around somebody, or null. @param heads who must not see it */
    private Place find(Player who, List<Location> heads) {
        Location middle = who.getLocation();
        double most = mode.config().number(BloodSetting.TELEPORT_MOST), least = Math.min(LEAST * giant.size(), most - 1);
        Stance digs = giant.can(Stance.TUNNEL) ? Stance.TUNNEL : giant.can(Stance.FLAT) ? Stance.FLAT : null;
        Place best = null;
        for (int i = 0; i < TRIES; i++) {
            double angle = random.nextDouble() * 2 * Math.PI, far = least + random.nextDouble() * (most - least);
            int x = (int) Math.floor(middle.getX() + Math.cos(angle) * far), z = (int) Math.floor(middle.getZ() + Math.sin(angle) * far);
            Place place = open(x, middle.getBlockY(), z);
            if (place == null && digs != null && mode.config().on(BloodSetting.BREAKS)) place = rock(x, middle.getBlockY(), z, digs);
            if (place == null || best != null && place.solid <= best.solid || place.at.distance(middle) > most) continue;
            Location at = place.at;
            if (heads.stream().anyMatch(head -> Sight.sees(mode.land(), head, at))) continue;
            // In the open it is there at once
            if (place.solid == 0) return place;
            best = place;
        }
        return best;
    }

    /** On a floor that is about as high as they are, when there is room for it. */
    private Place open(int x, int y, int z) {
        for (int i = 0; i <= 2 * UP; i++) {
            int floor = y + (i % 2 == 0 ? -i / 2 : (i + 1) / 2);
            if (!isFirm(x, floor - 1, z) || isFirm(x, floor, z)) continue;
            Room room = giant.room();
            long inTheWay = sum(room.low(x), floor + room.clear(), room.low(z), room.high(x), floor + room.height() - 1, room.high(z));
            if (Toughness.work(inTheWay) <= BUSHES * Toughness.STONE) return new Place(new Location(mode.world(), x + 0.5, floor, z + 0.5), Stance.UPRIGHT, 0);
        }
        return null;
    }

    /** In the middle of the rock at the height they are at. */
    private Place rock(int x, int y, int z, Stance stance) {
        Room room = giant.room(stance);
        long around = sum(room.low(x), y, room.low(z), room.high(x), y + room.height() - 1, room.high(z));
        double solid = (double) Toughness.firm(around) / (room.width() * room.width() * room.height());
        return solid < ROCK || Toughness.blocked(around) ? null : new Place(new Location(mode.world(), x + 0.5, y, z + 0.5), stance, solid);
    }

    private boolean isFirm(int x, int y, int z) {
        return Toughness.firm(giant.cell(x, y, z)) > 0;
    }

    private long sum(int x0, int y0, int z0, int x1, int y1, int z1) {
        long sum = 0;
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) sum += giant.cell(x, y, z);
        }
        return sum;
    }
}
