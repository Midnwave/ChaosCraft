package com.blockforge.chaoscraft.api.rig;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Only the walls that come at you keep players in; nothing else does unless someone switches it on. */
class NoFenceTest {

    @Test
    void onlyTheMovingWallAttacksFenceAnyoneIn() {
        Set<String> fenced = new TreeSet<>();
        Catalogs.all().forEach((mode, specs) -> specs.forEach(spec -> {
            if (spec.defaults().getOrDefault("chain-edge", 0.0) >= 0.5) fenced.add(spec.id());
        }));
        assertEquals(new TreeSet<>(Set.of("lying_doors", "toll_gate", "z_fight", "open_port", "endless_hallway",
                "geyser_wall", "hells_loom", "toll_arches", "sakura_gale", "fizz_lift", "falling_schoolhouse",
                "rolling_shelves")), fenced);
    }

    @Test
    void anAttackMayCountItsWallsWithoutFencingAnyone() {
        DodgeSpec spec = DodgeSpec.of("test", "Test", DodgeSpec.Kind.BLOCK, 1, Set.of(DodgeSpec.Move.JUMP),
                false, "Jump.", 20, 4, 10, () -> null, DodgeSpec.option("walls", 4, 2, 6, "Walls"));
        assertEquals(4.0, spec.defaults().get("walls"));
        assertEquals(0.0, spec.defaults().get("chain-edge"));
    }
}
