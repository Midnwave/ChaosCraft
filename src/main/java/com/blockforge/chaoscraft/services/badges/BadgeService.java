package com.blockforge.chaoscraft.services.badges;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.dodge.DodgeMode;
import com.blockforge.chaoscraft.api.dodge.ModeDamage;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.mode.ModeTitles;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** Who earns which badge and when, and how everyone hears about it. */
public final class BadgeService {

    /**
     * Someone who has a badge.
     *
     * @param name what they were called when last here, or null
     * @param by   who gave it to them, or null when they earned it
     */
    public record Holder(UUID id, String name, long since, String by) {}

    /** The badge pictures in packs.yml, and the file it sends. */
    private static final String PACK = "badges";
    private static final String PACK_FILE = "badges-pack.zip";
    /** News waits this many seconds after a round, so it comes after the results. */
    private static final int AFTER_ROUND = 14;

    private final ChaosCraftPlugin plugin;
    private final BadgeIcons icons;
    private final BadgeStore store;
    private final BadgeRecords records;
    private final Map<UUID, BadgeRecords.Shelf> shelves = new ConcurrentHashMap<>();
    /** Counts that are not in the database yet, by player. */
    private final Map<UUID, Set<String>> unsaved = new HashMap<>();
    private final BukkitTask clock;
    private boolean freshList;

    private AbstractMode mode;
    private RoundTally round;
    private int second;
    private int quietUntil;

