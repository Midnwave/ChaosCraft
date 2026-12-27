package com.blockforge.chaoscraft.modes.chain;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.*;

/**
 * Chain mode's gimmick: each hit clips a ball and chain onto you that slows you down. Collect too
 * many and it hauls you off your feet. They rust away with time, or come off at a key shrine.
 */
public final class ShackleSystem {
    private static final double LINK = 0.42;

    private final ChaosCraftPlugin plugin;
    private final ChainConfig config;
    private final NamespacedKey key;
    private final Map<UUID, Shackled> shackled = new HashMap<>();
    private BukkitTask task;
    private int tick;

    private static final class Shackled {
        int count;
        int changedAt;
        final List<Vector> points = new ArrayList<>();
        final List<BlockDisplay> links = new ArrayList<>();
        BlockDisplay ball;
        World world;
    }

    public ShackleSystem(ChaosCraftPlugin plugin, ChainConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.key = new NamespacedKey(plugin, "shackle");
    }

    public int count(Player player) {
        Shackled state = shackled.get(player.getUniqueId());
        return state == null ? 0 : state.count;
    }

    public void add(Player player, int amount) {
        if (!config.isShacklesEnabled() || amount <= 0 || player.isDead()) return;
        Shackled state = shackled.computeIfAbsent(player.getUniqueId(), id -> new Shackled());
        int max = Math.max(1, config.getShackleMax());
        state.count = Math.min(max, state.count + amount);
        state.changedAt = tick;
        if (state.count >= max) {
            haul(player, state);
            return;
        }
        refresh(player, state);
        player.playSound(player.getLocation(), Sound.BLOCK_IRON_TRAPDOOR_CLOSE, 1f, 0.6f);
        if (coaching()) {
            player.sendActionBar(Component.text("Shackled " + state.count + "/" + max, NamedTextColor.GOLD));
        }
        startTicking();
    }

    /** Takes one shackle off. */
    public void release(Player player) {
        Shackled state = shackled.get(player.getUniqueId());
        if (state == null) return;
        state.count--;
        state.changedAt = tick;
        player.playSound(player.getLocation(), Sound.BLOCK_CHAIN_BREAK, 1f, 1.3f);
        if (state.count <= 0) {
            remove(player.getUniqueId());
        } else {
            refresh(player, state);
            if (coaching()) player.sendActionBar(Component.text("A shackle falls off", NamedTextColor.GREEN));
        }
    }

    public void remove(UUID id) {
        Shackled state = shackled.remove(id);
        if (state != null) clearDisplays(state);
        Player player = Bukkit.getPlayer(id);
        if (player != null) slow(player, 0);
    }

    public void clear() {
        for (UUID id : new ArrayList<>(shackled.keySet())) remove(id);
        if (task != null) task.cancel();
        task = null;
    }

    // ---- Internal ----

    private boolean coaching() {
        return config.isCoaching() || Difficulty.of("chain").on(Knob.COACHING);
    }

