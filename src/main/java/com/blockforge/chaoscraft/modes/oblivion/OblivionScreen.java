package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.api.hud.Deck;
import com.blockforge.chaoscraft.api.hud.HudText;
import com.blockforge.chaoscraft.api.hud.WordPlaces;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What one player sees on the screen during Oblivion: static that cracks through more and more often, purple that creeps in
 * from the edges, words, a clock that can hardly be read, and the health bar of something nobody knows. BetterHud has the
 * pictures and draws them. This says which of them are up: once a tick it puts together what each placeholder in
 * betterhud/oblivion says.
 *
 * <p>Whoever has turned flashing off sees it too, but nothing of it flickers.
 */
final class OblivionScreen {
    /** How many pictures there are of each kind. */
    static final int STRENGTHS = 3, GRAINS = 10, TITLES = 4, EDGES = 6, BARS = 4, MARKS = 4;
    /** What every placeholder says while nothing is up. */
    static final Map<String, String> NOTHING = nothing();
    /** So many ticks before the song the very big words are up. */
    static final int LAST_WORDS = 80;
    /** From this share of the trigger on there are words, purple edges with each crack, static all the time, and purple edges all the time. */
    static final double WORDS = 0.25, EDGED = 0.4, STEADY = 0.7, CLOSED = 0.8;

    private static final String NAME = "%player%";
    /** How wide a letter is, in hundredths of the screen, and how wide a space is between words of each size. */
    private static final double LETTER = 1.9;
    private static final int GAP = 10, BIG_GAP = 20, BAR_GAP = 4;
    private static final int SECOND = 20;
    /** For so many ticks everything is black when the song begins, and for so many the static is strong when it laughs. */
    private static final int BLACK = 5, LAUGH_STATIC = 30;
    /** Words come so much less often in the middle of the trigger and near its end, and stay so long for whoever does not want them to flash. */
    private static final int RARELY = 6, OFTEN = 2, CALM_BEATS = 12, CALM_TICKS = 40;
    /** The mix of letters for whoever does not want them to flicker. */
    private static final long CALM_MIX = 7;
    private static final int WHOLE = 1;

    /**
     * How late it is, the same for everyone.
     *
     * @param share how much of the trigger is over, from 0 to 1
     * @param sung  ticks since the song has begun, or -1 before that
     * @param left  ticks until the song begins, and from then on until it is over, or -1 while nobody knows
     * @param still the clock does not go on right now
     */
    record Moment(double share, long sung, long left, boolean still) {
        boolean sings() {
            return sung >= 0;
        }
    }

    private final Random random;
    private OblivionLook look;
    private Deck<String> words, barWords;

    private int age;
    private long mix = CALM_MIX;
    private int grain, noise;
    /** How strong the static cracks through right now, for how long, and in how many ticks it does again. */
    private int crack, crackLeft, nextCrack;
    private boolean cracked, healed;
    /** Since the song has begun, and while it laughs. */
    private int outbreak, laughed, laughLeft;
    private int edge, title, titled;
    private String gibberish = "";
    private int barAge, fill, bar = WHOLE;
    private String barWord = "";
    /** The words at each place, and for how many ticks they are still up and until the next ones come. */
    private final Map<Integer, String> placed = new HashMap<>();
    private int placedLeft, nextWords;
    /** The big question mark comes and goes while it laughs. */
    private int mark, peekLeft;
    private boolean peeks;

    OblivionScreen(OblivionLook look, Random random) {
        this.random = random;
        look(look);
    }

    /** Goes on with other settings. */
    void look(OblivionLook look) {
        this.look = look;
        words = new Deck<>(look.words(), random);
        barWords = new Deck<>(look.barWords(), random);
    }

    private static Map<String, String> nothing() {
        Map<String, String> all = new HashMap<>();
        for (String name : List.of("hud", "has_bar")) all.put(name, "false");
        for (String name : List.of("title", "edges", "bar", "fill", "mark", "black")) all.put(name, "0");
        for (String name : List.of("clock", "time", "time_last", "bar_word", "big")) all.put(name, "");
        for (int strength = 1; strength <= STRENGTHS; strength++) {
            all.put("static_" + strength, "0");
            all.put("noise_" + strength, "0");
        }
        for (int place = 1; place <= WordPlaces.SPOTS.size(); place++) all.put("word_" + place, "");
        return Map.copyOf(all);
    }

