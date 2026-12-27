package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Get back on your pillow and keep your face turned from the grinning thing that circles it. The
 * pillow only fills while it is behind your back, so you turn as it turns, and hop its tail.
 */
final class EyesShut extends Vigil {
    private static final float PILLOW = 2.3f;
    private static final float ORBIT = 6f;

    private Bone pillow, mask, calm, grin;
    private Bone[] arms, fill;
    private float x, z, phase, orbit;
    private int hold, tail, filled, beats;
    private boolean halfway;

    @Override
    protected void make() {
        hold = count("hold-ticks");
        tail = timed(stage.option("tail-ticks"), 40);
        orbit = stage.option("orbit") * 0.02f * pace() * (fear().worst() >= 3 ? 1.25f : 1);
        float[] at = polar(roll(0, TAU), 4f);
        x = at[0];
        z = at[1];
        phase = roll(0, TAU);

        pillow = bone();
        box(pillow, "white_wool", 0, 0.08f, 0, 3.4f, 0.16f, 2.6f);
        for (int i = -1; i <= 1; i += 2) {
            for (int j = -1; j <= 1; j += 2) box(pillow, "light_gray_wool", i * 1.7f, 0.12f, j * 1.3f, 0.45f, 0.24f, 0.45f);
        }
        ring(pillow, "purple_stained_glass", PILLOW, 24, 0.14f, 0.06f, 0.1f);
        fill = bones(12);
        for (Bone pip : fill) box(pip, "sea_lantern", 0, 0, 0, 0.3f, 0.3f, 0.3f);
        mask = bone();
        Decor.face(mask, "smooth_quartz", 1.7f);
        calm = bone();
        Decor.eyes(calm, "black_concrete", 1.7f, 0.1f);
        grin = bone();
        Decor.eyes(grin, "redstone_block", 1.7f, 0.34f);
        for (int i = -3; i <= 3; i++) box(grin, "bone_block", i * 0.22f, -0.95f, -0.4f, 0.14f, 0.3f, 0.06f);
        arms = bones(2);
        for (Bone arm : arms) {
            beam(arm, "black_wool", 0, 0, 0, 0.6f, -1.2f, -0.2f, 0.45f);
            beam(arm, "black_wool", 0.6f, -1.2f, -0.2f, 0.3f, -2.2f, -0.8f, 0.3f);
            for (int i = -1; i <= 1; i++) {
                beam(arm, "bone_block", 0.3f, -2.2f, -0.8f, 0.3f + i * 0.3f, -2.6f, -1.2f, 0.1f);
            }
        }
    }

    @Override
    protected int window() {
        return hold * 2 + 170;
    }

    @Override
    protected String task() {
        return "Lie on the pillow and never look at it";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float[] face(int t) {
        float a = phase + orbit * t + 0.7f * sin(t * 0.019f);
        return new float[]{x + sin(a) * ORBIT, z + cos(a) * ORBIT};
    }

    /** It opens its eyes for a while every so often. */
    private boolean grinning(int t) {
        int since = t - stage.warn() - 30;
        return since >= 0 && since % 110 < 34;
    }

    @Override
    protected List<Hit> live(int t) {
        if (!grinning(t)) return List.of();
        float[] at = face(t);
        return List.of(new Hit.Stare(at[0], at[1], 0, 0, 40));
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        float[] at = face(t);
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(x, z) <= PILLOW && actor.air < 1.0f
                    && !actor.looksAt(at[0], at[1], Math.toRadians(65))) {
                filled++;
                if (filled % 10 == 0) f.sound("block.note_block.chime", x, 1, z, 2f, 0.6f + 1.2f * filled / hold);
                break;
            }
        }
        if (!halfway && filled >= hold / 2) {
            halfway = true;
            fear().sootheAll();
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % tail == 0) {
            float[] from = face(t + lead());
            for (int k = 0; k < 36; k++) {
                threats.addUnmarked(new Hit.Ring(from[0], from[1], 0.5f + k * 0.38f, 0.5f, 0, ANKLE), t + lead() + k, 1);
            }
            f.warn(new Hit.Circle(from[0], from[1], 1, 0, 1), 0x9030C0);
            if (beats++ % 2 == 1) {
                for (Actor actor : stage.actors) {
                    threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.0f, 0, 2.4f), t + lead() + 6, 5);
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return filled >= hold;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        put(f, pillow, x, -0.3f * (1 - rise), z);
        for (int i = 0; i < fill.length; i++) {
            float a = TAU * i / fill.length;
            boolean lit = filled * fill.length >= (i + 1) * hold;
            Frame.State pip = put(f, fill[i], x + sin(a) * PILLOW, lit ? 0.55f : -0.4f, z + cos(a) * PILLOW)
                    .rotY(a + t * 0.05);
            if (!lit) pip.hide();
        }
        float[] at = face(t);
        float toward = (float) Math.atan2(x - at[0], z - at[1]);
        boolean open = !succeeded() && grinning(t);
        float y = 2.7f + sin(t * 0.07f) * 0.3f - 6 * (1 - rise);
        if (succeeded()) y -= Math.min(6, (t - succeededAt()) * 0.3f);
        put(f, mask, at[0], y, at[1]).rotY(toward + PI);
        put(f, calm, at[0], y, at[1]).rotY(toward + PI);
        put(f, grin, at[0], y, at[1]).rotY(toward + PI);
        hide(f, open ? calm : grin);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1;
            put(f, arms[i], at[0] + cos(toward) * side * 1.5f, y - 0.2f, at[1] - sin(toward) * side * 1.5f)
                    .rotY(toward + PI).rotX(sin(t * 0.12f + i * 2) * 0.3f);
        }
        if (succeeded()) return;
        if (t % 6 == 0) f.particle("SMOKE", at[0], y - 1.8f, at[1], 6, 0.6f);
        if (playing(t)) {
            int since = t - stage.warn() - 30;
            if (since >= -20 && (since + 20) % 110 == 0) {
                f.sound("entity.witch.celebrate", at[0], y, at[1], 3f, 0.6f);
                f.notice("It is opening its eyes", 0xFF3030);
            }
            if (open && t % 4 == 0) f.dust(0xFF2020, at[0], y + 0.4f, at[1], 8, 0.6f, 1.6f);
            for (Hit hit : threats.at(t)) {
                if (!(hit instanceof Hit.Ring ring)) continue;
                if (ring.radius() < 0.6f) f.sound("entity.player.attack.sweep", ring.x(), 1, ring.z(), 4f, 0.5f);
                int dots = Math.min(70, Math.round(ring.radius() * 7) + 6);
                for (int i = 0; i < dots; i++) {
                    float a = TAU * i / dots;
                    float px = ring.x() + sin(a) * ring.radius();
                    float pz = ring.z() + cos(a) * ring.radius();
                    if (px * px + pz * pz <= 121) f.dust(0x7020A0, px, 0.25f, pz, 1, 0.05f, 1.5f);
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() - 10) return Coach.NONE;
        float[] at = face(t + 1);
        return Coach.run(x, z, "Onto the pillow, back to it")
                .lookingAt(me.pos.x * 2 - at[0], me.pos.z * 2 - at[1]);
    }
}
