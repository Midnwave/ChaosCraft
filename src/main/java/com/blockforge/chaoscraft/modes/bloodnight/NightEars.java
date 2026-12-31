package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Traces.Kind;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Jukebox;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.ThrowableProjectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BellRingEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Map;

/** Listens to what players do during the first song, so that the giant can hear it. Only registered for as long as a night lasts. */
final class NightEars implements Listener {
    /**
     * Something players do that can be heard.
     *
     * @param loud  from how far away, next to the loudest of its kind
     * @param tells how sure the giant can be after that, from 0 to 1
     * @param trace what it leaves behind, or null
     */
    private record Sound(Sense why, double loud, double tells, Kind trace) {}

    /** The game itself knows best what makes a noise: it lets sculk sensors know about all of this. */
    private static final Map<GameEvent, Sound> SOUNDS = Map.ofEntries(
            Map.entry(GameEvent.SPLASH, new Sound(Sense.STEPS, 1, 0.8, null)),
            Map.entry(GameEvent.BLOCK_DESTROY, new Sound(Sense.BLOCKS, 1, 1, Kind.BLOCK)),
            Map.entry(GameEvent.BLOCK_PLACE, new Sound(Sense.BLOCKS, 0.66, 0.8, Kind.BLOCK)),
            Map.entry(GameEvent.FLUID_PLACE, new Sound(Sense.BLOCKS, 0.66, 0.7, Kind.BLOCK)),
            Map.entry(GameEvent.BLOCK_OPEN, new Sound(Sense.BLOCKS, 0.6, 0.7, Kind.DOOR)),
            Map.entry(GameEvent.BLOCK_CLOSE, new Sound(Sense.BLOCKS, 0.6, 0.7, null)),
            Map.entry(GameEvent.CONTAINER_OPEN, new Sound(Sense.BLOCKS, 0.6, 0.7, Kind.CHEST)),
            Map.entry(GameEvent.CONTAINER_CLOSE, new Sound(Sense.BLOCKS, 0.6, 0.7, null)),
            Map.entry(GameEvent.BLOCK_ACTIVATE, new Sound(Sense.BLOCKS, 0.5, 0.6, null)),
            Map.entry(GameEvent.EAT, new Sound(Sense.BLOCKS, 0.5, 0.6, null)),
            Map.entry(GameEvent.DRINK, new Sound(Sense.BLOCKS, 0.5, 0.6, null)));
    /** Whoever sneaks does all that more quietly, but not much. */
    private static final double SNEAKING = 0.5;
    /** Whoever falls less far than this only walks downhill, in blocks, while a jump is more. From so far up it can be heard from twice as far. */
    private static final double DOWNHILL = 1.1, HARD = 6;
    /** How much landing and talking tell. */
    private static final double LANDS = 0.8, TALKS = 0.9;
    /** From how far away it hears what players can lure it with, in blocks. */
    private static final double THROWN = 32, BELL = 64, MUSIC = 48, BANG = 128;

    private final BloodNightMode mode;

    NightEars(BloodNightMode mode) {
        this.mode = mode;
    }

    /** What it knows right now, or null when it is not looking for anybody. */
    private Stealth stealth() {
        return mode.phase() == Phase.STEALTH ? mode.stealth() : null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onNoise(GenericGameEvent event) {
        if (stealth() == null || !event.getLocation().getWorld().equals(mode.world())) return;
        if (event.getEvent() == GameEvent.EXPLODE && event.getEntity() instanceof TNTPrimed tnt && tnt.getSource() instanceof Player by) stealth().lure(by, "explosion", event.getLocation(), BANG);
        if (!(event.getEntity() instanceof Player player)) return;
        Sound sound = SOUNDS.get(event.getEvent());
        if (event.getEvent() == GameEvent.HIT_GROUND) {
            double fell = player.getFallDistance();
            if (!player.isSneaking() && fell >= DOWNHILL) stealth().noise(player, Sense.STEPS, 1 + Math.min(1, (fell - DOWNHILL) / (HARD - DOWNHILL)), LANDS);
        } else if (sound != null) {
            stealth().noise(player, sound.why, sound.loud * (player.isSneaking() ? SNEAKING : 1), sound.tells);
            if (sound.trace != null) stealth().trace(player, sound.trace, middle(event.getLocation()));
        } else if (event.getEvent() == GameEvent.NOTE_BLOCK_PLAY) {
            stealth().lure(player, "music", event.getLocation(), MUSIC);
        }
    }

    private static Location middle(Location at) {
        return new Location(at.getWorld(), at.getBlockX() + 0.5, at.getBlockY() + 0.5, at.getBlockZ() + 0.5);
    }

    /** Chat has a thread of its own. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (Bukkit.isPrimaryThread()) talks(player);
        else Bukkit.getScheduler().runTask(mode.plugin(), () -> talks(player));
    }

    private void talks(Player player) {
        if (stealth() != null) stealth().noise(player, Sense.CHAT, 1, TALKS);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLand(ProjectileHitEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player player) || stealth() == null) return;
        Location at = event.getEntity().getLocation(), from = event.getEntity().getOrigin();
        if (!at.getWorld().equals(mode.world())) return;
        if (event.getEntity() instanceof AbstractArrow) stealth().arrow(player, from == null ? player.getLocation() : from, at);
        else if (event.getEntity() instanceof ThrowableProjectile) stealth().lure(player, "something thrown", at, THROWN);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRing(BellRingEvent event) {
        if (event.getEntity() instanceof Player player && stealth() != null) stealth().lure(player, "bell", event.getBlock().getLocation(), BELL);
    }

    /** Somebody puts a disc into a jukebox. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDisc(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || block.getType() != Material.JUKEBOX || stealth() == null) return;
        if (event.useInteractedBlock() == PlayerInteractEvent.Result.DENY || event.getItem() == null || !event.getItem().getType().isRecord()) return;
        // There is one in it already, and that only comes out
        if (block.getBlockData() instanceof Jukebox jukebox && jukebox.hasRecord()) return;
        stealth().lure(event.getPlayer(), "music", block.getLocation(), MUSIC);
    }

    // ---- Hearts and eyes ----

    @EventHandler
    public void onTouch(PlayerInteractEntityEvent event) {
        // It comes once for each hand
        if (event.getHand() == EquipmentSlot.HAND && mode.stealth() != null && mode.stealth().touched(event.getPlayer(), event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler
    public void onHit(PrePlayerAttackEntityEvent event) {
        if (mode.stealth() != null && mode.stealth().touched(event.getPlayer(), event.getAttacked())) event.setCancelled(true);
    }
}
