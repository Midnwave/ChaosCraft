package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.api.combat.DamageForAll;
import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** What debug mode says about an attack, in plain words, with the numbers it is really using. */
final class AttackFacts {
    private AttackFacts() {}

    /**
     * @param options its settings, with the mode's and the difficulty's changes already in them
     * @param percent whether damage is a share of health
     * @param damage  what one hit takes, before armour
     * @return the kind of attack first, then what it does, a line each
     */
    static List<String> of(DodgeSpec spec, Map<String, Double> options, boolean percent, DamageForAll.Range damage) {
        List<String> lines = new ArrayList<>();
        lines.add(switch (spec.category()) {
            case CLASSIC -> "SIMPLE ATTACK (damage radius)";
            case DODGE -> "DODGE ATTACK";
            case BLOCK_DISPLAY -> "BLOCK DISPLAY ATTACK";
            case ENVIRONMENTAL -> "ENVIRONMENTAL ATTACK";
            case MODEL_ENGINE -> "MODELENGINE CREATURE";
            case UNIQUE -> "UNIQUE ATTACK";
        });
        if (spec.harmless()) {
            lines.add("Harmless");
            return lines;
        }
        String hit = (damage.most() > damage.least() ? number(damage.least()) + " to " : "") + number(damage.most())
                + (percent ? "% of health" : " damage");
        if (spec.category() == DodgeSpec.Category.CLASSIC) {
            lines.add(hit + " every " + time(options.get(Aura.EVERY)));
            lines.add("Radius " + number(options.get(Aura.RADIUS) * options.get("size")) + " blocks, stays "
                    + time(options.get(Aura.LASTS)));
            double chase = options.get(Aura.CHASE);
            lines.add(chase > 0 ? "Comes after players at " + number(chase) + " blocks a second" : "Stands still");
            return lines;
        }
        lines.add(hit + " per hit");
        lines.add("Dodge: " + spec.moves().stream().sorted()
                .map(move -> move.name().toLowerCase(Locale.ROOT).replace('_', ' ')).collect(Collectors.joining(", ")));
        lines.add("If you walk off: " + walkingOff(options));
        double ahead = options.getOrDefault("aim-ahead", 0.0);
        if (ahead > 0) lines.add("Aims " + time(ahead) + " ahead of runners");
        return lines;
    }

    private static String walkingOff(Map<String, Double> options) {
        if (options.getOrDefault("chain-edge", 0.0) >= 0.5) return "the chain edge holds you";
        double follows = options.getOrDefault("keep-up", 0.0);
        if (follows < 0.5) return "it stays put";
        return follows >= DodgeSpec.CUTS_OFF - 0.5 ? "it cuts you off" : "it comes after you";
    }

    private static String time(double ticks) {
        return number(ticks) + " ticks (" + number(ticks / 20) + " s)";
    }

    /** At most two decimals, and none when they are zero. */
    private static String number(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        return text.replaceAll("\\.?0+$", "");
    }
}