package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A burning bird that circles and dives. When it is killed it burns to ashes, and rises from them if nobody stamps them out. */
final class Phoenix extends FireAttack {
    private static final double CIRCLE = 10, HIGH = 10;
    private static final int DIVE = 16, CLIMB = 24;

    private enum Doing { CIRCLES, DIVES, CLIMBS, ASHES }

    private final BlockDisplay[] wings = new BlockDisplay[2];
    private Shot bird;
    private BlockDisplay ashes;
    private Interaction handle;
    private Doing doing = Doing.CIRCLES;
    private Location from, to;
    private Vector heading = new Vector(1, 0, 0);
    private int since, dives, hits, lives;

    Phoenix(DaybreakMode mode) {
        super(mode, "phoenix", "A burning bird dives at you. Hit it when it comes down, then stand on its ashes before it rises again.", 70);
        blasts(18, 32, 2.6, 24);
        config.defineOption("dives", 7, 1, 40, "How often it dives");
        config.defineOption("gap-ticks", 46, 5, 300, "Ticks it circles between two dives");
        config.defineOption("hits", 3, 1, 60, "Hits to bring it down; arrows count");
        config.defineOption("lives", 3, 1, 20, "How often it can be brought down before it stays dead by itself");
        config.defineOption("ash-ticks", 90, 10, 400, "Ticks until it rises from its ashes");
    }

    @Override
    public AbstractAttack newInstance() {
        return new Phoenix(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        bird = shot(Kind.MAGMA, 1, center.clone().add(0, HIGH, 0));
        for (int i = 0; i < 2; i++) wings[i] = show(bird.at, Material.SHROOMLIGHT, wing(i, 0), 2);
        handle = handle(bird.at, 2.6, 2.2);
        lives = whole("lives");
        play(center, Sound.ENTITY_PHANTOM_SWOOP, 2.5, 0.5);
    }

    /** A flat wing that sticks out to one side of where it flies, higher or lower as it beats. */
    private Transformation wing(int side, double beat) {
        float yaw = (float) Math.atan2(-heading.getZ(), heading.getX()), out = side == 0 ? 1 : -1;
        Quaternionf turn = new Quaternionf().rotationY(yaw).rotateX((float) (beat * out));
        Vector3f scale = new Vector3f(1.1f, 0.14f, 2.6f);
        return new Transformation(turn.transform(new Vector3f(-0.55f, 0, out > 0 ? 0.2f : -2.8f)), turn, scale, new Quaternionf());
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || bird == null) return;
        since++;
        if (doing == Doing.ASHES) {
            smoulder(target);
            return;
        }
        Location was = bird.at;
        bird.age++;
        move(bird, switch (doing) {
            case CIRCLES -> {
                double angle = ticks * 0.09;
                Location wanted = target.getLocation().add(Math.cos(angle) * CIRCLE, HIGH, Math.sin(angle) * CIRCLE);
                yield was.clone().add(wanted.toVector().subtract(was.toVector()).multiply(0.14));
            }
            case DIVES -> between((double) since / DIVE);
            default -> between((double) since / CLIMB);
        });
        beat(was, ticks);
        hits += arrows(bird.at, 1.8);
        if (hits >= whole("hits")) {
            fall();
            return;
        }
        next(target);
    }

    private Location between(double done) {
        return from.clone().add(to.toVector().subtract(from.toVector()).multiply(Math.min(1, done)));
    }

    private void next(Player target) {
        if (doing == Doing.CIRCLES && since >= whole("gap-ticks")) {
            if (dives++ >= whole("dives")) {
                // It has had enough and flies back into the sun
                play(bird.at, Sound.ENTITY_PHANTOM_AMBIENT, 2, 0.5);
                end();
                return;
            }
            Location feet = target.getLocation(), on = ground(feet.getX(), feet.getZ());
            begin(Doing.DIVES, on == null ? feet : on.add(0, 0.8, 0));
            play(bird.at, Sound.ENTITY_PHANTOM_SWOOP, 2.5, 0.7);
        } else if (doing == Doing.DIVES) {
            if (since % 3 == 0) ring(to.clone().subtract(0, 0.7, 0), get("blast"), FIRE, 1.4f);
            if (since < DIVE) return;
            blast(to, "was picked up by a burning bird");
            begin(Doing.CLIMBS, to.clone().add(heading.clone().setY(0).multiply(14)).add(0, HIGH, 0));
        } else if (doing == Doing.CLIMBS && since >= CLIMB) {
            begin(Doing.CIRCLES, to);
        }
    }

