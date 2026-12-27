package com.blockforge.chaoscraft.api.dodge;

import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * A ModelEngine figure that goes where an attack script puts it. It hangs on ModelEngine's "dummy"
 * base, so there is no hidden mob behind it for other plugins to push, target or clean away.
 * ModelEngine is reached through reflection, so the plugin builds and runs without it.
 */
final class ModelHost {
    private static final String API = "com.ticxo.modelengine.api.";

    private final Object dummy;
    private final Object modeled;
    private final Object model;
    private final Object animations;
    private final UUID uuid;
    private final Location at;
    private String animation = "";
    private int since = -1;

    private ModelHost(Object dummy, Object modeled, Object model, Object animations, UUID uuid, Location at) {
        this.dummy = dummy;
        this.modeled = modeled;
        this.model = model;
        this.animations = animations;
        this.uuid = uuid;
        this.at = at;
    }

    /** Is ModelEngine running with this blueprint loaded? Without both, the attack must not happen. */
    static boolean canShow(String modelId) {
        if (!Bukkit.getPluginManager().isPluginEnabled("ModelEngine")) return false;
        try {
            return type("ModelEngineAPI").getMethod("getBlueprint", String.class).invoke(null, modelId) != null;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    static ModelHost spawn(Location at, String modelId, float scale) throws ReflectiveOperationException {
        Class<?> api = type("ModelEngineAPI");
        Class<?> baseType = type("entity.BaseEntity");
        Class<?> dummyType = type("entity.Dummy");
        Class<?> modeledType = type("model.ModeledEntity");
        Class<?> activeType = type("model.ActiveModel");

        Object dummy = dummyType.getConstructor().newInstance();
        dummyType.getMethod("syncLocation", Location.class).invoke(dummy, at);
        dummyType.getMethod("setRenderRadius", int.class).invoke(dummy, 96);
        UUID uuid = (UUID) dummyType.getMethod("getUUID").invoke(dummy);

        Object model = api.getMethod("createActiveModel", String.class).invoke(null, modelId);
        if (model == null) throw new IllegalStateException("ModelEngine has no blueprint called " + modelId);
        activeType.getMethod("setScale", double.class).invoke(model, (double) scale);
        activeType.getMethod("setHitboxScale", double.class).invoke(model, (double) scale);

        Object modeled = api.getMethod("createModeledEntity", baseType).invoke(null, dummy);
        ModelHost host = new ModelHost(dummy, modeled, model,
                activeType.getMethod("getAnimationHandler").invoke(model), uuid, at.clone());
        try {
            modeledType.getMethod("addModel", activeType, boolean.class).invoke(modeled, model, true);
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
            type("entity.Dummy").getMethod("syncLocation", Location.class).invoke(dummy, at);
        }
        if (name.equals(animation) && startedAt == since) return;
        Class<?> handler = type("animation.handler.AnimationHandler");
        if (!animation.isEmpty() && !name.equals(animation)) {
            handler.getMethod("stopAnimation", String.class).invoke(animations, animation);
        }
        handler.getMethod("playAnimation", String.class, double.class, double.class, double.class, boolean.class)
                .invoke(animations, name, 0.15, 0.15, (double) speed, true);
        animation = name;
        since = startedAt;
    }

    void remove() {
        try {
            type("model.ModeledEntity").getMethod("destroy").invoke(modeled);
            type("ModelEngineAPI").getMethod("removeModeledEntity", UUID.class).invoke(null, uuid);
            type("entity.Dummy").getMethod("setRemoved", boolean.class).invoke(dummy, true);
        } catch (ReflectiveOperationException | LinkageError e) {
            Throwable cause = e instanceof InvocationTargetException ? e.getCause() : e;
            Bukkit.getLogger().warning("[ChaosCraft] Could not remove a model: " + cause);
        }
    }

    private static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName(API + name);
    }
}
