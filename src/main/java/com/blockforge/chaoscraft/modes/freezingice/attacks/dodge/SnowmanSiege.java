package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Snowmen build themselves around you and start lobbing frozen cannonballs. Knock their heads off
 * before they bury you; shadows show where each ball will land.
 */
public class SnowmanSiege extends ZoneScript {
    private static final float RING = 7, YARD = 9.5f;
    private static final int BUILD = 30, FLIGHT = 24;

    private int count, every;
    private float turned;
    private int[] smashed;
    private final List<float[]> shots = new ArrayList<>();
    private Bone[] base, chest, head, balls, shadows;
    private Bone rim;

    @Override
    protected void build() {
        count = Math.round(stage.option("snowmen"));
        every = Math.max(24, Math.round(stage.option("throw-gap") / stage.speed()));
        turned = (float) (stage.random.nextDouble() * Math.PI * 2);
        smashed = new int[count];
        base = new Bone[count];
        chest = new Bone[count];
        head = new Bone[count];
        for (int i = 0; i < count; i++) {
            base[i] = bone();
            orb(base[i], "snow_block", 0, 0.75f, 0, 0.85f);
            chest[i] = bone();
            orb(chest[i], "snow_block", 0, 0, 0, 0.62f);
            for (int b = 0; b < 3; b++) box(chest[i], "coal_block", 0, 0.3f - b * 0.3f, 0.64f, 0.14f, 0.14f, 0.1f);
            for (int side = -1; side <= 1; side += 2) {
                beam(chest[i], "spruce_log", side * 0.5f, 0.1f, 0, side * 1.5f, 0.7f, 0.2f, 0.14f);
                beam(chest[i], "spruce_log", side * 1.15f, 0.48f, 0.13f, side * 1.3f, 0.95f, 0.15f, 0.08f);
            }
            head[i] = bone();
            orb(head[i], "snow_block", 0, 0, 0, 0.45f);
            box(head[i], "orange_concrete", 0, 0, 0.62f, 0.12f, 0.12f, 0.45f);
            for (int side = -1; side <= 1; side += 2) {
                box(head[i], "redstone_block", side * 0.17f, 0.14f, 0.44f, 0.12f, 0.12f, 0.08f).glow(0xFF3030);
            }
            box(head[i], "black_concrete", 0, 0.45f, 0, 0.95f, 0.1f, 0.95f);
            box(head[i], "black_concrete", 0, 0.75f, 0, 0.6f, 0.55f, 0.6f);
            box(head[i], "red_wool", 0, -0.42f, 0, 0.85f, 0.2f, 0.85f);
        }
        balls = new Bone[12];
        shadows = new Bone[12];
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone();
            orb(balls[i], "packed_ice", 0, 0, 0, 0.5f);
            orb(balls[i], "snow_block", 0.15f, 0.2f, 0.1f, 0.3f);
            shadows[i] = bone();
            ring(shadows[i], "gray_concrete", 1.5f, 14, 0.18f, 0.05f, 0.05f);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    private float x(int i) {
        return sin(turned + i * Math.PI * 2 / count) * RING;
    }

    private float z(int i) {
        return cos(turned + i * Math.PI * 2 / count) * RING;
    }

    private int readyAt(int i) {
        return stage.warn() + BUILD + i * 12;
    }

    @Override
    public int duration() {
        int longest = stage.warn() + Math.round(stage.option("active-ticks"));
        for (int i = 0; i < count; i++) if (smashed[i] == 0) return longest;
        int last = 0;
        for (int at : smashed) last = Math.max(last, at);
        return Math.min(longest, last + FLIGHT + 20);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** Each shot is {thrownAt, x, z, fromSnowman}. */
    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] shot : shots) {
            int since = t - (int) shot[0] - FLIGHT;
            if (since >= 0 && since < 3) hits.add(new Hit.Circle(shot[1], shot[2], 1.7f, 0, 3));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(id.indexOf('_') + 1));
        if (i >= 0 && i < count && smashed[i] == 0) smashed[i] = -1;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            float built = clamp01((t - readyAt(i) + BUILD) / (float) BUILD);
            float yaw = heading(stage.target.pos.x - x(i), stage.target.pos.z - z(i));
            if (smashed[i] == -1) {
                smashed[i] = t;
                shatter(f, x(i), 2.8f, z(i));
                f.sound("entity.snow_golem.death", x(i), 2, z(i), 3f, 1);
                f.particle("ITEM_SNOWBALL", x(i), 1.5f, z(i), 60, 0.8f);
            }
            float down = smashed[i] > 0 ? smooth((t - smashed[i]) / 8f) : 0;
            // Rolled into place: the base first, then the chest, then the head with its hat
            float roll = smooth(built * 2.5f);
            f.bone(base[i]).at(x(i), -1.6f * (1 - roll) - 1.1f * down, z(i)).rotY(yaw).scale(1, 1 - 0.4f * down, 1);
            Frame.State middle = f.bone(chest[i]).at(x(i) + down * 0.8f, 1.95f - 1.6f * down, z(i)).rotY(yaw)
                    .rotZ(down * 1.3f).scale(smooth(built * 2.5f - 0.8f));
            if (built < 0.32f) middle.hide();
            float wind = 0;
            for (float[] shot : shots) {
                if ((int) shot[3] == i && t >= shot[0] - 8 && t < shot[0]) wind = smooth((t - shot[0] + 8) / 8f);
            }
            Frame.State top = f.bone(head[i]).at(x(i) - down * 1.6f, 2.95f + 3 * (1 - smooth(built * 2.5f - 1.5f))
                    - 2.5f * down, z(i)).rotY(yaw).rotX(-0.5f * wind).rotZ(down * 4);
            if (built < 0.6f || smashed[i] > 0 && t > smashed[i] + 12) top.hide();
            if (smashed[i] == 0 && t >= readyAt(i) && t < duration() - FLIGHT - 6) {
                f.target("head_" + i, x(i), 2.3f, z(i), 1.1f);
                if (Math.floorMod(t - readyAt(i) - 8, every + i * 3) == 0) lob(i, t, f);
            }
        }
        int used = 0;
        for (float[] shot : shots) {
            int since = t - (int) shot[0];
            if (since < 0 || since >= FLIGHT + 8 || used >= balls.length) continue;
            int from = (int) shot[3];
            float u = clamp01(since / (float) FLIGHT);
            Frame.State ball = f.bone(balls[used]).at(lerp(x(from), shot[1], u), lerp(2.8f, 0.3f, u) + 4 * u * (1 - u) * 4,
                    lerp(z(from), shot[2], u)).rotX(since * 0.4f);
            Frame.State shadow = f.bone(shadows[used]).at(shot[1], 0, shot[2]).scale(0.4f + 0.6f * u);
            if (since >= FLIGHT) {
                ball.hide();
                shadow.hide();
            }
            if (since == FLIGHT) {
                thud(f, shot[1], shot[2]);
                chill(f, 3, shot[1], shot[2], 2);
            }
            used++;
        }
        for (int i = used; i < balls.length; i++) {
            f.bone(balls[i]).hide();
            f.bone(shadows[i]).hide();
        }
        if (t == 4) f.notice("Knock their heads off!", 0x9FE8FF);
    }

    private void lob(int i, int t, Frame f) {
        Actor prey = stage.actors.get(stage.random.nextInt(stage.actors.size()));
        shots.add(new float[]{t, prey.pos.x, prey.pos.z, i});
        replan();
        f.sound("entity.snow_golem.shoot", x(i), 3, z(i), 3f, 0.6f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach dodge = super.coach(t, me);
        if (dodge.x() != null) return dodge;
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (smashed[i] == 0 && t >= readyAt(i)
                    && (best < 0 || me.distanceXZ(x(i), z(i)) < me.distanceXZ(x(best), z(best)))) {
                best = i;
            }
        }
        if (best < 0) return dodge;
        float gx = x(best) * 0.68f, gz = z(best) * 0.68f;
        float dx = gx - me.pos.x, dz = gz - me.pos.z;
        float d = length(dx, dz);
        boolean walk = me.distanceXZ(x(best), z(best)) > 2.8f && d > 0.1f
                // Never walk into a shadow that is about to be filled
                && !shadowed(t, me.pos.x + dx / d * Math.min(d, 0.8f), me.pos.z + dz / d * Math.min(d, 0.8f));
        Coach go = walk ? Coach.run(gx, gz, "Knock their heads off")
                : new Coach(null, null, false, false, false, "Punch the head!");
        return me.distanceXZ(x(best), z(best)) <= 3.6f ? go.striking("head_" + best) : go;
    }

    private boolean shadowed(int t, float px, float pz) {
        for (float[] shot : shots) {
            int since = t - (int) shot[0] - FLIGHT;
            if (since < 3 && length(px - shot[1], pz - shot[2]) < 2.3f) return true;
        }
        return false;
    }
}
