package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A funeral sleigh behind two skeleton horses hunts you across the ice. It cannot stop: stand behind a
 * gravestone so that it charges into the stone instead.
 */
public class FrostHearse extends FrostJob {
    private static final float EDGE = 9.4f, STONE = 4.6f;
    private static final int LEAD = 30;

    private static final class Charge {
        float x, z, dx, dz, length;
        int start, arrive, stone;
    }

    private int need, track;
    private float speed;
    private float[][] stones;
    private boolean[] broken;
    private int crashes;
    private final List<Charge> charges = new ArrayList<>();
    private float x = 0, z = 9, yaw = (float) Math.PI;
    private int lockAt;
    private Bone hearse, horses, lanterns;
    private Bone[] graves;

    @Override
    protected void make() {
        need = Math.round(stage.option("crashes"));
        speed = stage.option("charge-speed") * clamp(stage.speed(), 0.75f, 1.3f);
        track = Math.max(32, Math.round(44 / stage.speed()));
        lockAt = Math.max(40, stage.warn() + 8);

        int count = need + 1;
        stones = new float[count][];
        broken = new boolean[count];
        graves = new Bone[count];
        float lean = (stage.random.nextFloat() - 0.5f) * 0.3f;
        for (int i = 0; i < count; i++) {
            stones[i] = around(i, count, STONE, (float) (Math.PI / count) + lean);
            Bone grave = graves[i] = bone();
            box(grave, "deepslate_bricks", 0, 1.2f, 0, 1.5f, 2.4f, 0.8f);
            box(grave, "deepslate_bricks", 0, 2.55f, 0, 1.1f, 0.35f, 0.8f);
            box(grave, "chiseled_deepslate", 0, 1.5f, -0.45f, 0.9f, 0.9f, 0.12f);
            box(grave, "stone_bricks", 0, 0.2f, 0, 1.9f, 0.4f, 1.3f);
            box(grave, "snow_block", 0, 2.8f, 0, 1.2f, 0.16f, 0.9f);
            icicle(grave, -0.6f, 2.4f, -0.45f, 0.8f, 0.18f);
            icicle(grave, 0.55f, 2.4f, -0.45f, 0.55f, 0.16f);
        }

        float s = clamp(stage.size(), 0.85f, 1.2f);
        hearse = bone();
        box(hearse, "black_concrete", 0, 0.75f * s, -0.9f, 1.8f * s, 0.35f, 2.8f);
        for (int side = -1; side <= 1; side += 2) {
            for (float corner = -2.1f; corner <= 0.35f; corner += 1.2f) {
                box(hearse, "polished_blackstone", side * 0.8f * s, 1.55f * s, corner, 0.18f, 1.4f * s, 0.18f);
            }
            box(hearse, "black_stained_glass", side * 0.82f * s, 1.55f * s, -0.9f, 0.08f, 1.0f * s, 2.3f);
            beam(hearse, "iron_block", side * 1.0f * s, 0.1f, -2.6f, side * 1.0f * s, 0.1f, 0.8f, 0.16f);
            beam(hearse, "iron_block", side * 1.0f * s, 0.1f, 0.8f, side * 1.0f * s, 0.7f, 1.2f, 0.14f);
            spike(hearse, side * 0.8f * s, 2.45f * s, 0.3f, 0.7f, 0.22f);
            spike(hearse, side * 0.8f * s, 2.45f * s, -2.1f, 0.7f, 0.22f);
        }
        box(hearse, "black_concrete", 0, 2.35f * s, -0.9f, 1.9f * s, 0.25f, 2.9f);
        box(hearse, "polished_blackstone", 0, 2.6f * s, -0.9f, 1.3f * s, 0.22f, 2.0f);
        box(hearse, "dark_oak_planks", 0, 1.2f * s, -0.9f, 0.85f * s, 0.55f, 2.0f);
        box(hearse, "gold_block", 0, 1.5f * s, -0.9f, 0.12f, 0.05f, 1.2f);
        box(hearse, "gold_block", 0, 1.5f * s, -0.6f, 0.55f, 0.05f, 0.12f);

        horses = bone();
        for (int side = -1; side <= 1; side += 2) {
            float hx = side * 0.65f * s;
            box(horses, "bone_block", hx, 1.15f, 2.0f, 0.55f, 0.6f, 1.3f);
            beam(horses, "bone_block", hx, 1.3f, 2.55f, hx, 2.05f, 3.0f, 0.34f);
            box(horses, "bone_block", hx, 2.1f, 3.2f, 0.38f, 0.38f, 0.65f);
            box(horses, "black_concrete", hx, 2.2f, 3.4f, 0.42f, 0.12f, 0.12f).glow(0x66FFFF);
            for (float leg = 1.5f; leg <= 2.5f; leg += 1.0f) {
                box(horses, "bone_block", hx, 0.45f, leg, 0.2f, 0.9f, 0.2f);
            }
            beam(horses, "iron_chain[axis=z]", hx, 1.2f, 1.4f, side * 0.5f * s, 0.9f, 0.5f, 0.5f);
        }
        lanterns = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(lanterns, "soul_lantern", side * 1.05f * s, 1.8f * s, 0.45f, 0.4f, 0.5f, 0.4f).glow(0x33DDFF);
        }
    }

    @Override
    protected int window() {
        return need * 190 + 130;
    }

    @Override
    protected String task() {
        return "Stand behind a gravestone so the hearse crashes into it";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (Charge c : charges) {
            float far = (t - c.start) * speed;
            if (t >= c.start && t <= c.arrive) {
                float head = Math.min(far, c.length);
                float tail = Math.max(0, head - 2.4f);
                zones.add(new Hit.Lane(c.x + c.dx * tail, c.z + c.dz * tail, c.x + c.dx * (head + 0.6f),
                        c.z + c.dz * (head + 0.6f), 2.2f, 0, 3));
            }
            if (c.stone >= 0 && t > c.arrive && t <= c.arrive + 3) {
                zones.add(new Hit.Circle(stones[c.stone][0], stones[c.stone][1], 1.5f, 0, 3));
            }
        }
        return zones;
    }

    /** Aims the next charge at the prey, stopping at the first stone in the way or at the edge. */
    private void lock(int t) {
        Actor prey = stage.target;
        float dx = prey.pos.x - x, dz = prey.pos.z - z;
        float d = length(dx, dz);
        if (d < 0.3f) {
            dx = -x;
            dz = -z;
            d = Math.max(0.1f, length(dx, dz));
        }
        Charge c = new Charge();
        c.x = x;
        c.z = z;
        c.dx = dx / d;
        c.dz = dz / d;
        yaw = heading(c.dx, c.dz);
        // How far to the yard's edge along this line
        float along = -(x * c.dx + z * c.dz);
        float off = x * x + z * z - EDGE * EDGE;
        c.length = Math.max(1, along + (float) Math.sqrt(Math.max(0, along * along - off)));
        c.stone = -1;
        for (int i = 0; i < stones.length; i++) {
            if (broken[i]) continue;
            float sx = stones[i][0] - x, sz = stones[i][1] - z;
            float reach = sx * c.dx + sz * c.dz;
            float aside = Math.abs(sx * c.dz - sz * c.dx);
            if (reach > 1.4f && aside <= 1.3f && reach - 1.3f < c.length) {
                c.length = reach - 1.3f;
                c.stone = i;
            }
        }
        c.start = t + LEAD;
        c.arrive = c.start + (int) Math.ceil(c.length / speed);
        charges.add(c);
        replan();
    }

    @Override
    protected void work(int t, Frame f) {
        Charge last = charges.isEmpty() ? null : charges.get(charges.size() - 1);
        if (t == lockAt && t + LEAD < deadline()) lock(t);
        if (last == null || t != last.arrive) return;
        x = last.x + last.dx * last.length;
        z = last.z + last.dz * last.length;
        if (last.stone >= 0 && !broken[last.stone]) {
            broken[last.stone] = true;
            crashes++;
            float sx = stones[last.stone][0], sz = stones[last.stone][1];
            thud(f, sx, sz);
            f.sound("entity.zombie.break_wooden_door", sx, 1, sz, 3f, 0.6f);
            f.sound("entity.skeleton_horse.hurt", x, 1, z, 3f, 0.6f);
            f.particle("LARGE_SMOKE", sx, 1.5f, sz, 30, 0.9f);
            for (int i = 0; i < 6; i++) shatter(f, sx + sin(i) * 0.8f, 0.6f + i * 0.3f, sz + cos(i) * 0.8f);
        }
        lockAt = t + 16 + track;
    }

    @Override
    protected boolean done() {
        return crashes >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < stones.length; i++) {
            Frame.State grave = f.bone(graves[i]).at(stones[i][0], -3 * (1 - rise), stones[i][1])
                    .rotY(heading(stones[i][0], stones[i][1]));
            if (broken[i]) grave.scale(1, 0.18f, 1);
        }
        Charge c = charges.isEmpty() ? null : charges.get(charges.size() - 1);
        float px = x, pz = z, way = yaw, shake = 0;
        boolean running = false;
        if (c != null && t < c.arrive) {
            if (t >= c.start) {
                float far = Math.min(c.length, (t - c.start) * speed);
                px = c.x + c.dx * far;
                pz = c.z + c.dz * far;
                running = true;
            } else {
                shake = sin(t * 2.2) * 0.07f;
            }
            way = heading(c.dx, c.dz);
        } else if (!succeeded()) {
            // Turning to follow its prey
            float want = heading(stage.target.pos.x - x, stage.target.pos.z - z);
            yaw = wrap(yaw + clamp(wrap(want - yaw), -0.12f, 0.12f));
            way = yaw;
        }
        float bob = running ? Math.abs(sin(t * 0.9)) * 0.14f : 0;
        float sink = succeeded() ? smooth((t - succeededAt()) / 20f) * 3.5f : 0;
        float y = -4 * (1 - rise) + bob - sink;
        f.bone(hearse).at(px + shake, y, pz).rotY(way);
        f.bone(horses).at(px + shake, y + bob, pz).rotY(way);
        f.bone(lanterns).at(px + shake, y, pz).rotY(way);
        if (t % 4 == 0) f.particle("SOUL_FIRE_FLAME", px - sin(way) * 2.2f, 1.4f, pz - cos(way) * 2.2f, 3, 0.3f);
        if (running) {
            if (t % 3 == 0) f.sound("entity.skeleton_horse.gallop_water", px, 1, pz, 3f, 0.7f);
            f.particle("CLOUD", px - sin(way) * 2.5f, 0.3f, pz - cos(way) * 2.5f, 6, 0.6f);
            frost(f, px, 0.4f, pz, 6, 0.8f);
            chill(f, 1, px, pz, 2.5f);
        }
        if (c != null && t == c.start - LEAD) {
            f.sound("entity.skeleton_horse.ambient", px, 2, pz, 4f, 0.5f);
            f.sound("block.bell.use", px, 2, pz, 4f, 0.5f);
        }
        if (t == 2) f.sound("block.bell.resonate", 0, 3, 9, 4f, 0.5f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        Charge c = charges.isEmpty() ? null : charges.get(charges.size() - 1);
        if (c != null && t < c.arrive) return Coach.NONE;
        int best = -1;
        float[] spot = null;
        for (int i = 0; i < stones.length; i++) {
            if (broken[i]) continue;
            float dx = stones[i][0] - x, dz = stones[i][1] - z;
            float d = Math.max(0.1f, length(dx, dz));
            if (d < 2.6f) continue;
            float[] behind = {stones[i][0] + dx / d * 2.4f, stones[i][1] + dz / d * 2.4f};
            if (length(behind[0], behind[1]) > 9.4f) continue;
            if (best < 0 || me.distanceXZ(behind[0], behind[1]) < me.distanceXZ(spot[0], spot[1])) {
                best = i;
                spot = behind;
            }
        }
        // With no stone to hide behind, draw it off to where the next charge can be used
        return spot == null ? Coach.run(x * -0.5f, z * -0.5f, "Lead it round")
                : Coach.run(spot[0], spot[1], "Put a gravestone between you and it");
    }
}
