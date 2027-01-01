package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * What gives away even whoever sneaks: what they step on, wear and hold, the wind, the blood of a heart on their hands, water,
 * their knees and their stomach. They can see or hear each of it themselves, and there is something they can do about all of it.
 */
final class Bodies {
    /** One speck of the wind for each player after so many ticks. */
    private static final int WIND_SHOWS = 9;
    /** They hear the ground under them and their armor again after so many ticks, and a drop falls from them. */
    private static final int STEPS = 10, CLINKS = 15, DROPS = 10;
    private static final float STEP_LOUD = 0.5f, STEP_LOW = 0.8f;
    /** The same tip does not come again for so many ticks. */
    private static final int TIPS = 25 * 20;
    /** A stomach growls so much sooner or later than usual. */
    private static final double VARIES = 0.25;
    /** Whoever digs hits the block again and again, and once in so many ticks it can hear that. After so many nobody still does. */
    private static final int DIGS = 20, DIGS_MOST = 60 * 20;
    /** So deep under water nobody sees where bubbles come from, in blocks, and how much of the place where they burst has to be in sight. */
    private static final int DEEP = 16;
    private static final double SEEN = 0.3;
    /** Where the blood drips from their hands: so far to the side of their middle and so high above their feet, in blocks. */
    private static final double HAND_ASIDE = 0.35, HAND_HIGH = 0.75;

    /** Does something give light when somebody holds it? */
    private static final Map<Material, Boolean> LIGHTS = new EnumMap<>(Material.class);

    private final Stealth stealth;
    private final BloodNightMode mode;
    private final BloodConfig config;
    private final Senses senses;
    private final Giant giant;
    private final Random random;
    private final Wind wind;

    Bodies(Stealth stealth) {
        this.stealth = stealth;
        this.mode = stealth.mode();
        this.config = stealth.config();
        this.senses = stealth.senses();
        this.giant = stealth.giant();
        this.random = stealth.random();
        this.wind = new Wind(random);
    }

    Wind wind() {
        return wind;
    }

    private double number(BloodSetting setting) {
        return config.number(setting);
    }

    private boolean every(int ticks) {
        return stealth.age() % ticks < Senses.EVERY;
    }

    /** Once every few ticks, right after it has looked and listened. */
    void tick(Collection<Hider> all) {
        boolean turns = senses.range(Sense.WIND) > 0 && wind.tick(stealth.age(), config.ticks(BloodSetting.WIND_TURNS));
        for (Hider hider : all) {
            if (turns && !hider.roofed) play(hider, Text.WIND);
            if (hider.safe) continue;
            steps(hider);
            armor(hider);
            smells(hider);
            hands(hider);
            water(hider);
            knees(hider, all);
            stomach(hider, all);
            digs(hider, all);
            shows(hider);
        }
    }

    /** Every tick: the wind can be seen. */
    void drift(Collection<Hider> all) {
        if (mode.isFast() || senses.range(Sense.WIND) <= 0) return;
        int turn = stealth.age();
        for (Hider hider : all) if (++turn % WIND_SHOWS == 0 && !hider.roofed && !hider.dives) wind.show(hider.player);
    }

    private void play(Hider hider, Text sound) {
        for (Noise noise : Noise.of(config.text(sound))) noise.play(hider.player, hider.at, 0);
    }

    /** What they can do about it, but not all the time. */
    private void tip(Hider hider, Sense why, String text) {
        Integer last = hider.told.get(why);
        if (last != null && stealth.age() - last < TIPS) return;
        hider.told.put(why, stealth.age());
        mode.tip(hider.player, text);
    }

    // ---- What they step on and wear ----

    private void steps(Hider hider) {
        if (!hider.goes || !hider.sneaks || hider.ground != Ground.LOUD || senses.range(Sense.GROUND) <= 0) return;
        // The game makes no sound for whoever sneaks
        if (every(STEPS)) hider.player.playSound(hider.at, hider.floor.getSoundType().getStepSound().location().toString(), SoundCategory.MASTER, STEP_LOUD, STEP_LOW);
        if (senses.listen(hider, Sense.GROUND, senses.range(Sense.GROUND), 1 / number(BloodSetting.NOTICES_WALKING), 1))
            tip(hider, Sense.GROUND, "The ground is loud here, also when you sneak. Go around it, or stand still.");
    }

