package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A spiked siege engine that lines you up and charges. Put an obsidian pylon between you and it so it
 * wrecks itself; wreck it enough times and it blows apart.
 */
public class IronJuggernaut extends DoomJob {
    private static final float RIM = 11.5f;
    private static final float PYLON = 4.5f;

    private Bone hull, drum;
    private Bone[] pylons;
    private float[][] posts;
    private final boolean[] down = new boolean[4];
    private float base;
    private int need, crashes;

    // The current run: where it started, where it is pointed and how far it gets
    private float fromX, fromZ, startX, startZ, dirX, dirZ = 1, reach;
    private int since, go = -1, hitPylon = -1, rested = -1, corner;

    @Override
    protected void make() {
        need = Math.round(stage.option("crashes"));
        base = stage.random.nextFloat() * TAU;
        hull = bone();
        hull.add(block("netherite_block", 0, 1.3f, -0.6f, 2.4f, 1.3f, 2.6f));
        hull.add(block("polished_blackstone_bricks", 0, 2.3f, -1, 1.8f, 0.8f, 1.6f));
        hull.add(block("blast_furnace[facing=south,lit=true]", 0, 2.2f, -0.1f, 1, 1, 0.5f));
        for (float x : new float[]{-0.6f, 0.6f}) {
            hull.add(block("blackstone_wall", x, 3.3f, -1.6f, 0.6f, 1.4f, 0.6f));
            hull.add(block("iron_block", x * 1.9f, 1.5f, 0.9f, 0.25f, 0.25f, 1.6f));
            hull.add(block("bone_block[axis=z]", x * 1.3f, 2.1f, 1.3f, 0.3f, 0.3f, 1.3f).rotY(x * 0.3));
        }
        for (float x : new float[]{-1.45f, 1.45f}) {
            hull.add(block("black_concrete", x, 0.75f, -1.2f, 0.45f, 1.5f, 1.5f));
            hull.add(block("black_concrete", x, 0.75f, -1.2f, 0.44f, 1.5f, 1.5f).rotX(PI / 4));
            hull.add(block("iron_block", x * 1.05f, 0.75f, -1.2f, 0.45f, 0.4f, 0.4f));
        }
        drum = bone();
        for (int k = 0; k < 4; k++) drum.add(block("iron_block", 0, 0, 0, 2.6f, 1.2f, 1.2f).rotX(PI / 8 * k));
        for (int k = 0; k < 8; k++) {
            double a = TAU * k / 8;
            for (float x : new float[]{-0.9f, 0, 0.9f}) {
                drum.add(block("pointed_dripstone[vertical_direction=up,thickness=tip]", x, (float) Math.cos(a) * 0.95f,
                        (float) Math.sin(a) * 0.95f, 0.45f, 0.6f, 0.45f).rotX(a));
            }
        }
        pylons = new Bone[4];
        posts = new float[4][];
        for (int i = 0; i < 4; i++) {
            posts[i] = around(i, 4, PYLON, base);
            pylons[i] = bone();
            pylons[i].add(block("obsidian", 0, 1.8f, 0, 1.4f, 3.6f, 1.4f));
            pylons[i].add(block("crying_obsidian", 0, 3.9f, 0, 1.6f, 0.6f, 1.6f));
            pylons[i].add(block("crying_obsidian", 0, 0.2f, 0, 1.8f, 0.4f, 1.8f));
        }
        corner = stage.random.nextInt(4);
        float[] spot = rim(corner);
        startX = fromX = spot[0];
        startZ = fromZ = spot[1];
        dirX = -startX / RIM;
        dirZ = -startZ / RIM;
        since = stage.warn() - ticks(20);
    }

    /** A resting place on the rim, between two pylons. */
    private float[] rim(int i) {
        return around(i, 4, RIM, base + PI / 4);
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 130 + need * 190;
    }

    @Override
    protected String task() {
        return "Lure the engine into a pylon!";
    }

    private float width() {
        return 2.6f * Math.max(0.8f, Math.min(1.5f, stage.size()));
    }

    private float speed() {
        return stage.option("charge-speed") * stage.speed();
    }

    private int lockAt() {
        return since + ticks(24) + ticks(stage.option("aim-ticks"));
    }

    private float travelled(int t) {
        return go < 0 || t < go ? 0 : Math.min(reach, (t - go) * speed());
    }

    @Override
    protected List<Hit> hazard(int t) {
        if (go < 0 || t < go || (t - go) * speed() > reach + speed()) return List.of();
        float at = travelled(t);
        float back = Math.max(0, at - 2.2f);
        return List.of(new Hit.Lane(startX + dirX * back, startZ + dirZ * back,
                startX + dirX * at, startZ + dirZ * at, width(), 0, 2.2f));
    }

