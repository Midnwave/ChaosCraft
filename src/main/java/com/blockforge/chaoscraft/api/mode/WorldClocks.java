package com.blockforge.chaoscraft.api.mode;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClock;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;

/** Finds the clocks our biome datapack adds. */
final class WorldClocks {
    private WorldClocks() {}

    static ServerLevel level(World world) {
        return ((CraftWorld) world).getHandle();
    }

    /** The clock with this name, or null if the server does not have the datapack that adds it. */
    static Holder<WorldClock> find(ServerLevel level, String name) {
        return level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK)
                .get(ResourceKey.create(Registries.WORLD_CLOCK, Identifier.fromNamespaceAndPath("chaoscraft", name)))
                .orElse(null);
    }
}