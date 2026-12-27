package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A cottage that the rot has given legs. It leaps on you and shakes the ground, spews from its door,
 * coughs up its hearth through the chimney and throws its own roof.
 */
public class WalkingCottage extends Blight {
    private static final int LEAP = 0, DOOR = 1, CHIMNEY = 2, ROOF = 3;

    private Bone body, roof, door;
    private Bone[] legs, soot, waves;
    private int count, every;
    private int[] kind;
    private final float[] home = {0, 8}, from = {0, 8}, mark = new float[2];
    private float yaw = (float) Math.PI, throwAngle;
    private final float[][] drops = new float[5][2];

    @Override
    protected void build() {
        count = Math.round(stage.option("tantrums"));
        every = notice() + Math.max(34, ticks(stage.option("gap-ticks")));
        kind = new int[count];
        int[] order = {LEAP, DOOR, CHIMNEY, ROOF};
        for (int i = 3; i > 1; i--) {
            int k = 1 + stage.random.nextInt(i);
            int swap = order[i];
            order[i] = order[k];
            order[k] = swap;
        }
        for (int i = 0; i < count; i++) kind[i] = order[i % 4];

        body = bone();
        body.add(Rot.box("mossy_cobblestone", 0, 1.35f, 0, 4.4f, 0.5f, 3.8f));
        body.add(Rot.box("oak_planks", 0, 2.75f, -1.7f, 4.0f, 2.3f, 0.3f));
        for (int side = -1; side <= 1; side += 2) {
            body.add(Rot.box("oak_planks", side * 1.9f, 2.75f, 0, 0.3f, 2.3f, 3.4f));
            body.add(Rot.box("oak_planks", side * 1.35f, 2.75f, 1.7f, 1.3f, 2.3f, 0.3f));
            body.add(Rot.box("oak_log", side * 2f, 2.75f, 1.8f, 0.42f, 2.4f, 0.42f));
            body.add(Rot.box("oak_log", side * 2f, 2.75f, -1.8f, 0.42f, 2.4f, 0.42f));
            body.add(Rot.box("ochre_froglight", side * 1.3f, 2.9f, 1.87f, 0.7f, 0.7f, 0.1f));
            body.add(Rot.box("dark_oak_planks", side * 1.3f, 2.9f, 1.93f, 0.1f, 0.8f, 0.06f));
        }
        body.add(Rot.box("black_concrete", 0, 2.5f, 1.2f, 1.3f, 1.8f, 0.2f));
        body.add(Rot.box("oak_planks", 0, 3.7f, 1.7f, 1.4f, 0.4f, 0.3f));
        body.add(Rot.box("sculk", -1.9f, 2.1f, -1.2f, 0.7f, 1.5f, 1.3f));
        body.add(Rot.box("sculk_vein[down=true]", 1.2f, 3.92f, 0.6f, 1.4f, 0.06f, 1.4f));
        roof = bone();
        for (int side = -1; side <= 1; side += 2) {
            roof.add(Rot.box("dark_oak_planks", side * 1.2f, 4.6f, 0, 2.9f, 0.34f, 4.3f).rotZ(-side * 0.62));
            roof.add(Rot.box("warped_planks", side * 2.25f, 4.0f, 0, 0.6f, 0.3f, 4.5f).rotZ(-side * 0.62));
            roof.add(Rot.box("oak_planks", 0, 4.5f, side * 1.7f, 2.2f, 1.1f, 0.28f));
        }
        roof.add(Rot.box("stripped_dark_oak_log[axis=z]", 0, 5.5f, 0, 0.45f, 0.45f, 4.5f));
        roof.add(Rot.box("bricks", 1.3f, 5.4f, -0.8f, 0.7f, 2.0f, 0.7f));
        roof.add(Rot.box("campfire", 1.3f, 6.55f, -0.8f, 0.7f, 0.3f, 0.7f));
        door = bone();
        door.add(Rot.box("dark_oak_planks", 0.6f, 0, 0, 1.2f, 1.8f, 0.14f));
        door.add(Rot.box("iron_block", 1.0f, 0, 0.1f, 0.14f, 0.14f, 0.1f));
        legs = new Bone[4];
        for (int i = 0; i < 4; i++) {
            float sx = i % 2 == 0 ? -1 : 1, sz = i < 2 ? -1 : 1;
            legs[i] = bone();
            legs[i].add(Rot.beam("muddy_mangrove_roots", sx * 1.6f, 1.3f, sz * 1.3f, sx * 2.8f, 1.6f, sz * 2.2f, 0.55f));
            legs[i].add(Rot.beam("sculk", sx * 2.8f, 1.6f, sz * 2.2f, sx * 3.1f, 0, sz * 2.5f, 0.45f));
            legs[i].add(Rot.box("bone_block", sx * 3.1f, 0.1f, sz * 2.5f, 0.7f, 0.2f, 0.7f));
        }
        soot = new Bone[5];
        for (int i = 0; i < 5; i++) {
            soot[i] = bone();
            Rot.orb(soot[i], "blackstone", 0, 0, 0, 0.55f);
            soot[i].add(Rot.box("magma_block", 0, 0, 0, 0.62f, 0.62f, 0.62f).rotY(0.6).rotX(0.6));
        }
        waves = new Bone[2];
        for (int w = 0; w < 2; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "rooted_dirt", 1, 28, 0.07f, 0.4f, 0.2f);
        }
        yard(Fence.circle(0, 0, 11));
    }

    private void aim(int i) {
        int hit = stage.warn() + i * every + notice();
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float size = stage.size();
        from[0] = home[0];
        from[1] = home[1];
        mark[0] = px;
        mark[1] = pz;
        yaw = (float) Math.atan2(px - home[0], pz - home[1]);
        switch (kind[i]) {
            case LEAP -> {
                float far = (float) Math.hypot(px, pz);
                if (far > 8) {
                    mark[0] *= 8 / far;
                    mark[1] *= 8 / far;
                }
                home[0] = mark[0];
                home[1] = mark[1];
                plan(hit, 3, new Hit.Circle(mark[0], mark[1], 3.3f * size, 0, 4));
                float speed = 0.32f * stage.speed();
                for (int k = 0; k * speed < 14; k++) {
                    plan(hit + 8 + k, 1, new Hit.Ring(mark[0], mark[1], 3.3f * size + k * speed, 0.55f, 0, 0.4f));
                }
            }
            case DOOR -> {
                for (int n = 0; n < 3; n++) {
                    float a = yaw + (n == 0 ? 0 : n == 1 ? 0.5f : -0.5f);
                    plan(hit + (n == 0 ? 0 : 14), 4, new Hit.Lane(home[0] + sin(a) * 1.5f, home[1] + cos(a) * 1.5f,
                            home[0] + sin(a) * 24, home[1] + cos(a) * 24, 2.1f * size, 0, 2.4f));
                }
            }
            case CHIMNEY -> {
                double turn = stage.random.nextDouble() * Math.PI * 2;
                for (int n = 0; n < 5; n++) {
                    double a = turn + Math.PI / 2 * n;
                    drops[n][0] = n == 0 ? px : px + sin(a) * 3.4f;
                    drops[n][1] = n == 0 ? pz : pz + cos(a) * 3.4f;
                    plan(hit + n * 5, 3, new Hit.Circle(drops[n][0], drops[n][1], 1.7f * size, 0, 2.6f));
                }
            }
            default -> {
                throwAngle = yaw;
                float speed = 0.45f * stage.speed();
                for (int k = 0; k * speed < 24; k++) {
                    float d = 2 + k * speed;
                    plan(hit + k, 1, new Hit.Circle(home[0] + sin(yaw) * d, home[1] + cos(yaw) * d, 2.2f * size, 1.55f, 3.2f));
                }
            }
        }
    }

    @Override
    public int duration() {
        return stage.warn() + count * every + 45;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - stage.warn();
        if (since >= 0 && since % every == 0 && since / every < count) {
            int i = since / every;
            aim(i);
            f.sound("block.wooden_door.open", home[0], 2, home[1], 3f, 0.5f);
            f.notice(kind[i] == LEAP ? "IT LEAPS: GET CLEAR, THEN HOP" : kind[i] == DOOR ? "THE DOOR SPEWS"
                    : kind[i] == CHIMNEY ? "THE CHIMNEY COUGHS" : "THE ROOF FLIES: SNEAK", Rot.AMBER);
        }
        int i = since < 0 ? -1 : Math.min(count - 1, since / every);
        int into = i < 0 ? -1 : since - i * every;
        int hit = notice();
        float rise = smooth(t / 24f);
        float x = home[0], z = home[1], y = -7 * (1 - rise);
        float squat = 0, gape = 0;
        float end = smooth((t - duration() + 26) / 22f);
        y -= end * 8;
        if (i >= 0 && kind[i] == LEAP) {
            float p = clamp01((into - (hit - 16)) / 16f);
            x = lerp(from[0], mark[0], p);
            z = lerp(from[1], mark[1], p);
            y += sin(p * Math.PI) * 6;
            squat = into < hit - 16 ? smooth(into / 8f) * 0.7f : into >= hit && into < hit + 8 ? 0.8f : 0;
            if (into == hit) {
                Rot.boom(f, x, 0.3f, z);
                f.particle("DUST_PLUME", x, 0.3f, z, 70, 3.5f);
                f.sound("entity.generic.big_fall", x, 0, z, 4f, 0.5f);
            }
            if (into == hit - 16) f.sound("entity.slime.jump", from[0], 1, from[1], 3f, 0.4f);
        }
        if (i >= 0 && kind[i] == DOOR) {
            gape = smooth(into / (float) hit) * (1 - smooth((into - hit - 20) / 8f));
            if (into == hit || into == hit + 14) {
                float[] turns = into == hit ? new float[]{0} : new float[]{0.5f, -0.5f};
                for (float turn : turns) {
                    float a = yaw + turn;
                    for (int d = 2; d < 20; d += 2) f.particle("SQUID_INK", x + sin(a) * d, 0.6f, z + cos(a) * d, 8, 0.6f);
                }
                f.sound("entity.warden.sonic_boom", x, 2, z, 3f, 0.7f);
            }
        }
        float breath = 0.06f * sin(t * 0.2);
        Rot.pose(f, body).at(x, y - squat + breath, z).rotY(yaw);
        for (int k = 0; k < 4; k++) {
            float step = 0.12f * sin(t * 0.4 + k * 1.6);
            Rot.pose(f, legs[k]).at(x, y + (step > 0 ? step : 0), z).rotY(yaw).scale(1 + squat * 0.2f, 1 - squat * 0.35f, 1 + squat * 0.2f);
        }
        float dx = sin(yaw), dz = cos(yaw);
        Rot.pose(f, door).at(x + dx * 1.75f - dz * 0.6f, y - squat + 2.5f, z + dz * 1.75f + dx * 0.6f)
                .rotY(yaw - gape * 2.1);
        boolean flung = i >= 0 && kind[i] == ROOF && into >= hit - 6;
        if (flung) {
            float d = 2 + Math.max(0, into - hit) * 0.45f * stage.speed();
            float back = smooth((into - hit - 55) / 10f);
            float lift = smooth((into - hit + 6) / 6f);
            float rx = lerp(x + sin(throwAngle) * Math.min(24, d), x, back);
            float rz = lerp(z + cos(throwAngle) * Math.min(24, d), z, back);
            // It skims over at head height, spinning
            float ry = lerp(y, -2.4f, lift * (1 - back));
            Rot.pose(f, roof).at(rx, ry, rz).rotY(yaw + (into - hit) * 0.6 * (1 - back));
            if (t % 3 == 0 && back < 0.5f) {
                f.particle("GUST", rx, 2.4f, rz, 1, 0.3f);
                f.sound("entity.phantom.flap", rx, 2, rz, 3f, 0.5f);
            }
        } else {
            float rattle = i >= 0 && kind[i] == ROOF ? 0.15f * sin(t * 2.3) : 0;
            Rot.pose(f, roof).at(x, y - squat + breath * 2 + Math.abs(rattle), z).rotY(yaw).rotZ(rattle * 0.3);
        }
        for (int n = 0; n < soot.length; n++) {
            int due = hit + n * 5;
            if (i < 0 || kind[i] != CHIMNEY || into < due - 22 || into > due) {
                f.bone(soot[n]).hide();
            } else {
                float p = (into - (due - 22)) / 22f;
                Rot.pose(f, soot[n]).at(lerp(x, drops[n][0], p), lerp(6.5f, 0.4f, p) + sin(p * Math.PI) * 6,
                        lerp(z, drops[n][1], p)).rotX(t * 0.3).rotY(t * 0.2);
                f.particle("LARGE_SMOKE", lerp(x, drops[n][0], p), lerp(6.5f, 0.4f, p) + sin(p * Math.PI) * 6,
                        lerp(z, drops[n][1], p), 3, 0.2f);
                if (into == due) Rot.boom(f, drops[n][0], 0.4f, drops[n][1]);
            }
        }
        for (int w = 0; w < waves.length; w++) f.bone(waves[w]).hide();
        int slot = 0;
        for (Hit hurt : planned(t)) {
            if (hurt instanceof Hit.Ring ring && slot < waves.length) {
                Rot.pose(f, waves[slot++]).at(ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
            }
        }
        if (t % 5 == 0) f.particle("CAMPFIRE_COSY_SMOKE", x + dz * 1.3f, y + 7, z - dx * 1.3f, 1, 0.1f);
        if (t == 1) f.sound("block.wood.break", 0, 1, 8, 4f, 0.5f);
    }
}
