package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.rig.Part;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The hand that comes out of the ground closes around whoever stands there. */
class BuriedHandTest {
    /** The last part of each finger, what is before that, and how high a player is. */
    private static final String TIP = "redstone_block", CLAW = "bone_block";
    private static final double TALL = 1.8, WIDE = 0.3;

    private static double off(Vector3f at) {
        return Math.hypot(at.x, at.z);
    }

    private static List<Part> parts(double curl, String block) {
        return BuriedHand.hand(curl).stream().filter(part -> part.block.equals(block)).toList();
    }

    /** Each part moves from where it is while the hand is open to where it is when that is closed. */
    @Test
    void itHasTheSamePartsAllTheTime() {
        List<Part> open = BuriedHand.hand(0), shut = BuriedHand.hand(1);
        assertEquals(open.size(), shut.size());
        for (int i = 0; i < open.size(); i++) {
            assertEquals(open.get(i).block, shut.get(i).block);
            assertTrue(open.get(i).half.distance(shut.get(i).half) < 0.001, "part " + i + " grows or shrinks");
        }
        assertEquals(5, parts(0, TIP).size());
    }

    @Test
    void itClosesOverWhoeverStandsThere() {
        for (Part tip : parts(0, TIP)) assertTrue(off(tip.center) > 1.2, "there is no room between its fingers while it is open");
        for (Part claw : parts(1, CLAW)) assertTrue(claw.center.y > TALL, "a claw goes right through them");
        for (Part tip : parts(1, TIP)) assertTrue(off(tip.center) < 1.2 && tip.center.y > TALL, "it does not close over them, a finger ends at " + tip.center);
    }

    /** Whoever stands in the middle does not have their head inside a block. */
    @Test
    void nothingOfItIsWhereTheyStand() {
        for (double curl : new double[]{0, 1}) {
            for (Part part : BuriedHand.hand(curl)) {
                Vector3f from = new Vector3f(part.center).sub(part.rot.transform(new Vector3f(0, 0, part.half.z))), to = new Vector3f(part.center).add(part.rot.transform(new Vector3f(0, 0, part.half.z)));
                for (double way = 0; way <= 1; way += 0.1) {
                    Vector3f at = new Vector3f(from).lerp(to, (float) way);
                    if (at.y < 0 || at.y > TALL) continue;
                    assertTrue(off(at) > part.half.x + WIDE, part.block + " is where they stand");
                }
            }
        }
    }
}