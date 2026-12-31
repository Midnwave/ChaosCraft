package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.mode.ModeSetting;
import com.blockforge.chaoscraft.web.BossFields;
import com.blockforge.chaoscraft.web.BossFields.Kind;

import static com.blockforge.chaoscraft.web.BossFields.Kind.*;

/**
 * Every number and switch of Blood Night: where bloodnight.yml keeps it, what it is called on the panel,
 * and what it may be. The file and the panel are both made from this list.
 */
public enum BloodSetting implements ModeSetting {
    WARNING(Group.NIGHT, "night.warning-seconds", "Warning (seconds)",
            "From the start until it is there. Nobody can be hurt yet.", NUMBER, 3, 300, 15),
    STEALTH(Group.NIGHT, "night.stealth-seconds", "Stealth lasts (seconds)",
            "0 = as long as its song, or 300 when the song is not there.", NUMBER, 0, 3600, 0),
    SILENCE(Group.NIGHT, "night.silence-seconds", "Silence before the chase (seconds)",
            "The song is over and nothing can be heard. Then it screams.", NUMBER, 0, 30, 2),
    CHASE(Group.NIGHT, "night.chase-seconds", "The chase lasts (seconds)",
            "0 = as long as its song, or 240 when the song is not there.", NUMBER, 0, 3600, 0),
    FLASH(Group.NIGHT, "timer-hud.flash-threshold-seconds", "Timer flashes at (seconds left)", "", WHOLE, 0, 600, 60),
    ALONE(Group.NIGHT, "night.ends-without-players-seconds", "Ends when nobody is left (seconds)",
            "So long after the last player is out.", NUMBER, 1, 600, 8),
    FULL_MOON(Group.NIGHT, "night.full-moon", "The moon is full", "The time and the moon of the world are put back afterwards.", true),
    NO_MONSTERS(Group.NIGHT, "night.no-monsters", "No monsters turn up by themselves", "So only it is after the players.", true),
    LIGHTS(Group.NIGHT, "night.lights-go-out", "Lights go out for a moment during the warning", "Players only see it that way, the world stays as it is.", true),
    NO_NIGHT_VISION(Group.NIGHT, "night.no-night-vision", "Night vision does not work", "Whoever has it gets the rest of it back when the night is over.", true),

    BRING(Group.PLAYERS, "players.bring-everyone", "Brings in players from other worlds",
            "Nobody sits it out in the nether. They are back where they were when the night is over.", true),
    GRACE(Group.PLAYERS, "players.late-grace-seconds", "Who comes in late is safe for (seconds)",
            "While it is still looking for players. During the chase they can only watch.", NUMBER, 0, 300, 15),
    COACHING(Group.PLAYERS, "players.coaching", "Tips above the hotbar", "What to do about hearts, eyes, veins and the rest of it.", false),

    STATIC_FAR(Group.SCREEN, "screen.static-far-away", "Static while it is far away (0-3)", "0 = none, 3 = as much as in Armageddon.", WHOLE, 0, 3, 1),
    STATIC_CLOSE(Group.SCREEN, "screen.static-close", "Static when it is close (0-3)", "", WHOLE, 0, 3, 3),
    STATIC_FROM(Group.SCREEN, "screen.static-from-blocks", "The static gets stronger when it is closer than (blocks)", "", WHOLE, 1, 512, 64),
    STATIC_NEAR(Group.SCREEN, "screen.static-strongest-blocks", "And is as strong as it gets from here on (blocks)", "", WHOLE, 0, 512, 8),
    NOISE(Group.SCREEN, "screen.noise.loudness", "How loud the white noise of the static is (0-1)",
            "Players hear it when the static flashes during the warning, and when it is close. 0 = not at all, 1 = as loud as the file is.", NUMBER, 0, 1, 0.7),
    NOISE_FROM(Group.SCREEN, "screen.noise.from-blocks", "It can be heard when it is closer than (blocks)", "The closer it is, the louder the noise.", WHOLE, 1, 512, 32),
    NOISE_CLOSE(Group.SCREEN, "screen.noise.loudest-blocks", "And is as loud as it gets from here on (blocks)", "", WHOLE, 0, 512, 5),
    STATIC_TICKS(Group.SCREEN, "screen.static-ticks", "The static changes after", "", TICKS, 1, 20, 2),
    WORD_TICKS(Group.SCREEN, "screen.word-ticks", "The words change after", "During the chase. While it is far away there are far fewer.", TICKS, 3, 200, 10),
    TITLE_TICKS(Group.SCREEN, "screen.title-ticks", "The title of the timer flickers after", "", TICKS, 1, 100, 3),
    REAL_TIME(Group.SCREEN, "screen.real-time-seconds", "The clock can be read for (seconds)", "At the start of each second. 1 = always.", NUMBER, 0, 1, 0.25),
    BAR_TICKS(Group.SCREEN, "screen.bar-ticks", "The words on its health bar change after", "", TICKS, 1, 200, 1),
    EARLY_BAR(Group.SCREEN, "screen.bar-while-it-searches", "Its health bar is there from the start", "Otherwise it comes with the chase.", false),
    TELEPORT_SCREEN(Group.SCREEN, "screen.teleport-seconds", "Pictures while it teleports to somebody (seconds)",
            "0 = as long as their sound, or 2.5 when the sound is not there.", NUMBER, 0, 20, 0),
    TELEPORT_SOLID(Group.SCREEN, "screen.teleport-solid", "Nothing can be seen through those pictures", "", true),

