package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.joml.Quaternionf;

/** A bowl of fire that wants blocks. Fed in time it leaves everyone alone, and the sun with it for a while. */
final class BurntOffering extends FireAttack {
    private Location bowl;
    private TextDisplay sign;
    private int fed;

    BurntOffering(DaybreakMode mode) {
        super(mode, "burnt_offering", "A bowl of fire wants blocks. Throw as many into it as it says before it boils over, or get far away.", 60);
        blasts(38, 68, 9, 90);
        config.defineOption("blocks", 16, 1, 640, "How many blocks it wants");
        config.defineOption("seconds", 15, 3, 100, "Until it boils over (seconds)");
        config.defineOption("rest-seconds", 10, 0, 120, "No new attack comes for this long when it was fed (seconds)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new BurntOffering(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        bowl = target == null ? null : around(target, 5, 9);
        if (bowl == null) {
            finish();
            return;
        }
        for (int i = 0; i < 6; i++) {
            double angle = Math.PI * i / 3;
            show(bowl.clone().add(Math.cos(angle) * 1.1, 0.4, Math.sin(angle) * 1.1), Material.POLISHED_BLACKSTONE, cube(0.9, new Quaternionf().rotationY((float) -angle)), 0);
        }
        show(bowl.clone().add(0, 0.35, 0), Material.MAGMA_BLOCK, cube(1.5, new Quaternionf()), 0);
        sign = sign(bowl.clone().add(0, 2.6, 0), wants());
        burst(bowl, 2);
        play(bowl, Sound.BLOCK_BELL_RESONATE, 2, 0.5);
    }

    private String wants() {
        int left = Math.max(0, whole("blocks") - fed);
        return left + (left == 1 ? " block" : " blocks");
    }

    @Override
    protected void run(int ticks) {
        if (target() == null || bowl == null) return;
        int until = warning(get("seconds") * 20), left = until - ticks;
        eat();
        double near = Math.min(1, (double) ticks / Math.max(1, until));
        world().spawnParticle(Particle.FLAME, bowl.clone().add(0, 1.1, 0), 2 + (int) (8 * near), 0.5, 0.2 + near, 0.5, 0.02 + 0.04 * near);
        if (ticks % 20 == 0) play(bowl, Sound.BLOCK_LAVA_POP, 1.6, 0.6 + near);
        if (ticks % 8 == 0) ring(bowl, get("blast"), left < 80 ? FIRE : GOLD, 1.3f);
        if (fed >= whole("blocks")) {
            mode.director().rest(whole("rest-seconds") * 20);
            play(bowl, Sound.BLOCK_BEACON_DEACTIVATE, 2, 1.2);
            world().spawnParticle(Particle.CLOUD, bowl.clone().add(0, 1, 0), 40, 0.7, 0.5, 0.7, 0.05);
            drop(sign);
            over();
            return;
        }
        if (left > 0) return;
        blast(bowl.clone().add(0, 0.8, 0), "gave the sun nothing");
        glow(bowl, get("blast") * 0.8, 0.45);
        drop(sign);
        over();
    }

    private void eat() {
        int before = fed;
        for (Item item : world().getNearbyEntitiesByType(Item.class, bowl.clone().add(0, 0.8, 0), 2.1)) {
            if (fed >= whole("blocks")) break;
            var stack = item.getItemStack();
            if (!stack.getType().isBlock()) continue;
            int takes = Math.min(stack.getAmount(), whole("blocks") - fed);
            fed += takes;
            if (takes >= stack.getAmount()) item.remove();
            else item.setItemStack(stack.asQuantity(stack.getAmount() - takes));
        }
        if (fed == before) return;
        sign.text(words(wants()));
        play(bowl, Sound.ENTITY_GENERIC_BURN, 1.4, 0.8);
        world().spawnParticle(Particle.LAVA, bowl.clone().add(0, 1, 0), 10, 0.3, 0.1, 0.3, 0);
    }
}
