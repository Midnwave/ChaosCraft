package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Its arm goes all the way into a hole that is too narrow for its claws, and pulls out whoever it gets hold of. */
final class ReachingArm extends GiantAttack {
    private static final String FROM = "from-blocks", AIMS = "aims-for-seconds", PULLS = "pulls-players";
    /** Until then its hand is in there, in seconds. */
    private static final double LETS_GO = 1.86;
    /** Where it pulls somebody, in blocks a tick. */
    private static final double BACK = 1, UP = 0.35;

    private int act;

    ReachingArm(BloodNightMode mode) {
        super(mode, "reaching_arm", "Its arm fits into every hole. Stay far away from the opening.", 1300, 3, 4);
        config.defineOption(AIMS, 0.9, 0, 3, "Still turns to them for (seconds)");
        config.defineOption(PULLS, 1, 0, 5, "How far it pulls players out (1 = as usual, 0 = not at all)");
        config.defineOption(FROM, 3, 0, 12, "Does it when they are no closer than (blocks, when it has size 1)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new ReachingArm(mode);
    }

    @Override
    boolean fits(Aim aim, Player who) {
        // It can rip its way to them just as well, but this comes as a surprise
        if (!aim.upright() || !aim.grounded() || aim.far() < get(FROM) || aim.off() > Arm.REACH || mode.strikes().isWide(who)) return false;
        // As if it had turned to them already
        Location stands = giant().at(), at = who.getLocation();
        return Arm.gets(giant(), stands.setDirection(at.toVector().subtract(stands.toVector()).setY(0)), at);
    }

    @Override
    boolean holds() {
        return isActive() && giant().moment(act) >= 0;
    }

    @Override
    protected void onSpawn(Location center) {
        act = giant().act(Pose.REACH, null);
    }

    @Override
    protected void onTick(int age) {
        double now = giant().moment(act);
        if (isDone(now, LETS_GO)) {
            finish();
            return;
        }
        Player prey = prey();
        if (now < get(AIMS) && prey != null) giant().face(prey.getEyeLocation());
        if (now < giant().when(Pose.REACH, "swipe") || now > LETS_GO) return;
        for (Player who : all()) {
            if (Arm.gets(giant(), giant().at(), who.getLocation())) hit(who, 1, "was dragged out of a hole by ???", get(PULLS) > 0 ? new Push(-BACK, 0, UP).of(giant(), who).multiply(get(PULLS)) : null);
        }
    }
}
