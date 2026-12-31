package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import com.blockforge.chaoscraft.modes.bloodnight.Beat.Squeeze;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Blood hearts that beat out in the open, never in caves. Whoever squeezes one between two of its beats gets it closer to
 * stopping, and at the wrong moment the giant hears it. Those that are left when the chase begins make it faster.
 */
final class Hearts {
    static final String MODEL = "cc_bn_heart";
    private static final String TAG = "chaoscraft_heart";
    /** How big one is, in blocks. */
    private static final double WIDE = 1.7, HIGH = 2.1;
    /** They come one after the other, so many ticks apart, and each time it looks for a place so often. */
    private static final int EVERY = 10, TRIES = 12;

    /** Ticks until one is all there, until it is gone after it has stopped, and until it can be squeezed wrong again. */
    static final int GROWS = 20, STOPS = 50, CALMS = 12;

    /** With each squeeze its beats sound this much higher. */
    private static final double HIGHER = 0.09;
    /** The red light over one glows for so many ticks. */
    private static final int GLOWS = 40;
    private static final Particle.DustOptions BLOOD = new Particle.DustOptions(Color.fromRGB(150, 0, 8), 1.8f);
    private static final Color LIGHT = Color.fromRGB(255, 20, 20);

    private static final class Heart {
        final Location at;
        final Growth growth;
        final Beat beat;
        int beats, squeezed;
        /** Ticks it still shows what was done to it, and until it is gone, or -1 while it still beats. */
        int busy, stops = -1;

        Heart(Location at, Growth growth, Beat beat) {
            this.at = at;
            this.growth = growth;
            this.beat = beat;
        }
    }

    private final Stealth stealth;
    private final BloodNightMode mode;
    private final BloodConfig config;
    private final List<Heart> hearts = new ArrayList<>();
    /** Who has squeezed one at the right moment. */
    private final Set<UUID> helped = new HashSet<>();
    private int age, missing;
    /** There was at least one that somebody could have helped with. */
    private boolean any;

    Hearts(Stealth stealth) {
        this.stealth = stealth;
        this.mode = stealth.mode();
        this.config = stealth.config();
        missing = config.whole(BloodSetting.HEARTS) + (int) (config.number(BloodSetting.HEARTS_EACH) * mode.playing().size());
    }

    void tick() {
        age++;
        if (missing > 0 && age % EVERY == 0 && mode.phase() == Phase.STEALTH) {
            Location at = place();
            if (at != null) {
                missing--;
                grow(at);
            }
        }
        for (Iterator<Heart> all = hearts.iterator(); all.hasNext(); ) {
            Heart heart = all.next();
            if (heart.stops == 0) {
                heart.growth.remove();
                all.remove();
            } else if (heart.stops > 0) {
                heart.stops--;
            } else {
                heart.busy--;
                if (heart.beat.tick()) beats(heart);
            }
        }
    }

    // ---- Where they grow ----

    /** Out in the open, not too close to anybody and not too far away from somebody. Null when it has not found any this time. */
    private Location place() {
        List<Hider> hiders = List.copyOf(stealth.hiders());
        if (hiders.isEmpty()) return null;
        Random random = stealth.random();
        double from = config.number(BloodSetting.HEART_FROM), to = Math.max(from, config.number(BloodSetting.HEART_TO)), apart = config.number(BloodSetting.HEART_APART);
        for (int i = 0; i < TRIES; i++) {
            Location middle = hiders.get(random.nextInt(hiders.size())).at;
            double angle = random.nextDouble() * 2 * Math.PI, far = from + random.nextDouble() * (to - from);
            int x = (int) Math.floor(middle.getX() + Math.cos(angle) * far), z = (int) Math.floor(middle.getZ() + Math.sin(angle) * far);
            int ground = stealth.land().ground(x, z);
            if (!isOpen(x, ground, z)) continue;
            Location at = new Location(mode.world(), x + 0.5, ground + 1, z + 0.5, random.nextFloat() * 360, 0);
            if (hiders.stream().anyMatch(hider -> hider.distance(at) < from) || hearts.stream().anyMatch(heart -> heart.at.distance(at) < apart)) continue;
            return at;
        }
        return null;
    }

    /** Is there firm ground with nothing but the sky above it? */
    private boolean isOpen(int x, int ground, int z) {
        Terrain land = stealth.land();
        BlockState floor = land.state(x, ground, z), above = land.state(x, ground + 1, z);
        if (floor == null || above == null || !floor.isCollisionShapeFullBlock(land.level, new BlockPos(x, ground, z))) return false;
        // A tree that hangs over it does not count as open
        if (land.top(x, z) > ground + 2 || !above.isAir() && !(above.getBlock() instanceof VegetationBlock)) return false;
        return Math.abs(land.ground(x + 1, z) - ground) <= 1 && Math.abs(land.ground(x - 1, z) - ground) <= 1
                && Math.abs(land.ground(x, z + 1) - ground) <= 1 && Math.abs(land.ground(x, z - 1) - ground) <= 1;
    }

