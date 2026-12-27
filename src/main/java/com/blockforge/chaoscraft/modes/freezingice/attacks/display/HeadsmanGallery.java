package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Five guillotines of ice stand side by side and you stand under them. The blades that are winched up
 * and lit red fall together; the one left hanging is the lane to be in.
 */
public class HeadsmanGallery extends ZoneScript {
    private static final int LANES = 5;
    private static final float WIDE = 2.2f, LONG = 6;

    private boolean[][] safe;
    private int fuse;
    private final Bone[] frames = new Bone[LANES], blades = new Bone[LANES], red = new Bone[LANES],
            calm = new Bone[LANES];
    private Bone rim;

    @Override
    protected void build() {
        fuse = Math.max(34, Math.round(44 / stage.speed()));
        int rounds = Math.round(stage.option("rounds"));
        int open = Math.round(stage.option("safe-lanes"));
        safe = new boolean[rounds][LANES];
        int last = 2;
        for (int r = 0; r < rounds; r++) {
            int lane;
            do lane = stage.random.nextInt(LANES);
            while (lane == last || Math.abs(lane - last) > 3 || r == 0 && lane == 2);
            safe[r][lane] = true;
            last = lane;
            if (open > 1) {
                int other;
                do other = stage.random.nextInt(LANES);
                while (other == lane || r == 0 && other == 2);
                safe[r][other] = true;
            }
        }
        float s = clamp(stage.size(), 0.85f, 1.2f);
        for (int j = 0; j < LANES; j++) {
            Bone frame = frames[j] = bone();
            for (int end = -1; end <= 1; end += 2) {
                for (int side = -1; side <= 1; side += 2) {
                    box(frame, "dark_oak_log", side * 1.02f, 3.4f * s, end * LONG, 0.16f, 6.8f * s, 0.3f);
                }
                box(frame, "dark_oak_log", 0, 6.8f * s, end * LONG, 2.2f, 0.3f, 0.4f);
                icicle(frame, -0.5f, 6.65f * s, end * LONG, 0.7f, 0.18f);
                icicle(frame, 0.4f, 6.65f * s, end * LONG, 1.0f, 0.2f);
            }
            box(frame, "dark_oak_log", 0, 6.95f * s, 0, 0.22f, 0.22f, LONG * 2);
            box(frame, "black_concrete", 0, 0.03f, 0, 0.16f, 0.04f, LONG * 2);

            Bone blade = blades[j] = bone();
            box(blade, "iron_block", 0, 0.6f, 0, 0.18f, 0.55f, LONG * 2 - 0.5f);
            box(blade, "packed_ice", 0, 0.98f, 0, 0.34f, 0.3f, LONG * 2 - 0.3f);
            for (float z = -LONG + 0.8f; z < LONG - 0.5f; z += 1.1f) {
                box(blade, "iron_block", 0, 0.3f, z, 0.12f, 0.5f, 0.5f).rotX(Math.PI / 4);
                icicle(blade, 0.12f, 0.85f, z + 0.5f, 0.35f, 0.12f);
            }
            for (int end = -1; end <= 1; end += 2) {
                box(blade, "iron_chain[axis=y]", 0, 2.0f, end * (LONG - 0.8f), 0.4f, 2.0f, 0.4f);
            }
            red[j] = bone();
            calm[j] = bone();
            for (int end = -1; end <= 1; end += 2) {
                box(red[j], "redstone_block", 0, 7.4f * s, end * LONG, 0.7f, 0.7f, 0.5f).glow(0xFF2222);
                box(calm[j], "sea_lantern", 0, 7.4f * s, end * LONG, 0.5f, 0.5f, 0.4f).glow(0x66FFAA);
            }
        }
        rim = bone();
        IceShapes.rimBox(rim, 5.6f, 5.3f);
    }

    private float x(int lane) {
        return (lane - 2) * WIDE;
    }

    private int start(int r) {
        return stage.warn() + r * (fuse + 16);
    }

    private int chop(int r) {
        return start(r) + fuse;
    }

    @Override
    public int duration() {
        return chop(safe.length - 1) + 26;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 5.4f, 5);
    }

    @Override
    protected int lead() {
        return Math.min(36, fuse - 2);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int r = 0; r < safe.length; r++) {
            if (t < chop(r) || t >= chop(r) + 3) continue;
            for (int j = 0; j < LANES; j++) {
                if (!safe[r][j]) hits.add(new Hit.Rect(x(j), 0, WIDE / 2, LONG, 0, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        int round = -1;
        for (int r = 0; r < safe.length; r++) if (t >= start(r)) round = r;
        float s = clamp(stage.size(), 0.85f, 1.2f);
        for (int j = 0; j < LANES; j++) {
            f.bone(frames[j]).at(x(j), -9 * (1 - rise), 0);
            boolean cocked = round >= 0 && !safe[round][j];
            float y = 3.6f * s;
            float shake = 0;
            if (cocked) {
                int left = chop(round) - t;
                int since = -left;
                if (left > 6) {
                    y = lerp(3.6f, 5.0f, smooth((t - start(round)) / 14f)) * s;
                    if (left < 16) shake = sin(t * 2.7f + j) * 0.05f;
                } else if (left > 0) {
                    float u = 1 - left / 6f;
                    y = 5.0f * s * (1 - u * u);
                } else {
                    y = lerp(0, 3.6f * s, smooth((since - 6) / 10f));
                }
            }
            f.bone(blades[j]).at(x(j) + shake, y - 9 * (1 - rise), 0);
            Frame.State warn = f.bone(red[j]).at(x(j), -9 * (1 - rise), 0);
            Frame.State ok = f.bone(calm[j]).at(x(j), -9 * (1 - rise), 0);
            if (!cocked || t > chop(round)) warn.hide();
            if (cocked || round < 0 || t > chop(round)) ok.hide();
        }
        for (int r = 0; r < safe.length; r++) {
            if (t == start(r)) {
                f.sound("block.chain.place", 0, 5, 0, 4f, 0.5f);
                f.sound("block.piston.extend", 0, 5, 0, 3f, 0.5f);
            }
            if (t > start(r) && t < chop(r) && (chop(r) - t) % 8 == 0) f.sound("block.chain.step", 0, 6, 0, 3f, 0.7f);
            if (t == chop(r)) {
                f.sound("block.anvil.land", 0, 1, 0, 3f, 0.7f);
                f.sound("item.trident.hit_ground", 0, 1, 0, 3f, 0.5f);
                for (int j = 0; j < LANES; j++) {
                    if (safe[r][j]) continue;
                    for (float z = -5; z <= 5; z += 2.5f) {
                        f.particle("CRIT", x(j), 0.3f, z, 8, 0.4f);
                        frost(f, x(j), 0.4f, z, 8, 0.7f);
                    }
                    chill(f, 2, x(j), 0, 1.2f);
                }
            }
        }
        if (round >= 0 && t < chop(round) && t % 4 == 0) {
            for (int j = 0; j < LANES; j++) {
                if (!safe[round][j]) f.particle("WHITE_ASH", x(j), 3, sin(t + j) * 4, 6, 0.6f);
            }
        }
        if (t == 4) f.notice("Red blades fall. Stand under the green lamp", 0x9FE8FF);
    }
}
