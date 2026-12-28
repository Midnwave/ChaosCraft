package com.blockforge.chaoscraft.services.badges;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What everyone has done so far in the round that is running, as far as badges care. */
final class RoundTally {

    private static final class Line {
        int seconds;
        boolean hit;
        int dodged;
        int streak;
    }

    private final Map<UUID, Line> lines = new HashMap<>();
    private final Set<UUID> fighters = new HashSet<>();
    private int seconds;
    /** The mode's boss that players have been hitting. */
    private UUID boss;

    /** One second of the round has gone by. @param playing who was in it, able to be hurt */
    void second(Collection<UUID> playing) {
        seconds++;
        for (UUID id : playing) line(id).seconds++;
    }

    void hit(UUID player) {
        Line line = line(player);
        line.hit = true;
        line.streak = 0;
    }

    /** They got through an attack unhurt. Returns how many that makes in a row. */
    int dodged(UUID player) {
        Line line = line(player);
        line.dodged++;
        return ++line.streak;
    }

    void fought(UUID player, UUID boss) {
        if (!boss.equals(this.boss)) fighters.clear();
        this.boss = boss;
        fighters.add(player);
    }

    /** Something died. Returns who fought it if it was the boss, and only the first time. */
    Set<UUID> beat(UUID dead) {
        if (!dead.equals(boss)) return Set.of();
        boss = null;
        return Set.copyOf(fighters);
    }

    /** Were they in at least half of the round? */
    boolean played(UUID player) {
        Line line = lines.get(player);
        return line != null && line.seconds > 0 && line.seconds * 2 >= seconds;
    }

    /** How many were in at least half of the round. */
    int players() {
        return (int) lines.keySet().stream().filter(this::played).count();
    }

    /** How many attacks they got through if nothing has hit them, or 0. */
    int untouched(UUID player) {
        Line line = lines.get(player);
        return line == null || line.hit ? 0 : line.dodged;
    }

    private Line line(UUID player) {
        return lines.computeIfAbsent(player, key -> new Line());
    }
}
