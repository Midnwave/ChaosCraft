package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** What the giant hears, sees and smells by itself, a few times a second, and how much each of that tells it. */
final class Senses {
    /** It looks and listens again after so many ticks. */
    static final int EVERY = 5;
    private static final double SECONDS = EVERY / 20.0;

    /** For shining and light it does not have to look quite as closely, in degrees to each side. */
    private static final double ROUGHLY = 100;
    /** How much of the light around somebody has to get to the giant. */
    private static final double GLOWS = 0.3;
    /** Where some of that could get out, in blocks from their head. */
    private static final double[][] AROUND = {{0, 0, 0}, {0, 2.5, 0}, {3, 0.5, 0}, {-3, 0.5, 0}, {0, 0.5, 3}, {0, 0.5, -3}};
    private static final Set<String> SHINY = Set.of("IRON_", "GOLDEN_", "DIAMOND_", "COPPER_", "CHAINMAIL_");
    /** That does not shine, but it clinks like the others. */
    private static final String DULL = "NETHERITE_";

    /** While it only begins to look at somebody it gets this much surer each time. */
    private static final double GLANCES = 0.1;
    /** The same noise once more makes it so much surer than it was after the first one, at the end of its distance and right next to it. */
    private static final double AGAIN_FAR = 0.1, AGAIN_CLOSE = 0.15;
    /** What is left at the end of the distance: how fast blood and shining armor make it surer, and how sure at most. */
    static final double BLOOD_FAR = 0.25, BLOOD_FAR_MOST = 0.5, SHINE_FAR = 0.4, SHINE_FAR_MOST = 5 / 9.0;

    /**
     * How fast and how sure something can make it that goes on and on, like steps.
     *
     * @param slower at the end of what it hears that takes so many times as long
     * @param within only when it is within so much of that distance it can be sure enough to come
     * @param edge   how sure it can be at the end of it
     * @param comes  and how sure it has to be to come
     */
    record Hearing(double slower, double within, double edge, double comes) {
        static Hearing of(ToDoubleFunction<BloodSetting> says) {
            return new Hearing(says.applyAsDouble(BloodSetting.NOTICES_SLOWER), says.applyAsDouble(BloodSetting.NOTICES_WITHIN),
                    says.applyAsDouble(BloodSetting.NOTICES_EDGE), says.applyAsDouble(BloodSetting.SURE_COMES));
        }

        /** How much of its speed is left. @param near from 0 at the end of what it hears to 1 right next to it */
        double speed(double near) {
            return part(1 / slower, near);
        }

        /** How sure it can be at most. */
        double most(double near) {
            return edge + (Math.max(edge, comes) - edge) * near / Math.max(0.01, 1 - within);
        }
    }

    private final BloodNightMode mode;
    private final Giant giant;
    private final Attention attention;
    private final Terrain land;
    private double sharp = 1;
    private int age;
    private Location eyes;
    private Hearing hearing;

    Senses(BloodNightMode mode, Giant giant, Attention attention) {
        this.mode = mode;
        this.giant = giant;
        this.attention = attention;
        this.land = mode.land();
    }

    private double number(BloodSetting setting) {
        return mode.config().number(setting);
    }

    /** From how far away something works right now, or 0 when it is off. */
    double range(Sense sense) {
        return number(sense.setting) * sharp;
    }

    /** How much further it reaches right now than at the start. */
    double sharp() {
        return sharp;
    }

    /** Is it there to notice anything? */
    boolean isAwake() {
        return giant.isUp() && !giant.isDead();
    }

