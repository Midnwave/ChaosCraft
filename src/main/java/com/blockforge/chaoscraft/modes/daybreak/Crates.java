package com.blockforge.chaoscraft.modes.daybreak;

import net.kyori.adventure.text.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Supply crates. They come down on a parachute in the open, a few while players prepare and more when
 * the clouds hide the sun, and stand there with a trail of smoke that is seen from far away. Once the
 * sun is back they do not last long.
 */
final class Crates {
    private static final String TAG = "chaoscraft_crate";
    private static final int EVERY = 2;
    private static final double FALL = 0.35, FROM = 48;
    private static final int SLOTS = 27;
    /** While preparing they have all come down by this share of the time, so there is some left to build. */
    private static final double BY = 0.6;

    /** One block of the picture: its middle over the ground, its size, and how it is turned. */
    private record Piece(Material block, double x, double y, double z, double wide, double high, double deep,
                         float tiltX, float tiltZ, boolean chute) {}

    private static final List<Piece> PIECES = new ArrayList<>();

    static {
        PIECES.add(new Piece(Material.BARREL, 0, 0.55, 0, 1.1, 1.1, 1.1, 0, 0, false));
        PIECES.add(new Piece(Material.DARK_OAK_PLANKS, 0, 0.25, 0, 1.16, 0.12, 1.16, 0, 0, false));
        PIECES.add(new Piece(Material.DARK_OAK_PLANKS, 0, 0.85, 0, 1.16, 0.12, 1.16, 0, 0, false));
        // The parachute: a flat top, four sides that hang down from it, and its ropes
        PIECES.add(new Piece(Material.ORANGE_WOOL, 0, 3.7, 0, 1.5, 0.12, 1.5, 0, 0, true));
        for (int side = -1; side <= 1; side += 2) {
            PIECES.add(new Piece(Material.WHITE_WOOL, side * 1.22, 3.42, 0, 1.15, 0.1, 1.5, 0, side * -0.52f, true));
            PIECES.add(new Piece(Material.WHITE_WOOL, 0, 3.42, side * 1.22, 1.5, 0.1, 1.15, side * 0.52f, 0, true));
            PIECES.add(new Piece(Material.STRIPPED_BIRCH_LOG, side * 1.05, 2.1, 0, 0.05, 2.35, 0.05, 0, side * -0.46f, true));
            PIECES.add(new Piece(Material.STRIPPED_BIRCH_LOG, 0, 2.1, side * 1.05, 0.05, 2.35, 0.05, side * 0.46f, 0, true));
        }
    }

    /** One crate. It holds its own inventory, so everyone who opens it sees the same things. */
    private static final class Crate implements InventoryHolder {
        private final double x, z;
        private final List<BlockDisplay> crate = new ArrayList<>(), chute = new ArrayList<>();
        /** Who touches a mirage hears about it here; null for a real crate. */
        private final Consumer<Player> fooled;
        private double y;
        private double height = FROM;
        private int age;
        private int inSun;
        private Interaction touch;
        private Inventory items;

        private Crate(double x, double y, double z, Consumer<Player> fooled) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.fooled = fooled;
        }

        @Override
        public Inventory getInventory() {
            return items;
        }

        private boolean landed() {
            return touch != null;
        }

