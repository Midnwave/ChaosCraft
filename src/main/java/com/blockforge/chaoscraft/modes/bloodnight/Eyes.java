package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Red eyes that grow on trees and walls around the players, also under the ground. One that has seen somebody for long
 * enough shrieks, and the giant comes. Until then they can hit it, get out of its sight, or sneak past it.
 */
final class Eyes {
    static final String MODEL = "cc_bn_eye";
    private static final String TAG = "chaoscraft_eye";
    /** How many there are in all at most. */
    private static final int MOST = 40;
    /** They grow so far from somebody, in blocks, so far apart, and belong to whoever is no further away than this. */
    private static final double FROM = 5, TO = 13, APART = 3.5, AROUND = 17;
    /** Nobody is there to see those that are further away from everyone than this. */
    private static final double FORGOTTEN = 40;
    /** Nobody sees one grow: it is at least so many degrees to the side of where they look. */
    private static final double ASIDE = 55;
    /** Ticks between the first ones, and until one is open. */
    private static final int FIRST = 14;
    static final int OPENS = 26;
    /** Each time it looks for a place so often. */
    private static final int TRIES = 6;
    /** How far to the side one can see, in degrees, and how much of somebody has to be in sight. */
    private static final double CONE = 70, SHOWS = 0.5;
    /** Whoever sneaks is only seen from so much of the distance. */
    private static final double SNEAKING = 0.5;
    /** From so far away the giant hears one shriek, in blocks. */
    private static final double CALLS = 140;
    /** Ticks until one is gone after it has shrieked and after it was hit. */
    static final int SHRIEKS = 28, BURSTS = 7;
    /** How far it can turn, in degrees to each side and up and down. */
    private static final float TURNS = 48, NODS = 40;
    /** How far out of the wall it can be touched, and how big it is for that, in blocks. */
    private static final double OUT = 0.35, SIZE = 1.1;

    private static final class Eye {
        final int x, y, z;
        /** The middle of it, on the side of the block it grows on, with the way it faces. */
        final Location at;
        final Growth growth;
        final int since;
        /** Whom it looks at, or null, and how much it has seen of them, from 0 to 1. */
        Hider sees;
        double seen;
        /** Ticks until it is gone, or -1 while it is there. */
        int gone = -1;

        Eye(Block on, Location at, Growth growth, int since) {
            this.x = on.getX();
            this.y = on.getY();
            this.z = on.getZ();
            this.at = at;
            this.growth = growth;
            this.since = since;
        }
    }

    private final Stealth stealth;
    private final BloodNightMode mode;
    private final BloodConfig config;
    private final List<Eye> eyes = new ArrayList<>();
    /** When the next one grows for each player, and how many have for them so far. */
    private final Map<UUID, Integer> next = new HashMap<>(), grown = new HashMap<>();

    Eyes(Stealth stealth) {
        this.stealth = stealth;
        this.mode = stealth.mode();
        this.config = stealth.config();
    }

    void tick() {
        int age = stealth.age();
        for (Hider hider : stealth.hiders()) {
            // Never two at once, there may be many players
            if (!hider.safe && next.getOrDefault(hider.id, 0) <= age && grow(hider)) break;
        }
        for (Iterator<Eye> all = eyes.iterator(); all.hasNext(); ) {
            Eye eye = all.next();
            if (eye.gone > 0) {
                eye.gone--;
            } else if (eye.gone == 0 || age % 20 == 0 && isForgotten(eye)) {
                eye.growth.remove();
                all.remove();
            } else if (age - eye.since >= OPENS) {
                if (age - eye.since == OPENS) eye.growth.play("idle");
                if (age % Senses.EVERY == 0) look(eye);
                if (eye.sees != null) follow(eye);
            }
        }
    }

    // ---- Where they grow ----

    /** @return whether there is a new one around somebody */
    private boolean grow(Hider hider) {
        int most = config.whole(BloodSetting.EYES_NEAR), before = grown.getOrDefault(hider.id, 0);
        long near = eyes.stream().filter(eye -> hider.distance(eye.at) <= AROUND).count();
        next.put(hider.id, stealth.age() + (before < most ? FIRST : config.ticks(BloodSetting.EYE_AGAIN)));
        if (near >= most || eyes.size() >= MOST || stealth.senses().range(Sense.EYES) <= 0) return false;
        Location head = hider.head();
        Random random = stealth.random();
        for (int i = 0; i < TRIES; i++) {
            double way = Math.toRadians(head.getYaw() + (random.nextBoolean() ? 1 : -1) * (ASIDE + random.nextDouble() * (180 - ASIDE))), up = random.nextDouble() * 0.7 - 0.2;
            RayTraceResult hit = mode.world().rayTraceBlocks(head, new Vector(-Math.sin(way), up, Math.cos(way)), TO, FluidCollisionMode.NEVER, true);
            if (hit == null || hit.getHitBlock() == null || hit.getHitBlockFace() == null || !fits(hit.getHitBlock(), hit.getHitBlockFace())) continue;
            Location at = middle(hit.getHitBlock(), hit.getHitBlockFace());
            if (hider.distance(at) < FROM || eyes.stream().anyMatch(eye -> eye.at.distance(at) < APART)) continue;
            Growth growth = new Growth(mode, at.clone().add(at.getDirection().multiply(OUT)), TAG, MODEL, Material.REDSTONE_BLOCK, SIZE, SIZE, 0);
            growth.play("grow");
            eyes.add(new Eye(hit.getHitBlock(), at, growth, stealth.age()));
            grown.merge(hider.id, 1, Integer::sum);
            mode.noise(Text.EYE_OPENS, at, 0);
            return true;
        }
        return false;
    }

