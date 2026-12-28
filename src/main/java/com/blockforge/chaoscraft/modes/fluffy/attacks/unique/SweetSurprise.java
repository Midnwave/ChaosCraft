package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Dangers;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Rehearsal;

/**
 * A huge smiling bunny hides a mallet behind its back, to scare the hiccups out of you. Its face tells
 * you what is coming: a wink slams that side, ears flat sweeps high, a drumming foot sweeps low.
 */
final class SweetSurprise extends DodgeScript {
    private static final float YARD = 9.5f;
    private static final int LEFT = 0;
    private static final int RIGHT = 1;
    private static final int HIGH = 2;
    private static final int LOW = 3;

    private final Dangers dangers = new Dangers();
    private final Rehearsal rehearsal = new Rehearsal(dangers::at);
    private Bone body, earLeft, earRight, eyeLeft, eyeRight, lidLeft, lidRight, foot, mallet, stick;
    private int swings, every, first;
    private int[] kinds;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        swings = Math.round(stage.option("swings"));
        every = Math.max(48, Math.round(stage.option("every") / stage.speed()));
        first = stage.warn() + 36;
        kinds = new int[swings];
        for (int i = 0; i < swings; i++) {
            // Never the same trick three times running
            do kinds[i] = stage.random.nextInt(4);
            while (i > 1 && kinds[i] == kinds[i - 1] && kinds[i] == kinds[i - 2]);
            int at = land(i);
            if (kinds[i] == LEFT || kinds[i] == RIGHT) {
                float x = kinds[i] == LEFT ? 5 : -5;
                dangers.add(at, at + 4, new Hit.Rect(x, 0, 5.3f, 11, 0, 0, 3));
            } else {
                boolean high = kinds[i] == HIGH;
                float grow = 0.55f * stage.speed();
                float thick = 0.6f * Math.min(1.2f, stage.size());
                dangers.add(at, at + (int) (20 / grow), t -> new Hit.Ring(0, 11, 1 + (t - at) * grow, thick,
                        high ? 1.5f : 0, high ? 2.6f : 0.8f));
            }
        }

