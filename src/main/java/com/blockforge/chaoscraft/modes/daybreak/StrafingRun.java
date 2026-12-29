package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Fire charges walk over the land in a straight line and dig a trench along it. */
final class StrafingRun extends FireAttack {
    private static final int FLIGHT = 11;

    private Location from;
    private Vector along;
    private int run, began = 1;

    StrafingRun(DaybreakMode mode) {
        super(mode, "strafing_run", "Fire charges come down along a line and dig a trench. Step out sideways, do not run along it.", 35);
        blasts(12, 22, 2.2, 20);
        config.defineOption("runs", 3, 1, 12, "How many lines, each from another side");
        config.defineOption("charges", 13, 2, 60, "Fire charges in one line");
        config.defineOption("gap-ticks", 2, 1, 20, "Ticks between two of them");
        config.defineOption("length", 32, 6, 80, "How long a line is (blocks)");
        config.defineOption("warning-ticks", 26, 0, 200, "Ticks the line is shown before the first");
    }

    @Override
    public AbstractAttack newInstance() {
        return new StrafingRun(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        // Each line begins with its own sound
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        int since = ticks - began, from = warning(get("warning-ticks")), gap = Math.max(1, whole("gap-ticks")), charges = whole("charges");
        if (since == 0) begin(target);
        if (since < from && since % 5 == 0) {
            for (int i = 0; i < charges; i += 2) if (at(i) != null) ring(at(i), 0.7, FIRE, 1.2f);
        }
        int next = (since - from) / gap;
        if (since >= from && (since - from) % gap == 0 && next < charges && at(next) != null) {
            Location to = at(next);
            Shot shot = shot(Kind.CHARGE, 1.3, sky(to, 26));
            shot.aim(to.clone().subtract(0, 0.6, 0), FLIGHT);
            play(to, Sound.ITEM_FIRECHARGE_USE, 0.8, 0.6 + 0.04 * next);
        }
        fly((shot, hit) -> blast(hit.at(), "was in the line of fire"));
        if (next < charges + 14 || !shots.isEmpty()) return;
        began = ticks + 1;
        if (++run >= whole("runs")) over();
    }

    private void begin(Player target) {
        double angle = random(0, 2 * Math.PI), length = get("length");
        along = new Vector(Math.cos(angle), 0, Math.sin(angle)).multiply(length / (whole("charges") - 1));
        from = target.getLocation().subtract(Math.cos(angle) * length / 2, 0, Math.sin(angle) * length / 2);
        play(target.getLocation(), Sound.ENTITY_BLAZE_AMBIENT, 1.4, 0.5);
    }

    private Location at(int number) {
        return ground(from.getX() + along.getX() * number, from.getZ() + along.getZ() * number);
    }
}
