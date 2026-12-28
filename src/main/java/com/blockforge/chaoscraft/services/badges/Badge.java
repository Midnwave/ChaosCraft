package com.blockforge.chaoscraft.services.badges;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.UnaryOperator;

/**
 * One badge: what it is called, how it is earned, when, and how it looks. Saved in {@code badges.yml}
 * and made or changed on the web panel.
 *
 * @param mode   the mode it is about, or empty for any
 * @param amount how many it takes; see {@link How#amountLabel}
 * @param value  the placeholder it goes by, for {@link How#PLACEHOLDER}
 * @param from   when it can first be earned, or null
 * @param until  when it can no longer be earned, or null
 * @param closed nobody can earn it any more, whatever the dates say
 * @param secret players only see what it is once they have it
 * @param icon   one of the drawn pictures ({@link BadgeIcons})
 * @param item   a normal item shown instead of the picture, or null
 */
public record Badge(String id, String name, int color, String description, Rarity rarity, How how, String mode,
                    double amount, String value, Instant from, Instant until, boolean closed, boolean secret,
                    String icon, Material item) {

    /** The pages of the badge menu. */
    public enum Group {
        MODES("Modes"), CHALLENGES("Challenges"), SPECIAL("From the staff"), LIMITED("Limited time");

        private final String label;

        Group(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private static final DateTimeFormatter PLAIN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public TextColor textColor() {
        return TextColor.color(color);
    }

    public boolean limited() {
        return from != null || until != null || closed;
    }

    /** Can it be earned right now? Staff can give any badge at any time. */
    public boolean open(Instant now) {
        return !closed && (from == null || !now.isBefore(from)) && !over(now);
    }

    public boolean over(Instant now) {
        return closed || until != null && !now.isBefore(until);
    }

    /** Is this the badge of one mode, for surviving it once? */
    public boolean ofMode() {
        return how == How.SURVIVE && amount <= 1 && !mode.isEmpty() && !limited();
    }

    public Group group() {
        if (limited()) return Group.LIMITED;
        if (ofMode()) return Group.MODES;
        return how == How.GIVEN ? Group.SPECIAL : Group.CHALLENGES;
    }

    /** What progress is counted for. When it changes, the count starts again. */
    String rule() {
        return how.id() + ":" + mode;
    }

    /** What to do for it, in a few words. {@code titles} turns a mode's id into its name. */
    public String task(UnaryOperator<String> titles) {
        String where = mode.isEmpty() ? "" : titles.apply(mode);
        String during = where.isEmpty() ? "during rounds" : "in " + where;
        String round = where.isEmpty() ? "a round" : "a round of " + where;
        String count = String.format(Locale.US, "%,d", Math.round(amount));
        boolean one = amount <= 1;
        return switch (how) {
            case GIVEN -> "Given out by the staff";
            case SURVIVE -> one ? "Survive " + round
                    : "Survive " + count + " rounds" + (where.isEmpty() ? "" : " of " + where);
            case UNTOUCHED -> "Survive " + round + " without a single hit, with at least " + count
                    + " attacks coming at you";
            case CLOSE_CALL -> "Survive " + round + " with " + count + "% of your health or less";
            case LAST_STANDING -> "Be the only one alive at the end of " + round + " with " + count
                    + " or more players";
            case DODGE -> "Get through " + count + (one ? " attack" : " attacks") + " unhurt " + during;
            case STREAK -> "Get through " + count + " attacks in a row unhurt in one round"
                    + (where.isEmpty() ? "" : " of " + where);
            case KILLS -> "Kill " + count + (one ? " mob " : " mobs ") + during;
            case CREATURES -> "Beat " + (one ? "one of the big creatures" : count + " big creatures")
                    + " that attack " + during;
            case BOSS -> "Beat the boss" + (where.isEmpty() ? " of a mode" : " of " + where)
                    + (one ? "" : " " + count + " times");
            case ALL_MODES -> "Earn the badge of every mode";
            case JOIN -> "Join the server" + (limited() ? " while the badge is out" : "");
            case PLACEHOLDER -> "Reach " + count;
        };
    }

    /** "3 days", "5 hours", "12 minutes": how long until then, roughly. */
    static String away(Instant now, Instant then) {
        long minutes = Math.max(1, ChronoUnit.MINUTES.between(now, then));
        if (minutes < 60) return minutes + (minutes == 1 ? " minute" : " minutes");
        long hours = Math.round(minutes / 60.0);
        if (hours < 48) return hours + (hours == 1 ? " hour" : " hours");
        return Math.round(hours / 24.0) + " days";
    }

    /** What to tell players about when it can be earned, or empty for one that always can. */
    public String timing(Instant now) {
        if (!limited()) return "";
        if (over(now)) return "Over. Nobody can earn it any more";
        if (from != null && now.isBefore(from)) return "Starts in " + away(now, from);
        return until == null ? "Limited time" : "Only " + away(now, until) + " left";
    }

    // ---- Reading and writing ----

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("color", String.format("#%06X", color));
        map.put("description", description);
        map.put("rarity", rarity.id());
        map.put("how", how.id());
        if (how.perMode()) map.put("mode", mode.isEmpty() ? "any" : mode);
        if (how.amountLabel() != null) map.put("amount", amount == Math.rint(amount) ? (Object) (long) amount : amount);
        if (how == How.PLACEHOLDER) map.put("placeholder", value);
        if (from != null) map.put("from", from.toString());
        if (until != null) map.put("until", until.toString());
        if (closed) map.put("closed", true);
        if (secret) map.put("secret", true);
        map.put("icon", icon);
        if (item != null) map.put("item", item.name());
        return map;
    }

    /**
     * Reads a badge from plain values, as in {@code badges.yml} or sent by the panel.
     *
     * @param zone  where dates without a time zone are
     * @param icons the pictures there are
     * @throws IllegalArgumentException with a message a person can act on
     */
    public static Badge parse(String id, Map<?, ?> map, ZoneId zone, Collection<String> icons) {
        if (!id.matches("[a-z0-9_]{1,40}")) {
            throw new IllegalArgumentException("A badge id is small letters, numbers and underscores");
        }
        String name = line(map, "name", id, 40, "The name");
        if (name.isEmpty()) throw new IllegalArgumentException("Give it a name");
        String wanted = text(map, "color", "#FFFFFF");
        if (!wanted.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("A color is written like #4D8DFF");
        }
        Rarity rarity = Rarity.byId(text(map, "rarity", Rarity.COMMON.id()));
        if (rarity == null) throw new IllegalArgumentException("There is no rarity called " + map.get("rarity"));
        How how = How.byId(text(map, "how", How.GIVEN.id()));
        if (how == null) throw new IllegalArgumentException("There is no way to earn it called " + map.get("how"));

        String mode = how.perMode() ? text(map, "mode", "any").toLowerCase(Locale.ROOT) : "any";
        if (!mode.matches("[a-z0-9_]{1,40}")) throw new IllegalArgumentException("There is no mode called " + mode);
        double amount = 1;
        if (how.amountLabel() != null) {
            Object given = map.get("amount");
            if (given == null) given = how.usual();
            if (!(given instanceof Number number) || !Double.isFinite(number.doubleValue())) {
                throw new IllegalArgumentException(how.amountLabel() + " needs a number");
            }
            amount = number.doubleValue();
            if (amount < 1 || amount > how.most()) {
                throw new IllegalArgumentException(how.amountLabel() + " goes from 1 to "
                        + String.format(Locale.US, "%,d", (long) how.most()));
            }
            if (how != How.PLACEHOLDER && amount != Math.rint(amount)) {
                throw new IllegalArgumentException(how.amountLabel() + " needs a whole number");
            }
        }
        String value = "";
        if (how == How.PLACEHOLDER) {
            value = line(map, "placeholder", "", 120, "The placeholder");
            if (!value.matches("%[^%\\s]+%")) {
                throw new IllegalArgumentException("A placeholder is written like %vault_eco_balance%");
            }
        }

        Instant from = date(map.get("from"), zone);
        Instant until = date(map.get("until"), zone);
        if (from != null && until != null && !from.isBefore(until)) {
            throw new IllegalArgumentException("It has to start before it ends");
        }

        String icon = text(map, "icon", "star");
        if (!icons.contains(icon)) throw new IllegalArgumentException("There is no picture called " + icon);
        Material item = null;
        String itemName = text(map, "item", "").strip();
        if (!itemName.isEmpty()) {
            item = Material.matchMaterial(itemName);
            if (item == null || item.isLegacy() || item.isAir() || !item.isItem()) {
                throw new IllegalArgumentException("There is no item called " + itemName);
            }
        }
        return new Badge(id, name, Integer.parseInt(wanted.substring(1), 16),
                line(map, "description", "", 200, "The description"), rarity, how, mode.equals("any") ? "" : mode,
                amount, value, from, until, Boolean.TRUE.equals(map.get("closed")),
                Boolean.TRUE.equals(map.get("secret")), icon, item);
    }

    /** An id for a new badge, made from its name. */
    public static String idFor(String name) {
        String id = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return id.length() > 36 ? id.substring(0, 36) : id;
    }

    private static Instant date(Object given, ZoneId zone) {
        // YAML turns a date without quotes into one of these by itself, as if it were meant in UTC
        if (given instanceof Date date) {
            LocalDateTime written = LocalDateTime.ofInstant(date.toInstant(), ZoneOffset.UTC);
            return written.atZone(zone).toInstant();
        }
        String text = given == null ? "" : given.toString().strip();
        if (text.isEmpty()) return null;
        try {
            if (text.length() == 10) return LocalDate.parse(text).atStartOfDay(zone).toInstant();
            if (text.length() == 16) return LocalDateTime.parse(text.replace('T', ' '), PLAIN).atZone(zone).toInstant();
            return OffsetDateTime.parse(text).toInstant();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("A date is written like 2026-12-31 18:00, not " + text);
        }
    }

    private static String text(Map<?, ?> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null ? fallback : String.valueOf(value);
    }

    private static String line(Map<?, ?> map, String key, String fallback, int longest, String what) {
        String text = text(map, key, fallback).strip();
        if (text.length() > longest || text.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(what + " is one line of at most " + longest + " letters");
        }
        return text;
    }
}
