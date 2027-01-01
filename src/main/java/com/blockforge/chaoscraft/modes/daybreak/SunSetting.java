package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.api.mode.ModeSetting;
import com.blockforge.chaoscraft.web.BossFields;
import com.blockforge.chaoscraft.web.BossFields.Kind;

import static com.blockforge.chaoscraft.web.BossFields.Kind.*;

/**
 * Every number and switch of Daybreak: where daybreak.yml keeps it, what it is called on the panel,
 * and what it may be. The file and the panel are both made from this list.
 */
public enum SunSetting implements ModeSetting {
    OPENING(Group.ROUND, "song.prepare-intro-seconds", "Intro of the music while preparing (seconds)",
            "The music plays this long in the dark before the warning, the countdown and the crates.",
            NUMBER, 0, 120, 12),
    PREPARE(Group.ROUND, "prepare.seconds", "Time to prepare (seconds)",
            "How long players have to build before the sun comes up, counted from the warning on.", WHOLE, 15, 3600, 200),
    LENGTH(Group.ROUND, "timer.default-seconds", "Time to survive (seconds)",
            "From sunrise to sunset. This is what the timer counts down.", WHOLE, 60, 3600, 570),
    FLASH(Group.ROUND, "timer-hud.flash-threshold-seconds", "Timer flashes red at (seconds left)",
            "The clock players see then blinks red, so they know it is nearly over. 0 = it only turns red once the time is up.",
            WHOLE, 0, 600, 60),
    INTRO(Group.ROUND, "song.intro-seconds", "Intro of the song (seconds)",
            "The song starts this long before sunrise, so its intro is over just as the sun comes up.",
            NUMBER, 0, 120, 12),
    TITLE_TIME(Group.ROUND, "prepare.title-seconds", "Warning title stays (seconds)",
            "How long the big warning stands on the screen when preparing begins. 0 = it is not shown.", NUMBER, 0, 60, 10),
    COUNTDOWN(Group.ROUND, "prepare.countdown", "Countdown on the action bar",
            "While preparing, players see how long it is until sunrise right above their hotbar.", true),
    BELL(Group.ROUND, "prepare.bell", "Bell tolls while preparing", "At every full minute, and at 30 seconds.", true),
    BUILT_STAYS(Group.ROUND, "prepare.buildings-stay", "What players build while preparing stays",
            "Also with blocks from crates and the kit, and houses from the command. What the sun burns of it is back at the end,"
                    + " as they built it. Off = lent blocks and houses go away at the end, and what burned is gone.", true),
    NO_MONSTERS(Group.ROUND, "prepare.no-monsters", "No monsters turn up by themselves",
            "While preparing and during the day, so only the sun is after the players.", true),

    MOVE_SUN(Group.SKY, "sky.move-sun", "The sun crosses the sky",
            "It comes up in the east, is highest halfway through and sets when the time is over.", true),
    DAWN(Group.SKY, "sky.sunrise-time", "World time at sunrise", "23100 is just under the horizon.",
            WHOLE, 22000, 23999, 23100),
    DUSK(Group.SKY, "sky.sunset-time", "World time at sunset", "12900 is just under the horizon.",
            WHOLE, 11000, 14000, 12900),
    DRAWN_SUN(Group.SKY, "sky.drawn-sun", "Its own burning sun",
            "A drawn sun in front of the normal one. Only players who have the daybreak resource pack see it.", true),
    SUN_SIZE(Group.SKY, "sky.sun-size", "Size of the drawn sun", "1 is a little bigger than the normal sun.",
            NUMBER, 0.3, 5, 1),

