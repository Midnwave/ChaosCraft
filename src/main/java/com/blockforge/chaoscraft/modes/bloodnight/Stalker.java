package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Attention.Clue;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Shout;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * What the giant does while it looks for players: it comes for whoever it is sure about, has a look at whatever has made it
 * curious, and searches the places where somebody could be.
 */
final class Stalker {
    private enum Errand {
        STROLL("walks around"), LOOK("goes to have a look"), SEARCH("searches around somebody"), BED("looks at a bed"), KNOCK("feels for caves"), GUARD("guards a blood heart");

        /** For staff. */
        final String says;

        Errand(String says) {
            this.says = says;
        }
    }

    /** It makes up its mind again after so many ticks. */
    private static final int DECIDES = 5;
    /** How far it turns to each side when it looks around, in degrees, and how many ticks that takes from one side to the other and back. */
    private static final double SWEEP = 100;
    private static final int SWING = 100;
    /** It looks at something that is so far ahead then and so much lower than its eyes, in blocks. */
    private static final double GAZE = 12, LOWER = 4;
    /** It only goes somewhere else when whoever it wants to look at has moved that far. */
    private static final double MOVED = 6;
    /** Something so far below the surface is in a cave. */
    private static final int DEEP = 5;
    /** So close to a place it does not have to go on, and so close to a bed it has to be, in blocks. */
    private static final double CLOSE = 3.5, BED_CLOSE = 16;
    /** It guards a heart from so far away, and whoever is that close to one is told, in blocks. */
    private static final double GUARD_FROM = 4, GUARD_TO = 8, GUARD_TOLD = 32;
    /** When there is nobody to search around it thinks of that again after so many ticks. */
    private static final int SOON = 100;
    /** It can reach into a hole when somebody is no further away than this, in blocks at its usual size. */
    private static final double REACHES = 11, REACHES_UP = 5;
    /** So far above their heads somebody in a cave hears it knock. */
    private static final double ABOVE = 9;
    /** So far to the side of where somebody looks it is behind them, in degrees. */
    private static final double BEHIND = 110;
    /** And no higher or lower than so many blocks: on top of a hill it is not right behind anybody. */
    private static final double LEVEL = 5;
    /** Ticks after which it can no longer look somebody in the face. */
    private static final int GLIMPSE = 10;
    /** Before the night began, in ticks. */
    private static final int LONG_AGO = -1_000_000;

    private final Stealth stealth;
    private final BloodNightMode mode;
    private final Giant giant;
    private final Footholds footholds;
    private final Attention attention;
    private final Random random;

    private int age;
    /** How many there were at the most. */
    private int most;
    /** Whom it comes for, or null, since when, and when it got to them, or -1. */
    private Hider prey;
    private int since, met;
    /** For how many ticks it could not do anything to them although it reaches them. */
    private int idle;
    /** When it last was after somebody, or had a feeling where one is. */
    private int foundAt;
    /** What it is busy with, or null, how much had been noticed about that when it last looked, and for how many ticks there has been nothing new. */
    private Clue clue;
    private int news, quiet;
    /** Which way they were going when it last noticed them, and whether they were going at all. */
    private double wayX, wayZ;
    private boolean went;
    /** For how many ticks it still stands there and screams, when it has last seen somebody and done that, for how many it lets whoever it has just hit run, and for how many it goes away after that. */
    private int roaring, roared = LONG_AGO, lets, rests;

    private Errand errand = Errand.STROLL;
    /** Where it goes for that, or null when it has nothing to do, how, and whether that is still a long way. */
    private Location to;
    private Gait gait = Gait.WANDER;
    private boolean hurries;
    /** For how many ticks it has been on its way and been there, and how long it stays. */
    private int going, there, stays;
    /** Around whom it searches or whose cave it feels for, or null. */
    private Hider about;
    /** What it looks to when it is there, in degrees. */
    private double ahead;
    private int knocked, tapsIn, reachesIn;
    /** When it does those things again. */
    private int searchAt, bedAt, knockAt, creepAt, guardAt;

    /** Where it comes out of the ground again, for how many ticks it is still under it, and behind whom it wants to be then, or null. */
    private Location outNear;
    private double outFrom, outTo;
    private int under;
    private Hider behind;
    /** It has left everybody alone for a while. */
    private boolean rested;

