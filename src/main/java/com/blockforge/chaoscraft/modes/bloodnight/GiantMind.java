package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Shout;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import com.blockforge.chaoscraft.modes.bloodnight.Rampage.Goal;
import com.blockforge.chaoscraft.modes.bloodnight.Targets.Choice;
import com.blockforge.chaoscraft.modes.bloodnight.Teleports.Why;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * What goes on in the giant's head from the moment the first song is over: it knows where everybody is, picks somebody, gets
 * there in whatever way it takes, and strikes. What it does before that is up to its {@link Stalker}.
 */
final class GiantMind {

    /** It has to get so much closer that this counts, and whoever is so much further away than it has been to them has gone somewhere else, in blocks. Time in which it tears something down only counts for so much. */
    private static final double GAINS = 1, GONE = 30, TEARING = 0.4;
    /** It has to get on by so many blocks. When it does not for so long after it has begun to break free, it is stuck, in ticks. */
    private static final double GETS_ON = 4;
    private static final int STUCK = 40;
    /** Ticks until it looks again for a place where it could come out, or whether it sees somebody. */
    private static final int LOOKS_AGAIN = 10, SEES_AGAIN = 5;
    /** Whoever it has not seen for so many ticks it has to find again. */
    private static final int LOST = 100;
    /** When it reaches somebody and there is nothing it can do to them for so many ticks, it goes so close to them, in blocks. And after so many it tears at what is around them. */
    static final int IDLE = 10, CLOSER = 1, TEARS = 30;
    /** When it was tearing something down so many ticks before it got to somebody, it has broken in there, and screams for that. */
    private static final int BROKE_IN = 20;
    /** How much faster than their number the rest gets shorter. */
    private static final double FASTER = 1.5;
    /** It runs as fast as it can when it would need so many times as long as it has left. When its speed changes by less than this nobody would see it. */
    private static final double HURRIES_MOST = 3, NOTICED = 0.03;
    /** Somebody is out in the open when nothing is further above them than this, and when they are no further above the ground around them, in blocks. That is so far to each side. */
    private static final int COVER = 6, HIGH = 5, SIDE = 5;
    private static final int[][] SIDES = {{SIDE, 0}, {-SIDE, 0}, {0, SIDE}, {0, -SIDE}};
    /** Whoever has something so far above them is only under the ground when the land around them is that much higher than they are as well, so far to each side and in so many of those places. Otherwise they are in a house. */
    private static final int BURIED = 3, AROUND = 14, MOST_SIDES = 5;
    private static final int[][] EACH_WAY = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    /** Whoever is so close to somebody else is run over together with them, in blocks. */
    private static final double TOGETHER = 4;
    /** How much longer it takes to get to somebody for each block they are above or below it, in seconds. */
    private static final double EACH_UP = 0.1;
    /** When nothing may hit somebody for so much longer than it takes to get to them it does not run at them yet, in ticks. */
    private static final int EARLY = 6;
    /** How long the static is stronger for whoever it comes for, and for whoever has got away, and what the screen says to them stays there, in ticks. */
    private static final int SPOTTED = 16, AWAY = 40, SAYS = 24;

    private final BloodNightMode mode;
    private final Giant giant;
    private final Strikes strikes;
    private final Targets targets = new Targets();
    private final Rampage rampage;
    private final Grip grip = new Grip();
    private final Teleports teleports;
    private final Hands hands;
    private final Pursuit pursuit;

    private boolean roared;
    /** How fast it is next to usual because of the hearts that still beat, and with everything else that makes it faster. */
    private double hearty = 1, fast = 1;
    /** Ticks since the chase began. */
    private int age;
    /** Whom it is after, or null. */
    private Player prey;
    /** Does it see them, and when has it last done that? */
    private boolean sees;
    private int seen;
    /** It has come for them because they were alone, and has not got anywhere near them yet. */
    private boolean lonely;
    /** The closest it has been to them, in blocks, for how many ticks it has not got any closer than that, and for how many it could not get on. */
    private double closest, waits, held;
    private Location heldAt;
    /** For how many ticks it could not do anything to somebody it reaches, how many attacks in a row have hit nobody, and for how many ticks it still only stays behind them because of that. */
    private int idle, vain, falls;
    private int looksAt;
    /** When it last tore something down, and from when on it screams again because it has broken in. */
    private int tore = -BROKE_IN, screams;
    /** It has got somebody, and for how many ticks it still stands there and lets them run. */
    private boolean got;
    private int lets;
    /** It runs through a crowd: the run it is on, or null. And whether it is after a single one of them for a while in between. */
    private Charge charge;
    private boolean single;
    /** How many have died. */
    private int kills;

