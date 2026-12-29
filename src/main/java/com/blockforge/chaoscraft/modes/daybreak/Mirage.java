package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.daybreak.ShadeClouds.Cloud;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The heat plays tricks: a crate without smoke, or a cloud without a shadow. Neither of them is there. */
final class Mirage extends SunAttack {
    private Cloud cloud;
    private boolean crate;

    Mirage(DaybreakMode mode) {
        super(mode, "mirage", "A real crate has a trail of smoke, and a real cloud a shadow with ash coming down in it.", 70);
        hurts(4, 9);
        config.defineOption("seconds", 28, 5, 110, "How long it can be seen (seconds)");
        config.defineOption("heat", 35, 0, 100, "Heat for who touches the crate (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new Mirage(mode);
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        crate = mode.crates().drop(target.getLocation(), this::fooled);
        cloud = mode.clouds().form(target.getLocation(), 14, false, whole("seconds") * 20);
    }

    private void fooled(Player player) {
        crate = false;
        hurt(player, "reached for something that was not there");
        heat(player, get("heat"));
        world().spawnParticle(Particle.FLAME, middle(player), 24, 0.4, 0.6, 0.4, 0.04);
        play(player.getLocation(), Sound.ENTITY_ILLUSIONER_AMBIENT, 1, 0.7);
    }

    @Override
    protected void onTick(int ticks) {
        if (ticks >= get("seconds") * 20) finish();
    }

    @Override
    protected void onCleanup() {
        if (cloud != null && mode.clouds() != null) mode.clouds().dissolve(cloud);
        if (crate && mode.crates() != null) mode.crates().fade();
    }
}
