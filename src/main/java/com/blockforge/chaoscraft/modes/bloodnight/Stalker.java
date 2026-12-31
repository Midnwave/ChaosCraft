package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Attention.Clue;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Shout;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * What the giant does while it looks for players: it comes for whoever it is sure about, has a look at whatever has made it
 * curious, and searches the places where somebody could be.
 */
final class Stalker {
    private enum Errand {
        STROLL("walks around"), LOOK("goes to have a look"), SEARCH("searches around somebody"), BED("looks at a bed"), KNOCK("feels for caves");

        /** For staff. */
        final String says;

        Errand(String says) {
            this.says = says;
        }
    }

    /** It makes up its mind again after so many ticks, and gives up on getting somewhere after so many. */
    private static final int DECIDES = 5, GIVES_UP = 500;
    /** So far from somebody it walks around, in blocks, and stands there for so many ticks. */
    private static final double STROLLS_FROM = 12, STROLLS_TO = 40;
    private static final int STANDS = 50, STANDS_MORE = 110;
    /** For so many ticks it looks around where it has noticed something, where it searches and at a bed. */
    private static final int LOOKS = 70, SEARCHES = 100, AT_A_BED = 60;
    /** How far it turns to each side then, in degrees, and how many ticks that takes from one side to the other and back. */
    private static final double SWEEP = 100;
    private static final int SWING = 100;
    /** It looks at something that is so far ahead then and so much lower than its eyes, in blocks. */
    private static final double GAZE = 12, LOWER = 4;
    /** When not more than so many are left of more than that it knows roughly where they are: so sure it is about that, and so often it gets to know it, in ticks. */
    private static final double ROUGHLY = 0.45;
    private static final int KNOWS_AGAIN = 400;
    /** What it knows nothing about but that it is there could be so far from where it thinks, in blocks. */
    private static final double VAGUE = 10;
    /** It only goes somewhere else when whoever it wants to look at has moved that far. */
    private static final double MOVED = 6;
    /** Something so far below the surface is in a cave. */
    private static final int DEEP = 5;
    /** So close to a place it does not have to go on, and from further away than this it hurries on all fours at first, in blocks. */
    private static final double CLOSE = 3.5, HURRIES_FROM = 26;

    /** Whoever it searches around has been in the same place for so many ticks at least, and it looks so far from them, in blocks at its usual size. */
    private static final int STILL = 160, SOON = 100;
    private static final double SEARCHES_FROM = 5, SEARCHES_TO = 12;
    /** Ticks until it looks at the next bed, how far it goes for that, and how close to it it has to be. */
    private static final int BED_AGAIN = 900;
    private static final double BED_WITHIN = 80, BED_CLOSE = 16;

    /** It turns to a hole for so many ticks before it reaches in, when somebody is no further away than this, in blocks at its usual size. */
    private static final int FACES = 20;
    private static final double REACHES = 11, REACHES_UP = 5;

    /** How often it knocks, and until it does that again, in ticks. */
    private static final int KNOCKS = 2, KNOCK_AGAIN = 500;
    /** It stops to knock when somebody is so close to being below it, and finds whoever still is so close after that, in blocks to the side. */
    private static final double KNOCKS_WITHIN = 14, FEELS_WITHIN = 7;
    /** So far above their heads somebody in a cave hears it. */
    private static final double ABOVE = 9;

    /** What is further away than this it gets to through the ground, and comes out again so far from there, in blocks. */
    private static final double FAR = 90, OUT_FROM = 35, OUT_TO = 55;
    private static final int UNDER = 40;
    /** After the breath: from so far away at least, after so many ticks, so close behind them, and not again for a while. */
    private static final double CREEPS_FROM = 48, BEHIND_FROM = 9, BEHIND_TO = 14, BEHIND = 110;
    /** And no higher or lower than so many blocks: on top of a hill it is not right behind anybody. */
    private static final double LEVEL = 5;
    private static final int BREATHES = 75, CREEPS_AGAIN = 1500;
    /** When that does not work out it is still closer than before. */
    private static final double OTHERWISE_FROM = 18, OTHERWISE_TO = 40;
    /** How long the screen says that it has found them. */
    private static final int FOUND = 30;

