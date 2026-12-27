package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The deep sea diver that fishes for players. It casts three hooks you thread between, drapes its line
 * and sweeps it round (jump it far out, sneak under the rod close in, never stand on the slope),
 * flares its lure so you must look away while hooks fall, and trawls a net you have to ride in a hole
 * of. Times and reach match the cc_iron_angler model's animations.
 */
public class IronAngler extends ChainBossScript {
    private static final float YARD = 10.4f, CLOSE = 1.2f;
    private static final float CAST_FAR = 9f, CAST_NEAR = 2.5f;
    private static final float SIDE = (float) Math.toRadians(40);
    private static final float SWEEP = (float) Math.toRadians(140);
    /** The three parts of the draped line: {from, to, lowest, highest}. */
    private static final float[][] LINE = {{1.4f, 5.0f, 1.7f, 2.3f}, {5.6f, 6.8f, 0.3f, 2.4f},
            {7.5f, 10.2f, 0f, 0.55f}};
    private static final int NET = 3;
    private static final float HAUL = 3.2f;

    /** A hook that falls while the lure shines. */
    private static final class Drop {
        int impact;
        Vector3f spot;
    }

    private final Map<Act, Drop[]> rain = new HashMap<>();
    private final Map<UUID, int[]> holes = new HashMap<>();
    private Act holesFor;

    private Bone arcs, lineBar, lanes;
    private final Bone[] sideHooks = new Bone[2];
    private final Bone[][] sideChains = new Bone[2][7];
    private final Bone[] drops = new Bone[8], marks = new Bone[8];
    private final Bone[] warp = new Bone[2 * NET + 1], weft = new Bone[2 * NET + 1];
    private float gap;

    @Override
    public String model() {
        return "cc_iron_angler";
    }

    // ---- the running order ----

    @Override
    protected void plan() {
        pos.set(0, 0, 6);
        gap = stage.option("net-gap") * size;
        int count = Math.round(stage.option("attacks"));
        List<String> kinds = new ArrayList<>(List.of("cast"));
        List<String> rest = new ArrayList<>(List.of("sweep", "lure", "net"));
        Collections.shuffle(rest, stage.random);
        kinds.addAll(rest);
        String[] all = {"cast", "sweep", "lure", "net"};
        while (kinds.size() < count) {
            String next = all[stage.random.nextInt(all.length)];
            if (!next.equals(kinds.getLast())) kinds.add(next);
        }

        add("spawn", 0, 0, 2.4f);
        for (String kind : kinds.subList(0, count)) {
            switch (kind) {
                case "cast" -> add("cast", 0, 1.5f, 3.2f);
                case "sweep" -> add(stage.random.nextBoolean() ? "sweep_right" : "sweep_left", 0, 1.5f, 3.6f);
                case "lure" -> add("lure", 0, 1.2f, 3.6f);
                default -> add("net", 0, 1.7f, 4.2f);
            }
        }
        add("death", 0, 0, 2.0f);

        buildArcs();
        buildHooks();
        buildNet();
        rail(Fence.ring(0, 0, CLOSE * size, YARD * size));
    }

    private void buildArcs() {
        String[] blocks = {"purple_concrete", "red_concrete", "orange_concrete"};
        arcs = bone();
        lineBar = bone();
        for (int band = 0; band < LINE.length; band++) {
            for (int edge = 0; edge < 2; edge++) {
                float radius = (LINE[band][edge] + (edge == 0 ? 0.1f : -0.1f)) * size;
                int pieces = 24;
                float length = radius * 2 * SWEEP / pieces * 1.05f;
                for (int i = 0; i < pieces; i++) {
                    float a = -SWEEP + 2 * SWEEP * (i + 0.5f) / pieces;
                    arcs.add(Part.box(blocks[band], sin(a) * radius, 0.05f, cos(a) * radius, length, 0.06f, 0.14f)
                            .rotY(a).ghost());
                }
            }
        }
        // The bright bars run exactly where the rod, the slope and the line are
        float[] heights = {2.0f, 1.3f, 0.3f};
        float[] thick = {0.16f, 1.9f, 0.24f};
        for (int band = 0; band < LINE.length; band++) {
            float from = LINE[band][0] * size, to = LINE[band][1] * size;
            String block = band == 1 ? "red_stained_glass" : blocks[band];
            Part bar = Part.box(block, 0, heights[band], (from + to) / 2, 0.14f, thick[band], to - from).ghost();
            if (band != 1) bar.glow(band == 0 ? 0xAA44FF : 0xF06D05);
            lineBar.add(bar);
        }
    }

