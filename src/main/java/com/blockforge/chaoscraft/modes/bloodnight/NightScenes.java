package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.mode.ModeConfig;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import io.papermc.paper.math.BlockPosition;
import me.clip.placeholderapi.PlaceholderAPI;
import net.minecraft.core.BlockPos;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.WindCharge;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent.Action;
import org.bukkit.event.entity.EntityPotionEffectEvent.Cause;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** The night itself: its parts, what players may do in it, who takes part, and that all of it is put back. */
final class NightScenes {
    private static final String PART = "night";
    /** Ticks until somebody who has come in has loaded everything, or has seen that they are dead. */
    private static final int ARRIVED = 60;

    private NightScenes() {}

    static List<Scene> all() {
        return List.of(new WholeNight(), new Screens(), new Rules(), new ComingAndGoing(), new OneHand(), new Stopped());
    }

    /** What these scenes share. */
    private abstract static class Night extends Scene {
        Night(String title) {
            super(PART, title, false);
        }

        final Script skip(Script script, Phase to) {
            return script.until(SOON, "the timer did not start", () -> mode.plugin().getModeTimer().isRunning())
                    .then(() -> mode.skipTo(to))
                    .until(SOON + mode.config().ticks(BloodSetting.SILENCE), "the night did not go on to: " + to, () -> mode.phase() == to);
        }

        /** What a placeholder says about their screen. */
        final String on(StandIn who, String what) {
            return mode.hud().value(who.player.getUniqueId(), what);
        }

        final boolean has(StandIn who, String what) {
            return ScreenCheck.has(name -> on(who, name), what);
        }

        /** What BetterHud hears when it asks for something about them. */
        final String asked(StandIn who, String placeholder) {
            return Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")
                    ? PlaceholderAPI.setPlaceholders(who.player, "%chaoscraft_" + placeholder + "%") : "";
        }

        /** Do they only look on, and at somebody who is still in it? */
        final boolean watches(StandIn who) {
            if (who.player.getGameMode() != GameMode.SPECTATOR || mode.isPlaying(who.player)) return false;
            return !mode.getModeConfig().isWatchingPlayersOnly() || who.player.getSpectatorTarget() instanceof Player other && mode.isPlaying(other);
        }

        /** Takes a block of the land or of a house away, as it will when it comes through. */
        final void tear(int x, int y, int z) {
            mode.land().burn(new BlockPos(x, y, z));
        }