    private void grow(Location at) {
        Growth growth = new Growth(mode, at, TAG, MODEL, Material.NETHER_WART_BLOCK, WIDE, HIGH, HIGH / 2);
        growth.play("grow");
        Heart heart = new Heart(at, growth, new Beat(config.number(BloodSetting.HEART_BEAT) * 20, config.number(BloodSetting.HEART_CLOSE) * 20, config.number(BloodSetting.HEART_REST) * 20));
        heart.busy = GROWS;
        hearts.add(heart);
        any = true;
    }

    // ---- What they do ----

    private void beats(Heart heart) {
        heart.beats++;
        if (heart.busy <= 0) heart.growth.play("beat");
        mode.noise(Text.HEART_BEATS, heart.at, HIGHER * heart.squeezed);
        if (mode.isFast()) return;
        Location middle = heart.at.clone().add(0, HIGH / 2, 0);
        mode.world().spawnParticle(Particle.DUST, middle, 10, 0.6, 0.7, 0.6, 0, BLOOD);
        // Now and then a red light shows where it is
        int shows = config.whole(BloodSetting.HEART_LIGHT), high = config.whole(BloodSetting.HEART_LIGHT_HIGH);
        if (shows <= 0 || (heart.beats - 1) % shows != 0) return;
        for (int up = 1; up <= high; up++) {
            Location at = heart.at.clone().add(0, HIGH + up, 0);
            mode.world().spawnParticle(Particle.TRAIL, at, 3, 0.12, 0.4, 0.12, 0, new Particle.Trail(at, LIGHT, GLOWS), true);
        }
    }

    /** Somebody clicked something. @return whether it was one of them */
    boolean touched(Player player, Entity what) {
        for (Heart heart : hearts) {
            if (!heart.growth.is(what)) continue;
            Hider hider = stealth.hider(player.getUniqueId());
            if (hider == null || heart.stops >= 0) return true;
            // Players see and hear everything a little later than it happens
            Squeeze squeeze = heart.beat.squeeze(Math.min(config.ticks(BloodSetting.HEART_PING), player.getPing() / 50.0));
            if (squeeze == Squeeze.RIGHT) right(heart, hider);
            else if (squeeze == Squeeze.WRONG && heart.busy <= 0) wrong(heart, hider);
            return true;
        }
        return false;
    }

    private void right(Heart heart, Hider by) {
        helped.add(by.id);
        boolean clean = !by.isBloody(stealth.age());
        stealth.bodies().stain(by);
        heart.squeezed++;
        int left = config.whole(BloodSetting.HEART_SQUEEZES) - heart.squeezed;
        blood(heart, 24);
        if (left <= 0) {
            stop(heart, by);
            return;
        }
        heart.beat.faster(config.number(BloodSetting.HEART_FASTER));
        heart.growth.play("squeezed");
        heart.busy = CALMS;
        mode.noise(Text.HEART_SQUEEZED, heart.at, HIGHER * heart.squeezed);
        mode.tip(by.player, "Good. " + left + " more, always between two beats." + (clean && by.isBloody(stealth.age()) ? " It can smell the blood on your hands now. Water washes it off." : ""));
    }

    private void wrong(Heart heart, Hider by) {
        heart.growth.play("wrong");
        heart.busy = CALMS;
        blood(heart, 60);
        mode.noise(Text.HEART_HURT, heart.at, 0);
        stealth.call(by, Sense.SQUEEZE, config.number(BloodSetting.HEART_HEARD), 1);
        mode.tip(by.player, "That was on a beat. It has heard you.");
    }

    private void stop(Heart heart, Hider by) {
        heart.stops = STOPS;
        heart.growth.play("stop");
        heart.growth.leave();
        mode.noise(Text.HEART_STOPS, heart.at, 0);
        double tells = config.number(BloodSetting.HEART_GIVEN_AWAY);
        if (tells > 0) stealth.attention().notice(Sense.SQUEEZE, heart.at.getX(), heart.at.getY(), heart.at.getZ(), tells);
        mode.tip(by.player, tells > 0 ? "It has stopped. The giant knows where that was, so get away from here." : "It has stopped.");
    }

    private void blood(Heart heart, int much) {
        if (mode.isFast()) return;
        mode.world().spawnParticle(Particle.BLOCK, heart.at.clone().add(0, HIGH / 2, 0), much, 0.5, 0.6, 0.5, 0.1, Material.REDSTONE_BLOCK.createBlockData());
    }

    // ---- The end of it ----

    /** Those that are left burst. @return how many that were */
    int burst() {
        int left = 0;
        for (Heart heart : hearts) {
            if (heart.stops >= 0) continue;
            left++;
            blood(heart, 120);
            mode.noise(Text.HEART_BURSTS, heart.at, 0);
        }
        clear();
        return left;
    }

    void clear() {
        hearts.forEach(heart -> heart.growth.remove());
        hearts.clear();
        missing = 0;
    }

    /** Have any of them grown at all? */
    boolean wereThere() {
        return any;
    }

    /** Have they squeezed one at the right moment? */
    boolean hasHelped(UUID who) {
        return helped.contains(who);
    }

    /** How many still beat. */
    int left() {
        return (int) hearts.stream().filter(heart -> heart.stops < 0).count();
    }

    /** Where those are that still beat. */
    List<Location> places() {
        return hearts.stream().filter(heart -> heart.stops < 0).map(heart -> heart.at.clone()).toList();
    }
}
