package com.blockforge.chaoscraft.api.sky;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClock;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.craftbukkit.CraftWorld;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Moves the sun and the moon. The world's own clock runs at the speed the round needs, so they glide in every
 * player's game by themselves. What time and weather it was before is kept on disk until it is put back,
 * so a crash in the middle of a round does not leave the world with a strange clock.
 */
public final class SkyClock {
    /** A day of the world, in ticks. */
    public static final int DAY = 24_000;
    /** The moon is full on every eighth night. */
    private static final int MOONS = 8;
    /** Further off than this many ticks of world time and the clock is put right. */
    private static final int SLACK = 6;
    private static final int CHECK_TICKS = 20;

    /** What the mode is called in the log. */
    private final String mode;
    private final File memory;
    private final Logger log;
    private World world;
    private long day;
    private double speed;
    private boolean paused;
    private int age;
    private boolean cloudy;

    /**
     * @param mode   what it is called in the log
     * @param folder where it keeps what the sky was like
     */
    public SkyClock(String mode, File folder, Logger log) {
        this.mode = mode;
        this.memory = new File(folder, "sky-before.yml");
        this.log = log;
    }

    /** Takes over the sky of a world. */
    public void begin(World world) {
        recover();
        this.world = world;
        this.day = world.getFullTime() - Math.floorMod(world.getFullTime(), DAY);
        remember();
        world.setGameRule(GameRules.ADVANCE_TIME, true);
        speed = 0;
        paused = false;
        cloudy = false;
        age = 0;
        clearWeather();
    }

    /** Goes on to the next night with a full moon, unless it is one already. */
    public void fullMoon() {
        day += (long) DAY * Math.floorMod(-(day / DAY), MOONS);
    }

    /**
     * Keeps the sun where it should be.
     *
     * @param time  the world's time it should be, more than 24000 for the day after
     * @param speed how much that grows each tick, 0 to stand still
     */
    public void follow(double time, double speed) {
        if (world == null) return;
        boolean check = age++ % CHECK_TICKS == 0;
        boolean changed = speed != this.speed;
        if (changed) turn(speed);
        if (check) clearWeather();
        if (!check && !changed) return;
        long wanted = day + Math.round(time);
        if (Math.abs(world.getFullTime() - wanted) > (speed == 0 ? 1 : SLACK)) world.setFullTime(wanted);
    }

    private void turn(double speed) {
        this.speed = speed;
        ServerLevel level = level();
        Holder<WorldClock> clock = clock(level);
        if (clock == null) return;
        if (paused != (speed <= 0)) {
            paused = speed <= 0;
            level.clockManager().setPaused(clock, paused);
        }
        // The server only takes a speed above zero
        if (speed > 0) level.clockManager().setRate(clock, (float) speed);
    }

    /** Thick cloud hides the sun; the biome has no rain, so nothing falls from it. */
    public void cloudy(boolean cloudy) {
        this.cloudy = cloudy;
        if (world != null) clearWeather();
    }

    public boolean isCloudy() {
        return cloudy;
    }

    private void clearWeather() {
        if (world.hasStorm() != cloudy) world.setStorm(cloudy);
        if (world.isThundering()) world.setThundering(false);
        // Longer than any round, so the server does not change it back
        world.setWeatherDuration(DAY * 4);
    }

    /** Degrees the sun is past its highest point: -90 at sunrise, 0 at noon, 90 at sunset. */
    public double angle() {
        if (world == null) return 0;
        double degrees = level().environmentAttributes().getDimensionValue(EnvironmentAttributes.SUN_ANGLE);
        return Math.IEEEremainder(degrees, 360);
    }

    /** Gives the sky back as it was. */
    public void end() {
        if (world == null) return;
        world = null;
        cloudy = false;
        recover();
    }

    // ---- What it was like before ----

    private void remember() {
        YamlConfiguration before = new YamlConfiguration();
        before.set("world", world.getName());
        before.set("time", world.getFullTime());
        before.set("advance-time", world.getGameRuleValue(GameRules.ADVANCE_TIME));
        before.set("storm", world.hasStorm());
        before.set("thunder", world.isThundering());
        before.set("weather-ticks", world.getWeatherDuration());
        ServerLevel level = level();
        Holder<WorldClock> clock = clock(level);
        if (clock != null) {
            var state = level.clockManager().packState().clocks().get(clock);
            if (state != null) {
                before.set("speed", (double) state.rate());
                before.set("paused", state.paused());
            }
        }
        try {
            before.save(memory);
        } catch (IOException e) {
            log.log(Level.WARNING, "[" + mode + "] Could not write down what the sky was like", e);
        }
    }

    /** Puts the sky back that was written down, if there is one. Also after a crash. */
    public void recover() {
        if (!memory.exists()) return;
        YamlConfiguration before = YamlConfiguration.loadConfiguration(memory);
        World was = Bukkit.getWorld(before.getString("world", ""));
        if (was == null) return;
        ServerLevel level = ((CraftWorld) was).getHandle();
        Holder<WorldClock> clock = clock(level);
        if (clock != null) {
            level.clockManager().setRate(clock, (float) Math.max(0.01, before.getDouble("speed", 1)));
            level.clockManager().setPaused(clock, before.getBoolean("paused", false));
        }
        was.setFullTime(before.getLong("time", was.getFullTime()));
        was.setGameRule(GameRules.ADVANCE_TIME, before.getBoolean("advance-time", true));
        was.setStorm(before.getBoolean("storm", false));
        was.setThundering(before.getBoolean("thunder", false));
        was.setWeatherDuration(before.getInt("weather-ticks", DAY));
        if (!memory.delete()) log.warning("[" + mode + "] Could not remove " + memory.getName());
    }

    private ServerLevel level() {
        return ((CraftWorld) world).getHandle();
    }

    private static Holder<WorldClock> clock(ServerLevel level) {
        return level.dimensionType().defaultClock().orElse(null);
    }
}
