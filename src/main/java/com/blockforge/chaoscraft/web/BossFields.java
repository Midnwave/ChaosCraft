package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.api.mode.ModeSetting;
import com.blockforge.chaoscraft.modes.bloodnight.BloodNightMode;
import com.blockforge.chaoscraft.modes.bloodnight.BloodSetting;
import com.blockforge.chaoscraft.modes.daybreak.DaybreakMode;
import com.blockforge.chaoscraft.modes.daybreak.SunSetting;
import com.blockforge.chaoscraft.modes.oblivion.OblivionMode;
import com.blockforge.chaoscraft.modes.oblivion.OblivionSetting;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * The numbers about a mode's boss that the panel shows on its own tab, and what each may be. Daybreak
 * has no boss: its sun takes that place, on a tab called Sun. Blood Night has a tab of its own as well, as
 * there is more to it than its giant, and Oblivion, which is nothing but what is on its tab so far.
 */
public final class BossFields {
    private BossFields() {}

    /**
     * How a value is shown. TICKS are kept in ticks and shown as seconds, SHARE is kept from 0 to 1
     * and shown as a percent, DAMAGE also says what it comes to on the chosen difficulty.
     */
    public enum Kind { SWITCH, NUMBER, WHOLE, TICKS, SHARE, DAMAGE }

    /**
     * @param path     where it is in the mode's file
     * @param fallback what the game uses when the file does not have it
     * @param times    another number the game multiplies this one by, or null. The panel shows the
     *                 two multiplied, and saving sets that one to 1.
     */
    public record Field(String group, String path, String label, String help, Kind kind,
                        double min, double max, double fallback, String times) {}

    private static final Map<String, List<Field>> MODES = Map.of("bluemoon", blueMoon(), "seer", seer(),
            DaybreakMode.NAME, fields(SunSetting.values()), BloodNightMode.NAME, fields(BloodSetting.values()),
            OblivionMode.NAME, fields(OblivionSetting.values()));

    private static List<Field> fields(ModeSetting[] settings) {
        return Arrays.stream(settings).map(ModeSetting::field).toList();
    }

    private static final Map<String, String> NOTES = Map.of(
            "bluemoon", "Changes apply to a boss that is already up. Its special moves are on the Attacks tab.",
            "seer", "The Seer cannot be hurt: it dies when every orb is broken, so its health is only what its "
                    + "bar shows. Its beam takes health away with no knockback or flinch, less what armor and stats take off.",
            DaybreakMode.NAME, "Everything the sun does. Most changes count at once, also in the middle of a round. "
                    + "The times of the round count from the next one. The rockets, beams and other attacks are on the Attacks tab.",
            BloodNightMode.NAME, "Everything about the night and its giant. How long its parts are and the size and health of the giant "
                    + "count from the next night, everything else at once. What it does to players is on the Attacks tab.",
            OblivionMode.NAME, "So far there is only how Oblivion begins: the bell, the song and the laugh. The times count from the next one, "
                    + "everything else at once. Its sounds, the line in chat and the very big words are on the Settings tab, "
                    + "and the lists of flashing words are in plugins/ChaosCraft/modes/oblivion/oblivion.yml.");
    private static final String BOSS = "boss", SUN = "sun", BLOOD = "blood", OBLIVION = "oblivion";

    /** The tab of the panel that is only there for modes like this one, or null when it has none. */
    public static String tab(String mode) {
        return switch (mode) {
            case DaybreakMode.NAME -> SUN;
            case BloodNightMode.NAME -> BLOOD;
            case OblivionMode.NAME -> OBLIVION;
            default -> has(mode) ? BOSS : null;
        };
    }

    /** Is it the sun instead of a boss? */
    public static boolean sun(String mode) {
        return SUN.equals(tab(mode));
    }

    /** Is it Blood Night, with its giant? */
    public static boolean blood(String mode) {
        return BLOOD.equals(tab(mode));
    }

