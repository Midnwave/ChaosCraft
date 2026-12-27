package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * You are shut inside a lock. Its pins pop up one at a time: punch each one home before it drops, while
 * the bolt shoots across the chamber at you. Miss a single pin and the whole lock fires.
 */
public class TumblerLock extends DodgeScript {
    private static final int PINS = 5;
    private static final float REACH = 9;

    private final Bone[] housings = new Bone[PINS];
    private final Bone[] pins = new Bone[PINS];
    private final Bone[] set = new Bone[PINS];
    private Bone shackle, bolt, burst, path;
    private float ring;
    private final int[] order = {0, 1, 2, 3, 4};
    private final int[] punched = new int[PINS];
    private final int[] done = {-1, -1, -1, -1, -1};
    private int window, now;
    private float[] shot;
    private int shotAt;

    @Override
    protected void build() {
        ring = 4.3f * stage.size();
        window = Math.max(46, Math.round(stage.option("pin-ticks") / stage.speed()));
        for (int i = PINS - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        for (int i = 0; i < PINS; i++) {
            double a = angle(i);
            float x = sin(a) * ring;
            float z = cos(a) * ring;
            housings[i] = bone();
            IronWorks.box(housings[i], "polished_blackstone_bricks", x, 0.35f, z, 1.5f, 0.7f, 1.5f).rotY(a);
            IronWorks.ring(housings[i], "iron_block", 0.9f, 8, 0.2f, 0.2f, 0.75f);
            housings[i].parts.subList(housings[i].parts.size() - 8, housings[i].parts.size())
                    .forEach(part -> part.center.add(x, 0, z));
            // A tower of gate bars behind each pin makes the wall of the lock
            IronWorks.box(housings[i], "iron_block", sin(a) * (ring + 2.2f), 2.2f, cos(a) * (ring + 2.2f), 2.6f, 4.4f, 0.4f)
                    .rotY(a);
            IronWorks.box(housings[i], "waxed_copper_block", sin(a) * (ring + 1.95f), 3.2f, cos(a) * (ring + 1.95f),
                    0.7f, 0.9f, 0.1f).rotY(a);
            pins[i] = bone();
            IronWorks.box(pins[i], "waxed_copper_block", 0, 0.6f, 0, 0.55f, 1.2f, 0.55f);
            IronWorks.box(pins[i], "waxed_cut_copper", 0, 1.35f, 0, 0.85f, 0.35f, 0.85f).glow(0xFF8800);
            IronWorks.box(pins[i], "redstone_block", 0, 1.65f, 0, 0.3f, 0.3f, 0.3f).rotY(Math.PI / 4);
            set[i] = bone();
            IronWorks.box(set[i], "gold_block", 0, 0.9f, 0, 0.8f, 0.3f, 0.8f).glow(0x55FF55);
        }

        shackle = bone();
        for (int i = 0; i <= 14; i++) {
            double a = Math.PI * i / 14;
            IronWorks.box(shackle, "iron_block", cos(a) * 3.2f, sin(a) * 3.2f, 0, 0.8f, 0.9f, 0.8f).rotZ(a);
        }
        IronWorks.box(shackle, "gold_block", 0, -0.6f, 0, 7.4f, 1.6f, 1.4f);
        IronWorks.box(shackle, "black_concrete", 0, -0.6f, -0.75f, 0.5f, 1.0f, 0.1f);

        bolt = bone();
        IronWorks.box(bolt, "iron_block", 0, 0, 0, 1.3f, 1.0f, 3.0f);
        IronWorks.box(bolt, "netherite_block", 0, 0, 1.8f, 1.0f, 0.8f, 0.8f);
        IronWorks.box(bolt, "waxed_copper_block", 0, 0, -1.7f, 1.6f, 1.3f, 0.5f);
        path = bone();
        IronWorks.box(path, "red_stained_glass", 0, 0.06f, 0, 1.3f, 0.08f, REACH * 2);
        burst = bone();
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            IronWorks.box(burst, "iron_block", sin(a) * 6, 1.2f, cos(a) * 6, 0.35f, 2.4f, 0.35f).rotY(a);
        }
        rail(fence(0));
    }

