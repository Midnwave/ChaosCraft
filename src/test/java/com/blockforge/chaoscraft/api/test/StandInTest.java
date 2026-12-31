package com.blockforge.chaoscraft.api.test;

import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class StandInTest {
    private final StandIn nobody = new StandIn(new Location(null, 10, 64, -3));

    @Test
    void hasAPlaceThatOnlyTheTestCanChange() {
        Player player = nobody.player;
        player.getLocation().add(5, 5, 5);
        assertEquals(new Location(null, 10, 64, -3), player.getLocation());
        assertEquals(65.62, player.getEyeLocation().getY(), 1e-9);
        nobody.at(new Location(null, 1, 2, 3));
        assertEquals(2, player.getLocation().getY());
    }

    @Test
    void countsAsOnePlayerWhoCanBeATargetButNotBeHurt() {
        Player player = nobody.player;
        assertTrue(player.isOnline());
        assertFalse(player.isDead());
        assertFalse(player.hasPermission("chaoscraft.mode.exempt"));
        // Attacks leave everyone alone who is not in survival, and the mode still aims at adventurers
        assertEquals(GameMode.ADVENTURE, player.getGameMode());
        assertEquals(player.getUniqueId(), player.getUniqueId());
        assertNotEquals(player.getUniqueId(), new StandIn(nobody.at()).player.getUniqueId());
    }

    @Test
    void worksInListsAndSets() {
        Player other = new StandIn(nobody.at()).player;
        Set<Player> set = new HashSet<>(List.of(nobody.player, other));
        assertEquals(2, set.size());
        assertTrue(set.contains(nobody.player));
        assertTrue(List.of(other, nobody.player).contains(nobody.player));
        assertFalse(List.of(other).contains(nobody.player));
    }

    @Test
    void whateverIsDoneToItDoesNothing() {
        Player player = nobody.player;
        player.sendActionBar(Component.text("hello"));
        player.damage(1000);
        player.setGlowing(true);
        assertFalse(player.isGlowing());
        assertEquals(0, player.getNoDamageTicks());
        assertEquals(20, player.getHealth());
    }

    @Test
    void remembersWhereItIsWhatItMayDoAndWhatItWasTold() {
        Player player = nobody.player, other = new StandIn("Somebody", nobody.at()).player;
        assertEquals("Somebody", other.getName());
        assertTrue(player.teleport(new Location(null, 1, 2, 3)));
        assertEquals(new Location(null, 1, 2, 3), nobody.at());
        assertThrows(IllegalStateException.class, () -> player.setSpectatorTarget(other), "as the game does it");
        player.setGameMode(GameMode.SPECTATOR);
        player.setSpectatorTarget(other);
        assertEquals(other, player.getSpectatorTarget());
        player.setGameMode(GameMode.SURVIVAL);
        assertNull(player.getSpectatorTarget());
        player.sendMessage(Component.text("hello"));
        assertEquals(List.of("hello"), nobody.told);
        player.playSound(nobody.at(), "minecraft:chaoscraft.scream", 1, 1);
        assertEquals(List.of("minecraft:chaoscraft.scream"), nobody.heard);
        nobody.dead = true;
        assertTrue(player.isDead());
        player.spigot().respawn();
        assertFalse(player.isDead());
    }

    @Test
    void tellsRightAwayWhatItHearsAndFromWhere() {
        Map<String, Location> heard = new HashMap<>();
        nobody.ears = heard::put;
        nobody.player.playSound(new Location(null, 4, 5, 6), "heart", 1, 1);
        nobody.player.playSound(nobody.player, "breath", 1, 1);
        assertEquals(new Location(null, 4, 5, 6), heard.get("heart"));
        assertTrue(heard.containsKey("breath"));
        assertNull(heard.get("breath"), "that comes from somebody and not from a place");
    }

    @Test
    void canBringSomethingAlongThatOnlyKnowsOneAnswer() {
        TNTPrimed bang = StandIn.only(TNTPrimed.class, "getSource", nobody.player);
        assertSame(nobody.player, bang.getSource());
        assertEquals(0, bang.getFuseTicks());
    }

    /** A number of the wrong kind would only be found out in the middle of a self-test. */
    @Test
    void everyAnswerHasTheRightType() {
        for (Method method : Player.class.getMethods()) {
            if (method.getParameterCount() > 0 || java.lang.reflect.Modifier.isStatic(method.getModifiers())) continue;
            assertDoesNotThrow(() -> method.invoke(nobody.player), method.getName());
        }
    }
}