    @Override
    protected void work(int t, Frame f) {
        if (go < 0 && t >= lockAt()) {
            float[] aim = within(stage.target.pos.x, stage.target.pos.z, 0, 0, yardRadius());
            float length = (float) Math.hypot(aim[0] - startX, aim[1] - startZ);
            dirX = (aim[0] - startX) / Math.max(0.1f, length);
            dirZ = (aim[1] - startZ) / Math.max(0.1f, length);
            reach = RIM * 2;
            hitPylon = -1;
            for (int i = 0; i < 4; i++) {
                if (down[i]) continue;
                float along = (posts[i][0] - startX) * dirX + (posts[i][1] - startZ) * dirZ;
                float aside = Math.abs((posts[i][0] - startX) * dirZ - (posts[i][1] - startZ) * dirX);
                if (along > 0 && aside <= width() / 2 + 0.3f && along - 1.4f < reach) {
                    reach = along - 1.4f;
                    hitPylon = i;
                }
            }
            go = t + ticks(18);
            f.sound("entity.ravager.roar", startX, 1, startZ, 3f, 0.6f);
            f.notice("It is charging!", 0xFF5533);
        }
        if (go >= 0 && rested < 0 && (t - go) * speed() >= reach) {
            rested = t;
            float x = startX + dirX * reach, z = startZ + dirZ * reach;
            if (hitPylon >= 0) {
                down[hitPylon] = true;
                crashes++;
                f.sound("block.anvil.destroy", x, 1, z, 3f, 0.5f);
                f.sound("entity.generic.explode", x, 1, z, 3f, 0.8f);
                f.particle("EXPLOSION", x + dirX, 1.5f, z + dirZ, 8, 1.2f);
                f.particle("CRIT", x, 1.5f, z, 40, 1.5f);
            }
        }
        if (rested >= 0 && t >= rested + ticks(20)) {
            fromX = startX + dirX * reach;
            fromZ = startZ + dirZ * reach;
            corner = (corner + 1 + stage.random.nextInt(3)) % 4;
            float[] spot = rim(corner);
            startX = spot[0];
            startZ = spot[1];
            since = t;
            go = -1;
            rested = -1;
        }
    }

    @Override
    protected boolean done() {
        return crashes >= need;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 18f);
        float x, z, facing;
        float roll;
        if (go >= 0) {
            x = startX + dirX * travelled(t);
            z = startZ + dirZ * travelled(t);
            facing = angle(dirX, dirZ);
            roll = travelled(t) / 0.9f;
        } else {
            float u = smooth((t - since) / (float) ticks(24));
            x = lerp(fromX, startX, u);
            z = lerp(fromZ, startZ, u);
            float want = angle(stage.target.pos.x - x, stage.target.pos.z - z);
            facing = u < 1 ? angle(startX - fromX, startZ - fromZ) : want;
            roll = t * 0.2f;
        }
        float boom = succeeded() ? smooth((t - succeededAt()) / 10f) : 0;
        Frame.State body = f.bone(hull).at(x, -4 * (1 - rise) - boom * 1.4f, z).rotY(facing).rotZ(boom * 0.5f);
        Frame.State front = f.bone(drum).at(x + sin(facing) * 1.5f, 0.95f - 4 * (1 - rise) + boom * 1.5f,
                z + cos(facing) * 1.5f).rotY(facing).rotX(roll);
        if (succeeded() && t > succeededAt() + 20) {
            body.hide();
            front.hide();
        }
        for (int i = 0; i < 4; i++) {
            f.bone(pylons[i]).at(posts[i][0], down[i] ? -3.4f : -4 * (1 - rise), posts[i][1])
                    .rotZ(down[i] ? 0.35f : 0);
        }
        if (!succeeded() && t % 3 == 0) {
            f.particle("CAMPFIRE_COSY_SMOKE", x - sin(facing) * 1.6f, 3.8f, z - cos(facing) * 1.6f, 2, 0.3f);
            if (go >= 0 && t >= go && rested < 0) f.particle("FLAME", x, 0.4f, z, 14, 1f);
        }
        if (!succeeded() && go < 0 && t >= since + ticks(24) && t % 4 == 0) {
            for (float d = 2; d < 20; d += 1.4f) f.dust(0xFF2200, x + sin(facing) * d, 0.2f, z + cos(facing) * d, 1, 0, 1.3f);
        }
        if (t % 10 == 0 && !succeeded()) f.sound("block.piston.extend", x, 1, z, 2f, 0.5f);
        if (succeeded() && t == succeededAt() + 20) {
            f.particle("EXPLOSION_EMITTER", x, 2, z, 3, 1.5f);
            f.sound("entity.generic.explode", x, 2, z, 4f, 0.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        float nearest = Float.MAX_VALUE;
        float[] spot = new float[2];
        for (int i = 0; i < 4; i++) {
            if (down[i]) continue;
            float dx = posts[i][0] - startX, dz = posts[i][1] - startZ;
            float length = (float) Math.hypot(dx, dz);
            float x = posts[i][0] + dx / length * 2.6f, z = posts[i][1] + dz / length * 2.6f;
            float away = me.distanceXZ(x, z);
            if (away < nearest) {
                nearest = away;
                best = i;
                spot = new float[]{x, z};
            }
        }
        return best < 0 || go >= 0 ? Coach.NONE : Coach.run(spot[0], spot[1], "Get behind a pylon");
    }
}
