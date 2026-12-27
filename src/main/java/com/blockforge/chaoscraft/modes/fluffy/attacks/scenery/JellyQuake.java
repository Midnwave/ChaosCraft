package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Vector3f;

/**
 * The floor is jelly and someone has brought a spoon. Get out from under each great tap, then hop the
 * wobbles that roll away from it across the pudding.
 */
final class JellyQuake extends FluffyYard {
    private static final int SIDE = 5;
    private static final float TILE = 4.2f;
    /** How far a wobble rolls before it dies. */
    private static final float REACH = 10;

    private Bone spoon;
    private Bone[] tiles;
    private float[][] taps;
    private int[] at;
    private int count, ripples, every, lead, made;
    private float pace;

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("taps"));
        ripples = Math.round(stage.option("ripples"));
        lead = Math.max(22, beat(30));
        pace = Math.max(0.24f, Math.min(0.5f, 0.3f * stage.speed()));
        // The wobbles of one tap have mostly run out before the next comes down
        every = Math.max(beat(stage.option("every")), 7 + (ripples - 1) * 14 + (int) (REACH / pace) + 14);
        taps = new float[count][];
        at = new int[count];
        for (int i = 0; i < count; i++) at[i] = stage.warn() + 16 + i * every;

        String[] jelly = {"lime_stained_glass", "red_stained_glass", "yellow_stained_glass",
                "orange_stained_glass", "magenta_stained_glass"};
        tiles = new Bone[SIDE * SIDE];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = bone();
            FluffyShapes.add(tiles[i], jelly[(i * 2 + i / SIDE) % jelly.length], 0, 0, 0, TILE - 0.15f, 0.12f,
                    TILE - 0.15f);
        }
        // The spoon hangs from above, bowl first
        spoon = bone();
        FluffyShapes.disc(spoon, "iron_block", 0, 0.25f, 0, 1.6f, 0.5f);
        FluffyShapes.ring(spoon, "iron_block", 0, 0.55f, 0, 1.55f, 16, 0.3f, 0.3f);
        spoon.add(Shapes.beam("iron_block", new Vector3f(0, 0.8f, 1.0f), new Vector3f(0, 6.5f, 4.8f), 0.6f).ghost());
        spoon.add(Shapes.beam("pink_concrete", new Vector3f(0, 4.5f, 3.45f), new Vector3f(0, 7.4f, 5.35f), 0.85f)
                .ghost());
    }

    @Override
    public int duration() {
        return at[count - 1] + ripples * 14 + (int) (REACH / pace) + 30;
    }

    /** Picks where a tap lands: on a player, or a step to the side of one. */
    private void aimTap(int i) {
        Actor who = stage.actors.get(i % stage.actors.size());
        float[] you = aim(who, 0.5f);
        if (i % 2 == 1) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float off = 1 + stage.random.nextFloat() * 1.2f;
            you = new float[]{you[0] + sin(a) * off, you[1] + cos(a) * off};
        }
        taps[i] = you;
        float x = you[0], z = you[1];
        int lands = at[i];
        plan(lands, lands + 3, new Hit.Circle(x, z, 1.5f * size, 0, 3));
        float v = pace;
        for (int r = 0; r < ripples; r++) {
            int born = lands + 7 + r * 14;
            plan(born, born + (int) ((REACH - 1.2f) / v),
                    k -> new Hit.Ring(x, z, 1.2f + (k - born) * v, 0.55f * size, 0, 0.55f));
        }
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 18f);
        while (made < count && t >= at[made] - lead && t > 0) aimTap(made++);

        for (int i = 0; i < tiles.length; i++) {
            float x = (i % SIDE - 2) * TILE, z = (i / SIDE - 2) * TILE;
            float lift = 0;
            for (Hit hit : dangers.at(t)) {
                if (!(hit instanceof Hit.Ring ring)) continue;
                float off = Math.abs((float) Math.hypot(x - ring.x(), z - ring.z()) - ring.radius());
                if (off < 2.4f) lift = Math.max(lift, (2.4f - off) * 0.12f);
            }
            float idle = sin(t * 0.11 + i * 1.9) * 0.015f;
            f.bone(tiles[i]).at(x, (0.06f + lift + idle) * rise - 0.2f * (1 - rise), z);
        }

        // The spoon swings over to the next spot, winds up and comes down
        int next = 0;
        while (next < made - 1 && t > at[next] + 8) next++;
        if (made > 0 && taps[next] != null) {
            float[] to = taps[next];
            float[] from = next == 0 ? new float[]{0, 0} : taps[next - 1];
            float over = smooth((t - (at[next] - lead)) / (lead * 0.6f));
            float x = lerp(from[0], to[0], over), z = lerp(from[1], to[1], over);
            int left = at[next] - t;
            float y = left > 6 ? 6 + smooth((lead - left) / (float) lead) * 2 : left >= 0 ? left * 1.3f
                    : Math.min(6, -left * 0.75f);
            f.bone(spoon).at(x, y * rise + 8 * (1 - rise), z).rotX(left > 0 ? -0.15 : 0).scale(size);
            if (left > 0 && t % 4 == 0) f.warn(new Hit.Circle(to[0], to[1], 1.5f * size, 0, 3), 0xFF3070);
            if (left == 16) f.sound("block.note_block.didgeridoo", to[0], 3, to[1], 3f, 1.4f);
            if (left == 0) {
                f.sound("block.slime_block.fall", to[0], 0, to[1], 4f, 0.6f);
                f.sound("block.anvil.land", to[0], 0, to[1], 1f, 1.8f);
                f.particle("ITEM_SLIME", to[0], 0.5f, to[1], 60, 1.4f);
                f.particle("CLOUD", to[0], 0.3f, to[1], 12, 1f);
            }
        } else {
            f.bone(spoon).at(0, 9 + 6 * (1 - rise), 0);
        }
        for (Hit hit : dangers.at(t)) {
            if (!(hit instanceof Hit.Ring ring)) continue;
            int dots = Math.min(36, 10 + (int) (ring.radius() * 3));
            for (int i = 0; i < dots; i++) {
                double a = Math.PI * 2 * i / dots;
                float x = ring.x() + sin(a) * ring.radius(), z = ring.z() + cos(a) * ring.radius();
                if (Math.hypot(x, z) < 10.5) f.dust(0x8CFF5A, x, 0.35f, z, 1, 0, 1.6f);
            }
        }
        if (t % 7 == 0) f.particle("ITEM_SLIME", sin(t * 0.7) * 7, 0.2f, cos(t * 1.1) * 7, 4, 0.6f);
    }
}
