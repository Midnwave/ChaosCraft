package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.Route;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Two frozen ghasts weep over the clearing. A tear bursts where it lands, throws a ripple to hop and
 * leaves a pool that stays for a while, so the floor you can use keeps shrinking and coming back.
 */
public class GhastTears extends ZoneScript {
    private static final float YARD = 12, SPLASH = 1.8f, POOL = 1.35f, REACH = 5.5f, RIPPLE = 0.45f;

    private static final class Tear {
        int start, land, weeper;
        float x, z, poolX, poolZ;
        boolean chosen;
    }

    private Tear[] tears;
    private int fuse, stay;
    private Route route;
    private Bone posts;
    private final Bone[] pools = new Bone[8], marks = new Bone[3];

    @Override
    protected void build() {
        fuse = Math.max(32, Math.round(36 / stage.speed()));
        stay = Math.round(stage.option("pool-ticks"));
        int gap = Math.max(22, Math.round(stage.option("tear-gap") / stage.speed()));
        tears = new Tear[Math.round(stage.option("tears"))];
        for (int i = 0; i < tears.length; i++) {
            tears[i] = new Tear();
            tears[i].start = stage.warn() + i * gap;
            tears[i].land = tears[i].start + fuse;
            tears[i].weeper = i % 2;
        }
        posts = bone();
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            float x = sin(a) * 13.4f, z = cos(a) * 13.4f;
            float h = i % 2 == 0 ? 3.4f : 2.2f;
            box(posts, "polished_blackstone", x, 0.3f, z, 1.2f, 0.6f, 1.2f).rotY(a);
            box(posts, "crying_obsidian", x, h / 2 + 0.4f, z, 0.6f, h, 0.6f).rotY(a + 0.5);
            box(posts, "soul_lantern", x, h + 0.75f, z, 0.5f, 0.6f, 0.5f).glow(0x66CCFF);
        }
        for (int i = 0; i < pools.length; i++) {
            Bone pool = pools[i] = bone();
            disc(pool, "blue_ice", POOL, 0.08f, 0.04f, 3);
            ring(pool, "light_blue_stained_glass", POOL, 16, 0.2f, 0.18f, 0.12f);
            spike(pool, 0.5f, 0, 0.3f, 0.45f, 0.2f);
            spike(pool, -0.4f, 0, -0.5f, 0.35f, 0.18f);
        }
        for (int i = 0; i < marks.length; i++) {
            ring(marks[i] = bone(), "white_stained_glass", SPLASH, 18, 0.16f, 0.06f, 0.05f);
        }
    }

    @Override
    public int duration() {
        return tears[tears.length - 1].land + 10 + stay + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    protected int lead() {
        return Math.min(36, fuse);
    }

    @Override
    protected int warningColour() {
        return 0x77BBFF;
    }

    private void choose(int i) {
        Tear tear = tears[i];
        Actor prey = stage.actors.get(i % stage.actors.size());
        float x = prey.pos.x, z = prey.pos.z;
        // Every other tear falls beside its prey, to foul the way out
        if (i % 2 == 1) {
            float a = (float) (stage.random.nextDouble() * Math.PI * 2);
            float r = 3 + stage.random.nextFloat() * 2;
            x += sin(a) * r;
            z += cos(a) * r;
        }
        float far = length(x, z);
        if (far > YARD - 1) {
            x *= (YARD - 1) / far;
            z *= (YARD - 1) / far;
        }
        tear.x = x;
        tear.z = z;
        // What pools runs downhill off the rim, so there is always a way round at the edge
        float in = Math.min(1, (YARD - 3.5f) / Math.max(0.1f, length(x, z)));
        tear.poolX = x * in;
        tear.poolZ = z * in;
        tear.chosen = true;
        replan();
    }

    private float ripple(Tear tear, int t) {
        float r = SPLASH + (t - tear.land - 3) * RIPPLE;
        return t >= tear.land + 3 && r < REACH ? r : -1;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Tear tear : tears) {
            if (!tear.chosen) continue;
            if (t >= tear.land && t < tear.land + 3) hits.add(new Hit.Circle(tear.x, tear.z, SPLASH, 0, 3));
            float r = ripple(tear, t);
            if (r > 0) hits.add(new Hit.Ring(tear.x, tear.z, r, 0.4f, 0, 0.6f));
            if (t >= tear.land + 12 && t < tear.land + 12 + stay) {
                hits.add(new Hit.Circle(tear.poolX, tear.poolZ, POOL, 0, 0.5f));
            }
        }
        return hits;
    }

    /** The planner that follows a hop through to the landing, which a ripple needs. */
    @Override
    public Coach coach(int t, Actor me) {
        if (route == null) route = new Route(this::at);
        return route.steer(t, me, fence(t), Coach.NONE);
    }

    private float[] weeper(int i, int t) {
        float a = t * 0.012f + i * (float) Math.PI;
        return new float[]{sin(a) * 9.5f, cos(a) * 9.5f};
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(posts).at(0, -5 * (1 - rise), 0);
        for (Bone pool : pools) f.bone(pool).hide();
        for (Bone mark : marks) f.bone(mark).hide();
        for (int i = 0; i < 2; i++) {
            float[] at = weeper(i, t);
            float y = 10 + sin(t * 0.05 + i * 2) * 0.7f + 10 * (1 - rise);
            f.prop("ghast" + i, "mob:ghast", at[0], y, at[1], heading(-at[0], -at[1]), 1.1f);
            if (t % 4 == 0) f.particle("FALLING_WATER", at[0], y - 0.3f, at[1], 6, 1.2f);
        }

        int used = 0, marked = 0;
        for (int i = 0; i < tears.length; i++) {
            Tear tear = tears[i];
            if (t == tear.start) {
                choose(i);
                f.sound("entity.ghast.ambient", weeper(tear.weeper, t)[0], 9, weeper(tear.weeper, t)[1], 3f, 0.6f);
            }
            if (!tear.chosen) continue;
            int left = tear.land - t;
            if (left > 0 && left <= fuse) {
                float u = 1 - left / (float) fuse;
                float[] from = weeper(tear.weeper, tear.start);
                float x = lerp(from[0], tear.x, u), z = lerp(from[1], tear.z, u);
                float y = lerp(9, 0.5f, u * u) + sin(u * Math.PI) * 2;
                f.prop("tear" + (i % 3), "item:ghast_tear", x, y, z, t * 0.3f, 2.8f);
                if (t % 2 == 0) f.particle("FALLING_DRIPSTONE_WATER", x, y, z, 4, 0.2f);
                if (marked < marks.length) f.bone(marks[marked++]).at(tear.x, 0, tear.z).rotY(t * 0.15).visible = true;
                if (left % 10 == 0) f.sound("block.pointed_dripstone.drip_water", tear.x, 1, tear.z, 4f, 0.6f);
            }
            if (left == 0) {
                f.sound("entity.player.splash.high_speed", tear.x, 0.5f, tear.z, 4f, 0.6f);
                f.sound("block.glass.break", tear.x, 0.5f, tear.z, 3f, 0.5f);
                f.particle("SPLASH", tear.x, 0.4f, tear.z, 60, 1.6f);
                shatter(f, tear.x, 0.6f, tear.z);
                chill(f, 3, tear.x, tear.z, SPLASH);
            }
            float r = ripple(tear, t);
            if (r > 0 && t % 2 == 0) dustRing(f, tear.x, tear.z, r, 0xBFE8FF, 36);
            int age = t - tear.land;
            if (age >= 0 && age < 12 + stay && used < pools.length) {
                float grow = smooth(age / 12f) * smooth((12 + stay - age) / 8f);
                f.bone(pools[used++]).at(tear.poolX, 0, tear.poolZ).scale(grow, 1, grow).visible = true;
                if ((t + i * 3) % 10 == 0) f.particle("SNOWFLAKE", tear.poolX, 0.3f, tear.poolZ, 3, 0.8f);
            }
        }
        if (t % 6 == 0) frost(f, sin(t * 0.04) * 8, 6, cos(t * 0.06) * 8, 10, 3);
        if (t % 40 == 20) chill(f, 1, 0, 0, 13);
        if (t == 4) f.notice("The sky is weeping. Leave the mark, hop the ripple, stay out of the pools", 0x99CCFF);
    }
}
