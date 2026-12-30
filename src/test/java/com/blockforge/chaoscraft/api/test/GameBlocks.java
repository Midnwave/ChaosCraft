package com.blockforge.chaoscraft.api.test;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/** The blocks of the game, for tests without a server. */
public final class GameBlocks {
    private GameBlocks() {}

    /** Has to be called before anything asks for a block. It only takes long the first time. */
    public static void load() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }
}
