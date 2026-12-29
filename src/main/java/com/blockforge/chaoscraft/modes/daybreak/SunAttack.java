package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackConfig;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.combat.DamageForAll;
import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Something the sun does to one player and whoever is with them. Each kind has an answer of its own:
 * something solid in between, a repair from inside, a door held shut. They run until {@link #finish}.
 */
abstract class SunAttack extends AbstractAttack {
    static final String FILES = "modes/" + DaybreakMode.NAME + "/attacks";
    /** Not one of them runs longer than this, whatever happens. */
    private static final int LONGEST = 2400;
    /** Players this near to the one it is after are in it with them. */
    private static final double TOGETHER = 40;
    /** The tag on its fireworks: what they do is worked out here and not by the game. */
    static final String ROCKET = "chaoscraft_sun_rocket";
    static final Color GOLD = Color.fromRGB(0xFFC94A), FIRE = Color.fromRGB(0xFF7A1A), WHITE = Color.fromRGB(0xFFF6D8);

    protected final DaybreakMode mode;

    /** @param howTo what to do about it, for the panel and for coaching */
    protected SunAttack(DaybreakMode mode, String id, String howTo, int cooldownSeconds) {
        // Without a mode it can only be looked at
        super(mode == null ? null : mode.plugin(), new AttackConfig(id, AttackType.ENVIRONMENTAL, 1, FILES));
        this.mode = mode;
        config.setOptionsOnly(true);
        config.setDesignType(howTo);
        config.setCooldownTicks(cooldownSeconds * 20);
        config.setDurationTicks(LONGEST);
        // The circle that hurts belongs to the older attacks
        config.setDamage(0);
        config.setDamageRadius(0);
    }

    // ---- Settings ----

    /** It hurts: half hearts, or a share of health when staff pick that. */
    protected final void hurts(double amount, double percent) {
        config.defineOption("damage", amount, 0, Limit.NONE, "Damage of one hit (half hearts)");
        config.defineOption("damage-percent", percent, 0, Limit.NONE, "Damage of one hit (% of health)");
    }

    protected final double get(String option) {
        return config.getOption(option);
    }

    protected final int whole(String option) {
        return (int) Math.round(get(option));
    }

    /** A time to see it coming, longer or shorter by the difficulty. */
    protected static int warning(double ticks) {
        return (int) Math.round(ticks * Difficulty.of(DaybreakMode.NAME).get(Knob.WARNING));
    }

    /** How fast something moves, by the difficulty. */
    protected static double speed(double usual) {
        return usual * Difficulty.of(DaybreakMode.NAME).get(Knob.SPEED);
    }

    // ---- When ----

    /** Can it do anything to this player right now? */
    boolean possible(Player target) {
        return true;
    }

    /** Does it also reach someone deep in the land? The others need a roof, a wall or open ground to land on. */
    boolean findsCaves() {
        return false;
    }

    /** Nothing else may go on next to it. */
    boolean alone() {
        return false;
    }

    protected final void finish() {
        config.setDurationTicks(0);
    }

    /** The one it is after, or null when they are gone; then it is over. */
    protected final Player target() {
        Player target = getTargetPlayer();
        if (target != null && target.isOnline() && !target.isDead() && target.getWorld().equals(world())) return target;
        finish();
        return null;
    }

    /** Somebody hit or clicked something. @return whether it belongs to this */
    boolean touched(Player player, Entity entity) {
        return false;
    }

    /** Somebody hit a block. @return whether this did something with it */
    boolean struck(Player player, int x, int y, int z) {
        return false;
    }

    @Override
    protected void onCleanup() {
        // Everything it made is taken away with it
    }

    // ---- The world ----

    protected final World world() {
        return mode.land().world;
    }

    /** The world for its particles; while a film is made they are in it as well. */
    protected final World air() {
        SunFilm film = mode.film();
        return film == null ? world() : film.air();
    }

    /** The way to the sun. */
    protected final Vector way() {
        return mode.way();
    }

    /** Everyone it counts for: the one it is after and whoever is with them. */
    protected final List<Player> near(Player target) {
        Location at = target.getLocation();
        return players().stream().filter(player -> player.getLocation().distanceSquared(at) < TOGETHER * TOGETHER).toList();
    }

    /** On the ground at an x and z, or on the roof when there is one. Null where no land is loaded. */
    protected final Location ground(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        return mode.land().chunk(bx >> 4, bz >> 4) == null ? null : new Location(world(), x, mode.land().ground(bx, bz) + 1, z);
    }

    protected static Location middle(Player player) {
        return player.getLocation().add(0, player.getHeight() * 0.55, 0);
    }

    /** Is there a block that can crack and break? One with contents never does, and bedrock neither. */
    protected final boolean canCrack(int x, int y, int z) {
        var stuff = mode.land().at(x, y, z);
        return stuff != null && !stuff.keeps() && stuff.seconds() < Double.POSITIVE_INFINITY;
    }

    /** Is there nothing solid between two places? */
    protected final boolean clear(Location from, Location to) {
        Vector line = to.toVector().subtract(from.toVector());
        double far = line.length();
        return far < 0.01 || world().rayTraceBlocks(from, line, far, FluidCollisionMode.NEVER, true) == null;
    }

    /** Do walls keep the attacks out until they are broken? Staff can switch that off. */
    protected final boolean wallsHold() {
        return mode.getSunConfig().on(SunSetting.WALLS);
    }

    /** Can an attack get from one place to the other without breaking anything? */
    protected final boolean reaches(Location from, Location to) {
        return !wallsHold() || clear(from, to);
    }

    /**
     * Has this player closed themselves in? Then nothing may begin in there with them: it has to break a wall,
     * the roof or the floor first.
     */
    protected final boolean sealed(Player player) {
        return wallsHold() && mode.room(player).sealed();
    }

    /** What something that flies this way hits first, or null. */
    protected final RayTraceResult block(Location from, Vector along, double far) {
        return world().rayTraceBlocks(from, along, far, FluidCollisionMode.NEVER, true);
    }

    /** A place towards the sun where things can start from, as far off as the land is loaded. */
    protected final Location sunward(Location from, double far) {
        Vector way = way();
        for (double d = far; d > 12; d -= 6) {
            Location at = from.clone().add(way.clone().multiply(d));
            if (at.isChunkLoaded() && at.getBlock().isPassable()) return at;
        }
        return from.clone().add(way.clone().multiply(12));
    }

    // ---- Harm ----

    protected final void hurt(Player player, String death) {
        hurt(player, 1, death);
    }

    /** One hit. @param share of the damage in the settings */
    protected final void hurt(Player player, double share, String death) {
        if (mode.rehearsal() != null) mode.rehearsal().reached(player, getId());
        if (mode.film() != null) mode.film().hit();
        if (isExempt(player)) return;
        var damage = plugin.getChaosDamage();
        boolean percent = config.isPercentDamage();
        double size = DamageForAll.of(DaybreakMode.NAME, percent, get(percent ? "damage-percent" : "damage")).pick() * share
                * mode.grudge().hits(player);
        if (percent) damage.hurt(player, size * Difficulty.damage(DaybreakMode.NAME), 0.5, death);
        else damage.hurtFlat(player, size * Difficulty.flatDamage(DaybreakMode.NAME), 1, death);
    }

    /** Points of heat for a player; nothing when the difficulty has no harm in it. */
    protected final void heat(Player player, double points) {
        if (!isExempt(player) && Difficulty.damage(DaybreakMode.NAME) > 0) mode.meter().add(player, points);
    }

    // ---- What it looks like ----

    protected final void play(Location at, Sound sound, double volume, double pitch) {
        at.getWorld().playSound(at, sound, SoundCategory.HOSTILE, (float) volume, (float) pitch);
    }

    /** A straight row of dots. */
    protected final void line(Location from, Location to, Color color, float size, double gap) {
        Vector step = to.toVector().subtract(from.toVector());
        int dots = (int) Math.min(60, Math.ceil(step.length() / gap));
        if (dots == 0) return;
        step.multiply(1.0 / dots);
        Location at = from.clone();
        var dust = new Particle.DustOptions(color, size);
        for (int i = 0; i <= dots; i++, at.add(step)) air().spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust, true);
    }

    /** A ring of dots on the ground, or wherever its middle is. */
    protected final void ring(Location middle, double radius, Color color, float size) {
        int dots = (int) Math.clamp(radius * 5, 10, 48);
        double first = Math.random();
        var dust = new Particle.DustOptions(color, size);
        for (int i = 0; i < dots; i++) {
            double angle = 2 * Math.PI * (i + first) / dots;
            air().spawnParticle(Particle.DUST, middle.getX() + Math.cos(angle) * radius, middle.getY() + 0.15,
                    middle.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0, dust, true);
        }
    }

    /** A block of any size around its own middle, turned any way. */
    protected static Transformation cube(double size, Quaternionf turn) {
        Vector3f scale = new Vector3f((float) size);
        return new Transformation(turn.transform(new Vector3f(scale).mul(-0.5f)), new Quaternionf(turn), scale, new Quaternionf());
    }

    /** A block that is stretched into a rod along a line, from {@code start} on. */
    protected static Transformation rod(Vector along, double start, double length, double wide) {
        Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), along.toVector3f().normalize());
        Vector3f corner = turn.transform(new Vector3f((float) -wide / 2, (float) start, (float) -wide / 2));
        return new Transformation(corner, turn, new Vector3f((float) wide, (float) length, (float) wide), new Quaternionf());
    }

    protected final BlockDisplay show(Location at, Material block, Transformation shape, int glide) {
        BlockDisplay display = at.getWorld().spawn(at, BlockDisplay.class, shown -> {
            shown.setBlock(block.createBlockData());
            shown.setTransformation(shape);
            shown.setBrightness(new Display.Brightness(15, 15));
            shown.setTeleportDuration(glide);
            shown.setViewRange(3);
            shown.setPersistent(false);
            shown.addScoreboardTag("chaoscraft_display");
            shown.addScoreboardTag("cc:" + DaybreakMode.NAME);
        });
        spawnedEntities.add(display);
        return display;
    }

    protected static void reshape(BlockDisplay display, Transformation shape, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformation(shape);
    }

    /** A firework that flies straight on until it is told to go off. */
    protected final Firework firework(Location from, Vector way, FireworkEffect.Type shape) {
        Firework made = from.getWorld().spawn(from, Firework.class, firework -> {
            var meta = firework.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder().with(shape).withColor(GOLD, FIRE).withFade(Color.fromRGB(0x7A1C04))
                    .withTrail().build());
            firework.setFireworkMeta(meta);
            firework.setShotAtAngle(true);
            firework.setTicksToDetonate(110);
            firework.setVelocity(way);
            firework.setPersistent(false);
            firework.addScoreboardTag(ROCKET);
        });
        spawnedEntities.add(made);
        return made;
    }

    /** Something players can hit or click, seen by {@link #touched}. */
    protected final Interaction handle(Location at, double wide, double high) {
        Interaction handle = at.getWorld().spawn(at, Interaction.class, touch -> {
            touch.setInteractionWidth((float) wide);
            touch.setInteractionHeight((float) high);
            touch.setResponsive(true);
            touch.setPersistent(false);
            touch.addScoreboardTag("chaoscraft_display");
            touch.addScoreboardTag("cc:" + DaybreakMode.NAME);
        });
        spawnedEntities.add(handle);
        return handle;
    }

    protected final void drop(Entity entity) {
        if (entity == null) return;
        entity.remove();
        spawnedEntities.remove(entity);
    }

    protected final List<Player> players() {
        return mode.targets();
    }
}
