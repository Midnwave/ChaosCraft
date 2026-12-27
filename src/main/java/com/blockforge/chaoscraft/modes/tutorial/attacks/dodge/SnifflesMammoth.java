package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Sniffles, a mammoth with a dreadful cold. It sneezes a great cone that blows you over (step aside),
 * swings its trunk round at head height (sneak) and stamps rings out (jump). Its lesson: it needs
 * looking after. Carry it its remedies, one at a time, while it sneezes puddles about. Times match the
 * cc_tu_poorly_mammoth model's animations.
 */
public class SnifflesMammoth extends ClassBoss {
    private static final String[] NAMES = {"the hot water bottle", "the tissues", "the soup"};
    /** Where it sits to be nursed, and where the remedies are to go. */
    private static final float SIT_AT = 3.2f;

    private Bone[] first, second;
    private final Bone[] remedies = new Bone[3];
    private Bone tray;

    private Tasks.Carry carry;
    private final List<float[]> sneezes = new ArrayList<>();
    private int brought, nextAt, nextSneeze, waveAt;

    @Override
    public String model() {
        return "cc_tu_poorly_mammoth";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("sneeze", 1.4f, 2.6f), new Move("trunk", 1.2f, 2.6f), new Move("stomp", 1.2f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 15.5f;
    }

    @Override
    protected String task() {
        return "Sniffles is poorly: carry each remedy over to it!";
    }

    @Override
    protected void blocks() {
        first = waveBones("brown_wool");
        second = waveBones("brown_wool");
        Bone bottle = remedies[0] = bone();
        bottle.add(Props.box("red_wool", 0, 0.55f, 0, 0.8f, 0.9f, 0.35f));
        bottle.add(Props.box("red_wool", 0, 1.1f, 0, 0.3f, 0.24f, 0.3f));
        bottle.add(Props.box("iron_block", 0, 1.3f, 0, 0.24f, 0.16f, 0.24f));
        bottle.add(Props.box("white_wool", 0, 0.55f, 0.19f, 0.4f, 0.4f, 0.04f));
        Bone tissues = remedies[1] = bone();
        tissues.add(Props.box("light_blue_concrete", 0, 0.45f, 0, 1.0f, 0.6f, 0.7f));
        tissues.add(Props.box("white_wool", 0, 0.9f, 0, 0.36f, 0.4f, 0.1f).rotZ(0.3));
        tissues.add(Props.box("white_wool", 0.12f, 0.86f, 0, 0.3f, 0.34f, 0.12f).rotZ(-0.4));
        Bone soup = remedies[2] = bone();
        soup.add(Props.box("white_concrete", 0, 0.55f, 0, 0.8f, 0.75f, 0.8f));
        soup.add(Props.box("orange_concrete", 0, 0.95f, 0, 0.66f, 0.08f, 0.66f));
        soup.add(Props.box("white_concrete", 0.52f, 0.6f, 0, 0.16f, 0.4f, 0.16f));
        tray = bone();
        tray.add(Props.box("lime_wool", 0, 0.04f, 0, 1.8f, 0.06f, 1.8f));
        tray.add(Props.box("white_wool", 0, 0.08f, 0, 0.9f, 0.06f, 0.24f));
        tray.add(Props.box("white_wool", 0, 0.08f, 0, 0.24f, 0.06f, 0.9f));
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "trunk" -> beside(3.5f);
            case "stomp" -> beside(4);
            case "job" -> new Vector3f(0, 0, SIT_AT);
            default -> beside(6);
        };
    }

    /** How far round the trunk has swung, in the model's degrees. */
    private static float swung(float u) {
        float[][] keys = {{1.2f, -100}, {1.35f, -70}, {1.5f, 0}, {1.65f, 70}, {1.8f, 100}};
        float value = keys[0][1];
        for (int i = 1; i < keys.length; i++) {
            if (u <= keys[i - 1][0]) break;
            value = lerp(keys[i - 1][1], keys[i][1], clamp01((u - keys[i - 1][0]) / (keys[i][0] - keys[i - 1][0])));
        }
        return value;
    }

