package com.blockforge.chaoscraft.modes.daybreak;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Orientable;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Writes down what one attack looks like while it goes on: where its displays are, what it does to the land, and its
 * particles. The panel's 3D view plays it. Displays glide in a player's game, so what is written down is where they
 * would be seen, and not where the server has put them.
 */
final class SunFilm {
    /** Every so many ticks a picture. */
    static final int EVERY = 2;
    private static final int MOST_DOTS = 90;
    private static final double SEEN = 60;

    /** Something that moves smoothly from one value to the next. */
    private abstract static class Glide<T> {
        private T from, to;
        private int since, lasts;
        T now;

        void step(T wanted, int tick, int delay, int ticks) {
            if (to == null) {
                now = from = to = wanted;
            } else if (!to.equals(wanted)) {
                from = now;
                to = wanted;
                since = tick + delay;
                lasts = ticks;
            }
            double share = lasts <= 0 ? 1 : Math.clamp((double) (tick - since + 1) / lasts, 0, 1);
            now = share >= 1 ? to : between(from, to, (float) share);
        }

        abstract T between(T from, T to, float share);
    }

    private record Shape(Vector3f move, Quaternionf turn, Vector3f size) {}

    /** One display, or whatever else can be seen of an attack. */
    private static final class Reel {
        private final int bone;
        private final String look;
        private final Glide<Vector3f> place = new Glide<>() {
            @Override
            Vector3f between(Vector3f from, Vector3f to, float share) {
                return from.lerp(to, share, new Vector3f());
            }
        };
        private final Glide<Shape> shape = new Glide<>() {
            @Override
            Shape between(Shape from, Shape to, float share) {
                return new Shape(from.move.lerp(to.move, share, new Vector3f()), from.turn.slerp(to.turn, share, new Quaternionf()),
                        from.size.lerp(to.size, share, new Vector3f()));
            }
        };
        private JsonArray last;

        private Reel(int bone, String look) {
            this.bone = bone;
            this.look = look;
        }
    }

    private final Location origin;
    private final Land land;
    private final World air;
    private final JsonArray bones = new JsonArray(), frames = new JsonArray(), hitTicks = new JsonArray();
    private final Map<UUID, Reel> reels = new HashMap<>();
    private final Map<String, Integer> palette = new LinkedHashMap<>();
    private final Map<Long, Integer> cracks = new HashMap<>();

    // What has happened since the last picture
    private final List<JsonArray> dots = new ArrayList<>();
    private int dotsSeen;
    private final Map<Long, Integer> changed = new LinkedHashMap<>();
    private boolean hurt;
    private String words = "";
    private int tick;

