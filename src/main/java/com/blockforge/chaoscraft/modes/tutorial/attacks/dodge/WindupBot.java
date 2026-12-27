package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A wind-up toy robot waddles after you round a playpen, and the pen's floor nips at anyone who stops.
 * Keep jogging in a circle. It has to rewind now and then, which is your breather.
 */
class WindupBot extends DodgeScript {
    private Bone torso, head, key, floor;
    private final Bone[] feet = new Bone[2];
    private final Vector3f pos = new Vector3f();
    private float pen, speed, size, yaw;
    private int chase;
    private final Map<UUID, Float> ways = new HashMap<>();

    @Override
    protected void build() {
        pen = stage.option("pen-size");
        // Always slower than a jog
        speed = Math.min(0.2f, stage.option("bot-speed") * stage.speed());
        size = stage.size();
        chase = Math.round(stage.option("chase-ticks"));
        double a = stage.random.nextDouble() * Math.PI * 2;
        pos.set(sin(a) * 4.5f, 0, cos(a) * 4.5f);
        float s = size;

        torso = bone();
        torso.add(Props.box("orange_concrete", 0, 0.95f * s, 0, 1.3f * s, 1.0f * s, 1.0f * s));
        torso.add(Props.box("iron_block", 0, 0.95f * s, 0.52f * s, 0.8f * s, 0.6f * s, 0.06f));
        torso.add(Props.box("red_concrete", -0.18f * s, 1.0f * s, 0.57f * s, 0.18f * s, 0.18f * s, 0.06f));
        torso.add(Props.box("lime_concrete", 0.18f * s, 1.0f * s, 0.57f * s, 0.18f * s, 0.18f * s, 0.06f));
        for (int k = -1; k <= 1; k += 2) {
            torso.add(Props.box("light_gray_concrete", k * 0.85f * s, 1.0f * s, 0.15f * s, 0.24f * s, 0.24f * s, 0.9f * s));
            torso.add(Props.box("red_concrete", k * 0.85f * s, 1.0f * s, 0.7f * s, 0.4f * s, 0.4f * s, 0.3f * s));
        }
        head = bone();
        head.add(Props.box("light_blue_concrete", 0, 0, 0, 0.9f * s, 0.7f * s, 0.8f * s));
        for (int k = -1; k <= 1; k += 2) {
            head.add(Props.box("sea_lantern", k * 0.22f * s, 0.05f * s, 0.41f * s, 0.24f * s, 0.24f * s, 0.06f));
        }
        head.add(Props.box("iron_block", 0, 0.5f * s, 0, 0.1f * s, 0.35f * s, 0.1f * s));
        head.add(Props.box("redstone_block", 0, 0.75f * s, 0, 0.26f * s, 0.26f * s, 0.26f * s));
        key = bone();
        key.add(Props.box("gold_block", 0, 0, -0.3f * s, 0.18f * s, 0.18f * s, 0.6f * s));
        for (int k = -1; k <= 1; k += 2) {
            for (int i = 0; i < 6; i++) {
                double r = Math.PI * 2 * i / 6;
                key.add(Props.box("gold_block", k * 0.38f * s + cos(r) * 0.25f * s, sin(r) * 0.25f * s, -0.6f * s,
                        0.14f * s, 0.3f * s, 0.14f * s).rotZ(r));
            }
        }
        for (int k = 0; k < 2; k++) {
            feet[k] = bone().add(Props.box("gray_concrete", 0, 0.18f * s, 0.1f * s, 0.5f * s, 0.36f * s, 0.8f * s));
        }
        floor = bone();
        for (Part part : Shapes.ring("yellow_concrete", pen - 0.4f, 36, 0.25f, 0.05f, 0.03f)) floor.add(part.ghost());
        for (Part part : Shapes.ring("light_blue_concrete", 4f, 30, 0.15f, 0.04f, 0.03f)) floor.add(part.ghost());
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, pen);
    }

    @Override
    public int duration() {
        return stage.warn() + chase + 30;
    }

    /** It waddles for a while, then stands to be wound again. */
    private boolean winding(int t) {
        int u = t - stage.warn();
        return u >= 0 && u % 100 >= 82;
    }

    @Override
    protected void frame(int t, Frame f) {
        boolean live = t >= stage.warn() && t < stage.warn() + chase;
        Vector3f target = stage.target.pos;
        boolean walking = live && !winding(t);
        if (walking) {
            float dx = target.x - pos.x;
            float dz = target.z - pos.z;
            float away = (float) Math.hypot(dx, dz);
            float step = Math.min(speed, away);
            if (away > 0.01f) {
                pos.x += dx / away * step;
                pos.z += dz / away * step;
            }
        }
        if (!winding(t)) yaw = (float) Math.atan2(target.x - pos.x, target.z - pos.z);
        float s = size;
        float waddle = walking ? sin(t * 0.55) : 0;
        float drop = 6 * (1 - smooth(t / 18f)) * (1 - smooth(t / 18f));
        float leave = smooth((t - stage.warn() - chase) / 24f);
        float y = drop - leave * 4;
        f.bone(torso).at(pos.x, y + Math.abs(waddle) * 0.08f, pos.z).rotY(yaw).rotZ(waddle * 0.12f);
        f.bone(head).at(pos.x, y + 1.85f * s + Math.abs(waddle) * 0.08f, pos.z).rotY(yaw).rotZ(waddle * 0.2f);
        float spin = winding(t) ? -t * 0.6f : t * 0.15f;
        f.bone(key).at(pos.x - sin(yaw) * 0.5f * s, y + 1.05f * s, pos.z - cos(yaw) * 0.5f * s).rotY(yaw).rotZ(spin);
        for (int k = 0; k < 2; k++) {
            float side = (k == 0 ? -1 : 1) * 0.42f * s;
            float lift = Math.max(0, (k == 0 ? waddle : -waddle)) * 0.25f;
            f.bone(feet[k]).at(pos.x + cos(yaw) * side, y + lift, pos.z - sin(yaw) * side).rotY(yaw);
        }
        f.bone(floor).at(0, 0, 0);
        if (live) {
            f.hit(new Hit.Circle(pos.x, pos.z, 0.75f * s, 0, 1.9f * s));
            f.hit(new Hit.Idle(0, 0, pen + 1));
            if (walking && t % 6 == 0) f.sound("block.note_block.hat", pos.x, 0, pos.z, 1.5f, 0.6f);
            if (winding(t) && t % 3 == 0) {
                f.sound("block.dispenser.fail", pos.x, 1, pos.z, 1.5f, 1.6f);
                f.particle("WAX_ON", pos.x, 1.2f, pos.z, 3, 0.7f);
            }
        }
        if (t < stage.warn() && t % 4 == 0) f.warn(new Hit.Circle(pos.x, pos.z, 0.75f * s, 0, 2), 0xFFB020);
        if (t == stage.warn() - 16) f.notice("Keep your feet moving!", 0xFFD040);
        if (t == 2) f.sound("block.anvil.land", pos.x, 0, pos.z, 1f, 1.8f);
        if (t == stage.warn()) f.sound("entity.iron_golem.repair", pos.x, 1, pos.z, 2f, 1.8f);
        if (t == stage.warn() + chase) {
            f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
            f.particle("TOTEM_OF_UNDYING", pos.x, 1.5f, pos.z, 30, 0.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        double mine = Math.atan2(me.pos.x, me.pos.z);
        double bot = Math.atan2(pos.x, pos.z);
        float radius = Math.min(4.2f, pen - 1.5f);
        if (t < stage.warn() || me.distanceXZ(0, 0) < 2.5f) {
            // Out to the running track, on the far side from the robot
            double a = bot + Math.PI;
            return Coach.run(sin(a) * radius, cos(a) * radius, "Get out to the running track");
        }
        float gap = wrap(mine - bot);
        float way = ways.computeIfAbsent(me.id, id -> gap >= 0 ? 1f : -1f);
        // Turn round if this way has started to lead toward the robot
        if (Math.abs(gap) < 1.6f && pos.length() > 1f) {
            way = gap >= 0 ? 1f : -1f;
            ways.put(me.id, way);
        }
        double a = mine + way * 0.5;
        return Coach.run(sin(a) * radius, cos(a) * radius, "Keep jogging round, away from the robot");
    }
}
