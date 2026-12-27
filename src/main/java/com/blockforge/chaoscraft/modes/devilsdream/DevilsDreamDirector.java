package com.blockforge.chaoscraft.modes.devilsdream;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.dodge.DirectorSettings;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import org.bukkit.entity.Player;

import static com.blockforge.chaoscraft.modes.devilsdream.DreamAction.*;

/** The dream watches: what a player keeps doing brings the attacks that punish exactly that. */
public final class DevilsDreamDirector extends DodgeDirector {
    private final DreamAdaptationTracker adaptation;

    public DevilsDreamDirector(ChaosCraftPlugin plugin, DevilsDreamMode mode, AttackRegistry registry,
                               DreamAdaptationTracker adaptation) {
        super(plugin, mode, registry, DirectorSettings.forMode(mode, DirectorSettings.Defaults.USUAL),
                mode::getDreamWorld);
        this.adaptation = adaptation;
    }

    @Override
    protected double weight(DodgeSpec spec, Player target) {
        double weight = super.weight(spec, target);
        for (DodgeSpec.Move move : spec.moves()) {
            DreamAction punishes = switch (move) {
                case JUMP -> FLIGHT;
                case SNEAK -> FEAR;
                case STAND_STILL -> MOVEMENT;
                case KEEP_MOVING -> STILLNESS;
                case LOOK_AWAY, WATCH -> PARANOIA;
                case STRIKE -> AGGRESSION;
                default -> null;
            };
            if (punishes != null) weight *= adaptation.getSpawnMultiplier(target.getUniqueId(), punishes);
        }
        return weight;
    }
}
