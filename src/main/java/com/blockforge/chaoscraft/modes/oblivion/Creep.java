package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.modes.oblivion.OblivionConfig.Text;
import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.Position;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The ground around each player turns dark purple, faster and faster until the song begins. Only they see it: they are told that
 * there is something else, and nothing in the world changes. Whatever somebody hits or uses is right again at once.
 */
final class Creep implements Listener {
    /** They are told about it every so many ticks, all at once. */
    private static final int EVERY = 5;
    /** How fast it is right after the bell and while the song plays, as a share of the speed right before the song. */
    private static final double FIRST = 0.05, LATER = 0.6;
    /** So many at once when the song begins and when it laughs, as a share of all there can be. */
    private static final double SUDDENLY = 0.25;
    /** One try in so many it begins somewhere new, as long as there are not many it is the next to come. */
    private static final int ANEW = 14, TRIES = 5;
    /** How far above and below the player it begins, in blocks. */
    private static final int ABOVE = 4, BELOW = 7;
    /** What is so much further away than it reaches turns back. */
    private static final double BEHIND = 1.8;
    private static final Particle.DustOptions DARK = new Particle.DustOptions(Color.fromRGB(0x2A0845), 1.7f), BRIGHT = new Particle.DustOptions(Color.fromRGB(0x7A1FE0), 1.1f);

    /** What one player sees. */
    private static final class Patch {
        final Player player;
        final World world;
        /** The oldest first. */
        final List<BlockPosition> order = new ArrayList<>();
        final Set<BlockPosition> all = new HashSet<>();
        /** What they have hit or used. It stays as it is. */
        final Set<BlockPosition> spared = new HashSet<>();
        /** How many it still has to turn. */
        double due;
        int nextSound = 20;

        Patch(Player player) {
            this.player = player;
            this.world = player.getWorld();
        }
    }

    private final OblivionConfig config;
    private final Random random = new Random();
    private final Map<UUID, Patch> patches = new HashMap<>();
    private int age;

    Creep(OblivionConfig config) {
        this.config = config;
    }

    /** One tick for all of them. @param share how much of the trigger is over, from 0 to 1 @param sings the song has begun */
    void tick(Collection<Player> here, double share, boolean sings) {
        age++;
        Set<UUID> those = here.stream().map(Player::getUniqueId).collect(Collectors.toSet());
        patches.values().removeIf(patch -> !those.contains(patch.player.getUniqueId()));
        boolean spreads = config.on(OblivionSetting.SPREAD);
        double speed = config.number(OblivionSetting.SPREAD_SPEED) * (sings ? LATER : FIRST + (1 - FIRST) * share * share) / 20;
        for (Player player : here) {
            if (age % EVERY == 0) dust(player, sings ? 1 : share);
            if (!spreads) continue;
            Patch patch = patches.get(player.getUniqueId());
            // In another world none of it is there any more
            if (patch == null || patch.player != player || !patch.world.equals(player.getWorld())) patches.put(player.getUniqueId(), patch = new Patch(player));
            patch.due += speed;
            if (--patch.nextSound <= 0) {
                patch.nextSound = (int) (sings ? 90 : 60 - 45 * share) + random.nextInt(20);
                sound(player);
            }
            if (age % EVERY != 0) continue;
            int many = (int) patch.due;
            patch.due -= many;
            spread(patch, many);
        }
    }

    /** A lot of it at once. */
    void surge() {
        for (Patch patch : patches.values()) patch.due += config.number(OblivionSetting.SPREAD_MOST) * SUDDENLY;
    }

    /** Everything looks as it is again. */
    void end() {
        for (Patch patch : patches.values()) turnBack(patch, patch.order);
        patches.clear();
        age = 0;
    }

    private void spread(Patch patch, int many) {
        Map<BlockPosition, BlockData> seen = new HashMap<>();
        int most = config.whole(OblivionSetting.SPREAD_MOST);
        if (many > 0 && most > 0) {
            ServerLevel level = ((CraftWorld) patch.world).getHandle();
            Location at = patch.player.getLocation();
            double reach = config.number(OblivionSetting.SPREAD_REACH);
            for (int i = 0; i < Math.min(many, most); i++) one(patch, level, at, reach, seen);
        }
        List<BlockPosition> back = new ArrayList<>();
        int tooMany = patch.order.size() - most;
        if (tooMany > 0) {
            List<BlockPosition> oldest = patch.order.subList(0, tooMany);
            back.addAll(oldest);
            oldest.clear();
        }
        if (age % (EVERY * 4) == 0) {
            Location at = patch.player.getLocation();
            double far = config.number(OblivionSetting.SPREAD_REACH) * BEHIND;
            patch.order.removeIf(one -> {
                if (distance(one, at) <= far) return false;
                back.add(one);
                return true;
            });
        }
        back.forEach(patch.all::remove);
        back.forEach(seen::remove);
        if (!seen.isEmpty()) patch.player.sendMultiBlockChange(seen);
        turnBack(patch, back);
    }

