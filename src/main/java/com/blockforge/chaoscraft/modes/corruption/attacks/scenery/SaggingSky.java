package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Blight;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/**
 * The sky has rotted through and is coming down in squares. Cracked red ones crash to the floor.
 * Dripping blue ones only sag to head height: duck under those. A few hold.
 */
public class SaggingSky extends Blight {
    private static final int HOLDS = 0, CRASH = 1, SAG = 2;
    private static final float HIGH = 5.8f;

    private final Nimble nimble = new Nimble();
    private Bone[] tiles, cracks, drips;
    private Bone posts;
    private int rounds, crashes, every, hang;
    private int[][] state;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("falls"));
        crashes = Math.round(stage.option("crashing"));
        hang = Math.max(12, ticks(stage.option("sag-ticks")));
        every = notice() + hang + Math.max(14, ticks(18));
        state = new int[rounds][16];
        tiles = new Bone[16];
        cracks = new Bone[16];
        drips = new Bone[16];
        for (int i = 0; i < 16; i++) {
            tiles[i] = bone();
            tiles[i].add(Rot.box((i + i / 4) % 2 == 0 ? "sculk" : "black_concrete", 0, 0.3f, 0, 3.8f, 0.6f, 3.8f));
            tiles[i].add(Rot.box("end_stone", 0.6f, 0.75f, -0.4f, 1.8f, 0.4f, 1.6f).rotY(i));
            tiles[i].add(Rot.box("grass_block", -0.8f, 0.8f, 0.7f, 1.1f, 0.4f, 1.1f).rotY(i * 2));
            cracks[i] = bone();
            cracks[i].add(Rot.box("redstone_block", 0, -0.02f, 0, 3.4f, 0.06f, 0.24f).rotY(0.7));
            cracks[i].add(Rot.box("redstone_block", 0.3f, -0.025f, 0.2f, 2.6f, 0.06f, 0.2f).rotY(-0.5));
            cracks[i].add(Rot.box("magma_block", -0.5f, -0.03f, -0.4f, 0.9f, 0.08f, 0.9f).rotY(0.3));
            drips[i] = bone();
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + 0.5;
                drips[i].add(Rot.box("soul_lantern", sin(a) * 1.2f, -0.15f, cos(a) * 1.2f, 0.45f, 0.35f, 0.45f));
                drips[i].add(Rot.box("warped_stem", sin(a) * 0.6f, -0.1f, cos(a) * 0.6f, 0.2f, 0.3f, 0.2f));
            }
        }
        posts = bone();
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                posts.add(Rot.box("polished_blackstone", x * 9, 3.5f, z * 9, 0.9f, 7, 0.9f));
                posts.add(Rot.box("sculk_catalyst", x * 9, 7.3f, z * 9, 1.3f, 0.8f, 1.3f));
                posts.add(Rot.beam("iron_chain[axis=z]", x * 9, 7, z * 9, x * 6, HIGH + 0.6f, z * 6, 0.3f));
            }
        }
        yard(Fence.box(0, 0, 8, 8));
    }

    private static float tileX(int i) {
        return -6 + 4 * (i % 4);
    }

    private static float tileZ(int i) {
        return -6 + 4 * (i / 4);
    }

    private static int cell(float v) {
        return Math.max(0, Math.min(3, (int) Math.floor((v + 8) / 4)));
    }

    private void choose(int r) {
        int[] now = state[r];
        int px = cell(stage.target.pos.x), pz = cell(stage.target.pos.z);
        int mine = pz * 4 + px;
        // A square beside yours always holds
        int haven;
        do {
            int x = Math.max(0, Math.min(3, px + stage.random.nextInt(3) - 1));
            int z = Math.max(0, Math.min(3, pz + stage.random.nextInt(3) - 1));
            haven = z * 4 + x;
        } while (haven == mine);
        for (int i = 0; i < 16; i++) now[i] = SAG;
        now[haven] = HOLDS;
        now[mine] = r % 2 == 0 ? CRASH : SAG;
        int left = crashes - (now[mine] == CRASH ? 1 : 0);
        for (int tries = 0; left > 0 && tries < 200; tries++) {
            int i = stage.random.nextInt(16);
            if (now[i] != SAG || i == mine) continue;
            now[i] = CRASH;
            left--;
        }
        int hit = stage.warn() + r * every + notice();
        for (int i = 0; i < 16; i++) {
            if (now[i] == CRASH) plan(hit, 4, new Hit.Rect(tileX(i), tileZ(i), 2, 2, 0, 0, 4));
            if (now[i] == SAG) plan(hit, hang, new Hit.Rect(tileX(i), tileZ(i), 2, 2, 0, 1.55f, 4));
        }
    }

    @Override
    public int duration() {
        return stage.warn() + rounds * every + 25;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - stage.warn();
        if (since >= 0 && since % every == 0 && since / every < rounds) {
            choose(since / every);
            f.sound("block.deepslate.break", 0, 6, 0, 4f, 0.5f);
        }
        int r = since < 0 ? -1 : Math.min(rounds - 1, since / every);
        int into = r < 0 ? -1 : since - r * every;
        int hit = notice();
        float rise = smooth(t / 30f);
        float end = smooth((t - duration() + 22) / 20f);
        Rot.pose(f, posts).at(0, -9 * (1 - rise) - 9 * end, 0);
        for (int i = 0; i < 16; i++) {
            int now = r < 0 ? HOLDS : state[r][i];
            float x = tileX(i), z = tileZ(i);
            float y = HIGH + 0.08f * sin(t * 0.07 + i);
            float shake = 0;
            if (now == CRASH) {
                float fall = smooth((into - (hit - 7)) / 7f) - smooth((into - hit - 6) / 10f);
                y = lerp(y, 0.05f, fall);
                if (into < hit - 7) shake = 0.1f * sin(into * 1.9 + i);
            } else if (now == SAG) {
                float droop = smooth(into / (float) hit) - smooth((into - hit - hang) / 10f);
                y = lerp(y, 1.75f, droop * droop);
            }
            y += (1 - rise) * 8 + end * 8;
            Rot.pose(f, tiles[i]).at(x + shake, y, z).rotZ(shake * 0.2);
            boolean warned = r >= 0 && into < hit + 6;
            if (now == CRASH && warned) Rot.pose(f, cracks[i]).at(x + shake, y, z);
            else f.bone(cracks[i]).hide();
            if (now == SAG && into < hit + hang) Rot.pose(f, drips[i]).at(x, y, z);
            else f.bone(drips[i]).hide();
            if (r >= 0 && into < hit && t % 6 == i % 6) {
                if (now == CRASH) f.dust(Rot.BLOOD, x, 0.15f, z, 8, 1.6f, 1.6f);
                if (now == SAG) {
                    f.particle("DRIPPING_OBSIDIAN_TEAR", x, y - 0.2f, z, 6, 1.6f);
                    f.dust(Rot.SOUL, x, 1.9f, z, 4, 1.6f, 1.2f);
                }
            }
            // Lumps of sky bounce off the floor where it lands
            int bounced = into - hit;
            if (now == CRASH && r >= 0 && bounced >= 0 && bounced < 14) {
                float out = 0.6f + bounced * 0.09f;
                f.prop("chunk" + i, i % 2 == 0 ? "item:sculk" : "item:end_stone", x + sin(i * 2.4) * out,
                        0.6f + 2.2f * sin(bounced / 14f * Math.PI), z + cos(i * 2.4) * out, t * 25, 1.5f);
            }
            if (now == CRASH && into == hit) {
                f.particle("EXPLOSION", x, 0.4f, z, 2, 1.2f);
                f.particle("DUST_PLUME", x, 0.3f, z, 20, 1.8f);
            }
        }
        if (r >= 0 && into == hit) {
            f.sound("entity.generic.explode", 0, 1, 0, 4f, 0.5f);
            f.sound("block.sculk.break", 0, 1, 0, 4f, 0.5f);
        }
        if (t % 8 == 0) f.particle("MYCELIUM", 0, 3, 0, 80, 7f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return nimble.advise(t, me, this::at, leash(t), Coach.NONE);
    }
}