    BURN_BLOCKS(Group.BLOCKS, "sun.burns-blocks", "The sun burns blocks",
            "Blocks it can see crack and turn to ash: what players built, and the land in front of them.", true),
    BURN_SPEED(Group.BLOCKS, "sun.speed", "How fast blocks burn", "2 = twice as fast as the block table says.",
            NUMBER, 0.1, 10, 1),
    NOON(Group.BLOCKS, "sun.noon-strength", "Strength at noon", "Against 1 at sunrise and sunset. For blocks and players.",
            NUMBER, 1, 10, 2),
    OTHER_BLOCKS(Group.BLOCKS, "sun.other-blocks-seconds", "Blocks not in the table last (seconds)",
            "For every block that has no row in the block table. More = anything players pile up protects them for longer.",
            NUMBER, 0.5, 3600, 10),
    SAME_BLOCK(Group.BLOCKS, "sun.same-block-share", "The same block again counts",
            "Each further layer of the same block lasts this much of the one before. 100% = piling up one block works.",
            SHARE, 0, 1, 0.6),
    FASTEST(Group.BLOCKS, "sun.fastest-seconds", "No block is gone sooner than (seconds)",
            "Also in a high pile of the same block.", NUMBER, 0.5, 60, 1.5),
    HEAL(Group.BLOCKS, "sun.cracks-heal-seconds", "Cracks heal in the shade within (seconds)",
            "When the sun no longer reaches a block, its cracks go away bit by bit. More = what it has burned counts for longer.",
            NUMBER, 1, 600, 20),
    AROUND(Group.BLOCKS, "sun.reach-blocks", "Blocks burn this near to a player", "In blocks. More costs the server more.",
            WHOLE, 6, 32, 16),
    BURN_GROUND(Group.BLOCKS, "sun.burns-cover", "Land and old bases burn too",
            "When someone hides behind or under them, so digging in is no way out.", true),
    CAVE_BLOCKS(Group.BLOCKS, "sun.cave-blocks", "It finds players through this much land (blocks)",
            "Who hides in a cave or inside a mountain is only safe behind more than this. 0 = every cave is safe.",
            WHOLE, 0, 96, 96),
    CAVE_SECONDS(Group.BLOCKS, "sun.cave-seconds-per-block", "A block of thick land lasts (seconds)",
            "While there are more than 8 others behind it. The last 8 in front of a player last as long as the block table says.",
            NUMBER, 0.05, 60, 0.2),
    DOOMED(Group.BLOCKS, "sun.doomed-share", "Land that cracks by itself",
            "So many of the blocks on the surface crack and break, also with nobody near them.", SHARE, 0, 1, 0.03),
    HEAL_TIME(Group.BLOCKS, "healing.milliseconds-per-tick", "Putting the world back takes this much of each tick (ms)",
            "At the end. A tick has 50 ms: with more it is done sooner, but the server may stutter until then.", WHOLE, 1, 200, 30),

    REPAIR(Group.BLOCKS, "sun.repair", "Cracked blocks can be repaired",
            "Right-click one with the same kind of block, which is used up. Sneak to put a block against it instead.", true),