    private void begin(Doing what, Location where) {
        doing = what;
        since = 0;
        from = bird.at.clone();
        to = where;
    }

    private void beat(Location was, int ticks) {
        Vector way = bird.at.toVector().subtract(was.toVector()).setY(0);
        if (way.lengthSquared() > 1e-4) heading = way.normalize();
        for (BlockDisplay wing : wings) wing.teleport(bird.at);
        if (ticks % 4 == 0) {
            double beat = doing == Doing.DIVES ? -0.9 : (ticks % 8 == 0 ? 0.55 : -0.45);
            for (int i = 0; i < 2; i++) reshape(wings[i], wing(i, beat), 4);
        }
        handle.teleport(bird.at.clone().subtract(0, 1.1, 0));
        world().spawnParticle(Particle.FLAME, was, 5, 0.8, 0.2, 0.8, 0.02);
        if (ticks % 12 == 0) play(bird.at, Sound.ENTITY_PHANTOM_FLAP, 1.6, 0.6);
    }

    private void fall() {
        burst(bird.at, 2.4);
        play(bird.at, Sound.ENTITY_PHANTOM_DEATH, 2, 0.6);
        Location on = ground(bird.at.getX(), bird.at.getZ());
        if (--lives <= 0 || on == null) {
            end();
            return;
        }
        begin(Doing.ASHES, on);
        ashes = show(on.clone().add(0, 0.15, 0), Material.GRAY_CONCRETE_POWDER, cube(1, new Quaternionf()), 0);
        ashes.setTransformation(new Transformation(new Vector3f(-0.8f, -0.15f, -0.8f), new Quaternionf(), new Vector3f(1.6f, 0.3f, 1.6f), new Quaternionf()));
        // Out of sight until it rises
        Location under = on.clone().subtract(0, 3, 0);
        bird.size = 0.05;
        bird.age = 4;
        move(bird, under);
        for (BlockDisplay wing : wings) wing.setViewRange(0);
        handle.teleport(on);
    }

    private void smoulder(Player target) {
        double near = Math.min(1, since / get("ash-ticks"));
        world().spawnParticle(Particle.FLAME, to.clone().add(0, 0.4, 0), 1 + (int) (6 * near), 0.5, 0.1 + 0.4 * near, 0.5, 0.02);
        if (since % 10 == 0) play(to, Sound.BLOCK_FIRE_AMBIENT, 1.6, 0.6 + near);
        boolean stamped = near(target).stream().anyMatch(player -> flat(player.getLocation(), to) < 1.2 && Math.abs(player.getLocation().getY() - to.getY()) < 1.5);
        if (stamped) {
            play(to, Sound.BLOCK_FIRE_EXTINGUISH, 1.6, 0.6);
            world().spawnParticle(Particle.ASH, to.clone().add(0, 0.5, 0), 60, 0.8, 0.4, 0.8, 0);
            end();
            return;
        }
        if (near < 1) return;
        drop(ashes);
        for (BlockDisplay wing : wings) wing.setViewRange(3);
        hits = 0;
        bird.size = 1;
        move(bird, to.clone().add(0, 0.6, 0));
        blast(to.clone().add(0, 0.6, 0), "was there when the bird rose again");
        play(to, Sound.ENTITY_PHANTOM_AMBIENT, 2.5, 0.5);
        begin(Doing.CLIMBS, to.clone().add(0, HIGH, 0));
    }

    private void end() {
        for (BlockDisplay wing : wings) drop(wing);
        drop(ashes);
        drop(handle);
        over();
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (handle == null || doing == Doing.ASHES || !entity.equals(handle)) return false;
        hits++;
        play(bird.at, Sound.ENTITY_PHANTOM_HURT, 1.6, 0.7);
        world().spawnParticle(Particle.LAVA, bird.at, 6, 0.3, 0.3, 0.3, 0);
        return true;
    }
}
