package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The server is lagging: every bar you see is where it was a moment ago, and the real one is already ahead
 * of it. Jump, duck or find the gap early. The more infected you are, the worse your ping.
 */
public class HighPing extends DodgeScript {
    private static final float HALF = 7;
    private static final float REACH = 8.5f;
    private static final float DOOR = 1.6f;

    private record Pass(int from, int kind, int side, float door) {}

    private final List<Pass> passes = new ArrayList<>();
    private final Map<Integer, List<Hit>> table = new HashMap<>();
    private Bone low, high, left, right;
    private float speed;
    private int travel, delay, asked;

    @Override
    protected void build() {
        int count = Math.round(stage.option("passes"));
        asked = Math.round(stage.option("delay-ticks"));
        speed = 0.25f * Math.max(0.75f, stage.speed());
        travel = Math.round(2 * REACH / speed);
        int pause = Math.round(stage.option("pause-ticks") / stage.speed());
        int at = stage.warn() - 4;
        int kind = stage.random.nextInt(3);
        for (int i = 0; i < count; i++) {
            float door = (stage.random.nextBoolean() ? 1 : -1) * (2.5f + stage.random.nextFloat() * 2);
            Pass pass = new Pass(at, kind, stage.random.nextInt(4), door);
            passes.add(pass);
            for (int k = 0; k <= travel; k++) {
                if (at + k < stage.warn()) continue;
                table.put(at + k, zones(pass, k));
            }
            at += travel + 8 + pause;
            kind = (kind + 1 + stage.random.nextInt(2)) % 3;
        }
        low = bone();
        low.add(Sys.box("magenta_concrete", 0, 0.28f, 0, HALF * 2, 0.4f, 0.4f));
        low.add(Sys.box("magenta_stained_glass", 0, 0.28f, 0, HALF * 2, 0.55f, 0.55f));
        high = bone();
        high.add(Sys.box("cyan_concrete", 0, 1.95f, 0, HALF * 2, 0.4f, 0.4f));
        high.add(Sys.box("cyan_stained_glass", 0, 2.1f, 0, HALF * 2, 0.9f, 0.3f));
        left = bone();
        right = bone();
        for (Bone half : new Bone[]{left, right}) {
            half.add(Sys.box("gray_concrete", 0, 1.2f, 0, 1, 2.3f, 0.36f));
            half.add(Sys.box("red_concrete", 0, 2.42f, 0, 1, 0.14f, 0.42f));
        }
        for (int s = -1; s <= 1; s += 2) {
            Bone post = bone();
            Sys.rack(post, s * (HALF + 1.2f), s * (HALF + 1.2f), "redstone_block");
        }
        Bone border = bone();
        Sys.border(border, Fence.box(0, 0, HALF, HALF));
        boundary(border);
    }

    /** Where a pass really is after k ticks, as a point along its way. */
    private float at(int k) {
        return -REACH + k * speed;
    }

    private List<Hit> zones(Pass pass, int k) {
        float way = at(k) * (pass.side % 2 == 0 ? 1 : -1);
        boolean alongZ = pass.side < 2;
        float y0 = pass.kind == 1 ? Sys.HEAD : 0, y1 = pass.kind == 0 ? Sys.LOW : Sys.ROOF;
        if (pass.kind != 2) return List.of(bar(alongZ, way, -HALF - 1, HALF + 1, y0, y1));
        return List.of(bar(alongZ, way, -HALF - 1, pass.door - DOOR, 0, Sys.FULL),
                bar(alongZ, way, pass.door + DOOR, HALF + 1, 0, Sys.FULL));
    }

    private static Hit bar(boolean alongZ, float way, float a, float b, float y0, float y1) {
        return alongZ ? new Hit.Lane(a, way, b, way, 0.4f, y0, y1) : new Hit.Lane(way, a, way, b, 0.4f, y0, y1);
    }

