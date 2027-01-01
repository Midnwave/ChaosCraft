package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackConfig;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.combat.DamageForAll;
import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Something the giant does to whoever it is after, and to everyone else who is in the way of that. Each of them has an answer
 * of its own. Where it hits is where its claws, its feet and its jaws are at that moment.
 */
abstract class GiantAttack extends AbstractAttack {
    static final String FILES = "modes/" + BloodNightMode.NAME + "/attacks";
    /** Not one of them goes on for longer than this, whatever happens, in ticks. */
    private static final int LONGEST = 600;
    private static final String AMOUNT = "damage", PERCENT = "damage-percent";
    /** What share of health it takes when staff pick that, for each of its half hearts. */
    private static final double SHARE = 1 / 50.0;
    /** How far players reach to each side, in blocks. */
    static final double WIDE = 0.3;
    /** What one blow tears out of a wall that is in its way, and how far around it. */
    private static final int WALL = 40 * Toughness.STONE;
    private static final double AROUND = 2.2;
    /** When it has hit nobody it goes on so many seconds after the last moment in which it could have. */
    private static final double GOES_ON = 0.15;

    protected final BloodNightMode mode;
    /** What to do about it. */
    protected final String answer;
    /** Those it has hit already, or a wall in front of them. */
    private final Set<UUID> met = new HashSet<>();
    private boolean hasHit;

    /**
     * @param mode   null when it is only looked at
     * @param damage half hearts, before armor and everything else that softens a hit
     * @param often  how often it is picked, next to the others
     * @param pause  seconds until it can come again
     */
    protected GiantAttack(BloodNightMode mode, String id, String answer, double damage, double often, double pause) {
        super(mode == null ? null : mode.plugin(), new AttackConfig(id, AttackType.BOSS, 1, FILES));
        this.mode = mode;
        this.answer = answer;
        config.setOptionsOnly(true);
        config.setDesignType(answer);
        config.setChance(often);
        config.setCooldownTicks((int) Math.round(pause * 20));
        config.setDurationTicks(LONGEST);
        // The circle that hurts belongs to other modes
        config.setDamage(0);
        config.setDamageRadius(0);
        if (damage <= 0) return;
        config.defineOption(AMOUNT, damage, 0, Limit.NONE, "Damage of one hit (half hearts)");
        config.defineOption(PERCENT, Math.round(damage * SHARE), 0, Limit.NONE, "Damage of one hit (% of health)");
    }

    // ---- When ----

    /** Can it do that to them from where it is? */
    abstract boolean fits(Aim aim, Player who);

    /** Not while it only looks for players. */
    boolean isOnlyForTheChase() {
        return false;
    }

    /** Is it the giant itself that gets them with that, from where it is? */
    boolean isItself() {
        return true;
    }

    /** Does it do that while it runs after somebody? For everything else it stands still, and that is no use when they run away. */
    boolean isOnTheRun() {
        return false;
    }

    /** Do its claws go over the head of whoever ducks in time? */
    boolean passesOver() {
        return false;
    }

    /** Ticks since its claws have scraped over the ground, which is when it is time to duck. */
    int scraped() {
        return getTicksAlive();
    }

    /** Ticks from the start of it until somebody can be hit, when it stands still for that. Whoever is out of its reach by then it does not strike at. */
    double lead() {
        return Strikes.LEAD;
    }

    /** Ticks until it is worth looking again when it does not fit. */
    int looksAgain() {
        return 1;
    }

    /** Does the giant still do something for it? What it has thrown flies on without it. */
    abstract boolean holds();

    /** Does it have to catch its breath after that? */
    boolean tires() {
        return true;
    }

    protected final void finish() {
        config.setDurationTicks(0);
    }

    /** Whom it is for, or null when they are gone. */
    protected final Player prey() {
        Player prey = getTargetPlayer();
        return prey != null && mode.isPlaying(prey) ? prey : null;
    }

    // ---- What it does ----

    protected final Giant giant() {
        return mode.giant();
    }

    protected final double get(String option) {
        return config.getOption(option);
    }

    /** Is it still about somebody? Each of them only once. */
    protected final boolean isNew(Player who) {
        return !hasMet(who) && !mode.isSafe(who) && !mode.strikes().isSpared(who);
    }

    /** Is it over for them already? */
    protected final boolean hasMet(Player who) {
        return met.contains(who.getUniqueId());
    }

