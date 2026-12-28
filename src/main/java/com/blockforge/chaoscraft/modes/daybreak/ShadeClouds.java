package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Small clouds of ash that drift over the land. Whoever is in the shadow of one is safe from the sun.
 *
 * <p>A cloud is kept by its shadow on the ground, and hangs in the air on the way from there to the sun.
 * In the morning its shadow is far from it, at noon right under it.
 */
final class ShadeClouds {
    private static final String TAG = "chaoscraft_ash_cloud";
    private static final int EVERY = 2;
    private static final int LOOK_EVERY = 20;
    private static final int MOST = 40;
    /** Clouds this near to someone are theirs. */
    private static final double NEAR = 40;
    private static final double STRAYED = 26, LOST = 64;
    private static final double GROWS = 0.02;
    /** Where the pieces of the picture hang, in radii: along the ground and up. */
    private static final double[][] PIECES = {{0, 0, 3.1}, {0.55, 0.3, 2.2}, {-0.55, -0.25, 2.2}};

    static final class Cloud {
        /** A mirage gives no shade, and nothing falls out of it. */
        final boolean real;
        private double x, y, z;
        private double heading;
        private double size;
        private int until;
        private double nearest;
        private final List<ItemDisplay> pieces = new ArrayList<>();
        private ItemDisplay shadow;

        // As the sun sees it
        private double p;
        private double radius;

        private Cloud(boolean real, double x, double y, double z, double heading, int until) {
            this.real = real;
            this.x = x;
            this.y = y;
            this.z = z;
            this.heading = heading;
            this.until = until;
        }

        double x() {
            return x;
        }

        double z() {
            return z;
        }

        double radius() {
            return radius;
        }

        private boolean covers(double p, double z) {
            double dp = p - this.p, dz = z - this.z;
            return real && dp * dp + dz * dz <= radius * radius;
        }
    }

    private final ChaosCraftPlugin plugin;
    private final Land land;
    private final Random random = new Random();
    private final List<Cloud> clouds = new ArrayList<>();
    private int age;
    /** In the last minute they get this small, and run from players. */
    private double small = 1;
    private boolean flee;

    ShadeClouds(ChaosCraftPlugin plugin, Land land) {
        this.plugin = plugin;
        this.land = land;
    }

    /** Is one of them between the sun and this line? See {@link HeatMap.World#cloudy}. */
    boolean over(double p, int z) {
        for (Cloud cloud : clouds) {
            if (cloud.covers(p, z + 0.5)) return true;
        }
        return false;
    }

    /** Lets them shrink to a share of their size and run away from players, or be as before with 1. */
    void flee(double small) {
        this.small = small;
        this.flee = small < 1;
    }

    /**
     * One tick.
     *
     * @param way    the way to the sun
     * @param count  how many there should be around each player
     * @param radius how wide their shade is
     * @param speed  blocks a second
     */
    void tick(Collection<Player> targets, Vector way, int count, double radius, double speed) {
        if (age % LOOK_EVERY == 0) look(targets, count);
        for (Iterator<Cloud> all = clouds.iterator(); all.hasNext(); ) {
            Cloud cloud = all.next();
            boolean over = age >= cloud.until || cloud.nearest > LOST;
            cloud.size += Math.clamp((over ? 0 : small) - cloud.size, -GROWS, GROWS);
            if (over && cloud.size <= 0) {
                remove(cloud);
                all.remove();
                continue;
            }
            double step = (flee ? Math.max(speed, 4.2) : speed) / 20;
            cloud.x += Math.cos(cloud.heading) * step;
            cloud.z += Math.sin(cloud.heading) * step;
            cloud.y += (land.ground((int) Math.floor(cloud.x), (int) Math.floor(cloud.z)) + 1 - cloud.y) * 0.08;
            cloud.radius = radius * cloud.size;
            cloud.p = cloud.x * way.getY() - cloud.y * way.getX();
            if (age % EVERY == 0) show(cloud, targets, way);
        }
        age++;
    }

    private void look(Collection<Player> targets, int count) {
        for (Cloud cloud : clouds) {
            Location nearest = null;
            cloud.nearest = Double.MAX_VALUE;
            for (Player player : targets) {
                double far = Math.hypot(player.getLocation().getX() - cloud.x, player.getLocation().getZ() - cloud.z);
                if (far >= cloud.nearest) continue;
                cloud.nearest = far;
                nearest = player.getLocation();
            }
            if (nearest == null) continue;
            double to = Math.atan2(nearest.getZ() - cloud.z, nearest.getX() - cloud.x);
            if (flee && cloud.real && cloud.nearest < 12) cloud.heading = to + Math.PI + random.nextDouble(-0.4, 0.4);
            else if (cloud.nearest > STRAYED) cloud.heading = to + random.nextDouble(-0.5, 0.5);
            else cloud.heading += random.nextDouble(-0.45, 0.45);
        }
        for (Player player : targets) {
            if (clouds.size() >= MOST) return;
            Location at = player.getLocation();
            long near = clouds.stream().filter(cloud -> cloud.real && age < cloud.until
                    && Math.hypot(at.getX() - cloud.x, at.getZ() - cloud.z) < NEAR).count();
            if (near < count) form(at, random.nextDouble(9, 30), true, random.nextInt(900, 1800));
        }
    }

