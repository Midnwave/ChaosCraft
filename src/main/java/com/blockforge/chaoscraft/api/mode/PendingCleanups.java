package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;

/**
 * Restores that run over many ticks (corrupted terrain, lava) register here.
 * If the server stops before they finish, they are completed on the spot.
 */
public class PendingCleanups {

    private final Set<Runnable> pending = new LinkedHashSet<>();

    public void add(Runnable finishNow) {
        pending.add(finishNow);
    }

    public void remove(Runnable finishNow) {
        pending.remove(finishNow);
    }

    public void finishAll() {
        List<Runnable> copy = new ArrayList<>(pending);
        pending.clear();
        for (Runnable finishNow : copy) {
            try {
                finishNow.run();
            } catch (Throwable t) {
                ChaosCraftPlugin.getInstance().getLogger().log(Level.SEVERE, "Pending cleanup failed", t);
            }
        }
    }
}