    /** @param origin the corner of the middle block of the stage, right over its ground */
    SunFilm(Location origin, Land land) {
        this.origin = origin;
        this.land = land;
        World world = land.world;
        this.air = (World) Proxy.newProxyInstance(SunFilm.class.getClassLoader(), new Class<?>[]{World.class}, (self, method, args) -> {
            if (method.getName().equals("spawnParticle")) particle(args);
            try {
                return method.invoke(world, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        });
    }

    /** The world, for whoever sends particles into it. */
    World air() {
        return air;
    }

    /** Somebody was hurt. */
    void hit() {
        if (!hurt) hitTicks.add(tick);
        hurt = true;
    }

    // ---- What there is to see ----

    /** Notes particles, however they were sent. */
    void particle(Object[] args) {
        if (args == null || args.length < 3 || !(args[0] instanceof Particle particle)) return;
        double x, y, z;
        int at;
        if (args[1] instanceof Location place) {
            x = place.getX();
            y = place.getY();
            z = place.getZ();
            at = 2;
        } else if (args[1] instanceof Double px && args.length > 4) {
            x = px;
            y = (double) args[2];
            z = (double) args[3];
            at = 4;
        } else {
            return;
        }
        int count = args[at] instanceof Integer many ? many : 1;
        double spread = 0;
        for (int i = at + 1; i <= at + 3 && i < args.length; i++) {
            // With no count these are a direction
            if (count > 0 && args[i] instanceof Double wide) spread = Math.max(spread, wide);
        }
        int color = colorOf(particle);
        for (Object arg : args) {
            if (arg instanceof Particle.DustOptions dust) color = dust.getColor().asRGB();
            else if (arg instanceof Color plain) color = plain.asRGB();
            else if (arg instanceof BlockData) color = 0x8A7F74;
        }
        boolean big = particle == Particle.EXPLOSION || particle == Particle.EXPLOSION_EMITTER;
        dot(x, y, z, big ? particle == Particle.EXPLOSION ? 0.8 : 2 : spread, color, big ? 24 : Math.max(1, count));
    }

    private void dot(double x, double y, double z, double spread, int color, int count) {
        x -= origin.getX();
        y -= origin.getY();
        z -= origin.getZ();
        if (Math.abs(x) > SEEN || Math.abs(z) > SEEN || y > SEEN || y < -12) return;
        JsonArray dot = numbers(100, x, y, z, Math.min(2, spread));
        dot.add(color);
        dot.add(Math.min(24, count));
        // When there are too many, each has the same chance to be in the picture
        dotsSeen++;
        if (dots.size() < MOST_DOTS) dots.add(dot);
        else if (Math.random() * dotsSeen < MOST_DOTS) dots.set((int) (Math.random() * MOST_DOTS), dot);
    }

    private static int colorOf(Particle particle) {
        String name = particle.name();
        if (name.contains("SMOKE") && !name.contains("WHITE") || name.contains("ASH")) return 0x6A6460;
        if (name.contains("CLOUD") || name.contains("WHITE_SMOKE")) return 0xD8D8D8;
        if (name.contains("EXPLOSION") || name.contains("FLASH")) return 0xFFE9C0;
        if (name.contains("FLAME") || name.contains("LAVA")) return 0xFF7A1A;
        return 0xFFE8B0;
    }

    /** A block has become something else. */
    void block(BlockPos pos, BlockState now) {
        int x = pos.getX() - origin.getBlockX(), y = pos.getY() - origin.getBlockY(), z = pos.getZ() - origin.getBlockZ();
        changed.put(HeatMap.pack(x, y, z), now.isAir() ? 0 : look(now));
        cracks.remove(HeatMap.pack(pos.getX(), pos.getY(), pos.getZ()));
        if (now.isAir()) dot(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0.35, 0x7D736A, 3);
    }

    /** The number of a kind of block in this film, from 1 on. */
    int look(BlockState state) {
        String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN)) name += "[open]";
        return palette.computeIfAbsent(name, n -> palette.size() + 1);
    }

    // ---- Each tick ----

    /**
     * Notes one tick, after everything has moved.
     *
     * @param feet  where the stand-in is
     * @param yaw   where it looks, in radians
     * @param night the sky is dark
     */
    void tick(Location feet, double yaw, boolean night) {
        Set<UUID> here = new HashSet<>();
        words = "";
        Map<Integer, JsonArray> states = new HashMap<>();
        for (Entity entity : land.world.getNearbyEntities(origin, SEEN, SEEN, SEEN)) {
            if (!entity.isValid() || entity.getScoreboardTags().contains("chaoscraft_debug_label")) continue;
            if (entity instanceof TextDisplay sign) {
                words = PlainTextComponentSerializer.plainText().serialize(sign.text());
                continue;
            }
            JsonArray state = state(entity);
            if (state == null) continue;
            here.add(entity.getUniqueId());
            states.put(reels.get(entity.getUniqueId()).bone, state);
        }
        for (Iterator<Map.Entry<UUID, Reel>> all = reels.entrySet().iterator(); all.hasNext(); ) {
            var entry = all.next();
            if (here.contains(entry.getKey())) continue;
            Reel gone = entry.getValue();
            if (gone.look.equals(ROCKET) && gone.place.now != null) {
                Vector3f at = gone.place.now;
                dot(origin.getX() + at.x, origin.getY() + at.y, origin.getZ() + at.z, 1.4, 0xFFC94A, 24);
            }
            all.remove();
        }
        if (tick % EVERY == 0) picture(states, feet, yaw, night);
        tick++;
    }

    private static final String ROCKET = "*fff0b0";

