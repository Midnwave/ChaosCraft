package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.rig.Part;
import com.blockforge.chaoscraft.api.rig.Shapes;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display.Brightness;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * One of its hands comes out of the ground under somebody, wherever the rest of it is right then. They hear it scratch under
 * their feet before that. For whom that happens is up to its {@link Hands}.
 */
final class BuriedHand extends GiantAttack {
    static final String ID = "buried_hand", TAG = "chaoscraft_hand";
    private static final String REACH = "reaches-blocks", HIGH = "reaches-up-blocks", LOW = "reaches-down-blocks", WARNS = "scratches-for-seconds", SCRATCHES = "scratches-every-seconds",
            TEARS = "hole-blocks", THROWS = "throws-players";
    /** So far under their feet it looks for the ground, in blocks. */
    private static final int UNDER = 4;
    private static final Hole GROUND = new Hole(1.4, 25);
    /** How fast it throws them up, in blocks a tick. */
    private static final double UP = 0.6;
    /** Ticks until it is out of the ground, until its fingers have closed, until it goes back, and until it is gone. */
    private static final int OUT = 3, CLOSED = OUT + 5, BACK = CLOSED + 8, GONE = BACK + 6;

    // ---- What it looks like ----

    /**
     * One of its fingers.
     *
     * @param at    in which direction from its middle it is, in degrees
     * @param size  how long it is next to the others
     * @param wide  and how thick
     * @param bends how much further out than the others it leans, in degrees
     */
    private record Finger(double at, double size, double wide, double bends) {}

    /** The last one is its thumb. */
    private static final List<Finger> FINGERS = List.of(new Finger(-58, 0.95, 1, 4), new Finger(-20, 1.12, 1.05, -5), new Finger(15, 1.02, 1, 0), new Finger(54, 0.76, 0.85, 9),
            new Finger(172, 0.84, 1.25, -4));
    /** They begin so far from its middle and so far under the ground, in blocks. */
    private static final double ROOTS = 1.4, DOWN = -0.4;
    private static final String SKIN = "black_concrete";
    /** The parts of a finger from the ground up: what they are made of, how long and how thick they are, in blocks, and how far they lean out while it is open and when it is closed, in degrees. */
    private static final String[] MADE_OF = {SKIN, "blackstone", "bone_block", "redstone_block"};
    private static final double[] LONG = {1.7, 1.4, 1.3, 0.5};
    private static final float[] THICK = {0.62f, 0.5f, 0.34f, 0.2f};
    private static final int[] OPEN = {28, 12, -10, -16}, SHUT = {14, -34, -84, -112};

    private final List<BlockDisplay> shown = new ArrayList<>();
    /** Where it comes out, and how it is turned. */
    private Location at;
    private final Quaternionf turned = new Quaternionf().rotateY((float) (Math.random() * 2 * Math.PI));

