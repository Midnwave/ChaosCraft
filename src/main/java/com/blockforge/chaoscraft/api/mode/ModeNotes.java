package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.web.BossFields;
import org.bukkit.configuration.ConfigurationSection;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * What each setting in the modes' files does, in plain words. Every file gets these as comments when it is read,
 * also one that is there already, and the panel shows them on the page with all settings of a mode.
 *
 * <p>A line each: {@code path | what it does}. A mode's own line counts before the one for all modes.
 */
public final class ModeNotes {
    private ModeNotes() {}

    /** Settings more than one mode has. */
    private static final Map<String, String> ALL = table("""
            config-version | Counts the versions of this file. The plugin changes it by itself, so leave it as it is.
            world | The world this mode runs in, by the name of its folder. Empty = the first world of the server.
            exempt-players | Names of players who take no damage from this mode's attacks, such as staff who only watch.
            max-events-per-player | Does nothing: no attack looks at it.
            duration-seconds | How long a round lasts, in seconds. Attacks build up over this time.
            timer.default-seconds | Planned length of a round in seconds: attacks build up over it. The clock and the end come from startmodetimer in on-start-commands.
            timer.max-seconds | Does nothing: no round is held to it.
            arena-radius | How far the arena reaches from its middle, in blocks.
            enforce-boundary | Does nothing: players are not kept inside an arena.

            on-start-commands | Commands the server runs as the mode starts, one a line. "wait 20" waits a second, "done" lets the attacks begin.
            on-end-commands | Commands the server runs as the mode ends, one a line.
            on-player-ready-commands | Commands for every player who comes in during the mode. %player% is their name.
            on-reset-commands | Not run by itself. For a reset when somebody joins, use global-reset-commands in config.yml.

            restrictions.allow-world-change | false = players stay in the mode's world and cannot change to another.
            restrictions.water-to-glass | Does nothing: water stays water.
            restrictions.allow-respawn | true = whoever dies respawns and goes on. false = they watch until the mode is over.
            restrictions.allow-elytra | false = players cannot glide with an elytra.
            restrictions.blocked-commands | Commands players cannot use during the mode, such as home or tpa. Staff still can.
            restrictions.allowed-commands | The only commands players can use during the mode. Empty = all but the blocked ones.
            restrictions.allow-travel | false = no ender pearls, chorus fruit, wind charges, riptide, portals, happy ghasts or flying.
            restrictions.watch-players-only | true = players who are out only see what those still in the round see, and cannot fly around.

            rewards.commands | Commands for each player who survives the round. %player% is their name.
            rewards.survival-commands | Does nothing: use rewards.commands or rewards.survived.commands.
            rewards.survived.money | Money for each player who survives the round. 0 = none.
            rewards.survived.items | Items for each player who survives, one a line, for example "diamond 3".
            rewards.survived.badges | Badges for each player who survives, by the id each has in badges.yml.
            rewards.survived.commands | Commands for each player who survives. %player% is their name.
            rewards.survived.kills | Kills added to the stats of each player who survives.
            rewards.survived.s-kills | S-kills added to the stats of each player who survives.
            rewards.boss-killed.money | Money on top of that for each survivor when the boss has been killed. 0 = none.
            rewards.boss-killed.items | Items on top of that for each survivor when the boss has been killed, one a line, for example "diamond 10".
            rewards.boss-killed.badges | Badges for each survivor when the boss has been killed, by the id each has in badges.yml.
            rewards.boss-killed.commands | Commands for each survivor when the boss has been killed. %player% is their name.
            rewards.died.money | Money for each player who died in the round. 0 = none.
            rewards.died.items | Items for each player who died in the round, one a line, for example "bread 5".
            rewards.died.badges | Badges for each player who died in the round, by the id each has in badges.yml.
            rewards.died.commands | Commands for each player who died in the round. %player% is their name.

            music.sound-id | Sound that plays during the mode, for example chaoscraft:music.chain_theme. Empty = no music.
            music.loop | true = the music starts again each time it is over.
            music.duration-ticks | How long the music is, so it starts again at the right moment. 20 ticks = 1 second.
            music.track | Does nothing: the music is the one in music.sound-id.
            music.volume | Does nothing: the music plays as loud as it was made.

            timer-hud.display-name | Name of the mode, shown next to the clock.
            timer-hud.color | Color of that name, for example gold, red or dark_purple.
            timer-hud.flash-color | Does nothing: the clock blinks in its own colors.
            timer-hud.flash-threshold-seconds | Does nothing: the second time in the startmodetimer line says when the clock begins to blink.

            ambient-sounds.enabled | Now and then a sound that fits the mode plays next to a random player.
            ambient-sounds.min-interval-ticks | Shortest time between two of those sounds. 20 ticks = 1 second.
            ambient-sounds.max-interval-ticks | Longest time between two of those sounds. 20 ticks = 1 second.
            ambient-sounds.volume | How loud they are: 1 = as made, 0.4 = quiet in the background.
            ambient-sounds.sounds | Which sounds those can be, one a line, by the names the game has for them.

            spawn.base-interval-ticks | Does nothing: director.gap-ticks says how fast attacks follow each other.
            spawn.max-events-per-player | Does nothing: director.threats-per-player says how many come at once.
            spawn.offset-radius | Does nothing: attacks come to where the players are.
            scheduler.base-spawn-interval-ticks | Does nothing: director.gap-ticks says how fast attacks follow each other.
            scheduler.max-events-per-player | Does nothing: director.threats-per-player says how many come at once.
            scheduler.spawn-offset-radius | Does nothing: attacks come to where the players are.
            scheduler.type-weight-block-display | Does nothing: each attack has its own chance on the Attacks page.
            scheduler.type-weight-environmental | Does nothing: each attack has its own chance on the Attacks page.
            scheduler.type-weight-model-engine | Does nothing: each attack has its own chance on the Attacks page.

            director.enabled | Attacks come at players by themselves. false = only those that staff start.
            director.warmup-ticks | Quiet time at the start of a round. 20 ticks = 1 second.
            director.gap-ticks | Rest between the end of one attack and the next, 20 ticks = 1 second. Less = harder.
            director.threats-per-player | How many attacks each player gets at once. Above 1 they overlap, which is much harder.
            director.ramp | Start gently and build up over the round.
            director.max-tier | Hardest attacks allowed: 1 easy, 2 medium, 3 hard.
            director.lead-targets | Aim ahead of players who are running.
            director.overlay-chance | Chance of a second small attack on top of one that leaves room for it: 0 = never, 1 = always.
            director.simple-per-dodge | Simple attacks (things that stay and hurt within a radius) sent for every dodge attack. 1 = as many, 0 = none.
            director.arena-events | Now and then one huge attack for everyone nearby, all over the arena.
            director.arena-interval-ticks | Time between two of those huge attacks. 20 ticks = 1 second.
            director.bosses | Now and then a boss that players can hit and kill. Needs ModelEngine.
            director.boss-interval-ticks | Time between two of those bosses. 20 ticks = 1 second.
            director.max-blocks | Most attack blocks shown at once. Lower it if the server lags.
            simple.at-once | Most simple attacks standing around one player at the same time.

            damage-for-all.enabled | Each hit of every attack does a random amount between these numbers, whatever the attack itself is set to. Bosses, mobs, lava and the like keep their own damage.

            dodge.warning-multiplier | Times the warning of every attack: 2 = twice as long to react, 0.5 = half as long.
            dodge.speed-multiplier | Times how fast every attack moves: 1 = as made, 1.5 = half as fast again. More = harder.
            dodge.size-multiplier | Times how big every attack is: 1 = as made, 1.5 = half as big again. More = harder to avoid.
            dodge.damage-multiplier | Times the damage of every hit: 2 = twice as much, 0.5 = half, 0 = none.
            dodge.coaching | Tell players how to dodge while it happens.
            dodge.harmless | No damage at all: for showing attacks off.
            damage.armor-weight | In percent mode, how much armor counts: 1 = as normal, 0.5 = half, 0 = not at all.
            effects.update-ticks | Ticks between movement updates: 1 is smoothest, 2 is lighter.
            effects.particle-amount | Share of attack particles shown: 0 to 3.

            mob-spawning.enabled | Mobs from the list below come at players during the mode.
            mob-spawning.spawn-interval-ticks | How often new ones come. 20 ticks = 1 second. Less = more mobs.
            mob-spawning.max-total-mobs | Most of those mobs alive at once.
            mob-spawning.max-mobs-per-player | Most of them within 30 blocks of one player.
            mob-spawning.spawn-distance | How far from a player they appear, in blocks. Closer = less time to get ready.
            mob-spawning.spawn-y-mode | surface = on top of the ground, player = at the player's height, random = a bit above or below the player.
            mob-spawning.cleanup-on-end | true = they are all taken away when the mode ends.
            mob-spawning.mobs | The mobs that can come. Easiest to change on the Mobs page of the web panel: /cc panel.
            """);