    private double angle(int pin) {
        return Math.PI * 2 * pin / PINS + Math.PI / PINS;
    }

    private int upAt(int step) {
        return stage.warn() + step * window;
    }

    private int need() {
        return Math.round(stage.option("punches"));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, ring + 1.6f);
    }

    @Override
    public int duration() {
        return upAt(PINS) + 24;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int step = 0; step < PINS; step++) {
            int pin = order[step];
            if (id.equals("pin" + pin) && done[pin] < 0 && ++punched[pin] >= need()) done[pin] = now;
        }
    }

    /** The step being played, or the last one. */
    private int stepAt(int t) {
        return Math.max(0, Math.min(PINS - 1, (t - stage.warn()) / window));
    }

    @Override
    protected void frame(int t, Frame f) {
        now = t;
        int warn = stage.warn();
        int step = stepAt(t);
        float rise = smooth(t / (warn * 0.6f));
        for (int i = 0; i < PINS; i++) f.bone(housings[i]).at(0, -5 * (1 - rise), 0);
        f.bone(shackle).at(0, 9 + 6 * (1 - rise), ring + 2.4f).scale(t < upAt(PINS) ? 1 : 1 + 0.02f * sin(t));

        for (int s = 0; s < PINS; s++) {
            int pin = order[s];
            double a = angle(pin);
            float x = sin(a) * ring;
            float z = cos(a) * ring;
            boolean solved = done[pin] >= 0;
            boolean up = !solved && t >= upAt(s) && t < upAt(s + 1);
            float height = up ? smooth((t - upAt(s)) / 5f) * 0.9f : 0;
            // It sags as its time runs out
            if (up && t > upAt(s + 1) - 14 && t % 4 < 2) height *= 0.8f;
            Frame.State state = f.bone(pins[pin]).at(x, height - 0.7f, z);
            if (solved || t < upAt(s)) state.hide();
            Frame.State home = f.bone(set[pin]).at(x, 0, z);
            if (!solved) home.hide();
            if (up) {
                f.target("pin" + pin, x, 1.3f, z, 0.7f);
                if (t % 4 == 0) f.dust(0xFF8800, x, 2.2f, z, 6, 0.3f, 1.4f);
                if (t == upAt(s)) f.sound("block.piston.extend", x, 1, z, 3f, 1.4f);
                if (t > upAt(s + 1) - 14 && t % 4 == 0) f.sound("block.note_block.hat", x, 1, z, 3f, 0.6f);
            }
            if (solved && done[pin] == t - 1) {
                f.sound("block.iron_trapdoor.close", x, 1, z, 3f, 1.6f);
                f.sound("block.note_block.chime", x, 1, z, 3f, 0.8f + s * 0.15f);
                f.particle("WAX_OFF", x, 1.2f, z, 20, 0.6f);
            }
            // Missed: the whole lock fires
            if (!solved && t >= upAt(s + 1) && t < upAt(s + 1) + 3) {
                f.hit(new Hit.Circle(0, 0, ring + 2, 0, 3));
                if (t == upAt(s + 1)) {
                    f.sound("entity.generic.explode", 0, 1, 0, 3f, 0.6f);
                    f.sound("block.anvil.destroy", 0, 1, 0, 3f, 0.5f);
                    f.particle("EXPLOSION", 0, 1, 0, 14, ring * 0.6f);
                }
            }
        }
        boolean firing = false;
        for (int s = 0; s < PINS; s++) {
            if (done[order[s]] < 0 && t >= upAt(s + 1) && t < upAt(s + 1) + 8) firing = true;
        }
        Frame.State blast = f.bone(burst).at(0, 0, 0);
        if (firing) {
            float grow = clamp01((t % window - warn % window + window) % window / 4f);
            blast.scale(0.3f + 0.8f * grow, 1, 0.3f + 0.8f * grow);
        } else {
            blast.hide();
        }

        // The bolt: it lines up on where you are, then shoots through
        int tick = t - upAt(step);
        if (tick == 18) {
            double a = angle(order[step]) + Math.PI / 2 + (stage.random.nextFloat() - 0.5f);
            shot = new float[]{stage.target.pos.x, stage.target.pos.z, sin(a), cos(a)};
            shotAt = t + 20;
            f.sound("block.lever.click", shot[0], 1, shot[1], 3f, 0.7f);
        }
        Frame.State slide = f.bone(bolt);
        Frame.State line = f.bone(path);
        if (shot == null || t >= shotAt + 4) {
            slide.hide();
            line.hide();
        } else {
            double yaw = Math.atan2(shot[2], shot[3]);
            float along = t < shotAt ? -REACH : -REACH + (t - shotAt + 1) * REACH / 2;
            slide.at(shot[0] + shot[2] * along, 0.8f, shot[1] + shot[3] * along).rotY(yaw);
            line.at(shot[0], 0, shot[1]).rotY(yaw);
            Hit.Lane lane = boltLane();
            if (t < shotAt && t % 4 == 0) f.warn(lane, 0xFF4030);
            if (t >= shotAt && t < shotAt + 3) f.hit(lane);
            if (t == shotAt) f.sound("block.piston.contract", shot[0], 1, shot[1], 3f, 0.5f);
        }

        if (t == 0) f.sound("block.iron_door.close", 0, 3, 0, 3f, 0.5f);
        if (t == warn - 16) f.notice("Punch each pin home before it drops!", 0xFFA030);
        if (t == upAt(PINS) + 4) {
            boolean open = true;
            for (int i = 0; i < PINS; i++) open &= done[i] >= 0;
            if (open) {
                f.notice("The lock springs open", 0x55FF55);
                f.sound("block.iron_door.open", 0, 3, 0, 3f, 0.8f);
                f.particle("TOTEM_OF_UNDYING", 0, 2, 0, 40, 1.5f);
            }
        }
    }

    private Hit.Lane boltLane() {
        return new Hit.Lane(shot[0] - shot[2] * REACH, shot[1] - shot[3] * REACH, shot[0] + shot[2] * REACH,
                shot[1] + shot[3] * REACH, 1.3f, 0, 2);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int step = t < stage.warn() ? 0 : stepAt(t);
        int pin = order[step];
        double a = angle(pin);
        float x = sin(a) * (ring - 1.1f);
        float z = cos(a) * (ring - 1.1f);
        // The bolt first: step off its line, whatever the pin is doing
        if (shot != null && t < shotAt + 3) {
            float side = (me.pos.x - shot[0]) * shot[3] - (me.pos.z - shot[1]) * shot[2];
            if (Math.abs(side) < 1.5f) {
                float to = side >= 0 ? 2 : -2;
                float ax = me.pos.x + shot[3] * (to - side);
                float az = me.pos.z - shot[2] * (to - side);
                if (Math.hypot(ax, az) > ring + 1.2f) {
                    ax = me.pos.x + shot[3] * (-to - side);
                    az = me.pos.z - shot[2] * (-to - side);
                }
                return strike(Coach.run(ax, az, "Off the bolt's line"), me, pin, step, t);
            }
            float lane = (x - shot[0]) * shot[3] - (z - shot[1]) * shot[2];
            if (Math.abs(lane) < 1.5f || lane * side < 0) {
                return strike(Coach.go(me.pos.x, me.pos.z, "Wait for the bolt"), me, pin, step, t);
            }
        }
        return strike(Coach.run(x, z, "Punch the raised pin"), me, pin, step, t);
    }

    private Coach strike(Coach coach, Actor me, int pin, int step, int t) {
        double a = angle(pin);
        if (t >= upAt(step) && done[pin] < 0 && me.distanceXZ(sin(a) * ring, cos(a) * ring) <= 3.4f) {
            return coach.striking("pin" + pin);
        }
        return coach;
    }
}
