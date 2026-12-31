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
import java.util.function.UnaryOperator;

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

    protected final BloodNightMode mode;
    /** What to do about it. */
    protected final String answer;
    /** Those it has hit already, or a wall in front of them. */
    private final Set<UUID> met = new HashSet<>();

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

    /** Ticks until it is worth looking again when it does not fit. */
    int looksAgain() {
        return 1;
    }

    /** Does the giant still do something for it? What it has thrown flies on without it. */
    abstract boolean holds();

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
        return !met.contains(who.getUniqueId()) && !mode.isSafe(who) && !mode.strikes().isSpared(who);
    }

    /** It is over for them, whether they were hit or something was in the way. */
    protected final void meet(Player who) {
        met.add(who.getUniqueId());
    }

    /** Everyone it could hit right now. */
    protected final List<Player> all() {
        return mode.playing().stream().filter(this::isNew).toList();
    }

    /** One hit. @param push where that throws them, in blocks a tick, or null for nowhere */
    protected final void hit(Player who, double share, String death, Vector push) {
        meet(who);
        mode.strikes().landed(who, getId());
        Strikes.unseat(who);
        if (!isExempt(who)) hurt(who, share, death);
        // Whoever stands there for the self-test is neither hurt nor moved
        double far = mode.config().number(BloodSetting.THROWS);
        if (push != null && far > 0 && !who.isDead()) who.setVelocity(push.multiply(far));
    }

    private void hurt(Player who, double share, String death) {
        var damage = plugin.getChaosDamage();
        boolean percent = config.isPercentDamage();
        double size = DamageForAll.of(BloodNightMode.NAME, percent, get(percent ? PERCENT : AMOUNT)).pick() * share * mode.mind().fierce();
        if (percent) damage.hurt(who, size * Difficulty.damage(BloodNightMode.NAME), 0.5, death);
        else damage.hurtFlat(who, size * Difficulty.flatDamage(BloodNightMode.NAME), 1, death);
    }

    /**
     * Hits everyone who is where something it does hits between two moments. Whoever has something firm in between is safe
     * from this one, but then that is gone.
     *
     * @param before the moment it was asked about last, in seconds
     * @param swings it needs room to its sides
     */
    protected final void lands(Pose pose, double before, double now, boolean swings, UnaryOperator<Spot> from, String death, Push push) {
        Giant giant = giant();
        for (Blow blow : giant.move(pose).blows()) {
            if (now < blow.from() || before > blow.to()) continue;
            for (Player who : all()) {
                Spot at = giant.spot(who.getLocation());
                if (!blow.hits(before, now, at.right(), at.up(), at.ahead(), WIDE / giant.size(), who.getHeight() / giant.size())) continue;
                Location wall = mode.strikes().wall(from.apply(at), who);
                if (wall == null && (!swings || mode.strikes().isWide(who))) {
                    hit(who, 1, death, push.of(giant, who));
                    continue;
                }
                meet(who);
                if (wall != null) giant.rip(wall.getX(), wall.getY(), wall.getZ(), AROUND, WALL);
            }
        }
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
