package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.Set;

/** What the giant hears, sees and smells by itself, a few times a second, and how much each of that tells it. */
final class Senses {
    /** It looks and listens again after so many ticks. */
    static final int EVERY = 5;
    private static final double SECONDS = EVERY / 20.0;

    /** Whoever is so close to somebody else makes them this much louder, up to so many players. */
    private static final double CLOSE = 10, LOUDER = 0.3;
    private static final int MOST_OTHERS = 5;
    /** So many players that close together can be heard whatever they do. */
    private static final int GROUP = 3;
    private static final double TOGETHER = 8;

    /** How much of its distance it sees in the dark, somebody who sneaks and somebody who is invisible. */
    private static final double DARK = 1 / 3.0, SNEAKING = 0.6, INVISIBLE = 0.4;
    /** It has to be so close to see somebody who is hidden, in blocks from its feet. */
    private static final double HIDDEN = 3.5;
    /** Only this long after it has lost sight of somebody they can hide from it, in ticks. */
    private static final int LOOKED_AWAY = 20;
    /** What it sees well, and only from the corner of its eye, in degrees to each side. Closer than so many blocks it notices everything around it. */
    private static final double AHEAD = 32, ASIDE = 62, BESIDE = 5;
    /** For shining and light it does not have to look quite as closely. */
    private static final double ROUGHLY = 100;
    /** Seconds until it has seen somebody who is right in front of it and at the end of what it sees, and until it has forgotten that. */
    private static final double QUICK = 0.4, SLOW = 2.5, FORGETS = 3;
    /** From here on it is looking at them. */
    static final double HALF = 0.5;
    /** It sees whoever it is after from further away. */
    private static final double KNOWN = 1.5;

    /** How bright it has to be around somebody so that it sees the light, from 0 to 15, and how much of it has to get to the giant. */
    private static final int LIT = 8;
    private static final double GLOWS = 0.3;
    /** Where some of the light around somebody could get out, in blocks from their head. */
    private static final double[][] AROUND = {{0, 0, 0}, {0, 2.5, 0}, {3, 0.5, 0}, {-3, 0.5, 0}, {0, 0.5, 3}, {0, 0.5, -3}};
    /** Whoever has more of their health than this does not smell of blood. */
    private static final double UNHURT = 0.8;
    private static final Set<String> SHINY = Set.of("IRON_", "GOLDEN_", "DIAMOND_", "COPPER_", "CHAINMAIL_");

    private final BloodNightMode mode;
    private final Giant giant;
    private final Attention attention;
    private final Terrain land;
    private double sharp = 1;
    private int age;
    private Location eyes;

    Senses(BloodNightMode mode, Giant giant, Attention attention) {
        this.mode = mode;
        this.giant = giant;
        this.attention = attention;
        this.land = mode.land();
    }

    /** From how far away something works right now, or 0 when it is off. */
    double range(Sense sense) {
        return mode.config().number(sense.setting) * sharp;
    }

    /** How much further it reaches right now than at the start. */
    double sharp() {
        return sharp;
    }

    /**
     * Takes notice of what everybody does.
     *
     * @param prey  whom it is after, or null
     * @param sharp how much further its senses reach than at the start
     */
    void tick(Collection<Hider> hiders, Hider prey, double sharp, int age) {
        this.sharp = sharp;
        this.age = age;
        if (!giant.isUp() || giant.isDead()) return;
        eyes = giant.eyes();
        for (Hider hider : hiders) {
            if (hider.safe) continue;
            int close = close(hider, hiders, CLOSE);
            listen(hider, Sense.STEPS, range(Sense.STEPS) * hider.loud() * crowd(close), 0.2, 1);
            listen(hider, Sense.HEART, range(Sense.HEART) * hider.tired, 0.12, 0.9);
            int group = 1 + close(hider, hiders, TOGETHER);
            if (group >= GROUP) listen(hider, Sense.GROUPS, range(Sense.GROUPS) * group / GROUP, 0.06, 0.65);
            smell(hider);
            see(hider, hider == prey);
            shine(hider);
            light(hider);
        }
    }