    /** Where something is seen, or null when it is nothing to look at. */
    private JsonArray state(Entity entity) {
        String look;
        float half = 0.5f, middle = 0.5f;
        if (entity instanceof BlockDisplay block) {
            BlockData data = block.getBlock();
            look = data.getMaterial().getKey().getKey() + (data instanceof Orientable turned ? "[axis=" + turned.getAxis().name().toLowerCase(java.util.Locale.ROOT) + "]" : "");
        } else if (entity instanceof ItemDisplay item) {
            Material what = item.getItemStack().getType();
            look = what == Material.FIRE_CHARGE ? "*ff9a2e" : what.isBlock() ? what.getKey().getKey() : "*ffc94a";
            half = 0.25f;
            middle = 0;
        } else if (entity instanceof Firework && entity.getScoreboardTags().contains(SunAttack.ROCKET)) {
            look = ROCKET;
            half = 0.14f;
            middle = 0;
        } else {
            return null;
        }
        Reel reel = reels.get(entity.getUniqueId());
        if (reel == null || !reel.look.equals(look)) {
            reels.put(entity.getUniqueId(), reel = new Reel(bones.size(), look));
            JsonObject part = new JsonObject();
            part.addProperty("b", look);
            part.add("c", numbers(1000, middle, middle, middle));
            part.add("h", numbers(1000, half, half, half));
            part.add("q", numbers(1, 0, 0, 0, 1));
            JsonArray bone = new JsonArray();
            bone.add(part);
            bones.add(bone);
        }
        Location at = entity.getLocation();
        Vector3f place = new Vector3f((float) (at.getX() - origin.getX()), (float) (at.getY() - origin.getY()), (float) (at.getZ() - origin.getZ()));
        if (!(entity instanceof Display display)) {
            reel.place.step(place, tick, 0, 1);
            dot(at.getX(), at.getY(), at.getZ(), 0.1, 0xFFC94A, 2);
            Vector3f now = reel.place.now;
            return numbers(100, now.x, now.y, now.z, 0, 0, 0, 1, 1, 1, 1);
        }
        reel.place.step(place, tick, 0, display.getTeleportDuration());
        Transformation form = display.getTransformation();
        reel.shape.step(new Shape(form.getTranslation(), form.getLeftRotation(), form.getScale()), tick,
                Math.max(0, display.getInterpolationDelay()), display.getInterpolationDuration());
        Shape shape = reel.shape.now;
        if (display.getViewRange() <= 0 || Math.max(shape.size.x, Math.max(shape.size.y, shape.size.z)) < 0.01f) return new JsonArray();
        Quaternionf facing = new Quaternionf().rotationYXZ((float) Math.toRadians(-at.getYaw()), (float) Math.toRadians(at.getPitch()), 0);
        Vector3f now = facing.transform(new Vector3f(shape.move)).add(reel.place.now);
        Quaternionf turn = facing.mul(shape.turn, new Quaternionf());
        return numbers(1000, now.x, now.y, now.z, turn.x, turn.y, turn.z, turn.w, shape.size.x, shape.size.y, shape.size.z);
    }

