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
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the self-test does to try out each attack has to be right itself, or it would complain about nothing. */
class AttackScenesTest {
    private static final Map<Pose, Move> MOVES = GiantMoves.read();

    @BeforeAll
    static void load() {
        GameBlocks.load();
    }

    private static List<Duel> duels() {
        return NightTest.scenes("attacks", false).stream().map(Duel.class::cast).toList();
    }

    /** Are they where its claws, its feet or its jaws are at any moment? @param late for how many ticks they do nothing at first */
    private static boolean isHit(Duel duel, Kind kind, boolean knows, int late, double size) {
        duel.home = new Location(null, 0.5, 64, 0.5);
        duel.y = 64;
        duel.size = size;
        StandIn who = new StandIn(duel.stands(knows));
        Move move = MOVES.get(kind.pose());
        double before = 0;
        int draws = (int) Math.round(kind.draws() * 20);
        for (int tick = 0; tick <= draws + move.length() * 20; tick++) {
            if (tick >= late) duel.acts(who, knows, tick - late);
            if (tick < draws) continue;
            double now = (tick - draws) / 20.0;
            Spot at = Giant.seen(duel.home, size, who.at());
            for (Blow blow : move.blows()) {
                if (now >= blow.from() && before <= blow.to() && blow.hits(before, now, at.right(), at.up(), at.ahead(), GiantAttack.WIDE / size, 1.8 / size)) return true;
            }
            before = now;
        }
        return false;
    }

    /** What went wrong is kept by the title, and each part can be run alone. */
    @Test
    void everySceneHasATitleOfItsOwnAndAPart() {
        List<Scene> all = NightTest.scenes(null, false), quick = NightTest.scenes(null, true), odds = NightTest.scenes(FullNights.ODDS, false), songs = NightTest.scenes(FullNights.ODDS, true);
        for (List<Scene> each : List.of(all, odds)) assertEquals(each.size(), each.stream().map(scene -> scene.title).distinct().count());
        for (String part : NightTest.PARTS) assertFalse(NightTest.scenes(part, false).isEmpty(), part);
        assertTrue(all.stream().allMatch(scene -> NightTest.PARTS.contains(scene.part)));
        assertTrue(all.stream().noneMatch(scene -> scene.part.equals(FullNights.ODDS)), "the odds are no test, they only say how hard a night is");
        assertTrue(quick.size() < all.size() && quick.stream().noneMatch(Scene::isLong), "the whole nights are left out of a quick look");
        assertTrue(!songs.isEmpty() && songs.size() < odds.size(), "a quick look at the odds only plays the first songs");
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
            for (double size : new double[] {BloodSetting.GIANT_SIZE.field().fallback(), Duel.MADE}) {
                String about = duel.title + ", when its size is " + size;
                assertTrue(isHit(duel, kind, false, 0, size), about);
                // Without the wall it would get them, or that would not say anything about walls
                if (!duel.steps()) assertTrue(isHit(duel, kind, true, 0, size), about);
                else for (int late = 0; late <= 1; late++) assertFalse(isHit(duel, kind, true, late, size), about + ", " + late + " late");
            }
        }
    }
}
