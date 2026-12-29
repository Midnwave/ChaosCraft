package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Big fire charges, slow enough to be hit back. When the sun has got all of them back it needs a rest. */
final class ReturnFire extends FireAttack {
    private Shot charge;
    private Interaction handle;
    private int thrown, returned, back = -1, next = 1;

    ReturnFire(DaybreakMode mode) {
        super(mode, "return_fire", "A big fire charge flies straight at you. Hit it to send it back; when all go back the sun has to rest.", 50);
        blasts(22, 40, 4, 40);
        config.defineOption("charges", 3, 1, 12, "How many, one after the other");
        config.defineOption("speed", 0.55, 0.1, 3, "How fast the first flies (blocks a tick)");
        config.defineOption("faster", 0.25, 0, 2, "Each one is this much faster than the one before (0.25 = 25%)");
        config.defineOption("rest-seconds", 12, 0, 120, "No new attack comes for this long when all were sent back (seconds)");
        config.defineOption("size", 2.2, 0.5, 6, "How big they are (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new ReturnFire(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        play(center, Sound.ENTITY_GHAST_WARN, 2, 0.6);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        if (charge == null) {
            if (ticks < next) return;
            if (thrown >= whole("charges")) {
                if (returned == thrown) calm(target);
                over();
                return;
            }
            thrown++;
            back = -1;
            charge = shot(Kind.CHARGE, get("size"), sky(middle(target), 40));
            handle = handle(charge.at, get("size") + 1, get("size") + 1);
            play(target.getLocation(), Sound.ENTITY_GHAST_SHOOT, 2, 0.6);
        }
        if (back >= 0) {
            goBack(ticks);
            return;
        }
        Vector to = middle(target).toVector().subtract(charge.at.toVector());
        double speed = speed(get("speed")) * (1 + get("faster") * (thrown - 1));
        charge.way = to.lengthSquared() < 0.01 ? new Vector(0, -speed, 0) : to.normalize().multiply(speed);
        // However slow it is, it gets there
        charge.age = ticks % 100;
        Hit hit = step(charge);
        if (hit == null) {
            handle.teleport(charge.at.clone().subtract(0, charge.size / 2 + 0.5, 0));
            if (ticks % 10 == 0) play(charge.at, Sound.ENTITY_BLAZE_BURN, 1.2, 0.8);
            return;
        }
        blast(hit.at(), "did not hit it back");
        gone(ticks);
    }

    private void goBack(int ticks) {
        charge.age = 1;
        move(charge, charge.at.clone().add(way().multiply(2.2)));
        if (back++ < 26 && charge.at.isChunkLoaded()) return;
        world().spawnParticle(Particle.FLASH, charge.at, 2, 0, 0, 0, 0, Color.fromRGB(0xFFE2C0));
        burst(charge.at, 4);
        returned++;
        gone(ticks);
    }

    private void gone(int ticks) {
        charge.remove();
        shots.remove(charge);
        charge = null;
        drop(handle);
        next = ticks + 14;
    }

    /** That hurt. */
    private void calm(Player target) {
        mode.director().rest(whole("rest-seconds") * 20);
        play(target.getLocation(), Sound.ENTITY_BLAZE_DEATH, 2, 0.5);
        world().spawnParticle(Particle.FIREWORK, target.getEyeLocation().add(way().multiply(24)), 60, 3, 3, 3, 0.2, null, true);
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (charge == null || back >= 0 || !entity.equals(handle)) return false;
        back = 0;
        play(charge.at, Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.6, 0.7);
        play(charge.at, Sound.ENTITY_GHAST_SHOOT, 1.4, 1.2);
        return true;
    }
}