    Stalker(Stealth stealth, Footholds footholds) {
        this.stealth = stealth;
        this.mode = stealth.mode();
        this.giant = stealth.giant();
        this.footholds = footholds;
        this.attention = stealth.attention();
        this.random = stealth.random();
        searchAt = ticks(BloodSetting.SEARCH_EVERY);
        bedAt = ticks(BloodSetting.BED_EVERY) / 2;
        guardAt = ticks(BloodSetting.GUARD_EVERY);
    }

    private int ticks(BloodSetting setting) {
        return mode.config().ticks(setting);
    }

    private double number(BloodSetting setting) {
        return mode.config().number(setting);
    }

    void tick() {
        age++;
        // Also when it is in the middle of a strike right then
        if (prey != null && met < 0 && giant.isUp() && giant.distance(prey.at) <= Targets.THERE) met = age;
        // What it has begun to do to somebody it finishes first
        if (giant.isDead() || mode.strikes().isBusy()) return;
        if (!giant.isUp()) {
            comeOut();
            return;
        }
        // First it has to be out of the ground
        if (giant.doing() == Pose.SPAWN || giant.doing() == Pose.EMERGE) return;
        most = Math.max(most, stealth.hiders().size());
        if (age % Math.max(1, ticks(BloodSetting.LAST_EVERY)) == 0) knowsTheLast();
        if (age % DECIDES == 0 || prey == null && to == null) decide();
        if (!giant.isUp()) return;
        if (prey != null) foundAt = age;
        if (prey != null) hunt();
        else if (to == null) next();
        else goOn();
    }

    private boolean isFair(Hider hider) {
        return !hider.safe && mode.isPlaying(hider.player);
    }

    /** With only a few of them left it always has an idea where they are. */
    private void knowsTheLast() {
        int last = mode.config().whole(BloodSetting.LAST_KNOWN);
        if (most <= last || stealth.hiders().size() > last) return;
        double roughly = number(BloodSetting.LAST_TELLS);
        for (Hider hider : stealth.hiders()) {
            if (isFair(hider)) attention.notice(hider.id, Sense.LAST, hider.at.getX(), hider.at.getY(), hider.at.getZ(), roughly, roughly);
        }
    }

    // ---- What it wants to do ----

    private void decide() {
        Location at = giant.at();
        Attention.Rules rules = attention.rules();
        Clue sure = attention.sure(at.getX(), at.getY(), at.getZ(), clue);
        if (sure != null) {
            if (prey == null || !sure.who.equals(prey.id)) comeFor(sure);
            return;
        }
        if (prey != null) return;
        // It does not leave what it has begun for every little thing
        double least = errand == Errand.STROLL || errand == Errand.LOOK || errand == Errand.GUARD ? rules.looks() : rules.hurries();
        Clue best = attention.best(at.getX(), at.getY(), at.getZ(), least, clue);
        if (best == null || best == clue && (best.news == news || best.distance(to.getX(), to.getY(), to.getZ()) < MOVED + vague(best))) return;
        look(best);
    }

    /** How far from where it thinks something is that could really be, in blocks. */
    private double vague(Clue about) {
        return number(BloodSetting.LOOKS_BESIDE) * (1 - about.sure);
    }

    /** Goes to where it has noticed something. The less it knows about it, the less right that is. */
    private void look(Clue at) {
        giant.breakOff();
        clue = at;
        news = at.news;
        about = null;
        double vague = vague(at);
        Location place = surface(at.x + vague * (2 * random.nextDouble() - 1), at.y, at.z + vague * (2 * random.nextDouble() - 1));
        int looks = ticks(BloodSetting.LOOKS_FOR);
        if (at.why == Sense.MEMORY) looks = Math.max(looks, ticks(BloodSetting.REMEMBERS) / 2);
        go(Errand.LOOK, at.sure >= attention.rules().hurries() ? Gait.PROWL : Gait.WANDER, place, looks);
    }

    /** Where it can stand to look at something: on the ground there, or above it when that is in a cave. */
    private Location surface(double x, double y, double z) {
        int ground = stealth.land().ground((int) Math.floor(x), (int) Math.floor(z)) + 1;
        return new Location(mode.world(), x, ground > y + DEEP || ground < y ? ground : y, z);
    }

