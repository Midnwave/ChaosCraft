package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * The moon is a sleeping eye. While it sleeps, stars fall where you stand and you must keep moving out
 * from under them. When it wakes, anything that moves is seen: freeze. Sometimes it only twitches.
 */
final class WakingEye extends ZoneScript {
    private int gazing;
    private static final int STARS = 4;
    private static final float YARD = 9;

    private Bone ball, iris, lashes;
    private final Bone[] lids = new Bone[2];
    private final Bone[] star = new Bone[STARS * 2];
    private final Bone[] mark = new Bone[STARS * 2];
    private int wakes;
    private int[] sleeps, opens;
    private boolean[] twitch;
    private float[][] spot, scatter;
    private boolean[] aimed;

    @Override
    protected void build() {
        wakes = Math.round(stage.option("wakings"));
        gazing = Math.round(stage.option("open-ticks"));
        sleeps = new int[wakes];
        opens = new int[wakes];
        twitch = new boolean[wakes];
        int at = stage.warn();
        for (int i = 0; i < wakes; i++) {
            sleeps[i] = at;
            int rest = Math.round((34 + stage.random.nextInt(24)) / Math.min(1.3f, stage.speed()));
            opens[i] = at + Math.max(30, rest);
            twitch[i] = i > 0 && i < wakes - 1 && !twitch[i - 1] && stage.random.nextInt(4) == 0;
            at = opens[i] + (twitch[i] ? 4 : gazing) + 4;
        }
        spot = new float[wakes * STARS][2];
        aimed = new boolean[wakes * STARS];
        scatter = new float[wakes * STARS][2];
        for (int i = 0; i < scatter.length; i++) {
            float a = stage.random.nextFloat() * Lunar.TAU, r = i % STARS == 0 ? 0 : 2.5f + stage.random.nextFloat() * 3;
            scatter[i][0] = sin(a) * r;
            scatter[i][1] = cos(a) * r;
        }

        ball = bone();
        Lunar.moon(ball, "calcite", "light_gray_concrete", 3.4f, 50);
        iris = bone();
        Lunar.ghosts(iris, Shapes.disc("sea_lantern", 1.5f, 0.2f, 0, 5));
        Lunar.ghosts(iris, Shapes.disc("blue_concrete", 0.95f, 0.2f, 0.14f, 4));
        Lunar.ghosts(iris, Shapes.disc("black_concrete", 0.45f, 0.2f, 0.26f, 3));
        for (int k = 0; k < 2; k++) {
            lids[k] = bone();
            float side = k == 0 ? 1 : -1;
            for (int i = -3; i <= 3; i++) {
                float x = i * 0.62f;
                float depth = 0.3f * (9 - i * i) / 9f;
                lids[k].add(Lunar.box("light_gray_concrete", x, side * (0.8f - i * i * 0.07f), -depth, 0.66f, 1.7f - i * i * 0.1f, 0.3f));
                lids[k].add(Lunar.box("gray_concrete", x, side * (0.0f + 0.05f * i * i), -depth - 0.1f, 0.66f, 0.16f, 0.3f));
            }
        }
        lashes = bone();
        for (int i = -4; i <= 4; i++) {
            lashes.add(Lunar.box("black_concrete", i * 0.45f, -0.45f - (4 - Math.abs(i)) * 0.03f, 0, 0.1f, 0.6f, 0.1f).rotZ(i * 0.14));
        }
        for (int i = 0; i < star.length; i++) {
            star[i] = bone();
            Lunar.star(star[i], "sea_lantern", 0, 0, 0, 1f);
            star[i].add(Lunar.box("ochre_froglight", 0, 0, 0, 0.6f, 0.6f, 0.6f).rotY(0.78));
            star[i].add(Lunar.box("light_blue_stained_glass", 0, 1.2f, 0, 0.3f, 1.8f, 0.3f));
            mark[i] = bone();
            Lunar.floorRing(mark[i], "yellow_concrete", 1.5f * stage.size(), 14);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return opens[wakes - 1] + gazing + 16;
    }

    /** When a star of a sleep lands: all of them well before the eye can open. */
    private int lands(int i) {
        int wake = i / STARS, k = i % STARS;
        int first = sleeps[wake] + 14;
        int last = opens[wake] - 10;
        return first + Math.max(0, last - first) * k / (STARS - 1);
    }

    private int locks(int i) {
        return Math.max(0, lands(i) - 24);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < spot.length; i++) {
            if (!aimed[i] || t < lands(i) || t > lands(i) + 3) continue;
            hits.add(new Hit.Circle(spot[i][0], spot[i][1], 1.5f * stage.size(), 0, 3));
        }
        for (int w = 0; w < wakes; w++) {
            // A moment to come to rest after the lids part
            if (!twitch[w] && t >= opens[w] + 6 && t < opens[w] + gazing) hits.add(new Hit.Motion(0, 0, 40));
        }
        return hits;
    }

