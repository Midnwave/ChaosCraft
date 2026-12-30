package com.blockforge.chaoscraft.api.mode;

import com.destroystokyo.paper.event.player.PlayerStartSpectatingEntityEvent;
import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lets whoever is out of a round look on through the eyes of those who are still in it, and nowhere else.
 * Sneaking takes them to the next player, and so does picking one from the spectator menu. With nobody left
 * to look at they stay where they are.
 */
final class Watching implements Listener {
    /** Sneaking is told again every tick for as long as the key is held. */
    private static final int SWITCH_PAUSE = 8;
    /** By now their game knows the player they were taken to, which it has to before it can look through their eyes. */
    private static final int TELL_AGAIN = 10;
    /** The menu takes them right to a player. */
    private static final double SAME_PLACE = 3;

    private static final class Seat {
        final Player viewer;
        Player at;
        int since, switched;

        Seat(Player viewer) {
            this.viewer = viewer;
        }
    }

    private final Map<UUID, Seat> seats = new HashMap<>();
    /** Everyone who can be looked at. Our own list, as it is asked about nobody too and a fixed one does not take that. */
    private final List<Player> playing = new ArrayList<>();
    private int age;
    /** It is us who move a camera right now. */
    private boolean ours;

    void add(Player viewer) {
        seats.put(viewer.getUniqueId(), new Seat(viewer));
    }

    void remove(Player viewer) {
        seats.remove(viewer.getUniqueId());
    }

    void clear() {
        seats.clear();
        playing.clear();
    }

    /** @param all everyone who is still in the round */
    void tick(List<Player> all) {
        age++;
        playing.clear();
        playing.addAll(all);
        for (Seat seat : seats.values()) {
            if (!seat.viewer.isOnline() || seat.viewer.isDead() || seat.viewer.getGameMode() != GameMode.SPECTATOR) continue;
            if (!playing.contains(seat.at)) look(seat, next(playing, seat.at));
            else if (!seat.at.equals(seat.viewer.getSpectatorTarget())) look(seat, seat.at);
            else if (age - seat.since == TELL_AGAIN) tellAgain(seat);
        }
    }

    private void look(Seat seat, Player at) {
        if (at == null && seat.at == null) return;
        seat.at = at;
        seat.since = age;
        ours = true;
        try {
            seat.viewer.setSpectatorTarget(at);
        } finally {
            ours = false;
        }
    }

    private static void tellAgain(Seat seat) {
        if (seat.viewer instanceof CraftPlayer viewer && seat.at instanceof CraftPlayer at) {
            viewer.getHandle().connection.send(new ClientboundSetCameraPacket(at.getHandle()));
        }
    }

    /** The one after this in the list, or null when there is nobody. */
    static <T> T next(List<T> all, T now) {
        return all.isEmpty() ? null : all.get((all.indexOf(now) + 1) % all.size());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStop(PlayerStopSpectatingEntityEvent event) {
        Seat seat = seats.get(event.getPlayer().getUniqueId());
        if (seat == null || ours) return;
        event.setCancelled(true);
        if (age - seat.switched < SWITCH_PAUSE) return;
        seat.switched = age;
        // The next tick finds them looking at somebody else than they should
        seat.at = next(playing, seat.at);
        seat.since = age;
    }

    /** They hit somebody to look through their eyes. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStart(PlayerStartSpectatingEntityEvent event) {
        Seat seat = seats.get(event.getPlayer().getUniqueId());
        if (seat == null || ours) return;
        event.setCancelled(true);
        if (event.getNewSpectatorTarget() instanceof Player other && playing.contains(other)) seat.at = other;
    }

    /** They picked somebody from the spectator menu. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Seat seat = seats.get(event.getPlayer().getUniqueId());
        if (seat == null || ours || event.getCause() != PlayerTeleportEvent.TeleportCause.SPECTATE) return;
        event.setCancelled(true);
        Location to = event.getTo();
        for (Player other : playing) {
            Location there = other.getLocation();
            if (there.getWorld().equals(to.getWorld()) && there.distanceSquared(to) < SAME_PLACE * SAME_PLACE) seat.at = other;
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Seat seat = seats.get(event.getPlayer().getUniqueId());
        if (seat == null || !event.hasChangedPosition() || event.getPlayer().getSpectatorTarget() != null) return;
        Location still = event.getFrom().clone();
        still.setYaw(event.getTo().getYaw());
        still.setPitch(event.getTo().getPitch());
        event.setTo(still);
    }
}