    PLAYERS_HEAT(Group.PLAYERS, "player-heat.enabled", "The sun heats players",
            "In the sun and in daylight their heat rises, where neither gets in it falls. When it is full they burn.", true),
    HEAT_SECONDS(Group.PLAYERS, "player-heat.seconds-to-burn", "In the sun until they burn (seconds)",
            "In the morning. At noon it is as much faster as the sun is stronger.", NUMBER, 0.5, 600, 6),
    DAYLIGHT(Group.PLAYERS, "player-heat.daylight", "Daylight alone heats them this much",
            "For who can see the sky while the sun itself does not reach them, on whatever side it is. 100% = as fast as in the"
                    + " sun, 0% = every shade is safe. The shadow of an ash cloud is always safe.", SHARE, 0, 1, 0.6),
    COOL_SECONDS(Group.PLAYERS, "player-heat.seconds-to-cool", "In the shade until they are cool (seconds)",
            "From completely hot, where no daylight gets in.", NUMBER, 0.5, 600, 8),
    BURN_AS_SHARE(Group.PLAYERS, "player-heat.damage-is-percent", "Burn damage is a % of health",
            "On = the percent below counts. Off = the raw damage below counts.", false),
    BURN_DAMAGE(Group.PLAYERS, "player-heat.damage", "Burn damage, raw",
            "Half hearts, less what armor, enchants and stats take off. At noon 1.4 times as much, in the last minute 1.7 times.", DAMAGE, 0, Limit.NONE, 5),
    BURN_SHARE(Group.PLAYERS, "player-heat.damage-percent", "Burn damage, of max health",
            "Before armor, each time it hurts. At noon 1.4 times as much, in the last minute 1.7 times. The difficulty"
                    + " changes it as well.",
            SHARE, 0, Limit.NONE, 0.12),
    BURN_EVERY(Group.PLAYERS, "player-heat.damage-every-ticks", "Burning hurts every (ticks)",
            "20 ticks are one second, so 20 = once a second and 10 = twice a second.", WHOLE, 1, 200, 20),
    BURN_ARMOR(Group.PLAYERS, "player-heat.armor-share", "How much armor helps against burn damage in %",
            "0% = not at all, 100% = as against any hit. Raw damage is always softened by all of their armor and stats.",
            SHARE, 0, 1, 0.5),
    GLASS_SHARE(Group.PLAYERS, "player-heat.through-glass", "Sun that gets through glass",
            "For each layer of glass. 60% = players heat up slower behind one pane, and slower still behind two. 0% = glass keeps it out.",
            SHARE, 0, 1, 0.6),
    RED_EDGES(Group.PLAYERS, "player-heat.red-edges", "Red edges of the screen",
            "The hotter players are, the redder the edges of their screen get, so they see it before they burn.", true),
    LATE_GRACE(Group.PLAYERS, "player-heat.late-grace-seconds", "Safe after coming in late (seconds)",
            "So nobody burns before they have looked around.", NUMBER, 0, 300, 15),

    STATUES(Group.PLAYERS, "player-heat.statues", "Ash statues",
            "Where someone burns, a figure of ash stays behind until somebody touches it. Only players who have the"
                    + " daybreak resource pack see it.", true),

    BREAKS(Group.SHADE, "shade.breaks", "Shade breaks",
            "How many times thick clouds hide the sun, spread evenly from sunrise to the last minute. Nothing burns then.",
            WHOLE, 0, 20, 4),
    BREAK_SECONDS(Group.SHADE, "shade.break-seconds", "Each one lasts (seconds)",
            "More = more time to rest, repair and get crates. When there are very many breaks, each one is cut short.",
            NUMBER, 5, 300, 25),
    CLOUDS(Group.SHADE, "clouds.around-players", "Ash clouds around each player",
            "Small clouds that drift over the land. Whoever is in the shadow of one is safe.", WHOLE, 0, 12, 3),
    CLOUD_SIZE(Group.SHADE, "clouds.radius-blocks", "How wide their shade is (blocks from its middle)",
            "Bigger = more players fit under one, and it is easier to stay in its shade while it drifts.",
            NUMBER, 1, 20, 4.5),
    CLOUD_SPEED(Group.SHADE, "clouds.speed", "How fast they drift (blocks a second)", "Players walk 4.3 blocks a second.",
            NUMBER, 0, 10, 1.2),