    /** Its threads run over the blocks above and below as well, and round the edges of this one. */
    private boolean fits(Block block, BlockFace side) {
        if (side.getModY() != 0) return false;
        for (int up = -1; up <= 1; up++) {
            BlockState state = stealth.land().state(block.getX(), block.getY() + up, block.getZ());
            if (state == null || !state.isCollisionShapeFullBlock(stealth.land().level, new BlockPos(block.getX(), block.getY() + up, block.getZ()))) return false;
        }
        return true;
    }

    /** The middle of one side of a block, looking away from it. */
    private static Location middle(Block block, BlockFace side) {
        Location at = block.getLocation().add(0.5 + side.getModX() * 0.5, 0.5, 0.5 + side.getModZ() * 0.5);
        at.setDirection(side.getDirection());
        return at;
    }

    /** Is nobody near it any more, or has somebody taken away what it was on? */
    private boolean isForgotten(Eye eye) {
        BlockState on = stealth.land().state(eye.x, eye.y, eye.z);
        return on == null || on.isAir() || stealth.hiders().stream().noneMatch(hider -> hider.distance(eye.at) <= FORGOTTEN);
    }

    // ---- What they see ----

    private void look(Eye eye) {
        double range = stealth.senses().range(Sense.EYES), closest = Double.MAX_VALUE;
        Hider before = eye.sees;
        eye.sees = null;
        for (Hider hider : stealth.hiders()) {
            double far = hider.distance(eye.at);
            if (hider.safe || hider.hidden || far > range * (hider.sneaks ? SNEAKING : 1) || far >= closest || !isInSight(eye, hider)) continue;
            closest = far;
            eye.sees = hider;
        }
        double part = Senses.EVERY / Math.max(1.0, config.ticks(BloodSetting.EYE_SECONDS));
        if (eye.sees == null) {
            eye.seen = Math.max(0, eye.seen - part / 2);
            if (before != null) eye.growth.play("idle");
            return;
        }
        eye.seen += part;
        if (before == null) {
            eye.growth.play("stare");
            mode.noise(Text.EYE_STARES, eye.at, 0);
            mode.tip(eye.sees.player, "Something looks at you. Hit it, or get out of its sight.");
        }
        if (eye.seen < 1) return;
        eye.gone = SHRIEKS;
        eye.growth.play("shriek");
        eye.growth.leave();
        mode.noise(Text.EYE_SHRIEKS, eye.at, 0);
        stealth.call(eye.sees, Sense.EYES, CALLS, 1);
        mode.tip(eye.sees.player, "It has seen you for too long. The giant knows where you are.");
    }

    private boolean isInSight(Eye eye, Hider hider) {
        Location head = hider.head(), from = eye.at;
        if (Sight.aside(from.getX(), from.getZ(), from.getYaw(), head.getX(), head.getZ()) > CONE) return false;
        // From right in front of its block, or that would be in the way
        Location out = from.clone().add(from.getDirection().multiply(OUT));
        return stealth.senses().through(out, head.getX(), head.getY(), head.getZ()) >= SHOWS;
    }

    /** Turns to whom it looks at. */
    private void follow(Eye eye) {
        Location head = eye.sees.head(), from = eye.at;
        double dx = head.getX() - from.getX(), dy = head.getY() - from.getY(), dz = head.getZ() - from.getZ();
        double off = Math.toDegrees(Math.atan2(-dx, dz)) - from.getYaw();
        off -= 360 * Math.floor((off + 180) / 360);
        eye.growth.look(from.getYaw() + Math.clamp((float) off, -TURNS, TURNS), Math.clamp((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), -NODS, NODS));
    }

    /** Somebody clicked something. @return whether it was one of them */
    boolean touched(Player player, Entity what) {
        for (Eye eye : eyes) {
            if (!eye.growth.is(what)) continue;
            if (eye.gone >= 0 || stealth.hider(player.getUniqueId()) == null) return true;
            eye.gone = BURSTS;
            eye.growth.play("burst");
            eye.growth.leave();
            mode.noise(Text.EYE_BURSTS, eye.at, 0);
            if (!mode.isFast()) mode.world().spawnParticle(Particle.BLOCK, eye.at, 30, 0.25, 0.25, 0.25, 0.1, Material.REDSTONE_BLOCK.createBlockData());
            return true;
        }
        return false;
    }

    void clear() {
        eyes.forEach(eye -> eye.growth.remove());
        eyes.clear();
    }

    /** Where those are that could see somebody. */
    List<Location> places() {
        return eyes.stream().filter(eye -> eye.gone < 0).map(eye -> eye.at.clone()).toList();
    }
}
