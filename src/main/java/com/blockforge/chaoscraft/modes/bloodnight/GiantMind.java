package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Shout;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import com.blockforge.chaoscraft.modes.bloodnight.Targets.Choice;
import com.blockforge.chaoscraft.modes.bloodnight.Teleports.Why;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * What goes on in the giant's head from the moment the first song is over: it knows where everybody is, picks somebody, gets
 * there in whatever way it takes, and strikes. What it does before that is up to its {@link Stalker}.
 */
final class GiantMind {
    /** Only when it is this far away it teleports to somebody because they were left alone, in blocks. */
    private static final double SOME_WAY = 30;
    /** For so many ticks it cannot get any closer to somebody and still does not reach them, or it does and there is nothing it can do to them. */
    private static final int NO_WAY = 160;
    /** It has to get on by so many blocks. When it does not for so long after it has begun to break free, it is stuck, in ticks. */
    private static final double GETS_ON = 4;
    private static final int STUCK = 40;
    /** Ticks until it looks again for a place where it could come out, or whether it sees somebody. */
    private static final int LOOKS_AGAIN = 10, SEES_AGAIN = 5;
    /** When it reaches somebody and there is nothing it can do to them for so many ticks, it goes so close to them, in blocks. And after so many it tears at what is around them. */
    private static final int IDLE = 10, CLOSER = 1, TEARS = 30;
    /** When it was tearing something down so many ticks before it got to somebody, it has broken in there. It screams for that, but not again for a while. */
    private static final int BROKE_IN = 20, SCREAMS_AGAIN = 300;
    /** It comes back so far from the last player, in blocks. */
    private static final double BACK_FROM = 30, BACK_TO = 50;
    /** How long the static is stronger for whoever it comes for, and for whoever has got away, and what the screen says to them stays there, in ticks. */
    private static final int SPOTTED = 16, AWAY = 40, SAYS = 24;

    private final BloodNightMode mode;
    private final Giant giant;
    private final Strikes strikes;
    private final Targets targets = new Targets();
    private final Grip grip = new Grip();
    private final Teleports teleports;

    private boolean roared;
    /** Ticks since the chase began. */
    private int age;
    /** Whom it is after, or null. */
    private Player prey;
    /** Does it see them? */
    private boolean sees;
    /** It has come for them because they were alone, and has not got anywhere near them yet. */
    private boolean lonely;
    /** For how many ticks it could not get any closer, could not get on, and could not do anything to somebody it reaches. */
    private int waits, held, idle;
    private Location heldAt;
    private int looksAt;
    /** When it last tore something down, and screamed because it had broken in. */
    private int tore = -BROKE_IN, screamed = -SCREAMS_AGAIN;
    /** It goes away as soon as its attack is over, and is away for so many ticks. */
    private boolean leaves;
    private int away;
    /** How many have died. */
    private int kills;

    GiantMind(BloodNightMode mode, Giant giant, Strikes strikes, Footholds footholds, Random random) {
        this.mode = mode;
        this.giant = giant;
        this.strikes = strikes;
        this.teleports = new Teleports(mode, giant, footholds, grip, random);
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
        if (!mode.config().on(BloodSetting.GRIP_IDLE) || !mode.stealth().hearts().wereThere()) return;
        for (Player player : mode.playing()) if (!mode.stealth().hearts().hasHelped(player.getUniqueId())) grip.begin(Grip.Rules.of(mode.config()), player.getUniqueId());
    }

    // ---- The chase ----

    private void hunt() {
        age++;
        teleports.tick();
        follow();
        if (teleports.isOnItsWay()) return;
        if (away > 0) {
            if (--away == 0) comeBack();
            return;
        }
        if (strikes.isBusy() || mode.test() != null && mode.test().leads()) return;
        if (giant.isGone()) comeBack();
        if (!giant.isUp() || giant.isActing()) return;
        List<Player> all = mode.playing().stream().filter(player -> !mode.isSafe(player)).toList();
        if (leaves) {
            leaves = false;
            // Only the last one gets a rest
            if (all.size() == 1) {
                giant.dive();
                away = Math.max(Giant.DIVING + 1, mode.config().ticks(BloodSetting.BREAKS_OFF));
                return;
            }
        }
        choose(all);
        if (prey == null) {
            giant.watch(null);
            giant.stand(Pose.IDLE);
            return;
        }
        if (giant.isTearing()) tore = age;
        if (strikes.strike(prey)) {
            idle = 0;
            return;
        }
        if (idle >= TEARS && strikes.tearAt(prey)) return;
        Why why = why();
        if (why != null && age >= looksAt && teleports.isReady(prey)) {
            if (teleports.go(prey, why)) {
                calm();
                return;
            }
            looksAt = age + LOOKS_AGAIN;
        }
        Location at = prey.getLocation();
        giant.go(Gait.HUNT, at.getBlockX(), at.getBlockY(), at.getBlockZ(), idle > IDLE ? CLOSER : Giant.NEAR);
        giant.watch(prey.getEyeLocation());
    }

