package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** The sun softens the ground until a volcano grows out of it. It throws magma until somebody puts a block in its mouth. */
final class SunVolcano extends FireAttack {
    private static final int GROWS_EVERY = 7;

    private Location foot, mouth;
    private int grown, high, erupts;

    SunVolcano(DaybreakMode mode) {
        super(mode, "sun_volcano", "A volcano grows out of the ground and throws magma at you. Climb it and put a block in its mouth.", 70);
        blasts(17, 30, 2.8, 26);
        config.defineOption("height", 6, 2, 16, "How high it grows (blocks)");
        config.defineOption("seconds", 22, 3, 100, "How long it throws magma (seconds)");
        config.defineOption("gap-ticks", 18, 2, 200, "Ticks between two lumps");
        config.defineOption("distance", 14, 6, 32, "How far from you it grows (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunVolcano(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        foot = target == null ? null : around(target, get("distance"), get("distance") + 4);
        if (foot == null) {
            finish();
            return;
        }
        high = whole("height");
        play(foot, Sound.ENTITY_WARDEN_EMERGE, 2.5, 0.6);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || foot == null) return;
        if (grown <= high) {
            if (ticks % 2 == 0) line(foot, foot.clone().add(way().multiply(24)), GOLD, 1.6f, 1.5);
            if (ticks % GROWS_EVERY == 0) layer(grown++);
            return;
        }
        if (mouth == null) {
            mouth = foot.clone().add(0, high + 0.6, 0);
            mouth.setX(foot.getBlockX() + 0.5);
            mouth.setZ(foot.getBlockZ() + 0.5);
        }
        world().spawnParticle(Particle.LARGE_SMOKE, mouth, 2, 0.2, 0.4, 0.2, 0.03);
        if (ticks % 5 == 0) world().spawnParticle(Particle.LAVA, mouth, 2, 0.2, 0.1, 0.2, 0);
        // Its throat is open to one block above the rim
        boolean shut = mode.land().at(mouth.getBlockX(), mouth.getBlockY(), mouth.getBlockZ()) != null
                || mode.land().at(mouth.getBlockX(), mouth.getBlockY() + 1, mouth.getBlockZ()) != null;
        if (shut && erupts > 0) {
            play(mouth, Sound.BLOCK_FIRE_EXTINGUISH, 2, 0.5);
            play(mouth, Sound.ENTITY_IRON_GOLEM_DAMAGE, 1.6, 0.5);
            world().spawnParticle(Particle.CLOUD, mouth, 30, 0.8, 0.4, 0.8, 0.06);
            over();
            return;
        }
        if (erupts++ < get("seconds") * 20) {
            if (erupts % Math.max(2, whole("gap-ticks")) == 0) erupt(target);
        } else if (shots.isEmpty()) {
            over();
        }
        fly((shot, hit) -> {
            blast(hit.at(), "was hit by a volcano");
            glow(hit.at(), 1.5, 0.4);
        });
    }

    private void erupt(Player target) {
        Location to = Math.random() < 0.4 ? ground(target.getLocation().getX(), target.getLocation().getZ()) : around(target, 1, 8);
        if (to == null) return;
        Shot lump = shot(Kind.MAGMA, 1, mouth.clone().add(0, 1.2, 0));
        lump.lob(to.clone().subtract(0, 0.6, 0), 38, 0.045);
        lump.mark = to;
        play(mouth, Sound.ENTITY_GENERIC_EXPLODE, 1.6, 1.4);
        world().spawnParticle(Particle.FLAME, mouth, 20, 0.2, 0.5, 0.2, 0.12);
    }

    /** One ring of rock, narrower the higher it is. What is there already stays. */
    private void layer(int up) {
        double wide = (high - up) * 0.9 + 1.3;
        int out = (int) Math.ceil(wide), x0 = foot.getBlockX(), y = foot.getBlockY() + up, z0 = foot.getBlockZ();
        Location throat = new Location(world(), x0 + 0.5, y + 0.5, z0 + 0.5);
        List<BlockPos> rock = new ArrayList<>();
        for (int x = -out; x <= out; x++) {
            for (int z = -out; z <= out; z++) {
                double far = Math.hypot(x, z);
                if (far > wide || x == 0 && z == 0 && up > 0) continue;
                BlockPos at = new BlockPos(x0 + x, y, z0 + z);
                BlockState there = mode.land().state(at.getX(), at.getY(), at.getZ());
                if (there == null || !there.isAir() && mode.land().at(at.getX(), at.getY(), at.getZ()) != null) continue;
                // It does not grow on behind a wall
                if (far == 0 || reaches(throat, new Location(world(), at.getX() + 0.5, y + 0.5, at.getZ() + 0.5))) rock.add(at);
            }
        }
        for (BlockPos at : rock) {
            double kind = Math.random();
            mode.land().set(at, (kind < 0.25 ? Blocks.MAGMA_BLOCK : kind < 0.6 ? Blocks.BLACKSTONE : Blocks.SMOOTH_BASALT).defaultBlockState(), Land.Tell.BLOCK);
        }
        play(foot.clone().add(0, up, 0), Sound.BLOCK_BASALT_PLACE, 2, 0.5);
        world().spawnParticle(Particle.LARGE_SMOKE, foot.clone().add(0, up + 1, 0), 8, wide / 2, 0.2, wide / 2, 0.02);
    }
}