    /** It has nothing on its mind, so it finds something to do. */
    private void next() {
        clue = null;
        about = null;
        if (hunch()) return;
        if (age >= knockAt && knock(below(number(BloodSetting.KNOCK_WITHIN)))) return;
        if (search() || guard() || bed()) return;
        List<Hider> all = List.copyOf(stealth.hiders());
        Location middle = all.isEmpty() ? giant.at() : all.get(random.nextInt(all.size())).at;
        Location place = footholds.find(giant.room(), middle, number(BloodSetting.STROLL_FROM), most(BloodSetting.STROLL_FROM, BloodSetting.STROLL_TO), List.of());
        int stands = ticks(BloodSetting.STANDS_LEAST);
        go(Errand.STROLL, Gait.WANDER, place == null ? giant.at() : place, stands + random.nextInt(Math.max(1, ticks(BloodSetting.STANDS_MOST) - stands)));
    }

    /** When it has found nobody for a while it gets a feeling where one of them is: whoever it has not known anything about for the longest. @return whether it goes there now */
    private boolean hunch() {
        int after = ticks(BloodSetting.HUNCH_AFTER);
        if (after <= 0 || age - foundAt < after) return false;
        Hider who = stealth.hiders().stream().filter(this::isFair).min(Comparator.comparingInt(hider -> Math.max(hider.noticedAt, hider.feltAt))).orElse(null);
        if (who == null) return false;
        foundAt = who.feltAt = age;
        double tells = number(BloodSetting.HUNCH_TELLS);
        look(attention.notice(who.id, Sense.HUNCH, who.at.getX(), who.at.getY(), who.at.getZ(), tells, tells));
        mode.tip(who.player, "It has a feeling where you are, and comes to look. Go somewhere else, and be quiet.");
        return true;
    }

    /** The higher one of two settings that belong together, never less than the lower one. */
    private double most(BloodSetting from, BloodSetting to) {
        return Math.max(number(from), number(to));
    }

    private void go(Errand errand, Gait gait, Location to, int stays) {
        this.errand = errand;
        this.gait = gait;
        this.to = to;
        this.stays = stays;
        going = there = knocked = tapsIn = reachesIn = 0;
        hurries = true;
        giant.watch(null);
        if (giant.distance(to) > number(BloodSetting.TRAVEL_FROM)) travel(to, ticks(BloodSetting.TRAVEL_SECONDS));
    }

    // ---- What it does when it does not know anything ----

    private void goOn() {
        if (reachesIn > 0 && --reachesIn == 0) feel();
        if (tapsIn > 0 && --tapsIn == 0) knocks();
        if (giant.isActing()) return;
        if (there == 0) {
            boolean close = Math.hypot(giant.at().getX() - to.getX(), giant.at().getZ() - to.getZ()) <= CLOSE;
            if (!close && !giant.isThere() && ++going <= ticks(BloodSetting.GIVES_UP)) {
                hurries &= giant.distance(to) > number(BloodSetting.HURRIES_FROM);
                giant.go(hurries ? Gait.PROWL : gait, to.getBlockX(), to.getBlockY(), to.getBlockZ());
                return;
            }
            giant.stand(errand == Errand.STROLL && random.nextBoolean() ? Pose.IDLE : Pose.WATCH);
            ahead = Math.toRadians(giant.at().getYaw());
            if (about != null) ahead = Math.atan2(giant.at().getX() - about.at.getX(), about.at.getZ() - giant.at().getZ());
        }
        there++;
        switch (errand) {
            case STROLL -> {
                if (there > stays) next();
            }
            case GUARD -> {
                lookAround();
                if (there > stays) next();
            }
            case LOOK -> {
                lookAround();
                if (there <= stays) return;
                // There is nothing
                attention.forget(clue);
                next();
            }
            case SEARCH -> searchOn();
            case BED -> {
                lookAround();
                if (there <= stays) return;
                if (giant.distance(to) <= BED_CLOSE) find(Sense.BEDS, to, stealth.senses().range(Sense.BEDS));
                next();
            }
            case KNOCK -> knockOn();
        }
    }

    /** Turns its head from one side to the other, and the rest of itself after it. */
    private void lookAround() {
        double yaw = ahead + Math.toRadians(SWEEP) * Math.sin(2 * Math.PI * there / SWING);
        giant.watch(giant.eyes().add(-Math.sin(yaw) * GAZE, -LOWER, Math.cos(yaw) * GAZE));
    }

    /** Whoever is so close to something is found. */
    private void find(Sense why, Location around, double blocks) {
        for (Hider hider : stealth.hiders()) if (hider.distance(around) <= blocks) stealth.call(hider, why, Double.MAX_VALUE, 1);
    }

