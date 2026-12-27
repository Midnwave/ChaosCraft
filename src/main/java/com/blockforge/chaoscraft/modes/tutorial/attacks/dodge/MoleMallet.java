package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Nine molehills. The ones that rumble are about to burst, so keep off them, and punch the golden mole
 * before it digs away, or the whole lawn goes up.
 */
class MoleMallet extends Lesson {
    private static final float APART = 3.6f;

    private record Burst(int round, int hole, int rumble, int at) {}

    private final Bone[] hills = new Bone[9];
    private final Bone[] moles = new Bone[9];
    private Bone golden, lawn;
    private int rounds, length, rest, each;
    private int[] gold;
    private boolean[] caught;
    private final List<Burst> bursts = new ArrayList<>();
    private boolean bonked;
    private int bonkHole;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        length = beat(stage.option("round-ticks"), 90);
        rest = beat(26, 20);
        each = Math.round(stage.option("bursts"));
        gold = new int[rounds];
        caught = new boolean[rounds];
        float s = stage.size();
        for (int i = 0; i < 9; i++) {
            Bone hill = bone();
            for (Part part : Shapes.ring("coarse_dirt", 1.05f * s, 14, 0.5f * s, 0.28f, 0.12f)) hill.add(part.ghost());
            hill.add(Props.box("black_concrete", 0, 0.02f, 0, 1.4f * s, 0.04f, 1.4f * s));
            hills[i] = hill;
            moles[i] = mole("brown_wool", "brown_terracotta", s);
        }
        golden = mole("gold_block", "raw_gold_block", s);
        golden.add(Props.box("glowstone", 0, 2.25f * s, 0, 0.7f * s, 0.2f, 0.7f * s));
        for (int k = -1; k <= 1; k++) golden.add(Props.box("gold_block", k * 0.28f * s, 2.45f * s, 0, 0.16f, 0.3f, 0.16f));
        lawn = bone();
        for (int ix = -4; ix < 4; ix++) {
            for (int iz = -4; iz < 4; iz++) {
                float tall = 0.35f + Math.floorMod(ix * 3 + iz * 5, 4) * 0.22f;
                lawn.add(Props.box((ix + iz & 1) == 0 ? "coarse_dirt" : "grass_block", (ix + 0.5f) * 1.45f, tall / 2,
                        (iz + 0.5f) * 1.45f, 1.1f, tall, 1.1f));
            }
        }
        rail(fence(0));
    }

    /** A mole up to its middle out of the ground, facing -z. */
    private Bone mole(String fur, String face, float s) {
        Bone bone = bone();
        bone.add(Props.box(fur, 0, 0.6f * s, 0, 1.1f * s, 1.2f * s, 1.0f * s));
        bone.add(Props.box(fur, 0, 1.45f * s, 0, 0.9f * s, 0.7f * s, 0.85f * s));
        bone.add(Props.box(face, 0, 1.3f * s, -0.45f * s, 0.55f * s, 0.4f * s, 0.2f * s));
        bone.add(Props.box("pink_concrete", 0, 1.42f * s, -0.6f * s, 0.26f * s, 0.2f * s, 0.14f * s));
        for (int k = -1; k <= 1; k += 2) {
            bone.add(Props.box("black_concrete", k * 0.22f * s, 1.65f * s, -0.44f * s, 0.14f * s, 0.14f * s, 0.06f));
            bone.add(Props.box("white_concrete", k * 0.1f * s, 1.12f * s, -0.52f * s, 0.14f * s, 0.2f * s, 0.06f));
            bone.add(Props.box("pink_concrete", k * 0.65f * s, 0.55f * s, -0.4f * s, 0.34f * s, 0.2f * s, 0.45f * s));
        }
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 5.6f, 5.6f);
    }

    private static float x(int hole) {
        return (hole % 3 - 1) * APART;
    }

    private static float z(int hole) {
        return (hole / 3 - 1) * APART;
    }

    private int start(int r) {
        return Math.max(4, stage.warn() - 20) + r * (length + rest);
    }

    private int round(int t) {
        int r = 0;
        while (r < rounds - 1 && t >= start(r + 1)) r++;
        return r;
    }

    @Override
    public int duration() {
        return start(rounds - 1) + length + rest + 10;
    }

    /** Settles where the golden mole is and which hills will burst, at the start of a round. */
    private void plan(int r) {
        Actor p = stage.target;
        int under = 0;
        for (int i = 1; i < 9; i++) {
            if (p.distanceXZ(x(i), z(i)) < p.distanceXZ(x(under), z(under))) under = i;
        }
        // The golden mole turns up well away from the player
        List<Integer> far = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (p.distanceXZ(x(i), z(i)) > 4f) far.add(i);
        }
        gold[r] = far.get(stage.random.nextInt(far.size()));
        int warn = beat(30, 22);
        for (int wave = 0; wave < 2; wave++) {
            int rumble = start(r) + 8 + wave * (warn + beat(12, 8));
            List<Integer> picked = new ArrayList<>();
            if (wave == 0) picked.add(under);
            while (picked.size() < each) {
                int hole = stage.random.nextInt(9);
                if (hole != gold[r] && !picked.contains(hole)) picked.add(hole);
            }
            for (int hole : picked) bursts.add(new Burst(r, hole, rumble, Math.max(stage.warn(), rumble + warn)));
        }
        replan();
    }

    private Hit.Circle patch(int hole) {
        return new Hit.Circle(x(hole), z(hole), 1.25f * stage.size(), 0, 2.4f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Burst burst : bursts) {
            if (!caught[burst.round()] && t >= burst.at() && t < burst.at() + 3) hits.add(patch(burst.hole()));
        }
        for (int r = 0; r < rounds; r++) {
            if (!caught[r] && t >= start(r) + length && t < start(r) + length + 3) {
                hits.add(new Hit.Circle(0, 0, 10, 0, 4));
            }
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int r = 0; r < rounds; r++) {
            if (id.equals("mole" + r) && !caught[r]) {
                caught[r] = true;
                bonked = true;
                bonkHole = gold[r];
                replan();
            }
        }
    }

    @Override
    protected void show(int t, Frame f) {
        int r = round(t);
        if (t == start(r)) {
            plan(r);
            f.notice("Punch the golden mole!", 0xFFD040);
            f.sound("block.note_block.chime", x(gold[r]), 1, z(gold[r]), 3f, 1.6f);
        }
        float rise = smooth(t / 16f);
        for (int i = 0; i < 9; i++) {
            float shake = 0;
            float out = 0;
            for (Burst burst : bursts) {
                if (burst.hole() != i || caught[burst.round()]) continue;
                if (t >= burst.rumble() && t < burst.at()) {
                    shake = sin(t * 2.5) * 0.09f;
                    if (t % 4 == 0) {
                        f.particle("CAMPFIRE_COSY_SMOKE", x(i), 0.2f, z(i), 2, 0.4f);
                        f.dust(0x8A5A2B, x(i), 0.3f, z(i), 8, 0.7f, 1.6f);
                        f.warn(patch(i), MARK);
                    }
                    if (t == burst.rumble()) f.sound("block.gravel.hit", x(i), 0, z(i), 3f, 0.6f);
                }
                if (t >= burst.at() - 1 && t < burst.at() + 14) {
                    out = clamp01((t - burst.at() + 2) / 3f) * (1 - smooth((t - burst.at() - 6) / 8f));
                }
                if (t == burst.at()) {
                    f.sound("block.gravel.break", x(i), 0, z(i), 3f, 0.7f);
                    f.sound("entity.slime.jump", x(i), 0, z(i), 2f, 0.6f);
                    f.particle("POOF", x(i), 0.5f, z(i), 16, 0.7f);
                }
            }
            f.bone(hills[i]).at(x(i) + shake, -0.5f * (1 - rise), z(i));
            if (out > 0) f.bone(moles[i]).at(x(i), -1.9f * (1 - out) + out * 0.3f, z(i));
            else hide(f, moles[i]);
        }
        int hole = gold[r];
        boolean up = t >= start(r) && !caught[r] && t < start(r) + length;
        Frame.State state = f.bone(golden);
        if (up) {
            float peek = smooth((t - start(r)) / 10f);
            state.at(x(hole), -2.2f * (1 - peek) + sin(t * 0.2) * 0.08f, z(hole)).rotY(sin(t * 0.09) * 0.4f);
            f.target("mole" + r, x(hole), 1.2f, z(hole), 0.6f);
            if (t % 8 == 0) f.particle("WAX_ON", x(hole), 2f, z(hole), 3, 0.5f);
            int left = start(r) + length - t;
            if (left % 20 == 0) f.sound("block.note_block.hat", x(hole), 2, z(hole), 3f, left < 50 ? 1.8f : 1f);
            if (left <= 40 && t % 4 == 0) f.warn(new Hit.Circle(0, 0, 6, 0, 4), 0xFF4030);
        } else {
            state.hide();
        }
        if (bonked) {
            bonked = false;
            f.sound("block.anvil.land", x(bonkHole), 1, z(bonkHole), 1.5f, 1.8f);
            f.sound("entity.player.levelup", x(bonkHole), 1, z(bonkHole), 2f, 1.5f);
            f.particle("TOTEM_OF_UNDYING", x(bonkHole), 1.5f, z(bonkHole), 30, 0.6f);
        }
        int gone = t - start(r) - length;
        if (!caught[r] && gone >= 0 && gone < 12) f.bone(lawn).at(0, gone < 6 ? 0 : -(gone - 6) * 0.15f, 0);
        else hide(f, lawn);
        if (!caught[r] && t == start(r) + length) {
            f.sound("entity.generic.explode", 0, 0, 0, 2f, 0.8f);
            for (int i = 0; i < 9; i++) {
                f.particle("POOF", x(i), 0.6f, z(i), 20, 1.4f);
                f.dust(0x8A5A2B, x(i), 1f, z(i), 14, 1.3f, 2f);
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = round(t);
        boolean hunting = t >= start(r) + 6 && !caught[r] && t < start(r) + length;
        float gx = x(gold[r]);
        float gz = z(gold[r]);
        float[] pick = null;
        if (hunting && me.distanceXZ(gx, gz) <= 3.2f && clear(t, me, me.pos.x, me.pos.z)) {
            pick = new float[]{me.pos.x, me.pos.z};
        } else if (hunting) {
            double best = Double.MAX_VALUE;
            for (int k = 0; k < 24; k++) {
                double a = Math.PI * 2 * k / 24;
                float px = gx + sin(a) * 2.2f;
                float pz = gz + cos(a) * 2.2f;
                double away = me.distanceXZ(px, pz);
                if (away < best && Math.abs(px) < 5.5f && Math.abs(pz) < 5.5f && clear(t, me, px, pz)) {
                    best = away;
                    pick = new float[]{px, pz};
                }
            }
        }
        if (pick == null) {
            for (float far = 0; pick == null && far <= 8; far += 0.7f) {
                for (int k = 0; k < 16 && pick == null; k++) {
                    double a = Math.PI * 2 * k / 16;
                    float px = me.pos.x + sin(a) * far;
                    float pz = me.pos.z + cos(a) * far;
                    if (Math.abs(px) < 5.5f && Math.abs(pz) < 5.5f && clear(t, me, px, pz)) pick = new float[]{px, pz};
                }
            }
        }
        Coach coach = pick == null ? new Coach(null, null, false, false, false, "Watch the hills")
                : Coach.run(pick[0], pick[1], "Keep off the rumbling hills and get to the golden mole");
        if (!hunting) return coach;
        coach = coach.striking("mole" + r);
        return me.distanceXZ(gx, gz) <= 3.2f ? coach.lookingAt(gx, gz) : coach;
    }

    /** Whether walking to a spot stays out of every hill that is about to burst. */
    private boolean clear(int t, Actor me, float tx, float tz) {
        float px = me.pos.x;
        float pz = me.pos.z;
        Actor probe = new Actor(me.id);
        for (int k = 0; k < 30; k++) {
            float dx = tx - px;
            float dz = tz - pz;
            float far = (float) Math.hypot(dx, dz);
            if (far > 0.001f) {
                float step = Math.min(Sim.SPRINT, far) / far;
                px += dx * step;
                pz += dz * step;
            }
            probe.pos.set(px, 0, pz);
            for (Burst burst : bursts) {
                if (t + k < burst.at() || t + k >= burst.at() + 3 || caught[burst.round()]) continue;
                if (HitMath.touches(patch(burst.hole()), null, probe, List.of())) return false;
            }
        }
        return true;
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