    private Bone hook() {
        Bone bone = bone();
        bone.add(Part.box("iron_block", 0, 0.55f, 0, 0.2f, 0.9f, 0.2f).glow(0x8CFFD6).ghost());
        bone.add(Part.box("iron_block", 0.2f, 0.12f, 0, 0.6f, 0.2f, 0.2f).ghost());
        bone.add(Part.box("iron_block", 0.45f, 0.4f, 0, 0.18f, 0.55f, 0.18f).ghost());
        bone.add(Part.box("bone_block", 0.45f, 0.78f, 0, 0.1f, 0.26f, 0.1f).ghost());
        bone.add(Part.box("gold_block", 0, 1.05f, 0, 0.3f, 0.16f, 0.3f).ghost());
        return bone;
    }

    private void buildHooks() {
        lanes = bone();
        for (float off : new float[]{-SIDE, 0, SIDE}) {
            for (float d = CAST_NEAR; d <= CAST_FAR; d += 1.3f) {
                lanes.add(Part.box("cyan_concrete", sin(off) * d * size, 0.04f, cos(off) * d * size, 0.14f, 0.04f, 0.6f)
                        .rotY(off).ghost());
            }
        }
        for (int i = 0; i < 2; i++) {
            sideHooks[i] = hook();
            for (int k = 0; k < sideChains[i].length; k++) {
                sideChains[i][k] = bone();
                sideChains[i][k].add(Part.box("iron_chain[axis=z]", 0, 0, 0, 0.45f, 0.45f, 1f).ghost());
            }
        }
        for (int i = 0; i < drops.length; i++) {
            drops[i] = hook();
            drops[i].add(Part.box("iron_chain[axis=y]", 0, 2.2f, 0, 0.45f, 2.1f, 0.45f).ghost());
            marks[i] = bone().addAll(Shapes.ring("red_concrete", 1.2f * size, 12, 0.14f, 0.06f, 0.05f));
            marks[i].parts.forEach(Part::ghost);
        }
    }

    /** Every strand of the net is the same: two ropes with barbs, lying along its own +z. */
    private void buildNet() {
        float length = 2 * NET * gap;
        for (int i = 0; i < warp.length * 2; i++) {
            Bone strand = bone();
            strand.add(Part.box("brown_concrete", 0, 0.35f, 0, 0.1f, 0.1f, length).ghost());
            strand.add(Part.box("iron_block", 0, 1.15f, 0, 0.09f, 0.09f, length).glow(0x8CFFD6).ghost());
            for (int k = 0; k <= 4 * NET; k++) {
                strand.add(Part.box("iron_bars", 0, 0.75f, -length / 2 + k * gap / 2, 0.14f, 0.9f, 0.14f).ghost());
            }
            if (i < warp.length) warp[i] = strand;
            else weft[i - warp.length] = strand;
        }
    }

    // ---- where everything is ----

    @Override
    protected void commit(Act act) {
        Vector3f target = stage.target.pos;
        float toward = pos.distanceSquared(target.x, 0, target.z) < 0.04f ? yaw : heading(pos, target);
        act.yaw = toward;
        act.aim.set(target.x, 0, target.z);
        if (act.kind.equals("net")) {
            // The net is centred on you, but far enough out that there is room to ride it in
            float distance = Math.max(6f, Math.min(8.6f, (float) Math.hypot(target.x - pos.x, target.z - pos.z)));
            act.aim.set(ahead(pos, toward, distance));
        }
        if (act.kind.equals("lure")) {
            Drop[] falling = new Drop[Math.min(drops.length, Math.round(stage.option("hooks")))];
            for (int i = 0; i < falling.length; i++) {
                falling[i] = new Drop();
                falling[i].impact = act.go + Math.round((1.2f + 2.0f * i / Math.max(1, falling.length - 1)) * 20 / speed);
            }
            rain.put(act, falling);
        }
    }

    /** How far along its lane a cast hook is, or a negative number when it is not out. */
    private static float castAt(float u) {
        if (u < 1.5f - 1e-3f || u > 2.8f + 1e-3f) return -1;
        return u < 2.0f ? CAST_FAR : lerp(CAST_FAR, CAST_NEAR, (u - 2.0f) / 0.8f);
    }

