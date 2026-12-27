package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** Battering rams on chains swing across in a row. There is room to stand between them. */
public class RamGauntlet extends DodgeScript {
    private static final float SPACING = 3.3f;
    private static final float ARM = 6;
    private static final float HUB = 7;
    private static final float SWING = 0.95f;

    private Bone[] rams;
    private Bone frameBone;
    private float period;

    @Override
    protected void build() {
        int count = Math.round(stage.option("rams"));
        rams = new Bone[count];
        period = 48 / stage.speed();
        for (int i = 0; i < count; i++) {
            Bone ram = bone();
            ram.add(Part.box("stripped_dark_oak_log[axis=x]", 0, -ARM, 0, 2.8f, 1.3f, 1.5f));
            ram.add(Part.box("iron_block", 1.55f, -ARM, 0, 0.45f, 1.45f, 1.65f));
            ram.add(Part.box("iron_block", -1.55f, -ARM, 0, 0.45f, 1.45f, 1.65f));
            ram.add(Part.box("netherite_block", 0, -ARM, 0, 0.3f, 1.4f, 1.6f).ghost());
            ram.addAll(Shapes.chain(new Vector3f(0.9f, -ARM + 0.6f, 0), new Vector3f(0, 0, 0), 0.2f));
            ram.addAll(Shapes.chain(new Vector3f(-0.9f, -ARM + 0.6f, 0), new Vector3f(0, 0, 0), 0.2f));
            ram.parts.subList(1, ram.parts.size()).stream()
                    .filter(part -> part.block.startsWith("iron_chain")).forEach(Part::ghost);
            rams[i] = ram;
        }
        frameBone = bone();
        float length = (count - 1) * SPACING + 2;
        for (float side : new float[]{-6.2f, 6.2f}) {
            for (float end : new float[]{-length / 2, length / 2}) {
                frameBone.add(Part.box("dark_oak_log", side, HUB / 2 + 0.2f, end, 0.6f, HUB + 0.4f, 0.6f).ghost());
            }
            frameBone.add(Part.box("dark_oak_log[axis=z]", side, HUB + 0.5f, 0, 0.6f, 0.6f, length + 0.6f).ghost());
        }
        frameBone.add(Part.box("dark_oak_log[axis=z]", 0, HUB + 0.5f, 0, 0.6f, 0.6f, length + 0.6f).ghost());
        for (int i = 0; i < count; i++) {
            frameBone.add(Part.box("dark_oak_log[axis=x]", 0, HUB + 0.5f, zOf(i), 13f, 0.4f, 0.4f).ghost());
            frameBone.add(Part.box("orange_stained_glass", 0, 0.04f, zOf(i), 11f, 0.06f, 1.5f).ghost());
        }
    }

    private float zOf(int i) {
        return (i - rams.length / 2) * SPACING;
    }

    private float angleOf(int i, int t) {
        float side = i % 2 == 0 ? 1 : -1;
        return side * SWING * cos(Math.PI * 2 * Math.max(0, t - stage.warn()) / period);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 6;
    }

    @Override
    protected void frame(int t, Frame f) {
        float drop = smooth(t / (stage.warn() * 0.6f));
        float lift = 10 * (1 - drop);
        f.bone(frameBone).at(0, lift, 0);
        boolean live = t >= stage.warn() && t < duration() - 6;
        for (int i = 0; i < rams.length; i++) {
            Frame.State state = f.bone(rams[i]).at(0, HUB + lift, zOf(i)).rotZ(angleOf(i, t));
            if (live) state.danger();
            if (live && Math.abs(angleOf(i, t)) < 0.12f && t % 3 == 0) {
                f.sound("entity.player.attack.sweep", 0, 1, zOf(i), 2f, 0.5f);
            }
            if (live && Math.abs(angleOf(i, t)) > SWING - 0.02f) f.sound("block.chain.step", 0, 5, zOf(i), 2f, 0.6f);
        }
        if (t == 0) f.sound("block.wooden_door.close", 0, 4, 0, 3f, 0.5f);
        if (t == stage.warn()) f.sound("block.chain.break", 0, 5, 0, 3f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Halfway between the two rams nearest to where you are
        float nearest = Math.round((me.pos.z / SPACING) - 0.5f) + 0.5f;
        return Coach.run(me.pos.x, nearest * SPACING, "Stand in the space between two rams");
    }
}
