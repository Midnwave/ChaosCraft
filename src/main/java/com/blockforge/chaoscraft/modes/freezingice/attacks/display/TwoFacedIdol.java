package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A carved idol turns its head and its eyes light. Blue eyes freeze the half it looks at; red eyes
 * freeze the half behind its back. No lines are drawn on the floor: read it.
 */
public class TwoFacedIdol extends DodgeScript {
    private static final float IZ = 4, YARD = 9;
    private static final int TURN = 12, BLAST = 4;

    private static final class Gaze {
        int start;
        float look;
        boolean blue, chosen;

        /** The middle of the half that freezes. */
        float cold() {
            return blue ? look : look + (float) Math.PI;
        }
    }

    private Gaze[] gazes;
    private int read;
    private float base, shown;
    private Bone body, head, blueEyes, redEyes, rim;
    private final Bone[] shards = new Bone[10];

    @Override
    protected void build() {
        read = Math.max(30, Math.round(stage.option("read-ticks") / stage.speed()));
        gazes = new Gaze[Math.round(stage.option("turns"))];
        for (int i = 0; i < gazes.length; i++) {
            gazes[i] = new Gaze();
            gazes[i].start = stage.warn() + i * (TURN + read + 40);
        }
        base = (float) (stage.random.nextDouble() * Math.PI * 2);
        float s = clamp(stage.size(), 0.85f, 1.25f);

        body = bone();
        box(body, "cobbled_deepslate", 0, 0.3f, 0, 2.4f * s, 0.6f, 2.4f * s);
        box(body, "stone_bricks", 0, 1.3f * s, 0, 1.5f * s, 1.6f * s, 1.5f * s);
        box(body, "mossy_stone_bricks", 0, 2.4f * s, 0, 1.2f * s, 0.7f * s, 1.2f * s);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + Math.PI / 4;
            beam(body, "stone_bricks", sin(a) * 1.0f * s, 0.5f, cos(a) * 1.0f * s, sin(a) * 0.5f * s, 2.4f * s,
                    cos(a) * 0.5f * s, 0.36f);
            icicle(body, sin(a) * 1.15f * s, 0.62f, cos(a) * 1.15f * s, 0.55f, 0.24f);
        }

