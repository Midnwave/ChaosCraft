package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * It is faster than they are, so it runs past somebody who only runs straight on, turns around in front of them and strikes.
 * Whoever turns away as soon as it is there does not run into its claws. It only does that when staff turn it on.
 */
final class CutOff extends GiantAttack {
    static final String ID = "cut_off";
    private static final String ASIDE = "passes-at-blocks", AHEAD = "stops-ahead-of-them-blocks", DRAWS = "draws-itself-up-for-seconds", TO = "to-blocks";

    /** They have to be so fast, in blocks a second, and run away from it: this much of their way has to lead away from it, from 0 to 1. */
    private static final double FAST = 4, AWAY = 0.7;
    /** It is past them when it is so far ahead of them, and only then it turns in front of them, in blocks. */
    private static final double PAST = 1.5, SIDE = 2.5;
    /** Its way has to get it so close to where it wants to be, in blocks. For so many ticks it may not find one, and after so many in all it leaves it at that. */
    private static final double MISSES = 3;
    private static final int LOST = 8, GIVES_UP = 60;
    /** For so many seconds of its swing it still turns to them. */
    private static final double AIMS = 0.12;
    /** How long its arms are at size 1, in blocks. */
    private static final double ARMS = 9.5;
    private static final Push BACK = new Push(0.6, 0.9, 0.45);

    /** On which side it runs past them, for how many ticks there was no way there, and for how many it still draws itself up. */
    private int side = 1, lost, draws = -1;
    /** When it was in front of them and its claws have scraped over the ground. */
    private int scraped;
    private int act = -1;
    private double before;

    CutOff(BloodNightMode mode) {
        super(mode, ID, "It runs past you to get in front of you. Turn away as soon as it stands there, or duck.", 1600, 2, 9);
        config.setEnabled(false);
        config.defineOption(ASIDE, 4.5, 2, 20, "Runs past them so far to their side (blocks)");
        config.defineOption(AHEAD, 7.5, 3, 40, "Stops so far in front of them (blocks)");
        config.defineOption(DRAWS, 0.45, 0, 10, "Draws itself up there before it strikes for (seconds)");
        config.defineOption(TO, 12, 2, 60, "Does it when they are no further away than (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new CutOff(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    @Override
    boolean isOnTheRun() {
        return true;
    }

    @Override
    boolean fits(Aim aim, Player who) {
        if (aim.stance() != Stance.UPRIGHT || !aim.grounded() || aim.pace() < FAST || !mode.mind().pursuit().isStraight()) return false;
        return giant().distance(who.getLocation()) <= get(TO) && mode.strikes().flees(who) >= AWAY * aim.pace() && (isOpen(who, 1) || isOpen(who, -1));
    }

    /** Is there a way past them on that side? */
    private boolean isOpen(Player who, int side) {
        Location at = who.getLocation(), to = at.clone().add(past(way(who), side, get(ASIDE), PAST));
        return Charge.gets(Giant.seen(giant().straight(to), giant().size(), to), giant().size(), MISSES, Aim.TALL);
    }

    @Override
    int looksAgain() {
        return 5;
    }

    @Override
    boolean passesOver() {
        return true;
    }

    @Override
    int scraped() {
        return getTicksAlive() - scraped;
    }

    @Override
    boolean holds() {
        return isActive();
    }

    /** Which way they run, one block long. */
    private Vector way(Player who) {
        Vector way = mode.strikes().way(who);
        return way.lengthSquared() < 0.01 ? who.getLocation().toVector().subtract(giant().at().toVector()).setY(0).normalize() : way.normalize();
    }

    @Override
    protected void onSpawn(Location center) {
        Player prey = prey();
        if (prey == null) {
            finish();
            return;
        }
        // On the side it is on already
        Vector way = way(prey), off = giant().at().toVector().subtract(prey.getLocation().toVector());
        side = off.dot(aside(way)) < 0 ? -1 : 1;
        if (!isOpen(prey, side)) side = -side;
        mode.noise(Text.JAWS, giant().at(), -0.1);
    }

    @Override
    protected void onTick(int age) {
        Player prey = prey();
        if (act >= 0) {
            strikes(prey);
        } else if (prey == null) {
            finish();
        } else if (draws >= 0) {
            giant().drawUp(prey.getEyeLocation());
            if (draws-- == 0) act = giant().act(Pose.SWIPE, null);
        } else {
            overtakes(prey, age);
        }
    }

    private void overtakes(Player prey, int age) {
        Location at = prey.getLocation();
        Vector way = way(prey), off = giant().at().toVector().subtract(at.toVector()).setY(0);
        double ahead = ahead(get(AHEAD), giant().size());
        if (isThere(off, way, ahead)) {
            draws = (int) Math.round(get(DRAWS) * 20);
            scraped = age;
            mode.noise(Text.CLAWS, giant().at(), 0.1);
            return;
        }
        Location to = at.clone().add(heads(off, way, side, get(ASIDE), ahead));
        boolean open = giant().steers(Gait.HUNT, to, MISSES, Double.MAX_VALUE);
        giant().watch(prey.getEyeLocation());
        lost = open ? 0 : lost + 1;
        if (!open) mode.mind().pursuit().tick(prey);
        if (lost >= LOST || age >= GIVES_UP) finish();
    }

    private void strikes(Player prey) {
        double now = giant().moment(act);
        if (isDone(now, giant().move(Pose.SWIPE).hits())) {
            finish();
            return;
        }
        if (now < AIMS && prey != null) giant().face(prey.getEyeLocation());
        lands(Pose.SWIPE, before, now, true, Melee.SIDE, "ran right into ???", BACK);
        before = now;
    }

    // ---- The way past them ----

    /** How far in front of somebody it stops. The bigger it is, the longer its arms are, and nobody could get out of their way. @param usual the same for one of its usual size */
    static double ahead(double usual, double size) {
        return Math.max(1, usual + ARMS * (size - BloodSetting.GIANT_SIZE.field().fallback()));
    }

    /** To the right of the way somebody goes. */
    private static Vector aside(Vector way) {
        return new Vector(-way.getZ(), 0, way.getX());
    }

    /** Next to somebody and a little ahead of them. */
    private static Vector past(Vector way, int side, double aside, double ahead) {
        return way.clone().multiply(ahead).add(aside(way).multiply(side * aside));
    }

    /** Is it in front of them by now? @param off where it is, seen from them @param way which way they go, one block long */
    static boolean isThere(Vector off, Vector way, double ahead) {
        return off.dot(way) >= ahead && Math.abs(off.dot(aside(way))) <= SIDE;
    }

    /** Where it runs to next, seen from them: first past them on one side, and then to a place in front of them. */
    static Vector heads(Vector off, Vector way, int side, double aside, double ahead) {
        // While it is still behind them or next to them it keeps its distance
        double along = off.dot(way);
        return along < PAST ? past(way, side, aside, Math.max(along, 0) + 2 * PAST) : way.clone().multiply(ahead + SIDE);
    }

    /** Does it stand in front of them already? */
    boolean isInFront() {
        return isActive() && (draws >= 0 || act >= 0);
    }
}
