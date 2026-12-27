package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.entity.Player;

import java.util.List;

/** The handle a mode and its commands use to run and test its attacks. */
public class DodgeScheduler {
    private final DodgeDirector director;

    public DodgeScheduler(DodgeDirector director) {
        this.director = director;
    }

    public void start() {
        director.start();
    }

    public void stop() {
        director.stop();
    }

    public void tick() {
        director.tick();
    }

    public void forceSpawn(AbstractAttack attack, Player player) {
        if (attack instanceof RigAttack rig) director.force(rig, player);
    }

    public void clearActiveAttacks() {
        director.clear();
    }

    public int getActiveAttackCount() {
        return director.activeCount();
    }

    public List<AbstractAttack> getActiveAttacks() {
        return director.activeAttacks();
    }

    public boolean isActive() {
        return director.isActive();
    }

    /** The pause between one threat and the next, for the current round. */
    public void setBaseSpawnInterval(int ticks) {
        director.setGapTicks(ticks);
    }
}
