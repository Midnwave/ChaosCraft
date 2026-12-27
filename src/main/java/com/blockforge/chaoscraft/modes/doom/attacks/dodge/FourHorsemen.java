package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The four riders take their turns through the yard. War swings at your head (duck), Famine drags his
 * chain at your ankles (jump), Pestilence leaves rot behind them, Death reaps a wide circle where you
 * stood. Then all four charge at once, and only the diagonals are free.
 */
public class FourHorsemen extends DoomZones {
    private static final float YARD = 10;
    private static final float RUN = 17;
    private static final String[] NAMES = {"War", "Famine", "Pestilence", "Death"};
    private static final int[] COLOURS = {0xFF3020, 0xE0C040, 0x60E040, 0xD8D8FF};
    private static final String[] HIDE = {"red_nether_bricks", "coal_block", "green_terracotta", "bone_block"};
    private static final String[] TRIM = {"red_concrete", "gold_block", "lime_concrete", "smooth_quartz"};

    private final Bone[] horses = new Bone[4];
    private final Bone[] fores = new Bone[4];
    private final Bone[] hinds = new Bone[4];
    private final Bone[] weapons = new Bone[4];
    private final Bone[] rot = new Bone[12];
    private final float[][] aims = new float[5][];
    private final float[] headings = new float[4];

    @Override
    protected void build() {
        for (int k = 0; k < 4; k++) {
            String hide = HIDE[k], trim = TRIM[k];
            Bone horse = bone();
            horse.add(Kit.block(hide, 0, 1.55f, 0, 0.95f, 0.95f, 2.3f));
            horse.add(Kit.block(hide, 0, 2.15f, 1.15f, 0.55f, 1.2f, 0.6f).rotX(0.55));
            horse.add(Kit.block(hide, 0, 2.65f, 1.7f, 0.5f, 0.5f, 0.95f).rotX(0.25));
            horse.add(Kit.block("black_concrete", 0, 2.45f, 1.05f, 0.18f, 1.1f, 0.55f).rotX(0.55));
            horse.add(Kit.block("shroomlight", -0.27f, 2.72f, 1.85f, 0.08f, 0.14f, 0.14f).glow(COLOURS[k]));
            horse.add(Kit.block("shroomlight", 0.27f, 2.72f, 1.85f, 0.08f, 0.14f, 0.14f).glow(COLOURS[k]));
            horse.add(Kit.block(trim, 0, 2.08f, -0.1f, 1.05f, 0.16f, 1.0f));
            horse.add(Kit.block("black_concrete", 0, 1.8f, -1.35f, 0.25f, 0.9f, 0.3f).rotX(-0.6));
            // The rider
            horse.add(Kit.block(hide, 0, 2.7f, -0.1f, 0.75f, 0.95f, 0.45f));
            horse.add(Kit.block(trim, 0, 2.75f, 0.1f, 0.8f, 0.35f, 0.15f));
            horse.add(Kit.block(k == 3 ? "bone_block" : "polished_blackstone", 0, 3.45f, -0.05f, 0.5f, 0.5f, 0.5f));
            horse.add(Kit.block(trim, 0, 3.8f, -0.05f, 0.58f, 0.18f, 0.58f));
            horse.add(Kit.block(k == 3 ? "black_concrete" : trim, 0, 2.6f, -0.55f, 0.85f, 1.25f, 0.12f).rotX(-0.5));
            horses[k] = horse;
            fores[k] = legs(hide, 0.8f);
            hinds[k] = legs(hide, -0.8f);
            weapons[k] = weapon(k);
        }
        for (int i = 0; i < rot.length; i++) {
            Bone pool = bone();
            float s = stage.size();
            pool.add(Kit.block("slime_block", 0, 0.08f, 0, 1.9f * s, 0.14f, 1.9f * s));
            pool.add(Kit.block("moss_block", 0, 0.09f, 0, 1.9f * s, 0.12f, 1.9f * s).rotY(Math.PI / 4));
            pool.add(Kit.block("lime_stained_glass", 0.3f, 0.35f, -0.2f, 0.4f, 0.4f, 0.4f).rotY(i));
            pool.add(Kit.block("green_stained_glass", -0.4f, 0.3f, 0.3f, 0.3f, 0.3f, 0.3f).rotY(i * 0.5));
            rot[i] = pool;
        }
        rail(fence(0));
    }

    private Bone legs(String hide, float z) {
        Bone pair = bone();
        for (float x : new float[]{-0.33f, 0.33f}) {
            pair.add(Kit.block(hide, x, -0.55f, 0, 0.26f, 1.1f, 0.28f));
            pair.add(Kit.block("netherite_block", x, -1.12f, 0.03f, 0.32f, 0.18f, 0.36f));
        }
        return pair;
    }