    GiantMind(BloodNightMode mode, Giant giant, Strikes strikes, Footholds footholds, Random random) {
        this.mode = mode;
        this.giant = giant;
        this.strikes = strikes;
        this.teleports = new Teleports(mode, giant, footholds, grip, random);
        this.hands = new Hands(mode, random);
        this.pursuit = new Pursuit(mode, giant);
        this.rampage = new Rampage(() -> Rampage.Rules.of(mode.config()));
    }

    void tick() {
        switch (mode.phase()) {
            case SILENCE -> takeABreath();
            case CHASE -> hunt();
            case WARNING, STEALTH, OVER -> giant.stand(Pose.IDLE);
        }
    }

    /** The song is over. It stands still, and begins to scream so that its scream is the first thing they hear of the chase. */
    private void takeABreath() {
        // It may be anywhere under the ground right then, and has to be out of it for the chase
        if (giant.isGone()) giant.rise(giant.out(), null);
        if (roared || !giant.isUp() || giant.doing() == Pose.EMERGE) return;
        giant.watch(null);
        giant.breakOff();
        giant.stand(Pose.IDLE);
        if (mode.times().start(Phase.CHASE) - mode.elapsed() > giant.when(Pose.ROAR, "scream") * 20) return;
        roared = true;
        // The mode screams for it when the chase begins, as everyone has to hear that
        giant.act(Pose.ROAR, null);
    }

    /** The chase begins. @param hearts how many blood hearts still beat */
    void begin(int hearts) {
        teleports.begin(hearts);
        hearty = fast = 1 + mode.config().number(BloodSetting.HEART_POWER) * hearts;
        giant.faster(fast);
        if (!mode.config().on(BloodSetting.GRIP_IDLE) || !mode.stealth().hearts().wereThere()) return;
        for (Player player : mode.playing()) if (!mode.stealth().hearts().hasHelped(player.getUniqueId())) grip.begin(Grip.Rules.of(mode.config()), player.getUniqueId());
    }

    // ---- The chase ----

    private void hunt() {
        age++;
        boolean led = mode.test() != null && mode.test().leads();
        teleports.tick();
        if (!led) {
            runs();
            hands.tick(age);
        }
        follow();
        if (teleports.isOnItsWay() || strikes.isBusy() || led) return;
        // Something has kept it from coming down again
        if (giant.isGone()) teleports.turnUp(prey == null ? giant.at() : prey.getLocation());
        List<Player> all = fair();
        if (got) {
            got = false;
            screams(letsRun(all.size()));
        }
        if (lets > 0) {
            waits();
            return;
        }
        if (!giant.isUp() || giant.isActing()) return;
        if (rages(all)) return;
        choose(all);
        if (prey == null) {
            giant.watch(null);
            giant.stand(Pose.IDLE);
            return;
        }
        if (age % SEES_AGAIN == 0) giant.burrows(isBelow(prey));
        if (giant.isTearing()) tore = age;
        if (hasMissed(all.size())) return;
        if (falls > 0) {
            // It stays behind them, and that is all
            falls--;
            pursuit.tick(prey, Math.max(mode.config().number(BloodSetting.FALLS_BEHIND), mode.config().number(BloodSetting.HEELS)), giant.near());
            return;
        }
        if (strikes.strike(prey)) {
            idle = 0;
            // It may only have turned to them
            if (strikes.isBusy()) vain++;
            return;
        } else if (idle >= TEARS && strikes.tearAt(prey)) {
            return;
        }
        Why why = why();
        if (why != null && age >= looksAt && teleports.isReady(prey)) {
            if (teleports.go(prey, why)) {
                calm();
                return;
            }
            looksAt = age + LOOKS_AGAIN;
        }
        pursuit.tick(prey, mode.config().number(BloodSetting.HEELS), idle > IDLE ? CLOSER : giant.near());
    }

