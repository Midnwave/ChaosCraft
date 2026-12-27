package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A chain as big as a corridor is driven at you end first. Line up with the eye of each standing link and hop
 * its lower bar, then duck while the flat link between slides over your head.
 */
public class GreatChain extends Reflex {
    private static final float HALF = 2.0f, FAR = 15;
    private static final float IRON = 3.0f;

    private int period;
    private float hole;
    private int[] arrive;
    private float[] offset;
    private Bone[] upright, flat;

    @Override
    protected void build() {
        int links = Math.round(stage.option("links"));
        period = beat(34, 30);
        hole = stage.option("hole-width") / 2 * clampSize(0.9f, 1.2f);
        arrive = new int[links];
        offset = new float[links];
        upright = new Bone[links];
        flat = new Bone[links];
        float side = stage.random.nextBoolean() ? 1 : -1;
        int first = stage.warn() + (int) Math.ceil(10 / speed());
        for (int i = 0; i < links; i++) {
            arrive[i] = first + i * period;
            offset[i] = side * (0.6f + stage.random.nextFloat() * 0.5f);
            side = -side;
            upright[i] = standing();
            flat[i] = lying();
        }
        rail(fence(0));
    }

    private Bone standing() {
        Bone link = bone();
        for (int s = -1; s <= 1; s += 2) {
            Gear.box(link, "iron_block", s * (hole + 0.55f), 1.5f, 0, 1.1f, 2.4f, 0.55f);
            // Wide enough to fill the passage, so there is no slipping past outside the link
            Gear.box(link, "polished_blackstone", s * (hole + 2.0f), 1.5f, 0, 2.0f, 1.8f, 0.6f);
            Gear.box(link, "iron_block", s * (hole + 0.55f), 2.65f, 0, 1.1f, 0.7f, 0.5f).rotZ(-s * Math.PI / 7);
            Gear.box(link, "iron_block", s * (hole + 0.6f), 0.35f, 0, 1.0f, 0.55f, 0.5f).rotZ(s * Math.PI / 8);
        }
        Gear.box(link, "iron_block", 0, 2.95f, 0, hole * 2 + 0.6f, 0.55f, 0.55f);
        Gear.box(link, "orange_concrete", 0, 0.22f, 0, hole * 2 + 0.2f, 0.44f, 0.5f);
        return link;
    }

    private Bone lying() {
        Bone link = bone();
        for (int end = -1; end <= 1; end += 2) {
            Gear.box(link, "purple_concrete", 0, 1.85f, end * 1.2f, 4.4f, 0.55f, 0.5f);
            for (int s = -1; s <= 1; s += 2) {
                Gear.box(link, "iron_block", s * 2.35f, 1.85f, end * 1.0f, 0.55f, 0.55f, 0.8f)
                        .rotY(s * end * Math.PI / 4);
            }
        }
        for (int s = -1; s <= 1; s += 2) Gear.box(link, "iron_block", s * 2.55f, 1.85f, 0, 0.5f, 0.5f, 1.6f);
        return link;
    }

    private float speed() {
        return 0.4f * stage.speed();
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, 2.6f);
    }

    @Override
    public int duration() {
        return arrive[arrive.length - 1] + period / 2 + (int) Math.ceil(7 / speed()) + 6;
    }

    private float zUpright(int i, int t) {
        return (arrive[i] - t) * speed();
    }

    private float zFlat(int i, int t) {
        return (arrive[i] + period / 2 - t) * speed();
    }

    private static boolean onTrack(float z) {
        return z < FAR && z > -6;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < arrive.length; i++) {
            float z = zUpright(i, t);
            if (onTrack(z)) {
                for (int s = -1; s <= 1; s += 2) {
                    hits.add(new Hit.Rect(offset[i] + s * (hole + IRON / 2), z, IRON / 2, 0.3f, 0, 0, 3));
                }
                hits.add(new Hit.Rect(offset[i], z, hole, 0.2f, 0, 0, 0.45f));
            }
            float flatAt = zFlat(i, t);
            if (onTrack(flatAt)) {
                for (int end = -1; end <= 1; end += 2) {
                    float at = flatAt + end * 1.2f;
                    hits.add(new Hit.Rect(0, at, 2.4f, 0.25f, 0, 1.55f, 2.15f));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        for (int i = 0; i < arrive.length; i++) {
            float z = zUpright(i, t);
            if (onTrack(z) && t > 4) {
                put(f, upright[i], offset[i], 0, z);
                if (t % 6 == 0) {
                    f.particle("CRIT", offset[i] - hole, 0.2f, z, 3, 0.2f);
                    f.particle("CRIT", offset[i] + hole, 0.2f, z, 3, 0.2f);
                }
                if (t % 3 == 0 && z > 0 && z < 9) f.dust(0x40FF60, offset[i], 1.2f, z, 3, 0.25f, 1.2f);
                if (t == arrive[i]) f.sound("block.chain.break", offset[i], 1, 0, 3f, 0.5f);
                if (Math.abs(z - 9) < speed() / 2) f.sound("entity.iron_golem.step", offset[i], 1, z, 3f, 0.6f);
            }
            float flatAt = zFlat(i, t);
            if (onTrack(flatAt) && t > 4) {
                put(f, flat[i], 0, 0, flatAt);
                if (Math.abs(flatAt - 6) < speed() / 2) f.sound("block.anvil.place", 0, 1.8f, flatAt, 2f, 1.5f);
            }
        }
        if (t == 2) f.sound("block.chain.place", 0, 1, 10, 3f, 0.5f);
        if (t == stage.warn() / 2) f.notice("Step through the links: hop the low bar, duck the flat ones", 0xFFB040);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float x = me.pos.x;
        for (int i = 0; i < arrive.length; i++) {
            // The next standing link that has not gone by
            if (zUpright(i, t) > me.pos.z - 0.6f) {
                x = offset[i];
                break;
            }
        }
        Coach go = Coach.run(x, 0, "Line up with the hole");
        for (int k = 0; k <= 3; k++) {
            for (int i = 0; i < arrive.length; i++) {
                for (int end = -1; end <= 1; end += 2) {
                    float flatAt = zFlat(i, t + k) + end * 1.2f;
                    if (Math.abs(flatAt - me.pos.z) < 0.7f) return go.andSneak().saying("Duck");
                }
            }
        }
        if (me.air > 0.001f) return go;
        for (int i = 0; i < arrive.length; i++) {
            float low = zUpright(i, t + 2) - me.pos.z;
            if (low > -0.3f && low < 0.6f) return go.andJump().saying("Hop the bar");
        }
        return go;
    }
}
