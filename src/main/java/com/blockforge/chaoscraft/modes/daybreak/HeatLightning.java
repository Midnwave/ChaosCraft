package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.concurrent.ThreadLocalRandom;

/** Lightning out of a clear sky. It always strikes the highest thing around, so give it something else than your roof. */
final class HeatLightning extends SunAttack {
    private static final double SKY = 32;

    private Location strikes;
    private int bolts;

    HeatLightning(DaybreakMode mode) {
        super(mode, "heat_lightning", "It strikes the highest thing near you. Put up a pole some way off that is higher than your roof.", 45);
        hurts(14, 30);
        config.defineOption("bolts", 3, 1, 20, "How many bolts");
        config.defineOption("gap-ticks", 80, 20, 400, "Ticks from one bolt to the next");
        config.defineOption("reach", 14, 3, 24, "How far around it looks for the highest thing (blocks)");
        config.defineOption("width", 3, 0.5, 10, "Who is this near to where it strikes is hit (blocks)");
        config.defineOption("block-heat", 0.55, 0, 1, "How much of the life of the blocks it strikes one bolt burns away (1 = all of it)");
        config.defineOption("heat", 30, 0, 100, "Heat for who is hit (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new HeatLightning(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target != null) play(target.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5, 0.5);
    }

    /** The top of the highest thing around someone, which can also be a player; the nearest one when several are as high. */
    private Location highest(Player target) {
        Location at = target.getLocation();
        int reach = whole("reach"), best = Integer.MIN_VALUE;
        double least = Double.MAX_VALUE;
        Location found = at;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double far = dx * dx + dz * dz;
                if (far > reach * reach) continue;
                int x = at.getBlockX() + dx, z = at.getBlockZ() + dz, top = mode.land().top(x, z);
                if (top < best || top == best && far >= least) continue;
                best = top;
                least = far;
                found = new Location(world(), x + 0.5, top + 1, z + 0.5);
            }
        }
        for (Player player : near(target)) {
            Location feet = player.getLocation();
            if (feet.getY() >= found.getY() - 0.1 && Math.hypot(feet.getX() - at.getX(), feet.getZ() - at.getZ()) <= reach) {
                found = feet.add(0, player.getHeight(), 0);
            }
        }
        return found;
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        int gap = Math.max(15, warning(get("gap-ticks"))), into = ticks % gap;
        // Until just before it strikes it still looks for something higher
        if (strikes == null || into % 5 == 0 && into < gap - 6) strikes = highest(target);
        if (into % 4 == 0) {
            double share = (double) into / gap;
            world().spawnParticle(Particle.ELECTRIC_SPARK, strikes, 3 + (int) (9 * share), 0.2, 0.3 + share, 0.2, 0.05);
            if (into % 8 == 0) {
                ring(strikes, get("width"), GOLD, 0.9f);
                play(strikes, Sound.BLOCK_TRIAL_SPAWNER_AMBIENT, 1.2, 0.8 + share);
            }
        }
        if (ticks == 0 || into != 0) return;
        strike(target);
        if (++bolts >= whole("bolts")) finish();
    }

    private void strike(Player target) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        // A bolt from the sky in crooked pieces
        double overX = random.nextDouble(-5, 5), overZ = random.nextDouble(-5, 5);
        Location from = strikes.clone().add(overX, SKY, overZ);
        for (int piece = 1; piece <= 7; piece++) {
            double left = 1 - piece / 7.0, loose = 1.8 * left + 0.01;
            Location to = strikes.clone().add(overX * left + random.nextDouble(-loose, loose), SKY * left,
                    overZ * left + random.nextDouble(-loose, loose));
            line(from, to, WHITE, 2.2f, 0.4);
            from = to;
        }
        world().spawnParticle(Particle.FLASH, strikes, 1, 0, 0, 0, 0, WHITE);
        world().spawnParticle(Particle.LAVA, strikes, 14, 0.3, 0.2, 0.3, 0);
        play(strikes, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.6, 0.9);
        play(strikes, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.2, 1.2);

        double share = get("block-heat");
        int x = strikes.getBlockX(), y = (int) Math.floor(strikes.getY() - 0.5), z = strikes.getBlockZ();
        if (share > 0) {
            for (int down = 0; down < 3; down++) mode.heat().map().heat(x, y - down, z, share);
            for (int[] side : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) mode.heat().map().heat(x + side[0], y, z + side[1], share * 0.6);
        }
        for (Player player : near(target)) {
            Location body = middle(player);
            if (Math.hypot(body.getX() - strikes.getX(), body.getZ() - strikes.getZ()) > get("width")
                    || Math.abs(body.getY() - strikes.getY()) > 6 || !clear(strikes.clone().add(0, 0.2, 0), body)) continue;
            hurt(player, "was the highest thing around");
            heat(player, get("heat"));
        }
    }
}
