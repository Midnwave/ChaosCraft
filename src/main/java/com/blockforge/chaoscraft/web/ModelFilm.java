package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.api.rig.Frame;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads one of the plugin's own ModelEngine models (.bbmodel) and poses it for the panel's 3D view:
 * every cube becomes a box of its average colour, and the bones follow the animation the script asks
 * for. The maths matches the Blockbench conventions the models are generated with.
 */
final class ModelFilm {
    private static final Map<String, ModelFilm> LOADED = new ConcurrentHashMap<>();

    private record Key(float time, Vector3f value, String how) {}

    private record Animation(float length, boolean loops, Map<String, Map<String, List<Key>>> bones) {}

    private static final class Joint {
        String id;
        Joint parent;
        final Vector3f pivot = new Vector3f();
        final Vector3f rotation = new Vector3f();
        final JsonArray parts = new JsonArray();
        // The pose being worked out
        final Matrix3f turn = new Matrix3f();
        final Vector3f at = new Vector3f();
    }

    private final List<Joint> joints = new ArrayList<>();
    private final Map<String, Animation> animations = new HashMap<>();

    /** Where the plugin keeps its models, by mode. */
    private static final List<String> FOLDERS = List.of("chain/me_attacks", "bluemoon", "corruption", "devilsdream",
            "doom", "fluffy/me_attacks", "fluffy/cats", "fluffy/dogs", "fluffy/squirrels", "freezingice/me_attacks",
            "seer", "tutorial");

    /** The model by its blueprint name, or null when the plugin does not carry it or cannot draw it. */
    static ModelFilm of(String id) {
        return LOADED.computeIfAbsent(id, ModelFilm::load);
    }

    private static ModelFilm load(String id) {
        for (String folder : FOLDERS) {
            try (InputStream in = ModelFilm.class.getResourceAsStream("/models/" + folder + "/" + id + ".bbmodel")) {
                if (in == null) continue;
                return new ModelFilm(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                        .getAsJsonObject());
            } catch (IOException | RuntimeException e) {
                // A model made some other way: the preview just shows the attack without its figure
                java.util.logging.Logger.getLogger("ChaosCraft").warning("Cannot preview the model " + id + ": " + e);
                return null;
            }
        }
        return null;
    }

    private ModelFilm(JsonObject model) throws IOException {
        Map<String, JsonObject> cubes = new HashMap<>();
        for (JsonElement element : model.getAsJsonArray("elements")) {
            cubes.put(element.getAsJsonObject().get("uuid").getAsString(), element.getAsJsonObject());
        }
        List<BufferedImage> textures = new ArrayList<>();
        List<Boolean> glowing = new ArrayList<>();
        for (JsonElement element : model.getAsJsonArray("textures")) {
            JsonObject texture = element.getAsJsonObject();
            String source = texture.get("source").getAsString();
            byte[] png = Base64.getDecoder().decode(source.substring(source.indexOf(',') + 1));
            textures.add(ImageIO.read(new ByteArrayInputStream(png)));
            glowing.add(texture.has("render_mode") && texture.get("render_mode").getAsString().equals("emissive"));
        }
        for (JsonElement element : model.getAsJsonArray("outliner")) {
            read(element.getAsJsonObject(), null, cubes, textures, glowing);
        }
        for (JsonElement element : model.getAsJsonArray("animations")) read(element.getAsJsonObject());
    }

    private void read(JsonObject group, Joint parent, Map<String, JsonObject> cubes, List<BufferedImage> textures,
                      List<Boolean> glowing) {
        Joint joint = new Joint();
        joint.id = group.get("uuid").getAsString();
        joint.parent = parent;
        joint.pivot.set(vector(group, "origin"));
        joint.rotation.set(vector(group, "rotation"));
        joints.add(joint);
        String name = group.get("name").getAsString();
        boolean hidden = name.equals("hitbox") || name.equals("shadow");
        for (JsonElement child : group.getAsJsonArray("children")) {
            if (child.isJsonObject()) read(child.getAsJsonObject(), joint, cubes, textures, glowing);
            else if (!hidden) joint.parts.add(box(cubes.get(child.getAsString()), joint, textures, glowing));
        }
    }

