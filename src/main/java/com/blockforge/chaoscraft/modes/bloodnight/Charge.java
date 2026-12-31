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
 * It draws itself up, and then it runs right at somebody and through everybody who is in its way. When it is close it no longer
 * turns, so whoever goes another way then is not hit. It runs past them, turns around and does it again. Through a crowd it runs
 * without drawing itself up, see {@link Rampage}.
 */
final class Charge extends GiantAttack {
    static final String ID = "charge";
    private static final String REACH = "reaches-blocks";

    /** How it does that when somebody is alone and when there are others. While it is after one of many the others have a rest, so with them it leaves less time. */
    private enum Pace {
        DRAWS("draws-itself-up", "for-seconds", 1.5, 0.5, 10, "Draws itself up before that for (seconds), and longer when they are close"),
        STRAIGHT("straight-on", "for-seconds", 1.2, 1, 10, "Does not turn any more for so long before it is there (seconds)"),
        ON("runs-on", "for-blocks", 36, 16, 60, "Runs on until it is so far past them (blocks)");

        private final String alone, others, label;
        private final double one, many, most;

        Pace(String what, String unit, double one, double many, double most, String label) {
            this.alone = what + "-" + unit;
            this.others = what + "-with-others-" + unit;
            this.one = one;
            this.many = many;
            this.most = most;
            this.label = label;
        }
    }

    /** How long its way to somebody has to be for it to begin with that by itself, in seconds, and how far above or below it they can be, in blocks. */
    static final double FROM = 0.25, TO = 2.4;
    private static final double LEVEL = 5;
    /** So many ticks before it runs it no longer turns to them when they are that close. When they are even closer that is longer. */
    static final int STILL = 6;
    /** It gets whoever is so far below its feet or above them, in blocks. */
    private static final double LOW = -2.6, HIGH = 4.2;
    /** It does not guess any further ahead than this where somebody is going, in ticks. */
    private static final double GUESSES = 25;
    /** It runs on for so long behind the place where it gets to them when there is a crowd, and so much further than it has to when there is not, in blocks. It looks for a place where that ends each time after so many. */
    private static final double CROWD = 5, FURTHER = 7, TRIES = 3;
    /** It has to get so close to them in a straight line, in blocks, and it looks again after so many ticks whether it does. */
    private static final double MISSES = 2;
    private static final int LOOKS = 4;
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

    /** For how many ticks it still draws itself up, and for how many of those it no longer turns. */
    private int draws, still = STILL;
    /** Where it gets to them. And where it runs to when it does not turn any more, and the direction that is in, or null before that. */
    private Location meets, to;
    private Vector way;
    private double closest = Double.MAX_VALUE;
    private int waits;
    private boolean gaveUp;

    Charge(BloodNightMode mode) {
        super(mode, ID, "It draws itself up and runs right at you. When its jaws snap it no longer turns, so go another way right then.", 1600, 2, 0);
        config.defineOption(REACH, 3.5, 1, 12, "Hits everybody within (blocks)");
        for (Pace pace : Pace.values()) {
            config.defineOption(pace.alone, pace.one, 0, pace.most, pace.label);
            config.defineOption(pace.others, pace.many, 0, pace.most, "The same with four or more players");
        }
    }

