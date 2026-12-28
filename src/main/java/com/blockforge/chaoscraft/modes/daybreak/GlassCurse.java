package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.daybreak.SunHeat.Shade;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** What stands between you and the sun turns to glass, and glass is gone in a moment. Put something else behind it. */
final class GlassCurse extends SunAttack {
    /** Ticks after it before the light is through. */
    private static final int THROUGH = 70;
    private static final double[][] RAYS = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};

    private final List<BlockPos> chosen = new ArrayList<>();
    private boolean turned;

    GlassCurse(DaybreakMode mode) {
        super(mode, "glass_curse", "It turns the blocks between you and the sun to glass. Put other blocks behind the ones that glitter. Tinted glass stays what it is.", 50);
        hurts(8, 18);
        config.defineOption("blocks", 6, 1, 40, "How many blocks turn to glass");
        config.defineOption("depth", 1, 1, 6, "So many layers deep");
        config.defineOption("warning-ticks", 70, 0, 300, "Ticks they glitter before");
        config.defineOption("heat", 25, 0, 100, "Heat for who is in the light afterwards (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new GlassCurse(mode);
    }

    /** The outermost blocks between someone and the sun, the middle ones first. */
    private Set<BlockPos> find(Player target) {
        Set<BlockPos> found = new LinkedHashSet<>();
        Location at = middle(target);
        Vector way = way();
        int most = whole("blocks"), depth = whole("depth");
        for (double[] ray : RAYS) {
            Location from = at.clone().add(ray[0], 0, ray[1]);
            Shade shade = mode.heat().shade(from.getX(), from.getY(), from.getZ(), way);
            if (shade == null) continue;
            BlockPos before = null;
            int layers = 0;
            for (double far = shade.far() - 0.05; far > 0.3 && layers < depth && found.size() < most; far -= 0.2) {
                Location spot = from.clone().add(way.clone().multiply(far));
                BlockPos pos = new BlockPos(spot.getBlockX(), spot.getBlockY(), spot.getBlockZ());
                if (pos.equals(before)) continue;
                before = pos;
                if (!canTurn(pos)) continue;
                found.add(pos);
                layers++;
            }
        }
        return found;
    }

    private boolean canTurn(BlockPos pos) {
        if (!canCrack(pos.getX(), pos.getY(), pos.getZ()) || mode.land().at(pos.getX(), pos.getY(), pos.getZ()).glass()) return false;
        BlockState state = mode.land().state(pos.getX(), pos.getY(), pos.getZ());
        // Half a door of glass would be strange, and tinted glass is what it is: that is what it is good for
        return !state.is(Blocks.TINTED_GLASS) && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && !state.hasProperty(BlockStateProperties.BED_PART);
    }

    @Override
    boolean possible(Player target) {
        return !find(target).isEmpty();
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        chosen.addAll(find(target));
        play(target.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 1.6, 0.6);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        int from = warning(get("warning-ticks"));
        if (!turned && ticks % 4 == 0) {
            for (BlockPos pos : chosen) {
                world().spawnParticle(Particle.WAX_OFF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.45, 0.45, 0.45, 0);
            }
            if (ticks % 12 == 0) play(middle(target), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 0.7 + 0.9 * ticks / Math.max(1, from));
        }
        if (!turned && ticks >= from) turn();
        if (ticks < from + THROUGH) return;
        Vector way = way();
        for (Player player : near(target)) {
            Location at = middle(player);
            if (mode.heat().light(at.getX(), at.getY(), at.getZ(), way, 0.6) <= 0) continue;
            hurt(player, "sat behind a wall of glass");
            heat(player, get("heat"));
        }
        finish();
    }

    private void turn() {
        turned = true;
        for (BlockPos pos : chosen) {
            if (!canTurn(pos) || !mode.land().turn(pos, Blocks.ORANGE_STAINED_GLASS.defaultBlockState())) continue;
            // It is another block now, so its old cracks are gone
            mode.heat().map().forget(pos.getX(), pos.getY(), pos.getZ());
            Location at = new Location(world(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            world().spawnParticle(Particle.END_ROD, at, 5, 0.4, 0.4, 0.4, 0.03);
            play(at, Sound.BLOCK_GLASS_PLACE, 1, 0.7);
        }
        if (!chosen.isEmpty()) {
            BlockPos first = chosen.getFirst();
            play(new Location(world(), first.getX(), first.getY(), first.getZ()), Sound.BLOCK_AMETHYST_BLOCK_BREAK, 1.6, 0.5);
        }
    }
}