    @Override
    protected int lead() {
        return 20;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < spot.length; i++) {
            if (t != locks(i) || aimed[i]) continue;
            spot[i][0] = stage.target.pos.x + scatter[i][0];
            spot[i][1] = stage.target.pos.z + scatter[i][1];
            aimed[i] = true;
            replan();
            f.sound("block.note_block.chime", spot[i][0], 6, spot[i][1], 2f, 1.6f);
        }
        int now = wakes - 1;
        for (int w = 0; w < wakes; w++) {
            if (t < opens[w] + (twitch[w] ? 4 : gazing) + 4) {
                now = w;
                break;
            }
        }
        float stir = smooth((t - opens[now] + 14) / 14f);
        float open;
        if (twitch[now]) {
            open = 0.25f * stir * (1 - smooth((t - opens[now]) / 5f));
        } else {
            open = t < opens[now] ? 0.18f * stir : smooth((t - opens[now]) / 6f) * (1 - smooth((t - opens[now] - gazing + 2) / 5f));
        }
        float rise = smooth(t / 24f);
        float yaw = Lunar.heading(stage.target.pos.x, stage.target.pos.z - 14);
        float x = 0, y = 4 + 5 * rise, z = 14;
        Quaternionf look = new Quaternionf().rotateY(yaw + Lunar.PI);
        f.bone(ball).at(x, y, z).rotY(yaw);
        f.bone(iris).at(x + sin(yaw) * 3.55f, y, z + cos(yaw) * 3.55f).rotY(yaw).rotX(Math.PI / 2)
                .scale(open > 0.1f ? 1 + 0.06f * sin(t * 0.7f) : 0.1f);
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? 1 : -1;
            Frame.State lid = f.bone(lids[k]).at(x + sin(yaw) * 3.9f, y + side * open * 1.7f, z + cos(yaw) * 3.9f);
            lid.rot.set(look);
            lid.scale(1, 1 - open * 0.55f, 1);
        }
        Frame.State lash = f.bone(lashes).at(x + sin(yaw) * 4.1f, y - 0.1f - open * 2.2f, z + cos(yaw) * 4.1f);
        lash.rot.set(look);
        for (int s = 0; s < star.length; s++) {
            f.bone(star[s]).hide();
            f.bone(mark[s]).hide();
        }
        for (int i = 0; i < spot.length; i++) {
            if (!aimed[i] || t > lands(i) + 3) continue;
            int slot = i % star.length;
            float fall = clamp01((t - locks(i)) / (float) Math.max(1, lands(i) - locks(i)));
            Lunar.on(f, star[slot]).at(spot[i][0], 13 * (1 - fall * fall) + 0.6f, spot[i][1]).rotY(t * 0.3);
            Lunar.on(f, mark[slot]).at(spot[i][0], 0, spot[i][1]).rotY(t * 0.1);
            if (t == lands(i)) {
                Lunar.impact(f, spot[i][0], spot[i][1], 1.6f);
                f.particle("FIREWORK", spot[i][0], 1, spot[i][1], 20, 0.4f);
            }
        }
        if (t == opens[now] - 16) {
            f.sound("entity.warden.heartbeat", 0, 6, 8, 3f, 0.7f);
            f.notice("The eye is stirring...", Lunar.FROST);
        }
        if (t == opens[now] - 7) f.sound("entity.warden.heartbeat", 0, 6, 8, 3f, 1f);
        if (t == opens[now] && !twitch[now]) {
            f.notice("It wakes. FREEZE!", Lunar.BLOOD);
            f.sound("entity.elder_guardian.curse", 0, 3, 3, 1f, 0.9f);
        }
        if (!twitch[now] && t >= opens[now] && t < opens[now] + gazing && t % 4 == 0) {
            for (int i = 1; i <= 8; i++) {
                float u = i / 9f;
                f.dust(Lunar.SILVER, lerp(x, stage.target.pos.x, u), lerp(y, 0.5f, u), lerp(z, stage.target.pos.z, u), 1, 0.3f, 1.4f);
            }
        }
    }

    @Override
    protected int warningColour() {
        return 0xFFD84A;
    }
}
