package com.blockforge.chaoscraft.modes.chain;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.dodge.DirectorSettings;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import com.blockforge.chaoscraft.api.dodge.RigAttack;
import com.blockforge.chaoscraft.modes.chain.attacks.dodge.DodgeCatalog;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Set;

/**
 * Chain mode's director: hits add shackles, key shrines appear for chained players, and the sky
 * orrery points at the next threat before it starts.
 */
public final class ChainDirector extends DodgeDirector {
    private final ChainMode chain;
    private final ChainConfig config;
    private final ShackleSystem shackles;
    private RigAttack orrery;
    private RigAttack shrine;
    private int nextShrine;

    public ChainDirector(ChaosCraftPlugin plugin, ChainMode mode, ChainConfig config, AttackRegistry registry,
                         ShackleSystem shackles) {
        super(plugin, mode, registry, new DirectorSettings(config::get), mode::getChainWorld);
        this.chain = mode;
        this.config = config;
        this.shackles = shackles;
    }

    @Override
    public void start() {
        super.start();
        orrery = null;
        shrine = null;
        nextShrine = 200;
    }

    @Override
    public Location arenaCenter() {
        return chain.getArenaCenter() != null ? chain.getArenaCenter() : super.arenaCenter();
    }


    @Override
    protected Set<String> overlays() {
        return DodgeCatalog.OVERLAYS;
    }

    @Override
    protected void extras(List<Player> players) {
        if (config.isSkyOrreryEnabled() && (orrery == null || !orrery.isActive())) {
            Location center = arenaCenter();
            if (center != null && center.getWorld() == world()) orrery = special("sky_orrery", null, center.clone());
        }
        if (!config.isKeyShrinesEnabled() || tick < nextShrine || shrine != null && shrine.isActive()) return;
        List<Player> chained = players.stream().filter(p -> shackles.count(p) > 0).toList();
        if (chained.isEmpty()) return;
        Player who = chained.get(random.nextInt(chained.size()));
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = 8 + random.nextDouble() * 4;
        Location spot = who.getLocation().add(Math.sin(angle) * distance, 0, Math.cos(angle) * distance);
        shrine = special("key_shrine", null, spot);
        if (shrine != null && coaching()) who.sendActionBar(Component.text("A key shrine appeared nearby", NamedTextColor.GOLD));
    }

    @Override
    protected void finished(RigAttack attack) {
        if (attack == shrine) nextShrine = tick + 400;
    }

    @Override
    protected int announceTicks() {
        return orrery != null && orrery.isActive() ? settings.announceTicks() : 0;
    }

    @Override
    protected void afterHit(Player player, RigAttack attack) {
        shackles.add(player, ChainDamage.shackles(attack.shacklesPerHit(), random));
    }

    @Override
    public void release(Player player) {
        shackles.release(player);
    }

    /** An attack can clip shackles on by name, or take one off with a negative amount. */
    @Override
    public void affect(Player player, String key, double value) {
        if (!key.equals("shackles")) return;
        if (value < 0) shackles.release(player);
        else if (!ChainDamage.harmless(config)) shackles.add(player, ChainDamage.shackles((int) Math.round(value), random));
    }

    @Override
    public int stacks(Player player) {
        return shackles.count(player);
    }
}
