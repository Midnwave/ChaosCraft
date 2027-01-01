package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;

/**
 * What the giant strikes with: it picks an attack that fits where somebody is, lets those that have begun go on, and knows
 * who has just been hit.
 */
final class Strikes {
    /** Its claws need a moment to get there, so it looks where somebody will be in so many ticks. */
    static final double LEAD = 6;
    /** It turns to them first when they are further to its side than this, in degrees, unless they are right next to it, in blocks. */
    private static final double TURNS = 45, BESIDE = 3.5;
    /** Where its claws come from when it swings them: so far to each side of the line to somebody, and so far along it, in blocks. */
    private static final double SWING = 2.2, ALONG = 1;
    /** So far from its middle its sides are, and so high up they get on its feet and close to the ground, in blocks. */
    private static final double SIDES = 2.4, HIGH = 8, LOW = 2;
    /** How much of the way somebody moves is new in each tick, from how many blocks in a tick on somebody else has moved them, and from how many on they go somewhere. */
    private static final double NEW = 0.3, MOVED = 3, GOES = 0.05;
    /** Whoever has not been running for so many ticks has stopped, and has not only turned around. */
    private static final int STOPS = 10;
    /** None of its attacks hits any sooner than this after it has begun, in ticks. */
    private static final int SOONEST = 6;
    /** Nothing a boat is made of holds this. */
    private static final float SMASH = 1000;

    /** How somebody has been moving lately, in blocks a tick. */
    static final class Track {
        private Location last;
        private final Vector way = new Vector();
        /** Which way they have last gone, one block long. */
        private Vector heads = new Vector();
        /** For how many ticks they have not been running, and for how many they have been sneaking. */
        private int still, sneaks;

        void follow(Location at) {
            Vector gone = last == null || !Objects.equals(last.getWorld(), at.getWorld()) ? new Vector() : at.toVector().subtract(last.toVector());
            last = at;
            if (gone.length() > MOVED) {
                way.zero();
                return;
            }
            Vector flat = gone.clone().setY(0);
            if (flat.length() >= GOES) heads = flat.normalize();
            way.multiply(1 - NEW).add(gone.multiply(NEW));
        }

        /** How far they get in a tick when they only run on, whichever way they came from. */
        Vector on() {
            return heads.clone().multiply(Math.hypot(way.getX(), way.getZ()));
        }
    }

    private final BloodNightMode mode;
    private final Giant giant;
    private final Random random;
    /** What it can do in this night: as staff have set that, or as it is at first. */
    private final List<GiantAttack> can;
    private final List<GiantAttack> running = new ArrayList<>();
    /** From when on each of them can come again, and from when on it is worth another look at one that did not fit. */
    private final Map<String, Integer> ready = new HashMap<>(), looks = new HashMap<>();
    /** Until when nothing hits them. */
    private final Map<UUID, Integer> spared = new HashMap<>();
    /** How often each of them was hit so far. */
    private final Map<UUID, Integer> hits = new HashMap<>();
    private final Map<UUID, Track> tracks = new HashMap<>();
    /** When it has caught its breath, and when it does something again to somebody who runs. */
    private int age, rests, follows;

    Strikes(BloodNightMode mode, Giant giant, Random random) {
        this.mode = mode;
        this.giant = giant;
        this.random = random;
        this.can = mode.config().isUsual() ? all(mode) : mode.getAttackRegistry().getAll().stream().map(GiantAttack.class::cast).toList();
    }

    /** One of each kind, for the list of attacks. */
    static List<GiantAttack> all(BloodNightMode mode) {
        List<GiantAttack> all = new ArrayList<>();
        for (Melee.Kind kind : Melee.KINDS) all.add(new Melee(mode, kind));
        all.addAll(List.of(new Pounce(mode), new RunningClaw(mode), new CutOff(mode), new GroundSlam(mode), new ReachingArm(mode), new ThrownGround(mode), new CeilingDrop(mode), new Howl(mode), new FallingTower(mode), new Charge(mode), new BuriedHand(mode)));
        return all;
    }