    GIANT_HEALTH(Group.GIANT, "giant.health", "Health", "Nobody is supposed to get through all of it. If somebody does, the night is over.", WHOLE, 1, 2_000_000_000, 50_000_000),
    GIANT_SIZE(Group.GIANT, "giant.size", "Size", "1 = 12 blocks high, 0.5 = 6 blocks. The bigger it is, the more room it needs. Counts from the next night on.", NUMBER, 0.25, 2, 0.5),
    SEEN_FROM(Group.GIANT, "giant.seen-from-blocks", "Can be seen from (blocks)", "Players never see further than their view distance.", WHOLE, 32, 512, 160),
    SEEN_IN_THE_DARK(Group.GIANT, "giant.seen-in-the-dark", "How well it can be made out in the dark (0-15)", "0 = as dark as everything around it. 15 = as if it stood next to a torch.", WHOLE, 0, 15, 4),
    EYES_GLOW(Group.GIANT, "giant.eyes-glow", "How bright its eyes glow (0-15)", "0 = not at all.", WHOLE, 0, 15, 15),
    SCREAM_LEAST(Group.GIANT, "giant.screams.at-least-seconds", "Screams again after at least (seconds)", "", NUMBER, 1, 120, 7),
    SCREAM_MOST(Group.GIANT, "giant.screams.at-most-seconds", "And after at most (seconds)", "", NUMBER, 1, 120, 12),
    SCREAM_RANGE(Group.GIANT, "giant.screams.heard-from-blocks", "Those screams can be heard from (blocks)", "The further away it is, the quieter they are.", WHOLE, 16, 1024, 192),
    BIG_SCREAM_RANGE(Group.GIANT, "giant.screams.big-one-heard-from-blocks", "Its big scream can be heard from (blocks)",
            "When it has found somebody, and when it turns up right behind them. When the chase begins everybody hears it, wherever they are.", WHOLE, 16, 1024, 256),
    BROKE_IN_AGAIN(Group.GIANT, "giant.screams.broke-in-again-seconds", "Does not scream again for breaking in somewhere for (seconds)", "During the chase it screams when it comes through a wall to somebody.", NUMBER, 0, 600, 15),
    SCREAM_LOUD(Group.GIANT, "giant.screams.loudness", "How loud its screams are (1-4)", "1 = as loud as the files are. With each step more they are played once more at the same time.", WHOLE, 1, 4, 2),