    // ---- What can happen on it ----

    /** The song begins. */
    void begin() {
        outbreak = look.outbreak();
        crackLeft = 0;
    }

    /** It laughs, for so many ticks. */
    void laugh(int ticks) {
        laughed = 0;
        laughLeft = ticks;
        peekLeft = 0;
        peeks = false;
    }

    /** Has the static just cracked through? */
    boolean cracked() {
        return cracked;
    }

    /** Is that just over? */
    boolean healed() {
        return healed;
    }

    // ---- One tick ----

    /**
     * Goes on by a tick.
     *
     * @param calm nothing may flash
     * @param name of whoever looks at it
     * @return what each placeholder says
     */
    Map<String, String> tick(Moment now, boolean calm, String name) {
        age++;
        if (calm) mix = CALM_MIX;
        else if (every(look.letterTicks())) mix = random.nextLong();
        Map<String, String> up = new HashMap<>(NOTHING);
        up.put("hud", "true");
        cracks(now, calm);
        grain(up, now, calm);
        edges(up, now, calm);
        clock(up, now, calm);
        bar(up, now, calm, name);
        big(up, now, name);
        words(up, now, calm, name);
        mark(up, calm);
        if (!calm && outbreak > look.outbreak() - BLACK) up.put("black", "1");
        if (outbreak > 0) outbreak--;
        if (laughLeft > 0) {
            laughLeft--;
            laughed++;
        }
        return up;
    }

    /** Another one than before, from 1. */
    private int other(int now, int count) {
        return 1 + (now + random.nextInt(count - 1)) % count;
    }

    private boolean every(int ticks) {
        return age % Math.max(1, ticks) == 0;
    }

    private String mixed(String text, String name) {
        return Mixed.of(text.replace(NAME, HudText.clean(name)), mix + text.hashCode());
    }

    // ---- Static and edges ----

    /** Before the song it cracks through more and more often, and stronger each time. The first time is together with the bell. */
    private void cracks(Moment now, boolean calm) {
        cracked = false;
        healed = crackLeft > 0 && --crackLeft == 0;
        if (calm || now.sings() || crackLeft > 0 || --nextCrack > 0) return;
        crack = 1 + (int) (Math.min(1, now.share()) * 2.99);
        if (age == 1) crack = Math.max(2, crack);
        crackLeft = 3 + random.nextInt(4 + (int) (now.share() * 10));
        double pause = look.seldomTicks() + (look.oftenTicks() - look.seldomTicks()) * now.share();
        nextCrack = crackLeft + (int) (pause / 2 + random.nextDouble() * pause / 2);
        cracked = true;
    }

    /** Is there static all the time by now? */
    private boolean steady(Moment now) {
        return look.strength() > 0 && (now.sings() || now.share() >= STEADY);
    }

    private void grain(Map<String, String> up, Moment now, boolean calm) {
        if (calm) {
            if (!steady(now)) return;
            up.put("static_1", "1");
            up.put("noise_1", "1");
            return;
        }
        int strength = steady(now) ? look.strength() : 0;
        if (crackLeft > 0) strength = Math.max(strength, crack);
        if (outbreak > 0 || laughLeft > 0 && laughed < LAUGH_STATIC) strength = STRENGTHS;
        if (strength <= 0) return;
        if (grain == 0 || every(look.grainTicks())) {
            grain = other(grain, GRAINS);
            noise = other(noise, GRAINS);
        }
        up.put("static_" + strength, String.valueOf(grain));
        up.put("noise_" + strength, String.valueOf(noise));
    }

    private void edges(Map<String, String> up, Moment now, boolean calm) {
        boolean creeps = !now.sings() && (now.share() >= CLOSED || now.share() >= EDGED && crackLeft > 0);
        if (!look.edges() || !creeps && outbreak <= 0 && laughLeft <= 0) return;
        if (calm) edge = 1;
        else if (edge == 0 || every(3)) edge = other(edge, EDGES);
        up.put("edges", String.valueOf(edge));
    }