    private static final Map<String, Map<String, String>> OWN = Map.of(
            "bloodnight", table("""
                    damage-for-all.enabled | Each hit of the giant does a random amount between these numbers, whatever its attacks are set to. The difficulty and the damage for each part of the night count on top.
                    """),
            "chain", table("""
                    timer.default-seconds | Does nothing here: duration-seconds says how long a round is.
                    arena-radius | Does nothing: attacks come to where the players are.
                    scheduler.include-classic | Does nothing: how many simple attacks come is set with director.simple-per-dodge.
                    director.announce-ticks | How long before an attack the orrery in the sky points at where it comes from. 20 ticks = 1 second.
                    director.key-shrines | Shrines that unlock shackles.
                    director.sky-orrery | The orrery that shows where the next threat is.
                    damage.armor-weight | How much armor and protection count: 1 = as normal, 0.5 = half, 0 = not at all.

                    shackles.enabled | Every hit clips a ball and chain on the player, which slows them down.
                    shackles.max | With this many a player is hauled off their feet, and then they break.
                    shackles.slow-percent | How much each one slows a player, in percent.
                    shackles.decay-seconds | One rusts off after this long without another. 0 = never.
                    shackles.haul-damage-mode | amount = being hauled off takes haul-damage half hearts. percent = haul-damage-percent of max health.
                    shackles.haul-damage | Half hearts for being hauled off. Armor softens it.
                    shackles.haul-damage-percent | Damage for being hauled off, % of max health.

                    gimmick.enabled | false = mobs of this mode never grab players with a chain.
                    gimmick.chain-attack.enabled | Mobs of this mode throw a chain at players near them and grab them.
                    gimmick.chain-attack.default-reach-radius | How close a player must be to be grabbed, in blocks. A mob can have its own on the Mobs page.
                    gimmick.chain-attack.default-effect | What the chain does: PULL to the mob, SWING around it, SLAM down, LAUNCH away, ANCHOR in place, or DAMAGE_ONLY.
                    gimmick.chain-attack.default-effect-duration-ticks | How long the chain holds a player. 20 ticks = 1 second.
                    gimmick.chain-attack.global-cooldown-per-player-ticks | Once grabbed, no mob can grab the same player again for this long. 20 ticks = 1 second.
                    gimmick.chain-attack.per-mob-cooldown-ticks | Once it has grabbed somebody, a mob waits this long before the next. 20 ticks = 1 second.
                    gimmick.chain-attack.proximity-roll-chance | Chance that a mob grabs a player in reach, tried 5 times a second. 0.02 = about once in 10 seconds.
                    gimmick.chain-attack.pull-strength | PULL and SLAM: how hard players are pulled to the mob. More = faster.
                    gimmick.chain-attack.swing-radius | SWING: how far from the mob players are swung around, in blocks.
                    gimmick.chain-attack.swing-rate-rad-per-tick | SWING: how fast they go round. More = faster, and harder on whoever hangs there.
                    gimmick.chain-attack.slam-velocity-y | SLAM: how hard players are thrown down at the end. Further below 0 = harder.
                    gimmick.chain-attack.launch-strength | LAUNCH: how hard players are thrown away from the mob.
                    gimmick.chain-attack.chain-link-spacing | One chain link every so many blocks. Less = a closer chain. Looks only.
                    gimmick.chain-attack.chain-link-scale | How thick the chain is. 0.25 = a quarter of a block. Looks only.
                    gimmick.chain-attack.damage-mode | amount = the chain takes "damage" half hearts. percent = it takes "damage-percent" of max health. A mob can have its own.
                    gimmick.chain-attack.damage | Half hearts the chain takes, less what armor stops. It cannot be dodged, so keep it low.
                    gimmick.chain-attack.damage-percent | Damage when a mob's chain grabs a player, % of max health.
                    gimmick.chain-attack.shackles | Shackles added by a mob's chain.
                    """),
            "freezingice", table("""
                    timer.default-seconds | Does nothing here: duration-seconds says how long a round is.
                    arena-radius | How far from the middle fires can be lit, in blocks. The middle is where the round began.

                    gimmick.enabled | Players get colder away from a fire, and once they are at 100% the cold hurts them.
                    gimmick.frostbite.cold-start-ticks-per-percent | How slowly the cold comes at first: ticks for each percent. More = slower, so easier.
                    gimmick.frostbite.cold-end-ticks-per-percent | The same close to 100%, where it is fastest. More = slower, so easier.
                    gimmick.frostbite.warmth-recovery-ticks-per-percent | How long a player takes by a fire, or burning, to lose one percent. 20 ticks = 1 second.
                    gimmick.frostbite.damage-at-100 | Half hearts the cold takes each time once a player is at 100%. 6 = 3 hearts.
                    gimmick.frostbite.damage-interval-ticks | How often it takes them. 20 = once a second. Less = more often.
                    gimmick.frostbite.armor-helps | On = armor, enchantments and stats soften the damage of the cold. Off = it goes straight through them.
                    gimmick.bonfire.heat-radius | How close to a fire players get warm, in blocks. The orange ring shows it.
                    gimmick.bonfire.lifetime-ticks | How long a fire burns before it goes out. 20 ticks = 1 second.
                    gimmick.bonfire.min-active | At least this many fires burn at any time.
                    gimmick.bonfire.max-active | At most this many fires burn at once.
                    gimmick.bonfire.max-walk | If every fire is further away than this from a player, a new one is lit near them. Blocks.
                    gimmick.bonfire.near-distance | About how far from a player a new fire is lit, in blocks.
                    gimmick.bonfire.respawn-min-delay-ticks | Shortest time between two new fires. 20 ticks = 1 second.
                    gimmick.bonfire.beam-height | How high the beam over each fire goes, so it can be seen from afar, in blocks. 0 = no beam.
                    gimmick.bonfire.particle-density | How many flames each fire shows: 1 = as made, 0.5 = half. Less is easier on slow computers.
                    gimmick.ice-physics.enabled | All the ground is slippery during the mode, not only ice.
                    gimmick.ice-physics.friction | How slippery it is: 0.6 = like normal ground, 0.98 = like ice.
                    gimmick.ice-physics.exempt-blocks | Blocks that stay as they are, such as ladders, slime and water.
                    """),
            "devilsdream", table("""
                    adaptation.score-per-action | Points a player gets for each thing they do, such as running or hiding. More = the dream learns their habits faster.
                    adaptation.threshold | From this many points for one habit on, more of the attacks that punish it come.
                    adaptation.max-multiplier | How much more often those attacks can come at most: 3 = three times as often.
                    adaptation.max-score | Most points one habit can have.
                    adaptation.decay-interval-ticks | How often points go away again. 20 ticks = 1 second.
                    adaptation.decay-amount | How many points go away each time. More = the dream forgets a habit faster.
                    mythicmobs.enabled | Nightmare creatures from the MythicMobs plugin come during the mode.
                    mythicmobs.mob-ids | Which creatures can come, by their names in MythicMobs.
                    mythicmobs.spawn-interval-ticks | How often one comes. 20 ticks = 1 second. Less = more of them.
                    mythicmobs.max-alive | Most of those creatures alive at once.
                    mythicmobs.health-multiplier | Does nothing: their health is set in their MythicMobs files.
                    mythicmobs.damage-multiplier | Does nothing: their damage is set in their MythicMobs files.
                    """),
            "doom", table("""
                    arena.world | The world of the arena. The commands for its corners fill it in.
                    arena.pos1.x | First corner of the arena, east to west. Stand there and use /cc function setdoommodepos1 to fill it in.
                    arena.pos1.y | First corner of the arena, its height. /cc function setdoommodepos1 fills it in.
                    arena.pos1.z | First corner of the arena, north to south. /cc function setdoommodepos1 fills it in.
                    arena.pos2.x | Opposite corner of the arena, east to west. Stand there and use /cc function setdoommodepos2 to fill it in.
                    arena.pos2.y | Opposite corner of the arena, its height. /cc function setdoommodepos2 fills it in.
                    arena.pos2.z | Opposite corner of the arena, north to south. /cc function setdoommodepos2 fills it in.
                    arena.enforce-boundary | true = players cannot leave the arena, they are pushed back in.
                    arena.boundary-push-strength | How hard they are pushed back: 0.3 = a nudge, 1 = a hard shove.

                    lava-rise.enabled | Lava fills the arena from below. Only air turns into lava, so builds stay.
                    lava-rise.start-y | Height at which the lava begins. Use the height of the arena's floor.
                    lava-rise.max-y | Height at which the lava stops rising.
                    lava-rise.rise-amount | How many blocks higher the lava goes once a layer is full.
                    lava-rise.rise-interval-ticks | Pause between two pushes of lava. 20 ticks = 1 second, 0 = no pause.
                    lava-rise.blocks-per-rise | How many blocks of lava one push adds. More = it rises faster.
                    lava-rise.ticks-per-rise | How long one push takes. 20 ticks = 1 second. Longer is easier on the server.
                    lava-rise.blocks-per-level-tick | Does nothing: use blocks-per-rise and ticks-per-rise.
                    lava-rise.smooth-chunks | How many chunks around a player the lava rises smoothly in. More looks better, but costs players FPS. -1 = everywhere.
                    lava-rise.far-chunks-per-tick | How many chunks further away are brought up to date each tick. Fewer is easier on players' games.
                    lava-rise.cleanup-on-end | true = the lava the mode made is taken away when it ends.
                    lava-rise.cleanup-blocks-per-tick | How many blocks are looked at each tick while it is taken away. Less = slower, but easier on the server.
                    lava-rise.cleanup-max-changes-per-tick | Most lava blocks taken away in one tick. Lower it if players stutter then. 0 = no limit.
                    lava-rise.cleanup-max-millis-per-tick | Most time that may take in one tick, in thousandths of a second. 0 = no limit.

                    lava-damage.enabled | Lava hurts as much as set here, not as it usually does.
                    lava-damage.damage-per-tick | Half hearts lava takes each time. 2 = 1 heart.
                    lava-damage.damage-interval-ticks | How often lava hurts. 20 = once a second. Less = more often.

                    spawn.type-weights.block-display | Does nothing: each attack has its own chance on the Attacks page.
                    spawn.type-weights.environmental | Does nothing: each attack has its own chance on the Attacks page.
                    spawn.type-weights.model-engine | Does nothing: each attack has its own chance on the Attacks page.
                    """),
            "corruption", table("""
                    floating-blocks.enabled | Corrupted blocks rise out of the ground and drift toward players.
                    floating-blocks.damage | Half hearts one takes from a player it gets to. 20 = 10 hearts.
                    floating-blocks.movement-speed | How fast they drift, in blocks a tick. 0.05 = 1 block a second, players walk at 4.3.
                    floating-blocks.spread-rate-ticks | How often new ones rise. 40 ticks = every 2 seconds. Less = more of them.
                    floating-blocks.max-per-chunk | Most of them in one chunk (16 x 16 blocks). More is heavier on the server.
                    floating-blocks.darkness-duration-seconds | Does nothing: a hit always darkens the screen for 2 seconds.
                    floating-blocks.darkness-amplifier | Does nothing: a hit always darkens the screen the same.

                    block-replacement.enabled | The land around players slowly turns into corrupted blocks. It is put back after the mode.
                    block-replacement.blocks-per-tick | How many blocks turn each tick, 20 times a second. More = it spreads faster.
                    block-replacement.max-radius-chunks | How far from players it spreads in the end, in chunks of 16 blocks. It begins close to them.
                    block-replacement.vanilla-blocks | The blocks the land turns into, by the names the game has for them.
                    block-replacement.itemsadder-blocks | Does nothing: the land only turns into vanilla-blocks.
                    block-replacement.craftengine-blocks | Does nothing: the land only turns into vanilla-blocks.
                    respect-claims | true = no attacks on players who are on claimed land. The land itself is never corrupted there.
                    restoration.blocks-per-tick | How many blocks turn back each tick after the mode. More = the land is back sooner.
                    restoration.delay-after-end-ticks | Does nothing: the land begins to turn back at once.

                    ambient.dark-particles | Dark specks float in the air around players. Looks only.
                    ambient.corruption-fog | Smoke creeps along the ground around players. Looks only.
                    ambient.ambient-sounds | Eerie sounds play near players now and then.
                    ambient.sound-interval-ticks | How often one of those sounds plays. 20 ticks = 1 second.

                    mob-glitch.enabled | Mobs stutter, jerk and turn round as if they were broken.
                    mob-glitch.hostile-only | true = only monsters do. false = animals and villagers as well.
                    mob-glitch.intensity | How often they do: 0 = never, 1 = all the time.
                    mob-glitch.radius-chunks | How far out they do, in chunks of 16 blocks. The specks, the smoke and the sounds reach as far.
                    """),
            "tutorial", table("""
                    timer.default-seconds | Planned length of the tutorial, in seconds. The clock and the end come from startmodetimer in on-start-commands.
                    spawn.base-interval-ticks | Does nothing: nothing looks at it.
                    spawn.max-events-per-player | Does nothing: nothing looks at it.
                    spawn.offset-radius | Does nothing: nothing looks at it.
                    tutorial.random-design | true = one of the tutorials is picked at random each time.
                    tutorial.forced-design | Which tutorial comes while random-design is false, for example classic.
                    tutorial.give-items-on-step | Players get what they need for the next step.
                    tutorial.show-step-titles | A title on the screen for each step that is done.
                    tutorial.show-step-actionbar | Shows over the hotbar which step a player is on.
                    tutorial.step-complete-sound | Sound a player hears when a step is done.
                    completion.bonus-commands | Does nothing: use rewards.commands.
                    completion.bonus-message | Does nothing: nobody is sent it.
                    """),
            "seer", table("""
                    timer.default-seconds | Planned length of a round, in seconds. The clock and the end come from startmodetimer in on-start-commands.
                    spawn.base-interval-ticks | How often an attack comes. 20 ticks = 1 second. Less = harder.
                    spawn.max-events-per-player | Most attacks on one player at once. More = harder.
                    spawn.offset-radius | How far from a player attacks can come down, in blocks.
                    boss.mythicmob-id | Does nothing: how the Seer looks is set with modelengine-id.
                    boss.modelengine-id | Name of the Seer's model in ModelEngine.
                    boss.beam-charge-ticks | Does nothing: nothing looks at it.
                    boss.ambient-sound | Sound the Seer makes all the time, for example entity.warden.heartbeat. Empty = none.
                    boss.ambient-sound-interval | Time between two of those sounds. 20 ticks = 1 second.
                    boss.ambient-sound-volume | How loud it is. Above 1 it is heard further away: 2 = from 32 blocks.
                    orbs.material | The block the orbs are made of, by the name the game has for it.
                    """ + orbs()),
            "bluemoon", table("""
                    force-night | true = it stays night for the whole round.
                    boss.mythicmob-id | The boss's name in MythicMobs. Only used if this file also has boss.use-mythicmobs: true.
                    boss.modelengine-id | Name of the boss's model in ModelEngine.
                    boss.phase4-enrage-seconds | Does nothing: nothing looks at it.
                    boss.spawn-sound | Sound of the boss when it appears, by the name the game has for it.
                    boss.spawn-sound-volume | How loud that is. Above 1 it is heard further away: 2 = from 32 blocks.
                    boss.death-sound | Sound of the boss when it dies, by the name the game has for it.
                    boss.death-sound-volume | How loud that is. Above 1 it is heard further away: 3 = from 48 blocks.
                    boss.proximity-sound.sound-id | Sound players near the boss hear again and again, by the name the game has for it.
                    boss.proximity-sound.radius | How near the boss they have to be for that, in blocks.
                    boss.proximity-sound.volume | How loud it is: 1 = as made, 0.5 = half as loud.
                    boss.proximity-sound.pitch | How high it is: 1 = as made, 0.5 = deep and half as fast, 2 = high and twice as fast.
                    boss.proximity-sound.interval-ticks | Time between two of those sounds. 20 ticks = 1 second.
                    boss.super-laser.beam-damage-multiplier | The damage of its laser is multiplied by this. The panel shows the two as one number.
                    boss.super-laser.sweep-speed | Does nothing: the beams follow the players they are after.
                    boss.super-laser.orbit-radius | Does nothing: the beams follow the players they are after.
                    boss.super-laser.sounds.charge | Sound while its laser charges, by the name the game has for it.
                    boss.super-laser.sounds.charge-volume | How loud that is. Above 1 it is heard further away: 3 = from 48 blocks.
                    boss.super-laser.sounds.charge-pitch | Does nothing: the sound gets higher by itself while the laser charges.
                    boss.super-laser.sounds.fire | Sound when its laser fires, by the name the game has for it.
                    boss.super-laser.sounds.fire-volume | How loud that is. Above 1 it is heard further away: 2 = from 32 blocks.
                    boss.super-laser.sounds.fire-pitch | How high it is: 1 = as made, 0.5 = deep and half as fast, 2 = high and twice as fast.
                    boss.super-laser.sounds.end | Sound when its laser is over, by the name the game has for it.
                    boss.super-laser.sounds.end-volume | How loud that is. Above 1 it is heard further away: 2 = from 32 blocks.
                    boss.super-laser.sounds.end-pitch | How high it is: 1 = as made, 0.5 = deep and half as fast, 2 = high and twice as fast.
                    rewards.early-kill-bonus-commands | Extra commands for each player if the boss is killed before the time is up. %player% is their name.

                    gimmicks.moon_phase_wheel | A chime every 2.5 minutes, as the moon changes. Sound only.
                    gimmicks.moonrise_moonset | An arc of sparks moves over the sky like the moon. Looks only.
                    gimmicks.waxing_waning_power | Does nothing: nothing looks at it.
                    gimmicks.supermoon_event | Every 5 minutes a huge moon of sparks hangs in the sky for 20 seconds. Looks only.
                    gimmicks.orbital_decay | Does nothing: nothing looks at it.
                    gimmicks.lunar_link | Lines of sparks between players who are within 8 blocks of each other. Looks only.
                    gimmicks.moon_fragments | Glowing bits of the moon near a player every 30 seconds. Looks only.
                    gimmicks.phase_lock | Does nothing: nothing looks at it.
                    gimmicks.reflection_pool | A glowing circle on the ground every 45 seconds. Looks only.
                    gimmicks.selenography | Blue sparks somewhere in the arena every minute. Looks only.
                    gimmicks.moonlight_exposure | White sparks over players who stay under the open sky for long. Looks only.
                    gimmicks.lunar_corruption_score | Red sparks around players, more and more over the round. Looks only.
                    gimmicks.moon_shadow | Dark specks behind every player. Looks only.
                    gimmicks.moon_dust | White dust at the feet of every player. Looks only.
                    gimmicks.the_hunt | Every minute another player is marked as the prey with red sparks. Looks only.
                    gimmicks.pack_instinct | Silver sparks on players who stay together, red ones on those who are alone. Looks only.
                    gimmicks.blue_hour | Every 3 minutes the air is full of blue sparks for 15 seconds. Looks only.
                    gimmicks.celestial_alignment | Every 4 minutes a beam of light stands in the sky for 10 seconds. Looks only.
                    gimmicks.tidal_breathing | A ring of sparks that grows and shrinks around the arena. Looks only.
                    gimmicks.lunar_eclipse_events | Every 3 minutes purple sparks fill the air for 10 seconds. Looks only.
                    gimmicks.frost_creep | Does nothing: nothing looks at it.
                    gimmicks.crater_impact | Does nothing: nothing looks at it.
                    gimmicks.frozen_world | Frost in the air, more and more over the round. Looks only.
                    gimmicks.lunar_bloom | Every 20 seconds a frost flower that bursts when a player comes close. Looks only.
                    gimmicks.moonstone_veins | Glowing veins that heal players next to them by half a heart every 5 seconds.
                    gimmicks.night_eternal | It stays night for the whole round.
                    gimmicks.tidal_gravity_wells | Whirls of sparks every minute. Looks only.
                    gimmicks.gravity_pulse_heartbeat | Players near the boss hear a heartbeat. Sound only.
                    gimmicks.weight_of_the_moon | Does nothing: nothing looks at it.
                    gimmicks.boss_aura_pulse | A ring of light goes out from the boss every 3 seconds. Looks only.
                    gimmicks.lunar_tether | Every 45 seconds a line of light ties the nearest player to the boss for 10 seconds. Looks only.
                    gimmicks.moonfall_countdown | Every 5 minutes growls that end in a huge blast after 30 seconds. It hurts nobody.
                    gimmicks.boss_phase_gimmick_shift | Sparks over the boss. Looks only.
                    gimmicks.silver_sky_filter | Silver dust in the sky, more and more over the round. Looks only.
                    gimmicks.howl_echo_ambient | A wolf howls every 45 to 90 seconds, louder each time. Sound only.
                    gimmicks.star_trail_overlay | Shooting stars. Looks only.
                    gimmicks.frost_vignette | A ring of snow around every player that closes in over the round. Looks only.
                    gimmicks.moonbeam_spotlight | Every 30 seconds a beam of light follows one player for 10 seconds. Looks only.
                    gimmicks.creeping_dread | Eerie sounds that come more often the longer the round goes on. Sound and looks only.
                    gimmicks.escalation_curve | Red sparks and a heartbeat that grow over the round. Sound and looks only.
                    gimmicks.mercy_window | Does nothing: nothing looks at it.
                    gimmicks.desperation_spike | Does nothing: nothing looks at it.
                    gimmicks.endurance_test | A sound and sparks for every minute a player stays alive. Sound and looks only.
                    gimmicks.blood_moon_flash | Every 4 minutes the air is red for 3 seconds. Looks only.
                    gimmicks.eclipse_blackout | Every 3.5 minutes dark dust fills the air for 5 seconds. Looks only.
                    gimmicks.meteor_shower_burst | Every 6 minutes 20 meteors come down. They hurt nobody.
                    gimmicks.lunar_convergence | Every 8 minutes some of these show twice as many sparks for 15 seconds. Looks only.
                    gimmicks.shared_fate | Sparks on players who are low on health. Looks only.
                    gimmicks.last_stand_aura | Golden sparks around the last player alive. Looks only.
                    gimmicks.moonlit_revival | Does nothing: nothing looks at it.
                    gimmicks.final_howl | Does nothing: nothing looks at it.
                    gimmicks.moonlit_sanctuary | Every 2 minutes a green dome that bursts after 10 seconds. It neither protects nor hurts anybody.
                    """),
            "fluffy", table("""
                    timer.default-seconds | Does nothing here: duration-seconds says how long a round is.
                    difficulty-multiplier | Times the bites of the animals, and the health and damage of those that fall from the sky. 1 = as made. Not for attacks.
                    arena-radius | How far from the middle the effects appear and, with random_arena, animals fall. Blocks.

                    mob-ai.enabled | The animals hunt players in their own way, with leaps and other moves. false = they act as usual.
                    mob-ai.tick-interval | How often they decide what to do. 4 ticks = 5 times a second. Less = quicker, but heavier on the server.
                    mob-ai.detection-range | How close a player must be to be noticed, in blocks.
                    mob-ai.attack-range | How close to a player they begin to attack, in blocks.
                    mob-ai.attack-cooldown-ticks | Rest between two bites of the same animal. 20 ticks = 1 second.
                    mob-ai.flee-hp-percent | They run away with less than this % of their health left.
                    mob-ai.approach-speed-multiplier | How fast they come: 1 = their usual speed, 1.5 = half as fast again.
                    mob-ai.animation-speed | How fast their movements play: 1 = as made, 2 = twice as fast. Looks only.
                    mob-ai.bite-damage-floor | A bite takes at least this many half hearts, before armor. 0 = no least.
                    mob-ai.special-roll-on-attack | Chance that an attack is one of the special moves below and not a bite: 0.55 = 55 of 100.

                    mob-ai.bunny.hop-y-offset | How high bunnies hop on their way. 0.42 = as high as a player jumps.
                    mob-ai.bunny.hop-interval-ticks | Time between two hops. 20 ticks = 1 second.
                    mob-ai.bunny.tackle-damage-multiplier | Damage when a bunny leaps at a player: 1.5 = one and a half bites.
                    mob-ai.bunny.tackle-leap-y | How high it leaps for that. 0.42 = as high as a player jumps.
                    mob-ai.bunny.tackle-leap-forward | How hard it throws itself forward. More = it gets further.
                    mob-ai.bunny.tackle-cooldown-ticks | Time before the same bunny can leap again. 20 ticks = 1 second.
                    mob-ai.bunny.multiply-chance | Chance that a hurt bunny calls little ones: 0 = never, 1 = always.
                    mob-ai.bunny.multiply-hp-percent | It only does that with this % of its health left, or less.
                    mob-ai.bunny.multiply-spawn-count | How many little ones come each time.
                    mob-ai.bunny.multiply-cooldown-ticks | Time before the same bunny can do that again. 20 ticks = 1 second.
                    mob-ai.bunny.multiply-child-hp-multiplier | Health of the little ones: 0.5 = half of what the big one has.

                    mob-ai.bear.speed-multiplier | How fast bears walk: 1 = as usual, 0.7 = a bit slower.
                    mob-ai.bear.windup-ticks | How long a bear raises its paw before it strikes. 20 ticks = 1 second. More = easier to get away.
                    mob-ai.bear.paw-cone-radius | How far in front of the bear the strike reaches, in blocks.
                    mob-ai.bear.paw-cone-angle-degrees | How wide the strike is: 120 = a third of a circle in front of it, 360 = all around.
                    mob-ai.bear.paw-damage-multiplier | Damage of the strike: 1.5 = one and a half bites.
                    mob-ai.bear.paw-cooldown-ticks | Time before the same bear can strike like that again. 20 ticks = 1 second.
                    mob-ai.bear.slam-radius | How far around it a bear's stomp hurts players and throws them up, in blocks.
                    mob-ai.bear.slam-knockup-y | How high the stomp throws them. 0.42 = as high as a player jumps.
                    mob-ai.bear.slam-damage-multiplier | Damage of the stomp: 1 = like a bite, 2 = like two.
                    mob-ai.bear.slam-cooldown-ticks | Time before the same bear can stomp again. 20 ticks = 1 second.

                    mob-ai.fox.circle-strafe-ticks | How long a fox runs around a player before it attacks. 20 ticks = 1 second.
                    mob-ai.fox.strafe-radius | How far from the player it circles, in blocks.
                    mob-ai.fox.pounce-distance | How far a fox can leap at a player, in blocks.
                    mob-ai.fox.pounce-y-velocity | How high it leaps. 0.42 = as high as a player jumps.
                    mob-ai.fox.pounce-damage-multiplier | Damage of that leap: 1 = like a bite, 2 = like two.
                    mob-ai.fox.pounce-cooldown-ticks | Time before the same fox can leap again. 20 ticks = 1 second.

                    mob-ai.dog.pack-alert-range | How far away other dogs are when one calls them to the player it attacks, in blocks.
                    mob-ai.dog.pack-lunge-speed-multiplier | How fast they all rush in then. More = faster.
                    mob-ai.dog.pack-lunge-cooldown-ticks | Time before the same dog can call again. 20 ticks = 1 second.

                    mob-ai.bird.bob-amplitude | How much birds bob up and down as they fly.
                    mob-ai.bird.dive-y-rise | How far a bird climbs before it dives at a player, in blocks. More = more time to see it coming.
                    mob-ai.bird.dive-y-drop-velocity | How fast it comes down. Further below 0 = faster.
                    mob-ai.bird.dive-damage-multiplier | Damage of the dive: 1 = like a bite, 2 = like two.
                    mob-ai.bird.dive-cooldown-ticks | Time before the same bird can dive again. 20 ticks = 1 second.
                    mob-ai.bird.buffet-range | How close a player must be for a bird to push them away with its wings, in blocks.
                    mob-ai.bird.buffet-knockback-strength | How hard that push is. 0.9 = a strong shove.
                    mob-ai.bird.buffet-damage-multiplier | Damage of the push: 0.5 = half a bite.
                    mob-ai.bird.buffet-cooldown-ticks | Time before the same bird can push again. 20 ticks = 1 second.

                    mob-ai.fluffy_cat.wiggle-pounce-chance | How often a cat's special move is the big leap, compared with the three quick swipes.
                    mob-ai.fluffy_cat.stalk-ticks | How long it sits and stares before the leap. 20 ticks = 1 second.
                    mob-ai.fluffy_cat.wiggle-ticks | How long it wiggles after that. 20 ticks = 1 second. More = easier to get away.
                    mob-ai.fluffy_cat.prepare-attack-ticks | The last moment before it leaps. 20 ticks = 1 second.
                    mob-ai.fluffy_cat.pounce-distance | How far it can leap, in blocks.
                    mob-ai.fluffy_cat.pounce-y-velocity | How high it leaps. 0.42 = as high as a player jumps.
                    mob-ai.fluffy_cat.pounce-damage-multiplier | Damage of the leap: 1 = like a bite, 2 = like two.
                    mob-ai.fluffy_cat.triple-swipe-chance | How often its special move is three quick swipes, compared with the big leap.
                    mob-ai.fluffy_cat.triple-swipe-interval-ticks | Time between two of the swipes. 20 ticks = 1 second.
                    mob-ai.fluffy_cat.triple-swipe-damage-multiplier | Damage of each of the three swipes: 0.8 = a bit less than a bite.
                    mob-ai.fluffy_cat.special-cooldown-ticks | Time before the same cat can do a special move again. 20 ticks = 1 second.

                    mob-ai.fluffy_squirrel.jump-pounce-distance | How far a squirrel can leap at a player, in blocks.
                    mob-ai.fluffy_squirrel.jump-pounce-y-velocity | How high it leaps. 0.42 = as high as a player jumps.
                    mob-ai.fluffy_squirrel.jump-pounce-damage-multiplier | Damage of that leap: 1 = like a bite, 2 = like two.
                    mob-ai.fluffy_squirrel.jump-pounce-cooldown-ticks | Time before the same squirrel can leap again. 20 ticks = 1 second.
                    mob-ai.fluffy_squirrel.dart-hp-percent | With this % of its health left or less it darts at a player in quick hops, and bites.
                    mob-ai.fluffy_squirrel.dart-hop-count | How many of those hops it makes before the bite.
                    mob-ai.fluffy_squirrel.dart-hop-distance | How far each of them goes, in blocks.
                    mob-ai.fluffy_squirrel.dart-hop-interval-ticks | Time between two of them. 20 ticks = 1 second. Less = harder to hit it.
                    mob-ai.fluffy_squirrel.dart-cooldown-ticks | Time before the same squirrel can do that again. 20 ticks = 1 second.

                    herd-pulse.enabled | Now and then all the animals stand still at once for a moment.
                    herd-pulse.interval-ticks | How often that is. 1200 ticks = every minute.
                    herd-pulse.pulse-duration-ticks | How long they stand still. 20 ticks = 1 second.

                    rain-from-sky.enabled | Animals fall from the sky all through the mode.
                    rain-from-sky.spawns-per-window | How many animals fall every window-seconds. More = harder.
                    rain-from-sky.window-seconds | The time that many fall in. 6 animals in 6 seconds = one a second.
                    rain-from-sky.drop-height | How high above the ground they begin to fall, in blocks.
                    rain-from-sky.target-mode | near_players = they fall around players. random_arena = anywhere within arena-radius.
                    rain-from-sky.scatter-radius | How far from the player they come down, in blocks.
                    rain-from-sky.max-falling-mobs | Most animals in the air at once.
                    rain-from-sky.mobs | The animals that can fall. One with more weight falls more often.

                    world-effects.enabled | All the effects below: petals, footprints, squeaks, flowers and so on.
                    world-effects.petal-weather.density | How many petals drift down. More = thicker. Looks only.
                    world-effects.petal-weather.spawn-y-offset | How high above the arena the petals begin to fall, in blocks.
                    world-effects.glowing-footprints.enabled | Players leave glowing pink footprints. Looks only.
                    world-effects.squeaky-tiles.enabled | Some steps of players squeak like a toy.
                    world-effects.squeaky-tiles.chance | Chance that a step squeaks: 0.08 = 8 of 100.
                    world-effects.singing-flowers.enabled | Flowers play a soft note now and then when a player is near.
                    world-effects.singing-flowers.detection-radius | How near a player must be for that, in blocks.
                    world-effects.singing-flowers.chance | How often they do: 0 = never, 1 = all the time.
                    world-effects.glowing-eyes.enabled | Pairs of glowing eyes blink at the edge of the arena. Looks only.
                    world-effects.glowing-eyes.first-fire-ticks | When the first eyes show up. 600 ticks = after 30 seconds.
                    world-effects.glowing-eyes.interval-ticks | Time from there to the next ones. 20 ticks = 1 second.
                    world-effects.adoptable-fluff.enabled | A glowing cat, rabbit or fox that does not move appears in the arena, as a decoy.
                    world-effects.adoptable-fluff.first-fire-ticks | When the first one appears. 600 ticks = after 30 seconds.
                    world-effects.adoptable-fluff.interval-ticks | Time from there to the next. 20 ticks = 1 second.
                    world-effects.adoptable-fluff.lifetime-ticks | How long each stays. 20 ticks = 1 second.
                    world-effects.picnic-spot.enabled | A picnic appears that heals players who stand close to it.
                    world-effects.picnic-spot.first-fire-ticks | When the first one appears. 1600 ticks = after 80 seconds.
                    world-effects.picnic-spot.interval-ticks | Time from there to the next. 20 ticks = 1 second.
                    world-effects.picnic-spot.lifetime-ticks | How long each stays. 20 ticks = 1 second.
                    world-effects.picnic-spot.heal-radius | How close to it players are healed, in blocks.
                    world-effects.picnic-spot.heal-amount | Half hearts it heals each time. 2 = 1 heart.
                    world-effects.picnic-spot.heal-interval-ticks | How often it heals. 20 = once a second. Less = more often.
                    world-effects.rainbow-arc.enabled | A rainbow over the arena, once in a round. Looks only.
                    world-effects.rainbow-arc.fire-tick | When it comes. 1800 ticks = after 90 seconds.
                    world-effects.rainbow-arc.duration-ticks | How long it stays. 20 ticks = 1 second.
                    world-effects.flora-bloom.enabled | Patches of flowers come up in the arena. Looks only.
                    world-effects.flora-bloom.interval-ticks | How often one comes up. 20 ticks = 1 second.
                    world-effects.flora-bloom.small-chance | Does nothing: a patch is small whenever it is neither medium nor large.
                    world-effects.flora-bloom.medium-chance | Chance that a patch is medium: 0.3 = 30 of 100.
                    world-effects.flora-bloom.large-chance | Chance that a patch is large: 0.1 = 10 of 100.
                    world-effects.flora-bloom.small-radius | How far a small patch reaches from its middle, in blocks.
                    world-effects.flora-bloom.medium-radius | How far a medium patch reaches from its middle, in blocks.
                    world-effects.flora-bloom.large-radius | How far a large patch reaches from its middle, in blocks.
                    world-effects.flora-bloom.revert-on-end | true = the ground is as it was again when the mode ends.
                    """));

