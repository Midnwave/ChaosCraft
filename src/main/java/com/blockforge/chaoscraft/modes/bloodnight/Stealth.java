package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The first song. The giant does not know where anybody is, so this keeps track of what everybody does, of what it notices
 * of that, and of everything that grows around them in the meantime.
 */
final class Stealth {
    /** How much of its scream has to get to somebody so that it comes back from them. */
    private static final double ECHOES = 0.4;

    private final BloodNightMode mode;
    private final Giant giant;
    private final Random random = new Random();
    private final Map<UUID, Hider> hiders = new LinkedHashMap<>();
    private final Attention attention;
    private final Spots spots = new Spots();
    private final Senses senses;
    private final Bodies bodies;
    private final Traces traces;
    private final Homes homes;
    private final Veins veins;
    private final Hearts hearts;
    private final Eyes eyes;
    private final Threads threads;
    private final Moonbeams moonbeams;
    private final Scares scares;
    private final Stalker stalker;
    private int age;

    Stealth(BloodNightMode mode, Giant giant, Footholds footholds) {
        this.mode = mode;
        this.giant = giant;
        this.attention = new Attention(() -> Attention.Rules.of(config()::number));
        this.senses = new Senses(mode, giant, attention);
        this.bodies = new Bodies(this);
        this.traces = new Traces(land(), config());
        this.homes = new Homes(land(), config());
        this.veins = new Veins(land(), random);
        this.hearts = new Hearts(this);
        this.eyes = new Eyes(this);
        this.threads = new Threads(this);
        this.moonbeams = new Moonbeams(this);
        this.scares = new Scares(this);
        this.stalker = new Stalker(this, footholds);
        follow();
    }

    void tick() {
        age++;
        // They go on in the silence
        hearts.tick();
        if (mode.phase() != Phase.STEALTH) return;
        if (age % Senses.EVERY == 0) look();
        bodies.drift(hiders.values());
        eyes.tick();
        threads.tick();
        moonbeams.tick();
        stalker.tick();
        scares.tick();
    }

    private void look() {
        follow();
        attention.fade(Senses.EVERY, stalker.clue());
        Spots.Rules rules = Spots.Rules.of(config());
        int turn = 0;
        for (Hider hider : hiders.values()) {
            homes.tick(hider, turn++, giant, senses, attention, age);
            if (!hider.safe) wear(rules, hider);
        }
        senses.tick(hiders.values(), stalker.prey(), sharp(), age);
        bodies.tick(hiders.values());
        if (giant.isUp()) traces.find(giant, senses, attention, age);
    }

    private void follow() {
        Set<UUID> here = new HashSet<>();
        for (Player player : mode.playing()) {
            here.add(player.getUniqueId());
            Hider hider = hiders.computeIfAbsent(player.getUniqueId(), id -> new Hider(player));
            hider.safe = mode.isSafe(player);
            hider.follow(land(), config(), Senses.EVERY);
        }
        hiders.keySet().removeIf(id -> {
            if (here.contains(id)) return false;
            attention.forget(id);
            return true;
        });
        veins.keep(here);
    }

    /** Whoever stays where they are uses that place up. */
    private void wear(Spots.Rules rules, Hider hider) {
        Location at = hider.at;
        if (spots.stay(rules, hider.id, at.getX(), at.getY(), at.getZ(), hider.roofed, Senses.EVERY, hider.under ? senses.learned(hider.caves) : 1)) {
            attention.notice(hider.id, Sense.PLACE, at.getX(), at.getY(), at.getZ(), 1, 1);
            mode.tip(hider.player, "You were here for too long. It knows, and it comes.");
        }
        if (!veins.grow(hider.player, spots.veins(rules, hider.id))) return;
        for (Noise noise : Noise.of(config().text(Text.VEINS))) noise.play(hider.player, at, 0);
        mode.tip(hider.player, "Veins grow around you. Find another place, far from here.");
    }

    /** How much further its senses reach by now. */
    private double sharp() {
        int all = config().whole(BloodSetting.SHARPER_STEPS), steps = Math.min(all, (int) (mode.elapsed() * (all + 1) / Math.max(1, mode.times().stealth())));
        return 1 + config().number(BloodSetting.SHARPER) * steps / all;
    }

    // ---- What it hears about ----

    /**
     * Somebody makes a noise.
     *
     * @param loud  how far that can be heard, next to the loudest of its kind
     * @param tells how sure it can make it
     * @return whether it has heard that
     */
    boolean noise(Player player, Sense why, double loud, double tells) {
        Hider hider = hiders.get(player.getUniqueId());
        return hider != null && senses.hear(hider, hiders.values(), why, config().number(why.setting) * loud, tells);
    }

    /** Somebody tells somebody else something. When it has heard that it lets them know. */
    void whisper(Player player) {
        if (noise(player, Sense.WHISPERS, 1, config().number(BloodSetting.WHISPER_TELLS))) giant.clicks(player.getEyeLocation());
    }

    /** Somebody has begun to dig at a block, or is done with that. */
    void dig(Player player, boolean begins) {
        Hider hider = hiders.get(player.getUniqueId());
        if (hider != null) hider.digsSince = begins ? age : -1;
    }

    /** Somebody has thrown something away. */
    void drop(Player player, Item item) {
        Hider hider = hiders.get(player.getUniqueId());
        if (hider != null && !hider.safe) traces.leave(hider, item, age);
    }