    void tick() {
        age++;
        double runs = mode.config().number(BloodSetting.RUNNERS);
        for (Player player : mode.playing()) {
            Track track = tracks.computeIfAbsent(player.getUniqueId(), id -> new Track());
            track.follow(player.getLocation());
            track.still = way(player).length() >= runs ? 0 : track.still + 1;
            track.sneaks = player.isSneaking() ? track.sneaks + 1 : 0;
        }
        boolean tires = running.stream().anyMatch(attack -> attack.holds() && attack.tires());
        for (GiantAttack attack : List.copyOf(running)) attack.tick();
        running.removeIf(attack -> !attack.isActive());
        if (!tires || isBusy()) return;
        double pace = mode.config().difficulty().get(Knob.PACE);
        rests = age + (int) Math.round(mode.config().ticks(BloodSetting.STRIKE_PAUSE) / pace / Math.max(1, mode.mind().hurry()));
        follows = age + (int) Math.round(mode.mind().follows() / pace);
    }

    /** Is it in the middle of an attack? What it has thrown flies on by itself. */
    boolean isBusy() {
        return running.stream().anyMatch(GiantAttack::holds);
    }

    // ---- Picking one ----

    /** Does something to somebody, or turns to them for that. @return false when there is nothing it can do to them from here */
    boolean strike(Player who) {
        // Right after a hit the next one would be for nothing
        if (isResting() || isBusy() || giant.isActing() || sparedFor(who) > SOONEST) return false;
        Aim aim = aim(who);
        if (age < follows && tracks.get(who.getUniqueId()).still < STOPS) return false;
        List<GiantAttack> fitting = new ArrayList<>();
        for (GiantAttack attack : can) {
            if (!isReady(attack) || age < looks.getOrDefault(attack.getId(), 0)) continue;
            if ((attack.isOnTheRun() || !aim.flees()) && attack.fits(aim, who) && isStillThere(attack, aim, who)) fitting.add(attack);
            else looks.put(attack.getId(), age + attack.looksAgain());
        }
        if (fitting.isEmpty()) return false;
        GiantAttack next = pick(fitting);
        // While it runs it turns to them anyway
        if (!next.isOnTheRun() && aim.far() > BESIDE && Math.abs(aim.at().aside()) > TURNS) {
            giant.stand(Pose.IDLE);
            giant.face(who.getEyeLocation());
            return true;
        }
        begin(next, who);
        return true;
    }

    /** Are they still in its reach when it strikes? What it does on the run goes after them anyway. */
    private boolean isStillThere(GiantAttack attack, Aim aim, Player who) {
        return attack.isOnTheRun() || attack.lead() <= LEAD || attack.fits(aim.from(giant.spot(soon(who, attack.lead()))), who);
    }

    /**
     * It is right in front of somebody and nothing fits, because of whatever is around them. So it tears at that.
     *
     * @return false when it cannot do that either
     */
    boolean tearAt(Player who) {
        if (isResting() || isBusy() || giant.isActing()) return false;
        Aim clear = aim(who).clear();
        for (GiantAttack one : can) {
            if (!(one instanceof Melee attack) || !isReady(attack) || !attack.fits(clear, who)) continue;
            begin(attack, who);
            return true;
        }
        return false;
    }

    /** Does it still catch its breath after an attack? */
    boolean isResting() {
        return age < rests;
    }

    /** For how many ticks it only stays behind somebody, as long as they run. */
    int follows() {
        return Math.max(0, follows - age);
    }

    /** What it is in the middle of, or null. */
    GiantAttack doing() {
        return running.stream().filter(GiantAttack::holds).findFirst().orElse(null);
    }

    private boolean isReady(GiantAttack attack) {
        return age >= ready.getOrDefault(attack.getId(), 0) && isAllowed(attack);
    }

