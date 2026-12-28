package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.toggle;

/** Attacks only this mode could have. */
public final class DevilsDreamUnique {
    private DevilsDreamUnique() {}

    public static final List<DodgeSpec> LIST = List.of(
            job("false_awakening", "False Awakening", BLOCK, 3, Set.of(UNMASK, SNEAK, JUMP),
                    "You have woken up... haven't you? One thing in the room is still dreaming: punch it. "
                            + "Duck the morning bar and hop the ripples. A wrong punch adds dread.",
                    FalseAwakening::new,
                    option("layers", 3, 2, 4, "Dreams to wake from"),
                    option("sweep-ticks", 84, 70, 130, "Ticks between sweeps"),
                    option("wake-ticks", 24, 16, 40, "Ticks to wake again")),
            job("borrowed_face", "Which One Is You?", ARENA, 2, Set.of(UNMASK, REPOSITION),
                    "Every double copies your steps except the one wearing your face wrong: it goes the other way. "
                            + "Walk, watch, punch it, and keep off the cracks.",
                    BorrowedFace::new,
                    option("doubles", 4, 3, 5, "Copies of you"),
                    option("rounds", 3, 2, 4, "Liars to find"),
                    option("stamp-ticks", 60, 44, 90, "Ticks between stamps")),
            job("corner_of_your_eye", "Corner of Your Eye", ARENA, 3, Set.of(GATHER, LOOK_AWAY, REPOSITION),
                    "The little lights only let themselves be caught while you are not looking at them. "
                            + "Back into them, and mind the hands.",
                    CornerOfEye::new,
                    option("wisps", 5, 3, 7, "Lights to catch"),
                    option("claw-ticks", 44, 30, 80, "Ticks between hands"),
                    option("drift", 1.0, 0, 2, "How far the lights wander")),
            job("pull_yourself_together", "Pull Yourself Together", ARENA, 2, Set.of(GATHER, REPOSITION, JUMP),
                    "Pick your pieces back up, your running legs too. Step out of the crossed shears and hop the "
                            + "ripples: getting hit shakes a piece loose.",
                    PullTogether::new,
                    option("pieces", 4, 3, 5, "Pieces of you"),
                    option("snip-ticks", 50, 36, 90, "Ticks between snips"),
                    option("flee-speed", 0.12, 0.06, 0.16, "How fast your legs run")),
            job("passing_thoughts", "Grab Your Thoughts", BLOCK, 2, Set.of(GATHER, JUMP, REPOSITION),
                    "Catch every thought before the pins do. Jump for the high ones.",
                    PassingThoughts::new,
                    option("thoughts", 5, 3, 7, "Thoughts"),
                    option("high", 3, 0, 7, "How many float high"),
                    option("pin-ticks", 50, 36, 90, "Ticks between pins")),
            job("still_knocking", "It Is Still Knocking", BLOCK, 3, Set.of(CARRY, STAND_STILL, REPOSITION),
                    "Carry the coffin to the grave. When it knocks, do not move at all until it stops.",
                    StillKnocking::new,
                    option("cycle-ticks", 80, 66, 120, "Ticks between knockings"),
                    option("freeze-ticks", 12, 8, 18, "Ticks of holding still"),
                    option("hands", 2, 0, 3, "Hands from the graves")),
            job("closer_you_get", "The Closer You Get", ARENA, 2, Set.of(CARRY, REPOSITION, JUMP),
                    "Take the candle to your bed. It slides away from you as you near it, so keep following. "
                            + "Jump the floorboards.",
                    CloserYouGet::new,
                    option("flees", 2, 1, 4, "Times the bed slips away"),
                    option("board-ticks", 48, 36, 90, "Ticks between floorboards")),
            job("eyes_shut", "Don't Open Your Eyes", BLOCK, 2, Set.of(HOLD, LOOK_AWAY, JUMP),
                    "Lie on the pillow with your back to the grinning thing, turn as it circles, and hop its tail.",
                    EyesShut::new,
                    option("hold-ticks", 100, 60, 200, "Ticks of sleep needed"),
                    option("orbit", 1.0, 0.5, 1.6, "How fast it circles"),
                    option("tail-ticks", 60, 44, 100, "Ticks between tail sweeps")),
            job("pretend_to_sleep", "Pretend You Are Asleep", BLOCK, 3, Set.of(HOLD, SNEAK, JUMP, REPOSITION),
                    "Get on the bed and crouch until it believes you. Hop the claw, roll away from the finger, "
                            + "then lie down again.",
                    PretendToSleep::new,
                    option("asleep-ticks", 120, 80, 220, "Ticks of pretending"),
                    option("poke-ticks", 46, 36, 80, "Ticks between pokes"),
                    option("sweep-ticks", 70, 56, 120, "Ticks between claw sweeps")),
            job("blind_the_watchers", "Blind the Watchers", ARENA, 2, Set.of(STRIKE, REPOSITION),
                    "The eyes burn whatever they look at. Come round behind each one and punch it shut.",
                    BlindWatchers::new,
                    option("eyes", 4, 3, 5, "Eyes"),
                    option("hits", 2, 1, 3, "Punches to shut one"),
                    option("turn", 1.0, 0.6, 1.5, "How fast they turn"),
                    option("length", 7, 5, 8, "How far they see")),
            job("off_your_chest", "Get It Off Your Chest", BLOCK, 3, Set.of(STRIKE, JUMP, SNEAK, REPOSITION),
                    "Something sits on your sleeping body. Punch it off and chase it from post to post. "
                            + "Duck the wings, hop the tail.",
                    OffYourChest::new,
                    option("knocks", 6, 3, 10, "Punches needed"),
                    option("beat-ticks", 44, 34, 70, "Ticks between its swipes"),
                    option("hop-ticks", 10, 8, 20, "Ticks it takes to hop")),
            job("return_to_sender", "Return to Sender", BLOCK, 2, Set.of(REFLECT, REPOSITION),
                    "Punch each dream back into the face that breathed it. Red ones are nightmares: "
                            + "never touch them, step aside.",
                    ReturnToSender::new,
                    option("returns", 4, 2, 7, "Dreams to send back"),
                    option("nightmares", 2, 0, 3, "Nightmares mixed in"),
                    option("flight-ticks", 36, 28, 50, "Ticks a dream is in the air")),
            job("let_them_fight", "Let Your Nightmares Fight", ARENA, 2, Set.of(LURE, REPOSITION),
                    "Stand between your two nightmares until both have taken aim, then step out of the way "
                            + "and let them crash. Each crash eases your dread.",
                    LetThemFight::new,
                    option("crashes", 3, 2, 5, "Crashes needed"),
                    option("stalk-ticks", 56, 40, 90, "Ticks they stalk"),
                    option("charge-width", 1.8, 1.4, 2.6, "Charge width")),
            job("last_nights_gallop", "Last Night's Gallop", ARENA, 3, Set.of(LURE, JUMP, REPOSITION),
                    "Lead the night mare across a track she has already set alight and she throws a shoe. "
                            + "Get out of her way, and jump the fires.",
                    LastNightsGallop::new,
                    option("shoes", 3, 2, 4, "Shoes to make her throw"),
                    option("stare-ticks", 50, 40, 70, "Ticks she stares before running"),
                    option("charge-width", 2.0, 1.4, 2.6, "Charge width")),
            job("count_backwards", "Count Backwards", BLOCK, 2, Set.of(ORDER, JUMP, REPOSITION),
                    "Punch the posts from most skulls to fewest. A miscount starts you over. Hop the gas and "
                            + "step away from the needle.",
                    CountBackwards::new,
                    option("numbers", 5, 3, 6, "Number to count from"),
                    option("gas-ticks", 52, 40, 90, "Ticks between gas and needle"),
                    toggle("shuffle", true, "Posts trade places")),
            job("sleepwalk_backwards", "Sleepwalk in Reverse", ARENA, 2, Set.of(ORDER, JUMP, REPOSITION),
                    "Watch your sleepwalking self lay footprints, then step on them again from the last to the "
                            + "first. Lingering on a wrong one loses you a step.",
                    SleepwalkBackwards::new,
                    option("steps", 6, 4, 9, "Footprints"),
                    option("grab-ticks", 46, 34, 80, "Ticks between grabs")),
            dodge("it_learns_you", "It Learns Your Step", BLOCK, 2, 80, Set.of(REPOSITION),
                    "It strikes where you are and where you would be if you did again what you did last. "
                            + "Never dodge the same way twice.",
                    LearnsYourStep::new,
                    option("rounds", 8, 4, 12, "Strikes"),
                    option("gap-ticks", 44, 34, 70, "Ticks between strikes"),
                    option("radius", 1.7, 1.3, 2.2, "Size of a strike")),
            dodge("favourite_corner", "Your Favourite Corner", ARENA, 2, 80, Set.of(REPOSITION, KEEP_MOVING, JUMP),
                    "The quarter of the room you have been in most goes up in flames. Do not settle, and hop the "
                            + "seams when they flare.",
                    FavouriteCorner::new,
                    option("reckonings", 7, 4, 10, "Reckonings"),
                    option("period-ticks", 56, 44, 90, "Ticks between reckonings"),
                    option("smoulder-ticks", 24, 10, 40, "Ticks a quarter burns"),
                    toggle("flares", true, "Seams flare")),
            dodge("hide_behind_yourself", "Hide Behind Yourself", ARENA, 3, 110, Set.of(COVER, JUMP, REPOSITION),
                    "A stone you is left where you stood. Get behind it before the eye opens, then hop the ripple.",
                    HideBehindYourself::new,
                    option("looks", 5, 3, 8, "Times the eye looks"),
                    option("look-ticks", 52, 40, 80, "Ticks to get behind"),
                    option("statue-width", 1.4, 1.1, 1.8, "Statue width")),
            dodge("deja_vu", "Déjà Vu", ARENA, 3, 110, Set.of(REPOSITION, JUMP),
                    "Remember the order the room throws itself at you. It happens again, faster and unmarked: "
                            + "watch which furniture rears.",
                    DejaVu::new,
                    option("strikes", 5, 3, 7, "Blows in the pattern"),
                    option("passes", 2, 2, 3, "Times it happens"),
                    option("gap-ticks", 46, 38, 70, "Ticks between blows"),
                    option("replay", 0.75, 0.65, 1.0, "Gap on the replay")),
            dodge("sign_the_contract", "Sign on the Line", ARENA, 2, 80, Set.of(REPOSITION, JUMP),
                    "Everything burns but two seals. Gold is close and costs you dread. Black is small and far "
                            + "and free: hop the ink to reach it.",
                    SignTheContract::new,
                    option("clauses", 5, 3, 7, "Clauses"),
                    option("read-ticks", 60, 46, 90, "Ticks to read each one"),
                    toggle("ink", true, "Ink line")),
            dodge("stage_fright", "Stage Fright", ARENA, 3, 55, Set.of(KEEP_MOVING, REPOSITION, SNEAK, WATCH),
                    "Dance and never stop while the spotlights hunt you, duck the roses, and look at the critic "
                            + "when they stand up.",
                    StageFright::new,
                    option("acts", 3, 2, 4, "Acts"),
                    option("spotlights", 2, 1, 3, "Spotlights"),
                    option("rose-gap", 16, 12, 30, "Ticks between rose volleys")),
            dodge("breathing_room", "The Room Breathes", ARENA, 2, 80, Set.of(REPOSITION, JUMP),
                    "Stay between the closing walls and the middle that bursts. Hop the shiver and the tongue.",
                    RoomBreathes::new,
                    option("breaths", 5, 3, 8, "Breaths"),
                    option("breath-ticks", 80, 64, 120, "Ticks in a breath"),
                    option("smallest", 3.5, 3.0, 4.5, "How far in the walls come")),
            dodge("nervous_habits", "Nervous Habits", BLOCK, 2, 80, Set.of(JUMP, SNEAK),
                    "Hop the low scythe, duck the high one, and do neither until it really swings: every flinch "
                            + "is sent back at you.",
                    NervousHabits::new,
                    option("swings", 8, 5, 12, "Swings"),
                    option("gap-ticks", 34, 30, 56, "Ticks between swings"),
                    option("feints", 2, 0, 4, "Lies"),
                    option("tell-ticks", 18, 14, 28, "Ticks of wind-up")),
            dodge("calm_down", "Calm Down", BLOCK, 2, 80, Set.of(KEEP_MOVING),
                    "Walk round with the arms, and turn when they do. Running feeds the heart and spins them faster; "
                            + "never run and you leave calmer.",
                    CalmDown::new,
                    option("arms", 3, 2, 4, "Arms"),
                    option("turn-speed", 1.0, 0.6, 1.5, "Turning speed"),
                    option("reversals", 2, 0, 4, "Times they turn about"),
                    option("active-ticks", 260, 160, 500, "Ticks it beats")),
            dodge("you_survived", "You Survived!", ARENA, 2, 80, Set.of(REPOSITION, JUMP),
                    "You have not. Don't stand about celebrating. The present bites, though a quick touch of it "
                            + "eases your dread.",
                    YouSurvived::new,
                    option("endings", 2, 1, 3, "False endings"),
                    option("flurry", 4, 2, 7, "Blows before each"),
                    option("calm-ticks", 44, 36, 70, "Ticks of false calm")),
            dodge("look_before_you_land", "Look Before You Land", BLOCK, 2, 80, Set.of(JUMP, REPOSITION),
                    "Leap the drum's ripples, and be gone from where you landed before the mouth opens there.",
                    LookBeforeYouLand::new,
                    option("beats", 8, 5, 12, "Drum beats"),
                    option("gap-ticks", 42, 34, 64, "Ticks between beats"),
                    option("mouth-size", 1.3, 1.0, 1.8, "Size of the mouths"),
                    option("doubles", 2, 0, 4, "Double beats")),
            dodge("crawling_wallpaper", "Crawling Wallpaper", ARENA, 2, 55, Set.of(KEEP_MOVING, JUMP),
                    "Pick a square between the vines and move with it. Hop the shivers from the middle.",
                    CrawlingWallpaper::new,
                    option("active-ticks", 280, 160, 500, "Ticks it crawls"),
                    option("spacing", 4, 3.4, 5, "Width of a square"),
                    option("drift", 1.0, 0.6, 1.4, "How fast it crawls"),
                    option("flare-ticks", 70, 46, 120, "Ticks between shivers")),
            dodge("go_back", "Go Back Where You Were", BLOCK, 2, 80, Set.of(REPOSITION, JUMP),
                    "Leave your flag when it drives you off, and be back on it before everything else is gone. "
                            + "At the end, return to the first.",
                    GoBack::new,
                    option("rounds", 4, 2, 6, "Flags"),
                    option("away-ticks", 56, 46, 90, "Ticks before you must be back"),
                    option("safe", 1.3, 1.1, 2.0, "Size of the safe spot")),
            dodge("flooded_bedroom", "The Flooded Bedroom", ARENA, 2, 55, Set.of(JUMP, REPOSITION),
                    "Only a bed floats, and not for long. Leap the channel to the next one before yours goes under.",
                    FloodedBedroom::new,
                    option("rounds", 6, 4, 10, "Beds to cross"),
                    option("stay-ticks", 56, 44, 90, "Ticks a bed floats")));

    /** A dodge: nothing to do but not be there. */
    private static DodgeSpec dodge(String id, String name, DodgeSpec.Kind kind, int tier, int damage,
                                   Set<DodgeSpec.Move> moves, String howTo, Supplier<DodgeScript> script,
                                   DodgeSpec.Option... own) {
        double percent = damage >= 110 ? 30 : damage >= 80 ? 22 : 15;
        return DodgeSpec.of(id, name, kind, tier, moves, false, howTo, 34, damage, percent, script, own);
    }

    /** A job that hits hard when it is failed. */
    private static DodgeSpec job(String id, String name, DodgeSpec.Kind kind, int tier, Set<DodgeSpec.Move> moves,
                                 String howTo, Supplier<DodgeScript> script, DodgeSpec.Option... own) {
        return DodgeSpec.of(id, name, kind, tier, moves, false, howTo, 34, tier >= 3 ? 110 : 80,
                tier >= 3 ? 30 : 22, script, own);
    }
}
