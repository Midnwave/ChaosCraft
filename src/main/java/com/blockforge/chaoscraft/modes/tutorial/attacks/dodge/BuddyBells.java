package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * Two school bells at opposite ends of the yard must be punched at nearly the same time, before the
 * lanterns run out: one of you each. Miss it and the paint buckets tip.
 */
class BuddyBells extends Lesson {
    private static final float APART = 6f;
    private static final float Z = 2f;

    private final Bone[] frames = new Bone[2];
    private final Bone[] bells = new Bone[2];
    private final Bone[] lanterns = new Bone[5];
    private Bone beam, flood;
    private final Bone[] buckets = new Bone[2];
    private int rounds, countdown, window, rest;
    private final int[][] rung = new int[8][2];
    private final boolean[] done = new boolean[8];
    private int now;
    private boolean sounded0, sounded1, cheered;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        countdown = beat(stage.option("countdown-ticks"), 70);
        window = beat(stage.option("window-ticks"), 20);
        // On your own there is time to run from one to the other
        if (stage.actors.size() < 2) window = Math.max(window, 90);
        rest = beat(30, 20);
        for (int[] round : rung) {
            round[0] = -1000;
            round[1] = -1000;
        }
        for (int i = 0; i < 2; i++) {
            float x = (i == 0 ? -1 : 1) * APART;
            Bone frame = bone();
            for (int k = -1; k <= 1; k += 2) {
                frame.add(Props.beam("stripped_dark_oak_log", x + k * 1.3f, 0, Z, x + k * 0.5f, 3.4f, Z, 0.3f));
            }
            frame.add(Props.box("stripped_dark_oak_log[axis=x]", x, 3.45f, Z, 1.8f, 0.3f, 0.4f));
            frame.add(Props.box(i == 0 ? "red_wool" : "blue_wool", x, 0.06f, Z, 2.8f, 0.08f, 2.8f));
            frames[i] = frame;
            Bone bell = bone();
            // Hangs from its bone's origin
            bell.add(Props.box("gold_block", 0, -0.45f, 0, 0.7f, 0.5f, 0.7f));
            bell.add(Props.box("gold_block", 0, -0.95f, 0, 1.0f, 0.55f, 1.0f));
            bell.add(Props.box("gold_block", 0, -1.35f, 0, 1.3f, 0.28f, 1.3f));
            bell.add(Props.box("iron_block", 0, -1.6f, 0, 0.26f, 0.3f, 0.26f));
            bell.add(Props.box("iron_chain[axis=y]", 0, -2.0f, 0, 0.3f, 0.6f, 0.3f));
            bell.add(Props.box(i == 0 ? "red_wool" : "blue_wool", 0, -2.35f, 0, 0.35f, 0.35f, 0.35f));
            bells[i] = bell;
        }
        for (int i = 0; i < 5; i++) {
            float x = (i - 2) * 0.9f;
            lanterns[i] = bone().add(Props.box("lantern", x, 3.6f, Z + 3, 0.7f, 0.9f, 0.7f));
        }
        beam = bone();
        beam.add(Props.box("stripped_oak_log[axis=x]", 0, 4.3f, Z + 3, 5.4f, 0.2f, 0.2f));
        for (int k = -1; k <= 1; k += 2) {
            beam.add(Props.box("stripped_oak_log", k * 2.7f, 2.15f, Z + 3, 0.25f, 4.3f, 0.25f));
        }
        // Each bucket turns about its own middle
        for (int i = 0; i < 2; i++) {
            buckets[i] = bone();
            buckets[i].add(Props.box("cauldron", 0, 0, 0, 0.9f, 0.9f, 0.9f));
            buckets[i].add(Props.box(i == 0 ? "lime_concrete" : "magenta_concrete", 0, 0.4f, 0, 0.7f, 0.15f, 0.7f));
        }
        flood = bone();
        for (int ix = -5; ix < 5; ix++) {
            for (int iz = -3; iz < 4; iz++) {
                String paint = (ix + iz & 1) == 0 ? "lime_concrete" : "magenta_concrete";
                flood.add(Props.box(paint, (ix + 0.5f) * 1.6f, 0.09f, 1 + (iz + 0.5f) * 1.55f, 1.5f, 0.14f, 1.45f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 1, 8, 5.5f);
    }

    private int start(int round) {
        return Math.max(4, stage.warn() - 30) + round * (countdown + rest);
    }

    private int deadline(int round) {
        return start(round) + countdown;
    }

    private int round(int t) {
        int i = 0;
        while (i < rounds - 1 && t >= start(i + 1)) i++;
        return i;
    }

    @Override
    public int duration() {
        return deadline(rounds - 1) + rest + 10;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < rounds; i++) {
            if (!done[i] && t >= deadline(i) && t < deadline(i) + 3) return List.of(new Hit.Circle(0, 1, 14, 0, 4));
        }
        return List.of();
    }

    @Override
    public void onStrike(String id, Actor by) {
        int r = round(now);
        if (done[r] || now >= deadline(r)) return;
        int bell = id.equals("bell0") ? 0 : id.equals("bell1") ? 1 : -1;
        if (bell < 0 || now - rung[r][bell] < 10) return;
        rung[r][bell] = now;
        if (bell == 0) sounded0 = true;
        else sounded1 = true;
        if (Math.abs(rung[r][0] - rung[r][1]) <= window) {
            done[r] = true;
            cheered = true;
            replan();
        }
    }

    @Override
    protected void show(int t, Frame f) {
        now = t;
        int r = round(t);
        float rise = smooth(t / 20f);
        for (int i = 0; i < 2; i++) {
            float x = (i == 0 ? -1 : 1) * APART;
            f.bone(frames[i]).at(0, -5 * (1 - rise), 0);
            boolean ringing = t - rung[r][i] < window || done[r] && t < deadline(r) + 10;
            float swing = ringing ? sin((t - rung[r][i]) * 0.7) * 0.35f : sin(t * 0.08 + i) * 0.03f;
            f.bone(bells[i]).at(x, 3.3f - 5 * (1 - rise), Z).rotZ(swing);
            if (t >= start(r) && t < deadline(r) && !done[r]) f.target("bell" + i, x, 1.4f, Z, 0.9f);
            if (ringing && t % 6 == 0) f.particle("NOTE", x, 3.8f, Z, 2, 0.5f);
        }
        float left = clamp01((deadline(r) - t) / (float) countdown);
        for (int i = 0; i < 5; i++) {
            if (t >= start(r) && !done[r] && left * 5 > i) f.bone(lanterns[i]).at(0, 0, 0);
            else hide(f, lanterns[i]);
        }
        boolean tipped = !done[r] && t >= deadline(r) && t < deadline(r) + 14;
        f.bone(beam).at(0, -6 * (1 - rise), 0);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1;
            float tip = tipped ? smooth((t - deadline(r)) / 4f) * 2.4f : 0;
            f.bone(buckets[i]).at(side * 1.8f, 4.85f - 6 * (1 - rise), Z + 3).rotX(-tip);
        }
        if (tipped) f.bone(flood).at(0, 0, 0);
        else hide(f, flood);
        if (sounded0) {
            sounded0 = false;
            f.sound("block.bell.use", -APART, 2, Z, 3f, 1f);
        }
        if (sounded1) {
            sounded1 = false;
            f.sound("block.bell.use", APART, 2, Z, 3f, 1.3f);
        }
        if (cheered) {
            cheered = false;
            f.sound("entity.player.levelup", 0, 2, Z, 2f, 1.4f);
            f.notice("Together!", 0x60FF60);
            f.particle("TOTEM_OF_UNDYING", -APART, 2, Z, 25, 0.6f);
            f.particle("TOTEM_OF_UNDYING", APART, 2, Z, 25, 0.6f);
        }
        if (t == start(r)) f.notice("Ring both bells together!", 0xFFD040);
        if (!done[r] && t >= start(r) && t < deadline(r)) {
            if ((deadline(r) - t) % 14 == 0) f.sound("block.note_block.hat", 0, 3, Z + 3, 3f, 2f - left);
            if (t >= deadline(r) - 40 && t % 4 == 0) f.warn(new Hit.Circle(0, 1, 7, 0, 4), MARK);
        }
        if (tipped && t == deadline(r)) {
            f.sound("item.bucket.empty", 0, 4, Z + 3, 3f, 0.6f);
            f.sound("entity.generic.splash", 0, 1, 1, 3f, 0.8f);
            for (int k = 0; k < 40; k++) {
                float px = -8 + stage.random.nextFloat() * 16;
                float pz = -4 + stage.random.nextFloat() * 10;
                f.dust(k % 2 == 0 ? 0x80FF20 : 0xFF40D0, px, 0.8f, pz, 6, 0.6f, 2f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = round(t);
        if (t < start(r) || done[r]) return new Coach(null, null, false, false, false, "Get ready: a bell each");
        int bell;
        if (stage.actors.size() < 2) {
            boolean first = rung[r][0] < start(r);
            boolean second = rung[r][1] < start(r);
            bell = first && (!second || me.pos.x <= 0) ? 0 : 1;
        } else {
            // Whichever share of the bells means the shorter run for the slower of the two
            Actor a = stage.actors.get(0);
            Actor b = stage.actors.get(1);
            float straight = Math.max(a.distanceXZ(-APART, Z), b.distanceXZ(APART, Z));
            float crossed = Math.max(a.distanceXZ(APART, Z), b.distanceXZ(-APART, Z));
            int firsts = straight <= crossed ? 0 : 1;
            bell = me.id.equals(a.id) ? firsts : 1 - firsts;
        }
        float x = (bell == 0 ? -1 : 1) * APART;
        if (me.distanceXZ(x, Z) > 2.8f) return Coach.run(x, Z, "Run to your bell");
        boolean ready = true;
        for (Actor other : stage.actors) {
            if (other.id.equals(me.id)) continue;
            if (Math.min(other.distanceXZ(-APART, Z), other.distanceXZ(APART, Z)) > 3f) ready = false;
        }
        Coach wait = new Coach(null, null, false, false, false, ready ? "Ring it now!" : "Wait for your partner")
                .lookingAt(x, Z);
        return ready ? wait.striking("bell" + bell) : wait;
    }
}
