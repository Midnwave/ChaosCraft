package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Red moonbeams that wander after somebody who is out in the open. Whoever stands in one for too long is shown to the giant. */
final class Moonbeams {
    private static final String TAG = "chaoscraft_moonbeam";
    /** There is one more for so many players. */
    private static final int PLAYERS = 8;
    /** One comes down so far from somebody, in blocks, and is there for so many ticks. */
    private static final double FROM = 12, TO = 18;
    private static final int LASTS = 440;
    /** How far it reaches from its middle, and how high it is, in blocks. */
    private static final double RADIUS = 1.9, HIGH = 48;
    /** Ticks until it can be seen in all its strength, and until it is gone once it has shown somebody. */
    private static final int COMES = 16, SHOWS = 24;
    /** It moves on after so many ticks. */
    private static final int STEP = 2;
    /** How sure the giant is about whoever it shows. */
    private static final double TELLS = 0.8;
    /** How big a space with a background is when it is not made any bigger, in blocks. */
    private static final double PIXEL = 0.025, SPACE_WIDE = 5 * PIXEL, SPACE_HIGH = 10 * PIXEL;
    /** How wide each part of it is, next to the whole of it, and how dense, from 0 to 255. */
    private static final double[] WIDTHS = {1, 0.55};
    private static final int[] DENSE = {46, 90};
    /** What shows on the ground how far it reaches, and for how many ticks each spark of that is there. */
    private static final Color EDGE = Color.fromRGB(255, 24, 24);
    private static final int SPARKS = 12;

    private static final class Beam {
        final Hider after;
        final List<TextDisplay> shown = new ArrayList<>();
        final Location at;
        int age, inIt, leaves = -1;

        Beam(Hider after, Location at) {
            this.after = after;
            this.at = at;
        }
    }

    private final Stealth stealth;
    private final BloodNightMode mode;
    private final List<Beam> beams = new ArrayList<>();
    private int next;

    Moonbeams(Stealth stealth) {
        this.stealth = stealth;
        this.mode = stealth.mode();
        this.next = mode.config().ticks(BloodSetting.MOONBEAM_EVERY);
    }

    void tick() {
        int every = mode.config().ticks(BloodSetting.MOONBEAM_EVERY);
        if (every > 0 && stealth.age() >= next && stealth.senses().range(Sense.MOONBEAMS) > 0) {
            next = stealth.age() + every;
            if (beams.size() <= stealth.hiders().size() / PLAYERS) come();
        }
        for (Iterator<Beam> all = beams.iterator(); all.hasNext(); ) {
            Beam beam = all.next();
            beam.age++;
            if (beam.leaves == 0 || beam.age > LASTS) {
                beam.shown.forEach(TextDisplay::remove);
                all.remove();
            } else if (beam.leaves > 0) {
                beam.leaves--;
            } else {
                move(beam);
                show(beam);
            }
        }
    }

    /** One comes down near somebody who has nothing over their head. */
    private void come() {
        List<Hider> open = stealth.hiders().stream().filter(hider -> !hider.safe && !hider.roofed).toList();
        if (open.isEmpty()) return;
        Random random = stealth.random();
        Hider after = open.get(random.nextInt(open.size()));
        double angle = random.nextDouble() * 2 * Math.PI, far = FROM + random.nextDouble() * (TO - FROM);
        Location at = after.at.clone().add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
        at.setYaw(0);
        at.setPitch(0);
        ground(at);
        Beam beam = new Beam(after, at);
        for (int i = 0; i < WIDTHS.length; i++) beam.shown.add(light(at, 2 * RADIUS * WIDTHS[i], DENSE[i]));
        beams.add(beam);
        mode.noise(Text.MOONBEAM, at, 0);
    }