    /** So many times less well a bush or a cave hides somebody after it has found them in one so often. */
    double learned(int found) {
        return Math.min(Math.pow(number(BloodSetting.HIDES_LEARNS), found), number(BloodSetting.HIDES_MOST));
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
        if (!isAwake()) return;
        eyes = giant.eyes();
        hearing = Hearing.of(this::number);
        int many = mode.config().whole(BloodSetting.GROUP_FROM);
        for (Hider hider : hiders) {
            if (hider.safe) continue;
            listen(hider, Sense.STEPS, range(Sense.STEPS) * hider.loud(mode.config()) * crowd(hider, hiders), 1 / number(hider.rushes() ? BloodSetting.NOTICES_RUNNING : BloodSetting.NOTICES_WALKING), 1);
            listen(hider, Sense.HEART, range(Sense.HEART) * hider.tired, number(BloodSetting.TIRED_SURER), number(BloodSetting.TIRED_TELLS));
            int group = 1 + close(hider, hiders, number(BloodSetting.GROUP_BLOCKS));
            if (group >= many) listen(hider, Sense.GROUPS, range(Sense.GROUPS) * group / many, number(BloodSetting.GROUP_SURER), number(BloodSetting.GROUP_TELLS));
            bleed(hider);
            see(hider, hider == prey);
            shine(hider);
            light(hider);
        }
    }

    private static int close(Hider hider, Collection<Hider> all, double blocks) {
        return (int) all.stream().filter(other -> other != hider && other.distance(hider.at) <= blocks).count();
    }

    /** How much louder somebody is because they are not alone. */
    private double crowd(Hider hider, Collection<Hider> all) {
        if (range(Sense.GROUPS) <= 0) return 1;
        return 1 + number(BloodSetting.COMPANY_LOUDER) * Math.min(close(hider, all, number(BloodSetting.COMPANY_BLOCKS)), mode.config().whole(BloodSetting.COMPANY_MOST));
    }

    /** How close something is, from 0 where it cannot be noticed any more to 1 right next to it. */
    static double near(double distance, double range) {
        return range <= 0 ? 0 : Math.clamp(1 - distance / range, 0, 1);
    }

    /** What is left of something there: so much at the end of its distance, and all of it right next to it. */
    static double part(double end, double near) {
        return end + (1 - end) * near;
    }

    /** It notices something of somebody themselves, and not only of what they have left behind. */
    private void notice(Hider hider, Sense why, double more, double most) {
        hider.noticedAt = age;
        attention.notice(hider.id, why, hider.at.getX(), hider.at.getY(), hider.at.getZ(), more, Math.min(1, most));
    }

    // ---- Hearing ----

    /**
     * Something of somebody can be heard that goes on and on.
     *
     * @param surer how much surer it gets each second when it is right next to it
     * @param most  and how sure at most, next to steps
     * @return whether it hears that
     */
    boolean listen(Hider hider, Sense why, double range, double surer, double most) {
        double near = isAwake() ? near(giant.distance(hider.at), range * depth(hider)) : 0;
        if (near > 0) notice(hider, why, surer * SECONDS * hearing.speed(near), most * hearing.most(near));
        return near > 0;
    }

    /** From how many times as far somebody can be heard because of where they are. */
    private double depth(Hider hider) {
        return hider.under ? number(BloodSetting.CAVES_LOUD) : 1;
    }

    /**
     * Somebody makes a noise once.
     *
     * @param blocks from how far away it can be heard outside, before anything else is taken into account
     * @param tells  how much it tells at most
     * @return whether it has heard that
     */
    boolean hear(Hider hider, Collection<Hider> all, Sense why, double blocks, double tells) {
        if (hider.safe || !isAwake()) return false;
        double near = near(giant.distance(hider.at), blocks * sharp * crowd(hider, all) * depth(hider));
        if (near <= 0) return false;
        double once = part(number(BloodSetting.NOISES_FAR), near);
        notice(hider, why, tells * once, tells * again(once, near));
        return true;
    }

    /** How sure the same noise can make it in the end. @param once and how sure the first one does */
    static double again(double once, double near) {
        return once + AGAIN_FAR + (AGAIN_CLOSE - AGAIN_FAR) * near;
    }

    // ---- Smelling ----

