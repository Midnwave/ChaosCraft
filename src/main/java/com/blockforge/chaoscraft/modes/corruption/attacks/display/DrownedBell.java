package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The chapel bell came up out of the rot. A hollow one (blue) only crushes with its rim: stand inside
 * or clear of it. A cracked one (red) crushes all it covers but the slice where its crack is. Each
 * one tolls a wave you hop.
 */
public class DrownedBell extends Blight {
    private static final int STAVES = 14;
    private static final float WEDGE = 0.62f;

    private Bone[] staves, waves;
    private Bone crown, clapper, chains;
    private int rounds, every;
    private boolean[] cracked;
    private float[][] spot;
    private float[] crack;
    private float radius;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("tolls"));
        every = notice() + Math.max(30, ticks(stage.option("gap-ticks")));
        radius = 3f * stage.size();
        cracked = new boolean[rounds];
        spot = new float[rounds][2];
        crack = new float[rounds];
        boolean first = stage.random.nextBoolean();
        for (int i = 0; i < rounds; i++) cracked[i] = i < 2 ? (i == 0) == first : stage.random.nextBoolean();

        float side = (float) (2 * Math.PI * radius / STAVES);
        staves = new Bone[STAVES];
        for (int i = 0; i < STAVES; i++) {
            double a = 2 * Math.PI * i / STAVES;
            staves[i] = bone();
            staves[i].add(Rot.box("oxidized_copper", sin(a) * radius, 0.35f, cos(a) * radius, side * 1.12f, 0.7f, 0.55f).rotY(a));
            staves[i].add(Rot.box(i % 3 == 0 ? "sculk" : "weathered_copper", sin(a) * radius * 0.86f, 1.8f,
                    cos(a) * radius * 0.86f, side * 0.98f, 2.4f, 0.34f).rotY(a));
            staves[i].add(Rot.box("exposed_copper", sin(a) * radius * 0.66f, 3.45f, cos(a) * radius * 0.66f,
                    side * 0.82f, 1.3f, 0.34f).rotY(a).rotX(-0.25));
        }
        crown = bone();
        for (int k = 0; k < 2; k++) {
            crown.add(Rot.box("weathered_copper", 0, 4.1f + k * 0.05f, 0, radius * 1.05f, 0.45f, radius * 1.05f).rotY(k * 0.78));
        }
        crown.add(Rot.box("oxidized_cut_copper", 0, 4.7f, 0, radius * 0.5f, 0.8f, radius * 0.5f));
        crown.add(Rot.box("iron_block", 0, 5.4f, 0, 0.5f, 0.7f, 1.2f));
        clapper = bone();
        clapper.add(Rot.box("iron_chain[axis=y]", 0, 2.6f, 0, 0.35f, 2.8f, 0.35f));
        Rot.orb(clapper, "netherite_block", 0, 0.9f, 0, 0.55f);
        chains = bone();
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i + 0.78;
            chains.add(Rot.beam("iron_chain[axis=z]", 0, 5.7f, 0, sin(a) * 2.5f, 13, cos(a) * 2.5f, 0.35f));
        }
        waves = new Bone[2];
        for (int w = 0; w < 2; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "oxidized_copper", 1, 28, 0.06f, 0.35f, 0.18f);
        }
        yard(Fence.circle(0, 0, 10));
    }

    private void aim(int i) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        double a = stage.random.nextDouble() * Math.PI * 2;
        int hit = stage.warn() + i * every + notice();
        if (cracked[i]) {
            spot[i][0] = px;
            spot[i][1] = pz;
            crack[i] = (float) a;
            float half = WEDGE;
            plan(hit, 3, new Hit.Sector(px, pz, 0, radius + 0.45f, wrap(crack[i] + half),
                    wrap(crack[i] + half) + (float) (2 * Math.PI) - half * 2, 0, 3));
        } else {
            // Set down so that the rim itself falls on you
            spot[i][0] = px + sin(a) * radius;
            spot[i][1] = pz + cos(a) * radius;
            plan(hit, 3, new Hit.Sector(spot[i][0], spot[i][1], Math.max(0, radius - 0.6f), radius + 0.45f,
                    (float) -Math.PI, (float) Math.PI, 0, 3));
        }
        float speed = 0.3f * stage.speed();
        for (int k = 0; k * speed < 14; k++) {
            plan(hit + 10 + k, 1, new Hit.Ring(spot[i][0], spot[i][1], radius + 0.3f + k * speed, 0.55f, 0, 0.4f));
        }
    }

    @Override
    public int duration() {
        return stage.warn() + rounds * every + 45;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - stage.warn();
        if (since >= 0 && since % every == 0 && since / every < rounds) {
            int i = since / every;
            aim(i);
            f.sound("block.bell.use", spot[i][0], 5, spot[i][1], 3f, cracked[i] ? 0.5f : 1.2f);
            f.notice(cracked[i] ? "CRACKED: GET OUT, OR STAND IN THE CRACK" : "HOLLOW: INSIDE OR CLEAR OF THE RIM",
                    cracked[i] ? Rot.BLOOD : Rot.SOUL);
        }
        int i = since < 0 ? 0 : Math.min(rounds - 1, since / every);
        int into = since - i * every;
        int hit = notice();
        boolean placed = since >= 0;
        float x = placed ? spot[i][0] : 0, z = placed ? spot[i][1] : 6;
        float fall = smooth((into - (hit - 7)) / 7f);
        float lift = smooth((into - hit - 14) / 14f);
        float y = placed ? lerp(lerp(7, 0, fall * fall), 7, lift) : 7 + 6 * (1 - smooth(t / 20f));
        float end = smooth((t - duration() + 22) / 20f);
        y += end * 8;
        float swing = into < hit - 8 ? 0.06f * sin(t * 0.3) : 0;
        boolean split = placed && cracked[i];
        for (int k = 0; k < STAVES; k++) {
            double a = 2 * Math.PI * k / STAVES;
            if (split && Math.abs(wrap(a - crack[i])) < WEDGE) {
                f.bone(staves[k]).hide();
                continue;
            }
            Rot.pose(f, staves[k]).at(x, y, z).rotZ(swing);
        }
        Rot.pose(f, crown).at(x, y, z).rotZ(swing);
        Rot.pose(f, chains).at(x, y, z);
        float drop = split ? fall * (1 - lift) : 0;
        Rot.pose(f, clapper).at(x, y - drop * 0.3f, z).rotZ(split ? 0 : swing * 6);
        if (placed && into < hit && t % 4 == 0) {
            Rot.ringDust(f, split ? Rot.BLOOD : Rot.SOUL, x, z, radius, 0.15f, 26);
            if (split) {
                Rot.trail(f, Rot.WHITE, x, z, x + sin(crack[i]) * radius, z + cos(crack[i]) * radius, 0.15f, 8);
            } else {
                f.particle("SOUL_FIRE_FLAME", x, y + 0.5f, z, 6, 0.8f);
            }
        }
        if (placed && into == hit) {
            Rot.boom(f, x, 0.3f, z);
            f.sound("block.anvil.land", x, 0, z, 3f, 0.5f);
            f.particle("DUST_PLUME", x, 0.3f, z, 60, radius);
        }
        if (placed && into == hit + 10) {
            f.sound("block.bell.resonate", x, 1, z, 4f, 0.6f);
            f.sound("block.bell.use", x, 1, z, 4f, 0.5f);
        }
        for (int w = 0; w < waves.length; w++) f.bone(waves[w]).hide();
        int slot = 0;
        for (Hit hurt : planned(t)) {
            if (hurt instanceof Hit.Ring ring && slot < waves.length) {
                Rot.pose(f, waves[slot++]).at(ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
            }
        }
        if (t % 8 == 0) f.particle("DRIPPING_WATER", x, y, z, 10, radius);
    }
}
