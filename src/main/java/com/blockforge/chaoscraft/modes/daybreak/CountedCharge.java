package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

/** A charge with a number on it: so many hits put it out. One too many, or too few in time, and it goes off. */
final class CountedCharge extends FireAttack {
    /** Ticks without another hit until it believes that this was all. */
    private static final int SURE = 26;

    private Shot charge;
    private Interaction handle;
    private TextDisplay sign;
    private Location seat;
    private int number, hits, landed = -1, last;

    CountedCharge(DaybreakMode mode) {
        super(mode, "counted_charge", "Hit the charge exactly as often as the number on it says. One hit too many and it goes off at once.", 50);
        blasts(32, 58, 7, 75);
        config.defineOption("least", 3, 1, 40, "The smallest number on it");
        config.defineOption("most", 8, 1, 40, "The biggest number on it");
        config.defineOption("fuse-seconds", 11, 2, 60, "Until it goes off by itself (seconds)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new CountedCharge(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        Location to = target == null ? null : around(target, 4, 8);
        if (to == null) {
            finish();
            return;
        }
        int least = Math.min(whole("least"), whole("most")), most = Math.max(whole("least"), whole("most"));
        number = least + (int) random(0, most - least + 1);
        seat = to.clone().add(0, 0.9, 0);
        charge = shot(Kind.MAGMA, 1.8, sky(to, 44));
        charge.aim(to.clone().subtract(0, 0.6, 0), 24);
        play(to, Sound.ENTITY_BLAZE_SHOOT, 2, 0.6);
    }

    @Override
    protected void run(int ticks) {
        if (target() == null || charge == null) return;
        if (landed < 0) {
            if (step(charge) == null) return;
            landed = ticks;
            charge.age = 4;
            move(charge, seat);
            burst(seat, 1.6);
            handle = handle(seat.clone().subtract(0, 0.9, 0), 2.1, 2.1);
            sign = sign(seat.clone().add(0, 1.6, 0), String.valueOf(number));
            return;
        }
        int fuse = Math.max(40, warning(get("fuse-seconds") * 20)), left = fuse - (ticks - landed);
        world().spawnParticle(Particle.FLAME, seat, 2, 0.8, 0.8, 0.8, 0.01);
        if (ticks % 8 == 0) ring(seat.clone().subtract(0, 0.8, 0), get("blast"), left < 60 ? FIRE : GOLD, 1.2f);
        if (left % (left > 80 ? 20 : 8) == 0) play(seat, Sound.BLOCK_NOTE_BLOCK_HAT, 1.6, left < 80 ? 1.8 : 1);
        if (hits == number && ticks - last > SURE) {
            play(seat, Sound.BLOCK_FIRE_EXTINGUISH, 1.6, 0.8);
            world().spawnParticle(Particle.CLOUD, seat, 30, 0.6, 0.6, 0.6, 0.05);
            gone();
        } else if (hits > number || left <= 0) {
            blast(seat, hits > number ? "cannot count" : "did not hit it often enough");
            glow(seat, get("blast") * 0.7, 0.4);
            gone();
        }
    }

    private void gone() {
        drop(handle);
        drop(sign);
        over();
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (handle == null || !entity.equals(handle)) return false;
        hits++;
        last = getTicksAlive();
        // Every hit sounds a little higher, so it can be counted by ear
        play(seat, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 1.6, 0.6 + 0.12 * hits);
        play(seat, Sound.BLOCK_BASALT_BREAK, 1.2, 0.8);
        world().spawnParticle(Particle.LAVA, seat, 5, 0.6, 0.6, 0.6, 0);
        return true;
    }
}
