package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.HitMath;
import com.blockforge.chaoscraft.api.rig.Part;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a structure with block displays. Every display sits at the attack's origin and is placed
 * purely by its transformation, so the client can move the whole structure smoothly.
 * The boxes drawn are the same boxes that are hit tested.
 */
final class RigRenderer {
    private static final Map<String, BlockData> BLOCKS = new HashMap<>();

    private final BlockDisplay[] displays;
    private final Vector3f[] translations;
    private final Quaternionf[] rotations;
    private final Vector3f[] scales;

    RigRenderer(Location origin, List<Bone> bones, List<HitMath.Box> boxes, float heading,
                List<String> tags, List<Entity> track) {
        List<Part> parts = new ArrayList<>();
        for (Bone bone : bones) parts.addAll(bone.parts);

        displays = new BlockDisplay[parts.size()];
        translations = new Vector3f[parts.size()];
        rotations = new Quaternionf[parts.size()];
        scales = new Vector3f[parts.size()];

        Location at = origin.clone();
        at.setYaw(0);
        at.setPitch(0);
        Quaternionf turn = new Quaternionf().rotateY(heading);

        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            Vector3f t = new Vector3f();
            Quaternionf r = new Quaternionf();
            Vector3f s = new Vector3f();
            place(boxes.get(i), turn, 1, t, r, s);
            translations[i] = t;
            rotations[i] = r;
            scales[i] = s;

            BlockData data = block(part.block);
            displays[i] = at.getWorld().spawn(at, BlockDisplay.class, display -> {
                display.setPersistent(false);
                display.setBlock(data);
                display.setBrightness(new Display.Brightness(15, 15));
                display.setViewRange(2f);
                display.setTeleportDuration(2);
                for (String tag : tags) display.addScoreboardTag(tag);
                display.setTransformation(new Transformation(t, r, s, new Quaternionf()));
                if (part.glow >= 0) {
                    display.setGlowing(true);
                    display.setGlowColorOverride(Color.fromRGB(part.glow));
                }
            });
            track.add(displays[i]);
        }
    }

    int size() {
        return displays.length;
    }

    /** Moves every display to where its box now is, gliding there over the given number of ticks. */
    void pose(List<HitMath.Box> boxes, float heading, int ticks) {
        draw(boxes, heading, ticks, 1);
    }

    /** Every block sinks to the floor under it and shrinks away. {@link #pose} brings them back up. */
    void fold(List<HitMath.Box> boxes, float heading, int ticks) {
        draw(boxes, heading, ticks, 0);
    }

    private void draw(List<HitMath.Box> boxes, float heading, int ticks, float shown) {
        Quaternionf turn = new Quaternionf().rotateY(heading);
        Vector3f t = new Vector3f();
        Quaternionf r = new Quaternionf();
        Vector3f s = new Vector3f();
        for (int i = 0; i < displays.length; i++) {
            BlockDisplay display = displays[i];
            if (display == null || !display.isValid()) continue;
            place(boxes.get(i), turn, shown, t, r, s);
            // Still hidden: nothing to see, so nothing to send
            if (s.lengthSquared() == 0 && scales[i].lengthSquared() == 0) continue;
            if (t.distanceSquared(translations[i]) < 1e-6f && s.distanceSquared(scales[i]) < 1e-6f
                    && Math.abs(r.dot(rotations[i])) > 0.99999f) {
                continue;
            }
            translations[i].set(t);
            rotations[i].set(r);
            scales[i].set(s);
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(ticks);
            display.setTransformation(new Transformation(new Vector3f(t), new Quaternionf(r), new Vector3f(s),
                    new Quaternionf()));
        }
    }

    /** Carries the whole structure to a new spot; the client glides it there. */
    void move(Location to) {
        Location at = to.clone();
        at.setYaw(0);
        at.setPitch(0);
        for (BlockDisplay display : displays) {
            if (display != null && display.isValid()) display.teleport(at);
        }
    }

    /** Takes the whole structure away without removing it yet. */
    void hide() {
        for (BlockDisplay display : displays) {
            if (display != null && display.isValid()) display.remove();
        }
    }

    /**
     * A display draws a block from 0 to 1, so it is scaled to the box and shifted back by half.
     *
     * @param shown 1 as it is, 0 folded into the floor
     */
    private static void place(HitMath.Box box, Quaternionf turn, float shown, Vector3f translation,
                              Quaternionf rotation, Vector3f scale) {
        rotation.set(turn).mul(box.rot);
        if (box.present) scale.set(box.half).mul(2 * shown);
        else scale.zero();
        turn.transform(translation.set(box.center.x, box.center.y * shown, box.center.z));
        translation.sub(rotation.transform(new Vector3f(scale).mul(0.5f)));
    }

    static BlockData block(String state) {
        return BLOCKS.computeIfAbsent(state, key -> {
            try {
                return Bukkit.createBlockData("minecraft:" + key);
            } catch (IllegalArgumentException e) {
                Bukkit.getLogger().warning("[ChaosCraft] Unknown block in an attack: " + key);
                return Material.IRON_BLOCK.createBlockData();
            }
        });
    }
}
