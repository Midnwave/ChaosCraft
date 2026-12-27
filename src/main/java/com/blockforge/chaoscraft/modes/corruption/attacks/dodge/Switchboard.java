package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A telephone exchange that runs itself. It hammers crossed lines down across the floor and then between them,
 * rings two ripples through the yard and picks you out, and lashes its cords wide then hugs them in. Its job:
 * it flashes its lamps in an order. Punch the three floor jacks in that order, a longer one each round.
 * Times match the cc_co_switchboard model's animations.
 */
public class Switchboard extends Strain {
    private static final float AT = 4.8f, LINE = 3.2f, INNER = 3.2f;
    private static final String[] COLOURS = {"r", "g", "b"};
    private static final String[] NAMES = {"red", "green", "blue"};
    private static final int[] DUST = {0xFF3030, 0x30FF60, 0x4080FF};

    private final Bone[] jacks = new Bone[3], lamps = new Bone[3];
    private final List<Integer> order = new ArrayList<>();
    private final float[] angle = new float[3];
    private final int[] rested = new int[3];
    /** When the showing of this order starts, and how far through punching it back we are. */
    private int showAt, index, round, nextLane, lit = -1, litUntil, wrongAt = -1;
    private boolean asked;
    private Actor wrong;

    @Override
    public String model() {
        return "cc_co_switchboard";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("lines", 1.4f, 3.2f), new Move("ring", 1.2f, 2.8f), new Move("coil", 1.4f, 3.2f));
    }

    private int rounds() {
        return Math.round(stage.option("rounds"));
    }

    @Override
    protected float jobSeconds() {
        return rounds() > 2 ? 22 : 16;
    }

    @Override
    protected String task() {
        return "Watch its lamps, then punch the jacks in that order!";
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "lines", "ring" -> beside(6);
            case "coil" -> beside(5);
            default -> super.spot(act);
        };
    }

    @Override
    protected void dress() {
        String[] solid = {"red_concrete", "lime_concrete", "blue_concrete"};
        String[] glow = {"red_glazed_terracotta", "verdant_froglight", "sea_lantern"};
        for (int i = 0; i < 3; i++) {
            jacks[i] = bone();
            jacks[i].add(Glitch.box("polished_blackstone", 0, 0.12f, 0, 1.3f, 0.24f, 1.3f));
            jacks[i].add(Glitch.box("iron_block", 0, 0.5f, 0, 0.3f, 0.6f, 0.3f));
            jacks[i].add(Glitch.box(solid[i], 0, 1.05f, 0, 0.7f, 0.6f, 0.7f));
            jacks[i].add(Glitch.box("black_concrete", 0, 1.38f, 0, 0.24f, 0.1f, 0.24f));
            lamps[i] = bone();
            lamps[i].add(Glitch.box(glow[i], 0, 1.05f, 0, 0.85f, 0.75f, 0.85f).glow(DUST[i]));
            Glitch.hoop(lamps[i], solid[i], 1.0f, 10, 0.16f, 0.12f);
        }
    }

    // ---- moves ----

    @Override
    protected void plot(Act act) {
        Vector3f here = act.origin;
        float far = (float) Math.hypot(act.aim.x - here.x, act.aim.z - here.z);
        switch (act.kind) {
            case "lines" -> {
                List<Hit> first = new ArrayList<>(), second = new ArrayList<>();
                for (int i = -2; i <= 2; i++) first.add(line(here, act.yaw, far + i * LINE));
                for (int i = -2; i <= 1; i++) second.add(line(here, act.yaw, far + (i + 0.5f) * LINE));
                strike(act, 1.4f, 1.55f, first.toArray(new Hit[0]));
                later(act, 2.2f, 2.35f, 1.55f, second.toArray(new Hit[0]));
            }
            case "ring" -> {
                roll(act, 1.2f, here.x, here.z, 1.5f, 12, 9);
                // A whole jump apart, even at the fastest speed
                roll(when(act, 2.2f), here.x, here.z, 1.5f, 12, 9);
                later(act, 2.6f, 2.75f, 1.2f, circle(act.aim, 2.4f * size));
            }
            case "coil" -> {
                strike(act, 1.4f, 1.55f, new Hit.Sector(here.x, here.z, INNER, 8.5f * size, (float) -Math.PI,
                        (float) Math.PI, 0, FULL));
                later(act, 2.3f, 2.45f, 1.55f, circle(here, INNER));
            }
            default -> {
            }
        }
    }

    /** A line right across the floor, so far ahead of where it stands. */
    private static Hit line(Vector3f from, float facing, float ahead) {
        Vector3f a = local(from, facing, -12, ahead), b = local(from, facing, 12, ahead);
        return new Hit.Lane(a.x, a.z, b.x, b.z, 1.2f, 0, FULL);
    }

    @Override
    protected void perform(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "lines" -> {
                if (moment(act, t, 0.5f)) f.sound("block.note_block.cow_bell", pos.x, 4, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.4f) || moment(act, t, 2.2f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 1.5f, 1.3f);
                    f.sound("entity.lightning_bolt.impact", act.aim.x, 0, act.aim.z, 2f, 2f);
                    for (Hit hit : at(t)) {
                        if (!(hit instanceof Hit.Lane l)) continue;
                        for (float k = 0.1f; k <= 0.9f; k += 0.1f) {
                            f.particle("ELECTRIC_SPARK", lerp(l.x1(), l.x2(), k), 0.4f, lerp(l.z1(), l.z2(), k), 3,
                                    0.2f);
                        }
                    }
                }
            }
            case "ring" -> {
                if (u >= 0.5f && u <= 2.3f && t % 3 == 0) {
                    f.sound("block.note_block.bell", pos.x, 4, pos.z, 3f, t % 6 == 0 ? 1.6f : 1.3f);
                    f.particle("NOTE", pos.x, 5, pos.z, 4, 1);
                }
                if (moment(act, t, 2.36f)) f.sound("block.note_block.pling", act.aim.x, 1, act.aim.z, 3f, 0.5f);
                if (moment(act, t, 2.6f)) {
                    f.sound("entity.generic.explode", act.aim.x, 0, act.aim.z, 1.5f, 1.6f);
                    f.particle("ELECTRIC_SPARK", act.aim.x, 0.6f, act.aim.z, 40, 1.2f);
                }
            }
            case "coil" -> {
                if (moment(act, t, 0.4f)) f.sound("block.tripwire.attach", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.4f)) {
                    f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.5f);
                    f.sound("entity.fishing_bobber.throw", pos.x, 2, pos.z, 3f, 0.5f);
                    puff(f, "SWEEP_ATTACK", pos.x, pos.z, 6, 20);
                }
                if (moment(act, t, 2.3f)) {
                    f.sound("item.crossbow.quick_charge_3", pos.x, 2, pos.z, 3f, 0.6f);
                    puff(f, "CRIT", pos.x, pos.z, 2.4f, 14);
                }
            }
            default -> {
            }
        }
    }

    // ---- the lamps ----

    private int beat() {
        return Math.max(9, ticks(0.7f));
    }

    private int asking() {
        return showAt + order.size() * beat() + 4;
    }

    /** Makes up the order for this round, never the same lamp twice running. */
    private void deal(int t) {
        order.clear();
        for (int i = 0; i < 2 + round; i++) {
            int colour = stage.random.nextInt(3);
            if (i > 0 && colour == order.get(i - 1)) colour = (colour + 1 + stage.random.nextInt(2)) % 3;
            order.add(colour);
        }
        show(t);
    }

    private void show(int t) {
        showAt = t;
        index = 0;
        asked = false;
    }

    @Override
    protected void begin(Act act, Frame f) {
        float base = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < 3; i++) {
            angle[i] = base + i * 2.0944f;
            rested[i] = -20;
            f.particle("ELECTRIC_SPARK", sin(angle[i]) * AT, 1, cos(angle[i]) * AT, 20, 0.6f);
        }
        round = 0;
        lit = -1;
        wrongAt = -1;
        wrong = null;
        nextLane = now + ticks(3.5f);
        deal(now + ticks(1.0f));
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (wrong != null) {
            infect(f, wrong);
            f.notice("Wrong number! Watch again.", 0xFF4040);
            f.sound("block.note_block.didgeridoo", pos.x, 3, pos.z, 3f, 0.5f);
            wrong = null;
            show(t + ticks(1.0f));
        }
        if (round >= rounds()) return;
        int step = t >= showAt ? (t - showAt) / beat() : -1;
        if (step >= 0 && step < order.size() && (t - showAt) % beat() == 0) {
            int colour = order.get(step);
            animate("flash_" + COLOURS[colour], t);
            lit = colour;
            litUntil = t + beat() - 3;
            float x = sin(angle[colour]) * AT, z = cos(angle[colour]) * AT;
            f.sound("block.note_block.bit", pos.x, 4, pos.z, 3f, 0.7f + 0.4f * colour);
            f.dust(DUST[colour], pos.x, 4.8f, pos.z, 20, 0.7f, 1.8f);
            f.dust(DUST[colour], x, 1.6f, z, 16, 0.4f, 1.4f);
        }
        if (!asked && t >= asking() - 4) {
            animate(null, 0);
        }
        if (!asked && t >= asking()) {
            asked = true;
            f.notice("Your turn: " + order.size() + " jacks, same order", 0xFFD84A);
        }
        if (t >= nextLane && t + lead() + 6 < failAt(act)) {
            Actor who = stage.actors.get(stage.random.nextInt(stage.actors.size()));
            float way = (float) Math.atan2(who.pos.x, who.pos.z);
            Hit.Lane strikeAt = strip(new Vector3f(), way, 0, YARD, 1.2f);
            plan(t + lead(), 3, strikeAt);
            mark(t, t + lead(), strikeAt);
            f.sound("block.tripwire.click_on", pos.x, 2, pos.z, 3f, 0.6f);
            nextLane = t + Math.max(lead() + 16, ticks(3.5f));
        }
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Lane l) {
                for (float k = 0; k <= 1; k += 0.08f) {
                    f.particle("ELECTRIC_SPARK", lerp(l.x1(), l.x2(), k), 0.5f, lerp(l.z1(), l.z2(), k), 4, 0.25f);
                }
            }
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!asked || round >= rounds() || wrong != null || index >= order.size()) return;
        for (int i = 0; i < 3; i++) {
            if (!id.equals("jack" + i) || now - rested[i] < 8) continue;
            rested[i] = now;
            lit = i;
            litUntil = now + 6;
            if (order.get(index) != i) {
                wrong = by;
                wrongAt = now;
                asked = false;
                return;
            }
            index++;
            if (index >= order.size()) {
                round++;
                asked = false;
                for (Actor actor : stage.actors) stage.release(actor);
                if (round < rounds()) deal(now + ticks(1.2f));
            }
        }
    }

    @Override
    protected boolean done() {
        return round >= rounds();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (!asked || index >= order.size()) {
            // Wait in the middle ground, level with the jack it is likeliest to want
            float a = angle[0] + 1.0472f;
            return Coach.go(sin(a) * 3, cos(a) * 3, "Watch the lamps");
        }
        int want = order.get(index);
        float x = sin(angle[want]), z = cos(angle[want]);
        Coach go = Coach.run(x * (AT - 1.7f), z * (AT - 1.7f), "Punch the " + NAMES[want] + " jack");
        return me.distanceXZ(x * AT, z * AT) <= 3.4f ? go.striking("jack" + want) : go;
    }

    @Override
    protected void pose(Act act, int t, boolean job, Frame f) {
        for (int i = 0; i < 3; i++) {
            if (!act.kind.equals("job") || t < act.go || finished(act) && t > act.go + window(act)) {
                f.bone(jacks[i]).hide();
                f.bone(lamps[i]).hide();
                continue;
            }
            float x = sin(angle[i]) * AT, z = cos(angle[i]) * AT;
            float sink = t - rested[i] < 4 && t >= rested[i] ? -0.25f : 0;
            Glitch.pose(f, jacks[i]).at(x, sink, z).rotY(angle[i]);
            boolean on = lit == i && t < litUntil || finished(act) || wrongAt >= 0 && t - wrongAt < 10 && t % 4 < 2;
            if (on) Glitch.pose(f, lamps[i]).at(x, sink, z).rotY(angle[i]);
            else f.bone(lamps[i]).hide();
            if (job) f.target("jack" + i, x, 1.1f, z, 0.7f);
        }
    }

    private int window(Act act) {
        return failAt(act) - act.go;
    }
}