    private Bone weapon(int k) {
        Bone weapon = bone();
        switch (k) {
            case 0 -> {
                for (float side : new float[]{-1, 1}) {
                    weapon.add(Kit.block("iron_block", side * 2.2f, 0, 0, 3.0f, 0.14f, 0.45f));
                    weapon.add(Kit.block("redstone_block", side * 2.2f, 0.02f, -0.24f, 3.0f, 0.1f, 0.1f));
                    weapon.add(Kit.block("gold_block", side * 0.6f, 0, 0, 0.18f, 0.6f, 0.5f));
                }
            }
            case 1 -> {
                for (float side : new float[]{-1, 1}) {
                    for (int i = 0; i < 4; i++) {
                        weapon.add(Kit.block("iron_chain[axis=x]", side * (0.9f + i * 0.85f), 0, 0, 0.9f, 0.6f, 0.6f));
                    }
                    weapon.add(Kit.block("gold_block", side * 3.9f, 0, 0, 0.55f, 0.4f, 0.55f).rotY(0.78));
                }
            }
            case 2 -> {
                weapon.add(Kit.block("iron_chain[axis=y]", 0.9f, 2.4f, 0.2f, 0.5f, 1.2f, 0.5f));
                weapon.add(Kit.block("lime_stained_glass", 0.9f, 1.5f, 0.2f, 0.7f, 0.7f, 0.7f));
                weapon.add(Kit.block("verdant_froglight", 0.9f, 1.5f, 0.2f, 0.4f, 0.4f, 0.4f).rotY(0.78));
                weapon.add(Kit.block("dark_oak_fence", 0.55f, 2.9f, 0.2f, 0.9f, 0.3f, 0.3f));
            }
            default -> {
                weapon.add(Kit.block("dark_oak_log", 0.75f, 2.6f, 0.2f, 0.16f, 3.4f, 0.16f).rotX(0.25));
                weapon.add(Kit.block("iron_block", 0.1f, 4.2f, 0.6f, 1.5f, 0.35f, 0.1f).rotZ(0.25));
                weapon.add(Kit.block("iron_block", -0.75f, 3.85f, 0.6f, 0.8f, 0.2f, 0.1f).rotZ(0.75));
            }
        }
        return weapon;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float reap() {
        return stage.option("reap-radius") * stage.size();
    }

    private int lingers() {
        return ticks(stage.option("rot-ticks"));
    }

    private float speed() {
        return 0.62f * stage.speed();
    }

    private int apart() {
        return ticks(52);
    }

    private int arrives(int k) {
        return stage.warn() + 14 + k * apart();
    }

    private int charge() {
        return arrives(3) + ticks(68);
    }

    @Override
    public int duration() {
        return charge() + (int) Math.ceil(RUN / speed()) + 10;
    }

    /** How far along its line a rider is at a tick: zero as it reaches the spot it was aimed at. */
    private float along(int t, int arrive) {
        return (t - arrive) * speed();
    }

    private void lane(List<Hit> hits, float x, float z, float heading, float from, float to, float width,
                      float yMin, float yMax) {
        hits.add(Kit.lane(x, z, heading, from, to, width, yMin, yMax));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float wide = 1.5f * stage.size();
        for (int k = 0; k < 4; k++) {
            if (aims[k] == null) continue;
            float s = along(t, arrives(k));
            float h = headings[k];
            if (Math.abs(s) <= RUN) {
                float x = aims[k][0] + sin(h) * s, z = aims[k][1] + cos(h) * s;
                lane(hits, x, z, h, -1.1f, 1.6f, wide, 0, 3);
                double across = h + Math.PI / 2;
                if (k == 0) {
                    hits.add(Kit.lane(x, z, across, 0.9f, 3.8f, 0.8f, 1.6f, 2.4f));
                    hits.add(Kit.lane(x, z, across, -3.8f, -0.9f, 0.8f, 1.6f, 2.4f));
                } else if (k == 1) {
                    hits.add(Kit.lane(x, z, across, -4.1f, 4.1f, 0.7f, 0, 0.55f));
                }
            }
            if (k == 3 && t >= arrives(3) && t < arrives(3) + 3) {
                hits.add(new Hit.Circle(aims[3][0], aims[3][1], reap(), 0, 3));
            }
        }
        if (aims[2] != null) {
            for (int i = 0; i < rot.length; i++) {
                float d = -9 + i * 1.65f;
                int dropped = arrives(2) + (int) Math.ceil(d / speed()) + 4;
                if (i % 3 == 1 || t < dropped || t >= dropped + lingers()) continue;
                hits.add(new Hit.Circle(aims[2][0] + sin(headings[2]) * d, aims[2][1] + cos(headings[2]) * d,
                        1.05f * stage.size(), 0, 0.55f));
            }
        }
        if (aims[4] != null) {
            float s = along(t, charge());
            if (Math.abs(s) <= RUN) {
                for (int k = 0; k < 4; k++) {
                    float h = headings[0] + k * Kit.PI / 2;
                    lane(hits, aims[4][0] + sin(h) * s, aims[4][1] + cos(h) * s, h, -1.1f, 1.6f, wide, 0, 3);
                }
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFF5522;
    }

    private void lock(int k, Frame f) {
        aims[k] = Kit.within(stage.target.pos.x, stage.target.pos.z, 0, 0, k == 4 ? 5 : 7);
        replan();
        if (k < 4) {
            headings[k] = (float) (stage.random.nextDouble() * Kit.TAU);
            f.notice(NAMES[k] + " rides!", COLOURS[k]);
            sound(f, "entity.skeleton_horse.ambient", stage.target.pos.x, stage.target.pos.z, 3f, 0.6f);
            sound(f, "item.goat_horn.sound_" + (4 + k), stage.target.pos.x, stage.target.pos.z, 2f, 0.7f);
        } else {
            f.notice("All four charge!", 0xFFFFFF);
            sound(f, "entity.wither.spawn", stage.target.pos.x, stage.target.pos.z, 1.5f, 1.4f);
            sound(f, "entity.horse.angry", stage.target.pos.x, stage.target.pos.z, 3f, 0.5f);
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int k = 0; k < 4; k++) {
            if (t == Math.max(1, arrives(k) - ticks(32))) lock(k, f);
        }
        if (t == charge() - ticks(34)) lock(4, f);

        float rise = smooth(t / 16f);
        for (int k = 0; k < 4; k++) {
            float s = aims[k] == null ? -RUN * 2 : along(t, arrives(k));
            float x, z, h, lift = 0;
            boolean riding = Math.abs(s) <= RUN;
            boolean charging = aims[4] != null && Math.abs(along(t, charge())) <= RUN;
            if (riding) {
                h = headings[k];
                x = aims[k][0] + sin(h) * s;
                z = aims[k][1] + cos(h) * s;
            } else if (charging) {
                h = headings[0] + k * Kit.PI / 2;
                float c = along(t, charge());
                x = aims[4][0] + sin(h) * c;
                z = aims[4][1] + cos(h) * c;
                riding = true;
            } else {
                // Waiting their turn in the sky, one on each side
                float a = k * Kit.PI / 2 + Kit.PI / 4;
                x = sin(a) * 14;
                z = cos(a) * 14;
                h = a + Kit.PI;
                lift = 4 + sin(t * 0.1 + k) * 0.4f + (1 - rise) * 8;
            }
            float gallop = riding ? sin(t * 0.9 + k) * 0.6f : sin(t * 0.15 + k) * 0.2f;
            float bob = riding ? Math.abs(cos(t * 0.9 + k)) * 0.18f : 0;
            put(f, horses[k], x, lift + bob, z).rotY(h);
            put(f, fores[k], x + sin(h) * 0.8f, 1.2f + lift + bob, z + cos(h) * 0.8f).rotY(h).rotX(gallop);
            put(f, hinds[k], x - sin(h) * 0.8f, 1.2f + lift + bob, z - cos(h) * 0.8f).rotY(h).rotX(-gallop);
            float weaponY = k == 0 ? 2.0f : k == 1 ? 0.3f : 0;
            Frame.State arm = put(f, weapons[k], x, weaponY + lift + (k < 2 ? 0 : bob), z).rotY(h);
            if (k == 3 && riding && t >= arrives(3) - 6 && t < arrives(3) + 8) {
                arm.rotY((t - arrives(3)) * 0.55);
            }
            if (riding && t % 3 == 0) {
                burst(f, "LARGE_SMOKE", x - sin(h) * 1.5f, 0.3f, z - cos(h) * 1.5f, 3, 0.3f);
                dust(f, COLOURS[k], x, 2.5f, z, 6, 0.7f, 2f);
            }
            if (riding && t % 7 == 0) sound(f, "entity.horse.gallop", x, z, 3f, 0.6f);
        }

        for (int i = 0; i < rot.length; i++) {
            Frame.State pool = put(f, rot[i], 0, 0, 0);
            float d = -9 + i * 1.65f;
            int dropped = aims[2] == null ? Integer.MAX_VALUE : arrives(2) + (int) Math.ceil(d / speed()) + 4;
            if (i % 3 == 1 || t < dropped || t >= dropped + lingers()) {
                pool.hide();
                continue;
            }
            float x = aims[2][0] + sin(headings[2]) * d, z = aims[2][1] + cos(headings[2]) * d;
            pool.pos.set(x, ground, z);
            pool.scale(smooth((t - dropped) / 5f) * 0.9f + 0.1f);
            if (t % 9 == i % 9) burst(f, "SPORE_BLOSSOM_AIR", x, 0.5f, z, 4, 0.6f);
        }

        if (aims[3] != null && t >= arrives(3) - 20 && t < arrives(3) && t % 3 == 0) {
            float r = reap();
            for (int i = 0; i < 26; i++) {
                double a = Kit.TAU * i / 26 - t * 0.1;
                dust(f, 0xD8D8FF, aims[3][0] + sin(a) * r, 0.25f, aims[3][1] + cos(a) * r, 1, 0, 1.6f);
            }
        }
        if (aims[3] != null && t == arrives(3)) {
            sound(f, "entity.player.attack.sweep", aims[3][0], aims[3][1], 3f, 0.4f);
            sound(f, "entity.wither.shoot", aims[3][0], aims[3][1], 2f, 0.6f);
            burst(f, "SWEEP_ATTACK", aims[3][0], 1, aims[3][1], 30, 3f);
            burst(f, "SOUL", aims[3][0], 0.5f, aims[3][1], 40, 3f);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
