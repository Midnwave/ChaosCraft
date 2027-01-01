package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.GameEvent;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** One thing the self-test looks at. It has a night of its own, with fake players who each do something else. */
abstract class Scene {
    /** Ticks until something that was asked for has to be there. */
    static final int SOON = 60;
    static final int SECOND = 20;
    /** How fast players are, in blocks a second. */
    static final double SPRINTS = 5.6, WALKS = 4.3, SNEAKS = 1.3;
    /** So much is the end of somebody, in half hearts before armor: about four usual hits. That is what players with good armor take when nothing heals them. */
    private static final double TAKES = 6400;
    /** So long the chase is at least, however long its song is, in seconds. */
    private static final int LONG = 900;
    /** So far away from home somebody goes who wants to get away from it, in blocks, and into which of so many directions. */
    private static final double FAR = 90;
    private static final int WAYS = 8;
    /** How far to its side somebody can be and still be right in front of it, in degrees, and how much of them it has to see there. */
    private static final int[] SIDES = {0, 10, -10, 20, -20, 30, -30};
    private static final double CLEAR = 0.6;
    /** So much higher or lower the next step may be: nobody runs up or down a cliff. Further from home than this the land may not be loaded, in blocks. They turn by so much then, in degrees. */
    private static final double UP = 1.2, DOWN = 4, EDGE = 90;
    private static final int TURNS = 40;
    /** Falling, in blocks a tick: how much faster each tick, and the most. */
    private static final double PULL = 0.08, FASTEST_FALL = 3.9;

    /** The part of the self-test it belongs to, which can also be run alone. */
    final String part;
    /** What it is about, for the report. */
    final String title;
    /** Many ticks of the night go into one of the server. */
    final boolean fast;

    protected NightTest test;
    protected BloodNightMode mode;
    /** The middle of the place, on the ground, and the block that is in. */
    protected Location home;
    protected int x, y, z;

    Scene(String part, String title, boolean fast) {
        this.part = part;
        this.title = title;
        this.fast = fast;
    }

    /** It is its turn. @return who is there when it begins */
    final List<StandIn> takes(NightTest test, BloodNightMode mode, Location home) {
        this.test = test;
        this.mode = mode;
        this.home = home;
        x = home.getBlockX();
        y = home.getBlockY();
        z = home.getBlockZ();
        // It has to be the same test everywhere, whatever staff have picked
        if (!isAsSet()) mode.config().pretendUsual();
        return cast();
    }

    /** Is it about the settings as staff have them? Everything else is played with the usual ones. */
    boolean isAsSet() {
        return false;
    }

    /** Who is there when it begins. What it pretends about the settings is said here as well. */
    abstract List<StandIn> cast();

    /** What happens. The night is not there yet when this is asked. */
    abstract void write(Script script);

    /** Looks after what has to be right all the time, every tick. */
    void watch() {}

    /** Does it tell the giant itself what to do in the chase? Then the giant does nothing by itself. */
    boolean leads() {
        return false;
    }

    /** May the giant do that to players? */
    boolean allows(String attack) {
        return true;
    }

    /** Is it too long for a quick look? */
    boolean isLong() {
        return false;
    }

    /** How many ticks of the night go into one of the server at most, when it is {@link #fast}. */
    int atOnce() {
        return SECOND;
    }

    // ---- What many of them need ----

    /** As usual again, after it was turned off or was something else. */
    final void on(BloodSetting... settings) {
        for (BloodSetting setting : settings) mode.config().pretend(setting, setting.field().fallback());
    }

    final void off(BloodSetting... settings) {
        for (BloodSetting setting : settings) mode.config().pretend(setting, 0);
    }

    /** Without blood hearts, and with as much time as it takes: how it is in every scene of the chase. */
    final void onlyChase() {
        off(BloodSetting.HEARTS, BloodSetting.HEARTS_EACH);
        mode.config().pretend(BloodSetting.CHASE, LONG);
    }

    /** Goes on to the first song. */
    final Script begin(Script script) {
        return script.then(() -> mode.skipTo(Phase.STEALTH))
                .until(SOON, "the first song did not begin after the warning", () -> mode.phase() == Phase.STEALTH);
    }