    /** It is over for them, whether they were hit or something was in the way. */
    protected final void meet(Player who) {
        met.add(who.getUniqueId());
    }

    /** Everyone it could hit right now. */
    protected final List<Player> all() {
        return mode.playing().stream().filter(this::isNew).toList();
    }

    /** One hit. However many players there are, it always does the same. @param push where that throws them, in blocks a tick, or null for nowhere */
    protected final void hit(Player who, double share, String death, Vector push) {
        meet(who);
        hasHit = true;
        boolean percent = config.isPercentDamage();
        double size = DamageForAll.of(BloodNightMode.NAME, percent, get(percent ? PERCENT : AMOUNT)).pick() * share
                * mode.config().number(mode.phase() == Phase.STEALTH ? BloodSetting.DAMAGE_FIRST : BloodSetting.DAMAGE_CHASE)
                * (percent ? Difficulty.damage(BloodNightMode.NAME) : Difficulty.flatDamage(BloodNightMode.NAME));
        mode.strikes().landed(who, this, percent ? size / SHARE : size);
        Strikes.unseat(who);
        if (!isExempt(who)) {
            if (percent) plugin.getChaosDamage().hurt(who, size, 0.5, death);
            else plugin.getChaosDamage().hurtFlat(who, size, 1, death);
        }
        // Whoever stands there for the self-test is neither hurt nor moved
        double far = mode.config().number(BloodSetting.THROWS);
        if (push != null && far > 0 && !who.isDead()) who.setVelocity(push.multiply(far));
    }

    /**
     * Hits everyone who is where something it does hits between two moments. Whoever has something firm in between is safe
     * from this one, but then that is gone.
     *
     * @param before the moment it was asked about last, in seconds
     * @param swings it needs room to its sides
     */
    protected final void lands(Pose pose, double before, double now, boolean swings, Melee.From from, String death, Push push) {
        Giant giant = giant();
        for (Blow blow : giant.move(pose).blows()) {
            if (now < blow.from() || before > blow.to()) continue;
            for (Player who : all()) {
                Spot at = giant.spot(who.getLocation());
                if (!blow.hits(before, now, at.right(), at.up(), at.ahead(), WIDE / giant.size(), who.getHeight() / giant.size())) continue;
                if (passesOver() && mode.strikes().hasDucked(who, scraped())) {
                    meet(who);
                    continue;
                }
                Location wall = mode.strikes().wall(from.to(at, giant.size()), who);
                if (wall == null && swings && !mode.strikes().isWide(who)) meet(who);
                else lands(who, wall, death, push);
            }
        }
    }

    /**
     * Hits somebody, unless something firm is in between. Then that is gone instead. When it rips through everything both happens.
     *
     * @param wall the middle of what is in between, or null when nothing is
     * @return whether they were hit
     */
    protected final boolean lands(Player who, Location wall, String death, Push push) {
        if (wall != null && giant().rips(wall)) {
            giant().rip(wall.getX(), wall.getY(), wall.getZ(), AROUND, WALL);
            wall = null;
        }
        if (wall == null) {
            hit(who, 1, death, push.of(giant(), who));
            return true;
        }
        meet(who);
        giant().rip(wall.getX(), wall.getY(), wall.getZ(), AROUND, WALL);
        return false;
    }

    /**
     * Is what it does over? When that has hit nobody it does not stay there until its claws are down again, but goes on at once.
     *
     * @param now   how far it is, in seconds, or less than 0 when it is all the way through
     * @param until the last moment in which it could have hit somebody
     */
    protected final boolean isDone(double now, double until) {
        if (now < 0) return true;
        if (hasHit || now <= until + GOES_ON) return false;
        giant().breakOff();
        return true;
    }

    @Override
    protected void onCleanup() {
        // Everything it made is taken away with it
    }

    @Override
    protected Location debugSpot() {
        return giant() == null ? super.debugSpot() : giant().place(0, 14, 0);
    }

    /** Where a hit throws somebody, in blocks a tick: away from it, to its left, and up. Less than 0 is the other way. */
    record Push(double away, double left, double up) {
        Vector of(Giant giant, Player who) {
            Location at = giant.at(), to = who.getLocation();
            Vector away = to.toVector().subtract(at.toVector()).setY(0);
            double yaw = Math.toRadians(at.getYaw());
            if (away.lengthSquared() < 0.01) away = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
            return away.normalize().multiply(this.away).add(new Vector(Math.cos(yaw) * left, up, Math.sin(yaw) * left));
        }
    }
}
