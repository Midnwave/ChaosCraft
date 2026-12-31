package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * The noise of a screen without a picture, in the ears of each player by themselves: all at once whenever the static cracks through
 * before the night begins, and after that the louder the closer the giant is.
 *
 * <p>Its files are a little longer than a second. One fades out as fast as the next one fades in, so together they are one even
 * noise, see tools/bloodnight/make_sounds.py.
 */
final class WhiteNoise {
    /**
     * The next one begins after so many ticks when it is played as it was made. When that is a little sooner or later it is as much
     * higher or lower, which fits just as well, and nobody hears that it is the same again.
     */
    private static final int USUAL = 20, SOONEST = 18, LATEST = 22;
    /** When it is any quieter than this it is not played at all. */
    private static final double NOTHING = 0.01;
    /** When it has to be so much louder all at once the next one does not wait for its turn, but it still comes so many ticks after the last one. */
    private static final double SUDDENLY = 0.25;
    private static final int AFTER = 5;
    /** How loud it is when the static cracks through as weak as it gets, 0 to 1. */
    private static final double WEAK = 0.5;

    /** The static cracks through for somebody. @param until when that is over, in ticks @param loud how loud that is, 0 to 1 */
    private record Crack(int until, double loud) {}

    /**
     * What somebody hears.
     *
     * @param cracks it is only there because the static cracks through
     * @param loud   how loud the last one is that was played, or 0 when nothing can be heard
     * @param began  when that one began
     * @param next   when the next one does
     */
    private record Ear(boolean cracks, double loud, int began, int next) {
        private static final Ear SILENT = new Ear(false, 0, -AFTER, 0);
    }

    private final BloodConfig config;
    private final Random random = new Random();
    private final Map<UUID, Crack> cracks = new HashMap<>();
    private final Map<UUID, Ear> ears = new HashMap<>();
    private int age;

    WhiteNoise(BloodConfig config) {
        this.config = config;
    }

    /** The static cracks through for somebody. @param strength how strong it is, 1 to 3 */
    void crack(Player player, int strength, int ticks) {
        double loud = WEAK + (1 - WEAK) * Math.clamp((strength - 1) / (NightScreen.STRENGTHS - 1.0), 0, 1);
        cracks.merge(player.getUniqueId(), new Crack(age + ticks, loud), (now, more) -> new Crack(Math.max(now.until, more.until), now.until > age ? Math.max(now.loud, more.loud) : more.loud));
    }

    /**
     * One tick for everyone.
     *
     * @param like whose ears somebody has: whom they watch, or else their own
     * @param near how loud it is for somebody because the giant is close, 0 to 1
     */
    void tick(Collection<Player> here, UnaryOperator<Player> like, ToDoubleFunction<Player> near) {
        age++;
        for (Player player : here) {
            Player ears = like.apply(player);
            Crack crack = cracks.get(ears.getUniqueId());
            hears(player, crack == null ? 0 : crack.loud, near.applyAsDouble(ears));
        }
        cracks.values().removeIf(crack -> crack.until <= age);
        ears.keySet().retainAll(here.stream().map(Player::getUniqueId).collect(Collectors.toSet()));
    }

    /** @param crack how loud the static cracks through for them right now, 0 to 1 */
    private void hears(Player player, double crack, double near) {
        UUID id = player.getUniqueId();
        Ear ear = ears.getOrDefault(id, Ear.SILENT);
        double loud = config.number(BloodSetting.NOISE) * Math.max(crack, near);
        String sound = config.text(crack > near && ear.loud == 0 ? Text.NOISE_FLASH : Text.NOISE);
        if (loud < NOTHING || sound.isBlank()) {
            // What has cracked through is gone all at once, and what was close fades out by itself
            if (ear.cracks) stop(player);
            ears.remove(id);
            return;
        }
        if (age < ear.next && (loud < ear.loud + SUDDENLY || age - ear.began < AFTER)) return;
        int lasts = SOONEST + random.nextInt(LATEST - SOONEST + 1);
        player.playSound(player, sound, SoundCategory.MASTER, (float) loud, (float) USUAL / lasts);
        ears.put(id, new Ear(crack > near, loud, age, age + lasts));
    }

    private void stop(Player player) {
        for (Text text : new Text[]{Text.NOISE, Text.NOISE_FLASH}) {
            String sound = config.text(text);
            if (!sound.isBlank()) player.stopSound(sound, SoundCategory.MASTER);
        }
    }

    /** Nobody hears any of it from now on, until there is a reason for it again. */
    void hush(Collection<Player> here) {
        for (Player player : here) if (ears.containsKey(player.getUniqueId())) stop(player);
        ears.clear();
        cracks.clear();
    }

    /**
     * How close something is.
     *
     * @param from  from so far away on it is 0, in blocks
     * @param close from here on it is 1, in blocks
     * @return in between it grows with every block
     */
    static double near(double far, double from, double close) {
        if (far <= close) return 1;
        return far >= from ? 0 : (from - far) / (from - close);
    }

    /** How loud it is when the giant is so far away, 0 to 1. Only right in front of it that is really loud. */
    static double loud(double far, double from, double close) {
        double near = near(far, from, close);
        return near * near;
    }
}