    RUNS(Group.MOVES, "giant.speed.runs", "Runs (blocks a second)", "During the chase. A player sprints at 5.6.", NUMBER, 1, 40, 16.6),
    WALKS(Group.MOVES, "giant.speed.walks", "Walks (blocks a second)", "While it looks for players.", NUMBER, 0.5, 20, 2.3),
    PROWLS(Group.MOVES, "giant.speed.on-all-fours", "On all fours (blocks a second)", "When it comes for somebody it has noticed.", NUMBER, 1, 40, 9),
    CLIMBS(Group.MOVES, "giant.speed.climbs", "Climbs (blocks a second)", "", NUMBER, 1, 40, 8),
    DIGS(Group.MOVES, "giant.speed.digs-down", "Digs straight down (blocks a second)", "", NUMBER, 1, 20, 10),
    TUNNELS(Group.MOVES, "giant.speed.in-a-tunnel", "Crawls through its tunnels (blocks a second)", "", NUMBER, 1, 20, 9),
    CRAWLS(Group.MOVES, "giant.speed.squeezed-flat", "Squeezed flat (blocks a second)", "", NUMBER, 1, 20, 4),
    SWIMS(Group.MOVES, "giant.speed.swims", "Swims (blocks a second)", "Where the water is too deep for it to stand in. Players swim at 5.6, and a boat does about 8. 0 = it walks along the bottom.", NUMBER, 0, 40, 12),
    TURNS(Group.MOVES, "giant.turns-degrees-per-second", "Turns so fast (degrees a second)", "It only runs where it looks, so the slower this is, the easier it is to get around it.", NUMBER, 60, 3600, 480),
    LOOKS_AGAIN(Group.MOVES, "giant.looks-again-seconds", "Looks for another way every (seconds)", "When it cannot just run straight at them. Right behind somebody it does that all the time.", NUMBER, 0.25, 10, 1),
    LOOKS_BELOW(Group.MOVES, "giant.looks-again-underground-seconds", "The same while it is under the ground (seconds)", "", NUMBER, 0.25, 30, 3),

    BREAKS(Group.BREAKING, "giant.breaks-blocks", "Tears its way through blocks",
            "Everything comes back at the end. Chests and other blocks with contents never break, it squeezes past them.", true),
    RIPS(Group.BREAKING, "giant.rips-through-everything", "Rips through everything without stopping",
            "Walls, houses and rock do not slow it down, and its claws go through them. Only what never breaks stops it, like bedrock. Off: the harder and thicker something is, the longer that takes it.", true),
    TREES(Group.BREAKING, "giant.rips-through-trees", "Rips right through trees",
            "They do not slow it down at all. Also cactus, bamboo and big mushrooms, and walls made of logs.", true),
    STRENGTH(Group.BREAKING, "giant.strength", "How strong it is when it does not rip through everything", "Blocks of stone it tears out in a second. What is harder takes longer.", NUMBER, 1, 10_000, 300),
    SHOVES(Group.BREAKING, "giant.shoves-aside", "Does not slow down for (blocks of stone)", "So many at once, or whatever is as hard as that together. Also only when it does not rip through everything.", NUMBER, 0, 1000, 15),
    MOST_BLOCKS(Group.BREAKING, "giant.most-blocks-per-tick", "Blocks it breaks in one tick at most", "With more the server may stutter.", WHOLE, 10, 2000, 120),
    FREE_AFTER(Group.BREAKING, "giant.breaks-free-after-seconds", "Breaks out of anything after (seconds)",
            "When something holds it for so long, nothing is too hard for it any more.", NUMBER, 1, 60, 3),
    FULL_TUNNEL(Group.BREAKING, "giant.tunnel.full-size", "Digs big tunnels", "It crawls through them on all fours.", true),
    FULL_WIDTH(Group.BREAKING, "giant.tunnel.full-width", "How wide those are when it has size 1 (blocks)", "At half the size half as wide, and so on.", WHOLE, 5, 16, 10),
    FULL_HEIGHT(Group.BREAKING, "giant.tunnel.full-height", "And how high (blocks)", "", WHOLE, 4, 12, 6),
    FLAT_TUNNEL(Group.BREAKING, "giant.tunnel.squeezed-flat", "Squeezes itself flat",
            "It is slower like that, but there is less to dig through. It does whatever gets it there sooner.", true),
    FLAT_WIDTH(Group.BREAKING, "giant.tunnel.flat-width", "How wide its tunnel is then, at size 1 (blocks)", "", WHOLE, 3, 12, 5),
    FLAT_HEIGHT(Group.BREAKING, "giant.tunnel.flat-height", "And how high (blocks)", "", WHOLE, 2, 8, 4),

