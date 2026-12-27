package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/** Gumdrops as big as sheds rain down, and the bouncy ones hop on to a second spot. */
public class GumdropRain extends ZoneScript {
    private static final int FALL = 26;

    private record Drop(int from, int lands, float sx, float sy, float sz, float x, float z, int colour) {}

    private final List<Drop> drops = new ArrayList<>();
    private Bone[] gums;
    private int total, made, next;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        total = Math.round(stage.option("drops"));
        next = Math.max(1, stage.warn() - FALL + 6);
        String[] colour = {"red", "lime", "yellow", "magenta", "orange", "light_blue"};
        gums = new Bone[12];
        float r = 1.4f * size;
        for (int i = 0; i < gums.length; i++) {
            gums[i] = bone();
            String glass = colour[i % 6] + "_stained_glass", core = colour[i % 6] + "_concrete";
            FluffyShapes.disc(gums[i], core, 0, 0.3f * size, 0, r * 0.92f, 0.6f * size);
            FluffyShapes.disc(gums[i], core, 0, 0.85f * size, 0, r * 0.75f, 0.55f * size);
            FluffyShapes.disc(gums[i], glass, 0, 1.3f * size, 0, r * 0.55f, 0.4f * size);
            FluffyShapes.disc(gums[i], glass, 0, 1.62f * size, 0, r * 0.3f, 0.3f * size);
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3 + i;
                FluffyShapes.add(gums[i], "white_concrete", (float) Math.sin(a) * r * (0.55f + k % 2 * 0.3f),
                        (1.25f - k % 2 * 0.55f) * size, (float) Math.cos(a) * r * (0.55f + k % 2 * 0.3f), 0.14f, 0.14f, 0.14f);
            }
        }
    }

    private int every() {
        return Math.max(8, Math.round(11 / stage.speed()));
    }

    @Override
    public int duration() {
        return stage.warn() + total * every() + FALL + 40;
    }

    private void drop(int t) {
        Actor prey = stage.actors.get(made % stage.actors.size());
        float x = prey.pos.x, z = prey.pos.z;
        if (made % 2 == 1) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 2.5f + stage.random.nextFloat() * 3;
            x += sin(a) * r;
            z += cos(a) * r;
        }
        Drop first = new Drop(t, t + FALL, x, 14, z, x, z, made % gums.length);
        drops.add(first);
        if (made % 3 == 2) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float bx = x + sin(a) * 3.6f, bz = z + cos(a) * 3.6f;
            drops.add(new Drop(first.lands(), first.lands() + 22, x, 0, z, bx, bz, first.colour()));
        }
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Drop drop : drops) {
            if (t >= drop.lands() && t <= drop.lands() + 2) {
                hits.add(new Hit.Circle(drop.x(), drop.z(), 1.5f * size, 0, 2.5f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        if (made < total && t >= next) {
            drop(t);
            made++;
            next = t + every();
        }
        boolean[] used = new boolean[gums.length];
        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop drop = drops.get(i);
            if (t < drop.from() || t > drop.lands() + 10 || used[drop.colour()]) continue;
            used[drop.colour()] = true;
            Frame.State gum = f.bone(gums[drop.colour()]);
            int left = drop.lands() - t;
            if (left > 0) {
                float k = 1 - left / (float) (drop.lands() - drop.from());
                float y = drop.sy() > 0 ? drop.sy() * (1 - k * k) : sin(Math.PI * k) * 6;
                gum.at(lerp(drop.sx(), drop.x(), k), y, lerp(drop.sz(), drop.z(), k)).rotY(t * 0.15).danger();
                if (left % 4 == 0) f.warn(new Hit.Circle(drop.x(), drop.z(), 1.5f * size, 0, 2.5f), 0xFF66CC);
            } else {
                float squash = (float) Math.sin(Math.min(1, -left / 8f) * Math.PI) * 0.45f;
                gum.at(drop.x(), 0, drop.z()).scale(1 + squash, 1 - squash, 1 + squash);
                if (left < -6) gum.scale((10 + left) / 4f);
                if (left == 0) {
                    f.sound("block.slime_block.fall", drop.x(), 0, drop.z(), 3f, 0.5f + drop.colour() * 0.05f);
                    f.sound("entity.slime.squish", drop.x(), 0, drop.z(), 2f, 0.6f);
                    f.particle("ITEM_SLIME", drop.x(), 0.4f, drop.z(), 24, 1.2f);
                    FluffyShapes.confetti(f, drop.x(), 0.4f, drop.z(), 1.2f, 4);
                }
            }
        }
        for (int i = 0; i < gums.length; i++) if (!used[i]) f.bone(gums[i]).hide();
        if (t == 3) {
            f.notice("Gumdrops incoming!", 0xFF66CC);
            f.sound("block.bubble_column.upwards_ambient", 0, 6, 0, 3f, 0.8f);
        }
    }
}
