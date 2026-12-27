package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * An owl that has never once blinked. It swoops the length of the yard, beats a gale at your head,
 * opens its third eye and hops on you talons first. Punch the eyeballs it lobs back into it until it
 * can no longer keep that eye open. Times match the cc_dd_unblinking_owl model's animations.
 */
final class UnblinkingOwl extends NightBoss {
    private Bone[] ripple;
    private Bone eye;

    private Tasks.Volley volley;
    private int sent, landAt = -1000;
    private float landX, landZ;
    private boolean turned;

    private int count() {
        return Math.round(stage.option("returns"));
    }

    @Override
    public String model() {
        return "cc_dd_unblinking_owl";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("swoop", 1.2f, 3.0f), new Move("gale", 1.2f, 3.0f),
                new Move("glare", 1.4f, 3.2f), new Move("talons", 1.4f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 6 + 3.2f * count();
    }

    @Override
    protected String task() {
        return "Punch its eyes back at it, " + count() + " times!";
    }

    @Override
    protected String voice() {
        return "entity.phantom.swoop";
    }

    @Override
    protected void blocks() {
        ripple = wave(40, "stripped_warped_hyphae", "ochre_froglight", 0.34f, 0.3f);
        eye = bone();
        Dream.eyeball(eye, 0.55f, "shroomlight");
        Dream.box(eye, "red_concrete", 0, 0.3f, 0.45f, 0.14f, 0.14f, 0.4f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "swoop" -> beside(6.5f);
            case "talons" -> beside(6.5f);
            default -> beside(5);
        };
    }

    @Override
    protected void aim(Act act) {
        if (!act.kind.equals("talons")) return;
        float[] land = within(act.aim.x, act.aim.z, YARD - 2);
        act.aim.set(land[0], 0, land[1]);
    }

    /** Where its swoop ends. */
    private Vector3f end(Act act) {
        Vector3f far = ahead(act.origin, act.yaw, 10);
        float[] in = within(far.x, far.z, YARD - 1);
        return new Vector3f(in[0], 0, in[1]);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "swoop" -> {
                if (during(act, t, 1.25f, 1.55f)) hits.add(strip(o, act.yaw, 0, 11, 2.4f * size, 0, 3));
            }
            case "gale" -> {
                for (int i = 0; i < 3; i++) {
                    if (during(act, t, 1.2f + 0.5f * i, 1.35f + 0.5f * i)) {
                        hits.add(wedge(o, act.yaw, 0.9f, 0, 9 * size, 1.55f, 2.7f));
                    }
                }
            }
            case "glare" -> {
                if (u >= 1.4f && u < 2.6f) hits.add(new Hit.Stare(o.x, o.z, 0, 0, YARD + 3));
            }
            case "talons" -> {
                if (during(act, t, 1.4f, 1.6f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 2.4f * size, 0, 3));
                if (u >= 1.8f && u < 2.5f) {
                    hits.add(new Hit.Ring(act.aim.x, act.aim.z, 2.6f + (u - 1.8f) * 8, 0.45f, 0, 0.6f));
                }
            }
            case "job" -> {
                if (t >= landAt && t < landAt + 3) hits.add(new Hit.Circle(landX, landZ, 1.1f, 0, 2.5f));
                int p = jobTick(act, t) % ticks(62);
                if (p < ticks(30)) hits.add(new Hit.Ring(0, 0, 1.5f + p * 0.38f * speed, 0.45f, 0, 0.6f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "swoop" -> {
                Vector3f far = end(act);
                if (u < 2.0f) {
                    float k = smooth(clamp01((u - 1.2f) / 0.4f));
                    pos.set(lerp(o.x, far.x, k), 0, lerp(o.z, far.z, k));
                } else {
                    // Back where it came from, well over your head
                    float k = clamp01((u - 2.0f) / 0.8f);
                    pos.set(lerp(far.x, o.x, smooth(k)), 0, lerp(far.z, o.z, smooth(k)));
                    height = sin(k * PI) * 3;
                }
                if (moment(act, t, 0.5f)) f.sound("entity.phantom.flap", o.x, 3, o.z, 4, 0.5f);
                if (moment(act, t, 1.2f)) f.sound("entity.phantom.swoop", o.x, 2, o.z, 4, 0.6f);
                if (u >= 1.2f && u < 1.7f) f.particle("WHITE_ASH", pos.x, 1, pos.z, 16, 0.8f);
            }
            case "gale" -> {
                for (int i = 0; i < 3; i++) {
                    if (!moment(act, t, 1.2f + 0.5f * i)) continue;
                    f.sound("entity.breeze.shoot", o.x, 2, o.z, 4, 0.5f);
                    for (float r = 2; r <= 9; r += 1.4f) {
                        for (float a = -0.75f; a <= 0.75f; a += 0.5f) {
                            f.particle("CLOUD", o.x + sin(act.yaw + a) * r, 2.1f, o.z + cos(act.yaw + a) * r, 1, 0.3f);
                        }
                    }
                }
                if (u >= 1.2f && u < 2.35f) {
                    for (Actor actor : stage.actors) {
                        float dx = actor.pos.x - o.x, dz = actor.pos.z - o.z;
                        float d = (float) Math.hypot(dx, dz);
                        if (d > 0.5f && d < 9 && Math.abs(wrap((float) Math.atan2(dx, dz) - act.yaw)) < 0.9f
                                && Math.hypot(actor.pos.x, actor.pos.z) < YARD - 1.5f) {
                            f.push(actor.pos.x, actor.pos.z, 0.3f, dx / d * 0.03f, 0, dz / d * 0.03f);
                        }
                    }
                }
            }
            case "glare" -> {
                if (moment(act, t, 0.4f)) f.notice("Its third eye opens: look away!", 0xFFB030);
                if (moment(act, t, 0.5f)) f.sound("entity.evoker.cast_spell", o.x, 4, o.z, 4, 0.6f);
                if (moment(act, t, 1.4f)) f.sound("entity.warden.sonic_charge", o.x, 4, o.z, 4, 1.4f);
                if (u >= 1.0f && u < 2.6f && t % 3 == 0) f.particle("END_ROD", o.x, 4, o.z, 14, 0.7f);
            }
            case "talons" -> {
                float k = clamp01((u - 0.9f) / 0.5f);
                pos.set(lerp(o.x, act.aim.x, smooth(k)), 0, lerp(o.z, act.aim.z, smooth(k)));
                height = sin(k * PI) * 4;
                if (moment(act, t, 0.9f)) f.sound("entity.phantom.flap", o.x, 3, o.z, 4, 0.6f);
                if (moment(act, t, 1.4f)) {
                    f.sound("item.mace.smash_ground", pos.x, 0, pos.z, 3, 0.8f);
                    f.particle("EXPLOSION", pos.x, 0.4f, pos.z, 4, 1.4f);
                    f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 24, 1.4f);
                }
                if (u >= 1.8f && u < 2.5f) arc(f, ripple, act.aim.x, act.aim.z, 2.6f + (u - 1.8f) * 8, 0, TAU, 0.15f);
            }
            default -> {
            }
        }
    }

    // ---- the eyes ----

    @Override
    protected void begin(Act act, Frame f) {
        sent = 0;
        landAt = -1000;
        turned = false;
        lob(t(act));
    }

    private int t(Act act) {
        return Math.max(now, act.go);
    }

    /** The next eye, from its brow to a spot on your side of the yard. */
    private void lob(int t) {
        float a = (float) Math.atan2(stage.target.pos.x, stage.target.pos.z) + roll(-1.2f, 1.2f);
        float r = roll(4.5f, 7);
        landX = sin(a) * r;
        landZ = cos(a) * r;
        Vector3f brow = ahead(pos, yaw, 1.4f);
        int first = t + ticks(12), flight = Math.max(10, ticks(44));
        volley = new Tasks.Volley(brow.x, 4.2f, brow.z, landX, landZ, first, flight, ticks(200));
        landAt = first + flight;
        replan();
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (turned) {
            turned = false;
            f.sound("entity.player.attack.sweep", stage.target.pos.x, 2, stage.target.pos.z, 3, 1.4f);
            landAt = -1000;
            replan();
        }
        boolean landed = volley.update(f, t);
        if (volley.returned() > 0) {
            sent++;
            f.sound("entity.generic.explode", pos.x, 4, pos.z, 3, 1.5f);
            f.particle("END_ROD", pos.x, 4, pos.z, 40, 1);
            f.notice(sent < count() ? "Right in the eye!" : "It can't keep that eye open!", 0xFFE080);
            if (sent < count()) lob(t);
            else volley = null;
        } else if (landed) {
            f.sound("block.glass.break", landX, 0, landZ, 3, 0.6f);
            f.particle("WITCH", landX, 0.5f, landZ, 30, 0.8f);
            lob(t);
        }
        if (volley != null && volley.flying(t)) {
            float[] at = volley.at(t);
            on(f, eye, at[0], at[1], at[2]).rotY(t * 0.3f).rotX(t * 0.2f);
            if (t % 2 == 0) f.particle("WITCH", at[0], at[1], at[2], 3, 0.2f);
        }
        if (jobTick(act, t) >= 0) {
            int p = jobTick(act, t) % ticks(62);
            if (p == 0) f.sound("entity.phantom.flap", 0, 2, 0, 3, 0.5f);
            if (p < ticks(30)) arc(f, ripple, 0, 0, 1.5f + p * 0.38f * speed, 0, TAU, 0.15f);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (volley != null && id.equals(Tasks.Volley.ID) && volley.strike(now)) turned = true;
    }

    @Override
    protected boolean done() {
        return sent >= count();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return volley == null ? Coach.NONE : volley.coach(me, t, "Punch the eye back!");
    }
}