    /** Lets a cloud form some way from a place. */
    Cloud form(Location near, double away, boolean real, int ticks) {
        double angle = random.nextDouble(2 * Math.PI);
        double x = near.getX() + Math.cos(angle) * away, z = near.getZ() + Math.sin(angle) * away;
        Cloud cloud = new Cloud(real, x, land.ground((int) Math.floor(x), (int) Math.floor(z)) + 1, z,
                random.nextDouble(2 * Math.PI), age + ticks);
        clouds.add(cloud);
        return cloud;
    }

    /** Lets a cloud blow away now. */
    void dissolve(Cloud cloud) {
        cloud.until = Math.min(cloud.until, age);
    }

    // ---- What it looks like ----

    private void show(Cloud cloud, Collection<Player> players, Vector way) {
        World world = land.world;
        if (land.chunk((int) Math.floor(cloud.x) >> 4, (int) Math.floor(cloud.z) >> 4) == null) return;
        double radius = Math.max(0.05, cloud.radius);
        double far = Math.clamp(14 / Math.max(0.05, way.getY()), 18, 44);
        double x = cloud.x + way.getX() * far, y = cloud.y + way.getY() * far, z = cloud.z;
        if (land.chunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) == null) return;

        // Everyone sees its smoke, and whoever has the resource pack the cloud itself
        if (random.nextInt(3) == 0) {
            world.spawnParticle(Particle.LARGE_SMOKE, x, y, z, 5, radius * 0.5, radius * 0.3, radius * 0.5, 0.005);
        }
        for (int i = 0; i < PIECES.length; i++) {
            Location at = new Location(world, x, y + PIECES[i][1] * radius, z + PIECES[i][0] * radius);
            float scale = (float) (PIECES[i][2] * radius);
            if (cloud.pieces.size() <= i) cloud.pieces.add(piece(at, scale));
            ItemDisplay piece = cloud.pieces.get(i);
            move(piece, at);
            if (age % 10 == 0) scale(piece, scale);
            if (age % LOOK_EVERY != 0) continue;
            for (Player player : players) {
                if (!player.canSee(piece) && plugin.getPackService().loaded(player, SunPack.NAME)) player.showEntity(plugin, piece);
            }
        }
        if (!cloud.real) return;

        // Its shadow on the ground is where it is safe, and ash comes down there
        world.spawnParticle(Particle.WHITE_ASH, cloud.x, cloud.y + 2, cloud.z, 6, radius * 0.45, 1.5, radius * 0.45, 0);
        if (random.nextInt(4) == 0) {
            world.spawnParticle(Particle.SMOKE, cloud.x, cloud.y + 0.1, cloud.z, 3, radius * 0.5, 0.05, radius * 0.5, 0);
        }
        Location ground = new Location(world, cloud.x, cloud.y + 1.2, cloud.z);
        if (cloud.shadow == null || !cloud.shadow.isValid()) cloud.shadow = shadow(ground);
        move(cloud.shadow, ground);
        if (age % 10 == 0) {
            cloud.shadow.setInterpolationDelay(0);
            cloud.shadow.setInterpolationDuration(10);
            cloud.shadow.setShadowRadius((float) radius);
        }
    }

    private static void move(Display display, Location at) {
        if (display.isValid()) display.teleport(at);
    }

    private static void scale(ItemDisplay piece, float scale) {
        piece.setInterpolationDelay(0);
        piece.setInterpolationDuration(10);
        piece.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale), new Quaternionf()));
    }

    private static ItemDisplay piece(Location at, float scale) {
        return at.getWorld().spawn(at, ItemDisplay.class, display -> {
            ItemStack item = new ItemStack(Material.GRAY_DYE);
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("chaoscraft", "daybreak/ash_cloud")));
            display.setItemStack(item);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setBillboard(Display.Billboard.CENTER);
            display.setBrightness(new Display.Brightness(4, 12));
            display.setVisibleByDefault(false);
            common(display);
            scale(display, scale);
        });
    }

    /** Nothing but the dark spot the game draws under things. */
    private static ItemDisplay shadow(Location at) {
        return at.getWorld().spawn(at, ItemDisplay.class, display -> {
            display.setItemStack(new ItemStack(Material.GRAY_DYE));
            display.setShadowStrength(6);
            display.setShadowRadius(0);
            common(display);
            display.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.001f), new Quaternionf()));
        });
    }

    private static void common(ItemDisplay display) {
        display.setTeleportDuration(EVERY + 1);
        display.setViewRange(4);
        display.setPersistent(false);
        display.addScoreboardTag(TAG);
    }

    private static void remove(Cloud cloud) {
        cloud.pieces.forEach(ItemDisplay::remove);
        if (cloud.shadow != null) cloud.shadow.remove();
    }

    int count() {
        return clouds.size();
    }

    void end() {
        clouds.forEach(ShadeClouds::remove);
        clouds.clear();
    }
}