    /** It screams at whoever it sees for so many ticks before it runs, and not again for a while. */
    private static final int ROARS = 36, ROARS_AGAIN = 400, STATIC = 30;
    /** So far it guesses somebody has got since it lost them, and how sure it is about that. */
    static final double GUESSES = 14;
    private static final double GUESS = 0.65;
    /** Ticks after which it can no longer look somebody in the face. */
    private static final int GLIMPSE = 10;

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
    /** What it is busy with, or null, how much had been noticed about that when it last looked, and for how many ticks there has been nothing new. */
    private Clue clue;
    private int news, quiet;
    /** Which way they were going when it last noticed them, and whether they were going at all. */
    private double wayX, wayZ;
    private boolean went;
    /** For how many ticks it still stands there and screams, when it has last seen somebody and done that, for how many it lets whoever it has just hit run, and for how many it goes away after that. */
    private int roaring, roared = -ROARS_AGAIN, lets, rests;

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
    private int searchAt, bedAt = BED_AGAIN / 2, knockAt, creepAt;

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
        searchAt = mode.config().ticks(BloodSetting.SEARCH_EVERY);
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
        if (age % KNOWS_AGAIN == 0) knowsTheLast();
        if (age % DECIDES == 0 || prey == null && to == null) decide();
        if (!giant.isUp()) return;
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
        for (Hider hider : stealth.hiders()) {
            if (isFair(hider)) attention.notice(hider.id, Sense.LAST, hider.at.getX(), hider.at.getY(), hider.at.getZ(), ROUGHLY, ROUGHLY);
        }
    }

    // ---- What it wants to do ----

    private void decide() {
        Location at = giant.at();
        Clue sure = attention.best(at.getX(), at.getY(), at.getZ(), Attention.SURE, clue);
        if (sure != null) {
            if (prey == null || !sure.who.equals(prey.id)) comeFor(sure);
            return;
        }
        if (prey != null) return;
        // It does not leave what it has begun for every little thing
        double least = errand == Errand.STROLL || errand == Errand.LOOK ? Attention.LOOKS : Attention.HURRIES;
        Clue best = attention.best(at.getX(), at.getY(), at.getZ(), least, clue);
        if (best == null || best == clue && (best.news == news || best.distance(to.getX(), to.getY(), to.getZ()) < MOVED + VAGUE * (1 - best.sure))) return;
        look(best);
    }

    /** Goes to where it has noticed something. The less it knows about it, the less right that is. */
    private void look(Clue at) {
        giant.breakOff();
        clue = at;
        news = at.news;
        about = null;
        double vague = VAGUE * (1 - at.sure);
        Location place = surface(at.x + vague * (2 * random.nextDouble() - 1), at.y, at.z + vague * (2 * random.nextDouble() - 1));
        int looks = at.why == Sense.MEMORY ? Math.max(LOOKS, mode.config().ticks(BloodSetting.REMEMBERS) / 2) : LOOKS;
        go(Errand.LOOK, at.sure >= Attention.HURRIES ? Gait.PROWL : Gait.WANDER, place, looks);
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
        if (age >= knockAt && knock(below(KNOCKS_WITHIN))) return;
        if (search() || bed()) return;
        List<Hider> all = List.copyOf(stealth.hiders());
        Location middle = all.isEmpty() ? giant.at() : all.get(random.nextInt(all.size())).at;
        Location place = footholds.find(giant.room(), middle, STROLLS_FROM, STROLLS_TO, List.of());
        go(Errand.STROLL, Gait.WANDER, place == null ? giant.at() : place, STANDS + random.nextInt(STANDS_MORE));
    }

    private void go(Errand errand, Gait gait, Location to, int stays) {
        this.errand = errand;
        this.gait = gait;
        this.to = to;
        this.stays = stays;
        going = there = knocked = tapsIn = reachesIn = 0;
        hurries = errand != Errand.STROLL;
        giant.watch(null);
        if (giant.distance(to) > FAR) travel(to, OUT_FROM, OUT_TO, UNDER, null);
    }

    // ---- What it does when it does not know anything ----

    private void goOn() {
        if (reachesIn > 0 && --reachesIn == 0) feel();
        if (tapsIn > 0 && --tapsIn == 0) knocks();
        if (giant.isActing()) return;
        if (there == 0) {
            boolean close = Math.hypot(giant.at().getX() - to.getX(), giant.at().getZ() - to.getZ()) <= CLOSE;
            if (!close && !giant.isThere() && ++going <= GIVES_UP) {
                hurries &= giant.distance(to) > HURRIES_FROM;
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
        int every = mode.config().ticks(BloodSetting.SEARCH_EVERY);
        if (every <= 0 || age < searchAt) return false;
        List<UUID> fair = stealth.hiders().stream().filter(this::isFair).map(hider -> hider.id).toList();
        UUID longest = stealth.spots().longest(fair, STILL);
        if (longest == null) {
            searchAt = age + SOON;
            return false;
        }
        searchAt = age + every;
        Hider who = stealth.hider(longest);
        stealth.scares().laugh(who.at, giant.eyes());
        if (who.under && knock(who)) return true;
        about = who;
        Location place = footholds.find(giant.room(), who.at, SEARCHES_FROM * giant.size(), SEARCHES_TO * giant.size(), List.of());
        go(Errand.SEARCH, Gait.WANDER, place == null ? surface(who.at.getX(), who.at.getY(), who.at.getZ()) : place, SEARCHES);
        return true;
    }

    /** It looks around, and in the end it reaches into the hole where somebody could be. */
    private void searchOn() {
        if (there <= stays) {
            lookAround();
        } else if (there <= stays + FACES && about != null && isFair(about) && canReach(about.at)) {
            giant.face(about.at);
            if (there < stays + FACES) return;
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

    /** @return whether it goes to look at a bed now */
    private boolean bed() {
        if (age < bedAt || stealth.senses().range(Sense.BEDS) <= 0) return false;
        bedAt = age + BED_AGAIN;
        Location bed = stealth.homes().bed(giant, BED_WITHIN, random, age);
        if (bed != null) go(Errand.BED, Gait.WANDER, bed, AT_A_BED);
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
        knockAt = age + KNOCK_AGAIN;
        about = who;
        double off = FEELS_WITHIN / 2;
        go(Errand.KNOCK, Gait.WANDER, surface(who.at.getX() + off * (2 * random.nextDouble() - 1), who.at.getY(), who.at.getZ() + off * (2 * random.nextDouble() - 1)), 0);
        return true;
    }

    private void knockOn() {
        if (knocked++ < KNOCKS) {
            giant.act(Pose.TAP, null);
            tapsIn = (int) (giant.when(Pose.TAP, "tap") * 20) + 1;
            return;
        }
        // They had enough time to get away from here
        for (Hider hider : stealth.hiders()) if (isBelow(hider, FEELS_WITHIN)) stealth.call(hider, Sense.HOLLOW, Double.MAX_VALUE, 1);
        next();
    }

    /** Everyone in the caves below hears it over their heads. */
    private void knocks() {
        for (Hider hider : stealth.hiders()) {
            if (!isBelow(hider, KNOCKS_WITHIN)) continue;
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
        prey = who;
        since = age;
        met = -1;
        clue = sure;
        to = null;
        roaring = lets = rests = idle = 0;
        isNew();
        if (sure.why == Sense.SIGHT) {
            roar();
        } else if (mode.config().on(BloodSetting.BREATH_COMES) && age >= creepAt && !who.roofed && giant.distance(who.at) >= CREEPS_FROM) {
            creepAt = age + CREEPS_AGAIN;
            stealth.scares().breathe(who.player);
            travel(who.at, OTHERWISE_FROM, OTHERWISE_TO, BREATHES, who);
        } else if (giant.distance(who.at) > FAR) {
            travel(who.at, OUT_FROM, OUT_TO, UNDER, null);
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
            if (lets == mode.config().ticks(BloodSetting.HEAD_START)) giant.act(Pose.ROAR, Text.NATURAL_SCREAM);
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
        if (met >= 0 && age - met >= mode.config().ticks(BloodSetting.TURN_MOST)) {
            mode.tip(player, "It has given up on you for now.");
            goAway(Math.max(UNDER, mode.mind().rest(stealth.hiders().size())));
            return;
        }
        if (prey.seen >= 1 && age - prey.seenAt <= GLIMPSE && age - roared >= ROARS_AGAIN) {
            roar();
            return;
        }
        // Only when it really knows where they are right now
        if (mode.config().on(BloodSetting.STRIKES_EARLY) && age - prey.noticedAt <= GLIMPSE && strikes(player)) return;
        if (clue.news != news) isNew();
        else quiet++;
        // What it only knows from somebody else it has to look at first
        boolean looked = prey.noticedAt >= since || giant.isThere();
        if (quiet >= mode.config().ticks(BloodSetting.LOSES) && looked || quiet >= GIVES_UP) {
            lose();
            return;
        }
        giant.go(Gait.PROWL, place.getBlockX(), place.getBlockY(), place.getBlockZ(), idle > GiantMind.IDLE ? GiantMind.CLOSER : giant.near());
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
        roaring = ROARS;
        giant.watch(prey.player.getEyeLocation());
        giant.act(Pose.ROAR, Text.BIG_SCREAM);
        mode.hud().burst(prey.player, NightScreen.STRENGTHS, STATIC);
        mode.hud().play(prey.player, Text.SPOTTED);
        mode.tip(prey.player, "It has seen you. Get out of its sight and stay quiet.");
    }

    /** Its claws have got somebody. It would rather see them run than have it over with that soon, and when there are only a few of them it goes away after that. */
    void caught(Player who) {
        if (prey == null || prey.player != who) return;
        if (met < 0) met = age;
        lets = mode.config().ticks(BloodSetting.HEAD_START);
        rests = Math.max(0, mode.mind().rest(stealth.hiders().size()) - lets);
        if (lets > 0) mode.tip(who, "It lets you run. Get out of its sight and stay quiet.");
    }

    /** Leaves everybody alone for so many ticks. When it comes back it has to find them again. */
    private void goAway(int ticks) {
        Location from = prey.at;
        attention.forget(clue);
        leave();
        travel(from, OUT_FROM, OUT_TO, ticks, null);
        rested = true;
    }

    /** They got away from it. It guesses which way, and has a look there. */
    private void lose() {
        Hider lost = prey;
        Clue last = clue;
        attention.forget(last);
        leave();
        lost.seen = 0;
        mode.tip(lost.player, "It has lost you. It still looks around here.");
        if (mode.config().number(BloodSetting.REMEMBERS) <= 0) return;
        double far = went ? GUESSES : 0;
        Location guess = surface(last.x + wayX * far, last.y, last.z + wayZ * far);
        attention.notice(lost.id, Sense.MEMORY, guess.getX(), guess.getY(), guess.getZ(), GUESS, GUESS);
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

    /** Goes into the ground, and after so many ticks it comes out again near a place. @param behind behind whom it would like to be then, or null */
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
        Location at = footholds.find(giant.room(), who.at, BEHIND_FROM, BEHIND_TO, List.of(),
                there -> Math.abs(there.getY() - who.at.getY()) <= LEVEL && Sight.aside(head.getX(), head.getZ(), head.getYaw(), there.getX(), there.getZ()) >= BEHIND);
        if (at == null) return false;
        rise(at, who.at, Text.BIG_SCREAM);
        roared = age;
        mode.hud().burst(who.player, NightScreen.STRENGTHS, STATIC);
        if (mode.config().on(BloodSetting.FOUND_YOU)) mode.hud().shout(who.player, mode.config().shout(Shout.FOUND, who.player.getName()), FOUND);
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

    /** Has it just hit whoever it comes for, and lets them run? */
    boolean lets() {
        return lets > 0;
    }

    /** In a few words, for staff. */
    String says() {
        String why = clue == null ? "" : ", because it " + clue.why.says;
        return prey != null ? "comes for " + prey.player.getName() + why : errand.says + why;
    }
}
