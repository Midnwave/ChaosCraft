package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.dodge.ModelHost;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Something of flesh that has grown somewhere and that players can touch. It is a model of ModelEngine, or only a block
 * where that does not have it, so that a night can be played anyway.
 */
final class Growth {
    /** Seconds from one animation to the next. */
    private static final double FADE = 0.08;

    private final Logger log;
    private final Location at;
    private final Interaction touch;
    private ModelHost model;
    private BlockDisplay block;

    /**
     * @param at     the middle of its foot, with the way it faces
     * @param model  what ModelEngine calls it
     * @param plain  the block that is there without that
     * @param width  how wide and how high it is for whoever wants to touch it, in blocks
     * @param middle how far its middle is above its foot
     */
    Growth(BloodNightMode mode, Location at, String tag, String model, Material plain, double width, double height, double middle) {
        // It glows by itself, or nobody would find it at night
        int glows = mode.config().whole(BloodSetting.GROWTHS_GLOW);
        this.log = mode.plugin().getLogger();
        this.at = at.clone();
        this.touch = at.getWorld().spawn(at.clone().add(0, middle - height / 2, 0), Interaction.class, made -> {
            made.setInteractionWidth((float) width);
            made.setInteractionHeight((float) height);
            made.setResponsive(true);
            made.setPersistent(false);
            made.addScoreboardTag(tag);
        });
        if (ModelHost.canShow(model)) {
            try {
                this.model = ModelHost.spawn(at, model, 1, mode.config().whole(BloodSetting.SEEN_FROM));
                this.model.light(glows, glows);
                return;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                log.log(Level.WARNING, "[Blood Night] " + model + " cannot be shown", e);
            }
        }
        double size = Math.min(width, height) * 0.7;
        block = at.getWorld().spawn(at, BlockDisplay.class, made -> {
            made.setBlock(plain.createBlockData());
            made.setTransformation(new Transformation(new Vector3f((float) -size / 2, (float) (middle - size / 2), (float) -size / 2), new AxisAngle4f(),
                    new Vector3f((float) size), new AxisAngle4f()));
            made.setBrightness(new Display.Brightness(glows, glows));
            made.setPersistent(false);
            made.addScoreboardTag(tag);
        });
    }

    void play(String animation) {
        if (model == null) return;
        try {
            model.play(animation, FADE, 1);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            broken(e);
        }
    }

    /** Looks somewhere, if it has anything to look with. */
    void look(float yaw, float pitch) {
        if (model == null) return;
        try {
            model.to(at, yaw, pitch);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            broken(e);
        }
    }

    private void broken(Throwable e) {
        log.log(Level.WARNING, "[Blood Night] Something can no longer be shown", e);
        ModelHost broken = model;
        model = null;
        broken.remove();
    }

    boolean is(Entity what) {
        return touch.equals(what);
    }

    /** Nobody can touch it any more, but it is still there. */
    void leave() {
        touch.remove();
    }

    void remove() {
        touch.remove();
        if (model != null) model.remove();
        if (block != null) block.remove();
        model = null;
        block = null;
    }
}
