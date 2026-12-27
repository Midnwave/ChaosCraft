package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A drowned belfry rings across the night. Each toll sends a ring at head height: duck it, then stand up
 * fast, because the tower sheds a stone on you next. Now and then the bell swings and makes no sound.
 */
final class NightBelfry extends Snap {
    private static final float FAR = 7, TOP = 4.6f;
    private static final int PIECES = 18;

    private static final class Toll {
        int at, lock, lands;
        boolean silent, locked;
        float x, z;
    }

    private Toll[] tolls;
    private float bx, bz, speed;
    private Bone tower, bell, stone;
    private final Bone[] wave = new Bone[PIECES];

    @Override
    protected void build() {
        float side = stage.random.nextFloat() * TAU;
        bx = sin(side) * FAR;
        bz = cos(side) * FAR;
        speed = clamp(0.5f * stage.speed(), 0.4f, 0.62f);
        int count = Math.round(stage.option("tolls"));
        int quiet = Math.min(Math.round(stage.option("silent")), count - 2);
        int fall = beat(stage.option("stone-ticks"), 14);
        boolean[] silent = new boolean[count];
        for (int placed = 0; placed < quiet; ) {
            int i = 1 + stage.random.nextInt(count - 1);
            if (silent[i]) continue;
            silent[i] = true;
            placed++;
        }
        tolls = new Toll[count];
        int t = stage.warn();
        int ringing = Math.round((FAR + 5) / speed) + 2;
        for (int i = 0; i < count; i++) {
            Toll toll = new Toll();
            toll.at = t;
            toll.silent = silent[i];
            toll.lock = t + (toll.silent ? 8 : ringing);
            toll.lands = toll.lock + fall;
            t = toll.lands + 6;
            tolls[i] = toll;
            if (!toll.silent) {
                int born = toll.at;
                sweep(born, born, Math.round(13 / speed), null,
                        at -> new Hit.Ring(bx, bz, 1 + speed * (at - born), 0.4f, 1.55f, 2.6f));
            }
        }

        float yaw = heading(-bx, -bz);
        tower = bone();
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int k = 0; k < 5; k++) {
                    String block = (sx + sz + k) % 3 == 0 ? "cracked_stone_bricks" : "mossy_stone_bricks";
                    tower.add(box(block, sx * 1.3f, 0.5f + k, sz * 1.3f, 0.7f, 1, 0.7f));
                }
            }
        }
        for (int side2 = -1; side2 <= 1; side2 += 2) {
            tower.add(box("stone_bricks", side2 * 1.3f, 5.2f, 0, 0.8f, 0.4f, 3.3f));
            tower.add(box("stone_bricks", 0, 5.2f, side2 * 1.3f, 3.3f, 0.4f, 0.8f));
        }
        for (int k = 0; k < 3; k++) {
            float w = 2.6f - k * 0.8f;
            tower.add(box("dark_prismarine", 0, 5.6f + k * 0.45f, 0, w, 0.45f, w).rotY(yaw));
        }
        tower.add(box("stripped_dark_oak_log", 0, TOP + 0.35f, 0, 2.6f, 0.3f, 0.3f));
        bell = bone();
        bell.add(box("gold_block", 0, -0.35f, 0, 0.75f, 0.4f, 0.75f));
        bell.add(box("raw_gold_block", 0, -0.85f, 0, 1.05f, 0.65f, 1.05f));
        bell.add(box("oxidized_copper", 0, -1.25f, 0, 1.45f, 0.18f, 1.45f));
        bell.add(box("iron_block", 0, -1.45f, 0, 0.25f, 0.35f, 0.25f));
        for (int i = 0; i < PIECES; i++) wave[i] = bone().add(box("light_blue_stained_glass", 0, 0, 0, 1, 0.3f, 0.2f));
        stone = bone();
        float size = stage.size();
        orb(stone, "deepslate", 0.6f * size, 0, 0, 0);
        stone.add(box("mossy_stone_bricks", 0.3f * size, 0.35f * size, 0, 0.55f * size, 0.55f * size, 0.55f * size).rotY(0.6).rotX(0.4));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5);
    }

    @Override
    public int duration() {
        return tolls[tolls.length - 1].lands + 24;
    }

    @Override
    protected void play(int t, Frame f) {
        float swing = 0;
        float fallingAt = -1, sx = 0, sz = 0;
        Toll ringing = null;
        for (Toll toll : tolls) {
            if (t >= toll.at - 12 && t < toll.at + 16) swing = sin((t - toll.at + 12) * 0.24) * 0.9f;
            if (t == toll.at - 12) f.sound("block.chain.place", bx, TOP, bz, 2, 0.5f);
            if (t == toll.at && !toll.silent) {
                f.sound("block.bell.use", bx, TOP, bz, 4, 0.6f);
                f.sound("block.bell.resonate", bx, TOP, bz, 3, 0.8f);
                f.notice("Duck!", FROST);
            }
            if (t == toll.lock && !toll.locked) {
                toll.locked = true;
                toll.x = tx();
                toll.z = tz();
                blow(toll.lock, toll.lands, 3, new Hit.Circle(toll.x, toll.z, 1.1f * stage.size(), 0, 2.6f));
                f.sound("block.deepslate.break", toll.x, 4, toll.z, 2, 0.6f);
            }
            if (toll.locked && t >= toll.lock && t < toll.lands + 8) {
                fallingAt = clamp((t - toll.lock) / (float) (toll.lands - toll.lock), 0, 1);
                sx = toll.x;
                sz = toll.z;
                if (t == toll.lands) burst(f, sx, 0.3f, sz, 1.6f);
            }
            if (!toll.silent && t >= toll.at && t < toll.at + Math.round(13 / speed)) ringing = toll;
        }
        float up = smooth(t / 16f);
        float yaw = heading(-bx, -bz);
        on(f, tower).at(bx, -6 * (1 - up), bz);
        on(f, bell).at(bx, TOP - 6 * (1 - up), bz).rotY(yaw).rotX(swing);
        if (fallingAt >= 0) {
            float y = 8 * (1 - fallingAt * fallingAt) + 0.5f * stage.size();
            on(f, stone).at(sx, y, sz).rotY(t * 0.2).rotX(fallingAt * 3);
            if (t % 3 == 0 && fallingAt < 1) f.dust(SILVER, sx, 0.15f, sz, 8, 0.6f, 1.2f);
        }
        if (ringing != null) {
            float r = 1 + speed * (t - ringing.at);
            for (int i = 0; i < PIECES; i++) {
                // Only the part of the ring that faces you is drawn, so it stays thick where it counts
                float a = heading(tx() - bx, tz() - bz) + (i - (PIECES - 1) / 2f) * Math.min(0.34f, 1.05f / r);
                on(f, wave[i]).at(bx + sin(a) * r, 1.9f, bz + cos(a) * r).rotY(a).scale(1, 1, 1);
                if (i % 3 == 0 && t % 2 == 0) f.dust(FROST, bx + sin(a) * r, 1.9f, bz + cos(a) * r, 1, 0.05f, 1.6f);
            }
        }
    }
}
