package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The falling dream, backwards. A drum sends ripples you have to leap, and wherever your feet come
 * down the floor grows a mouth. Land, and be somewhere else.
 */
final class LookBeforeYouLand extends Omen {
    private static final float YARD = 9;
    private static final float DRUM = 10.5f;
    private static final int SHUT = 22;

    private record Mouth(float x, float z, int at) {}

    private final List<Mouth> mouths = new ArrayList<>();
    private final Map<UUID, Boolean> airborne = new HashMap<>();
    private final List<Integer> beats = new ArrayList<>();
    private Bone drum, skin, sticks;
    private Bone[] lips;
    private int end, sent;
    private float size;

    @Override
    protected void build() {
        int count = count("beats");
        int gap = timed(stage.option("gap-ticks") * (fear().worst() >= 3 ? 0.85f : 1), 32);
        int doubles = count("doubles");
        size = stage.option("mouth-size") * big();
        hold(Fence.circle(0, 0, YARD));

        int at = Math.max(stage.warn(), 20);
        int doubled = 0;
        for (int i = 0; i < count; i++) {
            beats.add(at);
            // Every other beat may come twice, a hop apart
            if (i % 2 == 1 && doubled < doubles) {
                beats.add(at + 18);
                doubled++;
                at += 18;
            }
            at += gap;
        }
        end = at + 30;

        drum = bone();
        box(drum, "red_concrete", 0, 1.1f, 0, 3.0f, 2.0f, 3.0f);
        box(drum, "gold_block", 0, 2.15f, 0, 3.2f, 0.2f, 3.2f);
        box(drum, "gold_block", 0, 0.15f, 0, 3.2f, 0.2f, 3.2f);
        for (int i = -1; i <= 1; i++) beam(drum, "white_wool", i - 0.5f, 0.3f, -1.53f, i, 2.0f, -1.53f, 0.12f);
        skin = bone();
        box(skin, "bone_block", 0, 0, 0, 2.8f, 0.14f, 2.8f);
        sticks = bone();
        for (int side = -1; side <= 1; side += 2) {
            beam(sticks, "stripped_oak_log", side * 2.2f, 0, 0.6f, side * 0.6f, 0, -0.3f, 0.2f);
            box(sticks, "black_wool", side * 0.55f, 0, -0.33f, 0.5f, 0.5f, 0.5f);
        }
        lips = bones(8);
        for (Bone mouth : lips) {
            box(mouth, "black_concrete", 0, 0.02f, 0, 1.8f, 0.04f, 1.8f);
            for (int i = 0; i < 10; i++) {
                float a = TAU * i / 10;
                beam(mouth, "bone_block", sin(a) * 1.0f, 0, cos(a) * 1.0f, sin(a) * 0.55f, 0.7f, cos(a) * 0.55f, 0.2f);
            }
        }
    }

    @Override
    public int duration() {
        return end;
    }

    @Override
    protected void step(int t, Frame f) {
        if (sent < beats.size() && t == beats.get(sent)) {
            // From the drum's feet out across the whole floor
            Waves.send(threats, 0, DRUM, t + 1, DRUM + YARD + 0.5f);
            f.sound("block.note_block.basedrum", 0, 2, DRUM, 4f, 0.5f);
            f.sound("entity.generic.explode", 0, 2, DRUM, 1.5f, 1.8f);
            sent++;
        }
        for (Actor actor : stage.actors) {
            boolean up = actor.air > 0.05f;
            boolean was = airborne.getOrDefault(actor.id, false);
            airborne.put(actor.id, up);
            if (was && !up && sent > 0 && t + SHUT + 8 < end) {
                threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, size, 0, 2.4f), t + SHUT, 6);
                mouths.add(new Mouth(actor.pos.x, actor.pos.z, t + SHUT));
                f.sound("block.sculk_shrieker.shriek", actor.pos.x, 0, actor.pos.z, 1f, 1.8f);
            }
        }
        if (t == end - 14) fear().sootheAll();
        scene(t, f);
    }

    private void scene(int t, Frame f) {
        float rise = smooth(t / 20f);
        float y = -3 * (1 - rise);
        put(f, drum, 0, y, DRUM + 0.6f);
        int until = sent < beats.size() ? beats.get(sent) - t : 100;
        int since = sent > 0 ? t - beats.get(sent - 1) : 100;
        put(f, skin, 0, y + 2.3f - (since < 4 ? 0.25f * (4 - since) / 4 : 0), DRUM + 0.6f);
        float lift = until < 14 ? smooth((14 - until) / 10f) * 1.6f : 0;
        put(f, sticks, 0, y + 2.6f + lift, DRUM + 0.6f);
        mouths.removeIf(mouth -> t > mouth.at() + 10);
        int shown = 0;
        for (Mouth mouth : mouths) {
            if (shown >= lips.length) break;
            int age = t - mouth.at();
            float open = age < 0 ? Math.min(1, (age + SHUT) / 10f) : 1;
            put(f, lips[shown], mouth.x(), age > 6 ? -(age - 6) * 0.3f : 0, mouth.z())
                    .scale(size / 1.1f * open, age < -6 ? 0.35f : age < 0 ? 0.35f + (age + 6) * 0.18f : 1.4f,
                            size / 1.1f * open);
            shown++;
            if (age == 0) f.sound("entity.evoker_fangs.attack", mouth.x(), 0, mouth.z(), 3f, 0.8f);
        }
        while (shown < lips.length) hide(f, lips[shown++]);
        Waves.draw(f, threats.at(t), 0xFFC040);
    }
}
