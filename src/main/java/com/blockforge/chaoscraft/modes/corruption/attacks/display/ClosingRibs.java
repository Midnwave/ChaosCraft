package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * You are inside the ribcage of something enormous, and it is breathing its last. Every other pair of
 * ribs bites shut, one whole side caves in, or the spine drops down the middle.
 */
public class ClosingRibs extends Blight {
    private static final int RIBS = 9;
    private static final int TEETH = 0, SIDE = 1, SPINE = 2;

    private Bone[][] ribs;
    private Bone spine;
    private int rounds, every;
    private int[] kind, parity, side;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("breaths"));
        every = notice() + Math.max(18, ticks(stage.option("gap-ticks")));
        kind = new int[rounds];
        parity = new int[rounds];
        side = new int[rounds];
        ribs = new Bone[2][RIBS];
        for (int s = 0; s < 2; s++) {
            int way = s == 0 ? -1 : 1;
            for (int i = 0; i < RIBS; i++) {
                // Built lying shut, hinged at its outer end, reaching in toward the middle
                Bone rib = bone();
                rib.add(Rot.beam("bone_block", 0, 0.2f, 0, -way * 1.8f, 1.7f, 0, 0.55f));
                rib.add(Rot.beam("bone_block", -way * 1.8f, 1.7f, 0, -way * 4.2f, 1.9f, 0, 0.5f));
                rib.add(Rot.beam("bone_block", -way * 4.2f, 1.9f, 0, -way * 5.8f, 0.25f, 0, 0.38f));
                rib.add(Rot.box(i % 3 == 0 ? "sculk_vein[down=true]" : "rooted_dirt", -way * 3, 1.95f, 0, 1.6f, 0.12f, 0.6f));
                ribs[s][i] = rib;
            }
        }
        spine = bone();
        for (int i = 0; i < 11; i++) {
            float z = -9.5f + i * 1.9f;
            spine.add(Rot.box("bone_block[axis=z]", 0, 0, z, 1.3f, 1.0f, 1.4f));
            spine.add(Rot.box("quartz_block", 0, 0.75f, z, 0.35f, 0.9f, 0.5f));
            spine.add(Rot.box("sculk", 0, -0.55f, z + 0.9f, 0.9f, 0.5f, 0.5f));
        }
        yard(Fence.box(0, 0, 6, 9));
    }

    private float ribZ(int i) {
        return -8 + i * 2;
    }

    private void choose(int r) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        // The first breath bites, then they come in any order
        kind[r] = r == 0 ? TEETH : r == 1 ? SIDE : stage.random.nextInt(3);
        parity[r] = Math.max(0, Math.min(RIBS - 1, Math.round((pz + 8) / 2))) % 2;
        side[r] = px >= 0 ? 1 : -1;
        int hit = stage.warn() + r * every + notice();
        float width = 2.0f * Math.min(1.15f, stage.size());
        if (kind[r] == SIDE) {
            plan(hit, 4, new Hit.Rect(side[r] * 3.3f, 0, 3.1f, 9.4f, 0, 0, 2.6f));
            return;
        }
        if (kind[r] == SPINE) {
            parity[r] = 1 - parity[r];
            plan(hit, 4, new Hit.Lane(0, -9, 0, 9, 3.6f * Math.min(1.2f, stage.size()), 0, 2.6f));
        }
        for (int i = parity[r]; i < RIBS; i += 2) {
            plan(hit, 4, new Hit.Lane(-6.2f, ribZ(i), 6.2f, ribZ(i), width, 0, 2.6f));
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
            int r = since / every;
            choose(r);
            f.sound("entity.warden.nearby_close", 0, 4, 0, 3f, 0.6f);
            f.notice(kind[r] == TEETH ? "THE RIBS BITE" : kind[r] == SIDE ? "ONE SIDE CAVES IN" : "THE SPINE DROPS",
                    Rot.WHITE);
        }
        int r = since < 0 ? -1 : Math.min(rounds - 1, since / every);
        int into = since - r * every;
        int hit = notice();
        float rise = smooth(t / 24f);
        float end = smooth((t - duration() + 20) / 18f);
        for (int s = 0; s < 2; s++) {
            int way = s == 0 ? -1 : 1;
            for (int i = 0; i < RIBS; i++) {
                boolean marked = r >= 0 && (kind[r] == SIDE ? way == side[r] : i % 2 == parity[r]);
                float shut = 0, tremble = 0;
                if (marked) {
                    shut = smooth((into - (hit - 6)) / 6f) - smooth((into - hit - 6) / 10f);
                    if (into < hit - 6) tremble = 0.07f * sin(into * 1.7 + i);
                }
                // Raised when idle: swung up about the outer end
                float lift = 1.25f * (1 - shut) + tremble + 0.04f * sin(t * 0.09 + i * 0.5);
                Rot.pose(f, ribs[s][i]).at(way * 6, -6 * (1 - rise) - 6 * end, ribZ(i)).rotZ(-way * lift);
                if (marked && into == hit) {
                    f.particle("POOF", way * 2.5f, 0.4f, ribZ(i), 6, 0.8f);
                }
                if (marked && into < hit && t % 6 == 0) {
                    f.dust(Rot.BLOOD, way * 4.5f, 3.6f, ribZ(i), 2, 0.2f, 1.4f);
                }
            }
        }
        float drop = r >= 0 && kind[r] == SPINE ? smooth((into - (hit - 8)) / 8f) - smooth((into - hit - 8) / 12f) : 0;
        float shiver = r >= 0 && kind[r] == SPINE && into < hit - 8 ? 0.12f * sin(into * 2.1) : 0;
        Rot.pose(f, spine).at(shiver, lerp(6.4f, 0.55f, drop) - 8 * (1 - rise) - 8 * end, 0);
        if (r >= 0 && into == hit) {
            f.sound("block.bone_block.break", 0, 1, 0, 4f, 0.5f);
            f.sound("entity.generic.explode", 0, 1, 0, 2f, 0.5f);
            if (kind[r] == SPINE) f.particle("EXPLOSION", 0, 0.5f, stage.target.pos.z, 4, 2f);
        }
        if (t % 7 == 0) f.particle("WHITE_ASH", 0, 4, 0, 30, 5f);
        if (t % 24 == 0) f.sound("entity.warden.heartbeat", 0, 3, 0, 2f, 0.6f);
    }
}