    HEARS_STEPS(Group.FINDS, "stealth.finds.steps", "Hears running from (blocks)", "Walking from less than half of that, sneaking not at all.", WHOLE, 0, 512, 28),
    HEARS_BLOCKS(Group.FINDS, "stealth.finds.blocks", "Hears blocks, doors, chests and eating from (blocks)", "Breaking something is the loudest of it. Half as far when they sneak.", WHOLE, 0, 512, 24),
    HEARS_CHAT(Group.FINDS, "stealth.finds.chat", "Hears typing in chat from (blocks)", "", WHOLE, 0, 512, 48),
    SEES(Group.FINDS, "stealth.finds.sight", "Sees from (blocks)", "Somebody in bright light. In the dark it is a third of that, and less when they sneak.", WHOLE, 0, 512, 60),
    SEES_LIGHT(Group.FINDS, "stealth.finds.lights", "Notices torches and lit windows from (blocks)", "", WHOLE, 0, 512, 90),
    EYES_SEE(Group.FINDS, "stealth.finds.eyes", "Its red eyes see from (blocks)", "Half as far when somebody sneaks.", WHOLE, 0, 64, 10),
    READS_TRACES(Group.FINDS, "stealth.finds.traces", "Finds open doors, used chests and fresh blocks from (blocks)", "They tell it which way somebody went. Closing the door helps.", WHOLE, 0, 128, 16),
    FEELS_HOLLOW(Group.FINDS, "stealth.finds.hollow-ground", "Feels caves under its hand, so far down (blocks)", "It knocks first. Whoever gets away from there is not found.", WHOLE, 0, 256, 40),
    FOLLOWS_ARROWS(Group.FINDS, "stealth.finds.arrows", "Follows arrows that land within (blocks)", "", WHOLE, 0, 512, 48),
    SEES_SMOKE(Group.FINDS, "stealth.finds.smoke", "Sees the smoke of furnaces and campfires from (blocks)", "", WHOLE, 0, 512, 64),
    SEES_SHINE(Group.FINDS, "stealth.finds.shine", "Sees shiny or enchanted armor in the open from (blocks)", "With all four pieces. Each of them is a quarter of it.", WHOLE, 0, 512, 48),
    SMELLS_BLOOD(Group.FINDS, "stealth.finds.blood", "Smells blood from (blocks)", "When somebody is almost dead. The more health they have, the closer it has to be.", WHOLE, 0, 512, 40),
    HEARS_HEARTS(Group.FINDS, "stealth.finds.heartbeat", "Hears the heart of whoever has just been running from (blocks)", "However still they are now.", WHOLE, 0, 512, 16),
    HEARS_GROUPS(Group.FINDS, "stealth.finds.groups", "Hears three players who are together from (blocks)", "However quiet they are. More players are louder, and so is everything else a group does.", WHOLE, 0, 512, 14),
    FEELS_THREADS(Group.FINDS, "stealth.finds.threads", "Feels its red threads from (blocks)", "", WHOLE, 0, 512, 96),
    SEES_MOONBEAMS(Group.FINDS, "stealth.finds.moonbeams", "Sees who stands in a moonbeam from (blocks)", "", WHOLE, 0, 512, 96),
    CHECKS_BEDS(Group.FINDS, "stealth.finds.beds", "Looks at beds, and finds whoever is so close to one (blocks)", "", WHOLE, 0, 64, 8),
    SEES_KILLS(Group.FINDS, "stealth.finds.kills", "Knows who was near when somebody died (blocks)", "", WHOLE, 0, 256, 24),
    REMEMBERS(Group.FINDS, "stealth.finds.memory-seconds", "Remembers where it last saw somebody for (seconds)", "It guesses where they went and looks there.", NUMBER, 0, 300, 15),
    HEARS_ECHO(Group.FINDS, "stealth.finds.echo", "Its scream comes back from players within (blocks)", "However quiet they are. Walls help.", WHOLE, 0, 128, 12),
    SHARPER(Group.FINDS, "stealth.finds.sharper", "All of that reaches further at the end by", "It grows while the song plays.", SHARE, 0, 5, 0.6),
    LOSES(Group.FINDS, "stealth.loses-after-seconds", "Loses somebody after (seconds)", "When it can neither see nor hear them.", NUMBER, 0.5, 60, 6),
    LEARNS(Group.FINDS, "stealth.learns-tricks", "Learns how players lure it away",
            "The second time the same thing works half as well, and the third time it comes to whoever did it.", true),