    /** Whom it goes after from now on. */
    private void choose(List<Player> all) {
        List<Choice> choices = all.stream().map(player -> new Choice(player.getUniqueId(), giant.distance(player.getLocation()), grip.level(player.getUniqueId()))).toList();
        UUID now = targets.pick(Targets.Rules.of(mode.config()), choices, age);
        if (now != null && prey != null && now.equals(prey.getUniqueId())) return;
        Player before = prey;
        if (before != null && grip.leave(Grip.Rules.of(mode.config()), age) && mode.isPlaying(before)) remembers(before);
        prey = now == null ? null : all.stream().filter(player -> player.getUniqueId().equals(now)).findFirst().orElse(null);
        lonely = targets.wasAlone();
        calm();
        if (prey == null) return;
        mode.hud().burst(prey, NightScreen.STRENGTHS, SPOTTED);
        // The first one it comes for hears the big scream anyway
        if (before != null) mode.hud().play(prey, Text.SPOTTED);
    }

    private void calm() {
        waits = held = idle = 0;
        heldAt = null;
        sees = false;
    }

    /** Why it should not run there, or null when it should. */
    private Why why() {
        Location at = prey.getLocation();
        double far = giant.distance(at);
        if (giant.reaches(at)) {
            if (age - tore <= BROKE_IN && age - screamed >= SCREAMS_AGAIN) {
                screamed = age;
                giant.scream(Text.BIG_SCREAM, false);
            }
            waits = held = 0;
            if (!strikes.isResting()) idle++;
            return idle >= NO_WAY ? Why.NO_WAY : null;
        }
        idle = 0;
        waits = giant.isThere() ? waits + 1 : 0;
        Location here = giant.at();
        if (heldAt == null || heldAt.distance(here) > GETS_ON) {
            heldAt = here;
            held = 0;
        } else {
            held++;
        }
        if (far <= SOME_WAY) lonely = false;
        if (far > mode.config().number(BloodSetting.TELEPORT_FAR)) return Why.FAR;
        if (waits >= NO_WAY) return Why.NO_WAY;
        if (held >= 2 * mode.config().ticks(BloodSetting.FREE_AFTER) + STUCK) return Why.STUCK;
        return lonely ? Why.LEFT_ALONE : null;
    }

    /** It keeps an eye on whoever it is after, and remembers them when they get away. */
    private void follow() {
        if (prey == null || !mode.isPlaying(prey) || !giant.isUp()) return;
        if (age % SEES_AGAIN == 0) {
            Location head = prey.getEyeLocation();
            sees = Sight.through(mode.land(), giant.eyes(), head.getX(), head.getY(), head.getZ()) > Sight.NOTHING;
        }
        if (grip.follow(Grip.Rules.of(mode.config()), prey.getUniqueId(), giant.distance(prey.getLocation()), sees, age)) remembers(prey);
    }

    /** Somebody has got away from it, and learns what that means. */
    private void remembers(Player who) {
        mode.hud().burst(who, NightScreen.STRENGTHS, AWAY);
        mode.hud().shout(who, mode.config().shout(Shout.GRIP, who.getName()), SAYS);
        mode.tip(who, "You got away, and it will not forget you. It turns up near you sooner from now on.");
    }

    /** Comes out of the ground again, somewhere else than it went in. */
    private void comeBack() {
        List<Player> all = mode.playing();
        teleports.comeOut(all.isEmpty() ? giant.at() : (prey != null && all.contains(prey) ? prey : all.getFirst()).getLocation(), BACK_FROM, BACK_TO, Text.NATURAL_SCREAM);
    }

    // ---- What it hears about ----

    /** Its claws have got somebody. */
    void caught(Player who) {
        if (mode.phase() == Phase.CHASE && mode.config().number(BloodSetting.BREAKS_OFF) > 0) leaves = true;
    }

    /** Somebody has died. */
    void died() {
        kills++;
        giant.stronger(1 + mode.config().number(BloodSetting.KILL_POWER) * kills);
    }

    /** How much harder than usual it hits by now. */
    double fierce() {
        return 1 + mode.config().number(BloodSetting.KILL_POWER) * kills;
    }

    // ---- What the others ask ----

    /** Whom it is after right now, or null. */
    Player prey() {
        return mode.phase() == Phase.CHASE ? prey : null;
    }

    Grip grip() {
        return grip;
    }

    Teleports teleports() {
        return teleports;
    }
}
