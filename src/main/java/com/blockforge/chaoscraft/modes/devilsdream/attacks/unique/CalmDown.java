package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A great heart on a post, with arms that sweep round it. It beats to your feet: run and the arms
 * run with you. The only way out is to keep walking, calmly, and to turn when it turns.
 */
final class CalmDown extends Omen {
    private static final float CZ = 4.5f;
    private static final float INNER = 1.4f;
    private static final float OUTER = 7;

    private final Set<UUID> ran = new HashSet<>();
    private Bone post, heart;
    private Bone[] beams;
    private int arms, active, first;
    private float speed, angle, way = 1, panic;
    private int[] turns;
    private int turned, turnAt = -100;

    @Override
    protected void build() {
        arms = count("arms");
        active = Math.max(100, ticks(stage.option("active-ticks")));
        speed = 0.028f * stage.option("turn-speed") * pace();
        first = Math.max(stage.warn(), 20);
        // The first gap between two arms is where the players stand
        angle = PI + PI / arms;
        int reversals = count("reversals");
        turns = new int[reversals];
        for (int i = 0; i < reversals; i++) {
            turns[i] = first + Math.round(active * (i + 1f) / (reversals + 1)) + stage.random.nextInt(9) - 4;
        }
        way = stage.random.nextBoolean() ? 1 : -1;
        hold(Fence.ring(0, CZ, INNER, OUTER));

        post = bone();
        box(post, "crimson_stem", 0, 1.6f, 0, 1.0f, 3.2f, 1.0f);
        disc(post, "nether_wart_block", 1.3f, 0.25f, 0.1f, 4);
        heart = bone();
        orb(heart, "redstone_block", -0.42f, 0.35f, 0, 0.6f);
        orb(heart, "redstone_block", 0.42f, 0.35f, 0, 0.6f);
        box(heart, "red_concrete", 0, -0.15f, 0, 1.0f, 1.0f, 0.9f);
        box(heart, "red_concrete", 0, -0.6f, 0, 0.5f, 0.5f, 0.6f);
        beams = bones(arms);
        for (Bone beam : beams) {
            box(beam, "crimson_hyphae", 0, 0.9f, 0.5f, 0.45f, 0.45f, 1);
            box(beam, "red_stained_glass", 0, 1.55f, 0.5f, 0.18f, 0.9f, 1);
            box(beam, "red_stained_glass", 0, 0.3f, 0.5f, 0.18f, 0.7f, 1);
        }
    }

    @Override
    public int duration() {
        return first + active + 30;
    }

    private Hit.Lane arm(float at) {
        return new Hit.Lane(sin(at) * 0.6f, CZ + cos(at) * 0.6f, sin(at) * (OUTER + 0.6f), CZ + cos(at) * (OUTER + 0.6f),
                0.6f, 0, 2.6f);
    }

    /** How fast the arms turn at a tick, with a sign: they slow to nothing to turn about. */
    private float rate(int t) {
        float direction = way;
        for (int turn : turns) {
            float p = (t - turn) / 24f;
            if (p >= 1) direction = -direction;
            else if (p > -1) direction *= -p;
        }
        float fear = 1 + 0.05f * Math.min(4, fear().of(stage.target));
        return direction * speed * (1 + panic * 1.1f) * fear;
    }

    @Override
    protected void step(int t, Frame f) {
        boolean running = false;
        for (Actor actor : stage.actors) {
            if (Math.hypot(actor.velocity.x, actor.velocity.z) <= 0.25) continue;
            running = true;
            if (t >= first && t < first + active) ran.add(actor.id);
        }
        panic = running ? Math.min(1, panic + 0.08f) : Math.max(0, panic - 0.05f);
        boolean live = t >= first && t < first + active;
        if (live) {
            angle += rate(t);
            for (int i = 0; i < arms; i++) f.hit(arm(angle + TAU * i / arms));
        }
        for (int turn : turns) {
            if (t == turn - 34) {
                turnAt = t;
                f.notice("It turns...", 0xFF8040);
                f.sound("entity.warden.listening", 0, 2, CZ, 4f, 1.2f);
            }
        }
        // Only those who never once ran come away calmer
        if (t == first + active) {
            for (Actor actor : stage.actors) if (!ran.contains(actor.id)) fear().soothe(actor);
            f.notice("Calm", 0x80FF80);
        }
        scene(t, f, live);
    }

    private void scene(int t, Frame f, boolean live) {
        float rise = smooth(t / 24f);
        put(f, post, 0, -3.4f * (1 - rise), CZ);
        int beat = panic > 0.4f ? 9 : 22;
        float pulse = t % beat < 4 ? 1.3f : 1;
        put(f, heart, 0, 4.2f - 5 * (1 - rise), CZ).scale(pulse).rotY(sin(t * 0.03f) * 0.3f);
        if (t % beat == 0 && t < first + active) f.sound("entity.warden.heartbeat", 0, 3, CZ, 3f, panic > 0.4f ? 1.5f : 0.9f);
        for (int i = 0; i < arms; i++) {
            float a = angle + TAU * i / arms;
            Frame.State beam = put(f, beams[i], sin(a) * 0.5f, live ? 0 : 2.6f * (1 - smooth(t / (float) first)),
                    CZ + cos(a) * 0.5f).rotY(a).scale(1, 1, (OUTER + 0.1f) * rise);
            if (t >= first + active) beam.hide();
        }
        if (t < first && t % 4 == 0) {
            for (int i = 0; i < arms; i++) f.warn(arm(angle + TAU * i / arms), 0xFF4030);
        }
        // A thread of sparks ahead of each arm, showing which way it is going
        if (live && t % 3 == 0) {
            float ahead = Math.signum(rate(t + 20)) * 0.25f;
            for (int i = 0; i < arms; i++) {
                float a = angle + TAU * i / arms + ahead;
                for (float r = 2; r <= OUTER; r += 1.6f) f.dust(0xFF6050, sin(a) * r, 0.2f, CZ + cos(a) * r, 1, 0, 1.4f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= first + active) return Coach.NONE;
        float mine = (float) Math.atan2(me.pos.x, me.pos.z - CZ);
        // Where the arms will be shortly, and the middle of the gap that is about to hold me
        float soon = angle;
        for (int k = 1; k <= 8; k++) {
            if (t + k >= first && t + k < first + active) soon += rate(t + k);
        }
        float spacing = TAU / arms;
        float into = (mine - angle) % spacing;
        if (into < 0) into += spacing;
        float wanted = mine - into + (soon - angle) + spacing * 0.5f;
        float to = mine + Math.max(-0.5f, Math.min(0.5f, wrap(wanted - mine)));
        return Coach.go(sin(to) * 2.6f, CZ + cos(to) * 2.6f, "Walk with it. Don't run");
    }
}
