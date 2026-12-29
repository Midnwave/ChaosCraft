package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

/** Two burning legs, as high as a tower, walk over you. Each step blows a hole; between them nothing happens. */
final class SunStrider extends FireAttack {
    private static final double HIGH = 24;

    private final Location[] feet = new Location[2];
    private final BlockDisplay[] legs = new BlockDisplay[4];
    private Location from, to;
    private int steps, into;

    SunStrider(DaybreakMode mode) {
        super(mode, "sun_strider", "Two burning legs walk over you, step by step. Stay right between them, or get well out of their way.", 60);
        blasts(22, 40, 3.2, 40);
        config.defineOption("steps", 12, 2, 60, "How many steps it takes");
        config.defineOption("step-ticks", 20, 6, 100, "How long one step takes (ticks)");
        config.defineOption("stride", 4.6, 1, 16, "How far each leg is from the middle (blocks); between them is safe when this is more than the blast");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunStrider(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        Location first = target == null ? null : around(target, 14, 18);
        if (first == null) {
            finish();
            return;
        }
        Vector side = side(first, target);
        for (int i = 0; i < 2; i++) {
            Location foot = ground(first.getX() + side.getX() * (i * 2 - 1), first.getZ() + side.getZ() * (i * 2 - 1));
            feet[i] = foot == null ? first.clone() : foot;
            legs[i] = show(feet[i], Material.MAGMA_BLOCK, rod(new Vector(0, 1, 0), 0, HIGH, 1.5), 2);
            legs[i + 2] = show(feet[i], Material.SHROOMLIGHT, rod(new Vector(0, 1, 0), 0, 1.4, 2.2), 2);
        }
        play(first, Sound.ENTITY_RAVAGER_ROAR, 2.5, 0.5);
    }

    /** From the middle to its left or right leg, when it walks towards someone. */
    private Vector side(Location middle, Player target) {
        Vector ahead = target.getLocation().toVector().subtract(middle.toVector()).setY(0);
        if (ahead.lengthSquared() < 0.01) ahead = new Vector(1, 0, 0);
        ahead.normalize();
        return new Vector(-ahead.getZ(), 0, ahead.getX()).multiply(get("stride"));
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || feet[1] == null) return;
        int leg = steps % 2, takes = Math.max(6, warning(get("step-ticks")));
        if (into == 0) step(target, leg);
        into++;
        double done = Math.min(1, (double) into / takes);
        Location now = from.clone().add(to.toVector().subtract(from.toVector()).multiply(done)).add(0, 5 * Math.sin(Math.PI * done), 0);
        legs[leg].teleport(now);
        legs[leg + 2].teleport(now);
        world().spawnParticle(Particle.FLAME, now, 3, 0.5, 0.3, 0.5, 0.02);
        if (into % 4 == 0) ring(to, get("blast"), FIRE, 1.5f);
        if (done < 1) return;
        feet[leg] = to;
        blast(to.clone().add(0, 0.4, 0), "was trodden on");
        glow(to, 1.8, 0.5);
        into = 0;
        if (++steps < whole("steps")) return;
        for (BlockDisplay part : List.of(legs)) drop(part);
        over();
    }

    /** The leg that is behind goes to its own side of where it wants to be. */
    private void step(Player target, int leg) {
        from = feet[leg];
        Location other = feet[1 - leg], middle = from.clone().add(other.toVector()).multiply(0.5);
        Vector side = side(middle, target), ahead = target.getLocation().toVector().subtract(middle.toVector()).setY(0);
        if (ahead.length() > 7) ahead.normalize().multiply(7);
        double x = middle.getX() + ahead.getX() + side.getX() * (leg * 2 - 1), z = middle.getZ() + ahead.getZ() + side.getZ() * (leg * 2 - 1);
        Location next = ground(x, z);
        to = next == null ? from.clone() : next;
        play(from, Sound.ENTITY_IRON_GOLEM_STEP, 2, 0.5);
    }
}
