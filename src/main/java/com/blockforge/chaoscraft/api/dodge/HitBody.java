package com.blockforge.chaoscraft.api.dodge;

import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ObjDoubleConsumer;

/**
 * An unseen mob that takes the hits for something that is only a model. It never loses any health itself:
 * {@link BossListener} hands every hit on, and what it does is up to whoever the body belongs to.
 */
public final class HitBody {
    /** Scoreboard tag on all of them. */
    public static final String TAG = "chaoscraft_boss";
    /** How high a zombie is, and how much bigger the game lets it get. */
    private static final double ZOMBIE = 1.95, LEAST = 0.5, MOST = 8;

    private static final Map<UUID, HitBody> ALL = new HashMap<>();

    private final Zombie body;
    private final ObjDoubleConsumer<Player> onHit;

    /**
     * @param height how high it is, in blocks. It is about a third as wide as that
     * @param tags   more scoreboard tags for it
     * @param onHit  told who hit it and how hard
     */
    public HitBody(Location at, double height, Collection<String> tags, ObjDoubleConsumer<Player> onHit) {
        this.onHit = onHit;
        this.body = at.getWorld().spawn(at, Zombie.class, zombie -> {
            zombie.setInvisible(true);
            zombie.setSilent(true);
            zombie.setGravity(false);
            zombie.setAI(false);
            zombie.setPersistent(false);
            zombie.setRemoveWhenFarAway(false);
            zombie.setShouldBurnInDay(false);
            zombie.setAdult();
            zombie.setCollidable(false);
            zombie.setCanPickupItems(false);
            zombie.getEquipment().clear();
            AttributeInstance max = zombie.getAttribute(Attribute.MAX_HEALTH);
            if (max != null) max.setBaseValue(1000);
            zombie.setHealth(max != null ? max.getValue() : 20);
            zombie.addScoreboardTag(TAG);
            tags.forEach(zombie::addScoreboardTag);
        });
        height(height);
        ALL.put(body.getUniqueId(), this);
    }

    static HitBody of(UUID entity) {
        return ALL.get(entity);
    }

    void hit(Player by, double amount) {
        onHit.accept(by, amount);
    }

    public Zombie mob() {
        return body;
    }

    public void height(double height) {
        AttributeInstance size = body.getAttribute(Attribute.SCALE);
        double wanted = Math.clamp(height / ZOMBIE, LEAST, MOST);
        if (size != null && size.getBaseValue() != wanted) size.setBaseValue(wanted);
    }

    public void to(Location at) {
        body.teleport(at);
    }

    /** Is it still there? Something else may have taken it away. */
    public boolean isThere() {
        return body.isValid();
    }

    public void remove() {
        ALL.remove(body.getUniqueId());
        if (body.isValid()) body.remove();
    }
}