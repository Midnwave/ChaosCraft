package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A furnace god opens its eyes and must not be looked at. The only stone that will not erupt lies
 * between you and it, so turn your back and walk backwards onto it.
 */
class FurnaceEyes extends Dart {
    private static final float AWAY = 7;

    private Bone face, lids, eyes, stone;
    private float[] way;
    private float[][] god, flag;
    private boolean[] known;

    @Override
    protected void build() {
        int n = count("gazes");
        way = new float[n];
        god = new float[n][];
        flag = new float[n][];
        known = new boolean[n];
        for (int i = 0; i < n; i++) way[i] = stage.random.nextFloat() * TAU;
        way[0] = (stage.random.nextFloat() - 0.5f) * 0.6f;
        face = bone();
        face.add(block("polished_blackstone_bricks", 0, 2.6f, 0.5f, 4.4f, 5.2f, 1.2f));
        face.add(block("chiseled_polished_blackstone", 0, 4.2f, -0.2f, 4.6f, 0.6f, 0.5f));
        face.add(block("black_concrete", 0, 1.4f, -0.15f, 2.6f, 1.3f, 0.2f));
        for (float x = -1; x <= 1; x += 0.66f) {
            face.add(block("bone_block", x, 1.9f, -0.3f, 0.3f, 0.45f, 0.25f));
            face.add(block("bone_block", x + 0.33f, 0.9f, -0.3f, 0.3f, 0.45f, 0.25f));
        }
        face.add(block("magma_block", 0, 1.4f, -0.2f, 1.9f, 0.5f, 0.16f));
        for (float side : new float[]{-1, 1}) {
            face.add(block("blackstone", side * 2.6f, 4.9f, 0.4f, 0.7f, 2.4f, 0.7f).rotZ(-side * 0.5));
        }
        lids = bone();
        eyes = bone();
        for (float side : new float[]{-1, 1}) {
            lids.add(block("blackstone", side * 1.05f, 3.25f, -0.22f, 1.2f, 0.7f, 0.2f));
            eyes.add(block("shroomlight", side * 1.05f, 3.25f, -0.25f, 1.15f, 0.65f, 0.2f).glow(0xFF2200));
            eyes.add(block("black_concrete", side * 1.05f, 3.25f, -0.38f, 0.22f, 0.6f, 0.08f));
        }
        stone = bone();
        stone.add(block("smooth_quartz", 0, 0.04f, 0, 1.5f, 0.1f, 1.5f));
        stone.add(block("smooth_quartz", 0, 0.045f, 0, 1.5f, 0.1f, 1.5f).rotY(PI / 4));
        stone.add(block("sea_lantern", 0, 0.1f, 0, 0.45f, 0.08f, 0.45f));
        rail(fence(0));
    }

    private int appear() {
        return ticks(18, 14);
    }

    private int open() {
        return ticks(stage.option("open-ticks"), 32);
    }

    private int cycle() {
        return appear() + open() + ticks(14, 10);
    }

    private int rises(int i) {
        return stage.warn() + i * cycle();
    }

    private int opens(int i) {
        return rises(i) + appear();
    }

    private int erupts(int i) {
        return opens(i) + open() - 7;
    }

    private float safe() {
        return 1.3f * Math.max(0.85f, stage.size());
    }

    @Override
    public int duration() {
        return opens(way.length - 1) + open() + 24;
    }

    @Override
    protected int warningColour() {
        return 0xFF5511;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < way.length; i++) {
            if (!known[i]) continue;
            if (t >= opens(i) && t < opens(i) + open()) hits.add(new Hit.Stare(god[i][0], god[i][1], 0, 0, 24));
            if (t >= erupts(i) && t < erupts(i) + BITE) {
                hits.add(Hit.outside(flag[i][0], flag[i][1], safe(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State wall = f.bone(face).hide(), lid = f.bone(lids).hide(), glare = f.bone(eyes).hide();
        Frame.State mat = f.bone(stone).hide();
        for (int i = 0; i < way.length; i++) {
            if (t == rises(i)) {
                float[] aim = spot(6);
                float step = stage.option("step");
                double a = way[i];
                // The stone has to lie inside the yard
                if (Math.hypot(aim[0] + sin(a) * step, aim[1] + cos(a) * step) > 8) a = angle(-aim[0], -aim[1]);
                god[i] = new float[]{aim[0] + sin(a) * AWAY, aim[1] + cos(a) * AWAY};
                flag[i] = new float[]{aim[0] + sin(a) * step, aim[1] + cos(a) * step};
                known[i] = true;
                replan();
                f.sound("block.blastfurnace.fire_crackle", god[i][0], 3, god[i][1], 4f, 0.5f);
                f.sound("entity.warden.emerge", god[i][0], 3, god[i][1], 1.5f, 1.4f);
                f.notice("Back onto the white stone!", 0xFFEEDD);
            }
            if (!known[i] || t < rises(i) || t >= opens(i) + open() + 8) continue;
            float x = god[i][0], z = god[i][1];
            double yaw = angle(x - flag[i][0], z - flag[i][1]);
            float up = -6 * (1 - smooth((t - rises(i)) / (float) appear()))
                    - 6 * smooth((t - opens(i) - open()) / 8f);
            wall.visible = true;
            wall.at(x, up, z).rotY(yaw);
            boolean open = t >= opens(i) && t < opens(i) + open();
            Frame.State shown = open ? glare : lid;
            shown.visible = true;
            shown.at(x, up, z).rotY(yaw);
            mat.visible = true;
            mat.at(flag[i][0], 0, flag[i][1]);
            if (t % 4 == 0) halo(f, 0xFFFFFF, flag[i][0], flag[i][1], safe() - 0.3f, 0.25f, 14);
            if (t == opens(i) - 8) f.sound("block.bell.resonate", x, 3, z, 4f, 0.6f);
            if (t == opens(i)) {
                f.sound("entity.ender_dragon.growl", x, 3, z, 2f, 0.6f);
                f.notice("Do not look!", 0xFF3322);
            }
            if (open && t % 3 == 0) f.particle("FLAME", x, 3.2f, z, 10, 0.8f);
            if (t == erupts(i)) {
                f.sound("entity.generic.explode", flag[i][0], 0, flag[i][1], 3f, 0.6f);
                for (int k = 0; k < 40; k++) {
                    double a = k * 2.4;
                    float r = safe() + 0.6f + k * 0.2f;
                    f.particle("LAVA", flag[i][0] + sin(a) * r, 0.2f, flag[i][1] + cos(a) * r, 3, 0.4f);
                    f.particle("LARGE_SMOKE", flag[i][0] + sin(a) * r, 0.6f, flag[i][1] + cos(a) * r, 2, 0.4f);
                }
            }
        }
    }
}
