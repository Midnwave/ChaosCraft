package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The floor becomes a moon dial with one great needle turning on it. Stand on the lit hour until it is
 * full, hop the needle's low end and duck its raised end, then run to the next hour.
 */
final class Moondial extends MoonJob {
    private static final float OUT = 8.5f, IN = 3.2f, AT = 6, ROOM = 1.8f;

    private Tasks.Charge[] hours;
    private Bone dial, gnomon, low, raised, lit, column;
    private final Bone[] gems = new Bone[8];
    private int current, rounds, hold;
    private float start, pace;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("hours"));
        hold = ticks(stage.option("hold-ticks"), 24);
        hours = new Tasks.Charge[rounds];
        float angle = stage.random.nextFloat() * TAU;
        for (int i = 0; i < rounds; i++) {
            hours[i] = new Tasks.Charge(sin(angle) * AT, cos(angle) * AT, ROOM, hold);
            angle += (stage.random.nextBoolean() ? 1 : -1) * (PI / 2 + stage.random.nextFloat() * PI / 3);
        }
        start = stage.random.nextFloat() * TAU;
        pace = (stage.random.nextBoolean() ? 1 : -1) * clamp(0.056f * stage.speed(), 0.048f, 0.085f);

        dial = bone();
        ring(dial, "smooth_quartz", OUT + 0.3f, 40, 0.4f, 0.1f, 0.05f);
        ring(dial, "calcite", IN - 0.4f, 16, 0.3f, 0.1f, 0.05f);
        for (int i = 0; i < 12; i++) {
            float a = TAU * i / 12, x = sin(a) * 9.1f, z = cos(a) * 9.1f;
            dial.add(box("calcite", x, 0.6f, z, 0.45f, 1.2f, 0.3f).rotY(a));
            dial.add(box(i % 3 == 0 ? "sea_lantern" : "diorite", x, 1.35f, z, 0.6f, 0.3f, 0.45f).rotY(a));
            dial.add(box("light_gray_concrete", sin(a) * 7.7f, 0.04f, cos(a) * 7.7f, 0.14f, 0.07f, 0.8f).rotY(a));
        }
        gnomon = bone();
        for (int i = 0; i < 9; i++) {
            float a = -1.2f + i * 0.3f;
            float thick = 0.7f - Math.abs(i - 4) * 0.11f;
            gnomon.add(box("quartz_block", sin(a) * 2.6f, 4.4f + cos(a) * 2.2f, 0, 0.85f, thick, thick).rotZ(-a * 0.8));
        }
        star(gnomon, "sea_lantern", 0, 5.3f, 0, 0.9f);
        // The needle, built along +z: its low end and, on the other side, its raised end
        low = bone();
        low.add(box("black_concrete", 0, 0.28f, (IN + OUT) / 2, 0.4f, 0.34f, OUT - IN));
        low.add(box("end_rod", 0, 0.5f, OUT - 0.5f, 0.6f, 0.8f, 0.6f).rotX(PI / 2));
        for (float z = IN + 0.8f; z < OUT - 1; z += 1.4f) low.add(box("sea_lantern", 0, 0.46f, z, 0.46f, 0.08f, 0.3f));
        raised = bone();
        raised.add(box("purple_stained_glass", 0, 1.95f, (IN + OUT) / 2, 0.45f, 0.5f, OUT - IN));
        raised.add(box("amethyst_block", 0, 1.95f, OUT - 0.3f, 0.8f, 0.6f, 0.6f).rotY(PI / 4));
        for (float z = IN + 0.8f; z < OUT - 1; z += 1.4f) raised.add(box("amethyst_block", 0, 1.68f, z, 0.2f, 0.2f, 0.2f));
        lit = bone();
        ring(lit, "ochre_froglight", ROOM, 18, 0.22f, 0.12f, 0.1f);
        star(lit, "ochre_froglight", 0, 0.12f, 0, 1.6f);
        column = bone();
        column.add(box("yellow_stained_glass", 0, 0.5f, 0, 0.3f, 1, 0.3f));
        for (int i = 0; i < gems.length; i++) {
            gems[i] = bone();
            gems[i].add(box("pearlescent_froglight", 0, 0, 0, 0.3f, 0.3f, 0.3f).rotY(PI / 4).rotX(PI / 4));
        }
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("hours") * (stage.option("hold-ticks") * 1.3f + 100)) + 80;
    }

    @Override
    protected String task() {
        return "Fill the lit hour. Hop the low needle, duck the high one";
    }

    private float needle(int t) {
        return start + pace * Math.max(0, t - stage.warn());
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        float a = needle(t);
        hits.add(new Hit.Lane(sin(a) * IN, cos(a) * IN, sin(a) * OUT, cos(a) * OUT, 0.5f, 0, 0.55f));
        hits.add(new Hit.Lane(-sin(a) * IN, -cos(a) * IN, -sin(a) * OUT, -cos(a) * OUT, 0.55f, 1.6f, 2.5f));
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (current >= rounds || t < stage.warn()) return;
        Tasks.Charge hour = hours[current];
        boolean in = hour.update(stage.actors);
        if (in && t % 6 == 0) {
            f.sound("block.note_block.chime", hour.x, 1, hour.z, 3f, 0.6f + hour.fraction() * 1.2f);
            f.particle("END_ROD", hour.x, 1.4f, hour.z, 6, 0.7f);
        }
        if (!hour.full()) return;
        current++;
        burst(f, hour.x, 1, hour.z, 2f);
        f.sound("block.bell.use", hour.x, 2, hour.z, 4f, 1.2f);
        if (current < rounds) f.notice("The hour moves on", GOLD);
    }

    @Override
    protected boolean done() {
        return current >= rounds;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(dial).at(0, -1.6f * (1 - rise), 0);
        f.bone(gnomon).at(0, 5 * (1 - rise), 0).rotY(t * 0.01);
        float a = needle(t);
        f.bone(low).rotY(a).scale(rise);
        f.bone(raised).rotY(a + PI).scale(rise);
        if (!succeeded() && t >= stage.warn() && t % 3 == 0) {
            f.particle("SMOKE", sin(a) * 6, 0.4f, cos(a) * 6, 3, 0.2f);
            f.dust(VIOLET, -sin(a) * 6, 2.3f, -cos(a) * 6, 3, 0.2f, 1.2f);
        }
        float whoosh = wrap(a - heading(stage.target.pos.x, stage.target.pos.z));
        if (!succeeded() && t >= stage.warn() && (Math.abs(whoosh) < Math.abs(pace) || Math.abs(wrap(whoosh + PI)) < Math.abs(pace))) {
            f.sound("entity.breeze.whirl", stage.target.pos.x, 1, stage.target.pos.z, 2f, 1.2f);
        }
        if (current < rounds && !succeeded()) {
            Tasks.Charge hour = hours[current];
            f.bone(lit).at(hour.x, 0, hour.z).rotY(t * 0.04).scale(rise);
            f.bone(column).at(hour.x, 0.1f, hour.z).scale(1, 0.1f + hour.fraction() * 5, 1);
            int filled = Math.round(hour.fraction() * gems.length);
            for (int i = 0; i < gems.length; i++) {
                if (i >= filled) f.bone(gems[i]).hide();
                else {
                    float g = TAU * i / gems.length + t * 0.08f;
                    f.bone(gems[i]).at(hour.x + sin(g) * 1.1f, 2.8f, hour.z + cos(g) * 1.1f);
                }
            }
            if (t % 10 == 0) dustRing(f, GOLD, hour.x, 0.15f, hour.z, ROOM, 18);
        } else {
            f.bone(lit).hide();
            f.bone(column).hide();
            for (Bone gem : gems) f.bone(gem).hide();
        }
        if (t == 2) f.sound("block.beacon.activate", 0, 2, 0, 3f, 0.6f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (current >= rounds) return Coach.NONE;
        return hours[current].coach("Stand on the lit hour");
    }

    /** Round the dial at the hours' own distance, where the needle always outruns you, and stop to hop it. */
    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded() || current >= rounds || t >= deadline()) return Coach.NONE;
        Tasks.Charge hour = hours[current];
        float x = hour.x, z = hour.z;
        float mine = heading(me.pos.x, me.pos.z), wanted = heading(x, z);
        float round = wrap(wanted - mine);
        if (Math.hypot(me.pos.x, me.pos.z) > 3 && Math.abs(round) > 0.4f) {
            x = sin(mine + clamp(round, -0.35f, 0.35f)) * AT;
            z = cos(mine + clamp(round, -0.35f, 0.35f)) * AT;
        }
        // Radians the low end still has to turn to reach you
        float due = wrap(mine - needle(t)) * Math.signum(pace);
        // Neither walk into it nor follow close on its heels
        boolean wait = t >= stage.warn() && due > -0.3f && due < Math.abs(pace) * 7 && me.distanceXZ(hour.x, hour.z) > 0.5f;
        if (wait) {
            x = me.pos.x;
            z = me.pos.z;
        }
        float dx = x - me.pos.x, dz = z - me.pos.z, left = (float) Math.hypot(dx, dz);
        float step = left > 0.001f ? Math.min(0.28f, left) / left : 0;
        boolean jump = false, duck = false;
        Actor probe = new Actor(me.id);
        for (int k = 0; k <= 2; k++) {
            probe.pos.set(me.pos.x + dx * step * (k + 1), 0, me.pos.z + dz * step * (k + 1));
            for (Hit hit : hurting(t + k)) {
                if (!HitMath.touches(hit, null, probe, List.of())) continue;
                if (((Hit.Lane) hit).yMin() > 1) duck = true;
                else if (k == 1) jump = me.air <= 0.001f;
            }
        }
        return new Coach(x, z, jump, duck, true, jump ? "Jump!" : duck ? "Duck!" : "Stand on the lit hour");
    }

    @Override
    protected int warningColour() {
        return VIOLET;
    }
}