    @Override
    public AbstractAttack newInstance() {
        return new Charge(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    /** With enough of a run-up, and nothing in between it would have to go around. */
    @Override
    boolean fits(Aim aim, Player who) {
        double way = aim.far() * giant().size() / giant().speed();
        if (aim.stance() != Stance.UPRIGHT || !aim.grounded() || !aim.free() || way < FROM || way > TO || Math.abs(aim.up()) * giant().size() > LEVEL) return false;
        return isOpen(who.getLocation());
    }

    /** Does it get at somebody there in a straight line? It runs along the ground, and also under whoever swims. */
    private boolean isOpen(Location there) {
        return gets(Giant.seen(giant().straight(there), giant().size(), there), giant().size(), MISSES, Aim.TALL);
    }

    @Override
    int looksAgain() {
        return LOOKS;
    }

    /** What counts with as many as there are right now. */
    private double get(Pace pace) {
        return get(pace.others) + (get(pace.alone) - get(pace.others)) * GiantMind.few(mode.playing().size());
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

    /**
     * For how long it stands there without turning any more before it runs. The closer somebody is the longer that takes, so that
     * they always have as much time to get out of its way.
     *
     * @param way      how long it needs to get to them after that, in ticks
     * @param straight for so long it does not turn any more before it is there, in ticks
     */
    static int still(double way, double straight) {
        return (int) Math.max(STILL, Math.round(straight - way));
    }

    // ---- On its way ----

    @Override
    protected void onSpawn(Location center) {
        Player prey = prey();
        if (!mode.mind().isRampant() && get(Pace.DRAWS) > 0 && prey != null) {
            // The less time it has for each of them, the shorter that is
            double hurry = Math.max(1, mode.mind().hurry());
            still = still(giant().distance(prey.getLocation()) / giant().speed() * 20, get(Pace.STRAIGHT) * 20 / hurry);
            draws = (int) Math.round(Math.max(0, get(Pace.DRAWS) * 20 - STILL) / hurry) + still;
        }
        if (draws > 0) mode.noise(Text.CLAWS, giant().at(), -0.1);
        else aims(0);
    }

    @Override
    protected void onTick(int age) {
        Player prey = prey();
        if (draws > 0) {
            drawsUp(prey);
            return;
        }
        hits();
        if (isOver(prey)) {
            finish();
            return;
        }
        if (to == null && age % LOOKS_AGAIN == 0 || to == null && isClose(prey)) aims(0);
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

    /** It stands there and turns to them. Whoever is close can see where it will run to before it does. */
    private void drawsUp(Player prey) {
        if (prey == null) {
            finish();
            return;
        }
        if (to == null && draws <= still && isClose(prey)) aims(draws);
        giant().drawUp(to == null ? prey.getEyeLocation() : to);
        if (--draws > 0) return;
        if (to == null) aims(0);
        else runs();
    }

    private boolean isClose(Player prey) {
        return giant().distance(prey.getLocation()) <= get(Pace.STRAIGHT) * giant().speed();
    }

    /** Runs on in a straight line. When there is something in between by now it goes around that, or leaves it at that when it does not turn any more: somebody in a crowd still has time to get out of its way. */
    private void runs() {
        if (isOpen(meets)) {
            Location end = giant().runStraight(to == null ? meets : to);
            if (to != null) to = end;
        } else if (to == null || mode.mind().isRampant()) {
            giant().run(to == null ? meets : to);
        } else {
            gaveUp = true;
            finish();
        }
    }

    /** Runs to where it gets to them. From close by it does not turn after that, and runs on a little further. @param late for so many ticks it still stands there */
    private void aims(int late) {
        Player prey = prey();
        if (prey == null) return;
        meets = meets(prey, late);
        if (isClose(prey)) {
            way = meets.toVector().subtract(giant().at().toVector()).setY(0);
            closest = Double.MAX_VALUE;
            to = behind(meets);
            mode.noise(Text.JAWS, giant().at(), 0.1);
        }
        if (late == 0) runs();
    }

    /** Where they are when it gets to them, if they go on like that. */
    private Location meets(Player prey, int late) {
        double ticks = Math.min(GUESSES, late + giant().distance(prey.getLocation()) / giant().speed() * 20);
        Location there = mode.strikes().soon(prey, ticks);
        stands(there, there.getY(), SLOPE);
        return there;
    }

    /** Where it ends when it has run past somebody: as far behind them as the land lets it. */
    private Location behind(Location meets) {
        if (way.lengthSquared() < 0.01) return meets;
        Vector ahead = way.clone().normalize();
        for (double far = mode.mind().isRampant() ? CROWD : get(Pace.ON) + FURTHER; far > 0; far -= TRIES) {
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

    /** Is there nothing more to come? With a crowd it is after the next one as soon as it is past this one, and otherwise when it is far enough away to do it again. */
    private boolean isOver(Player prey) {
        boolean crowd = mode.mind().isRampant();
        if (to == null) return prey == null;
        if (prey == null && crowd || giant().isThere() || giant().distance(to) <= THERE) return true;
        if (prey == null) return false;
        if (crowd && hasMet(prey)) return true;
        boolean past = prey.getLocation().toVector().subtract(giant().at().toVector()).setY(0).dot(way) <= 0;
        return past && (crowd || giant().distance(prey.getLocation()) >= get(Pace.ON));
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

    /** Does it still stand there and draw itself up? */
    boolean isDrawnUp() {
        return isActive() && draws > 0;
    }

    /** Where it runs to without turning, or null when it still does. */
    Location straightTo() {
        return isActive() && to != null ? to.clone() : null;
    }
}