    private void haul(Player player, Shackled state) {
        Vector away = state.points.isEmpty()
                ? player.getLocation().getDirection().multiply(-1)
                : state.points.get(state.points.size() - 1).clone().subtract(player.getLocation().toVector());
        away.setY(0);
        if (away.lengthSquared() < 0.01) away = player.getLocation().getDirection().multiply(-1).setY(0);
        if (away.lengthSquared() < 0.01) away = new Vector(1, 0, 0);
        remove(player.getUniqueId());

        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 1f, 0.5f);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_1, 1.2f, 0.6f);
        if (coaching()) {
            player.showTitle(Title.title(Component.empty(),
                    Component.text("Hauled off!", NamedTextColor.RED),
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(300))));
        }
        if (!ChainDamage.harmless(config)) {
            boolean percent = config.isShackleHaulPercent();
            ChainDamage.hurt(plugin, config, player, percent,
                    (percent ? config.getShackleHaulPercent() : config.getShackleHaulDamage()) * config.getDamageMultiplier(),
                    "was hauled away in chains");
        }
        if (!player.isDead()) player.setVelocity(away.normalize().multiply(1.1).setY(0.6));
    }

    private void slow(Player player, int count) {
        AttributeInstance speed = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(key);
        if (count > 0) {
            double amount = -Math.min(0.6, count * config.getShackleSlowPercent() / 100.0);
            // Transient, so it is never saved onto the player
            speed.addTransientModifier(new AttributeModifier(key, amount,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    private void refresh(Player player, Shackled state) {
        slow(player, state.count);
        clearDisplays(state);
        state.world = player.getWorld();
        Vector ankle = player.getLocation().toVector().add(new Vector(0, 0.12, 0));
        int links = 2 + state.count * 2;
        while (state.points.size() > links + 1) state.points.remove(state.points.size() - 1);
        if (state.points.isEmpty()) state.points.add(ankle.clone());
        while (state.points.size() < links + 1) {
            state.points.add(state.points.get(state.points.size() - 1).clone());
        }
        for (int i = 0; i < links; i++) state.links.add(display(player.getLocation(), Material.IRON_CHAIN));
        state.ball = display(player.getLocation(), Material.NETHERITE_BLOCK);
        draw(state);
    }

    private BlockDisplay display(Location at, Material material) {
        Location straight = at.clone();
        straight.setYaw(0);
        straight.setPitch(0);
        return at.getWorld().spawn(straight, BlockDisplay.class, d -> {
            d.setPersistent(false);
            d.setBlock(material.createBlockData());
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTeleportDuration(2);
            d.addScoreboardTag("chaoscraft_display");
            d.addScoreboardTag("cc:chain");
        });
    }

    private void clearDisplays(Shackled state) {
        state.links.forEach(BlockDisplay::remove);
        state.links.clear();
        if (state.ball != null) state.ball.remove();
        state.ball = null;
    }

    private void startTicking() {
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 2L, 2L);
    }

    private void tick() {
        tick += 2;
        int decay = config.getShackleDecaySeconds() * 20;
        for (UUID id : new ArrayList<>(shackled.keySet())) {
            Shackled state = shackled.get(id);
            Player player = Bukkit.getPlayer(id);
            if (player == null || player.isDead()) {
                remove(id);
                continue;
            }
            if (decay > 0 && tick - state.changedAt >= decay) {
                release(player);
                continue;
            }
            if (!player.getWorld().equals(state.world)
                    || state.links.stream().anyMatch(link -> !link.isValid())) {
                state.points.clear();
                refresh(player, state);
                continue;
            }
            drag(player, state);
            draw(state);
        }
        if (shackled.isEmpty() && task != null) {
            task.cancel();
            task = null;
        }
    }

    /** The chain trails from the ankle, sags to the floor and keeps its length. */
    private void drag(Player player, Shackled state) {
        Location feet = player.getLocation();
        RayTraceResult below = feet.getWorld().rayTraceBlocks(feet.clone().add(0, 0.1, 0),
                new Vector(0, -1, 0), 4, FluidCollisionMode.NEVER, true);
        double floor = below == null ? feet.getY() - 4 : below.getHitPosition().getY();

        List<Vector> points = state.points;
        points.set(0, feet.toVector().add(new Vector(0, 0.12, 0)));
        boolean jumped = points.get(1).distanceSquared(points.get(0)) > 64;
        for (int i = 1; i < points.size(); i++) {
            Vector before = points.get(i - 1);
            Vector point = points.get(i);
            if (jumped) point.copy(before);
            point.setY(Math.max(floor + 0.08, point.getY() - 0.3));
            Vector gap = point.clone().subtract(before);
            double length = gap.length();
            if (length > LINK) point.copy(before).add(gap.multiply(LINK / length));
        }
    }

    private void draw(Shackled state) {
        for (int i = 0; i < state.links.size(); i++) {
            Vector from = state.points.get(i);
            Vector to = state.points.get(i + 1);
            Vector along = to.clone().subtract(from);
            double length = along.length();
            Vector3f direction = length < 1e-3 ? new Vector3f(0, 1, 0)
                    : along.multiply(1 / length).toVector3f();
            Vector3f scale = new Vector3f(0.55f, (float) Math.max(0.05, length + 0.06), 0.55f);
            set(state.links.get(i), from.getMidpoint(to), new Quaternionf().rotationTo(new Vector3f(0, 1, 0), direction),
                    scale);
        }
        Vector end = state.points.get(state.points.size() - 1);
        set(state.ball, end.clone().add(new Vector(0, 0.1, 0)), new Quaternionf().rotateY(0.6f),
                new Vector3f(0.32f, 0.32f, 0.32f));
    }

    private static void set(BlockDisplay display, Vector at, Quaternionf rotation, Vector3f scale) {
        display.teleport(new Location(display.getWorld(), at.getX(), at.getY(), at.getZ()));
        Vector3f corner = rotation.transform(new Vector3f(scale).mul(-0.5f));
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(2);
        display.setTransformation(new Transformation(corner, rotation, scale, new Quaternionf()));
    }
}
