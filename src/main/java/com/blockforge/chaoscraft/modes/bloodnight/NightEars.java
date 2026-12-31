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
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Listens to what players do during the first song, so that the giant can hear it. Only registered for as long as a night lasts. */
final class NightEars implements Listener {
    /**
     * Something players do that can be heard.
     *
     * @param loud  from how far away, next to the loudest of its kind
     * @param tells how sure the giant can be after that, from 0 to 1
     * @param trace what it leaves behind, or null
     */
    private record Sound(Sense why, BloodSetting loud, BloodSetting tells, Kind trace) {}

    /** The game itself knows best what makes a noise: it lets sculk sensors know about all of this. */
    private static final Map<GameEvent, Sound> SOUNDS = Map.ofEntries(
            Map.entry(GameEvent.SPLASH, new Sound(Sense.STEPS, BloodSetting.SPLASH_HEARD, BloodSetting.SPLASH_TELLS, null)),
            Map.entry(GameEvent.BLOCK_DESTROY, new Sound(Sense.BLOCKS, BloodSetting.BREAKING_HEARD, BloodSetting.BREAKING_TELLS, Kind.BLOCK)),
            Map.entry(GameEvent.BLOCK_PLACE, new Sound(Sense.BLOCKS, BloodSetting.PLACING_HEARD, BloodSetting.PLACING_TELLS, Kind.BLOCK)),
            Map.entry(GameEvent.FLUID_PLACE, new Sound(Sense.BLOCKS, BloodSetting.POURING_HEARD, BloodSetting.POURING_TELLS, Kind.BLOCK)),
            Map.entry(GameEvent.BLOCK_OPEN, new Sound(Sense.BLOCKS, BloodSetting.DOORS_HEARD, BloodSetting.DOORS_TELLS, Kind.DOOR)),
            Map.entry(GameEvent.BLOCK_CLOSE, new Sound(Sense.BLOCKS, BloodSetting.DOORS_HEARD, BloodSetting.DOORS_TELLS, null)),
            Map.entry(GameEvent.CONTAINER_OPEN, new Sound(Sense.BLOCKS, BloodSetting.CHESTS_HEARD, BloodSetting.CHESTS_TELLS, Kind.CHEST)),
            Map.entry(GameEvent.CONTAINER_CLOSE, new Sound(Sense.BLOCKS, BloodSetting.CHESTS_HEARD, BloodSetting.CHESTS_TELLS, null)),
            Map.entry(GameEvent.BLOCK_ACTIVATE, new Sound(Sense.BLOCKS, BloodSetting.BUTTONS_HEARD, BloodSetting.BUTTONS_TELLS, null)),
            Map.entry(GameEvent.EAT, new Sound(Sense.BLOCKS, BloodSetting.EATING_HEARD, BloodSetting.EATING_TELLS, null)),
            Map.entry(GameEvent.DRINK, new Sound(Sense.BLOCKS, BloodSetting.EATING_HEARD, BloodSetting.EATING_TELLS, null)));

    /** What players type to tell only one other player something. */
    private static final Set<String> WHISPERS = Set.of("msg", "tell", "w", "whisper", "r", "reply", "m", "message", "t", "pm", "dm");

    private final BloodNightMode mode;

    NightEars(BloodNightMode mode) {
        this.mode = mode;
    }

    private double number(BloodSetting setting) {
        return mode.config().number(setting);
    }

