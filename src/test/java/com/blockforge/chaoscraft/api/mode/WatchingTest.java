package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.api.test.StandIn;
import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Whoever is out of a round looks on through the eyes of those who are in it. */
class WatchingTest {
    /** Nothing happens in it, but nobody can be told to go to a place without a world. */
    private static final World WORLD = (World) Proxy.newProxyInstance(WatchingTest.class.getClassLoader(), new Class<?>[]{World.class}, (self, method, args) ->
            switch (method.getName()) {
                case "equals" -> self == args[0];
                case "hashCode" -> 1;
                default -> null;
            });

    private final Location here = new Location(WORLD, 0, 64, 0);
    private final Player viewer = new StandIn("Viewer", here).player;
    private final Player one = new StandIn("One", here).player, two = new StandIn("Two", here).player, three = new StandIn("Three", here).player;
    private final Watching watching = new Watching();

    private void ticks(int many, Player... playing) {
        for (int i = 0; i < many; i++) watching.tick(List.of(playing));
    }

    /** @return whether they could get out of the head they are in */
    private boolean sneak() {
        PlayerStopSpectatingEntityEvent event = new PlayerStopSpectatingEntityEvent(viewer, viewer.getSpectatorTarget());
        watching.onStop(event);
        return !event.isCancelled();
    }

    private void begin() {
        viewer.setGameMode(GameMode.SPECTATOR);
        watching.add(viewer);
    }

    @Test
    void theyLookThroughSomebodysEyesAtOnce() {
        begin();
        ticks(1, one, two);
        assertEquals(one, viewer.getSpectatorTarget());
    }

    @Test
    void sneakingGoesOnToTheNextOneAndNeverOut() {
        begin();
        ticks(20, one, two, three);
        for (Player next : List.of(two, three, one)) {
            assertFalse(sneak());
            ticks(20, one, two, three);
            assertEquals(next, viewer.getSpectatorTarget());
        }
    }

    /** The game tells it again every tick for as long as the key is held. */
    @Test
    void holdingTheKeyDoesNotRushThroughEveryone() {
        begin();
        ticks(20, one, two, three);
        for (int i = 0; i < 5; i++) {
            sneak();
            ticks(1, one, two, three);
        }
        assertEquals(two, viewer.getSpectatorTarget());
    }

    @Test
    void whoeverTheyWatchedIsOutSoTheyGoOn() {
        begin();
        ticks(20, one, two);
        ticks(1, two);
        assertEquals(two, viewer.getSpectatorTarget());
        ticks(1);
        assertNull(viewer.getSpectatorTarget());
    }

    @Test
    void withNobodyLeftTheyStayWhereTheyAre() {
        begin();
        ticks(5);
        PlayerMoveEvent flies = new PlayerMoveEvent(viewer, here, here.clone().add(3, 0, 0));
        watching.onMove(flies);
        assertEquals(here.toVector(), flies.getTo().toVector());
    }

    @Test
    void nobodyElseIsHeld() {
        ticks(5, one, two);
        assertNull(viewer.getSpectatorTarget());
        PlayerMoveEvent walks = new PlayerMoveEvent(one, here, here.clone().add(3, 0, 0));
        watching.onMove(walks);
        assertEquals(3, walks.getTo().getX());
    }
}
