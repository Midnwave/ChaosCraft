package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * An old stone circle that once sang the thaw. The stones light in turn: tread their plates in that
 * order while wraiths rake the circle, low to be hopped or high to be ducked.
 */
public class StandingStones extends FrostJob {
    private static final int STONES = 6, FLY = 34;
    private static final float RING = 9, PLATE = 6.8f, ON = 1.3f;

    private int steps, gap, done, standing, wrong;
    private float turn;
    private int[] order;
    private final List<float[]> rakes = new ArrayList<>();
    private Bone[] stones, runes, plates, flares;
    private Bone altar;

    @Override
    protected void make() {
        steps = Math.round(stage.option("stones"));
        gap = Math.max(36, Math.round(stage.option("rake-gap") / stage.speed()));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < STONES; i++) left.add(i);
        order = new int[steps];
        for (int k = 0; k < steps; k++) order[k] = left.remove(stage.random.nextInt(left.size()));

        stones = new Bone[STONES];
        runes = new Bone[STONES];
        plates = new Bone[STONES];
        flares = new Bone[STONES];
        for (int i = 0; i < STONES; i++) {
            Bone stone = stones[i] = bone();
            float h = 4.2f + (i % 3) * 0.5f;
            box(stone, "cobbled_deepslate", 0, h / 2, 0, 1.6f, h, 0.8f).rotY(0.08 * (i % 3 - 1));
            box(stone, "deepslate", 0, h + 0.2f, 0, 1.2f, 0.45f, 0.75f).rotZ(0.12 * (i % 2 == 0 ? 1 : -1));
            box(stone, "mossy_cobblestone", 0.3f, 0.5f, -0.1f, 1.2f, 1.0f, 0.9f).rotY(0.3);
            box(stone, "snow_block", 0, h + 0.5f, 0, 1.0f, 0.14f, 0.7f);
            icicle(stone, 0.55f, h, -0.45f, 0.9f, 0.2f);
            icicle(stone, -0.5f, h - 0.1f, -0.45f, 0.6f, 0.17f);
            // Every stone is cut with its own mark
            Bone rune = runes[i] = bone();
            int bars = 1 + i % 3;
            for (int b = 0; b < bars; b++) {
                box(rune, "sea_lantern", (b - (bars - 1) / 2f) * 0.36f, 2.6f, -0.47f, 0.14f, 1.1f, 0.06f).glow(0x55FFDD);
            }
            box(rune, "sea_lantern", 0, i < 3 ? 3.35f : 1.85f, -0.47f, 0.8f, 0.14f, 0.06f).glow(0x55FFDD);
            Bone plate = plates[i] = bone();
            disc(plate, "polished_deepslate", ON, 0.08f, 0.04f, 4);
            ring(plate, "stone_bricks", ON + 0.1f, 14, 0.2f, 0.12f, 0.08f);
            Bone flare = flares[i] = bone();
            ring(flare, "sea_lantern", ON, 16, 0.18f, 0.1f, 0.2f);
            box(flare, "light_blue_stained_glass", 0, 1.8f, 0, 0.5f, 3.4f, 0.5f).rotY(Math.PI / 4);
        }
        altar = bone();
        box(altar, "chiseled_deepslate", 0, 0.5f, 0, 1.8f, 1.0f, 1.8f);
        box(altar, "polished_deepslate", 0, 1.15f, 0, 2.3f, 0.3f, 2.3f);
        orb(altar, "blue_ice", 0, 1.9f, 0, 0.45f);
    }

    @Override
    protected int window() {
        return steps * 80 + 170;
    }

    @Override
    protected String task() {
        return "Tread the plates in the order the stones light";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private float[] plate(int i) {
        return around(i, STONES, PLATE, turn);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] rake : rakes) {
            if (t < rake[3] || t >= rake[3] + 3) continue;
            boolean high = rake[4] > 0;
            float dx = sin(rake[2]) * 14, dz = cos(rake[2]) * 14;
            zones.add(new Hit.Lane(rake[0] - dx, rake[1] - dz, rake[0] + dx, rake[1] + dz, 2.0f, high ? 1.55f : 0,
                    high ? 2.6f : 0.6f));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int on = -1;
        for (Actor actor : stage.actors) {
            for (int i = 0; i < STONES; i++) {
                float[] p = plate(i);
                if (actor.distanceXZ(p[0], p[1]) <= ON && actor.air < 1.3f) on = i;
            }
        }
        boolean trodden = false;
        for (int k = 0; k < done; k++) trodden |= order[k] == on;
        if (on >= 0 && on == order[done]) {
            if (++standing >= 3) {
                float[] p = plate(on);
                done++;
                standing = 0;
                f.sound("block.note_block.chime", p[0], 2, p[1], 4f, 0.6f + done * 0.18f);
                f.particle("END_ROD", p[0], 1, p[1], 30, 0.6f);
            }
            wrong = 0;
        } else if (on >= 0 && !trodden) {
            // Lingering on the wrong plate undoes it all; running over one does not
            if (++wrong == 14 && done > 0) {
                done = 0;
                f.sound("block.beacon.deactivate", 0, 3, 0, 4f, 0.6f);
                f.notice("Wrong stone! Start again", 0xFF6655);
            }
        } else {
            wrong = 0;
            standing = 0;
        }
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            Actor prey = stage.actors.get(rakes.size() % stage.actors.size());
            rakes.add(new float[]{prey.pos.x, prey.pos.z, (float) (stage.random.nextDouble() * Math.PI), t + FLY,
                    stage.random.nextBoolean() ? 1 : 0});
            replan();
        }
    }

    @Override
    protected boolean done() {
        return done >= steps;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(altar).at(0, -3 * (1 - rise), 0).rotY(t * 0.01);
        int beat = Math.floorMod(t - 4, steps * 15 + 40);
        for (int i = 0; i < STONES; i++) {
            float[] s = around(i, STONES, RING, turn), p = plate(i);
            float face = heading(s[0], s[1]);
            f.bone(stones[i]).at(s[0], -6 * (1 - rise), s[1]).rotY(face);
            f.bone(plates[i]).at(p[0], -0.4f * (1 - rise), p[1]);
            boolean trodden = false;
            for (int k = 0; k < done; k++) trodden |= order[k] == i;
            boolean calling = false;
            for (int k = done; k < steps; k++) {
                if (order[k] == i && !succeeded() && t >= 4 && beat >= (k - done) * 15 && beat < (k - done) * 15 + 11) {
                    calling = true;
                    if (beat == (k - done) * 15) {
                        f.sound("block.amethyst_block.resonate", s[0], 3, s[1], 5f, 0.6f + k * 0.18f);
                        f.sound("block.note_block.bell", s[0], 3, s[1], 3f, 0.6f + k * 0.18f);
                        f.particle("SOUL_FIRE_FLAME", s[0] * 0.93f, 3, s[1] * 0.93f, 20, 0.5f);
                    }
                }
            }
            Frame.State rune = f.bone(runes[i]).at(s[0], -6 * (1 - rise), s[1]).rotY(face);
            if (!calling && !trodden && !succeeded()) rune.scale(1, 1, 0.9f);
            if (calling) rune.scale(1.25f, 1.15f, 1.2f);
            Frame.State flare = f.bone(flares[i]).at(p[0], 0, p[1]).rotY(t * 0.08);
            if (!calling && !trodden && !succeeded()) flare.hide();
            else if (trodden && !calling) flare.scale(1, 0.3f, 1);
            if (calling && t % 2 == 0) dustRing(f, p[0], p[1], ON, 0x55FFDD, 14);
        }

        int flying = 0;
        for (float[] rake : rakes) {
            int left = (int) rake[3] - t;
            if (succeeded() || left > FLY || left < -12) continue;
            boolean high = rake[4] > 0;
            float dx = sin(rake[2]), dz = cos(rake[2]);
            float y = high ? 1.9f : 0.1f;
            if (left > 0 && t % 3 == 0) {
                for (float u = -12; u <= 12; u += 1.8f) {
                    f.dust(high ? 0x8866FF : 0x66FFAA, rake[0] + dx * u, high ? 1.9f : 0.2f, rake[1] + dz * u, 1, 0.1f, 1.4f);
                }
            }
            if (left == FLY) f.sound(high ? "entity.vex.charge" : "entity.vex.ambient", rake[0] - dx * 12, 2,
                    rake[1] - dz * 12, 5f, high ? 0.8f : 0.5f);
            // The wraiths gather at one end, then tear along the line
            float along = left > 0 ? -12.5f : -12 + Math.min(1, -left / 4f) * 24;
            for (int k = 0; k < 4 && flying < 24; k++) {
                float u = left > 0 ? along + k * 0.5f : along - k * 1.4f;
                float side = (k % 2 == 0 ? 0.5f : -0.5f);
                f.prop("vex" + flying++, "mob:vex", rake[0] + dx * u + dz * side, y + 0.15f * sin(t + k),
                        rake[1] + dz * u - dx * side, rake[2], 1.6f);
            }
            if (left == 0) {
                f.sound("entity.phantom.swoop", rake[0], 1, rake[1], 4f, 0.7f);
                for (float u = -12; u <= 12; u += 2) {
                    f.particle(high ? "SOUL" : "CLOUD", rake[0] + dx * u, high ? 2 : 0.3f, rake[1] + dz * u, 6, 0.6f);
                    frost(f, rake[0] + dx * u, high ? 2 : 0.3f, rake[1] + dz * u, 6, 0.6f);
                }
                chill(f, 1, 0, 0, 13);
            }
        }
        if (succeeded()) {
            if (t == succeededAt()) {
                f.sound("block.bell.resonate", 0, 3, 0, 5f, 1.0f);
                f.particle("END_ROD", 0, 3, 0, 150, 5);
            }
            if (t % 3 == 0) f.particle("FIREFLY", 0, 2, 0, 40, 6);
        }
        if (t % 6 == 0) f.particle("WHITE_ASH", 0, 3, 0, 40, 7);
        if (t % 60 == 0) f.sound("block.conduit.ambient", 0, 2, 0, 4f, 0.5f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        float[] p = plate(order[Math.min(done, steps - 1)]);
        return Coach.run(p[0], p[1], "Stand on the next stone's plate");
    }
}
