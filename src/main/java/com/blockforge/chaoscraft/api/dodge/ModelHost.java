package com.blockforge.chaoscraft.api.dodge;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A ModelEngine figure that goes where an attack script or a boss puts it. It hangs either on ModelEngine's
 * "dummy" base, with no mob behind it, or on a real entity, for bosses that players can hit.
 * ModelEngine is reached through reflection, so the plugin builds and runs without it.
 */
public final class ModelHost {
    private static final String API = "com.ticxo.modelengine.api.";
    /** From how far away a figure can be seen, in blocks, when nothing else is asked for. */
    private static final int SEEN_FROM = 96;
    /** A game client shows figures from this far away, unless it is told more. */
    private static final float CLIENT_RANGE = 64;
    /** Seconds from one animation to the next. */
    private static final double FADE = 0.15;
    /** It was already said that figures cannot be lit. */
    private static boolean dark;

    private final Object dummy;
    private final Entity base;
    private final Object modeled;
    private final Object model;
    private final Object animations;
    private final UUID uuid;
    private final Location at;
    private String animation = "";
    private int since = -1;

    private ModelHost(Object dummy, Entity base, Object modeled, Object model, Object animations, UUID uuid,
                      Location at) {
        this.dummy = dummy;
        this.base = base;
        this.modeled = modeled;
        this.model = model;
        this.animations = animations;
        this.uuid = uuid;
        this.at = at;
    }