    private void armor(Hider hider) {
        double range = senses.range(Sense.ARMOR);
        if (!hider.goes || range <= 0) return;
        int metal = Senses.wears(hider, Senses::isMetal);
        if (metal == 0) return;
        if (every(CLINKS)) play(hider, Text.ARMOR);
        if (senses.listen(hider, Sense.ARMOR, range * metal / 4, 1 / number(BloodSetting.NOTICES_WALKING), 1))
            tip(hider, Sense.ARMOR, "Your armor clinks when you move, and it hears that. Leather is quiet.");
    }

    // ---- What it smells ----

    private void smells(Hider hider) {
        if (hider.roofed || hider.dives || !senses.isAwake() || !wind.carries(hider.at, giant.at(), number(BloodSetting.WIND_ANGLE))) return;
        if (senses.smell(hider, Sense.WIND, senses.range(Sense.WIND), number(BloodSetting.WIND_SURER), number(BloodSetting.WIND_MOST)))
            tip(hider, Sense.WIND, "The wind blows from you to it, and it smells you. Get out of the wind, or under a roof.");
    }

    /** Somebody has squeezed a heart. */
    void stain(Hider hider) {
        if (senses.range(Sense.HANDS) > 0) hider.bloodyUntil = stealth.age() + config.ticks(BloodSetting.HANDS_SECONDS);
    }

    private void hands(Hider hider) {
        if (!hider.isBloody(stealth.age())) return;
        if (hider.wades || hider.player.isInRain()) {
            hider.bloodyUntil = 0;
            mode.tip(hider.player, "The blood is off your hands.");
            return;
        }
        if (every(DROPS) && !mode.isFast()) {
            double yaw = Math.toRadians(hider.at.getYaw()), side = random.nextBoolean() ? HAND_ASIDE : -HAND_ASIDE;
            mode.world().spawnParticle(Particle.FALLING_DUST, hider.player.getLocation().add(-Math.cos(yaw) * side, HAND_HIGH, -Math.sin(yaw) * side), 1, 0.05, 0, 0.05, 0, Material.REDSTONE_BLOCK.createBlockData());
        }
        if (senses.smell(hider, Sense.HANDS, senses.range(Sense.HANDS), number(BloodSetting.BLOOD_SURER), number(BloodSetting.BLOOD_MOST)))
            tip(hider, Sense.HANDS, "It smells the blood on your hands. Wash it off, or stay far away from it.");
    }

    // ---- Water ----

    private void water(Hider hider) {
        int age = stealth.age();
        if (hider.dives) bubbles(hider);
        if (hider.wades) {
            hider.dripsUntil = age + config.ticks(BloodSetting.DRIPS_SECONDS);
            return;
        }
        if (age >= hider.dripsUntil || senses.range(Sense.DRIPS) <= 0) return;
        if (every(DROPS)) {
            play(hider, Text.DRIPS);
            if (!mode.isFast()) mode.world().spawnParticle(Particle.FALLING_WATER, hider.player.getLocation().add(0, 1, 0), 3, 0.25, 0.4, 0.25, 0);
        }
        if (senses.listen(hider, Sense.DRIPS, senses.range(Sense.DRIPS), number(BloodSetting.DRIPS_SURER), number(BloodSetting.DRIPS_TELLS)))
            tip(hider, Sense.DRIPS, "You drip, and it hears that. It is over in a moment.");
    }

    /** Where they burst it can see them. */
    private void bubbles(Hider hider) {
        double range = senses.range(Sense.BUBBLES);
        if (range <= 0) return;
        Terrain land = stealth.land();
        Location head = hider.head();
        int x = head.getBlockX(), z = head.getBlockZ(), y = head.getBlockY(), top = y;
        while (top < y + DEEP && Hider.isWater(land.state(x, top, z))) top++;
        BlockState over = land.state(x, top, z);
        if (over == null || !over.isAir()) return;
        Location out = new Location(head.getWorld(), head.getX(), top + 0.2, head.getZ());
        if (every(DROPS) && !mode.isFast()) mode.world().spawnParticle(Particle.BUBBLE_POP, out, 4, 0.2, 0.05, 0.2, 0.01);
        double near = senses.glances(out, range);
        if (near <= 0 || senses.through(giant.eyes(), out.getX(), out.getY(), out.getZ()) < SEEN) return;
        senses.glint(hider, Sense.BUBBLES, near, number(BloodSetting.BUBBLES_SURER), number(BloodSetting.BUBBLES_MOST));
        tip(hider, Sense.BUBBLES, "It sees the bubbles above you. Get out of the water.");
    }

    // ---- Knees and stomachs ----

