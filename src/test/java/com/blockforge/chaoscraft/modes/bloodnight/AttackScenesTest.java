package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.AttackScenes.Duel;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Move;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import com.blockforge.chaoscraft.modes.bloodnight.Melee.Kind;
import org.bukkit.Location;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the self-test does to try out each attack has to be right itself, or it would complain about nothing. */
class AttackScenesTest {
    /** These only need their feet. With the others something firm is in the way. */
    private static final Set<String> STEPS = Set.of("stomp", "bite", "tunnel_bite");
    private static final Map<Pose, Move> MOVES = GiantMoves.read();

    @BeforeAll
    static void load() {
        GameBlocks.load();
    }

    private static List<Duel> duels() {
        return AttackScenes.all().stream().map(Duel.class::cast).toList();
    }

    /** Are they where its claws, its feet or its jaws are at any moment? @param late for how many ticks they do nothing at first */
    private static boolean isHit(Duel duel, Kind kind, boolean knows, int late) {
        duel.home = new Location(null, 0.5, 64, 0.5);
        duel.y = 64;
        StandIn who = new StandIn(duel.stands(knows));
        Move move = MOVES.get(kind.pose());
        double before = 0;
        for (int tick = 0; tick <= move.length() * 20; tick++) {
            if (tick >= late) duel.acts(who, knows, tick - late);
            double now = tick / 20.0;
            Spot at = Giant.seen(duel.home, 1, who.at());
            for (Blow blow : move.blows()) {
                if (now >= blow.from() && before <= blow.to() && blow.hits(before, now, at.right(), at.up(), at.ahead(), GiantAttack.WIDE, 1.8)) return true;
            }
            before = now;
        }
        return false;
    }

    /** What went wrong is kept by the title, and each part can be run alone. */
    @Test
    void everySceneHasATitleOfItsOwnAndAPart() {
        List<Scene> all = NightTest.all();
        assertEquals(all.size(), all.stream().map(scene -> scene.title).distinct().count());
        assertEquals(Set.copyOf(NightTest.PARTS), all.stream().map(scene -> scene.part).collect(Collectors.toSet()));
        assertTrue(all.stream().anyMatch(Scene::isLong), "the whole nights are left out of a quick look");
        assertFalse(all.stream().allMatch(Scene::isLong));
    }

    @Test
    void eachAttackHasOne() {
        assertEquals(Strikes.all(null).stream().map(GiantAttack::getId).collect(Collectors.toSet()), duels().stream().map(duel -> duel.attack).collect(Collectors.toSet()));
    }

    @Test
    void whoeverStandsStillIsHitAndWhoeverKnowsWhatToDoIsNot() {
        for (Duel duel : duels()) {
            Kind kind = Melee.KINDS.stream().filter(one -> one.id().equals(duel.attack)).findFirst().orElse(null);
            if (kind == null) continue;
            assertTrue(isHit(duel, kind, false, 0), duel.title);
            // Without the wall it would get them, or that would not say anything about walls
            if (!STEPS.contains(duel.attack)) assertTrue(isHit(duel, kind, true, 0), duel.title);
            else for (int late = 0; late <= 1; late++) assertFalse(isHit(duel, kind, true, late), duel.title + ", " + late + " late");
        }
    }
}
