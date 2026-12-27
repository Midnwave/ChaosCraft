package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A narrow ledge under an overhang of snow. It lets go at one end and the fall runs along the ledge:
 * sprint ahead of it, mind the lumps that drop early, and be ready to run back the other way.
 */
final class FallingCornice extends Reflex {
    private static final float WIDE = 3.5f, DEEP = 8, FROM = 8.5f, TO = -3.5f, LUMP = 1.3f;
    private static final int TELL = 24, REST = 22, ROWS = 11;
    private static final float ROW = 1.5f;

    private int waves, lumps;
    private float speed, hang;
    private float[][] lump;
    private int[] lumpAt;
    private Bone cliffs;
    private final Bone[] rows = new Bone[ROWS];
    private Bone[] chunks;

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDE, DEEP);
    }

    @Override
    protected void edge(Bone bone) {
        rimBox(bone, WIDE + 0.4f, DEEP + 0.4f);
    }

    @Override
    protected void make() {
        waves = count("waves");
        lumps = count("lumps");
        speed = fast(stage.option("fall-speed"), 0.15f, 0.25f);
        hang = 6;
        lump = new float[waves * lumps][];
        lumpAt = new int[waves * lumps];
        for (int w = 0; w < waves; w++) {
            float from = w % 2 == 0 ? -1 : 1;
            int side = sign();
            for (int j = 0; j < lumps; j++) {
                float z = from * (4.5f - 8f * (j + 0.5f) / lumps);
                lump[w * lumps + j] = new float[]{side * 1.7f, z};
                side = -side;
                // It drops a little before the main fall gets there
                float ran = Math.abs(z - from * FROM) / speed;
                lumpAt[w * lumps + j] = start(w) + TELL + Math.round(ran) - 14;
            }
        }
        cliffs = bone();
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 6; i++) {
                float z = -7.5f + i * 3;
                box(cliffs, i % 2 == 0 ? "stone" : "andesite", s * 5.1f, 2.5f + (i % 3) * 0.3f, z, 1.6f,
                        5.0f + (i % 3) * 0.6f, 3.1f);
                box(cliffs, "snow_block", s * 4.6f, 5.4f + (i % 3) * 0.6f, z, 2.2f, 0.7f, 3.0f);
                icicle(cliffs, s * 3.9f, 5.2f, z + 0.6f, 1.4f, 0.35f);
            }
        }
        for (int r = 0; r < ROWS; r++) {
            Bone row = rows[r] = bone();
            box(row, "snow_block", -2.2f, 0, 0, 2.6f, 0.9f, 1.3f).rotY(0.15);
            box(row, "powder_snow", 0.3f, 0.2f, 0.1f, 2.4f, 1.1f, 1.2f).rotY(-0.2);
            box(row, "snow_block", 2.4f, -0.05f, -0.1f, 2.3f, 0.8f, 1.35f).rotY(0.1);
            box(row, "packed_ice", -0.9f + (r % 3), 0.5f, 0, 0.8f, 0.7f, 0.7f).rotY(r).rotZ(0.4);
        }
        chunks = new Bone[lump.length];
        for (int i = 0; i < chunks.length; i++) {
            chunks[i] = bone();
            orb(chunks[i], "snow_block", 0, 0, 0, 0.9f);
            orb(chunks[i], "packed_ice", 0.4f, 0.3f, 0.2f, 0.4f);
        }
    }

    private int span() {
        return TELL + (int) Math.ceil((FROM - TO) / speed) + REST;
    }

    private int start(int w) {
        return stage.warn() + w * span();
    }

    @Override
    public int duration() {
        return start(waves) + 8;
    }

    /** Where the front of wave w is at tick t, or NaN when it is not running. */
    private float front(int w, int t) {
        int u = t - start(w) - TELL;
        if (u < 0) return Float.NaN;
        float run = u * speed;
        if (run > FROM - TO) return Float.NaN;
        return (w % 2 == 0 ? -1 : 1) * (FROM - run);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int w = 0; w < waves; w++) {
            float z = front(w, t);
            if (!Float.isNaN(z)) hits.add(new Hit.Rect(0, z, WIDE + 0.4f, 0.75f, 0, 0, 4));
        }
        for (int i = 0; i < lump.length; i++) {
            if (t >= lumpAt[i] && t < lumpAt[i] + 3) {
                hits.add(new Hit.Circle(lump[i][0], lump[i][1], LUMP, 0, 3));
            }
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int w = Math.max(0, Math.min(waves - 1, (t - stage.warn()) / span()));
        float from = w % 2 == 0 ? -1 : 1;
        float x = clamp(me.pos.x, -2.4f, 2.4f);
        // Pass each loose lump on the other side of the ledge
        float next = 99;
        for (int j = 0; j < lumps; j++) {
            int i = w * lumps + j;
            float ahead = (me.pos.z - lump[i][1]) * from;
            if (t < lumpAt[i] + 3 && ahead > -2.2f && ahead < next) {
                next = ahead;
                x = -Math.signum(lump[i][0]) * 1.9f;
            }
        }
        return steer(me, x, -from * 6.8f, "Sprint ahead of the fall!");
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(cliffs).at(0, -8 * (1 - rise), 0);
        for (int r = 0; r < ROWS; r++) {
            float z = -7.5f + r * ROW;
            Frame.State row = f.bone(rows[r]);
            row.hide();
            for (int w = 0; w < waves; w++) {
                float from = w % 2 == 0 ? -1 : 1;
                if ((z - TO * from) * from < -0.5f) continue;
                int lands = start(w) + TELL + Math.round(Math.abs(z - from * FROM) / speed);
                int u = t - lands;
                if (u < -hang || u > 16) continue;
                float fall = u < 0 ? -u / hang : 0;
                row.at(0, 0.3f + 6 * fall * fall - 1.6f * smooth((u - 6) / 10f), z);
                if (u == 0) {
                    f.particle("SNOWFLAKE", 0, 0.6f, z, 40, 2);
                    f.particle("POOF", 0, 0.4f, z, 10, 1.8f);
                    if (r % 2 == 0) f.sound("block.powder_snow.break", 0, 0.5f, z, 4f, 0.5f);
                }
            }
        }
        for (int w = 0; w < waves; w++) {
            float from = w % 2 == 0 ? -1 : 1;
            int u = t - start(w);
            if (u == 0) {
                f.sound("entity.lightning_bolt.thunder", 0, 6, from * DEEP, 3f, 1.6f);
                f.sound("block.snow.break", 0, 5, from * DEEP, 4f, 0.5f);
                f.notice("It is giving way! Run!", 0xFFFFFF);
            }
            if (u >= 0 && u < TELL && t % 2 == 0) f.particle("SNOWFLAKE", 0, 5, from * 7.5f, 20, 2.5f);
            float z = front(w, t);
            if (!Float.isNaN(z) && t % 8 == 0) {
                for (int k = -1; k <= 1; k++) chill(f, 2, k * 2.2f, z, 0.9f);
                f.sound("entity.generic.explode", 0, 1, z, 1.5f, 0.5f);
            }
        }
        for (int i = 0; i < chunks.length; i++) {
            Frame.State chunk = f.bone(chunks[i]);
            int u = t - lumpAt[i];
            if (u < -22 || u > 8) {
                chunk.hide();
                continue;
            }
            float fall = u < -10 ? 1 : u < 0 ? -u / 10f : 0;
            chunk.at(lump[i][0], 0.7f + 5.5f * fall * fall - 1.8f * smooth(u / 8f), lump[i][1]).rotY(i).rotX(u * 0.1f);
            if (u == 0) thud(f, lump[i][0], lump[i][1]);
            if (u < 0 && t % 3 == 0) f.dust(0xFF6644, lump[i][0], 0.2f, lump[i][1], 8, 0.8f, 1.6f);
        }
    }
}