    CRATES(Group.SUPPLIES, "crates.enabled", "Supply crates",
            "They fall in the open and are found by their smoke. What is in them is in the crate table.", true),
    CRATES_PREPARE(Group.SUPPLIES, "crates.while-preparing", "While preparing, for each player",
            "They fall one after the other while players get ready. More = a better start. 0 = none before sunrise.",
            WHOLE, 0, 20, 3),
    CRATES_BREAK(Group.SUPPLIES, "crates.each-shade-break", "In every shade break, for each player",
            "They fall as soon as clouds hide the sun, so players can go out and get them. 0 = shade breaks bring none.",
            WHOLE, 0, 10, 1),
    CRATES_MOST(Group.SUPPLIES, "crates.most", "At most this many at once",
            "For all players together. While so many are out there, no new one falls.", WHOLE, 1, 60, 16),
    CRATE_DISTANCE(Group.SUPPLIES, "crates.distance-blocks", "How far from players they land (blocks)",
            "At most, and never nearer than 40% of it. More = a longer way through the open to get to them.",
            WHOLE, 5, 80, 24),
    CRATE_LASTS(Group.SUPPLIES, "crates.last-in-sun-seconds", "They burn up in the sun after (seconds)",
            "Only the time in which the sun shines on one counts. Less = players have to be quicker.",
            NUMBER, 1, 600, 20),
    KIT(Group.SUPPLIES, "kit.enabled", "Everybody gets a kit",
            "When preparing begins, or when they come in later. What is in it is in the kit table.", false),
    HOUSE_SPARE(Group.SUPPLIES, "house.spare-blocks", "Spare blocks that come with a house",
            "/cc modes daybreak house builds one of six houses around you. This much obsidian comes with it, to repair the"
                    + " inside with.", WHOLE, 0, 640, 64),
    LEND(Group.SUPPLIES, "supplies.only-lent", "Things from crates and the kit vanish at the end",
            "Also the blocks built with them. Off = players keep them.", true),

    ATTACKS(Group.ATTACKS, "attacks.enabled", "The sun attacks",
            "Magma, fire charges, rockets, beams and more. Each one and its numbers are on the Attacks tab.", true),
    ATTACK_FIRST(Group.ATTACKS, "attacks.first-after-seconds", "The first one comes after (seconds)",
            "Counted from sunrise. More = a calmer beginning.", NUMBER, 0, 600, 12),
    ATTACK_PAUSE(Group.ATTACKS, "attacks.pause-seconds", "Time between two of them (seconds)",
            "For players who are together. The difficulty changes it as well.", NUMBER, 1, 300, 5),
    ATTACKS_MOST(Group.ATTACKS, "attacks.at-once", "At once on players who are together",
            "One more in the last minute. A new one only comes when there are fewer than this.", WHOLE, 1, 12, 2),
    WALLS(Group.ATTACKS, "attacks.walls-stop-them", "Attacks have to break walls first",
            "A wall, a roof or a floor keeps every attack out until it is broken, and the lava below as well. Off = many attacks get through"
                    + " them: they fly through walls, begin inside closed houses and come up through floors.", true),

