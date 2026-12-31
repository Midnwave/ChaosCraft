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
 * It runs right at somebody and through everybody who is in its way. When it is close it no longer turns, so whoever turns aside
 * then is not hit. With a crowd it does that again and again, see {@link Rampage}.
 */
final class Charge extends GiantAttack {
    static final String ID = "charge";
    private static final String REACH = "reaches-blocks", STRAIGHT = "straight-on-for-seconds";
    /** How long its way to somebody has to be for it to begin with that by itself, in seconds, and how far above or below it they can be, in blocks. */
    static final double FROM = 1.3, TO = 2.4;
    private static final double LEVEL = 5;
    /** It gets whoever is so far below its feet or above them, in blocks. */
    private static final double LOW = -2.6, HIGH = 4.2;
    /** It does not guess any further ahead than this where somebody is going, in ticks. */
    private static final double GUESSES = 25;
    /** It runs on for so long behind the place where it gets to them, in blocks. */
    private static final double ON = 5;
    /** The ground can be so much higher or lower where it gets to them, in blocks. Otherwise they are not on it. */
    private static final double SLOPE = 7, STEP = 3;
    /** It looks for the quickest way again after so many ticks. */
    private static final int LOOKS_AGAIN = 6;
    /** When it does not get any closer for so many ticks it gives up. So much closer counts, in blocks. */
    private static final int GIVES_UP = 30;
    private static final double GAINS = 0.5;
    /** It is there when it is so close, in blocks. */
    private static final double THERE = 1.5;
    private static final Push ASIDE = new Push(1, 0, 0.5);

    /** Where it runs to when it does not turn any more, and the direction that is in, or null before that. */
    private Location to;
    private Vector way;
    private double closest = Double.MAX_VALUE;
    private int waits;
    private boolean gaveUp;

    Charge(BloodNightMode mode) {
        super(mode, ID, "It runs right through everybody. Keep away from the others, and turn aside when it is close.", 1600, 2, 15);
        config.defineOption(REACH, 3.5, 1, 12, "Hits everybody within (blocks)");
        config.defineOption(STRAIGHT, 1.2, 0, 10, "Does not turn any more for so long before it is there (seconds)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new Charge(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    /** With enough of a run-up, and nothing in between. */
    @Override
    boolean fits(Aim aim, Player who) {
        double way = aim.far() * giant().size() / giant().speed();
        return aim.stance() == Stance.UPRIGHT && aim.grounded() && aim.free() && way >= FROM && way <= TO && Math.abs(aim.up()) <= LEVEL;
    }

    @Override
    boolean holds() {
        return isActive();
    }

    /** Is it close enough to run somebody over right now? @param at where they are for it @param tall how high they are */
    static boolean gets(Spot at, double reach, double tall) {
        return at.far() <= reach + WIDE && at.up() + tall >= LOW && at.up() <= HIGH;
    }

    // ---- On its way ----

    @Override
    protected void onSpawn(Location center) {
        aims();
    }

    @Override
    protected void onTick(int age) {
        hits();
        Player prey = prey();
        if (isOver(prey)) {
            finish();
            return;
        }
        if (to == null && age % LOOKS_AGAIN == 0 || to == null && isClose(prey)) aims();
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

    /** Runs to where it gets to them. From close by it does not turn after that, and runs on a little further. */
    private void aims() {
        Player prey = prey();
        if (prey == null) return;
        Location meets = meets(prey);
        if (isClose(prey)) {
            way = meets.toVector().subtract(giant().at().toVector()).setY(0);
            closest = Double.MAX_VALUE;
            Location on = way.lengthSquared() < 0.01 ? meets : meets.clone().add(way.clone().normalize().multiply(ON * giant().size()));
            to = stands(on, meets.getY(), STEP) ? on : meets;
            mode.noise(Text.CLAWS, giant().at(), -0.1);
            giant().run(to);
        } else {
            giant().run(meets);
        }
    }

    /** Where they are when it gets to them, if they go on like that. */
    private Location meets(Player prey) {
        double ticks = Math.min(GUESSES, giant().distance(prey.getLocation()) / giant().speed() * 20);
        Location there = mode.strikes().soon(prey, ticks);
        stands(there, there.getY(), SLOPE);
        return there;
    }

    /** Puts a place onto the ground. @return false when that is further up or down than it may be */
    private boolean stands(Location there, double high, double most) {
        int ground = mode.land().ground(there.getBlockX(), there.getBlockZ()) + 1;
        if (Math.abs(ground - high) > most) return false;
        there.setY(ground);
        return true;
    }

    /** Is there nothing more to come? With a crowd it is after the next one as soon as it is past this one. */
    private boolean isOver(Player prey) {
        if (prey == null && (to == null || mode.mind().isRampant())) return true;
        if (to == null) return false;
        if (giant().isThere() || giant().distance(to) <= THERE) return true;
        return mode.mind().isRampant() && (hasMet(prey) || prey.getLocation().toVector().subtract(giant().at().toVector()).setY(0).dot(way) <= 0);
    }

    // ---- Whoever is in its way ----

    private void hits() {
        double reach = get(REACH);
        boolean upright = giant().stance() == Stance.UPRIGHT;
        for (Player who : all()) {
            Spot at = giant().spot(who.getLocation());
            if (!gets(at, reach, who.getHeight() / giant().size()) || !lands(who, mode.strikes().wall(Strikes.side(at, upright), who), "was run down by ???", ASIDE)) continue;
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