    private List<Player> fair() {
        return mode.playing().stream().filter(player -> !mode.isSafe(player)).toList();
    }

    // ---- A moment to breathe ----

    /** Stands there and screams for so many ticks, so that they can run. When it has no time for all of its scream it goes right on. */
    private void screams(int ticks) {
        if (ticks <= giant.when(Pose.ROAR, "scream") * 20) return;
        lets = ticks;
        grip.rests();
        targets.rests(Targets.Rules.of(mode.config()), age + ticks);
        giant.breakOff();
        giant.stand(Pose.WATCH);
        // There is no room for that in its tunnel
        if (giant.stance() == Stance.UPRIGHT && giant.isGrounded()) giant.act(Pose.ROAR, Text.NATURAL_SCREAM);
        else giant.scream(Text.NATURAL_SCREAM, false);
    }

    /** It does not take its eyes off them while it does. */
    private void waits() {
        if (prey != null && mode.isPlaying(prey)) giant.watch(prey.getEyeLocation());
        if (--lets == 0) giant.breakOff();
    }

    /** When it keeps missing somebody and there are only a few of them it does not go on like that. @return whether it is somewhere else now */
    private boolean hasMissed(int left) {
        int most = mode.config().whole(BloodSetting.IN_VAIN);
        if (most <= 0 || vain < most || few(left) <= 0 || hurry(left) >= 1) return false;
        vain = 0;
        if (teleports.go(prey, Why.IN_VAIN)) {
            calm();
            return true;
        }
        falls = (int) (mode.config().ticks(BloodSetting.FALLS_BACK) * few(left));
        if (falls > 0) giant.scream(Text.NATURAL_SCREAM, false);
        return false;
    }

    // ---- How much time it has for each of them ----

    /** The more of them are left and the less time there is, the more it hurries: up to 1 it has enough time for all of them, and at 2 only half of what it needs. */
    double hurry() {
        return hurry(mode.playing().size());
    }

    private double hurry(int left) {
        // It has all of the time there is for the last one
        return left <= 1 ? 0 : hurry(left, mode.config().number(BloodSetting.EACH_TAKES), (mode.times().length() - mode.elapsed()) / 20);
    }

    /** @param each how many seconds it usually needs for one of them @param seconds how many are left */
    static double hurry(int players, double each, double seconds) {
        return players * each / Math.max(1, seconds);
    }

    /** It runs faster when it is in a hurry. */
    private void runs() {
        double now = hearty * faster(hurry(), mode.config().number(BloodSetting.HURRY_SPEED));
        if (Math.abs(now - fast) < NOTICED) return;
        fast = now;
        giant.faster(now);
    }

    /** How much faster it runs than usual when it is in a hurry. @param most by so much at most */
    static double faster(double hurry, double most) {
        return 1 + most * Math.clamp((hurry - 1) / (HURRIES_MOST - 1), 0, 1);
    }

    /** For how many ticks it lets somebody run when it has got them. When it is in a hurry it does not. @param left how many are still in it */
    private int letsRun(int left) {
        return hurry(left) >= 1 ? 0 : (int) (mode.config().ticks(BloodSetting.LETS_RUN) * few(left));
    }

    /** For how many ticks it only stays behind whoever runs before it does something to them again. */
    int follows() {
        int left = mode.playing().size();
        return mode.phase() != Phase.CHASE || hurry(left) >= 1 ? 0 : (int) (mode.config().ticks(BloodSetting.FOLLOWS) * few(left));
    }

    /** For how many ticks it goes away when it has got somebody during the first song. @param left how many are still in it */
    int rest(int left) {
        return hurry(left) >= 1 ? 0 : (int) (mode.config().ticks(BloodSetting.ALONE_REST) * few(mode.company()));
    }

