package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The simple kind of attack: something appears where a player is standing and stays there for a while,
 * and whoever is within its radius is hurt again every so many ticks. The ring on the floor is exactly
 * that radius. Some stand still and some creep after the nearest player. Each mode lists its own in a
 * table, one line an attack.
 */
public final class Aura extends DodgeScript {

    /** The settings that make these what they are, by the names they have in files and on the panel. */
    public static final String RADIUS = "damage-radius";
    public static final String EVERY = "damage-every";
    public static final String LASTS = "lasts";
    public static final String CHASE = "follow-speed";
    /** The ones worth seeing before all the others. */
    public static final Set<String> MAIN = Set.of("damage", "damage-percent", RADIUS, EVERY, LASTS, CHASE);

    /** How the structure gets there, and with it how it behaves once it is. */
    private enum Arrival {
        DROP(20, 140, 0, "drops where you stand"),
        ERUPT(20, 140, 0, "bursts up through the floor under you"),
        SWELL(15, 140, 3.4, "swells up over you and floats after you"),
        SLAM(30, 160, 0, "slams down on you"),
        SPIN(10, 120, 4.8, "spins down at you and comes rolling after you");

        final int every;
        final int lasts;
        final double chase;
        final String words;

        Arrival(int every, int lasts, double chase, String words) {
            this.every = every;
            this.lasts = lasts;
            this.chase = chase;
            this.words = words;
        }
    }

    /**
     * What all of a mode's share: sounds, sparks, how long the warning is and what a second inside
     * costs. One that hurts twice as often takes half as much each time.
     */
    public record Theme(String warnSound, String hitSound, String particle, int colour, int warning, double perSecond,
                        double percentPerSecond) {}

    /** The radius the structures are drawn to fit, and how much of the ring they fill. */
    private static final float BUILT = 2.6f;
    private static final float FILL = 0.7f;
    /** Ticks one takes to go. */
    private static final int FADE = 12;
    /** Ticks a player needs to notice before they start running. */
    private static final int NOTICE = 9;
    /** Ticks after the last one lands before something else may be sent at the same player. */
    private static final int SETTLED = 30;
    /** Reaches high enough that no jump clears it. */
    private static final float HEIGHT = 6;

    private final Theme theme;
    private final Figures.Shape shape;
    private final Arrival arrival;
    private final String[] blocks;

    private One[] all;
    private int gap, flight, every, lasts;
    private float radius, chase;
    /** Asked to make room: everything goes from this tick on. */
    private int curtain = Integer.MAX_VALUE;
    private int now;

    private static final class One {
        Bone bone;
        boolean marked;
        float x, y, z;
    }

    private Aura(Theme theme, Figures.Shape shape, Arrival arrival, String[] blocks) {
        this.theme = theme;
        this.shape = shape;
        this.arrival = arrival;
        this.blocks = blocks;
    }

    /**
     * A mode's simple attacks, one a line: {@code Name | SHAPE | ARRIVAL | main trim accent | radius count}.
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
            int count = Integer.parseInt(numbers[1]);
            String id = name.toLowerCase(Locale.ROOT).replace("'", "").replaceAll("[^a-z0-9]+", "_");
            double share = arrival.every / 20.0;
            specs.add(DodgeSpec.of(id, name, DodgeSpec.Kind.BLOCK, 1, Set.of(DodgeSpec.Move.AREA), false,
                    name + " " + arrival.words + ". It keeps hurting everyone inside its ring, so get out and stay out.",
                    theme.warning(), Math.round(theme.perSecond() * share), Math.round(theme.percentPerSecond() * share * 2) / 2.0,
                    () -> new Aura(theme, shape, arrival, blocks),
                    DodgeSpec.option(RADIUS, radius, 1, 16, "Damage radius: how far around it players are hurt, blocks")
                            .saying("The ring on the floor shows it. More = further to run to get out."),
                    DodgeSpec.option(EVERY, arrival.every, 2, 200, "Ticks between hits while inside (20 = once a second)")
                            .saying("Less = it hurts more often, so staying inside costs much more."),
                    DodgeSpec.option(LASTS, arrival.lasts, 20, 1200, "How long it stays, ticks (20 = 1 second)")
                            .saying("Counts from when it lands. More = players have to keep away from that spot for longer."),
                    DodgeSpec.option(CHASE, arrival.chase, 0, 5.4,
                            "How fast it comes after players, blocks a second (0 = stands still, walking is 4.3)")
                            .saying("Players sprint at 5.6, so running always gets them away."),
                    DodgeSpec.option("count", count, 1, 5, "How many appear, one after another")
                            .saying("Each of them comes up where the player is by then."),
                    // Once a beat would fill a status up in no time
                    DodgeSpec.shackles(0),
                    DodgeSpec.option("gap-ticks", 30, 10, 200, "Ticks between one and the next")
                            .saying("20 ticks = 1 second. Less = less time to rest between them.")));
        }
        return DodgeSpec.in(DodgeSpec.Category.CLASSIC, specs);
    }

    @Override
    protected void build() {
        radius = stage.option(RADIUS) * stage.size();
        every = Math.max(1, Math.round(stage.option(EVERY)));
        lasts = Math.max(1, Math.round(stage.option(LASTS)));
        chase = stage.option(CHASE) / 20;
        gap = Math.max(8, Math.round(stage.option("gap-ticks") / stage.speed()));
        // However wide someone makes it, there is time to run out of it before it first hurts
        flight = Math.max(stage.warn(), NOTICE + (int) Math.ceil((radius + 1) / Sim.SPRINT));
        all = new One[Math.round(stage.option("count"))];
        for (int i = 0; i < all.length; i++) {
            all[i] = new One();
            all[i].bone = bone().addAll(Figures.build(shape, blocks[0], blocks[1], blocks[2]));
        }
    }

    private int lands(int i) {
        return i * gap + flight;
    }

    /** The tick from which one no longer hurts and starts to go. */
    private int leaves(int i) {
        return Math.min(curtain, lands(i) + lasts);
    }

