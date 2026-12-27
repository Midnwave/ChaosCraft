package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A post rises between two chained players with a low arm on one side and a high arm on the other, so
 * one must jump just as the other sneaks. Alone, you are chained to the post itself. The arms speed up,
 * and clunk to a stop before swinging back the other way.
 */
public class ChainGang extends DodgeScript {
    /** Low enough that the jump lasts longer than the arm takes to pass. */
    private static final float LOW_Y = 0.22f;
    private static final float HIGH_Y = 1.9f;
    /** How far from the post there is comfortable time to jump. */
    private static final float ROOM = 3f;
    private static final float NEAR = 2.6f;
    private static final int REST = 14;

    private Bone post, low, high, link;
    private final Vector3f hub = new Vector3f();
    private float arm;
    private float[] angles;
    /** Ticks on which the arms are stopped to turn round. Stopped arms cannot hurt. */
    private boolean[] stopped;
    private final List<Integer> flips = new ArrayList<>();

    @Override
    protected void build() {
        Actor partner = stage.actors.size() > 1 ? stage.actors.get(1) : null;
        if (partner != null) hub.set(stage.target.pos).add(partner.pos).mul(0.5f);
        else hub.set(5, 0, 0);
        hub.y = 0;
        float apart = stage.target.distanceXZ(hub.x, hub.z);
        arm = Math.max(8, apart + 3) * stage.size();
        swing();

        post = bone();
        post.add(Part.box("polished_blackstone_bricks", 0, 1.3f, 0, 0.9f, 2.6f, 0.9f).ghost());
        post.add(Part.box("iron_block", 0, 0.2f, 0, 1.4f, 0.4f, 1.4f).ghost());
        for (Part part : Shapes.orb("lodestone", 0.6f)) {
            part.center.set(0, 2.9f, 0);
            post.add(part.ghost());
        }
        low = arm(LOW_Y, "orange_concrete");
        high = arm(HIGH_Y, "purple_concrete");
        link = bone().add(Part.box("iron_chain[axis=z]", 0, 0, 0, 0.8f, 0.8f, 1f).ghost());
        rail(fence(0));
    }

    /** Works out the whole swing up front, so the coach can see a reversal coming. */
    private void swing() {
        float direction = stage.random.nextBoolean() ? 1 : -1;
        float step = 0.065f * stage.speed();
        double mine = Math.atan2(stage.target.pos.x - hub.x, stage.target.pos.z - hub.z);
        float current = (float) mine - direction * step * 22;
        int warn = stage.warn();
        int flip = warn + 40 + stage.random.nextInt(20);
        int resting = 0;
        angles = new float[duration() + 8];
        stopped = new boolean[angles.length];
        for (int t = 0; t < angles.length; t++) {
            if (t == flip && flips.size() < Math.round(stage.option("reversals"))) {
                direction = -direction;
                flips.add(t);
                resting = REST;
                flip = t + 40 + stage.random.nextInt(24);
            }
            angles[t] = current;
            stopped[t] = resting > 0;
            if (resting > 0) resting--;
            else if (t >= warn) current += direction * step * (1 + 0.35f * clamp01((t - warn) / (float) active()));
        }
    }

    private Bone arm(float y, String colour) {
        Bone bone = bone();
        float thick = y < 1 ? 0.4f : 0.5f;
        bone.add(Part.box("iron_block", 0, y, arm / 2 + 0.4f, 0.28f, thick, arm));
        bone.add(Part.box(colour, 0, y, arm / 2 + 0.4f, 0.34f, 0.14f, arm).ghost());
        bone.add(Part.box("netherite_block", 0, y, arm + 0.6f, 0.6f, thick, 0.7f));
        for (int i = 2; i < arm; i += 2) {
            bone.add(Part.box("light_gray_concrete", 0, y, i, 0.5f, 0.2f, 0.2f).rotY(Math.PI / 4).ghost());
        }
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return t < stage.warn() + active() ? Fence.ring(hub.x, hub.z, NEAR, arm - 0.3f) : null;
    }

