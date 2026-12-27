package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Something tall walks round the bed looking for you. It only goes away once it believes you are
 * asleep: lie still on the mattress, crouched. It tests you with a claw along the sheets and a finger.
 */
final class PretendToSleep extends Vigil {
    private Bone bed, visitor, head, claw;
    private Bone[] zs, pips;
    private float x, z;
    private int need, sweepEvery, pokeEvery, asleep;
    private float[] poke;
    private int pokeTick = -100;

    @Override
    protected void make() {
        need = count("asleep-ticks");
        sweepEvery = timed(stage.option("sweep-ticks"), 48);
        pokeEvery = timed(stage.option("poke-ticks") * (fear().worst() >= 2 ? 0.8f : 1), 32);
        float[] at = polar(roll(0, TAU), 4.5f);
        x = at[0];
        z = at[1];

        bed = bone();
        Decor.bed(bed, "dark_oak_planks", "purple_wool", 3.4f, 4.4f);
        visitor = bone();
        box(visitor, "black_wool", 0, 1.3f, 0, 0.45f, 2.6f, 0.45f);
        box(visitor, "black_wool", 0, 3.1f, 0, 1.3f, 1.5f, 0.6f);
        for (int side = -1; side <= 1; side += 2) {
            beam(visitor, "black_wool", side * 0.65f, 3.7f, 0, side * 1.25f, 2.2f, -0.2f, 0.26f);
            beam(visitor, "black_wool", side * 1.25f, 2.2f, -0.2f, side * 1.0f, 0.7f, -0.6f, 0.18f);
        }
        head = bone();
        box(head, "black_concrete", 0, 0, 0, 0.9f, 1.1f, 0.9f);
        box(head, "sea_lantern", -0.22f, 0.12f, -0.47f, 0.18f, 0.1f, 0.04f);
        box(head, "sea_lantern", 0.22f, 0.12f, -0.47f, 0.18f, 0.1f, 0.04f);
        claw = bone();
        box(claw, "black_wool", 0, 0.25f, 0, 7, 0.22f, 0.35f);
        for (int i = -5; i <= 5; i++) beam(claw, "bone_block", i * 0.62f, 0.25f, 0, i * 0.62f, 0, 0.5f, 0.12f);
        zs = bones(3);
        for (Bone letter : zs) {
            box(letter, "white_concrete", 0, 0.25f, 0, 0.45f, 0.1f, 0.08f);
            box(letter, "white_concrete", 0, -0.25f, 0, 0.45f, 0.1f, 0.08f);
            beam(letter, "white_concrete", -0.2f, -0.22f, 0, 0.2f, 0.22f, 0, 0.1f);
        }
        pips = bones(10);
        for (Bone pip : pips) box(pip, "pearlescent_froglight", 0, 0, 0, 0.26f, 0.26f, 0.26f);
    }

    @Override
    protected int window() {
        return need * 2 + 210;
    }

