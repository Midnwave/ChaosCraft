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
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Nights from their beginning to their end, with fake players who each have a way of their own to get through them. Whoever is
 * hit often enough is out. They show whether everything also works together, how hard a night is, and what it costs the server.
 */
final class FullNights {
    private static final int SECOND = Scene.SECOND;

    private FullNights() {}

    static List<Scene> all() {
        return List.of(new FullNight("A whole night with one player of each kind", 1, true), new FullNight("A whole night with one player who does everything right", 0, false),
                new FullNight("A whole night with a crowd", 2, false));
    }

    private static double flat(Location one, Location other) {
        return Math.hypot(one.getX() - other.getX(), one.getZ() - other.getZ());
    }

    private static final class FullNight extends Scene {
        /** So many hits are the end of somebody. That is about what players with good armor take when nothing heals them. */
        private static final int LIVES = 4;
        /** They begin so far from the middle, and never get further away from it than this, in blocks: the land may not be loaded there. */
        private static final double AROUND = 24, EDGE = 90;
        /** From so many directions they pick one. */
        private static final int WAYS = 16;
        /** How long it may take on top of what the settings say, in seconds: until it lets go of somebody, and until it is with somebody who was alone. When there are more than a few, that is so much more for each of them. */
        private static final int LETS_GO = 10, GETS_THERE = 15, EACH_MORE = 8, FEW = 4;
        /** While it looks for players it screams at least once in so many seconds. */
        private static final int SCREAMS = 30;
        /** So much of the server's time a tick may take on average, in milliseconds. */
        private static final double COSTS = 25;

        /** How many there are of each kind, or 0 for nobody but the one who does everything right. */
        private final int each;
        /** The warning is as long as it usually is. */
        private final boolean warned;
        private final Random random = new Random();
        private final List<Kind> all = new ArrayList<>();
        /** What its scream, a blood heart and an eye that has noticed somebody sound like. */
        private String scream, beats, stares;
        /** The part of the night it is, how many ticks there have been since the first song began, and how many hits are counted. */
        private Phase phase;
        private int now, counted;
        private int screams, screamed = -1;
        /** How many were still in it when the chase began, and how many hearts still beat then. */
        private int chased, hearts;

        FullNight(String title, int each, boolean warned) {
            super("night", title, true);
            this.each = each;
            this.warned = warned;
        }

        @Override
        boolean isLong() {
            return true;
        }

        @Override
        List<StandIn> cast() {
            on(BloodSetting.values());
            scream = mode.config().text(Text.NATURAL_SCREAM);
            beats = name(Text.HEART_BEATS);
            stares = name(Text.EYE_STARES);
            if (each == 0) all.add(new Expert());
            for (int i = 0; i < each; i++) {
                all.addAll(List.of(new Camper(), new Kind("Sneaker", SNEAKS), new Noisy(), new Helper("Helper"), new Thrower(), new Builder(), new Digger(), new Climber(),
                        new Kind("Runner", WALKS), new Follower(), new Quitter(), new Expert()));
            }
            return all.stream().map(kind -> kind.who).toList();
        }

        private String name(Text sound) {
            return Noise.of(mode.config().text(sound)).stream().map(Noise::sound).findFirst().orElse("");
        }

        @Override
        void write(Script script) {
            NightTimes times = NightTimes.of(mode.config());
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
                begins();
            }
            for (; counted < test.hits().size(); counted++) {
                Hit hit = test.hits().get(counted);
                all.stream().filter(kind -> kind.who.player.getUniqueId().equals(hit.who())).forEach(kind -> kind.suffers(hit));
            }
            if (phase == Phase.CHASE) look();
            all.forEach(Kind::goesOn);
        }

        /** Another part of the night has only just begun. */
        private void begins() {
            if (Math.abs(mode.elapsed() - mode.times().start(phase)) > 2) test.problem("the night goes on at the wrong time to: " + phase);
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
                    chased = (int) all.stream().filter(Kind::isIn).count();
                    hearts = mode.mind().teleports().hearts();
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
            for (Kind kind : all) if (kind.isCareless() && kind.struck == 0) test.problem(kind.name + " was never hit while it was looking for players");
            String song = mode.config().text(Text.STEALTH_SONG);
            if (!BloodPack.STEALTH_SONG.equals(BloodPack.file(song)) || mode.config().seconds(Text.STEALTH_SONG) <= 0) return;
            // Twice it stops for some of them, and goes on from there after a breath
            if (all.stream().noneMatch(kind -> BloodPack.GOES_ON.stream().anyMatch(part -> kind.who.heard.contains(song + "_" + part)))) test.problem("the song has never stopped for a breath");
        }