    CROWDS(Group.HARDER, "crowds.enabled", "Crowds get hot", "Too many players close together heat each other up, also in the shade.",
            true),
    CROWD_SIZE(Group.HARDER, "crowds.fine", "So many together are fine",
            "With one more than that in one spot all of them heat up. Less = teams have to spread out.", WHOLE, 1, 100, 3),
    CROWD_REACH(Group.HARDER, "crowds.distance-blocks", "Together means this close (blocks)",
            "Players further apart than this do not heat each other up. More = harder to stay together.", NUMBER, 1, 40, 6),
    CROWD_WARMTH(Group.HARDER, "crowds.warmth", "Heat for each one too many (points a second)",
            "Players are full at 100. In the shade they lose 100 in the time set under Players in the sun.", NUMBER, 0, 200, 5),
    CAMPERS(Group.HARDER, "campers.enabled", "The sun gets stronger where someone stays",
            "The longer somebody is in one place, the faster it burns there, the harder it hits and the more attacks come, so no"
                    + " shelter is good for the whole day. While clouds hide the sun it does not count.", true),
    CAMP_SECONDS(Group.HARDER, "campers.seconds", "It begins after so long in one place (seconds)",
            "Until then that place is as good as any other. Less = players have to move on sooner.", NUMBER, 5, 3600, 60),
    CAMP_GROWS(Group.HARDER, "campers.grows-seconds", "It is at its worst so much later (seconds)", "Until then it gets worse bit by bit.",
            NUMBER, 1, 3600, 180),
    CAMP_REACH(Group.HARDER, "campers.distance-blocks", "One place means within (blocks)",
            "To the side; another floor is still the same place. So is all of a house that is shut, however big it is.", NUMBER, 1, 60, 16),
    CAMP_FORGETS(Group.HARDER, "campers.forgets-seconds", "It forgets a place after (seconds)",
            "Once they have left it, counted from its worst. Who comes back sooner finds what is left of it.", NUMBER, 1, 3600, 120),
    CAMP_SPEED(Group.HARDER, "campers.speed", "At its worst blocks there burn this much faster",
            "3 = a wall that lasts 30 seconds elsewhere is gone in 10. 1 = staying does not make blocks burn faster.",
            NUMBER, 1, 20, 3),
    CAMP_DAMAGE(Group.HARDER, "campers.hits-harder", "At its worst its heat and attacks hurt this much more",
            "1.5 = half as much again. 1 = it hits no harder there than anywhere else.", NUMBER, 1, Limit.NONE, 1.5),
    CAMP_ATTACKS(Group.HARDER, "campers.more-attacks", "At its worst so many more attacks at once",
            "They also come up to two and a half times as often.", WHOLE, 0, 10, 4),
    CAMP_BREAKERS(Group.HARDER, "campers.picks-what-breaks-walls", "It picks what breaks walls",
            "The longer they stay, the more of what comes are boulders, drills, saws and others that get through a house.", true),
    SICKNESS(Group.HARDER, "sickness.enabled", "Sun sickness",
            "Who is on fire for too long glows and heats everyone near them. Resting alone in the shade cures it, and so"
                    + " does drinking water, milk or any potion.", true),
    SICK_AFTER(Group.HARDER, "sickness.after-seconds", "Sick after being on fire for (seconds)",
            "Short burns add up, and are only forgotten bit by bit in the shade. Less = players get sick sooner.",
            NUMBER, 0.5, 120, 4),
    SICK_REACH(Group.HARDER, "sickness.distance-blocks", "It is felt this far (blocks)",
            "Everyone this close to a sick player heats up, and a sick player only gets well with nobody this close.",
            NUMBER, 1, 30, 4),
    SICK_WARMTH(Group.HARDER, "sickness.warmth", "Heat for those near them (points a second)",
            "Players are full at 100 and burn then. More = the others have to get away from a sick player faster.",
            NUMBER, 0, 200, 14),
    SICK_CURE(Group.HARDER, "sickness.cure-seconds", "Alone in the shade until cured (seconds)",
            "It starts over when the sun reaches them or somebody comes too close. A drink cures them at once.",
            NUMBER, 1, 600, 15),
    ANGER(Group.HARDER, "anger.enabled", "The sun gets angry at who repairs",
            "It sees when players repair or put up new blocks, and gets stronger against them each time. What they do while"
                    + " clouds hide it, it does not see.", true),
    ANGER_REPAIR(Group.HARDER, "anger.each-repair", "Anger for each cracked block they repair",
            "Points. It is as angry as it can be at 100.", NUMBER, 0, 100, 6),
    ANGER_BLOCK(Group.HARDER, "anger.each-new-block", "Anger for each new block they put up", "Points, once the sun is up.",
            NUMBER, 0, 100, 2),
    ANGER_NEAR(Group.HARDER, "anger.shared-blocks", "Who is this near gets the blame as well (blocks)", "Half as much of it.",
            NUMBER, 0, 60, 12),
    ANGER_FADES(Group.HARDER, "anger.calms-seconds", "It calms down within (seconds)",
            "From as angry as it can be, while they repair and build nothing. Less = it forgives them sooner.",
            NUMBER, 5, 3600, 150),
    ANGER_KEEPS(Group.HARDER, "anger.never-forgets", "It never forgets this much of it",
            "So who keeps repairing has an angrier sun the later it gets. At most 70 points.", SHARE, 0, 1, 0.15),
    ANGER_SPEED(Group.HARDER, "anger.burns-faster", "At full anger their blocks burn this much faster",
            "The blocks around whoever made it angry. 3 = three times as fast, 1 = anger does not make them burn faster.",
            NUMBER, 1, 20, 3),
    ANGER_DAMAGE(Group.HARDER, "anger.hits-harder", "At full anger its heat and attacks hurt this much more",
            "Only for whoever made it angry. 2 = twice as much, 1 = anger does not make it hit harder.",
            NUMBER, 1, Limit.NONE, 2),
    ANGER_ATTACKS(Group.HARDER, "anger.more-attacks", "At full anger so many more attacks at once",
            "They also come up to two and a half times as often.", WHOLE, 0, 10, 2),
    ANGER_STRIKES(Group.HARDER, "anger.strikes-back", "It strikes back",
            "An attack comes at once with every 25 points of anger, and for every repair when it is full.", true),

