package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.hud.Deck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What one player sees on the screen during a Blood Night: static, words, a clock that can hardly be read, its health
 * bar, and pictures of it while it teleports to them. BetterHud has the pictures and draws them. This says which of them
 * are up: once a tick it puts together what each placeholder in betterhud/bloodnight says.
 *
 * <p>Whoever has turned flashing off sees all of it too, but nothing of it flickers.
 */
final class NightScreen {
    /** How many pictures there are of each kind. */
    static final int STRENGTHS = 3, GRAINS = 10, SCREENS = 6, GIANTS = 6;
    /** Where words can be. The HUD's file has them at the same places. */
    static final List<Spot> SPOTS = List.of(new Spot(30, 30), new Spot(35, 70), new Spot(75, 30), new Spot(75, 70),
            new Spot(50, 50), new Spot(20, 50), new Spot(50, 80));
    /** What every placeholder says while nothing is up. */
    static final Map<String, String> NOTHING = nothing();

    /** How wide a letter is, in hundredths of the screen, and how far words have to be above each other to not overlap. */
    private static final double PLAIN = 1.9, SCRATCHY = 2.8;
    private static final int APART = 20;
    /** How wide a space is between plain, scratchy, bigger and very big words. */
    private static final int GAP = 10, SCRATCHY_GAP = 16, SCREEN_GAP = 26, BIG_GAP = 30;

    private static final int SECOND = 20;
    /** Words come so much less often while it is far away, and stay so long for whoever does not want them to flash. */
    private static final int RARELY = 8, CALM_BEATS = 16, CALM_TICKS = 40;
    private static final String GIBBERISH = "$&?ABCDEFGHJKLPRSTUZ0123456789";
    private static final String[] SIZES = {"giant_far", "giant_near", "giant_face"};
    /** Which pictures of it there are at each size: first a shadow with eyes, then the whole of it, torn and doubled. */
    private static final int[][] POSES = {{3, 3, 3, 3, 2, 5}, {1, 1, 1, 2, 4, 5, 6}, {1, 1, 4, 6, 2, 5}};
    /** For so many ticks it is gone before it is there again, closer. */
    private static final int GONE = 2;
    private static final int AFTERSHOCK = 15;

    /** A place on the screen, in percent from the left and from the top. */
    record Spot(int x, int y) {
        /** From its middle to the closer side of the screen. */
        int room() {
            return Math.min(x, 100 - x);
        }
    }

    /**
     * How late it is, the same for everyone.
     *
     * @param left  ticks left on the timer, or -1 while there is none
     * @param still it does not go on: it is paused, or over
     */
    record Moment(Phase phase, long left, boolean still) {}

    private final Random random;
    private ScreenLook look;
    private Deck<HudWord> words, barWords, teleportWords;

    private int age;
    private int grain, noise, burst, burstLeft;
    private int title = 1, titled;
    private String gibberish = "";
    private int barAge, fill;
    private HudWord barWord = HudWord.NONE, screenWord = HudWord.NONE;
    /** The words at each place, and for how many ticks they are still up and until the next ones come. */
    private final Map<Integer, HudWord> placed = new HashMap<>();
    private int placedLeft, nextWords;
    /** The pictures while it teleports: how long they are up in all, and since when. */
    private int teleport, teleported;
    private int backdrop, edges, pose;
    private boolean arrives;
    private String big = "";
    private int bigLeft, blackLeft;

    NightScreen(ScreenLook look, Random random) {
        this.random = random;
        look(look);
    }

    /** Goes on with other settings. */
    void look(ScreenLook look) {
        this.look = look;
        words = new Deck<>(look.words(), random);
        barWords = new Deck<>(look.barWords(), random);
        teleportWords = new Deck<>(look.teleportWords(), random);
    }

    private static Map<String, String> nothing() {
        Map<String, String> all = new HashMap<>();
        for (String name : List.of("hud", "bar")) all.put(name, "false");
        for (String name : List.of("title", "fill", "screen", "veil", "edges", "giant_far", "giant_near", "giant_face", "black")) all.put(name, "0");
        for (String name : List.of("clock", "time", "time_red", "bar_word", "screen_word", "big")) all.put(name, "");
        for (int strength = 1; strength <= STRENGTHS; strength++) {
            all.put("static_" + strength, "0");
            all.put("noise_" + strength, "0");
        }
        for (int place = 1; place <= SPOTS.size(); place++) {
            all.put("word_" + place, "");
            all.put("scary_" + place, "");
        }
        return Map.copyOf(all);
    }

