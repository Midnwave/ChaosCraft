package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Physique;
import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Stance;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How big, fast and strong the settings make the giant. */
class GaitTest {

    /** What the settings are at first, except for some of them. */
    private static ToDoubleFunction<BloodSetting> with(Object... others) {
        Map<BloodSetting, Double> changed = new HashMap<>();
        for (int i = 0; i < others.length; i += 2) changed.put((BloodSetting) others[i], ((Number) others[i + 1]).doubleValue());
        return setting -> changed.getOrDefault(setting, setting.field().fallback());
    }

    /** The tests that send it through houses and caves are made with these numbers, for its usual size and for the one it was made in. */
    @Test
    void isTheOneThatWasTried() {
        Physique body = Gait.HUNT.physique(with()), made = Gait.HUNT.physique(with(BloodSetting.GIANT_SIZE, 1));
        assertEquals(new Room(3, 6, 2, 7), body.room(Stance.UPRIGHT));
        assertEquals(new Room(3, 3, 1, 1), body.room(Stance.FOURS));
        assertEquals(new Room(5, 3, 0, 1), body.room(Stance.TUNNEL));
        assertEquals(new Room(3, 2, 0, 1), body.room(Stance.FLAT));
        assertEquals(new Room(3, 6, 0, 0), body.room(Stance.SHAFT));
        assertEquals(new Room(5, 11, 3, 15), made.room(Stance.UPRIGHT));
        assertEquals(new Room(5, 6, 2, 3), made.room(Stance.FOURS));
        assertEquals(new Room(10, 6, 0, 3), made.room(Stance.TUNNEL));
        assertEquals(new Room(5, 4, 0, 3), made.room(Stance.FLAT));
        assertEquals(new Room(5, 11, 0, 0), made.room(Stance.SHAFT));
        assertEquals(16.6, body.speed(Stance.UPRIGHT));
        assertEquals(12, body.speed(Stance.FOURS));
        assertEquals(9, body.speed(Stance.TUNNEL));
        assertEquals(4, body.speed(Stance.FLAT));
        assertEquals(10, body.speed(Stance.SHAFT));
    }

    /** Close to the ground its claws and jaws get no higher than somebody's head, so a way that ends lower down than that would leave it there with nothing to hit. */
    @Test
    void getsUpHighOnlyOnItsFeet() {
        for (Gait gait : Gait.values()) {
            Physique body = gait.physique(with());
            for (Stance stance : Stance.values()) assertTrue(stance == Stance.UPRIGHT || body.room(stance).reach() <= 3, gait + " " + stance + ": " + body.room(stance));
        }
    }

    @Test
    void isSlowWhileItKnowsNothing() {
        assertEquals(2.3, Gait.WANDER.physique(with()).speed(Stance.UPRIGHT));
        for (Stance stance : Stance.values()) assertTrue(Gait.WANDER.physique(with()).speed(stance) <= 2.3, "it is in a hurry: " + stance);
        // On all fours it is faster than a player who sprints, and faster like that than on its feet
        Physique prowls = Gait.PROWL.physique(with());
        assertTrue(prowls.speed(Stance.FOURS) > 5.6 * 1.3 && prowls.speed(Stance.UPRIGHT) < prowls.speed(Stance.FOURS));
    }

    @Test
    void digsOnlyWhereItMay() {
        assertFalse(Gait.HUNT.physique(with(BloodSetting.BREAKS, 0)).can(Stance.SHAFT));
        assertFalse(Gait.WANDER.physique(with()).can(Stance.SHAFT), "it digs for nobody");
        assertFalse(Gait.HUNT.physique(with(BloodSetting.FULL_TUNNEL, 0)).can(Stance.TUNNEL));
        assertTrue(Gait.HUNT.physique(with(BloodSetting.FULL_TUNNEL, 0)).can(Stance.FLAT));
        assertFalse(Gait.HUNT.physique(with(BloodSetting.FLAT_TUNNEL, 0)).can(Stance.FLAT));
    }

    @Test
    void takesAsMuchRoomAsItIsBig() {
        Physique big = Gait.HUNT.physique(with(BloodSetting.GIANT_SIZE, 2)), small = Gait.HUNT.physique(with(BloodSetting.GIANT_SIZE, 0.5));
        assertEquals(new Room(10, 22, 6, 30), big.room(Stance.UPRIGHT));
        assertEquals(new Room(20, 12, 0, 6), big.room(Stance.TUNNEL));
        for (Stance stance : Stance.values()) assertTrue(small.room(stance).width() >= 3 && small.room(stance).height() >= 2, stance + ": " + small.room(stance));
    }

    /** Whatever somebody picks on the panel, it can still walk and nothing takes forever. */
    @Test
    void worksWithEverySetting() {
        for (Gait gait : Gait.values()) {
            for (Physique body : new Physique[] {gait.physique(setting -> setting.field().min()), gait.physique(setting -> setting.field().max()), gait.physique(with(BloodSetting.BREAKS, 0))}) {
                assertTrue(body.can(Stance.UPRIGHT));
                for (Stance stance : Stance.values()) {
                    assertTrue(Double.isFinite(body.speed(stance)) && body.speed(stance) >= 0, gait + " " + stance);
                    Room room = body.room(stance);
                    assertTrue(room.width() > 0 && room.height() > room.clear(), gait + " " + stance + ": " + room);
                }
            }
        }
    }
}