    public BadgeService(ChaosCraftPlugin plugin) throws IOException, SQLException {
        this.plugin = plugin;
        this.icons = BadgeIcons.read();
        this.store = new BadgeStore(plugin.getDataFolder(), plugin.getLogger(), icons, ZoneId.systemDefault());
        this.records = new BadgeRecords(new File(plugin.getDataFolder(), "data/badges.db"), plugin.getLogger());
        if (records.players() == 0) {
            // The first time: everyone who has ever been here counts
            for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
                if (player.getName() != null) records.seen(player.getUniqueId(), player.getName());
            }
        }
        plugin.getChaosDamage().whenHit(this::wasHit);
        this.clock = Bukkit.getScheduler().runTaskTimer(plugin, this::everySecond, 20L, 20L);
    }

    /** Reads badges.yml and puts the picture pack where the pack list can send it from. */
    public void reload() {
        freshList |= store.load();
        try (InputStream in = getClass().getResourceAsStream("/badges/pack.zip")) {
            if (in == null) throw new IOException("it is not in the jar");
            byte[] pack = in.readAllBytes();
            Path file = plugin.getDataFolder().toPath().resolve(PACK_FILE);
            if (Files.exists(file) && Arrays.equals(Files.readAllBytes(file), pack)) return;
            Path half = file.resolveSibling(PACK_FILE + ".new");
            Files.write(half, pack);
            Files.move(half, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            plugin.getLogger().warning("[Badges] The badge pictures could not be written: " + e.getMessage());
        }
    }

    /** Adds the pictures to the resource packs, only when the badge list is new: after that it is up to staff. */
    public void addPack() {
        if (!freshList) return;
        freshList = false;
        if (plugin.getPackService().has(PACK)) return;
        try {
            String problem = plugin.getPackService().add(PACK, "", "",
                    plugin.getDataFolder().getName() + "/" + PACK_FILE);
            if (problem != null) plugin.getLogger().warning("[Badges] The pictures are not in packs.yml: " + problem);
        } catch (IOException e) {
            plugin.getLogger().warning("[Badges] The pictures are not in packs.yml: " + e.getMessage());
        }
    }

    public void shutdown() {
        clock.cancel();
        Set.copyOf(unsaved.keySet()).forEach(this::saveCounts);
        records.close();
    }

    public BadgeStore store() {
        return store;
    }

    public BadgeIcons icons() {
        return icons;
    }

    // ---- Who has what ----

    /** Reads a player's badges before they are in, off the main thread. */
    void preload(UUID player) {
        shelves.computeIfAbsent(player, records::load);
    }

    void joined(Player player) {
        shelf(player.getUniqueId());
        records.seen(player.getUniqueId(), player.getName());
        // A moment later, when they can see the chat or the title screen is up
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) check(player);
        }, 40L);
    }

    void left(Player player) {
        saveCounts(player.getUniqueId());
        shelves.remove(player.getUniqueId());
    }

    /** Someone who is away stays read in for up to a minute. */
    private BadgeRecords.Shelf shelf(UUID player) {
        return shelves.computeIfAbsent(player, records::load);
    }

    public boolean has(UUID player, String badge) {
        return shelf(player).owned.containsKey(badge);
    }

    /** Did the staff give them this badge, instead of them earning it? Then nothing is said about when. */
    public boolean given(UUID player, Badge badge) {
        return shelf(player).given.contains(badge.id());
    }

    /** The badges a player has that still exist, and when they got them, oldest first. */
    public Map<Badge, Instant> badges(UUID player) {
        Map<Badge, Instant> found = new LinkedHashMap<>();
        Map<String, Long> owned = shelf(player).owned;
        synchronized (owned) {
            owned.forEach((id, when) -> {
                Badge badge = store.get(id);
                if (badge != null) found.put(badge, Instant.ofEpochMilli(when));
            });
        }
        return found;
    }

    /** How far they are with a badge they do not have yet. */
    public long progress(UUID player, Badge badge) {
        BadgeRecords.Progress progress = shelf(player).progress.get(badge.id());
        return progress == null || !progress.rule().equals(badge.rule()) ? 0 : progress.amount();
    }

    /** What part of all players have it, 0 to 1. */
    public double share(Badge badge) {
        return records.share(badge.id());
    }

    public int count(Badge badge) {
        return records.count(badge.id());
    }

    /** Who has it, the first to get it on top; at most 200. */
    public List<Holder> holders(Badge badge) {
        return records.holders(badge.id(), 200);
    }

    /** A player who has been here before, on or off line, or null. */
    public UUID find(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online.getUniqueId();
        UUID known = records.find(name);
        if (known != null) return known;
        var cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached == null ? null : cached.getUniqueId();
    }

    /**
     * Gives a badge, whatever its dates say.
     *
     * @param by the staff member, or null when they earned it
     * @return false when they already have it
     */
    public boolean give(UUID player, Badge badge, String by) {
        BadgeRecords.Shelf shelf = shelf(player);
        long now = System.currentTimeMillis();
        if (shelf.owned.containsKey(badge.id())) {
            if (by != null || !shelf.given.remove(badge.id())) return false;
            // The staff gave it to them before, and now they have earned it themselves
            shelf.owned.put(badge.id(), now);
            records.earned(player, badge.id(), now);
            return true;
        }
        if (by != null) shelf.given.add(badge.id());
        shelf.owned.put(badge.id(), now);

        // Nobody wants to read this in the middle of a round or on the title screen
        Player online = Bukkit.getPlayer(player);
        boolean later = online == null || inTitleScreen(online) || by == null && roundNews();
        records.add(player, badge.id(), now, by, !later);
        if (later) shelf.news.add(badge.id());
        else tell(online, List.of(badge));
        if (online != null) check(online);
        return true;
    }

    /** Gives a badge by its id, for the rewards in a mode's file. */
    public void give(Player player, String id) {
        Badge badge = store.get(id);
        if (badge == null) plugin.getLogger().warning("[Badges] A reward names a badge that does not exist: " + id);
        else give(player.getUniqueId(), badge, null);
    }

    /** Takes a badge away, with everything they had done towards it. False when they did not have it. */
    public boolean take(UUID player, Badge badge) {
        BadgeRecords.Shelf shelf = shelf(player);
        if (shelf.owned.remove(badge.id()) == null) return false;
        clear(player, shelf, badge.id());
        records.remove(player, badge.id());
        return true;
    }

    /** Deletes a badge for good. Returns what went wrong, or null. */
    public String delete(String id) {
        String problem = store.delete(id);
        if (problem != null) return problem;
        shelves.forEach((player, shelf) -> {
            shelf.owned.remove(id);
            clear(player, shelf, id);
        });
        records.forget(id);
        return null;
    }

    private void clear(UUID player, BadgeRecords.Shelf shelf, String badge) {
        shelf.given.remove(badge);
        shelf.progress.remove(badge);
        shelf.news.remove(badge);
        if (badge.equals(shelf.worn)) shelf.worn = null;
        Set<String> waiting = unsaved.get(player);
        if (waiting != null) waiting.remove(badge);
    }

    // ---- Wearing one ----

    /** The badge shown by an online player's name, or null. Safe from any thread. */
    public Badge worn(UUID player) {
        BadgeRecords.Shelf shelf = shelves.get(player);
        String id = shelf == null || !store.options().showByName() ? null : shelf.worn;
        return id == null || !shelf.owned.containsKey(id) ? null : store.get(id);
    }

    /** @param badge one they have, or null to take it off */
    public void wear(Player player, Badge badge) {
        shelf(player.getUniqueId()).worn = badge == null ? null : badge.id();
        records.wear(player.getUniqueId(), badge == null ? null : badge.id());
    }

    // ---- Earning ----

    private void everySecond() {
        second++;
        if (round != null) {
            boolean counts = counts();
            List<UUID> playing = new ArrayList<>();
            if (counts) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (playing(player)) playing.add(player.getUniqueId());
                }
            }
            round.second(playing);
        }
        if (second % 5 == 0 && !roundNews()) Bukkit.getOnlinePlayers().forEach(this::tellNews);
        if (second % 60 == 0) {
            Bukkit.getOnlinePlayers().forEach(this::check);
            Set.copyOf(unsaved.keySet()).forEach(this::saveCounts);
            // Whoever was only looked up, or never made it onto the server
            shelves.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        }
    }

    /** A round that cannot hurt anyone is no feat. */
    private boolean counts() {
        return mode instanceof DodgeMode dodge
                ? !ModeDamage.harmless(mode.getName(), dodge.getDirector().settings())
                : !Difficulty.of(mode.getName()).on(Knob.HARMLESS);
    }

    /** Is this player in the round, where it can get at them? */
    private boolean playing(Player player) {
        if (player.getGameMode() != GameMode.SURVIVAL && player.getGameMode() != GameMode.ADVENTURE) return false;
        World world = mode instanceof DodgeMode dodge ? dodge.getDirector().world() : null;
        return !player.isDead() && (world == null || world.equals(player.getWorld())) && !mode.isExempt(player)
                && !inTitleScreen(player);
    }

    private boolean inTitleScreen(Player player) {
        var titleScreen = plugin.getTitleScreenService();
        return titleScreen != null && titleScreen.isInTitleScreen(player.getUniqueId());
    }

    public void roundStarted(AbstractMode mode) {
        this.mode = mode;
        this.round = new RoundTally();
    }

    /** @param finished it ran its course, instead of staff ending it */
    public void roundEnded(AbstractMode mode, boolean finished) {
        RoundTally over = round;
        round = null;
        quietUntil = second + AFTER_ROUND;
        if (over == null || !finished && !store.options().countStopped()) return;

        List<Player> survivors = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (over.played(player.getUniqueId()) && mode.hasSurvived(player) && !player.isDead()
                    && !mode.isExempt(player)) {
                survivors.add(player);
            }
        }
        for (Player player : survivors) {
            UUID id = player.getUniqueId();
            count(player, How.SURVIVE, mode, 1);
            award(player, How.UNTOUCHED, mode, badge -> over.untouched(id) >= badge.amount());
            AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
            double left = 100 * player.getHealth() / (max == null ? 20 : max.getValue());
            award(player, How.CLOSE_CALL, mode, badge -> left <= badge.amount());
            if (survivors.size() == 1) {
                award(player, How.LAST_STANDING, mode, badge -> over.players() >= badge.amount());
            }
        }
    }

    /** Something of the mode's hurt them. */
    public void wasHit(Player player) {
        if (round != null) round.hit(player.getUniqueId());
    }

    /** They got through one of the mode's attacks unhurt. */
    public void dodged(Player player) {
        if (round == null || !counts() || !playing(player)) return;
        int streak = round.dodged(player.getUniqueId());
        count(player, How.DODGE, mode, 1);
        reach(player, How.STREAK, mode, streak);
    }

    /** A big creature that attacks during rounds was killed by these players. */
    public void creatureBeaten(Set<UUID> fighters) {
        reward(fighters, How.CREATURES);
    }

    void killed(Player killer) {
        if (round != null && counts() && playing(killer)) count(killer, How.KILLS, mode, 1);
    }

    /** A player hurt something: the mode's boss, perhaps. */
    void fought(Player player, LivingEntity target) {
        if (round != null && target.equals(mode.getBoss())) round.fought(player.getUniqueId(), target.getUniqueId());
    }

    void died(LivingEntity dead) {
        if (round != null) reward(round.beat(dead.getUniqueId()), How.BOSS);
    }

    private void reward(Set<UUID> players, How how) {
        if (round == null || players.isEmpty() || !counts()) return;
        for (UUID id : players) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && !mode.isExempt(player)) count(player, how, mode, 1);
        }
    }

    /** The badges a player can still earn this way in this mode right now. */
    private List<Badge> open(Player player, How how, AbstractMode mode) {
        BadgeRecords.Shelf shelf = shelf(player.getUniqueId());
        Instant now = Instant.now();
        return store.all().stream().filter(badge -> badge.how() == how && badge.open(now)
                && (badge.mode().isEmpty() || mode != null && badge.mode().equalsIgnoreCase(mode.getName()))
                && (!shelf.owned.containsKey(badge.id()) || shelf.given.contains(badge.id()))).toList();
    }

    private void award(Player player, How how, AbstractMode mode, Predicate<Badge> test) {
        for (Badge badge : open(player, how, mode)) {
            if (test.test(badge)) give(player.getUniqueId(), badge, null);
        }
    }

    /** Adds to what they have done. */
    private void count(Player player, How how, AbstractMode mode, long more) {
        for (Badge badge : open(player, how, mode)) {
            progress(player, badge, progress(player.getUniqueId(), badge) + more);
        }
    }

    /** They got this far; only their best counts. */
    private void reach(Player player, How how, AbstractMode mode, long amount) {
        for (Badge badge : open(player, how, mode)) {
            if (amount > progress(player.getUniqueId(), badge)) progress(player, badge, amount);
        }
    }

    private void progress(Player player, Badge badge, long amount) {
        UUID id = player.getUniqueId();
        shelf(id).progress.put(badge.id(), new BadgeRecords.Progress(badge.rule(), amount));
        unsaved.computeIfAbsent(id, key -> new HashSet<>()).add(badge.id());
        if (amount >= badge.amount()) give(id, badge, null);
    }

    private void saveCounts(UUID player) {
        Set<String> changed = unsaved.remove(player);
        BadgeRecords.Shelf shelf = shelves.get(player);
        if (changed == null || shelf == null) return;
        for (String badge : changed) {
            BadgeRecords.Progress progress = shelf.progress.get(badge);
            if (progress != null) records.progress(player, badge, progress);
        }
    }

    /** The badges that do not need anything to happen: they only have to be here, or have enough of something. */
    private void check(Player player) {
        award(player, How.JOIN, null, badge -> true);
        award(player, How.ALL_MODES, null, badge -> {
            List<Badge> wanted = store.all().stream().filter(Badge::ofMode).toList();
            Map<String, Long> owned = shelf(player.getUniqueId()).owned;
            return !wanted.isEmpty() && wanted.stream().allMatch(b -> owned.containsKey(b.id()));
        });
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            award(player, How.PLACEHOLDER, null, badge -> {
                try {
                    return Double.parseDouble(PlaceholderAPI.setPlaceholders(player, badge.value())
                            .replaceAll("[,\\s]", "")) >= badge.amount();
                } catch (NumberFormatException e) {
                    return false; // not a number: the other plugin is not there, or has nothing on them yet
                }
            });
        }
    }

    // ---- Telling people ----

    /** A round is on, or its results are still coming: badges earned now are told after. */
    private boolean roundNews() {
        return plugin.getModeManager().isAnyModeActive() || second < quietUntil;
    }

    private void tellNews(Player player) {
        BadgeRecords.Shelf shelf = shelves.get(player.getUniqueId());
        if (shelf == null || shelf.news.isEmpty() || inTitleScreen(player)) return;
        List<Badge> badges = shelf.news.stream().map(store::get).filter(Objects::nonNull).toList();
        shelf.news.clear();
        records.told(player.getUniqueId());
        if (!badges.isEmpty()) tell(player, badges);
    }

    private void tell(Player player, List<Badge> badges) {
        BadgeStore.Options options = store.options();
        for (Badge badge : badges) {
            player.sendMessage(Component.text()
                    .append(picture(badge, player)).append(Component.text(" You earned the badge ", NamedTextColor.GRAY))
                    .append(name(badge)).append(Component.text(".", NamedTextColor.GRAY)));
            if (options.announceFrom() == null || badge.rarity().compareTo(options.announceFrom()) < 0) continue;
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (other.equals(player)) continue;
                other.sendMessage(Component.text()
                        .append(picture(badge, other)).append(Component.text(" " + player.getName(), NamedTextColor.WHITE))
                        .append(Component.text(" earned the badge ", NamedTextColor.GRAY))
                        .append(name(badge)).append(Component.text(".", NamedTextColor.GRAY)));
            }
        }
        if (!options.sound().isEmpty()) {
            player.playSound(player.getLocation(), options.sound(), SoundCategory.MASTER, 1f, 1f);
        }
    }

    /** Its name in its color, with everything about it on hover. */
    public Component name(Badge badge) {
        TextComponent.Builder card = Component.text()
                .append(Component.text(badge.name(), badge.textColor())).appendNewline()
                .append(Component.text(badge.rarity().label() + " badge", badge.rarity().color()));
        if (!badge.description().isEmpty()) {
            card.appendNewline().append(Component.text(badge.description(), NamedTextColor.GRAY));
        }
        // Whoever has it got it from the staff: that goes without saying
        if (badge.how() != How.GIVEN) card.appendNewline().append(Component.text(task(badge), NamedTextColor.DARK_GRAY));
        return Component.text(badge.name(), badge.textColor())
                .hoverEvent(HoverEvent.showText(card.build()))
                .clickEvent(ClickEvent.runCommand("/badges"));
    }

    public String task(Badge badge) {
        return badge.task(ModeTitles::of);
    }

    /** Its picture in text: the drawn one for whoever has the pack, a star in its color for anyone else. */
    public Component picture(Badge badge, Player viewer) {
        if (badge.item() == null && seesPictures(viewer)) {
            return Component.text(BadgeIcons.letter(icons.get(badge.icon()), badge.rarity()), NamedTextColor.WHITE)
                    .shadowColor(ShadowColor.none());
        }
        return Component.text("★", badge.rarity().color());
    }

    /** Has this player loaded the badge pictures? */
    public boolean seesPictures(Player player) {
        return plugin.getPackService().loaded(player, PACK);
    }

    /** The badge a player wears, for the tab list and other plugins, with a space after it. Empty without one. */
    public String wornText(UUID player) {
        Badge badge = worn(player);
        if (badge == null) return "";
        return badge.item() == null && plugin.getPackService().sends(PACK)
                ? "&f" + BadgeIcons.letter(icons.get(badge.icon()), badge.rarity()) + " "
                : "&" + badge.rarity().color().asHexString() + "★ ";
    }
}