    /** Degrees the model has turned in a sweep, as a heading offset. */
    private float sweepAt(Act act, float u) {
        float sign = act.kind.equals("sweep_right") ? 1 : -1;
        return act.yaw - sign * lerp(SWEEP, -SWEEP, clamp01((u - 1.5f) / 1.4f));
    }

    private float haul(float u) {
        return HAUL * clamp01((u - 2.2f) / 1.6f);
    }

    /** A point of the net: {@code across} to the side of its middle, {@code out} further from the angler. */
    private Vector3f net(Act act, float across, float out) {
        return new Vector3f(act.aim.x - cos(act.yaw) * across + sin(act.yaw) * out, 0,
                act.aim.z + sin(act.yaw) * across + cos(act.yaw) * out);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        if (!act.set || t < act.go) return;
        float u = seconds(act, t);
        switch (act.kind) {
            case "cast" -> {
                float at = castAt(u);
                if (at < 0) return;
                float radius = (u < 1.65f ? 1.6f : 0.95f) * size;
                for (float off : new float[]{0, -SIDE, SIDE}) {
                    Vector3f spot = ahead(pos, act.yaw + off, at * size);
                    hits.add(new Hit.Circle(spot.x, spot.z, radius, 0, 1.8f));
                }
            }
            case "sweep_right", "sweep_left" -> {
                if (u < 1.5f - 1e-3f || u > 2.9f + 1e-3f) return;
                float now = sweepAt(act, u), before = sweepAt(act, u - speed / 20f);
                for (float[] band : LINE) {
                    hits.add(new Hit.Sector(pos.x, pos.z, band[0] * size, band[1] * size, before, now, band[2], band[3]));
                }
            }
            case "lure" -> {
                if (u >= 1.6f - 1e-3f && u <= 1.8f || u >= 2.7f - 1e-3f && u <= 2.9f) {
                    hits.add(new Hit.Stare(pos.x, pos.z, pos.x, pos.z, 13));
                }
                for (Drop drop : rain.getOrDefault(act, new Drop[0])) {
                    if (drop.spot != null && t >= drop.impact && t < drop.impact + 3) {
                        hits.add(new Hit.Circle(drop.spot.x, drop.spot.z, 1.2f * size, 0, 2.2f));
                    }
                }
            }
            case "net" -> {
                if (u < 1.7f - 1e-3f || u > 3.8f) return;
                float pulled = haul(u) * size, half = NET * gap;
                for (int i = -NET; i <= NET; i++) {
                    Vector3f a = net(act, i * gap, -half - pulled), b = net(act, i * gap, half - pulled);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.35f, 0, 1.6f));
                    Vector3f c = net(act, -half, i * gap - pulled), d = net(act, half, i * gap - pulled);
                    hits.add(new Hit.Lane(c.x, c.z, d.x, d.z, 0.35f, 0, 1.6f));
                }
            }
            default -> {
            }
        }
    }

    // ---- what it does and how it looks ----

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.ring(pos.x, pos.z, CLOSE * size, YARD * size);
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                if (moment(act, t, 0.3f)) {
                    f.sound("entity.generic.splash", pos.x, 0, pos.z, 2f, 0.5f);
                    f.particle("SPLASH", pos.x, 0.3f, pos.z, 60, 1.2f);
                }
                if (moment(act, t, 1.45f)) f.sound("entity.elder_guardian.curse", pos.x, 4, pos.z, 1.2f, 1.4f);
            }
            case "death" -> {
                play("death", act.go);
                if (t == act.go) f.sound("entity.drowned.death", pos.x, 3, pos.z, 2.5f, 0.6f);
                if (moment(act, t, 1.55f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 1.2f, 0.8f);
                    f.particle("BUBBLE_POP", pos.x, 1.5f, pos.z, 50, 1.2f);
                }
            }
            default -> {
                if (t < act.go) {
                    turn(act, t);
                    if (!playing("idle")) play("idle", t);
                    if (t == act.commit) warning(act, f);
                } else {
                    if (t == act.commit) warning(act, f);
                    yaw = act.yaw;
                    play(act.kind, act.go);
                    move(act, t, f);
                }
            }
        }
        pose(act, t, f);
    }

    private void warning(Act act, Frame f) {
        switch (act.kind) {
            case "cast" -> f.sound("entity.fishing_bobber.retrieve", pos.x, 3, pos.z, 2.5f, 0.5f);
            case "sweep_right", "sweep_left" -> f.sound("block.chain.place", pos.x, 3, pos.z, 2.5f, 0.5f);
            case "lure" -> {
                f.sound("block.beacon.power_select", pos.x, 5, pos.z, 2f, 1.6f);
                f.notice("The lure is charging: look away when it flares!", 0x8CFFD6);
            }
            case "net" -> f.sound("block.conduit.activate", pos.x, 3, pos.z, 2f, 0.6f);
            default -> {
            }
        }
    }

    private void move(Act act, int t, Frame f) {
        switch (act.kind) {
            case "cast" -> {
                if (moment(act, t, 1.15f)) f.sound("entity.fishing_bobber.throw", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.5f)) {
                    for (float off : new float[]{0, -SIDE, SIDE}) {
                        Vector3f spot = ahead(pos, act.yaw + off, CAST_FAR * size);
                        f.particle("SPLASH", spot.x, 0.2f, spot.z, 25, 0.6f);
                        f.sound("block.anvil.land", spot.x, 0, spot.z, 0.7f, 1.4f);
                    }
                }
                if (moment(act, t, 2.0f)) f.sound("item.trident.return", pos.x, 2, pos.z, 2.5f, 0.6f);
            }
            case "sweep_right", "sweep_left" -> {
                if (moment(act, t, 1.5f)) f.sound("entity.player.attack.sweep", pos.x, 1.5f, pos.z, 3f, 0.5f);
                if (moment(act, t, 2.1f)) f.sound("item.trident.throw", pos.x, 1.5f, pos.z, 2.5f, 0.5f);
            }
            case "lure" -> {
                for (float flash : new float[]{1.6f, 2.7f}) {
                    if (moment(act, t, flash)) {
                        f.sound("block.beacon.activate", pos.x, 6, pos.z, 2.5f, 1.8f);
                        f.particle("END_ROD", pos.x, 6.8f * size, pos.z, 60, 1.4f);
                        f.notice("Don't look!", 0x8CFFD6);
                    }
                }
            }
            case "net" -> {
                if (moment(act, t, 1.35f)) f.sound("item.trident.throw", pos.x, 4, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.7f)) {
                    f.sound("block.chain.break", act.aim.x, 0, act.aim.z, 3f, 0.5f);
                    f.particle("SPLASH", act.aim.x, 0.2f, act.aim.z, 80, 2.5f);
                }
                if (moment(act, t, 2.2f)) f.sound("entity.fishing_bobber.retrieve", pos.x, 2, pos.z, 3f, 0.4f);
            }
            default -> {
            }
        }
    }

    private void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean sweep = act.set && act.kind.startsWith("sweep") && u <= 2.9f;
        Frame.State arc = f.bone(arcs);
        if (sweep) arc.at(pos.x, 0, pos.z).rotY(act.yaw);
        else arc.hide();
        Frame.State bar = f.bone(lineBar);
        if (sweep && u >= 1.1f) bar.at(pos.x, 0, pos.z).rotY(sweepAt(act, u));
        else bar.hide();

        boolean cast = act.set && act.kind.equals("cast") && u <= 2.8f;
        Frame.State lane = f.bone(lanes);
        if (cast) lane.at(pos.x, 0, pos.z).rotY(act.yaw);
        else lane.hide();
        for (int i = 0; i < 2; i++) sideHook(act, i, cast ? u : -99, f);

        falling(act, t, f);
        trawl(act, u, f);
    }

    /** The two hooks either side of the one the model throws, with their lines. */
    private void sideHook(Act act, int i, float u, Frame f) {
        Frame.State hook = f.bone(sideHooks[i]);
        if (u < 1.15f) {
            hook.hide();
            for (Bone link : sideChains[i]) f.bone(link).hide();
            return;
        }
        float way = act.yaw + (i == 0 ? -SIDE : SIDE);
        Vector3f rod = local(pos, act.yaw, 1.1f * size, 3.5f * size);
        rod.y = 3f * size;
        Vector3f end;
        if (u < 1.5f) {
            float k = (u - 1.15f) / 0.35f;
            end = new Vector3f(rod).lerp(ahead(pos, way, CAST_FAR * size), k);
            end.y = lerp(rod.y, 0, k) + 2.2f * sin(Math.PI * k);
        } else {
            end = ahead(pos, way, castAt(u) * size);
        }
        hook.at(end.x, end.y, end.z).rotY(way + Math.PI / 2);
        Vector3f eye = new Vector3f(end.x, end.y + 1.1f, end.z);
        Vector3f span = new Vector3f(eye).sub(rod);
        float length = span.length();
        float flat = (float) Math.hypot(span.x, span.z);
        float pitch = (float) Math.atan2(-span.y, flat);
        float turned = (float) Math.atan2(span.x, span.z);
        for (int k = 0; k < sideChains[i].length; k++) {
            float along = (k + 0.5f) / sideChains[i].length;
            f.bone(sideChains[i][k]).at(rod.x + span.x * along, rod.y + span.y * along, rod.z + span.z * along)
                    .rotY(turned).rotX(pitch).scale(1, 1, length / sideChains[i].length);
        }
    }

    private void falling(Act act, int t, Frame f) {
        Drop[] falling = act.set && act.kind.equals("lure") ? rain.get(act) : null;
        int lead = Math.max(24, stage.warn());
        for (int i = 0; i < drops.length; i++) {
            Frame.State hook = f.bone(drops[i]);
            Frame.State mark = f.bone(marks[i]);
            Drop drop = falling == null || i >= falling.length ? null : falling[i];
            if (drop == null) {
                hook.hide();
                mark.hide();
                continue;
            }
            if (drop.spot == null && t >= drop.impact - lead) {
                // Picked a warning ahead, on where you are then
                float ox = (stage.random.nextFloat() - 0.5f) * 0.8f, oz = (stage.random.nextFloat() - 0.5f) * 0.8f;
                drop.spot = new Vector3f(stage.target.pos.x + ox, 0, stage.target.pos.z + oz);
                replan();
            }
            if (drop.spot != null && t < drop.impact) mark.at(drop.spot.x, 0, drop.spot.z);
            else mark.hide();
            int left = drop.impact - t;
            if (drop.spot == null || left > 12 || left < -8) {
                hook.hide();
                continue;
            }
            float height = Math.max(0, left) * 0.75f;
            hook.at(drop.spot.x, height, drop.spot.z).rotY(i * 1.3);
            if (left == 12) f.sound("block.chain.step", drop.spot.x, 3, drop.spot.z, 2f, 1.4f);
            if (left == 0) {
                f.sound("block.anvil.land", drop.spot.x, 0, drop.spot.z, 0.8f, 1.2f);
                f.particle("CRIT", drop.spot.x, 0.3f, drop.spot.z, 20, 0.5f);
            }
        }
    }

    private void trawl(Act act, float u, Frame f) {
        boolean out = act.set && act.kind.equals("net") && u >= 1.35f && u <= 4.0f;
        float height = !out ? 0 : u < 1.7f ? (1.7f - u) / 0.35f * 4f : u > 3.8f ? (u - 3.8f) * 15f : 0;
        float pulled = out ? haul(u) * size : 0;
        for (int i = 0; i < warp.length; i++) {
            float at = (i - NET) * gap;
            Frame.State along = f.bone(warp[i]);
            Frame.State across = f.bone(weft[i]);
            if (!out) {
                along.hide();
                across.hide();
                continue;
            }
            Vector3f a = net(act, at, -pulled), b = net(act, 0, at - pulled);
            along.at(a.x, height, a.z).rotY(act.yaw);
            across.at(b.x, height, b.z).rotY(act.yaw + Math.PI / 2);
        }
    }

    // ---- the dodge ----

    /** The net is ridden, not fled: pick a hole and keep to its middle while it is hauled in. */
    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.kind.equals("net") || !act.set || seconds(act, t) > 3.82f) return super.coach(t, me);
        if (holesFor != act) {
            holesFor = act;
            holes.clear();
        }
        float u = seconds(act, t + 1);
        int[] hole = holes.computeIfAbsent(me.id, id -> {
            int[] best = {0, -1};
            float nearest = Float.MAX_VALUE;
            for (int j = -1; j <= 0; j++) {
                for (int k = -1; k <= 0; k++) {
                    Vector3f middle = net(act, (j + 0.5f) * gap, (k + 0.5f) * gap);
                    float away = me.distanceXZ(middle.x, middle.z);
                    if (away < nearest) {
                        nearest = away;
                        best = new int[]{j, k};
                    }
                }
            }
            return best;
        });
        Vector3f spot = net(act, (hole[0] + 0.5f) * gap, (hole[1] + 0.5f) * gap - haul(Math.max(0, u)) * size);
        return Coach.run(spot.x, spot.z, "Stand in a hole of the net and walk with it");
    }
}
