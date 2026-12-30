package com.blockforge.chaoscraft.api.test;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Somebody who is not there: it has a place in the world and nothing else, and whatever is done to it
 * does nothing. With it a mode can be tried out on a server with nobody on it. It is in adventure
 * mode, so attacks aim at it but do not hurt it.
 */
public final class StandIn implements InvocationHandler {
    private static final double EYES = 1.62;

    public final Player player;
    private final UUID id = UUID.randomUUID();
    private Location at;
    /** Gets the particles that only this one would see, while a film is made. */
    public Consumer<Object[]> watch;

    public StandIn(Location at) {
        this.at = at.clone();
        this.player = (Player) Proxy.newProxyInstance(StandIn.class.getClassLoader(), new Class<?>[]{Player.class}, this);
    }

    public void at(Location at) {
        this.at = at.clone();
    }

    public Location at() {
        return at.clone();
    }

    @Override
    public Object invoke(Object self, Method method, Object[] args) {
        return switch (method.getName()) {
            case "getLocation" -> at.clone();
            case "getEyeLocation" -> at.clone().add(0, EYES, 0);
            case "getWorld" -> at.getWorld();
            case "getUniqueId" -> id;
            case "getName", "toString" -> "Nobody";
            case "getGameMode" -> GameMode.ADVENTURE;
            case "isOnline" -> true;
            case "getHeight" -> 1.8;
            case "getHealth" -> 20.0;
            case "getSendViewDistance" -> 6;
            case "getVelocity" -> new Vector();
            case "spawnParticle" -> {
                if (watch != null) watch.accept(args);
                yield null;
            }
            case "equals" -> self == args[0];
            case "hashCode" -> id.hashCode();
            default -> nothing(method.getReturnType());
        };
    }

    private static Object nothing(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == char.class) return '\0';
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        return type == float.class ? (Object) 0f : (Object) 0.0;
    }
}
