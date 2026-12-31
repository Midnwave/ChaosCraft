package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * How it gets through a crowd: it runs right at somebody and through everybody who is in its way, and then at the next one, see
 * {@link Rampage}. When it is close it no longer turns, so whoever goes another way then is not hit. After a single player it
 * never runs like that, see {@link Pursuit}.
 */
final class Charge extends GiantAttack {
    static final String ID = "charge";
    private static final String REACH = "reaches-blocks", STRAIGHT = "no-longer-turns-seconds", ON = "runs-on-past-them-blocks";

    /** It gets whoever is so far below its feet or above them, in blocks. */
    private static final double LOW = -2.6, HIGH = 4.2;
    /** It does not guess any further ahead than this where somebody is going, in ticks. */
    private static final double GUESSES = 25;
    /** It looks for a place where it can stop behind them each time after so many blocks. */
    private static final double TRIES = 3;
    /** It has to get so close to them in a straight line, in blocks. */
    private static final double MISSES = 2;
    /** The ground can be so much higher or lower where it gets to them, in blocks. Otherwise they are not on it. And so much where it runs on, or for each block it does that. */
    private static final double SLOPE = 7, STEP = 3, EACH = 0.35;
    /** It looks for the quickest way again after so many ticks. */
    private static final int LOOKS_AGAIN = 6;
    /** When it does not get any closer for so many ticks it gives up. So much closer counts, in blocks. */
    private static final int GIVES_UP = 30;
    private static final double GAINS = 0.5;
    /** It is there when it is so close, in blocks. */
    private static final double THERE = 1.5;
    private static final Push ASIDE = new Push(1, 0, 0.5);

    /** Where it gets to them. And where it runs to when it does not turn any more, and the direction that is in, or null before that. */
    private Location meets, to;
    private Vector way;
    private double closest = Double.MAX_VALUE;
    private int waits;
    private boolean gaveUp;

    Charge(BloodNightMode mode) {
        super(mode, ID, "It runs right through everybody. When its jaws snap it no longer turns, so go another way right then. Only when there are too many players for it to go after one at a time.", 1600, 2, 0);
        config.defineOption(REACH, 3.5, 1, 12, "Hits everybody within (blocks)");
        config.defineOption(STRAIGHT, 1, 0, 10, "Does not turn any more for so long before it is there (seconds)");
        config.defineOption(ON, 5, 0, 60, "Runs on until it is so far past them (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new Charge(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    @Override
    boolean isOnTheRun() {
        return true;
    }

    /** It never picks that for a single player. */
    @Override
    boolean fits(Aim aim, Player who) {
        return false;
    }

    /** Does it get at somebody there in a straight line? It runs along the ground, and also under whoever swims. */
    private boolean isOpen(Location there) {
        return gets(Giant.seen(giant().straight(there), giant().size(), there), giant().size(), MISSES, Aim.TALL);
    }


    @Override
    boolean holds() {
        return isActive();
    }

    /** It turns around and comes back at once. */
    @Override
    boolean tires() {
        return false;
    }

    /**
     * Is it close enough to run somebody over right now?
     *
     * @param at   where they are for it
     * @param size how big it is
     * @param tall how high they are, in blocks
     */
    static boolean gets(Spot at, double size, double reach, double tall) {
        return at.far() * size <= reach + WIDE && at.up() * size + tall >= LOW && at.up() * size <= HIGH;
    }


    // ---- On its way ----

    @Override
    protected void onSpawn(Location center) {
        aims();
    }

    @Override
    protected void onTick(int age) {
        Player prey = prey();
        hits();
        if (isOver(prey)) {
            finish();
            return;
        }
        if (to == null && (age % LOOKS_AGAIN == 0 || isClose(prey))) aims();
        if (to == null) giant().watch(prey.getEyeLocation());
        double left = giant().distance(to == null ? prey.getLocation() : to);
        if (left < closest - GAINS) {
            closest = left;
            waits = 0;
        } else if (++waits >= GIVES_UP) {
            gaveUp = true;
            finish();
        }
    }

    private boolean isClose(Player prey) {
        return giant().distance(prey.getLocation()) <= get(STRAIGHT) * giant().speed();
    }

    /** Runs on in a straight line, or around what is in between when it cannot go through that. */
    private void runs() {
        if (isOpen(meets)) {
            Location end = giant().runStraight(to == null ? meets : to);
            if (to != null) to = end;
        } else {
            giant().run(to == null ? meets : to);
        }
    }

    /** Runs to where it gets to them. From close by it does not turn after that, and runs on a little further. */
    private void aims() {
        Player prey = prey();
        if (prey == null) return;
        meets = meets(prey);
        if (isClose(prey)) {
            way = meets.toVector().subtract(giant().at().toVector()).setY(0);
            closest = Double.MAX_VALUE;
            to = behind(meets);
            mode.noise(Text.JAWS, giant().at(), 0.1);
        }
        runs();
    }

    /** Where they are when it gets to them, if they go on like that. */
    private Location meets(Player prey) {
        double ticks = Math.min(GUESSES, giant().distance(prey.getLocation()) / giant().speed() * 20);
        Location there = mode.strikes().soon(prey, ticks);
        stands(there, there.getY(), SLOPE);
        return there;
    }

    /** Where it ends when it has run past somebody: as far behind them as the land lets it. */
    private Location behind(Location meets) {
        if (way.lengthSquared() < 0.01) return meets;
        Vector ahead = way.clone().normalize();
        for (double far = get(ON); far > 0; far -= TRIES) {
            Location on = meets.clone().add(ahead.clone().multiply(far));
            if (stands(on, meets.getY(), Math.max(STEP, EACH * far))) return on;
        }
        return meets;
    }

    /** Puts a place onto the ground. @return false when that is further up or down than it may be */
    private boolean stands(Location there, double high, double most) {
        int ground = mode.land().ground(there.getBlockX(), there.getBlockZ()) + 1;
        if (Math.abs(ground - high) > most) return false;
        there.setY(ground);
        return true;
    }

    /** Is there nothing more to come? It is after the next one as soon as it is past this one. */
    private boolean isOver(Player prey) {
        if (prey == null) return true;
        if (to == null) return false;
        if (giant().isThere() || giant().distance(to) <= THERE || hasMet(prey)) return true;
        return prey.getLocation().toVector().subtract(giant().at().toVector()).setY(0).dot(way) <= 0;
    }

    // ---- Whoever is in its way ----

    private void hits() {
        double reach = get(REACH), size = giant().size();
        boolean upright = giant().stance() == Stance.UPRIGHT;
        for (Player who : all()) {
            Spot at = giant().spot(who.getLocation());
            if (!gets(at, size, reach, who.getHeight()) || !lands(who, mode.strikes().wall(Strikes.side(at, upright, size), who), "was run down by ???", ASIDE)) continue;
            mode.noise(Text.SWIPE, who.getLocation(), 0);
            if (!mode.isFast()) who.getWorld().spawnParticle(Particle.BLOCK, who.getLocation().add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0, Material.REDSTONE_BLOCK.createBlockData());
        }
    }

    /** It could not get to them like this. */
    boolean gaveUp() {
        return gaveUp;
    }


    /** Where it runs to without turning, or null when it still does. */
    Location straightTo() {
        return isActive() && to != null ? to.clone() : null;
    }
}
