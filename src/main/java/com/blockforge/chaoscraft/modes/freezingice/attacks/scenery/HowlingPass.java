package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A mountain pass walled with ice needles. Spiked snowballs tumble down it from both ends while gusts
 * shove everyone across the glassy floor toward the walls.
 */
public class HowlingPass extends ZoneScript {
    private static final float YARD = 9, END = 13.5f, BOULDER = 1.25f;
    private static final int GUST = 44, CALM = 40;

    private static final class Ball {
        int start;
        float x;
        int way;
        boolean chosen;
    }

    private Ball[] balls;
    private float speed, gust;
    private int travel, firstWay;
    private Bone walls;
    private final Bone[] pool = new Bone[7];

    @Override
    protected void build() {
        speed = stage.option("roll-speed") * clamp(stage.speed(), 0.75f, 1.25f);
        gust = stage.option("gust-strength");
        travel = (int) Math.ceil(END * 2 / speed);
        int gap = Math.max(20, Math.round(stage.option("boulder-gap") / stage.speed()));
        balls = new Ball[Math.round(stage.option("boulders"))];
        for (int i = 0; i < balls.length; i++) {
            balls[i] = new Ball();
            balls[i].start = stage.warn() + i * gap;
            balls[i].way = stage.random.nextBoolean() ? 1 : -1;
        }
        firstWay = stage.random.nextBoolean() ? 1 : -1;

        walls = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 9; i++) {
                float z = -8.8f + i * 2.2f;
                float h = 4 + (i * 7 % 5) * 0.8f;
                box(walls, i % 3 == 0 ? "stone" : "deepslate", side * 11, h / 2, z, 2.2f, h, 2.3f)
                        .rotY((i * 37 % 7 - 3) * 0.06);
                box(walls, "snow_block", side * 11, h + 0.2f, z, 2.3f, 0.4f, 2.4f);
                beam(walls, "packed_ice", side * 10, 0.5f, z + 0.4f, side * 8.6f, 0.9f, z + 0.4f, 0.4f);
                beam(walls, "ice", side * 10, 1.4f, z - 0.6f, side * 9.0f, 1.7f, z - 0.6f, 0.26f);
                spike(walls, side * 8.8f, 0, z - 0.2f, 1.0f, 0.3f);
                if (i % 2 == 0) icicle(walls, side * 9.8f, h, z, 1.6f, 0.34f);
            }
        }
        for (int i = 0; i < pool.length; i++) {
            Bone ball = pool[i] = bone();
            orb(ball, "snow_block", 0, 0, 0, 1.0f);
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4;
                beam(ball, "packed_ice", 0, sin(a) * 0.8f, cos(a) * 0.8f, (k % 2 - 0.5f) * 0.8f, sin(a) * 1.4f,
                        cos(a) * 1.4f, 0.24f);
            }
        }
    }

    @Override
    public int duration() {
        return balls[balls.length - 1].start + travel + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, YARD, YARD);
    }

    @Override
    protected int lead() {
        return 30;
    }

    @Override
    protected int warningColour() {
        return 0xBBE8FF;
    }

    private static float roll(Ball ball, float speed, int t) {
        return ball.way * (-END + speed * (t - ball.start));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) hits.add(new Hit.Rect(side * 9.0f, 0, 0.7f, YARD + 0.5f, 0, 0, 3));
        for (Ball ball : balls) {
            if (!ball.chosen || t < ball.start || t > ball.start + travel) continue;
            hits.add(new Hit.Circle(ball.x, roll(ball, speed, t), BOULDER, 0, 2.2f));
        }
        return hits;
    }

    /** What is left, on tick t, of the wind's last shove. */
    private float shove(int t) {
        for (int q = t - 1; q >= Math.max(stage.warn(), t - 10); q--) {
            int beat = q - stage.warn(), phase = beat % (GUST + CALM);
            if (q < duration() - 30 && phase >= CALM && phase % 5 == 0) {
                int way = (beat / (GUST + CALM)) % 2 == 0 ? firstWay : -firstWay;
                return way * gust * (float) Math.pow(0.6, t - q - 1);
            }
        }
        return 0;
    }

    /** The way out the zones give, leaning into whatever the wind is doing. */
    @Override
    public Coach coach(int t, Actor me) {
        Coach go = super.coach(t, me);
        float wind = shove(t);
        if (wind == 0) return go;
        float dx = 0, dz = 0;
        if (go.x() != null) {
            dx = go.x() - me.pos.x;
            dz = go.z() - me.pos.z;
            float far = length(dx, dz), stride = go.sprint() ? Sim.SPRINT : Sim.WALK;
            if (far > stride) {
                dx *= stride / far;
                dz *= stride / far;
            }
        }
        return new Coach(me.pos.x + dx - wind, me.pos.z + dz, go.jump(), go.sneak(), true,
                go.x() == null ? "Lean into it" : go.tip(), go.look(), go.strike());
    }
    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(walls).at(0, -8 * (1 - rise), 0);
        for (Bone bone : pool) f.bone(bone).hide();

        int used = 0;
        for (int i = 0; i < balls.length; i++) {
            Ball ball = balls[i];
            if (!ball.chosen && t >= ball.start - 24) {
                Actor prey = stage.actors.get(i % stage.actors.size());
                ball.x = clamp(prey.pos.x + (stage.random.nextFloat() - 0.5f) * 1.2f, -5.2f, 5.2f);
                ball.chosen = true;
                replan();
                f.sound("block.snow.break", ball.x, 1, -ball.way * END, 4f, 0.5f);
            }
            if (!ball.chosen || t > ball.start + travel || used >= pool.length) continue;
            float z = roll(ball, speed, Math.max(t, ball.start));
            float grow = smooth((t - ball.start + 24) / 20f) * smooth((ball.start + travel - t) / 10f);
            Frame.State state = f.bone(pool[used++]).at(ball.x, 1.15f * grow, z).rotX(ball.way * z * 0.9).scale(grow);
            state.visible = true;
            if (t < ball.start) {
                if (t % 3 == 0) f.particle("ITEM_SNOWBALL", ball.x, 1, z, 8, 0.8f);
            } else {
                if (t % 2 == 0) f.particle("SNOWFLAKE", ball.x, 0.4f, z - ball.way, 6, 0.7f);
                if ((t - ball.start) % 14 == 0) {
                    f.sound("block.powder_snow.step", ball.x, 1, z, 4f, 0.5f);
                    f.sound("entity.goat.ram_impact", ball.x, 1, z, 2f, 0.5f);
                }
            }
        }

        // The wind: a warning howl, then a shove to one side
        int beat = t - stage.warn();
        if (beat >= 0 && t < duration() - 30) {
            int phase = beat % (GUST + CALM);
            int way = (beat / (GUST + CALM)) % 2 == 0 ? firstWay : -firstWay;
            if (phase == CALM - 24) {
                f.notice(way > 0 ? "Gust coming! Lean against it" : "Gust the other way! Lean against it", 0xCCF0FF);
                f.sound("item.elytra.flying", -way * 9, 3, 0, 4f, 1.6f);
            }
            if (phase >= CALM) {
                if (phase % 5 == 0) f.push(0, 0, 13, way * gust, 0, 0);
                if (phase == CALM) f.sound("entity.breeze.wind_burst", -way * 9, 3, 0, 5f, 0.5f);
                if (phase % 2 == 0) {
                    for (int k = 0; k < 6; k++) {
                        float z = -8 + (k * 3.1f + t * 0.4f) % 16;
                        float x = way * (-9 + (phase * 0.9f + k * 4.7f) % 18);
                        f.particle("CLOUD", x, 0.6f + k % 3, z, 2, 0.3f);
                        frost(f, x, 1.2f, z, 5, 0.6f);
                    }
                }
                f.prop("flying", "item:snowball", way * (-9 + (phase - CALM) * 0.42f), 2.6f, sin(t * 0.1) * 5,
                        t * 0.5f, 2.2f);
            }
            float windward = -way * 10;
            f.prop("breeze", "mob:breeze", windward, 3.5f + sin(t * 0.15) * 0.4f, 0, heading(way, 0), 1.8f);
        }
        if (t % 6 == 0) frost(f, sin(t * 0.09) * 6, 4, cos(t * 0.07) * 8, 12, 3);
        if (t % 40 == 10) chill(f, 1, 0, 0, 13);
        if (t == 4) f.notice("The pass howls. Dodge the rolling ice, and keep off the needled walls", 0xCCF0FF);
    }
}
