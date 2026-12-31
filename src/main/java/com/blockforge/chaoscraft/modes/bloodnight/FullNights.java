package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.NightTest.Hit;
import org.bukkit.Bukkit;
import org.bukkit.GameEvent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

import java.util.stream.Collectors;

/**
 * Nights from their beginning to their end, with fake players who each have a way of their own to get through them. Whoever has
 * taken enough is out. They show whether everything also works together, how hard a night is, and what it costs the server.
 */
final class FullNights {
    private static final int SECOND = Scene.SECOND;
    /** With only a few players it is mostly luck how a night goes, so there is more than one of those. */
    private static final int ALONE = 4, TOGETHER = 2, MOST = 4;
    /** The part that only says how hard a night is: how many are played for that alone and with others, and how many those are. */
    static final String ODDS = "odds";
    private static final int NIGHTS = 20, GROUPS = 5, DIGS = 10;

    private FullNights() {}

    static List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(new FullNight("A whole night with one player of each kind", 1, 0, true), new FullNight("A whole night with 24 players", 2, 0, false),
                new FullNight("A whole night with 50 players", 4, 2, false)));
        for (int i = 1; i <= ALONE; i++) all.add(new FullNight("A whole night alone, for somebody who knows what to do (" + i + " of " + ALONE + ")", 0, 1, false));
        for (int few = 2; few <= MOST; few++) {
            for (int i = 1; i <= TOGETHER; i++) all.add(new FullNight("A whole night with " + few + " players (" + i + " of " + TOGETHER + ")", 0, few, false));
        }
        return all;
    }

    /** The same night again and again, for players who know what to do and never heal, and with the settings as they are. */
    static List<Scene> odds() {
        List<Scene> all = new ArrayList<>();
        Odds alone = new Odds(NIGHTS), together = new Odds(GROUPS), digging = new Odds(DIGS);
        for (int i = 1; i <= NIGHTS; i++) all.add(new FullNight("Alone, night " + i + " of " + NIGHTS, alone, 1, false));
        for (int i = 1; i <= GROUPS; i++) all.add(new FullNight(MOST + " players, night " + i + " of " + GROUPS, together, MOST, false));
        for (int i = 1; i <= DIGS; i++) all.add(new FullNight("Alone and deep down in the chase, night " + i + " of " + DIGS, digging, 1, true));
        return all;
    }

    private static double flat(Location one, Location other) {
        return Math.hypot(one.getX() - other.getX(), one.getZ() - other.getZ());
    }

    /** How many of them get through. */
    private static final class Odds {
        private final int nights;
        private int played, players, through, hits, early, strikes, slips;
        /** How long those lasted who did not get through, in ticks. */
        private double lasted;
        private final Map<String, Integer> by = new TreeMap<>();

        /** @param nights that many go into it */
        Odds(int nights) {
            this.nights = nights;
        }

        /** A night is over for somebody. @param out when they were out, or less than 0 @param begins when the chase began */
        void add(double out, List<Hit> hits, long begins) {
            players++;
            if (out < 0) through++;
            else lasted += out;
            this.hits += hits.size();
            for (Hit hit : hits) {
                if (hit.at() < begins) early++;
                by.merge(hit.attack(), 1, Integer::sum);
            }
        }

        /** A hit was their own mistake. */
        void slips() {
            slips++;
        }

        /** One more night is over. @param strikes how often it did something to them in the chase @return whether that was the last one */
        boolean isDone(int strikes) {
            this.strikes += strikes;
            return ++played >= nights;
        }

        String says(long length) {
            String others = players == through ? "" : " The others were out after " + NightTimes.clock((long) (lasted / (players - through))) + " on average.";
            return String.format(Locale.ROOT, "%d of %d who know what to do and never heal got through all %s of it.%s Each of them was hit %.1f times, %.1f of those before the chase. In the chase it struck %d times. What hit them: %s. In %d of those cases they had just made a mistake.",
                    through, players, NightTimes.clock(length), others, hits / (double) players, early / (double) players, strikes, Scene.often(by, many -> " x" + many), slips);
        }
    }

    private static final class FullNight extends Scene {
        /** They begin so far from the middle, and turn back when they are so far away from it, in blocks. Only to get out of its way they may go a little further: the land is not loaded much further out. */
        private static final double AROUND = 24, EDGE = 100, ROOM = 35;
        /** From so many directions they pick one. */
        private static final int WAYS = 16;
        /** How long it may take on top of what the settings say, in seconds: until it lets go of somebody, and until it is with somebody who was alone. When there are more than a few, that is so much more for each of them. */
        private static final int LETS_GO = 10, GETS_THERE = 15, EACH_MORE = 12, FEW = 3;

        /** While it looks for players it screams at least once in so many seconds. */
        private static final int SCREAMS = 30;
        /** A song may not begin again when there are only so many seconds left for it. */
        private static final int ENCORE = 5;
        /** So much of the server's time a tick may take on average, in milliseconds. */
        private static final double COSTS = 25;
        /** With so many players or more it has to be able to get nearly all of them: no more than this share of them gets through, although nothing heals them. */
        private static final int MANY = 24;
        private static final double THROUGH = 0.15;
        /** One attack may do less to somebody than usual, when they are behind something. */
        private static final String LESS = "thrown_ground";

        /** How many there are of each kind, or 0 when there are only a few players, and how many those are. */
        private final int each, few;
        /** The warning is as long as it usually is. And whoever knows what to do digs down when the chase begins. */
        private final boolean warned, digs;
        /** What this one counts for when it is only about how hard it is, or null when everything has to be right. */
        private final Odds odds;
        /** How long all of it is, and when the chase begins, in ticks. */
        private long length, begins;
        private final Random random = new Random();
        private final List<Kind> all = new ArrayList<>();
        /** What its scream, a blood heart and an eye that has noticed somebody sound like. */
        private String scream, beats, stares;
        /** The part of the night it is, how many ticks there have been since the first song began, how much of the song is over, and how many hits are counted. */
        private Phase phase;
        private int now, sung, counted;
        private int screams, screamed = -1;
        /** How many were still in it when the chase began, and how many hearts still beat then. */
        private int chased, hearts;
        /** Whom it came for last during the first song, and how often it came for somebody because of what. */
        private Hider after;
        private final Map<String, Integer> found = new TreeMap<>();
        /** What it did in the chase, how often it struck then, and how often it had hit somebody before. */
        private final Doings doings = new Doings();
        private int strikes, early;
        private GiantAttack did;
        /** How it went when it ran through all of them, or null when it never did. */
        private String rampaged;

        FullNight(String title, int each, int few, boolean warned) {
            this("whole", title, each, few, warned, null, false);
        }

        /** @param experts how many there are, and all of them know what to do @param digs and dig down when the chase begins */
        FullNight(String title, Odds odds, int experts, boolean digs) {
            this(ODDS, title, 0, experts, false, odds, digs);
        }

        private FullNight(String part, String title, int each, int few, boolean warned, Odds odds, boolean digs) {
            super(part, title, true);
            this.each = each;
            this.few = few;
            this.warned = warned;
            this.odds = odds;
            this.digs = digs;
        }

        @Override
        boolean isLong() {
            return true;
        }

        @Override
        int atOnce() {
            return odds == null ? super.atOnce() : 5 * super.atOnce();
        }

        @Override
        List<StandIn> cast() {
            // How hard it is depends on what staff have picked
            if (odds == null) on(BloodSetting.values());
            scream = mode.config().text(Text.NATURAL_SCREAM);
            beats = name(Text.HEART_BEATS);
            stares = name(Text.EYE_STARES);
            // The first of them does everything right
            if (odds == null) all.addAll(List.of(new Expert(), new Builder(), new Kind("Runner", WALKS), new Digger()).subList(0, few));
            else for (int i = 0; i < few; i++) all.add(digs ? new Digger() : new Expert());
            for (int i = 0; i < each; i++) {
                all.addAll(List.of(new Camper(), new Kind("Sneaker", SNEAKS), new Noisy(), new Helper("Helper"), new Thrower(), new Builder(), new Digger(), new Climber(),
                        new Kind("Runner", WALKS), new Follower(), new Quitter(), new Expert()));
            }
            all.forEach(kind -> canTake(kind.who));
            return all.stream().map(kind -> kind.who).toList();
        }

        private String name(Text sound) {
            return Noise.of(mode.config().text(sound)).stream().map(Noise::sound).findFirst().orElse("");
        }

        @Override
        void write(Script script) {
            NightTimes times = NightTimes.of(mode.config());
            length = times.length();
            begins = times.start(Phase.CHASE);
            script.then(this::takePlaces);
            if (warned) script.until(times.warning() + SOON, "the first song did not begin after the warning", () -> mode.phase() == Phase.STEALTH);
            else begin(script);
            script.until(times.length() + SOON, "the night does not come to its end", () -> !mode.isActive() || mode.phase() == Phase.OVER).then(this::ends);
        }

        private void takePlaces() {
            for (int i = 0; i < all.size(); i++) {
                double angle = 2 * Math.PI * i / all.size();
                Kind kind = all.get(i);
                kind.who.at(ground(place(Math.cos(angle) * AROUND, 0, Math.sin(angle) * AROUND)));
                kind.prepares();
            }
        }

        // ---- What has to be right ----

        @Override
        void watch() {
            if (!mode.isActive() || mode.giant() == null) return;
            now++;
            if (mode.phase() != phase) {
                phase = mode.phase();
                sung = 0;
                begins();
            }
            int before = sung;
            sung = mode.sung();
            if (sung >= 0 && sung < before && mode.times().start(Phase.values()[phase.ordinal() + 1]) - mode.elapsed() < ENCORE * SECOND) test.problem("the song begins again just before it is over: " + phase);
            for (; counted < test.hits().size(); counted++) {
                Hit hit = test.hits().get(counted);
                for (Kind kind : all) {
                    if (!kind.who.player.getUniqueId().equals(hit.who())) continue;
                    kind.suffers(hit);
                    if (odds != null && phase == Phase.CHASE && kind.slips()) odds.slips();
                }
            }
            if (phase == Phase.STEALTH && odds == null) listen();
            if (phase == Phase.CHASE) look();
            all.forEach(Kind::goesOn);
        }

        /** Another part of the night has only just begun. */
        private void begins() {
            if (Math.abs(mode.elapsed() - mode.times().start(phase)) > 2) test.problem("the night goes on at the wrong time to: " + phase);
            if (phase == Phase.CHASE) {
                chased = (int) all.stream().filter(Kind::isIn).count();
                hearts = mode.mind().teleports().hearts();
                early = counted;
            }
            // Staff may have turned off some of what has to be there otherwise
            if (odds != null) return;
            switch (phase) {
                case STEALTH -> {
                    if (!plays(Text.STEALTH_SONG)) test.problem("the wrong song plays while it looks for players");
                    if (!warned) return;
                    haveHeard(Text.WARNING, "the warning");
                    haveHeard(Text.FAR_SCREAM, "the scream far away during the warning");
                }
                case SILENCE -> {
                    if (!plays(null)) test.problem("there is still music in the silence");
                    lookBack();
                    all.forEach(kind -> kind.who.heard.clear());
                }
                case CHASE -> {
                    if (!plays(Text.CHASE_SONG)) test.problem("the wrong song plays during the chase");
                    haveHeard(Text.BIG_SCREAM, "the big scream at the start of the chase");
                    all.stream().filter(Kind::isIn).forEach(this::lookAtGrip);
                }
                case WARNING, OVER -> {
                    // Nothing that was not looked at already
                }
            }
        }

        private void haveHeard(Text sound, String what) {
            for (Kind kind : all) if (kind.isIn() && !heard(kind.who, sound)) test.problem(kind.name + " has not heard " + what);
        }

        /** Whoever never helped with a blood heart begins the chase with it on their heels. */
        private void lookAtGrip(Kind kind) {
            UUID id = kind.who.player.getUniqueId();
            Hearts there = mode.stealth().hearts();
            int grip = mode.mind().grip().level(id), wanted = there.wereThere() && !there.hasHelped(id) ? 1 : 0;
            if (grip != wanted) test.problem(kind.name + " begins the chase as somebody it remembers " + grip + " times and not " + wanted);
            kind.company = chased;
        }

        /** What has to have happened by the end of the first song. */
        private void lookBack() {
            int seconds = mode.times().stealth() / SECOND;
            if (!scream.isBlank() && screams < seconds / SCREAMS) test.problem("it has only screamed " + screams + " times in " + seconds + " seconds");
            if (each != 1) return;
            if (counted == 0) test.problem("nobody was hit while it was looking for players");
            String song = mode.config().text(Text.STEALTH_SONG);
            if (!BloodPack.STEALTH_SONG.equals(BloodPack.file(song)) || mode.config().seconds(Text.STEALTH_SONG) <= 0) return;
            // Twice it stops for some of them, and goes on from there after a breath
            if (all.stream().noneMatch(kind -> BloodPack.GOES_ON.stream().anyMatch(part -> kind.who.heard.contains(song + "_" + part)))) test.problem("the song has never stopped for a breath");
        }

        /** Has it found somebody, and what has given them away? */
        private void listen() {
            Stalker stalker = mode.stealth().stalker();
            if (stalker.prey() != null && stalker.prey() != after) found.merge(stalker.clue().why.says, 1, Integer::sum);
            after = stalker.prey();
            for (Kind kind : all) {
                if (after == null || after.player != kind.who.player) kind.with = 0;
                else if (kind.with > 0 || mode.giant().isUp() && mode.giant().distance(kind.who.at()) <= Targets.THERE) kind.with++;
                // It lets them run first when it has only just hit them
                if (kind.with > (usual(BloodSetting.TURN_MOST) + usual(BloodSetting.HEAD_START) + LETS_GO) * SECOND) test.problem("it stayed with " + kind.name + " for too long during the first song");
            }
        }


        /** It may not be after the same player for too long, and nobody may be left alone for too long. */
        private void look() {
            Player prey = mode.mind().prey();
            GiantAttack does = mode.strikes().doing();
            if (does != null && does != did) strikes++;
            did = does;
            if (mode.mind().isRampant()) rampaged = mode.mind().rampaged();
            doings.tick();
            if (odds != null) return;
            List<Kind> left = all.stream().filter(Kind::isIn).toList();
            for (Kind kind : left) {
                boolean after = prey == kind.who.player, with = after || mode.giant().distance(kind.who.at()) <= Targets.WITH;
                if (with) kind.company = left.size();
                // There is nobody it could leave the last one for
                kind.turns.tick(after && left.size() > 1, with);
                if (kind.turns.now > (usual(BloodSetting.TURN_MOST) + LETS_GO) * SECOND) test.problem("it was after " + kind.name + " for too long");
                if (kind.turns.alone > (usual(BloodSetting.TURN_ALONE) + GETS_THERE + EACH_MORE * Math.max(0, kind.company - FEW)) * SECOND) test.problem("it left " + kind.name + " alone for too long");
            }
        }

        private static double usual(BloodSetting setting) {
            return setting.field().fallback();
        }

        /** It is over. How was it for each of them? */
        private void ends() {
            if (mode.isActive()) mode.plugin().getModeManager().endActiveMode();
            if (odds != null) {
                all.forEach(kind -> {
                    test.note(kind.name + ": " + kind.says());
                    odds.add(kind.out, kind.hits, begins);
                });
                if (chased > 0) test.note("How it spent its time in the chase: " + doings.says());
                if (odds.isDone(strikes)) test.note(odds.says(length));
                return;
            }
            Map<String, List<String>> fates = new LinkedHashMap<>();
            int through = 0, longest = 0, loneliest = 0;
            for (Kind kind : all) {
                boolean safe = kind.out < 0;
                if (mode.hasSurvived(kind.who.player) != safe) test.problem(kind.name + (safe ? " got through the night, and that does not count" : " was out, and still has survived the night"));
                if (safe) through++;
                longest = Math.max(longest, kind.turns.longest);
                loneliest = Math.max(loneliest, kind.turns.loneliest);
                fates.computeIfAbsent(kind.what, what -> new ArrayList<>()).add(each > 1 ? kind.brief() : kind.says());
            }
            fates.forEach((what, how) -> test.note(what + ": " + String.join(", ", how)));
            test.note("it hit them " + counted + " times, " + early + " of them before the chase, " + hits(Charge.ID) + " because it ran right through them and " + hits(BuriedHand.ID) + " with a hand out of the ground");
            if (rampaged != null) test.note("When it ran through all of them " + rampaged);
            Map<String, Set<Double>> sizes = new TreeMap<>();
            test.hits().stream().filter(hit -> !hit.attack().equals(LESS)).forEach(hit -> sizes.computeIfAbsent(hit.attack(), attack -> new TreeSet<>()).add(hit.size()));
            sizes.forEach((attack, each) -> {
                if (each.size() > 1) test.problem("the same attack does not always do the same: " + attack + " " + each);
            });
            if (all.size() >= MANY && through > THROUGH * all.size()) test.problem("too many of them got through: " + through + " of " + all.size());
            if (!found.isEmpty()) test.note("before the chase it came for somebody because it " + often(found, many -> many == 1 ? "" : " x" + many));
            if (chased > 0) test.note("in the chase it struck " + strikes + " times. How it spent that time: " + doings.says());
            test.note(chased + " of " + all.size() + " were still in it when the chase began, " + hearts + " blood hearts were left then, and " + through + " got through");
            test.note("it was after nobody for more than " + longest / SECOND + " seconds in a row, left nobody alone for more than " + loneliest / SECOND + ", and teleported " + test.teleports().size() + " times");
            test.note(test.times());
            if (test.cost() > COSTS) test.problem("the night takes too much of the server's time");
        }

        private long hits(String attack) {
            return test.hits().stream().filter(hit -> hit.attack().equals(attack)).count();
        }

        // ---- Who is in it ----

        /**
         * Somebody who goes from place to place, gets out of its way while it looks for players, and runs from it in the chase. All
         * the others do some of that in a way of their own.
         */
        private class Kind {
            /** So much higher or lower the next step may be without any help, in blocks. */
            private static final double UP = 1.2, DOWN = 4;
            /** Where they try to get past something, in degrees to one side. */
            private static final int[] PAST = {0, 40, 80, 120}, STRAIGHT = {0};
            /** When they have got on by less than this in so many ticks they climb over whatever is in the way, for so many ticks, in blocks. */
            private static final double LITTLE = 1.5;
            private static final int PATIENCE = 40, CLIMBS = 20;
            private static final double THERE = 1;
            /** It is close enough to get out of its way, in blocks. */
            private static final double WARY = 25;
            /** How often they look where to run, in ticks, and how far ahead, in blocks. */
            private static final int THINKS = 10;
            private static final double AHEAD = 16;
            /** How far it is from one place to the next, in blocks, and after how many ticks they go somewhere else instead. */
            static final double NEXT_FROM = 25, NEXT_TO = 45;
            private static final int GIVES_UP = 900;

            /** What kind that is, and what this one of them is called. */
            final String what, name;
            final StandIn who;
            private final double speed;
            /** What has hit them and when, and when they were out, in ticks since the first song began, or -1. */
            private final List<Hit> hits = new ArrayList<>();
            double out = -1;
            /** How it is after them in the chase, and how many were left when it was with them the last time. */
            final Turns turns = new Turns();
            int company;
            /** For how many ticks it has been with them during the first song. */
            int with;

            /** Where they go, or null, and for how many ticks. */
            private Location to;
            private int going, thinks;
            /** Where they were a while ago, how many steps that was, for how many more they climb, and on which side they get past things. */
            private Location mark;
            private int steps, climbs, side = random.nextBoolean() ? 1 : -1;

            /** @param speed how fast they go from place to place, in blocks a second */
            Kind(String what, double speed) {
                long same = all.stream().filter(one -> one.what.equals(what)).count();
                this.what = what;
                this.name = same == 0 ? what : what + " " + (same + 1);
                this.speed = speed;
                this.who = new StandIn(name, home);
                who.ears = this::hears;
            }

            final boolean isIn() {
                return mode.isPlaying(who.player);
            }

            /** How often it has hit them. */
            final int struck() {
                return hits.size();
            }

            final void suffers(Hit hit) {
                if (!isIn()) return;
                hits.add(hit);
                if (FullNight.this.suffers(who, hit)) out = hit.at();
            }

            void hears(String sound, Location from) {
                if (screamed == now || !sound.equals(scream)) return;
                screamed = now;
                screams++;
            }

            final String says() {
                if (hits.isEmpty()) return "never hit, " + fate() + chased();
                return hits.stream().map(hit -> hit.attack() + " " + NightTimes.clock((long) hit.at())).collect(Collectors.joining(", ")) + ", " + fate() + chased();
            }

            /** The same for one of many. */
            final String brief() {
                return fate() + (struck() == 0 ? " without a hit" : struck() == 1 ? " with 1 hit" : " with " + struck() + " hits") + chased();
            }

            private String chased() {
                return turns.times == 0 ? "" : " (" + turns.all / SECOND + " s in " + turns.times + (turns.times == 1 ? " chase)" : " chases)");
            }

            String fate() {
                return out < 0 ? "got through" : "out after " + NightTimes.clock((long) out);
            }

            /** Are they just making a mistake? */
            boolean slips() {
                return false;
            }

            // ---- What they do ----

            /** Before the night begins. */
            void prepares() {}

            /** One tick of the night, also when they are out. */
            void goesOn() {
                if (!isIn()) return;
                if (phase == Phase.STEALTH) hides();
                else if (phase != Phase.OVER) flees();
            }

            /** While it looks for players. */
            void hides() {
                if (!avoids()) wanders(speed, NEXT_FROM, NEXT_TO);
            }

            /** From the end of the first song on. */
            void flees() {
                getsAway(SPRINTS);
            }

            /** @return whether they have to get out of its way right now */
            final boolean avoids() {
                Giant giant = mode.giant();
                Hider prey = mode.stealth().stalker().prey();
                boolean found = prey != null && prey.player == who.player;
                if (!giant.isUp() || !found && giant.distance(who.at()) > WARY) return false;
                Location head = who.player.getEyeLocation();
                evades(found && Sight.through(mode.land(), giant.eyes(), head.getX(), head.getY(), head.getZ()) > Sight.NOTHING);
                return true;
            }

            /** Out of its way while it looks for players. It hears whoever runs, so that is only for when it sees them anyway. */
            void evades(boolean seen) {
                getsAway(seen ? SPRINTS : SNEAKS);
            }

            // ---- Getting about ----

            final void wanders(double speed, double least, double most) {
                if (to != null && ++going <= GIVES_UP && !goes(to, speed)) return;
                to = somewhere(least, most);
                going = 0;
            }

            /** Away from it, but not further out than they may be. */
            final void getsAway(double speed) {
                if (--thinks <= 0 || to == null) {
                    thinks = THINKS;
                    double most = -Double.MAX_VALUE;
                    for (int i = 0; i < WAYS; i++) {
                        double angle = 2 * Math.PI * i / WAYS;
                        Location there = who.at().add(Math.cos(angle) * AHEAD, 0, Math.sin(angle) * AHEAD);
                        // When they are too far out whichever way they go, it is back towards the middle
                        double out = flat(there, home), far = out > EDGE ? -out : mode.giant().distance(there);
                        if (far <= most) continue;
                        most = far;
                        to = there;
                    }
                }
                goes(to, speed);
            }

            /** A place so far from where they are. */
            final Location somewhere(double least, double most) {
                for (int i = 0; i < WAYS; i++) {
                    double angle = random.nextDouble() * 2 * Math.PI, far = least + random.nextDouble() * (most - least);
                    Location there = who.at().add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
                    if (flat(there, home) <= EDGE) return ground(there);
                }
                return home.clone();
            }

            /** One step on the way to a place, past whatever is too steep for them. @return whether they are there */
            final boolean goes(Location there, double speed) {
                Location at = who.at();
                boolean arrived = flat(there, at) <= THERE;
                who.sneaking = speed <= SNEAKS;
                who.sprinting = !arrived && speed >= SPRINTS;
                if (arrived) return true;
                if (++steps >= PATIENCE) {
                    boolean stuck = mark != null && flat(mark, at) < LITTLE;
                    climbs = stuck ? CLIMBS : 0;
                    if (stuck) side = -side;
                    mark = at;
                    steps = 0;
                }
                climbs--;
                double straight = Math.atan2(there.getZ() - at.getZ(), there.getX() - at.getX());
                for (int past : climbs >= 0 ? STRAIGHT : PAST) {
                    double way = straight + Math.toRadians(past * side);
                    Vector ahead = new Vector(Math.cos(way), 0, Math.sin(way));
                    Location next = ground(at.clone().add(ahead.clone().multiply(speed / SECOND)));
                    double up = next.getY() - at.getY();
                    if (climbs < 0 && (up > UP || up < -DOWN)) continue;
                    who.at(next.setDirection(ahead));
                    break;
                }
                return false;
            }
        }

        /** Sits in a cave and waits for it to be over. */
        private final class Camper extends Kind {
            private static final int DEEP = 14;

            Camper() {
                super("Camper", 0);
            }

            @Override
            void prepares() {
                Location at = who.at().subtract(0, DEEP, 0);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) for (int up = 0; up < 3; up++) test.dig(who, at.getBlockX() + dx, at.getBlockY() + up, at.getBlockZ() + dz);
                }
                who.at(at);
            }

            @Override
            void hides() {
                falls(who);
            }

            @Override
            void flees() {
                falls(who);
            }
        }

        /** Runs around, breaks things, opens chests and talks, and is never far from it. */
        private final class Noisy extends Kind {
            private static final double NEAR = 12, FAR = 30;
            private static final int EVERY = 2 * SECOND;
            private int loud;

            Noisy() {
                super("Noisy", SPRINTS);
            }

            @Override
            void hides() {
                if (flat(mode.giant().at(), who.at()) > FAR) goes(mode.giant().at(), SPRINTS);
                else wanders(SPRINTS, NEAR, FAR);
                if (now % EVERY != 0) return;
                Location at = who.at();
                switch (loud++ % 3) {
                    case 0 -> {
                        test.dig(who, at.getBlockX() + 1, at.getBlockY() - 1, at.getBlockZ());
                        makes(who, GameEvent.BLOCK_DESTROY, at);
                    }
                    case 1 -> makes(who, GameEvent.CONTAINER_OPEN, at);
                    default -> types(who);
                }
            }

            @Override
            void flees() {
                wanders(SPRINTS, NEAR, FAR);
            }
        }

        /** Goes from one blood heart to the next, and squeezes it when it rests. */
        private class Helper extends Kind {
            /** From so close they can reach one, in blocks, and so many ticks after a beat it rests, also when it beats faster than at first. */
            private static final double TOUCHES = 2.5;
            private static final int RESTS = 12;
            /** The one they are about, or null, and when it has beaten since they last squeezed it, or -1. */
            private Location heart;
            private int beat = -1;

            Helper(String what) {
                super(what, SNEAKS);
            }

            @Override
            void hears(String sound, Location from) {
                super.hears(sound, from);
                if (heart != null && from != null && sound.equals(beats) && flat(from, heart) < 1) beat = now;
            }

            @Override
            void hides() {
                if (avoids()) return;
                Location at = who.at();
                List<Location> all = mode.stealth().hearts().places();
                if (heart == null || !all.contains(heart)) {
                    heart = all.stream().min(Comparator.comparingDouble(one -> flat(one, at))).orElse(null);
                    beat = -1;
                }
                if (heart == null) {
                    wanders(SNEAKS, NEXT_FROM, NEXT_TO);
                } else if (flat(heart, at) > TOUCHES) {
                    goes(heart, WALKS);
                } else {
                    who.sneaking = true;
                    who.sprinting = false;
                    if (beat < 0 || now - beat <= RESTS) return;
                    beat = -1;
                    grown("chaoscraft_heart").stream().filter(one -> flat(one.getLocation(), heart) < 1).findFirst().ifPresent(one -> touches(who, one));
                }
            }
        }

        /**
         * Knows what to do: helps with the hearts, bursts eyes before they shriek, gets behind something when it has seen them, and in
         * the chase turns aside when it leaps at them, and sees where its claws will hit. Nearly always that goes well.
         */
        private class Expert extends Helper {
            /** From so close they can hit an eye, in blocks, and so many ticks after it has noticed them. */
            private static final double REACHES = 3.5;
            private static final int HITS = 10;
            /** It has begun with something for so long until they see what that is, in seconds, and they only care when it is so close, in blocks. */
            private static final double SEES = 0.25, CLOSE = 20;
            /** After so many ticks they see that it no longer turns, but one time in so many they get that wrong. So far ahead they look where they run, in blocks. */
            private static final int REACTS_FROM = 5, REACTS_TO = 8, WRONG = 10;
            private static final double AHEAD = 6;
            private static final double TICK = 0.05, TALL = 1.8;
            /** So far away they look for something to get behind, in blocks, and so high up their eyes are. */
            private static final double[] RINGS = {8, 14, 20, 26};
            private static final double EYES = 1.6;
            /** So much further away than it could hear them they want to be when they do not sneak, in blocks. */
            private static final double SURE = 4;
            /** Where it would not find them, or null, and ticks until they look for that again. */
            private Location cover;
            private int looks;
            private int stared = -HITS;
            private final Runaway runaway = new Runaway(there -> flat(there, home) <= EDGE || flat(there, home) < flat(who.at(), home), this::reacts);
            private final Matador matador = new Matador(this::reacts);
            /** For how many ticks it has had a piece of the ground in its hand for them, and after how many they leave the place it has aimed at. */
            private int thrown, leaves;

            Expert() {
                this("Expert");
            }

            Expert(String what) {
                super(what);
            }

            /** After how many ticks they do something about it, if they get that right. */
            private int reacts() {
                return random.nextInt(WRONG) == 0 ? Integer.MAX_VALUE : random.nextInt(REACTS_FROM, REACTS_TO + 1);
            }

            @Override
            boolean slips() {
                return thrown > 0 ? leaves == Integer.MAX_VALUE : mode.mind().isRampant() ? matador.slips() : runaway.slips();
            }

            @Override
            void hears(String sound, Location from) {
                super.hears(sound, from);
                if (sound.equals(stares)) stared = now;
            }

            @Override
            void hides() {
                if (now - stared == HITS) for (Entity eye : grown("chaoscraft_eye")) if (eye.getLocation().distance(who.at()) <= REACHES) hits(who, eye);
                super.hides();
            }

            /** Runs while it sees them or lets them run. Out of its sight they go on as fast as they can without being heard. */
            @Override
            void evades(boolean seen) {
                double speed = seen || mode.stealth().stalker().lets() ? SPRINTS : quietly();
                if (--looks <= 0) {
                    looks = SECOND / 2;
                    cover = cover(speed);
                }
                if (cover == null) getsAway(speed);
                else goes(cover, speed);
            }

            private double quietly() {
                double far = mode.giant().distance(who.at()) - SURE, hears = mode.stealth().senses().range(Sense.STEPS);
                return far > hears ? SPRINTS : far > hears * Hider.WALKING ? WALKS : SNEAKS;
            }

            /** Out of its sight, as far as they get before it is there, and not where it will look for them: where it last noticed them, and further on in the direction they were going then. */
            private Location cover(double speed) {
                Giant giant = mode.giant();
                Location eyes = giant.eyes(), best = null;
                List<Location> avoids = new ArrayList<>(List.of(giant.at()));
                Hider self = mode.stealth().hider(who.player.getUniqueId());
                Attention.Clue clue = mode.stealth().attention().about(who.player.getUniqueId());
                if (clue != null && self != null) {
                    Location noticed = new Location(home.getWorld(), clue.x, clue.y, clue.z);
                    avoids.add(noticed);
                    avoids.add(noticed.clone().add(self.wayX * Stalker.GUESSES, 0, self.wayZ * Stalker.GUESSES));
                }
                double most = 0;
                for (double far : RINGS) {
                    for (int i = 0; i < WAYS; i++) {
                        double angle = 2 * Math.PI * i / WAYS;
                        Location there = ground(who.at().add(Math.cos(angle) * far, 0, Math.sin(angle) * far));
                        double away = avoids.stream().mapToDouble(one -> flat(one, there)).min().orElse(0);
                        if (away <= most || flat(there, home) > EDGE || far / speed > flat(giant.at(), there) / usual(BloodSetting.PROWLS) + (mode.stealth().stalker().lets() ? usual(BloodSetting.HEAD_START) : 0)) continue;
                        if (Sight.through(mode.land(), eyes, there.getX(), there.getY() + EYES, there.getZ()) > Sight.NOTHING) continue;
                        most = away;
                        best = there;
                    }
                }
                return best;
            }

            /** They run from it, and have an answer to whatever it does. Only when it runs through a crowd they let it pass. */
            @Override
            void flees() {
                GiantAttack does = mode.strikes().doing();
                boolean runs = does != null && does.isOnTheRun();
                Vector way = runaway.way(who.at());
                if (!runs && dodges() || leaves()) return;
                // Not just a few steps back and forth when one of its hands is about to come
                if (mode.mind().hands().isUnder(who.player)) wanders(SPRINTS, NEXT_FROM, NEXT_TO);
                else if (mode.mind().isRampant()) letsItPass();
                else goes(who.at().add(way.multiply(AHEAD)), SPRINTS);
            }

            /** To one side of it all the time, and the other way when it runs at them and no longer turns. */
            private void letsItPass() {
                Location there = who.at().add(matador.way(who.at()).multiply(AHEAD));
                if (flat(there, home) > EDGE + ROOM) matador.turns();
                else goes(there, SPRINTS);
            }

            /** Away from where the ground will land that it has ripped out. @return false when that is somewhere else, or they have not seen it yet */
            private boolean leaves() {
                Location lands = mode.strikes().landsAt();
                if (lands == null || flat(lands, who.at()) > CLOSE) {
                    thrown = 0;
                    return false;
                }
                if (thrown++ == 0) leaves = reacts();
                if (thrown < leaves) return false;
                // To the side, as it flies right over whoever runs back towards it
                Vector line = lands.toVector().subtract(mode.giant().at().toVector()).setY(0), off = who.at().toVector().subtract(lands.toVector());
                Vector aside = new Vector(-line.getZ(), 0, line.getX());
                if (aside.lengthSquared() < 0.01) return false;
                if (aside.dot(off) < 0) aside.multiply(-1);
                goes(who.at().add(aside.normalize().multiply(AHEAD)), SPRINTS);
                return true;
            }

            /** Gets out of the way of what it does, as far from it as possible. @return false when it does nothing or nothing helps */
            private boolean dodges() {
                Giant giant = mode.giant();
                double moment = giant.moment();
                if (moment < SEES || giant.distance(who.at()) > CLOSE) return false;
                List<Blow> blows = giant.move(giant.doing()).blows().stream().filter(blow -> blow.to() >= moment).toList();
                if (blows.isEmpty()) return false;
                Location best = null;
                // Or they stay where they are
                for (int i = 0; i <= WAYS; i++) {
                    double angle = 2 * Math.PI * i / WAYS;
                    Vector way = new Vector(Math.cos(angle), 0, Math.sin(angle)).multiply(i == WAYS ? 0 : SPRINTS);
                    if (blows.stream().anyMatch(blow -> gets(giant, blow, moment, way))) continue;
                    Location there = who.at().add(way);
                    if (best == null || giant.distance(there) > giant.distance(best)) best = there;
                }
                if (best != null) goes(best, SPRINTS);
                return best != null;
            }

            /** Does that hit them if they go this way from now on? @param way in blocks a second */
            private boolean gets(Giant giant, Blow blow, double moment, Vector way) {
                for (double at = Math.max(moment, blow.from()); at <= blow.to() + TICK; at += TICK) {
                    Spot spot = giant.spot(who.at().add(way.clone().multiply(at - moment)));
                    if (blow.hits(at - TICK, at, spot.right(), spot.up(), spot.ahead(), GiantAttack.WIDE / giant.size(), TALL / giant.size())) return true;
                }
                return false;
            }
        }

        /** Throws a snowball somewhere else every now and then, so that it goes there. */
        private final class Thrower extends Kind {
            private static final int EVERY = 25 * SECOND;
            private static final double FAR = 22;

            Thrower() {
                super("Thrower", SNEAKS);
            }

            @Override
            void hides() {
                if (now % EVERY == 0) lands(who, Snowball.class, somewhere(FAR, FAR));
                super.hides();
            }
        }

        /** Builds a bunker when the first song is almost over, and stays in it until it has got in. */
        private final class Builder extends Kind {
            /** Begins so many ticks before the end of the song, and puts down a block after so many. */
            private static final int BEGINS = 60 * SECOND, EVERY = 4;
            /** How far it is from the middle to the outside, how thick the walls are, and how high it is inside. */
            private static final int SIDE = 3, THICK = 2, HIGH = 3;
            private final Deque<int[]> left = new ArrayDeque<>();
            private Location site;
            private int before;

            Builder() {
                super("Builder", WALKS);
            }

            @Override
            void hides() {
                if (site == null && mode.times().start(Phase.SILENCE) - mode.elapsed() > BEGINS) super.hides();
                else builds();
            }

            @Override
            void flees() {
                if (site != null && struck() > before) super.flees();
                else builds();
            }

            private void plan() {
                site = who.at();
                before = struck();
                for (int up = 0; up < HIGH + THICK; up++) {
                    for (int dx = -SIDE; dx <= SIDE; dx++) {
                        for (int dz = -SIDE; dz <= SIDE; dz++) {
                            if (up >= HIGH || Math.max(Math.abs(dx), Math.abs(dz)) > SIDE - THICK) left.add(new int[]{dx, up, dz});
                        }
                    }
                }
            }

            private void builds() {
                if (site == null) plan();
                who.sneaking = who.sprinting = false;
                falls(who);
                if (now % EVERY != 0) return;
                while (!left.isEmpty()) {
                    int[] next = left.poll();
                    Block block = home.getWorld().getBlockAt(site.getBlockX() + next[0], site.getBlockY() + next[1], site.getBlockZ() + next[2]);
                    if (!block.isReplaceable()) continue;
                    test.build(who, block.getX(), block.getY(), block.getZ(), Material.DEEPSLATE_BRICKS);
                    makes(who, GameEvent.BLOCK_PLACE, block.getLocation());
                    return;
                }
            }
        }

        /** Digs down when the chase begins, and on through the rock whenever it comes close or something has hit them there. Until then they know what to do. */
        private final class Digger extends Expert {
            /** So deep, a block after so many ticks, with a lid over them after so many blocks. */
            private static final int DEEP = 18, EVERY = 5, LID = 4;
            /** They go on when it is so close, in blocks, and so many blocks in the same direction. */
            private static final double CLOSE = 25;
            private static final int LONG = 10;
            private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            private int deep, straight, goesOn, before;
            private int[] way;

            Digger() {
                super("Digger");
            }

            @Override
            void flees() {
                who.sneaking = who.sprinting = false;
                falls(who);
                if (now % EVERY != 0 || who.fell > 0) return;
                Location at = who.at();
                int bx = at.getBlockX(), by = at.getBlockY(), bz = at.getBlockZ();
                if (deep < DEEP) {
                    test.dig(who, bx, by - 1, bz);
                    if (++deep == LID) test.build(who, bx, by + 2, bz, Material.COBBLESTONE);
                    return;
                }
                if (struck() > before) {
                    before = struck();
                    goesOn = LONG;
                }
                if (--goesOn < 0 && mode.giant().distance(at) > CLOSE) return;
                if (straight-- <= 0) turn(at);
                for (int up = 0; up < 2; up++) test.dig(who, bx + way[0], by + up, bz + way[1]);
                if (isFree(bx + way[0], by, bz + way[1])) who.at(at.add(way[0], 0, way[1]));
                else straight = 0;
            }

            private void turn(Location at) {
                straight = LONG;
                double most = -Double.MAX_VALUE;
                for (int[] one : SIDES) {
                    Location there = at.clone().add(one[0] * LONG, 0, one[1] * LONG);
                    double out = flat(there, home), far = out > EDGE ? -out : mode.giant().distance(there);
                    if (far <= most) continue;
                    most = far;
                    way = one;
                }
            }

            private boolean isFree(int x, int y, int z) {
                return !Toughness.solid(mode.giant().cell(x, y, z)) && !Toughness.solid(mode.giant().cell(x, y + 1, z));
            }
        }

        /** Builds a tower under their own feet when the chase begins, and another one when that is gone. */
        private final class Climber extends Kind {
            /** So high, a block after so many ticks. After a fall they run for so many ticks first. */
            private static final int HIGH = 45, EVERY = 8, RUNS = 5 * SECOND;
            /** Whoever falls further than this has lost their tower, in blocks. */
            private static final double LOST = 3;
            private int high, runs;
            private boolean lost;

            Climber() {
                super("Climber", WALKS);
            }

            @Override
            void flees() {
                if (runs-- > 0) {
                    super.flees();
                    return;
                }
                who.sneaking = who.sprinting = false;
                falls(who);
                lost |= who.fell > LOST;
                if (who.fell > 0) return;
                if (lost) {
                    lost = false;
                    high = 0;
                    runs = RUNS;
                    return;
                }
                Location at = who.at();
                if (high >= HIGH || now % EVERY != 0 || Toughness.solid(mode.giant().cell(at.getBlockX(), at.getBlockY() + 2, at.getBlockZ()))) return;
                test.build(who, at.getBlockX(), at.getBlockY(), at.getBlockZ(), Material.COBBLESTONE);
                who.at(at.add(0, 1, 0));
                high++;
            }
        }

        /** Stays right next to somebody else, whatever those do. */
        private final class Follower extends Kind {
            /** So close is close enough, and from further away than this they run after them, in blocks. */
            private static final double CLOSE = 2, BEHIND = 6;
            private Kind friend;

            Follower() {
                super("Follower", WALKS);
            }

            @Override
            void hides() {
                if (!follows()) super.hides();
            }

            @Override
            void flees() {
                if (!follows()) super.flees();
            }

            /** @return false when there is nobody to follow any more */
            private boolean follows() {
                Location at = who.at();
                if (friend == null || !friend.isIn()) {
                    friend = all.stream().filter(one -> one.isIn() && !(one instanceof Follower)).min(Comparator.comparingDouble(one -> flat(one.who.at(), at))).orElse(null);
                }
                if (friend == null) return false;
                double far = flat(friend.who.at(), at);
                if (far > CLOSE) goes(friend.who.at(), far > BEHIND ? SPRINTS : friend.who.sneaking ? SNEAKS : WALKS);
                return true;
            }
        }

        /** Logs out when the chase begins and comes back a little later. */
        private final class Quitter extends Kind {
            private static final int AWAY = 10 * SECOND;
            /** Ticks of the server until somebody who comes in has seen that they can only watch. */
            private static final int ARRIVES = 80;
            private int left = -1, arrives = -1;

            Quitter() {
                super("Quitter", SNEAKS);
            }

            @Override
            String fate() {
                return left < 0 ? super.fate() : "logged out after " + NightTimes.clock((long) out);
            }

            @Override
            void goesOn() {
                if (left < 0 && phase == Phase.CHASE && isIn()) {
                    out = mode.elapsed();
                    left = now;
                    test.leave(who);
                } else if (left >= 0 && now == left + AWAY) {
                    test.enter(who);
                    arrives = Bukkit.getCurrentTick() + ARRIVES;
                } else if (arrives >= 0 && Bukkit.getCurrentTick() >= arrives) {
                    arrives = -1;
                    if (isIn() || who.player.getGameMode() != GameMode.SPECTATOR) test.problem(name + " has logged out and come back, and does not only watch");
                } else {
                    super.goesOn();
                }
            }
        }
    }
}
