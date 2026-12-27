package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A giant dummy naps in the middle of the yard. If it opens an eye, freeze. If it draws a huge breath,
 * it is about to snore, and the snore rolls out along the floor: jump it.
 */
class SleepingDummy extends Lesson {
    private static final float Z = 6f;
    private static final int RING = 30;
    private static final float FROM = 2.5f, TO = 13f;

    private record Nap(boolean peek, int tell, int from, int until) {}

    private final List<Nap> naps = new ArrayList<>();
    private Bone bed, chest, head, shut, open;
    private Bone[][] rings;
    private float speed;

    @Override
    protected void build() {
        int count = Math.round(stage.option("events"));
        speed = Math.max(0.24f, 0.28f * stage.speed());
        int tell = beat(24, 16);
        int stare = beat(stage.option("peek-ticks"), 20);
        List<Boolean> kinds = new ArrayList<>();
        for (int i = 0; i < count; i++) kinds.add(i % 2 == 0);
        Collections.shuffle(kinds, stage.random);
        int at = Math.max(4, stage.warn() - tell);
        for (boolean peek : kinds) {
            int from = at + tell;
            int until = peek ? from + stare + stage.random.nextInt(8) : from + (int) Math.ceil((TO - FROM) / speed);
            naps.add(new Nap(peek, at, from, until));
            at = until + beat(28, 18) + stage.random.nextInt(16);
        }

        bed = bone();
        bed.add(Props.box("spruce_planks", 0, 0.3f, Z, 4.4f, 0.6f, 3f));
        bed.add(Props.box("white_wool", 0, 0.75f, Z, 4.2f, 0.35f, 2.8f));
        bed.add(Props.box("white_wool", -1.6f, 1.1f, Z, 1.1f, 0.4f, 1.8f));
        bed.add(Props.box("stripped_spruce_log", -2.3f, 1.1f, Z, 0.3f, 2.2f, 3.2f));
        bed.add(Props.box("stripped_spruce_log", 2.3f, 0.7f, Z, 0.3f, 1.4f, 3.2f));
        chest = bone();
        chest.add(Props.box("hay_block[axis=x]", 0.3f, 1.45f, Z, 2.2f, 1.1f, 1.5f));
        chest.add(Props.box("light_blue_wool", 0.75f, 1.5f, Z, 2.4f, 1.3f, 2.0f));
        chest.add(Props.box("yellow_wool", 0.75f, 2.2f, Z, 0.45f, 0.1f, 2.02f));
        chest.add(Props.box("yellow_wool", 1.55f, 2.2f, Z, 0.45f, 0.1f, 2.02f));
        chest.add(Props.box("hay_block", -0.3f, 1.4f, Z - 1.25f, 1.8f, 0.45f, 0.45f));
        head = bone();
        head.add(Props.box("carved_pumpkin[facing=north]", -1.6f, 2.0f, Z, 1.5f, 1.5f, 1.5f));
        head.add(Props.box("red_wool", -1.6f, 2.9f, Z, 1.3f, 0.35f, 1.3f));
        head.add(Props.box("red_wool", -2.2f, 3.1f, Z, 0.6f, 0.45f, 0.6f));
        head.add(Props.box("white_wool", -2.6f, 2.95f, Z, 0.4f, 0.4f, 0.4f));
        shut = bone();
        open = bone();
        for (int k = -1; k <= 1; k += 2) {
            shut.add(Props.box("black_concrete", -1.6f + k * 0.35f, 2.2f, Z - 0.79f, 0.45f, 0.1f, 0.06f));
        }
        shut.add(Props.box("orange_concrete", -1.6f, 2.2f, Z - 0.77f, 1.25f, 0.45f, 0.03f));
        open.add(Props.box("black_concrete", -1.25f, 2.2f, Z - 0.79f, 0.45f, 0.1f, 0.06f));
        open.add(Props.box("white_concrete", -1.95f, 2.2f, Z - 0.8f, 0.55f, 0.55f, 0.06f).glow(0xFF3030));
        open.add(Props.box("red_concrete", -1.95f, 2.2f, Z - 0.85f, 0.26f, 0.26f, 0.05f));
        rings = new Bone[naps.size()][];
        for (int n = 0; n < naps.size(); n++) {
            if (naps.get(n).peek()) continue;
            rings[n] = new Bone[RING];
            for (int i = 0; i < RING; i++) {
                rings[n][i] = bone().add(Props.box(i % 2 == 0 ? "white_stained_glass" : "light_blue_stained_glass",
                        0, 0.2f, 0, 0.4f, 0.4f, 1));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, Z, 2.8f, 10);
    }

    @Override
    public int duration() {
        return naps.getLast().until() + 30;
    }

    private float radius(Nap nap, int t) {
        return FROM + (t - nap.from()) * speed;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (Nap nap : naps) {
            if (t < nap.from() || t >= nap.until()) continue;
            if (nap.peek()) return List.of(new Hit.Motion(0, Z, 16));
            return List.of(new Hit.Ring(0, Z, radius(nap, t), 0.4f, 0, 0.5f));
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        float sink = -5 * (1 - rise);
        float swell = 1 + sin(t * 0.08) * 0.04f;
        boolean peeking = false;
        for (int n = 0; n < naps.size(); n++) {
            Nap nap = naps.get(n);
            if (nap.peek()) {
                if (t >= nap.tell() && t < nap.until()) peeking = true;
                if (t == nap.tell()) {
                    f.sound("block.wooden_trapdoor.open", -1.6f, 2, Z, 3f, 0.5f);
                    f.notice("It's waking... freeze!", 0xFF5040);
                }
                if (t == nap.from()) f.sound("block.bell.use", -1.6f, 3, Z, 3f, 1.8f);
                if (t == nap.until()) f.sound("entity.villager.yes", -1.6f, 2, Z, 2f, 0.6f);
                if (t >= nap.from() && t < nap.until() && t % 5 == 0) f.dust(0xFF3030, -1.95f, 2.2f, Z - 1.1f, 3, 0.1f, 1.5f);
                continue;
            }
            if (t >= nap.tell() && t < nap.from()) swell = 1 + 0.45f * smooth((t - nap.tell()) / (float) (nap.from() - nap.tell()));
            if (t == nap.tell()) {
                f.sound("entity.breeze.inhale", 0, 2, Z, 3f, 0.6f);
                f.notice("Big breath... get ready to jump!", 0xFFD040);
            }
            if (t == nap.from()) {
                f.sound("entity.ravager.roar", 0, 2, Z, 2f, 0.5f);
                f.sound("entity.breeze.wind_burst", 0, 1, Z, 3f, 0.6f);
                f.particle("CLOUD", -1.6f, 1.6f, Z - 1, 30, 0.5f);
            }
            float r = t >= nap.from() && t < nap.until() ? radius(nap, t) : 0;
            float length = (float) (Math.PI * 2 * r / RING) * 1.06f;
            for (int i = 0; i < RING; i++) {
                Frame.State state = f.bone(rings[n][i]);
                if (r <= 0) {
                    state.hide();
                    continue;
                }
                double a = Math.PI * 2 * i / RING;
                state.at(cos(a) * r, 0, Z + sin(a) * r).rotY(-a).scale(1, 1, length);
            }
        }
        f.bone(bed).at(0, sink, 0);
        f.bone(chest).at(0, sink - (swell - 1) * 1.2f, 0).scale(1, swell, 1);
        f.bone(head).at(0, sink, 0);
        if (peeking) {
            f.bone(open).at(0, sink, 0);
            hide(f, shut);
        } else {
            f.bone(shut).at(0, sink, 0);
            hide(f, open);
            if (t % 16 == 0) f.particle("SNOWFLAKE", -1.6f, 3.6f, Z, 2, 0.2f);
            if (t % 40 == 0) f.sound("entity.fox.sleep", -1.6f, 2, Z, 2f, 0.6f);
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
