package com.blockforge.chaoscraft.services.mobspawn.custom;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/** Turns a {@link CustomMob} into an entity in the world. */
public final class CustomMobSpawner {

    private final ChaosCraftPlugin plugin;

    public CustomMobSpawner(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    /** Returns null if the world would not take it. */
    public LivingEntity spawn(CustomMob mob, Location location) {
        Entity entity;
        try {
            // No random babies, riders or gear: the panel decides what it looks like
            entity = location.getWorld().spawnEntity(location, mob.creature(), false);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("[Mobs] Could not spawn '" + mob.id() + "': " + e.getMessage());
            return null;
        }
        if (!(entity instanceof LivingEntity living)) {
            entity.remove();
            return null;
        }
        steady(living);
        living.customName(LegacyComponentSerializer.legacyAmpersand().deserialize(mob.name()));
        living.setCustomNameVisible(true);
        living.setGlowing(mob.glowing());
        living.addScoreboardTag("chaoscraft_mob");
        living.addScoreboardTag("chaoscraft_mob_" + mob.id());
        if (mob.chain().enabled()) {
            living.addScoreboardTag("chaoscraft_chain");
            living.addScoreboardTag("chain:wielder");
        }

        gear(living, mob);
        set(living, Attribute.MAX_HEALTH, mob.health());
        AttributeInstance health = living.getAttribute(Attribute.MAX_HEALTH);
        living.setHealth(health == null ? mob.health() : Math.min(mob.health(), health.getValue()));
        set(living, Attribute.ATTACK_DAMAGE, mob.damage());
        scale(living, Attribute.MOVEMENT_SPEED, mob.speed());
        scale(living, Attribute.FLYING_SPEED, mob.speed());
        set(living, Attribute.KNOCKBACK_RESISTANCE, mob.knockbackResistance());
        AttributeInstance follow = living.getAttribute(Attribute.FOLLOW_RANGE);
        if (follow != null && follow.getBaseValue() < 32) follow.setBaseValue(32);

        // A model brings its own size and hitbox
        if (mob.model().isEmpty() || !wear(living, mob)) set(living, Attribute.SCALE, mob.size());
        return living;
    }

    /** Stops the creature doing anything that would get it removed or changed into something else. */
    private static void steady(LivingEntity living) {
        living.setPersistent(false);
        if (living instanceof Mob mob) {
            mob.setRemoveWhenFarAway(false);
            mob.setCanPickupItems(false);
        }
        if (living instanceof Ageable ageable) ageable.setAdult();
        if (living instanceof Zombie zombie) zombie.setShouldBurnInDay(false);
        if (living instanceof AbstractSkeleton skeleton) skeleton.setShouldBurnInDay(false);
        if (living instanceof Phantom phantom) phantom.setShouldBurnInDay(false);
        if (living instanceof PiglinAbstract piglin) piglin.setImmuneToZombification(true);
        if (living instanceof Hoglin hoglin) hoglin.setImmuneToZombification(true);
        if (living instanceof Slime slime) slime.setSize(3);
        if (living instanceof Wolf wolf) wolf.setAngry(true);
    }

    private static void gear(LivingEntity living, CustomMob mob) {
        EntityEquipment equipment = living.getEquipment();
        if (equipment == null) return;
        for (EquipmentSlot slot : CustomMob.SLOTS.values()) {
            var material = mob.equipment().get(slot);
            equipment.setItem(slot, material == null ? null : new ItemStack(material), true);
            if (living instanceof Mob) equipment.setDropChance(slot, 0f);
        }
    }

    private static void set(LivingEntity living, Attribute attribute, double value) {
        AttributeInstance instance = living.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    private static void scale(LivingEntity living, Attribute attribute, double times) {
        AttributeInstance instance = living.getAttribute(attribute);
        if (instance != null && times != 1) instance.setBaseValue(instance.getBaseValue() * times);
    }

    /** Puts a ModelEngine model on the mob. ModelEngine is reached by reflection, so it is optional. */
    private boolean wear(LivingEntity living, CustomMob mob) {
        if (!Bukkit.getPluginManager().isPluginEnabled("ModelEngine")) return false;
        try {
            Class<?> api = Class.forName("com.ticxo.modelengine.api.ModelEngineAPI");
            Class<?> activeType = Class.forName("com.ticxo.modelengine.api.model.ActiveModel");
            Class<?> modeledType = Class.forName("com.ticxo.modelengine.api.model.ModeledEntity");
            if (api.getMethod("getBlueprint", String.class).invoke(null, mob.model()) == null) {
                plugin.getLogger().warning("[Mobs] ModelEngine has no model called " + mob.model());
                return false;
            }
            Object model = api.getMethod("createActiveModel", String.class).invoke(null, mob.model());
            activeType.getMethod("setScale", double.class).invoke(model, mob.size());
            activeType.getMethod("setHitboxScale", double.class).invoke(model, mob.size());
            Object modeled = api.getMethod("createModeledEntity", Entity.class).invoke(null, living);
            modeledType.getMethod("addModel", activeType, boolean.class).invoke(modeled, model, true);
            modeledType.getMethod("setBaseEntityVisible", boolean.class).invoke(modeled, false);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            plugin.getLogger().warning("[Mobs] Could not put the model " + mob.model() + " on " + mob.id()
                    + ": " + e);
            return false;
        }
    }
}