        body = bone();
        FluffyShapes.ball(body, "white_wool", 0, 2.4f, 0, 2.2f);
        FluffyShapes.ball(body, "pink_wool", 0, 2.1f, 1.2f, 1.4f);
        FluffyShapes.ball(body, "white_wool", 0, 5.6f, 0.2f, 1.7f);
        FluffyShapes.add(body, "pink_concrete", 0, 5.4f, 1.95f, 0.5f, 0.35f, 0.2f);
        FluffyShapes.add(body, "red_concrete", 0, 4.75f, 1.8f, 1.2f, 0.18f, 0.15f);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(body, "red_concrete", s * 0.7f, 4.95f, 1.75f, 0.3f, 0.18f, 0.15f);
            FluffyShapes.add(body, "pink_wool", s * 1.0f, 5.0f, 1.6f, 0.55f, 0.3f, 0.2f);
            FluffyShapes.add(body, "quartz_block", s * 0.2f, 4.5f, 1.82f, 0.32f, 0.4f, 0.1f);
        }
        earLeft = ear();
        earRight = ear();
        eyeLeft = eye();
        eyeRight = eye();
        lidLeft = lid();
        lidRight = lid();
        foot = bone();
        FluffyShapes.add(foot, "white_wool", 0, 0, 1.0f, 1.1f, 0.6f, 2.2f);
        FluffyShapes.add(foot, "pink_wool", 0, -0.28f, 1.3f, 0.7f, 0.1f, 1.2f);
        mallet = bone();
        FluffyShapes.add(mallet, "magenta_concrete", 0, 0, 0, 4.2f, 2.4f, 2.4f);
        FluffyShapes.add(mallet, "white_concrete", 0, 0, 0, 4.3f, 0.7f, 2.5f);
        stick = bone();
        FluffyShapes.add(stick, "stripped_birch_log", 0, 3, 0, 0.6f, 6, 0.6f);
    }

    private Bone ear() {
        Bone b = bone();
        FluffyShapes.add(b, "white_wool", 0, 1.5f, 0, 0.8f, 3, 0.4f);
        FluffyShapes.add(b, "pink_wool", 0, 1.5f, 0.22f, 0.42f, 2.4f, 0.08f);
        return b;
    }

    private Bone eye() {
        Bone b = bone();
        FluffyShapes.add(b, "black_concrete", 0, 0, 0, 0.55f, 0.75f, 0.2f);
        FluffyShapes.add(b, "white_concrete", 0.1f, 0.18f, 0.12f, 0.18f, 0.22f, 0.06f);
        return b;
    }

    private Bone lid() {
        Bone b = bone();
        FluffyShapes.add(b, "black_concrete", 0, 0, 0, 0.75f, 0.14f, 0.22f);
        return b;
    }

    private int land(int i) {
        return first + i * every;
    }

    @Override
    public int duration() {
        return land(swings - 1) + 56;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 20f);
        int i = Math.max(0, Math.min(swings - 1, Math.floorDiv(t - first + every - 12, every)));
        int at = land(i), kind = kinds[i];
        // The tell shows well before the floor lights up
        boolean telling = t >= at - 30 && t <= at + 10;
        float up = -6 * (1 - rise);
        f.bone(body).at(0, up, 11.5f).rotY(Math.PI);
        float flat = telling && kind == HIGH ? 1.45f : 0.12f;
        f.bone(earLeft).at(0.8f, 6.8f + up, 11.3f).rotZ(-flat);
        f.bone(earRight).at(-0.8f, 6.8f + up, 11.3f).rotZ(flat);
        boolean winkLeft = telling && kind == LEFT, winkRight = telling && kind == RIGHT;
        Frame.State a = f.bone(eyeLeft).at(0.65f, 6.0f + up, 9.75f).rotY(Math.PI);
        Frame.State b = f.bone(eyeRight).at(-0.65f, 6.0f + up, 9.75f).rotY(Math.PI);
        Frame.State c = f.bone(lidLeft).at(0.65f, 6.0f + up, 9.7f);
        Frame.State d = f.bone(lidRight).at(-0.65f, 6.0f + up, 9.7f);
        if (winkLeft) a.hide();
        else c.hide();
        if (winkRight) b.hide();
        else d.hide();
        float tap = telling && kind == LOW && t < at ? Math.abs(sin(t * 0.6)) * 1.3f : 0;
        f.bone(foot).at(1.5f, 0.3f + tap + up, 9.4f).rotY(Math.PI);

        if (t == at - 30) {
            Hics.hic(f, 0, 7, 10);
            float x = kind == LEFT ? 3 : kind == RIGHT ? -3 : 0;
            f.sound(kind == LOW ? "entity.rabbit.jump" : kind == HIGH ? "entity.rabbit.ambient" : "block.note_block.chime",
                    x, 5, 10, 4f, kind == HIGH ? 0.7f : 1.4f);
            if (kind == LOW) f.sound("block.note_block.basedrum", 1.5f, 1, 9, 4f, 1f);
        }
        float px, py, pz, lean = 0, roll = 0;
        int left = at - t;
        boolean slam = kind == LEFT || kind == RIGHT;
        if (slam && left >= -12 && left <= 22) {
            float x = kind == LEFT ? 4.5f : -4.5f;
            float u = left > 0 ? clamp01(left / 8f) : 0;
            px = x;
            py = 1.3f + u * 6;
            pz = lerp(1, 8, u);
            lean = -u * 1.2f;
            f.bone(stick).at(px, py, pz).rotX(1.2 + lean * 0.3);
        } else if (!slam && left >= -(int) (20 / (0.55f * stage.speed())) && left <= 10) {
            // Swung flat in front of it, sending a wave out
            float u = clamp01(1 - (left + 6) / 16f);
            px = lerp(-6, 6, u);
            py = kind == HIGH ? 2.0f : 0.6f;
            pz = 8.5f;
            roll = u * 6.28f;
            f.bone(stick).at(px, py, pz).rotX(1.5);
        } else {
            px = 2.5f;
            py = 3.5f + up;
            pz = 13.5f;
            f.bone(stick).hide();
        }
        f.bone(mallet).at(px, py, pz).rotX(lean).rotY(roll).scale(rise);
        if (left == 0) {
            float x = kind == LEFT ? 4.5f : kind == RIGHT ? -4.5f : 0;
            f.sound("entity.generic.explode", x, 0, 0, 2f, 1.3f);
            f.sound("block.slime_block.fall", x, 0, 0, 4f, 0.5f);
            if (slam) f.particle("CLOUD", x, 0.4f, 0, 90, 4f);
            // Standing right by the edge of a slam is fright enough to cure a hiccup
            for (Actor actor : stage.actors) {
                float past = kind == LEFT ? -actor.pos.x : actor.pos.x;
                if (slam && past > 0.6f && past < 2.2f) {
                    stage.release(actor);
                    f.particle("HEART", actor.pos.x, 2.3f, actor.pos.z, 4, 0.4f);
                }
            }
        }
        if (t % 4 == 0 && left > 0 && left <= 14) {
            if (slam) f.warn(new Hit.Rect(kind == LEFT ? 5 : -5, 0, 5.3f, 9.5f, 0, 0, 3), 0xFF55AA);
        }
        if (t >= stage.warn()) {
            for (Hit hit : dangers.at(t)) {
                f.hit(hit);
                if (hit instanceof Hit.Ring wave && t % 2 == 0) {
                    boolean high = wave.yMin() > 1;
                    for (int n = -20; n <= 20; n++) {
                        double angle = Math.PI + n * 0.075;
                        float x = sin(angle) * wave.radius(), z = 11 + cos(angle) * wave.radius();
                        if (Math.hypot(x, z) <= YARD) {
                            f.dust(high ? 0xC040FF : 0x40E060, x, high ? 2.0f : 0.3f, z, 2, 0.15f, 1.8f);
                        }
                    }
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearsal.coach(t, me, leash(t));
    }
}
