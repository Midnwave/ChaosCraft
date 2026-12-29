package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** A ball of magma that hops after you and blows a hole wherever it comes down. Walls and fists turn it around. */
final class BouncingMagma extends FireAttack {
    private static final double FALLS = 0.06;

    private Shot ball;
    private Interaction handle;
    private int bounces, turned;
    private Vector away;

    BouncingMagma(DaybreakMode mode) {
        super(mode, "bouncing_magma", "It hops after you and digs a hole each time. Hit it, or put up a wall, and it goes the other way.", 45);
        blasts(14, 25, 2.6, 22);
        config.defineOption("bounces", 9, 1, 40, "How often it comes down");
        config.defineOption("hop", 8, 1, 24, "How far one hop goes at most (blocks)");
        config.defineOption("hop-ticks", 26, 8, 80, "How long one hop takes (ticks)");
        config.defineOption("size", 1.6, 0.5, 5, "How big it is (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new BouncingMagma(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        Location first = target == null ? null : around(target, 10, 14);
        if (first == null) {
            finish();
            return;
        }
        ball = shot(Kind.MAGMA, get("size"), sky(first, 40));
        ball.aim(first.clone().subtract(0, 0.6, 0), 26);
        ball.mark = first;
        handle = handle(ball.at, get("size") + 0.8, get("size") + 0.8);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || ball == null) return;
        Hit hit = step(ball);
        if (hit == null) {
            handle.teleport(ball.at.clone().subtract(0, ball.size / 2 + 0.4, 0));
            return;
        }
        // It ran into a wall, which cracks and throws it back
        if (hit.face() != null && hit.face().getModY() == 0) {
            Vector back = hit.face().getDirection();
            ball.way.subtract(back.clone().multiply(2 * ball.way.dot(back)));
            ball.age = 0;
            melt(hit.block().getX(), hit.block().getY(), hit.block().getZ(), get("power") / 2);
            play(hit.at(), Sound.BLOCK_ANVIL_LAND, 0.8, 0.6);
            // Stuck in a corner
            if (++turned > 40) over();
            return;
        }
        blast(hit.at(), "stood where the magma came down");
        if (++bounces >= whole("bounces")) {
            drop(handle);
            over();
            return;
        }
        hop(hit.at(), target);
    }

    private void hop(Location from, Player target) {
        Vector to = away != null ? away : target.getLocation().toVector().subtract(from.toVector()).setY(0);
        away = null;
        double far = Math.min(get("hop"), to.length());
        if (to.lengthSquared() < 0.01) to = new Vector(1, 0, 0);
        to.normalize().multiply(far);
        Location next = ground(from.getX() + to.getX(), from.getZ() + to.getZ());
        if (next == null) next = from.clone();
        move(ball, from.clone().add(0, 0.4, 0));
        ball.age = 1;
        ball.lob(next.clone().subtract(0, 0.6, 0), Math.max(8, get("hop-ticks")), FALLS);
        ball.mark = next;
        play(from, Sound.ENTITY_MAGMA_CUBE_JUMP, 1.6, 0.6);
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (handle == null || !entity.equals(handle)) return false;
        Vector from = ball.at.toVector().subtract(player.getLocation().toVector()).setY(0);
        if (from.lengthSquared() < 0.01) from = new Vector(1, 0, 0);
        away = from.normalize().multiply(get("hop") * 1.5);
        ball.way = away.clone().multiply(1 / Math.max(8, get("hop-ticks"))).setY(0.55);
        ball.falls = FALLS;
        ball.mark = null;
        play(ball.at, Sound.ENTITY_BLAZE_HURT, 1, 0.8);
        return true;
    }
}