        /** It may not be after the same player for too long, and nobody may be left alone for too long. */
        private void look() {
            Player prey = mode.mind().prey();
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
            Map<String, List<String>> fates = new LinkedHashMap<>();
            int through = 0, longest = 0, loneliest = 0;
            for (Kind kind : all) {
                boolean safe = kind.out < 0;
                if (mode.hasSurvived(kind.who.player) != safe) test.problem(kind.name + (safe ? " got through the night, and that does not count" : " was out, and still has survived the night"));
                if (safe) through++;
                longest = Math.max(longest, kind.turns.longest);
                loneliest = Math.max(loneliest, kind.turns.loneliest);
                fates.computeIfAbsent(kind.what, what -> new ArrayList<>()).add(each > 1 ? kind.fate() : kind.says());
            }
            fates.forEach((what, how) -> test.note(what + ": " + String.join(", ", how)));
            test.note(chased + " of " + all.size() + " were still in it when the chase began, " + hearts + " blood hearts were left then, and " + through + " got through");
            test.note("it was after nobody for more than " + longest / SECOND + " seconds in a row, left nobody alone for more than " + loneliest / SECOND + ", and teleported " + test.teleports().size() + " times");
            test.note(test.times());
            if (test.cost() > COSTS) test.problem("the night takes too much of the server's time");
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
            /** How often each of its attacks has hit them, how often that is together, and when it was for the first time and when they were out, in ticks since the first song began, or -1. */
            private final Map<String, Integer> by = new TreeMap<>();
            int struck;
            private double first = -1;
            double out = -1;
            /** How it is after them in the chase, and how many were left when it was with them the last time. */
            final Turns turns = new Turns();
            int company;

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

            /** Does it have to find somebody like that during the first song? */
            boolean isCareless() {
                return false;
            }

            final void suffers(Hit hit) {
                if (!isIn()) return;
                by.merge(hit.attack(), 1, Integer::sum);
                if (first < 0) first = hit.at();
                if (++struck < LIVES) return;
                out = hit.at();
                test.kill(who);
            }

            void hears(String sound, Location from) {
                if (screamed == now || !sound.equals(scream)) return;
                screamed = now;
                screams++;
            }

            final String says() {
                if (struck == 0) return "never hit, " + fate();
                String attacks = by.entrySet().stream().map(one -> one.getKey() + (one.getValue() == 1 ? "" : " x" + one.getValue())).collect(Collectors.joining(", "));
                return "hit by " + attacks + ", first after " + NightTimes.clock((long) first) + ", " + fate();
            }

            String fate() {
                return out < 0 ? "got through" : "out after " + NightTimes.clock((long) out);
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
                // It hears whoever runs, so that is only for when it sees them anyway
                boolean seen = found && Sight.through(mode.land(), giant.eyes(), head.getX(), head.getY(), head.getZ()) > Sight.NOTHING;
                getsAway(seen ? SPRINTS : SNEAKS);
                return true;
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
                    double most = -1;
                    for (int i = 0; i < WAYS; i++) {
                        double angle = 2 * Math.PI * i / WAYS;
                        Location there = who.at().add(Math.cos(angle) * AHEAD, 0, Math.sin(angle) * AHEAD);
                        double far = flat(there, home) > EDGE ? 0 : mode.giant().distance(there);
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
            boolean isCareless() {
                return true;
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
            boolean isCareless() {
                return true;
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

        /** Does everything right: helps with the hearts, bursts eyes before they shriek, and in the chase sees what it is about to do and where that hits. */
        private final class Expert extends Helper {
            /** From so close they can hit an eye, in blocks, and so many ticks after it has noticed them. */
            private static final double REACHES = 3.5;
            private static final int HITS = 10;
            /** It has begun with something for so long until they see what that is, in seconds, and they only care when it is so close, in blocks. */
            private static final double SEES = 0.25, CLOSE = 20;
            private static final double TICK = 0.05, TALL = 1.8;
            private int stared = -HITS;

            Expert() {
                super("Expert");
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

            @Override
            void flees() {
                if (!dodges()) getsAway(SPRINTS);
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
                if (site != null && struck > before) super.flees();
                else builds();
            }

            private void plan() {
                site = who.at();
                before = struck;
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

        /** Digs down when the chase begins, and on through the rock whenever it comes close. */
        private final class Digger extends Kind {
            /** So deep, a block after so many ticks, with a lid over them after so many blocks. */
            private static final int DEEP = 18, EVERY = 5, LID = 4;
            /** They go on when it is so close, in blocks, and so many blocks in the same direction. */
            private static final double CLOSE = 25;
            private static final int LONG = 10;
            private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            private int deep, straight;
            private int[] way;

            Digger() {
                super("Digger", SNEAKS);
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
                if (mode.giant().distance(at) > CLOSE) return;
                if (straight-- <= 0) turn(at);
                for (int up = 0; up < 2; up++) test.dig(who, bx + way[0], by + up, bz + way[1]);
                if (isFree(bx + way[0], by, bz + way[1])) who.at(at.add(way[0], 0, way[1]));
                else straight = 0;
            }

            private void turn(Location at) {
                straight = LONG;
                double most = -1;
                for (int[] one : SIDES) {
                    Location there = at.clone().add(one[0] * LONG, 0, one[1] * LONG);
                    double far = flat(there, home) > EDGE ? 0 : mode.giant().distance(there);
                    if (far <= most) continue;
                    most = far;
                    way = one;
                }
            }

            private boolean isFree(int x, int y, int z) {
                return Toughness.firm(mode.giant().cell(x, y, z)) == 0 && Toughness.firm(mode.giant().cell(x, y + 1, z)) == 0;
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
                if (high >= HIGH || now % EVERY != 0 || Toughness.firm(mode.giant().cell(at.getBlockX(), at.getBlockY() + 2, at.getBlockZ())) > 0) return;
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