    // ---- The timer and the health bar ----

    /** What is left of the song. The time is only right for a moment, whenever another second begins. */
    private void clock(Map<String, String> up, Moment now, boolean calm) {
        if (now.left() < 0 || !now.sings() || now.sung() < look.timerAfter()) {
            titled = 0;
            return;
        }
        titled++;
        if (calm) title = 1;
        else if (title == 0 || every(look.titleTicks())) title = other(title, TITLES);
        // It does not come all at once
        if (calm || titled >= SECOND || random.nextInt(SECOND) < titled) up.put("title", String.valueOf(title));

        long seconds = now.left() / SECOND, tick = now.left() % SECOND;
        String time = seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
        if (calm || now.still() || now.left() == 0 || tick >= SECOND - look.realTicks()) {
            up.put(now.left() <= look.flash() ? "time_last" : "time", time);
            return;
        }
        if (gibberish.length() != time.length() || age % 2 == 0) gibberish = HudText.gibberish(time, random);
        up.put("clock", gibberish);
    }

    private void bar(Map<String, String> up, Moment now, boolean calm, String name) {
        if (!now.sings() || now.sung() < look.barAfter()) {
            barAge = 0;
            return;
        }
        barAge++;
        if (calm) fill = 100;
        // It fills up when it comes, and jumps about from then on
        else fill = barAge <= SECOND ? barAge * 100 / SECOND : 1 + random.nextInt(100);
        if (calm) bar = WHOLE;
        else if (every(2)) bar = random.nextInt(4) == 0 ? other(WHOLE, BARS) : WHOLE;
        if (barAge == 1 || every(calm ? CALM_TICKS : look.barTicks())) barWord = barWords.draw("");
        up.put("has_bar", "true");
        up.put("bar", String.valueOf(bar));
        up.put("fill", String.valueOf(fill));
        up.put("bar_word", HudText.spaced(mixed(barWord, name), BAR_GAP));
    }

    // ---- The words ----

    private void big(Map<String, String> up, Moment now, String name) {
        String text = outbreak > 0 ? look.begins() : !now.sings() && now.left() >= 0 && now.left() <= LAST_WORDS ? look.before() : "";
        if (!text.isEmpty()) up.put("big", HudText.spaced(mixed(text, name), BIG_GAP));
    }

    private void words(Map<String, String> up, Moment now, boolean calm, String name) {
        int beats = now.sings() ? 1 : now.share() < WORDS ? 0 : now.share() < STEADY ? RARELY : OFTEN;
        // The very big ones are in the same place
        if (beats == 0 || !up.get("big").isEmpty()) {
            placed.clear();
            nextWords = 0;
            return;
        }
        if (--nextWords <= 0) {
            nextWords = look.wordTicks() * (calm ? CALM_BEATS : beats);
            placedLeft = calm ? Math.min(CALM_TICKS, nextWords - 1) : look.wordTicks() - 1;
            pickWords(beats == 1 && !calm && random.nextBoolean() ? 2 : 1, name);
        } else if (--placedLeft <= 0) {
            placed.clear();
        }
        placed.forEach((spot, word) -> up.put("word_" + (spot + 1), HudText.spaced(mixed(word, name), GAP)));
    }

    private void pickWords(int many, String name) {
        placed.clear();
        for (int i = 0; i < many; i++) {
            String word = words.draw("");
            placed.put(WordPlaces.find(word.replace(NAME, name).length() * LETTER, placed.keySet(), random), word);
        }
    }

    // ---- The big question mark ----

    private void mark(Map<String, String> up, boolean calm) {
        if (!look.mark() || outbreak <= 0 && !peeks(calm)) return;
        if (calm) mark = 1;
        else if (mark == 0 || every(3)) mark = other(mark, MARKS);
        up.put("mark", String.valueOf(mark));
    }

    /** Is it there for a moment while it laughs? */
    private boolean peeks(boolean calm) {
        if (laughLeft <= 0) return false;
        if (calm) return laughed < CALM_TICKS;
        if (--peekLeft <= 0) {
            peeks = !peeks;
            peekLeft = peeks ? 4 + random.nextInt(6) : 8 + random.nextInt(16);
        }
        return peeks;
    }
}