    private boolean isAllowed(GiantAttack attack) {
        return attack.getConfig().isEnabled() && attack.getConfig().getChance() > 0 && (mode.phase() == Phase.CHASE || !attack.isOnlyForTheChase())
                && (mode.test() == null || mode.test().allows(attack.getId()));
    }

    private GiantAttack one(String id) {
        return can.stream().filter(attack -> attack.getId().equals(id)).findFirst().orElseThrow();
    }

    /** May it run right through players? */
    boolean canCharge() {
        return isAllowed(one(Charge.ID));
    }

    /** Runs right at somebody, however long ago it last did that. */
    Charge charge(Player who) {
        return (Charge) begin(one(Charge.ID), who);
    }

    /** May its hands come out of the ground? */
    boolean canGrab() {
        return isAllowed(one(BuriedHand.ID));
    }

    /** One of them does, under somebody. */
    void grab(Player who) {
        begin(one(BuriedHand.ID), who);
    }

    private GiantAttack pick(List<GiantAttack> fitting) {
        double left = random.nextDouble() * fitting.stream().mapToDouble(attack -> attack.getConfig().getChance()).sum();
        for (GiantAttack attack : fitting) {
            left -= attack.getConfig().getChance();
            if (left < 0) return attack;
        }
        return fitting.getLast();
    }

    /** Begins one, whether it fits or not. @param of the one in the list of attacks */
    GiantAttack begin(GiantAttack of, Player who) {
        GiantAttack attack = (GiantAttack) of.newInstance();
        attack.getConfig().copyFrom(of.getConfig());
        ready.put(attack.getId(), age + attack.getConfig().getCooldownTicks());
        running.add(attack);
        attack.spawn(who.getLocation(), who);
        mode.tip(who, attack.answer);
        return attack;
    }

    // ---- Where somebody is ----

    /** Where they are for it, or are about to be. */
    Aim aim(Player who) {
        Location at = who.getLocation();
        boolean upright = giant.hasHeadroom(), reaches = giant.reaches(at);
        Location wall = wall(side(giant.spot(at), upright, giant.size()), who);
        return new Aim(giant.spot(soon(who, LEAD)), giant.stance(), upright, giant.isGrounded(), wall == null || giant.rips(wall), giant.rips() || isWide(who), reaches, giant.isStuck() && !reaches, giant.size(),
                way(who).length(), giant.stance() == Stance.UPRIGHT && mode.mind().pursuit().isStraight() && flees(who) >= mode.config().number(BloodSetting.RUNNERS));
    }

    /** How somebody has been moving lately, in blocks a second. */
    Vector way(Player who) {
        Track track = tracks.get(who.getUniqueId());
        return track == null ? new Vector() : track.way.clone().setY(0).multiply(20);
    }

    /** Have they ducked right when they had to, so that its claws go over them? Whoever sneaks around all the time has not. @param since ticks since its claws have scraped over the ground */
    boolean hasDucked(Player who, int since) {
        Track track = tracks.get(who.getUniqueId());
        return track != null && mode.config().on(BloodSetting.DUCKS) && ducked(track.sneaks, since, mode.config().ticks(BloodSetting.DUCKS_EARLY));
    }

    /** @param sneaks for how many ticks they have been sneaking @param early it also counts when they have begun with that so many ticks before its claws have scraped */
    static boolean ducked(int sneaks, int since, int early) {
        return sneaks > 0 && sneaks <= since + early;
    }

    /** How fast they get away from it, in blocks a second. Less than 0 when they come closer. */
    double flees(Player who) {
        Vector off = who.getLocation().toVector().subtract(giant.at().toVector()).setY(0);
        return off.lengthSquared() < 0.01 ? 0 : off.normalize().dot(way(who));
    }

    /** Where somebody is in so many ticks if they go on like that. */
    Location soon(Player who, double ticks) {
        Track track = tracks.get(who.getUniqueId());
        Location at = who.getLocation();
        return track == null ? at : at.add(track.way.getX() * ticks, 0, track.way.getZ() * ticks);
    }