    private static int close(Hider hider, Collection<Hider> all, double blocks) {
        return (int) all.stream().filter(other -> other != hider && other.distance(hider.at) <= blocks).count();
    }

    private double crowd(int others) {
        return range(Sense.GROUPS) > 0 ? 1 + LOUDER * Math.min(others, MOST_OTHERS) : 1;
    }

    /** How close something is, from 0 where it cannot be noticed any more to 1 right next to it. */
    static double near(double distance, double range) {
        return range <= 0 ? 0 : Math.clamp(1 - distance / range, 0, 1);
    }

    /** It notices something of somebody themselves, and not only of what they have left behind. */
    private void notice(Hider hider, Sense why, double more, double most) {
        hider.noticedAt = age;
        attention.notice(hider.id, why, hider.at.getX(), hider.at.getY(), hider.at.getZ(), more, Math.min(1, most));
    }

    // ---- Hearing ----

    /** Something that goes on and on. @param more how much surer it gets each time when it is right next to it @param most and how sure at most */
    private void listen(Hider hider, Sense why, double range, double more, double most) {
        double near = near(giant.distance(hider.at), range * (hider.under ? mode.config().number(BloodSetting.CAVES_LOUD) : 1));
        if (near > 0) notice(hider, why, more * (0.2 + 0.8 * near), most * (0.35 + 0.9 * near));
    }

    /**
     * Somebody makes a noise once.
     *
     * @param blocks from how far away it can be heard outside, before anything else is taken into account
     * @param tells  how much it tells at most
     * @return whether it has heard that
     */
    boolean hear(Hider hider, Collection<Hider> all, Sense why, double blocks, double tells) {
        if (hider.safe || !giant.isUp() || giant.isDead()) return false;
        double range = blocks * sharp * crowd(close(hider, all, CLOSE)) * (hider.under ? mode.config().number(BloodSetting.CAVES_LOUD) : 1);
        double near = near(giant.distance(hider.at), range);
        if (near <= 0) return false;
        notice(hider, why, tells * (0.35 + 0.65 * near), tells * (0.45 + 0.7 * near));
        return true;
    }

    // ---- Smelling ----

    private void smell(Hider hider) {
        double range = range(Sense.BLOOD);
        if (range <= 0) return;
        double health = health(hider);
        if (health > UNHURT) return;
        double near = near(giant.distance(hider.at), range * (1 - health));
        if (near > 0) notice(hider, Sense.BLOOD, 0.02 + 0.06 * near, 0.45 + 0.45 * near);
    }

    /** How much of their health somebody has left, from 0 to 1. */
    private static double health(Hider hider) {
        AttributeInstance most = hider.player.getAttribute(Attribute.MAX_HEALTH);
        return most == null || most.getValue() <= 0 ? 1 : hider.player.getHealth() / most.getValue();
    }

    // ---- Seeing ----

    private void see(Hider hider, boolean prey) {
        double before = hider.seen, share = range(Sense.SIGHT) <= 0 ? 0 : sees(hider, prey);
        if (share <= 0) {
            hider.seen = Math.max(0, hider.seen - SECONDS / FORGETS);
            return;
        }
        hider.seenAt = age;
        hider.seen = Math.min(1, hider.seen + share * SECONDS);
        if (hider.seen >= 1) notice(hider, Sense.SIGHT, 1, 1);
        else if (hider.seen >= HALF) notice(hider, Sense.SIGHT, 0.1, HALF);
        // It lets them know that they have been a little careless
        if (before < HALF && hider.seen >= HALF && !prey) giant.clicks(hider.player.getEyeLocation());
    }

