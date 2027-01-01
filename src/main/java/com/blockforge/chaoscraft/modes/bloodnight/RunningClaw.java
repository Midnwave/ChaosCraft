package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * It strikes at whoever it is right behind, and does not slow down for that: its claws scrape over the ground, and then they go
 * from one side to the other where somebody's head is. To turn aside is no use, but whoever ducks right then is below them.
 */
final class RunningClaw extends GiantAttack {
    static final String ID = "running_claw";
    private static final String AFTER = "hits-after-the-scrape-seconds", TO = "to-blocks";

    /** For that it is no further behind them than this, at its usual size, in blocks. Its claws reach a good deal further. */
    static final double BEHIND = 5.5;
    /** They can be so much higher or lower than it is, in blocks. */
    private static final double LEVEL = 2.5;
    private static final Push ASIDE = new Push(0.45, 0.6, 0.35);

    /** The number of what it does, and how far into that it was the last time. */
    private int act = -1;
    private double before;

    RunningClaw(BloodNightMode mode) {
        super(mode, ID, "When its claws scrape over the ground right behind you, duck. They go over your head.", 1200, 5, 0);
        config.defineOption(AFTER, 0.5, 0.2, 5, "Its claws come so long after they scrape over the ground (seconds)");
        config.defineOption(TO, 6, 1, 40, "Does it when they are no further away than (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new RunningClaw(mode);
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
    boolean passesOver() {
        return true;
    }

    /** Only when they run, and it is right behind them on its feet. Everybody else it can just strike. */
    @Override
    boolean fits(Aim aim, Player who) {
        return aim.stance() == Stance.UPRIGHT && aim.grounded() && aim.free() && !giant().isSwimming() && aim.pace() >= mode.config().number(BloodSetting.RUNNERS)
                && giant().distance(who.getLocation()) <= get(TO) && Math.abs(aim.up()) * aim.size() <= LEVEL && mode.mind().pursuit().isStraight();
    }

    @Override
    boolean holds() {
        return isActive();
    }

    @Override
    protected void onSpawn(Location center) {
        act = giant().stride(Pose.RAKE, first() / get(AFTER));
    }

    /** When its claws come, in seconds after it has begun when it does that as fast as it was made. */
    private double first() {
        return giant().move(Pose.RAKE).blows().getFirst().from();
    }

    @Override
    protected void onTick(int age) {
        double now = giant().moment(act);
        Player prey = prey();
        // There is no room for that in a hole
        if (now < 0 || prey == null && now < first() || giant().stance() != Stance.UPRIGHT) {
            if (now >= 0) giant().breakOff();
            finish();
            return;
        }
        if (prey != null) mode.mind().pursuit().tick(prey, Math.min(mode.config().number(BloodSetting.HEELS), BEHIND * giant().size()), giant().near());
        if (now >= first()) giant().tempo(1);
        lands(Pose.RAKE, before, now, true, Melee.SIDE, "did not duck in time for ???", ASIDE);
        before = now;
    }
}
