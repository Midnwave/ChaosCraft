package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Fire charges that bury themselves around you and wait. A hit on the glowing block digs one out. */
final class BuriedCharges extends FireAttack {
    private record Buried(BlockPos at, int since) {
        Location top(org.bukkit.World world) {
            return new Location(world, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5);
        }
    }

    private final List<Buried> buried = new ArrayList<>();
    private int thrown;

    BuriedCharges(DaybreakMode mode) {
        super(mode, "buried_charges", "Fire charges dig themselves in and go off one after the other. Hit the glowing blocks to put them out.", 45);
        blasts(20, 36, 4.2, 42);
        config.defineOption("charges", 7, 1, 40, "How many charges");
        config.defineOption("spread", 9, 2, 30, "They come down this near to you (blocks)");
        config.defineOption("fuse-seconds", 10, 1, 60, "Until one goes off (seconds)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new BuriedCharges(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        play(center, Sound.ITEM_FIRECHARGE_USE, 2, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        if (thrown < whole("charges") && ticks % 9 == 0) {
            thrown++;
            Location to = around(target, 2, get("spread"));
            if (to != null) falling(Kind.CHARGE, 1.2, to, 20);
        }
        fly((shot, hit) -> bury(hit, ticks));
        int fuse = Math.max(20, warning(get("fuse-seconds") * 20));
        for (Iterator<Buried> all = buried.iterator(); all.hasNext(); ) {
            Buried one = all.next();
            Location top = one.top(world());
            var there = mode.land().state(one.at.getX(), one.at.getY(), one.at.getZ());
            if (there == null || !there.is(Blocks.MAGMA_BLOCK)) {
                // Somebody has dug it out
                out(top);
                all.remove();
                continue;
            }
            int left = fuse - (ticks - one.since);
            if (left <= 0) {
                all.remove();
                blast(top, "stepped on a buried fire charge");
                glow(top, 2.5, 0.35);
                continue;
            }
            if (ticks % 3 == 0) world().spawnParticle(Particle.FLAME, top, 2, 0.25, 0.1, 0.25, 0.02);
            if (ticks % 8 == 0) ring(top, get("blast"), left < 40 ? FIRE : GOLD, 1);
            // It ticks faster and faster
            if (left % (left > 100 ? 20 : left > 40 ? 10 : 4) == 0) play(top, Sound.BLOCK_NOTE_BLOCK_HAT, 1.4, left < 40 ? 1.8 : 1.2);
        }
        if (thrown >= whole("charges") && shots.isEmpty() && buried.isEmpty()) over();
    }

    private void bury(Hit hit, int ticks) {
        var block = hit.block();
        BlockPos at = block == null ? null : new BlockPos(block.getX(), block.getY(), block.getZ());
        if (at == null || !canCrack(at.getX(), at.getY(), at.getZ())
                || !mode.land().set(at, Blocks.MAGMA_BLOCK.defaultBlockState(), Land.Tell.BLOCK)) {
            blast(hit.at(), 0.6, "was hit by a fire charge");
            return;
        }
        play(hit.at(), Sound.BLOCK_GRAVEL_BREAK, 1.4, 0.6);
        buried.add(new Buried(at, ticks));
    }

    private void out(Location at) {
        play(at, Sound.BLOCK_FIRE_EXTINGUISH, 1.2, 1);
        world().spawnParticle(Particle.CLOUD, at, 12, 0.3, 0.2, 0.3, 0.03);
    }

    @Override
    boolean struck(Player player, int x, int y, int z) {
        for (Buried one : buried) {
            if (one.at.getX() != x || one.at.getY() != y || one.at.getZ() != z) continue;
            mode.land().set(one.at, Land.AIR, Land.Tell.BLOCK);
            return true;
        }
        return false;
    }
}