        /** A little hut, four blocks to each side of the middle. @param y the lowest layer of the walls */
        final void hut(StandIn builder, int x, int y, int z) {
            for (int dy = 0; dy < 3; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dy < 2 && dx == 0 && dz == 0) continue;
                        test.build(builder, x + dx, y + dy, z + dz, dy == 2 ? Material.OAK_PLANKS : Material.COBBLESTONE);
                    }
                }
            }
        }
    }

    /** From the warning to the end, with everything in its order. */
    static final class WholeNight extends Night {
        private StandIn sleeper;
        /** What time it was in the world before. */
        private long before;

        WholeNight() {
            super("The night goes from the warning to its end");
        }

        @Override
        List<StandIn> cast() {
            before = home.getWorld().getTime();
            return List.of(sleeper = new StandIn("Sleeper", home));
        }

        @Override
        void write(Script script) {
            int waits = mode.config().ticks(BloodSetting.WARNING_SOUND);
            script.expect("it does not begin with the warning", () -> mode.phase() == Phase.WARNING && mode.isPreparing())
                    .expect("they can be hurt during the warning", () -> mode.isSafe(sleeper.player))
                    .expect("the start commands are not told how long the warning is", () -> !mode.placeholder(null, "warning_ticks").equals("0"))
                    .pause(Math.max(1, waits - SOON))
                    .expect("the sound of the warning comes too soon", () -> waits <= SOON || !heard(sleeper, Text.WARNING))
                    .until(2 * SOON, "the sound of the warning cannot be heard", () -> heard(sleeper, Text.WARNING))
                    .pause(40)
                    .expect("the warning is over too soon", () -> mode.phase() == Phase.WARNING)
                    .expect("it gets dark before the first song begins", () -> !mode.isDark() && !mode.hasColors() && Math.floorMod(home.getWorld().getTime() - before, 24_000L) < 200)
                    .then(() -> hut(sleeper, x, y, z));
            begin(script).expect("the wrong song plays while it looks for players", () -> plays(Text.STEALTH_SONG))
                    .expect("they are still safe", () -> !mode.isSafe(sleeper.player))
                    .expect("they do not take part", () -> mode.isPlaying(sleeper.player))
                    .until(SOON, "it is not midnight", () -> mode.isDark() && mode.hasColors() && Math.abs(home.getWorld().getTime() - 18_000) < 40)
                    .until(SOON, "the eyes of the giant cannot be seen in the dark", () -> mode.giant().glows())
                    .until(SOON, "the timer did not start", () -> mode.plugin().getModeTimer().isRunning())
                    .expect("the timer is not as long as the night", () -> Math.abs(mode.plugin().getModeTimer().getTotalTicks() - mode.times().length()) <= 20)
                    // A corner of the hut, and some of the ground
                    .then(() -> {
                        for (int up = 0; up < 3; up++) tear(x + 1, y + up, z + 1);
                        for (int down = 1; down < 5; down++) tear(x + 3, y - down, z);
                    })
                    .pause(20)
                    .expect("the hut cannot be torn down", () -> home.getWorld().getType(x + 1, y, z + 1).isAir());
            skip(script, Phase.SILENCE).expect("there is still music in the silence", () -> plays(null));
            script.until(mode.config().ticks(BloodSetting.SILENCE) + SOON, "the chase did not begin", () -> mode.phase() == Phase.CHASE)
                    .expect("the wrong song plays during the chase", () -> plays(Text.CHASE_SONG))
                    .expect("the big scream cannot be heard", () -> heard(sleeper, Text.BIG_SCREAM));
            skip(script, Phase.OVER).until(200, "the night does not end when the timer is over", () -> !mode.isActive())
                    .expect("whoever is left has not survived", () -> mode.hasSurvived(sleeper.player))
                    .expect("the music goes on after the end", () -> plays(null));
        }
    }

    /** What they have on their screens: one of them as it usually is, the other one does not want anything to flash. */
    static final class Screens extends Night {
        private static final int WATCHED = 100;
        private StandIn viewer, calm;
        private int readable, late, gone;
        /** What its health bar said, and everything the calm one had to look at. */
        private final Set<String> bar = new HashSet<>(), pictures = new HashSet<>();

        Screens() {
            super("Static, words, clock, lights and the pictures of a teleport");
        }

        @Override
        List<StandIn> cast() {
            viewer = new StandIn("Viewer", home);
            calm = new StandIn("Calm", place(2, 0, 0));
            mode.plugin().getFlashing().turn(calm.player, false);
            return List.of(viewer, calm);
        }

        @Override
        void write(Script script) {
            int warning = mode.config().ticks(BloodSetting.WARNING);
            script.expect("they are not told how to turn the flashing off", () -> !viewer.told.isEmpty() && !calm.told.isEmpty())
                    .then(() -> {
                        test.build(viewer, x - 1, y + 2, z, Material.GLOWSTONE);
                        test.build(viewer, x, y + 3, z, Material.SEA_LANTERN);
                        test.build(viewer, x + 1, y, z, Material.TORCH);
                    })
                    .until(warning, "there is no static during the warning", () -> has(viewer, "static_1") || has(viewer, "static_2") || has(viewer, "static_3"))
                    .expect("the clock is there too soon", () -> !has(viewer, "title") && !has(viewer, "clock") && !has(viewer, "time"));
            if (mode.config().on(BloodSetting.LIGHTS)) {
                script.until(warning, "the lights do not go out during the warning", () -> !viewer.sees.isEmpty())
                        .expect("the lights that are out can still be seen", () -> viewer.sees.values().stream().noneMatch(light -> light.getLightEmission() > 0))
                        .expect("they also go out for somebody who does not want anything to flash", () -> calm.sees.isEmpty());
            }
            begin(script).pause(20)
                    .expect("the lights do not come back", () -> viewer.sees.entrySet().stream().allMatch(light -> isThere((BlockPosition) light.getKey(), light.getValue())))
                    .until(SOON, "the clock does not come", () -> has(viewer, "clock") || has(viewer, "time"))
                    .expect("BetterHud is not told that there is a screen", () -> asked(viewer, "blood_hud").equals("true"))
                    .expect("the timer of the other modes is up as well", () -> asked(viewer, "mode_timer_active").equals("false"))
                    .during(WATCHED, () -> {
                        if (has(viewer, "time") || has(viewer, "time_red")) readable++;
                        if (!has(calm, "time") && !has(calm, "time_red")) late++;
                        look(calm);
                    })
                    .expect("the clock can be read for the wrong part of each second", () -> Math.abs(readable - WATCHED * mode.config().number(BloodSetting.REAL_TIME)) <= 2)
                    .expect("the clock cannot be read all the time by somebody who does not want anything to flash", () -> late == 0)
                    .expect("something flickers for somebody who does not want that", () -> pictures.size() == 1)
                    .until(600, "no words come up", () -> ScreenCheck.words(what -> on(viewer, what)) > 0);
            teleport(script);
            skip(script, Phase.CHASE).pause(2)
                    .expect("its health bar does not come with the chase", () -> on(viewer, "bar").equals("true") && on(calm, "bar").equals("true"))
                    .expect("the static is not at its strongest when the chase begins", () -> has(viewer, "static_3"))
                    .during(20, () -> bar.add(on(viewer, "bar_word")))
                    .expect("the words on its health bar do not change all the time", () -> bar.size() >= 20 / mode.config().whole(BloodSetting.BAR_TICKS) * 3 / 4)
                    .then(() -> mode.plugin().getModeManager().stopActiveMode())
                    .expect("the screen is still there after the end", () -> !has(viewer, "hud") && !has(calm, "hud"));
        }

        private void teleport(Script script) {
            int ticks = ScreenLook.of(mode.config()).teleportTicks();
            script.then(() -> {
                pictures.clear();
                mode.hud().teleport(viewer.player);
                mode.hud().teleport(calm.player);
            }).pause(1).during(ticks - 2, () -> {
                if (!has(viewer, "giant") || !has(viewer, "screen") && !has(viewer, "veil")) gone++;
                look(calm);
            })
                    .expect("its picture does not stay up while it teleports", () -> gone == 0)
                    .expect("its teleport flickers for somebody who does not want that", () -> pictures.size() == 1)
                    .expect("the teleport cannot be heard", () -> heard(viewer, Text.TELEPORT) && heard(calm, Text.TELEPORT))
                    .until(5, "the pictures of its teleport stay", () -> !has(viewer, "screen") && !has(viewer, "veil"))
                    .expect("it does not laugh when it is there", () -> heard(viewer, Text.LAUGH) && heard(calm, Text.LAUGH));
        }

        private void look(StandIn who) {
            pictures.add(String.join(" ", Stream.of("static_1", "static_2", "static_3", "noise_1", "title", "fill", "screen", "veil", "edges",
                    "giant", "screen_word", "black").map(what -> on(who, what)).toList()));
        }

        private boolean isThere(BlockPosition at, BlockData light) {
            return home.getWorld().getBlockData(at.blockX(), at.blockY(), at.blockZ()).equals(light);
        }
    }

    /** What works in a night and what does not. */
    static final class Rules extends Night {
        /** What they have of night vision when it begins, and what they drink later on, in ticks. */
        private static final int HAD = 2400, DRUNK = 6000;
        private StandIn trickster;
        private World world;

        Rules() {
            super("No commands, pearls, portals, elytra or night vision");
        }

        @Override
        List<StandIn> cast() {
            world = home.getWorld();
            trickster = new StandIn("Trickster", home);
            trickster.player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, HAD, 0));
            return List.of(trickster);
        }

        @Override
        void write(Script script) {
            script.pause(SECOND).expect("they lose their night vision before the first song begins", () -> trickster.player.hasPotionEffect(PotionEffectType.NIGHT_VISION));
            begin(script).until(SOON, "they still see in the dark when the first song begins", () -> !trickster.player.hasPotionEffect(PotionEffectType.NIGHT_VISION))
                    .then(this::commands).then(this::travel).then(this::elytra).then(this::monsters).then(this::potions)
                    .then(() -> mode.plugin().getModeManager().stopActiveMode())
                    .expect("what they had of night vision does not come back in the end", () -> {
                        PotionEffect back = trickster.player.getPotionEffect(PotionEffectType.NIGHT_VISION);
                        return back != null && back.getDuration() == DRUNK;
                    });
        }

        private void potions() {
            expect("a potion of night vision", false, gets(PotionEffectType.NIGHT_VISION, DRUNK, Cause.POTION_DRINK));
            expect("night vision that something gives them all the time", false, gets(PotionEffectType.NIGHT_VISION, 2 * DRUNK, Cause.PLUGIN));
            expect("a potion of swiftness", true, gets(PotionEffectType.SPEED, DRUNK, Cause.POTION_DRINK));
        }

        private EntityPotionEffectEvent gets(PotionEffectType what, int ticks, Cause why) {
            return new EntityPotionEffectEvent(trickster.player, null, new PotionEffect(what, ticks, 0), why, Action.ADDED, false);
        }

        private ModeConfig rules() {
            return mode.getModeConfig();
        }

        private void commands() {
            List<String> allowed = rules().getAllowedCommands();
            for (String line : allowed) expect("/" + line, true, typed("/" + line + " something"));
            if (allowed.isEmpty()) return;
            for (String line : List.of("home", "spawn", "shop", "tpa somebody", "back", "cc modes")) {
                String word = line.split(" ")[0];
                if (allowed.contains(word)) continue;
                expect("/" + line, false, typed("/" + line));
                expect("/essentials:" + line, false, typed("/essentials:" + line));
            }
        }

        private PlayerCommandPreprocessEvent typed(String line) {
            return new PlayerCommandPreprocessEvent(trickster.player, line, new HashSet<>());
        }

        private void travel() {
            if (rules().isTravelAllowed()) return;
            Player player = trickster.player;
            Location here = trickster.at(), there = here.clone().add(20, 0, 0);
            expect("an ender pearl", false, thrown(Material.ENDER_PEARL, EnderPearl.class));
            expect("a wind charge", false, thrown(Material.WIND_CHARGE, WindCharge.class));
            expect("a snowball", true, thrown(Material.SNOWBALL, Snowball.class));
            for (TeleportCause cause : List.of(TeleportCause.ENDER_PEARL, TeleportCause.CONSUMABLE_EFFECT, TeleportCause.NETHER_PORTAL,
                    TeleportCause.END_PORTAL, TeleportCause.END_GATEWAY)) {
                expect("a teleport by " + cause, false, new PlayerTeleportEvent(player, here, there, cause));
            }
            expect("being moved by the mode itself", true, new PlayerTeleportEvent(player, here, there, TeleportCause.PLUGIN));
            expect("a nether portal", false, new PlayerPortalEvent(player, here, there, TeleportCause.NETHER_PORTAL));
            expect("a trident with riptide", false, new PlayerRiptideEvent(player, new ItemStack(Material.TRIDENT), new Vector(0, 1, 0)));
            expect("a happy ghast", false, new EntityMountEvent(player, world.createEntity(here, HappyGhast.class)));
            expect("a horse", true, new EntityMountEvent(player, world.createEntity(here, Horse.class)));
        }

        private PlayerLaunchProjectileEvent thrown(Material item, Class<? extends org.bukkit.entity.Projectile> what) {
            return new PlayerLaunchProjectileEvent(trickster.player, new ItemStack(item), world.createEntity(trickster.at(), what));
        }

        private void elytra() {
            if (!rules().isElytraAllowed()) expect("an elytra", false, new EntityToggleGlideEvent(trickster.player, true));
        }

        private void monsters() {
            if (!mode.config().on(BloodSetting.NO_MONSTERS)) return;
            expect("a zombie that turns up by itself", false, new CreatureSpawnEvent(world.createEntity(trickster.at(), Zombie.class), SpawnReason.NATURAL));
            expect("a zombie from an egg", true, new CreatureSpawnEvent(world.createEntity(trickster.at(), Zombie.class), SpawnReason.SPAWNER_EGG));
        }
    }

    /** Who takes part, who only watches, and who has survived. */
    static final class ComingAndGoing extends Night {
        private StandIn stays, helps, quits, dies, late, tooLate, traveller;
        private Entity watched;

        ComingAndGoing() {
            super("Logging out, dying and coming in late");
        }

        @Override
        List<StandIn> cast() {
            stays = new StandIn("Stayer", home);
            helps = new StandIn("Helper", place(3, 0, 0));
            quits = new StandIn("Quitter", place(0, 0, 3));
            dies = new StandIn("Unlucky", place(-3, 0, 0));
            late = new StandIn("Latecomer", place(0, 0, -3));
            tooLate = new StandIn("Toolate", place(2, 0, -3));
            World other = Bukkit.getWorlds().stream().filter(world -> !world.equals(home.getWorld())).findFirst().orElse(null);
            traveller = other == null ? null : new StandIn("Traveller", other.getSpawnLocation());
            return List.of(stays, helps, quits, dies);
        }

        @Override
        void write(Script script) {
            int grace = mode.config().ticks(BloodSetting.GRACE);
            begin(script).then(() -> {
                test.leave(quits);
                test.kill(dies);
                test.enter(late);
            }).expect("whoever logs out has still survived", () -> !mode.hasSurvived(quits.player))
                    .expect("whoever dies has still survived", () -> !mode.hasSurvived(dies.player) && !mode.isPlaying(dies.player))
                    .pause(10)
                    .then(() -> test.enter(quits))
                    .pause(ARRIVED)
                    .expect("whoever comes back after logging out does not just watch", () -> watches(quits))
                    .expect("whoever comes in while it still searches does not take part", () -> mode.isPlaying(late.player))
                    .expect("whoever comes in late is not safe at first", () -> grace < ARRIVED + 20 || mode.isSafe(late.player));
            if (mode.getModeConfig().isWatchingPlayersOnly()) {
                script.expect("whoever is dead does not watch a player", () -> watches(dies))
                        .expect("whoever watches has another screen than the one they watch", () -> NightScreen.NOTHING.keySet().stream()
                                .allMatch(what -> on(dies, what).equals(mode.hud().value(dies.player.getSpectatorTarget().getUniqueId(), what))))
                        .then(() -> {
                            watched = dies.player.getSpectatorTarget();
                            test.show(new PlayerStopSpectatingEntityEvent(dies.player, watched));
                        })
                        .pause(3)
                        .expect("sneaking does not go on to the next player", () -> watches(dies) && !dies.player.getSpectatorTarget().equals(watched));
            }
            if (traveller != null) travel(script);
            script.until(grace + SOON, "whoever comes in late is safe for too long", () -> !mode.isSafe(late.player));
            skip(script, Phase.CHASE).then(() -> test.enter(tooLate))
                    .pause(ARRIVED)
                    .expect("whoever comes in during the chase does not just watch", () -> watches(tooLate))
                    .expect("they are not told why", () -> !tooLate.told.isEmpty())
                    .then(() -> {
                        stays.player.setGameMode(GameMode.CREATIVE);
                        test.leave(helps);
                        test.kill(late);
                        if (traveller != null) test.kill(traveller);
                    })
                    .pause(mode.config().ticks(BloodSetting.ALONE) + 20)
                    .expect("the night ends although somebody in creative still looks on", () -> mode.isActive() && !mode.isPlaying(stays.player))
                    .then(() -> {
                        stays.player.setGameMode(GameMode.SURVIVAL);
                        test.kill(stays);
                    })
                    .pause(10)
                    .expect("the night ends at once when nobody is left", () -> mode.isActive())
                    .until(mode.config().ticks(BloodSetting.ALONE) + SOON, "the night goes on with nobody left", () -> !mode.isActive())
                    .expect("somebody has survived", () -> Stream.of(stays, helps, quits, dies, late, tooLate)
                            .noneMatch(who -> mode.hasSurvived(who.player)));
        }

        /** Somebody from another world is brought in, and cannot get out again. */
        private void travel(Script script) {
            if (!mode.config().on(BloodSetting.BRING)) {
                traveller = null;
                return;
            }
            Location outside = traveller.at();
            script.then(() -> test.enter(traveller))
                    .until(ARRIVED + 20, "nobody is brought in from another world", () -> traveller.at().getWorld().equals(home.getWorld()))
                    .then(() -> test.cross(traveller, traveller.at()))
                    .pause(2)
                    .expect("whoever was brought in does not take part", () -> mode.isPlaying(traveller.player));
            if (mode.getModeConfig().isWorldChangeAllowed()) return;
            script.then(() -> test.cross(traveller, outside))
                    .pause(2)
                    .expect("they can leave the world", () -> traveller.at().getWorld().equals(home.getWorld()));
        }
    }

    /** What nobody sees in a night that is played fast: one of its hands is made of many parts, and all of them have to go again. */
    static final class OneHand extends Night {
        private static final double AROUND = 12;
        private StandIn stands;

        OneHand() {
            super("One of its hands comes out of the ground and goes back into it");
        }

        @Override
        boolean leads() {
            return true;
        }

        @Override
        List<StandIn> cast() {
            return List.of(stands = new StandIn("Stander", home));
        }

        private int parts() {
            return home.getWorld().getNearbyEntitiesByType(BlockDisplay.class, stands.at(), AROUND, one -> one.getScoreboardTags().contains(BuriedHand.TAG)).size();
        }

        @Override
        void write(Script script) {
            // Staff can have it scratch for longer than usual
            int most = 15 * SECOND, parts = BuriedHand.hand(0).size();
            begin(script);
            skip(script, Phase.CHASE).then(() -> mode.strikes().grab(stands.player))
                    .until(most, () -> "its hand is not there, only " + parts() + " of " + parts + " parts of it", () -> parts() == parts)
                    .expect("it cannot be heard under the ground", () -> heard(stands, Text.SCRATCHES))
                    .expect("it hits them before they see it", () -> !wasHit(stands, 0))
                    .until(SECOND, "it does not hit whoever stays there", () -> wasHit(stands, 0))
                    .expect("its hand is gone too soon", () -> parts() == parts)
                    .until(3 * SECOND, () -> parts() + " parts of its hand are still there", () -> parts() == 0);
        }
    }

    /** Staff stop it in the middle, with half a house torn down. */
    static final class Stopped extends Night {
        private StandIn builder;

        Stopped() {
            super("Stopped in the middle, everything comes back");
        }

        @Override
        List<StandIn> cast() {
            return List.of(builder = new StandIn("Builder", home));
        }

        @Override
        void write(Script script) {
            begin(script).then(() -> {
                hut(builder, x, y, z);
                test.build(builder, x + 3, y, z, Material.CHEST);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dy = -3; dy < 3; dy++) tear(x + dx, y + dy, z + dz);
                    }
                }
                tear(x + 3, y, z);
                // Where there was a hole somebody builds, and that is torn down as well
                tear(x - 4, y - 1, z);
                test.build(builder, x - 4, y - 1, z, Material.STONE_BRICKS);
                tear(x - 4, y - 1, z);
                // Something in the place of what was torn down, and one block the builder takes away again
                test.build(builder, x, y, z, Material.GLASS);
                test.build(builder, x - 3, y, z, Material.DIRT);
                test.dig(builder, x - 3, y, z);
            }).pause(20)
                    .expect("a chest was broken", () -> home.getWorld().getType(x + 3, y, z) == Material.CHEST)
                    .expect("the hut is still there", () -> home.getWorld().getType(x + 1, y, z + 1).isAir())
                    .expect("what was built in the hole is still there", () -> home.getWorld().getType(x - 4, y - 1, z).isAir())
                    .then(() -> mode.plugin().getModeManager().stopActiveMode())
                    .expect("it does not stop", () -> !mode.isActive() && plays(null));
        }
    }
}