    // ---- Searching ----

    /** @return whether it goes to search around somebody now */
    private boolean search() {
        int every = ticks(BloodSetting.SEARCH_EVERY);
        if (every <= 0 || age < searchAt) return false;
        List<UUID> fair = stealth.hiders().stream().filter(this::isFair).map(hider -> hider.id).toList();
        UUID longest = stealth.spots().longest(fair, ticks(BloodSetting.SEARCH_STAYS));
        if (longest == null) {
            searchAt = age + SOON;
            return false;
        }
        searchAt = age + every;
        Hider who = stealth.hider(longest);
        stealth.scares().laugh(who.at, giant.eyes());
        if (who.under && knock(who)) return true;
        about = who;
        Location place = footholds.find(giant.room(), who.at, number(BloodSetting.SEARCH_FROM) * giant.size(), most(BloodSetting.SEARCH_FROM, BloodSetting.SEARCH_TO) * giant.size(), List.of());
        go(Errand.SEARCH, Gait.WANDER, place == null ? surface(who.at.getX(), who.at.getY(), who.at.getZ()) : place, ticks(BloodSetting.SEARCH_SECONDS));
        return true;
    }

    /** It looks around, and in the end it reaches into the hole where somebody could be. */
    private void searchOn() {
        int faces = Math.max(1, ticks(BloodSetting.SEARCH_FACES));
        if (there <= stays) {
            lookAround();
        } else if (there <= stays + faces && about != null && isFair(about) && canReach(about.at)) {
            giant.face(about.at);
            if (there < stays + faces) return;
            giant.act(Pose.REACH, null);
            reachesIn = (int) (giant.when(Pose.REACH, "swipe") * 20) + 1;
        } else {
            next();
        }
    }

    private boolean canReach(Location who) {
        Location at = giant.at();
        return Math.hypot(at.getX() - who.getX(), at.getZ() - who.getZ()) <= REACHES * giant.size() && Math.abs(at.getY() - who.getY()) <= REACHES_UP * giant.size();
    }

    /** Its hand is in there. Whoever is close to it and has no wall in between is found. */
    private void feel() {
        for (Hider hider : stealth.hiders()) if (Arm.gets(giant, giant.at(), hider.at)) stealth.call(hider, Sense.HAND, Double.MAX_VALUE, 1);
    }

    /** @return whether it goes to a blood heart now, to wait there for whoever wants to squeeze it */
    private boolean guard() {
        int every = ticks(BloodSetting.GUARD_EVERY);
        if (every <= 0 || age < guardAt) return false;
        List<Hider> fair = stealth.hiders().stream().filter(this::isFair).toList();
        Location heart = null;
        double least = Double.MAX_VALUE;
        for (Location at : stealth.hearts().places()) {
            for (Hider hider : fair) {
                double far = hider.distance(at);
                if (far >= least) continue;
                least = far;
                heart = at;
            }
        }
        if (heart == null) {
            guardAt = age + SOON;
            return false;
        }
        guardAt = age + every;
        Location place = footholds.find(giant.room(), heart, GUARD_FROM, GUARD_TO, List.of());
        go(Errand.GUARD, Gait.WANDER, place == null ? heart : place, ticks(BloodSetting.GUARD_SECONDS));
        for (Hider hider : fair) if (hider.distance(heart) <= GUARD_TOLD) mode.tip(hider.player, "It goes to guard the blood heart near you. Wait until it has gone, or lure it away.");
        return true;
    }

    /** @return whether it goes to look at a bed now */
    private boolean bed() {
        int every = ticks(BloodSetting.BED_EVERY);
        if (every <= 0 || age < bedAt || stealth.senses().range(Sense.BEDS) <= 0) return false;
        bedAt = age + every;
        Location bed = stealth.homes().bed(giant, number(BloodSetting.BED_WITHIN), random, age);
        if (bed != null) go(Errand.BED, Gait.WANDER, bed, ticks(BloodSetting.BED_SECONDS));
        return bed != null;
    }

    // ---- What is below it ----

    /** Somebody in a cave who is that close to being below it, or null. */
    private Hider below(double blocks) {
        for (Hider hider : stealth.hiders()) if (isBelow(hider, blocks)) return hider;
        return null;
    }

