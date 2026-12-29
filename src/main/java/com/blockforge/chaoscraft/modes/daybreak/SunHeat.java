package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Hot;
import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Stuff;
import com.blockforge.chaoscraft.modes.daybreak.HeatMap.Watcher;
import net.minecraft.core.BlockPos;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

/** Lets the sun burn the land: goes over all it can see once a second, shows the cracks and drops the ash. */
final class SunHeat implements HeatMap.Fate {
    /** One look over everything the sun can see is spread over this many ticks. */
    static final int PASS_TICKS = 20;
    private static final int EFFECTS_PER_TICK = 5;
    /** A game forgets cracks after 20 seconds, so they are sent again before that. */
    private static final int REMIND_PASSES = 14;
    private static final double CRACKS_SEEN_FROM = 48;
    private static final int CRACKS_PER_PASS = 400;
    /** Far from the ids of real entities, which count up from zero. */
    private static final int CRACK_IDS = -20_000_000;

    private final Land land;
    private final HeatMap heat;
    private int tick;
    private int passes;
    private int effects;
    private int cracksSent;
    private boolean underWay;
    private int burned;

    SunHeat(Land land) {
        this.land = land;
        this.heat = new HeatMap(land, this);
    }

    HeatMap map() {
        return heat;
    }

    /** How many blocks have turned to ash. */
    int burned() {
        return burned;
    }

    /**
     * One tick of sun.
     *
     * @param way      the way to the sun
     * @param strength how strong it is, 0 when it cannot be seen
     * @param watchers who it is after, only asked for when a new pass begins
     */
    void tick(Vector way, double strength, java.util.function.Supplier<List<Watcher>> watchers, HeatMap.Rules rules) {
        effects = 0;
        if (tick % PASS_TICKS == 0) {
            if (underWay) finish();
            List<Watcher> who = strength > 0 ? watchers.get() : List.of();
            heat.begin(way.getX(), way.getY(), who, PASS_TICKS / 20.0, strength, rules, PASS_TICKS);
            underWay = true;
        }
        tick++;
        heat.run();
    }

    private void finish() {
        cracksSent = 0;
        heat.finish();
        if (++passes % REMIND_PASSES == 0) {
            for (Hot block : heat.hot()) {
                if (block.stage() >= 0) cracked(block, block.stage());
            }
        }
    }

    @Override
    public void cracked(Hot block, int stage) {
        if (cracksSent >= CRACKS_PER_PASS && stage >= 0) return;
        cracksSent++;
        Location at = new Location(land.world, block.x, block.y, block.z);
        // The server makes 0 to 9 out of this again; exactly 0 takes the cracks away
        float shown = stage < 0 ? 0 : Math.max(0.01f, (stage + 0.5f) / 9.5f);
        for (Player player : land.world.getPlayers()) {
            if (player.getLocation().distanceSquared(at) > CRACKS_SEEN_FROM * CRACKS_SEEN_FROM) continue;
            player.sendBlockDamage(at, Math.min(1, shown), CRACK_IDS - block.id);
        }
    }

    @Override
    public void burned(int x, int y, int z, Stuff stuff) {
        World world = land.world;
        BlockData was = world.getBlockData(x, y, z);
        if (!land.burn(new BlockPos(x, y, z))) return;
        burned++;
        if (effects++ >= EFFECTS_PER_TICK) return;
        Location middle = new Location(world, x + 0.5, y + 0.5, z + 0.5);
        world.spawnParticle(Particle.BLOCK, middle, 14, 0.3, 0.3, 0.3, 0, was);
        world.spawnParticle(Particle.WHITE_ASH, middle, 12, 0.4, 0.4, 0.4, 0);
        world.spawnParticle(Particle.SMOKE, middle, 5, 0.3, 0.3, 0.3, 0.01);
        world.playSound(middle, was.getSoundGroup().getBreakSound(), SoundCategory.BLOCKS, 0.7f, 0.6f);
        if (effects == 1) world.playSound(middle, Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.25f, 0.7f);
    }

    /** How much of the sun reaches a spot, 0 to 1. Glass lets {@code throughGlass} of it through. */
    double light(double x, double y, double z, Vector way, double throughGlass) {
        if (way.getY() < 0.03) return 0;
        int slice = (int) Math.floor(z);
        if (land.cloudy(x * way.getY() - y * way.getX(), slice)) return 0;
        double light = 1;
        // Lines only go away from the sun, so begin above it all and come down to here
        double far = Math.min(HeatMap.REACH, (roof(x, way, slice) + 1 - y) / way.getY());
        if (far <= 0) return 1;
        HeatMap.Line line = new HeatMap.Line(x + way.getX() * far, y + way.getY() * far, way.getX(), way.getY());
        if (!land.open(line.x, line.y, slice)) return 0;
        int endX = (int) Math.floor(x), endY = (int) Math.floor(y);
        for (; line.gone < far && !(line.x == endX && line.y == endY); line.step()) {
            Stuff stuff = land.at(line.x, line.y, slice);
            if (stuff == null || stuff.keeps() && heat.through(line.x, line.y, slice)) continue;
            if (!stuff.glass()) return 0;
            light *= throughGlass;
            if (light < 0.02) return 0;
        }
        return light;
    }

