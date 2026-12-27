package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** The second warren of ModelEngine bosses: see {@link Fiend}. */
final class ChainFiends {
    private ChainFiends() {}

    static final List<DodgeSpec> LIST = List.of(
            fiend("rat_king", "The Oubliette Rat King", Set.of(UNMASK, JUMP, REPOSITION), RatKing::new, 850, 3,
                    "Leave its scurry's lane, jump its lashing tails, step out from under the rats it flings and out "
                            + "of its gnawing rings. When five rats squat round the yard, watch the one with the key "
                            + "change places, then punch it."),
            fiend("manacle_scorpion", "The Manacle Scorpion", Set.of(STRIKE, JUMP, REPOSITION),
                    ManacleScorpion::new, 900, 3,
                    "Stand in the middle when its pincers flash out, then step aside as they shut. Leave the line its "
                            + "sting walks, jump the ball it drags round and back. When its tail jams, smash the three "
                            + "joints."),
            fiend("lodestone_crab", "The Lodestone Crab", Set.of(HOLD, JUMP, REPOSITION), LodestoneCrab::new, 900, 3,
                    "Run straight out when it starts to pull, leave the lane it charges sideways down, jump both rings "
                            + "of its clapping claws, and step clear of the iron it shakes off. When it pulls the whole "
                            + "yard down, stand on the copper plate to ground it.",
                    option("pull", 0.07, 0.04, 0.09, "How hard its magnet drags you")),
            fiend("gang_crawler", "The Gang Crawler", Set.of(CARRY, JUMP, REPOSITION), GangCrawler::new, 950, 3,
                    "Get out of the lane it charges down. Stand in the ring of its noose, then step in or out as it "
                            + "draws tight. Stand between the ribs of its stabbing legs and jump its tail's rings. When "
                            + "it thrashes, carry the three cuffs to it."),
            fiend("rust_moth", "The Rust Moth", Set.of(LURE, LOOK_AWAY, REPOSITION), RustMoth::new, 850, 2.5,
                    "Stand on a white square when the black ones strike, then on a black one. Step out of the curve it "
                            + "swoops along, and turn your back when the eyes on its wings open. When it wants a light, "
                            + "take the lantern and lead it into the furnace."),
            fiend("oubliette_maw", "The Oubliette Maw", Set.of(REFLECT, JUMP, SNEAK, REPOSITION), OublietteMaw::new,
                    900, 2,
                    "Stand between its two tongues, then step off the middle. Run when it starts to swallow, move "
                            + "from under what it spits and jump the ring after. Jump its tongue going out, duck it "
                            + "coming back. When it spits kegs, punch three back down its throat.",
                    option("pull", 0.07, 0.04, 0.09, "How hard it sucks you in")),
            fiend("gallows_strider", "The Gallows Strider", Set.of(STRIKE, JUMP, SNEAK, REPOSITION),
                    GallowsStrider::new, 950, 4.5,
                    "Get from under its three strides. Duck its weights as they come round high, jump them coming "
                            + "back low, step off the line it drops them in, and run between its legs when it whirls "
                            + "them wide. Cut the lashings at both knees to topple it."),
            fiend("anvil_tortoise", "The Anvil Tortoise", Set.of(REFLECT, JUMP, SNEAK, REPOSITION),
                    AnvilTortoise::new, 950, 3,
                    "Step off the line of its neck and of its spinning shell, which comes back. Jump both rings it "
                            + "stamps out and duck its steam. When it flings itself at you, punch the shell back into "
                            + "the wall three times."),
            fiend("three_lifers", "The Three Lifers", Set.of(ORDER, JUMP, SNEAK, REPOSITION),
                    ThreeLifers::new, 950, 4.5,
                    "Stand between the lanes of their rolling balls, jump the chain they swing, stay close or far when "
                            + "they swing the tall one and duck the chain after. Then punch the three locks on their "
                            + "chests in the order shown."),
            fiend("lockjaw", "Lockjaw", Set.of(GATHER, JUMP, REPOSITION),
                    Lockjaw::new, 900, 3,
                    "Get out from in front of its bite and out from under its bounds. Sit in the middle of the first "
                            + "fall of coin, then leave it. Jump the tongue when it drags. When it spits out its keys, "
                            + "run down all five while it pounces."),
            fiend("breaking_wheel", "The Breaking Wheel", Set.of(LURE, JUMP, SNEAK, REPOSITION),
                    BreakingWheel::new, 950, 4.5,
                    "Get off its rolling line both ways, jump the rings when it falls, stand between its spokes and duck "
                            + "its chains. When it gives chase, put an iron post between you and it, twice."),
            fiend("censer_penitent", "The Censer Penitent", Set.of(HOLD, KEEP_MOVING, JUMP, SNEAK, REPOSITION),
                    CenserPenitent::new, 900, 3,
                    "Jump its censer on the way over and duck it on the way back. Keep walking through its smoke and "
                            + "stand between the cracks. When it lights the braziers, stand over each until it dies."),
            fiend("shackle_mantis", "The Shackle Mantis", Set.of(STRIKE, STAND_STILL, JUMP, SNEAK, REPOSITION),
                    ShackleMantis::new, 900, 3,
                    "Stay put between its two slashes, then step aside. Clear the spot it leaps at and jump the ring, "
                            + "duck then jump its shears, and freeze when it looks. Cut the four irons off its ankles."),
            fiend("gaol_snail", "The Gaol Snail", Set.of(CARRY, JUMP, SNEAK, REPOSITION),
                    GaolSnail::new, 950, 4,
                    "Leave its line of slime and come back before the two beside it. Get out from in front of the "
                            + "tipping tower, then into its front. Duck its eyes, jump its rings, and haul three sacks "
                            + "of salt to its face."),
            fiend("boiler_stoker", "The Boiler Stoker", Set.of(ORDER, COVER, SNEAK, REPOSITION),
                    BoilerStoker::new, 950, 3.5,
                    "Stand between its two pistons and leave before the third. Get inside its arcs of coal, duck its "
                            + "steam and get behind a coal heap when the firebox opens. Then open the four valves "
                            + "in the order of their pips."));

    /** A boss with a job, set up the way they all are. */
    private static DodgeSpec fiend(String id, String name, Set<DodgeSpec.Move> moves, Supplier<DodgeScript> script,
                                   int health, double hitbox, String howTo, DodgeSpec.Option... more) {
        List<DodgeSpec.Option> options = new ArrayList<>(List.of(
                option("attacks", 5, 3, 9, "Number of attacks before it falls"),
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks")));
        options.addAll(List.of(more));
        return DodgeSpec.of(id, name, MODEL, 3, moves, false, howTo, 30, 120, 28, script,
                options.toArray(DodgeSpec.Option[]::new));
    }
}
