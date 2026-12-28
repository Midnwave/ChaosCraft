package com.blockforge.chaoscraft.packs;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.web.WebServer;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sends the resource packs in packs.yml to players, hosts the ones that are files on this server
 * and sends them again when a file changes.
 */
public final class PackService implements Listener {

    /** An entry ready to send, or why it is not. */
    private record Ready(PackBook.Entry entry, String sha1, long size, PackShelf.Stamp stamp, String problem) {}

    private final ChaosCraftPlugin plugin;
    private final File file;
    private final PackShelf shelf;
    private PackBook book;
    private List<Ready> ready = new ArrayList<>();
    /** Every checked copy that may still be downloading: SHA-1 to file. */
    private final Map<String, Path> served = new ConcurrentHashMap<>();
    private final Map<String, PackShelf.Stamp> settling = new HashMap<>();
    private final Map<UUID, Map<UUID, String>> status = new ConcurrentHashMap<>();
    private final Set<UUID> ours = ConcurrentHashMap.newKeySet();
    /** The names of the packs that go out to players. */
    private volatile Set<String> sent = Set.of();
    private String lastSent = "";
    private BukkitTask watcher;

    public PackService(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        File data = plugin.getDataFolder();
        this.file = new File(data, "packs.yml");
        this.shelf = new PackShelf(data.getAbsoluteFile().getParentFile().toPath(), data.toPath().resolve("packs-cache"));
    }

