package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A spiked press comes down to the height of your shoulders and stays there. Keep ducked and creep to
 * the hole in it before it slams to the floor. Then it lifts, only as far, and opens a new hole.
 */
class CrusherCeiling extends Dart {
    private static final int SIDE = 8;
    private static final float TILE = 1.75f, ALL = 9;

    private Bone frame, rim;
    private Bone[] tiles;
    private float[][] hole;

    @Override
    protected void build() {
        hole = new float[count("rounds")][];
        tiles = new Bone[SIDE * SIDE];
        for (int k = 0; k < tiles.length; k++) {
            tiles[k] = bone();
            tiles[k].add(block((k + k / SIDE) % 2 == 0 ? "deepslate_tiles" : "polished_blackstone", 0, 2.05f, 0,
                    TILE, 0.5f, TILE));
            tiles[k].add(block("iron_block", 0, 1.68f, 0, 0.22f, 0.26f, 0.22f).rotY(PI / 4));
        }
        frame = bone();
        float edge = SIDE * TILE / 2 + 0.4f;
        for (float x : new float[]{-edge, edge}) {
            for (float z : new float[]{-edge, edge}) {
                frame.add(block("polished_blackstone_bricks", x, 3.5f, z, 0.9f, 7, 0.9f));
                frame.add(block("piston[facing=down]", x, 7.4f, z, 1.1f, 1.1f, 1.1f));
            }
            frame.add(block("iron_block", x, 6.7f, 0, 0.4f, 0.4f, edge * 2));
        }
        rim = bone();
        band(rim, "shroomlight", 1, 20, 0.08f, 0.1f, 0.06f);
        rail(fence(0));
    }

    @Override
    float yard() {
        return 6.5f;
    }

    private int down() {
        return ticks(26, 18);
    }

    private int creep() {
        return ticks(stage.option("creep-ticks"), 56);
    }

    private int gap() {
        return ticks(20, 16);
    }

    /** When the ceiling is low enough to hit a standing head. */
    private int low() {
        return stage.warn() + down();
    }

    private int opens(int i) {
        return low() + gap() + i * (creep() + 6 + gap());
    }

    private int slams(int i) {
        return opens(i) + creep();
    }

    @Override
    public int duration() {
        return slams(count("rounds") - 1) + 40;
    }

    private float radius() {
        return Math.min(2.2f, stage.option("hatch") * Math.max(0.85f, stage.size()));
    }

    @Override
    protected int warningColour() {
        return 0xBB88FF;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t < low() || t > slams(hole.length - 1) + BITE) return hits;
        for (int i = 0; i < hole.length; i++) {
            if (hole[i] != null && t >= opens(i) && t < slams(i) + BITE) {
                hits.add(Hit.outside(hole[i][0], hole[i][1], radius(), t >= slams(i) ? 0 : HIGH, 3));
                return hits;
            }
        }
        hits.add(new Hit.Circle(0, 0, ALL, HIGH, 3));
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float y = 6 * (1 - smooth((t - stage.warn()) / (float) down()));
        int open = -1;
        for (int i = 0; i < hole.length; i++) {
            if (t == opens(i)) {
                float px = stage.target.pos.x, pz = stage.target.pos.z;
                double a = stage.random.nextDouble() * TAU;
                float[] p = within(px + sin(a) * 3, pz + cos(a) * 3, 0, 0, 4.5f);
                if (Math.hypot(p[0] - px, p[1] - pz) < 2.4f) p = within(px - sin(a) * 3, pz - cos(a) * 3, 0, 0, 4.5f);
                if (Math.hypot(p[0] - px, p[1] - pz) < 2.4f) {
                    double r = Math.max(0.1, Math.hypot(px, pz));
                    p = new float[]{(float) (px - px / r * 3), (float) (pz - pz / r * 3)};
                }
                hole[i] = p;
                replan();
                f.sound("block.iron_trapdoor.open", p[0], 2, p[1], 4f, 0.5f);
                f.notice("Creep to the hole!", 0xBB88FF);
            }
            if (hole[i] == null) continue;
            if (t >= opens(i) && t < slams(i) + 8) open = i;
            int since = t - slams(i);
            if (since >= -4 && since < 0) y = -1.6f * (since + 4) / 4f;
            else if (since >= 0 && since < 4) y = -1.6f;
            else if (since >= 4 && since < 12) y = -1.6f + 1.6f * (since - 4) / 8f;
            if (since == -20) f.sound("block.piston.extend", 0, 3, 0, 4f, 0.5f);
            if (since == 0) {
                f.sound("block.anvil.land", 0, 0, 0, 4f, 0.5f);
                f.particle("LARGE_SMOKE", 0, 0.3f, 0, 150, 4);
            }
        }
        // It goes back up for good once the last slam is over
        y += 7 * smooth((t - slams(hole.length - 1) - 14) / 20f);
        for (int k = 0; k < tiles.length; k++) {
            float x = (k % SIDE - (SIDE - 1) / 2f) * TILE, z = (k / SIDE - (SIDE - 1) / 2f) * TILE;
            Frame.State tile = f.bone(tiles[k]).at(x, y, z);
            if (open >= 0 && Math.hypot(x - hole[open][0], z - hole[open][1]) < radius() + 0.45f) tile.hide();
        }
        f.bone(frame).at(0, -8 * (1 - smooth(t / 20f)), 0);
        Frame.State ring = f.bone(rim);
        if (open < 0) ring.hide();
        else {
            float x = hole[open][0], z = hole[open][1];
            ring.at(x, 0, z).scale(radius() - 0.3f, 1, radius() - 0.3f);
            if (t % 3 == 0) {
                halo(f, 0xFFDD66, x, z, radius() - 0.3f, 0.25f, 16);
                f.particle("END_ROD", x, 1.2f, z, 2, 0.3f);
            }
            int to = slams(open) - t;
            if (to > 0 && to <= 24 && to % 6 == 0) f.sound("block.note_block.hat", x, 1, z, 4f, 2 - to / 24f);
        }
        if (t == stage.warn()) {
            f.sound("block.piston.extend", 0, 3, 0, 4f, 0.5f);
            f.notice("Duck and stay ducked!", 0xBB88FF);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        boolean sneak = t >= low() - 6 && t <= slams(hole.length - 1) + BITE;
        for (int i = 0; i < hole.length; i++) {
            if (hole[i] != null && t < slams(i) + BITE) {
                return new Coach(hole[i][0], hole[i][1], false, sneak, false, "Creep to the hole");
            }
        }
        return sneak ? Coach.duck() : Coach.NONE;
    }
}
