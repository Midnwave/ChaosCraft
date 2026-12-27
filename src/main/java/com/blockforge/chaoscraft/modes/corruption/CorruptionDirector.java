package com.blockforge.chaoscraft.modes.corruption;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.dodge.DirectorSettings;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import org.bukkit.entity.Player;

/** Corruption runs in the overworld, so it leaves people inside protected claims alone. */
public final class CorruptionDirector extends DodgeDirector {
    private final CorruptionConfig config;

    public CorruptionDirector(ChaosCraftPlugin plugin, CorruptionMode mode, CorruptionConfig config,
                              AttackRegistry registry) {
        super(plugin, mode, registry, DirectorSettings.forMode(mode, DirectorSettings.Defaults.USUAL),
                mode::getCorruptionWorld);
        this.config = config;
    }

    @Override
    protected boolean canTarget(Player player) {
        if (!super.canTarget(player)) return false;
        var claims = plugin.getClaimsService();
        return !config.isRespectClaims() || claims == null || !claims.isEnabled()
                || claims.shouldModeEventSpawnAt(player.getLocation());
    }
}