        private Location at(World world) {
            double sway = landed() ? 0 : Math.sin(age / 13.0) * 0.5 * Math.min(1, height / 6);
            return new Location(world, x + sway, y + height, z);
        }
    }

    private final DaybreakMode mode;
    private final Land land;
    private final World world;
    private final Random random = new Random();
    private final List<Crate> crates = new ArrayList<>();
    private int dropped;

    Crates(DaybreakMode mode, Land land) {
        this.mode = mode;
        this.land = land;
        this.world = land.world;
    }

    private DaybreakConfig config() {
        return mode.getSunConfig();
    }

    // ---- Where and when ----

    /** Lets the crates for preparing come down one after another. @param gone the share of the time that is over */
    void prepare(List<Player> targets, double gone) {
        if (!config().on(SunSetting.CRATES) || targets.isEmpty()) return;
        int all = Math.min(config().whole(SunSetting.CRATES_MOST), config().whole(SunSetting.CRATES_PREPARE) * targets.size());
        int due = Math.min(all, (int) (all * gone / BY) + 1);
        // Never two in the same tick, so a short time to prepare does not bring them all as one
        if (dropped < due && drop(targets.get(dropped % targets.size()).getLocation(), null)) dropped++;
    }

    /** The clouds have come: there are new ones out in the open. */
    void shade(List<Player> targets) {
        if (!config().on(SunSetting.CRATES)) return;
        List<Player> order = new ArrayList<>(targets);
        Collections.shuffle(order, random);
        for (Player player : order) {
            for (int i = config().whole(SunSetting.CRATES_BREAK); i > 0; i--) drop(player.getLocation(), null);
        }
    }

    /**
     * Drops one in the open, not on a roof somebody built.
     *
     * @param fooled makes it a mirage, and hears about the player who touches it
     */
    boolean drop(Location near, Consumer<Player> fooled) {
        if (crates.size() >= config().whole(SunSetting.CRATES_MOST)) return false;
        double far = config().whole(SunSetting.CRATE_DISTANCE);
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble(2 * Math.PI), away = random.nextDouble(far * 0.4, far + 0.01);
            int x = (int) Math.floor(near.getX() + Math.cos(angle) * away), z = (int) Math.floor(near.getZ() + Math.sin(angle) * away);
            int y = land.ground(x, z);
            // The last tries take what there is, so a small island does not go without
            if (!fits(x, y, z, attempt < 12) || crates.stream().anyMatch(crate -> Math.hypot(crate.x - x, crate.z - z) < 3)) continue;
            Crate crate = new Crate(x + 0.5, y + 1, z + 0.5, fooled);
            build(crate);
            crates.add(crate);
            world.playSound(crate.at(world), Sound.ENTITY_BREEZE_WIND_BURST, SoundCategory.AMBIENT, 4f, 0.6f);
            return true;
        }
        return false;
    }

    private boolean fits(int x, int y, int z, boolean picky) {
        BlockState ground = land.state(x, y, z);
        if (ground == null || ground.liquid() || land.placed(x, y, z)) return false;
        if (!picky) return true;
        return !ground.is(BlockTags.LEAVES) && !ground.is(BlockTags.LOGS)
                && Block.isShapeFullBlock(ground.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    // ---- What becomes of them ----

    /**
     * One tick.
     *
     * @param way   the way to the sun
     * @param sunny is it out
     */
    void tick(Vector way, boolean sunny) {
        for (Iterator<Crate> all = crates.iterator(); all.hasNext(); ) {
            Crate crate = all.next();
            crate.age++;
            if (!crate.landed()) {
                fall(crate);
            } else if (crate.age % 20 == 0 && !stands(crate, way, sunny)) {
                all.remove();
                remove(crate);
            }
            if (crate.fooled == null && crate.age % 7 == 0) smoke(crate);
        }
    }

    private void fall(Crate crate) {
        crate.height = Math.max(0, crate.height - FALL);
        if (crate.age % EVERY == 0 || crate.height == 0) move(crate);
        if (crate.height > 0) return;
        crate.chute.forEach(Entity::remove);
        crate.chute.clear();
        Location at = crate.at(world);
        crate.touch = world.spawn(at, Interaction.class, touch -> {
            touch.setInteractionWidth(1.4f);
            touch.setInteractionHeight(1.3f);
            touch.setResponsive(true);
            touch.setPersistent(false);
            touch.addScoreboardTag(TAG);
        });
        world.playSound(at, Sound.BLOCK_WOOD_FALL, SoundCategory.BLOCKS, 1.5f, 0.6f);
        world.playSound(at, Sound.BLOCK_WOOL_BREAK, SoundCategory.BLOCKS, 1.2f, 0.7f);
        world.spawnParticle(Particle.CLOUD, at.clone().add(0, 0.2, 0), 14, 0.6, 0.1, 0.6, 0.04);
        world.spawnParticle(Particle.BLOCK, at.clone().add(0, 2.5, 0), 40, 1, 0.5, 1, 0, Material.WHITE_WOOL.createBlockData());
    }

    /** @return false when it is gone */
    private boolean stands(Crate crate, Vector way, boolean sunny) {
        // What it stood on may have burned away
        int ground = land.ground((int) Math.floor(crate.x), (int) Math.floor(crate.z)) + 1;
        if (ground < crate.y && crate.y - ground < 60) {
            crate.y = ground;
            move(crate);
            crate.touch.teleport(crate.at(world));
        }
        double lasts = config().number(SunSetting.CRATE_LASTS);
        if (!sunny || mode.heat().light(crate.x, crate.y + 1.2, crate.z, way, 1) <= 0) return true;
        crate.inSun++;
        Location middle = crate.at(world).add(0, 0.7, 0);
        world.spawnParticle(Particle.FLAME, middle, (int) Math.min(20, 3 + 14 * crate.inSun / Math.max(1, lasts)), 0.5, 0.5, 0.5, 0.01);
        if (crate.inSun < lasts) return true;
        world.spawnParticle(Particle.LARGE_SMOKE, middle, 20, 0.4, 0.5, 0.4, 0.03);
        world.spawnParticle(Particle.WHITE_ASH, middle, 60, 0.6, 0.6, 0.6, 0);
        world.playSound(middle, Sound.ENTITY_GENERIC_BURN, SoundCategory.BLOCKS, 1.2f, 0.6f);
        return false;
    }

    private void smoke(Crate crate) {
        Location top = crate.at(world).add(0, 1.3, 0);
        // Sent to players far away as well: a real crate is found by its smoke
        world.spawnParticle(Particle.CAMPFIRE_SIGNAL_SMOKE, top, 0, 0, 0.07, 0, 1, null, true);
        if (!crate.landed()) world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, top, 0, 0, 0.02, 0, 1, null, true);
    }

    // ---- Opening one ----

    /** Somebody clicked something. @return whether it was a crate */
    boolean touched(Player player, Entity entity) {
        for (Crate crate : crates) {
            if (!entity.equals(crate.touch)) continue;
            if (crate.fooled != null) {
                Location middle = crate.at(world).add(0, 0.6, 0);
                crates.remove(crate);
                remove(crate);
                world.spawnParticle(Particle.CLOUD, middle, 30, 0.4, 0.4, 0.4, 0.05);
                world.playSound(middle, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.HOSTILE, 1f, 0.7f);
                crate.fooled.accept(player);
                return true;
            }
            if (crate.items == null) fill(crate);
            player.openInventory(crate.items);
            world.playSound(crate.at(world), Sound.BLOCK_BARREL_OPEN, SoundCategory.BLOCKS, 0.8f, 0.9f);
            return true;
        }
        return false;
    }

    private void fill(Crate crate) {
        crate.items = Bukkit.createInventory(crate, SLOTS, Component.text("Supply crate"));
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) slots.add(i);
        Collections.shuffle(slots, random);
        for (ItemStack item : config().supplies(SupplyTable.Of.CRATE).roll(random)) {
            if (slots.isEmpty()) break;
            crate.items.setItem(slots.removeLast(), mode.supplies().lend(item));
        }
    }

    /** Is this what somebody sees who has opened a crate? */
    static boolean isCrate(Inventory inventory) {
        return inventory.getHolder(false) instanceof Crate;
    }

    /** Somebody closed an inventory. An empty crate is of no use to anyone. */
    void closed(Inventory inventory) {
        if (!(inventory.getHolder(false) instanceof Crate crate) || !crates.contains(crate)) return;
        world.playSound(crate.at(world), Sound.BLOCK_BARREL_CLOSE, SoundCategory.BLOCKS, 0.8f, 0.9f);
        if (!inventory.isEmpty()) return;
        crates.remove(crate);
        world.spawnParticle(Particle.CLOUD, crate.at(world).add(0, 0.5, 0), 16, 0.4, 0.4, 0.4, 0.03);
        remove(crate);
    }

    /** Lets every crate that is not real vanish. */
    void fade() {
        for (Crate crate : List.copyOf(crates)) {
            if (crate.fooled == null) continue;
            crates.remove(crate);
            world.spawnParticle(Particle.CLOUD, crate.at(world).add(0, 0.6, 0), 20, 0.4, 0.4, 0.4, 0.02);
            remove(crate);
        }
    }

    // ---- Its picture ----

    private void build(Crate crate) {
        Location at = crate.at(world);
        for (Piece piece : PIECES) {
            BlockDisplay display = world.spawn(at, BlockDisplay.class, block -> {
                BlockData data = piece.block.createBlockData();
                if (data instanceof Directional facing) facing.setFacing(BlockFace.UP);
                block.setBlock(data);
                block.setTransformation(shape(piece));
                block.setTeleportDuration(EVERY + 1);
                block.setViewRange(3);
                block.setPersistent(false);
                block.addScoreboardTag(TAG);
            });
            (piece.chute ? crate.chute : crate.crate).add(display);
        }
    }

    private static Transformation shape(Piece piece) {
        Quaternionf turn = new Quaternionf().rotateZ(piece.tiltZ).rotateX(piece.tiltX);
        Vector3f size = new Vector3f((float) piece.wide, (float) piece.high, (float) piece.deep);
        // A block display turns around its corner, so its middle has to be put where it belongs
        Vector3f middle = turn.transform(new Vector3f(size).mul(0.5f));
        Vector3f corner = new Vector3f((float) piece.x, (float) piece.y, (float) piece.z).sub(middle);
        return new Transformation(corner, turn, size, new Quaternionf());
    }

    private void move(Crate crate) {
        Location at = crate.at(world);
        for (BlockDisplay display : crate.crate) display.teleport(at);
        for (BlockDisplay display : crate.chute) display.teleport(at);
    }

    private static void remove(Crate crate) {
        if (crate.items != null) {
            for (HumanEntity viewer : List.copyOf(crate.items.getViewers())) viewer.closeInventory();
            crate.items.clear();
        }
        crate.crate.forEach(Entity::remove);
        crate.chute.forEach(Entity::remove);
        if (crate.touch != null) crate.touch.remove();
    }

    int count() {
        return crates.size();
    }

    void end() {
        List<Crate> all = List.copyOf(crates);
        crates.clear();
        all.forEach(Crates::remove);
    }
}