    @Override
    public int duration() {
        return lands(all.length - 1) + lasts + FADE + 2;
    }

    @Override
    public int engagedTicks() {
        return lands(all.length - 1) + SETTLED;
    }

    @Override
    public int leave() {
        curtain = Math.min(curtain, now);
        return FADE + 1;
    }

    @Override
    public int immunityTicks() {
        // Standing in two at once hurts no more often than standing in one
        return Math.max(1, every - 1);
    }

    @Override
    protected void frame(int t, Frame f) {
        now = t;
        for (int i = 0; i < all.length; i++) {
            One one = all[i];
            int since = t - i * gap;
            if (since < 0 || t >= leaves(i) + FADE || !one.marked && t >= curtain) {
                f.bone(one.bone).hide();
                continue;
            }
            if (!one.marked) {
                // The floor under the target's feet as it sets off
                one.marked = true;
                one.x = stage.target.pos.x;
                one.z = stage.target.pos.z;
                one.y = stage.floor(one.x, one.z, stage.target.pos.y);
                f.sound(theme.warnSound(), one.x, one.y + 1, one.z, 2.5f, 0.8f + 0.1f * i);
            }
            boolean there = t >= lands(i) && t < leaves(i);
            if (there && chase > 0) creep(one);
            pose(f.bone(one.bone), one, i, t, since);
            if (t >= leaves(i)) continue;
            if (t % 4 == 0) f.warn(ring(one), theme.colour(), one.y);
            if (!there) {
                if (t % 6 == 0) f.particle(theme.particle(), one.x, one.y + 0.3f, one.z, 6, radius * 0.4f);
                continue;
            }
            int age = t - lands(i);
            if (age == 0) {
                f.sound(theme.hitSound(), one.x, one.y + 1, one.z, 3f, 0.7f);
                f.particle("EXPLOSION", one.x, one.y + 0.6f, one.z, 3, radius * 0.4f);
                f.particle(theme.particle(), one.x, one.y + 0.8f, one.z, 45, radius * 0.5f);
            }
            if (age % every == 0) {
                f.hit(ring(one));
                pulse(f, one, age);
            }
        }
    }

    private Hit ring(One one) {
        return new Hit.Circle(one.x, one.z, radius, 0, HEIGHT);
    }

    /** What a beat of damage looks and sounds like: sparks thrown out to the edge of the ring. */
    private void pulse(Frame f, One one, int age) {
        // Very quick ones would be a wall of noise
        if (age % Math.max(every, 10) >= every) return;
        int points = Math.min(24, Math.max(8, Math.round(radius * 3)));
        for (int p = 0; p < points; p++) {
            double a = Math.PI * 2 * p / points + age * 0.1;
            f.particle(theme.particle(), one.x + sin(a) * radius * 0.92f, one.y + 0.35f, one.z + cos(a) * radius * 0.92f, 2, 0.12f);
        }
        if (age > 0) f.sound(theme.hitSound(), one.x, one.y + 1, one.z, 0.7f, 1.3f);
    }

