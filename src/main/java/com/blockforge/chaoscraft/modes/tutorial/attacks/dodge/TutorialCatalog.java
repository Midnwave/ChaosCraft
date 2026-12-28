package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;

/** Every attack of this mode. */
public final class TutorialCatalog {
    private TutorialCatalog() {}

    /** Attacks that aim ahead of runners or keep them on a shorter leash: id, ticks ahead, share of the room. */
    private static final String SHARPENED = """
            boomerang         20 1
            circle_time        8 1
            claw_machine       8 1
            fireball_practice  0 0.85
            music_box          0 0.75
            paper_planes      28 1
            patches_zombie    20 1
            serve_and_return   0 0.6
            shackle_lesson     0 0.45
            star_chart         0 0.6
            thin_ice           0 0.85
            toy_express        8 1
            tumbles_stacker   14 1
            yoyo_tricks       20 1
            """;

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>();
        all.addAll(TutorialBlocks.LIST);
        all.addAll(TutorialArena.LIST);
        all.addAll(TutorialBosses.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.tutorial.attacks.reflex.TutorialReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.tutorial.attacks.display.TutorialDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.tutorial.attacks.scenery.TutorialScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.tutorial.attacks.unique.TutorialUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.tutorial.attacks.classic.TutorialClassics.LIST);
        // These stand on the ground, so they come up again ahead of a player who walks out.
        // Everything else rolls, floats, creeps or falls, and slides after them.
        List<DodgeSpec> chasing = DodgeSpec.cuttingOff(DodgeSpec.fenced(all, "falling_schoolhouse", "rolling_shelves"),
                "buddy_bells", "cake_time", "campfire_safety", "chemistry_class", "class_photo", "claw_machine",
                "colour_class", "crossing_patrol", "cuckoo_clock", "cup_shuffle", "dance_mat", "difficulty_dial",
                "dodgeball_dummies", "domino_run", "earthquake_drill", "exam_lamps", "follow_the_tune",
                "giant_hopscotch", "giant_pinwheel", "gnome_garden", "gown_and_cap", "graduation_test",
                "grand_tour", "group_project", "hide_and_seek", "hot_brand", "hot_floor", "limbo_swing",
                "marching_drum", "memory_exam", "mental_maths", "metronome", "missing_piece", "mole_mallet",
                "moon_gravity_class", "music_box", "no_copying", "paint_post", "party_popper", "peekaboo_box",
                "pinata_party", "popcorn_panic", "practical_exam", "quiet_library", "revolving_door",
                "rocket_countdown", "rot_lesson", "seesaw_swap", "shackle_lesson", "shield_drill", "shrine_tour",
                "sneeze_season", "spelling_bee", "sprinkler_trouble", "star_chart", "star_grab", "storm_drill",
                "target_practice", "tuck_shop", "under_the_bed", "wake_the_sunflower", "walk_the_stage",
                "water_fight");
        return DodgeSpec.sharpened(chasing, SHARPENED);
    }
}
