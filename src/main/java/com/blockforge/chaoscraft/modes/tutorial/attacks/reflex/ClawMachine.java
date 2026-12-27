package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * You are a prize in a giant claw machine. The claw trails you, then drops: move once it has made up
 * its mind. When it misses it swings back at head height, so duck.
 */
class ClawMachine extends Drill {
    private static final float UP = 5.6f, HALF = 6.2f, SWING = 9;
    private static final int LIFT = 16, LINE = 14, REST = 12, TRAIL = 30;

    private Bone cabinet, carriage, cable, claw, prizes;
    private int grabs, follow, lock, cycle, swingTime;
    private float speed, grab;
    private Vector3f[] spots, ways;
    private final Vector3f hover = new Vector3f(0, 0, 4);

    @Override
    protected void build() {
        grabs = Math.round(stage.option("grabs"));
        follow = beat(stage.option("follow-ticks"), 20);
        lock = beat(stage.option("lock-ticks"), 18);
        speed = Math.max(0.3f, Math.min(0.5f, 0.35f * stage.speed()));
        swingTime = (int) Math.ceil(SWING / speed);
        grab = 1.2f * Math.max(0.8f, Math.min(1.3f, stage.size()));
        cycle = follow + lock + LIFT + LINE + swingTime + REST;
        spots = new Vector3f[grabs];
        ways = new Vector3f[grabs];

        cabinet = bone();
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                cabinet.add(Kit.box("red_concrete", x * HALF, 3.1f, z * HALF, 0.45f, 6.2f, 0.45f));
                cabinet.add(Kit.box("gold_block", x * HALF, 6.35f, z * HALF, 0.65f, 0.3f, 0.65f));
            }
            cabinet.add(Kit.box("red_concrete", x * HALF, 6.2f, 0, 0.4f, 0.4f, HALF * 2));
            cabinet.add(Kit.box("red_concrete", 0, 6.2f, x * HALF, HALF * 2, 0.4f, 0.4f));
        }
        for (int i = -5; i <= 5; i += 2) cabinet.add(Kit.box("sea_lantern", i, 6.2f, HALF - 0.22f, 0.5f, 0.24f, 0.08f));
        prizes = bone();
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * (i + stage.random.nextDouble() * 0.5) / 14;
            float r = 6.2f + stage.random.nextFloat() * 0.6f;
            if (i % 2 == 0) Toy.ball(prizes, Toy.BRIGHT[i % 8], sin(a) * r, 0.35f, cos(a) * r, 0.34f);
            else prizes.add(Kit.box(Toy.BRIGHT[i % 8], sin(a) * r, 0.3f, cos(a) * r, 0.6f, 0.6f, 0.6f).rotY(a));
        }
        carriage = bone();
        carriage.add(Kit.box("iron_block", 0, 0, 0, 0.9f, 0.3f, 0.9f));
        carriage.add(Kit.box("gray_concrete", 0, 0.22f, 0, HALF * 2, 0.12f, 0.16f));
        cable = bone();
        cable.add(Kit.box("iron_block", 0, 0.5f, 0, 0.1f, 1, 0.1f));
        // The claw's grip is at its bone, the body above
        claw = bone();
        claw.add(Kit.box("light_gray_concrete", 0, 1.05f, 0, 0.85f, 0.5f, 0.85f));
        claw.add(Kit.box("yellow_concrete", 0, 1.38f, 0, 0.45f, 0.22f, 0.45f));
        for (int i = 0; i < 3; i++) {
            double a = Math.PI * 2 * i / 3;
            float x = sin(a), z = cos(a);
            claw.add(Kit.beam("iron_block", x * 0.35f, 0.95f, z * 0.35f, x * 0.95f, 0.55f, z * 0.95f, 0.18f));
            claw.add(Kit.beam("iron_block", x * 0.95f, 0.55f, z * 0.95f, x * 0.55f, -0.05f, z * 0.55f, 0.16f));
        }
        yard(Fence.circle(0, 0, 5.5f));
    }

    private int begins(int i) {
        return stage.warn() - 10 + i * cycle;
    }

    private int drops(int i) {
        return begins(i) + follow + lock;
    }

    private int swings(int i) {
        return drops(i) + LIFT + LINE;
    }

    @Override
    public int duration() {
        return begins(grabs) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < grabs; i++) {
            if (spots[i] == null) continue;
            if (t >= drops(i) && t < drops(i) + 4) hits.add(new Hit.Circle(spots[i].x, spots[i].z, grab, 0, 3));
            int u = t - swings(i);
            if (ways[i] != null && u >= 0 && u <= swingTime) {
                hits.add(new Hit.Circle(spots[i].x + ways[i].x * u * speed, spots[i].z + ways[i].z * u * speed,
                        0.8f * Math.min(1.3f, stage.size()), 1.55f, 2.6f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float sink = sunk(t);
        f.bone(cabinet).at(0, -sink, 0);
        f.bone(prizes).at(0, -sink, 0);
        int i = Math.max(0, Math.min(grabs - 1, (t - begins(0)) / cycle));
        int u = t - begins(i);
        if (u == follow && spots[i] == null) {
            spots[i] = heading(lock);
            replan();
            f.sound("block.note_block.pling", spots[i].x, 3, spots[i].z, 4f, 2f);
        }
        if (spots[i] != null && u == follow + lock + LIFT) {
            Vector3f way = heading(LINE + 6).sub(spots[i]);
            way.y = 0;
            if (way.lengthSquared() < 0.4f) way.set(-spots[i].x, 0, -spots[i].z);
            if (way.lengthSquared() < 0.4f) way.set(0, 0, -1);
            ways[i] = way.normalize();
            replan();
            f.sound("block.piston.extend", spots[i].x, 2, spots[i].z, 4f, 0.6f);
        }
        float x = hover.x, z = hover.z, grip = UP - 1.6f;
        if (spots[i] == null) {
            // Trailing after the player
            float dx = stage.target.pos.x - hover.x, dz = stage.target.pos.z - hover.z;
            float far = (float) Math.hypot(dx, dz);
            if (far > 0.01f) {
                float step = Math.min(0.26f, far);
                hover.x += dx / far * step;
                hover.z += dz / far * step;
            }
            x = hover.x;
            z = hover.z;
            if (t % 4 == 0) Kit.circle(f, 0x606060, x, z, grab, 0.15f, 14);
            if (t % 8 == 0 && u > 0) f.sound("block.note_block.bit", x, 4, z, 1.5f, 1.2f);
        } else {
            Vector3f spot = spots[i];
            int drop = t - drops(i);
            if (drop < 0) {
                float glide = smooth((u - follow) / 10f);
                x = lerp(hover.x, spot.x, glide);
                z = lerp(hover.z, spot.z, glide);
                grip = lerp(UP - 1.6f, 0, smooth((drop + 6) / 6f));
                mark(f, t, new Hit.Circle(spot.x, spot.z, grab, 0, 3));
            } else {
                x = spot.x;
                z = spot.z;
                grip = drop < 8 ? 0 : lerp(0, 1.25f, smooth((drop - 8) / 8f));
                int swung = t - swings(i);
                if (ways[i] != null) {
                    Vector3f way = ways[i];
                    if (swung < 0) {
                        if (t % 3 == 0) {
                            Kit.line(f, 0x40E0FF, x, z, x + way.x * SWING, z + way.z * SWING, 1.9f, 14);
                        }
                        x -= way.x * 0.6f * smooth((swung + LINE) / 8f);
                        z -= way.z * 0.6f * smooth((swung + LINE) / 8f);
                    } else {
                        float gone = Math.min(swung, swingTime) * speed;
                        x += way.x * gone;
                        z += way.z * gone;
                        grip = 1.25f + (UP - 2.85f) * smooth((swung - swingTime) / 8f);
                        if (swung == 0) f.sound("entity.player.attack.sweep", x, 2, z, 4f, 0.5f);
                        if (swung < swingTime && t % 2 == 0) f.particle("SWEEP_ATTACK", x, 2, z, 1, 0.1f);
                    }
                }
                if (drop == 0) {
                    f.sound("item.mace.smash_ground", spot.x, 0, spot.z, 2f, 1.4f);
                    f.sound("block.chain.place", spot.x, 1, spot.z, 4f, 0.6f);
                    f.particle("CRIT", spot.x, 0.4f, spot.z, 30, grab * 0.6f);
                }
            }
            if (t >= begins(i) + cycle - 1) hover.set(x, 0, z);
        }
        f.bone(carriage).at(x, UP + 0.6f - sink, z);
        f.bone(cable).at(x, grip + 1.4f - sink, z).scale(1, Math.max(0.1f, UP - 0.8f - grip), 1);
        f.bone(claw).at(x, grip - sink, z).rotY(t * 0.02);
        if (t == stage.warn() - 30) f.notice("Dodge the drop, duck the swing", 0xFFD040);
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