    /** What older versions wrote that is not true or says too little, a line each: {@code path | how it began}. */
    private static final Map<String, List<String>> OLD = lines("""
            timer.max-seconds | Maximum timer value
            timer.max-seconds | Prevents staff from accidentally
            timer.max-seconds | Prevents excessively long
            timer.default-seconds | Default duration
            timer.default-seconds | Default mode duration
            timer.default-seconds | Default tutorial duration
            max-events-per-player | Maximum number of simultaneous active attacks
            max-events-per-player | Higher = more chaotic
            damage-for-all.enabled | Every hit of every attack does a random amount between the numbers below,
            damage-for-all.enabled | instead of what each attack is set to. Bosses, mobs
            restrictions.water-to-glass | If true, water and lakes
            restrictions.water-to-glass | light blue stained glass
            restrictions.water-to-glass | Blocks are restored
            restrictions.water-to-glass | Replace water with
            enforce-boundary | Whether to enforce arena boundaries
            enforce-boundary | Set to false to let players roam
            arena-radius | Radius (in blocks) of the arena area
            arena-radius | boundary enforcement.
            rewards.survival-commands | Console commands run for each player who survives
            rewards.survival-commands | Use %player% for the player's name.
            music.track | Music track id
            music.track | Default 'chain_main'
            music.track | Default 'freezingice_main'
            music.track | volume is a multiplier
            music.volume | Playback volume multiplier
            music.volume | Applied on top of each client's
            timer-hud.flash-color | Color of the timer text when flashing
            timer-hud.flash-color | Color name when timer is flashing
            timer-hud.flash-color | Color the timer text flashes to
            timer-hud.flash-color | Alternates between white
            timer-hud.flash-threshold-seconds | Seconds remaining
            timer-hud.flash-threshold-seconds | Set to 0 to disable the flashing

            spawn.base-interval-ticks | Ticks between attack spawn attempts
            spawn.base-interval-ticks | Ticks between automatic corruption event
            spawn.base-interval-ticks | Ticks between block display spawn
            spawn.base-interval-ticks | 50 = attempt
            spawn.base-interval-ticks | Devil's Dream spawns slightly faster
            spawn.max-events-per-player | Maximum simultaneous active
            spawn.max-events-per-player | Max simultaneous
            spawn.max-events-per-player | New events won't spawn
            spawn.max-events-per-player | Recommended: 4-8.
            spawn.offset-radius | Max distance from
            spawn.offset-radius | Maximum distance in blocks from the player
            spawn.offset-radius | Events spawn at a random position
            spawn.type-weights.block-display | Spawn weight
            spawn.type-weights.block-display | All three weights are relative
            spawn.type-weights.environmental | Spawn weight
            spawn.type-weights.model-engine | Spawn weight
            spawn.type-weights.model-engine | Requires ModelEngine
            scheduler.base-spawn-interval-ticks | Ticks between attack spawn attempts
            scheduler.base-spawn-interval-ticks | 25 = attempt
            scheduler.max-events-per-player | Maximum simultaneous active
            scheduler.spawn-offset-radius | Max distance from
            scheduler.type-weight-block-display | Spawn weight
            scheduler.type-weight-block-display | All weights are relative
            scheduler.type-weight-environmental | Spawn weight
            scheduler.type-weight-model-engine | Spawn weight
            scheduler.type-weight-model-engine | Defaults to 0.0
            scheduler.type-weight-model-engine | Set to 0.0 to disable ME
            scheduler.include-classic | Also send the older attacks
            scheduler.include-classic | Off by default

            director.enabled | Send dodge attacks
            director.gap-ticks | Breathing room
            director.threats-per-player | Threats running at once
            director.overlay-chance | Chance of a second small attack on top of one that leaves you
            director.overlay-chance | Chance that spears
            director.arena-events | Big environmental set pieces
            director.arena-events | Big set pieces that cross
            director.arena-interval-ticks | Time between those set pieces
            director.bosses | Boss fights with
            director.boss-interval-ticks | Time between boss fights
            director.announce-ticks | How far ahead
            dodge.warning-multiplier | Longer (above 1)
            dodge.speed-multiplier | Faster (above 1)
            dodge.size-multiplier | Bigger or smaller
            dodge.damage-multiplier | Scales every hit
            shackles.enabled | Hits clip a ball and chain on you
            shackles.max | At this many you
            shackles.slow-percent | How much each one slows you
            gimmick.chain-attack.damage-percent | Damage when a mob's chain grabs you

            boss.mythicmob-id | MythicMobs mob ID for
            boss.phase4-enrage-seconds | Seconds in phase 4
            boss.super-laser.damage | Base damage per tick to ALL players
            boss.super-laser.sweep-speed | Beam rotation speed
            boss.super-laser.orbit-radius | Beam sweep distance
            mythicmobs.health-multiplier | Base health multiplier
            mythicmobs.damage-multiplier | Base damage multiplier
            lava-rise.blocks-per-level-tick | DEPRECATED
            lava-rise.blocks-per-level-tick | Kept in config
            floating-blocks.darkness-duration-seconds | Duration in seconds
            floating-blocks.darkness-duration-seconds | Darkness dims
            floating-blocks.darkness-amplifier | Amplifier level
            floating-blocks.darkness-amplifier | Higher amplifier
            block-replacement.vanilla-blocks | List of vanilla block material names
            block-replacement.vanilla-blocks | These are blocks that get swapped
            block-replacement.vanilla-blocks | Use exact Material enum names
            block-replacement.itemsadder-blocks | ItemsAdder custom block IDs
            block-replacement.itemsadder-blocks | Only used if
            block-replacement.craftengine-blocks | CraftEngine custom block IDs
            block-replacement.craftengine-blocks | Only used if
            ambient.corruption-fog | Enable the corruption fog effect
            ambient.corruption-fog | Creates a claustrophobic
            restoration.delay-after-end-ticks | Ticks to wait after the mode ends
            restoration.delay-after-end-ticks | 0 = start restoring
            completion.bonus-commands | Extra commands run for players
            completion.bonus-commands | These run IN ADDITION
            completion.bonus-commands | Use %player%
            completion.bonus-message | Message shown to players
            """);