    private void knees(Hider hider, Collection<Hider> all) {
        Knees.Sound sound = hider.knees.tick(hider.goes && hider.sneaks, Senses.EVERY, config.ticks(BloodSetting.KNEES_AFTER), config.ticks(BloodSetting.KNEES_AGAIN), config.ticks(BloodSetting.KNEES_REST));
        if (sound == Knees.Sound.NONE || senses.range(Sense.KNEES) <= 0) return;
        play(hider, sound == Knees.Sound.SOON ? Text.KNEES_SOON : Text.KNEES);
        tip(hider, Sense.KNEES, "Your knees crack when you sneak for too long. Stand still for a moment.");
        if (sound == Knees.Sound.CRACK) senses.hear(hider, all, Sense.KNEES, number(BloodSetting.HEARS_KNEES), number(BloodSetting.KNEES_TELLS));
    }

    private void stomach(Hider hider, Collection<Hider> all) {
        int age = stealth.age();
        if (senses.range(Sense.STOMACH) <= 0 || hider.player.getFoodLevel() > config.whole(BloodSetting.STOMACH_FOOD)) {
            hider.growlsAt = -1;
            return;
        }
        double every = config.ticks(BloodSetting.STOMACH_EVERY);
        if (hider.growlsAt >= 0 && age < hider.growlsAt) return;
        boolean first = hider.growlsAt < 0;
        hider.growlsAt = age + (int) (every * (first ? random.nextDouble() : 1 - VARIES + 2 * VARIES * random.nextDouble()));
        if (first) return;
        play(hider, Text.STOMACH);
        tip(hider, Sense.STOMACH, "Your stomach growls, and it can hear that. Eat something while it is far away.");
        senses.hear(hider, all, Sense.STOMACH, number(BloodSetting.HEARS_STOMACH), number(BloodSetting.STOMACH_TELLS));
    }

    // ---- What they do with their hands ----

    private void digs(Hider hider, Collection<Hider> all) {
        if (hider.digsSince < 0) return;
        int dug = stealth.age() - hider.digsSince;
        if (dug > DIGS_MOST) hider.digsSince = -1;
        if (dug < DIGS || dug % DIGS >= Senses.EVERY) return;
        if (senses.hear(hider, all, Sense.MINING, number(BloodSetting.HEARS_MINING) * (hider.sneaks ? number(BloodSetting.QUIETER) : 1), number(BloodSetting.MINING_TELLS)))
            tip(hider, Sense.MINING, "It hears you dig.");
    }

    /** What they hold and what is around them, wherever it has a line to them. */
    private void shows(Hider hider) {
        if (hider.hidden || !senses.isAwake()) return;
        Location head = hider.head();
        double held = senses.glances(head, senses.range(Sense.HELD)), swirls = senses.glances(head, senses.range(Sense.SWIRLS));
        boolean holds = held > 0 && isBright(hider.player), drank = swirls > 0 && hider.player.getActivePotionEffects().stream().anyMatch(PotionEffect::hasParticles);
        if (!holds && !drank || !senses.shows(hider)) return;
        if (holds) {
            senses.glint(hider, Sense.HELD, held, number(BloodSetting.HELD_SURER), number(BloodSetting.HELD_MOST));
            tip(hider, Sense.HELD, "It sees what you hold. Put it away.");
            if (every(DROPS) && !mode.isFast()) hider.player.spawnParticle(Particle.WAX_OFF, hider.player.getLocation().add(0, HAND_HIGH, 0), 2, 0.3, 0.2, 0.3, 0);
        }
        if (drank) {
            senses.glint(hider, Sense.SWIRLS, swirls, number(BloodSetting.SWIRLS_SURER), number(BloodSetting.SWIRLS_MOST));
            tip(hider, Sense.SWIRLS, "It sees the swirls of your potion. Milk takes them away.");
        }
    }

    private boolean isBright(Player player) {
        EntityEquipment has = player.getEquipment();
        return has != null && (isBright(has.getItemInMainHand()) || isBright(has.getItemInOffHand()));
    }

    /** Does it give light? Whether it is enough that it shines is up to staff. */
    private boolean isBright(ItemStack held) {
        return held != null && !held.isEmpty() && (config.on(BloodSetting.HELD_SHINY) && Senses.isShiny(held) || LIGHTS.computeIfAbsent(held.getType(), Bodies::givesLight));
    }

    private static boolean givesLight(Material what) {
        return what == Material.LAVA_BUCKET || what.isBlock() && what.createBlockData().getLightEmission() > 0;
    }
}