    /** How much daylight gets to a spot, 0 to 1, on whatever side the sun is. In the shadow of an ash cloud there is none. */
    double daylight(double x, double y, double z, Vector way, double throughGlass) {
        if (way.getY() <= 0 || land.cloudy(x * way.getY() - y * way.getX(), (int) Math.floor(z))) return 0;
        return Daylight.at(land, heat, x, y, z, throughGlass);
    }

    /**
     * What keeps the sun off a spot.
     *
     * @param far how far its sunny side is from the spot, on the way to the sun
     */
    record Shade(int x, int y, int z, double far, Stuff stuff) {}

    /** The outermost block between a spot and the sun, or null when the sun is on it. Clouds do not count. */
    Shade shade(double x, double y, double z, Vector way) {
        if (way.getY() < 0.03) return null;
        int slice = (int) Math.floor(z);
        double far = Math.min(HeatMap.REACH, (roof(x, way, slice) + 1 - y) / way.getY());
        if (far <= 0) return null;
        HeatMap.Line line = new HeatMap.Line(x + way.getX() * far, y + way.getY() * far, way.getX(), way.getY());
        int endX = (int) Math.floor(x), endY = (int) Math.floor(y);
        for (; line.gone < far && !(line.x == endX && line.y == endY); line.step()) {
            Stuff stuff = land.at(line.x, line.y, slice);
            if (stuff == null || stuff.keeps() && heat.through(line.x, line.y, slice)) continue;
            return new Shade(line.x, line.y, slice, far - line.gone, stuff);
        }
        return null;
    }

    /** How many blocks of the land are between a spot and the sun; endless when it is further in than the sun gets. */
    int landOver(double x, double y, double z, Vector way) {
        return between(x, y, z, way, true);
    }

    /** How many blocks of any kind are between a spot and the sun. */
    int wall(double x, double y, double z, Vector way) {
        return between(x, y, z, way, false);
    }

    private int between(double x, double y, double z, Vector way, boolean onlyLand) {
        if (way.getY() < 0.03) return 0;
        int slice = (int) Math.floor(z);
        double far = Math.min(HeatMap.REACH, (roof(x, way, slice) + 1 - y) / way.getY());
        if (far <= 0) return 0;
        HeatMap.Line line = new HeatMap.Line(x + way.getX() * far, y + way.getY() * far, way.getX(), way.getY());
        if (!land.open(line.x, line.y, slice)) return Integer.MAX_VALUE;
        int blocks = 0, endX = (int) Math.floor(x), endY = (int) Math.floor(y);
        for (; line.gone < far && !(line.x == endX && line.y == endY); line.step()) {
            Stuff stuff = land.at(line.x, line.y, slice);
            if (stuff != null && (!onlyLand || stuff.rock() && !land.placed(line.x, line.y, slice))) blocks++;
        }
        return blocks;
    }

    /** Someone in a cave feels the sun coming through the mountain: it rumbles, and dust falls from the roof. */
    void rumble(Player player, Vector way) {
        Location middle = player.getLocation().add(0, player.getHeight() / 2, 0);
        int over = landOver(middle.getX(), middle.getY(), middle.getZ(), way);
        if (over <= HeatMap.THICK || over == Integer.MAX_VALUE) return;
        float near = (float) Math.clamp(1.2 - over / 60.0, 0.3, 1);
        player.playSound(middle.clone().add(way.clone().multiply(6)), Sound.BLOCK_DEEPSLATE_BREAK, SoundCategory.AMBIENT, near, 0.5f);
        player.playSound(middle.clone().add(way.clone().multiply(8)), Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.AMBIENT, near * 0.35f, 0.5f);
        for (int i = 0; i < 4; i++) {
            Location at = middle.clone().add(Math.random() * 8 - 4, 0, Math.random() * 8 - 4);
            for (int up = 0; up < 10 && at.getBlock().isPassable(); up++) at.add(0, 1, 0);
            var roof = at.getBlock();
            if (roof.isPassable()) continue;
            at.setY(roof.getY() - 0.1);
            player.spawnParticle(Particle.FALLING_DUST, at, 6, 0.4, 0, 0.4, 0, roof.getBlockData());
        }
    }

    private int roof(double x, Vector way, int z) {
        double other = x + way.getX() * HeatMap.REACH;
        int highest = Integer.MIN_VALUE;
        for (int cx = (int) Math.floor(Math.min(x, other)) >> 4; cx <= (int) Math.floor(Math.max(x, other)) >> 4; cx++) {
            highest = Math.max(highest, land.highest(cx, z >> 4));
        }
        return highest;
    }

    void end() {
        cracksSent = 0;
        heat.clear();
    }
}
