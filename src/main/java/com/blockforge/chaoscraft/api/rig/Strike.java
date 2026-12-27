package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The simple kind of attack: a structure comes down (or up) where a player is standing, its ring is
 * drawn on the floor, and whoever is still inside when it arrives is hit. Each mode lists its own in a
 * table, one line an attack.
 */
public final class Strike extends ZoneScript {

    /** How the structure gets there. It only changes what you see: the ring and the moment are the same. */
    private enum Arrival { DROP, ERUPT, SWELL, SLAM, SPIN }

    /** What all of a mode's strikes share: sounds, sparks, how long the warning is and how hard they hit. */
    public record Theme(String warnSound, String hitSound, String particle, int colour, int warning, double damage,
                        double percent) {}

    /** The radius the structures are built to fit. */
    private static final float BUILT = 2.6f;
    /** Ticks the structure stays after it lands. */
    private static final int LINGER = 10;

    private final Theme theme;
    private final Figures.Shape shape;
    private final Arrival arrival;
    private final String[] blocks;

    private Bone[] bones;
    private float[][] marks;
    private int marked, gap, flight;
    private float radius;

    private Strike(Theme theme, Figures.Shape shape, Arrival arrival, String[] blocks) {
        this.theme = theme;
        this.shape = shape;
        this.arrival = arrival;
        this.blocks = blocks;
    }

    /**
     * A mode's strikes, one a line: {@code Name | SHAPE | ARRIVAL | main trim accent | radius strikes}.
     */
    public static List<DodgeSpec> table(Theme theme, String rows) {
        List<DodgeSpec> specs = new ArrayList<>();
        for (String row : rows.split("\n")) {
            if (row.isBlank()) continue;
            String[] cell = row.split("\\|");
            String name = cell[0].trim();
            Figures.Shape shape = Figures.Shape.valueOf(cell[1].trim());
            Arrival arrival = Arrival.valueOf(cell[2].trim());
            String[] blocks = cell[3].trim().split("\\s+");
            String[] numbers = cell[4].trim().split("\\s+");
            double radius = Double.parseDouble(numbers[0]);
            int strikes = Integer.parseInt(numbers[1]);
            String id = name.toLowerCase(Locale.ROOT).replace("'", "").replaceAll("[^a-z0-9]+", "_");
            specs.add(DodgeSpec.of(id, name, DodgeSpec.Kind.BLOCK, 1, Set.of(DodgeSpec.Move.AREA), false,
                    howTo(name, arrival), theme.warning(), theme.damage(), theme.percent(),
                    () -> new Strike(theme, shape, arrival, blocks),
                    DodgeSpec.option("radius", radius, 1.5, 3.6, "How far the hit reaches, blocks"),
                    DodgeSpec.option("strikes", strikes, 1, 5, "Times it comes, one after another"),
                    DodgeSpec.option("gap-ticks", 20, 10, 60, "Ticks between one and the next")));
        }
        return DodgeSpec.in(DodgeSpec.Category.CLASSIC, specs);
    }

    private static String howTo(String name, Arrival arrival) {
        return name + switch (arrival) {
            case DROP -> " drops on you. Get out of the ring before it lands.";
            case ERUPT -> " bursts up through the floor. Step off the ring.";
            case SWELL -> " swells over you. Be outside the ring when it bursts.";
            case SLAM -> " hangs over your head. Walk out of the ring before it slams.";
            case SPIN -> " spins down at you. Leave the ring before it hits.";
        };
    }

    @Override
    protected void build() {
        int count = Math.round(stage.option("strikes"));
        radius = stage.option("radius") * stage.size();
        gap = Math.max(8, Math.round(stage.option("gap-ticks") / stage.speed()));
        flight = stage.warn();
        bones = new Bone[count];
        marks = new float[count][];
        for (int i = 0; i < count; i++) {
            bones[i] = bone().addAll(Figures.build(shape, blocks[0], blocks[1], blocks[2]));
        }
    }

    private int lands(int i) {
        return i * gap + flight;
    }

    @Override
    public int duration() {
        return lands(bones.length - 1) + LINGER + 14;
    }

    @Override
    protected int warningColour() {
        return theme.colour();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(2);
        for (int i = 0; i < marked; i++) {
            if (t >= lands(i) && t < lands(i) + 3) {
                hits.add(new Hit.Circle(marks[i][0], marks[i][1], radius, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        // Each one picks the floor under the target's feet as it sets off
        if (marked < bones.length && t == marked * gap) {
            marks[marked] = new float[]{stage.target.pos.x, stage.target.pos.z};
            f.sound(theme.warnSound(), marks[marked][0], 1, marks[marked][1], 2.5f, 0.8f + 0.1f * marked);
            marked++;
            replan();
        }
        float size = radius / BUILT;
        for (int i = 0; i < bones.length; i++) {
            int since = t - i * gap;
            if (i >= marked || since < 0 || t >= lands(i) + LINGER) {
                f.bone(bones[i]).hide();
                continue;
            }
            float x = marks[i][0];
            float z = marks[i][1];
            float p = clamp01(since / (float) flight);
            float after = clamp01((t - lands(i)) / (float) LINGER);
            Frame.State state = f.bone(bones[i]);
            switch (arrival) {
                case DROP -> state.at(x, 11 * (1 - p * p) - 3 * after * after, z).scale(size);
                case ERUPT -> {
                    // Only a trembling tip shows until the last moment
                    float rise = smooth((p - 0.78f) / 0.22f);
                    float shake = p < 1 ? 0.08f * sin(t * 2.3) : 0;
                    state.at(x + shake, -5.2f * size * (1 - rise) - 6 * after * after, z).scale(size);
                }
                case SWELL -> {
                    float grown = size * (0.2f + 0.8f * p) * (1 + 0.06f * sin(t * (0.5 + p)));
                    if (after > 0) grown = size * (1.25f - 1.2f * after);
                    state.at(x, 0.6f * (1 - p), z).scale(Math.max(0.05f, grown));
                }
                case SLAM -> {
                    float fall = smooth((p - 0.8f) / 0.2f);
                    float bob = p < 0.8f ? 0.2f * sin(t * 0.25) : 0;
                    state.at(x, 5.5f * (1 - fall) + bob - 3 * after * after, z)
                            .rotZ(0.12f * sin(t * 0.35) * (1 - fall)).scale(size);
                }
                case SPIN -> state.at(x, 9 * (1 - p) - 3 * after * after, z).rotY(since * 0.32 * (1 - after))
                        .scale(size);
            }
            if (t % 6 == 0 && since < flight) f.particle(theme.particle(), x, 0.3f, z, 6, radius * 0.4f);
            if (t == lands(i)) {
                f.sound(theme.hitSound(), x, 1, z, 3f, 0.7f);
                f.particle("EXPLOSION", x, 0.6f, z, 3, radius * 0.4f);
                f.particle(theme.particle(), x, 0.8f, z, 45, radius * 0.5f);
            }
        }
    }
}