    private double few(int players) {
        return few(players, mode.config().whole(BloodSetting.ENOUGH));
    }

    /** @param enough with so many of them everybody gets a rest while it is after the others @return from 1 for somebody who plays alone to 0 with so many */
    static double few(int players, int enough) {
        double none = Math.pow(Math.max(2, enough), -FASTER);
        return Math.max(0, (Math.pow(Math.max(1, players), -FASTER) - none) / (1 - none));
    }

    // ---- Right through a crowd ----

    /** Is it running through all of them right now, and not after a single one? */
    boolean isRampant() {
        return rampage.isOn();
    }

    /** With so many players that it has no time for one after the other it runs right through them, and is only now and then after a single one. @return whether it does the first of that right now */
    private boolean rages(List<Player> all) {
        double from = mode.config().number(BloodSetting.CROWD_FROM);
        if (charge != null) {
            Player at = charge.getTargetPlayer();
            rampage.ran(at.getUniqueId(), charge.hasMet(at), !charge.gaveUp(), age);
            charge = null;
        }
        if (from <= 0 || all.size() < mode.config().whole(BloodSetting.CROWD_PLAYERS) || hurry(all.size()) < from || !strikes.canCharge()) {
            rampage.ends();
            single = false;
            return false;
        }
        if (single) {
            // Until they have had their turn, or are out. Whom it takes next is only decided when it has run through the others again
            if (prey == null || !targets.isDone(Targets.Rules.of(mode.config()), choices(all), age)) return false;
            single = false;
        }
        if (!rampage.isOn()) {
            if (isDeep()) {
                // It is after one of them until it is out of there
                if (age < looksAt) return false;
                looksAt = age + LOOKS_AGAIN;
                Player first = all.stream().filter(player -> isOut(player) && teleports.isReady(player)).min(Comparator.comparingDouble(player -> giant.distance(player.getLocation()))).orElse(null);
                return first != null && teleports.go(first, Why.BELOW);
            }
            rampage.begins(age);
            giant.burrows(false);
            targets.rests(Targets.Rules.of(mode.config()), age);
        }
        if (!rampage.isOver(age) && runsThrough(all)) return true;
        // It is somebody's turn whom it cannot get like that
        rampage.ends();
        single = true;
        turnsTo(null, false);
        return false;
    }

    /** Runs at whoever it can hit next. @return false when there is nobody it could get like that */
    private boolean runsThrough(List<Player> all) {
        Player who = next(all);
        if (who == null) return false;
        targets.passes(choices(all), age);
        if (who != prey) turnsTo(who, false);
        if (strikes.sparedFor(who) > seconds(who) * 20 + EARLY) {
            // Nobody else is left it could run at, so it stays with them until something may hit them again
            Location at = who.getLocation();
            giant.go(Gait.HUNT, at.getBlockX(), at.getBlockY(), at.getBlockZ());
            giant.watch(who.getEyeLocation());
        } else {
            charge = strikes.charge(who);
        }
        return true;
    }

    /** Whom it gets the soonest when it just runs at them, or null when they are all somewhere else. */
    private Player next(List<Player> all) {
        Goal next = rampage.next(all.stream().filter(this::isOut).map(player -> goal(player, all)).toList(), age);
        return next == null ? null : all.stream().filter(player -> player.getUniqueId().equals(next.id())).findFirst().orElseThrow();
    }

    private Goal goal(Player who, List<Player> all) {
        Location at = who.getLocation();
        int near = (int) all.stream().filter(other -> other != who && other.getLocation().distance(at) <= TOGETHER).count();
        return new Goal(who.getUniqueId(), Math.max(seconds(who), strikes.sparedFor(who) / 20.0), near, Senses.health(who));
    }

    /** How long it takes to get to somebody out in the open, in seconds. */
    private double seconds(Player who) {
        Location at = who.getLocation();
        return giant.distance(at) / giant.speed() + Math.abs(at.getY() - giant.at().getY()) * EACH_UP;
    }