    /**
     * Something of somebody can be smelled.
     *
     * @param surer how much surer that makes it each second when it is right next to it
     * @param most  and how sure at most
     * @return whether it smells that
     */
    boolean smell(Hider hider, Sense why, double range, double surer, double most) {
        double near = isAwake() ? near(giant.distance(hider.at), range) : 0;
        if (near > 0) notice(hider, why, surer * SECONDS * part(BLOOD_FAR, near), most * part(BLOOD_FAR_MOST, near));
        return near > 0;
    }

    private void bleed(Hider hider) {
        double range = range(Sense.BLOOD);
        if (range <= 0) return;
        double health = health(hider.player);
        if (health <= number(BloodSetting.BLOOD_BELOW)) smell(hider, Sense.BLOOD, range * (1 - health), number(BloodSetting.BLOOD_SURER), number(BloodSetting.BLOOD_MOST));
    }

    /** How much of their health somebody has left, from 0 to 1. */
    static double health(Player player) {
        AttributeInstance most = player.getAttribute(Attribute.MAX_HEALTH);
        return most == null || most.getValue() <= 0 ? 1 : Math.clamp(player.getHealth() / most.getValue(), 0, 1);
    }

    // ---- Seeing ----

    private void see(Hider hider, boolean prey) {
        double before = hider.seen, share = range(Sense.SIGHT) <= 0 ? 0 : sees(hider, prey), looks = number(BloodSetting.SIGHT_CLICKS);
        if (share <= 0) {
            hider.seen = Math.max(0, hider.seen - SECONDS / number(BloodSetting.SIGHT_FORGETS));
            return;
        }
        hider.seenAt = age;
        hider.seen = Math.min(1, hider.seen + share * SECONDS);
        if (hider.seen >= 1) notice(hider, Sense.SIGHT, 1, 1);
        else if (hider.seen >= looks) notice(hider, Sense.SIGHT, GLANCES, looks);
        // It lets them know that they have been a little careless
        if (looks < 1 && before < looks && hider.seen >= looks && !prey) giant.clicks(hider.player.getEyeLocation());
    }

    /** How well it sees somebody right now: how much of what it needs to see in all it sees in a second, or 0 for nothing. */
    private double sees(Hider hider, boolean prey) {
        Location head = hider.player.getEyeLocation();
        double far = eyes.distance(head), range = range(Sense.SIGHT) * (prey ? number(BloodSetting.SIGHT_AFTER) : 1);
        boolean beside = giant.distance(hider.at) <= number(BloodSetting.SIGHT_BESIDE);
        // Whoever goes into a bush right in front of it is not hidden
        if (hider.hidden && age - hider.seenAt > mode.config().ticks(BloodSetting.SIGHT_WATCHED)) {
            if (giant.distance(hider.at) > number(BloodSetting.SIGHT_HIDDEN) * learned(hider.bushes)) return 0;
        } else {
            range *= part(1 / number(BloodSetting.SIGHT_DARK), brightness(head) / 15.0);
            if (hider.sneaks) range *= number(BloodSetting.SIGHT_SNEAKING);
            if (hider.player.isInvisible()) range *= number(BloodSetting.SIGHT_INVISIBLE);
            if (far > range && !beside) return 0;
        }
        double aside = Sight.aside(eyes.getX(), eyes.getZ(), eyes.getYaw(), head.getX(), head.getZ());
        double clear = aside <= number(BloodSetting.SIGHT_AHEAD) ? 1 : aside <= number(BloodSetting.SIGHT_ASIDE) || beside ? 1 / number(BloodSetting.SIGHT_CORNER) : 0;
        if (clear > 0) clear *= shows(hider, head);
        if (clear < Sight.NOTHING) return 0;
        return clear / looks(number(BloodSetting.SIGHT_CLOSE_SECONDS), number(BloodSetting.SIGHT_FAR_SECONDS), range <= 0 ? 1 : far / range);
    }