    private void read(JsonObject animation) {
        Map<String, Map<String, List<Key>>> bones = new HashMap<>();
        for (Map.Entry<String, JsonElement> animator : animation.getAsJsonObject("animators").entrySet()) {
            Map<String, List<Key>> channels = new HashMap<>();
            for (JsonElement element : animator.getValue().getAsJsonObject().getAsJsonArray("keyframes")) {
                JsonObject key = element.getAsJsonObject();
                JsonObject point = key.getAsJsonArray("data_points").get(0).getAsJsonObject();
                channels.computeIfAbsent(key.get("channel").getAsString(), c -> new ArrayList<>())
                        .add(new Key(key.get("time").getAsFloat(), new Vector3f(number(point.get("x")),
                                number(point.get("y")), number(point.get("z"))),
                                key.get("interpolation").getAsString()));
            }
            channels.values().forEach(keys -> keys.sort(Comparator.comparingDouble(Key::time)));
            bones.put(animator.getKey(), channels);
        }
        animations.put(animation.get("name").getAsString(), new Animation(animation.get("length").getAsFloat(),
                animation.get("loop").getAsString().equals("loop"), bones));
    }

    private static float number(JsonElement value) {
        return Float.parseFloat(value.getAsString());
    }

    private static Vector3f vector(JsonObject object, String name) {
        if (!object.has(name)) return new Vector3f();
        JsonArray values = object.getAsJsonArray(name);
        return new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
    }

    private static Matrix3f euler(float x, float y, float z) {
        return new Matrix3f().rotationZYX((float) Math.toRadians(z), (float) Math.toRadians(y),
                (float) Math.toRadians(x));
    }

    /** One cube as a part of the preview, relative to its bone, in blocks. */
    private static JsonObject box(JsonObject cube, Joint joint, List<BufferedImage> textures, List<Boolean> glowing) {
        Vector3f from = vector(cube, "from");
        Vector3f to = vector(cube, "to");
        Vector3f origin = vector(cube, "origin");
        Vector3f rotation = vector(cube, "rotation");
        Matrix3f turn = euler(rotation.x, rotation.y, rotation.z);
        Vector3f centre = turn.transform(new Vector3f(from).add(to).mul(0.5f).sub(origin)).add(origin)
                .sub(joint.pivot).div(16);
        Vector3f half = new Vector3f(to).sub(from).absolute().div(32);
        Quaternionf q = turn.getNormalizedRotation(new Quaternionf());

        long red = 0, green = 0, blue = 0, count = 0, lit = 0;
        for (Map.Entry<String, JsonElement> entry : cube.getAsJsonObject("faces").entrySet()) {
            JsonObject face = entry.getValue().getAsJsonObject();
            if (!face.has("texture") || face.get("texture").isJsonNull()) continue;
            int which = face.get("texture").getAsInt();
            BufferedImage image = textures.get(which);
            JsonArray uv = face.getAsJsonArray("uv");
            int x0 = (int) Math.floor(Math.min(uv.get(0).getAsFloat(), uv.get(2).getAsFloat()));
            int x1 = (int) Math.ceil(Math.max(uv.get(0).getAsFloat(), uv.get(2).getAsFloat()));
            int y0 = (int) Math.floor(Math.min(uv.get(1).getAsFloat(), uv.get(3).getAsFloat()));
            int y1 = (int) Math.ceil(Math.max(uv.get(1).getAsFloat(), uv.get(3).getAsFloat()));
            for (int y = Math.max(0, y0); y < Math.min(image.getHeight(), y1); y++) {
                for (int x = Math.max(0, x0); x < Math.min(image.getWidth(), x1); x++) {
                    int argb = image.getRGB(x, y);
                    if (argb >>> 24 < 10) continue;
                    red += argb >> 16 & 255;
                    green += argb >> 8 & 255;
                    blue += argb & 255;
                    count++;
                    if (glowing.get(which)) lit++;
                }
            }
        }
        long pixels = Math.max(1, count);
        JsonObject part = new JsonObject();
        // "#" is a plain colour, "*" one that glows
        part.addProperty("b", String.format("%s%02x%02x%02x", lit * 2 > pixels ? "*" : "#",
                red / pixels, green / pixels, blue / pixels));
        part.add("c", PreviewBuilder.numbers(centre.x, centre.y, centre.z));
        part.add("h", PreviewBuilder.numbers(half.x, half.y, half.z));
        part.add("q", PreviewBuilder.numbers(q.x, q.y, q.z, q.w));
        part.addProperty("ghost", true);
        return part;
    }

    boolean has(String animation) {
        return animations.containsKey(animation);
    }