    private int active() {
        return Math.round(stage.option("active-ticks"));
    }

    private float angleAt(int t) {
        return angles[Math.max(0, Math.min(angles.length - 1, t))];
    }

    @Override
    public int duration() {
        return stage.warn() + active() + 8;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float grow = smooth(t / (warn * 0.8f));
        f.bone(post).at(hub.x, -3 * (1 - grow), hub.z);
        float angle = angleAt(t);
        boolean live = t >= warn && t < warn + active();
        Frame.State a = f.bone(low).at(hub.x, 0, hub.z).rotY(angle).scale(1, 1, Math.max(0.02f, grow));
        Frame.State b = f.bone(high).at(hub.x, 0, hub.z).rotY(angle + Math.PI).scale(1, 1, Math.max(0.02f, grow));
        if (live && !stopped[t]) {
            a.danger();
            b.danger();
        }

        // The chain between the two of them, or back to the post when alone
        Vector3f from = stage.target.pos;
        Vector3f to = stage.actors.size() > 1 ? stage.actors.get(1).pos : new Vector3f(hub.x, 1.6f, hub.z);
        Vector3f middle = new Vector3f(from).add(to).mul(0.5f);
        float length = from.distance(to);
        Frame.State chain = f.bone(link).at(middle.x, middle.y + 0.9f, middle.z);
        chain.rot.rotationTo(new Vector3f(0, 0, 1), new Vector3f(to).sub(from).normalize());
        chain.scale(1, 1, length);
        if (t >= warn + active() || length < 0.1f) chain.hide();

        for (int flip : flips) {
            if (t == flip) f.sound("block.iron_door.close", hub.x, 1, hub.z, 3f, 0.6f);
            if (t == flip + REST - 6) f.sound("block.lever.click", hub.x, 1, hub.z, 3f, 0.6f);
        }
        if (t == 0) f.sound("block.chain.place", hub.x, 1, hub.z, 3f, 0.6f);
        if (t == warn) f.sound("item.trident.riptide_1", hub.x, 1, hub.z, 2f, 0.7f);
        if (live && t % 8 == 0) f.sound("entity.player.attack.sweep", hub.x, 1, hub.z, 2f, 0.5f);
        if (t % 3 == 0 && t >= warn) {
            f.dust(0xFF8800, hub.x + sin(angle) * arm, LOW_Y, hub.z + cos(angle) * arm, 3, 0.2f, 1.2f);
            f.dust(0xAA44FF, hub.x - sin(angle) * arm, HIGH_Y, hub.z - cos(angle) * arm, 3, 0.2f, 1.2f);
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float distance = me.distanceXZ(hub.x, hub.z);
        double mine = Math.atan2(me.pos.x - hub.x, me.pos.z - hub.z);
        boolean jump = false, sneak = false;
        if (distance <= arm + 1.5f && distance > 0.8f) {
            double reach = Math.atan2(0.62, distance);
            // Also one tick back: the arm is checked along the whole way it moved since then
            for (int ahead = -1; ahead <= 3 && !jump && !sneak; ahead++) {
                if (t + ahead < stage.warn() || stopped[Math.max(0, Math.min(stopped.length - 1, t + ahead))]) continue;
                float angle = angleAt(t + ahead);
                if (Math.abs(wrap(angle + Math.PI - mine)) <= reach) sneak = true;
                else if (ahead > 0 && Math.abs(wrap(angle - mine)) <= reach) jump = true;
            }
        }
        // Right beside the post the arm takes about as long to pass as a jump lasts, so step out
        Float x = null, z = null;
        if (distance < ROOM) {
            x = hub.x + sin((float) mine) * ROOM;
            z = hub.z + cos((float) mine) * ROOM;
        }
        String tip = jump ? "Jump!" : sneak ? "Sneak!"
                : x != null ? "Step out from the post" : "Jump orange, sneak under purple";
        return new Coach(x, z, jump, sneak, false, tip);
    }
}
