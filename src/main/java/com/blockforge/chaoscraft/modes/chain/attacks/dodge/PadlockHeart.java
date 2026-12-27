package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The great locked heart. It hangs out of reach and hurls clots whose pools burn on every heartbeat
 * and creep after you, clacks a floor dial where only the notches are safe, then lowers three keys:
 * punch them in the order of its gems and it drops, splits open and can be hit. Times match the
 * cc_padlock_heart model's animations.
 */
public class PadlockHeart extends ChainBossScript {
    private static final Vector3f MIDDLE = new Vector3f(0, 0, 3);
    private static final float INNER = 1.2f, YARD = 9.3f;
    private static final float HOVER = 6.5f, DOWN = 0.6f;
    private static final float[][] BANDS = {{1.2f, 4.7f}, {5.3f, 9.3f}};
    private static final float NOTCH = 0.45f;
    /** How far off you each notch starts, and how far it turns a clack. The big outer one is slower. */
    private static final float[] FIRST = {0.75f, 0.6f}, TURN = {0.8f, 0.5f};
    private static final float KEY_RING = 6.2f, KEY_Y = 1.3f;
    private static final float POOL = 1.5f, CREEP = 1.5f;
    private static final String[] NAMES = {"red", "gold", "blue"};
    private static final String[] BLOCKS = {"redstone_block", "gold_block", "lapis_block"};
    private static final int[] COLOURS = {0xFF3B3B, 0xFFD23B, 0x4A86FF};

    /** A splash that stays on the floor until the beats are over. */
    private static final class Pool {
        final Vector3f spot = new Vector3f();
        final Vector3f before = new Vector3f();
        int lands, moved;
    }

    /** Where one stage of picking the lock stands. */
    private static final class Lock {
        final int[] order = {0, 1, 2};
        final boolean[] turned = new boolean[3];
        final int[] turnedAt = new int[3];
        final Vector3f[] keys = new Vector3f[3];
        final List<Integer> pulses = new ArrayList<>();
        int progress, opened = -1, wrong = -100;
    }

    private final List<Pool> pools = new ArrayList<>();
    private final Map<Act, List<Vector3f>> beats = new HashMap<>();
    private final Map<Act, float[]> notches = new HashMap<>();
    private final Map<Act, Lock> locks = new HashMap<>();
    private float[] dial;
    private float[] dialWay;
    private int now;

    private final Bone[] puddles = new Bone[5], clots = new Bone[5];
    private final Bone[] dialBands = new Bone[2];
    private final Bone[] keys = new Bone[3], gems = new Bone[3], pads = new Bone[3];
    private final Bone[] pulseRings = new Bone[3];

    @Override
    public String model() {
        return "cc_padlock_heart";
    }

    // ---- the running order ----

    @Override
    protected void plan() {
        pos.set(MIDDLE);
        height = HOVER;
        int rounds = Math.round(stage.option("rounds"));
        int throwsEach = Math.round(stage.option("clots"));
        add("spawn", 0, 0, 2.4f);
        for (int round = 0; round < rounds; round++) {
            for (int i = 0; i < throwsEach; i++) add("throw", 0, 1.6f, 2.0f);
            for (int i = 0; i < 4; i++) add("beat", 0, 0.45f, 1.2f);
            for (int i = 0; i < 3; i++) add("dial", 0, 1.2f, 1.6f);
            // Picking the lock takes as long whatever speed the heart moves at
            add("lock", 0, 0, stage.option("lock-seconds") * speed);
            add("close", 0, 0, 1.6f);
        }
        add("death", 0, 0, 2.0f);
        buildBlocks();
        rail(Fence.ring(MIDDLE.x, MIDDLE.z, INNER, YARD));
    }

