package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A snowed-in street of six cabins. A chimney that starts to smoke means a warm roof, and a warm roof drops
 * its whole load of snow into the road in front. Read the chimneys; after a slide the doorstep is warm.
 */
public class RoofSlide extends ZoneScript {
    private static final int LOTS = 6, HELD = 5;

    private int slides, warm, gap, notice;
    private boolean[][] smoking;
    private final Bone[] cabins = new Bone[LOTS], roofs = new Bone[LOTS], doors = new Bone[LOTS], glows = new Bone[LOTS];
    private final Map<UUID, Integer> warmed = new HashMap<>();
    private final Map<UUID, float[]> picked = new HashMap<>();

    @Override
    protected void build() {
        slides = Math.round(stage.option("slides"));
        warm = Math.round(stage.option("warm-cabins"));
        gap = Math.max(52, Math.round(stage.option("slide-gap") / stage.speed()));
        notice = Math.max(30, Math.round(42 / stage.speed()));
        smoking = new boolean[slides][];
        rail(Fence.box(0, 0, 5, 9));
        for (int i = 0; i < LOTS; i++) {
            // Built facing +x: the road lies that way
            Bone cabin = cabins[i] = bone();
            box(cabin, "spruce_planks", -1.6f, 1.4f, 0, 2.8f, 2.8f, 4.8f);
            for (int side = -1; side <= 1; side += 2) {
                box(cabin, "stripped_spruce_log", -0.18f, 1.4f, side * 2.35f, 0.3f, 2.8f, 0.3f);
                box(cabin, "ochre_froglight", -0.17f, 1.6f, side * 1.5f, 0.08f, 0.7f, 0.8f);
                box(cabin, "spruce_log", -0.14f, 1.6f, side * 1.5f, 0.1f, 0.1f, 0.9f);
            }
            box(cabin, "cobblestone", -2.4f, 4.2f, 1.4f, 0.7f, 1.8f, 0.7f);
            box(cabin, "spruce_planks", -0.9f, 3.25f, 0, 2.4f, 0.25f, 5.2f).rotZ(-0.45);
            box(cabin, "spruce_planks", -2.8f, 3.25f, 0, 2.2f, 0.25f, 5.2f).rotZ(0.45);
            doors[i] = bone();
            box(doors[i], "dark_oak_planks", -0.14f, 0.9f, 0, 0.14f, 1.8f, 1.1f);
            box(doors[i], "gold_block", -0.04f, 0.9f, 0.35f, 0.08f, 0.14f, 0.14f);
            glows[i] = bone();
            box(glows[i], "shroomlight", -0.1f, 0.9f, 0, 0.14f, 1.7f, 1.0f).glow(0xFFAA33);
            box(glows[i], "orange_stained_glass", 0.8f, 0.04f, 0, 1.6f, 0.06f, 1.4f);
            Bone roof = roofs[i] = bone();
            box(roof, "snow_block", 0, 0, 0, 2.4f, 0.55f, 5.0f);
            box(roof, "powder_snow", -0.3f, 0.35f, 0.8f, 1.4f, 0.35f, 1.8f).rotY(0.3);
            box(roof, "powder_snow", 0.1f, 0.33f, -1.2f, 1.2f, 0.3f, 1.4f).rotY(-0.25);
        }
    }

    private static float side(int lot) {
        return lot < 3 ? -1 : 1;
    }

    private static float row(int lot) {
        return (lot % 3 - 1) * 6;
    }

    private int smokeAt(int i) {
        return stage.warn() + i * gap;
    }

    private int slideAt(int i) {
        return smokeAt(i) + notice;
    }