    /** Goes on to the chase, and waits until it is out of the ground. */
    final Script chase(Script script) {
        return script.then(() -> mode.skipTo(Phase.CHASE))
                .until(SOON, "the chase did not begin", () -> mode.phase() == Phase.CHASE)
                .until(10 * SECOND, "it does not come out of the ground", () -> !mode.giant().isActing());
    }

    /** Have they heard all of it? What staff have turned off cannot be missed. */
    final boolean heard(StandIn who, Text sound) {
        return Noise.of(mode.config().text(sound)).stream().allMatch(noise -> who.heard.contains(noise.sound()));
    }

    /** What has hit somebody first, or null. @param since only what came after so many hits counts */
    final NightTest.Hit hit(StandIn who, int since) {
        return test.hits().stream().skip(since).filter(hit -> hit.who().equals(who.player.getUniqueId())).findFirst().orElse(null);
    }

    final boolean wasHit(StandIn who, int since) {
        return hit(who, since) != null;
    }

    /** From now on they have as much health as players with good armor. */
    final void canTake(StandIn who) {
        who.health = who.mostHealth = TAKES;
    }

    /** Takes from them what a hit does. @return whether that was the end of them */
    final boolean suffers(StandIn who, NightTest.Hit hit) {
        who.health = Math.max(0, who.health - hit.size());
        if (who.health > 0) return false;
        test.kill(who);
        return true;
    }

    /** Shows it, and complains when the mode did not do with it what it should. */
    final <E extends Event & Cancellable> void expect(String what, boolean works, E event) {
        if (test.show(event).isCancelled() == works) test.problem(what + (works ? " does not work" : " works"));
    }

    /** Is this the song that plays right now? @param song null for none */
    final boolean plays(Text song) {
        String wanted = song == null ? "" : mode.config().text(song);
        return Objects.equals(wanted.isBlank() ? null : wanted, mode.plugin().getMusicManager().getCurrentSoundId());
    }

    /** What can be clicked and has grown somewhere. */
    final List<Entity> grown(String tag) {
        return home.getWorld().getEntitiesByClass(Interaction.class).stream().filter(one -> one.getScoreboardTags().contains(tag)).map(Entity.class::cast).toList();
    }

    // ---- What players do ----

    /** Lets it know that somebody does something that can be heard. */
    final void makes(StandIn who, GameEvent what, Location at) {
        test.show(new GenericGameEvent(what, at, who.player, what.getRange(), false));
    }

    /** Something they have thrown or shot lands somewhere. */
    final void lands(StandIn who, Class<? extends Projectile> what, Location at) {
        Projectile thrown = at.getWorld().createEntity(at, what);
        thrown.setShooter(who.player);
        test.show(new ProjectileHitEvent(thrown, null, at.getBlock(), BlockFace.UP));
    }

    final void types(StandIn who) {
        Component text = Component.text("where is it");
        test.show(new AsyncChatEvent(false, who.player, Set.of(), ChatRenderer.defaultRenderer(), text, text, null));
    }

    /** Clicks a blood heart or something else that has grown there. */
    final void touches(StandIn who, Entity what) {
        test.show(new PlayerInteractEntityEvent(who.player, what, EquipmentSlot.HAND));
    }

    /** Hits a red eye. @return whether that is all it does, as it is nothing that can be hurt */
    final boolean hits(StandIn who, Entity what) {
        return test.show(new PrePlayerAttackEntityEvent(who.player, what, true)).isCancelled();
    }

    /** For how long it has been after somebody and for how long they have been alone, both without a break, and the longest of each, in ticks. And how often it was after them, and for how long together. */
    static final class Turns {
        int now, alone, longest, loneliest, times, all;

        /** One more tick. @param after it is after them @param with and it is at least close to them */
        void tick(boolean after, boolean with) {
            if (after && now == 0) times++;
            if (after) all++;
            now = after ? now + 1 : 0;
            alone = with ? 0 : alone + 1;
            longest = Math.max(longest, now);
            loneliest = Math.max(loneliest, alone);
        }
    }