    /** The places of the Seer's orbs, which are set in the game. */
    private static String orbs() {
        StringBuilder rows = new StringBuilder();
        for (int orb = 1; orb <= 10; orb++) {
            String path = "orbs.positions." + orb;
            rows.append(path).append(".world | World of orb ").append(orb).append(". Empty = the world of the arena.\n")
                    .append(path).append(".x | Where orb ").append(orb).append(" stands, east to west. /cc function setorbspawn fills it in.\n")
                    .append(path).append(".y | How high orb ").append(orb).append(" stands. /cc function setorbspawn fills it in.\n")
                    .append(path).append(".z | Where orb ").append(orb).append(" stands, north to south. /cc function setorbspawn fills it in.\n");
        }
        return rows.toString();
    }

    private static Map<String, String> table(String rows) {
        Map<String, String> notes = new LinkedHashMap<>();
        for (String row : rows.split("\n")) {
            if (row.isBlank()) continue;
            String[] cell = row.split("\\|", 2);
            notes.put(cell[0].trim(), cell[1].trim());
        }
        return notes;
    }

    private static Map<String, List<String>> lines(String rows) {
        Map<String, List<String>> old = new LinkedHashMap<>();
        for (String row : rows.split("\n")) {
            if (row.isBlank()) continue;
            String[] cell = row.split("\\|", 2);
            old.computeIfAbsent(cell[0].trim(), path -> new ArrayList<>()).add(cell[1].trim());
        }
        return old;
    }