    SPOT_VEINS(Group.PLACES, "stealth.places.veins-after-seconds", "Veins grow around whoever stays in one place for (seconds)", "0 = never.", NUMBER, 0, 600, 25),
    SPOT_COMES(Group.PLACES, "stealth.places.comes-after-seconds", "And it comes after (seconds)", "0 = never.", NUMBER, 0, 600, 40),
    SPOT_AROUND(Group.PLACES, "stealth.places.used-up-blocks", "So much around that place is used up then (blocks)", "For everyone, until the chase begins. Half of it counts as the same place.", WHOLE, 4, 200, 24),
    ROOF_SECONDS(Group.PLACES, "stealth.places.roof-seconds", "Places are used up faster after so long under a roof (seconds)", "In all, also in different caves. 0 = never.", NUMBER, 0, 600, 90),
    ROOF_FASTER(Group.PLACES, "stealth.places.roof-faster", "How much faster", "2 = twice as fast.", NUMBER, 1, 10, 2),
    ROOF_OUTSIDE(Group.PLACES, "stealth.places.outside-seconds", "Until they have been outside for (seconds)", "", NUMBER, 0, 600, 30),
    CAVES_LOUD(Group.PLACES, "stealth.places.louder-underground", "Everything is louder under the ground", "2 = heard from twice as far.", NUMBER, 1, 5, 2),
    SEARCH_EVERY(Group.PLACES, "stealth.search-every-seconds", "Searches around somebody every (seconds)", "Around whoever has been in one place the longest. 0 = never.", NUMBER, 0, 600, 75),

    HEARTS(Group.HEARTS, "stealth.hearts.at-least", "Blood hearts at least", "They beat out in the open, never in caves.", WHOLE, 0, 30, 3),
    HEARTS_EACH(Group.HEARTS, "stealth.hearts.for-each-player", "And so many more for each player", "0.5 = one more for every two players.", NUMBER, 0, 5, 0.5),
    HEART_FROM(Group.HEARTS, "stealth.hearts.from-blocks", "So far away from a player at least (blocks)", "", WHOLE, 5, 200, 24),
    HEART_TO(Group.HEARTS, "stealth.hearts.to-blocks", "And at most (blocks)", "", WHOLE, 10, 300, 70),
    HEART_SQUEEZES(Group.HEARTS, "stealth.hearts.squeezes", "Squeezes until one stops", "Each of them between two beats. Players can do it together.", WHOLE, 1, 50, 5),
    HEART_BEAT(Group.HEARTS, "stealth.hearts.beat-seconds", "Beats every (seconds)", "", NUMBER, 0.6, 10, 1.6),
    HEART_FASTER(Group.HEARTS, "stealth.hearts.faster-after-each", "Beats faster after each squeeze by", "", SHARE, 0, 0.5, 0.1),
    HEART_CLOSE(Group.HEARTS, "stealth.hearts.too-close-seconds", "A squeeze is wrong so close to a beat (seconds)", "", NUMBER, 0, 1, 0.2),
    HEART_HEARD(Group.HEARTS, "stealth.hearts.wrong-heard-from-blocks", "Hears a wrong squeeze from (blocks)", "And comes for whoever did it.", WHOLE, 0, 512, 96),
    HEART_POWER(Group.HEARTS, "stealth.hearts.each-left-makes-it-faster", "Each heart that is left makes it faster in the chase by", "", SHARE, 0, 0.5, 0.04),
    HEART_TELEPORTS(Group.HEARTS, "stealth.hearts.each-left-teleports-sooner", "And lets it teleport sooner by", "", SHARE, 0, 0.5, 0.04),