    /** The same when they only run on from here. Whoever has only just turned is not expected to turn back a little, so to turn aside once more always gets them away from there. */
    Location runsOn(Player who, double ticks) {
        Track track = tracks.get(who.getUniqueId());
        Location at = who.getLocation();
        return track == null ? at : at.add(track.on().multiply(ticks));
    }

    /**
     * The side of it that is towards somebody, as close as it gets to the height they are at. However small it is, that is a whole
     * block above its feet at least, or every little step in the ground would be a wall.
     *
     * @param upright it is on its feet, or gets up for that
     * @param size    how big it is next to its usual size
     */
    static Spot side(Spot at, boolean upright, double size) {
        double part = Math.min(1, SIDES / Math.max(0.01, at.far())), low = Math.max(1, 1 / size);
        return new Spot(at.right() * part, Math.clamp(at.up() + low, low, Math.max(low, upright ? HIGH : LOW)), at.ahead() * part);
    }

    /** The middle of the first firm block between something of it and somebody, or null when nothing is in the way. */
    Location wall(Spot from, Player who) {
        return giant.wall(giant.place(from.right(), from.up(), from.ahead()), who.getLocation().add(0, who.getHeight() / 2, 0));
    }

    /** Is there room to swing at somebody? In a narrow hole its claws only hit what is around that. */
    boolean isWide(Player who) {
        Spot at = giant.spot(who.getLocation());
        double far = Math.max(0.01, at.far()), right = at.right() / far, ahead = at.ahead() / far, up = side(at, true, giant.size()).up();
        return wall(new Spot(right * ALONG + ahead * SWING, up, ahead * ALONG - right * SWING), who) == null
                || wall(new Spot(right * ALONG - ahead * SWING, up, ahead * ALONG + right * SWING), who) == null;
    }

    // ---- Whoever was hit ----

    /** Was somebody hit only just now? Then nothing else hits them for a moment. */
    boolean isSpared(Player who) {
        return sparedFor(who) > 0;
    }

    /** For how many ticks nothing hits them. */
    int sparedFor(Player who) {
        return Math.max(0, spared.getOrDefault(who.getUniqueId(), 0) - age);
    }

    /** How often somebody was hit in this night. */
    int hits(Player who) {
        return hits.getOrDefault(who.getUniqueId(), 0);
    }

    /** Where it runs to in a straight line right now, whoever is in its way, or null. */
    Location straightTo() {
        return running.stream().filter(Charge.class::isInstance).map(attack -> ((Charge) attack).straightTo()).filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** The place it leaps at or is about to, or null. */
    Location leapsAt() {
        return running.stream().filter(Pounce.class::isInstance).map(attack -> ((Pounce) attack).leapsAt()).filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** Where the ground lands that it has ripped out to throw, or null. */
    Location landsAt() {
        return running.stream().filter(ThrownGround.class::isInstance).map(attack -> ((ThrownGround) attack).landsAt()).filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** Something has hit somebody. @param size half hearts, before armor and everything else that softens a hit */
    void landed(Player who, GiantAttack attack, double size) {
        spared.put(who.getUniqueId(), age + mode.config().ticks(BloodSetting.MERCY));
        hits.merge(who.getUniqueId(), 1, Integer::sum);
        if (mode.test() != null) mode.test().reached(who, attack.getId(), size);
        if (mode.phase() == Phase.STEALTH) mode.stealth().stalker().caught(who);
        else mode.mind().caught(who, attack.isItself());
    }

    /** Nothing carries them away from it any more: boats and minecarts break, and animals lose their rider. */
    static void unseat(Player who) {
        Entity seat = who.getVehicle();
        if (seat == null) return;
        who.leaveVehicle();
        if (((CraftEntity) seat).getHandle() instanceof VehicleEntity craft && craft.level() instanceof ServerLevel level) {
            craft.hurtServer(level, level.damageSources().generic(), SMASH);
        }
    }

    /** The night is over. */
    void clear() {
        running.forEach(AbstractAttack::cleanup);
        running.clear();
    }
}
