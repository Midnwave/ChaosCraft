package com.blockforge.chaoscraft.api.test;

import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Somebody who is not there: it has a place in the world and little else, and most of what is done to it
 * does nothing. With it a mode can be tried out on a server with nobody on it. It is in adventure
 * mode, so attacks aim at it but do not hurt it.
 */
public final class StandIn implements InvocationHandler {
    private static final double EYES = 1.62, EYES_SNEAKING = 1.27;

    public final Player player;
    private final String name;
    private final UUID id = UUID.randomUUID();
    private Location at;
    private GameMode mode = GameMode.ADVENTURE;
    private Entity lookingAt;
    private PersistentDataContainer notes;
    /** What it was told in chat. */
    public final List<String> told = new ArrayList<>();
    /** The names of the sounds it was played. */
    public final List<String> heard = new ArrayList<>();
    /** The names of the sounds that were stopped for it. */
    public final List<String> stopped = new ArrayList<>();
    /** The blocks it was told are there, by their position, whatever the world has in their place. */
    public final Map<Object, BlockData> sees = new HashMap<>();
    /** What it does right now, and how far it has fallen. */
    public boolean sneaking, sprinting;
    public float fell;
    /** How it is. How much health it could have is only known when it is more than 0. */
    public double health = 20, mostHealth;
    /** What it wears, or null when it cannot wear anything. */
    public ItemStack[] armor;
    /** What it holds, or null. */
    public ItemStack held;
    /** How much it has eaten, from 0 to 20. */
    public int food = 20;
    /** What it has drunk, by what that does. It lasts until somebody takes it away. */
    private final Map<Object, PotionEffect> effects = new HashMap<>();
    /** It is dead until it is told to respawn, which only does what this says. */
    public boolean dead;
    public Runnable respawn = () -> dead = false;
    /** What it sits in, or null. */
    public Entity vehicle;
    /** Gets the particles that only this one would see, while a film is made. */
    public Consumer<Object[]> watch;
    /** Gets the names of the sounds it is played, right when that happens, and where they come from, or null when that is not a place. */
    public BiConsumer<String, Location> ears;

    public StandIn(Location at) {
        this("Nobody", at);
    }

    public StandIn(String name, Location at) {
        this.name = name;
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
            case "getEyeLocation" -> at.clone().add(0, sneaking ? EYES_SNEAKING : EYES, 0);
            case "isSneaking" -> sneaking;
            case "isSprinting" -> sprinting;
            case "getFallDistance" -> fell;
            case "getAttribute" -> mostHealth > 0 && args[0] == Attribute.MAX_HEALTH ? only(AttributeInstance.class, "getValue", mostHealth) : null;
            case "getEquipment" -> armor == null && held == null ? null : equipment();
            case "getFoodLevel" -> food;
            case "getPotionEffect" -> effects.get(args[0]);
            case "hasPotionEffect" -> effects.containsKey(args[0]);
            case "getActivePotionEffects" -> List.copyOf(effects.values());
            case "addPotionEffect" -> {
                effects.put(((PotionEffect) args[0]).getType(), (PotionEffect) args[0]);
                yield true;
            }
            case "removePotionEffect" -> {
                effects.remove(args[0]);
                yield null;
            }
            case "getWorld" -> at.getWorld();
            case "teleport" -> {
                if (args[0] instanceof Entity other) at = other.getLocation();
                else at = ((Location) args[0]).clone();
                yield true;
            }
            case "getUniqueId" -> id;
            case "getName", "toString" -> name;
            case "getGameMode" -> mode;
            case "setGameMode" -> {
                mode = (GameMode) args[0];
                if (mode != GameMode.SPECTATOR) lookingAt = null;
                yield null;
            }
            case "getSpectatorTarget" -> lookingAt;
            case "setSpectatorTarget" -> {
                if (mode != GameMode.SPECTATOR) throw new IllegalStateException(name + " is no spectator");
                lookingAt = (Entity) args[0];
                yield null;
            }
            case "getPersistentDataContainer" -> {
                // What an item can hold is the same kind of thing
                if (notes == null && Bukkit.getServer() != null) notes = new ItemStack(Material.STICK).getItemMeta().getPersistentDataContainer();
                yield notes;
            }
            case "sendMessage" -> {
                if (args.length == 1 && args[0] instanceof ComponentLike text) told.add(PlainTextComponentSerializer.plainText().serialize(text.asComponent()));
                yield null;
            }
            case "playSound" -> {
                Location from = args[0] instanceof Location place ? place : null;
                for (Object arg : args) {
                    if (!(arg instanceof String sound)) continue;
                    heard.add(sound);
                    if (ears != null) ears.accept(sound, from);
                }
                yield null;
            }
            case "stopSound" -> {
                for (Object arg : args) if (arg instanceof String sound) stopped.add(sound);
                yield null;
            }
            case "sendMultiBlockChange" -> {
                ((Map<?, ?>) args[0]).forEach((where, what) -> sees.put(where, (BlockData) what));
                yield null;
            }
            case "isDead" -> dead;
            case "getVehicle" -> vehicle;
            case "isInsideVehicle" -> vehicle != null;
            case "leaveVehicle" -> {
                boolean sat = vehicle != null;
                vehicle = null;
                yield sat;
            }
            case "spigot" -> new Player.Spigot() {
                @Override
                public void respawn() {
                    respawn.run();
                }
            };
            case "getServer" -> Bukkit.getServer();
            case "getPlayer" -> self;
            case "isOnline" -> true;
            case "getHeight" -> 1.8;
            case "getHealth" -> health;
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

    private EntityEquipment equipment() {
        return (EntityEquipment) Proxy.newProxyInstance(StandIn.class.getClassLoader(), new Class<?>[]{EntityEquipment.class}, (self, method, args) -> switch (method.getName()) {
            case "getArmorContents" -> armor == null ? new ItemStack[0] : armor.clone();
            case "getItemInMainHand" -> held == null ? ItemStack.empty() : held.clone();
            case "getItemInOffHand" -> ItemStack.empty();
            default -> nothing(method.getReturnType());
        });
    }

    /** Something that knows one answer and nothing else. */
    public static <T> T only(Class<T> type, String what, Object answer) {
        return type.cast(Proxy.newProxyInstance(StandIn.class.getClassLoader(), new Class<?>[]{type},
                (self, method, args) -> method.getName().equals(what) ? answer : nothing(method.getReturnType())));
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
