package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyZone;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * An earthquake drill, a bit too real. Cracks shoot out from a buried spot straight towards you: step
 * off them before they open, then hop the shock wave that follows.
 */
class EarthquakeDrill extends ToyZone {
    private static final float YARD = 11f;
    private static final float FAR = 18f;
    private static final int OPEN = 12;
    private static final int CRACKS = 8;

    private Bone room;
    private Bone[] cracks, chunks, rubble;
    private int quakes, fingers, gap, fuse;
    private float width, ringSpeed;
    private float[][] epicentre, angles;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        quakes = Math.round(stage.option("quakes"));
        fingers = Math.round(stage.option("cracks"));
        fuse = beat(stage.option("crack-warning"), 24);
        ringSpeed = 0.34f * stage.speed();
        width = 0.75f * stage.size();
        // The next one does not start until this wave has passed
        gap = fuse + OPEN + beat(48, 34);
        epicentre = new float[quakes][];
        angles = new float[quakes][];
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < quakes; i++) {
            epicentre[i] = new float[]{sin(a) * 8, cos(a) * 8};
            a += Math.PI * (0.6 + stage.random.nextDouble() * 0.8);
        }

        room = bone();
        for (int i = 0; i < 6; i++) {
            double s = Math.PI * 2 * i / 6 + 0.3;
            float x = sin(s) * 12.5f;
            float z = cos(s) * 12.5f;
            room.add(Toy.box("stripped_oak_log", x, 2, z, 0.6f, 4, 0.6f));
            room.add(Toy.box("yellow_concrete", x, 4.3f, z, 1.6f, 0.7f, 0.2f).rotY(s));
            room.add(Toy.box("black_concrete", x * 0.99f, 4.3f, z * 0.99f, 0.3f, 0.5f, 0.1f).rotY(s));
        }
        cracks = new Bone[CRACKS];
        for (int i = 0; i < CRACKS; i++) {
            cracks[i] = bone();
            // A zigzag one block long, stretched to length as the crack runs
            for (int k = 0; k < 6; k++) {
                cracks[i].add(Toy.box("black_concrete", (k % 2 == 0 ? 0.12f : -0.12f), 0.06f, (k + 0.5f) / 6f, 0.3f, 0.1f, 0.19f));
            }
        }
        chunks = new Bone[28];
        for (int i = 0; i < chunks.length; i++) {
            chunks[i] = bone();
            chunks[i].add(Toy.box(i % 3 == 0 ? "stone" : "cobblestone", 0, 0.25f, 0, 0.8f, 0.5f, 0.6f));
        }
        rubble = new Bone[10];
        for (int i = 0; i < rubble.length; i++) {
            rubble[i] = bone();
            rubble[i].add(Toy.box(i % 2 == 0 ? "cracked_stone_bricks" : "andesite", 0, 0, 0, 0.5f, 0.4f, 0.45f));
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int start(int i) {
        return stage.warn() + i * gap;
    }

    @Override
    public int duration() {
        return start(quakes - 1) + gap + 40;
    }

    /** The cracks of one quake: one through each player, the others fanned out either side. */
    private void aim(int q) {
        float[] e = epicentre[q];
        List<Float> list = new ArrayList<>();
        for (Actor actor : stage.actors) {
            Vector3f at = ahead(actor, 8, Fence.circle(0, 0, YARD));
            list.add((float) Math.atan2(at.x - e[0], at.z - e[1]));
        }
        float first = list.get(0);
        for (int i = 1; i < fingers && list.size() < CRACKS; i++) {
            float side = i % 2 == 0 ? -1 : 1;
            list.add(first + side * ((i + 1) / 2) * (0.48f + stage.random.nextFloat() * 0.12f));
        }
        angles[q] = new float[list.size()];
        for (int i = 0; i < list.size(); i++) angles[q][i] = list.get(i);
        replan();
    }

    private Hit.Lane crack(int q, int i) {
        float[] e = epicentre[q];
        float a = angles[q][i];
        return new Hit.Lane(e[0], e[1], e[0] + sin(a) * FAR, e[1] + cos(a) * FAR, width, 0, 4);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int q = 0; q < quakes; q++) {
            if (angles[q] == null) continue;
            int open = start(q) + fuse;
            if (t >= open && t < open + 4) {
                for (int i = 0; i < angles[q].length; i++) hits.add(crack(q, i));
            }
            float r = (t - open - OPEN) * ringSpeed;
            if (r > 0.5f && r < FAR) hits.add(new Hit.Ring(epicentre[q][0], epicentre[q][1], r, 0.7f, 0, 0.6f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int q = 0; q < quakes; q++) if (t == start(q)) aim(q);
        float down = sunk(t);
        float shake = 0;
        int chunk = 0;
        int lines = 0;
        int falling = 0;
        for (int q = 0; q < quakes; q++) {
            if (angles[q] == null) continue;
            float[] e = epicentre[q];
            int since = t - start(q);
            int open = fuse;
            if (since == 0) f.sound("entity.warden.heartbeat", e[0], 1, e[1], 4f, 0.7f);
            if (since >= 0 && since < open + 16) {
                float grow = smooth(since / (float) Math.max(1, open - 8));
                float wide = since < open ? 0.5f : 1.8f * (1 - smooth((since - open - 8) / 8f));
                for (int i = 0; i < angles[q].length && lines < CRACKS; i++) {
                    f.bone(cracks[lines++]).at(e[0], 0, e[1]).rotY(angles[q][i])
                            .scale(Math.max(0.05f, wide), 1, Math.max(0.2f, grow * FAR));
                    if (since < open) mark(f, t, crack(q, i));
                }
                if (since < open) {
                    shake = since > open - 14 ? sin(t * 2.6) * 0.1f : 0;
                    if (t % 5 == 0) f.particle("SMOKE", e[0], 0.3f, e[1], 8, 0.6f);
                }
            }
            if (since == open) {
                f.sound("entity.generic.explode", e[0], 0.5f, e[1], 3f, 0.7f);
                f.sound("block.deepslate.break", 0, 0.5f, 0, 3f, 0.6f);
                for (int i = 0; i < angles[q].length; i++) {
                    for (int k = 1; k <= 8; k++) {
                        float d = k * 2;
                        f.particle("POOF", e[0] + sin(angles[q][i]) * d, 0.5f, e[1] + cos(angles[q][i]) * d, 4, 0.4f);
                    }
                }
            }
            float r = (since - open - OPEN) * ringSpeed;
            if (r > 0.3f && r < FAR) {
                if (since - open - OPEN < 2) f.sound("block.gravel.break", e[0], 0.5f, e[1], 4f, 0.5f);
                for (int i = 0; i < chunks.length && chunk < chunks.length; i++) {
                    double a = Math.PI * 2 * i / chunks.length;
                    float x = e[0] + sin(a) * r;
                    float z = e[1] + cos(a) * r;
                    if (Math.hypot(x, z) > YARD + 1.5f) continue;
                    f.bone(chunks[chunk++]).at(x, Math.abs(sin(t * 0.5 + i)) * 0.08f - 0.05f, z).rotY(a);
                    if ((t + i) % 4 == 0) f.particle("POOF", x, 0.3f, z, 1, 0.2f);
                }
            }
            // Bits of the ceiling come down at the edges while it shakes
            if (since >= open - 12 && since < open + 10) {
                for (int i = 0; i < 5 && falling < rubble.length; i++) {
                    double a = q * 1.7 + i * 2.51;
                    float y = Math.max(0.2f, 7 - (since - open + 12) * 0.32f - i % 3 * 0.4f);
                    f.bone(rubble[falling++]).at(sin(a) * (9 + i % 3), y, cos(a) * (9 + i % 3)).rotY(a).rotX(since * 0.2);
                }
            }
        }
        for (int i = lines; i < CRACKS; i++) f.bone(cracks[i]).hide();
        for (int i = chunk; i < chunks.length; i++) f.bone(chunks[i]).hide();
        for (int i = falling; i < rubble.length; i++) f.bone(rubble[i]).hide();
        f.bone(room).at(shake, -down, shake * 0.6f);
        if (t == duration() - 24) f.notice("Drill over. Well done, everyone", 0x80FF80);
        cheer(t, f);
    }
}
