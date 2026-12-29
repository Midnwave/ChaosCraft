package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/** Lumps of magma fall all around, each on a mark that is there before it. */
final class MagmaRain extends FireAttack {
    private int thrown;

    MagmaRain(DaybreakMode mode) {
        super(mode, "magma_rain", "Magma falls on every ring on the ground. Keep between the rings, or get under something thick.", 35);
        blasts(14, 25, 3, 26);
        config.defineOption("lumps", 14, 1, 100, "How many lumps");
        config.defineOption("gap-ticks", 7, 1, 100, "Ticks between two lumps");
        config.defineOption("fall-ticks", 34, 8, 200, "Ticks one is in the air, with its ring on the ground");
        config.defineOption("spread", 12, 1, 40, "They fall this far around players (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new MagmaRain(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        play(center, Sound.ENTITY_GHAST_WARN, 1.5, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        if (thrown < whole("lumps") && ticks % Math.max(1, whole("gap-ticks")) == 0) {
            List<Player> near = near(target);
            Player one = near.isEmpty() ? target : near.get((int) (Math.random() * near.size()));
            // Every third is meant for somebody
            Location to = thrown++ % 3 == 0 ? ground(one.getLocation().getX(), one.getLocation().getZ()) : around(one, 2, get("spread"));
            if (to != null) {
                falling(Kind.MAGMA, 1.1, to, warning(get("fall-ticks")));
                play(to, Sound.ENTITY_BLAZE_SHOOT, 0.8, 0.5);
            }
        }
        fly((shot, hit) -> {
            blast(hit.at(), "was buried under falling magma");
            glow(hit.at(), 1.6, 0.4);
        });
        if (thrown >= whole("lumps") && shots.isEmpty()) over();
    }
}