    /** How well it sees somebody right now: how much of what it needs to see in all it sees in a second, or 0 for nothing. */
    private double sees(Hider hider, boolean prey) {
        Location head = hider.player.getEyeLocation();
        double far = eyes.distance(head), range = range(Sense.SIGHT) * (prey ? KNOWN : 1);
        boolean beside = giant.distance(hider.at) <= BESIDE;
        // Whoever goes into a bush right in front of it is not hidden
        if (hider.hidden && age - hider.seenAt > LOOKED_AWAY) {
            if (giant.distance(hider.at) > HIDDEN) return 0;
        } else {
            range *= DARK + (1 - DARK) * brightness(head) / 15;
            if (hider.sneaks) range *= SNEAKING;
            if (hider.player.isInvisible()) range *= INVISIBLE;
            if (far > range && !beside) return 0;
        }
        double aside = Sight.aside(eyes.getX(), eyes.getZ(), eyes.getYaw(), head.getX(), head.getZ());
        double clear = aside <= AHEAD ? 1 : aside <= ASIDE || beside ? 0.5 : 0;
        if (clear > 0) clear *= shows(hider, head);
        if (clear < Sight.NOTHING) return 0;
        return clear / (QUICK + (SLOW - QUICK) * Math.min(1, far / range));
    }

    /** How much can be seen of somebody, from 0 to 1: their head, their middle or their feet, whatever shows the most. */
    private double shows(Hider hider, Location head) {
        double feet = hider.at.getY() + 0.2;
        double shows = through(head.getX(), head.getY(), head.getZ());
        if (shows < 1) shows = Math.max(shows, through(head.getX(), (head.getY() + feet) / 2, head.getZ()));
        return shows < 1 ? Math.max(shows, through(head.getX(), feet, head.getZ())) : shows;
    }

    /** How much of what is somewhere gets to its eyes. */
    private double through(double x, double y, double z) {
        return through(eyes, x, y, z);
    }

    /** How much can be seen of a place from another one, from 0 to 1. */
    double through(Location from, double x, double y, double z) {
        return Sight.through((bx, by, bz) -> Sight.cover(land.state(bx, by, bz)), from.getX(), from.getY(), from.getZ(), x, y, z);
    }

    /** How bright it is there right now, from 0 to 15. */
    private int brightness(Location at) {
        return land.level.getMaxLocalRawBrightness(new BlockPos(at.getBlockX(), at.getBlockY(), at.getBlockZ()));
    }

    /** Is it looking more or less that way? */
    private boolean faces(Location at) {
        return Sight.aside(eyes.getX(), eyes.getZ(), eyes.getYaw(), at.getX(), at.getZ()) <= ROUGHLY;
    }

    private void shine(Hider hider) {
        double range = range(Sense.SHINE);
        // Only the light of the moon makes it shine
        if (range <= 0 || hider.roofed || hider.hidden) return;
        range *= shiny(hider) / 4.0;
        Location head = hider.player.getEyeLocation();
        double near = near(eyes.distance(head), range);
        if (near <= 0 || !faces(head) || shows(hider, head) < GLOWS) return;
        notice(hider, Sense.SHINE, 0.04 + 0.06 * near, 0.5 + 0.4 * near);
    }

    /** How many pieces of what somebody wears shine. */
    private static int shiny(Hider hider) {
        EntityEquipment wears = hider.player.getEquipment();
        ItemStack[] armor = wears == null ? null : wears.getArmorContents();
        if (armor == null) return 0;
        int shiny = 0;
        for (ItemStack piece : armor) if (piece != null && !piece.isEmpty() && shines(piece)) shiny++;
        return shiny;
    }

    private static boolean shines(ItemStack piece) {
        Material what = piece.getType();
        return !piece.getEnchantments().isEmpty() || SHINY.stream().anyMatch(what.name()::startsWith);
    }

    private void light(Hider hider) {
        double range = range(Sense.LIGHTS);
        if (range <= 0) return;
        Location head = hider.player.getEyeLocation();
        if (eyes.distance(head) > range || !faces(head)) return;
        if (land.level.getBrightness(LightLayer.BLOCK, new BlockPos(head.getBlockX(), head.getBlockY(), head.getBlockZ())) < LIT) return;
        for (double[] off : AROUND) {
            if (through(head.getX() + off[0], head.getY() + off[1], head.getZ() + off[2]) < GLOWS) continue;
            // The light is there, but whoever it belongs to may be anywhere around it
            attention.notice(hider.id, Sense.LIGHTS, hider.at.getX(), hider.at.getY(), hider.at.getZ(), 0.025, 0.5);
            return;
        }
    }
}
