package com.blockforge.chaoscraft.services.badges;

/** The ways to earn a badge. */
public enum How {
    GIVEN("given", "Staff give it out", false, null, 1, 1, Tally.NONE),
    SURVIVE("survive", "Survive rounds", true, "Rounds", 1, 100000, Tally.ADDS_UP),
    UNTOUCHED("untouched", "Survive a round without being hit", true,
            "Attacks that must have come at them", 10, 1000, Tally.NONE),
    CLOSE_CALL("close-call", "Survive a round with almost no health left", true,
            "Percent of health left, at most", 10, 100, Tally.NONE),
    LAST_STANDING("last-standing", "Be the only one alive at the end", true,
            "Players in the round, at least", 3, 200, Tally.NONE),
    DODGE("dodge", "Get through attacks unhurt", true, "Attacks", 100, 1000000, Tally.ADDS_UP),
    STREAK("streak", "Get through attacks in a row unhurt, in one round", true,
            "Attacks in a row", 15, 1000, Tally.BEST),
    KILLS("kills", "Kill mobs during rounds", true, "Mobs", 50, 1000000, Tally.ADDS_UP),
    CREATURES("creatures", "Beat the big creatures that attack during rounds", true, "Creatures", 1, 100000,
            Tally.ADDS_UP),
    BOSS("boss", "Beat a mode's boss", true, "Times", 1, 10000, Tally.ADDS_UP),
    ALL_MODES("all-modes", "Earn the badge of every mode", false, null, 1, 1, Tally.NONE),
    JOIN("join", "Join the server", false, null, 1, 1, Tally.NONE),
    PLACEHOLDER("placeholder", "Reach a number another plugin keeps", false, "Number to reach", 1, 1e12,
            Tally.NONE);

    /** How far along someone is: not shown, a number that grows, or the best they have done. */
    public enum Tally { NONE, ADDS_UP, BEST }

    private final String id;
    private final String label;
    private final boolean perMode;
    private final String amountLabel;
    private final double usual;
    private final double most;
    private final Tally tally;

    How(String id, String label, boolean perMode, String amountLabel, double usual, double most, Tally tally) {
        this.id = id;
        this.label = label;
        this.perMode = perMode;
        this.amountLabel = amountLabel;
        this.usual = usual;
        this.most = most;
        this.tally = tally;
    }

    /** How it is written in badges.yml. */
    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    /** Can it be tied to one mode? */
    public boolean perMode() {
        return perMode;
    }

    /** What its amount counts, or null when it has none. */
    public String amountLabel() {
        return amountLabel;
    }

    /** The amount a new badge starts with. */
    public double usual() {
        return usual;
    }

    public double most() {
        return most;
    }

    public Tally tally() {
        return tally;
    }

    /** The way with this id, or null. */
    public static How byId(String id) {
        for (How how : values()) {
            if (how.id.equalsIgnoreCase(id)) return how;
        }
        return null;
    }
}