    /** Are they only on that tab, and does the mode itself say in its file what each of them is? */
    public static boolean ownTab(String mode) {
        return has(mode) && !BOSS.equals(tab(mode));
    }

    public static boolean has(String mode) {
        return MODES.containsKey(mode);
    }

    public static List<Field> of(String mode) {
        return MODES.getOrDefault(mode, List.of());
    }

    public static String note(String mode) {
        return NOTES.getOrDefault(mode, "");
    }

    public static Field find(String mode, String path) {
        return of(mode).stream().filter(f -> f.path().equals(path)).findFirst().orElse(null);
    }

    /** What the panel shows now: a Boolean for a switch, otherwise a Double. */
    public static Object value(ConfigurationSection file, Field field) {
        if (field.kind() == Kind.SWITCH) return file.getBoolean(field.path(), field.fallback() != 0);
        double value = file.getDouble(field.path(), field.fallback());
        return field.times() == null ? value : value * file.getDouble(field.times(), 1);
    }

    /** @return null when the value may be saved, otherwise why not */
    public static String check(Field field, Object wanted) {
        if (field.kind() == Kind.SWITCH) return wanted instanceof Boolean ? null : "That needs on or off";
        if (!(wanted instanceof Number number)) return "That needs a number";
        double d = number.doubleValue();
        if (!(d >= field.min() && d <= field.max())) {
            return "That needs to be " + Limit.range(field.min(), field.max());
        }
        if ((field.kind() == Kind.WHOLE || field.kind() == Kind.TICKS) && d != Math.rint(d)) {
            return "That needs a whole number";
        }
        return null;
    }

    /** What to write in the file for a value that passed {@link #check}. */
    public static Map<String, Object> changes(Field field, Object wanted) {
        Map<String, Object> changes = new LinkedHashMap<>();
        if (wanted instanceof Number number) {
            double d = number.doubleValue();
            boolean whole = field.kind() == Kind.WHOLE || field.kind() == Kind.TICKS;
            changes.put(field.path(), whole ? (Object) (int) d : (Object) d);
            if (field.times() != null) changes.put(field.times(), 1.0);
        } else {
            changes.put(field.path(), wanted);
        }
        return changes;
    }

    // ---- The two bosses. A fallback here must match the one the mode's own config uses ----

