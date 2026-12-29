package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * The sun gets into single blocks around you until they swell and go off. A few hits, or breaking them, put them out.
 * Whoever has shut themselves in only has to fear for the outside of their walls, until one of them gives in.
 */
final class LivingBomb extends FireAttack {
    private static final int SEEK = 7;

    private static final class Bomb {
        private final int x, y, z;
        /** The free side of it, which the sun came in by. */
        private BlockFace side;
        private BlockDisplay skin;
        private int hits;

        private Bomb(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private Location middle(org.bukkit.World world) {
            return new Location(world, x + 0.5, y + 0.5, z + 0.5);
        }

        private Location before(org.bukkit.World world) {
            return middle(world).add(side.getDirection().multiply(0.75));
        }
    }

    private final List<Bomb> bombs = new ArrayList<>();

    LivingBomb(DaybreakMode mode) {
        super(mode, "living_bomb", "Some blocks around you swell and glow and are about to go off. Find them, and hit or break them in time.", 45);
        blasts(24, 43, 4, 55);
        config.defineOption("bombs", 3, 1, 20, "How many blocks");
        config.defineOption("fuse-seconds", 9, 1, 60, "Until they go off (seconds)");
        config.defineOption("hits", 3, 1, 40, "Hits to put one out");
    }

    @Override
    public AbstractAttack newInstance() {
        return new LivingBomb(mode);
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    @Override
    boolean possible(Player target) {
        return !find(target, 1).isEmpty();
    }

    /**
     * Blocks that can be seen from where someone is, or that are on the outside of what they have shut themselves in.
     * Those that players built come first.
     */
    private List<Bomb> find(Player target, int most) {
        Location eye = target.getEyeLocation();
        Room room = sealed(target) ? mode.room(target) : null;
        List<Bomb> built = new ArrayList<>(), others = new ArrayList<>();
        for (int x = eye.getBlockX() - SEEK; x <= eye.getBlockX() + SEEK; x++) {
            for (int y = eye.getBlockY() - 3; y <= eye.getBlockY() + 4; y++) {
                for (int z = eye.getBlockZ() - SEEK; z <= eye.getBlockZ() + SEEK; z++) {
                    if (Math.abs(x - eye.getBlockX()) + Math.abs(z - eye.getBlockZ()) < 2 || !canCrack(x, y, z)) continue;
                    (mode.land().placed(x, y, z) ? built : others).add(new Bomb(x, y, z));
                }
            }
        }
        Collections.shuffle(built);
        Collections.shuffle(others);
        built.addAll(others);
        List<Bomb> chosen = new ArrayList<>();
        int looked = 0;
        for (Bomb bomb : built) {
            if (chosen.size() >= most || ++looked > 160) break;
            if (chosen.stream().allMatch(other -> Math.abs(other.x - bomb.x) + Math.abs(other.y - bomb.y) + Math.abs(other.z - bomb.z) > 3)
                    && (room == null ? seen(eye, bomb) : outer(room, bomb))) chosen.add(bomb);
        }
        return chosen;
    }

    private static final BlockFace[] SIDES = {BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private boolean seen(Location eye, Bomb bomb) {
        for (BlockFace face : SIDES) {
            if (mode.land().at(bomb.x + face.getModX(), bomb.y + face.getModY(), bomb.z + face.getModZ()) != null) continue;
            bomb.side = face;
            if (clear(eye, bomb.middle(world()).add(face.getDirection().multiply(0.6)))) return true;
        }
        return false;
    }

    /** Has it a side that is free and not in the room? */
    private boolean outer(Room room, Bomb bomb) {
        for (BlockFace face : SIDES) {
            int x = bomb.x + face.getModX(), y = bomb.y + face.getModY(), z = bomb.z + face.getModZ();
            if (mode.land().at(x, y, z) != null || room.holds(x, y, z)) continue;
            bomb.side = face;
            return true;
        }
        return false;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        bombs.addAll(find(target, whole("bombs")));
        for (Bomb bomb : bombs) {
            bomb.skin = show(bomb.middle(world()), Material.ORANGE_STAINED_GLASS, cube(1.02, new Quaternionf()), 0);
            play(bomb.middle(world()), Sound.ENTITY_CREEPER_PRIMED, 1.4, 0.5);
        }
    }

    @Override
    protected void run(int ticks) {
        if (target() == null) return;
        int fuse = Math.max(20, warning(get("fuse-seconds") * 20)), left = fuse - ticks;
        for (Iterator<Bomb> all = bombs.iterator(); all.hasNext(); ) {
            Bomb bomb = all.next();
            Location middle = bomb.middle(world());
            if (bomb.hits >= whole("hits") || mode.land().at(bomb.x, bomb.y, bomb.z) == null) {
                play(middle, Sound.BLOCK_FIRE_EXTINGUISH, 1.2, 1);
                world().spawnParticle(Particle.CLOUD, middle, 10, 0.4, 0.4, 0.4, 0.03);
                drop(bomb.skin);
                all.remove();
                continue;
            }
            // It swells and shrinks, faster and faster
            int beat = left > 90 ? 16 : left > 40 ? 8 : 4;
            if (ticks % beat == 0) {
                reshape(bomb.skin, cube(ticks / beat % 2 == 0 ? 1.03 : 1.1 + 0.2 * ticks / fuse, new Quaternionf()), beat);
                play(middle, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 1.4, 0.6 + (double) ticks / fuse);
            }
            if (ticks % 3 == 0) world().spawnParticle(Particle.FLAME, middle, 3, 0.45, 0.45, 0.45, 0.01);
        }
        if (left <= 0) {
            for (Bomb bomb : bombs) {
                drop(bomb.skin);
                melt(bomb.x, bomb.y, bomb.z, wallsHold() ? get("power") : 1e6);
                // A block that holds keeps the blast on its other side
                boolean gone = mode.land().at(bomb.x, bomb.y, bomb.z) == null;
                blast(gone ? bomb.middle(world()) : bomb.before(world()), "did not find the block that glowed");
            }
            bombs.clear();
        }
        if (bombs.isEmpty()) over();
    }

    @Override
    boolean struck(Player player, int x, int y, int z) {
        for (Bomb bomb : bombs) {
            if (bomb.x != x || bomb.y != y || bomb.z != z) continue;
            bomb.hits++;
            play(bomb.middle(world()), Sound.BLOCK_BASALT_BREAK, 1.2, 0.8);
            return true;
        }
        return false;
    }
}
