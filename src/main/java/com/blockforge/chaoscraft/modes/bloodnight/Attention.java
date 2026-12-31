package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

/** What it has noticed: about players, and about things that lie around or make a noise. It forgets all of that after a while. */
final class Attention {
    /** So sure it has to be to go and look, to hurry there, and to know for certain, as long as nobody has changed that. */
    static final double LOOKS = Rules.USUAL.looks, HURRIES = Rules.USUAL.hurries, SURE = Rules.USUAL.comes;
    private static final int MOST_THINGS = 8;

    /**
     * What the settings say.
     *
     * @param looks   so sure it has to be to go and look
     * @param hurries to hurry there
     * @param comes   and to know for certain. That is a little less than all there is, as it makes up its mind a moment later
     * @param fades   how much less sure it is after each second without anything new
     * @param far     for each block that something is further away it is worth so much less
     * @param stays   it does not drop what it is doing for something that is only a little better
     * @param times   so often the same thing fools it
     * @param again   and each time only so much as well as the time before
     */
    record Rules(double looks, double hurries, double comes, double fades, double far, double stays, int times, double again) {
        /** The setting is about something that is so many blocks further away. */
        private static final int FURTHER = 15;
        /** As they are at first. */
        static final Rules USUAL = of(setting -> setting.field().fallback());

        /** @param says what each setting is right now */
        static Rules of(ToDoubleFunction<BloodSetting> says) {
            double forgets = says.applyAsDouble(BloodSetting.SURE_FORGETS);
            return new Rules(says.applyAsDouble(BloodSetting.SURE_LOOKS), says.applyAsDouble(BloodSetting.SURE_HURRIES), says.applyAsDouble(BloodSetting.SURE_COMES),
                    forgets <= 0 ? 0 : 1 / forgets, says.applyAsDouble(BloodSetting.DISTANCE_COUNTS) / FURTHER, says.applyAsDouble(BloodSetting.STAYS_WITH_IT),
                    (int) Math.round(says.applyAsDouble(BloodSetting.LURE_TIMES)), says.applyAsDouble(BloodSetting.LURE_AGAIN));
        }
    }

    /** Something it has noticed. */
    static final class Clue {
        /** Whom it is about, or null when it is only a thing. */
        final UUID who;
        Sense why;
        double x, y, z;
        /** From 0 to 1. */
        double sure;
        /** How often there was something new about it. */
        int news;

        private Clue(UUID who) {
            this.who = who;
        }

        double distance(double toX, double toY, double toZ) {
            return Math.sqrt((x - toX) * (x - toX) + (y - toY) * (y - toY) + (z - toZ) * (z - toZ));
        }
    }

    private final Map<UUID, Clue> people = new HashMap<>();
    private final List<Clue> things = new ArrayList<>();
    /** How often each player has tried to fool it with each kind of thing. */
    private final Map<UUID, Map<String, Integer>> tricks = new HashMap<>();
    private final Supplier<Rules> rules;

    Attention() {
        this(() -> Rules.USUAL);
    }

    Attention(Supplier<Rules> rules) {
        this.rules = rules;
    }

    Rules rules() {
        return rules.get();
    }

    /**
     * It notices somebody. Where they are now is always worth more than where they were before.
     *
     * @param more how much surer it is now
     * @param most and how sure that can make it, from 0 to 1. When it is surer already it stays that
     * @return what it knows about them now
     */
    Clue notice(UUID who, Sense why, double x, double y, double z, double more, double most) {
        Clue clue = people.computeIfAbsent(who, Clue::new);
        put(clue, x, y, z);
        double sure = Math.min(most, clue.sure + more);
        if (clue.why != null && sure <= clue.sure) return clue;
        clue.sure = sure;
        clue.why = why;
        return clue;
    }

    /** It notices something that is worth a look. */
    Clue notice(Sense why, double x, double y, double z, double sure) {
        Clue clue = new Clue(null);
        clue.why = why;
        clue.sure = sure;
        put(clue, x, y, z);
        things.add(clue);
        if (things.size() > MOST_THINGS) things.removeFirst();
        return clue;
    }

    private static void put(Clue clue, double x, double y, double z) {
        clue.x = x;
        clue.y = y;
        clue.z = z;
        clue.news++;
    }

    /** What it knows about somebody, or null. */
    Clue about(UUID who) {
        return people.get(who);
    }

    /** Is there anything at all it has noticed in this way? */
    boolean has(Sense why) {
        return things.stream().anyMatch(clue -> clue.why == why) || people.values().stream().anyMatch(clue -> clue.why == why);
    }

    /** Some time goes by. @param keeps what it is busy with right now does not get any less */
    void fade(int ticks, Clue keeps) {
        double less = rules().fades * ticks / 20;
        for (Clue clue : people.values()) if (clue != keeps) clue.sure -= less;
        for (Clue clue : things) if (clue != keeps) clue.sure -= less;
        people.values().removeIf(clue -> clue.sure <= 0);
        things.removeIf(clue -> clue.sure <= 0);
    }

    /**
     * What is worth the most to it from where it is, or null when there is nothing.
     *
     * @param least so sure it has to be about it
     * @param now   what it is busy with, or null
     */
    Clue best(double x, double y, double z, double least, Clue now) {
        List<Clue> all = new ArrayList<>(people.values());
        all.addAll(things);
        return best(all, x, y, z, least, now);
    }

    /** Whom it is so sure about that it comes for them, or null. A thing cannot be hunted, however sure it is about that. */
    Clue sure(double x, double y, double z, Clue now) {
        return best(people.values(), x, y, z, rules().comes, now);
    }

    private Clue best(Collection<Clue> of, double x, double y, double z, double least, Clue now) {
        Rules rules = rules();
        Clue best = null;
        double most = Double.NEGATIVE_INFINITY;
        for (Clue clue : of) {
            if (clue.sure < least) continue;
            double worth = clue.sure - clue.distance(x, y, z) * rules.far + (clue == now ? rules.stays : 0);
            if (worth <= most) continue;
            most = worth;
            best = clue;
        }
        return best;
    }

    /** It has looked and there was nothing. */
    void forget(Clue clue) {
        if (clue == null) return;
        if (clue.who != null) people.remove(clue.who, clue);
        else things.remove(clue);
    }

    void forget(UUID who) {
        people.remove(who);
    }

    /**
     * How well somebody could fool it with some kind of thing: 1 the first time, less when it has fallen for that before, and
     * 0 when it knows by now who does it.
     */
    double works(UUID by, String with) {
        Rules rules = rules();
        int before = tricks.getOrDefault(by, Map.of()).getOrDefault(with, 0);
        return before >= rules.times ? 0 : Math.pow(rules.again, before);
    }

    /** It has fallen for that once more. */
    void fooled(UUID by, String with) {
        tricks.computeIfAbsent(by, id -> new HashMap<>()).merge(with, 1, Integer::sum);
    }
}
