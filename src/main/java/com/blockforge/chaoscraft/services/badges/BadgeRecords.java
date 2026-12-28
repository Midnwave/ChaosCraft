package com.blockforge.chaoscraft.services.badges;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Who has which badge, how far along they are with the others and which one they wear: data/badges.db.
 * One thread does all of it, so nothing waits on the disk except someone looking up a player.
 */
final class BadgeRecords implements AutoCloseable {

    /** One player's badges. Read from the chat thread too, so everything in it can be. */
    static final class Shelf {
        /** Badge id to when it was earned, oldest first. */
        final Map<String, Long> owned = Collections.synchronizedMap(new LinkedHashMap<>());
        /** The badges among those that the staff gave them, instead of earned. */
        final Set<String> given = ConcurrentHashMap.newKeySet();
        /** Badge id to how far along they are. */
        final Map<String, Progress> progress = new ConcurrentHashMap<>();
        /** Earned while they were away, so they still have to hear about it. */
        final List<String> news = new ArrayList<>();
        volatile String worn;
    }

    /** @param rule what was being counted; another one means the badge has been changed since */
    record Progress(String rule, long amount) {}

    private interface Work<T> {
        T run() throws SQLException;
    }

    private final Logger log;
    private final Connection database;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "ChaosCraft badges");
        thread.setDaemon(true);
        return thread;
    });
    /** Badge id to how many players have it. */
    private final Map<String, Integer> counts = new ConcurrentHashMap<>();
    private volatile int players;

    BadgeRecords(File file, Logger log) throws SQLException {
        this.log = log;
        File folder = file.getAbsoluteFile().getParentFile();
        if (!folder.isDirectory() && !folder.mkdirs()) throw new SQLException("Cannot make " + folder);
        database = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
        try (Statement sql = database.createStatement()) {
            sql.execute("PRAGMA journal_mode=WAL");
            sql.execute("PRAGMA synchronous=NORMAL");
            sql.execute("CREATE TABLE IF NOT EXISTS player_badges (player_uuid TEXT NOT NULL, badge_id TEXT NOT NULL, "
                    + "earned_at INTEGER NOT NULL, PRIMARY KEY (player_uuid, badge_id))");
            sql.execute("CREATE INDEX IF NOT EXISTS idx_badges_badge ON player_badges(badge_id)");
            // Added later: databases from before that get them here
            Set<String> columns = new HashSet<>();
            try (ResultSet found = sql.executeQuery("PRAGMA table_info(player_badges)")) {
                while (found.next()) columns.add(found.getString("name"));
            }
            if (!columns.contains("given_by")) sql.execute("ALTER TABLE player_badges ADD COLUMN given_by TEXT");
            if (!columns.contains("told")) {
                sql.execute("ALTER TABLE player_badges ADD COLUMN told INTEGER NOT NULL DEFAULT 1");
            }
            sql.execute("CREATE TABLE IF NOT EXISTS badge_progress (player_uuid TEXT NOT NULL, badge_id TEXT NOT NULL, "
                    + "rule TEXT NOT NULL, amount INTEGER NOT NULL, PRIMARY KEY (player_uuid, badge_id))");
            sql.execute("CREATE TABLE IF NOT EXISTS badge_worn (player_uuid TEXT PRIMARY KEY, badge_id TEXT NOT NULL)");
            sql.execute("CREATE TABLE IF NOT EXISTS badge_players (player_uuid TEXT PRIMARY KEY, name TEXT NOT NULL)");
            try (ResultSet found = sql.executeQuery("SELECT badge_id, COUNT(*) FROM player_badges GROUP BY badge_id")) {
                while (found.next()) counts.put(found.getString(1), found.getInt(2));
            }
            try (ResultSet found = sql.executeQuery("SELECT COUNT(*) FROM badge_players")) {
                players = found.getInt(1);
            }
        } catch (SQLException e) {
            database.close();
            throw e;
        }
    }

    /** Finishes what is still to be written first. */
    @Override
    public void close() {
        worker.shutdown();
        try {
            if (!worker.awaitTermination(10, TimeUnit.SECONDS)) log.warning("[Badges] The last changes were not saved");
            database.close();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (SQLException e) {
            log.log(Level.WARNING, "[Badges] Could not close badges.db", e);
        }
    }

    // ---- Reading ----

    Shelf load(UUID player) {
        return ask(() -> {
            Shelf shelf = new Shelf();
            String id = player.toString();
            each("SELECT badge_id, earned_at, told, given_by FROM player_badges WHERE player_uuid = ? ORDER BY earned_at", row -> {
                shelf.owned.put(row.getString(1), row.getLong(2));
                if (row.getInt(3) == 0) shelf.news.add(row.getString(1));
                if (row.getString(4) != null) shelf.given.add(row.getString(1));
            }, id);
            each("SELECT badge_id, rule, amount FROM badge_progress WHERE player_uuid = ?",
                    row -> shelf.progress.put(row.getString(1), new Progress(row.getString(2), row.getLong(3))), id);
            each("SELECT badge_id FROM badge_worn WHERE player_uuid = ?", row -> shelf.worn = row.getString(1), id);
            return shelf;
        }, new Shelf());
    }

    /** Everyone who has a badge, the first to earn it on top. */
    List<BadgeService.Holder> holders(String badge, int most) {
        return ask(() -> {
            List<BadgeService.Holder> found = new ArrayList<>();
            each("SELECT b.player_uuid, p.name, b.earned_at, b.given_by FROM player_badges b "
                    + "LEFT JOIN badge_players p ON p.player_uuid = b.player_uuid "
                    + "WHERE b.badge_id = ? ORDER BY b.earned_at LIMIT " + most, row -> found.add(new BadgeService.Holder(
                    UUID.fromString(row.getString(1)), row.getString(2), row.getLong(3), row.getString(4))), badge);
            return found;
        }, List.of());
    }

    /** The player with this name, from those who have been on since badges started counting them, or null. */
    UUID find(String name) {
        return ask(() -> {
            UUID[] found = new UUID[1];
            each("SELECT player_uuid FROM badge_players WHERE name = ? COLLATE NOCASE",
                    row -> found[0] = UUID.fromString(row.getString(1)), name);
            return found[0];
        }, null);
    }

    /** How many players have been seen. */
    int players() {
        return players;
    }

    int count(String badge) {
        return counts.getOrDefault(badge, 0);
    }

    /** What part of all players have this badge, 0 to 1. */
    double share(String badge) {
        return players == 0 ? 0 : Math.min(1, count(badge) / (double) players);
    }

    // ---- Writing ----

    void seen(UUID player, String name) {
        tell(() -> {
            change("INSERT INTO badge_players (player_uuid, name) VALUES (?, ?) "
                    + "ON CONFLICT(player_uuid) DO UPDATE SET name = excluded.name", player.toString(), name);
            each("SELECT COUNT(*) FROM badge_players", row -> players = row.getInt(1));
            return null;
        });
    }

    /** @param told false when they are not there to hear about it */
    void add(UUID player, String badge, long now, String by, boolean told) {
        counts.merge(badge, 1, Integer::sum);
        tell(() -> {
            change("INSERT OR IGNORE INTO player_badges (player_uuid, badge_id, earned_at, given_by, told) "
                    + "VALUES (?, ?, ?, ?, ?)", player.toString(), badge, now, by, told ? 1 : 0);
            return null;
        });
    }

    /** They have now earned a badge the staff gave them before. */
    void earned(UUID player, String badge, long now) {
        tell(() -> {
            change("UPDATE player_badges SET earned_at = ?, given_by = NULL WHERE player_uuid = ? AND badge_id = ?",
                    now, player.toString(), badge);
            return null;
        });
    }

    /** Takes a badge away, and what they had done towards it. */
    void remove(UUID player, String badge) {
        counts.computeIfPresent(badge, (id, count) -> count > 1 ? count - 1 : null);
        tell(() -> {
            String id = player.toString();
            change("DELETE FROM player_badges WHERE player_uuid = ? AND badge_id = ?", id, badge);
            change("DELETE FROM badge_progress WHERE player_uuid = ? AND badge_id = ?", id, badge);
            change("DELETE FROM badge_worn WHERE player_uuid = ? AND badge_id = ?", id, badge);
            return null;
        });
    }

    /** They have heard about everything they earned. */
    void told(UUID player) {
        tell(() -> {
            change("UPDATE player_badges SET told = 1 WHERE player_uuid = ?", player.toString());
            return null;
        });
    }

    void progress(UUID player, String badge, Progress progress) {
        tell(() -> {
            change("INSERT OR REPLACE INTO badge_progress (player_uuid, badge_id, rule, amount) VALUES (?, ?, ?, ?)",
                    player.toString(), badge, progress.rule(), progress.amount());
            return null;
        });
    }

    /** @param badge null to wear none */
    void wear(UUID player, String badge) {
        tell(() -> {
            if (badge == null) change("DELETE FROM badge_worn WHERE player_uuid = ?", player.toString());
            else change("INSERT OR REPLACE INTO badge_worn (player_uuid, badge_id) VALUES (?, ?)", player.toString(), badge);
            return null;
        });
    }

    /** Forgets a badge that has been deleted, whoever had it. */
    void forget(String badge) {
        counts.remove(badge);
        tell(() -> {
            for (String table : List.of("player_badges", "badge_progress", "badge_worn")) {
                change("DELETE FROM " + table + " WHERE badge_id = ?", badge);
            }
            return null;
        });
    }

    // ---- Plumbing ----

    private interface Row {
        void read(ResultSet row) throws SQLException;
    }

    private void each(String query, Row reader, Object... values) throws SQLException {
        try (PreparedStatement sql = database.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) sql.setObject(i + 1, values[i]);
            try (ResultSet found = sql.executeQuery()) {
                while (found.next()) reader.read(found);
            }
        }
    }

    private void change(String update, Object... values) throws SQLException {
        try (PreparedStatement sql = database.prepareStatement(update)) {
            for (int i = 0; i < values.length; i++) sql.setObject(i + 1, values[i]);
            sql.executeUpdate();
        }
    }

    private void tell(Work<Void> work) {
        try {
            worker.execute(() -> attempt(work, null));
        } catch (RejectedExecutionException e) {
            log.warning("[Badges] A change came after badges.db was closed and is lost");
        }
    }

    private <T> T ask(Work<T> work, T otherwise) {
        try {
            return worker.submit(() -> attempt(work, otherwise)).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException | RejectedExecutionException e) {
            log.log(Level.WARNING, "[Badges] badges.db did not answer", e);
        }
        return otherwise;
    }

    private <T> T attempt(Work<T> work, T otherwise) {
        try {
            return work.run();
        } catch (SQLException e) {
            log.log(Level.SEVERE, "[Badges] badges.db could not be used", e);
            return otherwise;
        }
    }
}