    // ---- What can happen on it ----

    /** Stronger static for a moment. */
    void burst(int strength, int ticks) {
        if (strength < burst && burstLeft > 0) return;
        burst = Math.min(strength, STRENGTHS);
        burstLeft = ticks;
    }

    /** The pictures that are up while it teleports to them. @return for how many ticks */
    int teleport() {
        teleport = look.teleportTicks();
        teleported = 0;
        screenWord = HudWord.NONE;
        return teleport;
    }

    boolean isTeleporting() {
        return teleport > 0;
    }

    /** Is it there right now, at the end of the pictures? */
    boolean arrives() {
        return arrives;
    }

    /** One very big word in the middle. */
    void shout(String text, int ticks) {
        big = HudWord.of(text).shown("", BIG_GAP);
        bigLeft = ticks;
    }

    /** Nothing can be seen for a moment, as if they had blinked. */
    void blink(int ticks) {
        blackLeft = ticks;
    }

    // ---- One tick ----

    /**
     * Goes on by a tick.
     *
     * @param strength how strong the static is, 0 to 3
     * @param calm     nothing may flash
     * @param name     of whoever looks at it
     * @return what each placeholder says
     */
    Map<String, String> tick(Moment now, int strength, boolean calm, String name) {
        age++;
        arrives = false;
        Map<String, String> up = new HashMap<>(NOTHING);
        up.put("hud", "true");
        grain(up, burstLeft > 0 && !calm ? Math.max(burst, strength) : strength, calm);
        clock(up, now, calm);
        bar(up, now, calm, name);
        // Behind the pictures they would only be in the way
        words(isTeleporting() ? new HashMap<>() : up, now, strength, calm, name);
        if (isTeleporting()) teleport(up, calm, name);
        if (blackLeft > 0 && !calm) up.put("black", "1");
        if (bigLeft > 0) up.put("big", big);
        burstLeft--;
        blackLeft--;
        bigLeft--;
        return up;
    }

    /** Another one than before, from 1. */
    private int other(int now, int count) {
        return 1 + (now + random.nextInt(count - 1)) % count;
    }

    private boolean every(int ticks) {
        return age % Math.max(1, ticks) == 0;
    }

    private void grain(Map<String, String> up, int strength, boolean calm) {
        if (strength <= 0) return;
        if (calm) {
            up.put("static_1", "1");
            up.put("noise_1", "1");
            return;
        }
        if (grain == 0 || every(look.grainTicks())) {
            grain = other(grain, GRAINS);
            noise = other(noise, GRAINS);
        }
        up.put("static_" + strength, String.valueOf(grain));
        up.put("noise_" + strength, String.valueOf(noise));
    }

    /** The time is only right for a moment, whenever another second begins. */
    private void clock(Map<String, String> up, Moment now, boolean calm) {
        if (now.left() < 0) {
            titled = 0;
            return;
        }
        titled++;
        if (calm) title = 1;
        else if (now.phase() == Phase.SILENCE) title = 2;
        else if (every(look.titleTicks())) title = 3 - title;
        // It does not come all at once
        if (calm || titled >= SECOND || random.nextInt(SECOND) < titled) up.put("title", String.valueOf(title));

        long seconds = now.left() / SECOND, tick = now.left() % SECOND;
        String time = seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
        if (calm || now.still() || now.left() == 0 || tick >= SECOND - look.realTicks()) {
            boolean red = now.left() <= look.flash() && (now.left() == 0 || tick >= SECOND / 2);
            up.put(red ? "time_red" : "time", time);
            return;
        }
        if (gibberish.length() != time.length() || age % 2 == 0) gibberish = gibberish(time);
        up.put("clock", gibberish);
    }

    /** As wide as the time, so that nothing jumps. */
    private String gibberish(String time) {
        StringBuilder text = new StringBuilder();
        for (char c : time.toCharArray()) text.append(c == ':' ? c : GIBBERISH.charAt(random.nextInt(GIBBERISH.length())));
        return text.toString();
    }

