package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Torn;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Cue;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** It rips a piece out of the ground and throws it at whoever it cannot get to. What that hits breaks, also a platform in the air. */
final class ThrownGround extends GiantAttack {
    /** How far away somebody has to be. When it could still get closer to them they also have to be so high up, not too close to see it coming, and no further along the ground than that. */
    private static final String FROM = "from-blocks", TO = "to-blocks", HIGH = "high-up-from-blocks", SEEN_FROM = "high-up-but-no-closer-than-blocks", BELOW = "high-up-within-blocks";
    /** How it flies. */
    private static final String SPEED = "speed", LONGEST = "there-after-seconds", FALLS = "flies-in-an-arc", LEADS = "aims-ahead";
    /** What it does where it lands. Behind something it is not as bad. */
    private static final String CLOSE = "bursts-near-blocks", REACH = "reaches-blocks", BEHIND = "behind-something", THROWS = "throws-players";
    private static final String RIPS = "rips-out-blocks", BREAKS = "breaks-blocks";
    private static final Hole GROUND = new Hole(1.6, 30), WALL = new Hole(2.6, 60);
    /** So high up its arm begins, in blocks. */
    private static final double SHOULDER = 7;
    /** It looks for something it hits each time after so many blocks. */
    private static final double STEP = 0.5;
    /** Without anybody to throw it at it aims so far ahead, in blocks at its usual size. */
    private static final double AHEAD = 40;
    /** Out of so many blocks it is made, and it can be seen in the dark. */
    private static final int PIECES = 6;
    private static final Display.Brightness SEEN = new Display.Brightness(8, 8);
    /** When its hand holds it, by the names those moments have in its animation. */
    private static final Set<String> HELD = Set.of("rip", "carry", "throw");
    /** Where it throws somebody, in blocks a tick. */
    private static final double AWAY = 0.8, UP = 0.45;

    private record Piece(BlockDisplay display, Vector off) {}

    private final List<Piece> pieces = new ArrayList<>();
    private final Random random = new Random();
    private int act, flies;
    /** Where it is, or null before it has been ripped out, and how it flies, or null before it is thrown. */
    private Location at;
    private Vector way;
    /** Where it has aimed at, or null before that. */
    private Location aim;