    private static List<Field> blueMoon() {
        List<Field> f = new ArrayList<>();
        String group = "The boss";
        f.add(toggle(group, "boss.enabled", "Boss appears", "Counts from the next time the mode runs.", true));
        f.add(number(group, "boss.health", "Health",
                "Half hearts players have to take off it. More = the fight lasts longer.", 1, 1_000_000_000, 500));
        f.add(number(group, "boss.armor", "Armor",
                "Softens what players do to it. A full set of diamond armor is 20.", 0, 30, 10));
        f.add(number(group, "boss.armor-toughness", "Armor toughness",
                "Makes its armor hold up better against strong hits. A full set of diamond armor has 8.", 0, 20, 5));
        f.add(number(group, "boss.knockback-resistance", "Knockback resistance",
                "How little hits push it around. 0 = like most mobs, 1 = it cannot be pushed.", 0, 1, 1));
        f.add(ticks(group, "boss.spawn-delay-ticks", "Appears after", "Counts from the next time the mode runs.", 0, 12000, 100));

        group = "Laser";
        f.add(toggle(group, "boss.super-laser.enabled", "Fires its laser",
                "Now and then it burns players with beams that follow them. While they are out it glows and cannot be hurt.", true));
        f.add(new Field(group, "boss.super-laser.damage", "Damage per hit",
                "Half hearts, before armor and enchants.", Kind.DAMAGE, 0, Limit.NONE, 12,
                "boss.super-laser.beam-damage-multiplier"));
        f.add(ticks(group, "boss.super-laser.damage-interval-ticks", "Time between hits",
                "While it fires, whoever is in a beam is hit this often. Less = more hits.", 1, 200, 20));
        f.add(ticks(group, "boss.super-laser.charge-ticks", "Warning before it fires",
                "Light gathers at the boss for this long. The others can use it to get away from whoever it aims at.", 1, 600, 40));
        f.add(ticks(group, "boss.super-laser.duration-ticks", "Fires for",
                "How long a beam burns. It follows its target all that time, so longer hurts a lot more.", 1, 1200, 60));
        f.add(ticks(group, "boss.super-laser.cooldown-ticks", "Rest between rounds",
                "From when the last beam is gone until it charges again. Players can only hurt it in between.", 20, 72000, 600));
        f.add(whole(group, "boss.super-laser.max-beams", "Beams at once", "One per player, up to this many.", 1, 10, 3));
        f.add(number(group, "boss.super-laser.beam-hit-radius", "Beam reach",
                "Blocks from the beam that still get hit.", 0.5, 20, 3));
        f.add(toggle(group, "boss.super-laser.heals-boss", "Laser heals the boss",
                "It gets health back as long as a beam burns, also when it hits nobody.", false));
        f.add(number(group, "boss.super-laser.heal-per-tick", "Healed each hit",
                "Half hearts, for each beam and as often as the beam hits. Only counts while the switch above is on.", 0, 1_000_000, 50));

        group = "How its hits land";
        f.add(toggle(group, "boss.take-health-only", "Only take health",
                "The laser and tornados take health away with no knockback, flinch or armor wear. "
                        + "Armor, Protection and custom enchants still count. Off: a normal hit.", true));

        group = "Tornados";
        f.add(whole(group, "boss.tornados.count", "How many",
                "They circle on the ground below the boss and lift and hurt whoever they catch. 0 = none.", 0, 12, 3));
        f.add(new Field(group, "boss.tornados.damage", "Damage per hit",
                "Half hearts, before armor and enchants.", Kind.DAMAGE, 0, Limit.NONE, 4, null));
        f.add(ticks(group, "boss.tornados.damage-interval-ticks", "Time between hits",
                "Whoever stays in a tornado is hurt again after this time. Less = more hits.", 1, 200, 20));
        f.add(number(group, "boss.tornados.catch-radius", "Width",
                "Players this many blocks from its middle are caught. More = harder to stay out of them.", 0.5, 20, 3));
        f.add(number(group, "boss.tornados.height", "Height (blocks)",
                "How high they reach from the ground. Players well above that are safe from them.", 2, 40, 8));
        f.add(number(group, "boss.tornados.orbit-radius", "Distance from the boss",
                "In blocks, from the spot right below it. More = they come past a bigger part of the land.", 1, 60, 8));
        f.add(number(group, "boss.tornados.launch-power", "Upward throw",
                "How hard whoever is caught is thrown up. 0 does not lift anyone.", 0, 4, 0.8));

        group = "Flying";
        f.add(number(group, "boss.float-height", "Height above players",
                "In blocks. More = harder to hit. In phase 4 it comes 10 blocks lower.", 3, 120, 25));
        f.add(number(group, "boss.orbit-radius", "Circles at",
                "Blocks to the side of the players. 0 = it stays right above them.", 0, 80, 15));
        f.add(number(group, "boss.orbit-speed", "Circling speed",
                "With 0.02 once around takes about 16 seconds, in phase 4 it is 2.5 times as fast. 0 = it does not circle.", 0, 0.2, 0.02));
        f.add(number(group, "boss.move-speed", "Flying speed",
                "Blocks a tick: 0.3 is 6 blocks a second, and a player sprints at 5.6. In phase 4 it is 2.5 times as fast.", 0.05, 2, 0.3));
        f.add(number(group, "boss.detection-range", "Sees players within",
                "In blocks. It does not go after players who are further away.", 16, 1000, 100));

        group = "Phases";
        f.add(share(group, "boss.phase2-threshold", "Phase 2 at",
                "When it has this much of its health left. From then on it flies 1.5 times as fast.", 0.75));
        f.add(share(group, "boss.phase3-threshold", "Phase 3 at",
                "When it has this much of its health left. From then on it flies twice as fast as at first.", 0.5));
        f.add(share(group, "boss.phase4-threshold", "Phase 4 at",
                "When it has this much of its health left. It then comes lower and flies 2.5 times as fast as at first.", 0.25));
        int[] waits = {120, 100, 80, 60};
        for (int phase = 1; phase <= 4; phase++) {
            f.add(ticks(group, "boss.attack-cooldown.phase-" + phase, "Special move every, phase " + phase,
                    "The time between two of its own moves in this phase. Less = players get fewer breaks.", 20, 72000, waits[phase - 1]));
        }
        return List.copyOf(f);
    }