    EYES_NEAR(Group.GROWS, "stealth.eyes.near-each-player", "Red eyes around each player", "They grow on trees and walls, also under the ground.", WHOLE, 0, 12, 5),
    EYE_SECONDS(Group.GROWS, "stealth.eyes.shriek-after-seconds", "They shriek when they have seen somebody for (seconds)", "Players can hit them before that.", NUMBER, 0.25, 30, 2),
    EYE_AGAIN(Group.GROWS, "stealth.eyes.grow-every-seconds", "Another one grows after (seconds)", "", NUMBER, 0.5, 300, 8),
    THREADS_NEAR(Group.GROWS, "stealth.threads.near-each-player", "Red threads around each player", "Across doors and narrow ways. Players can jump over them.", WHOLE, 0, 10, 2),
    MOONBEAM_EVERY(Group.GROWS, "stealth.moonbeams.every-seconds", "A moonbeam comes every (seconds)", "It goes after somebody who is out in the open. 0 = never.", NUMBER, 0, 600, 30),
    MOONBEAM_SPEED(Group.GROWS, "stealth.moonbeams.speed", "How fast it is (blocks a second)", "", NUMBER, 0, 20, 2.2),
    MOONBEAM_SECONDS(Group.GROWS, "stealth.moonbeams.shows-after-seconds", "Shows whoever is in it for (seconds)", "", NUMBER, 0.25, 30, 1.5),

    SCARE_EVERY(Group.SCARES, "stealth.scares.every-seconds", "Each player gets a fright about every (seconds)", "0 = never.", NUMBER, 0, 600, 55),
    BREATH(Group.SCARES, "stealth.scares.breath", "One slow breath right behind them", "Now and then the music stops for it. Most of the time nothing comes of it.", true),
    BREATH_COMES(Group.SCARES, "stealth.scares.comes-after-the-breath", "But it can come out of the ground after it", "When it knows where they are and is far away from them.", true),
    FOUND_YOU(Group.SCARES, "stealth.scares.found-you", "And then the screen says so", "What it says is in the words of this mode.", true),
    BLINKS(Group.SCARES, "stealth.scares.blinks", "The screen goes black three times and it stands closer each time", "Not for players who have turned flashing off.", true),
    STEP_BEHIND(Group.SCARES, "stealth.scares.one-step-too-many", "One step too many behind whoever stops", "", true),
    LAUGHS(Group.SCARES, "stealth.scares.laughs-in-the-dark", "Laughs in the dark before it searches near somebody", "", true),
    HEARTBEAT(Group.SCARES, "stealth.scares.heartbeat", "Players hear their own heart when it is close", "The closer it is, the faster and louder.", true),

    HEELS(Group.CHASES, "chase.behind.blocks", "Stays so close behind whoever runs away (blocks)", "Counted from its middle. It is just as fast as it has to be for that, and turns whenever they do.", NUMBER, 1, 40, 3.5),
    CATCHES_UP(Group.CHASES, "chase.behind.catches-up", "How fast it catches up", "For each block that is missing it is so many blocks a second faster than they are, but never faster than it runs.", NUMBER, 0.25, 20, 3),
    RUNNERS(Group.CHASES, "chase.behind.runs-from-blocks-a-second", "Somebody runs away from it from (blocks a second)",
            "Then it only does what it can do while it runs, and does not stand still for a swing. Players walk at 4.3 and sprint at 5.6.", NUMBER, 0.5, 20, 3),
    LETS_RUN(Group.CHASES, "chase.breathers.after-a-hit-seconds", "After a hit it screams and lets them run for (seconds)",
            "When only one player is left. With two or three it is shorter, and with more it goes right on. 0 = never.", NUMBER, 0, 60, 3.5),
    IN_VAIN(Group.CHASES, "chase.breathers.after-misses", "Falls back after so many misses in a row",
            "Or it teleports to them, when it can. So whoever turns aside often enough has a moment to breathe. 0 = never.", WHOLE, 0, 50, 3),
    FALLS_BACK(Group.CHASES, "chase.breathers.falls-back-seconds", "Stays further behind them then for (seconds)", "It screams, and does nothing to them. When only one player is left. With two or three it is shorter.", NUMBER, 0, 60, 3),
    FALLS_BEHIND(Group.CHASES, "chase.breathers.falls-back-blocks", "So far behind them (blocks)", "", NUMBER, 2, 80, 10),
    ENOUGH(Group.CHASES, "chase.breathers.none-from-players", "Nobody gets a moment to breathe with so many players", "Then everybody has a rest while it is after the others.", WHOLE, 2, 200, 4),