    private void bar(Map<String, String> up, Moment now, boolean calm, String name) {
        boolean there = switch (now.phase()) {
            case STEALTH, SILENCE -> look.barWhileItSearches();
            case CHASE -> true;
            case WARNING, OVER -> false;
        };
        if (!there) {
            barAge = 0;
            return;
        }
        barAge++;
        if (calm) fill = 100;
        // It fills up when it comes, and jumps about from then on
        else if (barAge <= SECOND) fill = barAge * 100 / SECOND;
        else if (every(2)) fill = 1 + random.nextInt(100);
        if (barAge == 1 || every(calm ? CALM_TICKS : look.barTicks())) barWord = barWords.draw(HudWord.NONE);
        up.put("bar", "true");
        up.put("fill", String.valueOf(fill));
        up.put("bar_word", barWord.to(name));
    }

    // ---- The words ----

    private void words(Map<String, String> up, Moment now, int strength, boolean calm, String name) {
        int beats = switch (now.phase()) {
            case STEALTH -> strength >= STRENGTHS ? 1 : strength == 2 ? 2 : RARELY;
            case CHASE -> 1;
            case WARNING, SILENCE, OVER -> 0;
        };
        if (beats == 0) {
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
        placed.forEach((spot, word) -> {
            boolean scratchy = word.isScratchy(name);
            up.put((scratchy ? "scary_" : "word_") + (spot + 1), word.shown(name, scratchy ? SCRATCHY_GAP : GAP));
        });
    }

    private void pickWords(int many, String name) {
        placed.clear();
        for (int i = 0; i < many; i++) {
            HudWord word = words.draw(HudWord.NONE);
            placed.put(spot(word, name), word);
        }
    }

    /** Somewhere it fits, out of the way of what is there already. Lines that are too long for any place go to the middle. */
    private int spot(HudWord word, String name) {
        double half = word.to(name).length() * (word.isScratchy(name) ? SCRATCHY : PLAIN) / 2;
        List<Integer> fits = new ArrayList<>();
        int widest = 0, room = -1;
        for (int at = 0; at < SPOTS.size(); at++) {
            Spot spot = SPOTS.get(at);
            if (placed.keySet().stream().anyMatch(other -> Math.abs(SPOTS.get(other).y() - spot.y()) < APART)) continue;
            if (half <= spot.room()) fits.add(at);
            if (spot.room() > room) {
                room = spot.room();
                widest = at;
            }
        }
        return fits.isEmpty() ? widest : fits.get(random.nextInt(fits.size()));
    }

    // ---- While it teleports to them ----

    /** It comes closer twice, and in the end only its face is there. */
    private void teleport(Map<String, String> up, boolean calm, String name) {
        int size = teleported * SIZES.length / teleport;
        int since = teleported - (size * teleport + SIZES.length - 1) / SIZES.length;
        if (calm) {
            backdrop = edges = pose = 1;
            size = 1;
        } else {
            if (teleported % 2 == 0) {
                backdrop = other(backdrop, SCREENS);
                pose = POSES[size][random.nextInt(POSES[size].length)];
            }
            if (teleported % 3 == 0) edges = other(edges, SCREENS);
        }
        if (teleported == 0 || !calm && teleported % 3 == 0) screenWord = screenWord(name);
        up.put(look.solid() ? "screen" : "veil", String.valueOf(backdrop));
        up.put("edges", String.valueOf(edges));
        if (calm || size == 0 || since >= GONE) up.put(SIZES[size], String.valueOf(pose));
        up.put("screen_word", screenWord.shown(name, SCREEN_GAP));
        if (++teleported < teleport) return;
        teleport = 0;
        arrives = true;
        burst(STRENGTHS, AFTERSHOCK);
    }

    /** They are all in scratchy letters, so a name with a digit in it cannot be one of them. */
    private HudWord screenWord(String name) {
        for (int tries = 0; tries < 5; tries++) {
            HudWord word = teleportWords.draw(HudWord.NONE);
            if (word.isScratchy(name)) return word;
        }
        return HudWord.NONE;
    }
}