    private float trunk(Act act, float u) {
        return act.yaw - (float) Math.toRadians(swung(u));
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "sneeze" -> {
                if (during(act, t, 1.4f, 1.6f)) hits.add(wedge(o, act.yaw, 0.5f, 0, 9 * size, 0, 2.4f));
            }
            case "trunk" -> {
                if (u < 1.2f || u > 1.8f) return;
                hits.add(sweep(o, trunk(act, u - speed / 20), trunk(act, u), 1.5f, 4.6f * size, 1.55f, 2.4f));
            }
            case "stomp" -> {
                wave(hits, o.x, o.z, u, 1.2f, 2.2f, 2.2f);
                wave(hits, o.x, o.z, u, 2.0f, 3.0f, 2.2f);
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "sneeze" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.sniffer.sniffing", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 0.9f)) f.sound("entity.sniffer.sniffing", pos.x, 3, pos.z, 3f, 0.9f);
                if (moment(act, t, 1.4f)) {
                    f.sound("entity.panda.sneeze", pos.x, 3, pos.z, 4f, 0.5f);
                    for (float d = 3; d < 9; d += 1.2f) {
                        Vector3f at = ahead(act.origin, act.yaw, d);
                        f.particle("SNEEZE", at.x, 1.4f, at.z, 16, d * 0.22f);
                        f.particle("CLOUD", at.x, 1.2f, at.z, 6, d * 0.2f);
                    }
                    blow(act, f);
                }
            }
            case "trunk" -> {
                if (moment(act, t, 1.2f)) f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 3f, 0.5f);
                if (u >= 1.2f && u <= 1.8f) {
                    Vector3f tip = ahead(act.origin, trunk(act, u), 4f);
                    f.particle("SWEEP_ATTACK", tip.x, 2f, tip.z, 1, 0.2f);
                }
            }
            case "stomp" -> {
                if (moment(act, t, 1.2f) || moment(act, t, 2.0f)) {
                    f.sound("block.wool.fall", pos.x, 0, pos.z, 3f, 0.5f);
                    f.sound("item.mace.smash_ground", pos.x, 0, pos.z, 2f, 0.8f);
                    f.particle("CLOUD", pos.x, 0.2f, pos.z, 20, 2f);
                }
            }
            default -> {
            }
        }
    }

    /** The sneeze bowls over whoever it caught. */
    private void blow(Act act, Frame f) {
        Hit.Sector cone = wedge(act.origin, act.yaw, 0.5f, 0, 9 * size, 0, 2.4f);
        for (Actor actor : stage.actors) {
            if (!HitMath.touches(cone, null, actor, List.of())) continue;
            f.push(actor.pos.x, actor.pos.z, 0.2f, sin(act.yaw) * 0.6f, 0.25f, cos(act.yaw) * 0.6f);
        }
    }

    // ---- the lesson: nursing ----

    @Override
    protected void begin(Act act, Frame f) {
        brought = 0;
        carry = null;
        sneezes.clear();
        nextAt = now + 4;
        nextSneeze = now + Math.max(stage.warn(), 40) + 8;
        waveAt = -1000;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        yaw = (float) Math.PI;
        if (carry == null && t >= nextAt) {
            Vector3f from = somewhere(6.5f, 8.5f, 4.5f);
            // Never behind the mammoth, where it cannot be seen
            if (from.z > 3) from.z = -from.z;
            carry = new Tasks.Carry(from.x, from.z, 0, 0);
            f.sound("entity.item.pickup", from.x, 1, from.z, 2f, 0.7f);
            f.particle("END_ROD", from.x, 1, from.z, 12, 0.5f);
        }
        if (carry != null) {
            boolean held = carry.held();
            carry.update(stage.actors);
            if (!held && carry.held()) f.sound("entity.item.pickup", carry.x(), 1, carry.z(), 2f, 1.2f);
            if (carry.delivered()) {
                brought++;
                f.sound("entity.generic.drink", 0, 2, 0, 3f, 0.8f);
                f.particle("HEART", pos.x, 4.5f, pos.z - 1.5f, 10, 1.2f);
                carry = null;
                nextAt = t + 6;
            }
        }
        int fall = Math.max(36, lead());
        if (t >= nextSneeze && t + fall + 4 < failAt(act)) {
            sneezes.add(new float[]{t + fall, stage.target.pos.x, stage.target.pos.z});
            // Every third one is a stamp instead of a sneeze
            if (sneezes.size() % 3 == 0) waveAt = t + fall;
            nextSneeze = t + Math.round(50 / speed);
            replan();
        }
        for (float[] sneeze : sneezes) {
            if (t == (int) sneeze[0]) {
                f.sound("entity.panda.sneeze", sneeze[1], 0, sneeze[2], 2f, 1.1f);
                f.particle("SNEEZE", sneeze[1], 0.5f, sneeze[2], 40, 0.8f);
            }
        }
        if (waveAt > 0 && t == waveAt - ticks(1.2f)) animate("stomp", t);
        if (waveAt > 0 && t == waveAt + 14) animate(null, 0);
    }

    @Override
    protected boolean done() {
        return brought >= Math.round(stage.option("remedies"));
    }

    @Override
    protected void jobHazards(Act act, int t, List<Hit> hits) {
        for (float[] sneeze : sneezes) {
            if (t >= sneeze[0] && t < sneeze[0] + 3) {
                hits.add(new Hit.Circle(sneeze[1], sneeze[2], 1.4f, 0, 2.4f));
            }
        }
        wave(hits, 0, SIT_AT, (t - waveAt) * speed / 20f, 0, 1.0f, 2.2f);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (carry == null) return Coach.NONE;
        return carry.coach(me, "Fetch the remedy!", "Take it to Sniffles!");
    }

    // ---- what is shown ----

    @Override
    protected void footprint(Act act, int t, List<Hit> out) {
        float u = seconds(act, t);
        Vector3f o = act.origin;
        switch (act.kind) {
            case "sneeze" -> {
                if (u < 1.6f) out.add(wedge(o, act.yaw, 0.5f, 2.0f, 9 * size, 0, 2.4f));
            }
            case "trunk" -> {
                if (u < 1.8f) {
                    out.add(wedge(o, act.yaw, (float) Math.toRadians(100), 1.5f, 4.6f * size, 1.55f, 2.4f));
                }
            }
            case "stomp" -> {
                if (u < 2.0f) out.add(new Hit.Circle(o.x, o.z, 2.2f, 0, 0.55f));
            }
            case "job" -> {
                for (float[] sneeze : sneezes) {
                    if (t < sneeze[0] + 3) out.add(new Hit.Circle(sneeze[1], sneeze[2], 1.4f, 0, 2.4f));
                }
                if (t < waveAt) out.add(new Hit.Circle(0, SIT_AT, 2.2f, 0, 0.55f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean lesson = act.kind.equals("job") && t >= act.go && t < failAt(act) && !finished(act);
        if (act.kind.equals("stomp") && act.set) {
            waveBlocks(f, first, act.origin.x, act.origin.z, u, 1.2f, 2.2f, 2.2f);
            waveBlocks(f, second, act.origin.x, act.origin.z, u, 2.0f, 3.0f, 2.2f);
        } else {
            waveBlocks(f, first, 0, SIT_AT, lesson ? (t - waveAt) * speed / 20f : -99, 0, 1.0f, 2.2f);
            waveBlocks(f, second, 0, 0, -99, 0, 0, 0);
        }
        if (lesson) f.bone(tray).at(0, 0, 0);
        else f.bone(tray).hide();
        for (int i = 0; i < 3; i++) {
            if (!lesson || carry == null || i != brought % 3) {
                f.bone(remedies[i]).hide();
                continue;
            }
            float high = carry.held() ? 2.3f : 0.25f + 0.15f * sin(t * 0.15);
            f.bone(remedies[i]).at(carry.x(), high, carry.z()).rotY(t * 0.05);
            if (!carry.held() && t % 6 == 0) f.particle("END_ROD", carry.x(), 1.8f, carry.z(), 2, 0.2f);
        }
        if (lesson && carry != null && t % 30 == 0) f.notice("Fetch " + NAMES[brought % 3] + "!", 0xFFFFFF);
    }
}
