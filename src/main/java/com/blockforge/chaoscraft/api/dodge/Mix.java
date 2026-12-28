package com.blockforge.chaoscraft.api.dodge;

/** How often the simple attacks, that hurt within a radius, come up next to the ones that have to be dodged. */
final class Mix {
    private Mix() {}

    /** Simple attacks sent for every other one, unless a mode's file says otherwise. */
    static final double SIMPLE_PER_DODGE = 1.8;

    /**
     * What to multiply the simple attacks' chances by, so that together they are picked this many
     * times as often as all the others together, however many there are of each.
     *
     * @param simple the simple attacks' chances added up
     * @param others everyone else's chances added up
     * @param wanted simple attacks for every other one
     */
    static double simpleScale(double simple, double others, double wanted) {
        // With only one kind to choose from there is nothing to share out
        if (wanted > 0 && (simple <= 0 || others <= 0)) return 1;
        return wanted <= 0 ? 0 : wanted * others / simple;
    }
}