    @Override
    protected String task() {
        return "Get in the bed and crouch: pretend to sleep";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected List<Hit> live(int t) {
        int first = stage.warn() + 40;
        if (t < first) return List.of();
        int round = (t - first) / sweepEvery;
        int age = t - first - round * sweepEvery;
        float offset = -4.2f + 0.26f * pace() * age;
        if (offset > 4.2f) return List.of();
        float side = round % 2 == 0 ? 1 : -1;
        if (round % 4 < 2) return List.of(new Hit.Lane(x - 3.5f, z + side * offset, x + 3.5f, z + side * offset, 0.5f, 0, 0.35f));
        return List.of(new Hit.Lane(x + side * offset, z - 3.5f, x + side * offset, z + 3.5f, 0.5f, 0, 0.35f));
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(x, z) <= 2.3f && actor.sneaking && actor.air < 0.1f) {
                asleep++;
                if (asleep % 12 == 0) f.sound("entity.fox.sleep", actor.pos.x, 1, actor.pos.z, 1.5f, 0.9f);
                break;
            }
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % pokeEvery == 0) {
            for (Actor actor : stage.actors) {
                threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 0.9f * big(), 0, 2.4f), t + lead(), 4);
                if (actor == stage.target) {
                    poke = new float[]{actor.pos.x, actor.pos.z};
                    pokeTick = t + lead();
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return asleep >= need;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
        f.notice("It believes you", 0x80FF80);
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        f.notice("You're awake!", 0xFF3030);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        put(f, bed, x, -1.6f * (1 - rise), z);
        float a = t * 0.035f * pace();
        float leave = succeeded() ? (t - succeededAt()) * 0.25f : 0;
        float vx = x + sin(a) * (4.6f + leave);
        float vz = z + cos(a) * (4.6f + leave);
        float facing = (float) Math.atan2(x - vx, z - vz) + PI;
        float sunk = -6 * (1 - rise);
        put(f, visitor, vx, sunk + Math.abs(sin(t * 0.18f)) * 0.15f, vz).rotY(facing);
        float lean = poke != null && t > pokeTick - 16 && t < pokeTick + 8 ? smooth((t - pokeTick + 16) / 16f) : 0;
        put(f, head, lean > 0 ? lerp(vx, poke[0], lean) : vx, sunk + 4.4f - 2.6f * lean, lean > 0 ? lerp(vz, poke[1], lean) : vz)
                .rotY(facing).rotZ(sin(t * 0.06f) * 0.25f);
        if (lean > 0 && t == pokeTick) {
            f.sound("entity.item_frame.remove_item", poke[0], 1, poke[1], 4f, 0.5f);
            f.particle("SQUID_INK", poke[0], 0.6f, poke[1], 14, 0.3f);
        }
        List<Hit> sweep = playing(t) ? live(t) : List.of();
        if (!sweep.isEmpty() && sweep.get(0) instanceof Hit.Lane lane) {
            boolean alongX = Math.abs(lane.x2() - lane.x1()) > Math.abs(lane.z2() - lane.z1());
            put(f, claw, (lane.x1() + lane.x2()) / 2, 0, (lane.z1() + lane.z2()) / 2).rotY(alongX ? 0 : PI / 2);
            if (t % 7 == 0) f.sound("entity.player.attack.sweep", (lane.x1() + lane.x2()) / 2, 0, (lane.z1() + lane.z2()) / 2, 2f, 0.6f);
        } else {
            hide(f, claw);
        }
        for (int i = 0; i < zs.length; i++) {
            float up = ((t + i * 14) % 42) / 42f;
            boolean dozing = asleep > 0 && playing(t)
                    && stage.target.sneaking && stage.target.distanceXZ(x, z) <= 2.3f;
            Frame.State letter = put(f, zs[i], stage.target.pos.x + up * 0.8f, 1.9f + up * 1.6f, stage.target.pos.z)
                    .scale(0.5f + up * 0.7f);
            if (!dozing) letter.hide();
        }
        for (int i = 0; i < pips.length; i++) {
            boolean lit = asleep * pips.length >= (i + 1) * need;
            Frame.State pip = put(f, pips[i], x - 2.25f + i * 0.5f, 2.1f, z + 2.4f);
            if (!lit) pip.hide();
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return Coach.NONE;
    }

    /** Stays on the mattress, shifting only for the finger and hopping only for the claw. */
    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded() || t >= deadline() || t < stage.warn() - 12) return Coach.NONE;
        float goalX = me.pos.x;
        float goalZ = me.pos.z;
        boolean outside = me.distanceXZ(x, z) > 1.9f;
        if (outside || poked(t, goalX, goalZ)) {
            float nearest = Float.MAX_VALUE;
            for (int i = 0; i <= 8; i++) {
                float[] spot = i == 8 ? new float[]{0, 0} : polar(TAU * i / 8, 1.7f);
                float far = me.distanceXZ(x + spot[0], z + spot[1]);
                if (far < nearest && !poked(t, x + spot[0], z + spot[1])
                        && (outside || !crosses(t, me, x + spot[0], z + spot[1]))) {
                    nearest = far;
                    goalX = x + spot[0];
                    goalZ = z + spot[1];
                }
            }
        }
        float dx = goalX - me.pos.x;
        float dz = goalZ - me.pos.z;
        float far = (float) Math.hypot(dx, dz);
        boolean moving = far > 0.08f;
        float stride = far < 0.01f ? 0 : Math.min(Sim.SPRINT, far) / far;
        boolean jump = false;
        for (int k = 1; k <= 2 && me.air <= 0.001f; k++) {
            jump |= swept(t + k, me.pos.x + dx * stride * k, me.pos.z + dz * stride * k);
        }
        Coach go = moving ? Coach.run(goalX, goalZ, "Into the bed") : Coach.NONE.saying("Stay crouched");
        if (jump) return go.andJump();
        return !moving && me.air <= 0.001f && me.distanceXZ(x, z) <= 2.2f ? go.andSneak().saying("Stay crouched") : go;
    }

    private boolean poked(int t, float px, float pz) {
        for (int k = 0; k <= lead(); k++) {
            for (Hit hit : threats.at(t + k)) {
                if (hit instanceof Hit.Circle c && Math.hypot(px - c.x(), pz - c.z()) <= c.radius() + 0.45f) return true;
            }
        }
        return false;
    }

    /** Whether walking to a spot now would mean walking with, or into, the claw. */
    private boolean crosses(int t, Actor me, float toX, float toZ) {
        float far = me.distanceXZ(toX, toZ);
        for (int k = 0; k <= 10; k++) {
            float part = far < 0.01f ? 0 : Math.min(far, Sim.SPRINT * (k + 1)) / far;
            if (swept(t + k, lerp(me.pos.x, toX, part), lerp(me.pos.z, toZ, part))) return true;
        }
        return false;
    }

    private boolean swept(int t, float px, float pz) {
        for (Hit hit : live(t)) {
            if (!(hit instanceof Hit.Lane lane)) continue;
            float ax = lane.x2() - lane.x1();
            float az = lane.z2() - lane.z1();
            float along = Math.max(0, Math.min(1, ((px - lane.x1()) * ax + (pz - lane.z1()) * az) / (ax * ax + az * az)));
            if (Math.hypot(px - lane.x1() - ax * along, pz - lane.z1() - az * along) <= lane.width() / 2 + 0.36f) {
                return true;
            }
        }
        return false;
    }
}