    BuriedHand(BloodNightMode mode) {
        super(mode, ID, "Its hands come out of the ground wherever somebody stays for too long. Go somewhere else, far from there.", 1600, 1, 0);
        config.defineOption(REACH, 2.5, 0.5, 12, "Hits everybody within (blocks)");
        config.defineOption(HIGH, 4.5, 0, 20, "When they are no higher above the ground than (blocks)");
        config.defineOption(LOW, 2, 0, 20, "And no further below it than (blocks)");
        config.defineOption(WARNS, 1, 0, 10, "Can be heard before that for (seconds)");
        config.defineOption(SCRATCHES, 0.2, 0.05, 5, "Scratches every (seconds)");
        config.defineOption(TEARS, 1.4, 0, 6, "How big the hole is that it leaves (blocks around the middle, when the giant has size 1)");
        config.defineOption(THROWS, 1, 0, 5, "How high it throws players (1 = as usual, 0 = not at all)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new BuriedHand(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    @Override
    boolean isItself() {
        return false;
    }

    /** It never picks this one for somebody it is after. */
    @Override
    boolean fits(Aim aim, Player who) {
        return false;
    }

    @Override
    boolean holds() {
        return false;
    }

    // ---- What it does ----

    @Override
    protected void onSpawn(Location center) {
        at = center.clone();
        for (int down = 0; down < UNDER; down++) {
            if (!Toughness.solid(giant().cell(at.getBlockX(), at.getBlockY() - down - 1, at.getBlockZ()))) continue;
            at.setY(at.getBlockY() - down);
            return;
        }
        // They are in deep water, or in the middle of a fall
    }

    @Override
    protected void onTick(int age) {
        int now = age - Math.max(2, (int) Math.round(get(WARNS) * 20));
        if (now < 0) {
            int every = Math.max(1, (int) Math.round(get(SCRATCHES) * 20));
            if (age % every == 1 % every) scratch();
            // It has to be there before it can grow
            if (now == -2) build();
        } else if (now == 0) {
            grab();
            pose(1, 0, OUT);
        } else if (now == OUT) {
            pose(1, 1, CLOSED - OUT);
        } else if (now == BACK) {
            pose(0, 1, GONE - BACK);
        } else if (now >= GONE) {
            finish();
        }
    }

    private void scratch() {
        mode.noise(Text.SCRATCHES, at, Math.random() * 0.3 - 0.15);
        double far = get(REACH) / 2;
        if (!mode.isFast()) at.getWorld().spawnParticle(Particle.BLOCK, at, 14, far, 0.1, far, 0, Material.REDSTONE_BLOCK.createBlockData());
    }

    private void grab() {
        double reach = get(REACH) + WIDE;
        for (Player who : all()) {
            Location there = who.getLocation();
            double up = there.getY() - at.getY();
            if (Math.hypot(there.getX() - at.getX(), there.getZ() - at.getZ()) > reach || up < -get(LOW) || up > get(HIGH)) continue;
            hit(who, 1, "was dragged into the ground by ???", get(THROWS) > 0 ? new Vector(0, UP * get(THROWS), 0) : null);
        }
        GROUND.tear(giant(), at.getX(), at.getY() - 0.5, at.getZ(), get(TEARS), giant().size());
        mode.noise(Text.RIPS, at, 0);
        mode.noise(Text.SWIPE, at, 0);
        if (!mode.isFast()) at.getWorld().spawnParticle(Particle.EXPLOSION, at.clone().add(0, 0.5, 0), 3, 0.8, 0.3, 0.8, 0);
    }

    // ---- The hand ----

    /** What it is made of, when it comes out of the ground at 0. @param curl from 0 while it is open to 1 when it is closed */
    static List<Part> hand(double curl) {
        List<Part> all = new ArrayList<>(List.of(Part.box(SKIN, 0, -0.75f, 0, 2.7f, 0.6f, 2.7f), Part.box(SKIN, 0, -1.9f, 0, 1.6f, 1.8f, 1.6f)));
        for (Finger finger : FINGERS) {
            double way = Math.toRadians(finger.at), x = Math.cos(way), z = Math.sin(way);
            Vector3f from = new Vector3f((float) (x * ROOTS), (float) DOWN, (float) (z * ROOTS));
            for (int i = 0; i < LONG.length; i++) {
                double lean = Math.toRadians(OPEN[i] + (SHUT[i] - OPEN[i]) * curl + finger.bends), size = LONG[i] * finger.size, out = Math.sin(lean) * size;
                Vector3f to = new Vector3f(from).add((float) (x * out), (float) (Math.cos(lean) * size), (float) (z * out));
                all.add(Shapes.beam(MADE_OF[i], from, to, (float) (THICK[i] * finger.wide)));
                from = to;
            }
        }
        return all;
    }

    private void build() {
        if (mode.isFast()) return;
        Location middle = at.clone();
        middle.setYaw(0);
        middle.setPitch(0);
        for (Part part : hand(0)) {
            BlockDisplay display = middle.getWorld().spawn(middle, BlockDisplay.class, one -> {
                one.setBlock(Bukkit.createBlockData("minecraft:" + part.block));
                one.setTransformation(as(part, 0));
                one.setBrightness(new Brightness(9, 9));
                one.setViewRange(2);
                one.setPersistent(false);
                one.addScoreboardTag("chaoscraft_display");
                one.addScoreboardTag("cc:" + BloodNightMode.NAME);
                one.addScoreboardTag(TAG);
            });
            shown.add(display);
            spawnedEntities.add(display);
        }
    }

    /** @param grown from 0 while it is still in the ground to 1 when it is all the way out @param ticks how long it takes for that */
    private void pose(double grown, double curl, int ticks) {
        if (shown.isEmpty()) return;
        List<Part> parts = hand(curl);
        for (int i = 0; i < shown.size(); i++) {
            BlockDisplay display = shown.get(i);
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(ticks);
            display.setTransformation(as(parts.get(i), grown));
        }
    }

    /** A display draws its block from 0 to 1, so it is as big as the part and moved back by half of that. */
    private Transformation as(Part part, double grown) {
        float size = (float) (giant().size() * grown);
        Quaternionf turn = new Quaternionf(turned).mul(part.rot);
        Vector3f scale = new Vector3f(part.half).mul(2 * size), to = turned.transform(new Vector3f(part.center).mul((float) giant().size(), size, (float) giant().size()));
        return new Transformation(to.sub(turn.transform(new Vector3f(scale).mul(0.5f))), turn, scale, new Quaternionf());
    }
}
