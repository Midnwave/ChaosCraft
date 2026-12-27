package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A tall silver mirror appears wherever you are looking. It throws shards of itself along the floor and
 * then shows its other side: look away while the glass is awake, and keep clear of the shards.
 */
final class SilverMirror extends ZoneScript {
    private static final int HOP = 14, TELL = 26, REST = 14;
    private static final int SHARDS = 3, PIECES = 6;

    private static final class Visit {
        int at, open;
        float x, z, aim;
        boolean set;
    }

    private final List<Visit> visits = new ArrayList<>();
    private Bone frame, glass, face;
    private final Bone[] shards = new Bone[SHARDS * PIECES];
    private int openTicks;
    private float spread;

    @Override
    protected void build() {
        int count = Math.round(stage.option("flashes"));
        openTicks = Math.round(stage.option("open-ticks"));
        int tell = Math.max(22, Math.round(TELL / stage.speed()));
        int length = HOP + tell + openTicks + Math.max(8, Math.round(REST / stage.speed()));
        spread = 0.5f;
        for (int i = 0; i < count; i++) {
            Visit visit = new Visit();
            visit.at = Math.max(4, stage.warn() - HOP) + i * length;
            visit.open = visit.at + HOP + tell;
            visits.add(visit);
        }
        float s = stage.size();
        frame = bone();
        for (int i = 0; i < 14; i++) {
            float a = TAU * i / 14;
            float x = sin(a) * 2f * s, y = 3.2f * s + cos(a) * 2.9f * s;
            frame.add(box(i % 2 == 0 ? "quartz_block" : "iron_block", x, y, 0, 1f, 0.55f, 0.45f)
                    .rotZ(-Math.atan2(sin(a) * 2.9f, cos(a) * 2f)));
            if (i % 2 == 0) frame.add(box("end_rod", x * 1.22f, 3.2f * s + (y - 3.2f * s) * 1.18f, 0, 0.5f, 0.7f, 0.5f)
                    .rotZ(-a));
        }
        star(frame, "sea_lantern", 0, 6.6f * s, 0, 1.1f);
        frame.add(box("quartz_pillar", 0, 0.25f, 0, 2.4f * s, 0.5f, 0.9f));
        glass = bone();
        glass.add(box("light_gray_stained_glass", 0, 3.2f * s, 0, 3.2f * s, 3.9f * s, 0.1f));
        glass.add(box("light_gray_stained_glass", 0, 3.2f * s, 0, 2.3f * s, 5.2f * s, 0.11f));
        glass.add(box("white_stained_glass", -0.7f * s, 3.9f * s, -0.09f, 0.25f, 2.6f * s, 0.03f).rotZ(0.55));
        glass.add(box("white_stained_glass", -0.2f * s, 4.2f * s, -0.09f, 0.12f, 1.8f * s, 0.03f).rotZ(0.55));
        // What looks out of the other side
        face = bone();
        for (int side = -1; side <= 1; side += 2) {
            face.add(box("white_concrete", side * 0.75f * s, 4f * s, -0.14f, 1f * s, 0.55f * s, 0.06f).rotZ(side * 0.2));
            face.add(box("black_concrete", side * 0.75f * s, 4f * s, -0.19f, 0.3f * s, 0.55f * s, 0.05f));
            face.add(box("red_concrete", side * 0.75f * s, 4f * s, -0.22f, 0.14f, 0.22f, 0.03f));
        }
        for (int i = 0; i < 7; i++) {
            face.add(box("black_concrete", (i - 3) * 0.36f * s, 2.2f * s + (i % 2) * 0.22f, -0.15f, 0.38f, 0.2f, 0.05f));
        }
        for (int i = 0; i < shards.length; i++) {
            shards[i] = bone();
            spike(shards[i], "light_gray_stained_glass", "sea_lantern", 0, 0, 0, 2.1f, 0.6f);
            spike(shards[i], "iron_block", "white_stained_glass", 0.3f, 0, 0.45f, 1.3f, 0.35f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    @Override
    public int duration() {
        return visits.getLast().open + openTicks + 24;
    }

    private void appear(Visit visit) {
        float fx = stage.target.facing.x, fz = stage.target.facing.z;
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float far = 8;
        // As far along your gaze as the yard allows
        while (far > 3 && Math.hypot(px + fx * far, pz + fz * far) > 11) far -= 0.5f;
        visit.x = px + fx * far;
        visit.z = pz + fz * far;
        visit.aim = heading(px - visit.x, pz - visit.z);
        visit.set = true;
    }

    private Hit.Lane shard(Visit visit, int k) {
        float a = visit.aim + (k - (SHARDS - 1) / 2f) * spread;
        return new Hit.Lane(visit.x + sin(a), visit.z + cos(a), visit.x + sin(a) * 17, visit.z + cos(a) * 17, 0.9f, 0, 2.4f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Visit visit : visits) {
            if (!visit.set) continue;
            int strike = visit.open - 4;
            if (t >= strike && t < strike + 4) {
                for (int k = 0; k < SHARDS; k++) hits.add(shard(visit, k));
            }
            if (t >= visit.open && t < visit.open + openTicks) hits.add(new Hit.Stare(visit.x, visit.z, 0, 0, 14));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        Visit now = null;
        for (Visit visit : visits) {
            if (t == visit.at) {
                appear(visit);
                replan();
                f.sound("entity.illusioner.mirror_move", visit.x, 3, visit.z, 5f, 0.7f);
                f.particle("REVERSE_PORTAL", visit.x, 3, visit.z, 50, 1.2f);
            }
            if (visit.set && t >= visit.at) now = visit;
        }
        if (now == null || t >= now.open + openTicks + 10) {
            f.bone(frame).hide();
            f.bone(glass).hide();
            f.bone(face).hide();
            for (Bone shard : shards) f.bone(shard).hide();
            return;
        }
        float grow = smooth((t - now.at) / 10f) * (1 - smooth((t - now.open - openTicks) / 10f));
        float turn = now.aim + PI;
        f.bone(frame).at(now.x, -7 * (1 - grow), now.z).rotY(turn);
        f.bone(glass).at(now.x, -7 * (1 - grow), now.z).rotY(turn).scale(1, 1, 1);
        boolean awake = t >= now.open && t < now.open + openTicks;
        boolean stirring = t >= now.open - 12 && !awake && t < now.open;
        if (awake || stirring && t % 4 < 2) f.bone(face).at(now.x, -7 * (1 - grow), now.z).rotY(turn);
        else f.bone(face).hide();
        int strike = now.open - 4;
        for (int k = 0; k < SHARDS; k++) {
            Hit.Lane lane = shard(now, k);
            float up = smooth((t - strike + 2) / 3f) * (1 - smooth((t - strike - 6) / 6f));
            for (int p = 0; p < PIECES; p++) {
                Bone bone = shards[k * PIECES + p];
                float u = p / (float) (PIECES - 1);
                float x = lerp(lane.x1(), lane.x2(), u), z = lerp(lane.z1(), lane.z2(), u);
                if (up <= 0.02f || Math.hypot(x, z) > 11) f.bone(bone).hide();
                else f.bone(bone).at(x, 0, z).rotY(heading(lane.x2() - lane.x1(), lane.z2() - lane.z1())).scale(1, up, 1);
            }
            if (t == strike) f.particle("SNOWFLAKE", lerp(lane.x1(), lane.x2(), 0.4f), 0.5f, lerp(lane.z1(), lane.z2(), 0.4f), 20, 1f);
        }
        if (t == strike) f.sound("block.glass.break", now.x, 1, now.z, 5f, 0.6f);
        if (t == now.open - 12) {
            f.notice("LOOK AWAY", BLOOD);
            f.sound("entity.elder_guardian.curse", now.x, 3, now.z, 2f, 1.6f);
        }
        if (t == now.open) f.sound("block.bell.resonate", now.x, 3, now.z, 5f, 0.5f);
        if (awake && t % 3 == 0) {
            dustRing(f, BLOOD, now.x, 3, now.z, 2.6f, 18);
            f.particle("SOUL_FIRE_FLAME", now.x, 4, now.z, 4, 0.9f);
        }
        if (!awake && t % 6 == 0) f.particle("END_ROD", now.x, 3, now.z, 4, 1.4f);
    }

    @Override
    protected int warningColour() {
        return SILVER;
    }
}