    /** Are they somewhere it can just run to? Deep down and high up they are not. */
    private boolean isOut(Player who) {
        Location at = who.getLocation();
        int x = at.getBlockX(), y = at.getBlockY(), z = at.getBlockZ();
        if (mode.land().ground(x, z) + 1 - y > COVER) return false;
        for (int[] side : SIDES) if (y - mode.land().ground(x + side[0], z + side[1]) - 1 <= HIGH) return true;
        return false;
    }

    /** Are they under the ground, so that it has to go there as well? Whoever is in a house or a tower is not. */
    boolean isBelow(Player who) {
        Location at = who.getLocation();
        int x = at.getBlockX(), y = at.getBlockY(), z = at.getBlockZ(), higher = 0;
        if (mode.land().ground(x, z) + 1 - y <= BURIED) return false;
        for (int[] way : EACH_WAY) if (mode.land().ground(x + way[0] * AROUND, z + way[1] * AROUND) + 1 - y > BURIED) higher++;
        return higher >= MOST_SIDES;
    }

    /** Is it deep in the ground itself, with rock over it? Out of an open hole it is sooner when it climbs. */
    boolean isDeep() {
        return giant.stance().isUnderground() && giant.out().getY() - giant.at().getY() > mode.config().number(BloodSetting.TELEPORT_DEEP);
    }

    // ---- After one of them ----

    private List<Choice> choices(List<Player> all) {
        // It never gets those who are deep down or high up when it runs through the others, so they come first in between
        int ahead = Math.max(0, mode.config().ticks(BloodSetting.TURN_ALONE) - mode.config().ticks(BloodSetting.CROWD_REACHES));
        return all.stream().map(player -> {
            boolean out = !single || isOut(player);
            return new Choice(player.getUniqueId(), giant.distance(player.getLocation()), grip.level(player.getUniqueId()),
                    single && out && !rampage.isTooHard(player.getUniqueId(), age), out ? 0 : ahead);
        }).toList();
    }

    /** Whom it goes after from now on. */
    private void choose(List<Player> all) {
        UUID now = targets.pick(Targets.Rules.of(mode.config()), choices(all), age);
        if (now != null && prey != null && now.equals(prey.getUniqueId())) return;
        turnsTo(now == null ? null : all.stream().filter(player -> player.getUniqueId().equals(now)).findFirst().orElse(null), targets.wasAlone());
    }

    /** From now on it is after somebody else, or after nobody. */
    private void turnsTo(Player who, boolean wasAlone) {
        Player before = prey;
        if (before != null && grip.leave(Grip.Rules.of(mode.config()), age) && mode.isPlaying(before)) remembers(before);
        prey = who;
        lonely = wasAlone;
        calm();
        if (prey == null) return;
        giant.burrows(isBelow(prey));
        mode.hud().burst(prey, NightScreen.STRENGTHS, SPOTTED);
        // The first one it comes for hears the big scream anyway
        if (before != null) mode.hud().play(prey, Text.SPOTTED);
        giant.screamAt(prey);
    }

    private void calm() {
        idle = vain = falls = 0;
        pursuit.stop();
        getsOn();
        sees = false;
        seen = age;
    }

    /** Nothing keeps it from them right now. */
    private void getsOn() {
        closest = Double.MAX_VALUE;
        waits = held = 0;
        heldAt = null;
    }

    /** Why it should not run there, or null when it should. */
    private Why why() {
        Location at = prey.getLocation();
        double far = giant.distance(at);
        int noWay = mode.config().ticks(BloodSetting.TELEPORT_NO_WAY);
        if (giant.reaches(at)) {
            if (age - tore <= BROKE_IN && age >= screams) {
                screams = age + mode.config().ticks(BloodSetting.BROKE_IN_AGAIN);
                giant.scream(Text.BIG_SCREAM, false);
            }
            getsOn();
            if (!strikes.isResting()) idle++;
            return idle >= noWay ? Why.NO_WAY : null;
        }
        idle = 0;
        double counts = giant.isTearing() ? TEARING : 1;
        if (far < closest - GAINS || far > closest + GONE) {
            closest = far;
            waits = 0;
        } else {
            waits += counts;
        }
        Location here = giant.at();
        if (heldAt == null || heldAt.distance(here) > GETS_ON) {
            heldAt = here;
            held = 0;
        } else {
            held += counts;
        }
        if (far <= mode.config().number(BloodSetting.TELEPORT_LONELY)) lonely = false;
        if (far > mode.config().number(BloodSetting.TELEPORT_FAR)) return Why.FAR;
        if (waits >= noWay) return Why.NO_WAY;
        if (held >= 2 * mode.config().ticks(BloodSetting.FREE_AFTER) + STUCK) return Why.STUCK;
        if (isDeep() && isOut(prey)) return Why.BELOW;
        return lonely ? Why.LEFT_ALONE : null;
    }

