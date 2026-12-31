package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;

/** A scream that no window and no lamp stays whole in. The shards fly around, and all the lights go out for a moment. */
final class Howl extends GiantAttack {
    private static final String REACH = "reaches-blocks", WINDOW = "near-glass-blocks", SHARDS = "shards-fly-blocks", MOST = "breaks-at-most-blocks", DARK = "dark-for-seconds";
    private static final Set<Block> LAMPS = Set.of(Blocks.GLOWSTONE, Blocks.SEA_LANTERN, Blocks.REDSTONE_LAMP);

    private final Deque<BlockPos> glass = new ArrayDeque<>();
    private int act;
    private boolean howled;

    Howl(BloodNightMode mode) {
        super(mode, "howl", "Its scream breaks every window. Stay away from glass.", 600, 2, 35);
        config.defineOption(REACH, 24, 4, 64, "Breaks glass within (blocks)");
        config.defineOption(MOST, 300, 1, 5000, "But no more of it than (blocks)");
        config.defineOption(SHARDS, 3, 0, 16, "Hits whoever is so close to that (blocks)");
        config.defineOption(DARK, 6, 0, 60, "All lights are out for (seconds)");
        config.defineOption(WINDOW, 4, 1, 16, "Does it when there is glass so close to them (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new Howl(mode);
    }

    /** Is it something that breaks when it screams? Ice sounds the same, but it stays whole. */
    static boolean isGlass(BlockState state) {
        Block block = state.getBlock();
        return state.getSoundType() == SoundType.GLASS && (block instanceof TransparentBlock || block instanceof IronBarsBlock || LAMPS.contains(block));
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    @Override
    int looksAgain() {
        return 20;
    }

    @Override
    boolean fits(Aim aim, Player who) {
        if (aim.stance() != Stance.UPRIGHT || !aim.grounded() || aim.reaches() || aim.off() * giant().size() > get(REACH) || !mode.config().on(BloodSetting.BREAKS)) return false;
        Location at = who.getLocation();
        boolean[] any = new boolean[1];
        int window = (int) get(WINDOW);
        Nearby.look(mode.land().level, at.getBlockX(), at.getBlockY() + 1, at.getBlockZ(), window, window, Howl::isGlass, (x, y, z, state) -> {
            any[0] = true;
            return false;
        });
        return any[0];
    }

    @Override
    boolean holds() {
        return isActive() && giant().moment(act) >= 0;
    }

    @Override
    protected void onSpawn(Location center) {
        act = giant().act(Pose.ROAR, Text.BIG_SCREAM);
    }

    @Override
    protected void onTick(int age) {
        double now = giant().moment(act);
        if (!howled && now >= giant().when(Pose.ROAR, "scream")) howl();
        for (int i = 0; i < mode.config().whole(BloodSetting.MOST_BLOCKS) && !glass.isEmpty(); i++) {
            BlockPos at = glass.poll();
            giant().tear(at.getX(), at.getY(), at.getZ());
        }
        if (now < 0 && glass.isEmpty()) finish();
    }

    private void howl() {
        howled = true;
        Location middle = giant().place(0, Giant.EYES / 2, 0);
        int reach = (int) get(REACH);
        Nearby.look(mode.land().level, middle.getBlockX(), middle.getBlockY(), middle.getBlockZ(), reach, reach, Howl::isGlass, (x, y, z, state) -> {
            glass.add(new BlockPos(x, y, z));
            return glass.size() < get(MOST);
        });
        for (Player who : all()) {
            Location at = who.getLocation().add(0, 1, 0);
            if (glass.stream().anyMatch(one -> at.distance(new Location(at.getWorld(), one.getX() + 0.5, one.getY() + 0.5, one.getZ() + 0.5)) <= get(SHARDS))) hit(who, 1, "was cut to pieces by the scream of ???", null);
        }
        int dark = (int) Math.round(get(DARK) * 20);
        if (dark > 0) for (Player who : mode.players()) if (giant().distance(who.getLocation()) <= reach) mode.lights().goOut(who, dark);
    }
}