    /** Reads packs.yml. Players already online get the packs again if anything changed. */
    public synchronized void load() {
        if (!file.exists()) plugin.saveResource("packs.yml", false);
        try {
            book = PackBook.read(file);
        } catch (IOException e) {
            plugin.getLogger().warning("[Packs] " + e.getMessage());
            return; // keeps what was working
        }
        book.mistakes.forEach(mistake -> plugin.getLogger().warning("[Packs] Left out " + mistake));
        prepare();
        if (watcher == null) {
            watcher = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::watch, 100L, 100L);
        }
    }

    public synchronized void stop() {
        if (watcher != null) watcher.cancel();
        watcher = null;
    }

    /** Copies and checks every server file, then re-sends if what players should have changed. */
    private synchronized void prepare() {
        Map<String, Ready> before = new HashMap<>();
        ready.forEach(r -> before.put(r.entry().name(), r));
        List<Ready> next = new ArrayList<>();
        Set<String> keep = new HashSet<>();
        for (PackBook.Entry entry : book.entries) {
            if (!entry.hosted()) {
                next.add(new Ready(entry, entry.sha1(), -1, null, null));
                continue;
            }
            Ready old = before.get(entry.name());
            PackShelf.Stamp stamp = shelf.stamp(entry.file());
            try {
                PackShelf.Copy copy = shelf.take(entry.file());
                served.put(copy.sha1(), copy.path());
                next.add(new Ready(entry, copy.sha1(), copy.size(), stamp, null));
                keep.add(copy.sha1());
            } catch (IOException e) {
                // Players keep getting the last good version while the new one is broken
                String last = old != null && old.entry().file().equals(entry.file()) ? old.sha1() : null;
                next.add(new Ready(entry, last, last == null ? -1 : old.size(), stamp, e.getMessage()));
                if (last != null) keep.add(last);
                plugin.getLogger().warning("[Packs] " + entry.name() + ": " + e.getMessage());
            }
            // Someone may still be downloading the version before this one
            if (old != null && old.entry().hosted() && old.sha1() != null) keep.add(old.sha1());
        }
        ready = next;
        sent = !book.enabled ? Set.of() : next.stream().filter(r -> r.entry().enabled() && r.sha1() != null)
                .map(r -> r.entry().name()).collect(java.util.stream.Collectors.toUnmodifiableSet());
        served.keySet().retainAll(keep);
        shelf.keepOnly(keep);
        resendIfChanged();
    }

    private synchronized void resendIfChanged() {
        String now = signature();
        boolean changed = !now.equals(lastSent) && !lastSent.isEmpty();
        lastSent = now;
        if (changed && book.enabled && book.resendOnChange) {
            Bukkit.getScheduler().runTask(plugin, () -> sendToAll());
        }
    }

    private String signature() {
        StringBuilder text = new StringBuilder("v");
        for (Ready r : ready) {
            if (r.entry().enabled() && r.sha1() != null) text.append('|').append(r.entry().name()).append(r.sha1());
        }
        return text.toString();
    }

    /** Looks for changed server files. A file has to stay the same for one look before it is read. */
    private synchronized void watch() {
        if (book == null) return;
        boolean changed = false;
        for (Ready r : ready) {
            if (!r.entry().hosted()) continue;
            PackShelf.Stamp now = shelf.stamp(r.entry().file());
            if (now == null || now.equals(r.stamp())) {
                settling.remove(r.entry().name());
            } else if (now.equals(settling.get(r.entry().name()))) {
                changed = true;
            } else {
                settling.put(r.entry().name(), now);
            }
        }
        if (changed) {
            settling.clear();
            prepare();
            plugin.getLogger().info("[Packs] A pack file changed");
        }
    }

    // ---------- Sending ----------

    private static UUID id(String name) {
        return UUID.nameUUIDFromBytes(("chaoscraft:pack:" + name).getBytes(StandardCharsets.UTF_8));
    }

    /** Where a player's game downloads this pack from, or null when it cannot. */
    private String address(Ready r) {
        if (!r.entry().hosted()) return r.entry().url();
        var web = plugin.getWebService();
        if (web == null || !web.isRunning() || r.sha1() == null) return null;
        return web.baseUrl() + "/pack/" + r.entry().name() + "/" + r.sha1() + ".zip";
    }

    /** @return how many packs were sent */
    public synchronized int send(Player player) {
        if (book == null || !book.enabled) return 0;
        List<ResourcePackInfo> packs = new ArrayList<>();
        for (Ready r : ready) {
            if (!r.entry().enabled()) continue;
            String address = address(r);
            if (address == null) {
                plugin.getLogger().warning("[Packs] Could not send " + r.entry().name()
                        + (r.sha1() == null ? ": the file is not usable" : ": set a port in web.yml to host it"));
                continue;
            }
            packs.add(ResourcePackInfo.resourcePackInfo(id(r.entry().name()), URI.create(address), r.sha1()));
        }
        // A pack sent again moves to the top of the game's list, so all of ours go out together
        if (!ours.isEmpty()) player.removeResourcePacks(new ArrayList<>(ours));
        status.remove(player.getUniqueId());
        if (packs.isEmpty()) return 0;
        packs.forEach(pack -> ours.add(pack.id()));
        player.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                .packs(packs)
                .required(book.required)
                .replace(false)
                .prompt(Component.text(book.prompt))
                .build());
        return packs.size();
    }

    public int sendToAll() {
        int players = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (send(player) > 0) players++;
        }
        return players;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        long delay = book == null ? 20 : book.delayTicks;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) send(player);
        }, delay);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        status.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent event) {
        if (!ours.contains(event.getID())) return;
        status.computeIfAbsent(event.getPlayer().getUniqueId(), key -> new ConcurrentHashMap<>())
                .put(event.getID(), event.getStatus().name());
        switch (event.getStatus()) {
            case DECLINED, FAILED_DOWNLOAD, FAILED_RELOAD, INVALID_URL -> plugin.getLogger().warning("[Packs] "
                    + event.getPlayer().getName() + ": " + nameOf(event.getID()) + " "
                    + event.getStatus().name().toLowerCase(Locale.ROOT).replace('_', ' '));
            default -> {
            }
        }
    }

    private synchronized String nameOf(UUID packId) {
        for (Ready r : ready) {
            if (id(r.entry().name()).equals(packId)) return r.entry().name();
        }
        return "a pack";
    }

    /** Is there a pack with this name in the list, on or off? */
    public synchronized boolean has(String name) {
        return book != null && book.find(name) >= 0;
    }

    /** Is the pack with this name sent to players? */
    public boolean sends(String name) {
        return sent.contains(name);
    }

    /** Has this player's game loaded the pack with this name? */
    public boolean loaded(Player player, String name) {
        return "SUCCESSFULLY_LOADED".equals(status.getOrDefault(player.getUniqueId(), Map.of()).get(id(name)));
    }

    // ---------- Hosting ----------

    /** GET /pack/name/sha1.zip, open to anyone: only checked packs are ever here. */
    public void serve(WebServer.Request request) throws IOException {
        if (!request.method().equals("GET") && !request.method().equals("HEAD")) {
            throw new WebServer.Refused(405, "Not allowed");
        }
        String[] parts = request.path().split("/");
        String last = parts.length == 4 ? parts[3] : "";
        Path zip = last.endsWith(".zip") ? served.get(last.substring(0, last.length() - 4)) : null;
        if (zip == null || !Files.isRegularFile(zip)) throw new WebServer.Refused(404, "Not found");
        try (InputStream in = Files.newInputStream(zip)) {
            request.stream("application/zip", Files.size(zip), in);
        }
    }

    // ---------- Changing the list (the panel) ----------

    /** Everything the panel shows about the packs. */
    public synchronized JsonObject describe() {
        JsonObject result = new JsonObject();
        if (book == null) return result;
        var web = plugin.getWebService();
        result.addProperty("enabled", book.enabled);
        result.addProperty("required", book.required);
        result.addProperty("prompt", book.prompt);
        result.addProperty("resendOnChange", book.resendOnChange);
        result.addProperty("hosting", web != null && web.isRunning() ? web.baseUrl() : "");
        JsonArray packs = new JsonArray();
        for (Ready r : ready) {
            JsonObject pack = new JsonObject();
            pack.addProperty("name", r.entry().name());
            pack.addProperty("kind", r.entry().hosted() ? "file" : "url");
            pack.addProperty("source", r.entry().hosted() ? r.entry().file() : r.entry().url());
            pack.addProperty("enabled", r.entry().enabled());
            pack.addProperty("sha1", r.sha1() == null ? "" : r.sha1());
            pack.addProperty("size", r.size());
            pack.addProperty("problem", r.problem() == null ? "" : r.problem());
            packs.add(pack);
        }
        result.add("packs", packs);
        JsonArray found = new JsonArray();
        shelf.findPacks().forEach(found::add);
        result.add("found", found);

        JsonArray players = new JsonArray();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Map<UUID, String> theirs = status.getOrDefault(player.getUniqueId(), Map.of());
            JsonObject entry = new JsonObject();
            entry.addProperty("name", player.getName());
            entry.addProperty("loaded", theirs.values().stream().filter("SUCCESSFULLY_LOADED"::equals).count());
            entry.addProperty("failed", theirs.values().stream()
                    .filter(s -> s.startsWith("FAILED") || s.equals("DECLINED") || s.equals("INVALID_URL")).count());
            players.add(entry);
        }
        result.add("players", players);
        return result;
    }

    /** @return null when done, otherwise why not */
    public synchronized String add(String name, String url, String sha1, String fileName) throws IOException {
        PackBook fresh = PackBook.read(file);
        PackBook.Entry entry = new PackBook.Entry(name.trim(), url.trim(), sha1.trim().toLowerCase(Locale.ROOT),
                fileName.trim(), true);
        String wrong = fresh.check(entry);
        if (wrong != null) return Character.toUpperCase(wrong.charAt(0)) + wrong.substring(1);
        if (entry.hosted()) {
            try {
                shelf.take(entry.file());
            } catch (IOException e) {
                return "That file cannot be used: " + e.getMessage();
            }
        }
        fresh.entries.add(entry);
        apply(fresh);
        return null;
    }

    /** {@code action} is up, down, remove, on or off. */
    public synchronized String change(String name, String action) throws IOException {
        PackBook fresh = PackBook.read(file);
        int at = fresh.find(name);
        if (at < 0) return "There is no pack called " + name;
        switch (action) {
            case "up" -> {
                if (at > 0) Collections.swap(fresh.entries, at, at - 1);
            }
            case "down" -> {
                if (at < fresh.entries.size() - 1) Collections.swap(fresh.entries, at, at + 1);
            }
            case "remove" -> fresh.entries.remove(at);
            case "on", "off" -> fresh.entries.set(at, fresh.entries.get(at).withEnabled(action.equals("on")));
            default -> {
                return "That cannot be done";
            }
        }
        apply(fresh);
        return null;
    }

    public synchronized String options(boolean enabled, boolean required, boolean resendOnChange, String prompt)
            throws IOException {
        if (prompt.length() > 200 || prompt.chars().anyMatch(Character::isISOControl)) {
            return "The message must be one line of at most 200 characters";
        }
        PackBook fresh = PackBook.read(file);
        boolean turnedOn = enabled && !fresh.enabled;
        fresh.enabled = enabled;
        fresh.required = required;
        fresh.resendOnChange = resendOnChange;
        fresh.prompt = prompt;
        apply(fresh);
        if (turnedOn) Bukkit.getScheduler().runTask(plugin, () -> sendToAll());
        return null;
    }

    private void apply(PackBook fresh) throws IOException {
        if (!fresh.mistakes.isEmpty()) {
            throw new IOException("packs.yml has mistakes (see the server log); fix them by hand first");
        }
        fresh.save();
        book = fresh;
        prepare();
    }

    /** Lines for /cc packs. */
    public synchronized List<String> summary() {
        List<String> lines = new ArrayList<>();
        if (book == null) return List.of("packs.yml could not be read; see the server log.");
        lines.add(book.enabled ? "Sending packs on join" + (book.required ? " (required)" : "")
                : "Off: set enabled: true in packs.yml");
        for (Ready r : ready) {
            lines.add("- " + r.entry().name() + " (" + (r.entry().hosted() ? r.entry().file() : "link") + ")"
                    + (r.entry().enabled() ? "" : " [off]")
                    + (r.problem() != null ? " — " + r.problem() : ""));
        }
        if (ready.isEmpty()) lines.add("No packs listed.");
        return lines;
    }
}