    /** It keeps an eye on whoever it is after, and remembers them when they get away. */
    private void follow() {
        if (prey == null || !mode.isPlaying(prey) || !giant.isUp()) return;
        if (age % SEES_AGAIN == 0) {
            Location head = prey.getEyeLocation();
            sees = Sight.through(mode.land(), giant.eyes(), head.getX(), head.getY(), head.getZ()) > Sight.NOTHING;
            if (sees) {
                if (age - seen >= LOST) giant.screamAt(prey);
                seen = age;
            }
        }
        double far = giant.distance(prey.getLocation());
        if (far <= Targets.THERE) targets.arrives(age);
        if (grip.follow(Grip.Rules.of(mode.config()), prey.getUniqueId(), far, sees, age)) remembers(prey);
    }

    /** Somebody has got away from it, and learns what that means. */
    private void remembers(Player who) {
        mode.hud().burst(who, NightScreen.STRENGTHS, AWAY);
        mode.hud().shout(who, mode.config().shout(Shout.GRIP, who.getName()), SAYS);
        mode.tip(who, "You got away, and it will not forget you. It turns up near you sooner from now on.");
    }


    // ---- What it hears about ----

    /** Something has got somebody. @param itself it was the giant itself, and not only one of its hands somewhere else */
    void caught(Player who, boolean itself) {
        targets.got(who.getUniqueId());
        if (!itself) return;
        vain = 0;
        got = true;
    }

    /** Somebody has died. */
    void died() {
        kills++;
        giant.stronger(strength());
    }

    /** How strong it is by now next to usual, when it tears something down. What its hits do stays the same. */
    double strength() {
        return 1 + mode.config().number(BloodSetting.KILL_POWER) * kills;
    }

    // ---- What the others ask ----

    /** Whom it is after right now, or null. */
    Player prey() {
        return mode.phase() == Phase.CHASE ? prey : null;
    }

    /** For how many ticks it still stands there and lets them run. */
    int lets() {
        return lets;
    }

    Grip grip() {
        return grip;
    }

    Teleports teleports() {
        return teleports;
    }

    Hands hands() {
        return hands;
    }

    Pursuit pursuit() {
        return pursuit;
    }

    /** For how many ticks it still only stays behind them, because it has missed them too often. */
    int falls() {
        return falls;
    }

    /** For how many ticks nobody has been after somebody. */
    double alone(UUID who) {
        return targets.alone(who);
    }

    /**
     * What it goes by right now, for staff. Times are in ticks.
     *
     * @param sees   does it see whoever it is after
     * @param lonely has it come for them because they had been left alone
     * @param since  for how long it has been after them
     * @param waits  for how long it has not got any closer to them
     * @param held   for how long it could not get on
     * @param vain   how often in a row it has missed them
     * @param falls  for how long it still only stays behind them because of that
     * @param kills  how many have died
     * @param hearty how fast it is next to usual because of the hearts that were left
     * @param single it is after a single one of a crowd for a while, and then it runs through all of them again
     */
    record Thoughts(boolean sees, boolean lonely, int since, double waits, double held, int vain, int falls, int kills, double hearty, boolean single) {}

    Thoughts thoughts() {
        return new Thoughts(sees, targets.wasAlone(), targets.with(age), waits, held, vain, falls, kills, hearty, single);
    }

    /** How it went when it ran through a crowd, in a few words. */
    String rampaged() {
        return rampage.says();
    }

    /** The night is over. */
    void clear() {
        hands.clear();
    }
}
