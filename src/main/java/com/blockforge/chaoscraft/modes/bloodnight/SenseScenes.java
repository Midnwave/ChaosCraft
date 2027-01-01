package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.Attention.Clue;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Shout;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.GameEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BellRingEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** The first song: it does not know where anybody is, and has to find them by what they do. */
final class SenseScenes {
    private static final String PART = "senses";
    private static final int SECOND = Scene.SECOND;

    private SenseScenes() {}

    static List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(new Stroll(), new Unnoticed(), new Sneaker(), new Bush(), new Camper(), new Hole(), new Seen(), new Eyed(),
                new Helper(), new Lazy(), new Guarded(), new Learned(), new Lured(), new Decoys(), new Frightened(), new Ambushed(), new Struck(), new Fled(), new Spared(), new Clung(), new LastOnes()));
        all.add(new Way(Sense.STEPS, "running", way -> way.runs(14)));
        all.add(new Way(Sense.BLOCKS, "breaking blocks", way -> {
            way.stays(0, 12);
            if (way.every(2)) way.makes(GameEvent.BLOCK_DESTROY, way.hides.at());
        }));
        all.add(new Way(Sense.CHAT, "typing", way -> {
            way.stays(0, 20);
            if (way.every(2)) way.types();
        }));
        all.add(new Way(Sense.SIGHT, "standing in front of it", way -> way.stays(0, 12)));
        all.add(new Way(Sense.LIGHTS, "standing between torches", Way::lights));
        all.add(new Way(Sense.EYES, "standing between walls full of eyes", Way::walls, 40, BloodSetting.EYES_NEAR, BloodSetting.EYE_SECONDS, BloodSetting.EYE_AGAIN));
        all.add(new Way(Sense.TRACES, "leaving a door open", way -> {
            if (way.every(3)) way.door();
        }));
        all.add(new Way(Sense.HOLLOW, "hiding in a cave right under it", way -> {
            if (way.every(5) && !way.mode.giant().isActing()) way.cellar();
        }, 60));
        all.add(new Way(Sense.ARROWS, "shooting arrows around it", way -> {
            if (way.every(3)) way.lands(Arrow.class, way.near(5, 5));
        }));
        all.add(new Way(Sense.SMOKE, "sitting next to a campfire", way -> {
            if (way.now == 0) way.puts(2, 0, 0, Material.CAMPFIRE);
        }));
        all.add(new Way(Sense.SHINE, "wearing diamond armor in the open", way -> {
            way.hides.armor = armor("DIAMOND");
            way.stays(0, 14);
        }));
        all.add(new Way(Sense.BLOOD, "bleeding", way -> {
            way.hides.mostHealth = 20;
            way.hides.health = 2;
            way.stays(0, 12);
        }));
        all.add(new Way(Sense.HEART, "being out of breath", way -> way.runs(9)));
        all.add(new Way(Sense.GROUPS, "standing close together", way -> {
            way.stays(0, 9);
            way.one.at(way.near(2, 9));
            way.two.at(way.near(-2, 9));
        }));
        all.add(new Way(Sense.THREADS, "walking up and down a corridor", Way::corridor, 150, BloodSetting.THREADS_NEAR));
        all.add(new Way(Sense.MOONBEAMS, "standing still under the open sky", way -> {}, 60, BloodSetting.MOONBEAM_EVERY));
        all.add(new Way(Sense.BEDS, "standing next to a bed", way -> {
            if (way.now == 0) way.puts(1, 0, 0, Material.RED_BED.createBlockData("[part=head]"));
        }, 150));
        all.add(new Way(Sense.KILLS, "standing next to somebody who dies", way -> {
            // One dies while that is off and one while it is on
            if (way.now == SECOND) way.test.kill(way.one);
            if (way.now == Way.OFF + SECOND) way.test.kill(way.two);
        }));
        all.add(new Way(Sense.MEMORY, "getting away from it", Way::hits, 60));
        all.add(new Way(Sense.ECHO, "standing right in front of it when it screams", way -> way.stays(0, 7)));
        all.add(new Way(Sense.GROUND, "sneaking on gravel", way -> way.creeps(6, Material.GRAVEL), 40, new Answer("sneaking on moss", 20, way -> way.creeps(6, Material.MOSS_BLOCK)))
                .shows(way -> way.hides.heard.contains("minecraft:block.gravel.step")));
        all.add(new Way(Sense.ARMOR, "sneaking in iron armor", way -> {
            way.hides.armor = armor("IRON");
            way.creeps(8, null);
        }, 40, new Answer("sneaking in leather armor", 20, way -> {
            way.hides.armor = armor("LEATHER");
            way.creeps(8, null);
        })).shows(way -> way.heard(way.hides, Text.ARMOR)));
        all.add(new Way(Sense.WIND, "standing where the wind comes from", way -> way.winds(true), 90, new Answer("on the other side of it, or under a roof", 20, way -> {
            if (way.now == 10 * SECOND) way.puts(0, 3, 0, Material.STONE);
            way.winds(way.now >= 10 * SECOND);
        })));
        all.add(new Way(Sense.HANDS, "standing there with blood on their hands", way -> {
            if (way.every(1)) way.stains();
            way.stays(0, 14);
        }, 40, new Answer("washing it off", 15, way -> {
            if (way.now == 0) {
                way.stains();
                way.water();
            }
            if (way.now < SECOND) way.hides.at(way.home);
            else way.stays(0, 14);
        })));
        all.add(new Way(Sense.DRIPS, "coming out of the water", way -> {
            if (way.now == 0) way.water();
            // In it again and again
            if (way.now % (10 * SECOND) < SECOND) way.hides.at(way.home);
            else way.stays(0, 8);
        }, 40, new Answer("waiting until they are dry", 25, way -> {
            if (way.now <= way.mode.config().ticks(BloodSetting.DRIPS_SECONDS) + SECOND) way.hides.at(way.away());
            else way.stays(0, 8);
        })).shows(way -> way.heard(way.hides, Text.DRIPS)));
        all.add(new Way(Sense.BUBBLES, "diving right in front of it", way -> way.swims(true), 40, new Answer("keeping their head out of the water", 15, way -> way.swims(false))));
        all.add(new Way(Sense.KNEES, "sneaking around without a break", way -> way.creeps(10, null), 60, new Answer("standing still every now and then", 45, way -> {
            if (way.now % (19 * SECOND) >= 4 * SECOND) way.creeps(10, null);
        })).shows(way -> way.heard(way.hides, Text.KNEES_SOON) && way.heard(way.hides, Text.KNEES)));
        all.add(new Way(Sense.STOMACH, "hungry", way -> {
            way.hides.food = 4;
            way.stays(0, 12);
        }, 40, new Answer("full", 20, way -> {
            way.hides.food = 20;
            way.stays(0, 12);
        })).shows(way -> way.heard(way.hides, Text.STOMACH)));
        all.add(new Way(Sense.HELD, "holding a torch", way -> {
            way.hides.held = new ItemStack(Material.TORCH);
            way.stays(0, 14);
        }, 40, new Answer("holding an enchanted sword", 15, way -> {
            way.hides.held = enchanted();
            way.stays(0, 14);
        })));
        all.add(new Way(Sense.SWIRLS, "standing there with a potion", way -> {
            if (way.now == 0) way.hides.player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 600 * SECOND, 0));
            way.stays(0, 12);
        }, 40, new Answer("drinking milk", 15, way -> {
            way.hides.player.removePotionEffect(PotionEffectType.SPEED);
            way.stays(0, 12);
        })));
        all.add(new Way(Sense.MINING, "digging at a block", way -> {
            way.stays(0, 7);
            if (way.every(4)) way.digs(true);
        }, 40, new Answer("stopping with that", 15, way -> {
            way.stays(0, 7);
            if (way.now == 0) way.digs(false);
        })));
        all.add(new Way(Sense.DROPPED, "throwing something away", way -> way.throwsAway(true), 40, new Answer("picking it up again", 15, way -> way.throwsAway(false))));
        all.add(new Way(Sense.WHISPERS, "telling somebody something", way -> {
            way.stays(0, 10);
            if (way.every(2)) way.types("/msg Somebody where is it");
        }, 40, new Answer("keeping quiet", 15, way -> {
            way.stays(0, 10);
            if (way.every(2)) way.types("/help msg");
        })).shows(way -> way.heard(way.hides, Text.JAWS)));
        all.add(new Way(Sense.HUNCH, "standing still and quiet for a while", way -> {}, 60));
        return all;
    }

    private static ItemStack enchanted() {
        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
        sword.addUnsafeEnchantment(Enchantment.SHARPNESS, 5);
        return sword;
    }

    /** All four pieces, from their feet to their head. @param of what they are made of */
    static ItemStack[] armor(String of) {
        return Stream.of("BOOTS", "LEGGINGS", "CHESTPLATE", "HELMET").map(piece -> new ItemStack(Material.valueOf(of + "_" + piece))).toArray(ItemStack[]::new);
    }

    /** What these scenes share: each of them is about one thing, and everything else is turned off. */
    private abstract static class Search extends Scene {
        /** What else finds somebody, brings it somewhere or gets in the way. */
        private static final List<BloodSetting> OTHERS = List.of(BloodSetting.SPOT_VEINS, BloodSetting.SPOT_COMES, BloodSetting.SEARCH_EVERY, BloodSetting.HEARTS,
                BloodSetting.HEARTS_EACH, BloodSetting.GUARD_EVERY, BloodSetting.EYES_NEAR, BloodSetting.THREADS_NEAR, BloodSetting.MOONBEAM_EVERY, BloodSetting.SCARE_EVERY, BloodSetting.BREATH,
                BloodSetting.BREATH_COMES, BloodSetting.BLINKS, BloodSetting.STEP_BEHIND, BloodSetting.LAUGHS, BloodSetting.HEARTBEAT, BloodSetting.LAST_KNOWN, BloodSetting.STRIKES_EARLY);

        StandIn hides;

        Search(String title) {
            super(PART, title, true);
        }

        @Override
        List<StandIn> cast() {
            for (Sense way : Sense.ways()) off(way.setting);
            OTHERS.forEach(this::off);
            for (BloodSetting setting : BloodSetting.values()) if (setting.path().startsWith("stealth.gives-away.")) on(setting);
            mode.config().pretend(BloodSetting.TURN_MOST, BloodSetting.TURN_MOST.field().max());
            return List.of(hides = new StandIn("Hider", home));
        }

        /** What it does to whoever it has caught up with has a scene of its own. */
        @Override
        void watch() {
            if (mode.phase() == Phase.STEALTH && !test.hits().isEmpty() && !mode.config().on(BloodSetting.STRIKES_EARLY)) test.problem("it strikes during the first song although that is turned off");
        }

        /** What it knows about them. */
        final Hider self() {
            return mode.stealth().hider(hides.player.getUniqueId());
        }

        /** They sit in high grass, so far away from it. */
        final void inHighGrass(double far) {
            Location at = seen(far);
            int bx = at.getBlockX(), by = at.getBlockY(), bz = at.getBlockZ();
            test.build(hides, bx, by, bz, Material.TALL_GRASS.createBlockData("[half=lower]"));
            test.build(hides, bx, by + 1, bz, Material.TALL_GRASS.createBlockData("[half=upper]"));
            hides.at(new Location(at.getWorld(), bx + 0.5, by, bz + 0.5));
        }

        /** They sit in a cave of their own, so far below home. */
        final void inCave(int deep) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) for (int up = 0; up < 3; up++) test.dig(hides, x + dx, y - deep + up, z + dz);
            }
            hides.at(place(0, -deep, 0));
        }

        final boolean hasVeins() {
            return hides.sees.values().stream().anyMatch(seen -> seen.getMaterial() == Material.REDSTONE_WIRE);
        }

        /** Goes on to the first song, and waits until it is out of the ground. */
        final Script awake(Script script) {
            return begin(script).until(10 * SECOND, "it does not come out of the ground", () -> !mode.giant().isActing());
        }

        /** Goes on to the first song, and then somebody is right in front of it until it has noticed them. It may look the other way right then. */
        final Script shown(Script script) {
            return awake(script).until(30 * SECOND, () -> "it does not notice somebody right in front of it, " + says(), () -> {
                if (mode.stealth().stalker().prey() != null) return true;
                hides.at(seen(14));
                return false;
            });
        }

        final void puts(int dx, int dy, int dz, Material what) {
            puts(dx, dy, dz, what.createBlockData());
        }

        final void puts(int dx, int dy, int dz, BlockData what) {
            test.build(hides, x + dx, y + dy, z + dz, what);
        }

        final Clue clue(StandIn about) {
            return mode.stealth() == null ? null : mode.stealth().attention().about(about.player.getUniqueId());
        }

        final boolean isNoticed(Sense why) {
            Clue clue = clue(hides);
            return clue != null && clue.why == why;
        }

        /** What somebody has made it curious about at a place, or null. */
        final Clue lured(Location at) {
            Clue best = mode.stealth().attention().best(at.getX(), at.getY(), at.getZ(), 0, null);
            return best != null && best.who == null && best.why == Sense.LURE ? best : null;
        }

        /** How often it remembers somebody in the chase. */
        final int grip(StandIn who) {
            return mode.mind().grip().level(who.player.getUniqueId());
        }

        /** What the giant is up to, for the report. */
        final String says() {
            return mode.stealth() == null ? "it is gone" : "it " + mode.giant().says() + " and " + mode.stealth().stalker().says();
        }

        final void makes(GameEvent what, Location at) {
            makes(hides, what, at);
        }

        final void lands(Class<? extends Projectile> what, Location at) {
            lands(hides, what, at);
        }

        /** Whoever is not where they were a moment ago is not running, they were moved. */
        final void walks(double alongX, double alongZ, double speed) {
            Location at = hides.at();
            double far = Math.hypot(alongX, alongZ), step = speed / SECOND;
            if (far > 0) hides.at(ground(at.add(alongX / far * step, 0, alongZ / far * step)));
        }
    }

    /** It walks around, stops to listen and screams every now and then. */
    static final class Stroll extends Search {
        private static final int WATCHED = 60 * SECOND;
        /** Blocks it gets on in that time at least. What is more than so many at once was through the ground. */
        private static final int LEAST = 20, STEP = 3;
        private Location last;
        private double walked;

        Stroll() {
            super("It walks around and looks for players");
        }

        @Override
        void write(Script script) {
            awake(script).during(WATCHED, () -> {
                Location at = mode.giant().at();
                double far = last == null ? 0 : at.distance(last);
                if (far < STEP) walked += far;
                last = at;
            })
                    .expect("it hardly gets on", () -> walked >= LEAST)
                    .expect("its scream cannot be heard", () -> heard(hides, Text.NATURAL_SCREAM))
                    .then(() -> test.note(String.format(Locale.ROOT, "it walked %.0f blocks in a minute and pushed %d out of its way", walked, mode.land().record().size())));
        }
    }

    /** Somebody who does everything wrong, while all of its senses are turned off. */
    static final class Unnoticed extends Search {
        private int now;

        Unnoticed() {
            super("Nobody is found when everything that finds them is turned off");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            hides.armor = armor("IRON");
            hides.held = new ItemStack(Material.TORCH);
            hides.food = 2;
            return cast;
        }

        @Override
        void write(Script script) {
            awake(script).during(40 * SECOND, () -> {
                double angle = ++now * SPRINTS / SECOND / 10;
                hides.at(ground(mode.giant().at().add(Math.cos(angle) * 10, 0, Math.sin(angle) * 10)));
                if (now % 20 == 0) {
                    makes(GameEvent.BLOCK_DESTROY, hides.at());
                    makes(GameEvent.CONTAINER_OPEN, hides.at());
                    lands(Arrow.class, near(3, 3));
                }
                Clue clue = clue(hides);
                if (clue != null) test.problem("it " + clue.why.says + " although that is turned off");
            }).expect("something else has made it curious", () -> mode.stealth().stalker().clue() == null);
        }
    }

    /** Somebody who sneaks around all the time, with all of its senses on. */
    static final class Sneaker extends Search {
        /** What can only be heard of somebody. */
        private static final Set<Sense> HEARD = Set.of(Sense.STEPS, Sense.BLOCKS, Sense.CHAT, Sense.HEART, Sense.GROUPS);
        private int now;
        private boolean told;

        Sneaker() {
            super("The steps of whoever sneaks cannot be heard");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            for (Sense way : Sense.ways()) on(way.setting);
            hides.sneaking = true;
            return cast;
        }

        @Override
        void write(Script script) {
            awake(script).during(60 * SECOND, () -> {
                double angle = ++now * SNEAKS / SECOND / 10;
                hides.at(ground(place(Math.cos(angle) * 10, 0, Math.sin(angle) * 10)));
                Clue clue = clue(hides);
                if (clue == null || told) return;
                told = true;
                if (HEARD.contains(clue.why)) test.problem("it " + clue.why.says + " of somebody who sneaks");
                else test.note("it found them after " + now / SECOND + " seconds, because it " + clue.why.says);
            });
        }
    }

    /** Somebody who sneaks in high grass, and then stands up. */
    static final class Bush extends Search {
        /** Right in front of it that does not help any more, in blocks. */
        private static final double CLOSE = 5;
        private boolean close;

        Bush() {
            super("High grass hides whoever sneaks in it");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(Sense.SIGHT.setting);
            hides.sneaking = true;
            return cast;
        }

        @Override
        void write(Script script) {
            awake(script).then(() -> inHighGrass(14)).during(15 * SECOND, () -> {
                close |= mode.giant().distance(hides.at()) < CLOSE;
                if (clue(hides) != null && !close) test.problem("it sees somebody who sneaks in high grass");
            }).then(() -> {
                // It may have gone somewhere else by now
                inHighGrass(14);
                hides.sneaking = false;
            }).until(90 * SECOND, () -> "it does not see them when they stand up, " + says(), () -> isNoticed(Sense.SIGHT));
        }
    }

    /** Somebody who sits in a cave and waits. */
    static final class Camper extends Search {
        private static final int DEEP = 14;

        Camper() {
            super("It comes for whoever stays in a cave for too long");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(BloodSetting.SPOT_VEINS, BloodSetting.SPOT_COMES);
            return cast;
        }

        @Override
        void write(Script script) {
            int veins = (int) BloodSetting.SPOT_VEINS.field().fallback(), comes = (int) BloodSetting.SPOT_COMES.field().fallback();
            awake(script).then(() -> inCave(DEEP))
                    .pause((veins - 2) * SECOND).expect("the veins grow too soon", () -> !hasVeins())
                    .until(4 * SECOND, "no veins grow around them", this::hasVeins)
                    .expect("it knows about the place too soon", () -> clue(hides) == null)
                    .until((comes - veins + 3) * SECOND, "it does not come when the place is used up", () -> isNoticed(Sense.PLACE))
                    .until(45 * SECOND, () -> "it does not get to them, " + says(), () -> mode.giant().reaches(hides.at()))
                    .expect("whoever only hides counts as somebody who has helped", () -> !mode.stealth().hearts().hasHelped(hides.player.getUniqueId()))
                    .then(() -> hides.at(away()))
                    .until(SECOND, "the veins stay when they are gone", () -> !hasVeins());
        }
    }

    /** Somebody in a hole in the ground, while it searches around them. */
    static final class Hole extends Search {
        Hole() {
            super("It laughs, searches around whoever stays in a hole, and reaches in");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(BloodSetting.LAUGHS);
            return cast;
        }

        @Override
        void write(Script script) {
            // Searches more often than usual, or this would take a while
            mode.config().pretend(BloodSetting.SEARCH_EVERY, 5);
            awake(script).then(() -> {
                for (int down = 1; down <= 2; down++) test.dig(hides, x, y - down, z);
                hides.at(place(0, -2, 0));
            }).until(150 * SECOND, () -> "it does not find them with its hand, " + says(), () -> isNoticed(Sense.HAND))
                    .expect("it does not laugh before that", () -> heard(hides, Text.LAUGH_BACKWARDS));
        }
    }

    /** Somebody it sees, and who then gets away from it. */
    static final class Seen extends Search {
        Seen() {
            super("It screams at whoever it sees, and loses them again");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(Sense.SIGHT.setting);
            return cast;
        }

        private boolean isAfterThem() {
            Hider prey = mode.stealth().stalker().prey();
            return prey != null && prey.player == hides.player;
        }

        @Override
        void write(Script script) {
            awake(script).until(30 * SECOND, () -> "it does not come for somebody right in front of it, " + says(), () -> {
                hides.at(seen(14));
                return isAfterThem();
            })
                    .until(SECOND, "it does not scream at them", () -> mode.giant().doing() == GiantMoves.Pose.ROAR && heard(hides, Text.SPOTTED))
                    .until(4 * SECOND, "it does not run after them", () -> mode.giant().doing() != GiantMoves.Pose.ROAR && !mode.giant().isActing())
                    .then(() -> {
                        hides.sneaking = true;
                        hides.at(away());
                    })
                    .until(45 * SECOND, () -> "it does not lose them, " + says(), () -> !isAfterThem());
        }
    }

    /** Somebody who hits every eye that looks at them. */
    static final class Eyed extends Search {
        private int hit;

        Eyed() {
            super("Red eyes burst when they are hit in time");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(Sense.EYES.setting, BloodSetting.EYES_NEAR, BloodSetting.EYE_SECONDS, BloodSetting.EYE_AGAIN);
            return cast;
        }

        @Override
        void write(Script script) {
            awake(script).then(() -> room(this)).during(40 * SECOND, () -> {
                // Only after they have seen it, that is soon enough
                if (!heard(hides, Text.EYE_STARES)) return;
                for (Entity eye : grown("chaoscraft_eye")) {
                    if (!hits(hides, eye)) test.problem("a red eye can be hurt like an animal");
                    hit++;
                }
                hides.heard.clear();
            })
                    .expect("no eye looks at them", () -> hit > 0)
                    .expect("one has called it although all of them were hit", () -> clue(hides) == null);
        }
    }

    /** Four walls around home, with a lot of room for eyes and nothing over it. */
    private static void room(Search scene) {
        for (int side = -6; side <= 6; side++) {
            for (int up = 0; up < 6; up++) {
                for (int[] at : new int[][]{{side, -6}, {side, 6}, {-6, side}, {6, side}}) scene.puts(at[0], up, at[1], Material.STONE_BRICKS);
            }
        }
    }

    /** Somebody who squeezes a blood heart, first at the wrong moment and then at the right ones. */
    static final class Helper extends Search {
        /** So many ticks after a beat it rests, also when it beats faster than at first. */
        private static final int RESTS = 12;
        private Entity heart;

        Helper() {
            super("A blood heart stops when it is squeezed between its beats");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(BloodSetting.HEART_SQUEEZES, BloodSetting.HEART_BEAT, BloodSetting.HEART_FASTER, BloodSetting.HEART_CLOSE, BloodSetting.GRIP_IDLE, BloodSetting.GRIP_MOST);
            mode.config().pretend(BloodSetting.HEARTS, 1);
            // Close enough to be heard by the giant wherever it is
            mode.config().pretend(BloodSetting.HEART_FROM, 8);
            mode.config().pretend(BloodSetting.HEART_TO, 30);
            mode.config().pretend(BloodSetting.HEART_HEARD, 256);
            return cast;
        }

        private Hearts hearts() {
            return mode.stealth().hearts();
        }

        private void squeeze() {
            if (heart != null) touches(hides, heart);
        }

        /** Waits for its next beat, as somebody would who listens to it. */
        private Script beat(Script script) {
            return script.then(() -> hides.heard.clear()).until(4 * SECOND, "it does not beat", () -> heard(hides, Text.HEART_BEATS));
        }

        @Override
        void write(Script script) {
            int squeezes = (int) BloodSetting.HEART_SQUEEZES.field().fallback();
            awake(script).until(30 * SECOND, "no blood heart grows", () -> hearts().left() == 1).then(() -> {
                heart = grown("chaoscraft_heart").stream().findFirst().orElse(null);
                if (heart == null) test.problem("nobody can touch it");
                else hides.at(ground(heart.getLocation().add(2, 0, 0)));
            }).pause(2 * SECOND);
            beat(script).then(this::squeeze)
                    .expect("it does not hear a squeeze on a beat", () -> isNoticed(Sense.SQUEEZE))
                    .expect("that counts as help", () -> !hearts().hasHelped(hides.player.getUniqueId()))
                    .pause(SECOND);
            for (int i = 1; i <= squeezes; i++) {
                int left = i == squeezes ? 0 : 1;
                beat(script).pause(RESTS).then(() -> {
                    // Only for a moment, or it would come
                    on(Sense.HANDS.setting);
                    squeeze();
                    off(Sense.HANDS.setting);
                })
                        .expect("after " + i + " of " + squeezes + " squeezes it " + (left == 0 ? "still beats" : "has stopped"), () -> hearts().left() == left);
            }
            script.expect("whoever has stopped a heart has not helped", () -> hearts().hasHelped(hides.player.getUniqueId()))
                    .expect("there is no blood on their hands", () -> self().isBloody(mode.stealth().age()))
                    // What it still knows about them because of the wrong one is something else
                    .then(() -> mode.stealth().attention().forget(hides.player.getUniqueId()))
                    .expect("a stopped heart does not give its place away", () -> mode.stealth().attention().has(Sense.SQUEEZE))
                    .expect("its end cannot be heard", () -> heard(hides, Text.HEART_STOPS))
                    .until(5 * SECOND, "it stays there after it has stopped", () -> grown("chaoscraft_heart").isEmpty() && hearts().places().isEmpty());
            chase(script).expect("whoever has helped is remembered from the start of the chase", () -> grip(hides) == 0);
        }
    }

    /** Nobody touches the hearts. */
    static final class Lazy extends Search {
        private double speed;

        Lazy() {
            super("Hearts that are left make it faster in the chase");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(BloodSetting.HEARTS, BloodSetting.HEART_POWER, BloodSetting.HEART_FROM, BloodSetting.HEART_TO, BloodSetting.HEART_TELEPORTS, BloodSetting.GRIP_IDLE, BloodSetting.GRIP_MOST);
            return cast;
        }

        @Override
        void write(Script script) {
            int hearts = (int) BloodSetting.HEARTS.field().fallback();
            awake(script).until(60 * SECOND, "not all of the hearts grow", () -> mode.stealth().hearts().left() == hearts)
                    .expect("one of them is in a cave", () -> mode.stealth().hearts().places().stream().allMatch(at -> mode.land().ground(at.getBlockX(), at.getBlockZ()) < at.getBlockY()))
                    .then(() -> {
                        speed = mode.giant().speed();
                        mode.skipTo(Phase.CHASE);
                    })
                    .until(SOON, "the chase did not begin", () -> mode.phase() == Phase.CHASE)
                    .expect("whoever never helped is not remembered from the start of the chase", () -> grip(hides) == 1)
                    .expect("it is not faster", () -> Math.abs(mode.giant().speed() / speed - 1 - hearts * BloodSetting.HEART_POWER.field().fallback()) < 0.001)
                    .expect("the hearts are still there", () -> grown("chaoscraft_heart").isEmpty());
        }
    }

    /** Nobody touches the heart, but somebody could. */
    static final class Guarded extends Search {
        /** So close to it that is, in blocks, with everything that can be in its way. */
        private static final double CLOSE = 14;
        private int stood;

        Guarded() {
            super("It goes to a blood heart and waits there for a while");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            mode.config().pretend(BloodSetting.HEARTS, 1);
            mode.config().pretend(BloodSetting.HEART_FROM, 8);
            mode.config().pretend(BloodSetting.HEART_TO, 30);
            mode.config().pretend(BloodSetting.GUARD_EVERY, 10);
            on(BloodSetting.GUARD_SECONDS);
            return cast;
        }

        private boolean guards() {
            return mode.stealth().stalker().guards();
        }

        @Override
        void write(Script script) {
            int stands = (int) BloodSetting.GUARD_SECONDS.field().fallback() * SECOND;
            awake(script).until(30 * SECOND, "no blood heart grows", () -> mode.stealth().hearts().left() == 1)
                    .until(90 * SECOND, () -> "it does not go to guard it, " + says(), () -> guards() && mode.giant().distance(mode.stealth().hearts().places().getFirst()) <= CLOSE)
                    // Or it would go right back
                    .then(() -> off(BloodSetting.GUARD_EVERY))
                    .until(stands + 30 * SECOND, "it never leaves again", () -> {
                        stood++;
                        return !guards();
                    })
                    .expect("it does not wait there for long enough", () -> stood >= stands);
        }
    }

    /** Somebody it has already found in a bush and in a cave a few times. */
    static final class Learned extends Search {
        /** So far away from it they sit in high grass, in blocks, which is enough at first, and closer than this it is not any more. */
        private static final double AWAY = 11, CLOSE = 5;
        private static final int OFTEN = 3, DEEP = 14;
        private boolean close;
        private int now;

        Learned() {
            super("It learns how somebody hides");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(Sense.SIGHT.setting, BloodSetting.SIGHT_HIDDEN, BloodSetting.HIDES_LEARNS, BloodSetting.HIDES_MOST);
            hides.sneaking = true;
            return cast;
        }

        @Override
        void write(Script script) {
            int veins = (int) BloodSetting.SPOT_VEINS.field().fallback();
            awake(script).then(() -> inHighGrass(AWAY)).during(8 * SECOND, () -> {
                close |= mode.giant().distance(hides.at()) < CLOSE;
                if (clue(hides) != null && !close) test.problem("it already sees them in high grass the first time");
            })
                    .then(() -> self().bushes = OFTEN)
                    .until(90 * SECOND, () -> "high grass still hides them as well as the first time, " + says(), () -> sits(() -> isNoticed(Sense.SIGHT)))
                    // At first it only looks closer
                    .until(60 * SECOND, () -> "it does not keep in mind that it has found them in high grass, " + says(), () -> sits(() -> self().bushes > OFTEN))
                    .then(() -> {
                        off(Sense.SIGHT.setting);
                        on(BloodSetting.SPOT_VEINS, BloodSetting.SPOT_COMES);
                        mode.stealth().attention().forget(hides.player.getUniqueId());
                        hides.sees.clear();
                        self().caves = OFTEN;
                        inCave(DEEP);
                    })
                    .until(veins / 2 * SECOND, "their cave is not used up any sooner", this::hasVeins);
        }

        /** They sit in high grass again and again, wherever it goes. @return whether that is enough */
        private boolean sits(BooleanSupplier enough) {
            if (now++ % (4 * SECOND) == 0) inHighGrass(AWAY);
            return enough.getAsBoolean();
        }
    }

    /** Somebody who makes a noise somewhere else, with everything there is for that. */
    static final class Lured extends Search {
        /** So far from that place it may think it was, in blocks. */
        private static final double THERE = 2;

        Lured() {
            super("A bell, a jukebox, a note block and TNT lure it");
        }

        @Override
        void write(Script script) {
            awake(script).then(() -> {
                lure(Material.BELL, bell -> test.show(new BellRingEvent(bell, BlockFace.NORTH, hides.player)));
                lure(Material.JUKEBOX, box -> test.show(new PlayerInteractEvent(hides.player, Action.RIGHT_CLICK_BLOCK, new ItemStack(Material.MUSIC_DISC_13), box, BlockFace.UP)));
                lure(Material.NOTE_BLOCK, note -> makes(GameEvent.NOTE_BLOCK_PLAY, note.getLocation()));
                // Nothing blows up here, it only has to know who has lit it
                Location bang = near(0, 20);
                TNTPrimed lit = StandIn.only(TNTPrimed.class, "getSource", hides.player);
                test.show(new GenericGameEvent(GameEvent.EXPLODE, bang, lit, GameEvent.EXPLODE.getRange(), false));
                hears("TNT", bang);
            });
        }

        private void lure(Material what, Consumer<Block> use) {
            Location at = near(0, 20);
            test.build(hides, at.getBlockX(), at.getBlockY(), at.getBlockZ(), what);
            use.accept(at.getBlock());
            hears("a " + what.getKey().getKey(), at);
        }

        /** It has to know about that place now, and then it forgets it again. */
        private void hears(String what, Location at) {
            Clue clue = lured(at);
            if (clue == null || clue.distance(at.getX(), at.getY(), at.getZ()) > THERE) test.problem("it does not hear " + what);
            mode.stealth().attention().forget(clue);
        }
    }

    /** Somebody who throws a snowball away from themselves, again and again. */
    static final class Decoys extends Search {
        /** It does not know exactly where that was, and looks at it from some way off, in blocks. */
        private static final double LOOKS_FROM = 12;
        /** They throw it so far away from it, and no further than this with everything it is higher or lower there, in blocks. */
        private static final double THROWS = 20, MOST = 24;
        private Location where;
        private double first;

        Decoys() {
            super("The same trick only works twice");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(BloodSetting.LEARNS);
            return cast;
        }

        private double lured() {
            Clue clue = lured(where);
            return clue == null ? 0 : clue.sure;
        }

        /** It hears that when it is not on its way through the ground right then, and not on top of a cliff. */
        private Script throwOne(Script script) {
            return script.until(40 * SECOND, () -> "there is no place near it where something could land, " + says(), () -> mode.giant().isUp() && mode.giant().distance(where = level(THROWS)) <= MOST)
                    .then(() -> lands(Snowball.class, where));
        }

        /** What it thinks of right after that, for the report. */
        private String knows() {
            Clue clue = mode.stealth().attention().best(where.getX(), where.getY(), where.getZ(), 0, null);
            return String.format(Locale.ROOT, ", %.0f blocks away from it, %s. It thinks of %s", mode.giant().distance(where), says(), clue == null ? "nothing" : clue.why + " " + clue.sure);
        }

        @Override
        void write(Script script) {
            throwOne(awake(script)).then(() -> {
                first = lured();
                if (first <= 0) test.problem("it does not hear a snowball" + knows());
            })
                    .until(30 * SECOND, () -> "it does not go to look, " + says(), () -> mode.giant().distance(where) < LOOKS_FROM)
                    .until(30 * SECOND, "it does not leave again", () -> lured() == 0);
            throwOne(script).expect("the second one does not work half as well", () -> Math.abs(lured() / first - 0.5) < 0.1)
                    .until(60 * SECOND, "it does not forget the second one", () -> lured() == 0)
                    .expect("it knows who it was too soon", () -> clue(hides) == null);
            throwOne(script).expect("it does not come for whoever has thrown the third one", () -> isNoticed(Sense.LURE));
        }
    }

    /** Somebody who gets one fright after the other. */
    static final class Frightened extends Search {
        /** It does not frighten anybody who is closer to it than this, and they do not hear their heart further away. */
        private static final double AWAY = 50;
        private int now, black;

        Frightened() {
            super("Frights: a breath, one step too many, three blinks, and their own heart");
        }

        private void only(BloodSetting fright) {
            for (BloodSetting each : List.of(BloodSetting.BREATH, BloodSetting.BLINKS, BloodSetting.STEP_BEHIND)) off(each);
            on(fright);
            mode.config().pretend(BloodSetting.SCARE_EVERY, 1);
            hides.heard.clear();
        }

        /** Goes somewhere else when it comes close. */
        private void keepsAway() {
            if (mode.giant().isUp() && mode.giant().distance(hides.at()) < AWAY) hides.at(away());
        }

        /** They look around in the open, as it needs some room in front of them to stand there. */
        private void looksAround() {
            keepsAway();
            Location at = hides.at();
            if (now++ % 40 == 0) at.setYaw(at.getYaw() + 35);
            hides.at(at);
            if ("1".equals(mode.hud().value(hides.player.getUniqueId(), "black"))) black++;
        }

        /** Its own steps can be heard from far away, but they do not sound like the ground. */
        private boolean isFollowed() {
            String own = mode.config().text(Text.STEP_BEHIND);
            return hides.heard.stream().anyMatch(sound -> own.isBlank() ? sound.startsWith("minecraft:block.") && sound.endsWith(".step") : sound.equals(own));
        }

        @Override
        void write(Script script) {
            awake(script).then(() -> only(BloodSetting.BREATH)).until(20 * SECOND, "nothing breathes behind them", () -> {
                keepsAway();
                return heard(hides, Text.BREATH);
            })
                    .then(() -> only(BloodSetting.STEP_BEHIND))
                    .until(60 * SECOND, "there is no step behind them when they stop", () -> {
                        keepsAway();
                        // They walk for a while and stop, again and again
                        if (now++ % (6 * SECOND) < 4 * SECOND) walks(Math.cos(now / 60.0), Math.sin(now / 60.0), WALKS);
                        return isFollowed();
                    })
                    .then(() -> only(BloodSetting.BLINKS))
                    .during(40 * SECOND, this::looksAround)
                    .then(() -> {
                        if (black == 0) test.note("there was no room for it to stand in front of them, so the three blinks did not come");
                        off(BloodSetting.SCARE_EVERY);
                        mode.plugin().getFlashing().turn(hides.player, false);
                    })
                    // The last ones may not be over yet
                    .during(3 * SECOND, this::looksAround)
                    .then(() -> {
                        black = 0;
                        only(BloodSetting.BLINKS);
                    })
                    .during(20 * SECOND, this::looksAround)
                    .expect("the screen goes black for somebody who does not want anything to flash", () -> black == 0)
                    .then(() -> {
                        off(BloodSetting.SCARE_EVERY);
                        on(BloodSetting.HEARTBEAT);
                        hides.heard.clear();
                    })
                    .during(3 * SECOND, this::keepsAway)
                    .expect("they hear their heart while it is far away", () -> !heard(hides, Text.HEARTBEAT))
                    .until(5 * SECOND, "they do not hear their heart when it is close", () -> {
                        hides.at(near(0, 12));
                        return heard(hides, Text.HEARTBEAT);
                    });
        }
    }

    /** Somebody who hears it breathe, and this time it is really there. */
    static final class Ambushed extends Search {
        /** So far away from them it is at first: no closer than it has to be for that, and not so far that it would go there through the ground anyway, in blocks. */
        private static final double AWAY = 60;
        /** It has already begun to walk around when it gets to know where they are, in ticks. */
        private static final int WALKS_FOR = 10;
        /** So close behind them it has to be, in blocks, and so far to the side of where they look, in degrees. */
        private static final double CLOSE = 15, BEHIND = 100;

        Ambushed() {
            super("After the breath it comes out of the ground right behind them");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(BloodSetting.BREATH_COMES, BloodSetting.FOUND_YOU);
            return cast;
        }

        private boolean isBehind() {
            Location at = mode.giant().at(), who = hides.at();
            return Math.hypot(at.getX() - who.getX(), at.getZ() - who.getZ()) <= CLOSE && Sight.aside(who.getX(), who.getZ(), who.getYaw(), at.getX(), at.getZ()) >= BEHIND;
        }

        @Override
        void write(Script script) {
            awake(script).then(() -> mode.giant().rise(ground(place(AWAY, 0, 0)), null))
                    .until(10 * SECOND, "it does not come out of the ground", () -> !mode.giant().isActing())
                    .pause(WALKS_FOR)
                    .then(() -> mode.stealth().call(mode.stealth().hider(hides.player.getUniqueId()), Sense.PLACE, Double.MAX_VALUE, 1))
                    .until(SECOND, "it does not go into the ground", () -> !mode.giant().isUp())
                    .until(5 * SECOND, "nothing breathes behind them", () -> heard(hides, Text.BREATH))
                    .until(10 * SECOND, "it does not come out of the ground again", () -> mode.giant().isUp())
                    .expect("it does not come out behind them", this::isBehind)
                    .expect("the screen does not say that it has found them", () -> mode.config().shout(Shout.FOUND, "").isBlank() || !mode.hud().value(hides.player.getUniqueId(), "big").isEmpty());
        }
    }

    /** Somebody who stands in front of it until it has caught up with them, and stays there after that. */
    static final class Struck extends Search {
        Struck() {
            super("It already strikes during the first song when it catches up with somebody, and lets them run after that");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(Sense.SIGHT.setting, BloodSetting.STRIKES_EARLY, BloodSetting.HEAD_START);
            // It stays with them, as it would with somebody who is not alone
            off(BloodSetting.ALONE_REST);
            return cast;
        }

        @Override
        void write(Script script) {
            shown(script).until(60 * SECOND, () -> "it does not strike at them, " + says() + ". " + mode.strikes().aim(hides.player), () -> !test.hits().isEmpty())
                    .until(30 * SECOND, () -> "it does not strike again at somebody who does not run, " + says() + ". " + mode.strikes().aim(hides.player), () -> test.hits().size() > 1)
                    .then(() -> {
                        if (test.hits().size() < 2) return;
                        NightTest.Hit hit = test.hits().getFirst();
                        double waits = (test.hits().get(1).at() - hit.at()) / SECOND;
                        test.note(String.format(Locale.ROOT, "it hit them with %s after %.1f seconds, and again %.1f seconds later", hit.attack(), hit.at() / SECOND, waits));
                        if (waits < BloodSetting.HEAD_START.field().fallback()) test.problem("it does not let them run for long enough");
                    });
        }
    }

    /** Somebody who runs away from it in the open as soon as it has seen them. */
    static final class Fled extends Search {
        private static final int WITHIN = 20;
        private Vector way;
        private int now;

        Fled() {
            super("Nobody gets away from it in the open by running, not even during the first song");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(Sense.SIGHT.setting, Sense.STEPS.setting, BloodSetting.STRIKES_EARLY);
            return cast;
        }

        @Override
        void write(Script script) {
            shown(script).until(WITHIN * SECOND, () -> "it does not catch up with them, " + says() + ". " + mode.strikes().aim(hides.player), () -> {
                way = flees(hides, way);
                now++;
                return !test.hits().isEmpty();
            }).then(() -> {
                if (!test.hits().isEmpty()) test.note(String.format(Locale.ROOT, "it hit them with %s after they had been running for %.1f seconds", test.hits().getFirst().attack(), now / (double) SECOND));
            });
        }
    }

    /** Somebody who plays alone, and is hit during the first song. */
    static final class Spared extends Search {
        /** So far away from them it comes back at least, in blocks, and so much sooner than after all of the rest, in ticks: it goes into the ground first. */
        private static final double LEAST = 25;
        private static final int SOONER = 4 * SECOND;
        private int gone;

        Spared() {
            super("Whoever plays alone also gets a rest when it hits them during the first song");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(Sense.SIGHT.setting, BloodSetting.STRIKES_EARLY, BloodSetting.HEAD_START, BloodSetting.ALONE_REST);
            return cast;
        }

        @Override
        void write(Script script) {
            int lets = (int) BloodSetting.HEAD_START.field().fallback() * SECOND, rest = (int) BloodSetting.ALONE_REST.field().fallback() * SECOND;
            shown(script).until(60 * SECOND, () -> "it does not strike at them, " + says(), () -> !test.hits().isEmpty())
                    .until(lets + 5 * SECOND, () -> "it does not leave them after a hit, " + says(), () -> mode.giant().isGone())
                    .then(() -> hides.heard.clear())
                    .until(rest - lets + 2 * SECOND, "it does not come back", () -> {
                        if (mode.giant().isGone()) gone++;
                        return !mode.giant().isGone();
                    })
                    .expect("it comes back too soon", () -> gone >= rest - lets - SOONER)
                    .expect("it comes back right where they are", () -> mode.giant().distance(hides.at()) >= LEAST)
                    .expect("it still knows where they are", () -> mode.stealth().stalker().prey() == null)
                    .until(3 * SECOND, "nobody can hear that it is back", () -> heard(hides, Text.NATURAL_SCREAM))
                    .expect("it has hit them more than once", () -> test.hits().size() == 1);
        }
    }

    /** Somebody who stays right in front of it, and it does nothing to them. */
    static final class Clung extends Search {
        /** It needs so long to get to them, and may be so much too late or too early after that, in ticks. */
        private static final int WAY = 30 * SECOND, ABOUT = 2 * SECOND;
        private int with;

        Clung() {
            super("It does not stay with the same player for too long during the first song either");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            on(Sense.SIGHT.setting, BloodSetting.TURN_MOST);
            // It only goes away for as long as it takes to get somewhere else
            off(BloodSetting.ALONE_REST);
            return cast;
        }

        @Override
        void write(Script script) {
            int most = (int) BloodSetting.TURN_MOST.field().fallback() * SECOND;
            shown(script).until(WAY, () -> "it does not get to them, " + says(), () -> mode.stealth().stalker().prey() != null && mode.giant().distance(hides.at()) <= Targets.THERE)
                    .until(most + ABOUT, () -> "it is after them for too long, " + says(), () -> {
                        with++;
                        return mode.giant().isGone();
                    })
                    .expect("it leaves them too soon", () -> with >= most - ABOUT)
                    .expect("it still knows where they are", () -> mode.stealth().stalker().prey() == null)
                    .until(10 * SECOND, "it does not come back", () -> !mode.giant().isGone());
        }
    }

    /** Some players who do nothing that could be noticed. When only a few of them are left, it has an idea where those are. */
    static final class LastOnes extends Search {
        /** It thinks of them again after so long at the latest. */
        private static final int SOON_KNOWN = 22 * SECOND;
        private final List<StandIn> all = new ArrayList<>();

        LastOnes() {
            super("It always has an idea where the last few are");
        }

        @Override
        List<StandIn> cast() {
            all.addAll(super.cast());
            int last = (int) BloodSetting.LAST_KNOWN.field().fallback();
            for (int i = 0; i < last; i++) all.add(new StandIn("Hider " + (i + 2), place(3 * i + 3, 0, 0)));
            on(BloodSetting.LAST_KNOWN);
            return all;
        }

        private boolean knows(StandIn who) {
            Clue clue = clue(who);
            return clue != null && clue.why == Sense.LAST;
        }

        @Override
        void write(Script script) {
            awake(script).pause(SOON_KNOWN)
                    .expect("it knows about them while there are still too many", () -> all.stream().noneMatch(this::knows))
                    .then(() -> test.kill(all.getLast()))
                    .until(SOON_KNOWN, "it has no idea where the last ones are", () -> all.stream().filter(who -> mode.isPlaying(who.player)).allMatch(this::knows));
        }
    }

    /** What helps against a way it finds players. @param what is what they are then @param seconds is for how long that is tried */
    private record Answer(String what, int seconds, Consumer<Way> does) {}

    /**
     * One way it finds players, and all the others are turned off: at first this one is too, and nothing may happen. Then it has to
     * work. And when there is something they can do about it that has to help.
     */
    private static final class Way extends Search {
        static final int OFF = 15 * SECOND;
        /** How far it smells them with the wind here, in blocks. It only does that when staff want it. */
        private static final double SMELLS = 40;
        private final Sense way;
        private final Consumer<Way> does;
        private final int most;
        private final Answer answer;
        private final List<BloodSetting> needs;
        /** How they can tell themselves, or null. */
        private Predicate<Way> sign;
        /** Somebody else, and somebody else again. */
        StandIn one, two;
        /** For how many ticks they have been doing it. */
        int now;
        private boolean noticed;
        /** Where they swim, and what they have thrown away. */
        private Location pool;
        private final List<Item> thrown = new ArrayList<>();

        Way(Sense way, String what, Consumer<Way> does) {
            this(way, what, does, 40);
        }

        /** @param seconds how long it may take @param needs what else has to be on */
        Way(Sense way, String what, Consumer<Way> does, int seconds, BloodSetting... needs) {
            this(way, what, does, seconds, null, needs);
        }

        Way(Sense way, String what, Consumer<Way> does, int seconds, Answer answer, BloodSetting... needs) {
            super("It finds somebody who is " + what + (answer == null ? "" : ", but not somebody who is " + answer.what));
            this.way = way;
            this.does = does;
            this.most = seconds * SECOND;
            this.answer = answer;
            this.needs = List.of(needs);
        }

        /** @param sign what they see or hear of it themselves */
        Way shows(Predicate<Way> sign) {
            this.sign = sign;
            return this;
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = new ArrayList<>(super.cast());
            needs.forEach(this::on);
            // Another one comes sooner than usual, so that this does not take as long
            if (needs.contains(BloodSetting.MOONBEAM_EVERY)) mode.config().pretend(BloodSetting.MOONBEAM_EVERY, 3);
            if (way == Sense.GROUPS || way == Sense.KILLS) {
                cast.add(one = new StandIn("Friend", home.clone().add(1, 0, 0)));
                cast.add(two = new StandIn("Stranger", home.clone().add(0, 0, 1)));
            }
            return cast;
        }

        @Override
        void write(Script script) {
            awake(script).during(OFF, () -> act(does))
                    .expect("it finds them although that is turned off", () -> !noticed)
                    .then(() -> {
                        if (way == Sense.WIND) mode.config().pretend(way.setting, SMELLS);
                        else on(way.setting);
                    })
                    .until(most, () -> "it does not find them, " + says(), () -> {
                        act(does);
                        return noticed;
                    })
                    .then(() -> {
                        if (noticed) test.note(String.format(Locale.ROOT, "it %s after %.1f seconds", way.says, (now - OFF) / (double) SECOND));
                    });
            // The next drop may still have to fall
            if (sign != null) script.until(SECOND, "they do not notice that themselves", () -> {
                act(does);
                return sign.test(this);
            });
            if (answer == null) return;
            script.then(() -> {
                mode.stealth().attention().forget(hides.player.getUniqueId());
                noticed = false;
                now = 0;
            }).during(answer.seconds * SECOND, () -> act(answer.does)).expect("it also finds somebody who is " + answer.what, () -> !noticed);
        }

        private void act(Consumer<Way> what) {
            what.accept(this);
            now++;
            noticed |= mode.stealth().attention().has(way);
        }

        boolean every(int seconds) {
            return now % (seconds * SECOND) == 0;
        }

        /** Always at the same place next to it, wherever it goes. */
        void stays(double right, double ahead) {
            hides.at(near(right, ahead));
        }

        /** Runs around it, so far away. */
        void runs(double far) {
            double angle = now * SPRINTS / SECOND / far;
            hides.at(ground(mode.giant().at().add(Math.cos(angle) * far, 0, Math.sin(angle) * far)));
        }

        void types() {
            types(hides);
        }

        void types(String line) {
            test.show(new PlayerCommandPreprocessEvent(hides.player, line));
        }

        /** Sneaks around it, so far away. @param on what is under their feet then, or null for whatever is there */
        void creeps(double far, Material on) {
            hides.sneaking = true;
            double angle = now * SNEAKS / SECOND / far;
            Location at = ground(mode.giant().at().add(Math.cos(angle) * far, 0, Math.sin(angle) * far));
            if (on != null) {
                int bx = at.getBlockX(), by = at.getBlockY(), bz = at.getBlockZ();
                // Nothing may lie on it
                test.dig(hides, bx, by, bz);
                if (at.getWorld().getType(bx, by - 1, bz) != on) test.build(hides, bx, by - 1, bz, on);
            }
            hides.at(at);
        }

        /** They stay at home, and the wind always blows from there to it. @param toIt or always the other way */
        void winds(boolean toIt) {
            Location at = mode.giant().at(), who = hides.at();
            double there = Math.toDegrees(Math.atan2(who.getX() - at.getX(), at.getZ() - who.getZ()));
            mode.stealth().bodies().wind().turn(toIt ? there : there + 180);
        }

        /** There is the blood of a heart on their hands. */
        void stains() {
            mode.stealth().bodies().stain(self());
        }

        /** Some water at home. */
        void water() {
            test.pour(hides, x, y, z);
        }

        /** In a deep pool right in front of it. @param under and down on the ground of it */
        void swims(boolean under) {
            if (every(5)) {
                Location at = near(0, 8);
                int bx = at.getBlockX(), by = at.getBlockY(), bz = at.getBlockZ();
                test.dig(hides, bx, by, bz);
                for (int down = 1; down <= 3; down++) test.pour(hides, bx, by - down, bz);
                pool = new Location(at.getWorld(), bx + 0.5, by, bz + 0.5);
            }
            hides.at(pool.clone().subtract(0, under ? 3 : 1, 0));
        }

        /** Digs at the ground under their feet, or stops that. */
        void digs(boolean begins) {
            Block block = hides.at().subtract(0, 1, 0).getBlock();
            ItemStack with = new ItemStack(Material.STONE_PICKAXE);
            test.show(begins ? new BlockDamageEvent(hides.player, block, BlockFace.UP, with, false) : new BlockDamageAbortEvent(hides.player, block, with));
        }

        /** Something lies right in front of it, and they are somewhere else. @param leaves or they pick it up at once */
        void throwsAway(boolean leaves) {
            if (!every(3)) return;
            if (!leaves) thrown.forEach(Entity::remove);
            Location at = near(0, 7);
            Item item = at.getWorld().dropItem(at, new ItemStack(Material.STICK));
            test.brings(item);
            thrown.add(item);
            test.show(new PlayerDropItemEvent(hides.player, item));
            if (!leaves) item.remove();
        }

        void lights() {
            if (now > 0) return;
            for (int[] at : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) puts(at[0], 0, at[1], Material.TORCH);
        }

        void walls() {
            if (now == 0) room(this);
        }

        /** An open door right in front of it, and they are somewhere else. */
        void door() {
            Location at = near(0, 7);
            test.build(hides, at.getBlockX(), at.getBlockY(), at.getBlockZ(), Material.OAK_DOOR.createBlockData("[open=true]"));
            makes(GameEvent.BLOCK_OPEN, at);
        }

        /** They are right below it, in a cave of their own. */
        void cellar() {
            Location at = ground(mode.giant().at()).subtract(0, 14, 0);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) for (int up = 0; up < 3; up++) test.dig(hides, at.getBlockX() + dx, at.getBlockY() + up, at.getBlockZ() + dz);
            }
            hides.at(at);
        }

        /** Two blocks wide between two walls, and they walk from one end to the other and back. */
        void corridor() {
            int half = 12;
            if (now == 0) {
                for (int dz = -half; dz <= half; dz++) {
                    for (int dx = -1; dx <= 2; dx++) {
                        puts(dx, -1, dz, Material.STONE_BRICKS);
                        for (int up = 0; up < 3; up++) {
                            if (dx < 0 || dx > 1) puts(dx, up, dz, Material.STONE_BRICKS);
                            else test.dig(hides, x + dx, y + up, z + dz);
                        }
                    }
                }
            }
            double way = now * WALKS / SECOND % (4 * half), at = way < 2 * half ? way - half : 3 * half - way;
            hides.at(place(0.5, 0, at));
        }

        /** Hits it from where they stand, whenever it does not care about them. */
        void hits() {
            if (!every(1) || clue(hides) != null) return;
            LivingEntity body = mode.giant().mob();
            if (body != null) hit(body);
        }

        @SuppressWarnings("removal") // the game makes them in another way, but nobody else can
        private void hit(LivingEntity body) {
            test.show(new EntityDamageByEntityEvent(hides.player, Objects.requireNonNull(body), DamageCause.ENTITY_ATTACK, DamageSource.builder(DamageType.PLAYER_ATTACK).build(), 1.0));
        }
    }
}
