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
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/** One thing the self-test looks at. It has a night of its own, with fake players who each do something else. */
abstract class Scene {
    /** Ticks until something that was asked for has to be there. */
    static final int SOON = 60;
    static final int SECOND = 20;
    /** How fast players are, in blocks a second. */
    static final double SPRINTS = 5.6, WALKS = 4.3, SNEAKS = 1.3;
    /** So long the chase is at least, however long its song is, in seconds. */
    private static final int LONG = 900;
    /** So far away from home somebody goes who wants to get away from it, in blocks, and into which of so many directions. */
    private static final double FAR = 90;
    private static final int WAYS = 8;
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
        return cast();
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

    // ---- What many of them need ----

    /** What a setting is at first counts, and not what staff have picked: it has to be the same test everywhere. */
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

    /** For how long it has been after somebody and for how long they have been alone, both without a break, and the longest of each, in ticks. */
    static final class Turns {
        int now, alone, longest, loneliest;

        /** One more tick. @param after it is after them @param with and it is at least close to them */
        void tick(boolean after, boolean with) {
            now = after ? now + 1 : 0;
            alone = with ? 0 : alone + 1;
            longest = Math.max(longest, now);
            loneliest = Math.max(loneliest, alone);
        }
    }

    // ---- Places ----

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
            if (under < at.getWorld().getMinHeight() || Toughness.firm(mode.giant().cell(at.getBlockX(), under, at.getBlockZ())) > 0) {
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
