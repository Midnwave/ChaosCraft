package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

/** Where someone burns, a figure of ash stays behind. It falls apart when somebody touches it. */
final class AshStatues {
    private static final String TAG = "chaoscraft_ash";
    private static final Key SKIN = Key.key("chaoscraft", "entity/daybreak/ash");
    private static final int MOST = 60;
    private static final int LOOK_EVERY = 4;
    /** Whoever stood next to them has this long to step back. */
    private static final int FRESH = 40;
    private static final double TOUCH = 1.0;

    private static final class Statue {
        private final Mannequin figure;
        private final int since;

        private Statue(Mannequin figure, int since) {
            this.figure = figure;
            this.since = since;
        }
    }

    private final ChaosCraftPlugin plugin;
    private final List<Statue> statues = new ArrayList<>();
    private int age;

    AshStatues(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    /** Leaves one where someone is standing now. */
    void leave(Player player) {
        Location at = player.getLocation();
        if (at.getY() < at.getWorld().getMinHeight()) return;
        if (statues.size() >= MOST) crumble(statues.removeFirst());
        Location straight = new Location(at.getWorld(), at.getX(), at.getY(), at.getZ(), at.getYaw(), 0);
        Mannequin figure = at.getWorld().spawn(straight, Mannequin.class, body -> {
            body.setProfile(ResolvableProfile.resolvableProfile().skinPatch(skin -> skin.body(SKIN)).build());
            body.setDescription(null);
            body.customName(Component.text(player.getName(), TextColor.color(0x9A938C)));
            body.setCustomNameVisible(true);
            // Some stand upright to the end, some cower
            body.setPose(player.isSneaking() || Math.random() < 0.4 ? Pose.SNEAKING : Pose.STANDING);
            body.setImmovable(true);
            body.setInvulnerable(true);
            body.setSilent(true);
            body.setPersistent(false);
            body.setVisibleByDefault(false);
            body.addScoreboardTag(TAG);
        });
        statues.add(new Statue(figure, age));
        dust(figure.getLocation(), 50);
        at.getWorld().playSound(at, Sound.BLOCK_SAND_PLACE, SoundCategory.PLAYERS, 1.2f, 0.5f);
    }

    /** Shows them to whoever has the ash in their resource pack, and lets those that are touched fall apart. */
    void tick(Collection<Player> players) {
        if (age++ % LOOK_EVERY != 0) return;
        for (Iterator<Statue> all = statues.iterator(); all.hasNext(); ) {
            Statue statue = all.next();
            if (!statue.figure.isValid()) {
                all.remove();
                continue;
            }
            Location at = statue.figure.getLocation();
            boolean touched = false;
            for (Player player : players) {
                double far = player.getLocation().distanceSquared(at);
                if (far > 96 * 96) continue;
                if (!player.canSee(statue.figure) && plugin.getPackService().loaded(player, SunPack.NAME)) {
                    player.showEntity(plugin, statue.figure);
                }
                touched |= !player.isDead() && far < TOUCH * TOUCH && age - statue.since > FRESH;
            }
            if (!touched) continue;
            all.remove();
            crumble(statue);
        }
    }

    /** @return whether somebody hit one of them */
    boolean hit(Entity entity) {
        for (Statue statue : statues) {
            if (!statue.figure.equals(entity)) continue;
            statues.remove(statue);
            crumble(statue);
            return true;
        }
        return false;
    }

    private static void crumble(Statue statue) {
        Location at = statue.figure.getLocation();
        statue.figure.remove();
        dust(at, 90);
        at.getWorld().playSound(at, Sound.BLOCK_SUSPICIOUS_SAND_BREAK, SoundCategory.PLAYERS, 1.2f, 0.7f);
        at.getWorld().playSound(at, Sound.BLOCK_SAND_BREAK, SoundCategory.PLAYERS, 1f, 0.5f);
    }

    private static void dust(Location at, int much) {
        Location middle = at.clone().add(0, 0.9, 0);
        at.getWorld().spawnParticle(Particle.BLOCK, middle, much, 0.25, 0.5, 0.25, 0,
                Material.GRAY_CONCRETE_POWDER.createBlockData());
        at.getWorld().spawnParticle(Particle.WHITE_ASH, middle, much, 0.4, 0.6, 0.4, 0);
        at.getWorld().spawnParticle(Particle.LARGE_SMOKE, middle, much / 12, 0.2, 0.5, 0.2, 0.01);
    }

    int count() {
        return statues.size();
    }

    void end() {
        for (Statue statue : statues) statue.figure.remove();
        statues.clear();
    }
}