    /** The bones that have something to draw, in the order {@link #pose} reports them. */
    List<JsonArray> bones() {
        return joints.stream().filter(j -> !j.parts.isEmpty()).map(j -> j.parts).toList();
    }

    /** Adds where each bone is at one tick: nothing but a 0 for one that is not to be seen. */
    void pose(Frame.Figure figure, int tick, JsonArray states) {
        if (figure == null) {
            for (Joint joint : joints) if (!joint.parts.isEmpty()) states.add(0);
            return;
        }
        Animation animation = animations.get(figure.animation());
        float time = 0;
        if (animation != null) {
            time = Math.max(0, tick - figure.since()) * figure.speed() / 20f;
            time = animation.loops() ? time % animation.length() : Math.min(time, animation.length());
        }
        // The model looks north (-z) in its own space, a heading of 0 here is +z
        Quaternionf facing = new Quaternionf().rotateY(figure.yaw()).rotateY((float) Math.PI);
        float unit = figure.scale() / 16;

        for (Joint joint : joints) {
            Map<String, List<Key>> channels = animation == null ? null : animation.bones().get(joint.id);
            Vector3f turn = sample(channels, "rotation", time, 0);
            Vector3f move = sample(channels, "position", time, 0);
            Vector3f size = sample(channels, "scale", time, 1);
            Matrix3f own = euler(joint.rotation.x - turn.x, joint.rotation.y - turn.y, joint.rotation.z + turn.z)
                    .scale(size.x, size.y, size.z);
            Vector3f local = new Vector3f(joint.pivot);
            if (joint.parent != null) local.sub(joint.parent.pivot);
            local.add(-move.x, move.y, move.z);
            if (joint.parent == null) {
                joint.turn.set(own);
                joint.at.set(local);
            } else {
                joint.parent.turn.mul(own, joint.turn);
                joint.parent.turn.transform(local, joint.at).add(joint.parent.at);
            }
            if (joint.parts.isEmpty()) continue;

            Vector3f scale = joint.turn.getScale(new Vector3f()).mul(figure.scale());
            if (Math.min(scale.x, Math.min(scale.y, scale.z)) < 0.02f) {
                states.add(0);
                continue;
            }
            Vector3f at = facing.transform(new Vector3f(joint.at).mul(unit))
                    .add(figure.x(), figure.y(), figure.z());
            // "Unnormalized" because the matrix still carries the bone's scale
            Quaternionf rot = facing.mul(joint.turn.getUnnormalizedRotation(new Quaternionf()), new Quaternionf());
            states.add(PreviewBuilder.numbers(at.x, at.y, at.z, rot.x, rot.y, rot.z, rot.w,
                    scale.x, scale.y, scale.z));
        }
    }

    private static Vector3f sample(Map<String, List<Key>> channels, String channel, float time, float rest) {
        List<Key> keys = channels == null ? null : channels.get(channel);
        if (keys == null || keys.isEmpty()) return new Vector3f(rest, rest, rest);
        if (time <= keys.getFirst().time()) return keys.getFirst().value();
        if (time >= keys.getLast().time()) return keys.getLast().value();
        int low = 0, high = keys.size() - 1;
        while (high - low > 1) {
            int middle = (low + high) / 2;
            if (keys.get(middle).time() <= time) low = middle;
            else high = middle;
        }
        Key before = keys.get(low), after = keys.get(high);
        if (before.how().equals("step")) return before.value();
        float a = (time - before.time()) / (after.time() - before.time());
        if (before.how().equals("linear") && !after.how().equals("catmullrom")) {
            return new Vector3f(before.value()).lerp(after.value(), a);
        }
        Vector3f p0 = low > 0 ? keys.get(low - 1).value() : before.value();
        Vector3f p3 = high + 1 < keys.size() ? keys.get(high + 1).value() : after.value();
        return catmull(p0, before.value(), after.value(), p3, a);
    }

    private static Vector3f catmull(Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float a) {
        Vector3f out = new Vector3f();
        for (int i = 0; i < 3; i++) {
            float v0 = p0.get(i), v1 = p1.get(i), v2 = p2.get(i), v3 = p3.get(i);
            out.setComponent(i, 0.5f * (2 * v1 + (v2 - v0) * a + (2 * v0 - 5 * v1 + 4 * v2 - v3) * a * a
                    + (3 * v1 - v0 - 3 * v2 + v3) * a * a * a));
        }
        return out;
    }
}
