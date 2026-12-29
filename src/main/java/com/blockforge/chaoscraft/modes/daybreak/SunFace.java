package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * The drawn sun. Every player has one of their own that only they see, held far away in front of the
 * game's sun, so it looks as far off as the real one from wherever they stand.
 */
final class SunFace {

    /** What it looks like: a sun, or the eye it turns into. */
    enum Look {
        SUN("sun"), EYE_SHUT("eye_shut"), EYE_NARROW("eye_narrow"), EYE_HALF("eye_half"), EYE_OPEN("eye_open");

        private final NamespacedKey model;

        Look(String picture) {
            this.model = new NamespacedKey("chaoscraft", "daybreak/" + picture);
        }

        private ItemStack item() {
            ItemStack item = new ItemStack(Material.SUNFLOWER);
            item.editMeta(meta -> meta.setItemModel(model));
            return item;
        }
    }

    private static final String TAG = "chaoscraft_sun";
    private static final int EVERY = 2;
    /** Blocks from the player. The server shows displays up to 128 blocks away. */
    private static final double FAR = 112, NEAR = 32;

    private static final class Face {
        private ItemDisplay display;
        private float scale = -1;
        private Look look;
    }

    private final Plugin plugin;
    private final Map<UUID, Face> faces = new HashMap<>();
    private int age;

    SunFace(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Keeps it in front of the sun.
     *
     * @param players who sees it
     * @param angle   where the sun is, in degrees past noon
     * @param size    how wide the picture is from 100 blocks away for each of them; the game's own is 60
     * @param look    what it shows to each of them
     */
    void follow(Collection<Player> players, double angle, ToDoubleFunction<Player> size, Function<Player, Look> look) {
        if (age++ % EVERY != 0) return;
        Set<UUID> here = new HashSet<>();
        Vector way = SunLine.toSun(angle);
        for (Player player : players) {
            here.add(player.getUniqueId());
            show(player, way, size.applyAsDouble(player), look.apply(player));
        }
        for (Iterator<Map.Entry<UUID, Face>> all = faces.entrySet().iterator(); all.hasNext(); ) {
            var entry = all.next();
            if (here.contains(entry.getKey())) continue;
            entry.getValue().display.remove();
            all.remove();
        }
    }

    private void show(Player player, Vector way, double size, Look look) {
        Location eye = player.getEyeLocation();
        double far = Math.min(FAR, (player.getSendViewDistance() - 1) * 16);
        Location at = spot(eye, way, far);
        // Where the land is not loaded the sun would vanish, so it comes closer and gets smaller to match
        while (far > NEAR && !at.isChunkLoaded()) {
            far /= 2;
            at = spot(eye, way, far);
        }
        if (!at.isChunkLoaded()) return;

        Face face = faces.computeIfAbsent(player.getUniqueId(), id -> new Face());
        float scale = (float) (size * far / 100);
        boolean fresh = face.display == null || !face.display.isValid() || !face.display.getWorld().equals(at.getWorld());
        if (fresh) {
            if (face.display != null) face.display.remove();
            face.display = spawn(at, scale, look);
            player.showEntity(plugin, face.display);
        } else {
            face.display.teleport(at);
            if (face.look != look) face.display.setItemStack(look.item());
            if (Math.abs(face.scale - scale) > 0.01f * Math.max(1, scale)) {
                face.display.setInterpolationDelay(0);
                face.display.setInterpolationDuration(6);
                face.display.setTransformation(shape(scale));
            } else {
                scale = face.scale;
            }
        }
        face.scale = scale;
        face.look = look;
    }

    private static Location spot(Location eye, Vector way, double far) {
        World world = eye.getWorld();
        return new Location(world, eye.getX() + way.getX() * far, eye.getY() + way.getY() * far, eye.getZ() + way.getZ() * far);
    }

    private static ItemDisplay spawn(Location at, float scale, Look look) {
        return at.getWorld().spawn(at, ItemDisplay.class, display -> {
            display.setItemStack(look.item());
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setBillboard(Display.Billboard.CENTER);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTransformation(shape(scale));
            display.setViewRange(8);
            display.setTeleportDuration(EVERY + 1);
            display.setShadowRadius(0);
            display.setVisibleByDefault(false);
            display.setPersistent(false);
            display.addScoreboardTag(TAG);
        });
    }

    private static Transformation shape(float scale) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale), new Quaternionf());
    }

    void end() {
        faces.values().forEach(face -> face.display.remove());
        faces.clear();
    }
}