    ThrownGround(BloodNightMode mode) {
        super(mode, "thrown_ground", "It throws the ground at you. When you hear it rip that out it has aimed, so go another way right then.", 1500, 2, 4);
        config.defineOption(SPEED, 28, 5, 80, "How fast it flies (blocks a second)");
        config.defineOption(LONGEST, 2.5, 0.25, 10, "However far away they are, it is there after (seconds)");
        config.defineOption(FALLS, 12, 0, 60, "How high its arc is (12 = as usual, 0 = it flies straight)");
        config.defineOption(LEADS, 0.7, 0, 1, "Aims ahead of whoever runs (0 = not at all, 1 = at where they will be)");
        config.defineOption(CLOSE, 1.6, 0, 10, "Bursts when it is so close to somebody (blocks)");
        config.defineOption(REACH, 3, 0.5, 20, "Hits everybody within (blocks)");
        config.defineOption(BEHIND, 0.5, 0, 1, "What is left of its damage behind something (0-1)");
        config.defineOption(THROWS, 1, 0, 5, "How far it throws players (1 = as usual, 0 = not at all)");
        config.defineOption(RIPS, 1.6, 0, 6, "How big the hole is that it rips out (blocks around the middle)");
        config.defineOption(BREAKS, 2.6, 0, 8, "How big the hole is where it lands (blocks around the middle)");
        config.defineOption(FROM, 8, 0, 60, "Does it when they are no closer than (blocks, when it has size 1)");
        config.defineOption(TO, 400, 10, 1000, "And no further away than (blocks)");
        config.defineOption(HIGH, 15, 0, 200, "Also when it could still get to them, but they are so high up (blocks, when it has size 1)");
        config.defineOption(SEEN_FROM, 12, 0, 200, "Then they are no closer than (blocks)");
        config.defineOption(BELOW, 40, 0, 400, "And no further away along the ground than (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new ThrownGround(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    @Override
    boolean fits(Aim aim, Player who) {
        double size = giant().size();
        return aim.upright() && aim.grounded() && !aim.reaches() && aim.off() >= get(FROM) && aim.off() * size <= get(TO)
                && (aim.stuck() || aim.up() > get(HIGH) && aim.off() * size >= get(SEEN_FROM) && aim.far() * size <= get(BELOW)) && hasRoom(who);
    }

    /** Can it stretch out its arm towards somebody? What it is locked into it does not throw anything out of. */
    private boolean hasRoom(Player who) {
        Cue lets = giant().move(Pose.THROW).cues().stream().filter(cue -> cue.name().equals("throw")).findFirst().orElseThrow();
        // As if it had turned to them already
        Location stands = giant().at();
        stands.setDirection(who.getLocation().toVector().subtract(stands.toVector()).setY(0));
        double size = giant().size();
        return giant().wall(Giant.on(stands, size, 0, SHOULDER, 0), Giant.on(stands, size, lets.right(), lets.up(), lets.ahead())) == null;
    }

    @Override
    boolean holds() {
        return isActive() && giant().moment(act) >= 0;
    }

    @Override
    protected void onSpawn(Location center) {
        act = giant().act(Pose.THROW, null);
    }

    @Override
    protected void onTick(int age) {
        if (way != null) {
            fly();
            return;
        }
        double now = giant().moment(act);
        Player prey = prey();
        if (now < 0) {
            finish();
            return;
        }
        if (now < giant().when(Pose.THROW, "rip")) {
            if (prey != null) giant().face(prey.getEyeLocation());
            return;
        }
        boolean fresh = at == null;
        at = hand(now);
        double throwsAt = giant().when(Pose.THROW, "throw");
        if (fresh) {
            aims(prey, throwsAt - now);
            rip();
        }
        giant().face(aim);
        show();
        if (now >= throwsAt) letGo();
    }

    /** From now on it does not matter any more where they go. @param left so many seconds until it lets go of it */
    private void aims(Player prey, double left) {
        // Without anybody to throw it at it goes straight on
        aim = prey == null ? giant().place(0, 0, AHEAD) : mode.strikes().soon(prey, (left * 20 + ticks(prey.getLocation())) * get(LEADS)).add(0, prey.getHeight() / 2, 0);
    }

    /** Where it has aimed at, or null before that. */
    Location landsAt() {
        return isActive() && aim != null ? aim.clone() : null;
    }

    /** For how long it flies somewhere. */
    private double ticks(Location to) {
        return Math.clamp(at.distance(to) / speed(), 1, longest());
    }

    /** It is there after so many ticks at the most. */
    private double longest() {
        return get(LONGEST) * 20;
    }

    /** How much faster it falls each tick, in blocks a tick. */
    private double falls() {
        return get(FALLS) / 400;
    }

    private double speed() {
        return get(SPEED) * Difficulty.of(BloodNightMode.NAME).get(Knob.SPEED) / 20;
    }

    /** Where its hand is right now. */
    private Location hand(double now) {
        List<Cue> held = giant().move(Pose.THROW).cues().stream().filter(cue -> HELD.contains(cue.name())).sorted(Comparator.comparingDouble(Cue::at)).toList();
        Cue from = held.getFirst(), to = held.getLast();
        for (Cue cue : held) {
            if (cue.at() <= now) from = cue;
            else if (cue.at() < to.at()) to = cue;
        }
        double part = to.at() <= from.at() ? 1 : Math.clamp((now - from.at()) / (to.at() - from.at()), 0, 1);
        return giant().place(from.right() + (to.right() - from.right()) * part, from.up() + (to.up() - from.up()) * part, from.ahead() + (to.ahead() - from.ahead()) * part);
    }

    // ---- What it is made of ----

    private void rip() {
        List<Torn> torn = GROUND.tear(giant(), at.getX(), at.getY() - 0.5, at.getZ(), get(RIPS), 1);
        if (mode.isFast()) return;
        for (int i = 0; i < PIECES; i++) {
            BlockData what = torn.isEmpty() ? Material.COARSE_DIRT.createBlockData() : torn.get(i % torn.size()).was().asBlockData();
            Vector off = i == 0 ? new Vector() : new Vector(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).multiply(1.8);
            pieces.add(new Piece(piece(what, i == 0 ? 1.6 : 0.8 + 0.6 * random.nextDouble()), off));
        }
    }

    private BlockDisplay piece(BlockData what, double size) {
        BlockDisplay display = at.getWorld().spawn(at, BlockDisplay.class, shown -> {
            Quaternionf turn = new Quaternionf().rotateXYZ(random.nextFloat() * 3, random.nextFloat() * 3, random.nextFloat() * 3);
            Vector3f scale = new Vector3f((float) size);
            shown.setBlock(what);
            shown.setTransformation(new Transformation(turn.transform(new Vector3f(scale).mul(-0.5f)), new Quaternionf(turn), scale, new Quaternionf()));
            shown.setBrightness(SEEN);
            shown.setTeleportDuration(1);
            shown.setViewRange(3);
            shown.setPersistent(false);
            shown.addScoreboardTag("chaoscraft_display");
            shown.addScoreboardTag("cc:" + BloodNightMode.NAME);
        });
        spawnedEntities.add(display);
        return display;
    }

    private void show() {
        for (Piece piece : pieces) piece.display.teleport(at.clone().add(piece.off));
    }

    // ---- On its way ----

    private void letGo() {
        double ticks = ticks(aim);
        way = aim.toVector().subtract(at.toVector()).multiply(1 / ticks);
        way.setY(way.getY() + falls() * (ticks - 1) / 2);
    }

    private void fly() {
        // What it was meant to hit is not there any more, and nothing else either
        if (++flies > 2 * longest()) {
            finish();
            return;
        }
        int steps = (int) Math.ceil(way.length() / STEP);
        for (int i = 0; i < steps; i++) {
            at.add(way.getX() / steps, way.getY() / steps, way.getZ() / steps);
            if (!hasHit()) continue;
            burst();
            finish();
            return;
        }
        way.setY(way.getY() - falls());
        show();
        if (!mode.isFast() && !pieces.isEmpty()) at.getWorld().spawnParticle(Particle.BLOCK, at, 4, 0.5, 0.5, 0.5, 0, pieces.getFirst().display.getBlock());
    }

    private static Location middle(Player who) {
        return who.getLocation().add(0, who.getHeight() / 2, 0);
    }

    private boolean hasHit() {
        return giant().isWall(at.getBlockX(), at.getBlockY(), at.getBlockZ()) || all().stream().anyMatch(who -> middle(who).distance(at) <= get(CLOSE));
    }

    private void burst() {
        for (Player who : all()) {
            Location middle = middle(who);
            // Whoever it has burst next to is always hit
            if (middle.distance(at) > Math.max(get(REACH), get(CLOSE))) continue;
            Vector away = middle.toVector().subtract(at.toVector()).setY(0);
            away = away.lengthSquared() < 0.01 ? new Vector() : away.normalize().multiply(AWAY);
            hit(who, giant().wall(at, middle) == null ? 1 : get(BEHIND), "was crushed by the ground that ??? threw", get(THROWS) > 0 ? away.setY(UP).multiply(get(THROWS)) : null);
        }
        WALL.tear(giant(), at.getX(), at.getY(), at.getZ(), get(BREAKS), 1);
        mode.noise(Text.SLAM, at, 0.1);
        if (!mode.isFast()) at.getWorld().spawnParticle(Particle.EXPLOSION, at, 3, 0.8, 0.8, 0.8, 0);
    }
}