    @Override
    public int duration() {
        return slideAt(slides - 1) + 34;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 5, 9);
    }

    /** Lights the stoves: first under the roof over whoever is coldest, then more about the street. */
    private void stoke(int i) {
        boolean[] lit = new boolean[LOTS];
        Actor prey = ColdKit.coldest(stage);
        float x = prey.pos.x + prey.velocity.x * notice, z = prey.pos.z + prey.velocity.z * notice;
        int under = (x < 0 ? 0 : 3) + (z < -3 ? 0 : z > 3 ? 2 : 1);
        lit[under] = true;
        // One lot close by always stays cold: the one across the road, or next door
        List<Integer> close = new ArrayList<>();
        close.add((under + 3) % LOTS);
        if (under % 3 > 0) close.add(under - 1);
        if (under % 3 < 2) close.add(under + 1);
        int spare = close.get(stage.random.nextInt(close.size()));
        for (int n = 1; n < warm; ) {
            int k = stage.random.nextInt(LOTS);
            if (!lit[k] && k != spare) {
                lit[k] = true;
                n++;
            }
        }
        smoking[i] = lit;
        replan();
    }

    /** Out from under the smoking roofs, to the nearest cold lot. */
    @Override
    public Coach coach(int t, Actor me) {
        int i = -1;
        for (int k = 0; k < slides; k++) if (smoking[k] != null && t < slideAt(k) + HELD) i = k;
        if (i < 0) return Coach.NONE;
        boolean[] lit = smoking[i];
        Spot clear = (x, z) -> {
            if (Math.abs(x) > 4.8f || Math.abs(z) > 8.8f) return false;
            for (int lot = 0; lot < LOTS; lot++) {
                if (lit[lot] && Math.abs(x - side(lot) * 2.5f) < 2.95f && Math.abs(z - row(lot)) < 3.45f) return false;
            }
            return true;
        };
        float[] to = picked.get(me.id);
        if (to == null || !clear.is(to[0], to[1])) {
            to = nearest(me, clear, 16);
            if (to != null) picked.put(me.id, to);
        }
        return to == null ? Coach.NONE : Coach.run(to[0], to[1], "Away from the smoke");
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < slides; i++) {
            if (smoking[i] == null || t < slideAt(i) || t >= slideAt(i) + HELD) continue;
            for (int lot = 0; lot < LOTS; lot++) {
                if (smoking[i][lot]) zones.add(new Hit.Rect(side(lot) * 2.5f, row(lot), 2.5f, 3.0f, 0, 0, 3));
            }
        }
        return zones;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < slides; i++) if (t == smokeAt(i)) stoke(i);
        int i = -1;
        for (int k = 0; k < slides; k++) if (smoking[k] != null) i = k;
        float rise = smooth(t / 20f);
        for (int lot = 0; lot < LOTS; lot++) {
            float side = side(lot), x = side * 5.2f, z = row(lot);
            // Turned so that its front looks across the road
            float face = side < 0 ? 0 : (float) Math.PI;
            float down = -5 * (1 - rise);
            f.bone(cabins[lot]).at(x, down, z).rotY(face);
            boolean lit = i >= 0 && smoking[i][lot];
            int age = i < 0 ? -1 : t - smokeAt(i);
            boolean fallen = lit && age >= notice;
            boolean open = fallen && age < notice + 24;
            (open ? f.bone(glows[lot]) : f.bone(doors[lot])).at(x, down, z).rotY(face);
            (open ? f.bone(doors[lot]) : f.bone(glows[lot])).hide();
            Frame.State roof = f.bone(roofs[lot]);
            float roofX = side * 6.1f, roofY = 3.95f + down, roofZ = z;
            float tilt = side * 0.42f;
            float wide = 1;
            if (lit && age < notice) {
                float creak = age > notice - 16 ? sin(t * 2.4) * 0.07f : 0;
                roofX -= side * (age / (float) notice) * 0.8f;
                roofY += creak;
                if (t % 3 == 0) {
                    f.particle("CAMPFIRE_SIGNAL_SMOKE", side * 7.6f, 5.3f, z + side * 1.4f, 2, 0.15f);
                    f.particle("LARGE_SMOKE", side * 7.6f, 5.2f, z + side * 1.4f, 3, 0.2f);
                    f.particle("ITEM_SNOWBALL", side * 5.0f, 3.2f, z + sin(t * 0.7) * 2, 3, 0.2f);
                }
                if (age % 10 == 0) f.sound("block.snow.place", side * 5, 3, z, 3f, 0.5f);
            } else if (fallen) {
                float u = smooth((age - notice + 3) / 4f);
                float back = smooth((age - notice - 14) / 12f);
                roofX = lerp(side * 5.3f, side * 2.6f, u);
                roofY = lerp(3.9f, 0.45f, u) - back;
                tilt = tilt * (1 - u);
                wide = 1.9f;
                if (age >= notice + 26) {
                    roofX = side * 6.1f;
                    roofY = 3.95f;
                    wide = 0.01f;
                    tilt = side * 0.42f;
                }
            }
            roof.at(roofX, roofY, roofZ).rotZ(tilt).scale(wide, 1, 1);
            if (lit && age == notice) {
                thud(f, side * 2.6f, z);
                f.particle("SNOWFLAKE", side * 2.6f, 1, z, 50, 2);
                chill(f, 6, side * 2.6f, z, 2.6f);
            }
            if (open && t % 8 == 0) {
                for (Actor actor : stage.actors) {
                    Integer had = warmed.get(actor.id);
                    if ((had == null || had != i) && actor.distanceXZ(side * 4.6f, z) <= 1.5f) {
                        warmed.put(actor.id, i);
                        ColdKit.warm(f, actor, 10);
                        f.particle("HEART", actor.pos.x, 2.3f, actor.pos.z, 5, 0.3f);
                    }
                }
            }
        }
        if (t == 2) f.notice("Smoking chimney, sliding roof", 0x9FE8FF);
        if (t % 4 == 0) frost(f, sin(t * 0.05) * 3, 5, cos(t * 0.08) * 7, 10, 2.5f);
    }
}