    /** Is ModelEngine running with this blueprint loaded? Without both, the attack must not happen. */
    public static boolean canShow(String modelId) {
        if (!Bukkit.getPluginManager().isPluginEnabled("ModelEngine")) return false;
        try {
            return type("ModelEngineAPI").getMethod("getBlueprint", String.class).invoke(null, modelId) != null;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    /** The names of everything a blueprint can do, or null when there is no such blueprint. */
    public static Set<String> animations(String modelId) {
        if (!canShow(modelId)) return null;
        try {
            Object blueprint = type("ModelEngineAPI").getMethod("getBlueprint", String.class).invoke(null, modelId);
            Object animations = type("generator.blueprint.ModelBlueprint").getMethod("getAnimations").invoke(blueprint);
            Set<String> names = new HashSet<>();
            for (Object name : ((Map<?, ?>) animations).keySet()) names.add(String.valueOf(name));
            return names;
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    /** A figure with nothing behind it. */
    static ModelHost spawn(Location at, String modelId, float scale) throws ReflectiveOperationException {
        return spawn(at, modelId, scale, SEEN_FROM);
    }

    /** @param seenFrom from how far away it can be seen, in blocks. Never from chunks a player has not loaded */
    public static ModelHost spawn(Location at, String modelId, float scale, int seenFrom) throws ReflectiveOperationException {
        return spawn(at, modelId, scale, seenFrom, null);
    }

    /** A figure that only one player sees. */
    public static ModelHost spawnFor(Player player, Location at, String modelId, float scale) throws ReflectiveOperationException {
        return spawn(at, modelId, scale, SEEN_FROM, player);
    }

    private static ModelHost spawn(Location at, String modelId, float scale, int seenFrom, Player only) throws ReflectiveOperationException {
        Class<?> api = type("ModelEngineAPI");
        Class<?> baseType = type("entity.BaseEntity");
        Class<?> dummyType = type("entity.Dummy");

        Object dummy = dummyType.getConstructor().newInstance();
        dummyType.getMethod("syncLocation", Location.class).invoke(dummy, at);
        dummyType.getMethod("setRenderRadius", int.class).invoke(dummy, seenFrom);
        keepsItsBody(dummy);
        // Otherwise it turns up for everyone who comes close
        if (only != null) dummyType.getMethod("setDetectingPlayers", boolean.class).invoke(dummy, false);
        UUID uuid = (UUID) dummyType.getMethod("getUUID").invoke(dummy);

        Object model = createModel(modelId, scale);
        if (seenFrom > SEEN_FROM) type("model.ActiveModel").getMethod("setViewRange", float.class).invoke(model, seenFrom / CLIENT_RANGE);
        Object modeled = api.getMethod("createModeledEntity", baseType).invoke(null, dummy);
        ModelHost host = attach(new ModelHost(dummy, null, modeled, model,
                type("model.ActiveModel").getMethod("getAnimationHandler").invoke(model), uuid, at.clone()));
        if (only != null) dummyType.getMethod("setForceViewing", Player.class, boolean.class).invoke(dummy, only, true);
        return host;
    }

    /** ModelEngine turns a body to where its head looks as soon as that has been still for a moment. Then it would go sideways. */
    private static void keepsItsBody(Object dummy) throws ReflectiveOperationException {
        Class<?> turns = type("nms.entity.wrapper.BodyRotationController");
        Object body = turns(dummy);
        turns.getMethod("setRotationDelay", int.class).invoke(body, Integer.MAX_VALUE);
        turns.getMethod("setMaxBodyAngle", float.class).invoke(body, 180f);
    }

    private static Object turns(Object dummy) throws ReflectiveOperationException {
        return type("entity.Dummy").getMethod("getBodyRotationController").invoke(dummy);
    }

    /** Which way its body is turned for whoever sees it, in degrees. */
    public float bodyYaw() throws ReflectiveOperationException {
        return (float) type("nms.entity.wrapper.BodyRotationController").getMethod("getYBodyRot").invoke(turns(dummy));
    }

    /** A figure worn by a real entity, so it can be hit. */
    static ModelHost wear(Entity base, String modelId, float scale) throws ReflectiveOperationException {
        Object model = createModel(modelId, scale);
        Object modeled = type("ModelEngineAPI").getMethod("createModeledEntity", Entity.class).invoke(null, base);
        if (modeled == null) throw new IllegalStateException("ModelEngine would not model the entity");
        type("model.ModeledEntity").getMethod("setBaseEntityVisible", boolean.class).invoke(modeled, false);
        return attach(new ModelHost(null, base, modeled, model,
                type("model.ActiveModel").getMethod("getAnimationHandler").invoke(model), base.getUniqueId(),
                base.getLocation()));
    }

    private static Object createModel(String modelId, float scale) throws ReflectiveOperationException {
        Object model = type("ModelEngineAPI").getMethod("createActiveModel", String.class).invoke(null, modelId);
        if (model == null) throw new IllegalStateException("ModelEngine has no blueprint called " + modelId);
        Class<?> activeType = type("model.ActiveModel");
        activeType.getMethod("setScale", double.class).invoke(model, (double) scale);
        activeType.getMethod("setHitboxScale", double.class).invoke(model, (double) scale);
        return model;
    }

    private static ModelHost attach(ModelHost host) throws ReflectiveOperationException {
        try {
            type("model.ModeledEntity").getMethod("addModel", type("model.ActiveModel"), boolean.class)
                    .invoke(host.modeled, host.model, true);
        } catch (ReflectiveOperationException e) {
            host.remove();
            throw e;
        }
        return host;
    }

    /** Moves and turns the figure, and starts an animation when the script asks for a new one. */
    void follow(Location to, String name, int startedAt, float speed) throws ReflectiveOperationException {
        if (!to.equals(at)) {
            at.setX(to.getX());
            at.setY(to.getY());
            at.setZ(to.getZ());
            at.setYaw(to.getYaw());
            if (base == null) {
                type("entity.Dummy").getMethod("syncLocation", Location.class).invoke(dummy, at);
            } else {
                base.teleport(at);
                if (base instanceof LivingEntity living) living.setBodyYaw(to.getYaw());
            }
        }
        if (name.equals(animation) && startedAt == since) return;
        play(name, speed);
        animation = name;
        since = startedAt;
    }

    /**
     * Moves the figure and turns it.
     *
     * @param headYaw   where it looks, which does not have to be where it goes
     * @param headPitch how far down it looks
     */
    public void to(Location to, float headYaw, float headPitch) throws ReflectiveOperationException {
        at.setX(to.getX());
        at.setY(to.getY());
        at.setZ(to.getZ());
        at.setYaw(to.getYaw());
        Class<?> dummyType = type("entity.Dummy");
        dummyType.getMethod("syncLocation", Location.class).invoke(dummy, at);
        dummyType.getMethod("setYHeadRot", float.class).invoke(dummy, headYaw);
        dummyType.getMethod("setXHeadRot", float.class).invoke(dummy, headPitch);
    }

    /**
     * Gives the figure a light of its own instead of that of the place it is at.
     *
     * @param block as from a torch, 0 to 15
     * @param sky   as from the sky, 0 to 15
     * @return whether that worked. If not, the figure is just as dark as the place
     */
    public boolean light(int block, int sky) {
        try {
            light(type("model.ActiveModel"), model, block, sky);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return staysDark(e);
        }
    }

    /** The same for one part of it, after the whole of it. @return whether it has such a part and that worked */
    public boolean light(String part, int block, int sky) {
        try {
            Object bone = ((Optional<?>) type("model.ActiveModel").getMethod("getBone", String.class).invoke(model, part)).orElse(null);
            if (bone == null) return false;
            light(type("model.bone.ModelBone"), bone, block, sky);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return staysDark(e);
        }
    }

    private static void light(Class<?> type, Object what, int block, int sky) throws ReflectiveOperationException {
        type.getMethod("setBlockLight", int.class).invoke(what, block);
        type.getMethod("setSkyLight", int.class).invoke(what, sky);
    }

    private static boolean staysDark(Throwable e) {
        if (!dark) Bukkit.getLogger().warning("[ChaosCraft] Models cannot have a light of their own: " + (e instanceof InvocationTargetException ? e.getCause() : e));
        dark = true;
        return false;
    }

    /** Makes the animation that plays right now faster or slower. */
    public void speed(double speed) throws ReflectiveOperationException {
        Object playing = type("animation.handler.AnimationHandler").getMethod("getAnimation", String.class).invoke(animations, animation);
        if (playing != null) type("animation.property.IAnimationProperty").getMethod("setSpeed", double.class).invoke(playing, speed);
    }

    /** Starts an animation, ending the one before it. */
    void play(String name, float speed) throws ReflectiveOperationException {
        play(name, FADE, speed);
    }

    /** @param fade seconds it takes from the last animation to this one */
    public void play(String name, double fade, double speed) throws ReflectiveOperationException {
        Class<?> handler = type("animation.handler.AnimationHandler");
        if (!animation.isEmpty() && !name.equals(animation)) {
            handler.getMethod("stopAnimation", String.class).invoke(animations, animation);
        }
        Method method = handler.getMethod("playAnimation", String.class, double.class, double.class, double.class,
                boolean.class);
        method.invoke(animations, name, fade, fade, speed, true);
        animation = name;
    }

    public void remove() {
        try {
            type("model.ModeledEntity").getMethod("destroy").invoke(modeled);
            type("ModelEngineAPI").getMethod("removeModeledEntity", UUID.class).invoke(null, uuid);
            if (dummy != null) type("entity.Dummy").getMethod("setRemoved", boolean.class).invoke(dummy, true);
        } catch (ReflectiveOperationException | LinkageError e) {
            Throwable cause = e instanceof InvocationTargetException ? e.getCause() : e;
            Bukkit.getLogger().warning("[ChaosCraft] Could not remove a model: " + cause);
        }
    }

    private static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName(API + name);
    }
}