    private void picture(Map<Integer, JsonArray> states, Location feet, double yaw, boolean night) {
        JsonObject frame = new JsonObject();
        JsonArray all = new JsonArray();
        Map<Integer, Reel> byBone = new HashMap<>();
        reels.values().forEach(reel -> byBone.put(reel.bone, reel));
        for (int i = 0; i < bones.size(); i++) {
            JsonArray state = states.get(i);
            Reel reel = byBone.get(i);
            if (state == null || state.isEmpty() || reel == null) {
                all.add(0);
                if (reel != null) reel.last = null;
            } else if (state.equals(reel.last)) {
                // As in the picture before
                all.add(1);
            } else {
                all.add(state);
                reel.last = state;
            }
        }
        frame.add("b", all);

        JsonArray who = numbers(100, feet.getX() - origin.getX(), feet.getY() - origin.getY(), feet.getZ() - origin.getZ(), 0, hurt ? 1 : 0, yaw);
        JsonArray actors = new JsonArray();
        actors.add(who);
        frame.add("a", actors);
        hurt = false;

        if (!dots.isEmpty()) {
            JsonArray list = new JsonArray();
            dots.forEach(list::add);
            frame.add("d", list);
            dots.clear();
            dotsSeen = 0;
        }
        if (!changed.isEmpty()) {
            frame.add("l", blocks(changed));
            changed.clear();
        }
        Map<Long, Integer> hot = new LinkedHashMap<>();
        Map<Long, Integer> now = new HashMap<>();
        hotBlocks(now);
        now.forEach((place, stage) -> {
            if (!stage.equals(cracks.get(place))) hot.put(moved(place), stage + 1);
        });
        cracks.keySet().stream().filter(place -> !now.containsKey(place)).forEach(place -> hot.put(moved(place), 0));
        cracks.clear();
        cracks.putAll(now);
        if (!hot.isEmpty()) frame.add("c", blocks(hot));
        if (!words.isEmpty()) frame.addProperty("t", words);
        if (night) frame.addProperty("n", 1);
        frames.add(frame);
    }

    /** What is cracked now, and how far. */
    private void hotBlocks(Map<Long, Integer> into) {
        if (heat == null) return;
        for (HeatMap.Hot block : heat.hot()) {
            if (block.stage() >= 0) into.put(HeatMap.pack(block.x, block.y, block.z), block.stage());
        }
    }

    private HeatMap heat;

    /** Whose cracks are shown. */
    void heat(HeatMap heat) {
        this.heat = heat;
    }

    private long moved(long place) {
        return HeatMap.pack(HeatMap.unpackX(place) - origin.getBlockX(), HeatMap.unpackY(place) - origin.getBlockY(), HeatMap.unpackZ(place) - origin.getBlockZ());
    }

    private static JsonArray blocks(Map<Long, Integer> blocks) {
        JsonArray list = new JsonArray();
        blocks.forEach((place, what) -> list.add(numbers(1, HeatMap.unpackX(place), HeatMap.unpackY(place), HeatMap.unpackZ(place), what)));
        return list;
    }

    // ---- The whole film ----

    int ticks() {
        return tick;
    }

    /**
     * @param half   how far the stage goes from its middle
     * @param layers what it is made of, from the top
     * @param house  what stands on it, by place and look
     * @param inside the stand-in is in the house, so its walls should be seen through
     * @param sun    the way to the sun
     */
    JsonObject cut(int half, List<Integer> layers, Map<Long, Integer> house, boolean inside, org.bukkit.util.Vector sun) {
        JsonObject stage = new JsonObject();
        stage.addProperty("half", half);
        JsonArray under = new JsonArray();
        layers.forEach(under::add);
        stage.add("layers", under);
        stage.add("house", blocks(house));
        stage.addProperty("inside", inside);
        JsonArray names = new JsonArray();
        palette.keySet().forEach(names::add);
        stage.add("palette", names);

        JsonObject film = new JsonObject();
        film.addProperty("film", true);
        film.addProperty("every", EVERY);
        film.addProperty("ticks", frames.size() * EVERY);
        film.addProperty("warn", 0);
        film.add("sun", numbers(1000, sun.getX(), sun.getY(), sun.getZ()));
        film.add("land", stage);
        film.add("bones", bones);
        film.add("frames", frames);
        film.add("hitTicks", hitTicks);
        return film;
    }

    /** Numbers with so many parts of one, and whole ones without a dot, to keep the file small. */
    private static JsonArray numbers(int parts, double... values) {
        JsonArray array = new JsonArray(values.length);
        for (double value : values) {
            double rounded = (double) Math.round(value * parts) / parts;
            if (rounded == Math.rint(rounded)) array.add((long) rounded);
            else array.add(rounded);
        }
        return array;
    }

    /** Is there anything to see in it? */
    static boolean isEmpty(JsonObject film) {
        for (JsonElement frame : film.getAsJsonArray("frames")) {
            JsonObject one = frame.getAsJsonObject();
            if (one.has("d") || one.has("l") || one.has("n") || !one.getAsJsonArray("b").isEmpty()) return false;
        }
        return true;
    }
}