    private boolean isBelow(Hider hider, double blocks) {
        Location at = giant.at();
        double down = at.getY() - hider.at.getY();
        return hider.under && isFair(hider) && down > 0 && down <= stealth.senses().range(Sense.HOLLOW)
                && Math.hypot(at.getX() - hider.at.getX(), at.getZ() - hider.at.getZ()) <= blocks;
    }

    /** Goes to feel for a cave above somebody. @return false when it does not do that */
    private boolean knock(Hider who) {
        if (who == null || stealth.senses().range(Sense.HOLLOW) <= 0) return false;
        knockAt = age + ticks(BloodSetting.KNOCK_EVERY);
        about = who;
        double off = number(BloodSetting.KNOCK_FEELS) / 2;
        go(Errand.KNOCK, Gait.WANDER, surface(who.at.getX() + off * (2 * random.nextDouble() - 1), who.at.getY(), who.at.getZ() + off * (2 * random.nextDouble() - 1)), 0);
        return true;
    }

    private void knockOn() {
        if (knocked++ < mode.config().whole(BloodSetting.KNOCK_TIMES)) {
            giant.act(Pose.TAP, null);
            tapsIn = (int) (giant.when(Pose.TAP, "tap") * 20) + 1;
            return;
        }
        // They had enough time to get away from here
        for (Hider hider : stealth.hiders()) if (isBelow(hider, number(BloodSetting.KNOCK_FEELS))) stealth.call(hider, Sense.HOLLOW, Double.MAX_VALUE, 1);
        next();
    }

    /** Everyone in the caves below hears it over their heads. */
    private void knocks() {
        for (Hider hider : stealth.hiders()) {
            if (!isBelow(hider, number(BloodSetting.KNOCK_WITHIN))) continue;
            for (Noise noise : Noise.of(mode.config().text(Text.TAP))) noise.play(hider.player, hider.head().add(0, ABOVE, 0), 0);
            mode.tip(hider.player, "It knocks on the ground above you. Get away from here.");
        }
    }

    // ---- When it knows where somebody is ----

    private void comeFor(Clue sure) {
        Hider who = stealth.hider(sure.who);
        if (who == null) {
            attention.forget(sure);
            return;
        }
        giant.breakOff();
        stealth.found(who);
        prey = who;
        since = age;
        met = -1;
        clue = sure;
        to = null;
        roaring = lets = rests = idle = 0;
        isNew();
        if (sure.why == Sense.SIGHT) {
            roar();
        } else if (mode.config().on(BloodSetting.BREATH_COMES) && age >= creepAt && !who.roofed && giant.distance(who.at) >= number(BloodSetting.BREATH_FROM)) {
            creepAt = age + ticks(BloodSetting.BREATH_AGAIN);
            stealth.scares().breathe(who.player);
            // When it does not work out to be right behind them it is still closer than before
            travel(who.at, number(BloodSetting.BREATH_ELSE_FROM), most(BloodSetting.BREATH_ELSE_FROM, BloodSetting.BREATH_ELSE_TO), ticks(BloodSetting.BREATH_AFTER), who);
        } else {
            giant.screamAt(who.player);
            if (giant.distance(who.at) > number(BloodSetting.TRAVEL_FROM)) travel(who.at, ticks(BloodSetting.TRAVEL_SECONDS));
        }
    }

    /** There is something new about whoever it comes for. */
    private void isNew() {
        news = clue.news;
        quiet = 0;
        wayX = prey.wayX;
        wayZ = prey.wayZ;
        went = prey.isGoing();
    }