    /** What it knows right now, or null when it is not looking for anybody. */
    private Stealth stealth() {
        return mode.phase() == Phase.STEALTH ? mode.stealth() : null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onNoise(GenericGameEvent event) {
        if (stealth() == null || !event.getLocation().getWorld().equals(mode.world())) return;
        if (event.getEvent() == GameEvent.EXPLODE && event.getEntity() instanceof TNTPrimed tnt && tnt.getSource() instanceof Player by) stealth().lure(by, "explosion", event.getLocation(), number(BloodSetting.LURE_BANG));
        if (!(event.getEntity() instanceof Player player)) return;
        Sound sound = SOUNDS.get(event.getEvent());
        if (event.getEvent() == GameEvent.HIT_GROUND) {
            double fell = player.getFallDistance(), downhill = number(BloodSetting.LANDING_FROM);
            if (player.isSneaking() || fell < downhill) return;
            double loud = number(BloodSetting.LANDING_HEARD) * landing(fell - downhill, number(BloodSetting.LANDING_DEEP) - downhill, number(BloodSetting.LANDING_TIMES));
            stealth().noise(player, Sense.STEPS, loud, number(BloodSetting.LANDING_TELLS));
        } else if (sound != null) {
            stealth().noise(player, sound.why, number(sound.loud) * (player.isSneaking() ? number(BloodSetting.QUIETER) : 1), number(sound.tells));
            if (sound.trace != null) stealth().trace(player, sound.trace, middle(event.getLocation()));
        } else if (event.getEvent() == GameEvent.NOTE_BLOCK_PLAY) {
            stealth().lure(player, "music", event.getLocation(), number(BloodSetting.LURE_MUSIC));
        }
    }

    /** From how many times as far a landing is heard. @param fell so many blocks more than just walking downhill @param deep and after so many it is as loud as it gets @param times how loud that is */
    static double landing(double fell, double deep, double times) {
        return 1 + (times - 1) * Math.min(1, fell / Math.max(0.01, deep));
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
        if (stealth() != null) stealth().noise(player, Sense.CHAT, 1, number(BloodSetting.CHAT_TELLS));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWhisper(PlayerCommandPreprocessEvent event) {
        if (stealth() != null && isWhisper(event.getMessage())) stealth().whisper(event.getPlayer());
    }

    /** Does that tell only one other player something? @param typed all of it, with the slash */
    static boolean isWhisper(String typed) {
        String[] words = typed.trim().split("\\s+", 2);
        if (words.length < 2 || !words[0].startsWith("/")) return false;
        String name = words[0].substring(Math.max(1, words[0].lastIndexOf(':') + 1)).toLowerCase(Locale.ROOT);
        return WHISPERS.contains(name);
    }

    // ---- What takes a while, and what is left of it ----

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDig(BlockDamageEvent event) {
        // What breaks at once is only heard then
        if (stealth() != null) stealth().dig(event.getPlayer(), !event.getInstaBreak());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDigNoMore(BlockDamageAbortEvent event) {
        if (stealth() != null) stealth().dig(event.getPlayer(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(BlockBreakEvent event) {
        if (stealth() != null) stealth().dig(event.getPlayer(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (stealth() != null) stealth().drop(event.getPlayer(), event.getItemDrop());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLand(ProjectileHitEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player player) || stealth() == null) return;
        Location at = event.getEntity().getLocation(), from = event.getEntity().getOrigin();
        if (!at.getWorld().equals(mode.world())) return;
        if (event.getEntity() instanceof AbstractArrow) stealth().arrow(player, from == null ? player.getLocation() : from, at);
        else if (event.getEntity() instanceof ThrowableProjectile) stealth().lure(player, "something thrown", at, number(BloodSetting.LURE_THROWN));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRing(BellRingEvent event) {
        if (event.getEntity() instanceof Player player && stealth() != null) stealth().lure(player, "bell", event.getBlock().getLocation(), number(BloodSetting.LURE_BELL));
    }

    /** Somebody puts a disc into a jukebox. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDisc(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || block.getType() != Material.JUKEBOX || stealth() == null) return;
        if (event.useInteractedBlock() == PlayerInteractEvent.Result.DENY || event.getItem() == null || !event.getItem().getType().isRecord()) return;
        // There is one in it already, and that only comes out
        if (block.getBlockData() instanceof Jukebox jukebox && jukebox.hasRecord()) return;
        stealth().lure(event.getPlayer(), "music", block.getLocation(), number(BloodSetting.LURE_MUSIC));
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