    /** Somebody has opened, used or put down something. @param at the middle of it */
    void trace(Player player, Traces.Kind kind, Location at) {
        Hider hider = hiders.get(player.getUniqueId());
        if (hider != null && !hider.safe) traces.leave(hider, kind, at, age);
    }

    /**
     * Somebody makes a noise somewhere else so that it goes there. That only works so often.
     *
     * @param with   what with
     * @param blocks from how far away it hears that
     */
    void lure(Player player, String with, Location at, double blocks) {
        Hider hider = hiders.get(player.getUniqueId());
        double near = Senses.near(giant.distance(at), blocks * senses.sharp());
        if (hider == null || hider.safe || !giant.isUp() || near <= 0) return;
        double works = config().on(BloodSetting.LEARNS) ? attention.works(hider.id, with) : 1;
        attention.fooled(hider.id, with);
        if (works > 0) {
            double far = config().number(BloodSetting.LURE_FAR), close = config().number(BloodSetting.LURE_CLOSE);
            attention.notice(Sense.LURE, at.getX(), at.getY(), at.getZ(), (far + (close - far) * near) * works);
            return;
        }
        double knows = config().number(BloodSetting.LURE_KNOWS);
        attention.notice(hider.id, Sense.LURE, hider.at.getX(), hider.at.getY(), hider.at.getZ(), knows, knows);
        mode.tip(player, "It knows that trick by now, and that it was you.");
    }

    /** One of their arrows has hit something. @param from where it came from */
    void arrow(Player player, Location from, Location at) {
        Hider hider = hiders.get(player.getUniqueId());
        if (hider == null || hider.safe || !giant.isUp() || giant.distance(at) > senses.range(Sense.ARROWS)) return;
        double tells = config().number(BloodSetting.ARROW_TELLS);
        attention.notice(hider.id, Sense.ARROWS, from.getX(), from.getY(), from.getZ(), tells, tells);
    }

    /** Something of its own lets it know about somebody. @param blocks from how far away it feels that */
    void call(Hider hider, Sense why, double blocks, double sure) {
        if (hider.safe || giant.distance(hider.at) > blocks) return;
        attention.notice(hider.id, why, hider.at.getX(), hider.at.getY(), hider.at.getZ(), sure, sure);
    }

    /** It has found somebody, and keeps in mind where that was. */
    void found(Hider hider) {
        if (hider.hidden) hider.bushes++;
        else if (hider.under) hider.caves++;
    }

    /** Somebody has hurt it. */
    void pain(Player by) {
        Hider hider = hiders.get(by.getUniqueId());
        if (hider != null) call(hider, Sense.PAIN, Double.MAX_VALUE, 1);
    }

    /** Whoever was near when somebody died has been seen. */
    void died(Player player) {
        Location at = player.getLocation();
        if (!at.getWorld().equals(mode.world())) return;
        for (Hider hider : hiders.values()) {
            double near = Senses.near(hider.distance(at), senses.range(Sense.KILLS));
            if (near > 0 && !hider.id.equals(player.getUniqueId())) call(hider, Sense.KILLS, Double.MAX_VALUE, Senses.part(config().number(BloodSetting.KILL_TELLS), near));
        }
    }

    /** Its scream comes back from everyone who is close and has no wall in between. */
    void screamed() {
        double range = senses.range(Sense.ECHO);
        Location mouth = giant.eyes();
        for (Hider hider : hiders.values()) {
            if (giant.distance(hider.at) > range) continue;
            Location head = hider.head();
            if (senses.through(mouth, head.getX(), head.getY(), head.getZ()) >= ECHOES) call(hider, Sense.ECHO, range, config().number(BloodSetting.ECHO_TELLS));
        }
    }

    /** Somebody clicked something. @return whether it was something that has grown here */
    boolean touched(Player player, Entity what) {
        return hearts.touched(player, what) || eyes.touched(player, what);
    }

    // ---- The end of it ----

    /** The song is over. Only the hearts still beat. */
    void hush() {
        eyes.clear();
        threads.clear();
        moonbeams.clear();
        veins.keep(Set.of());
        scares.clear();
    }

    /** The chase begins: the hearts that are left burst, and it takes what was in them. @return how many there were */
    int burst() {
        return hearts.burst();
    }

    /** The night is over, wherever it was. */
    void clear() {
        hush();
        hearts.clear();
    }

    // ---- What the others ask ----

    BloodNightMode mode() {
        return mode;
    }

    BloodConfig config() {
        return mode.config();
    }

    Terrain land() {
        return mode.land();
    }

    Giant giant() {
        return giant;
    }

    Random random() {
        return random;
    }

    /** Ticks since the song began. */
    int age() {
        return age;
    }

    Collection<Hider> hiders() {
        return hiders.values();
    }

    /** What it keeps about somebody, or null when they do not take part. */
    Hider hider(UUID id) {
        return hiders.get(id);
    }

    Attention attention() {
        return attention;
    }

    Senses senses() {
        return senses;
    }

    Bodies bodies() {
        return bodies;
    }

    Spots spots() {
        return spots;
    }

    Homes homes() {
        return homes;
    }

    Scares scares() {
        return scares;
    }

    Hearts hearts() {
        return hearts;
    }

    Eyes eyes() {
        return eyes;
    }

    Threads threads() {
        return threads;
    }

    Moonbeams moonbeams() {
        return moonbeams;
    }

    Stalker stalker() {
        return stalker;
    }
}
