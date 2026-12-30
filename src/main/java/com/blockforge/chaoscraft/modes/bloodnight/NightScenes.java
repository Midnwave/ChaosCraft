package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.mode.ModeConfig;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import net.minecraft.core.BlockPos;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.WindCharge;
import org.bukkit.entity.Zombie;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** The night itself: its parts, what players may do in it, who takes part, and that all of it is put back. */
final class NightScenes {
    private static final String PART = "night";
    /** Ticks until something that was asked for has to be there. */
    private static final int SOON = 60;
    /** Until somebody who has come in has loaded everything, or has seen that they are dead. */
    private static final int ARRIVED = 60;

    private NightScenes() {}

    /** What these scenes share. */
    private abstract static class Night extends Scene {
        Night(String title) {
            super(PART, title, false);
        }

        /** Goes on to the first song. */
        final Script begin(Script script) {
            return script.then(() -> mode.skipTo(Phase.STEALTH))
                    .until(SOON, "the first song did not begin after the warning", () -> mode.phase() == Phase.STEALTH);
        }

        final Script skip(Script script, Phase to) {
            return script.until(SOON, "the timer did not start", () -> mode.plugin().getModeTimer().isRunning())
                    .then(() -> mode.skipTo(to))
                    .until(SOON + mode.config().ticks(BloodSetting.SILENCE), "the night did not go on to: " + to, () -> mode.phase() == to);
        }

        final boolean plays(Text song) {
            String wanted = song == null ? "" : mode.config().text(song);
            return Objects.equals(wanted.isBlank() ? null : wanted, mode.plugin().getMusicManager().getCurrentSoundId());
        }

        final boolean heard(StandIn who, Text sound) {
            String wanted = mode.config().text(sound);
            return wanted.isBlank() || who.heard.contains(wanted);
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
        private Location home;

        WholeNight() {
            super("The night goes from the warning to its end");
        }

        @Override
        List<StandIn> cast(Location home) {
            this.home = home;
            return List.of(sleeper = new StandIn("Sleeper", home));
        }

        @Override
        void write(Script script) {
            int x = home.getBlockX(), y = home.getBlockY(), z = home.getBlockZ();
            script.expect("it does not begin with the warning", () -> mode.phase() == Phase.WARNING && mode.isPreparing())
                    .expect("the warning cannot be heard", () -> heard(sleeper, Text.WARNING))
                    .expect("they can be hurt during the warning", () -> mode.isSafe(sleeper.player))
                    .expect("the start commands are not told how long the warning is", () -> !mode.placeholder("warning_ticks").equals("0"))
                    .pause(40)
                    .expect("the warning is over too soon", () -> mode.phase() == Phase.WARNING)
                    .expect("it is not midnight", () -> Math.abs(home.getWorld().getTime() - 18_000) < 40)
                    .then(() -> hut(sleeper, x, y, z));
            begin(script).expect("the wrong song plays while it looks for players", () -> plays(Text.STEALTH_SONG))
                    .expect("they are still safe", () -> !mode.isSafe(sleeper.player))
                    .expect("they do not take part", () -> mode.isPlaying(sleeper.player))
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

    /** What works in a night and what does not. */
    static final class Rules extends Night {
        private StandIn trickster;
        private World world;

        Rules() {
            super("No commands, pearls, portals or elytra");
        }

        @Override
        List<StandIn> cast(Location home) {
            world = home.getWorld();
            return List.of(trickster = new StandIn("Trickster", home));
        }

        @Override
        void write(Script script) {
            begin(script).then(this::commands).then(this::travel).then(this::elytra).then(this::monsters);
        }

        private ModeConfig rules() {
            return mode.getModeConfig();
        }

        /** Shows it, and complains when the mode did not do with it what it should. */
        private <E extends Event & Cancellable> void expect(String what, boolean works, E event) {
            if (test.show(event).isCancelled() == works) test.problem(what + (works ? " does not work" : " works"));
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
        private Location home;
        private Entity watched;

        ComingAndGoing() {
            super("Logging out, dying and coming in late");
        }

        @Override
        List<StandIn> cast(Location home) {
            this.home = home;
            stays = new StandIn("Stayer", home);
            helps = new StandIn("Helper", home.clone().add(3, 0, 0));
            quits = new StandIn("Quitter", home.clone().add(0, 0, 3));
            dies = new StandIn("Unlucky", home.clone().add(-3, 0, 0));
            late = new StandIn("Latecomer", home.clone().add(0, 0, -3));
            tooLate = new StandIn("Toolate", home.clone().add(2, 0, -3));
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
                        test.kill(stays);
                        test.leave(helps);
                        test.kill(late);
                        if (traveller != null) test.kill(traveller);
                    })
                    .pause(10)
                    .expect("the night ends at once when nobody is left", () -> mode.isActive())
                    .until(mode.config().ticks(BloodSetting.ALONE) + SOON, "the night goes on with nobody left", () -> !mode.isActive())
                    .expect("somebody has survived", () -> java.util.stream.Stream.of(stays, helps, quits, dies, late, tooLate)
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

    /** Staff stop it in the middle, with half a house torn down. */
    static final class Stopped extends Night {
        private StandIn builder;
        private Location home;

        Stopped() {
            super("Stopped in the middle, everything comes back");
        }

        @Override
        List<StandIn> cast(Location home) {
            this.home = home;
            return List.of(builder = new StandIn("Builder", home));
        }

        @Override
        void write(Script script) {
            int x = home.getBlockX(), y = home.getBlockY(), z = home.getBlockZ();
            begin(script).then(() -> {
                hut(builder, x, y, z);
                test.build(builder, x + 3, y, z, Material.CHEST);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dy = -3; dy < 3; dy++) tear(x + dx, y + dy, z + dz);
                    }
                }
                tear(x + 3, y, z);
                // Something in the place of what was torn down, and one block the builder takes away again
                test.build(builder, x, y, z, Material.GLASS);
                test.build(builder, x - 3, y, z, Material.DIRT);
                test.dig(builder, x - 3, y, z);
            }).pause(20)
                    .expect("a chest was broken", () -> home.getWorld().getType(x + 3, y, z) == Material.CHEST)
                    .expect("the hut is still there", () -> home.getWorld().getType(x + 1, y, z + 1).isAir())
                    .then(() -> mode.plugin().getModeManager().stopActiveMode())
                    .expect("it does not stop", () -> !mode.isActive() && plays(null));
        }
    }
}
