package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A frozen warden stands with its back to you. While it looks away the frost creeps up anyone who
 * stands still; when it turns round, anyone who moves (or slides) is seen.
 */
public class StillAsIce extends ZoneScript {
    private static final int TURN = 22, BACK = 10;

    private int[] starts, away, watch;
    private int total;
    private Bone body, head, eyes, frostRing;

    @Override
    protected void build() {
        int looks = Math.round(stage.option("looks"));
        starts = new int[looks];
        away = new int[looks];
        watch = new int[looks];
        int at = stage.warn();
        for (int i = 0; i < looks; i++) {
            starts[i] = at;
            away[i] = Math.max(28, Math.round((34 + stage.random.nextInt(26)) / stage.speed()));
            watch[i] = 20 + stage.random.nextInt(16);
            at += away[i] + TURN + watch[i] + BACK;
        }
        total = at + 10;

        // Built facing +z
        body = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(body, "packed_ice", side * 0.75f, 1.2f, 0, 0.9f, 2.4f, 0.9f);
            box(body, "blue_ice", side * 0.75f, 0.2f, 0.2f, 1.1f, 0.4f, 1.3f);
            box(body, "blue_ice", side * 1.95f, 3.9f, 0, 1.2f, 0.9f, 1.3f);
            box(body, "packed_ice", side * 2.1f, 2.5f, 0.1f, 0.7f, 2.2f, 0.7f).rotZ(side * 0.08);
            box(body, "ice", side * 2.2f, 1.2f, 0.2f, 0.85f, 0.7f, 0.85f);
            spike(body, side * 2.2f, 4.3f, -0.2f, 1.5f, 0.55f);
            spike(body, side * 1.6f, 4.3f, -0.3f, 1.0f, 0.4f);
        }
        box(body, "packed_ice", 0, 3.4f, 0, 2.7f, 2.0f, 1.4f);
        box(body, "ice", 0, 2.5f, 0, 1.7f, 0.6f, 1.0f);
        box(body, "sea_lantern", 0, 3.5f, 0.72f, 0.55f, 0.55f, 0.06f).rotZ(Math.PI / 4);
        // Icicles down the back, so you can tell which way it is turned
        for (int i = -2; i <= 2; i++) icicle(body, i * 0.45f, 4.3f - Math.abs(i) * 0.1f, -0.85f, 1.5f, 0.28f);

        head = bone();
        box(head, "packed_ice", 0, 5.1f, 0, 1.4f, 1.3f, 1.2f);
        box(head, "snow_block", 0, 5.85f, 0, 1.5f, 0.25f, 1.3f);
        for (int side = -1; side <= 1; side += 2) {
            beam(head, "blue_ice", side * 0.6f, 5.7f, 0, side * 1.4f, 6.8f, 0, 0.28f);
            beam(head, "ice", side * 1.0f, 6.3f, 0, side * 1.0f, 7.0f, 0.2f, 0.18f);
        }
        for (int i = -2; i <= 2; i++) icicle(head, i * 0.25f, 4.6f, 0.55f, 0.6f + (i % 2 == 0 ? 0.3f : 0), 0.18f);
        eyes = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(eyes, "sea_lantern", side * 0.32f, 5.2f, 0.63f, 0.3f, 0.18f, 0.05f).glow(0x66FFFF);
        }
        frostRing = bone();
        ring(frostRing, "light_blue_stained_glass", 8.5f, 48, 0.3f, 0.1f, 0.05f);
    }

    @Override
    public int duration() {
        return total;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8);
    }

    private int lookAt(int t) {
        int i = 0;
        while (i + 1 < starts.length && t >= starts[i + 1]) i++;
        return i;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        int i = lookAt(t);
        int into = t - starts[i];
        if (into >= 8 && into < away[i]) hits.add(new Hit.Idle(0, 0, 12));
        else if (into >= away[i] + TURN && into < away[i] + TURN + watch[i]) hits.add(new Hit.Motion(0, 0, 12));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        int i = lookAt(t);
        int into = t - starts[i];
        float turn = 0;
        boolean watching = false;
        if (into >= away[i] && into < away[i] + TURN) {
            turn = smooth((into - away[i]) / (float) (TURN - 6));
        } else if (into >= away[i] + TURN && into < away[i] + TURN + watch[i]) {
            turn = 1;
            watching = true;
        } else if (into >= away[i] + TURN + watch[i]) {
            turn = 1 - smooth((into - away[i] - TURN - watch[i]) / (float) BACK);
        }
        float yaw = (float) Math.PI * turn;
        f.bone(body).at(0, -6 * (1 - rise), 9.5f).rotY(yaw);
        f.bone(head).at(0, -6 * (1 - rise), 9.5f).rotY(yaw);
        Frame.State glow = f.bone(eyes).at(0, -6 * (1 - rise), 9.5f).rotY(yaw);
        if (turn < 0.6f) glow.hide();
        f.bone(frostRing).at(0, 0, 0).scale(rise);

        if (t == 0) f.sound("block.conduit.ambient", 0, 3, 9, 3f, 0.5f);
        if (into == 8 && t >= starts[0]) f.notice("It looks away: keep moving", 0x9FE8FF);
        if (into == away[i]) {
            f.sound("block.deepslate.break", 0, 4, 9, 3f, 0.5f);
            f.sound("entity.iron_golem.damage", 0, 4, 9, 2f, 0.5f);
            f.notice("It is turning...", 0xFFD060);
        }
        if (into == away[i] + TURN - 6) f.notice("FREEZE", 0xFF5050);
        if (into == away[i] + TURN) f.sound("block.bell.resonate", 0, 4, 9, 3f, 1.4f);
        if (watching && into % 4 == 0) {
            f.dust(0x66FFFF, 0, 3, 6, 10, 2.5f, 1.2f);
            f.sound("entity.warden.heartbeat", 0, 2, 0, 2f, 1f);
        }
        if (into >= 8 && into < away[i] && t % 3 == 0) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            frost(f, sin(a) * 3, 0.2f, cos(a) * 3, 6, 2);
        }
        if (into == away[i] + TURN + 2) chill(f, 2, 0, 0, 9);
    }
}
