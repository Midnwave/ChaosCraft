package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A narrow causeway over black water, and the drowned things sliding down it. A barnacled mast rolls at
 * your shins, a chain gate hangs at your head. There is no room to step aside. Some stop short, then surge.
 */
final class DrownedCauseway extends Snap {
    private static final float FROM = 11, HELD = 4.5f, END = -6;
    private static final int HOLD = 11;

    private static final class Thing {
        int out;
        boolean high, stops;
        Bone bone;
    }

    private Thing[] things;
    private float v;
    private Bone way;

    @Override
    protected void build() {
        v = clamp(0.4f * stage.speed(), 0.3f, 0.62f);
        int count = Math.round(stage.option("things"));
        int gap = beat(stage.option("gap-ticks"), 18);
        float chance = stage.option("feint-chance");
        things = new Thing[count];
        int arrive = stage.warn() + Math.round(FROM / v);
        for (int i = 0; i < count; i++) {
            Thing thing = new Thing();
            thing.high = i > 0 && stage.random.nextBoolean() || i == 1;
            thing.stops = i > 1 && stage.random.nextFloat() < chance;
            if (i > 0) arrive += gap + (thing.stops ? HOLD : 0) + stage.random.nextInt(5);
            thing.out = arrive - Math.round(FROM / v) - (thing.stops ? HOLD : 0);
            things[i] = thing;
            thing.bone = bone();
            if (thing.high) gate(thing.bone);
            else mast(thing.bone);
            Thing held = thing;
            int life = Math.round((FROM - END) / v) + (thing.stops ? HOLD : 0);
            sweep(thing.out, thing.out, life, null, t -> thing(held, t));
        }
        way = bone();
        for (int k = 0; k < 15; k++) {
            String block = k % 4 == 1 ? "mossy_stone_bricks" : k % 5 == 3 ? "cracked_stone_bricks" : "stone_bricks";
            way.add(box(block, 0, -0.05f, -5 + k * 1.15f, 2.3f, 0.16f, 1.13f));
        }
        for (int side = -1; side <= 1; side += 2) {
            way.add(box("blue_stained_glass", side * 2.3f, 0, 2.5f, 2.2f, 0.06f, 17));
            for (int k = 0; k < 4; k++) {
                way.add(box("polished_blackstone", side * 1.25f, 0.3f, -3 + k * 4.2f, 0.2f, 0.6f, 0.2f));
                way.add(box("soul_lantern", side * 1.25f, 0.78f, -3 + k * 4.2f, 0.34f, 0.36f, 0.34f));
            }
        }
        way.add(box("deepslate_tiles", -1.9f, 1.6f, FROM, 0.7f, 3.2f, 0.7f));
        way.add(box("deepslate_tiles", 1.9f, 1.6f, FROM, 0.7f, 3.2f, 0.7f));
        way.add(box("deepslate_tiles", 0, 3.4f, FROM, 4.5f, 0.5f, 0.8f));
        rail(fence(0));
    }

    private void mast(Bone bone) {
        bone.add(box("stripped_dark_oak_log[axis=x]", 0, 0, 0, 3.2f, 0.34f, 0.34f));
        for (int k = -1; k <= 1; k++) {
            bone.add(box("dead_brain_coral_block", k * 1.05f, 0, 0, 0.3f, 0.44f, 0.44f).rotX(0.7 + k));
            bone.add(box("iron_block", k * 1.05f + 0.5f, 0, 0, 0.12f, 0.5f, 0.12f).rotX(0.4));
        }
    }

    private void gate(Bone bone) {
        bone.add(box("oxidized_copper", 0, 0.45f, 0, 3.4f, 0.24f, 0.3f));
        for (int side = -1; side <= 1; side += 2) bone.add(box("dark_prismarine", side * 1.75f, -0.5f, 0, 0.3f, 2.9f, 0.3f));
        for (int k = 0; k < 5; k++) {
            float x = -1.2f + k * 0.6f;
            bone.add(box("iron_chain[axis=y]", x, 0.14f, 0, 0.4f, 0.5f, 0.4f));
            bone.add(box("prismarine_bricks", x, -0.16f, 0, 0.22f, 0.24f, 0.18f).rotY(0.4));
        }
    }

    private float along(Thing thing, int t) {
        float u = t - thing.out;
        float there = (FROM - HELD) / v;
        if (!thing.stops || u < there) return FROM - v * u;
        return u < there + HOLD ? HELD : HELD - v * (u - there - HOLD);
    }

    private Hit thing(Thing thing, int t) {
        float z = along(thing, t);
        return thing.high ? new Hit.Lane(-1.5f, z, 1.5f, z, 0.45f, 1.55f, 2.5f)
                : new Hit.Lane(-1.5f, z, 1.5f, z, 0.45f, 0, 0.55f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 0.9f, 2.4f);
    }

    @Override
    public int duration() {
        Thing last = things[things.length - 1];
        return last.out + Math.round((FROM - END) / v) + (last.stops ? HOLD : 0) + 6;
    }

    @Override
    protected void play(int t, Frame f) {
        on(f, way).at(0, -3.6f * (1 - smooth(t / 16f)), 0);
        for (Thing thing : things) {
            int life = Math.round((FROM - END) / v) + (thing.stops ? HOLD : 0);
            if (t < thing.out || t >= thing.out + life) continue;
            float z = along(thing, t);
            if (thing.high) on(f, thing.bone).at(0, 1.78f, z);
            else on(f, thing.bone).at(0, 0.3f, z).rotX(-z * 3);
            if (t == thing.out) {
                f.sound(thing.high ? "block.chain.place" : "entity.drowned.ambient_water", 0, 1, z, 2.5f, thing.high ? 0.5f : 0.8f);
            }
            if (t % 3 == 0) {
                f.particle("SPLASH", -1.6f, 0.1f, z, 4, 0.2f);
                f.particle("SPLASH", 1.6f, 0.1f, z, 4, 0.2f);
                dustLine(f, thing.high ? VIOLET : GOLD, -1.4f, thing.high ? 1.65f : 0.2f, z, 1.4f, thing.high ? 1.65f : 0.2f, z, 8);
            }
            if (thing.stops && t == thing.out + Math.round((FROM - HELD) / v)) f.sound("block.anvil.land", 0, 1, z, 1, 0.6f);
            if (thing.stops && t == thing.out + Math.round((FROM - HELD) / v) + HOLD - 3) {
                f.sound("item.trident.riptide_1", 0, 1, z, 2, 1.2f);
            }
        }
    }
}