    private static List<Field> seer() {
        List<Field> f = new ArrayList<>();
        String group = "Health and orbs";
        f.add(whole(group, "orbs.count", "Orbs to break",
                "The Seer dies when all of them are broken. Counts from the next time the mode runs.", 1, 10, 10));
        // Ten of these must still fit under the most health a mob can have
        f.add(whole(group, "orbs.health-per-orb", "Health per orb",
                "The boss has this much for each orb that is left. It only shows on its health bar.", 1, 100_000_000, 10_000_000));
        // Nothing reads this one: an orb is an ordinary block, and breaks like one
        f.add(number(group, "orbs.hardness-multiplier", "Orbs take this much longer to break",
                "Does nothing at the moment: an orb breaks as fast as any other block of its kind.", 0.1, 50, 5));
        f.add(number(group, "orbs.break-health-divisor", "Breaking one divides your health by",
                "What it costs the player who breaks an orb: 2 = half of the health they have left, 1 = nothing. It never kills.", 1, 20, 2));
        f.add(number(group, "orbs.break-knockback", "Throw back from a broken orb",
                "How hard the player who breaks an orb is thrown backwards. 0 = they only hop up a little.", 0, 10, 2));

        group = "Beam";
        f.add(new Field(group, "boss.beam-damage-per-tick", "Damage per hit", "Half hearts, before armor and enchants.",
                Kind.DAMAGE, 0, Limit.NONE, 1, null));
        f.add(ticks(group, "boss.beam-damage-interval", "Time between hits",
                "Whoever stands in the beam is hit this often, so half the time hurts twice as much.", 1, 200, 2));
        f.add(number(group, "boss.beam-range", "Beam length (blocks)",
                "Players further away from the Seer than this are not hurt by its beam.", 5, 500, 50));

        group = "Flying";
        f.add(number(group, "boss.float-height", "Height above players",
                "In blocks above the player it is after. When it is more than the beam length, the beam reaches nobody.", 3, 120, 15));
        f.add(number(group, "boss.move-speed", "Flying speed",
                "Blocks a tick: 0.3 is 6 blocks a second, and a player sprints at 5.6. More = harder to get away from.", 0.05, 2, 0.3));
        f.add(number(group, "boss.detection-range", "Sees players within",
                "In blocks. It does not go after players who are further away.", 16, 1000, 500));
        f.add(number(group, "boss.scale", "Size",
                "How big it looks: 6 = twice as big as usual. Counts from the next time the mode runs.", 0.5, 10, 3));
        return List.copyOf(f);
    }

    private static Field toggle(String group, String path, String label, String help, boolean fallback) {
        return new Field(group, path, label, help, Kind.SWITCH, 0, 1, fallback ? 1 : 0, null);
    }

    private static Field number(String group, String path, String label, String help,
                                double min, double max, double fallback) {
        return new Field(group, path, label, help, Kind.NUMBER, min, max, fallback, null);
    }

    private static Field whole(String group, String path, String label, String help,
                               double min, double max, double fallback) {
        return new Field(group, path, label, help, Kind.WHOLE, min, max, fallback, null);
    }

    private static Field ticks(String group, String path, String label, String help,
                               double min, double max, double fallback) {
        return new Field(group, path, label, help, Kind.TICKS, min, max, fallback, null);
    }

    private static Field share(String group, String path, String label, String help, double fallback) {
        return new Field(group, path, label, help, Kind.SHARE, 0, 1, fallback, null);
    }
}
