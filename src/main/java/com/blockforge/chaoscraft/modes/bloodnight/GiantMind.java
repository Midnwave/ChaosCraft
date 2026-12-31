package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** What goes on in the giant's head from the moment the first song is over: it knows where everybody is. What it does before that is up to its {@link Stalker}. */
final class GiantMind {
    /** Ticks until it looks around for somebody closer, and how much closer they have to be. */
    private static final int LOOKS_AROUND = 40;
    private static final double CLOSER = 0.7;

    private final BloodNightMode mode;
    private final Giant giant;

    /** Whom it is after, or null. */
    private Player prey;
    private int looksAround;
    private boolean roared;

    GiantMind(BloodNightMode mode, Giant giant) {
        this.mode = mode;
        this.giant = giant;
    }

    void tick() {
        // It may be anywhere under the ground when the first song is over, and has to be out of it for the chase
        if (giant.isGone()) giant.rise(giant.out(), null);
        switch (mode.phase()) {
            case SILENCE -> takeABreath();
            case CHASE -> hunt();
            case WARNING, STEALTH, OVER -> giant.stand(Pose.IDLE);
        }
    }

    /** The song is over. It stands still, and begins to scream so that its scream is the first thing they hear of the chase. */
    private void takeABreath() {
        if (roared || !giant.isUp() || giant.doing() == Pose.EMERGE) return;
        giant.watch(null);
        giant.breakOff();
        giant.stand(Pose.IDLE);
        if (mode.times().start(Phase.CHASE) - mode.elapsed() > giant.when(Pose.ROAR, "scream") * 20) return;
        roared = true;
        // The mode screams for it when the chase begins, as everyone has to hear that
        giant.act(Pose.ROAR, null);
    }

    private void hunt() {
        if (prey == null || !fair(prey) || --looksAround <= 0) {
            looksAround = LOOKS_AROUND;
            prey = closest();
        }
        if (prey == null) {
            giant.stand(Pose.IDLE);
            return;
        }
        Location at = prey.getLocation();
        giant.go(Gait.HUNT, at.getBlockX(), at.getBlockY(), at.getBlockZ());
        giant.watch(prey.getEyeLocation());
    }

    private boolean fair(Player player) {
        return mode.isPlaying(player) && !mode.isSafe(player);
    }

    /** Whoever is closest. Only somebody who is a lot closer makes it leave the one it is after. */
    private Player closest() {
        Player closest = null;
        double least = Double.MAX_VALUE;
        for (Player player : mode.playing()) {
            if (!fair(player)) continue;
            double off = giant.distance(player.getLocation()) * (player.equals(prey) ? CLOSER : 1);
            if (off >= least) continue;
            least = off;
            closest = player;
        }
        return closest;
    }

    /** Whom it is after right now, or null. */
    Player prey() {
        return mode.phase() == Phase.CHASE ? prey : null;
    }
}