    LAST(Group.LAST, "last-minute.enabled", "The last minute is the worst",
            "The sky turns red and the sun opens an eye. Then walls burn, the lava climbs, rockets rain, and after a"
                    + " moment of silence one last flash burns whoever it can see.", true),
    LAST_EYE(Group.LAST, "last-minute.eye", "The sun opens an eye", "Off = it looks the same from sunrise to sunset.", true),
    LAST_SECONDS(Group.LAST, "last-minute.seconds", "How long it is (seconds)", "Everything in it is spread over this time.",
            NUMBER, 12, 600, 60),
    LAST_STRENGTH(Group.LAST, "last-minute.strength", "Strength of the sun", "Against 1 at sunrise. For blocks and players.",
            NUMBER, 1, 20, 3),
    LAST_WALLS(Group.LAST, "last-minute.walls", "It burns the weakest wall of every shelter",
            "Everywhere somebody hides, all at the same time. Players have to repair it or find another place.", true),
    LAST_WALL_SECONDS(Group.LAST, "last-minute.wall-seconds", "Until it is through (seconds)",
            "Players can repair the wall in that time.", NUMBER, 1, 120, 9),
    LAST_LAVA(Group.LAST, "last-minute.lava-below-ground", "The lava climbs to (blocks under the ground)",
            "Higher than it comes during the day, so cellars are no way out at the end. Less = closer to the surface.",
            WHOLE, 1, 60, 3),
    LAST_ROCKETS(Group.LAST, "last-minute.rocket-ticks", "Rockets come every",
            "On each group of players, without a break.", TICKS, 1, 200, 10),
    LAST_CLOUDS(Group.LAST, "last-minute.cloud-size", "Ash clouds shrink to",
            "This much of their size is left, and they run from players. 100% = they stay as they are during the day.",
            SHARE, 0, 1, 0.45),
    LAST_FLASH(Group.LAST, "last-minute.flash-damage", "Damage of the last flash",
            "Half hearts, less what armor and stats take off, for everyone the sun can see. They are on fire as well.", DAMAGE, 0, Limit.NONE, 24),

    SCORCH(Group.LAND, "land.scorch", "Grass, plants and trees burn",
            "Grass turns to dirt, trees catch fire and are left as black trunks.", true),
    SCORCH_CHUNKS(Group.LAND, "land.reach-chunks", "How far around players (chunks)",
            "For plants and water. As far as players can see is best, or the sea ends in a wall of water.", WHOLE, 1, 16, 12),
    SCORCH_SECONDS(Group.LAND, "land.scorch-seconds", "It takes this long (seconds)",
            "From sunrise until the land around players is all burned. Less = it dies faster.", NUMBER, 5, 1800, 75),
    DRY(Group.LAND, "land.water-dries", "Open water dries up", "Lakes and the sea sink until they are gone.", true),
    DRY_SPEED(Group.LAND, "land.water-speed", "Water sinks (blocks a second)", "Near players. Further off it goes chunk by chunk.",
            NUMBER, 0.1, 10, 1),

