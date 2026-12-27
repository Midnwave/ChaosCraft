package com.blockforge.chaoscraft.api.difficulty;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.api.difficulty.Knob.*;

/** A named, ready-made difficulty. */
public record Preset(String id, String name, String description, Profile profile, boolean builtIn) {

    /** The ready-made presets, gentlest first, then the special ones. */
    public static List<Preset> builtIns() {
        List<Preset> list = new ArrayList<>();

        add(list, "showcase", "Showcase", "No damage, slow and one at a time: for looking at attacks.",
                HARMLESS, 1, COACHING, 1, WARNING, 2, SPEED, 0.7, PACE, 0.6, AT_ONCE, 0.25, RAMP, 0, SHACKLES, 0,
                FOLLOW, 0);
        add(list, "practice", "Practice", "Nothing hurts. Learn each dodge with tips on screen.",
                HARMLESS, 1, COACHING, 1, WARNING, 1.75, SPEED, 0.8, PACE, 0.8, AT_ONCE, 0.5, RAMP, 0, SHACKLES, 0);
        add(list, "story", "Story", "Very gentle. For people who want to see the mode, not fight it.",
                DAMAGE, 0.35, WARNING, 1.6, SPEED, 0.85, PACE, 0.7, AT_ONCE, 0.6, MAX_TIER, 1, COACHING, 1,
                SHACKLES, 0);
        add(list, "relaxed", "Relaxed", "Soft hits and long warnings.",
                DAMAGE, 0.5, WARNING, 1.4, SPEED, 0.9, PACE, 0.7, AT_ONCE, 0.6, MAX_TIER, 2, SHACKLES, 0.5);
        add(list, "easy", "Easy", "A friendly round with some bite.",
                DAMAGE, 0.65, WARNING, 1.3, SPEED, 0.9, PACE, 0.85, AT_ONCE, 0.75, MAX_TIER, 2, COACHING, 1);
        add(list, "casual", "Casual", "A little softer than normal.",
                DAMAGE, 0.8, WARNING, 1.15, PACE, 0.9, AT_ONCE, 0.9);
        add(list, "normal", "Normal", "The mode exactly as its own settings say.");
        add(list, "brisk", "Brisk", "Normal hits, coming quicker and with less warning.",
                PACE, 1.5, SPEED, 1.15, WARNING, 0.85, AT_ONCE, 1.25);
        add(list, "tough", "Tough", "Hits harder.",
                DAMAGE, 1.25, PACE, 1.3, WARNING, 0.9, SPEED, 1.1, AT_ONCE, 1.25);
        add(list, "hard", "Hard", "Faster, harder, shorter warnings.",
                DAMAGE, 1.35, WARNING, 0.8, SPEED, 1.2, PACE, 1.6, AT_ONCE, 1.5, RADIUS, 1.1);
        add(list, "veteran", "Veteran", "For players who know the dodges.",
                DAMAGE, 1.45, WARNING, 0.75, SPEED, 1.25, PACE, 1.8, AT_ONCE, 1.75, RADIUS, 1.15);
        add(list, "brutal", "Brutal", "Little room for mistakes.",
                DAMAGE, 1.7, WARNING, 0.72, SPEED, 1.32, PACE, 2, AT_ONCE, 2, RADIUS, 1.2);
        add(list, "nightmare", "Nightmare", "Relentless, with double shackles.",
                DAMAGE, 2, WARNING, 0.7, SPEED, 1.4, PACE, 1.9, AT_ONCE, 2, RADIUS, 1.25, SHACKLES, 2,
                HIT_CAP, 1.4);
        add(list, "impossible", "Impossible", "Not meant to be survived for long.",
                DAMAGE, 3, WARNING, 0.6, SPEED, 1.6, PACE, 2.5, AT_ONCE, 3, RADIUS, 1.35, SHACKLES, 2,
                HIT_CAP, 2);

        add(list, "fresh_start", "Fresh Start", "Early game: little health and weak armour. Flat hits are cut right down.",
                DAMAGE, 0.85, FLAT_DAMAGE, 0.15, HIT_CAP, 0.7, WARNING, 1.2, MAX_TIER, 2);
        add(list, "late_game", "Late Game", "Lots of health and top armour: fixed damage is raised to match.",
                DAMAGE, 1.15, FLAT_DAMAGE, 1.5, ARMOR, 0.6, WARNING, 0.95);
        add(list, "dodge_school", "Dodge School", "Light hits with tips, to get good at dodging.",
                DAMAGE, 0.4, COACHING, 1, WARNING, 1.2, PACE, 0.85, AT_ONCE, 0.5);
        add(list, "shackle_frenzy", "Shackle Frenzy", "Every hit chains or marks you twice over. Find the shrines.",
                SHACKLES, 2, DAMAGE, 0.6, PACE, 1.2);
        add(list, "giants", "Giants", "Huge, slow attacks.",
                SIZE, 1.5, RADIUS, 1.5, SPEED, 0.8, WARNING, 1.3, AT_ONCE, 0.75, BLOCK_LIMIT, 1.4);
        add(list, "swarm", "Swarm", "Many small quick ones that each hit lightly.",
                SIZE, 0.75, RADIUS, 0.75, AT_ONCE, 2.5, PACE, 2, DAMAGE, 0.5);
        add(list, "speed_demon", "Speed Demon", "Everything moves fast.",
                SPEED, 1.6, WARNING, 0.9, PACE, 1.3, DAMAGE, 0.8);
        add(list, "marathon", "Marathon", "For long sessions: lighter and more spread out.",
                DAMAGE, 0.6, PACE, 0.75, AT_ONCE, 0.75);
        add(list, "crowd", "Crowd", "For many players: more shared set pieces, fewer particles.",
                MIX_ENVIRONMENT, 2, PACE, 0.9, PARTICLES, 0.6, BLOCK_LIMIT, 1.5);
        add(list, "low_lag", "Low Lag", "Lighter on the server and on weak computers.",
                AT_ONCE, 0.6, PACE, 0.75, PARTICLES, 0.3, UPDATE_TICKS, 2, BLOCK_LIMIT, 0.5);
        return list;
    }

    /** {@code settings} is pairs of knob and value. */
    private static void add(List<Preset> list, String id, String name, String description, Object... settings) {
        Profile profile = new Profile();
        for (int i = 0; i < settings.length; i += 2) {
            profile.set((Knob) settings[i], ((Number) settings[i + 1]).doubleValue());
        }
        list.add(new Preset(id, name, description, profile, true));
    }
}