    TURN_MOST(Group.HUNTS, "chase.same-player-at-most-seconds", "After the same player for at most (seconds)", "With more players it changes sooner, and the last one who is left never gets rid of it. During the first song it goes away for a while after that.", NUMBER, 5, 600, 25),
    TURN_ALONE(Group.HUNTS, "chase.left-alone-at-most-seconds", "Leaves nobody alone for longer than (seconds)", "After that it comes for them first. With many players it takes longer to get around to everybody.", NUMBER, 10, 600, 45),
    TURN_RESTS(Group.HUNTS, "chase.rest-seconds", "Does not come back to somebody for (seconds)", "After it has left them for another player.", NUMBER, 0, 300, 10),

    ALONE_REST(Group.HUNTS, "stealth.playing-alone-rest-seconds", "During the first song it goes away after a hit for (seconds)",
            "When somebody plays alone. With two or three players it is shorter, and with more it stays. Not during the chase. 0 = never.", NUMBER, 0, 120, 45),
    LAST_KNOWN(Group.HUNTS, "chase.last-players-known", "Roughly knows where the last players are", "When only so many are left, also during the first song. 0 = never.", WHOLE, 0, 50, 3),
    KILL_POWER(Group.HUNTS, "chase.each-kill-makes-it-stronger", "Each kill makes it stronger by", "It tears things down faster. What its hits do always stays the same.", SHARE, 0, 1, 0.05),
    EACH_TAKES(Group.HUNTS, "chase.many-players.seconds-for-each", "Hurries when it has less time for each player than (seconds)",
            "The more of them are left and the less time there is, the shorter its breaks are. 0 = it never hurries.", NUMBER, 0, 120, 25),
    CROWD_FROM(Group.HUNTS, "chase.many-players.runs-through-from", "Runs right through everybody when it is so many times too slow",
            "2 = when it has only half of the time it needs for all of them. Not with fewer than 4 players. 0 = never.", NUMBER, 0, 20, 1.5),
    HURRY_SPEED(Group.HUNTS, "chase.many-players.runs-faster-by", "While it hurries it runs faster by up to", "That much when it has only a third of the time it needs.", SHARE, 0, 3, 0.4),
    HAND_COMES(Group.HUNTS, "chase.many-players.hand-comes-after-seconds", "While it hurries, a hand comes out of the ground for whoever stays in one place for (seconds)",
            "Also in caves, in bunkers and on towers, for all of them at once. 0 = never.", NUMBER, 0, 600, 10),
    HAND_VEINS(Group.HUNTS, "chase.many-players.veins-after-seconds", "Red veins grow around them before that, after (seconds)", "", NUMBER, 0, 600, 6),
    HAND_AROUND(Group.HUNTS, "chase.many-players.hand-uses-up-blocks", "So much around that place is used up then (blocks)",
            "There the next hand comes sooner, for everyone. Half of it counts as the same place.", WHOLE, 2, 200, 10),
    STRIKE_PAUSE(Group.HUNTS, "chase.attacks.pause-seconds", "Catches its breath after each attack for (seconds)", "", NUMBER, 0, 30, 1.2),
    MERCY(Group.HUNTS, "chase.attacks.mercy-seconds", "Nobody is hit twice within (seconds)", "", NUMBER, 0, 30, 1.5),
    THROWS(Group.HUNTS, "chase.attacks.throws-players", "How far its hits throw players", "1 = as usual, 0 = not at all.", NUMBER, 0, 5, 1),
    STRIKES_EARLY(Group.HUNTS, "chase.attacks.also-during-the-first-song", "Attacks during the first song as well", "Whoever it has found and caught up with.", true),
    HEAD_START(Group.HUNTS, "chase.attacks.head-start-seconds", "And lets them run after each hit then for (seconds)", "It stands there and screams, so they can still get out of its sight. Not during the chase. 0 = never.", NUMBER, 0, 60, 5),