    /** A pillar of light that always turns its broad side to whoever looks at it. */
    private TextDisplay light(Location at, double wide, int dense) {
        return mode.world().spawn(at, TextDisplay.class, light -> {
            light.text(Component.text(" "));
            light.setBackgroundColor(Color.fromARGB(dense, 255, 16, 16));
            light.setBillboard(Display.Billboard.VERTICAL);
            light.setTransformation(shape(0.01, dense));
            light.setInterpolationDuration(COMES);
            light.setTeleportDuration(STEP + 1);
            light.setBrightness(new Display.Brightness(15, 15));
            light.setViewRange(3);
            light.setPersistent(false);
            light.addScoreboardTag(TAG);
        });
    }

    /** @param dense the denser one is a little closer to whoever looks at it, or the two would flicker */
    private static Transformation shape(double wide, int dense) {
        float x = (float) (wide / SPACE_WIDE), y = (float) (HIGH / SPACE_HIGH);
        // It hangs to the right of its middle by half a pixel
        return new Transformation(new Vector3f((float) (-x * PIXEL / 2), 0, dense / 1000f), new AxisAngle4f(), new Vector3f(x, y, 1), new AxisAngle4f());
    }

    private void ground(Location at) {
        int ground = stealth.land().ground(at.getBlockX(), at.getBlockZ());
        if (ground > mode.world().getMinHeight()) at.setY(ground + 1);
    }

    /** It goes after them, but not under a roof. */
    private void move(Beam beam) {
        if (beam.age == STEP) {
            for (int i = 0; i < beam.shown.size(); i++) {
                beam.shown.get(i).setInterpolationDelay(0);
                beam.shown.get(i).setTransformation(shape(2 * RADIUS * WIDTHS[i], DENSE[i]));
            }
        }
        if (beam.age % STEP != 0) return;
        double dx = beam.after.at.getX() - beam.at.getX(), dz = beam.after.at.getZ() - beam.at.getZ(), far = Math.hypot(dx, dz);
        double most = mode.config().number(BloodSetting.MOONBEAM_SPEED) * STEP / 20;
        if (far > 0.1 && stealth.hider(beam.after.id) == beam.after) {
            beam.at.add(dx / far * Math.min(far, most), 0, dz / far * Math.min(far, most));
            ground(beam.at);
            beam.shown.forEach(light -> light.teleport(beam.at));
        }
        if (mode.isFast()) return;
        double angle = stealth.random().nextDouble() * 2 * Math.PI;
        for (int i = 0; i < 4; i++, angle += Math.PI / 2) {
            Location edge = beam.at.clone().add(Math.cos(angle) * RADIUS, 0.1, Math.sin(angle) * RADIUS);
            mode.world().spawnParticle(Particle.TRAIL, edge, 1, 0.05, 0.02, 0.05, 0, new Particle.Trail(edge, EDGE, SPARKS));
        }
    }

    /** Is somebody in it, and for how long by now? */
    private void show(Beam beam) {
        if (beam.age < COMES) return;
        Hider in = null;
        for (Hider hider : stealth.hiders()) {
            Location at = hider.player.getLocation();
            if (!hider.safe && !hider.roofed && Math.hypot(at.getX() - beam.at.getX(), at.getZ() - beam.at.getZ()) <= RADIUS) in = hider;
        }
        if (in == null) {
            beam.inIt = Math.max(0, beam.inIt - 1);
            return;
        }
        if (beam.inIt++ == 0) mode.tip(in.player, "You stand in a moonbeam. Get out of it before it shows you.");
        if (beam.inIt < mode.config().ticks(BloodSetting.MOONBEAM_SECONDS)) return;
        beam.leaves = SHOWS;
        for (TextDisplay light : beam.shown) light.setBackgroundColor(Color.fromARGB(150, 255, 70, 70));
        mode.noise(Text.MOONBEAM_SHOWS, beam.at, 0);
        stealth.call(in, Sense.MOONBEAMS, stealth.senses().range(Sense.MOONBEAMS), TELLS);
    }

    void clear() {
        beams.forEach(beam -> beam.shown.forEach(TextDisplay::remove));
        beams.clear();
    }

    /** Where their middles are, on the ground. */
    List<Location> places() {
        return beams.stream().map(beam -> beam.at.clone()).toList();
    }
}
