package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * Battering rams on chains swing across a chained-off yard in a row. There is room to stand between
 * them, but the whole row creeps up and down its frame, so the room moves and you move with it.
 */
public class RamGauntlet extends DodgeScript {
    private static final float SPACING = 3.3f;
    private static final float ARM = 6;
    private static final float HUB = 7;
    private static final float SWING = 0.95f;
    private static final float SLIDE = 2.4f;
    /** Past this the rams are swung too high to reach anyone, so the chain stops short of it. */
    private static final float WIDE = 4.2f;

    private Bone[] rams;
    private Bone frameBone;
    private float period;

    @Override
    protected void build() {
        int count = Math.round(stage.option("rams"));
        rams = new Bone[count];
        period = 44 / stage.speed();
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
        float length = (count - 1) * SPACING + 2 + SLIDE * 2;
        for (float side : new float[]{-6.6f, 6.6f}) {
            for (float end : new float[]{-length / 2, length / 2}) {
                frameBone.add(Part.box("dark_oak_log", side, HUB / 2 + 0.2f, end, 0.6f, HUB + 0.4f, 0.6f).ghost());
            }
            frameBone.add(Part.box("dark_oak_log[axis=z]", side, HUB + 0.5f, 0, 0.6f, 0.6f, length + 0.6f).ghost());
        }
        frameBone.add(Part.box("dark_oak_log[axis=z]", 0, HUB + 0.5f, 0, 0.6f, 0.6f, length + 0.6f).ghost());
        rail(fence(0));
    }

    /** How far either way from the middle you can get. */
    private float reach() {
        return Math.max(3, (rams.length - 1) * SPACING / 2 - 1.5f);
    }

    /** How far the row creeps: never so far that the middle space leaves the yard and you must cross a ram. */
    private float sway() {
        return Math.min(SLIDE, reach() - SPACING / 2 - 0.15f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDE, reach());
    }

    private float zOf(int i) {
        return (i - rams.length / 2) * SPACING;
    }

    private float slide(int t) {
        int since = Math.max(0, t - stage.warn());
        return sway() * smooth(since / 40f) * sin(Math.PI * 2 * since * stage.speed() / 170);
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
        float slide = slide(t);
        for (int i = 0; i < rams.length; i++) {
            float z = zOf(i) + slide;
            Frame.State state = f.bone(rams[i]).at(0, HUB + lift, z).rotZ(angleOf(i, t));
            if (live) state.danger();
            if (live && Math.abs(angleOf(i, t)) < 0.12f && t % 3 == 0) {
                f.sound("entity.player.attack.sweep", 0, 1, z, 2f, 0.5f);
            }
            if (live && Math.abs(angleOf(i, t)) > SWING - 0.02f) f.sound("block.chain.step", 0, 5, z, 2f, 0.6f);
            if (live && t % 6 == 0) f.dust(0xFF8800, 0, 0.15f, z, 6, 0.3f, 1.1f);
        }
        if (t == 0) f.sound("block.wooden_door.close", 0, 4, 0, 3f, 0.5f);
        if (t == stage.warn()) f.sound("block.chain.break", 0, 5, 0, 3f, 0.5f);
        if (live && t % 20 == 0) f.sound("block.grindstone.use", 0, HUB, 0, 2f, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }

    @Override
    public Coach coach(int t, Actor me) {
        // The nearest space between two rams that is still inside the yard, a moment from now
        float slide = slide(t + 1);
        float best = me.pos.z;
        float bestDistance = Float.MAX_VALUE;
        // The room past the two end rams counts too, which is all there is when there are only a few
        for (int i = -1; i < rams.length; i++) {
            float gap = zOf(i) + SPACING / 2 + slide;
            if (Math.abs(gap) > reach()) continue;
            if (Math.abs(gap - me.pos.z) < bestDistance) {
                bestDistance = Math.abs(gap - me.pos.z);
                best = gap;
            }
        }
        return Coach.run(me.pos.x, best, "Stay between two rams and move with them");
    }
}
