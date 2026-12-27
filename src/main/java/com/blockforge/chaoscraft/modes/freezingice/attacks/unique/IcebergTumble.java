package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A berg the size of a barn tumbles end over end down the channel and back. Every face it is about to come
 * down on has a cave hollowed out of it: read where the hole is on the standing face, and be where it lands.
 * High on the face means far from the berg, low means close.
 */
public class IcebergTumble extends ZoneScript {
    private static final int HELD = 4;

    private int rolls, rollTicks;
    private float side;
    /** For each roll: the square it starts on, which way it goes, and the hole (column, row). */
    private int[][] plan;
    private Bone frame, forth, back, water;
    private final Bone[] cells = new Bone[9];

    @Override
    protected void build() {
        rolls = Math.round(stage.option("rolls"));
        rollTicks = Math.max(34, Math.round(stage.option("roll-ticks") / stage.speed()));
        side = 6.6f * clamp(stage.size(), 0.9f, 1.25f);
        plan = new int[rolls][];
        rail(fence(0));
        float h = side / 2;
        frame = bone();
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                beam(frame, "blue_ice", a * h, b * h, -h, a * h, b * h, h, 0.4f);
                beam(frame, "blue_ice", a * h, -h, b * h, a * h, h, b * h, 0.4f);
                beam(frame, "blue_ice", -h, a * h, b * h, h, a * h, b * h, 0.4f);
            }
        }
        water = bone();
        box(water, "blue_concrete", 0, 0.04f, 0, side, 0.06f, side - 0.8f);
        forth = bone();
        sides(forth, 1);
        back = bone();
        sides(back, -1);
        float cell = side / 3;
        for (int i = 0; i < 9; i++) {
            Bone tile = cells[i] = bone();
            box(tile, "packed_ice", 0, 0, 0, cell * 0.96f, cell * 0.96f, 0.45f);
            box(tile, "snow_block", cell * 0.12f, -cell * 0.1f, 0, cell * 0.45f, cell * 0.4f, 0.55f).rotZ(i * 0.5);
        }
    }

    /** Every face but the one the holes are in, which looks the way it rolls. */
    private void sides(Bone bone, int way) {
        float h = side / 2;
        box(bone, "light_blue_stained_glass", 0, 0, -way * h, side, side, 0.2f);
        for (int a = -1; a <= 1; a += 2) {
            box(bone, "light_blue_stained_glass", a * h, 0, 0, 0.2f, side, side);
            box(bone, "white_stained_glass", 0, a * h, 0, side, 0.2f, side);
        }
        spike(bone, -h * 0.4f, h, h * 0.2f, 2.2f, 1.0f);
        spike(bone, h * 0.35f, h, -h * 0.35f, 1.5f, 0.8f);
    }

    private int startOf(int i) {
        return stage.warn() + i * rollTicks;
    }

    /**
     * Settles the next roll as the berg comes to rest: it goes after the coldest, and the cave in its face is
     * never over the spot they are standing on.
     */
    private void choose(int i) {
        int square = i == 0 ? 1 : plan[i - 1][0] + plan[i - 1][1];
        Actor prey = ColdKit.coldest(stage);
        int there = Math.max(-1, Math.min(1, Math.round(prey.pos.z / side)));
        int way = there > square ? 1 : there < square ? -1 : square > 0 ? -1 : square < 0 ? 1
                : stage.random.nextBoolean() ? 1 : -1;
        float cell = side / 3, pivot = square * side + way * side / 2;
        int col = Math.max(0, Math.min(2, Math.round(prey.pos.x / cell) + 1));
        int row = (int) Math.floor((prey.pos.z - pivot) * way / cell);
        // Never under their feet, and never further than they can get before it lands
        float reach = (rollTicks - 8) * 0.24f;
        List<Integer> fair = new ArrayList<>();
        int nearest = -1;
        double least = 1e9;
        for (int hole = 0; hole < 9; hole++) {
            if (hole == 4 || hole % 3 == col && hole / 3 == row) continue;
            double far = Math.hypot(prey.pos.x - (hole % 3 - 1) * cell, prey.pos.z - (pivot + way * (hole / 3 + 0.5f) * cell));
            if (far <= reach) fair.add(hole);
            if (far < least) {
                least = far;
                nearest = hole;
            }
        }
        int hole = fair.isEmpty() ? nearest : fair.get(stage.random.nextInt(fair.size()));
        plan[i] = new int[]{square, way, hole % 3, hole / 3};
        replan();
    }

    /** To where the cave will come down, once the last landing is over. */
    @Override
    public Coach coach(int t, Actor me) {
        int i = -1;
        for (int k = 0; k < rolls; k++) if (plan[k] != null && t < lands(k) + HELD) i = k;
        if (i < 0 || i > 0 && t < lands(i - 1) + HELD) return Coach.NONE;
        int[] roll = plan[i];
        float cell = side / 3, pivot = roll[0] * side + roll[1] * side / 2;
        return Coach.run((roll[2] - 1) * cell, pivot + roll[1] * (roll[3] + 0.5f) * cell, "Under the cave");
    }

    private int lands(int i) {
        return startOf(i) + rollTicks;
    }

    @Override
    public int duration() {
        return lands(rolls - 1) + 36;
    }

    @Override
    public Fence fence(int t) {
        // Just inside the banks, so there is no sliver past the berg's edges
        return Fence.box(0, 0, side / 2 - 0.2f, side * 1.5f - 0.35f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        float cell = side / 3;
        for (int i = 0; i < rolls; i++) {
            if (plan[i] == null || t < lands(i) || t >= lands(i) + HELD) continue;
            int[] roll = plan[i];
            float pivot = roll[0] * side + roll[1] * side / 2;
            // The ice it stood on gives way behind it
            zones.add(new Hit.Rect(0, roll[0] * side, side / 2, side / 2 - 0.4f, 0, 0, 5));
            for (int col = 0; col < 3; col++) {
                for (int row = 0; row < 3; row++) {
                    if (col == roll[2] && row == roll[3]) continue;
                    zones.add(new Hit.Rect((col - 1) * cell, pivot + roll[1] * (row + 0.5f) * cell, cell / 2 - 0.05f,
                            cell / 2 - 0.05f, 0, 0, 5));
                }
            }
        }
        return zones;
    }

    @Override
    protected int lead() {
        return Math.max(28, Math.min(rollTicks, 40));
    }

    @Override
    protected void show(int t, Frame f) {
        for (int k = 0; k < rolls; k++) if (t == (k == 0 ? 0 : startOf(k))) choose(k);
        int i = Math.max(0, Math.min(rolls - 1, (t - stage.warn()) / rollTicks));
        int[] roll = plan[i];
        int age = Math.max(0, t - startOf(i));
        int way = roll[1];
        // Stands a while to be read, then goes over, faster and faster
        float u = clamp01((age - rollTicks * 0.55f) / (rollTicks * 0.45f));
        float angle = (float) (u * u * Math.PI / 2);
        float rise = smooth(t / 24f);
        float h = side / 2;
        float pivot = roll[0] * side + way * h;
        float turn = way * angle;
        float cz = pivot + (h * sin(turn) - way * h * cos(turn));
        float cy = h * cos(turn) + way * h * sin(turn) - side * (1 - rise);
        f.bone(frame).at(0, cy, cz).rotX(turn);
        f.bone(way > 0 ? forth : back).at(0, cy, cz).rotX(turn);
        f.bone(way > 0 ? back : forth).hide();
        float cell = side / 3;
        for (int n = 0; n < 9; n++) {
            Frame.State tile = f.bone(cells[n]);
            int col = n % 3, row = n / 3;
            if (col == roll[2] && row == roll[3]) {
                tile.hide();
                continue;
            }
            float x = (col - 1) * cell, ly = (row - 1) * cell, lz = way * h;
            tile.at(x, cy + ly * cos(turn) - lz * sin(turn), cz + ly * sin(turn) + lz * cos(turn)).rotX(turn);
        }
        // A light round the hole on the face, and where it will come down
        float hx = (roll[2] - 1) * cell;
        if (t % 4 == 0 && t < lands(i)) {
            float ly = (roll[3] - 1) * cell, lz = way * (h + 0.3f);
            for (int k = 0; k < 10; k++) {
                double a = k * Math.PI / 5;
                float px = hx + sin(a) * cell * 0.42f, py = ly + cos(a) * cell * 0.42f;
                f.dust(0x66FF99, px, cy + py * cos(turn) - lz * sin(turn), cz + py * sin(turn) + lz * cos(turn), 1, 0, 1.5f);
            }
            dustRing(f, hx, pivot + way * (roll[3] + 0.5f) * cell, cell * 0.4f, 0x66FF99, 12);
        }
        if (age == Math.round(rollTicks * 0.55f) && t < lands(rolls - 1)) {
            f.sound("block.deepslate.break", 0, 2, pivot, 4f, 0.5f);
        }
        Frame.State hole = f.bone(water);
        hole.hide();
        for (int k = 0; k < rolls; k++) {
            if (plan[k] == null) continue;
            int past = t - lands(k);
            if (past >= 0 && past < 14) {
                hole.visible = true;
                hole.at(0, 0, plan[k][0] * side).scale(1, 1, 1);
            }
            if (past != 0) continue;
            float z = (plan[k][0] + plan[k][1]) * side;
            thud(f, 0, z);
            f.sound("entity.generic.explode", 0, 1, z, 4f, 0.5f);
            f.sound("entity.player.splash.high_speed", 0, 1, plan[k][0] * side, 4f, 0.6f);
            f.particle("SPLASH", 0, 0.5f, plan[k][0] * side, 80, 2.2f);
            for (int a = -1; a <= 1; a++) f.particle("SNOWFLAKE", a * h * 0.7f, 0.4f, z, 30, 1.5f);
        }
        if (t == 2) f.notice("Be where the hole in its face will land", 0x66FF99);
        if (t % 6 == 0) frost(f, 0, side + 1, cz, 10, 2);
    }
}
