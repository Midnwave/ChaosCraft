package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The foundry's great ladle flings gobs of slag. Each lands where its shadow is and bursts over a wide
 * circle: a plain, honest bombardment that keeps coming.
 */
public class SlagMortar extends ZoneScript {
    private static final float FROM = 14;
    private static final float LADLE = 4.5f;

    private int volleys, each, flight;
    private Bone[] gobs, pools;
    private float[][] targets;
    private int[] throwAt;
    private Bone ladle, stand;
    private float blast;

    @Override
    protected void build() {
        volleys = Math.round(stage.option("volleys"));
        each = Math.round(stage.option("gobs"));
        blast = 2.1f * stage.size();
        flight = Math.max(28, Math.round(34 / stage.speed()));
        int total = volleys * each;
        // A gob and its pool are gone within three volleys, so the blocks are used again after that
        int shared = Math.min(total, 3 * each);
        gobs = new Bone[shared];
        pools = new Bone[shared];
        targets = new float[total][];
        throwAt = new int[total];
        int begin = Math.max(2, stage.warn() - flight + 8);
        int gap = Math.max(24, Math.round(34 / stage.speed()));
        for (int i = 0; i < total; i++) throwAt[i] = begin + (i / each) * gap + (i % each) * 4;
        for (int i = 0; i < shared; i++) {
            gobs[i] = bone();
            IronWorks.orb(gobs[i], "magma_block", 0, 0, 0, 0.65f * stage.size());
            IronWorks.box(gobs[i], "shroomlight", 0.25f, 0.25f, 0, 0.45f, 0.45f, 0.45f).rotY(0.7).glow(0xFF7A20);
            pools[i] = bone();
            IronWorks.disc(pools[i], "orange_stained_glass", blast, 0.1f, 0.08f);
            IronWorks.disc(pools[i], "magma_block", blast * 0.5f, 0.14f, 0.1f);
        }

        stand = bone();
        for (int side = -1; side <= 1; side += 2) {
            IronWorks.beam(stand, "polished_deepslate", side * 3.2f, 0, -1.5f, side * 2.2f, LADLE, 0, 0.5f);
            IronWorks.beam(stand, "polished_deepslate", side * 3.2f, 0, 1.5f, side * 2.2f, LADLE, 0, 0.5f);
        }
        IronWorks.box(stand, "iron_block", 0, LADLE, 0, 5.0f, 0.35f, 0.35f);
        ladle = bone();
        IronWorks.ring(ladle, "netherite_block", 1.6f, 14, 0.4f, 1.8f, -0.2f);
        IronWorks.ring(ladle, "iron_block", 1.75f, 14, 0.3f, 0.3f, 0.75f);
        IronWorks.disc(ladle, "netherite_block", 1.5f, 0.3f, -1.1f);
        IronWorks.disc(ladle, "shroomlight", 1.3f, 0.2f, 0.4f);
    }

    @Override
    public int duration() {
        return throwAt[throwAt.length - 1] + flight + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < throwAt.length; i++) {
            int lands = throwAt[i] + flight;
            if (targets[i] != null && t >= lands && t < lands + 3) {
                hits.add(new Hit.Circle(targets[i][0], targets[i][1], blast, 0, 3));
            }
        }
        return hits;
    }

    /** The first of each volley is for you; the rest are spread around, or for other players. */
    private void aim(int i) {
        int n = i % each;
        Actor who = stage.actors.get((i / each + n) % stage.actors.size());
        if (n == 0) who = stage.target;
        float x = who.pos.x;
        float z = who.pos.z;
        if (n > 0) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 2.5f + stage.random.nextFloat() * 3;
            x += sin(a) * r;
            z += cos(a) * r;
        }
        targets[i] = new float[]{x, z};
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 16f);
        float leave = smooth((t - duration() + 18) / 16f);
        float sink = -8 * (1 - rise) - 8 * leave;
        f.bone(stand).at(0, sink, FROM);
        double tip = 0;
        for (int k = 0; k < gobs.length; k++) {
            f.bone(gobs[k]).hide();
            f.bone(pools[k]).hide();
        }
        for (int i = 0; i < throwAt.length; i++) {
            if (t == throwAt[i]) aim(i);
            int since = t - throwAt[i];
            if (since >= -6 && since < 8) tip = Math.max(tip, 1 - Math.abs(since) / 8.0);
            if (targets[i] != null && since >= 0 && since < flight) {
                float u = since / (float) flight;
                float x = lerp(0, targets[i][0], u);
                float z = lerp(FROM - 1, targets[i][1], u);
                float y = lerp(LADLE + 1, 0.4f, u) + 4 * 7 * u * (1 - u);
                Frame.State gob = f.bone(gobs[i % gobs.length]).at(x, y, z).rotX(since * 0.3).rotZ(since * 0.2);
                gob.visible = true;
                if (t % 2 == 0) f.particle("FLAME", x, y, z, 3, 0.2f);
                if (t % 6 == 0) f.particle("LAVA", targets[i][0], 0.2f, targets[i][1], 2, 0.6f);
            }
            if (targets[i] != null && since >= flight && since <= flight + 22) {
                Frame.State pool = f.bone(pools[i % pools.length]).at(targets[i][0], 0, targets[i][1])
                        .scale(1 - smooth((since - flight - 12) / 10f));
                pool.visible = true;
            }
            if (since == 0) f.sound("entity.blaze.shoot", 0, LADLE, FROM, 2.5f, 0.5f);
            if (since == flight) {
                f.sound("entity.generic.explode", targets[i][0], 1, targets[i][1], 2f, 1.2f);
                f.sound("item.firecharge.use", targets[i][0], 1, targets[i][1], 2f, 0.6f);
                f.particle("LAVA", targets[i][0], 0.4f, targets[i][1], 24, blast * 0.5f);
                f.particle("EXPLOSION", targets[i][0], 0.6f, targets[i][1], 2, 0.5f);
            }
        }
        f.bone(ladle).at(0, LADLE + sink, FROM).rotX(-0.9 * tip);
        if (t % 10 == 0) f.particle("LAVA", 0, LADLE + 1, FROM, 6, 0.8f);
        if (t == 2) f.sound("block.blastfurnace.fire_crackle", 0, LADLE, FROM, 3f, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