    TELEPORTS(Group.TELEPORTS, "chase.teleports.on", "Teleports to players",
            "Only when it cannot get to them, when they are far away, when it is stuck, when it keeps missing them, or when it has left them alone for too long.", true),
    TELEPORT_PAUSE(Group.TELEPORTS, "chase.teleports.pause-seconds", "Not again for (seconds)", "Whoever it goes to.", NUMBER, 1, 600, 20),
    TELEPORT_SAME(Group.TELEPORTS, "chase.teleports.same-player-seconds", "Not to the same player for (seconds)", "", NUMBER, 1, 600, 30),
    TELEPORT_GRIP_1(Group.TELEPORTS, "chase.teleports.grip-1-seconds", "The same for whoever has got away once (seconds)", "", NUMBER, 1, 600, 22),
    TELEPORT_GRIP_2(Group.TELEPORTS, "chase.teleports.grip-2-seconds", "Twice (seconds)", "", NUMBER, 1, 600, 16),
    TELEPORT_GRIP_3(Group.TELEPORTS, "chase.teleports.grip-3-seconds", "Three times (seconds)", "", NUMBER, 1, 600, 10),
    TELEPORT_FAR(Group.TELEPORTS, "chase.teleports.far-away-blocks", "Players are far away from here on (blocks)", "", WHOLE, 20, 500, 60),
    TELEPORT_NO_WAY(Group.TELEPORTS, "chase.teleports.no-closer-seconds", "It cannot get to them when it has not got any closer for (seconds)", "", NUMBER, 1, 120, 8),
    TELEPORT_LONELY(Group.TELEPORTS, "chase.teleports.left-alone-blocks", "Only teleports to whoever was left alone from (blocks)", "When it is closer than that it just runs there.", WHOLE, 0, 500, 30),
    TELEPORT_DEEP(Group.TELEPORTS, "chase.teleports.out-of-the-ground-blocks", "Teleports out of the ground when it is deeper than (blocks)", "And they are not. Otherwise it digs its way out.", WHOLE, 0, 200, 8),
    TELEPORT_MOST(Group.TELEPORTS, "chase.teleports.at-most-blocks", "Comes out no further from them than (blocks)", "Always where nobody sees it.", WHOLE, 8, 64, 12),

    GRIP_MOST(Group.GRIP, "chase.grip.levels", "Remembers whoever gets away, up to so many times", "Until the night is over. Each time it teleports to them sooner. 0 = never.", WHOLE, 0, 3, 3),
    GRIP_AWAY(Group.GRIP, "chase.grip.away-blocks", "They have got away when they are so far from it (blocks)", "", WHOLE, 20, 500, 60),
    GRIP_UNSEEN(Group.GRIP, "chase.grip.unseen-seconds", "Or when it has not seen them for (seconds)", "Also when it leaves them for somebody else.", NUMBER, 1, 300, 10),
    GRIP_IDLE(Group.GRIP, "chase.grip.whoever-never-helped", "Whoever never helped with a blood heart begins with one", "", true),

    HEAL_TIME(Group.WORLD, "healing.milliseconds-per-tick", "Putting the world back takes this much of each tick (ms)",
            "At the end. A tick has 50 ms: with more it is done sooner, but the server may stutter until then.", WHOLE, 1, 200, 30);

    private static final class Group {
        static final String NIGHT = "The night";
        static final String PLAYERS = "Players";
        static final String SCREEN = "The screen";
        static final String GIANT = "The giant";
        static final String MOVES = "How it moves";
        static final String BREAKING = "What it breaks";
        static final String FINDS = "First song: how it finds players (0 = not at all)";
        static final String PLACES = "First song: staying in one place";
        static final String HEARTS = "First song: blood hearts";
        static final String GROWS = "First song: eyes, threads and moonbeams";
        static final String SCARES = "First song: frights";
        static final String CHASES = "The chase: right behind them";
        static final String HUNTS = "The chase: whom it is after";
        static final String TELEPORTS = "The chase: teleports";
        static final String GRIP = "The chase: whoever gets away";
        static final String WORLD = "The world";
    }

    private final BossFields.Field field;

    BloodSetting(String group, String path, String label, String help, boolean on) {
        this(group, path, label, help, SWITCH, 0, 1, on ? 1 : 0);
    }

    BloodSetting(String group, String path, String label, String help, Kind kind, double min, double max, double usual) {
        this.field = new BossFields.Field(group, path, label, help, kind, min, max, usual, null);
    }

    @Override
    public BossFields.Field field() {
        return field;
    }
}