    /** Toward whoever is nearest, over the ground as it lies. */
    private void creep(One one) {
        Actor nearest = null;
        for (Actor actor : stage.actors) {
            if (nearest == null || actor.distanceXZ(one.x, one.z) < nearest.distanceXZ(one.x, one.z)) nearest = actor;
        }
        if (nearest == null) return;
        float away = nearest.distanceXZ(one.x, one.z);
        // Someone who has left for good is not worth crossing the world for
        if (away < 0.3f || away > 40) return;
        float step = Math.min(chase, away) / away;
        one.x += (nearest.pos.x - one.x) * step;
        one.z += (nearest.pos.z - one.z) * step;
        one.y = lerp(one.y, stage.floor(one.x, one.z, one.y), 0.25f);
    }

    private void pose(Frame.State state, One one, int i, int t, int since) {
        float size = radius / BUILT * FILL;
        float p = clamp01(since / (float) flight);
        int age = t - lands(i);
        float gone = clamp01((t - leaves(i)) / (float) FADE);
        // It shudders with every beat
        float beat = age < 0 ? 0 : Math.max(0, 1 - (age % every) / 6f);
        float swell = size * (1 + 0.09f * beat);
        switch (arrival) {
            case DROP -> state.at(one.x, one.y + 11 * (1 - p * p), one.z).scale(swell);
            case ERUPT -> {
                // Only a trembling tip shows until the last moment
                float rise = smooth((p - 0.78f) / 0.22f);
                float shake = p < 1 ? 0.08f * sin(t * 2.3) : 0;
                state.at(one.x + shake, one.y - 5.2f * size * (1 - rise), one.z).scale(swell);
            }
            case SWELL -> {
                float grown = swell * (0.2f + 0.8f * p);
                float hover = 0.5f + 0.25f * sin(t * 0.12);
                state.at(one.x, one.y + hover, one.z).rotY(t * 0.03).scale(grown);
            }
            case SLAM -> {
                float fall = smooth((p - 0.8f) / 0.2f);
                float bob = p < 0.8f ? 0.2f * sin(t * 0.25) : 0;
                state.at(one.x, one.y + 5.5f * (1 - fall) + bob, one.z).rotZ(0.12f * sin(t * 0.35) * (1 - fall))
                        .scale(swell);
            }
            case SPIN -> state.at(one.x, one.y + 9 * (1 - p), one.z).rotY(since * 0.32).scale(swell);
        }
        if (gone > 0) {
            state.pos.y -= 4 * size * gone * gone;
            state.scale(Math.max(0.05f, swell * (1 - gone)));
        }
    }

    // ---- The way out ----

    /** Ticks to think ahead: at least this many, and long enough to run out of a wide one. */
    private static final int LOOK = 30;
    private static final int WAYS = 24;

    /** Straight out of the rings, by the way that keeps furthest from all of them. */
    @Override
    public Coach coach(int t, Actor me) {
        double stay = worth(t, me, 0, 0);
        if (stay >= 2.5) return Coach.NONE;
        double best = stay;
        double way = Double.NaN;
        for (int i = 0; i < WAYS; i++) {
            double a = Math.PI * 2 * i / WAYS;
            double worth = worth(t, me, sin(a) * Sim.SPRINT, cos(a) * Sim.SPRINT);
            if (worth > best + 1e-3) {
                best = worth;
                way = a;
            }
        }
        if (Double.isNaN(way)) return Coach.NONE;
        return Coach.run(me.pos.x + sin(way) * 6, me.pos.z + cos(way) * 6, "Get out of the ring!");
    }

    /** How well moving this way for a while turns out: room to spare at the end, less a lot for every hit. */
    private double worth(int t, Actor me, float dx, float dz) {
        double worth = 6;
        int look = Math.max(LOOK, flight);
        for (int i = 0; i < all.length; i++) {
            One one = all[i];
            if (!one.marked || t >= leaves(i)) continue;
            float x = one.x, z = one.z;
            float px = me.pos.x, pz = me.pos.z;
            float clear = 0;
            for (int k = 0; k < look; k++) {
                px += dx;
                pz += dz;
                int at = t + k;
                clear = (float) Math.hypot(px - x, pz - z) - radius - Actor.RADIUS;
                if (at < lands(i) || at >= leaves(i)) continue;
                if (chase > 0) {
                    float away = Math.max(0.01f, (float) Math.hypot(px - x, pz - z));
                    x += (px - x) / away * Math.min(chase, away);
                    z += (pz - z) / away * Math.min(chase, away);
                }
                if ((at - lands(i)) % every == 0 && clear < 0.2f) worth -= 20;
            }
            worth = Math.min(worth, worth < 0 ? worth + Math.min(0, clear) * 0.01 : clear);
        }
        return worth;
    }
}
