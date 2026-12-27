package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Warheads drop all round you. Turn your back as each one hits or the flash burns your eyes, then
 * jump the shockwave that comes along the floor. The next one lands where you are now looking.
 */
class Flashpoint extends Dart {
    private static final int EMBERS = 24;
    private static final float OUT = 18;

    private Bone bomb, flash, crater;
    private Bone[] embers;
    private float[] way;
    private float[][] at;
    private boolean[] known;

    @Override
    protected void build() {
        int n = count("warheads");
        way = new float[n];
        at = new float[n][];
        known = new boolean[n];
        for (int i = 0; i < n; i++) way[i] = stage.random.nextFloat() * TAU;
        way[0] = (stage.random.nextFloat() - 0.5f) * 0.7f;
        bomb = bone();
        bomb.add(block("iron_block", 0, 1.7f, 0, 1.1f, 2.4f, 1.1f));
        bomb.add(block("iron_block", 0, 1.7f, 0, 1.08f, 2.4f, 1.08f).rotY(PI / 4));
        bomb.add(block("black_concrete", 0, 0.35f, 0, 0.8f, 0.5f, 0.8f));
        bomb.add(block("redstone_block", 0, 0.05f, 0, 0.35f, 0.3f, 0.35f).glow(0xFF2200));
        bomb.add(block("yellow_concrete", 0, 2.2f, 0, 1.18f, 0.3f, 1.18f));
        for (int k = 0; k < 4; k++) {
            double a = k * PI / 2;
            bomb.add(block("black_concrete", sin(a) * 0.75f, 3.1f, cos(a) * 0.75f, 0.14f, 1, 0.7f).rotY(a));
        }
        flash = ball(bone(), "pearlescent_froglight", 1.4f, 0, 1, 0);
        crater = bone();
        for (int k = 0; k < 10; k++) {
            double a = TAU * k / 10;
            crater.add(block("blackstone", sin(a) * 1.3f, 0.15f, cos(a) * 1.3f, 0.75f, 0.35f, 0.5f).rotY(a));
        }
        embers = new Bone[EMBERS];
        for (int k = 0; k < EMBERS; k++) {
            embers[k] = bone().add(block(k % 3 == 0 ? "magma_block" : "cracked_deepslate_tiles", 0, 0.25f, 0,
                    0.6f, 0.45f, 0.4f));
        }
        rail(fence(0));
    }

    private int fall() {
        return ticks(24, 16);
    }

    private int cycle() {
        return fall() + ticks(36, 26) + 6;
    }

    private int drop(int i) {
        return stage.warn() + i * cycle();
    }

    private int lands(int i) {
        return drop(i) + fall();
    }

    private float wave() {
        return Math.min(0.75f, stage.option("wave-speed") * stage.speed());
    }

    @Override
    public int duration() {
        return lands(way.length - 1) + 6 + (int) Math.ceil((OUT - 1) / wave()) + 10;
    }

    private float radius(int i, int t) {
        float r = 1 + (t - lands(i) - 6) * wave();
        return t < lands(i) + 6 || r > OUT ? -1 : r;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < way.length; i++) {
            if (!known[i]) continue;
            float x = at[i][0], z = at[i][1];
            if (t >= lands(i) - 2 && t < lands(i) + 5) hits.add(new Hit.Stare(x, z, 0, 0, 24));
            float r = radius(i, t);
            if (r >= 0) hits.add(new Hit.Ring(x, z, r, 0.5f, 0, LOW));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State shell = f.bone(bomb).hide();
        Frame.State white = f.bone(flash).hide();
        Frame.State hole = f.bone(crater).hide();
        for (Bone ember : embers) f.bone(ember).hide();
        for (int i = 0; i < way.length; i++) {
            if (t == drop(i)) {
                float[] aim = spot(7);
                at[i] = within(aim[0] + sin(way[i]) * 4.5f, aim[1] + cos(way[i]) * 4.5f, 0, 0, 9);
                known[i] = true;
                replan();
                f.sound("entity.tnt.primed", at[i][0], 4, at[i][1], 2f, 0.5f);
                f.sound("item.elytra.flying", at[i][0], 4, at[i][1], 0.8f, 1.8f);
                f.notice("Look away when it hits!", 0xFFFFCC);
            }
            if (!known[i] || t < drop(i)) continue;
            float x = at[i][0], z = at[i][1];
            int since = t - lands(i);
            if (since < 0) {
                shell.visible = true;
                shell.at(x, 16 * (-since / (float) fall()), z).rotY(t * 0.15);
                if (t % 3 == 0) {
                    halo(f, 0xFFFFAA, x, z, 1.5f, 0.15f, 12);
                    f.particle("END_ROD", x, 16 * (-since / (float) fall()) + 3.5f, z, 2, 0.15f);
                }
            } else if (since < 5) {
                white.visible = true;
                white.at(x, 0, z).scale(1 + since * 0.35f);
                if (since == 0) {
                    f.particle("FLASH", x, 1.5f, z, 2, 0);
                    f.particle("EXPLOSION_EMITTER", x, 0.5f, z, 1, 0);
                    f.sound("entity.generic.explode", x, 1, z, 3f, 0.5f);
                    f.sound("block.beacon.deactivate", x, 1, z, 3f, 2f);
                }
            }
            if (since >= 3 && lands(i) + cycle() - fall() > t) {
                hole.visible = true;
                hole.at(x, 0, z);
            }
            float r = radius(i, t);
            if (r >= 0) {
                for (int k = 0; k < EMBERS; k++) {
                    double a = TAU * k / EMBERS;
                    Frame.State e = f.bone(embers[k]);
                    e.visible = true;
                    e.at(x + sin(a) * r, 0, z + cos(a) * r).rotY(a).scale(Math.min(2, 0.5f + r * 0.18f), 1, 1);
                }
                if (t % 3 == 0) halo(f, 0xFF7722, x, z, r, 0.4f, Math.min(48, Math.max(12, Math.round(r * 5))));
                if (since == 6) f.sound("entity.breeze.wind_burst", x, 1, z, 3f, 0.6f);
            }
        }
    }
}