        head = bone();
        box(head, "chiseled_stone_bricks", 0, 0, 0, 2.0f * s, 1.9f * s, 1.7f * s);
        box(head, "polished_andesite", 0, 0.75f * s, 0.75f * s, 2.15f * s, 0.34f, 0.5f);
        box(head, "polished_andesite", 0, -0.05f * s, 0.95f * s, 0.34f, 0.8f * s, 0.34f);
        box(head, "black_concrete", 0, -0.65f * s, 0.86f * s, 1.0f * s, 0.24f, 0.06f);
        for (int i = -2; i <= 2; i++) box(head, "bone_block", i * 0.18f * s, -0.6f * s, 0.9f * s, 0.1f, 0.14f, 0.05f);
        box(head, "snow_block", 0, 1.08f * s, 0, 1.8f * s, 0.24f, 1.5f * s);
        for (int side = -1; side <= 1; side += 2) {
            beam(head, "dripstone_block", side * 0.9f * s, 0.5f, 0, side * 2.1f * s, 1.3f * s, 0, 0.34f);
            beam(head, "dripstone_block", side * 2.1f * s, 1.3f * s, 0, side * 2.0f * s, 2.3f * s, 0.3f, 0.22f);
            icicle(head, side * 1.6f * s, 0.9f * s, 0, 0.8f, 0.2f);
        }
        blueEyes = bone();
        redEyes = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(blueEyes, "sea_lantern", side * 0.5f * s, 0.34f * s, 0.88f * s, 0.48f, 0.34f, 0.08f).glow(0x2299FF);
            box(blueEyes, "blue_stained_glass", side * 0.5f * s, 0.34f * s, 0.93f * s, 0.6f, 0.44f, 0.06f).glow(0x2299FF);
            box(redEyes, "shroomlight", side * 0.5f * s, 0.34f * s, 0.88f * s, 0.48f, 0.34f, 0.08f).glow(0xFF2222);
            box(redEyes, "red_stained_glass", side * 0.5f * s, 0.34f * s, 0.93f * s, 0.6f, 0.44f, 0.06f).glow(0xFF2222);
        }
        for (int i = 0; i < shards.length; i++) {
            shards[i] = bone();
            spike(shards[i], 0, 0, 0, 1.6f + (i % 3) * 0.5f, 0.6f);
        }
        Fence yard = Fence.circle(0, IZ, YARD);
        rail(yard);
        rim = bone();
        ring(rim, "blue_ice", 2.0f, 20, 0.3f, 0.14f, 0.08f);
    }

    @Override
    public int duration() {
        return gazes[gazes.length - 1].start + TURN + read + 44;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, IZ, YARD);
    }

    private int blastAt(Gaze gaze) {
        return gaze.start + TURN + read;
    }

    private float stamp(Gaze gaze, int t) {
        int since = t - blastAt(gaze) - 8;
        float r = 1.4f + since * 0.36f;
        return gaze.chosen && since >= 0 && r < 12 ? r : -1;
    }

    private void choose(int i) {
        Gaze gaze = gazes[i];
        Actor prey = stage.actors.get(i % stage.actors.size());
        float a = heading(prey.pos.x, prey.pos.z - IZ);
        int quarter = Math.round(wrap(a - base) / (float) (Math.PI / 2));
        // Usually the half you are in; sometimes the other, to catch whoever runs without looking
        boolean onYou = i == 0 || stage.random.nextFloat() < 0.7f;
        float cold = base + quarter * (float) (Math.PI / 2) + (onYou ? 0 : (float) Math.PI);
        gaze.blue = stage.random.nextBoolean();
        gaze.look = gaze.blue ? cold : cold + (float) Math.PI;
        gaze.chosen = true;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 22f);
        float s = clamp(stage.size(), 0.85f, 1.25f);
        Gaze now = null;
        for (int i = 0; i < gazes.length; i++) {
            if (t == gazes[i].start) choose(i);
            if (gazes[i].chosen && t >= gazes[i].start) now = gazes[i];
        }
        if (now != null) shown = wrap(shown + clamp(wrap(now.look - shown), -0.35f, 0.35f));

        f.bone(body).at(0, -5 * (1 - rise), IZ);
        f.bone(rim).at(0, -0.5f * (1 - rise), IZ).rotY(t * 0.02);
        float y = lerp(-2, 3.6f * s, rise);
        f.bone(head).at(0, y, IZ).rotY(shown);
        boolean lit = now != null && t >= now.start + TURN && t < blastAt(now) + BLAST + 4;
        Frame.State blue = f.bone(blueEyes).at(0, y, IZ).rotY(shown);
        Frame.State red = f.bone(redEyes).at(0, y, IZ).rotY(shown);
        if (!lit || !now.blue) blue.hide();
        if (!lit || now.blue) red.hide();
        for (Bone shard : shards) f.bone(shard).hide();

        for (Gaze gaze : gazes) {
            if (!gaze.chosen) continue;
            int blast = blastAt(gaze);
            if (t == gaze.start) {
                f.sound("block.grindstone.use", 0, 3, IZ, 4f, 0.5f);
                f.sound("block.stone.place", 0, 3, IZ, 4f, 0.5f);
            }
            if (t == gaze.start + TURN) {
                f.sound(gaze.blue ? "block.beacon.activate" : "block.respawn_anchor.charge", 0, 4, IZ, 4f, 1.2f);
            }
            if (t >= gaze.start + TURN && t < blast) {
                int colour = gaze.blue ? 0x3399FF : 0xFF3333;
                float fx = sin(gaze.look), fz = cos(gaze.look);
                if (t % 3 == 0) {
                    f.dust(colour, fx * 1.6f, y + 0.4f, IZ + fz * 1.6f, 10, 0.5f, 1.8f);
                    f.particle(gaze.blue ? "SOUL_FIRE_FLAME" : "FLAME", fx * 1.2f, y + 0.4f, IZ + fz * 1.2f, 3, 0.3f);
                }
                if ((blast - t) % 10 == 0) f.sound("block.note_block.bell", 0, 3, IZ, 3f, 0.8f);
            }
            float cold = gaze.cold();
            if (t >= blast && t < blast + BLAST) {
                f.hit(new Hit.Sector(0, IZ, 0, 14, cold - (float) (Math.PI / 2), cold + (float) (Math.PI / 2), 0, 3));
            }
            if (t == blast) {
                f.sound("entity.breeze.wind_burst", 0, 2, IZ, 4f, 0.5f);
                f.sound("block.glass.break", 0, 2, IZ, 4f, 0.4f);
                for (int i = 0; i < 30; i++) {
                    float a = cold + (i % 6 - 2.5f) * 0.5f;
                    float r = 2 + (i / 6) * 1.7f;
                    f.particle("SNOWFLAKE", sin(a) * r, 0.8f, IZ + cos(a) * r, 14, 0.8f);
                    if (i % 3 == 0) f.particle("CLOUD", sin(a) * r, 0.5f, IZ + cos(a) * r, 5, 0.6f);
                }
                chill(f, 4, sin(cold) * 4, IZ + cos(cold) * 4, 4);
            }
            int since = t - blast;
            if (since >= 0 && since < 14) {
                float up = smooth(since / 3f) * (1 - smooth((since - 8) / 6f));
                for (int i = 0; i < shards.length; i++) {
                    float a = cold + (i % 5 - 2) * 0.58f;
                    float r = i < 5 ? 3.4f : 6.6f;
                    Frame.State shard = f.bone(shards[i]).at(sin(a) * r, -2.6f * (1 - up), IZ + cos(a) * r);
                    shard.visible = true;
                }
            }
            float ring = stamp(gaze, t);
            if (ring > 0) {
                f.hit(new Hit.Ring(0, IZ, ring, 0.45f, 0, 0.6f));
                if (t % 2 == 0) dustRing(f, 0, IZ, ring, 0xD8F6FF, 48);
                if (since == 8) f.sound("entity.generic.explode", 0, 0.5f, IZ, 2f, 1.4f);
            }
        }
        if (t == 4) f.notice("Blue eyes freeze what it sees. Red eyes freeze behind it", 0x9FE8FF);
        if (t % 12 == 0) frost(f, 0, 5, IZ, 6, 1.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float dx = me.pos.x, dz = me.pos.z - IZ;
        float d = length(dx, dz);
        boolean jump = false;
        Coach go = Coach.NONE;
        for (Gaze gaze : gazes) {
            if (!gaze.chosen) continue;
            float ring = stamp(gaze, t + 1);
            if (ring > 0 && d - ring > -0.3f && d - ring <= 1.0f && me.air <= 0.001f) jump = true;
            if (t < gaze.start + TURN || t >= blastAt(gaze) + BLAST) continue;
            float vx = -sin(gaze.cold()), vz = -cos(gaze.cold());
            float into = dx * vx + dz * vz;
            if (into >= 1.3f) continue;
            float x = me.pos.x + vx * (1.8f - into), z = me.pos.z + vz * (1.8f - into);
            float far = length(x, z - IZ);
            if (far > YARD - 0.4f) {
                // Stay in the yard: slide in toward the middle of the safe half
                x = vx * 4;
                z = IZ + vz * 4;
            }
            go = Coach.run(x, z, "Cross to the safe half");
        }
        return jump ? go.andJump() : go;
    }
}