    private void hunt() {
        if (!isFair(prey) || attention.about(prey.id) != clue) {
            giant.breakOff();
            leave();
            return;
        }
        Player player = prey.player;
        Location place = new Location(mode.world(), clue.x, clue.y, clue.z);
        if (lets > 0) {
            if (lets == ticks(BloodSetting.HEAD_START)) giant.act(Pose.ROAR, Text.NATURAL_SCREAM);
            else if (!giant.isActing()) giant.stand(Pose.WATCH);
            giant.watch(age - prey.seenAt <= GLIMPSE ? player.getEyeLocation() : place.add(0, 1, 0));
            // Whoever is out of its sight by now is that much closer to being safe
            if (clue.news != news) isNew();
            else quiet++;
            if (--lets == 0) giant.breakOff();
            return;
        }
        if (rests > 0) {
            goAway(rests);
            return;
        }
        if (roaring > 0) {
            giant.watch(player.getEyeLocation());
            if (--roaring == 0) giant.breakOff();
            return;
        }
        if (giant.isActing()) return;
        // Nobody has it on their heels for too long, as in the chase. The way to them does not count
        if (met >= 0 && age - met >= ticks(BloodSetting.TURN_MOST)) {
            mode.tip(player, "It has given up on you for now.");
            goAway(Math.max(ticks(BloodSetting.TRAVEL_SECONDS), mode.mind().rest(stealth.hiders().size())));
            return;
        }
        if (prey.seen >= 1 && age - prey.seenAt <= GLIMPSE && age - roared >= ticks(BloodSetting.ROAR_AGAIN)) {
            roar();
            return;
        }
        // Only when it really knows where they are right now
        if (mode.config().on(BloodSetting.STRIKES_EARLY) && age - prey.noticedAt <= GLIMPSE && strikes(player)) return;
        if (clue.news != news) isNew();
        else quiet++;
        // What it only knows from somebody else it has to look at first
        boolean looked = prey.noticedAt >= since || giant.isThere();
        if (quiet >= ticks(BloodSetting.LOSES) && looked || quiet >= ticks(BloodSetting.GIVES_UP)) {
            lose();
            return;
        }
        int near = idle > GiantMind.IDLE ? GiantMind.CLOSER : giant.near();
        if (age - prey.noticedAt <= GLIMPSE) {
            mode.mind().pursuit().prowl(player, near);
        } else {
            // It only knows where they were
            mode.mind().pursuit().stop();
            giant.go(Gait.PROWL, place.getBlockX(), place.getBlockY(), place.getBlockZ(), near);
        }
        giant.watch(age - prey.seenAt <= GLIMPSE ? player.getEyeLocation() : place.add(0, 1, 0));
    }

    /** Strikes at them. When it is right in front of them and cannot because of what is around them, it tears at that after a moment. @return whether it is busy with that now */
    private boolean strikes(Player player) {
        if (mode.strikes().strike(player)) {
            idle = 0;
            return true;
        }
        if (mode.strikes().isResting()) return false;
        idle = giant.reaches(player.getLocation()) ? idle + 1 : 0;
        return idle >= GiantMind.TEARS && mode.strikes().tearAt(player);
    }

    /** It has seen them, and lets them know. */
    private void roar() {
        roared = age;
        roaring = ticks(BloodSetting.ROAR_SECONDS);
        giant.watch(prey.player.getEyeLocation());
        giant.act(Pose.ROAR, Text.BIG_SCREAM);
        mode.hud().burst(prey.player, NightScreen.STRENGTHS, ticks(BloodSetting.ROAR_STATIC));
        mode.hud().play(prey.player, Text.SPOTTED);
        mode.tip(prey.player, "It has seen you. Get out of its sight and stay quiet.");
    }

    /** Its claws have got somebody. It would rather see them run than have it over with that soon, and when there are only a few of them it goes away after that. */
    void caught(Player who) {
        if (prey == null || prey.player != who) return;
        if (met < 0) met = age;
        lets = ticks(BloodSetting.HEAD_START);
        rests = Math.max(0, mode.mind().rest(stealth.hiders().size()) - lets);
        if (lets > 0) mode.tip(who, "It lets you run. Get out of its sight and stay quiet.");
    }

    /** Leaves everybody alone for so many ticks. When it comes back it has to find them again. */
    private void goAway(int ticks) {
        Location from = prey.at;
        attention.forget(clue);
        leave();
        travel(from, ticks);
        rested = true;
    }

    /** They got away from it. It guesses which way, and has a look there. */
    private void lose() {
        Hider lost = prey;
        Clue last = clue;
        attention.forget(last);
        leave();
        lost.seen = 0;
        mode.tip(lost.player, (lost.hidden && lost.bushes > 0 || lost.under && lost.caves > 0) && stealth.senses().learned(1) > 1
                ? "It has lost you, but it knows by now how you hide. That does not work as well any more." : "It has lost you. It still looks around here.");
        if (number(BloodSetting.REMEMBERS) <= 0) return;
        double far = went ? number(BloodSetting.MEMORY_BLOCKS) : 0, tells = number(BloodSetting.MEMORY_TELLS);
        Location guess = surface(last.x + wayX * far, last.y, last.z + wayZ * far);
        attention.notice(lost.id, Sense.MEMORY, guess.getX(), guess.getY(), guess.getZ(), tells, tells);
    }