    private void buildBlocks() {
        for (int i = 0; i < puddles.length; i++) {
            puddles[i] = bone();
            puddles[i].addAll(Shapes.disc("red_nether_bricks", POOL * size, 0.07f, 0.04f, 3));
            puddles[i].addAll(Shapes.disc("nether_wart_block", POOL * size * 0.6f, 0.09f, 0.07f, 2));
            puddles[i].parts.forEach(Part::ghost);
            clots[i] = bone().addAll(Shapes.orb("nether_wart_block", 0.55f * size));
            clots[i].parts.forEach(Part::ghost);
        }
        for (int b = 0; b < BANDS.length; b++) {
            dialBands[b] = bone();
            float mid = (BANDS[b][0] + BANDS[b][1]) / 2, deep = BANDS[b][1] - BANDS[b][0] - 0.25f;
            int tiles = b == 0 ? 18 : 28;
            float sweep = (float) (Math.PI * 2) - 2 * NOTCH;
            for (int i = 0; i < tiles; i++) {
                float a = NOTCH + sweep * (i + 0.5f) / tiles;
                dialBands[b].add(Part.box("red_stained_glass", sin(a) * mid, 0.05f, cos(a) * mid,
                        sweep / tiles * mid * 0.92f, 0.06f, deep).rotY(a).ghost());
            }
            // The notch itself
            dialBands[b].add(Part.box("gold_block", 0, 0.04f, mid, NOTCH * mid * 0.7f, 0.05f, deep)
                    .glow(0xFFD23B).ghost());
        }
        for (int c = 0; c < 3; c++) {
            keys[c] = bone();
            String block = BLOCKS[c];
            keys[c].add(Part.box(block, 0, 0, 0, 0.18f, 1.0f, 0.18f).glow(COLOURS[c]).ghost());
            keys[c].add(Part.box(block, 0.2f, -0.4f, 0, 0.3f, 0.14f, 0.14f).ghost());
            keys[c].add(Part.box(block, 0.16f, -0.15f, 0, 0.22f, 0.14f, 0.14f).ghost());
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * i / 8;
                keys[c].add(Part.box(block, cos(a) * 0.3f, 0.75f + sin(a) * 0.3f, 0, 0.16f, 0.25f, 0.18f)
                        .rotZ(a).ghost());
            }
            gems[c] = bone();
            gems[c].add(Part.box(block, 0, 0, 0, 0.5f, 0.5f, 0.5f).glow(COLOURS[c]).rotZ(Math.PI / 4).ghost());
            gems[c].add(Part.box("iron_block", 0, -0.48f, 0, 0.6f, 0.12f, 0.6f).ghost());
            pads[c] = bone().addAll(Shapes.ring(block, 0.9f, 12, 0.14f, 0.07f, 0.05f));
            pads[c].parts.forEach(Part::ghost);
        }
        for (int i = 0; i < pulseRings.length; i++) {
            pulseRings[i] = bone().addAll(Shapes.ring("redstone_block", 1f, 32, 0.07f, 0.4f, 0.22f));
            pulseRings[i].parts.forEach(Part::ghost);
        }
    }

    // ---- what it commits to ----

    @Override
    protected void commit(Act act) {
        Vector3f target = stage.target.pos;
        act.yaw = heading(pos, target);
        act.aim.set(target.x, 0, target.z);
        switch (act.kind) {
            case "throw" -> {
                Pool pool = new Pool();
                pool.spot.set(act.aim);
                pool.before.set(act.aim);
                pool.lands = act.go + Math.round(1.6f * 20 / speed);
                pools.add(pool);
                while (pools.size() > puddles.length) pools.removeFirst();
            }
            case "beat" -> {
                // Every pool crawls toward you before the next beat
                List<Vector3f> spots = new ArrayList<>();
                for (Pool pool : pools) {
                    pool.before.set(pool.spot);
                    Vector3f way = new Vector3f(target.x - pool.spot.x, 0, target.z - pool.spot.z);
                    float far = way.length();
                    if (far > 0.1f) pool.spot.add(way.mul(Math.min(CREEP, far) / far));
                    pool.moved = act.start;
                    spots.add(new Vector3f(pool.spot));
                }
                beats.put(act, spots);
            }
            case "dial" -> notches.put(act, turnDial(act));
            case "lock" -> {
                Lock lock = new Lock();
                shuffle(lock.order);
                double base = stage.random.nextDouble() * Math.PI * 2;
                for (int c = 0; c < 3; c++) {
                    lock.keys[c] = ahead(MIDDLE, (float) (base + c * Math.PI * 2 / 3), KEY_RING);
                }
                for (int at = act.go + ticks(1.0f); at < act.end - 30; at += 46) lock.pulses.add(at);
                locks.put(act, lock);
            }
            default -> {
            }
        }
    }

    /** Where the two notches sit for this clack: near you to begin with, then turning on. */
    private float[] turnDial(Act act) {
        int index = acts.indexOf(act);
        if (dial == null || !acts.get(index - 1).kind.equals("dial")) {
            float base = heading(MIDDLE, act.aim);
            dial = new float[2];
            dialWay = new float[2];
            for (int b = 0; b < 2; b++) {
                dialWay[b] = stage.random.nextBoolean() ? 1 : -1;
                dial[b] = base + dialWay[b] * (FIRST[b] + stage.random.nextFloat() * 0.3f);
            }
        } else {
            for (int b = 0; b < 2; b++) dial[b] += dialWay[b] * TURN[b];
        }
        return dial.clone();
    }

    private void shuffle(int[] order) {
        List<Integer> list = new ArrayList<>(List.of(0, 1, 2));
        Collections.shuffle(list, stage.random);
        for (int i = 0; i < 3; i++) order[i] = list.get(i);
    }

    @Override
    public void onStrike(String id, Actor by) {
        Lock lock = locks.get(act(now));
        if (lock == null || lock.opened >= 0 || !id.startsWith("key")) return;
        int c = id.charAt(3) - '0';
        if (lock.turned[c]) return;
        if (c == lock.order[lock.progress]) {
            lock.turned[c] = true;
            lock.turnedAt[c] = now + 1;
            if (++lock.progress == 3) lock.opened = now + 1;
        } else {
            // Wrong key: everything springs back, the order changes and it lashes out
            lock.progress = 0;
            java.util.Arrays.fill(lock.turned, false);
            shuffle(lock.order);
            lock.wrong = now + 1;
            lock.pulses.add(now + Math.max(24, stage.warn()));
        }
        replan();
    }

    // ---- what hurts ----

    private float pulseRadius(int born, int t) {
        return t < born ? -1 : INNER + (t - born) * 0.32f * speed;
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        if (!act.set || t < act.go) return;
        switch (act.kind) {
            case "throw" -> {
                if (during(act, t, 1.6f, 1.75f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 1.6f * size, 0, 2f));
            }
            case "beat" -> {
                if (!during(act, t, 0.45f, 0.6f)) return;
                for (Vector3f spot : beats.getOrDefault(act, List.of())) {
                    hits.add(new Hit.Circle(spot.x, spot.z, POOL * size, 0, 0.45f));
                }
            }
            case "dial" -> {
                if (!during(act, t, 1.2f, 1.35f)) return;
                float[] at = notches.get(act);
                float full = (float) (Math.PI * 2);
                for (int b = 0; b < 2; b++) {
                    hits.add(new Hit.Sector(MIDDLE.x, MIDDLE.z, BANDS[b][0], BANDS[b][1], at[b] + NOTCH,
                            at[b] - NOTCH + full, 0, 2.4f));
                }
            }
            case "lock" -> {
                Lock lock = locks.get(act);
                if (lock == null || lock.opened >= 0 && t >= lock.opened) return;
                for (int i = 0; i < lock.pulses.size(); i++) {
                    float r = pulseRadius(lock.pulses.get(i), t);
                    if (r < 0 || r > YARD + 0.3f) continue;
                    hits.add(new Hit.Ring(MIDDLE.x + i * 0.001f, MIDDLE.z, r, 0.5f, 0, 0.5f));
                }
            }
            default -> {
            }
        }
    }

    // ---- what it does and how it looks ----

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.ring(MIDDLE.x, MIDDLE.z, INNER, YARD);
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        now = t;
        if (!act.kind.equals("death")) face(stage.target.pos, 4);
        Lock lock = locks.get(act.kind.equals("close") ? acts.get(acts.indexOf(act) - 1) : act);
        switch (act.kind) {
            case "spawn" -> {
                play("spawn", act.go);
                if (moment(act, t, 0.55f)) f.sound("entity.warden.emerge", pos.x, height, pos.z, 1.5f, 1.4f);
                if (moment(act, t, 1.95f)) f.sound("block.iron_door.close", pos.x, height + 2, pos.z, 3f, 0.5f);
            }
            case "throw" -> {
                if (t < act.go) idle(t);
                else play("throw", act.go);
                if (moment(act, t, 0.95f)) f.sound("entity.slime.death", pos.x, height + 4, pos.z, 2.5f, 0.6f);
                if (moment(act, t, 1.6f)) {
                    f.sound("block.honey_block.break", act.aim.x, 0, act.aim.z, 2.5f, 0.6f);
                    f.particle("DAMAGE_INDICATOR", act.aim.x, 0.4f, act.aim.z, 20, 0.8f);
                }
            }
            case "beat" -> {
                if (t < act.go) idle(t);
                else play("beat", act.go);
                if (moment(act, t, 0.45f)) {
                    f.sound("entity.warden.heartbeat", pos.x, height + 2, pos.z, 3f, 0.8f);
                    for (Vector3f spot : beats.getOrDefault(act, List.of())) {
                        f.particle("CRIMSON_SPORE", spot.x, 0.4f, spot.z, 14, 0.9f);
                        f.particle("LAVA", spot.x, 0.2f, spot.z, 3, 0.5f);
                    }
                }
            }
            case "dial" -> {
                if (t < act.go) idle(t);
                else play("click", act.go);
                for (float tick : new float[]{0.4f, 0.8f}) {
                    if (moment(act, t, tick)) f.sound("block.stone_button.click_on", pos.x, 2, pos.z, 3f, 0.6f);
                }
                if (moment(act, t, 1.2f)) clack(act, f);
            }
            case "lock" -> picking(act, lock, t, f);
            case "close" -> {
                if (lock != null && lock.opened >= 0) {
                    play("close", act.go);
                    height = lerp(DOWN, HOVER, smooth((t - act.go) / (float) Math.max(1, ticks(1.6f))));
                    if (moment(act, t, 1.35f)) f.sound("block.iron_door.close", pos.x, 4, pos.z, 3f, 0.5f);
                } else {
                    play("shock", act.go);
                    height = HOVER;
                }
            }
            case "death" -> {
                height = lerp(height, DOWN + 1f, 0.12f);
                play("death", act.go);
                if (t == act.go) f.sound("entity.warden.heartbeat", pos.x, 4, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.0f)) {
                    f.sound("entity.generic.explode", pos.x, 3, pos.z, 2f, 0.7f);
                    f.particle("DAMAGE_INDICATOR", pos.x, height + 2, pos.z, 80, 2f);
                }
            }
            default -> {
            }
        }
        pose(act, lock, t, f);
    }

    private void idle(int t) {
        if (!playing("idle")) play("idle", t);
    }

    private void clack(Act act, Frame f) {
        f.sound("block.iron_trapdoor.close", pos.x, 1, pos.z, 3f, 0.5f);
        f.sound("item.mace.smash_ground_heavy", pos.x, 1, pos.z, 1.5f, 1.3f);
        float[] at = notches.get(act);
        for (int i = 0; i < 24; i++) {
            float a = (float) (Math.PI * 2 * i / 24);
            for (int b = 0; b < 2; b++) {
                if (Math.abs(wrap(a - at[b])) < NOTCH + 0.1f) continue;
                float r = (BANDS[b][0] + BANDS[b][1]) / 2;
                f.particle("FLAME", MIDDLE.x + sin(a) * r, 0.5f, MIDDLE.z + cos(a) * r, 3, 0.4f);
            }
        }
    }

    private void picking(Act act, Lock lock, int t, Frame f) {
        if (lock == null) return;
        if (lock.opened >= 0 && t >= lock.opened) {
            int since = t - lock.opened, down = Math.max(1, ticks(1.2f));
            if (since < down) play("open", lock.opened);
            else play("opened", lock.opened + down);
            height = lerp(HOVER, DOWN, smooth(since / (float) down));
            if (since == 0) {
                f.sound("block.vault.open_shutter", pos.x, 3, pos.z, 3f, 0.6f);
                f.notice("It's open: hit the heart!", 0xFF8060);
            }
            if (since % 12 == 6) f.sound("entity.warden.heartbeat", pos.x, 2, pos.z, 3f, 1.3f);
            return;
        }
        height = HOVER;
        if (lock.wrong >= 0 && t - lock.wrong < ticks(1.4f)) {
            play("shock", lock.wrong);
            if (t == lock.wrong) f.sound("block.dispenser.fail", pos.x, 2, pos.z, 3f, 0.5f);
        } else {
            idle(t);
        }
        if (t == act.go) f.notice("Punch its keys in the order of the gems", 0xFFD23B);
        for (int c = 0; c < 3; c++) {
            if (lock.turned[c]) {
                if (t == lock.turnedAt[c]) {
                    f.sound("block.vault.insert_item", lock.keys[c].x, 1, lock.keys[c].z, 3f, 1f);
                    f.sound("block.amethyst_block.chime", lock.keys[c].x, 1, lock.keys[c].z, 3f, 0.8f + 0.3f * c);
                    f.particle("WAX_ON", lock.keys[c].x, KEY_Y, lock.keys[c].z, 20, 0.6f);
                }
            } else if (t >= act.go) {
                f.target("key" + c, lock.keys[c].x, KEY_Y, lock.keys[c].z, 0.8f);
            }
        }
        for (int pulse : lock.pulses) {
            if (t == pulse) f.sound("entity.warden.heartbeat", pos.x, 2, pos.z, 3f, 1.0f);
        }
    }

    private void pose(Act act, Lock lock, int t, Frame f) {
        poseClots(act, t, f);
        boolean dialling = act.kind.equals("dial") && act.set;
        for (int b = 0; b < 2; b++) {
            Frame.State band = f.bone(dialBands[b]);
            if (!dialling) {
                band.hide();
                continue;
            }
            float to = notches.get(act)[b];
            Act before = acts.get(acts.indexOf(act) - 1);
            float from = before.kind.equals("dial") ? notches.get(before)[b] : to - 1.2f;
            float turn = from + wrap(to - from) * smooth((t - act.start) / 14f);
            float flash = during(act, t, 1.2f, 1.5f) ? 0.5f : 0;
            band.at(MIDDLE.x, flash, MIDDLE.z).rotY(turn);
        }

        boolean picking = act.kind.equals("lock") && lock != null && t >= act.commit
                && (lock.opened < 0 || t < lock.opened + 12);
        for (int c = 0; c < 3; c++) {
            Frame.State key = f.bone(keys[c]);
            Frame.State gem = f.bone(gems[c]);
            Frame.State pad = f.bone(pads[c]);
            if (!picking) {
                key.hide();
                gem.hide();
                pad.hide();
                continue;
            }
            Vector3f spot = lock.keys[c];
            pad.at(spot.x, 0, spot.z);
            if (lock.turned[c]) {
                // A turned key flies up into the heart
                float k = smooth((t - lock.turnedAt[c]) / 14f);
                if (k >= 1) key.hide();
                else key.at(lerp(spot.x, pos.x, k), lerp(KEY_Y, height + 2, k), lerp(spot.z, pos.z, k)).rotY(t * 0.6);
            } else {
                key.at(spot.x, KEY_Y + 0.14f * sin(t * 0.14 + c), spot.z).rotY(t * 0.08 + c);
            }
            int slot = 0;
            while (lock.order[slot] != c) slot++;
            Vector3f show = local(pos, yaw, (slot - 1) * -1.1f, 2.3f * size);
            boolean next = slot == lock.progress;
            float big = lock.turned[c] ? 0.45f : next ? 1.15f + 0.12f * sin(t * 0.5) : 0.75f;
            gem.at(show.x, HOVER - 1.4f + (next ? 0.2f : 0), show.z).rotY(yaw).scale(big);
        }

        Lock pulsing = act.kind.equals("lock") && lock != null && lock.opened < 0 ? lock : null;
        for (int i = 0; i < pulseRings.length; i++) f.bone(pulseRings[i]).hide();
        if (pulsing != null) {
            int used = 0;
            for (int born : pulsing.pulses) {
                float r = pulseRadius(born, t);
                if (r < 0 || r > YARD + 0.3f || used >= pulseRings.length) continue;
                Frame.State ring = f.bone(pulseRings[used++]);
                ring.visible = true;
                ring.at(MIDDLE.x, 0, MIDDLE.z).scale(r, 1, r);
            }
        }
    }

    private void poseClots(Act act, int t, Frame f) {
        boolean alive = act.kind.equals("throw") || act.kind.equals("beat");
        int flying = act.kind.equals("throw") && act.set ? pools.size() - 1 : -1;
        for (int i = 0; i < puddles.length; i++) {
            Frame.State puddle = f.bone(puddles[i]);
            Frame.State clot = f.bone(clots[i]);
            Pool pool = i < pools.size() ? pools.get(i) : null;
            if (pool == null || !alive || t < pool.lands) {
                puddle.hide();
            } else {
                float k = smooth((t - pool.moved) / 14f);
                float x = lerp(pool.before.x, pool.spot.x, k), z = lerp(pool.before.z, pool.spot.z, k);
                if (pool.moved == 0) {
                    x = pool.spot.x;
                    z = pool.spot.z;
                }
                // It swells just before the beat lands
                float swell = act.kind.equals("beat") && t >= act.go && seconds(act, t) < 0.6f
                        ? 1 + 0.12f * sin(seconds(act, t) * 5) : 1;
                puddle.at(x, 0.001f * i, z).scale(swell, swell, swell);
            }
            int leaves = act.go + Math.round(0.95f * 20 / speed);
            if (i != flying || pool == null || t < leaves || t >= pool.lands) {
                clot.hide();
                continue;
            }
            float k = (t - leaves) / (float) Math.max(1, pool.lands - leaves);
            float from = height + 4.4f;
            clot.at(lerp(pos.x, pool.spot.x, k), lerp(from, 0.3f, k) + 2.5f * sin(Math.PI * k),
                    lerp(pos.z, pool.spot.z, k)).rotX(t * 0.5).rotY(t * 0.3);
        }
        // Once the beats are over the pools dry up
        if (act.kind.equals("dial")) pools.clear();
    }

    // ---- the dodge ----

    /** While the lock is up: walk to the next key in order, punch it, and hop the pulses on the way. */
    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        Lock lock = locks.get(act);
        if (!act.kind.equals("lock") || lock == null || t < act.go) return super.coach(t, me);
        if (lock.opened >= 0) return new Coach(null, null, false, false, false, "It's open: hit the heart!");
        int c = lock.order[lock.progress];
        Vector3f way = around(me.pos, lock.keys[c]);
        Coach coach = Coach.go(way.x, way.z, "Punch the " + NAMES[c] + " key").striking("key" + c);
        float dx = way.x - me.pos.x, dz = way.z - me.pos.z;
        float far = (float) Math.hypot(dx, dz);
        Actor probe = new Actor(me.id);
        for (int k = 1; k <= 2 && me.air <= 0.001f; k++) {
            float walked = Math.min(far, Sim.WALK * k) / Math.max(far, 0.001f);
            probe.pos.set(me.pos.x + dx * walked, 0, me.pos.z + dz * walked);
            for (Hit hit : at(t + k)) {
                if (HitMath.touches(hit, null, probe, List.of())) return coach.andJump();
            }
        }
        return coach;
    }

    /** Where to head so the walk goes round the middle, where the pulses start, rather than through it. */
    private static Vector3f around(Vector3f from, Vector3f to) {
        float dx = to.x - from.x, dz = to.z - from.z;
        float length = dx * dx + dz * dz;
        float along = length < 1e-4f ? 0
                : clamp01(((MIDDLE.x - from.x) * dx + (MIDDLE.z - from.z) * dz) / length);
        float nearX = from.x + dx * along - MIDDLE.x, nearZ = from.z + dz * along - MIDDLE.z;
        float clear = INNER + 0.3f;
        if (nearX * nearX + nearZ * nearZ >= clear * clear) return to;
        float mine = (float) Math.atan2(from.x - MIDDLE.x, from.z - MIDDLE.z);
        float turn = wrap((float) Math.atan2(to.x - MIDDLE.x, to.z - MIDDLE.z) - mine);
        float next = mine + Math.copySign(Math.min(Math.abs(turn), 0.8f), turn);
        return new Vector3f(MIDDLE.x + sin(next) * (INNER + 1), 0, MIDDLE.z + cos(next) * (INNER + 1));
    }
}