    /** For how many seconds it has to see somebody. @param close right in front of it @param end and at the end of what it sees @param way how much of the way to that they are away */
    static double looks(double close, double end, double way) {
        return close + (end - close) * Math.min(1, way);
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
        return Sight.through(land, from, x, y, z);
    }

    /** How bright it is there right now, from 0 to 15. */
    private int brightness(Location at) {
        return land.level.getMaxLocalRawBrightness(new BlockPos(at.getBlockX(), at.getBlockY(), at.getBlockZ()));
    }

    /** Is it looking more or less that way? */
    private boolean faces(Location at) {
        return Sight.aside(eyes.getX(), eyes.getZ(), eyes.getYaw(), at.getX(), at.getZ()) <= ROUGHLY;
    }

    /** How close a place is that it looks at, from 0 when that is too far away or behind it to 1 right next to it. There can still be something in between. */
    double glances(Location at, double range) {
        if (range <= 0 || !isAwake()) return 0;
        double near = near(eyes.distance(at), range);
        return near > 0 && faces(at) ? near : 0;
    }

    /** Is there enough to see of somebody from where it is? */
    boolean shows(Hider hider) {
        return shows(hider, hider.player.getEyeLocation()) >= GLOWS;
    }

    /** It sees that something of somebody shines or moves. @param surer how much surer that makes it each second when it is right next to it @param most and how sure at most */
    void glint(Hider hider, Sense why, double near, double surer, double most) {
        notice(hider, why, surer * SECONDS * part(SHINE_FAR, near), most * part(SHINE_FAR_MOST, near));
    }

    private void shine(Hider hider) {
        double range = range(Sense.SHINE);
        // Only the light of the moon makes it shine
        if (range <= 0 || hider.roofed || hider.hidden) return;
        double near = glances(hider.player.getEyeLocation(), range * wears(hider, Senses::isShiny) / 4);
        if (near > 0 && shows(hider)) glint(hider, Sense.SHINE, near, number(BloodSetting.SHINE_SURER), number(BloodSetting.SHINE_MOST));
    }

    /** How many pieces of what somebody wears are like that. */
    static int wears(Hider hider, Predicate<ItemStack> like) {
        EntityEquipment wears = hider.player.getEquipment();
        ItemStack[] armor = wears == null ? null : wears.getArmorContents();
        if (armor == null) return 0;
        int many = 0;
        for (ItemStack piece : armor) if (piece != null && !piece.isEmpty() && like.test(piece)) many++;
        return many;
    }

    static boolean isShiny(ItemStack what) {
        return !what.getEnchantments().isEmpty() || shines(what.getType());
    }

    private static boolean shines(Material what) {
        return SHINY.stream().anyMatch(what.name()::startsWith);
    }

    /** Does it clink? */
    static boolean isMetal(ItemStack piece) {
        return shines(piece.getType()) || piece.getType().name().startsWith(DULL);
    }

    private void light(Hider hider) {
        double range = range(Sense.LIGHTS);
        if (range <= 0) return;
        Location head = hider.player.getEyeLocation();
        if (eyes.distance(head) > range || !faces(head)) return;
        if (land.level.getBrightness(LightLayer.BLOCK, new BlockPos(head.getBlockX(), head.getBlockY(), head.getBlockZ())) < mode.config().whole(BloodSetting.LIGHT_FROM)) return;
        for (double[] off : AROUND) {
            if (through(head.getX() + off[0], head.getY() + off[1], head.getZ() + off[2]) < GLOWS) continue;
            // The light is there, but whoever it belongs to may be anywhere around it
            attention.notice(hider.id, Sense.LIGHTS, hider.at.getX(), hider.at.getY(), hider.at.getZ(), number(BloodSetting.LIGHT_SURER) * SECONDS, number(BloodSetting.LIGHT_MOST));
            return;
        }
    }
}
