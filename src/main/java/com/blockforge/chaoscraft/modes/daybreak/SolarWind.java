package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Hot wind from the side of the sun. It blows doors open and people away, unless somebody holds the door shut. */
final class SolarWind extends SunAttack {
    private static final int WIDE = 10, HIGH = 4;
    /** Nothing in front of something for so many blocks, and the wind gets to it. */
    private static final double SHELTER = 7;

    private final List<BlockPos> doors = new ArrayList<>();
    private int side;

    SolarWind(DaybreakMode mode) {
        super(mode, "solar_wind", "It blows doors open. Stand at the door and sneak to hold it shut. Iron doors hold by themselves.", 35);
        hurts(4, 9);
        config.defineOption("seconds", 10, 2, 100, "How long it blows (seconds)");
        config.defineOption("gust-ticks", 25, 5, 200, "Ticks between two gusts");
        config.defineOption("warning-ticks", 40, 0, 200, "Ticks it howls before the first gust");
        config.defineOption("push", 0.75, 0, 3, "How hard it pushes who is in the open");
        config.defineOption("heat", 14, 0, 100, "Heat for who is in the open, each gust (full at 100)");
        config.defineOption("hold-reach", 2, 1, 6, "How near to a door somebody has to be to hold it (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SolarWind(mode);
    }

    @Override
    boolean possible(Player target) {
        findSide();
        if (open(middle(target))) return true;
        find(target);
        return !doors.isEmpty();
    }

    private void findSide() {
        double x = way().getX();
        side = Math.abs(x) < 0.12 ? ThreadLocalRandom.current().nextBoolean() ? 1 : -1 : (int) Math.signum(x);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        findSide();
        find(target);
        play(target.getLocation(), Sound.ENTITY_BREEZE_INHALE, 2, 0.5);
        play(target.getLocation(), Sound.ITEM_ELYTRA_FLYING, 0.5, 0.6);
    }

    /** Can the wind get there? It blows a little downwards. */
    private boolean open(Location at) {
        return block(at, new Vector(side, 0.12, 0), SHELTER) == null;
    }

    /** The shut doors around that it can blow open. */
    private void find(Player target) {
        doors.clear();
        Location at = target.getLocation();
        for (int x = -WIDE; x <= WIDE; x++) {
            for (int z = -WIDE; z <= WIDE; z++) {
                for (int y = -HIGH; y <= HIGH; y++) {
                    int bx = at.getBlockX() + x, by = at.getBlockY() + y, bz = at.getBlockZ() + z;
                    BlockState state = mode.land().state(bx, by, bz);
                    if (state == null || !state.hasProperty(BlockStateProperties.OPEN) || !swings(state)) continue;
                    // A door is found by its lower half
                    if (state.getBlock() instanceof DoorBlock && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) continue;
                    if (open(new Location(world(), bx + 0.5 + side * 0.9, by + 0.6, bz + 0.5))) doors.add(new BlockPos(bx, by, bz));
                }
            }
        }
    }

    private static boolean swings(BlockState state) {
        return !state.is(Blocks.IRON_DOOR) && !state.is(Blocks.IRON_TRAPDOOR) && !state.is(Blocks.BARREL);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        blow(ticks);
        int from = warning(get("warning-ticks"));
        if (ticks < from) return;
        int since = ticks - from;
        if (since > get("seconds") * 20) {
            finish();
            return;
        }
        if (since % Math.max(5, whole("gust-ticks")) == 0) gust(target);
    }

    /** Sparks and dust that fly by. */
    private void blow(int ticks) {
        if (ticks % 2 != 0) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Player player : players()) {
            Location at = player.getEyeLocation();
            for (int i = 0; i < 5; i++) {
                Location from = at.clone().add(side * random.nextDouble(3, 11), random.nextDouble(-1.5, 3), random.nextDouble(-6, 6));
                // A count of 0 makes the three numbers the way it flies
                player.spawnParticle(i == 0 ? Particle.FLAME : Particle.WHITE_SMOKE, from, 0, -side * 0.9, -0.05, 0, 1);
            }
        }
    }

    private void gust(Player target) {
        find(target);
        play(target.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 1.6, 0.6);
        for (BlockPos door : doors) {
            BlockState state = mode.land().state(door.getX(), door.getY(), door.getZ());
            if (state == null || !state.hasProperty(BlockStateProperties.OPEN) || state.getValue(BlockStateProperties.OPEN)) continue;
            Location at = new Location(world(), door.getX() + 0.5, door.getY() + 0.5, door.getZ() + 0.5);
            if (isHeld(at)) {
                play(at, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 0.9, 0.7);
                world().spawnParticle(Particle.CRIT, at, 8, 0.3, 0.5, 0.3, 0.1);
                continue;
            }
            mode.land().swing(door, state.setValue(BlockStateProperties.OPEN, true));
            if (state.getBlock() instanceof DoorBlock) {
                BlockState upper = mode.land().state(door.getX(), door.getY() + 1, door.getZ());
                if (upper != null && upper.getBlock() == state.getBlock()) {
                    mode.land().swing(door.above(), upper.setValue(BlockStateProperties.OPEN, true));
                }
            }
            play(at, Sound.BLOCK_WOODEN_DOOR_OPEN, 1.2, 0.7);
            play(at, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1, 0.8);
        }
        for (Player player : players()) {
            if (player.getLocation().distance(target.getLocation()) > 40 || !open(middle(player))) continue;
            hurt(player, "was blown away by the sun");
            heat(player, get("heat"));
            player.setVelocity(player.getVelocity().add(new Vector(-side * get("push"), 0.25, 0)));
        }
    }

    private boolean isHeld(Location door) {
        double reach = get("hold-reach");
        return players().stream().anyMatch(player -> player.isSneaking() && middle(player).distance(door) <= reach);
    }
}