    /** Modes that say themselves what their commands are for. */
    private static final Set<String> OWN_COMMANDS = Set.of("bloodnight", "oblivion");

    /** What each setting does that the file of this mode can have. */
    public static Map<String, String> of(String mode) {
        Map<String, String> notes = new LinkedHashMap<>(ALL);
        // What the boss tab shows is said the same way in the file. Modes with a tab of their own do that themselves
        for (BossFields.Field field : BossFields.of(mode)) {
            if (BossFields.ownTab(mode)) notes.remove(field.path());
            else notes.put(field.path(), field.label() + ". " + field.help());
        }
        if (OWN_COMMANDS.contains(mode)) notes.keySet().removeAll(List.of("on-start-commands", "on-player-ready-commands"));
        notes.putAll(OWN.getOrDefault(mode, Map.of()));
        return notes;
    }

    /** How the lines began that older versions wrote above this setting. */
    static List<String> old(String path) {
        return OLD.getOrDefault(path, List.of());
    }

    /**
     * Gives every setting in a mode's file on the disk the comment it lacks, and puts today's in the place of one
     * that an older version wrote. Nothing else in the file changes. {@link ModeConfig} does this before it reads it.
     */
    static void describe(String mode, File file, Logger log) {
        Notes.describe(file, of(mode), ModeNotes::old, log);
    }

    /**
     * The same for a file that has been read, for settings that were just added to it. Only for one that is saved
     * anyway: Bukkit loses comments between the entries of a list when it saves.
     *
     * @return did that change anything?
     */
    public static boolean describe(String mode, ConfigurationSection file) {
        boolean changed = false;
        for (Map.Entry<String, String> note : of(mode).entrySet()) {
            changed |= Notes.renew(file, note.getKey(), old(note.getKey()), note.getValue());
        }
        return changed;
    }
}
