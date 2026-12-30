package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Random;

/** What goes on in the giant's head: where it wants to be, and why. */
final class GiantMind {
    /** While it looks for players it walks to places so far from one of them, in blocks. */
    private static final double STROLLS_FROM = 12, STROLLS_TO = 40;
    /** Ticks until it gives up on such a place, and how long it stands there. */
    private static final int GIVES_UP = 500, STANDS = 50, STANDS_MORE = 110;
    /** Ticks until it looks around for somebody closer, and how much closer they have to be. */
    private static final int LOOKS_AROUND = 40;
    private static final double CLOSER = 0.7;

    private final BloodNightMode mode;
    private final Giant giant;
    private final Footholds footholds;
    private final Random random = new Random();

    /** Whom it is after, or null. */
    private Player prey;
    private int looksAround;
    /** Where it walks to, or null, for how long it has been on its way, and for how long it still stands. */
    private Location stroll;
    private int walked, stands;
    private boolean roared;

    GiantMind(BloodNightMode mode, Giant giant, Footholds footholds) {
        this.mode = mode;
        this.giant = giant;
        this.footholds = footholds;
    }

    void tick() {
        switch (mode.phase()) {
            case STEALTH -> stroll();
            case SILENCE -> takeABreath();
            case CHASE -> hunt();
            case WARNING, OVER -> giant.stand(Pose.IDLE);
        }
    }

    /** It does not know where anybody is, so it walks around where they are and stops to listen. */
    private void stroll() {
        if (giant.isActing()) return;
        if (stands > 0) {
            if (--stands > 0) return;
            stroll = pick();
            walked = 0;
            giant.watch(null);
        }
        if (stroll == null || giant.isThere() || ++walked > GIVES_UP) {
            stands = STANDS + random.nextInt(STANDS_MORE);
            giant.stand(random.nextBoolean() ? Pose.WATCH : Pose.IDLE);
            return;
        }
        giant.go(Gait.WANDER, stroll.getBlockX(), stroll.getBlockY(), stroll.getBlockZ());
    }

    private Location pick() {
        List<Player> playing = mode.playing();
        Location middle = playing.isEmpty() ? giant.at() : playing.get(random.nextInt(playing.size())).getLocation();
        return footholds.find(giant.room(), middle, STROLLS_FROM, STROLLS_TO, List.of());
    }

    /** The song is over. It stands still, and begins to scream so that its scream is the first thing they hear of the chase. */
    private void takeABreath() {
        if (roared) return;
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
            stroll();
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
