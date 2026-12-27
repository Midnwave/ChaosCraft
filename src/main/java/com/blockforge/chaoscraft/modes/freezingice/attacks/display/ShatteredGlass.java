package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A tall winter looking-glass has burst. Gather its shards before what lived inside finds its way out.
 * The empty frame fires where you stand, and at the same moment where your reflection stands.
 */
public class ShatteredGlass extends FrostJob {
    private static final float MZ = 9.2f, FUSE = 30;

    private int count, gap;
    private final Tasks.Pickups shards = new Tasks.Pickups();
    private final List<float[]> shots = new ArrayList<>();
    private int[] takenAt;
    private Bone frame, thing, glass;
    private Bone[] pieces, near, far;

    @Override
    protected void make() {
        count = Math.round(stage.option("shards"));
        gap = Math.max(34, Math.round(stage.option("beam-gap") / stage.speed()));
        float turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, i % 2 == 0 ? 5.2f : 7.4f, turn);
            shards.add(at[0], Math.min(at[1], 7.6f));
        }
        takenAt = new int[count];
        float s = clamp(stage.size(), 0.85f, 1.25f);

        frame = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(frame, "dark_oak_log", side * 2.1f * s, 2.8f * s, 0, 0.45f, 5.0f * s, 0.45f);
            box(frame, "gold_block", side * 2.1f * s, 5.45f * s, 0, 0.6f, 0.4f, 0.6f);
            box(frame, "gold_block", side * 2.1f * s, 0.35f, 0, 0.7f, 0.7f, 0.7f);
            beam(frame, "gold_block", side * 2.1f * s, 5.6f * s, 0, side * 0.4f, 6.7f * s, 0, 0.28f);
            icicle(frame, side * 1.4f * s, 5.1f * s, 0, 1.2f, 0.24f);
            icicle(frame, side * 0.6f * s, 5.1f * s, 0, 0.7f, 0.2f);
        }
        box(frame, "dark_oak_log", 0, 5.3f * s, 0, 4.6f * s, 0.45f, 0.45f);
        box(frame, "dark_oak_log", 0, 0.35f, 0, 4.6f * s, 0.45f, 0.45f);
        orb(frame, "gold_block", 0, 6.8f * s, 0, 0.4f);
        orb(frame, "sea_lantern", 0, 6.8f * s, -0.3f, 0.18f);
        box(frame, "black_concrete", 0, 2.8f * s, 0.18f, 3.8f * s, 4.6f * s, 0.08f);

        thing = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(thing, "white_concrete", side * 0.4f, 3.7f * s, 0, 0.26f, 0.16f, 0.06f).glow(0xFFFFFF);
        }
        box(thing, "gray_concrete", 0, 2.7f * s, 0.06f, 1.3f, 1.4f, 0.04f);
        box(thing, "gray_concrete", 0, 3.7f * s, 0.07f, 1.7f, 0.9f, 0.04f);
        for (int side = -1; side <= 1; side += 2) {
            beam(thing, "gray_concrete", side * 0.6f, 3.2f * s, 0.05f, side * 1.6f, 1.6f * s, -0.1f, 0.2f);
        }

        glass = bone();
        box(glass, "light_blue_stained_glass", 0, 2.8f * s, -0.1f, 3.8f * s, 4.6f * s, 0.06f);

        pieces = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone piece = pieces[i] = bone();
            box(piece, "white_stained_glass", 0, 0, 0, 0.55f, 0.85f, 0.08f).rotZ(0.4 + i);
            box(piece, "light_blue_stained_glass", 0.12f, 0.15f, 0.02f, 0.4f, 0.55f, 0.08f).rotZ(-0.5 - i).glow(0xCCF4FF);
            box(piece, "iron_block", -0.1f, -0.2f, 0, 0.1f, 0.7f, 0.1f).rotZ(0.4 + i);
        }
        near = new Bone[2];
        far = new Bone[2];
        for (int i = 0; i < 2; i++) {
            bar(near[i] = bone(), "light_blue_stained_glass", 0.8f);
            bar(far[i] = bone(), "white_stained_glass", 0.8f);
        }
    }

    @Override
    protected int window() {
        return count * 45 + 130;
    }

    @Override
    protected String task() {
        return "Gather the shards. Mind your reflection";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    /** The beam through a spot, as far as it goes. */
    private Hit beamTo(float x, float z) {
        float dx = x, dz = z - MZ;
        float d = Math.max(0.1f, length(dx, dz));
        return new Hit.Lane(0, MZ, dx / d * 22, MZ + dz / d * 22, 1.3f, 0, 3);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] shot : shots) {
            if (t < shot[2] || t >= shot[2] + 3) continue;
            zones.add(beamTo(shot[0], shot[1]));
            zones.add(beamTo(-shot[0], shot[1]));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int took = shards.take(stage.actors);
        if (took >= 0) {
            takenAt[took] = t;
            f.sound("block.amethyst_block.chime", shards.x(took), 1, shards.z(took), 3f, 1.2f);
            f.particle("END_ROD", shards.x(took), 1, shards.z(took), 12, 0.3f);
        }
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            Actor prey = stage.actors.get(shots.size() % stage.actors.size());
            shots.add(new float[]{prey.pos.x, prey.pos.z, t + FUSE});
            replan();
        }
    }

    @Override
    protected boolean done() {
        return shards.all();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float s = clamp(stage.size(), 0.85f, 1.25f);
        f.bone(frame).at(0, -7 * (1 - rise), MZ);
        Frame.State ghost = f.bone(thing).at(sin(t * 0.05f) * 0.3f, -7 * (1 - rise), MZ);
        Frame.State whole = f.bone(glass).at(0, 0, MZ);
        if (succeeded()) ghost.hide();
        else whole.hide();
        if (t == succeededAt()) f.sound("block.glass.place", 0, 3, MZ, 4f, 0.5f);

        for (int i = 0; i < count; i++) {
            Frame.State piece = f.bone(pieces[i]);
            float x = shards.x(i), z = shards.z(i);
            if (!shards.taken(i)) {
                piece.at(x, 0.8f * rise + 0.15f * sin(t * 0.2 + i), z).rotY(t * 0.09 + i);
                if (t % 10 == i) f.particle("WAX_OFF", x, 1, z, 2, 0.3f);
                continue;
            }
            // Flies home into its place in the frame
            float u = smooth((t - takenAt[i]) / 14f);
            if (succeeded()) {
                piece.hide();
                continue;
            }
            float hx = -1.2f + (i % 3) * 1.2f, hy = (1.2f + (i / 3) * 1.4f) * s;
            piece.at(lerp(x, hx, u), lerp(1, hy, u) + 3 * sin(Math.PI * u), lerp(z, MZ - 0.2f, u)).rotY(u * 6.28);
        }

        for (int i = 0; i < 2; i++) {
            f.bone(near[i]).hide();
            f.bone(far[i]).hide();
        }
        int used = 0;
        for (float[] shot : shots) {
            int left = (int) shot[2] - t;
            if (succeeded() || left > FUSE || left < -5) continue;
            if (left == (int) FUSE) f.sound("block.conduit.attack.target", 0, 3, MZ, 3f, 0.6f);
            if (left == 0) {
                f.sound("block.glass.break", shot[0], 1, shot[1], 4f, 0.6f);
                f.sound("entity.guardian.attack", 0, 3, MZ, 3f, 1.6f);
                chill(f, 1, 0, 0, 10);
            }
            Hit.Lane a = (Hit.Lane) beamTo(shot[0], shot[1]), b = (Hit.Lane) beamTo(-shot[0], shot[1]);
            if (left > 0 && t % 3 == 0) {
                for (float u = 0.08f; u < 0.9f; u += 0.09f) {
                    f.dust(0x66CCFF, a.x2() * u, lerp(2.6f, 0.3f, Math.min(1, u * 2)), lerp(MZ, a.z2(), u), 1, 0.1f, 1.3f);
                    f.dust(0xEEEEFF, b.x2() * u, lerp(2.6f, 0.3f, Math.min(1, u * 2)), lerp(MZ, b.z2(), u), 1, 0.1f, 1.3f);
                }
            }
            if (left <= 0 && used < 2) {
                stretch(f, near[used], 0, 1.1f, MZ, a.x2(), 1.1f, a.z2()).visible = true;
                stretch(f, far[used], 0, 1.1f, MZ, b.x2(), 1.1f, b.z2()).visible = true;
                used++;
                for (float u = 0.1f; u < 0.8f; u += 0.1f) {
                    frost(f, a.x2() * u, 1, lerp(MZ, a.z2(), u), 3, 0.4f);
                    frost(f, b.x2() * u, 1, lerp(MZ, b.z2(), u), 3, 0.4f);
                }
            }
        }
        if (t == 2) f.sound("block.glass.break", 0, 3, MZ, 4f, 0.4f);
        if (t % 50 == 20 && !succeeded()) f.sound("entity.illusioner.mirror_move", 0, 3, MZ, 3f, 0.6f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return shards.coach(me, "Gather the shards");
    }
}