    /** One more, next to those that are there or somewhere new. */
    private void one(Patch patch, ServerLevel level, Location at, double reach, Map<BlockPosition, BlockData> seen) {
        for (int tries = 0; tries < TRIES; tries++) {
            BlockPosition next;
            if (patch.order.size() < ANEW || random.nextInt(ANEW) == 0) {
                next = anew(level, at, reach);
            } else {
                BlockPosition from = patch.order.get(random.nextInt(patch.order.size()));
                next = Position.block(from.blockX() + random.nextInt(3) - 1, from.blockY() + random.nextInt(3) - 1, from.blockZ() + random.nextInt(3) - 1);
            }
            if (next == null || patch.all.contains(next) || patch.spared.contains(next) || distance(next, at) > reach) continue;
            BlockState state = state(level, next.blockX(), next.blockY(), next.blockZ());
            if (state == null || state.isAir() || !isOpen(level, next)) continue;
            BlockState turned = Corrupted.of(state, next.blockX(), next.blockY(), next.blockZ(), random);
            if (turned == null) continue;
            patch.all.add(next);
            patch.order.add(next);
            seen.put(next, turned.asBlockData());
            return;
        }
    }

    /** The ground somewhere around them, or null when there is none close to their height. */
    private BlockPosition anew(ServerLevel level, Location at, double reach) {
        double angle = random.nextDouble() * 2 * Math.PI, far = reach * Math.sqrt(random.nextDouble());
        int x = (int) Math.floor(at.getX() + Math.cos(angle) * far), z = (int) Math.floor(at.getZ() + Math.sin(angle) * far);
        boolean free = false;
        for (int y = at.getBlockY() + ABOVE; y >= at.getBlockY() - BELOW; y--) {
            BlockState state = state(level, x, y, z);
            if (state == null) return null;
            boolean solid = state.isSolidRender();
            if (solid && free) return Position.block(x, y, z);
            free = !solid;
        }
        return null;
    }

    /** Can any side of it be seen? */
    private static boolean isOpen(ServerLevel level, BlockPosition at) {
        for (Direction side : Direction.values()) {
            BlockState next = state(level, at.blockX() + side.getStepX(), at.blockY() + side.getStepY(), at.blockZ() + side.getStepZ());
            if (next != null && !next.isSolidRender()) return true;
        }
        return false;
    }

    /** What is really there, or null where nothing is loaded. */
    private static BlockState state(ServerLevel level, int x, int y, int z) {
        if (level.isOutsideBuildHeight(y)) return null;
        LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        return chunk == null ? null : chunk.getBlockState(x, y, z);
    }

    private static double distance(BlockPosition one, Location at) {
        double x = one.blockX() + 0.5 - at.getX(), y = one.blockY() + 0.5 - at.getY(), z = one.blockZ() + 0.5 - at.getZ();
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** What is really there can be seen again. */
    private static void turnBack(Patch patch, Collection<BlockPosition> those) {
        if (those.isEmpty() || !patch.player.isOnline() || !patch.player.getWorld().equals(patch.world)) return;
        Map<BlockPosition, BlockData> real = new HashMap<>();
        for (BlockPosition one : those) {
            // Where nothing is loaded they get it with the rest of the chunk
            if (patch.world.isChunkLoaded(one.blockX() >> 4, one.blockZ() >> 4)) real.put(one, patch.world.getBlockData(one.blockX(), one.blockY(), one.blockZ()));
        }
        if (!real.isEmpty()) patch.player.sendMultiBlockChange(real);
    }

    /** Whoever hits or uses a block has to see what it is, or digging would take as long as what they see. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        Patch patch = patches.get(event.getPlayer().getUniqueId());
        if (block == null || patch == null || !patch.world.equals(block.getWorld())) return;
        BlockPosition at = Position.block(block.getX(), block.getY(), block.getZ());
        patch.spared.add(at);
        if (!patch.all.remove(at)) return;
        patch.order.remove(at);
        patch.player.sendBlockChange(block.getLocation(), block.getBlockData());
    }

    private void sound(Player player) {
        String sound = config.text(Text.CREEPING);
        if (sound.isBlank()) return;
        Location from = player.getLocation().add(random.nextDouble() * 12 - 6, 0, random.nextDouble() * 12 - 6);
        player.playSound(from, sound, SoundCategory.MASTER, 0.8f, 0.5f + random.nextFloat() * 0.3f);
    }

    /** @param share how much of it there is, from 0 to 1 */
    private void dust(Player player, double share) {
        double much = config.number(OblivionSetting.DUST);
        if (much <= 0) return;
        Location at = player.getLocation().add(0, 1.5, 0);
        int many = (int) Math.ceil(much * (2 + 10 * share));
        player.spawnParticle(Particle.DUST, at, many, 7, 2.5, 7, 0, DARK);
        player.spawnParticle(Particle.DUST, at, (int) Math.ceil(many / 3.0), 7, 2.5, 7, 0, BRIGHT);
        player.spawnParticle(Particle.PORTAL, at, many, 6, 1.5, 6, 0.4);
        if (share > 0.5) player.spawnParticle(Particle.REVERSE_PORTAL, at, (int) Math.ceil(many / 2.0), 7, 2, 7, 0.02);
    }
}