    @Override
    public int duration() {
        return passes.get(passes.size() - 1).from + travel + 36;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    @Override
    protected void frame(int t, Frame f) {
        for (Hit hit : table.getOrDefault(t, List.of())) f.hit(hit);
        if (t == 2) delay = Math.min(28, asked + 3 * stage.stacks(stage.target));
        if (t == 4) f.notice("PING " + delay * 50 + "ms: what you see is LATE", Sys.DATA);
        f.bone(low).hide();
        f.bone(high).hide();
        f.bone(left).hide();
        f.bone(right).hide();
        for (int i = 0; i < passes.size(); i++) {
            Pass pass = passes.get(i);
            int k = t - pass.from - delay;
            if (k >= 0 && k <= travel) draw(f, pass, at(k) * (pass.side % 2 == 0 ? 1 : -1));
            int real = t - pass.from;
            // The first pass shows the true one as a faint line, to learn the lag by
            if (i == 0 && real >= 0 && real <= travel && t % 2 == 0) {
                for (Hit hit : zones(pass, real)) {
                    if (hit instanceof Hit.Lane lane) {
                        for (float p = 0; p <= 1; p += 0.08f) {
                            f.dust(Sys.WHITE, lerp(lane.x1(), lane.x2(), p), 0.1f, lerp(lane.z1(), lane.z2(), p), 1, 0, 0.8f);
                        }
                    }
                }
            }
            if (real == -16) {
                f.sound("block.note_block.bit", 0, 2, 0, 3f, pass.kind == 0 ? 0.7f : pass.kind == 1 ? 1.8f : 1.2f);
                f.notice(pass.kind == 0 ? "incoming: LOW" : pass.kind == 1 ? "incoming: HIGH" : "incoming: GATE",
                        pass.kind == 0 ? Sys.VIRUS : pass.kind == 1 ? Sys.DATA : Sys.BAD);
            }
        }
    }

    private void draw(Frame f, Pass pass, float way) {
        boolean alongZ = pass.side < 2;
        double turn = alongZ ? 0 : -Math.PI / 2;
        if (pass.kind != 2) {
            Sys.pose(f, pass.kind == 0 ? low : high).at(alongZ ? 0 : way, 0, alongZ ? way : 0).rotY(turn);
            return;
        }
        float a = pass.door - DOOR - 0.2f + HALF, b = HALF - pass.door - DOOR - 0.2f;
        if (a > 0.1f) {
            float mid = -HALF + a / 2;
            Sys.pose(f, left).at(alongZ ? mid : way, 0, alongZ ? way : mid).rotY(turn).scale(a, 1, 1);
        }
        if (b > 0.1f) {
            float mid = HALF - b / 2;
            Sys.pose(f, right).at(alongZ ? mid : way, 0, alongZ ? way : mid).rotY(turn).scale(b, 1, 1);
        }
    }

    /** Reads where each bar really is, not where it is drawn, and waits near the middle between them. */
    @Override
    public Coach coach(int t, Actor me) {
        for (Pass pass : passes) {
            int k = t - pass.from;
            if (k > travel) continue;
            int sign = pass.side % 2 == 0 ? 1 : -1;
            boolean alongZ = pass.side < 2;
            float way = at(Math.max(0, k)) * sign;
            float ahead = sign * ((alongZ ? me.pos.z : me.pos.x) - way);
            if (ahead < -0.8f) continue;
            float cross = pass.kind == 2 ? pass.door : 0;
            // Once it is close, only step sideways: walking into it gains nothing
            float along = k >= 0 && ahead < 3.5f ? alongZ ? me.pos.z : me.pos.x : 0;
            Coach go = Coach.run(alongZ ? cross : along, alongZ ? along : cross,
                    pass.kind == 2 ? "To the gap" : "Wait for it");
            if (k < 0 || me.air > 0.001f) return go;
            if (pass.kind == 0 && ahead <= 0.6f + speed * 1.5f) return go.andJump();
            return pass.kind == 1 && ahead <= 0.7f + speed * 3 && ahead > -0.7f ? go.andSneak() : go;
        }
        return Coach.NONE;
    }
}