    /** The one that came up most often first. */
    static String often(Map<String, Integer> all, Function<Integer, String> many) {
        return all.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).map(one -> one.getKey() + many.apply(one.getValue())).collect(Collectors.joining(", "));
    }

    /** What it thinks and what it is about, for the report. */
    final String thinks() {
        return mode.isActive() ? BloodReport.brief(mode) : "the night is over";
    }

    /** How it spends its time in the chase. */
    final class Doings {
        /** It is right behind somebody, and from so far away it has almost got to them, in blocks. */
        private static final double RIGHT = 7, CLOSE = 14;
        /** What it did and for how many ticks. */
        private final Map<String, Integer> time = new HashMap<>();
        private int ticks;

        void tick() {
            ticks++;
            time.merge(now(), 1, Integer::sum);
        }

        String says() {
            return often(time, many -> " " + Math.round(100.0 * many / ticks) + "%");
        }

        private String now() {
            Player prey = mode.mind().prey();
            if (mode.mind().teleports().isOnItsWay()) return "teleporting";
            if (mode.mind().lets() > 0) return "letting them run";
            if (mode.giant().stance().isUnderground()) return "under the ground";
            if (mode.mind().isRampant()) return "running through everybody";
            GiantAttack does = mode.strikes().doing();
            if (does != null) return does instanceof Pounce ? "leaping at somebody" : does instanceof RunningClaw ? "striking while it runs" : does instanceof CutOff ? "getting in front of somebody" : "striking";
            if (prey == null) return "looking around";
            if (mode.mind().falls() > 0) return "falling back";
            double far = mode.giant().distance(prey.getLocation());
            return far <= RIGHT ? "right behind somebody" : far <= CLOSE ? "close to somebody" : "on its way";
        }
    }

    /**
     * Somebody who knows what to do when it is right behind them. They run, and when its jaws snap they turn aside, as it leaps at
     * where they would have been. When its claws scrape over the ground they duck, and when it has got in front of them they turn back.
     */
    final class Runaway {
        /** So far ahead they look whether they can run there, each time after so many blocks. */
        private static final int EACH = 4, FAR = 24;
        /** When it is so close they do not run towards it, in blocks: not even this much of their way, from 0 to 1. */
        private static final double CLOSE = 10, TOWARDS = 0.3;
        /** How much it is worth to get away from it, next to a way that is free for long, in blocks. */
        private static final double AWAY = 14;
        /** What it does has to be so close to them, in blocks. */
        private static final double THEIRS = 10;
        private final Predicate<Location> may;
        private final IntSupplier reactions;
        /** Which way they run, one block long, or null before they do. And on which side they turn aside the next time. */
        private Vector way;
        private int side = 1;
        /** What it does that they have an answer to, for how many ticks, and after how many they have it this time. */
        private GiantAttack does;
        private int since, reacts;

        /** @param may where they can run @param reactions after how many ticks they do something about it the next time */
        Runaway(Predicate<Location> may, IntSupplier reactions) {
            this.may = may;
            this.reactions = reactions;
        }

        /** Which way they go in this tick. */
        Vector way(Location at) {
            GiantAttack now = sees(at);
            if (now != does) {
                does = now;
                since = 0;
                reacts = now == null ? 0 : reactions.getAsInt();
            }
            boolean acts = now != null && since++ == reacts;
            // To duck is enough, so they go on in the same direction
            if (acts && !goesOver(now)) way = now instanceof Pounce && way != null ? aside(at) : runs(at);
            else if (way == null || !(isAside() ? free(at, way) >= EACH : isGood(at))) way = runs(at);
            return way.clone();
        }

        /** Do they duck right now, because its claws are about to go over them? */
        boolean ducks() {
            return does != null && goesOver(does) && since > reacts;
        }

        /** Does it go over whoever ducks? When it stands in front of them they rather turn back. */
        private static boolean goesOver(GiantAttack attack) {
            return attack.passesOver() && !(attack instanceof CutOff);
        }

        /** They have turned aside and it has not landed yet. Until then they go on like that, also when that is past it. */
        private boolean isAside() {
            return does instanceof Pounce && since > reacts;
        }

        /** What it does to them that they can see, or null. */
        private GiantAttack sees(Location at) {
            GiantAttack now = mode.strikes().doing();
            if (now instanceof Pounce pounce) return pounce.leapsAt() != null && pounce.leapsAt().distance(at) <= THEIRS ? now : null;
            return now != null && (goesOver(now) || now instanceof CutOff cut && cut.isInFront()) && mode.giant().distance(at) <= THEIRS ? now : null;
        }

        /** Do they not see this time what it does? */
        boolean slips() {
            return does != null && reacts == Integer.MAX_VALUE;
        }

        private boolean isGood(Location at) {
            if (free(at, way) < EACH) return false;
            Vector off = off(at);
            return mode.giant().distance(at) > CLOSE || way.dot(off) >= -TOWARDS;
        }

        /** To one side or the other, whichever is free. */
        private Vector aside(Location at) {
            Vector one = new Vector(-way.getZ() * side, 0, way.getX() * side), other = one.clone().multiply(-1);
            side = -side;
            return free(at, one) >= Math.min(FAR / 2, free(at, other)) ? one : other;
        }

        /** Away from it, and where they can go on like that for as long as possible. */
        private Vector runs(Location at) {
            Vector off = off(at), best = null;
            double most = -Double.MAX_VALUE;
            for (int i = 0; i < 2 * WAYS; i++) {
                double angle = Math.PI * i / WAYS;
                Vector one = new Vector(Math.cos(angle), 0, Math.sin(angle));
                double worth = free(at, one) + AWAY * one.dot(off);
                if (worth <= most) continue;
                most = worth;
                best = one;
            }
            return best;
        }

        /** Away from it, one block long. */
        private Vector off(Location at) {
            Vector off = at.toVector().subtract(mode.giant().at().toVector()).setY(0);
            return off.lengthSquared() < 0.01 ? new Vector() : off.normalize();
        }

        /** For how many blocks they can run that way. */
        private double free(Location at, Vector way) {
            int far = 0;
            while (far < FAR && may.test(at.clone().add(way.clone().multiply(far + EACH)))) far += EACH;
            return far;
        }
    }

    /**
     * Somebody in a crowd it runs through. They run to one side of it all the time, and when its jaws snap and it no longer turns
     * they get away from the line it runs along. That is nearly always back where they came from.
     */
    final class Matador {
        /** Which way they run, one block long, or null before they do. */
        private Vector way;
        /** For how many ticks it has not turned any more, and after how many they turn around this time. */
        private int straight, reacts;
        private final IntSupplier reactions;

        /** @param reactions after how many ticks they turn around the next time */
        Matador(IntSupplier reactions) {
            this.reactions = reactions;
        }

        /** Which way they go in this tick. */
        Vector way(Location at) {
            Location to = mode.strikes().straightTo();
            if (way != null && to != null) {
                if (straight++ == 0) reacts = reactions.getAsInt();
                if (straight == Math.max(1, reacts)) way = off(at, to);
                return way.clone();
            }
            straight = 0;
            Vector off = at.toVector().subtract(mode.giant().at().toVector()).setY(0);
            off = off.lengthSquared() < 0.01 ? new Vector(0, 0, 1) : off.normalize();
            Vector aside = new Vector(-off.getZ(), 0, off.getX());
            if (way != null && aside.dot(way) < 0) aside.multiply(-1);
            way = aside;
            return way.clone();
        }

        /** Away from the line it runs along, on the side of it where they are. */
        private Vector off(Location at, Location to) {
            Vector from = mode.giant().at().toVector(), line = to.toVector().subtract(from).setY(0);
            if (line.lengthSquared() < 0.01) return way.multiply(-1);
            Vector aside = new Vector(-line.getZ(), 0, line.getX()).normalize();
            double side = aside.dot(at.toVector().subtract(from));
            // Right on it they turn back, as it is where they would have been
            if (Math.abs(side) < 0.1 ? aside.dot(way) > 0 : side < 0) aside.multiply(-1);
            return aside;
        }

        /** Do they not see this time that it no longer turns? */
        boolean slips() {
            return straight > 0 && reacts == Integer.MAX_VALUE;
        }

        /** It is no use to go on this way: something is there. */
        void turns() {
            if (way != null) way.multiply(-1);
        }
    }

    /**
     * Which way somebody gets away from it the furthest, one block long, or null when there is nowhere to go.
     *
     * @param ahead so many blocks ahead they look
     * @param may   where they may go
     */
    final Vector escape(Location at, double ahead, Predicate<Location> may) {
        Vector best = null;
        double most = -1;
        for (int i = 0; i < 2 * WAYS; i++) {
            double angle = Math.PI * i / WAYS;
            Vector way = new Vector(Math.cos(angle), 0, Math.sin(angle));
            Location there = at.clone().add(way.clone().multiply(ahead));
            double far = mode.giant().distance(there);
            if (far <= most || !may.test(there)) continue;
            most = far;
            best = way;
        }
        return best;
    }

    /**
     * One tick of somebody who only runs away from it, in a straight line for as long as they can.
     *
     * @param way which way they have been running, or null when they begin with that right now
     * @return which way they run by now
     */
    final Vector flees(StandIn who, Vector way) {
        Location at = who.at();
        Vector on = way == null ? at.toVector().subtract(mode.giant().at().toVector()).setY(0).normalize().multiply(SPRINTS / SECOND) : way;
        for (int turned = 0; turned < 360; turned += TURNS) {
            Location next = ground(at.clone().add(on));
            double up = next.getY() - at.getY(), far = far(next);
            if (up <= UP && up >= -DOWN && (far <= EDGE || far < far(at))) {
                who.at(next);
                break;
            }
            on.rotateAroundY(Math.toRadians(TURNS));
        }
        return on;
    }

    // ---- Places ----

    /** How far from home that is, in blocks. */
    private double far(Location at) {
        return Math.hypot(at.getX() - home.getX(), at.getZ() - home.getZ());
    }

    final Location place(double dx, double dy, double dz) {
        return home.clone().add(dx, dy, dz);
    }

    /** The same place, but on the ground. */
    final Location ground(Location at) {
        int ground = mode.land().ground(at.getBlockX(), at.getBlockZ());
        if (ground > at.getWorld().getMinHeight()) at.setY(ground + 1);
        return at;
    }

    /** On the ground, so many blocks to the right of the giant and ahead of it. */
    final Location near(double right, double ahead) {
        return ground(Giant.on(mode.giant().at(), 1, right, 0, ahead));
    }

    /** On the ground, so many blocks away from the giant where it sees somebody: as straight ahead of it as possible, or a little closer when there is a cliff or a tree in the way. */
    final Location seen(double blocks) {
        Location eyes = mode.giant().eyes();
        for (double far = blocks; far > blocks / 2; far -= 2) {
            for (int side : SIDES) {
                double angle = Math.toRadians(side);
                Location there = near(Math.sin(angle) * far, Math.cos(angle) * far);
                if (Sight.through(mode.land(), eyes, there.getX(), there.getY() + 1, there.getZ()) > CLEAR) return there;
            }
        }
        return near(0, blocks);
    }

    /** On the ground, so many blocks away from the giant and about as high up as it is: ahead of it, or wherever there is no cliff. */
    final Location level(double blocks) {
        double high = mode.giant().at().getY();
        Location best = null;
        for (int i = 0; i < WAYS; i++) {
            double angle = 2 * Math.PI * i / WAYS;
            Location there = near(Math.sin(angle) * blocks, Math.cos(angle) * blocks);
            if (best == null || Math.abs(there.getY() - high) < Math.abs(best.getY() - high)) best = there;
        }
        return best;
    }

    /** A dry place as far away from the giant as possible. */
    final Location away() {
        Location best = null;
        for (int i = 0; i < WAYS; i++) {
            double angle = 2 * Math.PI * i / WAYS;
            Location there = ground(place(Math.cos(angle) * FAR, 0, Math.sin(angle) * FAR));
            if (there.getBlock().getRelative(BlockFace.DOWN).isLiquid()) continue;
            if (best == null || mode.giant().distance(there) > mode.giant().distance(best)) best = there;
        }
        return best == null ? home.clone() : best;
    }

    /** One tick of somebody who falls when there is nothing under their feet. */
    final void falls(StandIn who) {
        Location at = who.at();
        double down = Math.min(FASTEST_FALL, PULL + Math.sqrt(2 * PULL * who.fell));
        while (down > 0) {
            int under = (int) Math.ceil(at.getY()) - 1;
            if (under < at.getWorld().getMinHeight() || Toughness.solid(mode.giant().cell(at.getBlockX(), under, at.getBlockZ()))) {
                who.fell = 0;
                break;
            }
            // No further than to the next block, as there may be a floor under it
            double step = Math.min(down, at.getY() - under);
            at.setY(at.getY() - step);
            who.fell += (float) step;
            down -= step;
        }
        who.at(at);
    }
}