    LAVA(Group.LAVA, "lava.enabled", "Lava rises under the ground",
            "It fills caves and cellars around every player and never comes up to the surface.", true),
    LAVA_BELOW(Group.LAVA, "lava.blocks-below-ground", "It stops this far under the ground (blocks)",
            "Under the lowest ground nearby, so also not beside a cliff.", WHOLE, 2, 60, 6),
    LAVA_CHUNKS(Group.LAVA, "lava.chunks-around-players", "Around each player (chunks wide)",
            "4 = 4 by 4 chunks, which is 64 by 64 blocks. More costs the server more.", WHOLE, 1, 10, 4),
    LAVA_RISE(Group.LAVA, "lava.rise-seconds", "It takes this long to come up (seconds)",
            "From sunrise until it is as high as it gets. More = caves and cellars stay safe for longer.",
            NUMBER, 5, 3600, 60),
    LAVA_SPEED(Group.LAVA, "lava.catch-up-speed", "It follows players this fast (blocks a second)",
            "How fast it comes up where they have only just come near. Half as fast right under someone deep in a cave.",
            NUMBER, 0.2, 40, 5),
    LAVA_HUNTS(Group.LAVA, "lava.hunts-deep-players", "It comes for who hides too deep",
            "It melts its way up to them through solid rock, also where there is no cave, and follows them until they go up again.", true),
    LAVA_TOO_DEEP(Group.LAVA, "lava.too-deep-blocks", "Too deep is more than (blocks under the surface)",
            "The surface as the world made it: holes that were dug and blocks that were placed do not count.", WHOLE, 1, 300, 12),
    LAVA_HUNT_SPEED(Group.LAVA, "lava.hunt-speed", "It comes for them this fast (blocks a second)",
            "It begins 8 blocks under their feet. Before it is there the floor turns to magma.", NUMBER, 0.1, 20, 1.5),
    LAVA_DAMAGE(Group.LAVA, "lava.damage", "Damage in the lava", "Half hearts twice a second, less what armor and stats take off.",
            DAMAGE, 0, Limit.NONE, 4),
    LAVA_HEAT(Group.LAVA, "lava.heat-in-it", "Heat in the lava (points a second)",
            "Players are full at 100 and burn then, so with 200 the bar is full after half a second. For any lava.", NUMBER, 0, 2000, 200),
    LAVA_WARMTH(Group.LAVA, "lava.warmth", "Heat right above it (points a second)",
            "Shade takes away 100 in the time set under Players in the sun. It is felt up to 8 blocks above the lava, but"
                    + " less and less, so deep cellars get hot.", NUMBER, 0, 1000, 45);

    private static final class Group {
        static final String ROUND = "The round";
        static final String SKY = "The sky";
        static final String BLOCKS = "Blocks in the sun";
        static final String PLAYERS = "Players in the sun";
        static final String SHADE = "Shade";
        static final String SUPPLIES = "Supplies";
        static final String ATTACKS = "Attacks of the sun";
        static final String HARDER = "Harder to survive";
        static final String LAST = "The last minute";
        static final String LAND = "The land";
        static final String LAVA = "Lava below";
    }

    private final BossFields.Field field;

    SunSetting(String group, String path, String label, String help, boolean on) {
        this(group, path, label, help, SWITCH, 0, 1, on ? 1 : 0);
    }

    SunSetting(String group, String path, String label, String help, Kind kind, double min, double max, double usual) {
        this.field = new BossFields.Field(group, path, label, help, kind, min, max, usual, null);
    }

    @Override
    public BossFields.Field field() {
        return field;
    }
}