    private void leave() {
        prey = null;
        clue = null;
        to = null;
        roaring = lets = rests = 0;
        errand = Errand.STROLL;
        giant.watch(null);
    }

    // ---- Through the ground ----

    /** Goes into the ground, and after so many ticks it comes out again, not too close to a place. */
    private void travel(Location near, int ticks) {
        travel(near, number(BloodSetting.TRAVEL_OUT_FROM), most(BloodSetting.TRAVEL_OUT_FROM, BloodSetting.TRAVEL_OUT_TO), ticks, null);
    }

    /** @param behind behind whom it would like to be then, or null */
    private void travel(Location near, double from, double to, int ticks, Hider behind) {
        outNear = near.clone();
        outFrom = from;
        outTo = to;
        under = ticks;
        this.behind = behind;
        giant.dive();
    }

    private void comeOut() {
        if (!giant.isGone() || --under > 0) return;
        Hider who = behind;
        behind = null;
        if (who != null && who == prey && isFair(who) && !who.roofed && comeOutBehind(who)) return;
        boolean back = rested;
        rested = false;
        // They had a lot of time to go somewhere else
        if (back && !stealth.hiders().isEmpty()) outNear = List.copyOf(stealth.hiders()).get(random.nextInt(stealth.hiders().size())).at;
        Location at = footholds.findUnseen(giant.room(), outNear, outFrom, outTo, stealth.hiders().stream().map(Hider::head).toList());
        // None of the land there is loaded
        if (at == null) at = surface(giant.at().getX(), giant.at().getY(), giant.at().getZ());
        if (!back) {
            rise(at, outNear, null);
            return;
        }
        // It has no idea where they are, so it does not look right at them
        double angle = random.nextDouble() * 2 * Math.PI;
        rise(at, at.clone().add(Math.cos(angle), 0, Math.sin(angle)), Text.NATURAL_SCREAM);
    }

    private void rise(Location at, Location to, Text voice) {
        at.setDirection(to.toVector().subtract(at.toVector()).setY(0));
        giant.rise(at, voice);
    }

    /** Whoever has just heard it breathe finds it right behind them. @return false when there is no room for it */
    private boolean comeOutBehind(Hider who) {
        Location head = who.head();
        Location at = footholds.find(giant.room(), who.at, number(BloodSetting.BREATH_BEHIND_FROM), most(BloodSetting.BREATH_BEHIND_FROM, BloodSetting.BREATH_BEHIND_TO), List.of(),
                there -> Math.abs(there.getY() - who.at.getY()) <= LEVEL && Sight.aside(head.getX(), head.getZ(), head.getYaw(), there.getX(), there.getZ()) >= BEHIND);
        if (at == null) return false;
        rise(at, who.at, Text.BIG_SCREAM);
        roared = age;
        mode.hud().burst(who.player, NightScreen.STRENGTHS, ticks(BloodSetting.ROAR_STATIC));
        if (mode.config().on(BloodSetting.FOUND_YOU)) mode.hud().shout(who.player, mode.config().shout(Shout.FOUND, who.player.getName()), ticks(BloodSetting.FOUND_SECONDS));
        attention.notice(who.id, clue.why, who.at.getX(), who.at.getY(), who.at.getZ(), 1, 1);
        isNew();
        return true;
    }

    // ---- What the others ask ----

    /** Whom it comes for, or null. */
    Hider prey() {
        return prey;
    }

    /** What it is busy with, or null. */
    Clue clue() {
        return clue;
    }

    /** Is it at a blood heart, or on its way there, to wait for somebody? */
    boolean guards() {
        return prey == null && errand == Errand.GUARD;
    }

    /** Has it just hit whoever it comes for, and lets them run? */
    boolean lets() {
        return lets > 0;
    }

    /** What it spends its time with, for a report. */
    String doing() {
        if (mode.strikes().isBusy()) return "striking";
        if (!giant.isUp()) return "under the ground";
        if (prey == null) return to != null && there == 0 ? "on its way: " + errand.says : errand.says;
        return lets > 0 ? "letting them run" : roaring > 0 ? "screaming at somebody" : "after somebody";
    }

    /** In a few words, for staff. */
    String says() {
        String why = clue == null ? "" : ", because it " + clue.why.says;
        return prey != null ? "comes for " + prey.player.getName() + why : errand.says + why;
    }
}
