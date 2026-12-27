package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The virus links you to your nearest ally, or to a glitched copy of yourself when you are alone.
 * SYNC: be together when it checks. SPLIT: be far apart. Mines open under you in between.
 */
public class LinkProtocol extends Planned {
    private static final float YARD = 9;
    private float together;
    private static final float APART = 8;

    private Bone twin, tether;
    private Bone[] rings, mines;
    private boolean[] sync;
    private float[][] clone, meet;
    private double[] axis;
    private final float[][] mine = new float[4][2];
    private int rounds, think;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        together = stage.option("together-blocks");
        think = Math.max(stage.warn() + 52, ticks(80));
        sync = new boolean[rounds];
        clone = new float[rounds][2];
        meet = new float[rounds][2];
        axis = new double[rounds];
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < rounds; i++) {
            sync[i] = i == 0 || stage.random.nextBoolean();
            a += 1.6 + stage.random.nextDouble() * 1.5;
            // Far off when you must join it, right on top of you when you must get away
            float away = sync[i] ? 6 : 2;
            clone[i][0] = sin(a) * away;
            clone[i][1] = cos(a) * away;
            meet[i][0] = sin(a + 2) * 2.5f;
            meet[i][1] = cos(a + 2) * 2.5f;
            axis[i] = stage.random.nextDouble() * Math.PI * 2;
        }
        twin = bone();
        for (int side = -1; side <= 1; side += 2) {
            twin.add(Glitch.box("magenta_stained_glass", side * 0.13f, 0.38f, 0, 0.24f, 0.76f, 0.24f));
            twin.add(Glitch.box("cyan_stained_glass", side * 0.37f, 1.1f, 0, 0.22f, 0.7f, 0.22f));
        }
        twin.add(Glitch.box("purple_stained_glass", 0, 1.12f, 0, 0.5f, 0.74f, 0.28f));
        twin.add(Glitch.box("black_concrete", 0, 1.74f, 0, 0.46f, 0.46f, 0.46f));
        twin.add(Glitch.box("sea_lantern", 0, 2.35f, 0, 0.22f, 0.22f, 0.22f).rotY(0.78).rotZ(0.78));
        tether = bone();
        for (int i = 0; i < 8; i++) {
            tether.add(Glitch.box(i % 2 == 0 ? "sculk" : "purpur_block", (i % 2) * 0.04f, 0, (i - 3.5f) / 8,
                    0.14f, 0.14f, 0.11f));
        }
        rings = new Bone[2];
        for (int i = 0; i < 2; i++) {
            rings[i] = bone();
            Glitch.hoop(rings[i], i == 0 ? "cyan_stained_glass" : "magenta_stained_glass", 1, 20, 0.05f, 0.08f);
        }
        mines = new Bone[4];
        for (int i = 0; i < 4; i++) {
            mines[i] = bone();
            Glitch.hoop(mines[i], "purple_concrete", 1.5f, 10, 0.18f, 0.07f);
            Glitch.missing(mines[i], 0, 0.2f, 0, 0.6f);
        }
        yard(Fence.circle(0, 0, YARD));
    }

    private int period() {
        return think + 14;
    }

    @Override
    public int duration() {
        return 6 + rounds * period() + 6;
    }

    /** Who this player is linked to: the nearest other, or the copy. */
    private Vector3f partner(Actor me, int round) {
        Vector3f best = null;
        for (Actor other : stage.actors) {
            if (other.id.equals(me.id)) continue;
            if (best == null || me.distanceXZ(other.pos.x, other.pos.z) < me.distanceXZ(best.x, best.z)) best = other.pos;
        }
        if (best == null || me.distanceXZ(best.x, best.z) > 40) return new Vector3f(clone[round][0], 0, clone[round][1]);
        return best;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - 6;
        boolean on = since >= 0 && since / period() < rounds;
        int r = on ? since / period() : 0;
        int into = on ? since % period() : 0;
        if (on && into == 4) {
            int n = 0;
            for (Actor actor : stage.actors) {
                if (n >= mine.length || actor.distanceXZ(0, 0) > YARD + 2) continue;
                mine[n][0] = actor.pos.x;
                mine[n][1] = actor.pos.z;
                plan(t + stage.warn(), 3, new Hit.Circle(mine[n][0], mine[n][1], 1.5f * stage.size(), 0, 2.4f));
                n++;
            }
        }
        for (int i = 0; i < 4; i++) {
            int age = into - 4;
            boolean used = on && age >= 0 && i < stage.actors.size() && age < stage.warn() + 4;
            if (!used) f.bone(mines[i]).hide();
            else Glitch.pose(f, mines[i]).at(mine[i][0], age >= stage.warn() ? 0.6f : 0, mine[i][1]).rotY(t * 0.08)
                    .scale(stage.size());
            if (used && age == stage.warn()) Glitch.burst(f, mine[i][0], 0.6f, mine[i][1], 0.8f);
        }
        if (!on) {
            f.bone(twin).hide();
            f.bone(tether).hide();
            f.bone(rings[0]).hide();
            f.bone(rings[1]).hide();
            return;
        }
        boolean alone = stage.actors.size() < 2;
        Actor me = stage.target;
        Vector3f other = partner(me, r);
        if (alone) Glitch.pose(f, twin).at(clone[r][0], 0, clone[r][1]).rotY(Math.atan2(-clone[r][0], -clone[r][1]))
                .scale(into < 4 ? 0.4f : 1);
        else f.bone(twin).hide();
        float dx = other.x - me.pos.x, dz = other.z - me.pos.z;
        float length = (float) Math.hypot(dx, dz);
        if (length > 0.3f) {
            Glitch.pose(f, tether).at((me.pos.x + other.x) / 2, 0.3f, (me.pos.z + other.z) / 2)
                    .rotY(Math.atan2(dx, dz)).scale(1, 1, length);
        } else {
            f.bone(tether).hide();
        }
        float ring = (sync[r] ? together : APART) * smooth(into / 10f);
        Glitch.pose(f, rings[sync[r] ? 0 : 1]).at(other.x, 0, other.z).scale(ring, 1, ring).rotY(t * 0.04);
        f.bone(rings[sync[r] ? 1 : 0]).hide();
        if (into == 0) {
            f.notice(sync[r] ? "SYNC: COME together" : "SPLIT: GET APART", sync[r] ? Glitch.CYAN : Glitch.MAGENTA);
            f.sound(sync[r] ? "block.conduit.activate" : "block.respawn_anchor.deplete", me.pos.x, 2, me.pos.z, 2f, 1.4f);
        }
        if (into > think - 20 && into < think && into % 5 == 0) {
            f.sound("block.note_block.bit", me.pos.x, 2, me.pos.z, 1.5f, 1f + (into - think + 20) / 20f);
        }
        if (into == think) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) > YARD + 3) continue;
                Vector3f p = partner(actor, r);
                float d = actor.distanceXZ(p.x, p.z);
                if (sync[r] ? d > together : d < APART) {
                    f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.01f, 0, 3));
                    f.lightning(actor.pos.x, 0, actor.pos.z);
                } else {
                    f.particle("END_ROD", actor.pos.x, 1, actor.pos.z, 20, 0.5f);
                }
            }
            f.sound("entity.illusioner.cast_spell", me.pos.x, 1, me.pos.z, 2f, 0.7f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach move = super.coach(t, me);
        int since = t - 6;
        if (since < 0 || since / period() >= rounds) return move;
        int r = since / period(), into = since % period();
        if (into < 6 || into > think) return move;
        List<Actor> all = stage.actors;
        float x, z;
        String tip = sync[r] ? "Come together!" : "Split up!";
        if (all.size() < 2) {
            if (sync[r]) {
                x = clone[r][0];
                z = clone[r][1];
            } else {
                float away = Math.max(0.1f, (float) Math.hypot(clone[r][0], clone[r][1]));
                x = -clone[r][0] / away * 7.5f;
                z = -clone[r][1] / away * 7.5f;
            }
        } else if (sync[r]) {
            x = meet[r][0];
            z = meet[r][1];
        } else {
            int side = all.indexOf(me) % 2 == 0 ? 1 : -1;
            x = sin(axis[r]) * 6.5f * side;
            z = cos(axis[r]) * 6.5f * side;
        }
        // Where you are headed may be mined: wait for that to go off
        for (int i = 0; into <= stage.warn() + 6 && i < Math.min(mine.length, all.size()); i++) {
            if (Math.hypot(x - mine[i][0], z - mine[i][1]) < 1.5f * stage.size() + 0.5f) return move;
        }
        return Coach.run(x, z, tip);
    }
}
