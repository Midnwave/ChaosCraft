package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.Deque;

/** Fire charges that are aimed at where you are going to be. Going on as before is what gets you hit. */
final class LeadingShot extends FireAttack {
    private static final int REMEMBERS = 10;

    private final Deque<Location> trail = new ArrayDeque<>();
    private int fired;

    LeadingShot(DaybreakMode mode) {
        super(mode, "leading_shot", "It shoots at where you are going, not where you are. Turn around every time it whistles.", 35);
        blasts(18, 32, 3, 28);
        config.defineOption("shots", 7, 1, 40, "How many shots");
        config.defineOption("gap-ticks", 26, 5, 200, "Ticks between two shots");
        config.defineOption("flight-ticks", 17, 4, 100, "Ticks a shot is on its way");
        config.defineOption("ahead", 1, 0, 3, "How well it guesses (1 = exactly where you would be, 0 = where you are)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new LeadingShot(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        play(center, Sound.BLOCK_BEACON_POWER_SELECT, 1.4, 1.6);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        trail.addLast(target.getLocation());
        if (trail.size() > REMEMBERS) trail.removeFirst();
        if (fired < whole("shots") && ticks >= warning(20) && ticks % Math.max(5, whole("gap-ticks")) == 0) {
            fired++;
            int flight = Math.max(4, warning(get("flight-ticks")));
            Vector going = trail.getLast().toVector().subtract(trail.getFirst().toVector()).setY(0).multiply(1.0 / Math.max(1, trail.size() - 1));
            Location to = target.getLocation().add(going.multiply(flight * get("ahead")));
            Location top = ground(to.getX(), to.getZ());
            if (top != null) {
                Shot shot = falling(Kind.CHARGE, 1.8, top, flight);
                play(top, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.8, 0.5);
                shot.age = 3;
            }
        }
        fly((shot, hit) -> blast(hit.at(), "was right where the sun thought they would be"));
        if (fired >= whole("shots") && shots.isEmpty()) over();
    }
}
